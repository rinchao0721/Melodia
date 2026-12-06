package com.lin0721.linmusic.core.librarystore

import androidx.lifecycle.ViewModelStore
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.cache.FakeOnlineState
import com.lin0721.linmusic.core.cache.testMetadataCache
import com.lin0721.linmusic.core.model.Album
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.preferences.PreferencesStores
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.podcast.ui.FakePlaybackController
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import com.lin0721.linmusic.feature.podcast.ui.testResourceProvider
import com.lin0721.linmusic.feature.recent.data.RecentRepository
import com.lin0721.linmusic.feature.recent.domain.RecentAlbum
import com.lin0721.linmusic.feature.recent.domain.RecentPlaylist
import com.lin0721.linmusic.feature.recent.domain.RecentSong
import com.lin0721.linmusic.feature.recent.ui.RecentPlayUiState
import com.lin0721.linmusic.feature.recent.ui.RecentPlayViewModel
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
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class RecentStoreTest {

    private lateinit var dir: File
    private lateinit var storeScope: CoroutineScope
    private val testDispatcher = UnconfinedTestDispatcher()
    private val vmStores = mutableListOf<ViewModelStore>()
    private var nowMs = 1_000_000L
    private var uid = 1L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        dir = Files.createTempDirectory("melodia-recent-store-test").toFile()
        storeScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun tearDown() {
        vmStores.forEach { it.clear() }
        vmStores.clear()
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

    private fun recentSong(id: Long, playTime: Long = 1000L) = RecentSong(
        track = Track(
            id = id,
            name = "Song $id",
            ar = listOf(Artist(id = 1L, name = "Artist")),
            al = Album(id = 2L, name = "Album")
        ),
        playTime = playTime,
        playedAtText = "12:00"
    )

    private fun recentPlaylist(id: Long, playTime: Long = 1000L) = RecentPlaylist(
        id = id,
        name = "Playlist $id",
        coverUrl = "",
        creatorName = "Creator",
        playTime = playTime,
        playedAtText = "12:00"
    )

    private fun recentAlbum(id: Long, playTime: Long = 1000L) = RecentAlbum(
        id = id,
        name = "Album $id",
        coverUrl = "",
        artistName = "Artist",
        playTime = playTime,
        playedAtText = "12:00"
    )

    private class FakeRecentRepo : RecentRepository {
        var songsHandler: suspend () -> Result<List<RecentSong>> = { Result.success(emptyList()) }
        var playlistsHandler: suspend () -> Result<List<RecentPlaylist>> = { Result.success(emptyList()) }
        var albumsHandler: suspend () -> Result<List<RecentAlbum>> = { Result.success(emptyList()) }

        override fun getRecentSongs(): Flow<Result<List<RecentSong>>> = flow { emit(songsHandler()) }
        override fun getRecentPlaylists(): Flow<Result<List<RecentPlaylist>>> = flow { emit(playlistsHandler()) }
        override fun getRecentAlbums(): Flow<Result<List<RecentAlbum>>> = flow { emit(albumsHandler()) }
    }

    @Test
    fun `再次进入不出现 Loading 且增量合并保持引用`() = runBlocking {
        val repo = FakeRecentRepo()
        val round = AtomicInteger(0)
        val round2Gate = CompletableDeferred<Unit>()
        repo.songsHandler = {
            if (round.incrementAndGet() == 1) {
                Result.success(listOf(recentSong(1L), recentSong(2L)))
            } else {
                round2Gate.await()
                Result.success(listOf(recentSong(3L), recentSong(1L), recentSong(2L)))
            }
        }
        repo.playlistsHandler = { Result.success(listOf(recentPlaylist(10L))) }
        repo.albumsHandler = { Result.success(listOf(recentAlbum(100L))) }

        val prefs = UserPreferences(InMemoryPreferencesStore())
        prefs.upsertPlatformAccount(
            StoredAccount(uid = 1L, nickname = "U1", platform = MusicPlatform.NETEASE),
            activate = true
        )
        val store = RecentStore(
            recentRepository = repo,
            userPreferences = prefs,
            metadataCache = testMetadataCache(dir) { uid },
            onlineState = FakeOnlineState(true),
            ttlMs = LibraryStoreDefaults.LIBRARY_LIST_TTL_MS,
            diskWriteDebounceMs = 0L,
            nowMs = { nowMs },
            scope = storeScope
        )

        val vm1 = RecentPlayViewModel(
            recentRepository = repo,
            playerManager = FakePlaybackController(),
            resourceProvider = testResourceProvider,
            userPreferences = prefs,
            recentStore = store
        )
        val s1 = waitUntil { vm1.uiState.value as? RecentPlayUiState.Success }
        assertEquals(2, s1.songs.size)
        val cachedSong1 = s1.songs[0]
        val cachedSong2 = s1.songs[1]
        val cachedPl = s1.playlists[0]
        val cachedAl = s1.albums[0]

        // 超过 TTL 后新建 VM 模拟再次进入：直接命中缓存，不出现 Loading
        nowMs += LibraryStoreDefaults.LIBRARY_LIST_TTL_MS + 1L
        val vm2 = RecentPlayViewModel(
            recentRepository = repo,
            playerManager = FakePlaybackController(),
            resourceProvider = testResourceProvider,
            userPreferences = prefs,
            recentStore = store
        )
        val initialVm2 = waitUntil { vm2.uiState.value as? RecentPlayUiState.Success }
        assertFalse(initialVm2 is RecentPlayUiState.Loading)
        assertEquals(2, initialVm2.songs.size)

        round2Gate.complete(Unit)
        val updatedVm2 = waitUntil {
            (vm2.uiState.value as? RecentPlayUiState.Success)?.takeIf { it.songs.size == 3 }
        }
        assertEquals(listOf(3L, 1L, 2L), updatedVm2.songs.map { it.track.id })
        assertSame(cachedSong1, updatedVm2.songs[1])
        assertSame(cachedSong2, updatedVm2.songs[2])
        assertSame(cachedPl, updatedVm2.playlists[0])
        assertSame(cachedAl, updatedVm2.albums[0])
    }

    @Test
    fun `播放后歌单本地插到最前且歌曲上报标脏刷新`() = runBlocking {
        val repo = FakeRecentRepo()
        val round = AtomicInteger(0)
        repo.songsHandler = {
            if (round.incrementAndGet() == 1) {
                Result.success(listOf(recentSong(1L)))
            } else {
                Result.success(listOf(recentSong(2L), recentSong(1L)))
            }
        }
        repo.playlistsHandler = { Result.success(listOf(recentPlaylist(10L), recentPlaylist(20L))) }

        val store = RecentStore(
            recentRepository = repo,
            onlineState = FakeOnlineState(true),
            nowMs = { nowMs },
            scope = storeScope
        )
        val key = RecentStoreKey(MusicPlatform.NETEASE, "netease:1")
        val flow = store.observe(key)
        val job = storeScope.launch(start = CoroutineStart.UNDISPATCHED) { flow.collect {} }
        waitUntil { flow.value.data?.takeIf { it.playlists.size == 2 && it.songs.size == 1 } }

        // 本地播放歌单 20：直接插到最前并去重
        store.prependLocalPlaylist(
            platform = MusicPlatform.NETEASE,
            accountKey = "netease:1",
            playlist = recentPlaylist(20L, playTime = 9999L)
        )
        waitUntil { flow.value.data?.takeIf { it.playlists.map { p -> p.id } == listOf(20L, 10L) } }

        // 歌曲播放上报只标过期：不立即请求，下次进入页面（observe）时才刷新出服务端新歌曲 2
        store.markPlatformStale(MusicPlatform.NETEASE, "netease:1")
        delay(100)
        assertEquals(listOf(1L), flow.value.data?.songs?.map { s -> s.track.id })
        store.observe(key)
        waitUntil { flow.value.data?.takeIf { it.songs.map { s -> s.track.id } == listOf(2L, 1L) } }
        job.cancel()
    }

    @Test
    fun `切换账号清空内存缓存并重新加载`() = runBlocking {
        val prefs = UserPreferences(PreferencesStores.get(File(dir, "user.preferences_pb")))
        prefs.upsertPlatformAccount(
            StoredAccount(uid = 1L, nickname = "U1", platform = MusicPlatform.NETEASE),
            activate = true
        )
        val coordinator = LibraryStoreCoordinator(userPreferences = prefs, scope = storeScope)
        delay(100)
        val repo = FakeRecentRepo()
        val calls = AtomicInteger(0)
        repo.songsHandler = {
            val n = calls.incrementAndGet()
            Result.success(listOf(recentSong(n.toLong())))
        }
        val store = RecentStore(
            recentRepository = repo,
            userPreferences = prefs,
            onlineState = FakeOnlineState(true),
            nowMs = { nowMs },
            scope = storeScope,
            coordinator = coordinator
        )

        val key = RecentStoreKey(MusicPlatform.NETEASE, "netease:1")
        val flow = store.observe(key)
        val job = storeScope.launch(start = CoroutineStart.UNDISPATCHED) { flow.collect {} }
        waitUntil { flow.value.data?.takeIf { it.songs.firstOrNull()?.track?.id == 1L } }

        prefs.upsertPlatformAccount(
            StoredAccount(uid = 2L, nickname = "U2", platform = MusicPlatform.NETEASE),
            activate = true
        )
        waitUntil { flow.value.data?.takeIf { it.songs.firstOrNull()?.track?.id == 2L } }
        job.cancel()
        coordinator.close()
    }

    @Test
    fun `重复播放已缓存曲目或歌单专辑时刷新播放时间且未变项仍保留引用`() = runBlocking {
        val oldSongs = listOf(recentSong(2L, playTime = 2000L), recentSong(1L, playTime = 1000L))
        val newSongs = listOf(
            recentSong(1L, playTime = 5000L).copy(playedAtText = "18:00"),
            recentSong(2L, playTime = 2000L)
        )
        val oldPlaylists = listOf(recentPlaylist(10L, playTime = 1000L))
        val newPlaylists = listOf(recentPlaylist(10L, playTime = 4000L).copy(playedAtText = "17:00"))
        val oldAlbums = listOf(recentAlbum(100L, playTime = 1000L))
        val newAlbums = listOf(recentAlbum(100L, playTime = 3000L).copy(playedAtText = "16:00"))

        val merged = mergeRecentContent(
            old = RecentContent(
                platform = MusicPlatform.NETEASE,
                songs = oldSongs,
                playlists = oldPlaylists,
                albums = oldAlbums
            ),
            new = RecentContent(
                platform = MusicPlatform.NETEASE,
                songs = newSongs,
                playlists = newPlaylists,
                albums = newAlbums
            )
        )

        assertEquals(listOf(5000L, 2000L), merged.songs.map { it.playTime })
        assertEquals("18:00", merged.songs[0].playedAtText)
        assertSame(oldSongs[0], merged.songs[1])
        assertEquals(4000L, merged.playlists[0].playTime)
        assertEquals("17:00", merged.playlists[0].playedAtText)
        assertEquals(3000L, merged.albums[0].playTime)
        assertEquals("16:00", merged.albums[0].playedAtText)
    }
}
