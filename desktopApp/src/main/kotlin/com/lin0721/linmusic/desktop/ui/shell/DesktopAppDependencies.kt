package com.lin0721.linmusic.desktop.ui.shell

import androidx.lifecycle.ViewModel
import com.lin0721.linmusic.core.auth.AccountSwitcher
import com.lin0721.linmusic.core.auth.KugouLoginViewModel
import com.lin0721.linmusic.core.auth.LoginViewModel
import com.lin0721.linmusic.core.auth.SessionMonitor
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.deeplink.LinkPreviewResolver
import com.lin0721.linmusic.core.deeplink.SongLinkRequests
import com.lin0721.linmusic.core.dlna.DlnaCastManager
import com.lin0721.linmusic.core.kugou.KugouConfig
import com.lin0721.linmusic.core.lanlink.LanLinkDesktopHost
import com.lin0721.linmusic.core.lanlink.LanLinkRemoteCoordinator
import com.lin0721.linmusic.core.onboarding.OnboardingCoverSource
import com.lin0721.linmusic.core.player.LyricsResolver
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.plugin.PlayerCardSource
import com.lin0721.linmusic.core.plugin.PluginCommands
import com.lin0721.linmusic.core.plugin.PluginPageHost
import com.lin0721.linmusic.core.plugin.PluginRepository
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.core.songquality.SongQualityCache
import com.lin0721.linmusic.core.ui.theme.CoverColorMemory
import com.lin0721.linmusic.core.update.UpdateChecker
import com.lin0721.linmusic.desktop.data.DesktopPreferences
import com.lin0721.linmusic.desktop.data.download.DesktopDownloadFolderScanner
import com.lin0721.linmusic.desktop.data.download.DesktopSongDownloader
import com.lin0721.linmusic.desktop.data.recognition.DesktopRecognition
import com.lin0721.linmusic.desktop.platform.BrowserLocator
import com.lin0721.linmusic.desktop.player.DesktopPlaybackController
import com.lin0721.linmusic.desktop.ui.cloud.CloudMusicActions
import com.lin0721.linmusic.desktop.ui.local.LocalMusicActions
import com.lin0721.linmusic.desktop.ui.settings.DesktopSettingsViewModel
import com.lin0721.linmusic.feature.home.ui.HomeViewModel
import com.lin0721.linmusic.feature.library.ui.LibraryViewModel
import com.lin0721.linmusic.feature.listentogether.ui.ListenTogetherViewModel
import com.lin0721.linmusic.feature.message.ui.PrivateUnreadMonitor
import com.lin0721.linmusic.feature.music.ui.KugouFollowNewViewModel
import com.lin0721.linmusic.feature.music.ui.KugouMusicViewModel
import com.lin0721.linmusic.feature.music.ui.MusicViewModel
import com.lin0721.linmusic.feature.newworks.ui.NewWorksViewModel
import com.lin0721.linmusic.feature.player.ui.PlayerViewModel
import com.lin0721.linmusic.feature.playlist.domain.SongCollectDelegate
import com.lin0721.linmusic.feature.podcast.ui.PodcastHomeViewModel
import com.lin0721.linmusic.feature.search.ui.SearchViewModel
import com.lin0721.linmusic.feature.settings.ui.CommonSettingsViewModel
import com.lin0721.linmusic.feature.settings.ui.LxPluginSettingsViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlin.reflect.KClass

// 页面专属 ViewModel 的创建入口，每个栈帧各取一份
interface PageViewModelFactory {
    fun <T : ViewModel> create(modelClass: KClass<T>): T
}

// 队列等面板里收藏、喜欢歌曲用到的仓储
class SongActionSources(
    val likes: SongLikeRepository,
    val collect: SongCollectDelegate
)

// 应用壳需要的全部依赖；非首帧必需项按需懒加载，避免启动期集中装配拖慢首帧
class DesktopAppDependencies internal constructor(
    val homeViewModel: HomeViewModel,
    musicViewModelLazy: Lazy<MusicViewModel>,
    kugouMusicViewModelLazy: Lazy<KugouMusicViewModel>,
    kugouFollowNewViewModelLazy: Lazy<KugouFollowNewViewModel>,
    podcastViewModelLazy: Lazy<PodcastHomeViewModel>,
    newWorksViewModelLazy: Lazy<NewWorksViewModel>,
    val libraryViewModel: LibraryViewModel,
    loginViewModelLazy: Lazy<LoginViewModel>,
    kugouLoginViewModelLazy: Lazy<KugouLoginViewModel>,
    val kugouConfig: KugouConfig,
    val playerViewModel: PlayerViewModel,
    searchViewModelLazy: Lazy<SearchViewModel>,
    commonSettingsViewModelLazy: Lazy<CommonSettingsViewModel>,
    desktopSettingsViewModelLazy: Lazy<DesktopSettingsViewModel>,
    lxPluginSettingsViewModelLazy: Lazy<LxPluginSettingsViewModel>,
    val plugins: PluginRepository,
    val pluginPages: PluginPageHost,
    val pluginCommands: PluginCommands,
    val playerCards: PlayerCardSource,
    val playbackController: DesktopPlaybackController,
    lyricsResolverLazy: Lazy<LyricsResolver>,
    downloaderLazy: Lazy<DesktopSongDownloader>,
    downloadScannerLazy: Lazy<DesktopDownloadFolderScanner>,
    downloadedQualitiesLazy: Lazy<StateFlow<Map<Long, String>>>,
    val desktopPreferences: DesktopPreferences,
    val settingsPreferences: SettingsPreferences,
    val sessionMonitor: SessionMonitor,
    browserLocatorLazy: Lazy<BrowserLocator>,
    updateCheckerLazy: Lazy<UpdateChecker>,
    val songActions: SongActionSources,
    localMusicLazy: Lazy<LocalMusicActions>,
    cloudMusicLazy: Lazy<CloudMusicActions>,
    recognitionLazy: Lazy<DesktopRecognition>,
    val songQuality: SongQualityCache,
    val playbackRepository: PlaybackRepository,
    songLinkRequestsLazy: Lazy<SongLinkRequests>,
    linkPreviewResolverLazy: Lazy<LinkPreviewResolver>,
    listenTogetherLazy: Lazy<ListenTogetherViewModel>,
    privateUnreadMonitorLazy: Lazy<PrivateUnreadMonitor>,
    val coverColorMemory: CoverColorMemory,
    val userPreferences: UserPreferences,
    val accountSwitcher: AccountSwitcher,
    onboardingCoversLazy: Lazy<OnboardingCoverSource>,
    val lanLink: LanLinkDesktopHost,
    val remoteCoordinator: LanLinkRemoteCoordinator,
    dlnaCastManagerLazy: Lazy<DlnaCastManager>,
    val pageViewModels: PageViewModelFactory
) {
    val musicViewModel: MusicViewModel by musicViewModelLazy
    val kugouMusicViewModel: KugouMusicViewModel by kugouMusicViewModelLazy
    val kugouFollowNewViewModel: KugouFollowNewViewModel by kugouFollowNewViewModelLazy
    val podcastViewModel: PodcastHomeViewModel by podcastViewModelLazy
    val newWorksViewModel: NewWorksViewModel by newWorksViewModelLazy
    val loginViewModel: LoginViewModel by loginViewModelLazy
    val kugouLoginViewModel: KugouLoginViewModel by kugouLoginViewModelLazy
    val searchViewModel: SearchViewModel by searchViewModelLazy
    val commonSettingsViewModel: CommonSettingsViewModel by commonSettingsViewModelLazy
    val desktopSettingsViewModel: DesktopSettingsViewModel by desktopSettingsViewModelLazy
    val lxPluginSettingsViewModel: LxPluginSettingsViewModel by lxPluginSettingsViewModelLazy
    val lyricsResolver: LyricsResolver by lyricsResolverLazy
    val downloader: DesktopSongDownloader by downloaderLazy
    val downloadScanner: DesktopDownloadFolderScanner by downloadScannerLazy
    val downloadedQualities: StateFlow<Map<Long, String>> by downloadedQualitiesLazy
    val browserLocator: BrowserLocator by browserLocatorLazy
    val updateChecker: UpdateChecker by updateCheckerLazy
    val localMusic: LocalMusicActions by localMusicLazy
    val cloudMusic: CloudMusicActions by cloudMusicLazy
    val recognition: DesktopRecognition by recognitionLazy
    val songLinkRequests: SongLinkRequests by songLinkRequestsLazy
    val linkPreviewResolver: LinkPreviewResolver by linkPreviewResolverLazy
    val listenTogether: ListenTogetherViewModel by listenTogetherLazy
    val privateUnreadMonitor: PrivateUnreadMonitor by privateUnreadMonitorLazy
    val onboardingCovers: OnboardingCoverSource by onboardingCoversLazy
    val dlnaCastManager: DlnaCastManager by dlnaCastManagerLazy

    constructor(
        homeViewModel: HomeViewModel,
        musicViewModel: MusicViewModel,
        kugouMusicViewModel: KugouMusicViewModel,
        kugouFollowNewViewModel: KugouFollowNewViewModel,
        podcastViewModel: PodcastHomeViewModel,
        newWorksViewModel: NewWorksViewModel,
        libraryViewModel: LibraryViewModel,
        loginViewModel: LoginViewModel,
        kugouLoginViewModel: KugouLoginViewModel,
        kugouConfig: KugouConfig,
        playerViewModel: PlayerViewModel,
        searchViewModel: SearchViewModel,
        commonSettingsViewModel: CommonSettingsViewModel,
        desktopSettingsViewModel: DesktopSettingsViewModel,
        lxPluginSettingsViewModel: LxPluginSettingsViewModel,
        plugins: PluginRepository,
        pluginPages: PluginPageHost,
        pluginCommands: PluginCommands,
        playerCards: PlayerCardSource,
        playbackController: DesktopPlaybackController,
        lyricsResolver: LyricsResolver,
        downloader: DesktopSongDownloader,
        downloadScanner: DesktopDownloadFolderScanner,
        downloadedQualities: StateFlow<Map<Long, String>>,
        desktopPreferences: DesktopPreferences,
        settingsPreferences: SettingsPreferences,
        sessionMonitor: SessionMonitor,
        browserLocator: BrowserLocator,
        updateChecker: UpdateChecker,
        songActions: SongActionSources,
        localMusic: LocalMusicActions,
        cloudMusic: CloudMusicActions,
        recognition: DesktopRecognition,
        songQuality: SongQualityCache,
        playbackRepository: PlaybackRepository,
        songLinkRequests: SongLinkRequests,
        linkPreviewResolver: LinkPreviewResolver,
        listenTogether: ListenTogetherViewModel,
        privateUnreadMonitor: PrivateUnreadMonitor,
        coverColorMemory: CoverColorMemory,
        userPreferences: UserPreferences,
        accountSwitcher: AccountSwitcher,
        onboardingCovers: OnboardingCoverSource,
        lanLink: LanLinkDesktopHost,
        remoteCoordinator: LanLinkRemoteCoordinator,
        dlnaCastManager: DlnaCastManager,
        pageViewModels: PageViewModelFactory
    ) : this(
        homeViewModel = homeViewModel,
        musicViewModelLazy = lazyOf(musicViewModel),
        kugouMusicViewModelLazy = lazyOf(kugouMusicViewModel),
        kugouFollowNewViewModelLazy = lazyOf(kugouFollowNewViewModel),
        podcastViewModelLazy = lazyOf(podcastViewModel),
        newWorksViewModelLazy = lazyOf(newWorksViewModel),
        libraryViewModel = libraryViewModel,
        loginViewModelLazy = lazyOf(loginViewModel),
        kugouLoginViewModelLazy = lazyOf(kugouLoginViewModel),
        kugouConfig = kugouConfig,
        playerViewModel = playerViewModel,
        searchViewModelLazy = lazyOf(searchViewModel),
        commonSettingsViewModelLazy = lazyOf(commonSettingsViewModel),
        desktopSettingsViewModelLazy = lazyOf(desktopSettingsViewModel),
        lxPluginSettingsViewModelLazy = lazyOf(lxPluginSettingsViewModel),
        plugins = plugins,
        pluginPages = pluginPages,
        pluginCommands = pluginCommands,
        playerCards = playerCards,
        playbackController = playbackController,
        lyricsResolverLazy = lazyOf(lyricsResolver),
        downloaderLazy = lazyOf(downloader),
        downloadScannerLazy = lazyOf(downloadScanner),
        downloadedQualitiesLazy = lazyOf(downloadedQualities),
        desktopPreferences = desktopPreferences,
        settingsPreferences = settingsPreferences,
        sessionMonitor = sessionMonitor,
        browserLocatorLazy = lazyOf(browserLocator),
        updateCheckerLazy = lazyOf(updateChecker),
        songActions = songActions,
        localMusicLazy = lazyOf(localMusic),
        cloudMusicLazy = lazyOf(cloudMusic),
        recognitionLazy = lazyOf(recognition),
        songQuality = songQuality,
        playbackRepository = playbackRepository,
        songLinkRequestsLazy = lazyOf(songLinkRequests),
        linkPreviewResolverLazy = lazyOf(linkPreviewResolver),
        listenTogetherLazy = lazyOf(listenTogether),
        privateUnreadMonitorLazy = lazyOf(privateUnreadMonitor),
        coverColorMemory = coverColorMemory,
        userPreferences = userPreferences,
        accountSwitcher = accountSwitcher,
        onboardingCoversLazy = lazyOf(onboardingCovers),
        lanLink = lanLink,
        remoteCoordinator = remoteCoordinator,
        dlnaCastManagerLazy = lazyOf(dlnaCastManager),
        pageViewModels = pageViewModels
    )
}
