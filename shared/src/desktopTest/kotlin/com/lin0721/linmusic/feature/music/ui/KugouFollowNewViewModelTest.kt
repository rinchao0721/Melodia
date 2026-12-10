package com.lin0721.linmusic.feature.music.ui

import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedAlbum
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.platform.UnifiedPlaylist
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.PlatformAlbumRepository
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRepository
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRepository
import com.lin0721.linmusic.core.platform.repository.PlatformPlaylistRepository
import com.lin0721.linmusic.core.platform.repository.UnifiedAlbumDetail
import com.lin0721.linmusic.core.platform.repository.UnifiedCollectedAlbum
import com.lin0721.linmusic.core.platform.repository.UnifiedDailySong
import com.lin0721.linmusic.core.platform.repository.UnifiedDiscoverFeed
import com.lin0721.linmusic.core.platform.repository.UnifiedDiscoverPlaylistPage
import com.lin0721.linmusic.core.platform.repository.UnifiedFollowNewAlbum
import com.lin0721.linmusic.core.platform.repository.UnifiedFollowNewAlbumsPage
import com.lin0721.linmusic.core.platform.repository.UnifiedRank
import com.lin0721.linmusic.core.platform.repository.UnifiedRankTracksPage
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.platform.repository.UnifiedUserRecordTrack
import com.lin0721.linmusic.core.platform.repository.UnifiedUserSubcount
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.newworks.domain.formatPublishDateRelative
import com.lin0721.linmusic.feature.newworks.domain.summaryText
import com.lin0721.linmusic.feature.podcast.ui.FakePlaybackController
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import com.lin0721.linmusic.feature.podcast.ui.testResourceProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class KugouFollowNewViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun kugouAccount(uid: Long) = StoredAccount(
        uid = uid,
        nickname = "酷狗$uid",
        platform = MusicPlatform.KUGOU,
        platformUid = uid.toString(),
        credentials = mapOf("userid" to uid.toString(), "token" to "token_$uid")
    )

    private fun sampleAlbum(id: Long) = UnifiedFollowNewAlbum(
        id = AlbumId.kugou(id.toString()),
        name = "专辑$id",
        artistName = "歌手$id",
        coverUrl = "https://img/$id.jpg",
        publishDate = "2026-12-10",
        songCount = 2,
        albumType = "录音室专辑"
    )

    private fun sampleTrack(hash: String) = UnifiedTrack(
        id = TrackId.kugou(hash),
        name = "歌曲$hash",
        artists = listOf(UnifiedArtist(name = "歌手")),
        album = UnifiedAlbum(id = AlbumId.kugou("2001"), name = "专辑"),
        coverUrl = "https://img/$hash.jpg",
        kugouMeta = KugouTrackMeta(hash = hash)
    )

    private class FakeDiscoverRepository : PlatformDiscoverRepository {
        val requests = mutableListOf<Long>()
        var loader: suspend (lastAlbumId: Long) -> Result<UnifiedFollowNewAlbumsPage> =
            { Result.success(UnifiedFollowNewAlbumsPage()) }

        override fun getDailyRecommendSongs(platform: MusicPlatform): Flow<Result<List<UnifiedDailySong>>> =
            flowOf(Result.success(emptyList()))

        override fun getPersonalFmSongs(platform: MusicPlatform, mode: PersonalFmMode): Flow<Result<List<UnifiedTrack>>> =
            flowOf(Result.success(emptyList()))

        override fun trashFmSong(platform: MusicPlatform, track: UnifiedTrack, playedSeconds: Long): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))

        override fun getRecommendedPlaylists(
            platform: MusicPlatform,
            page: Int,
            pageSize: Int,
            categoryId: Int,
            sort: Int
        ): Flow<Result<UnifiedDiscoverPlaylistPage>> = flowOf(Result.success(UnifiedDiscoverPlaylistPage(emptyList())))

        override fun getFollowNewAlbums(
            platform: MusicPlatform,
            lastAlbumId: Long,
            pageSize: Int
        ): Flow<Result<UnifiedFollowNewAlbumsPage>> = flow {
            requests += lastAlbumId
            emit(loader(lastAlbumId))
        }

        override fun getRankList(platform: MusicPlatform): Flow<Result<List<UnifiedRank>>> =
            flowOf(Result.success(emptyList()))

        override fun getRankTracks(rank: UnifiedRank, page: Int, pageSize: Int): Flow<Result<UnifiedRankTracksPage>> =
            flowOf(Result.failure(UnsupportedOperationException()))

        override fun getDiscoverFeed(platform: MusicPlatform, refresh: Boolean): Flow<Result<UnifiedDiscoverFeed>> =
            flowOf(Result.failure(UnsupportedOperationException()))
    }

    private class FakeAlbumRepository : PlatformAlbumRepository {
        var detailLoader: suspend (AlbumId) -> Result<UnifiedAlbumDetail> = { id ->
            Result.success(UnifiedAlbumDetail(id = id, name = "专辑"))
        }

        override fun getAlbumDetail(albumId: AlbumId): Flow<Result<UnifiedAlbumDetail>> = flow {
            emit(detailLoader(albumId))
        }

        override fun getAlbumSongs(albumId: AlbumId, offset: Int, limit: Int): Flow<Result<List<UnifiedTrack>>> =
            flowOf(Result.success(emptyList()))

        override fun subscribeAlbum(albumId: AlbumId, subscribe: Boolean): Flow<Result<Unit>> =
            flowOf(Result.failure(UnsupportedOperationException()))
    }

    private class FakeLibraryRepository : PlatformLibraryRepository {
        var playlistsLoader: suspend (AccountId) -> Result<List<UnifiedUserPlaylist>> = { Result.success(emptyList()) }

        override fun getUserPlaylists(accountId: AccountId, limit: Int): Flow<Result<List<UnifiedUserPlaylist>>> = flow {
            emit(playlistsLoader(accountId))
        }

        override fun getFavoriteArtists(platform: MusicPlatform): Flow<Result<List<UnifiedArtist>>> =
            flowOf(Result.success(emptyList()))

        override fun getCollectedAlbums(platform: MusicPlatform, limit: Int): Flow<Result<List<UnifiedCollectedAlbum>>> =
            flowOf(Result.success(emptyList()))

        override fun getUserRecord(accountId: AccountId, type: Int): Flow<Result<List<UnifiedUserRecordTrack>>> =
            flowOf(Result.success(emptyList()))

        override fun getUserSubcount(platform: MusicPlatform): Flow<Result<UnifiedUserSubcount>> =
            flowOf(Result.success(UnifiedUserSubcount()))

        override fun updatePlaylistOrder(platform: MusicPlatform, playlistIds: List<PlaylistId>): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))

        override fun setPlaylistTop(playlistId: PlaylistId, top: Boolean): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))
    }

    private class FakePlaylistRepository : PlatformPlaylistRepository {
        val addedCalls = mutableListOf<Pair<PlaylistId, List<UnifiedTrack>>>()
        val createdNames = mutableListOf<String>()

        override fun getPlaylistDetail(playlistId: PlaylistId): Flow<Result<UnifiedPlaylist>> =
            flowOf(Result.failure(UnsupportedOperationException()))

        override fun loadMoreTracks(trackIds: List<TrackId>): Flow<Result<List<UnifiedTrack>>> =
            flowOf(Result.success(emptyList()))

        override fun loadAllTracks(detail: UnifiedPlaylist): Flow<Result<List<UnifiedTrack>>> =
            flowOf(Result.success(emptyList()))

        override fun createPlaylist(platform: MusicPlatform, name: String, isPrivate: Boolean): Flow<Result<UnifiedPlaylist>> {
            createdNames += name
            return flowOf(Result.success(UnifiedPlaylist(id = PlaylistId.kugou("created_1"), name = name)))
        }

        override fun subscribePlaylist(playlistId: PlaylistId, subscribe: Boolean): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))

        override fun addTracksToPlaylist(playlistId: PlaylistId, tracks: List<UnifiedTrack>): Flow<Result<Unit>> {
            addedCalls += playlistId to tracks
            return flowOf(Result.success(Unit))
        }

        override fun removeTracksFromPlaylist(playlistId: PlaylistId, tracks: List<UnifiedTrack>): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))

        override fun renamePlaylist(playlistId: PlaylistId, name: String): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))

        override fun updateDescription(playlistId: PlaylistId, description: String): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))

        override fun deletePlaylist(playlistId: PlaylistId): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))

        override fun updatePlaylistCover(playlistId: PlaylistId, imageBytes: ByteArray): Flow<Result<String>> =
            flowOf(Result.success(""))

        override fun sortPlaylistTracks(playlistId: PlaylistId, orderedTracks: List<UnifiedTrack>, listVer: Long): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))
    }

    private class RecordingPlayer : PlaybackController by FakePlaybackController() {
        override val playContext = MutableStateFlow<String?>(null)
        override val playWhenReady = MutableStateFlow(false)
        override val currentQueueItem = MutableStateFlow<QueueItem?>(null)
        val playedQueues = mutableListOf<Pair<List<QueueItem>, String?>>()
        val nextAdditions = mutableListOf<List<QueueItem>>()
        var toggleCount = 0

        override fun playQueue(
            items: List<QueueItem>,
            startIndex: Int,
            playContext: String?,
            source: PlaySource?,
            startPositionMs: Long
        ) {
            playedQueues += items to playContext
            this.playContext.value = playContext
            this.currentQueueItem.value = items.getOrNull(startIndex)
            this.playWhenReady.value = true
        }

        override fun togglePlayPause() {
            toggleCount += 1
            playWhenReady.value = !playWhenReady.value
        }

        override fun addToPlayNext(items: List<QueueItem>) {
            nextAdditions += items
        }
    }

    private fun createViewModel(
        repo: FakeDiscoverRepository,
        userPreferences: UserPreferences,
        albumRepo: FakeAlbumRepository = FakeAlbumRepository(),
        libraryRepo: FakeLibraryRepository = FakeLibraryRepository(),
        playlistRepo: FakePlaylistRepository = FakePlaylistRepository(),
        player: PlaybackController = RecordingPlayer(),
        enabledFlow: Flow<Boolean>? = null
    ) = KugouFollowNewViewModel(
        discoverRepository = repo,
        albumRepository = albumRepo,
        libraryRepository = libraryRepo,
        playlistRepository = playlistRepo,
        playbackController = player,
        userPreferences = userPreferences,
        resourceProvider = testResourceProvider,
        kugouEnabledFlow = enabledFlow
    )

    @Test
    fun `未登录返回 NotLoggedIn 且不发网络请求`() = runTest {
        val userPrefs = UserPreferences(InMemoryPreferencesStore())
        val repo = FakeDiscoverRepository()
        val vm = createViewModel(repo, userPrefs)

        vm.loadIfNeeded()

        assertEquals(KugouFollowNewUiState.NotLoggedIn, vm.uiState.value)
        assertTrue(repo.requests.isEmpty())
    }

    @Test
    fun `切到关注新发才加载并支持分页去重与空态重试`() = runTest {
        val userPrefs = UserPreferences(InMemoryPreferencesStore())
        userPrefs.upsertPlatformAccount(kugouAccount(101L), activate = true)

        var shouldFail = true
        var returnEmpty = false
        val repo = FakeDiscoverRepository().apply {
            loader = { cursor ->
                when {
                    shouldFail -> Result.failure(IllegalStateException("请求失败"))
                    returnEmpty -> Result.success(UnifiedFollowNewAlbumsPage(label = "近30天内新歌", albums = emptyList()))
                    cursor == 0L -> Result.success(
                        UnifiedFollowNewAlbumsPage(
                            label = "近30天内新歌",
                            albums = listOf(sampleAlbum(1L), sampleAlbum(2L)),
                            lastAlbumId = 2L,
                            hasMore = true
                        )
                    )
                    else -> Result.success(
                        UnifiedFollowNewAlbumsPage(
                            label = "近30天内新歌",
                            albums = listOf(sampleAlbum(2L), sampleAlbum(3L)),
                            lastAlbumId = 3L,
                            hasMore = false
                        )
                    )
                }
            }
        }
        val vm = createViewModel(repo, userPrefs)

        assertTrue(repo.requests.isEmpty())

        vm.loadIfNeeded()
        assertTrue(vm.uiState.value is KugouFollowNewUiState.Error)

        shouldFail = false
        returnEmpty = true
        vm.load()
        assertEquals(KugouFollowNewUiState.Empty, vm.uiState.value)

        returnEmpty = false
        vm.load()
        vm.loadIfNeeded()

        val page1 = vm.uiState.value as KugouFollowNewUiState.Success
        assertEquals(listOf("1", "2"), page1.albums.map { it.id.rawId })
        assertTrue(page1.hasMore)

        vm.loadMore()

        val page2 = vm.uiState.value as KugouFollowNewUiState.Success
        assertEquals(listOf("1", "2", "3"), page2.albums.map { it.id.rawId })
        assertEquals(3L, page2.lastAlbumId)
        assertFalse(page2.hasMore)
    }

    @Test
    fun `账号切换取消过期请求并在平台关闭时进入禁用态`() = runTest {
        val userPrefs = UserPreferences(InMemoryPreferencesStore())
        userPrefs.upsertPlatformAccount(kugouAccount(101L), activate = true)
        val staleDeferred = CompletableDeferred<Result<UnifiedFollowNewAlbumsPage>>()
        var useStale = true
        val enabledFlow = MutableStateFlow(true)

        val repo = FakeDiscoverRepository().apply {
            loader = {
                if (useStale) {
                    staleDeferred.await()
                } else {
                    Result.success(
                        UnifiedFollowNewAlbumsPage(
                            label = "近30天内新歌",
                            albums = listOf(sampleAlbum(99L)),
                            lastAlbumId = 99L,
                            hasMore = false
                        )
                    )
                }
            }
        }
        val vm = createViewModel(repo, userPrefs, enabledFlow = enabledFlow)

        // 未激活前切换账号不触发请求
        userPrefs.upsertPlatformAccount(kugouAccount(102L), activate = true)
        assertTrue(repo.requests.isEmpty())

        // 激活后挂起请求，再切账号取消过期请求
        vm.loadIfNeeded()
        assertEquals(KugouFollowNewUiState.Loading, vm.uiState.value)

        useStale = false
        userPrefs.upsertPlatformAccount(kugouAccount(103L), activate = true)
        staleDeferred.complete(
            Result.success(UnifiedFollowNewAlbumsPage(albums = listOf(sampleAlbum(1L)), lastAlbumId = 1L))
        )

        val state = vm.uiState.value as KugouFollowNewUiState.Success
        assertEquals(listOf("99"), state.albums.map { it.id.rawId })

        enabledFlow.value = false
        assertEquals(KugouFollowNewUiState.Disabled, vm.uiState.value)

        enabledFlow.value = true
        assertTrue(vm.uiState.value is KugouFollowNewUiState.Success)
    }

    @Test
    fun `播放专辑只播当前发布并支持暂停与下一首及加入酷狗歌单`() = runTest {
        val userPrefs = UserPreferences(InMemoryPreferencesStore())
        userPrefs.upsertPlatformAccount(kugouAccount(101L), activate = true)
        val discoverRepo = FakeDiscoverRepository()
        val albumRepo = FakeAlbumRepository().apply {
            detailLoader = { id ->
                if (id.rawId == "empty") {
                    Result.success(UnifiedAlbumDetail(id = id, name = "空专辑", tracks = emptyList()))
                } else {
                    Result.success(
                        UnifiedAlbumDetail(
                            id = id,
                            name = "专辑${id.rawId}",
                            tracks = listOf(sampleTrack("h1"), sampleTrack("h2"))
                        )
                    )
                }
            }
        }
        val libraryRepo = FakeLibraryRepository().apply {
            playlistsLoader = {
                Result.success(
                    listOf(
                        UnifiedUserPlaylist(id = PlaylistId.kugou("own_1"), name = "自建1", isCollected = false),
                        UnifiedUserPlaylist(id = PlaylistId.kugou("col_1"), name = "收藏1", isCollected = true)
                    )
                )
            }
        }
        val playlistRepo = FakePlaylistRepository()
        val player = RecordingPlayer()
        val vm = createViewModel(discoverRepo, userPrefs, albumRepo, libraryRepo, playlistRepo, player)

        val toasts = mutableListOf<String>()
        val toastJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.toastEvent.collect { toasts += it } }

        val album = sampleAlbum(2001L)
        vm.togglePlayAlbum(album)
        assertEquals(1, player.playedQueues.size)
        assertEquals(2, player.playedQueues.first().first.size)
        assertEquals(album.name, player.playedQueues.first().second)

        // 正在播放同一张专辑时点击切换暂停，不再重新拉曲目
        vm.togglePlayAlbum(album)
        assertEquals(1, player.toggleCount)
        assertFalse(player.playWhenReady.value)

        // 空专辑提示
        vm.togglePlayAlbum(UnifiedFollowNewAlbum(id = AlbumId.kugou("empty"), name = "空", artistName = "", coverUrl = ""))
        assertTrue(toasts.isNotEmpty())

        // 下一首播放
        vm.addToPlayNext(album)
        assertEquals(1, player.nextAdditions.size)
        assertEquals(2, player.nextAdditions.first().size)

        // 拉取自建歌单过滤掉收藏歌单并加入酷狗歌单
        var readyCalled = false
        vm.prepareImportTargets { readyCalled = true }
        assertTrue(readyCalled)
        assertEquals(listOf("own_1"), vm.importState.value.unifiedItems.map { it.id.rawId })

        vm.addToPlaylist(album, PlaylistId.kugou("own_1"))
        assertEquals(1, playlistRepo.addedCalls.size)
        assertEquals("own_1", playlistRepo.addedCalls.first().first.rawId)

        vm.createPlaylistAndAdd(album, "新歌单")
        assertEquals(listOf("新歌单"), playlistRepo.createdNames)
        assertEquals("created_1", playlistRepo.addedCalls.last().first.rawId)

        // 切换账号后清掉上一个账号的目标歌单
        userPrefs.upsertPlatformAccount(kugouAccount(102L), activate = true)
        assertTrue(vm.importState.value.unifiedItems.isEmpty())

        toastJob.cancel()
    }

    @Test
    fun `日期相对时间格式化与专辑摘要文案`() {
        val zone = ZoneId.of("UTC")
        val now = LocalDate.of(2026, 12, 10).atStartOfDay(zone).toInstant().toEpochMilli() + 60_000L

        assertTrue(formatPublishDateRelative("2026-12-08", now, zone).isNotBlank())
        assertEquals("2026-11-01", formatPublishDateRelative("2026-11-01", now, zone))
        assertEquals("2026-11-01", formatPublishDateRelative("2026-11-01 00:00:00", now, zone))
        assertEquals("", formatPublishDateRelative("invalid-date", now, zone))
        assertEquals("", formatPublishDateRelative("", now, zone))

        val summary = sampleAlbum(1L).summaryText()
        assertTrue(summary.contains("录音室专辑"))
        assertTrue(summary.contains("2"))
    }
}
