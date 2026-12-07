package com.lin0721.linmusic.desktop.player

import com.lin0721.linmusic.core.player.PlaybackController.Companion.CONTEXT_PODCAST
import com.lin0721.linmusic.core.player.PlaybackPreferences
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.preferences.PreferencesStores
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.desktop.data.DesktopPreferences
import com.lin0721.linmusic.feature.podcast.data.PodcastProgressPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

// 真实 libmpv 端到端验证桌面端播客进度记忆、同曲复用与防误触上一首；缺少 DLL 时自动跳过
class MpvPlaybackControllerPodcastProgressTest {

    private lateinit var dir: File
    private lateinit var scope: CoroutineScope
    private lateinit var settings: SettingsPreferences
    private lateinit var progressPrefs: PodcastProgressPreferences
    private var controller: MpvPlaybackController? = null
    private val paths = HashMap<Long, String>()

    @Before
    fun setUp() {
        val dll = File("native/libmpv-2.dll")
        assumeTrue("缺少 libmpv-2.dll", dll.isFile)
        System.setProperty("compose.application.resources.dir", dll.parentFile.absolutePath)
        dir = Files.createTempDirectory("melodia-podcast-controller-test").toFile()
        val dispatcher = Executors.newSingleThreadExecutor { Thread(it, "podcast-test-main").apply { isDaemon = true } }
            .asCoroutineDispatcher()
        scope = CoroutineScope(SupervisorJob() + dispatcher)
        settings = SettingsPreferences(PreferencesStores.get(File(dir, "settings.preferences_pb")))
        progressPrefs = PodcastProgressPreferences(PreferencesStores.get(File(dir, "podcast.preferences_pb")))
    }

    @After
    fun tearDown() {
        controller?.release()
        if (::scope.isInitialized) scope.cancel()
        if (::dir.isInitialized) dir.deleteRecursively()
    }

    private fun wav(name: String, seconds: Int, hz: Double): String {
        val rate = 22050
        val samples = ByteBuffer.allocate(rate * seconds * 2).order(ByteOrder.LITTLE_ENDIAN)
        repeat(rate * seconds) {
            val value = sin(2 * PI * hz * it / rate) * 8000.0
            samples.putShort(value.toInt().toShort())
        }
        val data = samples.array()
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + data.size); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1); putInt(rate); putInt(rate * 2); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(data.size)
        }.array()
        return File(dir, name).apply { writeBytes(header + data) }.absolutePath
    }

    private fun newController(): MpvPlaybackController {
        val repository = Proxy.newProxyInstance(
            PlaybackRepository::class.java.classLoader,
            arrayOf(PlaybackRepository::class.java)
        ) { _, method, _ ->
            if (kotlinx.coroutines.flow.Flow::class.java.isAssignableFrom(method.returnType)) emptyFlow<Any>()
            else throw UnsupportedOperationException(method.name)
        } as PlaybackRepository
        return MpvPlaybackController(
            repository,
            settings,
            PlaybackPreferences(PreferencesStores.get(File(dir, "playback.preferences_pb"))),
            DesktopPreferences(PreferencesStores.get(File(dir, "desktop.preferences_pb"))),
            localAudioOf = { item -> paths[item.songId] },
            scope = scope,
            engineOptions = mapOf("ao" to "null"),
            podcastProgressPreferences = progressPrefs
        ).also { controller = it }
    }

    private fun await(timeoutMs: Long, condition: () -> Boolean): Long {
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < timeoutMs) {
            if (condition()) return System.currentTimeMillis() - start
            Thread.sleep(20)
        }
        return -1L
    }

    private fun episode(id: Long) = QueueItem(
        songId = id,
        title = "节目$id",
        artist = "电台 · 主播",
        coverUrl = "",
        radioId = 99L,
        durationMs = 25_000L
    )

    @Test
    fun switchingPodcastEpisodesFlushesAndResumesProgress() {
        paths[1] = wav("ep1.wav", 25, 440.0)
        paths[2] = wav("ep2.wav", 25, 660.0)
        val controller = newController()
        Thread.sleep(300)

        controller.playQueue(listOf(episode(1), episode(2)), 0, CONTEXT_PODCAST, null, 0L)
        assertTrue(await(5_000) { controller.nowPlaying.value?.songId == 1L && controller.isPlaying.value } >= 0)

        controller.seekTo(7_000L)
        assertTrue(await(5_000) { controller.currentPosition.value >= 7_000L } >= 0)

        controller.playAtIndex(1)
        assertTrue(await(5_000) { controller.nowPlaying.value?.songId == 2L && controller.isPlaying.value } >= 0)

        val ep1Saved = runBlocking { progressPrefs.entries.first().firstOrNull { it.songId == 1L } }
        assertTrue("切集时应立即写入第1期进度: $ep1Saved", (ep1Saved?.positionMs ?: 0L) >= 7_000L)

        controller.seekTo(8_500L)
        assertTrue(await(5_000) { controller.currentPosition.value >= 8_500L } >= 0)

        // 切回第 1 期应从记忆位置续播而非从 0 开始
        controller.playAtIndex(0)
        assertTrue(
            await(5_000) { controller.nowPlaying.value?.songId == 1L && controller.isPlaying.value } >= 0
        )
        assertTrue(
            "第1期应从 >=7000ms 续播，实际 ${controller.currentPosition.value}",
            controller.currentPosition.value >= 7_000L
        )

        // 切下一期也应从记忆位置续播
        controller.playNext()
        assertTrue(
            await(5_000) { controller.nowPlaying.value?.songId == 2L && controller.isPlaying.value } >= 0
        )
        assertTrue(
            "第2期应从 >=8500ms 续播，实际 ${controller.currentPosition.value}",
            controller.currentPosition.value >= 8_500L
        )
    }

    @Test
    fun reclickingCurrentPodcastReusesTrackWithoutRewinding() {
        paths[1] = wav("ep1.wav", 25, 440.0)
        val controller = newController()
        Thread.sleep(300)

        controller.playQueue(listOf(episode(1)), 0, CONTEXT_PODCAST, null, 0L)
        assertTrue(await(5_000) { controller.nowPlaying.value?.songId == 1L && controller.isPlaying.value } >= 0)

        controller.seekTo(9_000L)
        assertTrue(await(5_000) { controller.currentPosition.value >= 9_000L } >= 0)

        // 队列双击当前项，不应从头重播
        controller.playAtIndex(0)
        Thread.sleep(200)
        assertTrue(
            "队列重复点击当前播客不应归零，实际 ${controller.currentPosition.value}",
            controller.currentPosition.value >= 9_000L
        )

        // 从节目页带记忆起点再次点击同一期，应复用当前播放而不回退到较早的起点
        controller.playQueue(listOf(episode(1)), 0, CONTEXT_PODCAST, null, 5_500L)
        Thread.sleep(200)
        assertTrue(
            "节目页误触当前播客不应回退进度，实际 ${controller.currentPosition.value}",
            controller.currentPosition.value >= 9_000L
        )
    }

    @Test
    fun skipToPreviousInPodcastSwitchesEpisodeInsteadOfRestarting() {
        runBlocking { settings.savePreviousRestartsTrack(true) }
        paths[1] = wav("ep1.wav", 25, 440.0)
        paths[2] = wav("ep2.wav", 25, 660.0)
        val controller = newController()
        Thread.sleep(300)

        controller.playQueue(listOf(episode(1), episode(2)), 1, CONTEXT_PODCAST, null, 0L)
        assertTrue(await(5_000) { controller.nowPlaying.value?.songId == 2L && controller.isPlaying.value } >= 0)

        controller.seekTo(6_000L)
        assertTrue(await(5_000) { controller.currentPosition.value >= 6_000L } >= 0)

        controller.skipToPrevious()
        assertTrue(await(5_000) { controller.nowPlaying.value?.songId == 1L } >= 0)
        assertEquals(0, controller.currentIndex.value)
    }
}
