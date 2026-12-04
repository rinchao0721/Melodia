package com.lin0721.linmusic.core.librarystore

import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.cache.FakeOnlineState
import com.lin0721.linmusic.core.cache.testMetadataCache
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.PlatformCloudRepository
import com.lin0721.linmusic.core.platform.repository.PlatformCloudRouter
import com.lin0721.linmusic.core.platform.repository.UnifiedCloudPage
import com.lin0721.linmusic.core.platform.repository.UnifiedCloudQuota
import com.lin0721.linmusic.core.platform.repository.UnifiedCloudTrack
import com.lin0721.linmusic.core.preferences.PreferencesStores
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.cloud.data.CloudPage
import com.lin0721.linmusic.feature.cloud.data.CloudRepository
import com.lin0721.linmusic.feature.cloud.domain.CloudQuota
import com.lin0721.linmusic.feature.cloud.domain.CloudSong
import com.lin0721.linmusic.feature.cloud.ui.PlatformCloudStateHolder
import com.lin0721.linmusic.feature.cloud.ui.PlatformCloudUiState
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import com.lin0721.linmusic.feature.podcast.ui.testResourceProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class CloudStoreTest {

    private lateinit var dir: File
    private lateinit var storeScope: CoroutineScope
    private val testDispatcher = UnconfinedTestDispatcher()
    private var nowMs = 1_000_000L
    private var uid = 1L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        dir = Files.createTempDirectory("melodia-cloud-store-test").toFile()
        storeScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun tearDown() {
        storeScope.cancel()
        dir.deleteRecursively()
        Dispatchers.resetMain()
    }

    private suspend fun <T> waitUntil(timeoutMs: Long = 3_000L, condition: () -> T?): T =
        withTimeout(timeoutMs) {
            while (true) {
                condition()?.let { return@withTimeout it }
                delay(10)
            }
            @Suppress("UNREACHABLE_CODE")
            error("unreachable")
        }

    private fun neteaseSong(id: Long, size: Long = 1000L) = CloudSong(
        songId = id,
        name = "Cloud $id",
        artist = "Artist $id",
        album = "Album",
        bitrate = 320,
        fileSizeBytes = size,
        fileSizeText = "1MB",
        addedAtText = "2026-01-01",
        coverUrl = null,
        isUnmatched = false,
        playSongId = id
    )

    private fun kugouTrack(id: String, size: Long = 2000L) = UnifiedCloudTrack(
        track = UnifiedTrack(id = TrackId(MusicPlatform.KUGOU, id), name = "Kugou $id"),
        fileSizeBytes = size,
        deleteKey = "$id:0"
    )

    private class FakeCloudRepo : CloudRepository {
        var pageHandler: suspend (Int, Int) -> Result<CloudPage> = { _, _ ->
            Result.success(CloudPage(emptyList(), CloudQuota(0, 100, 0), false))
        }
        var deleteHandler: suspend (Long) -> Result<Unit> = { Result.success(Unit) }

        override fun getCloudSongs(limit: Int, offset: Int): Flow<Result<CloudPage>> =
            flow { emit(pageHandler(limit, offset)) }

        override fun deleteCloudSong(songId: Long): Flow<Result<Unit>> =
            flow { emit(deleteHandler(songId)) }

        override fun matchCloudSong(userId: Long, songId: Long, adjustSongId: Long): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))
    }

    private class FakeKugouCloudRepo : PlatformCloudRepository {
        var pageHandler: suspend (Int, Int) -> Result<UnifiedCloudPage> = { _, _ ->
            Result.success(UnifiedCloudPage(MusicPlatform.KUGOU))
        }
        var deleteHandler: suspend (List<UnifiedCloudTrack>) -> Result<Unit> = { Result.success(Unit) }

        override fun getCloudTracks(platform: MusicPlatform, page: Int, pageSize: Int): Flow<Result<UnifiedCloudPage>> =
            flow { emit(pageHandler(page, pageSize)) }

        override fun deleteCloudTracks(platform: MusicPlatform, tracks: List<UnifiedCloudTrack>): Flow<Result<Unit>> =
            flow { emit(deleteHandler(tracks)) }
    }

    @Test
    fun `再次进入不出现 Loading，过期后台刷新且增量合并保持引用`() = runBlocking {
        val repo = FakeCloudRepo()
        val s1 = neteaseSong(1L)
        val s2 = neteaseSong(2L)
        val round2Gate = CompletableDeferred<Unit>()
        val round = AtomicInteger(0)
        repo.pageHandler = { _, _ ->
            val n = round.incrementAndGet()
            if (n == 1) {
                Result.success(CloudPage(listOf(s1, s2), CloudQuota(2000L, 10000L, 2), false))
            } else {
                round2Gate.await()
                Result.success(
                    CloudPage(
                        listOf(neteaseSong(3L), neteaseSong(1L), neteaseSong(2L)),
                        CloudQuota(3000L, 10000L, 3),
                        false
                    )
                )
            }
        }

        val store = CloudStore(
            cloudRepository = repo,
            metadataCache = testMetadataCache(dir) { uid },
            onlineState = FakeOnlineState(true),
            ttlMs = LibraryStoreDefaults.LIBRARY_LIST_TTL_MS,
            diskWriteDebounceMs = 0L,
            nowMs = { nowMs },
            scope = storeScope
        )
        val key = CloudStoreKey(MusicPlatform.NETEASE, "netease:1")
        val flow = store.observe(key)
        waitUntil { flow.value.data?.takeIf { it.neteaseSongs.size == 2 } }
        val cachedS1 = flow.value.data!!.neteaseSongs[0]
        val cachedS2 = flow.value.data!!.neteaseSongs[1]

        // 超过 TTL 再次观察：立即可见缓存（不回退为 null），后台刷新中
        nowMs += LibraryStoreDefaults.LIBRARY_LIST_TTL_MS + 1L
        val reObserve = store.observe(key)
        assertEquals(2, reObserve.value.data?.neteaseSongs?.size)
        waitUntil { if (reObserve.value.isRefreshing) Unit else null }
        assertEquals(2, reObserve.value.data?.neteaseSongs?.size)

        round2Gate.complete(Unit)
        waitUntil { reObserve.value.data?.takeIf { it.neteaseSongs.size == 3 && !reObserve.value.isRefreshing } }
        val updated = reObserve.value.data!!.neteaseSongs
        assertEquals(listOf(3L, 1L, 2L), updated.map { it.songId })
        assertSame(cachedS1, updated[1])
        assertSame(cachedS2, updated[2])
    }

    @Test
    fun `删除乐观更新与失败回滚`() = runBlocking {
        val repo = FakeCloudRepo()
        val s1 = neteaseSong(10L, size = 400L)
        val s2 = neteaseSong(20L, size = 600L)
        repo.pageHandler = { _, _ ->
            Result.success(CloudPage(listOf(s1, s2), CloudQuota(1000L, 10000L, 2), false))
        }
        val deleteGate = CompletableDeferred<Result<Unit>>()
        repo.deleteHandler = { deleteGate.await() }

        val store = CloudStore(
            cloudRepository = repo,
            metadataCache = testMetadataCache(dir) { uid },
            onlineState = FakeOnlineState(true),
            diskWriteDebounceMs = 0L,
            nowMs = { nowMs },
            scope = storeScope
        )
        val key = CloudStoreKey(MusicPlatform.NETEASE, "netease:1")
        val flow = store.observe(key)
        waitUntil { flow.value.data?.takeIf { it.neteaseSongs.size == 2 } }

        val deleteJob = storeScope.launch {
            store.deleteNeteaseSongs("netease:1", listOf(s1)) { deleteGate.await() }
        }
        // 乐观移除后立即可见仅剩 s2，配额同步扣减
        waitUntil { flow.value.data?.takeIf { it.neteaseSongs.size == 1 } }
        assertEquals(listOf(20L), flow.value.data!!.neteaseSongs.map { it.songId })
        assertEquals(600L, flow.value.data!!.neteaseQuota!!.usedBytes)

        // 远端失败后自动回滚
        deleteGate.complete(Result.failure(RuntimeException("network error")))
        deleteJob.join()
        waitUntil { flow.value.data?.takeIf { it.neteaseSongs.size == 2 } }
        assertEquals(listOf(10L, 20L), flow.value.data!!.neteaseSongs.map { it.songId })
        assertEquals(1000L, flow.value.data!!.neteaseQuota!!.usedBytes)
    }

    @Test
    fun `上传后标脏触发刷新更新列表`() = runBlocking {
        val repo = FakeCloudRepo()
        val round = AtomicInteger(0)
        repo.pageHandler = { _, _ ->
            val n = round.incrementAndGet()
            val songs = if (n == 1) listOf(neteaseSong(1L)) else listOf(neteaseSong(99L), neteaseSong(1L))
            Result.success(CloudPage(songs, CloudQuota(1000L * songs.size, 10000L, songs.size), false))
        }
        val store = CloudStore(
            cloudRepository = repo,
            metadataCache = testMetadataCache(dir) { uid },
            onlineState = FakeOnlineState(true),
            diskWriteDebounceMs = 0L,
            nowMs = { nowMs },
            scope = storeScope
        )
        val key = CloudStoreKey(MusicPlatform.NETEASE, "netease:1")
        val flow = store.observe(key)
        val job = storeScope.launch(start = CoroutineStart.UNDISPATCHED) { flow.collect {} }
        waitUntil { flow.value.data?.takeIf { it.neteaseSongs.size == 1 } }

        store.markNeteaseDirty("netease:1")
        waitUntil { flow.value.data?.takeIf { it.neteaseSongs.map { s -> s.songId } == listOf(99L, 1L) } }
        job.cancel()
    }

    @Test
    fun `切换账号清空内存缓存并重新加载`() = runBlocking {
        val prefs = UserPreferences(PreferencesStores.get(File(dir, "user.preferences_pb")))
        prefs.upsertPlatformAccount(
            StoredAccount(uid = 100L, nickname = "A", platform = MusicPlatform.NETEASE),
            activate = true
        )
        val coordinator = LibraryStoreCoordinator(userPreferences = prefs, scope = storeScope)
        delay(100)
        val repo = FakeCloudRepo()
        val calls = AtomicInteger(0)
        repo.pageHandler = { _, _ ->
            val n = calls.incrementAndGet()
            Result.success(CloudPage(listOf(neteaseSong(n.toLong())), CloudQuota(1000L, 10000L, 1), false))
        }
        val store = CloudStore(
            cloudRepository = repo,
            onlineState = FakeOnlineState(true),
            nowMs = { nowMs },
            scope = storeScope,
            coordinator = coordinator
        )

        val key = CloudStoreKey(MusicPlatform.NETEASE, "netease:100")
        val flow = store.observe(key)
        val collectJob = storeScope.launch(start = CoroutineStart.UNDISPATCHED) { flow.collect {} }
        waitUntil { flow.value.data?.takeIf { it.neteaseSongs.firstOrNull()?.songId == 1L } }

        // 切换账号触发 Coordinator.clearAll()，内存清空并重新拉取
        uid = 200L
        prefs.upsertPlatformAccount(
            StoredAccount(uid = 200L, nickname = "B", platform = MusicPlatform.NETEASE),
            activate = true
        )
        waitUntil { flow.value.data?.takeIf { it.neteaseSongs.firstOrNull()?.songId == 2L } }
        collectJob.cancel()
        coordinator.close()
    }

    @Test
    fun `PlatformCloudStateHolder 接入 CloudStore 再次进入不出现 Loading 且删除失败回滚`() = runBlocking {
        val prefs = UserPreferences(InMemoryPreferencesStore())
        prefs.upsertPlatformAccount(
            StoredAccount(uid = 1L, platformUid = "k1", nickname = "KG", platform = MusicPlatform.KUGOU),
            activate = true
        )
        val settings = SettingsPreferences(InMemoryPreferencesStore())
        val kugouRepo = FakeKugouCloudRepo()
        val t1 = kugouTrack("a", 500L)
        val t2 = kugouTrack("b", 500L)
        kugouRepo.pageHandler = { _, _ ->
            Result.success(UnifiedCloudPage(MusicPlatform.KUGOU, listOf(t1, t2), UnifiedCloudQuota(1000L, 5000L, 2)))
        }
        val deleteGate = CompletableDeferred<Result<Unit>>()
        kugouRepo.deleteHandler = { deleteGate.await() }
        val router = PlatformCloudRouter(
            netease = FakeKugouCloudRepo(),
            kugou = kugouRepo
        )
        val store = CloudStore(
            platformCloudRouter = router,
            onlineState = FakeOnlineState(true),
            ttlMs = LibraryStoreDefaults.LIBRARY_LIST_TTL_MS,
            nowMs = { nowMs },
            scope = storeScope
        )

        val holder1 = PlatformCloudStateHolder(
            cloudRouter = router,
            settingsPreferences = settings,
            resourceProvider = testResourceProvider,
            scope = storeScope,
            cloudStore = store,
            userPreferences = prefs
        )
        holder1.selectPlatform(MusicPlatform.KUGOU)
        waitUntil { (holder1.uiState.value as? PlatformCloudUiState.Success)?.takeIf { it.tracks.size == 2 } }

        // 新建 holder2 模拟再次进入页面：直接显示缓存，不出现 Loading
        val holder2 = PlatformCloudStateHolder(
            cloudRouter = router,
            settingsPreferences = settings,
            resourceProvider = testResourceProvider,
            scope = storeScope,
            cloudStore = store,
            userPreferences = prefs
        )
        holder2.selectPlatform(MusicPlatform.KUGOU)
        val s2 = waitUntil { holder2.uiState.value as? PlatformCloudUiState.Success }
        assertFalse(s2 is PlatformCloudUiState.Loading)
        assertEquals(2, s2.tracks.size)

        // 删除乐观移除 + 失败回滚
        holder2.delete(listOf(t1))
        waitUntil { (holder2.uiState.value as? PlatformCloudUiState.Success)?.takeIf { it.tracks.size == 1 } }
        deleteGate.complete(Result.failure(RuntimeException("fail")))
        waitUntil { (holder2.uiState.value as? PlatformCloudUiState.Success)?.takeIf { it.tracks.size == 2 && !it.isDeleting } }
        assertTrue(holder2.uiState.value is PlatformCloudUiState.Success)
    }
}
