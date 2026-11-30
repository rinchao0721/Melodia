package com.lin0721.linmusic.desktop.player

import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.player.PlaybackPreferences
import com.lin0721.linmusic.core.player.PlaybackState
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.preferences.PreferencesStores
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.desktop.data.DesktopPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

class MpvPlaybackControllerStartupAutoPlayTest {

    private lateinit var dir: File
    private lateinit var scope: CoroutineScope
    private lateinit var settings: SettingsPreferences
    private lateinit var playbackPrefs: PlaybackPreferences
    private var controller: MpvPlaybackController? = null
    private val paths = HashMap<Long, String>()

    @Before
    fun setUp() {
        val dll = File("native/libmpv-2.dll")
        assumeTrue("缺少 libmpv-2.dll", dll.isFile)
        System.setProperty("compose.application.resources.dir", dll.parentFile.absolutePath)
        dir = Files.createTempDirectory("melodia-startup-autoplay-test").toFile()
        val dispatcher = Executors.newSingleThreadExecutor { Thread(it, "test-main").apply { isDaemon = true } }.asCoroutineDispatcher()
        scope = CoroutineScope(SupervisorJob() + dispatcher)
        settings = SettingsPreferences(PreferencesStores.get(File(dir, "settings.preferences_pb")))
        playbackPrefs = PlaybackPreferences(PreferencesStores.get(File(dir, "playback.preferences_pb")))
    }

    @After
    fun tearDown() {
        controller?.release()
        if (::scope.isInitialized) scope.cancel()
        if (::dir.isInitialized) dir.deleteRecursively()
    }

    private fun wav(name: String, seconds: Int): String {
        val rate = 22050
        val samples = ByteBuffer.allocate(rate * seconds * 2).order(ByteOrder.LITTLE_ENDIAN)
        repeat(rate * seconds) {
            samples.putShort((sin(2 * PI * 440.0 * it / rate) * 8000).toInt().toShort())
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
            playbackPrefs,
            DesktopPreferences(PreferencesStores.get(File(dir, "desktop.preferences_pb"))),
            localAudioOf = { item -> paths[item.songId] },
            scope = scope,
            engineOptions = mapOf("ao" to "null")
        ).also { controller = it }
    }

    private fun await(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(20)
        }
        return condition()
    }

    @Test
    fun autoPlaysRestoredTrackOnceWhenEnabled() {
        paths[101] = wav("restored.wav", 6)
        runBlocking {
            settings.saveAutoPlayOnStartup(true)
            playbackPrefs.savePlayMode(PlayMode.LIST_LOOP)
            playbackPrefs.saveQueueState(listOf(QueueItem(101, "测试曲目", "测试歌手", "")), 0, null, null)
            playbackPrefs.savePlaybackState(PlaybackState(101, "测试曲目", "测试歌手", "", lastPositionMs = 1_000L, durationMs = 6_000L))
        }
        val ctrl = newController()
        runBlocking {
            ctrl.initController()
            ctrl.autoPlayOnStartupIfNeeded()
        }
        assertTrue(await(5_000) { ctrl.isPlaying.value && ctrl.currentPosition.value >= 1_000L })

        // 暂停后再次调用不应再次触发冷启动自动播放
        ctrl.pause()
        assertTrue(await(2_000) { !ctrl.isPlaying.value })
        runBlocking { ctrl.autoPlayOnStartupIfNeeded() }
        Thread.sleep(200)
        assertFalse(ctrl.isPlaying.value)
        assertFalse(ctrl.playWhenReady.value)
    }

    @Test
    fun doesNotAutoPlayWhenDisabledOrNoRestorableTrack() {
        paths[102] = wav("disabled.wav", 4)
        runBlocking {
            settings.saveAutoPlayOnStartup(false)
            playbackPrefs.saveQueueState(listOf(QueueItem(102, "测试曲目", "测试歌手", "")), 0, null, null)
            playbackPrefs.savePlaybackState(PlaybackState(102, "测试曲目", "测试歌手", "", lastPositionMs = 500L, durationMs = 4_000L))
        }
        val ctrlDisabled = newController()
        runBlocking {
            ctrlDisabled.initController()
            ctrlDisabled.autoPlayOnStartupIfNeeded()
        }
        Thread.sleep(200)
        assertFalse(ctrlDisabled.playWhenReady.value)
        assertEquals(500L, ctrlDisabled.currentPosition.value)
        ctrlDisabled.release()
        controller = null

        val emptyDir = Files.createTempDirectory("melodia-startup-empty").toFile()
        try {
            val emptySettings = SettingsPreferences(PreferencesStores.get(File(emptyDir, "settings.preferences_pb")))
            runBlocking { emptySettings.saveAutoPlayOnStartup(true) }
            val repository = Proxy.newProxyInstance(
                PlaybackRepository::class.java.classLoader,
                arrayOf(PlaybackRepository::class.java)
            ) { _, method, _ ->
                if (kotlinx.coroutines.flow.Flow::class.java.isAssignableFrom(method.returnType)) emptyFlow<Any>()
                else throw UnsupportedOperationException(method.name)
            } as PlaybackRepository
            val ctrlEmpty = MpvPlaybackController(
                repository,
                emptySettings,
                PlaybackPreferences(PreferencesStores.get(File(emptyDir, "playback.preferences_pb"))),
                DesktopPreferences(PreferencesStores.get(File(emptyDir, "desktop.preferences_pb"))),
                localAudioOf = { null },
                scope = scope,
                engineOptions = mapOf("ao" to "null")
            )
            runBlocking {
                ctrlEmpty.initController()
                ctrlEmpty.autoPlayOnStartupIfNeeded()
            }
            assertFalse(ctrlEmpty.playWhenReady.value)
            ctrlEmpty.release()
        } finally {
            emptyDir.deleteRecursively()
        }
    }
}
