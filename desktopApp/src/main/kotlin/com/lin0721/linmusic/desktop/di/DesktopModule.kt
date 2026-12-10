package com.lin0721.linmusic.desktop.di

import com.lin0721.linmusic.core.dlna.DlnaCastManager
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.lanlink.LanLinkSyncState
import com.lin0721.linmusic.core.lanlink.PlaybackTarget
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import com.lin0721.linmusic.core.plugin.PluginLyricsSource
import com.lin0721.linmusic.core.auth.KugouLoginViewModel
import com.lin0721.linmusic.core.auth.LoginViewModel
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.kugou.KugouAuthProvider
import com.lin0721.linmusic.core.cache.MetadataCache
import com.lin0721.linmusic.core.contentfilter.ContentFilter
import com.lin0721.linmusic.core.download.SongDownloader
import com.lin0721.linmusic.core.download.recognition.DownloadRecognizer
import com.lin0721.linmusic.core.download.recognition.LocalAudioIndexStore
import com.lin0721.linmusic.core.download.recognition.RecognitionTarget
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.network.NetworkStateProvider
import com.lin0721.linmusic.core.network.OnlineStateProvider
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.crypto.XeapiKeyStore
import com.lin0721.linmusic.core.network.crypto.XeapiKeyStoreImpl
import com.lin0721.linmusic.core.offline.CachedAudioIndex
import com.lin0721.linmusic.core.player.LyricsResolver
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.PlaybackPreferences
import com.lin0721.linmusic.core.player.PlaybackTrackMeta
import com.lin0721.linmusic.core.player.PlatformPlaybackRouter
import com.lin0721.linmusic.core.player.data.AmllLyricsClient
import com.lin0721.linmusic.core.player.data.LyricsCache
import com.lin0721.linmusic.core.player.data.QqLyricsClient
import com.lin0721.linmusic.core.player.data.QqLyricsSource
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.preferences.PreferencesStores
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.AudioSourceProvider
import com.lin0721.linmusic.core.source.ExternalTrackResolver
import com.lin0721.linmusic.core.source.NeteaseSongLookup
import com.lin0721.linmusic.core.source.LxAudioSourceProvider
import com.lin0721.linmusic.core.plugin.NativePluginHost
import com.lin0721.linmusic.core.source.LxPluginRuntime
import com.lin0721.linmusic.core.plugin.ScriptSandboxFactory
import com.lin0721.linmusic.core.source.PlatformSearchProvider
import com.lin0721.linmusic.core.lanlink.LanLinkDesktopHost
import com.lin0721.linmusic.core.lanlink.LanLinkPreferences
import com.lin0721.linmusic.core.lanlink.LanLinkRemoteCoordinator
import com.lin0721.linmusic.core.lanlink.RoutingPlaybackController
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalTrackStore
import com.lin0721.linmusic.core.source.SourcePreferences
import com.lin0721.linmusic.core.ui.font.BuiltinFonts
import com.lin0721.linmusic.core.ui.font.FontRepository
import com.lin0721.linmusic.core.ui.font.FontStore
import com.lin0721.linmusic.core.ui.skin.SkinImageCodec
import com.lin0721.linmusic.core.ui.skin.SkinRepository
import com.lin0721.linmusic.core.ui.skin.SkinStore
import com.lin0721.linmusic.core.ui.theme.CoverColorMemory
import java.net.InetAddress
import com.lin0721.linmusic.desktop.app.DesktopPaths
import com.lin0721.linmusic.desktop.data.CacheRelocator
import com.lin0721.linmusic.desktop.data.DesktopCacheManager
import com.lin0721.linmusic.desktop.data.DesktopLibraryPreferences
import com.lin0721.linmusic.desktop.data.DesktopOnlineStateProvider
import com.lin0721.linmusic.desktop.data.DesktopPreferences
import com.lin0721.linmusic.desktop.data.DesktopResourceProvider
import com.lin0721.linmusic.desktop.data.cloud.CloudLibrary
import com.lin0721.linmusic.desktop.data.recognition.DesktopRecognition
import com.lin0721.linmusic.desktop.data.recognition.GraalAfpFingerprintEngine
import com.lin0721.linmusic.desktop.data.download.DesktopDownloadFolderScanner
import com.lin0721.linmusic.desktop.data.download.DesktopDownloadPreferences
import com.lin0721.linmusic.desktop.data.download.DesktopSongDownloader
import com.lin0721.linmusic.core.localmusic.data.DesktopJsonImporter
import com.lin0721.linmusic.core.localmusic.data.LocalLibraryRepository as SharedLocalLibraryRepository
import com.lin0721.linmusic.core.localmusic.data.LocalMatchService
import com.lin0721.linmusic.core.localmusic.data.LocalPlaylistRepository
import com.lin0721.linmusic.core.localmusic.db.LocalMusicDatabase
import com.lin0721.linmusic.core.localmusic.db.LocalMusicDatabaseFactory
import com.lin0721.linmusic.desktop.data.local.LocalLibraryRepository
import com.lin0721.linmusic.desktop.data.local.LocalScanner
import com.lin0721.linmusic.desktop.ui.local.LocalLibraryDesktopViewModel
import com.lin0721.linmusic.desktop.plugin.DesktopNativePluginHost
import com.lin0721.linmusic.desktop.plugin.GraalLxPluginRuntime
import com.lin0721.linmusic.desktop.plugin.GraalScriptSandboxFactory
import com.lin0721.linmusic.desktop.player.DesktopPlaybackController
import com.lin0721.linmusic.desktop.player.DesktopVolumeBridge
import com.lin0721.linmusic.desktop.player.MpvPlaybackController
import com.lin0721.linmusic.desktop.player.RoutingDesktopPlaybackController
import com.lin0721.linmusic.desktop.player.SilentPlaybackController
import com.lin0721.linmusic.desktop.player.cache.AudioCache
import com.lin0721.linmusic.desktop.player.spectrum.SpectrumHub
import com.lin0721.linmusic.desktop.ui.cloud.CloudMusicActions
import com.lin0721.linmusic.desktop.ui.local.LocalMusicActions
import com.lin0721.linmusic.desktop.ui.settings.DesktopSettingsViewModel
import com.lin0721.linmusic.desktop.ui.theme.DesktopSkinImageCodec
import com.lin0721.linmusic.feature.artist.ui.ArtistViewModel
import com.lin0721.linmusic.feature.home.ui.DailyRecommendViewModel
import com.lin0721.linmusic.feature.home.ui.HomeViewModel
import com.lin0721.linmusic.feature.library.data.LibraryPreferences
import com.lin0721.linmusic.feature.library.ui.LibraryViewModel
import com.lin0721.linmusic.feature.music.ui.KugouCategoryPlaylistsViewModel
import com.lin0721.linmusic.feature.music.ui.KugouFollowNewViewModel
import com.lin0721.linmusic.feature.music.ui.KugouMusicViewModel
import com.lin0721.linmusic.feature.music.ui.MusicViewModel
import com.lin0721.linmusic.feature.music.ui.StyleDetailViewModel
import com.lin0721.linmusic.feature.newworks.ui.NewWorksViewModel
import com.lin0721.linmusic.feature.listentogether.ui.ListenTogetherViewModel
import com.lin0721.linmusic.feature.listentogether.ui.RoomSongPickerViewModel
import com.lin0721.linmusic.feature.message.ui.MessageViewModel
import com.lin0721.linmusic.feature.message.ui.PrivateChatViewModel
import com.lin0721.linmusic.feature.message.ui.ShareToFriendViewModel
import com.lin0721.linmusic.feature.player.ui.PlayerViewModel
import com.lin0721.linmusic.feature.playlist.ui.PlaylistViewModel
import com.lin0721.linmusic.feature.podcast.data.PodcastProgressPreferences
import com.lin0721.linmusic.feature.podcast.data.PodcastSeenPreferences
import com.lin0721.linmusic.feature.message.data.PrivateReadPreferences
import com.lin0721.linmusic.feature.podcast.ui.PodcastCategoryViewModel
import com.lin0721.linmusic.feature.podcast.ui.PodcastHomeViewModel
import com.lin0721.linmusic.feature.podcast.ui.PodcastSubscribedViewModel
import com.lin0721.linmusic.feature.podcast.ui.PodcastToplistViewModel
import com.lin0721.linmusic.feature.podcast.ui.RadioDetailViewModel
import com.lin0721.linmusic.feature.profile.ui.FollowListViewModel
import com.lin0721.linmusic.feature.profile.ui.KugouProfileViewModel
import com.lin0721.linmusic.feature.profile.ui.ProfileViewModel
import com.lin0721.linmusic.feature.recent.ui.RecentPlayViewModel
import com.lin0721.linmusic.feature.recognition.data.RecognitionHistoryPreferences
import com.lin0721.linmusic.feature.recognition.data.RecognitionPreferences
import com.lin0721.linmusic.feature.search.data.SearchHistoryPreferences
import com.lin0721.linmusic.feature.search.ui.PlaylistCategoryViewModel
import com.lin0721.linmusic.feature.search.ui.SearchViewModel
import com.lin0721.linmusic.feature.settings.ui.CommonSettingsViewModel
import com.lin0721.linmusic.feature.settings.ui.LxPluginSettingsViewModel
import com.lin0721.linmusic.core.songquality.SongQualityCache
import com.lin0721.linmusic.core.songquality.warmIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import java.io.File

private const val TAG = "DesktopModule"

// libmpv 缺失或加载失败时退回不出声的占位实现，保证界面仍可使用
private fun createPlaybackController(
    repository: PlaybackRepository,
    settingsPreferences: SettingsPreferences,
    playbackPreferences: PlaybackPreferences,
    desktopPreferences: DesktopPreferences,
    downloadPreferences: DesktopDownloadPreferences,
    audioCache: AudioCache,
    cacheManager: DesktopCacheManager,
    externalResolver: ExternalTrackResolver,
    recognizer: DownloadRecognizer,
    platformPlaybackRouter: PlatformPlaybackRouter? = null,
    userPreferences: UserPreferences? = null,
    platformDiscoverRouter: com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRouter? = null,
    dlnaCastManager: DlnaCastManager? = null,
    podcastProgressPreferences: PodcastProgressPreferences? = null
): DesktopPlaybackController = try {
    MpvPlaybackController(
        repository, settingsPreferences, playbackPreferences, desktopPreferences,
        // 没有下载记录时查本地扫描索引补登记，不联网
        localAudioOf = { item ->
            downloadPreferences.findVerifiedRecord(item.effectiveTrackId)?.mediaStoreUri
                ?: item.takeIf { it.songId > 0 && it.radioId == 0L }
                    ?.let { recognizer.recognizeSingle(RecognitionTarget(it.songId, it.title, listOf(it.artist))) }
                    ?.mediaStoreUri
        },
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
        audioCache = audioCache,
        cacheManager = cacheManager,
        externalResolver = externalResolver,
        loudnessStoreFile = File(DesktopPaths.dataDir, "loudness_v2.json"),
        platformPlaybackRouter = platformPlaybackRouter,
        userPreferences = userPreferences,
        platformDiscoverRouter = platformDiscoverRouter,
        dlnaCastManager = dlnaCastManager,
        podcastProgressPreferences = podcastProgressPreferences
    )
} catch (e: LinkageError) {
    AppLogger.e(TAG, "libmpv 加载失败，播放不可用", e)
    SilentPlaybackController()
} catch (e: IllegalStateException) {
    AppLogger.e(TAG, "libmpv 初始化失败，播放不可用", e)
    SilentPlaybackController()
}

private fun store(name: String) = PreferencesStores.get(DesktopPaths.preferencesFile(name))

private fun desktopDeviceDisplayName(): String =
    System.getenv("COMPUTERNAME")?.takeIf { it.isNotBlank() }
        ?: runCatching { InetAddress.getLocalHost().hostName }.getOrNull()?.takeIf { it.isNotBlank() }
        ?: AppI18n.current.connectivity.defaultDesktopDeviceName

// 启动参数，须先于依赖注入设置
object DesktopLaunchOptions {
    @Volatile
    var safeMode: Boolean = false
}

val desktopPlatformModule = module {
    single {
        UserPreferences(
            dataStore = store(PreferencesStores.USER),
            legacyUsageProbe = {
                PreferencesStores.LEGACY_USAGE_STORES.any { store(it).data.first().asMap().isNotEmpty() }
            }
        )
    }
    single { SettingsPreferences(store(PreferencesStores.SETTINGS), userPreferences = get()) }
    single<SkinImageCodec> { DesktopSkinImageCodec() }
    single { FontStore(File(DesktopPaths.dataDir, "fonts")) }
    single { BuiltinFonts(File(DesktopPaths.dataDir, "fonts/builtin")) }
    single { SkinStore(File(DesktopPaths.dataDir, "skins"), get()) }
    single { SkinRepository(get(), get(), fontStore = get()) }
    single {
        FontRepository(
            store = get(),
            fontSettingsFlow = get<SettingsPreferences>().fontSettings,
            activeSkinFlow = get<SkinRepository>().activeSkin,
            builtinFonts = get()
        )
    }
    single { SourcePreferences(store(PreferencesStores.SOURCE)) }
    single { PlaylistExternalTrackStore(store(PreferencesStores.PLAYLIST_EXTERNAL)) }
    single { LanLinkPreferences(store(PreferencesStores.LAN_LINK)) }
    single { LanLinkDesktopHost(get(), get(), get(), get(), ::desktopDeviceDisplayName) }
    single<ScriptSandboxFactory> { GraalScriptSandboxFactory() }
    single { SpectrumHub() }
    single<NativePluginHost> {
        DesktopNativePluginHost(get(), get(), get(), get(), safeMode = DesktopLaunchOptions.safeMode, spectrumFrames = get<SpectrumHub>().frames)
    }
    single { GraalLxPluginRuntime(factory = get()) } bind LxPluginRuntime::class
    single<AudioSourceProvider>(named("lx")) { LxAudioSourceProvider(get<LxPluginRuntime>(), get(), getAll<PlatformSearchProvider>()) }
    single { SearchHistoryPreferences(store(PreferencesStores.SEARCH_HISTORY), userPreferences = get()) }
    single { PlaybackPreferences(store(PreferencesStores.PLAYBACK)) }
    single { PodcastProgressPreferences(store(PreferencesStores.PODCAST)) }
    single { PodcastSeenPreferences(store(PreferencesStores.PODCAST)) }
    single { PrivateReadPreferences(store(PreferencesStores.MESSAGE)) }
    // 启动即预读，首页首帧前备好封面卡颜色
    single(createdAtStart = true) { CoverColorMemory(store(PreferencesStores.COVER_COLOR), CoroutineScope(SupervisorJob() + Dispatchers.IO)) }
    single(named(PreferencesStores.SONG_QUALITY)) { store(PreferencesStores.SONG_QUALITY) }
    single(named(PreferencesStores.STYLE_COVER)) { store(PreferencesStores.STYLE_COVER) }
    single { DesktopPreferences(store(DesktopPreferences.STORE_NAME)) }
    single<XeapiKeyStore> { XeapiKeyStoreImpl(store(PreferencesStores.XEAPI_KEY)) }
    single { ContentFilter(get()) }
    single<ResourceProvider> { DesktopResourceProvider() }
    // 桌面端不区分 Wi-Fi 与移动网络，统一按 Wi-Fi 音质
    single<NetworkStateProvider> { NetworkStateProvider { true } }
    single<OnlineStateProvider> { DesktopOnlineStateProvider() }
    single {
        val userPreferences = get<UserPreferences>()
        MetadataCache(DesktopPaths.metadataCacheDir) { userPreferences.userProfile.first()?.uid ?: 0L }
    }
    single { DesktopDownloadPreferences(store(DesktopDownloadPreferences.STORE_NAME)) }
    single { AudioCache(DesktopPaths.audioCacheDir) }
    single { LyricsCache(DesktopPaths.localCacheDir) }
    single {
        DesktopCacheManager(
            audioCache = get(),
            lyricsCache = get(),
            lyricsDir = DesktopPaths.lyricsCacheDir,
            metadataDir = DesktopPaths.metadataCacheDir
        )
    }
    single { CacheRelocator(get()) }
    single<CachedAudioIndex> {
        val downloadPreferences = get<DesktopDownloadPreferences>()
        val audioCache = get<AudioCache>()
        CachedAudioIndex { ids ->
            downloadPreferences.findVerifiedRecords(ids).mapTo(HashSet()) { it.songId } + audioCache.playableIds(ids)
        }
    }
    single<LibraryPreferences> { DesktopLibraryPreferences() }
    single {
        DesktopSongDownloader(
            downloadApi = get(),
            playbackRepository = get(),
            settingsPreferences = get(),
            downloadPreferences = get(),
            tempDir = DesktopPaths.downloadTempDir,
            defaultDir = DesktopPaths.defaultDownloadDir,
            recognizer = get(),
            urlResolver = get(),
            platformPlaybackRouter = getOrNull()
        )
    }
    single { LocalAudioIndexStore(File(DesktopPaths.dataDir, "download_recognition_index.json")) }
    single { DesktopDownloadFolderScanner(get()) }
    single {
        val downloadPreferences = get<DesktopDownloadPreferences>()
        DownloadRecognizer(
            indexStore = get(),
            records = { downloadPreferences.records.first() },
            addRecords = downloadPreferences::addRecords,
            isAlive = downloadPreferences::fileExists,
            extraEntries = { get<LocalLibraryRepository>().matchedEntries() }
        )
    }
    single<SongDownloader> { get<DesktopSongDownloader>() }
    single {
        DlnaCastManager(
            beforeCastStart = {
                val coordinator = get<LanLinkRemoteCoordinator>()
                if (coordinator.activeTarget.value is PlaybackTarget.Remote) {
                    coordinator.switchToLocal()
                }
            }
        )
    }
    single<DesktopPlaybackController>(named("local")) {
        createPlaybackController(
            get(), get(), get(), get(), get(), get(), get(), get(), get(),
            getOrNull(), getOrNull(), getOrNull(), getOrNull<DlnaCastManager>(),
            getOrNull<PodcastProgressPreferences>()
        )
    }
    single { DesktopVolumeBridge(get(named("local"))) }
    single {
        LanLinkRemoteCoordinator(
            localController = get<DesktopPlaybackController>(named("local")),
            transport = get<LanLinkDesktopHost>(),
            volumeBridge = get<DesktopVolumeBridge>(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            playbackModeStore = get<SettingsPreferences>(),
            autoRemoteAllowed = get<LanLinkDesktopHost>().syncState
                .map { it == LanLinkSyncState.SYNCED }
                .stateIn(CoroutineScope(SupervisorJob() + Dispatchers.Default), SharingStarted.Eagerly, false)
        )
    }
    single {
        RoutingDesktopPlaybackController(
            localDesktopController = get(named("local")),
            coordinator = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            dlnaCastManager = getOrNull()
        )
    }
    single<RoutingPlaybackController> { get<RoutingDesktopPlaybackController>() }
    single<DesktopPlaybackController> { get<RoutingDesktopPlaybackController>() }
    single<PlaybackController> { get<RoutingDesktopPlaybackController>() }
    single { AmllLyricsClient(get<LyricsCache>()) }
    single { QqLyricsClient() }
    single { QqLyricsSource(get(), get()) }
    // 本地音乐共享数据库与一次性 JSON 导入
    single {
        LocalMusicDatabase.build(
            LocalMusicDatabaseFactory(DesktopPaths.localLibraryFile.parentFile).createBuilder()
        )
    }
    single { get<LocalMusicDatabase>().localTrackDao() }
    single { get<LocalMusicDatabase>().localPlaylistDao() }
    single { DesktopJsonImporter(get(), get()) }
    single { LocalMatchService(get()) }
    single { SharedLocalLibraryRepository(trackDao = get()) }
    single { LocalPlaylistRepository(playlistDao = get(), libraryRepository = get()) }
    // 首帧后按需预热：避免启动 DI 装配期间同步打开 Room 数据库与扫描磁盘
    single {
        LocalLibraryRepository(
            sharedLibrary = get(),
            sharedPlaylists = get(),
            trackDao = get(),
            playlistDao = get(),
            jsonImporter = get(),
            matchService = get(),
            scanner = LocalScanner { DesktopPaths.localCoverDir },
            downloadPreferences = get(),
            onlineState = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            legacyJsonFile = DesktopPaths.localLibraryFile
        ).also { repository ->
            getOrNull<SongQualityCache>()?.warmIds(
                repository.data.map { data -> data.tracks.mapNotNullTo(HashSet()) { it.songId } },
                CoroutineScope(SupervisorJob() + Dispatchers.Default)
            )
        }
    }
    single { LocalMusicActions(get(), get<PlaybackController>(), CoroutineScope(SupervisorJob() + Dispatchers.Main)) }
    single { LocalLibraryDesktopViewModel(get(), get<PlaybackController>()) }
    // 首帧后预热以监听账号变化，退出登录时清空云盘数据与上传队列
    single { CloudLibrary(get(), get(), get(), get(), CoroutineScope(SupervisorJob() + Dispatchers.Main), cloudStore = getOrNull()) }
    single {
        CloudMusicActions(
            library = get(),
            uploadManager = get(),
            uploadRunner = get(),
            localLibrary = get(),
            controller = get<PlaybackController>(),
            platformCloudRouter = getOrNull(),
            settingsPreferences = getOrNull(),
            resourceProvider = getOrNull(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
            trackBatchActions = getOrNull(),
            songDownloader = getOrNull(),
            cloudStore = getOrNull(),
            userPreferences = getOrNull()
        )
    }
    single { RecognitionHistoryPreferences(store(PreferencesStores.RECOGNITION_HISTORY), userPreferences = get()) }
    single { RecognitionPreferences(store(PreferencesStores.RECOGNITION)) }
    single { GraalAfpFingerprintEngine() }
    single {
        val engine = get<GraalAfpFingerprintEngine>()
        DesktopRecognition(
            get(), get(), get(), engine, get(), CoroutineScope(SupervisorJob() + Dispatchers.Main),
            warmUp = engine::warmUp,
            exclusiveOutput = get<SettingsPreferences>().exclusiveOutput
        )
    }
    single {
        val amllLyricsClient = get<AmllLyricsClient>()
        val settingsPreferences = get<SettingsPreferences>()
        val qqLyricsSource = get<QqLyricsSource>()
        val neteaseLookup = get<NeteaseSongLookup>()
        val pluginLyrics = get<PluginLyricsSource>()
        // 播放器创建时不依赖歌词，延迟到查询时再取，避免组装顺序问题
        val queueOf = { get<PlaybackController>().queue.value }
        val platformRouter = getOrNull<PlatformPlaybackRouter>()
        LyricsResolver(
            playbackRepository = get(),
            readLocalLyrics = { path -> withContext(Dispatchers.IO) { get<LocalLibraryRepository>().readLyrics(path) } },
            localUriOf = { songId -> get<LocalLibraryRepository>().pathForSongId(songId) },
            readAmllLyrics = { songId -> amllLyricsClient.fetch(songId) },
            isAmllEnabled = { settingsPreferences.amllLyricsEnabled.first() },
            isQqEnabled = { settingsPreferences.qqLyricsEnabled.first() },
            isNeteaseEnabled = { settingsPreferences.neteaseLyricsEnabled.first() },
            readQqLyrics = qqLyricsSource::fetch,
            externalOf = { songId -> queueOf().firstOrNull { it.songId == songId }?.external },
            matchNeteaseId = neteaseLookup::find,
            readExternalQqLyrics = qqLyricsSource::fetch,
            hasPluginLyrics = pluginLyrics::hasSources,
            readPluginLyrics = pluginLyrics::fetch,
            lyricFilterConfig = { settingsPreferences.lyricFilterConfig.first() },
            readPlatformLyrics = { trackId, kugouMeta, external ->
                platformRouter?.getLyrics(
                    trackId,
                    PlaybackTrackMeta(
                        title = external?.name.orEmpty(),
                        artists = external?.artists.orEmpty(),
                        albumName = external?.albumName.orEmpty(),
                        durationMs = external?.durationMs ?: 0L,
                        kugouMeta = kugouMeta
                    )
                )?.getOrNull().orEmpty()
            },
            kugouMetaOf = { songId -> queueOf().firstOrNull { it.songId == songId }?.kugouMeta },
            isKugouEnabled = { settingsPreferences.kugouPlatformEnabled.first() }
        )
    }
}

// 单窗口应用，页面级 ViewModel 随窗口常驻
val desktopViewModelModule = module {
    singleOf(::LoginViewModel)
    single { KugouLoginViewModel(get<KugouAuthProvider>(), get(), get()) }
    single {
        HomeViewModel(
            syncProfileAfterLoginUseCase = get(),
            accountSwitcher = get(),
            playbackRepository = get(),
            homeRepository = get(),
            recentRepository = get(),
            playerManager = get(),
            userPreferences = get(),
            authRepository = get(),
            resourceProvider = get(),
            loadLikedSongIdsUseCase = get(),
            songLikeRepository = get(),
            songCollectDelegate = get(),
            podcastPlayer = get(),
            playlistRepository = get(),
            onlineState = get(),
            userPlaylistRepository = get(),
            songDownloadManager = get(),
            playlistMutationBus = get(),
            settingsPreferences = get(),
            playbackPreferences = get(),
            platformDiscoverRouter = getOrNull(),
            platformPlaylistRouter = getOrNull(),
            platformAlbumRouter = getOrNull(),
            platformLibraryRepository = getOrNull(),
            externalStore = getOrNull(),
            recentStore = getOrNull(),
            libraryListStore = getOrNull()
        )
    }
    singleOf(::MusicViewModel)
    single { KugouMusicViewModel(get(), get(), get(), getOrNull()) }
    single { KugouFollowNewViewModel(get(), get(), get(), get(), get(), get(), get(), getOrNull()) }
    factory { KugouCategoryPlaylistsViewModel(get(), get(), get(), getOrNull()) }
    factoryOf(::StyleDetailViewModel)
    factory { DailyRecommendViewModel(get(), get(), get(), get(), get(), getOrNull()) }
    singleOf(::PodcastHomeViewModel)
    factoryOf(::PodcastSubscribedViewModel)
    factoryOf(::PodcastCategoryViewModel)
    factoryOf(::PodcastToplistViewModel)
    factoryOf(::RadioDetailViewModel)
    singleOf(::NewWorksViewModel)
    single {
        LibraryViewModel(
            syncProfileAfterLoginUseCase = get(),
            createRepository = get(),
            libraryRepository = get(),
            playlistRepository = get(),
            artistRepository = get(),
            userPlaylistRepository = get(),
            userArtistRepository = get(),
            userPreferences = get(),
            playerManager = get(),
            libraryPreferences = get(),
            resourceProvider = get(),
            playlistMutationBus = get(),
            songDownloadManager = get(),
            recentRepository = get(),
            playbackRepository = get(),
            onlineState = get(),
            updatePlaylistCoverUseCase = get(),
            externalStore = get(),
            platformLibraryRouter = getOrNull(),
            platformPlaylistRouter = getOrNull(),
            settingsPreferences = getOrNull(),
            platformArtistRouter = getOrNull(),
            libraryListStore = getOrNull()
        )
    }
    factory {
        RecentPlayViewModel(
            recentRepository = get(),
            playerManager = get(),
            resourceProvider = get(),
            songQualityCache = getOrNull(),
            userPreferences = get(),
            playbackPreferences = get(),
            platformLibraryRepository = getOrNull(),
            externalStore = getOrNull(),
            userPlaylistRepository = getOrNull(),
            recentStore = getOrNull()
        )
    }
    factoryOf(::ProfileViewModel)
    factory { KugouProfileViewModel(get(), get<KugouAuthProvider>(), get()) }
    factoryOf(::FollowListViewModel)
    single {
        SearchViewModel(
            repository = get(),
            historyPreferences = get(),
            playerManager = get(),
            userPreferences = get(),
            resourceProvider = get(),
            songCollectDelegate = get(),
            loadLikedSongIdsUseCase = get(),
            songLikeRepository = get(),
            syncProfileAfterLoginUseCase = get(),
            externalResolver = get(),
            searchProviders = getAll<PlatformSearchProvider>(),
            settingsPreferences = getOrNull(),
            sourcePreferences = getOrNull(),
            collectionActions = get(),
            artistRepository = get(),
            podcastRepository = get(),
            linkPreviewResolver = getOrNull(),
            songQualityCache = getOrNull(),
            platformSearchRouter = getOrNull(),
            platformArtistRouter = getOrNull(),
            libraryListStore = getOrNull()
        )
    }
    factoryOf(::PlaylistCategoryViewModel)
    // 参数超过 Koin 构造引用的 22 个上限，*Of(::) 会把后面带默认值的参数静默置空，必须显式列出
    factory {
        PlaylistViewModel(
            songCollectDelegate = get(),
            syncProfileAfterLoginUseCase = get(),
            loadLikedSongIdsUseCase = get(),
            homeRepository = get(),
            libraryRepository = get(),
            commentRepository = get(),
            playlistRepository = get(),
            songLikeRepository = get(),
            playbackRepository = get(),
            createPlaylistAndAddSongUseCase = get(),
            updatePlaylistCoverUseCase = get(),
            playerManager = get(),
            userPreferences = get(),
            resourceProvider = get(),
            playlistMutationBus = get(),
            searchRepository = get(),
            songDownloadManager = get(),
            offlinePlayability = get(),
            trackBatchActions = get(),
            externalStore = get(),
            pluginContent = get(),
            downloadRecognizer = get(),
            songQualityCache = getOrNull(),
            platformPlaylistRouter = getOrNull(),
            platformAlbumRouter = getOrNull(),
            platformCommentRouter = getOrNull(),
            platformLibraryRouter = getOrNull(),
            platformSearchRouter = getOrNull(),
            settingsPreferences = getOrNull(),
            platformDiscoverRouter = getOrNull(),
            playlistContentStore = getOrNull(),
            libraryListStore = getOrNull()
        )
    }
    singleOf(::PlayerViewModel)
    singleOf(::ListenTogetherViewModel)
    factoryOf(::RoomSongPickerViewModel)
    factoryOf(::MessageViewModel)
    factoryOf(::PrivateChatViewModel)
    factoryOf(::ShareToFriendViewModel)
    factoryOf(::ArtistViewModel)
    single { CommonSettingsViewModel(get(), get(), get(), getOrNull()) }
    singleOf(::LxPluginSettingsViewModel)
    single { DesktopSettingsViewModel(get(), get(), get(), get(), get(), get()) }
}
