package com.lin0721.linmusic.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.auth.UserProfile
import com.lin0721.linmusic.core.comment.data.CommentRepository
import com.lin0721.linmusic.core.download.SongDownloader
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.network.NetworkStateProvider
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.player.LyricsResolver
import com.lin0721.linmusic.core.player.NowPlaying
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.preferences.PreferencesStores
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.songlike.LoadLikedSongIdsUseCase
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.source.QQSongIdResolver
import com.lin0721.linmusic.feature.artist.data.ArtistRepository
import com.lin0721.linmusic.feature.player.data.MvUrlData
import com.lin0721.linmusic.feature.player.data.MvUrlRequest
import com.lin0721.linmusic.feature.player.data.MvUrlResponse
import com.lin0721.linmusic.feature.player.data.PlayerApi
import com.lin0721.linmusic.feature.player.data.PlayerRepository
import com.lin0721.linmusic.feature.player.data.PlayerRepositoryImpl
import com.lin0721.linmusic.feature.player.data.SongChorusRequest
import com.lin0721.linmusic.feature.player.data.SongChorusResponse
import com.lin0721.linmusic.feature.player.data.SongCreatorsRequest
import com.lin0721.linmusic.feature.player.data.SongCreatorsResponse
import com.lin0721.linmusic.feature.player.data.SongDynamicCoverData
import com.lin0721.linmusic.feature.player.data.SongDynamicCoverRequest
import com.lin0721.linmusic.feature.player.data.SongDynamicCoverResponse
import com.lin0721.linmusic.feature.player.data.SongWikiSummaryRequest
import com.lin0721.linmusic.feature.player.data.SongWikiSummaryResponse
import com.lin0721.linmusic.feature.player.domain.SongWikiData
import com.lin0721.linmusic.feature.player.ui.DYNAMIC_COVER_TIMEOUT_MS
import com.lin0721.linmusic.feature.player.ui.MV_SYNC_SPEED_FAST
import com.lin0721.linmusic.feature.player.ui.MV_SYNC_SPEED_NORMAL
import com.lin0721.linmusic.feature.player.ui.MV_SYNC_SPEED_SLOW
import com.lin0721.linmusic.feature.player.ui.MvSyncAction
import com.lin0721.linmusic.feature.player.ui.PlayerViewModel
import com.lin0721.linmusic.feature.player.ui.computeMvSyncPlan
import com.lin0721.linmusic.feature.player.ui.dynamicCoverCacheKey
import com.lin0721.linmusic.feature.player.ui.isNeteaseDynamicCoverCandidate
import com.lin0721.linmusic.feature.player.ui.mvCacheKeyMatchesSong
import com.lin0721.linmusic.feature.player.ui.mvVideoCacheKey
import com.lin0721.linmusic.feature.player.ui.resolveMvSyncAction
import com.lin0721.linmusic.core.playlistexternal.ExternalSongLikes
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalTrackStore
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationBus
import com.lin0721.linmusic.feature.playlist.domain.CreatePlaylistAndAddSongUseCase
import com.lin0721.linmusic.feature.playlist.domain.FakeCreateRepository
import com.lin0721.linmusic.feature.playlist.domain.FakePlaylistRepository
import com.lin0721.linmusic.feature.playlist.domain.FakeSongLikeRepository
import com.lin0721.linmusic.feature.playlist.domain.FakeUserPlaylistRepository
import com.lin0721.linmusic.feature.playlist.domain.SongCollectDelegate
import com.lin0721.linmusic.feature.podcast.data.PodcastRepository
import com.lin0721.linmusic.feature.podcast.ui.testResourceProvider
import com.lin0721.linmusic.feature.podcast.ui.PodcastPlayerController
import com.lin0721.linmusic.core.player.data.SongDetailRequest
import com.lin0721.linmusic.core.player.data.SongDetailResponse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy
import java.nio.file.Files
import kotlin.reflect.KClass

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerDynamicCoverTest {

    private lateinit var tempDir: File
    private val scheduler = TestCoroutineScheduler()
    private val testDispatcher = StandardTestDispatcher(scheduler)
    private var vmStore = ViewModelStore()
    private var vmSeq = 0

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("melodia-dynamic-cover-test").toFile()
        vmStore = ViewModelStore()
        vmSeq = 0
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        vmStore.clear()
        Dispatchers.resetMain()
        tempDir.deleteRecursively()
    }

    @Test
    fun `动态封面DTO支持默认值与未知字段忽略`() {
        val json = Json { ignoreUnknownKeys = true }
        val valid = json.decodeFromString(
            SongDynamicCoverResponse.serializer(),
            """{"code":200,"data":{"videoPlayUrl":"https://vod.example.com/cover.mp4","extra":123}}"""
        )
        assertTrue(valid.isSuccess)
        assertEquals("https://vod.example.com/cover.mp4", valid.data?.videoPlayUrl)

        val empty = json.decodeFromString(SongDynamicCoverResponse.serializer(), "{}")
        assertFalse(empty.isSuccess)
        assertEquals(0, empty.code)
        assertNull(empty.data)
    }

    @Test
    fun `repository解析动态封面URL并处理空白与错误码`() = runTest(scheduler) {
        val api = object : PlayerApi {
            var response = SongDynamicCoverResponse(200, SongDynamicCoverData("  https://vod.example.com/a.mp4  "))
            override suspend fun getSongDetail(body: SongDetailRequest): SongDetailResponse = error("unused")
            override suspend fun getSongWikiSummary(body: SongWikiSummaryRequest): SongWikiSummaryResponse = error("unused")
            override suspend fun getSongCreators(body: SongCreatorsRequest): SongCreatorsResponse = error("unused")
            override suspend fun getSongChorus(body: SongChorusRequest): SongChorusResponse = error("unused")
            override suspend fun getSongDynamicCover(body: SongDynamicCoverRequest): SongDynamicCoverResponse = response
            override suspend fun getMvUrl(body: MvUrlRequest): MvUrlResponse = error("unused")
        }
        val repo = PlayerRepositoryImpl(api)

        assertEquals("https://vod.example.com/a.mp4", repo.getDynamicCover(1L).first().getOrThrow())

        api.response = SongDynamicCoverResponse(200, SongDynamicCoverData("   "))
        assertNull(repo.getDynamicCover(2L).first().getOrThrow())

        api.response = SongDynamicCoverResponse(500, null)
        assertTrue(repo.getDynamicCover(3L).first().isFailure)
    }

    @Test
    fun `平台过滤仅允许网易云在线非播客歌曲`() {
        assertTrue(isNeteaseDynamicCoverCandidate(100L, QueueItem(100L, "A", "B", ""), null))
        assertFalse(isNeteaseDynamicCoverCandidate(-1L, QueueItem(-1L, "Local", "B", ""), null))
        assertFalse(isNeteaseDynamicCoverCandidate(100L, QueueItem(100L, "LocalMatched", "B", "", localUri = "file:///a.mp3"), null))
        assertFalse(isNeteaseDynamicCoverCandidate(100L, QueueItem(100L, "Podcast", "B", "", radioId = 99L), null))
        assertFalse(isNeteaseDynamicCoverCandidate(100L, QueueItem(100L, "PodcastCtx", "B", ""), PlaybackController.CONTEXT_PODCAST))
        assertFalse(
            isNeteaseDynamicCoverCandidate(
                100L,
                QueueItem(100L, "Ext", "B", "", external = ExternalTrack(id = "qq1", name = "Ext", artists = "B", platform = MusicPlatform.QQ)),
                null
            )
        )
        assertFalse(
            isNeteaseDynamicCoverCandidate(
                100L,
                QueueItem(100L, "Kugou", "B", "", trackId = TrackId.kugou("kg1")),
                null
            )
        )
    }

    @Test
    fun `PlayerViewModel开关关闭时不请求且切歌保留旧视频并缓存结果`() = runTest(scheduler) {
        val settings = SettingsPreferences(PreferencesStores.get(File(tempDir, "settings.preferences_pb")))
        val userPrefs = UserPreferences(PreferencesStores.get(File(tempDir, "user.preferences_pb")))
        userPrefs.saveUserProfile(UserProfile(uid = 1001L, nickname = "Tester", avatarUrl = ""))

        val controller = FakeController()
        val deferred2 = CompletableDeferred<Result<String?>>()
        val calls = mutableListOf<Long>()
        val failOnce = mutableSetOf(30L)
        val playerRepo = object : PlayerRepository {
            override fun getSongDetail(songId: Long): Flow<Result<Track>> = emptyFlow()
            override fun getSongDetails(songIds: List<Long>): Flow<Result<List<Track>>> = emptyFlow()
            override fun getSongWiki(songId: Long): Flow<Result<SongWikiData>> = emptyFlow()
            override fun getChorusStartTime(songId: Long): Flow<Result<Long?>> = flowOf(Result.success(null))
            override fun getDynamicCover(songId: Long): Flow<Result<String?>> = flow {
                calls += songId
                when (songId) {
                    10L -> emit(Result.success("https://vod.example.com/10.mp4"))
                    20L -> emit(deferred2.await())
                    30L -> {
                        if (failOnce.remove(30L)) emit(Result.failure(RuntimeException("net error")))
                        else emit(Result.success("https://vod.example.com/30.mp4"))
                    }
                    else -> emit(Result.success(null))
                }
            }
            override fun getMvUrl(songId: Long, resolution: Int): Flow<Result<String?>> = flowOf(Result.success(null))
        }

        val vm = createViewModel(settings, userPrefs, controller, playerRepo)
        val emittedUrls = mutableListOf<String?>()
        val collectJob = launch {
            vm.dynamicCoverUrl.collect { emittedUrls += it }
        }
        advanceUntilIdle()

        // 1. 默认开关关：切歌不请求
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        advanceUntilIdle()
        assertNull(vm.dynamicCoverUrl.value)
        assertTrue(calls.isEmpty())

        // 2. 打开开关：立即为当前歌曲请求
        vm.toggleDynamicCover(true)
        settleSetting(settings, true)
        assertEquals("https://vod.example.com/10.mp4", vm.dynamicCoverUrl.value)
        assertEquals(listOf(10L), calls)

        // 3. 切到歌曲 20：请求未返回前保留上一首视频，返回后直接替换且中间不置空
        emittedUrls.clear()
        controller.play(QueueItem(20L, "Song20", "Artist", ""))
        scheduler.runCurrent()
        assertEquals("https://vod.example.com/10.mp4", vm.dynamicCoverUrl.value)
        deferred2.complete(Result.success("https://vod.example.com/20.mp4"))
        advanceUntilIdle()
        assertEquals("https://vod.example.com/20.mp4", vm.dynamicCoverUrl.value)
        assertFalse(emittedUrls.contains(null))

        // 4. 切回歌曲 10：命中缓存，不重复请求
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        advanceUntilIdle()
        assertEquals("https://vod.example.com/10.mp4", vm.dynamicCoverUrl.value)
        assertEquals(listOf(10L, 20L), calls)

        // 5. 歌曲 30 首次请求失败置 null，不缓存失败，切回可重试成功
        controller.play(QueueItem(30L, "Song30", "Artist", ""))
        advanceUntilIdle()
        assertNull(vm.dynamicCoverUrl.value)
        controller.play(QueueItem(40L, "Song40", "Artist", ""))
        advanceUntilIdle()
        assertNull(vm.dynamicCoverUrl.value)
        // 切回 40 命中 null 缓存不重发；切回 30 重试成功
        controller.play(QueueItem(30L, "Song30", "Artist", ""))
        advanceUntilIdle()
        assertEquals("https://vod.example.com/30.mp4", vm.dynamicCoverUrl.value)
        controller.play(QueueItem(40L, "Song40", "Artist", ""))
        advanceUntilIdle()
        assertNull(vm.dynamicCoverUrl.value)
        assertEquals(listOf(10L, 20L, 30L, 40L, 30L), calls)

        // 6. 播客与本地歌曲不请求，且从有视频曲目切换过去时立即置空
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        advanceUntilIdle()
        assertEquals("https://vod.example.com/10.mp4", vm.dynamicCoverUrl.value)
        controller.play(QueueItem(50L, "Podcast50", "Host", "", radioId = 88L), PlaybackController.CONTEXT_PODCAST)
        scheduler.runCurrent()
        assertNull(vm.dynamicCoverUrl.value)
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        advanceUntilIdle()
        assertEquals("https://vod.example.com/10.mp4", vm.dynamicCoverUrl.value)
        controller.play(QueueItem(-5L, "Local", "Artist", "", localUri = "file:///local.mp3"))
        scheduler.runCurrent()
        assertNull(vm.dynamicCoverUrl.value)
        assertEquals(listOf(10L, 20L, 30L, 40L, 30L), calls)

        // 7. 切回有缓存歌曲后关闭开关，立即置 null
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        advanceUntilIdle()
        assertEquals("https://vod.example.com/10.mp4", vm.dynamicCoverUrl.value)
        vm.toggleDynamicCover(false)
        settleSetting(settings, false)
        assertNull(vm.dynamicCoverUrl.value)

        collectJob.cancel()
    }

    @Test
    fun `视频播放失败时淘汰缓存并在切回时重新请求`() = runTest(scheduler) {
        val settings = SettingsPreferences(PreferencesStores.get(File(tempDir, "settings.preferences_pb")))
        val userPrefs = UserPreferences(PreferencesStores.get(File(tempDir, "user.preferences_pb")))
        userPrefs.saveUserProfile(UserProfile(uid = 1001L, nickname = "Tester", avatarUrl = ""))

        val controller = FakeController()
        val calls = mutableListOf<Long>()
        var version = 1
        val playerRepo = object : PlayerRepository {
            override fun getSongDetail(songId: Long): Flow<Result<Track>> = emptyFlow()
            override fun getSongDetails(songIds: List<Long>): Flow<Result<List<Track>>> = emptyFlow()
            override fun getSongWiki(songId: Long): Flow<Result<SongWikiData>> = emptyFlow()
            override fun getChorusStartTime(songId: Long): Flow<Result<Long?>> = flowOf(Result.success(null))
            override fun getDynamicCover(songId: Long): Flow<Result<String?>> = flow {
                calls += songId
                emit(Result.success(if (songId == 10L) "https://vod.example.com/10-v$version.mp4" else null))
            }
            override fun getMvUrl(songId: Long, resolution: Int): Flow<Result<String?>> = flowOf(Result.success(null))
        }

        val vm = createViewModel(settings, userPrefs, controller, playerRepo)
        val collectJob = launch { vm.dynamicCoverUrl.collect {} }
        advanceUntilIdle()

        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        advanceUntilIdle()
        vm.toggleDynamicCover(true)
        settleSetting(settings, true)
        assertEquals("https://vod.example.com/10-v1.mp4", vm.dynamicCoverUrl.value)

        // 播放失败：当前地址立即撤下，缓存同步淘汰
        version = 2
        vm.onDynamicCoverPlaybackFailed("https://vod.example.com/10-v1.mp4")
        assertNull(vm.dynamicCoverUrl.value)

        controller.play(QueueItem(20L, "Song20", "Artist", ""))
        advanceUntilIdle()
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        advanceUntilIdle()
        assertEquals("https://vod.example.com/10-v2.mp4", vm.dynamicCoverUrl.value)
        assertEquals(listOf(10L, 20L, 10L), calls)

        // 与当前地址不符的失败回调不影响正在播放的视频
        vm.onDynamicCoverPlaybackFailed("https://vod.example.com/stale.mp4")
        assertEquals("https://vod.example.com/10-v2.mp4", vm.dynamicCoverUrl.value)

        collectJob.cancel()
    }

    @Test
    fun `切歌请求超过1500ms未返回先置空且连切重置超时`() = runTest(scheduler) {
        val settings = SettingsPreferences(PreferencesStores.get(File(tempDir, "settings_timeout.preferences_pb")))
        val userPrefs = UserPreferences(PreferencesStores.get(File(tempDir, "user_timeout.preferences_pb")))
        userPrefs.saveUserProfile(UserProfile(uid = 1001L, nickname = "Tester", avatarUrl = ""))
        withContext(Dispatchers.Default) { userPrefs.userProfile.first { it?.uid == 1001L } }

        val controller = FakeController()
        val deferred2 = CompletableDeferred<Result<String?>>()
        val deferred3 = CompletableDeferred<Result<String?>>()
        val deferred4 = CompletableDeferred<Result<String?>>()
        val calls40 = mutableListOf<Long>()
        val playerRepo = object : PlayerRepository {
            override fun getSongDetail(songId: Long): Flow<Result<Track>> = emptyFlow()
            override fun getSongDetails(songIds: List<Long>): Flow<Result<List<Track>>> = emptyFlow()
            override fun getSongWiki(songId: Long): Flow<Result<SongWikiData>> = emptyFlow()
            override fun getChorusStartTime(songId: Long): Flow<Result<Long?>> = flowOf(Result.success(null))
            override fun getDynamicCover(songId: Long): Flow<Result<String?>> = flow {
                when (songId) {
                    10L -> emit(Result.success("https://vod.example.com/10.mp4"))
                    20L -> emit(deferred2.await())
                    30L -> emit(deferred3.await())
                    40L -> {
                        calls40 += songId
                        emit(deferred4.await())
                    }
                    else -> emit(Result.success(null))
                }
            }
            override fun getMvUrl(songId: Long, resolution: Int): Flow<Result<String?>> = flowOf(Result.success(null))
        }

        val vm = createViewModel(settings, userPrefs, controller, playerRepo)
        advanceUntilIdle()
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        vm.toggleDynamicCover(true)
        settleSetting(settings, true)
        assertEquals("https://vod.example.com/10.mp4", vm.dynamicCoverUrl.value)

        // 切到歌曲 20，1499ms 内仍保留旧视频，满 1500ms 后置空
        controller.play(QueueItem(20L, "Song20", "Artist", ""))
        scheduler.runCurrent()
        assertEquals("https://vod.example.com/10.mp4", vm.dynamicCoverUrl.value)
        scheduler.advanceTimeBy(DYNAMIC_COVER_TIMEOUT_MS - 1L)
        scheduler.runCurrent()
        assertEquals("https://vod.example.com/10.mp4", vm.dynamicCoverUrl.value)
        scheduler.advanceTimeBy(1L)
        scheduler.runCurrent()
        assertNull(vm.dynamicCoverUrl.value)

        // 超时后新结果到达仍可正常恢复展示并写入缓存
        deferred2.complete(Result.success("https://vod.example.com/20.mp4"))
        advanceUntilIdle()
        assertEquals("https://vod.example.com/20.mp4", vm.dynamicCoverUrl.value)

        // 连切两首未缓存歌曲时取消上一首的超时计时，新歌重新按 1500ms 计时
        controller.play(QueueItem(30L, "Song30", "Artist", ""))
        scheduler.advanceTimeBy(1000L)
        scheduler.runCurrent()
        assertEquals("https://vod.example.com/20.mp4", vm.dynamicCoverUrl.value)

        controller.play(QueueItem(40L, "Song40", "Artist", ""))
        scheduler.advanceTimeBy(500L)
        scheduler.runCurrent()
        // 距 30 开始已 1500ms，但 40 仅过了 500ms，仍保留旧视频
        assertEquals("https://vod.example.com/20.mp4", vm.dynamicCoverUrl.value)
        scheduler.advanceTimeBy(DYNAMIC_COVER_TIMEOUT_MS - 500L)
        scheduler.runCurrent()
        assertNull(vm.dynamicCoverUrl.value)
        assertEquals(listOf(40L), calls40)
        deferred4.complete(Result.success(null))
        advanceUntilIdle()
    }

    @Test
    fun `账号切换与外部平台及开关关闭立即置空`() = runTest(scheduler) {
        val settings = SettingsPreferences(PreferencesStores.get(File(tempDir, "settings_guard.preferences_pb")))
        val userPrefs = UserPreferences(PreferencesStores.get(File(tempDir, "user_guard.preferences_pb")))
        userPrefs.saveUserProfile(UserProfile(uid = 1001L, nickname = "UserA", avatarUrl = ""))
        withContext(Dispatchers.Default) { userPrefs.userProfile.first { it?.uid == 1001L } }

        val controller = FakeController()
        val calls = mutableListOf<Long>()
        val playerRepo = object : PlayerRepository {
            override fun getSongDetail(songId: Long): Flow<Result<Track>> = emptyFlow()
            override fun getSongDetails(songIds: List<Long>): Flow<Result<List<Track>>> = emptyFlow()
            override fun getSongWiki(songId: Long): Flow<Result<SongWikiData>> = emptyFlow()
            override fun getChorusStartTime(songId: Long): Flow<Result<Long?>> = flowOf(Result.success(null))
            override fun getDynamicCover(songId: Long): Flow<Result<String?>> = flow {
                calls += songId
                emit(Result.success("https://vod.example.com/$songId.mp4"))
            }
            override fun getMvUrl(songId: Long, resolution: Int): Flow<Result<String?>> = flowOf(Result.success(null))
        }

        val vm = createViewModel(settings, userPrefs, controller, playerRepo)
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        vm.toggleDynamicCover(true)
        settleSetting(settings, true)
        assertEquals("https://vod.example.com/10.mp4", vm.dynamicCoverUrl.value)

        // 切到外部平台歌曲立即置空
        controller.play(
            QueueItem(
                songId = 20L,
                title = "QQSong",
                artist = "Artist",
                coverUrl = "",
                external = ExternalTrack(id = "qq20", name = "QQSong", artists = "Artist", platform = MusicPlatform.QQ)
            )
        )
        scheduler.runCurrent()
        assertNull(vm.dynamicCoverUrl.value)

        // 恢复网易歌曲后切换账号：立即置空并清空缓存
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        advanceUntilIdle()
        assertEquals("https://vod.example.com/10.mp4", vm.dynamicCoverUrl.value)
        userPrefs.saveUserProfile(UserProfile(uid = 2002L, nickname = "UserB", avatarUrl = ""))
        withContext(Dispatchers.Default) { userPrefs.userProfile.first { it?.uid == 2002L } }
        scheduler.runCurrent()
        // 新账号重新请求歌曲 10（说明缓存已清空），且未命中缓存不会保留旧账号结果
        advanceUntilIdle()
        assertEquals(listOf(10L, 10L), calls)

        // 请求阻塞时关闭开关也立即置空
        val pendingDeferred = CompletableDeferred<Result<String?>>()
        val slowRepo = object : PlayerRepository by playerRepo {
            override fun getDynamicCover(songId: Long): Flow<Result<String?>> = flow {
                if (songId == 99L) emit(pendingDeferred.await())
                else emit(Result.success("https://vod.example.com/$songId.mp4"))
            }
        }
        val vmSlow = createViewModel(settings, userPrefs, controller, slowRepo)
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        advanceUntilIdle()
        assertEquals("https://vod.example.com/10.mp4", vmSlow.dynamicCoverUrl.value)

        controller.play(QueueItem(99L, "Song99", "Artist", ""))
        scheduler.runCurrent()
        assertEquals("https://vod.example.com/10.mp4", vmSlow.dynamicCoverUrl.value)

        vmSlow.toggleDynamicCover(false)
        withContext(Dispatchers.Default) { settings.dynamicCoverEnabled.first { !it } }
        scheduler.runCurrent()
        assertNull(vmSlow.dynamicCoverUrl.value)
        pendingDeferred.complete(Result.success("https://vod.example.com/99.mp4"))
        advanceUntilIdle()
        assertNull(vmSlow.dynamicCoverUrl.value)
    }

    @Test
    fun `repository在mv为0时不请求mvUrl且非0时透传清晰度参数`() = runTest(scheduler) {
        val mvRequests = mutableListOf<MvUrlRequest>()
        var detailMvId = 0L
        val api = object : PlayerApi {
            override suspend fun getSongDetail(body: SongDetailRequest): SongDetailResponse =
                SongDetailResponse(code = 200, songs = listOf(Track(id = 100L, name = "Song", mv = detailMvId)))
            override suspend fun getSongWikiSummary(body: SongWikiSummaryRequest): SongWikiSummaryResponse = error("unused")
            override suspend fun getSongCreators(body: SongCreatorsRequest): SongCreatorsResponse = error("unused")
            override suspend fun getSongChorus(body: SongChorusRequest): SongChorusResponse = error("unused")
            override suspend fun getSongDynamicCover(body: SongDynamicCoverRequest): SongDynamicCoverResponse = error("unused")
            override suspend fun getMvUrl(body: MvUrlRequest): MvUrlResponse {
                mvRequests += body
                return MvUrlResponse(200, MvUrlData("  https://mv.example.com/${body.id}-${body.r}.mp4  "))
            }
        }
        val repo = PlayerRepositoryImpl(api)

        assertNull(repo.getMvUrl(100L, 720).first().getOrThrow())
        assertTrue(mvRequests.isEmpty())

        detailMvId = 5566L
        assertEquals(
            "https://mv.example.com/5566-1080.mp4",
            repo.getMvUrl(100L, 1080).first().getOrThrow()
        )
        assertEquals(listOf(MvUrlRequest(id = 5566L, r = 1080)), mvRequests)
    }

    @Test
    fun `MV开关开启但无MV时动态封面可独立回退且两路互不阻塞`() = runTest(scheduler) {
        val settings = SettingsPreferences(PreferencesStores.get(File(tempDir, "settings_mv_fallback.preferences_pb")))
        val userPrefs = UserPreferences(PreferencesStores.get(File(tempDir, "user_mv_fallback.preferences_pb")))
        userPrefs.saveUserProfile(UserProfile(uid = 1001L, nickname = "Tester", avatarUrl = ""))
        withContext(Dispatchers.Default) { userPrefs.userProfile.first { it?.uid == 1001L } }

        val controller = FakeController()
        val playerRepo = object : PlayerRepository {
            override fun getSongDetail(songId: Long): Flow<Result<Track>> = emptyFlow()
            override fun getSongDetails(songIds: List<Long>): Flow<Result<List<Track>>> = emptyFlow()
            override fun getSongWiki(songId: Long): Flow<Result<SongWikiData>> = emptyFlow()
            override fun getChorusStartTime(songId: Long): Flow<Result<Long?>> = flowOf(Result.success(null))
            override fun getDynamicCover(songId: Long): Flow<Result<String?>> = flowOf(
                Result.success("https://vod.example.com/dc-$songId.mp4")
            )
            override fun getMvUrl(songId: Long, resolution: Int): Flow<Result<String?>> = flowOf(
                Result.success(if (songId == 10L) "https://mv.example.com/10-$resolution.mp4" else null)
            )
        }

        val vm = createViewModel(settings, userPrefs, controller, playerRepo)
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        vm.toggleDynamicCover(true)
        vm.toggleMvBackground(true)
        withContext(Dispatchers.Default) {
            settings.dynamicCoverEnabled.first { it }
            settings.mvBackgroundEnabled.first { it }
        }
        advanceUntilIdle()

        // 有 MV 的曲目：MV 地址与动态封面各自就绪，UI 按 MV > 动态封面优先展示 MV
        assertEquals("https://mv.example.com/10-720.mp4", vm.mvUrl.value)
        assertEquals("https://vod.example.com/dc-10.mp4", vm.dynamicCoverUrl.value)

        // 切到无 MV 的曲目：mvUrl 置空，动态封面仍保持可用以回退
        controller.play(QueueItem(20L, "Song20", "Artist", ""))
        advanceUntilIdle()
        assertNull(vm.mvUrl.value)
        assertEquals("https://vod.example.com/dc-20.mp4", vm.dynamicCoverUrl.value)

        // 关闭动态封面开关后，只保留静态封面兜底
        vm.toggleDynamicCover(false)
        settleSetting(settings, false)
        assertNull(vm.dynamicCoverUrl.value)
    }

    @Test
    fun `MV清晰度改变后重新请求且按清晰度隔离缓存`() = runTest(scheduler) {
        val settings = SettingsPreferences(PreferencesStores.get(File(tempDir, "settings_mv_res.preferences_pb")))
        val userPrefs = UserPreferences(PreferencesStores.get(File(tempDir, "user_mv_res.preferences_pb")))
        userPrefs.saveUserProfile(UserProfile(uid = 1001L, nickname = "Tester", avatarUrl = ""))
        withContext(Dispatchers.Default) { userPrefs.userProfile.first { it?.uid == 1001L } }

        val controller = FakeController()
        val mvCalls = mutableListOf<Pair<Long, Int>>()
        val playerRepo = object : PlayerRepository {
            override fun getSongDetail(songId: Long): Flow<Result<Track>> = emptyFlow()
            override fun getSongDetails(songIds: List<Long>): Flow<Result<List<Track>>> = emptyFlow()
            override fun getSongWiki(songId: Long): Flow<Result<SongWikiData>> = emptyFlow()
            override fun getChorusStartTime(songId: Long): Flow<Result<Long?>> = flowOf(Result.success(null))
            override fun getDynamicCover(songId: Long): Flow<Result<String?>> = flowOf(Result.success(null))
            override fun getMvUrl(songId: Long, resolution: Int): Flow<Result<String?>> = flow {
                mvCalls += songId to resolution
                emit(Result.success("https://mv.example.com/$songId-$resolution.mp4"))
            }
        }

        val vm = createViewModel(settings, userPrefs, controller, playerRepo)
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        vm.toggleMvBackground(true)
        withContext(Dispatchers.Default) { settings.mvBackgroundEnabled.first { it } }
        advanceUntilIdle()

        assertEquals("https://mv.example.com/10-720.mp4", vm.mvUrl.value)
        assertEquals(listOf(10L to 720), mvCalls)

        // 切换到 1080 应重新请求
        settings.saveMvBackgroundResolution(1080)
        withContext(Dispatchers.Default) { settings.mvBackgroundResolution.first { it == 1080 } }
        advanceUntilIdle()
        assertEquals("https://mv.example.com/10-1080.mp4", vm.mvUrl.value)
        assertEquals(listOf(10L to 720, 10L to 1080), mvCalls)

        // 切回 720 命中缓存，不再发请求
        settings.saveMvBackgroundResolution(720)
        withContext(Dispatchers.Default) { settings.mvBackgroundResolution.first { it == 720 } }
        advanceUntilIdle()
        assertEquals("https://mv.example.com/10-720.mp4", vm.mvUrl.value)
        assertEquals(listOf(10L to 720, 10L to 1080), mvCalls)
    }

    @Test
    fun `MV播放失败时淘汰缓存并在切回时重新请求`() = runTest(scheduler) {
        val settings = SettingsPreferences(PreferencesStores.get(File(tempDir, "settings_mv_fail.preferences_pb")))
        val userPrefs = UserPreferences(PreferencesStores.get(File(tempDir, "user_mv_fail.preferences_pb")))
        userPrefs.saveUserProfile(UserProfile(uid = 1001L, nickname = "Tester", avatarUrl = ""))
        withContext(Dispatchers.Default) { userPrefs.userProfile.first { it?.uid == 1001L } }

        val controller = FakeController()
        val mvCalls = mutableListOf<Long>()
        var version = 1
        val playerRepo = object : PlayerRepository {
            override fun getSongDetail(songId: Long): Flow<Result<Track>> = emptyFlow()
            override fun getSongDetails(songIds: List<Long>): Flow<Result<List<Track>>> = emptyFlow()
            override fun getSongWiki(songId: Long): Flow<Result<SongWikiData>> = emptyFlow()
            override fun getChorusStartTime(songId: Long): Flow<Result<Long?>> = flowOf(Result.success(null))
            override fun getDynamicCover(songId: Long): Flow<Result<String?>> = flowOf(Result.success(null))
            override fun getMvUrl(songId: Long, resolution: Int): Flow<Result<String?>> = flow {
                mvCalls += songId
                emit(Result.success(if (songId == 10L) "https://mv.example.com/10-v$version.mp4" else null))
            }
        }

        val vm = createViewModel(settings, userPrefs, controller, playerRepo)
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        vm.toggleMvBackground(true)
        withContext(Dispatchers.Default) { settings.mvBackgroundEnabled.first { it } }
        advanceUntilIdle()
        assertEquals("https://mv.example.com/10-v1.mp4", vm.mvUrl.value)

        version = 2
        vm.onMvPlaybackFailed("https://mv.example.com/10-v1.mp4")
        assertNull(vm.mvUrl.value)

        controller.play(QueueItem(20L, "Song20", "Artist", ""))
        advanceUntilIdle()
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        advanceUntilIdle()
        assertEquals("https://mv.example.com/10-v2.mp4", vm.mvUrl.value)
        assertEquals(listOf(10L, 20L, 10L), mvCalls)
    }

    @Test
    fun `视频缓存键生成规则与ViewModel状态随地址与失败淘汰同步`() = runTest(scheduler) {
        assertEquals("mv_10_720", mvVideoCacheKey(10L, 720))
        assertEquals("mv_10_1080", mvVideoCacheKey(10L, 1080))
        assertNull(mvVideoCacheKey(0L, 720))
        assertEquals("dcover_10", dynamicCoverCacheKey(10L))
        assertNull(dynamicCoverCacheKey(-1L))

        val settings = SettingsPreferences(PreferencesStores.get(File(tempDir, "settings_cache_key.preferences_pb")))
        val userPrefs = UserPreferences(PreferencesStores.get(File(tempDir, "user_cache_key.preferences_pb")))
        userPrefs.saveUserProfile(UserProfile(uid = 1001L, nickname = "Tester", avatarUrl = ""))
        withContext(Dispatchers.Default) { userPrefs.userProfile.first { it?.uid == 1001L } }

        val controller = FakeController()
        val playerRepo = object : PlayerRepository {
            override fun getSongDetail(songId: Long): Flow<Result<Track>> = emptyFlow()
            override fun getSongDetails(songIds: List<Long>): Flow<Result<List<Track>>> = emptyFlow()
            override fun getSongWiki(songId: Long): Flow<Result<SongWikiData>> = emptyFlow()
            override fun getChorusStartTime(songId: Long): Flow<Result<Long?>> = flowOf(Result.success(null))
            override fun getDynamicCover(songId: Long): Flow<Result<String?>> = flowOf(
                Result.success("https://vod.example.com/dc-$songId.mp4")
            )
            override fun getMvUrl(songId: Long, resolution: Int): Flow<Result<String?>> = flowOf(
                Result.success("https://mv.example.com/mv-$songId-$resolution.mp4")
            )
        }

        val vm = createViewModel(settings, userPrefs, controller, playerRepo)
        controller.play(QueueItem(10L, "Song10", "Artist", ""))
        vm.toggleDynamicCover(true)
        vm.toggleMvBackground(true)
        withContext(Dispatchers.Default) {
            settings.dynamicCoverEnabled.first { it }
            settings.mvBackgroundEnabled.first { it }
        }
        advanceUntilIdle()

        assertEquals("dcover_10", vm.dynamicCoverCacheKey.value)
        assertEquals("mv_10_720", vm.mvCacheKey.value)

        vm.onDynamicCoverPlaybackFailed("https://vod.example.com/dc-10.mp4")
        assertNull(vm.dynamicCoverCacheKey.value)

        vm.onMvPlaybackFailed("https://mv.example.com/mv-10-720.mp4")
        assertNull(vm.mvCacheKey.value)
    }

    @Test
    fun `MV进度同步纯函数覆盖片头偏移短MV超限回退与边界裁剪`() {
        // 有片头（0 <= diff <= 20s）：偏移等于 diff
        val introPlan = computeMvSyncPlan(mvDurationMs = 212_000L, songDurationMs = 200_000L, songPositionMs = 30_000L)
        assertTrue(introPlan.shouldSync)
        assertEquals(12_000L, introPlan.offsetMs)
        assertEquals(42_000L, introPlan.targetPositionMs)

        // MV 比歌短（-20s <= diff < 0）：偏移为 0，末尾裁剪到 MV 时长
        val shorterPlan = computeMvSyncPlan(mvDurationMs = 185_000L, songDurationMs = 200_000L, songPositionMs = 190_000L)
        assertTrue(shorterPlan.shouldSync)
        assertEquals(0L, shorterPlan.offsetMs)
        assertEquals(185_000L, shorterPlan.targetPositionMs)

        // |diff| > 20s 退回循环
        assertFalse(computeMvSyncPlan(mvDurationMs = 220_001L, songDurationMs = 200_000L, songPositionMs = 10_000L).shouldSync)
        assertFalse(computeMvSyncPlan(mvDurationMs = 179_999L, songDurationMs = 200_000L, songPositionMs = 10_000L).shouldSync)

        // 时长未知退回循环
        assertFalse(computeMvSyncPlan(mvDurationMs = 0L, songDurationMs = 200_000L, songPositionMs = 10_000L).shouldSync)
        assertFalse(computeMvSyncPlan(mvDurationMs = -1L, songDurationMs = 200_000L, songPositionMs = 10_000L).shouldSync)
        assertFalse(computeMvSyncPlan(mvDurationMs = 200_000L, songDurationMs = 0L, songPositionMs = 10_000L).shouldSync)

        // 负位置裁剪到 0
        val clampedLow = computeMvSyncPlan(mvDurationMs = 200_000L, songDurationMs = 200_000L, songPositionMs = -500L)
        assertTrue(clampedLow.shouldSync)
        assertEquals(0L, clampedLow.targetPositionMs)

        // 校对动作：微调与大偏差 seek
        assertEquals(MvSyncAction.SetSpeed(MV_SYNC_SPEED_FAST), resolveMvSyncAction(10_000L, 10_500L, MV_SYNC_SPEED_NORMAL))
        assertEquals(MvSyncAction.SetSpeed(MV_SYNC_SPEED_SLOW), resolveMvSyncAction(10_500L, 10_000L, MV_SYNC_SPEED_NORMAL))
        assertEquals(MvSyncAction.SetSpeed(MV_SYNC_SPEED_NORMAL), resolveMvSyncAction(10_050L, 10_000L, MV_SYNC_SPEED_FAST))
        assertEquals(MvSyncAction.SeekTo(25_000L), resolveMvSyncAction(10_000L, 25_000L, MV_SYNC_SPEED_NORMAL))

        // cacheKey 归属判断
        assertTrue(mvCacheKeyMatchesSong("mv_10_720", 10L))
        assertFalse(mvCacheKeyMatchesSong("mv_100_720", 10L))
        assertFalse(mvCacheKeyMatchesSong(null, 10L))
    }

    // DataStore 在真实线程落盘，需先等写入可见再推进测试调度器
    private suspend fun TestScope.settleSetting(settings: SettingsPreferences, enabled: Boolean) {
        withContext(Dispatchers.Default) { settings.dynamicCoverEnabled.first { it == enabled } }
        advanceUntilIdle()
    }

    private fun createViewModel(
        settings: SettingsPreferences,
        userPrefs: UserPreferences,
        controller: PlaybackController,
        playerRepo: PlayerRepository
    ): PlayerViewModel {
        val likeRepo = FakeSongLikeRepository()
        val resourceProvider = testResourceProvider
        val playbackRepo = unsupportedProxy<PlaybackRepository>()
        val playlistRepo = FakePlaylistRepository()
        val externalStore = PlaylistExternalTrackStore(PreferencesStores.get(File(tempDir, "ext.preferences_pb")))
        val collectDelegate = SongCollectDelegate(
            userPlaylistRepository = FakeUserPlaylistRepository(),
            playlistRepository = playlistRepo,
            songLikeRepository = likeRepo,
            createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                FakeCreateRepository(),
                playlistRepo,
                PlaylistMutationBus()
            ),
            userPreferences = userPrefs,
            resourceProvider = resourceProvider,
            externalStore = externalStore,
            externalSongLikes = ExternalSongLikes(externalStore, userPrefs) { emptyList() },
            settingsPreferences = settings
        )
        val lyricsResolver = LyricsResolver(
            playbackRepository = playbackRepo,
            readLocalLyrics = { null },
            localUriOf = { null },
            processingDispatcher = testDispatcher
        )
        val podcastPlayer = PodcastPlayerController(
            scope = CoroutineScope(testDispatcher),
            repository = unsupportedProxy<PodcastRepository>(),
            userPreferences = userPrefs,
            playbackController = controller,
            resourceProvider = resourceProvider
        )
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T = PlayerViewModel(
                loadLikedSongIdsUseCase = LoadLikedSongIdsUseCase(userPrefs, likeRepo),
                networkStateProvider = NetworkStateProvider { true },
                playerRepository = playerRepo,
                playbackRepository = playbackRepo,
                artistRepository = unsupportedProxy<ArtistRepository>(),
                commentRepository = unsupportedProxy<CommentRepository>(),
                songLikeRepository = likeRepo,
                songCollectDelegate = collectDelegate,
                playerManager = controller,
                userPreferences = userPrefs,
                settingsPreferences = settings,
                resourceProvider = resourceProvider,
                songDownloadManager = unsupportedProxy<SongDownloader>(),
                lyricsResolver = lyricsResolver,
                podcastPlayer = podcastPlayer,
                qqSongIdResolver = QQSongIdResolver(null)
            ) as T
        }
        return ViewModelProvider.create(vmStore, factory)["vm_${vmSeq++}", PlayerViewModel::class]
    }

    private class FakeController : PlaybackController {
        private val _isPlaying = MutableStateFlow(false)
        private val _playWhenReady = MutableStateFlow(false)
        private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
        private val _currentPosition = MutableStateFlow(0L)
        private val _duration = MutableStateFlow(0L)
        private val _sleepTimer = MutableStateFlow(0L)
        private val _playContext = MutableStateFlow<String?>(null)
        private val _playSource = MutableStateFlow<PlaySource?>(null)
        private val _currentIndex = MutableStateFlow(0)
        private val _playMode = MutableStateFlow(PlayMode.LIST_LOOP)
        private val _queue = MutableStateFlow<List<QueueItem>>(emptyList())
        private val _currentItem = MutableStateFlow<QueueItem?>(null)

        override val isPlaying: StateFlow<Boolean> = _isPlaying
        override val playWhenReady: StateFlow<Boolean> = _playWhenReady
        override val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying
        override val currentPosition: StateFlow<Long> = _currentPosition
        override val duration: StateFlow<Long> = _duration
        override val sleepTimerRemaining: StateFlow<Long> = _sleepTimer
        override val playContext: StateFlow<String?> = _playContext
        override val playSource: StateFlow<PlaySource?> = _playSource
        override val currentIndex: StateFlow<Int> = _currentIndex
        override val playMode: StateFlow<PlayMode> = _playMode
        override val queue: StateFlow<List<QueueItem>> = _queue
        override val currentQueueItem: StateFlow<QueueItem?> = _currentItem
        override val previousQueueItem: StateFlow<QueueItem?> = MutableStateFlow(null)
        override val nextQueueItem: StateFlow<QueueItem?> = MutableStateFlow(null)

        fun play(item: QueueItem, context: String? = null) {
            _playContext.value = context
            _queue.value = listOf(item)
            _currentItem.value = item
            _nowPlaying.value = NowPlaying(
                mediaId = item.songId.toString(),
                title = item.title,
                artist = item.artist,
                artworkUri = item.coverUrl
            )
        }

        override suspend fun initController() = Unit
        override fun playQueue(items: List<QueueItem>, startIndex: Int, playContext: String?, source: PlaySource?, startPositionMs: Long) = Unit
        override fun playAudio(songId: Long, url: String, title: String, artist: String, coverUrl: String, startPosition: Long, playContext: String?) = Unit
        override fun addToPlayNext(items: List<QueueItem>) = Unit
        override fun appendToQueue(items: List<QueueItem>) = Unit
        override fun extendQueue(source: PlaySource, items: List<QueueItem>) = Unit
        override fun playNext() = Unit
        override fun playPrevious() = Unit
        override fun skipToPrevious() = Unit
        override fun playAtIndex(index: Int) = Unit
        override fun removeFromQueue(index: Int) = Unit
        override fun moveInQueue(from: Int, to: Int) = Unit
        override fun clearQueue() = Unit
        override fun stopAndClearQueue() = Unit
        override fun toggleShuffle() = Unit
        override fun toggleRepeat() = Unit
        override fun rotatePlayMode() = Unit
        override fun pause() = Unit
        override fun resume() = Unit
        override fun togglePlayPause() = Unit
        override fun seekTo(positionMs: Long) = Unit
        override fun reloadCurrentTrack() = Unit
        override fun setSleepTimer(minutes: Int) = Unit
        override fun setPositionUpdateInterval(intervalMs: Long) = Unit
        override fun cancelPendingSkip(): Boolean = false
        override fun disableRoaming() = Unit
        override fun disableIntelligence() = Unit
        override fun startPersonalFm(items: List<QueueItem>) = Unit
        override fun disablePersonalFm() = Unit
        override fun trashCurrentFmSong() = Unit
        override fun switchPersonalFmMode(mode: PersonalFmMode) = Unit
    }

    private inline fun <reified T : Any> unsupportedProxy(): T = Proxy.newProxyInstance(
        T::class.java.classLoader,
        arrayOf(T::class.java)
    ) { _, method, _ ->
        when {
            method.returnType == Flow::class.java -> emptyFlow<Any>()
            method.returnType == StateFlow::class.java -> MutableStateFlow<Any?>(null)
            method.returnType == Void.TYPE -> Unit
            else -> throw UnsupportedOperationException("unused ${method.name}")
        }
    } as T
}
