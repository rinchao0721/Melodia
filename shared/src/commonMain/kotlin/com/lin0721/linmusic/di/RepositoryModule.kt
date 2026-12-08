package com.lin0721.linmusic.di

import com.lin0721.linmusic.core.plugin.ExtensionRegistry
import com.lin0721.linmusic.core.plugin.PluginContent
import com.lin0721.linmusic.core.plugin.PluginAwarePlaylistRepository
import com.lin0721.linmusic.core.auth.AccountSwitcher
import com.lin0721.linmusic.core.auth.AuthRepository
import com.lin0721.linmusic.core.auth.AuthRepositoryImpl
import com.lin0721.linmusic.core.auth.SessionMonitor
import com.lin0721.linmusic.core.auth.SyncProfileAfterLoginUseCase
import com.lin0721.linmusic.core.cache.OfflineFallback
import com.lin0721.linmusic.core.librarystore.CloudStore
import com.lin0721.linmusic.core.librarystore.LibraryListStore
import com.lin0721.linmusic.core.librarystore.LibraryStoreCoordinator
import com.lin0721.linmusic.core.librarystore.PlaylistContentStore
import com.lin0721.linmusic.core.librarystore.RecentStore
import com.lin0721.linmusic.core.deeplink.LinkPreviewResolver
import com.lin0721.linmusic.core.deeplink.SongLinkRequests
import com.lin0721.linmusic.core.dislike.DislikeCache
import com.lin0721.linmusic.core.offline.OfflinePlayability
import com.lin0721.linmusic.core.player.data.PlaybackApi
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.songquality.SongQualityCache
import com.lin0721.linmusic.core.songquality.fetchSongMaxQuality
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationBus
import com.lin0721.linmusic.core.songlike.LoadLikedSongIdsUseCase
import com.lin0721.linmusic.feature.create.data.CreateRepository
import com.lin0721.linmusic.feature.create.data.CreateRepositoryImpl
import com.lin0721.linmusic.feature.podcast.data.PodcastRepository
import com.lin0721.linmusic.feature.podcast.data.PodcastRepositoryImpl
import com.lin0721.linmusic.feature.podcast.ui.PodcastPlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import com.lin0721.linmusic.core.platform.toUnified
import com.lin0721.linmusic.feature.music.data.MusicRepository
import com.lin0721.linmusic.feature.music.data.MusicRepositoryImpl
import com.lin0721.linmusic.feature.home.data.HomeRepository
import com.lin0721.linmusic.feature.home.data.HomeRepositoryImpl
import com.lin0721.linmusic.feature.home.domain.StartIntelligenceModeUseCase
import com.lin0721.linmusic.feature.artist.data.ArtistRepository
import com.lin0721.linmusic.feature.artist.data.ArtistRepositoryImpl
import com.lin0721.linmusic.feature.message.data.MessageRepository
import com.lin0721.linmusic.feature.message.data.MessageRepositoryImpl
import com.lin0721.linmusic.feature.message.ui.PrivateConversationPreviewStore
import com.lin0721.linmusic.feature.message.ui.PrivateUnreadMonitor
import com.lin0721.linmusic.feature.profile.data.ProfileRepository
import com.lin0721.linmusic.feature.profile.data.ProfileRepositoryImpl
import com.lin0721.linmusic.core.comment.data.CommentRepository
import com.lin0721.linmusic.core.comment.data.CommentRepositoryImpl
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.player.data.PlaybackRepositoryImpl
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.core.songlike.SongLikeRepositoryImpl
import com.lin0721.linmusic.core.comment.data.QQAwareCommentRepository
import com.lin0721.linmusic.core.source.QQCommentApi
import com.lin0721.linmusic.core.playlistexternal.ExternalSongLikes
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.userartist.UserArtistRepository
import com.lin0721.linmusic.core.userartist.UserArtistRepositoryImpl
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepository
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepositoryImpl
import com.lin0721.linmusic.feature.library.data.LibraryRepository
import com.lin0721.linmusic.feature.library.data.LibraryRepositoryImpl
import com.lin0721.linmusic.feature.listendata.data.ListenDataRepository
import com.lin0721.linmusic.feature.listendata.data.ListenDataRepositoryImpl
import com.lin0721.linmusic.feature.newworks.data.NewWorksRepository
import com.lin0721.linmusic.feature.newworks.data.NewWorksRepositoryImpl
import com.lin0721.linmusic.feature.player.data.PlayerRepository
import com.lin0721.linmusic.feature.player.data.PlayerRepositoryImpl
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import com.lin0721.linmusic.feature.playlist.domain.CreatePlaylistAndAddSongUseCase
import com.lin0721.linmusic.feature.playlist.domain.CollectionActionsDelegate
import com.lin0721.linmusic.feature.playlist.domain.TrackBatchActionsDelegate
import com.lin0721.linmusic.feature.playlist.domain.SongCollectDelegate
import com.lin0721.linmusic.feature.playlist.domain.UpdatePlaylistCoverUseCase
import com.lin0721.linmusic.feature.settings.data.SettingsRepository
import com.lin0721.linmusic.feature.settings.data.SettingsRepositoryImpl
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepositoryImpl
import com.lin0721.linmusic.feature.recent.data.RecentRepository
import com.lin0721.linmusic.feature.recent.data.RecentRepositoryImpl
import com.lin0721.linmusic.feature.recognition.data.RecognitionRepository
import com.lin0721.linmusic.feature.recognition.data.RecognitionRepositoryImpl
import com.lin0721.linmusic.feature.cloud.data.CloudRepository
import com.lin0721.linmusic.feature.cloud.data.CloudRepositoryImpl
import com.lin0721.linmusic.feature.cloud.upload.CloudUploadManager
import com.lin0721.linmusic.feature.cloud.upload.CloudUploadRunner
import com.lin0721.linmusic.feature.cloud.upload.NosUploadClient
import com.lin0721.linmusic.feature.search.data.SearchRepository
import com.lin0721.linmusic.feature.search.data.SearchRepositoryImpl
import com.lin0721.linmusic.feature.search.data.SearchNeteaseSongLookup
import com.lin0721.linmusic.core.source.NeteaseSongLookup
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * Koin 数据仓库层依赖注入模块
 */
val repositoryModule = module {

    // 离线回退：在线写缓存，离线读缓存（core/cache，由各仓储复用）
    singleOf(::OfflineFallback)

    // 账号/主平台切换时统一清空各 Store 内存层
    single(createdAtStart = true) {
        LibraryStoreCoordinator(
            userPreferences = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        )
    }

    // 离线时哪些歌曲可播放（依赖各平台的 CachedAudioIndex）
    singleOf(::OfflinePlayability)

    // 登录态与账号信息（core/auth，跨业务域共享）
    singleOf(::AuthRepositoryImpl) { bind<AuthRepository>() }

    // 首页数据仓储（feature/home）
    single(createdAtStart = true) {
        DislikeCache(
            homeApi = get(),
            userPreferences = get(),
            onlineStateProvider = getOrNull(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        )
    }
    single {
        com.lin0721.linmusic.feature.home.data.DailyStyleRecentPreferences(
            dataStore = getOrNull(org.koin.core.qualifier.named(com.lin0721.linmusic.core.preferences.PreferencesStores.STYLE_COVER)),
            userPreferences = get()
        )
    }
    singleOf(::HomeRepositoryImpl) { bind<HomeRepository>() }
    singleOf(::MusicRepositoryImpl) { bind<MusicRepository>() }
    // 曲风封面地址缓存（偏好与全部曲风共用），随进程存活
    single {
        com.lin0721.linmusic.feature.music.data.StyleCoverCache(
            dataStore = getOrNull(org.koin.core.qualifier.named(com.lin0721.linmusic.core.preferences.PreferencesStores.STYLE_COVER))
        )
    }
    singleOf(::PodcastRepositoryImpl) { bind<PodcastRepository>() }
    // 播放器里的播客订阅状态，迷你条与全屏播放页共用，随进程存活
    single { PodcastPlayerController(CoroutineScope(SupervisorJob() + Dispatchers.Main), get(), get(), get(), get(), getOrNull()) }

    // 歌曲列表最高音质徽标的补查缓存，两端列表共用，随进程存活；启动时加载持久化缓存
    single(createdAtStart = true) {
        val api = get<PlaybackApi>()
        val onlineState = getOrNull<com.lin0721.linmusic.core.network.OnlineStateProvider>()
        val settingsPreferences = get<SettingsPreferences>()
        SongQualityCache(
            enabledFlow = settingsPreferences.showSongMaxQuality,
            fetcher = { ids -> fetchSongMaxQuality(api, ids) },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            dataStore = getOrNull(org.koin.core.qualifier.named(com.lin0721.linmusic.core.preferences.PreferencesStores.SONG_QUALITY)),
            isOnline = { onlineState?.isOnline() ?: true },
            platformFetcher = { platform, ids ->
                val enabled = if (platform == com.lin0721.linmusic.core.source.MusicPlatform.KUGOU) {
                    settingsPreferences.kugouPlatformEnabled.first()
                } else {
                    true
                }
                val router = getOrNull<com.lin0721.linmusic.core.player.PlatformPlaybackRouter>()
                if (enabled && router != null && router.supports(platform)) {
                    router.getQualityLevels(ids)
                        .getOrNull()
                        ?.mapValues { (_, quality) -> quality.neteaseCode }
                        .orEmpty()
                } else {
                    emptyMap()
                }
            }
        )
    }

    // 搜索数据仓储（feature/search）
    singleOf(::SearchRepositoryImpl) { bind<SearchRepository>() }
    // 外部平台歌曲走远程 UNM 前先在网易云匹配同一首
    single<NeteaseSongLookup> { SearchNeteaseSongLookup(get()) }

    // 音乐库数据仓储（feature/library）
    singleOf(::LibraryRepositoryImpl) { bind<LibraryRepository>() }

    // 最近播放数据仓储（feature/recent，首页区块与侧边栏二级页共用）
    singleOf(::RecentRepositoryImpl) { bind<RecentRepository>() }

    // 我的云盘数据仓储（feature/cloud）
    singleOf(::CloudRepositoryImpl) { bind<CloudRepository>() }

    // 云盘上传队列与流水线，两端共用
    single { CloudUploadManager() }
    single { CloudUploadRunner(get(), get(), get<NosUploadClient>()) }

    // 听歌识曲指纹匹配（feature/recognition）
    singleOf(::RecognitionRepositoryImpl) { bind<RecognitionRepository>() }

    // 听歌数据仓储（feature/listendata）
    singleOf(::ListenDataRepositoryImpl) { bind<ListenDataRepository>() }

    // 关注歌手新作数据仓储（feature/newworks，首页音乐 tab「最新」二级药丸消费）
    singleOf(::NewWorksRepositoryImpl) { bind<NewWorksRepository>() }

    // 消息数据仓储（feature/message）
    singleOf(::MessageRepositoryImpl) { bind<MessageRepository>() }
    single {
        PrivateUnreadMonitor(
            get(),
            get(),
            get(),
            CoroutineScope(SupervisorJob() + Dispatchers.IO)
        )
    }
    single {
        PrivateConversationPreviewStore(
            messageRepository = get(),
            userPreferences = get(),
            readPreferences = get(),
            unreadMonitor = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        )
    }

    // 歌手数据仓储（feature/artist）
    singleOf(::ArtistRepositoryImpl) { bind<ArtistRepository>() }

    // 评论数据仓储（core/comment 共享能力），外部平台歌曲的评论线程分流到 QQ 音乐
    single { CommentRepositoryImpl(get()) }
    single<CommentRepository> { QQAwareCommentRepository(get<CommentRepositoryImpl>(), QQCommentApi()) }

    // 歌曲红心数据仓储（core/songlike 共享能力，按当前主平台隔离）
    single {
        SongLikeRepositoryImpl(
            apiService = get(),
            externalLikes = getOrNull(),
            kugouLikeService = getOrNull(),
            userPreferences = getOrNull(),
            resolveUnifiedTrack = { trackId, legacyId ->
                getOrNull<PlaybackController>()?.queue?.value?.firstOrNull { item ->
                    (trackId != null && item.effectiveTrackId == trackId) ||
                        (legacyId != null && item.songId == legacyId)
                }?.toUnifiedTrack()
                    ?: trackId?.neteaseIdOrNull()?.let { id ->
                        getOrNull<PlayerRepository>()?.getSongDetail(id)?.firstOrNull()?.getOrNull()?.toUnified()
                    }
            },
            isKugouEnabled = { getOrNull<SettingsPreferences>()?.kugouPlatformEnabled?.first() ?: true },
            playlistContentStoreProvider = { getOrNull<PlaylistContentStore>() }
        )
    }
    single<SongLikeRepository> { get<SongLikeRepositoryImpl>() }

    // 外部平台歌曲的本机红心，队列查找延迟取播放器，避免与播放器互相依赖
    single {
        ExternalSongLikes(get(), get()) { getOrNull<PlaybackController>()?.queue?.value.orEmpty() }
    }

    // 当前用户歌单列表仓储（core/userplaylist 共享能力）
    singleOf(::UserPlaylistRepositoryImpl) { bind<UserPlaylistRepository>() }

    // 关注歌手列表仓储（core/userartist 共享能力）
    singleOf(::UserArtistRepositoryImpl) { bind<UserArtistRepository>() }

    // 歌单/专辑数据仓储（feature/playlist）
    singleOf(::PlaylistRepositoryImpl)
    single { ExtensionRegistry() }
    single { PluginContent(get()) }
    single<PlaylistRepository> { PluginAwarePlaylistRepository(get<PlaylistRepositoryImpl>(), get()) }

    // 歌单/专辑内容单一数据源 Store
    single {
        PlaylistContentStore(
            playlistRepository = get(),
            platformPlaylistRouter = getOrNull(),
            platformAlbumRouter = getOrNull(),
            userPreferences = get(),
            metadataCache = getOrNull(),
            onlineState = getOrNull(),
            coordinator = get(),
            libraryListStoreProvider = { getOrNull<LibraryListStore>() }
        )
    }

    // 音乐库列表单一数据源 Store（歌单/专辑/歌手/统计）
    single {
        LibraryListStore(
            userPlaylistRepository = get(),
            userArtistRepository = get(),
            libraryRepository = get(),
            platformLibraryRouter = getOrNull(),
            userPreferences = get(),
            metadataCache = getOrNull(),
            onlineState = getOrNull(),
            coordinator = get()
        )
    }

    // 云盘单一数据源 Store（网易 + 酷狗）
    single {
        CloudStore(
            cloudRepository = getOrNull(),
            platformCloudRouter = getOrNull(),
            metadataCache = getOrNull(),
            onlineState = getOrNull(),
            coordinator = get()
        )
    }

    // 最近播放单一数据源 Store（网易 + 酷狗）
    single {
        RecentStore(
            recentRepository = get(),
            userPreferences = getOrNull(),
            playbackPreferences = getOrNull(),
            platformLibraryRepository = getOrNull(),
            externalStore = getOrNull(),
            userPlaylistRepository = getOrNull(),
            metadataCache = getOrNull(),
            onlineState = getOrNull(),
            coordinator = get()
        )
    }

    // PlaybackRepositoryImpl 单例（供 SourceModule 中的 AudioSourceRouter 装饰器注入）
    single {
        PlaybackRepositoryImpl(
            apiService = get(),
            settingsPreferences = get(),
            userPreferences = get(),
            userPlaylistRepository = get(),
            playbackPreferences = get(),
            contentFilter = get(),
            networkStateProvider = get(),
            json = get(),
            dislikeCache = getOrNull(),
            recentStoreProvider = { getOrNull<RecentStore>() }
        )
    }

    // 播放器详情页数据仓储（feature/player：歌曲详情/百科）
    singleOf(::PlayerRepositoryImpl) { bind<PlayerRepository>() }

    // 个人信息/等级/签到数据仓储（feature/settings）
    singleOf(::SettingsRepositoryImpl) { bind<SettingsRepository>() }

    // 新建歌单数据仓储（feature/create）
    singleOf(::CreateRepositoryImpl) { bind<CreateRepository>() }

    // 新建歌单并加入当前歌曲（跨 artist/library/playlist 域共用）
    singleOf(::CreatePlaylistAndAddSongUseCase)

    // 更换歌单封面（复用 feature/cloud 的 NOS 直传基础设施）
    singleOf(::UpdatePlaylistCoverUseCase)

    // “收藏到歌单”弹窗状态与操作，artist/playlist 各持有独立实例
    factoryOf(::SongCollectDelegate)

    // 歌单/专辑整体操作（播放、下一首、下载、收藏），首页与搜索共用
    factoryOf(::CollectionActionsDelegate)

    // 歌曲多选后的批量操作，歌单页与歌手页共用
    factoryOf(::TrackBatchActionsDelegate)

    // 多账户会话监控与账户切换协调器（延迟取播放器，避免与平台播放器模块互相依赖）
    single {
        SessionMonitor(
            userPreferences = get(),
            authRepository = get(),
            playbackControllerProvider = { getOrNull<PlaybackController>() },
            metadataCache = getOrNull(),
            platformSessionRegistry = getOrNull(),
            isKugouEnabled = { getOrNull<SettingsPreferences>()?.kugouPlatformEnabled?.first() ?: true },
            ensureKugouModeSynced = { getOrNull<com.lin0721.linmusic.core.kugou.KugouConfig>()?.ensureModeSynced() }
        )
    }
    single {
        AccountSwitcher(
            userPreferences = get(),
            authRepository = get(),
            metadataCache = getOrNull(),
            playbackControllerProvider = { getOrNull<PlaybackController>() },
            sessionMonitorProvider = { getOrNull<SessionMonitor>() },
            platformSessionRegistry = getOrNull()
        )
    }

    // 登录成功后同步账号资料（跨 home/library/artist/playlist 域共用）
    single {
        SyncProfileAfterLoginUseCase(
            userPreferences = get(),
            authRepository = get(),
            accountSwitcherProvider = { getOrNull<AccountSwitcher>() }
        )
    }

    // 拉取已红心歌曲 ID（跨 artist/player/playlist 域共用）
    singleOf(::LoadLikedSongIdsUseCase)

    // 开启心动模式（首页与桌面小组件共用，延迟取平台播放器）
    factory { StartIntelligenceModeUseCase(playbackRepository = get(), playbackController = get()) }

    // 跨模块歌单变更事件总线
    singleOf(::PlaylistMutationBus)

    // 个人主页数据仓储
    singleOf(::ProfileRepositoryImpl) { bind<ProfileRepository>() }

    // 多平台外链与剪贴板识别、预览元数据解析
    single {
        LinkPreviewResolver(
            playbackRepository = getOrNull<PlaybackRepository>() ?: get<PlaybackRepositoryImpl>(),
            playlistRepository = get(),
            artistRepository = get(),
            kugouPlaybackService = getOrNull()
        )
    }
    single { SongLinkRequests() }
}
