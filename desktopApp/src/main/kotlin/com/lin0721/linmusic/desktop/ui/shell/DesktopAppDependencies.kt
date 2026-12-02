package com.lin0721.linmusic.desktop.ui.shell

import com.lin0721.linmusic.core.plugin.PlayerCardSource
import com.lin0721.linmusic.core.plugin.PluginCommands
import com.lin0721.linmusic.core.plugin.PluginPageHost
import com.lin0721.linmusic.core.plugin.PluginRepository
import com.lin0721.linmusic.core.ui.theme.CoverColorMemory
import androidx.lifecycle.ViewModel
import com.lin0721.linmusic.core.auth.AccountSwitcher
import com.lin0721.linmusic.core.onboarding.OnboardingCoverSource
import com.lin0721.linmusic.core.auth.KugouLoginViewModel
import com.lin0721.linmusic.core.auth.LoginViewModel
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.auth.SessionMonitor
import com.lin0721.linmusic.core.kugou.KugouConfig
import com.lin0721.linmusic.core.deeplink.LinkPreviewResolver
import com.lin0721.linmusic.core.deeplink.SongLinkRequests
import com.lin0721.linmusic.core.dlna.DlnaCastManager
import com.lin0721.linmusic.core.lanlink.LanLinkDesktopHost
import com.lin0721.linmusic.core.lanlink.LanLinkRemoteCoordinator
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.player.LyricsResolver
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.core.songquality.SongQualityCache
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
import com.lin0721.linmusic.feature.music.ui.MusicViewModel
import com.lin0721.linmusic.feature.newworks.ui.NewWorksViewModel
import com.lin0721.linmusic.feature.listentogether.ui.ListenTogetherViewModel
import com.lin0721.linmusic.feature.message.ui.PrivateUnreadMonitor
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

// 应用壳需要的全部依赖，启动时构造一次后显式向下传递
class DesktopAppDependencies(
    val homeViewModel: HomeViewModel,
    val musicViewModel: MusicViewModel,
    val podcastViewModel: PodcastHomeViewModel,
    val newWorksViewModel: NewWorksViewModel,
    val libraryViewModel: LibraryViewModel,
    val loginViewModel: LoginViewModel,
    val kugouLoginViewModel: KugouLoginViewModel,
    val kugouConfig: KugouConfig,
    val playerViewModel: PlayerViewModel,
    val searchViewModel: SearchViewModel,
    val commonSettingsViewModel: CommonSettingsViewModel,
    val desktopSettingsViewModel: DesktopSettingsViewModel,
    val lxPluginSettingsViewModel: LxPluginSettingsViewModel,
    val plugins: PluginRepository,
    val pluginPages: PluginPageHost,
    val pluginCommands: PluginCommands,
    val playerCards: PlayerCardSource,
    val playbackController: DesktopPlaybackController,
    val lyricsResolver: LyricsResolver,
    val downloader: DesktopSongDownloader,
    val downloadScanner: DesktopDownloadFolderScanner,
    val downloadedQualities: StateFlow<Map<Long, String>>,
    val desktopPreferences: DesktopPreferences,
    val settingsPreferences: SettingsPreferences,
    val sessionMonitor: SessionMonitor,
    val browserLocator: BrowserLocator,
    val updateChecker: UpdateChecker,
    val songActions: SongActionSources,
    val localMusic: LocalMusicActions,
    val cloudMusic: CloudMusicActions,
    val recognition: DesktopRecognition,
    val songQuality: SongQualityCache,
    val playbackRepository: PlaybackRepository,
    val songLinkRequests: SongLinkRequests,
    val linkPreviewResolver: LinkPreviewResolver,
    val listenTogether: ListenTogetherViewModel,
    val privateUnreadMonitor: PrivateUnreadMonitor,
    val coverColorMemory: CoverColorMemory,
    val userPreferences: UserPreferences,
    val accountSwitcher: AccountSwitcher,
    val onboardingCovers: OnboardingCoverSource,
    val lanLink: LanLinkDesktopHost,
    val remoteCoordinator: LanLinkRemoteCoordinator,
    val dlnaCastManager: DlnaCastManager,
    val pageViewModels: PageViewModelFactory
)
