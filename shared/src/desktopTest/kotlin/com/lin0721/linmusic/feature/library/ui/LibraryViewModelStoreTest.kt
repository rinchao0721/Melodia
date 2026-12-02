package com.lin0721.linmusic.feature.library.ui

import androidx.lifecycle.ViewModelStore
import com.lin0721.linmusic.core.auth.FakeAuthRepository
import com.lin0721.linmusic.core.auth.SyncProfileAfterLoginUseCase
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.auth.UserProfile
import com.lin0721.linmusic.core.cache.FakeOnlineState
import com.lin0721.linmusic.core.cache.testMetadataCache
import com.lin0721.linmusic.feature.cloud.data.CloudActionResponse
import com.lin0721.linmusic.feature.cloud.data.CloudInfoRequest
import com.lin0721.linmusic.feature.cloud.data.CloudInfoResponse
import com.lin0721.linmusic.feature.cloud.data.CloudPublishRequest
import com.lin0721.linmusic.feature.cloud.data.CloudUploadApi
import com.lin0721.linmusic.feature.cloud.data.CloudUploadCheckRequest
import com.lin0721.linmusic.feature.cloud.data.CloudUploadCheckResponse
import com.lin0721.linmusic.feature.cloud.data.NosTokenRequest
import com.lin0721.linmusic.feature.cloud.data.NosTokenResponse
import com.lin0721.linmusic.feature.cloud.upload.NosUploadClient
import com.lin0721.linmusic.core.librarystore.LibraryListStore
import com.lin0721.linmusic.core.librarystore.LibraryStoreCoordinator
import com.lin0721.linmusic.core.librarystore.PlaylistContentKey
import com.lin0721.linmusic.core.librarystore.PlaylistContentStore
import com.lin0721.linmusic.core.model.Album
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.model.ArtistDetailInfo
import com.lin0721.linmusic.core.model.ArtistInfo
import com.lin0721.linmusic.core.model.PlaylistCreator
import com.lin0721.linmusic.core.model.PlaylistDetail
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.player.data.SongPlaybackInfo
import com.lin0721.linmusic.core.player.domain.LyricLine
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalTrackStore
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationBus
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.userartist.UserArtistRepository
import com.lin0721.linmusic.core.userplaylist.UserPlaylist
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepository
import com.lin0721.linmusic.feature.artist.data.ArtistRepository
import com.lin0721.linmusic.feature.artist.domain.ArtistAlbumPage
import com.lin0721.linmusic.feature.artist.domain.ArtistSongsPage
import com.lin0721.linmusic.feature.library.data.AlbumSubItem
import com.lin0721.linmusic.feature.library.data.LibraryPreferences
import com.lin0721.linmusic.feature.library.data.LibraryRepository
import com.lin0721.linmusic.feature.library.data.UserRecordTrack
import com.lin0721.linmusic.feature.library.data.UserSubcountResponse
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import com.lin0721.linmusic.feature.playlist.domain.FakeCreateRepository
import com.lin0721.linmusic.feature.playlist.domain.FakeSongDownloader
import com.lin0721.linmusic.feature.playlist.domain.UpdatePlaylistCoverUseCase
import com.lin0721.linmusic.feature.podcast.ui.FakePlaybackController
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import com.lin0721.linmusic.feature.podcast.ui.testResourceProvider
import com.lin0721.linmusic.feature.recent.data.RecentRepository
import com.lin0721.linmusic.feature.recent.domain.RecentAlbum
import com.lin0721.linmusic.feature.recent.domain.RecentPlaylist
import com.lin0721.linmusic.feature.recent.domain.RecentSong
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelStoreTest {

    private lateinit var dir: File
    private lateinit var storeScope: CoroutineScope
    private val testDispatcher = UnconfinedTestDispatcher()
    private val vmStores = mutableListOf<ViewModelStore>()
    private var nowMs = 1_000_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        dir = Files.createTempDirectory("melodia-library-vm-store-test").toFile()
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

    private class InMemoryLibPrefs : LibraryPreferences {
        private val pinned = mutableMapOf<Long, Set<String>>()
        private val order = mutableMapOf<Long, List<String>>()
        private var sortName: String? = null
        private var grid = false
        override fun pinnedIds(uid: Long) = pinned[uid].orEmpty()
        override fun setPinnedIds(uid: Long, ids: Set<String>) { pinned[uid] = ids }
        override fun customPlaylistOrder(uid: Long) = order[uid].orEmpty()
        override fun setCustomPlaylistOrder(uid: Long, order: List<String>) { this.order[uid] = order }
        override fun sortOrderName() = sortName
        override fun setSortOrderName(name: String) { sortName = name }
        override fun isGridView() = grid
        override fun setGridView(isGrid: Boolean) { grid = isGrid }
    }

    private class FakeUserPlaylistRepo : UserPlaylistRepository {
        var handler: suspend (Long) -> Result<List<UserPlaylist>> = { Result.success(emptyList()) }
        var fetchCount = 0
        override fun getUserPlaylists(uid: Long, limit: Int): Flow<Result<List<UserPlaylist>>> = flow {
            fetchCount++
            emit(handler(uid))
        }
        override fun updatePlaylistOrder(playlistIds: List<Long>) = flowOf(Result.success(Unit))
        override fun setPlaylistTop(playlistId: Long, top: Boolean) = flowOf(Result.success(Unit))
    }

    private class FakeLibRepo : LibraryRepository {
        var albumsHandler: suspend () -> Result<List<AlbumSubItem>> = { Result.success(emptyList()) }
        var subcountHandler: suspend () -> Result<UserSubcountResponse> = { Result.success(UserSubcountResponse()) }
        override fun getUserRecord(uid: Long, type: Int) = flowOf(Result.success(emptyList<UserRecordTrack>()))
        override fun getCollectedAlbums(limit: Int): Flow<Result<List<AlbumSubItem>>> = flow { emit(albumsHandler()) }
        override fun getUserSubcount(): Flow<Result<UserSubcountResponse>> = flow { emit(subcountHandler()) }
    }

    private class FakePlaylistRepo : PlaylistRepository {
        var detailHandler: suspend (Long) -> Result<PlaylistDetail> = { id ->
            Result.success(PlaylistDetail(id = id, name = "Playlist $id"))
        }
        var subscribePlaylistHandler: suspend (Long, Boolean) -> Result<Unit> = { _, _ -> Result.success(Unit) }
        var subscribeAlbumHandler: suspend (Long, Boolean) -> Result<Unit> = { _, _ -> Result.success(Unit) }
        var deletePlaylistHandler: suspend (Long) -> Result<Unit> = { Result.success(Unit) }
        override fun getPlaylistDetail(id: Long) = flow { emit(detailHandler(id)) }
        override fun loadMoreTracks(trackIds: List<Long>) = flowOf(Result.success(emptyList<Track>()))
        override fun loadAllTracks(detail: PlaylistDetail) = flowOf(Result.success(detail.tracks))
        override fun getAlbumDetail(id: Long) = flowOf(Result.success(PlaylistDetail(id = id, name = "Album $id")))
        override fun subscribePlaylist(playlistId: Long, subscribe: Boolean) = flow { emit(subscribePlaylistHandler(playlistId, subscribe)) }
        override fun subscribeAlbum(albumId: Long, subscribe: Boolean) = flow { emit(subscribeAlbumHandler(albumId, subscribe)) }
        override fun manipulatePlaylistTracks(op: String, playlistId: Long, trackIds: List<Long>) = flowOf(Result.success(Unit))
        override fun renamePlaylist(playlistId: Long, name: String) = flowOf(Result.success(Unit))
        override fun updateDescription(playlistId: Long, desc: String) = flowOf(Result.success(Unit))
        override fun deletePlaylist(playlistId: Long) = flow { emit(deletePlaylistHandler(playlistId)) }
        override fun updatePlaylistCover(playlistId: Long, coverImgId: Long) = flowOf(Result.success(""))
    }

    private class FakeArtistRepo : ArtistRepository {
        var subscribeHandler: suspend (Long, Boolean) -> Result<Unit> = { _, _ -> Result.success(Unit) }
        override fun getArtistDetail(artistId: Long) = flowOf(Result.failure<ArtistDetailInfo>(UnsupportedOperationException()))
        override fun getArtistAlbums(artistId: Long, limit: Int, offset: Int) = flowOf(Result.success(ArtistAlbumPage(emptyList(), false)))
        override fun getArtistFansCount(artistId: Long) = flowOf(Result.success(0L))
        override fun getArtistTopSongs(artistId: Long) = flowOf(Result.success(emptyList<Track>()))
        override fun subscribeArtist(artistId: Long, subscribe: Boolean) = flow { emit(subscribeHandler(artistId, subscribe)) }
        override fun checkArtistFollowed(artistId: Long) = flowOf(Result.success(false))
        override fun getSimilarArtists(artistId: Long) = flowOf(Result.success(emptyList<ArtistInfo>()))
        override fun getArtistAllSongs(artistId: Long, offset: Int, limit: Int, order: String) = flowOf(Result.success(ArtistSongsPage(emptyList(), false)))
    }

    private class StubRecentRepo : RecentRepository {
        override fun getRecentSongs() = flowOf(Result.success(emptyList<RecentSong>()))
        override fun getRecentPlaylists() = flowOf(Result.success(emptyList<RecentPlaylist>()))
        override fun getRecentAlbums() = flowOf(Result.success(emptyList<RecentAlbum>()))
    }

    private class StubPlaybackRepo : PlaybackRepository {
        override val playlistRecorded: SharedFlow<Long> = MutableSharedFlow()
        override fun getSongUrl(songId: Long) = flowOf(Result.success(""))
        override fun getSongPlaybackInfo(songId: Long) = flowOf(Result.failure<SongPlaybackInfo>(UnsupportedOperationException()))
        override fun getLyrics(songId: Long) = flowOf(Result.success(emptyList<LyricLine>()))
        override fun getRawLyrics(songId: Long) = flowOf(Result.success(""))
        override fun getSongDetail(songId: Long) = flowOf(Result.failure<Track>(UnsupportedOperationException()))
        override fun getSimilarSongs(songId: Long) = flowOf(Result.success(emptyList<Track>()))
        override fun getIntelligenceSongs(songId: Long, playlistId: Long) = flowOf(Result.success(emptyList<Track>()))
        override fun getPersonalFmSongs(mode: PersonalFmMode) = flowOf(Result.success(emptyList<Track>()))
        override fun trashFmSong(songId: Long, playedSeconds: Long) = flowOf(Result.success(Unit))
        override fun reportStartPlay(songId: Long, source: PlaySource?) = flowOf(Result.success(Unit))
        override fun reportPlayEnd(songId: Long, playedSeconds: Long, source: PlaySource?) = flowOf(Result.success(Unit))
    }

    private class StubCloudUploadApi : CloudUploadApi {
        override suspend fun checkUpload(body: CloudUploadCheckRequest) = CloudUploadCheckResponse(code = 200)
        override suspend fun allocNosToken(body: NosTokenRequest) = NosTokenResponse(code = 200)
        override suspend fun registerCloudInfo(body: CloudInfoRequest) = CloudInfoResponse(code = 200)
        override suspend fun publishCloud(body: CloudPublishRequest) = CloudActionResponse(code = 200)
    }

    private class Harness(
        val dir: File,
        val storeScope: CoroutineScope,
        val nowMsProvider: () -> Long,
        val vmStores: MutableList<ViewModelStore>
    ) {
        val prefs = UserPreferences(InMemoryPreferencesStore())
        val externalStore = PlaylistExternalTrackStore(InMemoryPreferencesStore())
        val userPlaylistRepo = FakeUserPlaylistRepo()
        val libRepo = FakeLibRepo()
        val playlistRepo = FakePlaylistRepo()
        val artistRepo = FakeArtistRepo()
        var favoriteArtistsHandler: suspend () -> Result<List<ArtistInfo>> = { Result.success(emptyList()) }
        val userArtistRepo = object : UserArtistRepository {
            override fun getFavoriteArtists() = flow { emit(favoriteArtistsHandler()) }
        }
        val coordinator = LibraryStoreCoordinator(prefs, storeScope)
        var currentUid = 100L
        val metaCache = testMetadataCache(dir) { currentUid }
        val online = FakeOnlineState(true)

        var contentStoreRef: PlaylistContentStore? = null
        val libraryListStore = LibraryListStore(
            userPlaylistRepository = userPlaylistRepo,
            userArtistRepository = userArtistRepo,
            libraryRepository = libRepo,
            userPreferences = prefs,
            metadataCache = metaCache,
            onlineState = online,
            ttlMs = 60_000L,
            diskWriteDebounceMs = 0L,
            nowMs = nowMsProvider,
            scope = storeScope,
            coordinator = coordinator
        )
        val contentStore = PlaylistContentStore(
            playlistRepository = playlistRepo,
            userPreferences = prefs,
            metadataCache = metaCache,
            onlineState = online,
            ttlMs = 60_000L,
            diskWriteDebounceMs = 0L,
            nowMs = nowMsProvider,
            scope = storeScope,
            coordinator = coordinator,
            libraryListStoreProvider = { libraryListStore }
        ).also { contentStoreRef = it }

        val libPrefs = InMemoryLibPrefs()
        val mutationBus = PlaylistMutationBus()

        fun createVm(): LibraryViewModel {
            val vm = LibraryViewModel(
                syncProfileAfterLoginUseCase = SyncProfileAfterLoginUseCase(prefs, FakeAuthRepository()),
                createRepository = FakeCreateRepository(),
                libraryRepository = libRepo,
                playlistRepository = playlistRepo,
                artistRepository = artistRepo,
                userPlaylistRepository = userPlaylistRepo,
                userArtistRepository = userArtistRepo,
                userPreferences = prefs,
                playerManager = FakePlaybackController(),
                libraryPreferences = libPrefs,
                resourceProvider = testResourceProvider,
                playlistMutationBus = mutationBus,
                songDownloadManager = FakeSongDownloader(),
                recentRepository = StubRecentRepo(),
                playbackRepository = StubPlaybackRepo(),
                onlineState = online,
                updatePlaylistCoverUseCase = UpdatePlaylistCoverUseCase(StubCloudUploadApi(), NosUploadClient(), playlistRepo),
                externalStore = externalStore,
                libraryListStore = libraryListStore
            )
            val store = ViewModelStore()
            store.put("vm_${vmStores.size}", vm)
            vmStores += store
            return vm
        }
    }

    @Test
    fun `库页再次进入直接命中缓存不出现 Loading`() = runBlocking {
        val h = Harness(dir, storeScope, { nowMs }, vmStores)
        h.prefs.saveUserProfile(UserProfile(uid = 100L, nickname = "UserA", avatarUrl = ""))
        h.userPlaylistRepo.handler = {
            Result.success(listOf(UserPlaylist(id = 1L, name = "歌单A", trackCount = 5, userId = 100L)))
        }

        val vm1 = h.createVm()
        val firstSuccess = waitUntil { vm1.uiState.value as? LibraryUiState.Success }
        assertEquals(1, firstSuccess.allItems.count { it.id == "1" })

        val gate = CompletableDeferred<Result<List<UserPlaylist>>>()
        h.userPlaylistRepo.handler = { gate.await() }

        val vm2 = h.createVm()
        val secondState = vm2.uiState.value
        assertTrue("再次进入应立即显示 Success 缓存，而不是 Loading", secondState is LibraryUiState.Success)
        assertEquals("歌单A", (secondState as LibraryUiState.Success).allItems.first { it.id == "1" }.title)
        gate.complete(Result.success(listOf(UserPlaylist(id = 1L, name = "歌单A", trackCount = 5, userId = 100L))))
        Unit
    }

    @Test
    fun `从歌单页加歌后库列表歌曲数即时变化`() = runBlocking {
        val h = Harness(dir, storeScope, { nowMs }, vmStores)
        h.prefs.saveUserProfile(UserProfile(uid = 100L, nickname = "UserA", avatarUrl = ""))
        h.userPlaylistRepo.handler = {
            Result.success(listOf(UserPlaylist(id = 20L, name = "常听", coverImgUrl = "https://old.jpg", trackCount = 2, userId = 100L)))
        }
        h.playlistRepo.detailHandler = { id ->
            Result.success(
                PlaylistDetail(
                    id = id,
                    name = "常听",
                    coverImgUrl = "https://old.jpg",
                    trackCount = 2,
                    creator = PlaylistCreator(userId = 100L, nickname = "UserA"),
                    tracks = listOf(
                        Track(id = 1L, name = "S1", al = Album(1L, "A", "https://old.jpg")),
                        Track(id = 2L, name = "S2", al = Album(1L, "A", "https://old.jpg"))
                    )
                )
            )
        }

        val vm = h.createVm()
        waitUntil { (vm.uiState.value as? LibraryUiState.Success)?.allItems?.firstOrNull { it.id == "20" } }
        val contentFlow = h.contentStore.observe(PlaylistContentKey.Playlist(PlaylistId.netease(20L)))
        waitUntil { contentFlow.value.data }

        val newTrack = Track(id = 3L, name = "S3", ar = listOf(Artist(1L, "Singer")), al = Album(2L, "B", "https://new.jpg"))
        val res = h.contentStore.addNeteaseTracks(20L, listOf(newTrack)) { Result.success(Unit) }
        assertTrue(res.isSuccess)

        val updated = waitUntil {
            (vm.uiState.value as? LibraryUiState.Success)?.allItems?.firstOrNull { it.id == "20" && it.trackCount == 3 }
        }
        assertEquals(3, updated.trackCount)
        assertEquals("https://new.jpg", updated.coverUrl)
    }

    @Test
    fun `取消收藏乐观更新与失败回滚，删除歌单后列表移除`() = runBlocking {
        val h = Harness(dir, storeScope, { nowMs }, vmStores)
        h.prefs.saveUserProfile(UserProfile(uid = 100L, nickname = "UserA", avatarUrl = ""))
        h.userPlaylistRepo.handler = {
            Result.success(
                listOf(
                    UserPlaylist(id = 10L, name = "自建单", userId = 100L, trackCount = 1),
                    UserPlaylist(id = 11L, name = "收藏单", userId = 999L, trackCount = 2)
                )
            )
        }

        val vm = h.createVm()
        waitUntil { (vm.uiState.value as? LibraryUiState.Success)?.allItems?.firstOrNull { it.id == "11" } }

        val toasts = mutableListOf<String>()
        val toastJob = launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { vm.toastEvent.collect { toasts += it } }

        val gate = CompletableDeferred<Result<Unit>>()
        h.playlistRepo.subscribePlaylistHandler = { _, _ -> gate.await() }
        vm.unsubscribePlaylist(11L)

        // 乐观移除后立即可见
        waitUntil {
            val s = vm.uiState.value as? LibraryUiState.Success ?: return@waitUntil null
            if (s.allItems.none { it.id == "11" }) true else null
        }

        gate.complete(Result.failure(RuntimeException("server fail")))
        waitUntil {
            val s = vm.uiState.value as? LibraryUiState.Success ?: return@waitUntil null
            if (s.allItems.any { it.id == "11" }) true else null
        }
        waitUntil { toasts.takeIf { it.isNotEmpty() } }

        // 删除歌单后列表移除
        vm.deletePlaylist(10L)
        waitUntil {
            val s = vm.uiState.value as? LibraryUiState.Success ?: return@waitUntil null
            if (s.allItems.none { it.id == "10" }) true else null
        }
        toastJob.cancel()
    }

    @Test
    fun `切换账号清空缓存并展示新账号数据，增量合并保持未变项引用`() = runBlocking {
        val h = Harness(dir, storeScope, { nowMs }, vmStores)
        h.prefs.saveUserProfile(UserProfile(uid = 100L, nickname = "UserA", avatarUrl = ""))
        var fetchRound = 0
        h.userPlaylistRepo.handler = { uid ->
            fetchRound++
            if (uid == 100L) {
                if (fetchRound == 1) {
                    Result.success(
                        listOf(
                            UserPlaylist(id = 1L, name = "A1", userId = 100L, trackCount = 1),
                            UserPlaylist(id = 2L, name = "A2", userId = 100L, trackCount = 2)
                        )
                    )
                } else {
                    Result.success(
                        listOf(
                            UserPlaylist(id = 1L, name = "A1改", userId = 100L, trackCount = 1),
                            UserPlaylist(id = 2L, name = "A2", userId = 100L, trackCount = 2)
                        )
                    )
                }
            } else {
                Result.success(listOf(UserPlaylist(id = 99L, name = "B1", userId = 200L, trackCount = 5)))
            }
        }

        val vm = h.createVm()
        val first = waitUntil { (vm.uiState.value as? LibraryUiState.Success)?.takeIf { s -> s.allItems.any { it.id == "2" } } }
        val refA2 = first.allItems.first { it.id == "2" }

        h.libraryListStore.refreshUserPlaylists(com.lin0721.linmusic.core.platform.AccountId.netease(100L), force = true)
        val merged = waitUntil {
            (vm.uiState.value as? LibraryUiState.Success)?.takeIf { s -> s.allItems.any { it.id == "1" && it.title == "A1改" } }
        }
        assertSame(refA2, merged.allItems.first { it.id == "2" })

        // 切换账号
        h.currentUid = 200L
        h.prefs.saveUserProfile(UserProfile(uid = 200L, nickname = "UserB", avatarUrl = ""))
        val afterSwitch = waitUntil {
            (vm.uiState.value as? LibraryUiState.Success)?.takeIf { s -> s.allItems.any { it.id == "99" } }
        }
        assertFalse(afterSwitch.allItems.any { it.id == "1" || it.id == "2" })
    }
}
