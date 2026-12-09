package com.lin0721.linmusic.feature.kugou

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import com.lin0721.linmusic.core.auth.AccountSwitcher
import com.lin0721.linmusic.core.auth.FakeAuthRepository
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.SyncProfileAfterLoginUseCase
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.comment.data.CommentRepository
import com.lin0721.linmusic.core.comment.data.CommentSortType
import com.lin0721.linmusic.core.comment.domain.CommentsSectionController
import com.lin0721.linmusic.core.comment.ui.CommentsState
import com.lin0721.linmusic.core.download.BatchEnqueueResult
import com.lin0721.linmusic.core.download.DownloadTrackInfo
import com.lin0721.linmusic.core.download.SongDownloader
import com.lin0721.linmusic.core.download.recognition.DownloadRecognizer
import com.lin0721.linmusic.core.download.recognition.LocalAudioIndexStore
import com.lin0721.linmusic.core.kugou.KugouArtistLink
import com.lin0721.linmusic.core.kugou.KugouArtistService
import com.lin0721.linmusic.core.kugou.KugouAudioMeta
import com.lin0721.linmusic.core.kugou.KugouClientMode
import com.lin0721.linmusic.core.kugou.KugouCommentService
import com.lin0721.linmusic.core.kugou.KugouConfig
import com.lin0721.linmusic.core.kugou.KugouDeviceStore
import com.lin0721.linmusic.core.kugou.KugouDiscoverService
import com.lin0721.linmusic.core.kugou.KugouGatewayClient
import com.lin0721.linmusic.core.kugou.KugouPlaybackService
import com.lin0721.linmusic.core.kugou.KugouPlaylistService
import com.lin0721.linmusic.core.kugou.KugouSearchService
import com.lin0721.linmusic.core.kugou.KugouTrackLinkResolver
import com.lin0721.linmusic.core.kugou.KugouTrackLinks
import com.lin0721.linmusic.core.model.ArtistDetailInfo
import com.lin0721.linmusic.core.model.ArtistInfo
import com.lin0721.linmusic.core.model.PlaylistDetail
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.network.NetworkStateProvider
import com.lin0721.linmusic.core.network.OnlineStateProvider
import com.lin0721.linmusic.core.offline.CachedAudioIndex
import com.lin0721.linmusic.core.offline.OfflinePlayability
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.ArtistId
import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedAlbum
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.platform.UnifiedPlaylist
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.CommentTarget
import com.lin0721.linmusic.core.platform.repository.KugouPlatformCommentRepository
import com.lin0721.linmusic.core.platform.repository.KugouPlatformDiscoverRepository
import com.lin0721.linmusic.core.platform.repository.KugouPlatformLibraryRepository
import com.lin0721.linmusic.core.platform.repository.KugouPlatformSearchRepository
import com.lin0721.linmusic.core.platform.repository.PlatformAlbumRepository
import com.lin0721.linmusic.core.platform.repository.PlatformAlbumRouter
import com.lin0721.linmusic.core.platform.repository.PlatformArtistRepository
import com.lin0721.linmusic.core.platform.repository.PlatformArtistRouter
import com.lin0721.linmusic.core.platform.repository.PlatformCommentRouter
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRepository
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRouter
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRepository
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRouter
import com.lin0721.linmusic.core.platform.repository.PlatformPlaylistRepository
import com.lin0721.linmusic.core.platform.repository.PlatformPlaylistRouter
import com.lin0721.linmusic.core.platform.repository.PlatformSearchRepository
import com.lin0721.linmusic.core.platform.repository.PlatformSearchRouter
import com.lin0721.linmusic.core.platform.repository.UnifiedAlbumDetail
import com.lin0721.linmusic.core.platform.repository.UnifiedArtistAlbumsPage
import com.lin0721.linmusic.core.platform.repository.UnifiedArtistDetail
import com.lin0721.linmusic.core.platform.repository.UnifiedArtistSongsPage
import com.lin0721.linmusic.core.platform.repository.UnifiedCollectedAlbum
import com.lin0721.linmusic.core.platform.repository.UnifiedDailySong
import com.lin0721.linmusic.core.platform.repository.UnifiedDiscoverFeed
import com.lin0721.linmusic.core.platform.repository.UnifiedDiscoverPlaylistPage
import com.lin0721.linmusic.core.platform.repository.UnifiedRank
import com.lin0721.linmusic.core.platform.repository.UnifiedRankTracksPage
import com.lin0721.linmusic.core.platform.repository.UnifiedSearchResultItem
import com.lin0721.linmusic.core.platform.repository.UnifiedSearchType
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.platform.repository.UnifiedUserRecordTrack
import com.lin0721.linmusic.core.platform.repository.UnifiedUserSubcount
import com.lin0721.linmusic.core.player.LocalRecentPlaylist
import com.lin0721.linmusic.core.player.LyricsResolver
import com.lin0721.linmusic.core.player.NowPlaying
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.PlaybackPreferences
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.QueueSourceDestination
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.player.resolveQueueSourceDestination
import com.lin0721.linmusic.core.playlistexternal.ExternalSongLikes
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalTrackStore
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationBus
import com.lin0721.linmusic.core.plugin.ExtensionRegistry
import com.lin0721.linmusic.core.plugin.PluginContent
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.songlike.LoadLikedSongIdsUseCase
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.core.songquality.SongQualityCache
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.source.QQSongIdResolver
import com.lin0721.linmusic.core.userartist.UserArtistRepository
import com.lin0721.linmusic.feature.artist.data.ArtistRepository
import com.lin0721.linmusic.feature.artist.domain.ArtistAlbumPage
import com.lin0721.linmusic.feature.artist.domain.ArtistSongsPage
import com.lin0721.linmusic.feature.artist.ui.ArtistUiState
import com.lin0721.linmusic.feature.artist.ui.ArtistViewModel
import com.lin0721.linmusic.feature.cloud.data.CloudUploadApi
import com.lin0721.linmusic.feature.cloud.upload.NosUploadClient
import com.lin0721.linmusic.feature.home.data.DailySong
import com.lin0721.linmusic.feature.home.data.HomeRepository
import com.lin0721.linmusic.feature.home.data.PersonalizedData
import com.lin0721.linmusic.feature.home.domain.HomeBlockPage
import com.lin0721.linmusic.feature.home.domain.HomeCardKind
import com.lin0721.linmusic.feature.home.domain.HomeSection
import com.lin0721.linmusic.feature.home.domain.ToplistInfo
import com.lin0721.linmusic.feature.home.ui.HomeUiState
import com.lin0721.linmusic.feature.home.ui.HomeViewModel
import com.lin0721.linmusic.feature.library.data.LibraryPreferences
import com.lin0721.linmusic.feature.library.data.LibraryRepository
import com.lin0721.linmusic.feature.library.ui.KUGOU_RECENT_PLAYLIST_ID
import com.lin0721.linmusic.feature.library.ui.LibraryUiState
import com.lin0721.linmusic.feature.library.ui.LibraryViewModel
import com.lin0721.linmusic.feature.player.data.PlayerRepository
import com.lin0721.linmusic.feature.player.domain.SongWikiData
import com.lin0721.linmusic.feature.player.ui.PlayerViewModel
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import com.lin0721.linmusic.feature.playlist.domain.CollectionActionsDelegate
import com.lin0721.linmusic.feature.playlist.domain.CreatePlaylistAndAddSongUseCase
import com.lin0721.linmusic.feature.playlist.domain.FakeCreateRepository
import com.lin0721.linmusic.feature.playlist.domain.FakePlaylistRepository
import com.lin0721.linmusic.feature.playlist.domain.FakeSongDownloader
import com.lin0721.linmusic.feature.playlist.domain.FakeSongLikeRepository
import com.lin0721.linmusic.feature.playlist.domain.FakeUserPlaylistRepository
import com.lin0721.linmusic.feature.playlist.domain.SongCollectDelegate
import com.lin0721.linmusic.feature.playlist.domain.TrackBatchActionsDelegate
import com.lin0721.linmusic.feature.playlist.domain.UpdatePlaylistCoverUseCase
import com.lin0721.linmusic.feature.playlist.ui.PlaylistUiState
import com.lin0721.linmusic.feature.playlist.ui.PlaylistViewModel
import com.lin0721.linmusic.feature.playlist.ui.kugouRankEntityId
import com.lin0721.linmusic.feature.podcast.ui.FakePlaybackController
import com.lin0721.linmusic.feature.podcast.ui.FakePodcastRepository
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import com.lin0721.linmusic.feature.podcast.ui.PodcastPlayerController
import com.lin0721.linmusic.feature.podcast.ui.testResourceProvider
import com.lin0721.linmusic.feature.recent.data.RecentRepository
import com.lin0721.linmusic.feature.recent.domain.RecentAlbum
import com.lin0721.linmusic.feature.recent.domain.RecentPlaylist
import com.lin0721.linmusic.feature.recent.domain.RecentSong
import com.lin0721.linmusic.feature.recent.ui.RecentPlayUiState
import com.lin0721.linmusic.feature.recent.ui.RecentPlayViewModel
import com.lin0721.linmusic.feature.search.data.SearchRepository
import com.lin0721.linmusic.feature.search.domain.HotSearch
import com.lin0721.linmusic.feature.search.domain.PlaylistTag
import com.lin0721.linmusic.feature.search.domain.SearchPageResult
import com.lin0721.linmusic.feature.search.domain.SearchResultItem
import com.lin0721.linmusic.feature.search.domain.SearchSuggestion
import com.lin0721.linmusic.feature.search.domain.SearchType
import com.lin0721.linmusic.feature.search.ui.KugouSearchType
import com.lin0721.linmusic.feature.search.ui.SearchResultsUiState
import com.lin0721.linmusic.feature.search.ui.SearchViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy
import java.security.KeyPairGenerator
import java.util.Base64
import kotlin.reflect.KClass

@OptIn(ExperimentalCoroutinesApi::class)
class KugouParityPhase2SharedTest {

    private val scheduler = TestCoroutineScheduler()
    private var vmStore = ViewModelStore()
    private var vmSeq = 0
    private lateinit var server: MockWebServer

    private inline fun <reified T : ViewModel> trackVm(crossinline create: () -> T): T {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <M : ViewModel> create(modelClass: KClass<M>, extras: CreationExtras): M = create() as M
        }
        return ViewModelProvider.create(vmStore, factory)["vm_${vmSeq++}", T::class]
    }

    @Before
    fun setUp() {
        vmStore = ViewModelStore()
        vmSeq = 0
        Dispatchers.setMain(StandardTestDispatcher(scheduler))
        SongCollectDelegate.clearCache()
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        vmStore.clear()
        scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
        SongCollectDelegate.clearCache()
        server.shutdown()
    }

    private fun createGateway(store: InMemoryPreferencesStore): Pair<KugouConfig, KugouGatewayClient> {
        val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(1024) }.generateKeyPair()
        val publicKeyPem = "-----BEGIN PUBLIC KEY-----\n" +
            Base64.getEncoder().encodeToString(keyPair.public.encoded) +
            "\n-----END PUBLIC KEY-----"
        val baseUrl = server.url("/").toString().trimEnd('/')
        val config = KugouConfig(
            initialMode = KugouClientMode.LITE,
            gatewayBaseUrl = baseUrl,
            baseUrlRewriter = { baseUrl },
            overridePublicKeyPem = publicKeyPem
        )
        val prefs = UserPreferences(store, nowMs = { 1_700_000_000_000L })
        val deviceStore = KugouDeviceStore(store)
        return config to KugouGatewayClient(config, deviceStore, prefs, nowMs = { 1_700_000_000_000L })
    }

    private fun kugouTrack(
        hash: String,
        name: String = "晴天",
        albumName: String = "叶惠美",
        artists: List<UnifiedArtist> = listOf(UnifiedArtist(id = ArtistId.kugou("3520"), name = "周杰伦"))
    ) = UnifiedTrack(
        id = TrackId.kugou(hash),
        name = name,
        artists = artists,
        artistNames = artists.joinToString(" / ") { it.name },
        album = UnifiedAlbum(id = AlbumId.kugou("9001"), name = albumName, coverUrl = "https://kg/alb.jpg"),
        durationMs = 240_000L,
        coverUrl = "https://kg/song.jpg",
        kugouMeta = KugouTrackMeta(
            hash = hash,
            mixSongId = 889900L,
            albumAudioId = 1122L,
            albumId = "9001",
            albumName = albumName
        )
    )

    private class RecordingSongDownloader : SongDownloader {
        val singleCalls = mutableListOf<Pair<DownloadTrackInfo, String>>()
        val batchCalls = mutableListOf<FakeSongDownloader.BatchCall>()

        override fun enqueueSingle(track: DownloadTrackInfo, level: String): java.util.UUID {
            singleCalls += track to level
            return java.util.UUID.randomUUID()
        }

        override suspend fun enqueueBatch(
            tracks: List<DownloadTrackInfo>,
            level: String,
            batchTag: String,
            batchLabel: String
        ): BatchEnqueueResult {
            batchCalls += FakeSongDownloader.BatchCall(tracks, level, batchTag, batchLabel)
            return BatchEnqueueResult(enqueuedCount = tracks.size, skippedCount = 0)
        }
    }

    private class AlwaysOnline : OnlineStateProvider {
        override val online: StateFlow<Boolean> = MutableStateFlow(true)
    }

    @Suppress("UNCHECKED_CAST")
    private inline fun <reified T> stubProxy(): T = Proxy.newProxyInstance(
        T::class.java.classLoader,
        arrayOf(T::class.java)
    ) { _, method, _ ->
        when (method.returnType) {
            Boolean::class.javaPrimitiveType -> false
            Int::class.javaPrimitiveType -> 0
            Long::class.javaPrimitiveType -> 0L
            Flow::class.java -> flowOf(Result.failure<Any>(UnsupportedOperationException(method.name)))
            StateFlow::class.java -> MutableStateFlow<Any?>(null)
            SharedFlow::class.java -> MutableSharedFlow<Any>()
            else -> null
        }
    } as T

    private fun awaitState(
        timeoutMs: Long = 3_000L,
        condition: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition() && System.currentTimeMillis() < deadline) {
            scheduler.advanceUntilIdle()
            if (!condition()) Thread.sleep(10)
        }
        scheduler.advanceUntilIdle()
    }

    @Test
    fun `PlayerViewModel 区分酷狗与本地未匹配曲目、解析专辑名、支持酷狗下载与多艺人切换`() = runTest(scheduler) {
        val store = InMemoryPreferencesStore()
        val prefs = UserPreferences(store)
        val settings = SettingsPreferences(store)
        val kugouAcc = StoredAccount(10086L, "酷狗测试", platform = MusicPlatform.KUGOU, platformUid = "10086", credentials = mapOf("token" to "t", "userid" to "10086"))
        prefs.upsertPlatformAccount(kugouAcc, activate = true)
        val (config, gateway) = createGateway(store)
        val deviceStore = KugouDeviceStore(store)
        val artistService = KugouArtistService(config, deviceStore, gateway, prefs)

        val artistDetailRequests = mutableListOf<String>()
        val artistAlbumRequests = mutableListOf<String>()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val body = request.body.readUtf8()
                return when (request.requestUrl?.encodedPath) {
                    "/kmr/v3/author" -> {
                        artistDetailRequests += body
                        val authorId = Regex("author_id\":\"(\\d+)").find(body)?.groupValues?.get(1).orEmpty()
                        val name = if (authorId == "101") "周杰伦" else "阿信"
                        MockResponse().setResponseCode(200).setBody(
                            """{"status":1,"error_code":0,"data":{"author_id":"$authorId","author_name":"$name","avatar":"https://kg/$authorId.jpg","intro":"简介$name","album_count":10,"song_count":100,"fans_count":999}}"""
                        )
                    }
                    "/kmr/v1/author/albums" -> {
                        artistAlbumRequests += body
                        val authorId = Regex("author_id\":\"(\\d+)").find(body)?.groupValues?.get(1).orEmpty()
                        val albumName = if (authorId == "101") "范特西" else "自传"
                        val albumId = if (authorId == "101") "501" else "502"
                        MockResponse().setResponseCode(200).setBody(
                            """{"status":1,"error_code":0,"data":{"total":1,"info":[{"album_id":"$albumId","album_name":"$albumName","cover":"https://kg/$albumId.jpg","song_count":10}]}}"""
                        )
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val neteaseDetailCalls = mutableListOf<Long>()
        val neteaseArtistCalls = mutableListOf<Long>()
        val playerRepo = object : PlayerRepository {
            override fun getSongDetail(songId: Long): Flow<Result<Track>> {
                neteaseDetailCalls += songId
                return flowOf(Result.failure(IllegalStateException("不应请求网易")))
            }
            override fun getSongDetails(songIds: List<Long>) = flowOf(Result.success(emptyList<Track>()))
            override fun getSongWiki(songId: Long) = flowOf(Result.failure<SongWikiData>(IllegalStateException()))
            override fun getChorusStartTime(songId: Long) = flowOf(Result.success(null))
            override fun getDynamicCover(songId: Long) = flowOf(Result.success<String?>(null))
            override fun getMvUrl(songId: Long, resolution: Int) = flowOf(Result.success<String?>(null))
        }
        val artistRepo = object : ArtistRepository {
            override fun getArtistDetail(artistId: Long) = flowOf(Result.failure<ArtistDetailInfo>(IllegalStateException()))
            override fun getArtistAlbums(artistId: Long, limit: Int, offset: Int): Flow<Result<ArtistAlbumPage>> {
                neteaseArtistCalls += artistId
                return flowOf(Result.failure(IllegalStateException()))
            }
            override fun getArtistFansCount(artistId: Long) = flowOf(Result.success(0L))
            override fun getArtistTopSongs(artistId: Long) = flowOf(Result.success(emptyList<Track>()))
            override fun subscribeArtist(artistId: Long, subscribe: Boolean) = flowOf(Result.success(Unit))
            override fun checkArtistFollowed(artistId: Long) = flowOf(Result.success(false))
            override fun getSimilarArtists(artistId: Long) = flowOf(Result.success(emptyList<ArtistInfo>()))
            override fun getArtistAllSongs(artistId: Long, offset: Int, limit: Int, order: String) = flowOf(Result.failure<ArtistSongsPage>(IllegalStateException()))
        }

        val nowPlayingFlow = MutableStateFlow<NowPlaying?>(null)
        val queueItemFlow = MutableStateFlow<QueueItem?>(null)
        val queueFlow = MutableStateFlow<List<QueueItem>>(emptyList())
        val player = object : PlaybackController by FakePlaybackController() {
            override val nowPlaying: StateFlow<NowPlaying?> = nowPlayingFlow
            override val currentQueueItem: StateFlow<QueueItem?> = queueItemFlow
            override val queue: StateFlow<List<QueueItem>> = queueFlow
        }
        val downloader = RecordingSongDownloader()
        val playbackRepo = stubProxy<PlaybackRepository>()
        val externalStore = PlaylistExternalTrackStore(store)
        val likeRepo = FakeSongLikeRepository()
        val collectDelegate = SongCollectDelegate(
            userPlaylistRepository = FakeUserPlaylistRepository(),
            playlistRepository = FakePlaylistRepository(),
            songLikeRepository = likeRepo,
            createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                FakeCreateRepository(), FakePlaylistRepository(), PlaylistMutationBus()
            ),
            userPreferences = prefs,
            resourceProvider = testResourceProvider,
            externalStore = externalStore,
            externalSongLikes = ExternalSongLikes(externalStore, prefs) { emptyList() },
            settingsPreferences = settings
        )
        val linkResolver = KugouTrackLinkResolver(
            lookupHash = { null },
            authorsOfAlbum = { emptyList() },
            audioMetaOfMix = {
                KugouAudioMeta(
                    albumId = "9001",
                    albumName = "说好不哭",
                    authors = listOf(KugouArtistLink("101", "周杰伦"), KugouArtistLink("102", "阿信"))
                )
            }
        )

        val vm = trackVm {
            PlayerViewModel(
                loadLikedSongIdsUseCase = LoadLikedSongIdsUseCase(prefs, likeRepo),
                networkStateProvider = NetworkStateProvider { true },
                playerRepository = playerRepo,
                playbackRepository = playbackRepo,
                artistRepository = artistRepo,
                commentRepository = stubProxy(),
                songLikeRepository = likeRepo,
                songCollectDelegate = collectDelegate,
                playerManager = player,
                userPreferences = prefs,
                settingsPreferences = settings,
                resourceProvider = testResourceProvider,
                songDownloadManager = downloader,
                lyricsResolver = LyricsResolver(playbackRepo, { null }, { null }),
                podcastPlayer = PodcastPlayerController(
                    CoroutineScope(StandardTestDispatcher(scheduler)),
                    FakePodcastRepository(),
                    prefs,
                    player,
                    testResourceProvider
                ),
                qqSongIdResolver = QQSongIdResolver(null),
                kugouArtistService = artistService,
                kugouTrackLinkResolver = linkResolver
            )
        }

        val track = kugouTrack(
            hash = "HASH_DUET_1",
            name = "说好不哭",
            albumName = "说好不哭",
            artists = listOf(
                UnifiedArtist(id = ArtistId.kugou("101"), name = "周杰伦"),
                UnifiedArtist(id = ArtistId.kugou("102"), name = "阿信")
            )
        )
        val kugouItem = QueueItem.fromUnified(track)
        queueFlow.value = listOf(kugouItem)
        queueItemFlow.value = kugouItem
        nowPlayingFlow.value = NowPlaying(kugouItem.songId.toString(), kugouItem.title, kugouItem.artist, kugouItem.coverUrl)
        // 专辑经 MockWebServer 真实网络返回，需等待而非仅推进调度器
        awaitState { vm.songDetailState.value.artistAlbums.isNotEmpty() }

        val state = vm.songDetailState.value
        assertTrue(state.isKugou)
        assertFalse(state.isLocalOnly)
        assertTrue(state.isExternal)
        assertEquals("说好不哭", state.resolvedAlbumName)
        assertEquals(0, neteaseDetailCalls.size)
        assertEquals(listOf("101", "102"), state.artists.map { it.rawArtistId })
        assertEquals(listOf("范特西"), state.artistAlbums.map { it.name })

        // 切换到第二位艺人阿信，应走酷狗歌手接口而不是网易云
        vm.selectArtist(1)
        awaitState { vm.songDetailState.value.artistAlbums.map { it.name } == listOf("自传") }
        val afterSwitch = vm.songDetailState.value
        assertEquals(1, afterSwitch.selectedArtistIndex)
        assertEquals(listOf("自传"), afterSwitch.artistAlbums.map { it.name })
        assertTrue(neteaseArtistCalls.isEmpty())

        // 酷狗曲目下载不被 songId <= 0 拦截
        vm.downloadCurrentSong(
            songId = kugouItem.songId,
            songName = kugouItem.title,
            artistName = kugouItem.artist,
            albumName = "",
            coverUrl = kugouItem.coverUrl,
            albumYear = 0,
            level = "lossless"
        )
        advanceUntilIdle()
        assertEquals(1, downloader.singleCalls.size)
        val enqueued = downloader.singleCalls.single().first
        assertEquals(TrackId.kugou("HASH_DUET_1"), enqueued.trackId)
        assertEquals("说好不哭", enqueued.albumName)

        // 真正本地未匹配曲目应判为 isLocalOnly = true 且 isKugou = false
        val localItem = QueueItem(songId = -9999L, title = "本地歌曲", artist = "本地歌手", coverUrl = "", localUri = "file:///music/a.mp3")
        queueFlow.value = listOf(localItem)
        queueItemFlow.value = localItem
        nowPlayingFlow.value = NowPlaying(localItem.songId.toString(), localItem.title, localItem.artist, null)
        advanceUntilIdle()
        val localState = vm.songDetailState.value
        assertTrue(localState.isLocalOnly)
        assertFalse(localState.isKugou)
        assertFalse(localState.isExternal)
    }

    @Test
    fun `PlaylistViewModel 支持酷狗 PlaySource、下载与音质预取，CollectionActionsDelegate 支持 downloadEntity`() = runTest(scheduler) {
        val store = InMemoryPreferencesStore()
        val prefs = UserPreferences(store)
        val settings = SettingsPreferences(store)
        val externalStore = PlaylistExternalTrackStore(store)
        val likeRepo = FakeSongLikeRepository()
        val downloader = RecordingSongDownloader()
        val player = FakePlaybackController()
        val prefetchedCalls = mutableListOf<List<TrackId>>()
        val qualityCache = SongQualityCache(
            enabledFlow = MutableStateFlow(true),
            fetcher = { emptyMap() },
            scope = CoroutineScope(StandardTestDispatcher(scheduler)),
            platformFetcher = { _, ids ->
                prefetchedCalls += ids
                ids.associateWith { "flac" }
            }
        )
        val track1 = kugouTrack("HASH_PL_DL_1", "七里香")
        val kugouPlaylist = UnifiedPlaylist(
            id = PlaylistId.kugou("kpl_88"),
            name = "酷狗测试歌单",
            coverUrl = "https://kg/pl88.jpg",
            tracks = listOf(track1),
            trackCount = 1
        )
        val kugouAlbum = UnifiedAlbumDetail(
            id = AlbumId.kugou("kal_99"),
            name = "酷狗测试专辑",
            coverUrl = "https://kg/al99.jpg",
            tracks = listOf(kugouTrack("HASH_AL_DL_1", "以父之名")),
            trackCount = 1
        )
        val kugouPlaylistRepo = object : PlatformPlaylistRepository {
            override fun getPlaylistDetail(playlistId: PlaylistId) = flowOf(Result.success(kugouPlaylist))
            override fun loadMoreTracks(trackIds: List<TrackId>) = flowOf(Result.success(emptyList<UnifiedTrack>()))
            override fun loadAllTracks(detail: UnifiedPlaylist) = flowOf(Result.success(detail.tracks))
            override fun createPlaylist(platform: MusicPlatform, name: String, isPrivate: Boolean) = flowOf(Result.failure<UnifiedPlaylist>(UnsupportedOperationException()))
            override fun deletePlaylist(playlistId: PlaylistId) = flowOf(Result.success(Unit))
            override fun subscribePlaylist(playlistId: PlaylistId, subscribe: Boolean) = flowOf(Result.success(Unit))
            override fun addTracksToPlaylist(playlistId: PlaylistId, tracks: List<UnifiedTrack>) = flowOf(Result.success(Unit))
            override fun removeTracksFromPlaylist(playlistId: PlaylistId, tracks: List<UnifiedTrack>) = flowOf(Result.success(Unit))
            override fun renamePlaylist(playlistId: PlaylistId, name: String) = flowOf(Result.success(Unit))
            override fun updateDescription(playlistId: PlaylistId, description: String) = flowOf(Result.success(Unit))
            override fun updatePlaylistCover(playlistId: PlaylistId, imageBytes: ByteArray) = flowOf(Result.success(""))
            override fun sortPlaylistTracks(playlistId: PlaylistId, orderedTracks: List<UnifiedTrack>, listVer: Long) = flowOf(Result.success(Unit))
        }
        val kugouAlbumRepo = object : PlatformAlbumRepository {
            override fun getAlbumDetail(albumId: AlbumId) = flowOf(Result.success(kugouAlbum))
            override fun getAlbumSongs(albumId: AlbumId, offset: Int, limit: Int) = flowOf(Result.success(kugouAlbum.tracks))
            override fun subscribeAlbum(albumId: AlbumId, subscribe: Boolean) = flowOf(Result.success(Unit))
        }
        val playlistRouter = PlatformPlaylistRouter(stubProxy(), kugouPlaylistRepo, externalStore)
        val albumRouter = PlatformAlbumRouter(stubProxy(), kugouAlbumRepo)
        val playlistRepo = FakePlaylistRepository()
        val batchActions = TrackBatchActionsDelegate(
            playlistRepository = playlistRepo,
            playerManager = player,
            songDownloadManager = downloader,
            songLikeRepository = likeRepo,
            createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
            ),
            userPlaylistRepository = FakeUserPlaylistRepository(),
            userPreferences = prefs,
            resourceProvider = testResourceProvider,
            externalStore = externalStore,
            platformPlaylistRouter = playlistRouter,
            settingsPreferences = settings
        )
        val vm = trackVm {
            PlaylistViewModel(
                songCollectDelegate = SongCollectDelegate(
                    userPlaylistRepository = FakeUserPlaylistRepository(),
                    playlistRepository = playlistRepo,
                    songLikeRepository = likeRepo,
                    createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                        FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
                    ),
                    userPreferences = prefs,
                    resourceProvider = testResourceProvider,
                    externalStore = externalStore,
                    externalSongLikes = ExternalSongLikes(externalStore, prefs) { emptyList() },
                    settingsPreferences = settings
                ),
                syncProfileAfterLoginUseCase = SyncProfileAfterLoginUseCase(prefs, FakeAuthRepository()),
                loadLikedSongIdsUseCase = LoadLikedSongIdsUseCase(prefs, likeRepo),
                homeRepository = stubProxy(),
                libraryRepository = stubProxy(),
                commentRepository = stubProxy(),
                playlistRepository = playlistRepo,
                songLikeRepository = likeRepo,
                playbackRepository = stubProxy(),
                createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                    FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
                ),
                updatePlaylistCoverUseCase = UpdatePlaylistCoverUseCase(stubProxy(), NosUploadClient(), playlistRepo),
                playerManager = player,
                userPreferences = prefs,
                resourceProvider = testResourceProvider,
                playlistMutationBus = PlaylistMutationBus(),
                searchRepository = stubProxy(),
                songDownloadManager = downloader,
                offlinePlayability = OfflinePlayability(AlwaysOnline(), CachedAudioIndex { emptySet() }),
                trackBatchActions = batchActions,
                externalStore = externalStore,
                pluginContent = PluginContent(ExtensionRegistry()),
                downloadRecognizer = DownloadRecognizer(LocalAudioIndexStore(File("nonexistent_rec_idx")), { emptyList() }, {}, { false }),
                songQualityCache = qualityCache,
                platformPlaylistRouter = playlistRouter,
                platformAlbumRouter = albumRouter,
                settingsPreferences = settings
            )
        }

        vm.loadEntity("kugou:kpl_88", isAlbum = false)
        advanceUntilIdle()

        val state = vm.uiState.value as PlaylistUiState.Success
        val legacyTrack = state.playlist.tracks.single()
        assertEquals(TrackId.kugou("HASH_PL_DL_1"), state.trackIdByLegacyId[legacyTrack.id])
        assertTrue(prefetchedCalls.flatten().contains(TrackId.kugou("HASH_PL_DL_1")))
        assertEquals("flac", qualityCache.get(TrackId.kugou("HASH_PL_DL_1")))

        // 验证 PlaySource 保留 platform 与 rawId
        val sourceCapture = mutableListOf<PlaySource?>()
        val capturingPlayer = object : PlaybackController by FakePlaybackController() {
            override fun playQueue(items: List<QueueItem>, startIndex: Int, playContext: String?, source: PlaySource?, startPositionMs: Long) {
                sourceCapture += source
            }
        }
        val vmWithCapture = trackVm {
            PlaylistViewModel(
                songCollectDelegate = SongCollectDelegate(
                    userPlaylistRepository = FakeUserPlaylistRepository(),
                    playlistRepository = playlistRepo,
                    songLikeRepository = likeRepo,
                    createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                        FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
                    ),
                    userPreferences = prefs,
                    resourceProvider = testResourceProvider,
                    externalStore = externalStore,
                    externalSongLikes = ExternalSongLikes(externalStore, prefs) { emptyList() },
                    settingsPreferences = settings
                ),
                syncProfileAfterLoginUseCase = SyncProfileAfterLoginUseCase(prefs, FakeAuthRepository()),
                loadLikedSongIdsUseCase = LoadLikedSongIdsUseCase(prefs, likeRepo),
                homeRepository = stubProxy(),
                libraryRepository = stubProxy(),
                commentRepository = stubProxy(),
                playlistRepository = playlistRepo,
                songLikeRepository = likeRepo,
                playbackRepository = stubProxy(),
                createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                    FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
                ),
                updatePlaylistCoverUseCase = UpdatePlaylistCoverUseCase(stubProxy(), NosUploadClient(), playlistRepo),
                playerManager = capturingPlayer,
                userPreferences = prefs,
                resourceProvider = testResourceProvider,
                playlistMutationBus = PlaylistMutationBus(),
                searchRepository = stubProxy(),
                songDownloadManager = downloader,
                offlinePlayability = OfflinePlayability(AlwaysOnline(), CachedAudioIndex { emptySet() }),
                trackBatchActions = batchActions,
                externalStore = externalStore,
                pluginContent = PluginContent(ExtensionRegistry()),
                downloadRecognizer = DownloadRecognizer(LocalAudioIndexStore(File("nonexistent_rec_idx")), { emptyList() }, {}, { false }),
                songQualityCache = qualityCache,
                platformPlaylistRouter = playlistRouter,
                platformAlbumRouter = albumRouter,
                settingsPreferences = settings
            )
        }
        vmWithCapture.loadEntity("kugou:kpl_88", isAlbum = false)
        advanceUntilIdle()
        val plTrack = (vmWithCapture.uiState.value as PlaylistUiState.Success).playlist.tracks.single()
        vmWithCapture.playSongInList(plTrack, listOf(plTrack))
        val plSource = sourceCapture.last()
        assertNotNull(plSource)
        assertEquals(MusicPlatform.KUGOU, plSource!!.platform)
        assertEquals("kpl_88", plSource.rawId)
        assertEquals(
            QueueSourceDestination.PlaylistEntity("kugou:kpl_88", isAlbum = false, label = "酷狗测试歌单"),
            resolveQueueSourceDestination(plSource, "酷狗测试歌单", null)
        )

        // 单曲下载与整单下载支持酷狗
        vm.downloadTrack(legacyTrack, "lossless")
        vm.downloadPlaylist(state.playlist.id, state.playlist.name, "exhigh")
        advanceUntilIdle()
        assertEquals(TrackId.kugou("HASH_PL_DL_1"), downloader.singleCalls.single().first.trackId)
        assertEquals(TrackId.kugou("HASH_PL_DL_1"), downloader.batchCalls.single().tracks.single().trackId)

        // CollectionActionsDelegate.downloadEntity 支持酷狗专辑
        val collectionDelegate = CollectionActionsDelegate(
            playlistRepository = playlistRepo,
            playerManager = player,
            songDownloadManager = downloader,
            playlistMutationBus = PlaylistMutationBus(),
            resourceProvider = testResourceProvider,
            platformPlaylistRouter = playlistRouter,
            platformAlbumRouter = albumRouter
        )
        collectionDelegate.downloadEntity("kugou:kal_99", isAlbum = true, level = "lossless", batchTag = "al_99") {}
        assertEquals(TrackId.kugou("HASH_AL_DL_1"), downloader.batchCalls.last().tracks.single().trackId)
        assertEquals("酷狗测试专辑", downloader.batchCalls.last().batchLabel)
    }

    @Test
    fun `PlaylistViewModel 酷狗歌单与排行榜整单下载补全分页并使用稳定 batchTag`() = runTest(scheduler) {
        val store = InMemoryPreferencesStore()
        val prefs = UserPreferences(store)
        val settings = SettingsPreferences(store)
        val externalStore = PlaylistExternalTrackStore(store)
        val likeRepo = FakeSongLikeRepository()
        val downloader = RecordingSongDownloader()
        val player = FakePlaybackController()
        val playlistRepo = FakePlaylistRepository()
        val batchActions = TrackBatchActionsDelegate(
            playlistRepository = playlistRepo,
            playerManager = player,
            songDownloadManager = downloader,
            songLikeRepository = likeRepo,
            createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
            ),
            userPlaylistRepository = FakeUserPlaylistRepository(),
            userPreferences = prefs,
            resourceProvider = testResourceProvider,
            externalStore = externalStore,
            settingsPreferences = settings
        )

        val plTrack1 = kugouTrack("HASH_PG_1", "页1曲目")
        val plTrack2 = kugouTrack("HASH_PG_2", "页2曲目")
        val pagedPlaylist = UnifiedPlaylist(
            id = PlaylistId.kugou("kpl_paged"),
            name = "分页酷狗歌单",
            coverUrl = "https://kg/paged.jpg",
            tracks = listOf(plTrack1),
            trackCount = 2
        )
        var loadAllCalled = 0
        val kugouPlaylistRepo = object : PlatformPlaylistRepository {
            override fun getPlaylistDetail(playlistId: PlaylistId) = flowOf(Result.success(pagedPlaylist))
            override fun loadMoreTracks(trackIds: List<TrackId>) = flowOf(Result.success(emptyList<UnifiedTrack>()))
            override fun loadAllTracks(detail: UnifiedPlaylist): kotlinx.coroutines.flow.Flow<Result<List<UnifiedTrack>>> {
                loadAllCalled++
                return flowOf(Result.success(listOf(plTrack1, plTrack2)))
            }
            override fun createPlaylist(platform: MusicPlatform, name: String, isPrivate: Boolean) = flowOf(Result.failure<UnifiedPlaylist>(UnsupportedOperationException()))
            override fun deletePlaylist(playlistId: PlaylistId) = flowOf(Result.success(Unit))
            override fun subscribePlaylist(playlistId: PlaylistId, subscribe: Boolean) = flowOf(Result.success(Unit))
            override fun addTracksToPlaylist(playlistId: PlaylistId, tracks: List<UnifiedTrack>) = flowOf(Result.success(Unit))
            override fun removeTracksFromPlaylist(playlistId: PlaylistId, tracks: List<UnifiedTrack>) = flowOf(Result.success(Unit))
            override fun renamePlaylist(playlistId: PlaylistId, name: String) = flowOf(Result.success(Unit))
            override fun updateDescription(playlistId: PlaylistId, description: String) = flowOf(Result.success(Unit))
            override fun updatePlaylistCover(playlistId: PlaylistId, imageBytes: ByteArray) = flowOf(Result.success(""))
            override fun sortPlaylistTracks(playlistId: PlaylistId, orderedTracks: List<UnifiedTrack>, listVer: Long) = flowOf(Result.success(Unit))
        }
        val rankTrack1 = kugouTrack("HASH_RK_1", "榜单1")
        val rankTrack2 = kugouTrack("HASH_RK_2", "榜单2")
        val rank = UnifiedRank(
            platform = MusicPlatform.KUGOU,
            id = "kugou:rank:6666",
            rawRankId = 6666L,
            rankCid = 88L,
            name = "酷狗飙升榜",
            coverUrl = ""
        )
        val kugouDiscoverRepo = object : PlatformDiscoverRepository {
            override fun getDailyRecommendSongs(platform: MusicPlatform) = flowOf(Result.success(emptyList<UnifiedDailySong>()))
            override fun getPersonalFmSongs(platform: MusicPlatform, mode: PersonalFmMode) = flowOf(Result.success(emptyList<UnifiedTrack>()))
            override fun trashFmSong(platform: MusicPlatform, track: UnifiedTrack, playedSeconds: Long) = flowOf(Result.success(Unit))
            override fun getRecommendedPlaylists(platform: MusicPlatform, page: Int, pageSize: Int, categoryId: Int, sort: Int) =
                flowOf(Result.failure<UnifiedDiscoverPlaylistPage>(UnsupportedOperationException()))
            override fun getRankList(platform: MusicPlatform) = flowOf(Result.success(listOf(rank)))
            override fun getRankTracks(rank: UnifiedRank, page: Int, pageSize: Int) = flowOf(
                Result.success(
                    if (page == 1) {
                        UnifiedRankTracksPage(rank = rank, tracks = listOf(rankTrack1), totalCount = 2, page = 1, hasMore = true)
                    } else {
                        UnifiedRankTracksPage(rank = rank, tracks = listOf(rankTrack2), totalCount = 2, page = 2, hasMore = false)
                    }
                )
            )
            override fun getDiscoverFeed(platform: MusicPlatform, refresh: Boolean) = flowOf(Result.failure<UnifiedDiscoverFeed>(UnsupportedOperationException()))
        }

        val vm = trackVm {
            PlaylistViewModel(
                songCollectDelegate = SongCollectDelegate(
                    userPlaylistRepository = FakeUserPlaylistRepository(),
                    playlistRepository = playlistRepo,
                    songLikeRepository = likeRepo,
                    createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                        FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
                    ),
                    userPreferences = prefs,
                    resourceProvider = testResourceProvider,
                    externalStore = externalStore,
                    externalSongLikes = ExternalSongLikes(externalStore, prefs) { emptyList() },
                    settingsPreferences = settings
                ),
                syncProfileAfterLoginUseCase = SyncProfileAfterLoginUseCase(prefs, FakeAuthRepository()),
                loadLikedSongIdsUseCase = LoadLikedSongIdsUseCase(prefs, likeRepo),
                homeRepository = stubProxy(),
                libraryRepository = stubProxy(),
                commentRepository = stubProxy(),
                playlistRepository = playlistRepo,
                songLikeRepository = likeRepo,
                playbackRepository = stubProxy(),
                createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                    FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
                ),
                updatePlaylistCoverUseCase = UpdatePlaylistCoverUseCase(stubProxy(), NosUploadClient(), playlistRepo),
                playerManager = player,
                userPreferences = prefs,
                resourceProvider = testResourceProvider,
                playlistMutationBus = PlaylistMutationBus(),
                searchRepository = stubProxy(),
                songDownloadManager = downloader,
                offlinePlayability = OfflinePlayability(AlwaysOnline(), CachedAudioIndex { emptySet() }),
                trackBatchActions = batchActions,
                externalStore = externalStore,
                pluginContent = PluginContent(ExtensionRegistry()),
                downloadRecognizer = DownloadRecognizer(LocalAudioIndexStore(File("nonexistent_rec_idx")), { emptyList() }, {}, { false }),
                platformPlaylistRouter = PlatformPlaylistRouter(stubProxy(), kugouPlaylistRepo, externalStore),
                platformDiscoverRouter = PlatformDiscoverRouter(stubProxy(), kugouDiscoverRepo, isKugouEnabled = { true }),
                settingsPreferences = settings
            )
        }

        // 1. 酷狗歌单整单下载应拉取全部分页并使用稳定 entityId batchTag
        vm.loadEntity("kugou:kpl_paged", isAlbum = false)
        advanceUntilIdle()
        val plState = vm.uiState.value as PlaylistUiState.Success
        vm.downloadPlaylist(plState.playlist.id, plState.playlist.name, "lossless")
        advanceUntilIdle()
        assertEquals(1, loadAllCalled)
        val plBatch = downloader.batchCalls.last()
        assertEquals("playlist_kugou:kpl_paged", plBatch.batchTag)
        assertEquals(listOf(TrackId.kugou("HASH_PG_1"), TrackId.kugou("HASH_PG_2")), plBatch.tracks.map { it.trackId })

        // 2. 多选批量下载同样使用稳定 batchTag 并映射酷狗曲目
        val track2LegacyId = (vm.uiState.value as PlaylistUiState.Success).playlist.tracks.last().id
        vm.enterSelection()
        vm.toggleSelected(track2LegacyId)
        vm.batchDownload("exhigh")
        advanceUntilIdle()
        val selBatch = downloader.batchCalls.last()
        assertEquals("playlist_kugou:kpl_paged", selBatch.batchTag)
        assertEquals(listOf(TrackId.kugou("HASH_PG_2")), selBatch.tracks.map { it.trackId })

        // 3. 酷狗排行榜整单下载应翻页补全全部曲目
        val rankEntityId = kugouRankEntityId(rank)
        vm.loadEntity(rankEntityId, isAlbum = false)
        advanceUntilIdle()
        val rkState = vm.uiState.value as PlaylistUiState.Success
        vm.downloadPlaylist(rkState.playlist.id, rkState.playlist.name, "lossless")
        advanceUntilIdle()
        val rkBatch = downloader.batchCalls.last()
        assertEquals("playlist_$rankEntityId", rkBatch.batchTag)
        assertEquals(listOf(TrackId.kugou("HASH_RK_1"), TrackId.kugou("HASH_RK_2")), rkBatch.tracks.map { it.trackId })
    }

    @Test
    fun `HomeViewModel 支持 showRecentPlay 门控、排行榜下一首与酷狗推荐歌单翻页`() = runTest(scheduler) {
        val store = InMemoryPreferencesStore()
        val prefs = UserPreferences(store)
        val settings = SettingsPreferences(store)
        val playbackPrefs = PlaybackPreferences(store)
        val account = StoredAccount(10086L, "酷狗测试", platform = MusicPlatform.KUGOU, platformUid = "10086")
        prefs.upsertPlatformAccount(account, activate = true)
        prefs.setCurrentPlatform(MusicPlatform.KUGOU)
        playbackPrefs.recordRecentPlaylist(
            LocalRecentPlaylist(
                id = 0L,
                name = "最近酷狗歌单",
                coverUrl = "https://kg/rec_pl.jpg",
                playTime = 5000L,
                platform = MusicPlatform.KUGOU,
                rawId = "rec_1",
                accountKey = account.accountId.canonical,
                kind = PlaySource.Kind.PLAYLIST
            )
        )

        val rank = UnifiedRank(MusicPlatform.KUGOU, "kugou:rank:666", 666L, 10L, "热歌榜", "https://kg/r.jpg")
        val p1 = UnifiedPlaylist(PlaylistId.kugou("pl_1"), "歌单1", "https://kg/p1.jpg")
        val p2 = UnifiedPlaylist(PlaylistId.kugou("pl_2"), "歌单2", "https://kg/p2.jpg")
        val rankTrack = kugouTrack("HASH_RANK_1", "榜单首曲")
        val discoverRepo = object : PlatformDiscoverRepository {
            override fun getDailyRecommendSongs(platform: MusicPlatform) = flowOf(Result.success(emptyList<UnifiedDailySong>()))
            override fun getPersonalFmSongs(platform: MusicPlatform, mode: PersonalFmMode) = flowOf(Result.success(emptyList<UnifiedTrack>()))
            override fun trashFmSong(platform: MusicPlatform, track: UnifiedTrack, playedSeconds: Long) = flowOf(Result.success(Unit))
            override fun getRecommendedPlaylists(platform: MusicPlatform, page: Int, pageSize: Int, categoryId: Int, sort: Int) =
                flowOf(Result.success(UnifiedDiscoverPlaylistPage(playlists = listOf(p2), page = page, hasMore = false)))
            override fun getRankList(platform: MusicPlatform) = flowOf(Result.success(listOf(rank)))
            override fun getRankTracks(rank: UnifiedRank, page: Int, pageSize: Int) =
                flowOf(Result.success(UnifiedRankTracksPage(rank = rank, tracks = listOf(rankTrack), hasMore = false)))
            override fun getDiscoverFeed(platform: MusicPlatform, refresh: Boolean) = flowOf(
                Result.success(
                    UnifiedDiscoverFeed(
                        platform = MusicPlatform.KUGOU,
                        recommendPlaylists = listOf(p1),
                        toplists = listOf(rank),
                        recommendPlaylistsHasMore = true
                    )
                )
            )
        }

        val playNextCalls = mutableListOf<List<QueueItem>>()
        val player = object : PlaybackController by FakePlaybackController() {
            override fun addToPlayNext(items: List<QueueItem>) {
                playNextCalls += items
            }
        }
        val externalStore = PlaylistExternalTrackStore(store)
        val playlistRepo = FakePlaylistRepository()
        val likeRepo = FakeSongLikeRepository()
        val authRepo = FakeAuthRepository()
        val vm = trackVm {
            HomeViewModel(
                syncProfileAfterLoginUseCase = SyncProfileAfterLoginUseCase(prefs, authRepo),
                accountSwitcher = AccountSwitcher(prefs, authRepo),
                playbackRepository = stubProxy(),
                homeRepository = stubProxy(),
                recentRepository = stubProxy(),
                playerManager = player,
                userPreferences = prefs,
                authRepository = authRepo,
                resourceProvider = testResourceProvider,
                loadLikedSongIdsUseCase = LoadLikedSongIdsUseCase(prefs, likeRepo),
                songLikeRepository = likeRepo,
                songCollectDelegate = SongCollectDelegate(
                    userPlaylistRepository = FakeUserPlaylistRepository(),
                    playlistRepository = playlistRepo,
                    songLikeRepository = likeRepo,
                    createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                        FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
                    ),
                    userPreferences = prefs,
                    resourceProvider = testResourceProvider,
                    externalStore = externalStore,
                    externalSongLikes = ExternalSongLikes(externalStore, prefs) { emptyList() },
                    settingsPreferences = settings
                ),
                podcastPlayer = PodcastPlayerController(
                    CoroutineScope(StandardTestDispatcher(scheduler)),
                    FakePodcastRepository(),
                    prefs,
                    player,
                    testResourceProvider
                ),
                playlistRepository = playlistRepo,
                onlineState = AlwaysOnline(),
                userPlaylistRepository = FakeUserPlaylistRepository(),
                songDownloadManager = FakeSongDownloader(),
                playlistMutationBus = PlaylistMutationBus(),
                settingsPreferences = settings,
                playbackPreferences = playbackPrefs,
                platformDiscoverRouter = PlatformDiscoverRouter(discoverRepo, discoverRepo)
            )
        }
        advanceUntilIdle()

        assertTrue(vm.sections.value.any { it is HomeSection.Quick })
        settings.saveHomeRecentPlayEnabled(false)
        advanceUntilIdle()
        assertFalse(vm.sections.value.any { it is HomeSection.Quick })

        // 榜单卡片加入下一首播放
        val rankCard = vm.sections.value.filterIsInstance<HomeSection.Shelf>()
            .flatMap { it.cards }
            .first { it.kind == HomeCardKind.RANK }
        vm.addCardToPlayNext(rankCard)
        advanceUntilIdle()
        assertEquals(TrackId.kugou("HASH_RANK_1"), playNextCalls.single().single().trackId)

        // 酷狗推荐歌单翻页
        assertTrue((vm.uiState.value as HomeUiState.Success).data.hasMore)
        vm.loadMoreShelves()
        advanceUntilIdle()
        val afterMore = (vm.uiState.value as HomeUiState.Success).data
        assertEquals(listOf("pl_1", "pl_2"), afterMore.kugouPlaylists.map { it.id.rawId })
        assertFalse(afterMore.hasMore)
    }

    @Test
    fun `KugouPlatformDiscoverRepository 透传 categoryId 与 sort 参数`() = runTest {
        val store = InMemoryPreferencesStore()
        val prefs = UserPreferences(store)
        val (config, gateway) = createGateway(store)
        val deviceStore = KugouDeviceStore(store)
        val service = KugouDiscoverService(config, deviceStore, gateway, prefs)
        val repo = KugouPlatformDiscoverRepository(service)

        var capturedBody = ""
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                capturedBody = request.body.readUtf8()
                return MockResponse().setResponseCode(200).setBody(
                    """{"status":1,"error_code":0,"data":{"special_list":[]}}"""
                )
            }
        }

        val res = repo.getRecommendedPlaylists(
            platform = MusicPlatform.KUGOU,
            page = 2,
            pageSize = 20,
            categoryId = 18,
            sort = 6
        ).first()
        assertTrue(res.isSuccess)
        assertTrue(capturedBody.contains("\"categoryid\":18") || capturedBody.contains("\"categoryid\":\"18\""))
        assertTrue(capturedBody.contains("\"sort\":6"))
        assertTrue(capturedBody.contains("\"page\":2"))
    }

    @Test
    fun `KugouPlatformSearchRepository 与 SearchViewModel 支持歌词搜歌与音质预取`() = runTest(scheduler) {
        val store = InMemoryPreferencesStore()
        val prefs = UserPreferences(store)
        val settings = SettingsPreferences(store)
        prefs.upsertPlatformAccount(StoredAccount(1L, "酷狗", platform = MusicPlatform.KUGOU, platformUid = "1"), activate = true)
        prefs.setCurrentPlatform(MusicPlatform.KUGOU)
        val (config, gateway) = createGateway(store)
        val searchService = KugouSearchService(config, gateway)
        val kugouSearchRepo = KugouPlatformSearchRepository(searchService)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return MockResponse().setResponseCode(200).setBody(
                    """
                    {
                      "status": 1,
                      "error_code": 0,
                      "data": {
                        "total": 1,
                        "lists": [
                          {
                            "FileHash": "HASH_LYRIC_1",
                            "SongName": "晴天",
                            "SingerName": "周杰伦",
                            "AlbumName": "叶惠美",
                            "AlbumID": "9001",
                            "Duration": 269,
                            "lyric": "故事的小黄花\n从出生那年就飘着"
                          }
                        ]
                      }
                    }
                    """.trimIndent()
                )
            }
        }

        val repoPage = kugouSearchRepo.search(MusicPlatform.KUGOU, "小黄花", UnifiedSearchType.LYRIC).first().getOrThrow()
        val lyricItem = repoPage.items.single() as UnifiedSearchResultItem.LyricItem
        assertEquals(TrackId.kugou("HASH_LYRIC_1"), lyricItem.track.id)
        assertTrue(lyricItem.matchedLyric.contains("小黄花"))

        val prefetched = mutableListOf<TrackId>()
        val qualityCache = SongQualityCache(
            enabledFlow = MutableStateFlow(true),
            fetcher = { emptyMap() },
            scope = CoroutineScope(StandardTestDispatcher(scheduler)),
            platformFetcher = { _, ids ->
                prefetched += ids
                ids.associateWith { "exhigh" }
            }
        )
        val searchRouter = PlatformSearchRouter(stubProxy(), kugouSearchRepo)
        val searchHistory = com.lin0721.linmusic.feature.search.data.SearchHistoryPreferences(store)
        val likeRepo = FakeSongLikeRepository()
        val playlistRepo = FakePlaylistRepository()
        val externalStore = PlaylistExternalTrackStore(store)
        val vm = trackVm {
            SearchViewModel(
                repository = object : SearchRepository {
                    override fun getDefaultSearchKeyword() = flowOf(Result.success(""))
                    override fun getHotSearches() = flowOf(Result.success(emptyList<HotSearch>()))
                    override fun getPlaylistTags() = flowOf(Result.success(emptyList<PlaylistTag>()))
                    override fun getPlaylistsByCategory(category: String, cursor: Long, limit: Int) =
                        flowOf(Result.failure<com.lin0721.linmusic.feature.search.domain.PlaylistCategoryPage>(UnsupportedOperationException()))
                    override fun getSuggestions(keyword: String) = flowOf(Result.success(emptyList<SearchSuggestion>()))
                    override fun search(keyword: String, type: SearchType, offset: Int, limit: Int) =
                        flowOf(Result.success(SearchPageResult(emptyList(), 0, false, 0)))
                },
                historyPreferences = searchHistory,
                playerManager = FakePlaybackController(),
                userPreferences = prefs,
                resourceProvider = testResourceProvider,
                songCollectDelegate = SongCollectDelegate(
                    userPlaylistRepository = FakeUserPlaylistRepository(),
                    playlistRepository = playlistRepo,
                    songLikeRepository = likeRepo,
                    createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                        FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
                    ),
                    userPreferences = prefs,
                    resourceProvider = testResourceProvider,
                    externalStore = externalStore,
                    externalSongLikes = ExternalSongLikes(externalStore, prefs) { emptyList() },
                    settingsPreferences = settings
                ),
                loadLikedSongIdsUseCase = LoadLikedSongIdsUseCase(prefs, likeRepo),
                songLikeRepository = likeRepo,
                syncProfileAfterLoginUseCase = SyncProfileAfterLoginUseCase(prefs, FakeAuthRepository()),
                settingsPreferences = settings,
                artistRepository = stubProxy(),
                songQualityCache = qualityCache,
                platformSearchRouter = searchRouter
            )
        }
        advanceUntilIdle()
        vm.selectKugouType(KugouSearchType.LYRIC)
        vm.searchWithKeyword("小黄花")
        awaitState { vm.kugouResultsByType.getValue(KugouSearchType.LYRIC).value is SearchResultsUiState.Success }

        val lyricState = vm.kugouResultsByType.getValue(KugouSearchType.LYRIC).value as SearchResultsUiState.Success
        val uiItem = lyricState.items.single() as SearchResultItem.LyricItem
        assertEquals("晴天", uiItem.track.name)
        assertTrue(uiItem.matchedLyric.contains("小黄花"))
        assertEquals(TrackId.kugou("HASH_LYRIC_1"), lyricState.trackIdByLegacyId[uiItem.track.id])
        assertTrue(prefetched.contains(TrackId.kugou("HASH_LYRIC_1")))
    }

    @Test
    fun `KugouPlatformCommentRepository 与 CommentsSectionController 支持最热与最新排序切换`() = runTest(scheduler) {
        val store = InMemoryPreferencesStore()
        val prefs = UserPreferences(store)
        val (config, gateway) = createGateway(store)
        val deviceStore = KugouDeviceStore(store)
        val commentService = KugouCommentService(config, deviceStore, gateway, prefs)
        val repo = KugouPlatformCommentRepository(commentService)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return MockResponse().setResponseCode(200).setBody(
                    """
                    {
                      "status": 1,
                      "err_code": 0,
                      "special_id": "sp_1",
                      "weightList": [
                        {"id": "101", "user_id": "1", "user_name": "热评用户", "content": "这是最热评论", "like_num": 500, "addtime": "2025-01-01 00:00:00"}
                      ],
                      "list": [
                        {"id": "202", "user_id": "2", "user_name": "新评用户", "content": "这是最新评论", "like_num": 2, "addtime": "2025-01-02 00:00:00"}
                      ],
                      "count": 2
                    }
                    """.trimIndent()
                )
            }
        }

        val controller = CommentsSectionController(
            scope = CoroutineScope(StandardTestDispatcher(scheduler)),
            repository = stubProxy(),
            onToast = {},
            resourceProvider = testResourceProvider,
            platformCommentRouter = PlatformCommentRouter(repo, repo, repo)
        )

        controller.loadTarget(CommentTarget.TrackTarget(TrackId.kugou("HASH_CMT"), kugouMixSongId = 12345L))
        awaitState { controller.commentsState.value is CommentsState.Success }
        val recState = controller.commentsState.value as CommentsState.Success
        assertTrue(recState.supportsSort)
        assertEquals(listOf("这是最热评论"), recState.hotComments.map { it.content })
        assertEquals(listOf("这是最新评论"), recState.comments.map { it.content })

        controller.changeSort(CommentSortType.HOT)
        awaitState {
            val s = controller.commentsState.value as? CommentsState.Success
            s != null && s.hotComments.isEmpty() && s.comments.map { it.content } == listOf("这是最热评论")
        }
        val hotState = controller.commentsState.value as CommentsState.Success
        assertTrue(hotState.hotComments.isEmpty())
        assertEquals(listOf("这是最热评论"), hotState.comments.map { it.content })

        controller.changeSort(CommentSortType.LATEST)
        awaitState {
            val s = controller.commentsState.value as? CommentsState.Success
            s != null && s.hotComments.isEmpty() && s.comments.map { it.content } == listOf("这是最新评论")
        }
        val latestState = controller.commentsState.value as CommentsState.Success
        assertTrue(latestState.hotComments.isEmpty())
        assertEquals(listOf("这是最新评论"), latestState.comments.map { it.content })
    }

    @Test
    fun `KugouPlatformLibraryRepository 支持播放历史 bp 游标翻页与 LibraryViewModel 支持酷狗下载与最近刷新`() = runTest(scheduler) {
        val store = InMemoryPreferencesStore()
        val prefs = UserPreferences(store)
        val settings = SettingsPreferences(store)
        val playbackPrefs = PlaybackPreferences(store)
        val account = StoredAccount(10086L, "酷狗测试", platform = MusicPlatform.KUGOU, platformUid = "10086", credentials = mapOf("token" to "tk", "userid" to "10086"))
        prefs.upsertPlatformAccount(account, activate = true)
        prefs.setCurrentPlatform(MusicPlatform.KUGOU)
        val (config, gateway) = createGateway(store)
        val deviceStore = KugouDeviceStore(store)
        val playlistService = KugouPlaylistService(config, gateway, prefs)
        val artistService = KugouArtistService(config, deviceStore, gateway, prefs)
        val playbackService = KugouPlaybackService(config, deviceStore, gateway, prefs)
        val libRepo = KugouPlatformLibraryRepository(playlistService, artistService, playbackService)

        val historyRequests = mutableListOf<String>()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val body = request.body.readUtf8()
                return when (request.requestUrl?.encodedPath) {
                    "/playhistory/v1/get_songs" -> {
                        historyRequests += body
                        if (!body.contains("\"bp\":\"cursor_p2\"")) {
                            MockResponse().setResponseCode(200).setBody(
                                """{"status":1,"error_code":0,"data":{"bp":"cursor_p2","has_more":1,"songs":[{"hash":"HASH_HIS_1","songname":"历史一","singername":"歌手一","duration":200,"cover":"https://kg/h1.jpg"}]}}"""
                            )
                        } else {
                            MockResponse().setResponseCode(200).setBody(
                                """{"status":1,"error_code":0,"data":{"bp":"","has_more":0,"songs":[{"hash":"HASH_HIS_2","songname":"历史二","singername":"歌手二","duration":210,"cover":"https://kg/h2.jpg"}]}}"""
                            )
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val p1 = libRepo.getUserRecordPage(account.accountId, cursor = null).first().getOrThrow()
        assertEquals(listOf("hash_his_1"), p1.tracks.map { it.track.id.rawId })
        assertEquals("cursor_p2", p1.nextCursor)
        assertTrue(p1.hasMore)

        val p2 = libRepo.getUserRecordPage(account.accountId, cursor = p1.nextCursor).first().getOrThrow()
        assertEquals(listOf("hash_his_2"), p2.tracks.map { it.track.id.rawId })
        assertFalse(p2.hasMore)

        val allHistory = libRepo.getUserRecord(account.accountId).first().getOrThrow()
        assertEquals(listOf("hash_his_1", "hash_his_2"), allHistory.map { it.track.id.rawId })

        // LibraryViewModel 酷狗整单下载与 refreshRecentPlaylists
        val downloader = RecordingSongDownloader()
        val kugouPl = UnifiedPlaylist(
            id = PlaylistId.kugou("kpl_lib_1"),
            name = "库歌单",
            tracks = listOf(kugouTrack("HASH_LIB_1", "稻香")),
            trackCount = 1
        )
        val kugouLibStub = object : PlatformLibraryRepository {
            override fun getUserPlaylists(accountId: AccountId, limit: Int) = flowOf(
                Result.success(listOf(UnifiedUserPlaylist(id = kugouPl.id, name = kugouPl.name, coverUrl = "https://kg/lib1.jpg")))
            )
            override fun getFavoriteArtists(platform: MusicPlatform) = flowOf(Result.success(emptyList<UnifiedArtist>()))
            override fun getCollectedAlbums(platform: MusicPlatform, limit: Int) = flowOf(Result.success(emptyList<UnifiedCollectedAlbum>()))
            override fun getUserRecord(accountId: AccountId, type: Int) = flowOf(
                Result.success(listOf(UnifiedUserRecordTrack(kugouTrack("HASH_REC_NEW", "新歌").copy(coverUrl = "https://kg/newrec.jpg"), 1)))
            )
            override fun getUserSubcount(platform: MusicPlatform) = flowOf(Result.success(UnifiedUserSubcount()))
            override fun updatePlaylistOrder(platform: MusicPlatform, playlistIds: List<PlaylistId>) = flowOf(Result.success(Unit))
            override fun setPlaylistTop(playlistId: PlaylistId, top: Boolean) = flowOf(Result.success(Unit))
        }
        val kugouPlaylistStub = object : PlatformPlaylistRepository {
            override fun getPlaylistDetail(playlistId: PlaylistId) = flowOf(Result.success(kugouPl))
            override fun loadMoreTracks(trackIds: List<TrackId>) = flowOf(Result.success(emptyList<UnifiedTrack>()))
            override fun loadAllTracks(detail: UnifiedPlaylist) = flowOf(Result.success(detail.tracks))
            override fun createPlaylist(platform: MusicPlatform, name: String, isPrivate: Boolean) = flowOf(Result.failure<UnifiedPlaylist>(UnsupportedOperationException()))
            override fun deletePlaylist(playlistId: PlaylistId) = flowOf(Result.success(Unit))
            override fun subscribePlaylist(playlistId: PlaylistId, subscribe: Boolean) = flowOf(Result.success(Unit))
            override fun addTracksToPlaylist(playlistId: PlaylistId, tracks: List<UnifiedTrack>) = flowOf(Result.success(Unit))
            override fun removeTracksFromPlaylist(playlistId: PlaylistId, tracks: List<UnifiedTrack>) = flowOf(Result.success(Unit))
            override fun renamePlaylist(playlistId: PlaylistId, name: String) = flowOf(Result.success(Unit))
            override fun updateDescription(playlistId: PlaylistId, description: String) = flowOf(Result.success(Unit))
            override fun updatePlaylistCover(playlistId: PlaylistId, imageBytes: ByteArray) = flowOf(Result.success(""))
            override fun sortPlaylistTracks(playlistId: PlaylistId, orderedTracks: List<UnifiedTrack>, listVer: Long) = flowOf(Result.success(Unit))
        }
        val externalStore = PlaylistExternalTrackStore(store)
        val playlistRecordedFlow = MutableSharedFlow<Long>(extraBufferCapacity = 1)
        val playbackRepo = object : PlaybackRepository by stubProxy() {
            override val playlistRecorded: SharedFlow<Long> = playlistRecordedFlow
        }
        val libVm = trackVm {
            LibraryViewModel(
                syncProfileAfterLoginUseCase = SyncProfileAfterLoginUseCase(prefs, FakeAuthRepository()),
                createRepository = FakeCreateRepository(),
                libraryRepository = stubProxy(),
                playlistRepository = FakePlaylistRepository(),
                artistRepository = stubProxy(),
                userPlaylistRepository = FakeUserPlaylistRepository(),
                userArtistRepository = object : UserArtistRepository {
                    override fun getFavoriteArtists() = flowOf(Result.success(emptyList<ArtistInfo>()))
                },
                userPreferences = prefs,
                playerManager = FakePlaybackController(),
                libraryPreferences = object : LibraryPreferences {
                    override fun pinnedIds(uid: Long) = emptySet<String>()
                    override fun setPinnedIds(uid: Long, ids: Set<String>) = Unit
                    override fun customPlaylistOrder(uid: Long) = emptyList<String>()
                    override fun setCustomPlaylistOrder(uid: Long, order: List<String>) = Unit
                    override fun sortOrderName() = null
                    override fun setSortOrderName(name: String) = Unit
                    override fun isGridView() = false
                    override fun setGridView(isGrid: Boolean) = Unit
                },
                resourceProvider = testResourceProvider,
                playlistMutationBus = PlaylistMutationBus(),
                songDownloadManager = downloader,
                recentRepository = stubProxy(),
                playbackRepository = playbackRepo,
                onlineState = AlwaysOnline(),
                updatePlaylistCoverUseCase = UpdatePlaylistCoverUseCase(stubProxy(), NosUploadClient(), FakePlaylistRepository()),
                externalStore = externalStore,
                platformLibraryRouter = PlatformLibraryRouter(stubProxy(), kugouLibStub),
                platformPlaylistRouter = PlatformPlaylistRouter(stubProxy(), kugouPlaylistStub, externalStore),
                settingsPreferences = settings,
                playbackPreferences = playbackPrefs
            )
        }
        advanceUntilIdle()

        val libSuccess = libVm.uiState.value as LibraryUiState.Success
        val plItem = libSuccess.allItems.first { it.entityId == kugouPl.id.canonical }
        libVm.downloadLibraryItem(plItem, "lossless")
        libVm.downloadEntity(KUGOU_RECENT_PLAYLIST_ID, isAlbum = false, level = "exhigh")
        advanceUntilIdle()
        assertEquals(2, downloader.batchCalls.size)
        assertEquals(TrackId.kugou("HASH_LIB_1"), downloader.batchCalls[0].tracks.single().trackId)
        assertEquals(TrackId.kugou("HASH_REC_NEW"), downloader.batchCalls[1].tracks.single().trackId)

        // 记录酷狗歌单播放时间并触发 playlistRecorded -> refreshRecentPlaylists
        playbackPrefs.recordRecentPlaylist(
            LocalRecentPlaylist(
                id = 0L,
                name = kugouPl.name,
                coverUrl = "",
                playTime = 99_999L,
                platform = MusicPlatform.KUGOU,
                rawId = kugouPl.id.rawId,
                accountKey = account.accountId.canonical,
                kind = PlaySource.Kind.PLAYLIST
            )
        )
        playlistRecordedFlow.emit(1L)
        advanceUntilIdle()
        val updatedPl = (libVm.uiState.value as LibraryUiState.Success).allItems.first { it.entityId == kugouPl.id.canonical }
        assertEquals(99_999L, updatedPl.lastPlayTime)
    }

    @Test
    fun `ArtistViewModel 与 RecentPlayViewModel 为酷狗曲目预取音质并暴露 trackIdByLegacyId`() = runTest(scheduler) {
        val store = InMemoryPreferencesStore()
        val prefs = UserPreferences(store)
        val settings = SettingsPreferences(store)
        val account = StoredAccount(10086L, "酷狗测试", platform = MusicPlatform.KUGOU, platformUid = "10086")
        prefs.upsertPlatformAccount(account, activate = true)
        prefs.setCurrentPlatform(MusicPlatform.KUGOU)

        val prefetchedIds = mutableListOf<TrackId>()
        val qualityCache = SongQualityCache(
            enabledFlow = MutableStateFlow(true),
            fetcher = { emptyMap() },
            scope = CoroutineScope(StandardTestDispatcher(scheduler)),
            platformFetcher = { _, ids ->
                prefetchedIds += ids
                ids.associateWith { "hires" }
            }
        )

        val artTrack = kugouTrack("HASH_ART_Q_1", "七里香")
        val kugouArtistRepo = object : PlatformArtistRepository {
            override fun getArtistDetail(artistId: ArtistId) = flowOf(Result.success(UnifiedArtistDetail(artistId, "周杰伦", "", "", "", 10, 100, 999L, false)))
            override fun getArtistTopSongs(artistId: ArtistId) = flowOf(Result.success(listOf(artTrack)))
            override fun getArtistAllSongs(artistId: ArtistId, offset: Int, limit: Int, order: String) =
                flowOf(Result.success(UnifiedArtistSongsPage(listOf(artTrack), false)))
            override fun getArtistAlbums(artistId: ArtistId, offset: Int, limit: Int, order: String) =
                flowOf(Result.success(UnifiedArtistAlbumsPage(emptyList(), false)))
            override fun getSimilarArtists(artistId: ArtistId) = flowOf(Result.success(emptyList<UnifiedArtist>()))
            override fun subscribeArtist(artistId: ArtistId, subscribe: Boolean) = flowOf(Result.success(Unit))
            override fun checkArtistFollowed(artistId: ArtistId) = flowOf(Result.success(false))
            override fun getArtistFansCount(artistId: ArtistId) = flowOf(Result.success(0L))
        }
        val likeRepo = FakeSongLikeRepository()
        val playlistRepo = FakePlaylistRepository()
        val externalStore = PlaylistExternalTrackStore(store)
        val artistVm = trackVm {
            ArtistViewModel(
                songCollectDelegate = SongCollectDelegate(
                    userPlaylistRepository = FakeUserPlaylistRepository(),
                    playlistRepository = playlistRepo,
                    songLikeRepository = likeRepo,
                    createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                        FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
                    ),
                    userPreferences = prefs,
                    resourceProvider = testResourceProvider,
                    externalStore = externalStore,
                    externalSongLikes = ExternalSongLikes(externalStore, prefs) { emptyList() },
                    settingsPreferences = settings
                ),
                syncProfileAfterLoginUseCase = SyncProfileAfterLoginUseCase(prefs, FakeAuthRepository()),
                loadLikedSongIdsUseCase = LoadLikedSongIdsUseCase(prefs, likeRepo),
                artistRepository = stubProxy(),
                songLikeRepository = likeRepo,
                playerManager = FakePlaybackController(),
                userPreferences = prefs,
                resourceProvider = testResourceProvider,
                searchRepository = stubProxy(),
                trackBatchActions = TrackBatchActionsDelegate(
                    playlistRepository = playlistRepo,
                    playerManager = FakePlaybackController(),
                    songDownloadManager = FakeSongDownloader(),
                    songLikeRepository = likeRepo,
                    createPlaylistAndAddSongUseCase = CreatePlaylistAndAddSongUseCase(
                        FakeCreateRepository(), playlistRepo, PlaylistMutationBus()
                    ),
                    userPlaylistRepository = FakeUserPlaylistRepository(),
                    userPreferences = prefs,
                    resourceProvider = testResourceProvider,
                    externalStore = externalStore,
                    settingsPreferences = settings
                ),
                songQualityCache = qualityCache,
                platformArtistRouter = PlatformArtistRouter(stubProxy(), kugouArtistRepo),
                settingsPreferences = settings
            )
        }
        artistVm.loadArtistData("kugou:3520")
        advanceUntilIdle()
        val artSuccess = artistVm.uiState.value as ArtistUiState.Success
        val artDisplay = artSuccess.topSongs.single()
        assertEquals(TrackId.kugou("HASH_ART_Q_1"), artSuccess.trackIdByLegacyId[artDisplay.id])
        assertTrue(prefetchedIds.contains(TrackId.kugou("HASH_ART_Q_1")))

        val recTrack = kugouTrack("HASH_REC_Q_1", "兰亭序")
        val recLibRepo = object : PlatformLibraryRepository {
            override fun getUserPlaylists(accountId: AccountId, limit: Int) = flowOf(Result.success(emptyList<UnifiedUserPlaylist>()))
            override fun getFavoriteArtists(platform: MusicPlatform) = flowOf(Result.success(emptyList<UnifiedArtist>()))
            override fun getCollectedAlbums(platform: MusicPlatform, limit: Int) = flowOf(Result.success(emptyList<UnifiedCollectedAlbum>()))
            override fun getUserRecord(accountId: AccountId, type: Int) = flowOf(Result.success(listOf(UnifiedUserRecordTrack(recTrack, 2))))
            override fun getUserSubcount(platform: MusicPlatform) = flowOf(Result.success(UnifiedUserSubcount()))
            override fun updatePlaylistOrder(platform: MusicPlatform, playlistIds: List<PlaylistId>) = flowOf(Result.success(Unit))
            override fun setPlaylistTop(playlistId: PlaylistId, top: Boolean) = flowOf(Result.success(Unit))
        }
        val recentVm = trackVm {
            RecentPlayViewModel(
                recentRepository = object : RecentRepository {
                    override fun getRecentSongs() = flowOf(Result.success(emptyList<RecentSong>()))
                    override fun getRecentPlaylists() = flowOf(Result.success(emptyList<RecentPlaylist>()))
                    override fun getRecentAlbums() = flowOf(Result.success(emptyList<RecentAlbum>()))
                },
                playerManager = FakePlaybackController(),
                resourceProvider = testResourceProvider,
                songQualityCache = qualityCache,
                userPreferences = prefs,
                playbackPreferences = PlaybackPreferences(store),
                platformLibraryRepository = recLibRepo
            )
        }
        advanceUntilIdle()
        val recSuccess = recentVm.uiState.value as RecentPlayUiState.Success
        val recDisplay = recSuccess.songs.single().track
        assertEquals(TrackId.kugou("HASH_REC_Q_1"), recSuccess.trackIdByLegacyId[recDisplay.id])
        assertTrue(prefetchedIds.contains(TrackId.kugou("HASH_REC_Q_1")))
    }
}
