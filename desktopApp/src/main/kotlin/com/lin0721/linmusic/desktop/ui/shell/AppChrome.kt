package com.lin0721.linmusic.desktop.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowState
import com.lin0721.linmusic.core.auth.UserProfile
import com.lin0721.linmusic.core.dlna.DlnaCastManager
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.platform.PlatformCapabilities
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.desktop.data.LibraryShortcut
import com.lin0721.linmusic.desktop.data.TitleBarButton
import com.lin0721.linmusic.desktop.player.AudioOutputControl
import com.lin0721.linmusic.desktop.ui.cloud.uploadBatchMessage
import com.lin0721.linmusic.desktop.ui.library.activeLibraryShortcuts
import com.lin0721.linmusic.desktop.ui.library.performLibraryShortcutClick
import com.lin0721.linmusic.desktop.ui.library.shortcutTooltip
import com.lin0721.linmusic.desktop.ui.navigation.DesktopRoute
import com.lin0721.linmusic.desktop.ui.nowplaying.DockOverlay
import com.lin0721.linmusic.core.lanlink.PlaybackTarget
import com.lin0721.linmusic.desktop.ui.player.PlayerBar
import com.lin0721.linmusic.desktop.ui.player.collectSelectedAudioDevice
import com.lin0721.linmusic.desktop.ui.search.SearchDropdownState
import com.lin0721.linmusic.feature.search.ui.DiscoveryUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

// 标题栏接线：导航、搜索、自定义按钮入口与窗口按钮
@Composable
internal fun WindowScope.AppTitleBar(
    state: DesktopAppState,
    deps: DesktopAppDependencies,
    windowState: WindowState,
    userProfile: UserProfile?,
    searchFocusRequests: Flow<Unit>,
    dropdown: SearchDropdownState,
    onTitleBarBoundsChange: (Rect) -> Unit,
    onClose: () -> Unit
) {
    val searchViewModel = deps.searchViewModel
    val searchInput by searchViewModel.inputState.collectAsState()
    val discovery by searchViewModel.discoveryState.collectAsState()
    val kugouDiscovery by searchViewModel.kugouDiscoveryState.collectAsState()
    val selectedSearchPlatform by searchViewModel.selectedPlatform.collectAsState()
    val downloadTasks by deps.downloader.tasks.collectAsState()
    val availableUpdate by deps.updateChecker.availableUpdate.collectAsState()
    val privateUnreadCount by deps.privateUnreadMonitor.unreadCount.collectAsState()
    val allAccounts by deps.userPreferences.allAccounts.collectAsState(initial = emptyList())
    val currentAccountId by deps.userPreferences.currentAccountId.collectAsState(initial = null)
    val currentPlatform by deps.userPreferences.currentPlatform.collectAsState(initial = MusicPlatform.NETEASE)
    val activeNeteaseAccount by deps.userPreferences.activeAccountOf(MusicPlatform.NETEASE).collectAsState(initial = null)
    val activeKugouAccount by deps.userPreferences.activeAccountOf(MusicPlatform.KUGOU).collectAsState(initial = null)
    val kugouPlatformEnabled by deps.settingsPreferences.kugouPlatformEnabled.collectAsState(initial = true)
    val browsePlatform by deps.homeViewModel.browsePlatform.collectAsState()
    val capabilities = PlatformCapabilities.of(browsePlatform)
    val titleBarLayout by deps.desktopSettingsViewModel.titleBarLayout.collectAsState()
    val playContext by deps.playbackController.playContext.collectAsState()
    val currentRoute = state.backStack.current
    val activeShortcuts = remember(playContext, currentRoute) {
        activeLibraryShortcuts(playContext, currentRoute)
    }
    val strings = S
    val common = strings.common
    val desktop = strings.desktop
    val accountScope = rememberCoroutineScope()
    val accountEntries = remember(allAccounts, currentAccountId, activeNeteaseAccount, kugouPlatformEnabled, currentPlatform, common) {
        buildAccountMenuEntries(
            allAccounts,
            currentAccountId,
            activeNeteaseAccount != null,
            kugouPlatformEnabled,
            isLocalMode = currentPlatform == MusicPlatform.LOCAL,
            common = common
        )
    }
    val addablePlatforms = remember(allAccounts, kugouPlatformEnabled) {
        addableAccountPlatforms(allAccounts, kugouPlatformEnabled)
    }
    var pendingSwitch by remember { mutableStateOf<AccountMenuEntry?>(null) }
    var pendingEnterLocal by remember { mutableStateOf(false) }
    val performSwitch: (AccountMenuEntry) -> Unit = { entry ->
        accountScope.launch {
            val c = AppI18n.current.common
            val accountId = entry.accountId
            if (accountId == null) {
                if (deps.accountSwitcher.browseAsGuest()) state.showMessage(c.switchedToNeteaseGuest)
            } else if (deps.accountSwitcher.switchToAccount(accountId)) {
                state.showMessage(c.switchedToAccount(entry.displayName))
            }
        }
    }
    LaunchedEffect(Unit) { searchViewModel.songHitsEnabled = true }
    LaunchedEffect(Unit) {
        deps.cloudMusic.uploadRunner.batchFinished.collect { state.showMessage(uploadBatchMessage(it.succeeded, it.failed)) }
    }
    val activeDiscovery = if (selectedSearchPlatform == MusicPlatform.KUGOU && kugouPlatformEnabled) {
        kugouDiscovery
    } else {
        discovery
    }
    val defaultKeyword = (activeDiscovery as? DiscoveryUiState.Success)?.defaultKeyword.orEmpty()
        .ifBlank { (discovery as? DiscoveryUiState.Success)?.defaultKeyword.orEmpty() }
    val isMaximized = windowState.placement == WindowPlacement.Maximized
    val openSearch = { state.navigate(DesktopRoute.Search) }

    val isHomeAll = state.isHomeAll
    val recognitionOpen = state.showRecognition
    val messagesOpen = currentRoute is DesktopRoute.Messages
    val downloadsOpen = state.isOverlayOpen(DockOverlay.Downloads)
    val isPersonalFmActive = LibraryShortcut.PERSONAL_FM in activeShortcuts
    val isDailyRecommendActive = LibraryShortcut.DAILY_RECOMMEND in activeShortcuts
    val settingsOpen = currentRoute == DesktopRoute.Settings
    val isLocalMusicActive = LibraryShortcut.LOCAL_MUSIC in activeShortcuts
    val recentPlayOpen = currentRoute == DesktopRoute.RecentPlay

    val activeTitleBarButtons = remember(
        isHomeAll, recognitionOpen, messagesOpen, downloadsOpen,
        isPersonalFmActive, isDailyRecommendActive, settingsOpen, isLocalMusicActive, recentPlayOpen
    ) {
        buildSet {
            if (isHomeAll) add(TitleBarButton.HOME)
            if (recognitionOpen) add(TitleBarButton.RECOGNITION)
            if (messagesOpen) add(TitleBarButton.MESSAGES)
            if (downloadsOpen) add(TitleBarButton.DOWNLOADS)
            if (isPersonalFmActive) add(TitleBarButton.PERSONAL_FM)
            if (isDailyRecommendActive) add(TitleBarButton.DAILY_RECOMMEND)
            if (settingsOpen) add(TitleBarButton.SETTINGS)
            if (isLocalMusicActive) add(TitleBarButton.LOCAL_MUSIC)
            if (recentPlayOpen) add(TitleBarButton.RECENT_PLAY)
        }
    }
    val titleBarTooltips = remember(isPersonalFmActive, isDailyRecommendActive, isLocalMusicActive, desktop) {
        mapOf(
            TitleBarButton.PERSONAL_FM to shortcutTooltip(LibraryShortcut.PERSONAL_FM, isPersonalFmActive, desktop),
            TitleBarButton.DAILY_RECOMMEND to shortcutTooltip(LibraryShortcut.DAILY_RECOMMEND, isDailyRecommendActive, desktop),
            TitleBarButton.LOCAL_MUSIC to shortcutTooltip(LibraryShortcut.LOCAL_MUSIC, isLocalMusicActive, desktop)
        )
    }

    TitleBar(
        canGoBack = state.canGoBack,
        canGoForward = state.canGoForward,
        onBack = state::navigateBack,
        onForward = state::navigateForward,
        titleBarLayout = titleBarLayout,
        onTitleBarLayoutChange = deps.desktopSettingsViewModel::updateTitleBarLayout,
        onToggleTitleBarButton = deps.desktopSettingsViewModel::toggleTitleBarButton,
        editMode = state.titleBarEditMode,
        onEditModeChange = { state.titleBarEditMode = it },
        onTitleBarBoundsChange = onTitleBarBoundsChange,
        activeTitleBarButtons = activeTitleBarButtons,
        titleBarTooltips = titleBarTooltips,
        onTitleBarButtonClick = { button ->
            when (button) {
                TitleBarButton.HOME -> state.goHomeAll()
                TitleBarButton.RECOGNITION -> state.showRecognition = true
                TitleBarButton.MESSAGES -> {
                    if (userProfile != null) {
                        state.navigate(DesktopRoute.Messages())
                    } else {
                        state.showMessage(AppI18n.current.playlist.toastLoginRequired)
                        state.showLogin = true
                    }
                }
                TitleBarButton.DOWNLOADS -> state.toggleOverlay(DockOverlay.Downloads)
                TitleBarButton.PERSONAL_FM -> performLibraryShortcutClick(
                    LibraryShortcut.PERSONAL_FM,
                    isPersonalFmActive,
                    state,
                    deps,
                    userProfile != null,
                    browsePlatform = browsePlatform,
                    isKugouLoggedIn = activeKugouAccount != null,
                    kugouPlatformEnabled = kugouPlatformEnabled
                )
                TitleBarButton.DAILY_RECOMMEND -> performLibraryShortcutClick(
                    LibraryShortcut.DAILY_RECOMMEND,
                    isDailyRecommendActive,
                    state,
                    deps,
                    userProfile != null,
                    browsePlatform = browsePlatform,
                    isKugouLoggedIn = activeKugouAccount != null,
                    kugouPlatformEnabled = kugouPlatformEnabled
                )
                TitleBarButton.SETTINGS -> state.navigate(DesktopRoute.Settings)
                TitleBarButton.LOCAL_MUSIC -> performLibraryShortcutClick(
                    LibraryShortcut.LOCAL_MUSIC,
                    isLocalMusicActive,
                    state,
                    deps,
                    userProfile != null,
                    browsePlatform = browsePlatform,
                    isKugouLoggedIn = activeKugouAccount != null,
                    kugouPlatformEnabled = kugouPlatformEnabled
                )
                TitleBarButton.RECENT_PLAY -> state.navigate(DesktopRoute.RecentPlay)
            }
        },
        isMaximized = isMaximized,
        searchQuery = searchInput.query,
        searchPlaceholder = defaultKeyword.ifBlank { strings.search.defaultSearchHint },
        onSearchQueryChange = { query ->
            dropdown.selected = SearchDropdownState.NO_SELECTION
            searchViewModel.updateDraft(query)
        },
        onSearchFocusChange = { focused ->
            dropdown.onFocusChange(focused)
            // 提交搜索后联想被清空，再次聚焦时按当前文字补拉
            if (focused && searchInput.query.isNotBlank() && searchInput.currentSuggestions.isEmpty()) {
                searchViewModel.updateDraft(searchInput.query)
            }
        },
        onSearchBoundsChange = { dropdown.anchor = it },
        onSearchMove = dropdown::move,
        searchFocusRequests = searchFocusRequests,
        onSearchSubmit = {
            if (!dropdown.activateSelected()) {
                dropdown.close()
                val keyword = searchInput.query.ifBlank { defaultKeyword }
                if (keyword.isNotBlank()) {
                    openSearch()
                    searchViewModel.searchWithKeyword(keyword)
                }
            }
        },
        isBrowseActive = currentRoute == DesktopRoute.Browse,
        // 已在浏览页再点即返回上一页，按钮作开关用
        onBrowseClick = {
            if (currentRoute == DesktopRoute.Browse && state.canGoBack) state.navigateBack() else state.navigate(DesktopRoute.Browse)
        },
        cloudMusic = deps.cloudMusic,
        privateUnreadCount = privateUnreadCount,
        onDismissUnread = deps.privateUnreadMonitor::markAllRead,
        downloadTasks = downloadTasks,
        accountEntries = accountEntries,
        addablePlatforms = addablePlatforms,
        onSelectAccount = { entry ->
            if (needsSwitchConfirm(entry, currentPlatform)) pendingSwitch = entry else performSwitch(entry)
        },
        onAddAccount = { platform ->
            val hasAccounts = allAccounts.any { it.platform == platform }
            if (platform == MusicPlatform.KUGOU) {
                state.kugouLoginAddAccount = hasAccounts
                state.showKugouLogin = true
            } else {
                state.loginAddAccount = hasAccounts
                state.showLogin = true
            }
        },
        onLogoutAccount = { accountId ->
            accountScope.launch {
                val target = accountEntries.firstOrNull { it.accountId == accountId }
                deps.accountSwitcher.logout(accountId)
                val detail = AppI18n.current.settingsDetail.accountAbout
                state.showMessage(
                    if (target != null) detail.toastLoggedOutAccount(target.displayName)
                    else detail.toastLoggedOutCurrent
                )
            }
        },
        canOpenProfile = (currentPlatform == MusicPlatform.NETEASE && userProfile != null) ||
            (currentPlatform == MusicPlatform.KUGOU && kugouPlatformEnabled && activeKugouAccount != null),
        canOpenRecent = currentPlatform != MusicPlatform.LOCAL && currentAccountId != null,
        isLocalMode = currentPlatform == MusicPlatform.LOCAL,
        onEnterLocalMode = { pendingSwitch = null; pendingEnterLocal = true },
        hideMessagesButton = !capabilities.supportsPrivateMessage,
        onProfileClick = {
            when (currentPlatform) {
                MusicPlatform.NETEASE -> userProfile?.let { state.navigate(DesktopRoute.Profile(it.uid)) }
                MusicPlatform.KUGOU -> if (kugouPlatformEnabled && activeKugouAccount != null) {
                    state.navigate(DesktopRoute.KugouProfile)
                }
                else -> Unit
            }
        },
        onRecentClick = { state.navigate(DesktopRoute.RecentPlay) },
        onCloudClick = state::openCloud,
        onSettingsClick = { state.navigate(DesktopRoute.Settings) },
        hasUpdate = availableUpdate != null,
        onMinimize = { windowState.isMinimized = true },
        onToggleMaximize = {
            windowState.placement = if (isMaximized) WindowPlacement.Floating else WindowPlacement.Maximized
        },
        onClose = onClose
    )

    pendingSwitch?.let { entry ->
        val targetName = when (entry.platform) {
            MusicPlatform.NETEASE -> common.platformNeteaseFull
            MusicPlatform.KUGOU -> common.platformKugouFull
            MusicPlatform.LOCAL -> common.localMode
            else -> entry.platform.displayName
        }
        DesktopDialog(
            title = common.switchAccountTitle(targetName),
            onDismiss = { pendingSwitch = null },
            width = 340.dp,
            actions = {
                DialogButton(common.cancel, { pendingSwitch = null })
                DialogButton(common.switchAction, {
                    pendingSwitch = null
                    performSwitch(entry)
                }, primary = true)
            }
        ) {
            Text(common.switchAccountMessage, color = DesktopColors.TextGray, fontSize = 13.sp)
        }
    }

    if (pendingEnterLocal) {
        DesktopDialog(
            title = common.switchAccountTitle(common.localMode),
            onDismiss = { pendingEnterLocal = false },
            width = 340.dp,
            actions = {
                DialogButton(common.cancel, { pendingEnterLocal = false })
                DialogButton(common.switchAction, {
                    pendingEnterLocal = false
                    accountScope.launch {
                        if (deps.accountSwitcher.enterLocalMode()) {
                            state.showMessage(AppI18n.current.common.enteredLocalMode)
                        }
                    }
                }, primary = true)
            }
        ) {
            Text(common.switchAccountMessage, color = DesktopColors.TextGray, fontSize = 13.sp)
        }
    }
}

// 播放栏接线：音量、右侧栏面板开关、全屏与歌词入口
@Composable
internal fun AppPlayerBar(
    state: DesktopAppState,
    deps: DesktopAppDependencies,
    audioOutput: AudioOutputControl?,
    fullscreen: FullscreenState,
    onEnterMiniPlayer: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val controller = deps.playbackController
    val lyricsView = state.lyricsView
    val lanLinkEnabled by deps.lanLink.enabled.collectAsState()
    val connectedPeer by deps.lanLink.connectedDevice.collectAsState()
    val pairedDevices by deps.lanLink.pairedDevices.collectAsState()
    val activeTarget by deps.remoteCoordinator.activeTarget.collectAsState()
    val dlnaTarget by deps.dlnaCastManager.target.collectAsState()
    val peerForSwitch = connectedPeer?.takeIf { lanLinkEnabled }
    val remoteDeviceName = (activeTarget as? PlaybackTarget.Remote)?.peer?.deviceName
    val dlnaDeviceName = (dlnaTarget as? DlnaCastManager.CastTarget.Dlna)?.device?.friendlyName
    val isRemote = remoteDeviceName != null
    val isDlnaCasting = dlnaDeviceName != null
    val activeCastDeviceName = remoteDeviceName ?: dlnaDeviceName
    val rawVolume by controller.volume.collectAsState()
    val volume = rawVolume.takeIf { it >= 0 && (audioOutput != null || isRemote || isDlnaCasting) }
    val lastAudibleVolume by controller.lastAudibleVolume.collectAsState()
    val showDesktopLyric by deps.settingsPreferences.showDesktopLrc.collectAsState(initial = false)
    PlayerBar(
        controller = controller,
        playerViewModel = deps.playerViewModel,
        volume = volume,
        lastAudibleVolume = lastAudibleVolume,
        onVolumeChange = controller::setVolume,
        nowPlayingOpen = state.dockOpen && state.dockOverlay == null,
        onToggleNowPlaying = state::toggleNowPlaying,
        queueOpen = state.isOverlayOpen(DockOverlay.Queue),
        onToggleQueue = { state.toggleOverlay(DockOverlay.Queue) },
        devicesOpen = state.isOverlayOpen(DockOverlay.Devices),
        onToggleDevices = { state.toggleOverlay(DockOverlay.Devices) },
        outputDevice = if (activeCastDeviceName != null) null else audioOutput?.let { collectSelectedAudioDevice(it) },
        isFullscreen = fullscreen.isFullscreen,
        onToggleFullscreen = fullscreen::toggle,
        lyricVisible = showDesktopLyric,
        onToggleLyric = { scope.launch { deps.settingsPreferences.saveShowDesktopLrc(!showDesktopLyric) } },
        lyricsViewOpen = lyricsView.isOpen,
        onToggleLyricsView = state::toggleLyricsView,
        onEnterMiniPlayer = onEnterMiniPlayer,
        remoteDeviceName = activeCastDeviceName,
        isDlnaCasting = isDlnaCasting,
        localLibrary = deps.localMusic.repository
    )
}
