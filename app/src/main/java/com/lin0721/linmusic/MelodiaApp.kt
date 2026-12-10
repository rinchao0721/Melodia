package com.lin0721.linmusic

import com.lin0721.linmusic.feature.localmusic.ui.rememberLocalLikeTarget
import com.lin0721.linmusic.core.plugin.PluginContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.activity.ComponentActivity
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.core.ui.components.CollectPromptEffect
import com.lin0721.linmusic.core.ui.components.CoverPreviewOverlay
import com.lin0721.linmusic.core.ui.components.CoverPreviewState
import com.lin0721.linmusic.core.ui.components.KugouLoginBottomSheet
import com.lin0721.linmusic.core.ui.components.LocalCoverPreview
import com.lin0721.linmusic.core.ui.components.PlaylistCollectSheet
import com.lin0721.linmusic.core.ui.components.LoginBottomSheet
import com.lin0721.linmusic.core.ui.components.AccountSwitchConfirmDialog
import com.lin0721.linmusic.core.ui.components.AddAccountPlatformSheet
import com.lin0721.linmusic.core.ui.components.ProfileSidebar
import com.lin0721.linmusic.core.ui.components.rememberAccountSwitchController
import com.lin0721.linmusic.core.ui.components.WebViewLoginScreen
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.deeplink.ClipboardLinkFloatingCard
import com.lin0721.linmusic.core.deeplink.LinkPreviewResolver
import com.lin0721.linmusic.core.deeplink.LinkPreviewState
import com.lin0721.linmusic.core.deeplink.SongLinkRequests
import com.lin0721.linmusic.core.deeplink.SongLinkTarget
import com.lin0721.linmusic.core.deeplink.enqueueLinkQueueItemNext
import com.lin0721.linmusic.core.deeplink.openEntity
import com.lin0721.linmusic.core.deeplink.enqueueLinkTrackNext
import com.lin0721.linmusic.core.deeplink.playLinkQueueItem
import com.lin0721.linmusic.core.deeplink.playLinkTrack
import com.lin0721.linmusic.core.deeplink.toFallbackQueueItem
import com.lin0721.linmusic.core.kugou.KugouClientMode
import com.lin0721.linmusic.core.kugou.KugouConfig
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import com.lin0721.linmusic.core.ui.back.LocalPredictiveBackEnabled
import com.lin0721.linmusic.core.ui.back.MelodiaBackHandler
import com.lin0721.linmusic.core.ui.back.decelerateBackProgress
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.ScreenSlideDurationMs
import com.lin0721.linmusic.core.ui.components.MiniPlayerCard
import com.lin0721.linmusic.core.ui.components.MiniPlayerLikeMode
import com.lin0721.linmusic.core.ui.components.SwipeQueueTarget
import com.lin0721.linmusic.core.ui.theme.skinBackdropRoot
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricRequests
import com.lin0721.linmusic.feature.listentogether.ui.ListenTogetherRoomHost
import com.lin0721.linmusic.feature.recognition.service.PlaybackRecognitionState
import com.lin0721.linmusic.feature.recognition.ui.RecognitionScreen
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.InfoCardRadius
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.update.UpdateChecker
import com.lin0721.linmusic.feature.library.ui.LibraryViewModel
import com.lin0721.linmusic.core.preferences.BottomBarItem
import com.lin0721.linmusic.core.preferences.BottomBarLayout
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.ui.components.LocalShowSongVipBadge
import com.lin0721.linmusic.feature.home.ui.HomeViewModel
import com.lin0721.linmusic.feature.settings.ui.UpdateDialog
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.flow.first
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import com.lin0721.linmusic.core.auth.AccountEvents
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.feature.message.ui.PrivateConversationPreviewStore
import com.lin0721.linmusic.core.auth.AccountSwitchReason
import com.lin0721.linmusic.core.auth.SessionMonitor
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.lanlink.PlaybackTarget
import com.lin0721.linmusic.core.lanlink.LanLinkAndroidClient
import com.lin0721.linmusic.core.lanlink.RoutingPlaybackController
import com.lin0721.linmusic.core.player.PlayerManager
import com.lin0721.linmusic.core.player.PlayerPageRequests
import com.lin0721.linmusic.core.player.SleepTimerRequests
import com.lin0721.linmusic.feature.player.ui.OutputDeviceSheet
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaWindowSizeClass
import com.lin0721.linmusic.core.ui.theme.MelodiaWindowSizeClass
import com.lin0721.linmusic.core.ui.theme.rememberMelodiaWindowSizeClass
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaOrientationClass
import com.lin0721.linmusic.core.ui.theme.MelodiaOrientationClass
import com.lin0721.linmusic.core.ui.theme.rememberMelodiaOrientationClass
import com.lin0721.linmusic.feature.player.ui.PlayerDockPanel
import com.lin0721.linmusic.core.ui.theme.PanelFullscreenSpec
import com.lin0721.linmusic.core.ui.theme.PanelRiseSpec
import com.lin0721.linmusic.core.ui.theme.rememberMelodiaPlayerPanelWidth
import com.lin0721.linmusic.core.ui.theme.ProvideMelodiaContentSizeClass
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaNavigationBarConsumed
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaStatusBarConsumed
import com.lin0721.linmusic.core.ui.badge.DragBadgeOverlayHost
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaPlayerPanelAtStart
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.player.FfmpegInstallPrompt
import com.lin0721.linmusic.core.player.ffmpeg.FfmpegCatalogInfo
import com.lin0721.linmusic.core.player.ffmpeg.FfmpegComponentManager
import com.lin0721.linmusic.core.player.ffmpeg.FfmpegComponentState
import com.lin0721.linmusic.core.player.ffmpeg.formatComponentSize
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import kotlinx.coroutines.Job
import kotlin.math.roundToInt

private val SidebarWidth = 310.dp

// 播放面板生长起点的圆角，与 MiniPlayerCard 一致，长到全高时过渡到 InfoCardRadius
private val PanelRiseStartRadius = 8.dp

// 面板生长进度走到这个比例时完全不透明，此前与底下的迷你条交叉淡入
private const val PanelRiseFadeFraction = 0.4f

internal const val PANEL_BACK_MIN_VALUE = 0.85f

// 平板面板返回跟手进度：从完全展开的 1f 往回拖到最低 0.85f
internal fun computePanelBackValue(progress: Float): Float =
    1f - (1f - PANEL_BACK_MIN_VALUE) * decelerateBackProgress(progress)

private enum class GlobalBackTarget {
    Undecided,
    PlayerSheet,
    Sidebar,
    Page,
    Ignored
}

private enum class PanelBackPhase {
    Idle,
    Seeking,
    Canceling
}

private enum class PanelBackSession {
    Undecided,
    Active,
    Ignored
}

private sealed interface PanelRiseIntent {
    data object ResetOffPanel : PanelRiseIntent
    data object Open : PanelRiseIntent
    data object Close : PanelRiseIntent
    data class Seek(val value: Float) : PanelRiseIntent
    data object CancelToOpen : PanelRiseIntent
}

private sealed interface PanelFullscreenIntent {
    data object SnapOff : PanelFullscreenIntent
    data class Animate(val targetFullscreen: Boolean) : PanelFullscreenIntent
    data class Seek(val value: Float) : PanelFullscreenIntent
    data object CancelToFullscreen : PanelFullscreenIntent
}

// 面板生长时的可见区域：宽度不变，只裁上下边界；底部延伸至手势条时底角随进度收平
private class PanelRevealShape(
    private val top: Float,
    private val bottom: Float,
    private val topRadius: Float,
    private val bottomRadius: Float = topRadius
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(
            RoundRect(
                left = 0f,
                top = top,
                right = size.width,
                bottom = bottom,
                topLeftCornerRadius = CornerRadius(topRadius),
                topRightCornerRadius = CornerRadius(topRadius),
                bottomRightCornerRadius = CornerRadius(bottomRadius),
                bottomLeftCornerRadius = CornerRadius(bottomRadius)
            )
        )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MelodiaApp() {
    val motion = LocalUiMotion.current
    val viewModel: HomeViewModel = koinViewModel()
    val libraryViewModel: LibraryViewModel = koinViewModel()
    val settingsPreferences: SettingsPreferences = koinInject()
    val bottomBarLayout by settingsPreferences.bottomBarLayout.collectAsStateWithLifecycle(initialValue = BottomBarLayout.DEFAULT)
    val bottomBarIconOnly by settingsPreferences.bottomBarIconOnly.collectAsStateWithLifecycle(initialValue = false)
    val bottomBarGradient by settingsPreferences.bottomBarGradient.collectAsStateWithLifecycle(initialValue = false)
    val playerPageMode by settingsPreferences.playerPageMode
        .collectAsStateWithLifecycle(initialValue = SettingsPreferences.PLAYER_PAGE_MODE_AUTO)
    val sidePlayerPinned by settingsPreferences.sidePlayerPinned.collectAsStateWithLifecycle(initialValue = true)
    val sidePlayerPosition by settingsPreferences.sidePlayerPosition
        .collectAsStateWithLifecycle(initialValue = SettingsPreferences.SIDE_PLAYER_POSITION_RIGHT)
    val isPanelAtStart = sidePlayerPosition == SettingsPreferences.SIDE_PLAYER_POSITION_LEFT
    val tabletImmersiveMode by settingsPreferences.tabletImmersiveMode.collectAsStateWithLifecycle(initialValue = false)
    val tabletEdgeToEdgeCards by settingsPreferences.tabletEdgeToEdgeCards.collectAsStateWithLifecycle(initialValue = false)
    val sidebarMessageEnabled by settingsPreferences.sidebarMessageEnabled.collectAsStateWithLifecycle(initialValue = true)
    val showSongVipBadge by settingsPreferences.showSongVipBadge.collectAsStateWithLifecycle(initialValue = true)
    val browsePlatform by viewModel.browsePlatform.collectAsStateWithLifecycle()
    val isKugouEnabled by viewModel.isKugouEnabled.collectAsStateWithLifecycle()
    val kugouAccount by viewModel.kugouAccount.collectAsStateWithLifecycle()
    val platformCapabilities = com.lin0721.linmusic.core.platform.PlatformCapabilities.of(browsePlatform)
    // 播放队列和状态走 RoutingPlaybackController，系统播放器特有属性（ffmpeg 提示、首选输出设备）保留 PlayerManager
    val playerManager: PlayerManager = koinInject()
    val routingController: RoutingPlaybackController = koinInject()
    val activeTarget by routingController.activeTarget.collectAsStateWithLifecycle()
    val dlnaCastManager: com.lin0721.linmusic.core.dlna.DlnaCastManager = koinInject()
    val dlnaTarget by dlnaCastManager.target.collectAsStateWithLifecycle()
    val remoteDeviceName = (activeTarget as? PlaybackTarget.Remote)?.peer?.deviceName
        ?: (dlnaTarget as? com.lin0721.linmusic.core.dlna.DlnaCastManager.CastTarget.Dlna)?.device?.friendlyName
    var showMiniDeviceSheet by remember { mutableStateOf(false) }
    val lanLinkClient: LanLinkAndroidClient = koinInject()
    val lanLinkEnabled by lanLinkClient.enabled.collectAsStateWithLifecycle()
    val lanLinkPeer by lanLinkClient.connectedDevice.collectAsStateWithLifecycle()
    // 迷你条设备按钮只在联动已连接时出现，未连接时本机输出切换走播放页入口
    val onMiniDeviceClick: (() -> Unit)? = if ((lanLinkEnabled && lanLinkPeer != null) || remoteDeviceName != null) {
        { showMiniDeviceSheet = true }
    } else {
        null
    }
    val ffmpegComponentManager: FfmpegComponentManager = koinInject()
    val currentTrack by viewModel.playerManager.nowPlaying.collectAsStateWithLifecycle()
    val previousQueueItem by viewModel.playerManager.previousQueueItem.collectAsStateWithLifecycle()
    val nextQueueItem by viewModel.playerManager.nextQueueItem.collectAsStateWithLifecycle()
    val currentQueueIndex by viewModel.playerManager.currentIndex.collectAsStateWithLifecycle()
    val currentQueueItem by viewModel.playerManager.currentQueueItem.collectAsStateWithLifecycle()
    val swipeQueueTarget = SwipeQueueTarget(currentQueueIndex, currentQueueItem?.songId?.toString())
    val isPlaying by viewModel.playerManager.isPlaying.collectAsStateWithLifecycle()
    // 迷你播放条按钮专用：弱网缓冲期间也要立刻显示"暂停中"图标，不能等音频真正流出的 isPlaying
    val miniPlayerShowPause by viewModel.playerManager.playWhenReady.collectAsStateWithLifecycle()
    val currentPositionState = viewModel.playerManager.currentPosition.collectAsStateWithLifecycle()
    val currentPositionProvider = { currentPositionState.value }
    val duration by viewModel.playerManager.duration.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val privateUnreadMonitor: com.lin0721.linmusic.feature.message.ui.PrivateUnreadMonitor = koinInject()
    val privateUnreadCount by privateUnreadMonitor.unreadCount.collectAsStateWithLifecycle()
    // 私信未读只在前台轮询
    val appLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(appLifecycleOwner, privateUnreadMonitor) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> privateUnreadMonitor.setForeground(true)
                Lifecycle.Event.ON_STOP -> privateUnreadMonitor.setForeground(false)
                else -> Unit
            }
        }
        appLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { appLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val collectState by viewModel.collectState.collectAsStateWithLifecycle()
    val likedSongIds by viewModel.likedSongIds.collectAsStateWithLifecycle()
    // mini 栏＋按钮触发的"收藏到歌单"弹层，非 null 时显示
    var miniCollectSongId by remember { mutableStateOf<Long?>(null) }
    val podcastState by viewModel.podcastState.collectAsStateWithLifecycle()
    val localLike = rememberLocalLikeTarget(currentQueueItem?.localUri?.takeIf { !podcastState.isPodcast })
    val miniPlayerLikeMode = when {
        !podcastState.isPodcast -> MiniPlayerLikeMode.Collect
        podcastState.canSubscribe -> MiniPlayerLikeMode.Subscribe
        else -> MiniPlayerLikeMode.Hidden
    }
    val isMiniPlayerLiked = when {
        podcastState.isPodcast -> podcastState.subscribed
        localLike != null -> localLike.isLiked
        else -> currentTrack?.mediaId?.toLongOrNull()?.let { it in likedSongIds } ?: false
    }
    val onMiniPlayerLikeClick: () -> Unit = {
        if (podcastState.isPodcast) {
            viewModel.toggleSubscribe()
        } else if (localLike != null) {
            localLike.toggle()
        } else {
            currentTrack?.mediaId?.toLongOrNull()?.let { songId ->
                if (isMiniPlayerLiked) {
                    miniCollectSongId = songId
                    viewModel.prepareCollectDialog(songId)
                } else {
                    viewModel.quickLike(songId)
                }
            }
        }
    }
    CollectPromptEffect(viewModel.collectPromptEvent) { songId ->
        miniCollectSongId = songId
        viewModel.prepareCollectDialog(songId)
    }

    val playerSheet = rememberMelodiaPlayerSheetState()
    val navigation = rememberMelodiaNavigationState()
    val coverPreviewState = remember { CoverPreviewState() }
    val pluginContent: PluginContent = koinInject()
    LaunchedEffect(navigation) { pluginContent.opens.collect { navigation.openPlaylist(it.id, false) } }
    val sidebar = rememberMelodiaSidebarState(SidebarWidth)

    val playbackRepository: PlaybackRepository = koinInject()
    val songLinkRequests: SongLinkRequests = koinInject()
    val linkPreviewResolver: LinkPreviewResolver = koinInject()
    val scope = rememberCoroutineScope()

    // 动态同步底栏首个可用路由为首选根 Tab
    LaunchedEffect(bottomBarLayout) {
        val firstRoute = bottomBarLayout.firstOrNull { it.visible && it.item.isRoute }
        val rootScreen = when (firstRoute?.item) {
            BottomBarItem.SEARCH -> Screen.Search
            BottomBarItem.LIBRARY -> Screen.Library
            BottomBarItem.LOCAL_MUSIC -> Screen.LocalMusic
            BottomBarItem.DOWNLOADS -> Screen.Downloads
            BottomBarItem.CLOUD -> Screen.Cloud
            BottomBarItem.PROFILE -> Screen.MyProfile
            else -> Screen.Home
        }
        navigation.updateDefaultRootTab(rootScreen)
    }

    // 冷启动落地页：开启「启动默认打开音乐库」时落地音乐库，仅冷启动时生效一次
    var coldStartApplied by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (coldStartApplied) return@LaunchedEffect
        if (settingsPreferences.startInLibrary.first()) {
            navigation.openTab(Screen.Library)
        }
        coldStartApplied = true
    }

    // 听歌识曲全屏覆盖层，盖住底栏与迷你播放条
    var showRecognition by remember { mutableStateOf(false) }
    val playbackRecognitionState: PlaybackRecognitionState = koinInject()
    // 悬浮歌词的设置按钮：先进设置页，由设置页消费请求并展开歌词子菜单
    val floatingLyricRequests: FloatingLyricRequests = koinInject()
    val pendingLyricSettings by floatingLyricRequests.pendingOpenSettings.collectAsStateWithLifecycle()
    LaunchedEffect(pendingLyricSettings) {
        if (pendingLyricSettings) navigation.navigateTo(Screen.Settings)
    }
    // 网页登录界面可见性状态
    var isLoginScreenVisible by remember { mutableStateOf(false) }
    // 侧边栏未登录入口触发的登录，侧栏可从任意页面拉出，登录界面挂在全局层
    var showSidebarLoginSheet by remember { mutableStateOf(false) }
    var showSidebarWebLogin by remember { mutableStateOf(false) }
    // 侧边栏「添加帐号」打开的登录
    var sidebarLoginAddAccount by remember { mutableStateOf(false) }
    val userPreferences: UserPreferences = koinInject()
    val conversationPreviewStore: PrivateConversationPreviewStore = koinInject()
    val allAccounts by userPreferences.allAccounts.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentAccountId by userPreferences.currentAccountId.collectAsStateWithLifecycle(initialValue = null)
    val accountSwitchController = rememberAccountSwitchController()
    var showAddAccountPicker by remember { mutableStateOf(false) }
    var kugouLoginAddAccount by remember { mutableStateOf(false) }
    val conversationPreview by conversationPreviewStore.state.collectAsStateWithLifecycle()
    val sessionMonitor: SessionMonitor = koinInject()
    val kugouConfig: KugouConfig = koinInject()
    val kugouClientMode by settingsPreferences.kugouClientMode.collectAsStateWithLifecycle<KugouClientMode?>(initialValue = null)
    LaunchedEffect(kugouClientMode) {
        kugouClientMode?.let(kugouConfig::updateMode)
    }
    var showKugouLoginSheet by remember { mutableStateOf(false) }
    LaunchedEffect(sessionMonitor) {
        sessionMonitor.watch {}
    }
    LaunchedEffect(sessionMonitor) {
        sessionMonitor.expiredNotices.collect { notice ->
            val nextProfile = notice.nextProfile
            if (nextProfile != null) {
                ToastManager.showToast(AppI18n.current.common.accountExpiredSwitched(nextProfile.nickname))
            } else {
                ToastManager.showToast(AppI18n.current.common.accountExpiredRelogin)
                sidebarLoginAddAccount = false
                showSidebarLoginSheet = true
            }
        }
    }
    LaunchedEffect(sessionMonitor) {
        sessionMonitor.platformExpiredNotices.collect { notice ->
            if (notice.platform == MusicPlatform.KUGOU) {
                val nextAccount = notice.nextAccount
                if (nextAccount != null) {
                    ToastManager.showToast(
                        AppI18n.current.common.kugouExpiredSwitched(
                            nextAccount.nickname.ifBlank { nextAccount.effectivePlatformUid }
                        )
                    )
                } else {
                    ToastManager.showToast(AppI18n.current.common.kugouExpiredRelogin)
                    showKugouLoginSheet = true
                }
            }
        }
    }
    // 打开侧边栏先显示缓存，再后台刷新私信预览
    LaunchedEffect(sidebar.isOpen, userProfile?.uid, sidebarMessageEnabled) {
        if (sidebar.isOpen && userProfile != null && sidebarMessageEnabled) conversationPreviewStore.refresh()
    }
    LaunchedEffect(navigation, sidebar) {
        AccountEvents.switched.collect { event ->
            if (sidebar.isOpen) sidebar.close()
            if (event.reason != AccountSwitchReason.ADDED || event.previousUid != null) {
                navigation.openTab(Screen.Home)
            }
        }
    }
    // 悬浮播放卡片 + 导航栏的实际高度，下发给各页面用作列表底部留白
    var bottomOverlayHeight by remember { mutableStateOf(0.dp) }
    val miniPlayerSuppressor = remember { MiniPlayerSuppressor() }
    // 平板适配断点，顶层下发供 MelodiaBottomOverlay 及后续各阶段消费
    val windowSizeClass = rememberMelodiaWindowSizeClass()
    // 方向维度，与宽度断点独立组合
    val orientationClass = rememberMelodiaOrientationClass()
    // Expanded 断点下播放器是否展开为常驻侧栏面板；与手机端 playerSheet 完全独立的状态机。
    // 面板在任意页面都保持展开态（不局限于 Tab 根页面）
    var isPanelExpanded by remember { mutableStateOf(false) }
    // 宽屏下是否用侧栏面板承载播放页；否则与手机一样走底部上滑的全屏播放页
    val usePanel = windowSizeClass == MelodiaWindowSizeClass.Expanded && when (playerPageMode) {
        SettingsPreferences.PLAYER_PAGE_MODE_FULLSCREEN -> false
        SettingsPreferences.PLAYER_PAGE_MODE_SIDE -> true
        else -> orientationClass == MelodiaOrientationClass.Landscape
    }
    val isPanelVisible = usePanel && isPanelExpanded
    // 面板展开分两段：rise 从迷你条位置向上长到全高（浮在内容区之上）；长满后内容区在面板遮挡下一帧切换为
    // 让位态（宽度、页面密度、卡片边距、底栏长度同时到位）。收起时先在面板遮挡下切回全宽，再让面板缩回迷你条
    val panelRise = remember { Animatable(0f) }
    var isPanelDocked by remember { mutableStateOf(false) }
    // 面板铺满全屏：由面板左上角的侧栏按钮切换；面板收起或离开 Expanded 时一并退出
    var isPanelFullscreen by remember { mutableStateOf(false) }
    val panelFullscreen = remember { Animatable(0f) }
    var isLyricsFullScreen by remember { mutableStateOf(false) }
    var isLyricsControlsVisible by remember { mutableStateOf(true) }

    var riseBackPhase by remember { mutableStateOf(PanelBackPhase.Idle) }
    var riseBackProgress by remember { mutableFloatStateOf(0f) }
    var fullscreenBackPhase by remember { mutableStateOf(PanelBackPhase.Idle) }
    var fullscreenBackProgress by remember { mutableFloatStateOf(0f) }

    val latestUsePanel by rememberUpdatedState(usePanel)
    val latestLyricsFullscreen by rememberUpdatedState(isLyricsFullScreen)
    val latestSidePlayerPinned by rememberUpdatedState(sidePlayerPinned)
    val latestSidebarOpen by rememberUpdatedState(sidebar.isOpen)
    val latestMotion by rememberUpdatedState(motion)

    // 单一协程串行消费面板升起/收起与返回跟手进度，防止手势与状态切换并发调用 Animatable
    LaunchedEffect(panelRise) {
        snapshotFlow {
            // 直接读状态而非重组后的快照：返回提交改完布尔值的那一帧就要走收起，不能先被判成展开
            val panelVisible = latestUsePanel && isPanelExpanded
            val canRiseBack = panelVisible && !latestSidePlayerPinned && !latestSidebarOpen
            when {
                !latestUsePanel -> PanelRiseIntent.ResetOffPanel
                !panelVisible -> PanelRiseIntent.Close
                riseBackPhase == PanelBackPhase.Seeking && canRiseBack ->
                    PanelRiseIntent.Seek(computePanelBackValue(riseBackProgress))
                riseBackPhase == PanelBackPhase.Canceling && canRiseBack ->
                    PanelRiseIntent.CancelToOpen
                else -> PanelRiseIntent.Open
            }
        }.collectLatest { intent ->
            when (intent) {
                PanelRiseIntent.ResetOffPanel -> {
                    riseBackPhase = PanelBackPhase.Idle
                    isPanelFullscreen = false
                    isPanelExpanded = false
                    isPanelDocked = false
                    panelRise.snapTo(0f)
                }
                PanelRiseIntent.Close -> {
                    riseBackPhase = PanelBackPhase.Idle
                    isPanelFullscreen = false
                    isPanelDocked = false
                    panelRise.animateTo(0f, latestMotion.spec(PanelRiseSpec))
                }
                PanelRiseIntent.Open -> {
                    riseBackPhase = PanelBackPhase.Idle
                    panelRise.animateTo(1f, latestMotion.spec(PanelRiseSpec))
                    isPanelDocked = true
                }
                is PanelRiseIntent.Seek -> {
                    panelRise.snapTo(intent.value)
                }
                PanelRiseIntent.CancelToOpen -> {
                    try {
                        panelRise.animateTo(1f, latestMotion.spec(PanelRiseSpec))
                        isPanelDocked = true
                    } finally {
                        if (riseBackPhase == PanelBackPhase.Canceling) {
                            riseBackPhase = PanelBackPhase.Idle
                        }
                    }
                }
            }
        }
    }

    // 切到侧栏模式（设置变更或旋转）时收起已打开的底部全屏播放页
    LaunchedEffect(usePanel) {
        if (usePanel && playerSheet.isOpen) playerSheet.animateTo(false, 0f)
    }
    val isPanelShown by remember { derivedStateOf { panelRise.value > 0f } }
    var hasPanelBeenShown by remember { mutableStateOf(false) }
    LaunchedEffect(isPanelShown) {
        if (isPanelShown) hasPanelBeenShown = true
    }

    // 单一协程串行消费面板全屏/侧栏切换与返回跟手进度，避免被打断在半路
    LaunchedEffect(panelFullscreen) {
        snapshotFlow {
            when {
                !latestUsePanel -> PanelFullscreenIntent.SnapOff
                !isPanelFullscreen -> PanelFullscreenIntent.Animate(targetFullscreen = false)
                fullscreenBackPhase == PanelBackPhase.Seeking && !latestLyricsFullscreen ->
                    PanelFullscreenIntent.Seek(computePanelBackValue(fullscreenBackProgress))
                fullscreenBackPhase == PanelBackPhase.Canceling && !latestLyricsFullscreen ->
                    PanelFullscreenIntent.CancelToFullscreen
                else -> PanelFullscreenIntent.Animate(targetFullscreen = true)
            }
        }.collectLatest { intent ->
            when (intent) {
                PanelFullscreenIntent.SnapOff -> {
                    fullscreenBackPhase = PanelBackPhase.Idle
                    panelFullscreen.snapTo(0f)
                }
                is PanelFullscreenIntent.Animate -> {
                    fullscreenBackPhase = PanelBackPhase.Idle
                    if (intent.targetFullscreen) {
                        // 面板尚未显示时直接就位：默认全屏展开若与升起动画同时拉宽，首帧组合时进度已走一半，宽度会跳变
                        if (Snapshot.withoutReadObservation { panelRise.value == 0f }) {
                            panelFullscreen.snapTo(1f)
                        } else {
                            panelFullscreen.animateTo(1f, latestMotion.spec(PanelFullscreenSpec))
                        }
                    } else {
                        panelFullscreen.animateTo(0f, latestMotion.spec(PanelFullscreenSpec))
                    }
                }
                is PanelFullscreenIntent.Seek -> {
                    panelFullscreen.snapTo(intent.value)
                }
                PanelFullscreenIntent.CancelToFullscreen -> {
                    try {
                        panelFullscreen.animateTo(1f, latestMotion.spec(PanelFullscreenSpec))
                    } finally {
                        if (fullscreenBackPhase == PanelBackPhase.Canceling) {
                            fullscreenBackPhase = PanelBackPhase.Idle
                        }
                    }
                }
            }
        }
    }

    val panelWidth = rememberMelodiaPlayerPanelWidth()
    // 主页面内容层的实际宽度，用于算出播放面板铺满全屏时的卡片宽度
    var contentLayerWidth by remember { mutableStateOf(0.dp) }
    // 原始系统栏高度，双卡片模式下两张卡片据此避让；此处在任何 consumeWindowInsets 之外，读到的是完整值
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val context = LocalContext.current
    val window = (context as? ComponentActivity)?.window
    val insetsController = remember(window) {
        window?.let { WindowCompat.getInsetsController(it, it.decorView) }
    }

    val isTabletImmersive = windowSizeClass == MelodiaWindowSizeClass.Expanded && tabletImmersiveMode
    val shouldHideSystemBars = isTabletImmersive || if (usePanel) {
        isLyricsFullScreen
    } else {
        isLyricsFullScreen && !isLyricsControlsVisible
    }

    DisposableEffect(shouldHideSystemBars, insetsController) {
        if (shouldHideSystemBars) {
            insetsController?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val hazeState = remember { HazeState() }
    val density = LocalDensity.current

    val toastMessage = rememberGlobalToastMessage()

    fun openPanel() {
        isPanelExpanded = true
    }

    val currentUsePanel by rememberUpdatedState(usePanel)

    // 通知栏定时关闭入口：展开播放页后由 FullPlayerScreen 消费并弹出定时关闭面板
    val sleepTimerRequests: SleepTimerRequests = koinInject()
    val pendingSleepTimer by sleepTimerRequests.pendingOpenTimer.collectAsStateWithLifecycle()
    LaunchedEffect(pendingSleepTimer, currentTrack) {
        if (pendingSleepTimer && currentTrack != null) {
            if (sidebar.isOpen) sidebar.close()
            showRecognition = false
            if (currentUsePanel) {
                openPanel()
            } else {
                playerSheet.animateTo(true, 0f)
            }
        }
    }

    // 点了后台内录的结果通知或长按快捷设置识曲磁贴：收起上层浮层再打开识曲页
    val pendingRecognitionResult by playbackRecognitionState.pendingOpenResult.collectAsStateWithLifecycle()
    LaunchedEffect(pendingRecognitionResult) {
        if (pendingRecognitionResult) {
            if (sidebar.isOpen) sidebar.close()
            if (playerSheet.isOpen) {
                navigation.resetPlayerNavigation()
                playerSheet.animateTo(false, 0f)
            }
            showRecognition = true
        }
    }
    val pendingRecognitionPage by playbackRecognitionState.pendingOpenPage.collectAsStateWithLifecycle()
    LaunchedEffect(pendingRecognitionPage) {
        if (pendingRecognitionPage && playbackRecognitionState.consumeOpenPage()) {
            if (sidebar.isOpen) sidebar.close()
            if (playerSheet.isOpen) {
                navigation.resetPlayerNavigation()
                playerSheet.animateTo(false, 0f)
            }
            showRecognition = true
        }
    }

    // 桌面小组件入口：等曲目恢复后展开播放页
    val playerPageRequests: PlayerPageRequests = koinInject()
    val pendingPlayerPage by playerPageRequests.pendingOpenPlayer.collectAsStateWithLifecycle()
    LaunchedEffect(pendingPlayerPage, currentTrack) {
        if (pendingPlayerPage && currentTrack != null && playerPageRequests.consumeOpenPlayer()) {
            if (sidebar.isOpen) sidebar.close()
            showRecognition = false
            if (currentUsePanel) {
                openPanel()
            } else {
                playerSheet.animateTo(true, 0f)
            }
        }
    }

    // 从外链或分享进来：单曲拉到详情就非破坏性插播并展开播放页，歌单/专辑/歌手收起浮层并跳页
    LaunchedEffect(Unit) {
        songLinkRequests.pendingTarget.filterNotNull().collect { target ->
            songLinkRequests.consume()
            when (target) {
                is SongLinkTarget.Playlist -> {
                    if (sidebar.isOpen) sidebar.close()
                    if (playerSheet.isOpen) {
                        navigation.resetPlayerNavigation()
                        playerSheet.animateTo(false, 0f)
                    }
                    isPanelFullscreen = false
                    navigation.openPlaylist(target.id, target.isAlbum)
                }
                is SongLinkTarget.Artist -> {
                    if (sidebar.isOpen) sidebar.close()
                    if (playerSheet.isOpen) {
                        navigation.resetPlayerNavigation()
                        playerSheet.animateTo(false, 0f)
                    }
                    isPanelFullscreen = false
                    navigation.openArtist(target.id)
                }
                is SongLinkTarget.ExternalCollection -> {
                    if (sidebar.isOpen) sidebar.close()
                    if (playerSheet.isOpen) {
                        navigation.resetPlayerNavigation()
                        playerSheet.animateTo(false, 0f)
                    }
                    isPanelFullscreen = false
                    target.openEntity(
                        onArtist = navigation::openArtistEntity,
                        onPlaylist = navigation::openPlaylistEntity
                    )
                }
                is SongLinkTarget.Song -> {
                    val track = playbackRepository.getSongDetail(target.id).first().getOrNull()
                    if (track == null) {
                        ToastManager.showToast(AppI18n.current.common.songUnavailable)
                        return@collect
                    }
                    viewModel.playerManager.playLinkTrack(track, AppI18n.current.common.linkSourceLabel)
                    if (currentUsePanel) {
                        openPanel()
                    } else {
                        playerSheet.animateTo(true, 0f)
                    }
                }
                is SongLinkTarget.ExternalSong -> {
                    val item = linkPreviewResolver.resolve(target)?.queueItem ?: target.toFallbackQueueItem()
                    if (item == null) {
                        ToastManager.showToast(AppI18n.current.common.unsupportedOrExpiredLink)
                        return@collect
                    }
                    viewModel.playerManager.playLinkQueueItem(item, AppI18n.current.common.linkSourceLabel)
                    if (currentUsePanel) {
                        openPanel()
                    } else {
                        playerSheet.animateTo(true, 0f)
                    }
                }
            }
        }
    }

    // 剪贴板兜底：切回应用识别到网易云链接时，用轻浮条异步展示预览信息
    val clipboardLink by songLinkRequests.pendingClipboard.collectAsStateWithLifecycle()
    var clipboardPreviewState by remember { mutableStateOf<LinkPreviewState>(LinkPreviewState.Loading) }
    LaunchedEffect(clipboardLink) {
        val current = clipboardLink ?: return@LaunchedEffect
        clipboardPreviewState = LinkPreviewState.Loading
        val preview = linkPreviewResolver.resolve(current.target)
        clipboardPreviewState = if (preview != null) LinkPreviewState.Ready(preview) else LinkPreviewState.Failed
    }

    fun handleBack() {
        val shouldReopenPlayer = navigation.navigateBack()
        if (shouldReopenPlayer && !usePanel) {
            playerSheet.animateTo(true, 0f)
        }
    }

    LaunchedEffect(currentTrack?.mediaId) {
        val originId = navigation.playerNavOriginMediaId
        val currentId = currentTrack?.mediaId
        if (originId != null && currentId != null && currentId != originId) {
            navigation.resetPlayerNavigation()
        }
    }

    // 系统返回键与侧滑返回拦截：按优先级关闭浮层或返回上一级。
    // 当存在浮层、处于非主页 tab、当前栈深大于 1、或主页未处于「全部」默认分类时均由 handleBack() 逐级处理。
    // 侧栏面板钉住时不随返回键收起，直接交由内容导航处理
    val isAnyOverlayOpen = playerSheet.isOpen || navigation.isNavigatingFromPlayer || sidebar.isOpen ||
            navigation.canGoBackToHomeAll

    val pageBackGesture = remember { PageBackGestureState() }
    val predictiveBackEnabled by rememberUpdatedState(LocalPredictiveBackEnabled.current)
    val gestureSession = remember { object { var target = GlobalBackTarget.Undecided } }

    MelodiaBackHandler(
        enabled = isAnyOverlayOpen,
        onProgress = { event ->
            if (gestureSession.target == GlobalBackTarget.Undecided) {
                when {
                    playerSheet.isOpen -> {
                        gestureSession.target = GlobalBackTarget.PlayerSheet
                        playerSheet.onBackProgress(event.progress)
                    }
                    navigation.isNavigatingFromPlayer -> {
                        val target = navigation.peekBackTarget() as? BackTarget.Entry
                        if (target != null) {
                            gestureSession.target = GlobalBackTarget.Page
                            pageBackGesture.begin(
                                origin = navigation.currentEntry,
                                target = target.entry,
                                fromLeftEdge = event.fromLeftEdge,
                                progress = event.progress
                            )
                        } else {
                            gestureSession.target = GlobalBackTarget.Ignored
                        }
                    }
                    sidebar.isOpen -> {
                        gestureSession.target = GlobalBackTarget.Sidebar
                        sidebar.onBackProgress(event.progress)
                    }
                    navigation.canGoBackToHomeAll -> {
                        val target = navigation.peekBackTarget() as? BackTarget.Entry
                        if (target != null) {
                            gestureSession.target = GlobalBackTarget.Page
                            pageBackGesture.begin(
                                origin = navigation.currentEntry,
                                target = target.entry,
                                fromLeftEdge = event.fromLeftEdge,
                                progress = event.progress
                            )
                        } else {
                            gestureSession.target = GlobalBackTarget.Ignored
                        }
                    }
                    else -> gestureSession.target = GlobalBackTarget.Ignored
                }
            } else {
                when (gestureSession.target) {
                    GlobalBackTarget.PlayerSheet -> playerSheet.onBackProgress(event.progress)
                    GlobalBackTarget.Sidebar -> sidebar.onBackProgress(event.progress)
                    GlobalBackTarget.Page -> pageBackGesture.update(
                        progress = event.progress,
                        fromLeftEdge = event.fromLeftEdge
                    )
                    GlobalBackTarget.Ignored, GlobalBackTarget.Undecided -> Unit
                }
            }
        },
        onCancel = {
            when (gestureSession.target) {
                GlobalBackTarget.PlayerSheet -> playerSheet.onBackCancel()
                GlobalBackTarget.Sidebar -> sidebar.onBackCancel()
                GlobalBackTarget.Page -> pageBackGesture.cancel()
                GlobalBackTarget.Ignored, GlobalBackTarget.Undecided -> Unit
            }
            gestureSession.target = GlobalBackTarget.Undecided
        },
        onBack = {
            val sessionTarget = gestureSession.target
            gestureSession.target = GlobalBackTarget.Undecided
            when (sessionTarget) {
                GlobalBackTarget.Page -> pageBackGesture.commit()
                GlobalBackTarget.Undecided -> {
                    // 极快轻扫时系统可能跳过 onBackProgressed 直接触发 onBackPressed，补走预见式退场以防回退到原动画
                    if (predictiveBackEnabled && !playerSheet.isOpen &&
                        (navigation.isNavigatingFromPlayer || (!sidebar.isOpen && navigation.canGoBackToHomeAll))
                    ) {
                        val target = navigation.peekBackTarget() as? BackTarget.Entry
                        if (target != null) {
                            pageBackGesture.begin(
                                origin = navigation.currentEntry,
                                target = target.entry,
                                fromLeftEdge = true,
                                progress = 0f
                            )
                            pageBackGesture.commit()
                        }
                    }
                }
                else -> Unit
            }
            when {
                playerSheet.isOpen -> {
                    navigation.resetPlayerNavigation()
                    playerSheet.animateTo(false, 0f)
                }
                navigation.isNavigatingFromPlayer -> handleBack()
                sidebar.isOpen -> sidebar.close()
                navigation.canGoBackToHomeAll -> handleBack()
            }
        }
    )

    val fullscreenBackSession = remember { object { var state = PanelBackSession.Undecided } }
    // 全屏态下返回键先收回侧栏；注册在上面的通用返回处理之后，优先级更高
    MelodiaBackHandler(
        enabled = isPanelFullscreen,
        onProgress = { event ->
            if (fullscreenBackSession.state == PanelBackSession.Undecided) {
                if (isPanelFullscreen && !isLyricsFullScreen) {
                    fullscreenBackSession.state = PanelBackSession.Active
                    fullscreenBackProgress = event.progress
                    fullscreenBackPhase = PanelBackPhase.Seeking
                } else {
                    fullscreenBackSession.state = PanelBackSession.Ignored
                }
            } else if (fullscreenBackSession.state == PanelBackSession.Active && isPanelFullscreen && !isLyricsFullScreen) {
                fullscreenBackProgress = event.progress
            }
        },
        onCancel = {
            val wasActive = fullscreenBackSession.state == PanelBackSession.Active
            fullscreenBackSession.state = PanelBackSession.Undecided
            if (wasActive && isPanelFullscreen && !isLyricsFullScreen && fullscreenBackPhase == PanelBackPhase.Seeking) {
                fullscreenBackPhase = PanelBackPhase.Canceling
            }
        },
        onBack = {
            fullscreenBackSession.state = PanelBackSession.Undecided
            fullscreenBackPhase = PanelBackPhase.Idle
            fullscreenBackProgress = 0f
            isPanelFullscreen = false
        }
    )

    val riseBackSession = remember { object { var state = PanelBackSession.Undecided } }
    // 侧栏未钉住时返回直接收起面板（含全屏态）；侧边栏等全局浮层先处理
    MelodiaBackHandler(
        enabled = isPanelVisible && !sidePlayerPinned && !sidebar.isOpen,
        onProgress = { event ->
            val canHandle = isPanelVisible && !sidePlayerPinned && !sidebar.isOpen
            if (riseBackSession.state == PanelBackSession.Undecided) {
                if (canHandle) {
                    riseBackSession.state = PanelBackSession.Active
                    riseBackProgress = event.progress
                    riseBackPhase = PanelBackPhase.Seeking
                } else {
                    riseBackSession.state = PanelBackSession.Ignored
                }
            } else if (riseBackSession.state == PanelBackSession.Active && canHandle) {
                riseBackProgress = event.progress
            }
        },
        onCancel = {
            val canHandle = isPanelVisible && !sidePlayerPinned && !sidebar.isOpen
            val wasActive = riseBackSession.state == PanelBackSession.Active
            riseBackSession.state = PanelBackSession.Undecided
            if (wasActive && canHandle && riseBackPhase == PanelBackPhase.Seeking) {
                riseBackPhase = PanelBackPhase.Canceling
            }
        },
        onBack = {
            riseBackSession.state = PanelBackSession.Undecided
            riseBackPhase = PanelBackPhase.Idle
            riseBackProgress = 0f
            isPanelExpanded = false
        }
    )

    // 面板停靠左侧时左边缘被面板占住，边缘拉出侧边栏会和面板内的拖动手势冲突
    val isEdgeSwipeBlocked = (usePanel && isPanelAtStart && isPanelShown) || coverPreviewState.current != null
    val isSidebarScrimVisible by remember(sidebar) { derivedStateOf { sidebar.progress > 0f } }
    // 主页任意位置右滑拉出侧栏；横向列表滚到最左后的继续右滑由 homeHandoffConnection 接管
    val isHomeSwipeEnabled = navigation.currentScreen == Screen.Home &&
        !playerSheet.isOpen && !showRecognition &&
        !isLoginScreenVisible && !showSidebarWebLogin && !(usePanel && isPanelShown) &&
        coverPreviewState.current == null
    SideEffect { sidebar.isHomeHandoffEnabled = isHomeSwipeEnabled }
    val isDrawerDraggable = sidebar.isOpen || isHomeSwipeEnabled ||
        (sidebar.isTouchStartingAtEdge && !isEdgeSwipeBlocked)

    CompositionLocalProvider(
        LocalMelodiaWindowSizeClass provides windowSizeClass,
        LocalMelodiaOrientationClass provides orientationClass,
        LocalMelodiaPlayerPanelAtStart provides isPanelAtStart,
        LocalCoverPreview provides coverPreviewState,
        LocalShowSongVipBadge provides showSongVipBadge
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { playerSheet.onScreenSizeChanged(it.height.toFloat()) }
            .pointerInput(sidebar.isOpen) {
                val edgeWidthPx = with(density) { 32.dp.toPx() }
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val down = event.changes.firstOrNull { it.changedToDown() }
                        if (down != null) {
                            sidebar.onPointerDown(down.position.x, edgeWidthPx)
                        } else {
                            event.changes.firstOrNull()?.let { sidebar.onRootPointerChange(it) }
                        }
                        if (event.changes.all { !it.pressed }) {
                            sidebar.onPointerUp()
                        }
                    }
                }
            }
            .nestedScroll(sidebar.homeHandoffConnection)
            .anchoredDraggable(
                state = sidebar.draggableState,
                orientation = Orientation.Horizontal,
                enabled = isDrawerDraggable
            )
            .skinBackdropRoot(MelodiaColors.Background)
    ) {
        DragBadgeOverlayHost(modifier = Modifier.fillMaxSize()) {
        // 1. 侧边栏层 (位于最底层或同步移动)
        Box(
            modifier = Modifier
                .width(SidebarWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = sidebar.offsetX - sidebar.widthPx
                    alpha = 0.5f + (0.5f * sidebar.progress)
                }
        ) {
            val isLocalMode = browsePlatform == com.lin0721.linmusic.core.source.MusicPlatform.LOCAL
            val kugouActive = isKugouEnabled && kugouAccount != null
            val isKugouBrowseMode = isKugouEnabled && browsePlatform == com.lin0721.linmusic.core.source.MusicPlatform.KUGOU
            ProfileSidebar(
                userProfile = userProfile,
                allAccounts = allAccounts,
                currentAccountId = currentAccountId,
                // 无活跃网易账号即可切回网易游客
                showGuestEntry = userProfile == null,
                showMessageSection = !isLocalMode && sidebarMessageEnabled && platformCapabilities.supportsPrivateMessage,
                showListenDataEntry = browsePlatform == com.lin0721.linmusic.core.source.MusicPlatform.NETEASE,
                canOpenRecentPlay = !isLocalMode && (userProfile != null || (isKugouBrowseMode && kugouActive)),
                canOpenCloud = !isLocalMode && (userProfile != null || kugouActive),
                isLocalMode = isLocalMode,
                onSelectLocal = accountSwitchController::requestLocal,
                privateUnreadCount = privateUnreadCount,
                conversationPreview = conversationPreview,
                onDismissUnread = { privateUnreadMonitor.markAllRead() },
                onDismissConversationUnread = conversationPreviewStore::markRead,
                onLogin = {
                    sidebarLoginAddAccount = false
                    showSidebarLoginSheet = true
                },
                onAddAccount = { showAddAccountPicker = true },
                onSelectAccount = accountSwitchController::requestAccount,
                onSelectGuest = accountSwitchController::requestGuest,
                onDismiss = { sidebar.close() },
                // 先收起侧栏再跳转，侧栏动画与页面切换动画叠加会明显掉帧
                onNavigateToProfile = { uid -> sidebar.closeThen { navigation.openProfile(uid) } },
                canOpenKugouProfile = kugouActive,
                onNavigateToKugouProfile = { sidebar.closeThen { navigation.openKugouProfile() } },
                onNavigateToRecentPlay = {
                    sidebar.closeThen { navigation.openRecentPlay() }
                },
                onNavigateToListenData = { sidebar.closeThen { navigation.openListenData() } },
                onNavigateToCloud = { sidebar.closeThen { navigation.openCloud() } },
                onNavigateToDownloads = { sidebar.closeThen { navigation.openDownloads() } },
                onNavigateToMessage = { sidebar.closeThen { navigation.openMessage() } },
                onOpenPrivateChat = { uid -> sidebar.closeThen { navigation.openPrivateChat(uid) } },
                onNavigateToSettings = { sidebar.closeThen { navigation.navigateTo(Screen.Settings) } }
            )
        }

        // 2. 主页面内容层
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { contentLayerWidth = with(density) { it.width.toDp() } }
                .graphicsLayer {
                    translationX = sidebar.offsetX
                    clip = true
                    shape = RoundedCornerShape((sidebar.progress * 32).dp)
                    shadowElevation = (sidebar.progress * 30f)
                }
                // 面板展开时画布压暗一档，靠缝隙处的明度差勾出两张卡片轮廓
                .background(if (isPanelDocked) MelodiaColors.CanvasFill else MelodiaColors.ShellFill)
        ) {
            // 双卡片模式下靠屏幕边一侧只留 sm，靠面板一侧让出面板宽度 + 两侧间距
            val edgeGap = if (isPanelDocked) MelodiaSpacing.sm else 0.dp
            val panelGap = if (isPanelDocked) panelWidth + MelodiaSpacing.sm * 2 else 0.dp
            Row(modifier = Modifier.fillMaxSize()) {
                Spacer(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(if (isPanelAtStart) panelGap else edgeGap)
                )
                val edgeToEdgeCards = isPanelDocked && tabletEdgeToEdgeCards
                CompositionLocalProvider(
                    LocalBottomOverlayInset provides bottomOverlayHeight,
                    LocalMiniPlayerSuppressor provides miniPlayerSuppressor,
                    LocalGlobalOverlayOpen provides (playerSheet.isOpen || sidebar.isOpen || coverPreviewState.current != null)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(
                                if (isPanelDocked) {
                                    val cardShape = if (edgeToEdgeCards) {
                                        RoundedCornerShape(topStart = InfoCardRadius, topEnd = InfoCardRadius)
                                    } else {
                                        RoundedCornerShape(InfoCardRadius)
                                    }
                                    val consumedInsets = if (edgeToEdgeCards) {
                                        WindowInsets.statusBars
                                    } else {
                                        WindowInsets.statusBars.union(WindowInsets.navigationBars)
                                    }
                                    // 卡片避开已让出的系统栏，内部修饰符式的系统栏留白随之归零
                                    Modifier
                                        .padding(
                                            top = statusBarTop,
                                            bottom = if (edgeToEdgeCards) 0.dp else navigationBarBottom
                                        )
                                        .consumeWindowInsets(consumedInsets)
                                        .clip(cardShape)
                                        .background(MelodiaColors.ShellFill)
                                } else {
                                    Modifier
                                }
                            )
                            .then(if (playerSheet.isOpen) Modifier.haze(hazeState) else Modifier)
                    ) {
                        // 页面密度按内容区宽度判定；底栏与面板属于外壳，仍按整屏宽度，不在此覆盖范围内
                        ProvideMelodiaContentSizeClass(
                            reservedWidth = if (isPanelDocked) panelWidth + MelodiaSpacing.sm * 3 else 0.dp
                        ) {
                            CompositionLocalProvider(
                                LocalMelodiaStatusBarConsumed provides isPanelDocked,
                                LocalMelodiaNavigationBarConsumed provides (isPanelDocked && !edgeToEdgeCards)
                            ) {
                                MelodiaNavHost(
                                    currentEntry = navigation.currentEntry,
                                    liveEntryIds = navigation.liveEntryIds,
                                    backGestureState = pageBackGesture,
                                    homeViewModel = viewModel,
                                    homeTab = navigation.homeTab,
                                    showMusicNewWorks = navigation.showMusicNewWorks,
                                    searchAutoFocus = navigation.searchAutoFocus,
                                    onOpenSidebar = { sidebar.open() },
                                    onLoginScreenVisibilityChanged = { isLoginScreenVisible = it },
                                    onNavigateToPlaylist = { id, isAlbum -> navigation.openPlaylist(id, isAlbum) },
                                    onNavigateToArtist = { id -> navigation.openArtist(id) },
                                    onNavigateToPlaylistEntity = { entityId, isAlbum -> navigation.openPlaylistEntity(entityId, isAlbum) },
                                    onNavigateToArtistEntity = { entityId -> navigation.openArtistEntity(entityId) },
                                    onNavigateToRadio = { id -> navigation.openRadio(id) },
                                    onNavigateToPlaylistCategory = { category -> navigation.openPlaylistCategory(category) },
                                    onNavigateToKugouCategory = { id, name, parentId, parentName, colorIndex ->
                                        navigation.openKugouCategory(id, name, parentId, parentName, colorIndex)
                                    },
                                    onNavigateToProfile = { uid -> navigation.openProfile(uid) },
                                    onNavigateToFollowList = { uid, mode -> navigation.openFollowList(uid, mode) },
                                    onNavigateToPrivateChat = { uid -> navigation.openPrivateChat(uid) },
                                    onHomeTabSelected = { navigation.selectHomeTab(it) },
                                    onShowMusicNewWorksChanged = { navigation.updateShowMusicNewWorks(it) },
                                    onNavigateToSearch = { navigation.openSearch(autoFocus = true) },
                                    onNavigateToLocalMusic = { navigation.openLocalMusic() },
                                    onNavigateToScreen = { navigation.navigateTo(it) },
                                    onOpenRecognition = { showRecognition = true },
                                    onOpenPlayer = {
                                        if (usePanel) {
                                            openPanel()
                                        } else {
                                            playerSheet.animateTo(true, 0f)
                                        }
                                    },
                                    onBack = { handleBack() },
                                    isLocalPlaylistsRootTab = navigation.activeTab == Screen.LocalPlaylists
                                )
                            }
                        }

                        // 放置在应用了平移 graphicsLayer 的主 Box 内部的底部
                        MelodiaBottomOverlay(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            currentScreen = navigation.currentScreen,
                            isLoginScreenVisible = isLoginScreenVisible || showSidebarWebLogin,
                            isMiniPlayerHidden = miniPlayerSuppressor.requestCount > 0,
                            isPanelDocked = isPanelDocked,
                            currentTrack = currentTrack,
                            isPlaying = miniPlayerShowPause,
                            currentPositionProvider = currentPositionProvider,
                            duration = duration,
                            hazeState = hazeState,
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onNext = { viewModel.playerManager.playNext() },
                            onMiniPlayerClick = {
                                if (usePanel) {
                                    openPanel()
                                } else {
                                    playerSheet.animateTo(true, 0f)
                                }
                            },
                            onMiniPlayerDrag = { delta ->
                                if (!usePanel) playerSheet.onDrag(delta)
                            },
                            onMiniPlayerDragEnd = { velocity ->
                                if (!usePanel) playerSheet.onDragEnd(velocity)
                            },
                            previousQueueItem = previousQueueItem,
                            nextQueueItem = nextQueueItem,
                            queueTarget = swipeQueueTarget,
                            onMiniPlayerPrevious = { viewModel.playerManager.skipToPrevious() },
                            onCancelPendingSkip = { viewModel.playerManager.cancelPendingSkip() },
                            isMiniPlayerLiked = isMiniPlayerLiked,
                            onMiniPlayerLikeClick = onMiniPlayerLikeClick,
                            miniPlayerLikeMode = miniPlayerLikeMode,
                            remoteDeviceName = remoteDeviceName,
                            onDeviceClick = onMiniDeviceClick,
                            onNavigate = { screen ->
                                navigation.openTab(screen)
                                if (screen == Screen.Library) {
                                    libraryViewModel.loadLibraryData()
                                }
                            },
                            bottomBarLayout = bottomBarLayout,
                            bottomBarIconOnly = bottomBarIconOnly,
                            bottomBarGradient = bottomBarGradient,
                            isLocalMode = browsePlatform == MusicPlatform.LOCAL,
                            onOpenSidebar = { sidebar.open() },
                            activeTab = navigation.activeTab,
                            onOverlayHeightChanged = { bottomOverlayHeight = it }
                        )

                        // 侧边栏打开时的遮罩与点击收起事件；进度只在绘制阶段读取，动画期间不触发重组
                        if (isSidebarScrimVisible) {
                            val scrimColor = MelodiaColors.Scrim
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawBehind { drawRect(scrimColor.copy(alpha = 0.4f * sidebar.progress)) }
                                    .pressable(
                                        style = MelodiaPress.None,
                                        enabled = sidebar.isOpen,
                                        onClick = { sidebar.close() }
                                    )
                            )
                        }
                    }
                }

                Spacer(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(if (isPanelAtStart) edgeGap else panelGap)
                )
            }

            // 平板常驻播放面板：浮在内容区之上的卡片，避开状态栏，靠屏幕边一侧与迷你条同样留 sm 边距。
            // 卡片底边在未延伸至手势条时与迷你条底边只差 sm，延伸时容器贴底而迷你条仍让出手势条；
            // 内容按卡片全高布局，只动画裁剪区域，避免 FullPlayerScreen 逐帧重排。
            // 全屏时朝内容区一侧推到距对侧屏幕边 sm 处，宽度只在布局阶段读进度
            if ((isPanelShown || hasPanelBeenShown) && usePanel) {
                val panelEdgePadding = if (isLyricsFullScreen) 0.dp else MelodiaSpacing.sm
                val panelRadius = InfoCardRadius
                val panelEdgeToEdge = tabletEdgeToEdgeCards
                Box(
                    modifier = Modifier
                        .align(if (isPanelAtStart) Alignment.TopStart else Alignment.TopEnd)
                        // 首次展开后保留组合，收起时不测量也不摆放（不绘制、不接收触摸），再次展开无需重建整个播放器
                        .then(if (isPanelShown) Modifier else Modifier.layout { _, _ -> layout(0, 0) {} })
                        .padding(
                            start = if (isPanelAtStart) panelEdgePadding else 0.dp,
                            top = if (isLyricsFullScreen) 0.dp else statusBarTop,
                            end = if (isPanelAtStart) 0.dp else panelEdgePadding,
                            bottom = if (isLyricsFullScreen || panelEdgeToEdge) 0.dp else navigationBarBottom
                        )
                        .layout { measurable, constraints ->
                            val sidebarWidthPx = panelWidth.roundToPx()
                            val fullscreenWidthPx = if (isLyricsFullScreen) {
                                constraints.maxWidth
                            } else {
                                constraints.maxWidth - MelodiaSpacing.sm.roundToPx()
                            }
                            val progress = if (isLyricsFullScreen) 1f else panelFullscreen.value.coerceIn(0f, 1f)
                            val width = (sidebarWidthPx + (fullscreenWidthPx - sidebarWidthPx) * progress)
                                .roundToInt()
                                .coerceAtLeast(sidebarWidthPx)
                            val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                            layout(width, constraints.maxHeight) { placeable.place(0, 0) }
                        }
                        .fillMaxHeight()
                        .graphicsLayer {
                            if (isLyricsFullScreen) {
                                clip = false
                                alpha = 1f
                            } else {
                                val progress = panelRise.value.coerceIn(0f, 1f)
                                val miniBottomInset = if (panelEdgeToEdge) navigationBarBottom.toPx() else 0f
                                val miniBottom = size.height - miniBottomInset - MelodiaSpacing.sm.toPx()
                                val miniTop = miniBottom - ExpandedBottomBarHeight.toPx()
                                val topRadius = PanelRiseStartRadius.toPx() +
                                    (panelRadius.toPx() - PanelRiseStartRadius.toPx()) * progress
                                val bottomRadius = if (panelEdgeToEdge) {
                                    PanelRiseStartRadius.toPx() * (1f - progress)
                                } else {
                                    topRadius
                                }
                                clip = true
                                shape = PanelRevealShape(
                                    top = miniTop * (1f - progress),
                                    bottom = miniBottom + (size.height - miniBottom) * progress,
                                    topRadius = topRadius,
                                    bottomRadius = bottomRadius
                                )
                                alpha = (progress / PanelRiseFadeFraction).coerceAtMost(1f)
                            }
                        }
                        // 空白处没有子节点接管触摸，注册空手势拦住，防止穿透到下层内容页
                        .pointerInput(Unit) {
                            awaitEachGesture { awaitFirstDown(requireUnconsumed = false) }
                        }
                ) {
                    PlayerDockPanel(
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        currentPositionProvider = currentPositionProvider,
                        duration = duration,
                        onTogglePlay = { viewModel.togglePlayPause() },
                        onSeek = { viewModel.playerManager.seekTo(it) },
                        onClose = { isPanelExpanded = false },
                        onDragClose = { _, _ -> isPanelExpanded = false },
                        // 跳转的页面在内容区打开，全屏态下先收回侧栏让它可见
                        onArtistClick = { artistId ->
                            isPanelFullscreen = false
                            navigation.openArtist(artistId)
                        },
                        onAlbumClick = { albumId ->
                            isPanelFullscreen = false
                            navigation.openPlaylist(albumId, isAlbum = true)
                        },
                        onKugouArtistClick = { entityId ->
                            isPanelFullscreen = false
                            navigation.openArtistEntity(entityId)
                        },
                        onKugouAlbumClick = { entityId ->
                            isPanelFullscreen = false
                            navigation.openPlaylistEntity(entityId, isAlbum = true)
                        },
                        onPlaylistClick = { playlistId ->
                            isPanelFullscreen = false
                            navigation.openPlaylist(playlistId, isAlbum = false)
                        },
                        onPlaylistEntityClick = { entityId, isAlbum ->
                            isPanelFullscreen = false
                            navigation.openPlaylistEntity(entityId, isAlbum = isAlbum)
                        },
                        onRadioClick = { radioId ->
                            isPanelFullscreen = false
                            navigation.openRadio(radioId)
                        },
                        onNavigateToProfile = { uid ->
                            isPanelFullscreen = false
                            navigation.openProfile(uid)
                        },
                        onNavigateToPrivateChat = { uid ->
                            isPanelFullscreen = false
                            navigation.openPrivateChat(uid)
                        },
                        isFullscreen = isPanelFullscreen,
                        onToggleFullscreen = { isPanelFullscreen = !isPanelFullscreen },
                        fullscreenProgress = { panelFullscreen.value },
                        // 与上面铺开宽度的计算一致：左右各留 sm
                        fullscreenWidth = contentLayerWidth - MelodiaSpacing.sm * 2,
                        isPlayerVisible = isPanelVisible && !showRecognition && !showSidebarWebLogin,
                        edgeToEdgeCards = panelEdgeToEdge,
                        onLyricsFullScreenChange = { isLyricsFullScreen = it }
                    )
                }
            }
        }

        MelodiaFullPlayerOverlay(
            currentTrack = currentTrack,
            screenHeightPx = playerSheet.screenHeightPx,
            isPlayerOpen = playerSheet.isOpen,
            playerOffsetY = { playerSheet.offsetY },
            backShrinkFraction = { playerSheet.backShrinkFraction },
            isPlaying = isPlaying,
            currentPositionProvider = currentPositionProvider,
            duration = duration,
            onTogglePlay = { viewModel.togglePlayPause() },
            onSeek = { viewModel.playerManager.seekTo(it) },
            onClose = {
                navigation.resetPlayerNavigation()
                playerSheet.animateTo(false, 0f)
            },
            onDragClose = { offset, velocity ->
                navigation.resetPlayerNavigation()
                playerSheet.animateTo(false, velocity, offset)
            },
            onArtistClick = { artistId ->
                navigation.navigateFromPlayer(currentTrack?.mediaId) {
                    navigation.openArtist(artistId)
                }
                playerSheet.animateTo(false, 0f)
            },
            onAlbumClick = { albumId ->
                navigation.navigateFromPlayer(currentTrack?.mediaId) {
                    navigation.openPlaylist(albumId, isAlbum = true)
                }
                playerSheet.animateTo(false, 0f)
            },
            onKugouArtistClick = { entityId ->
                navigation.navigateFromPlayer(currentTrack?.mediaId) {
                    navigation.openArtistEntity(entityId)
                }
                playerSheet.animateTo(false, 0f)
            },
            onKugouAlbumClick = { entityId ->
                navigation.navigateFromPlayer(currentTrack?.mediaId) {
                    navigation.openPlaylistEntity(entityId, isAlbum = true)
                }
                playerSheet.animateTo(false, 0f)
            },
            onPlaylistClick = { playlistId ->
                navigation.navigateFromPlayer(currentTrack?.mediaId) {
                    navigation.openPlaylist(playlistId, isAlbum = false)
                }
                playerSheet.animateTo(false, 0f)
            },
            onPlaylistEntityClick = { entityId, isAlbum ->
                navigation.navigateFromPlayer(currentTrack?.mediaId) {
                    navigation.openPlaylistEntity(entityId, isAlbum = isAlbum)
                }
                playerSheet.animateTo(false, 0f)
            },
            onRadioClick = { radioId ->
                navigation.navigateFromPlayer(currentTrack?.mediaId) {
                    navigation.openRadio(radioId)
                }
                playerSheet.animateTo(false, 0f)
            },
            onNavigateToProfile = { uid ->
                navigation.navigateFromPlayer(currentTrack?.mediaId) {
                    navigation.openProfile(uid)
                }
                playerSheet.animateTo(false, 0f)
            },
            onNavigateToPrivateChat = { uid ->
                navigation.navigateFromPlayer(currentTrack?.mediaId) {
                    navigation.openPrivateChat(uid)
                }
                playerSheet.animateTo(false, 0f)
            },
            onLyricsFullScreenChange = {
                isLyricsFullScreen = it
                if (!it) isLyricsControlsVisible = true
            },
            onLyricsControlsVisibilityChange = { isLyricsControlsVisible = it },
            modifier = Modifier.zIndex(1f)
        )

        // 放在 Toast 之前，识别页上仍能看到提示
        AnimatedVisibility(
            visible = showRecognition,
            enter = slideInVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeIn(uiTween(ScreenSlideDurationMs)),
            exit = slideOutVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeOut(uiTween(ScreenSlideDurationMs))
        ) {
            RecognitionScreen(
                onClose = { showRecognition = false },
                backHandlerEnabled = !playerSheet.isOpen,
                miniPlayer = { modifier ->
                    MiniPlayerCard(
                        currentTrack = currentTrack,
                        isPlaying = miniPlayerShowPause,
                        currentPositionProvider = currentPositionProvider,
                        duration = duration,
                        onTogglePlay = { viewModel.togglePlayPause() },
                        onNext = { viewModel.playerManager.playNext() },
                        onClick = {
                            if (usePanel) {
                                // 平板播放面板位于内容层，会被识别页挡住，只能先收起识别页
                                showRecognition = false
                                openPanel()
                            } else {
                                // 全屏播放页层级高于识别页，收起后回到识别页
                                playerSheet.animateTo(true, 0f)
                            }
                        },
                        onDrag = { delta ->
                            if (!usePanel) playerSheet.onDrag(delta)
                        },
                        onDragEnd = { velocity ->
                            if (!usePanel) playerSheet.onDragEnd(velocity)
                        },
                        previousQueueItem = previousQueueItem,
                        nextQueueItem = nextQueueItem,
                        queueTarget = swipeQueueTarget,
                        onPrevious = { viewModel.playerManager.skipToPrevious() },
                        onCancelPendingSkip = { viewModel.playerManager.cancelPendingSkip() },
                        isLiked = isMiniPlayerLiked,
                        onLikeClick = onMiniPlayerLikeClick,
                        likeMode = miniPlayerLikeMode,
                        remoteDeviceName = remoteDeviceName,
                        onDeviceClick = onMiniDeviceClick,
                        modifier = modifier
                    )
                }
            )
        }

        if (showSidebarLoginSheet) {
            LoginBottomSheet(
                onDismiss = { showSidebarLoginSheet = false },
                onWebLogin = {
                    showSidebarLoginSheet = false
                    showSidebarWebLogin = true
                },
                onLoginSuccess = { cookies ->
                    showSidebarLoginSheet = false
                    viewModel.handleLoginSuccess(cookies)
                },
                addAccount = sidebarLoginAddAccount
            )
        }

        AccountSwitchConfirmDialog(accountSwitchController)

        if (showAddAccountPicker) {
            AddAccountPlatformSheet(
                showKugou = isKugouEnabled,
                onDismiss = { showAddAccountPicker = false },
                onPick = { platform ->
                    showAddAccountPicker = false
                    if (platform == MusicPlatform.KUGOU) {
                        kugouLoginAddAccount = allAccounts.any { it.platform == MusicPlatform.KUGOU }
                        showKugouLoginSheet = true
                    } else {
                        sidebarLoginAddAccount = allAccounts.any { it.platform == MusicPlatform.NETEASE }
                        showSidebarLoginSheet = true
                    }
                }
            )
        }

        if (showKugouLoginSheet) {
            KugouLoginBottomSheet(
                addAccount = kugouLoginAddAccount,
                onDismiss = {
                    showKugouLoginSheet = false
                    kugouLoginAddAccount = false
                },
                onLoginSuccess = { account ->
                    showKugouLoginSheet = false
                    kugouLoginAddAccount = false
                    ToastManager.showToast(
                        AppI18n.current.common.kugouLoggedInToast(
                            account.nickname.ifBlank { account.effectivePlatformUid }
                        )
                    )
                }
            )
        }

        AnimatedVisibility(
            visible = showSidebarWebLogin,
            enter = slideInVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeIn(uiTween(ScreenSlideDurationMs)),
            exit = slideOutVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeOut(uiTween(ScreenSlideDurationMs))
        ) {
            WebViewLoginScreen(
                onClose = { showSidebarWebLogin = false },
                onLoginSuccess = { cookies ->
                    showSidebarWebLogin = false
                    viewModel.handleLoginSuccess(cookies)
                },
                addAccount = sidebarLoginAddAccount
            )
        }

        }

        // 4.5 剪贴板识别到的多平台歌曲与网易云链接轻量浮动条
        ClipboardLinkFloatingCard(
            link = clipboardLink,
            previewState = clipboardPreviewState,
            onPrimaryAction = {
                val current = songLinkRequests.takeClipboard() ?: return@ClipboardLinkFloatingCard
                val readyPreview = (clipboardPreviewState as? LinkPreviewState.Ready)?.preview
                when (val target = current.target) {
                    is SongLinkTarget.Song -> {
                        val readyTrack = readyPreview?.track
                        if (readyTrack != null) {
                            viewModel.playerManager.playLinkTrack(readyTrack, AppI18n.current.common.linkSourceLabel)
                            if (currentUsePanel) openPanel() else playerSheet.animateTo(true, 0f)
                        } else {
                            songLinkRequests.request(target)
                        }
                    }
                    is SongLinkTarget.ExternalSong -> {
                        val item = readyPreview?.queueItem
                            ?: if (clipboardPreviewState is LinkPreviewState.Loading) null else target.toFallbackQueueItem()
                        if (item != null) {
                            viewModel.playerManager.playLinkQueueItem(item, AppI18n.current.common.linkSourceLabel)
                            if (currentUsePanel) openPanel() else playerSheet.animateTo(true, 0f)
                        } else {
                            songLinkRequests.request(target)
                        }
                    }
                    else -> songLinkRequests.request(target)
                }
            },
            onEnqueueNext = {
                val current = songLinkRequests.takeClipboard() ?: return@ClipboardLinkFloatingCard
                val readyPreview = (clipboardPreviewState as? LinkPreviewState.Ready)?.preview
                when (val target = current.target) {
                    is SongLinkTarget.Song -> {
                        val readyTrack = readyPreview?.track
                        if (readyTrack != null) {
                            viewModel.playerManager.enqueueLinkTrackNext(readyTrack)
                            ToastManager.showToast(AppI18n.current.playlist.toastAddedToPlayNext)
                        } else {
                            scope.launch {
                                val track = playbackRepository.getSongDetail(target.id).first().getOrNull()
                                if (track != null) {
                                    viewModel.playerManager.enqueueLinkTrackNext(track)
                                    ToastManager.showToast(AppI18n.current.playlist.toastAddedToPlayNext)
                                } else {
                                    ToastManager.showToast(AppI18n.current.common.songUnavailable)
                                }
                            }
                        }
                    }
                    is SongLinkTarget.ExternalSong -> {
                        val readyItem = readyPreview?.queueItem
                        if (readyItem != null) {
                            viewModel.playerManager.enqueueLinkQueueItemNext(readyItem)
                            ToastManager.showToast(AppI18n.current.playlist.toastAddedToPlayNext)
                        } else {
                            scope.launch {
                                val item = linkPreviewResolver.resolve(target)?.queueItem ?: target.toFallbackQueueItem()
                                if (item != null) {
                                    viewModel.playerManager.enqueueLinkQueueItemNext(item)
                                    ToastManager.showToast(AppI18n.current.playlist.toastAddedToPlayNext)
                                } else {
                                    ToastManager.showToast(AppI18n.current.common.songUnavailable)
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            },
            onDismiss = { songLinkRequests.dismissClipboard() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(2f)
                .padding(
                    bottom = if (playerSheet.isOpen) {
                        navigationBarBottom + 16.dp
                    } else {
                        (if (bottomOverlayHeight > 0.dp) bottomOverlayHeight else navigationBarBottom) + 8.dp
                    }
                )
        )

        // 全屏封面灯箱预览，位于播放浮层之上、Toast 之下
        CoverPreviewOverlay(
            state = coverPreviewState,
            modifier = Modifier.zIndex(5f)
        )

        // 5. 全局自定义 Toast 提示
        MelodiaToastHost(toastMessage = toastMessage, modifier = Modifier.zIndex(10f))

        // 6. 全局更新弹窗，由更新横幅或设置页手动检查打开
        val updateChecker: UpdateChecker = koinInject()
        val availableUpdate by updateChecker.availableUpdate.collectAsStateWithLifecycle()
        val isUpdateDialogVisible by updateChecker.isDialogVisible.collectAsStateWithLifecycle()
        val shownUpdate = availableUpdate
        if (isUpdateDialogVisible && shownUpdate != null) {
            UpdateDialog(
                info = shownUpdate,
                onDismiss = { updateChecker.dismiss() },
                onHide = { updateChecker.hideDialog() },
                onIgnore = { updateChecker.ignoreCurrentVersion() }
            )
        }

        // 7. mini 栏爱心按钮触发的"收藏到歌单"弹层，跟全屏播放页共用同一个组件
        miniCollectSongId?.let { songId ->
            PlaylistCollectSheet(
                songId = songId,
                collectState = collectState,
                onDismiss = { miniCollectSongId = null },
                onSaveCollection = { id, items -> viewModel.savePlaylistCollection(id, items, silent = true) },
                onSaveNewCollection = { name, id -> viewModel.createPlaylistAndAddSong(name, id) }
            )
        }

        // 8. 一起听房间全局弹窗，聊天页与播放页共用
        ListenTogetherRoomHost()

        // 迷你播放条设备按钮打开的输出与联动设备弹窗
        if (showMiniDeviceSheet) {
            OutputDeviceSheet(
                onDeviceSelected = { playerManager.setPreferredAudioDevice(it) },
                onDismiss = { showMiniDeviceSheet = false }
            )
        }

        // 9. 系统不支持音频格式时弹窗引导下载 ffmpeg 解码组件
        val ffmpegPrompt by playerManager.ffmpegInstallPrompt.collectAsStateWithLifecycle()
        val ffmpegState by ffmpegComponentManager.state.collectAsStateWithLifecycle()
        val ffmpegCatalogInfo by ffmpegComponentManager.catalogInfo.collectAsStateWithLifecycle()
        var ffmpegDownloadJob by remember { mutableStateOf<Job?>(null) }
        ffmpegPrompt?.let { prompt ->
            FfmpegInstallPromptDialog(
                prompt = prompt,
                componentState = ffmpegState,
                catalogInfo = ffmpegCatalogInfo,
                onDownloadOrRetry = {
                    if (ffmpegState !is FfmpegComponentState.Downloading) {
                        ffmpegDownloadJob = scope.launch {
                            try {
                                if (ffmpegComponentManager.installOrUpdate()) {
                                    playerManager.replayAfterFfmpegInstall()
                                }
                            } finally {
                                ffmpegDownloadJob = null
                            }
                        }
                    }
                },
                onCancel = {
                    ffmpegDownloadJob?.cancel()
                    ffmpegDownloadJob = null
                    playerManager.dismissFfmpegInstallPromptAndSkip()
                }
            )
        }
    }
    }
}

@Composable
private fun FfmpegInstallPromptDialog(
    prompt: FfmpegInstallPrompt,
    componentState: FfmpegComponentState,
    catalogInfo: FfmpegCatalogInfo,
    onDownloadOrRetry: () -> Unit,
    onCancel: () -> Unit
) {
    val common = S.common
    val isDownloading = componentState is FfmpegComponentState.Downloading
    val sizeText = catalogInfo.remoteSizeBytes?.let(::formatComponentSize)

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onCancel() },
        title = {
            Text(
                text = common.ffmpegDialogTitle,
                color = MelodiaColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = common.ffmpegDialogMessage(prompt.codecLabel, sizeText),
                    color = MelodiaColors.TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                when (componentState) {
                    is FfmpegComponentState.Downloading -> {
                        val progress = componentState.progress
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = common.ffmpegDownloadingProgress(
                                    (progress * 100).toInt(),
                                    formatComponentSize(componentState.downloadedBytes),
                                    formatComponentSize(componentState.totalBytes)
                                ),
                                color = MelodiaColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = common.ffmpegConnecting,
                                color = MelodiaColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    is FfmpegComponentState.Failed -> {
                        Text(
                            text = componentState.reason,
                            color = MelodiaColors.Error,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                    else -> Unit
                }
            }
        },
        confirmButton = {
            MelodiaTextButton(
                enabled = !isDownloading,
                onClick = onDownloadOrRetry
            ) {
                val actionText = when (componentState) {
                    is FfmpegComponentState.Downloading -> common.downloading
                    is FfmpegComponentState.Failed -> common.retry
                    else -> common.download
                }
                Text(
                    text = actionText,
                    color = if (isDownloading) MelodiaColors.TextTertiary else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            MelodiaTextButton(onClick = onCancel) {
                Text(common.cancel, color = MaterialTheme.colorScheme.onSurface)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium
    )
}

// 订阅全局 Toast 事件，展示 2 秒后自动清空
@Composable
internal fun rememberGlobalToastMessage(): String? {
    var message by remember { mutableStateOf<String?>(null) }
    var trigger by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        ToastManager.toastFlow.collect { msg ->
            message = msg
            trigger++
        }
    }

    LaunchedEffect(trigger) {
        if (message != null) {
            kotlinx.coroutines.delay(2000)
            message = null
        }
    }

    return message
}
