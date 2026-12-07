package com.lin0721.linmusic.feature.settings.ui

import android.os.Build
import com.lin0721.linmusic.core.plugin.PluginRepository
import org.koin.compose.koinInject
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.AppLanguage
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.preferences.UiScale
import com.lin0721.linmusic.core.ui.components.localizedTitle
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.feature.player.ui.LyricCapsuleSlider
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaWindowSizeClass
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.MelodiaWindowSizeClass
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Check

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettingsView(viewModel: SettingsViewModel) {
    val settingsStrings = S.settings
    val navStrings = S.nav
    val sectionTitles = SettingsSubMenu.APPEARANCE.localizedSectionTitles()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val bottomBarLayout by viewModel.bottomBarLayout.collectAsStateWithLifecycle()
    val localMode by viewModel.isLocalMode.collectAsStateWithLifecycle()
    val bottomBarIconOnly by viewModel.bottomBarIconOnly.collectAsStateWithLifecycle()
    val bottomBarGradient by viewModel.bottomBarGradient.collectAsStateWithLifecycle()
    val startInLibrary by viewModel.startInLibrary.collectAsStateWithLifecycle()
    val playerPageMode by viewModel.playerPageMode.collectAsStateWithLifecycle()
    val sidePlayerPinned by viewModel.sidePlayerPinned.collectAsStateWithLifecycle()
    val sidePlayerPosition by viewModel.sidePlayerPosition.collectAsStateWithLifecycle()
    val uiScalePercent by viewModel.uiScalePercent.collectAsStateWithLifecycle()
    val themeSettings by viewModel.themeSettings.collectAsStateWithLifecycle()
    val uiAnimationsEnabled by viewModel.uiAnimationsEnabled.collectAsStateWithLifecycle()
    val predictiveBackEnabled by viewModel.predictiveBackEnabled.collectAsStateWithLifecycle()
    val playlistTrackIndexEnabled by viewModel.playlistTrackIndexEnabled.collectAsStateWithLifecycle()
    val alwaysShowLikedBadge by viewModel.alwaysShowLikedBadge.collectAsStateWithLifecycle()
    val homeRecentPlayEnabled by viewModel.homeRecentPlayEnabled.collectAsStateWithLifecycle()
    val homeForYouEnabled by viewModel.homeForYouEnabled.collectAsStateWithLifecycle()
    val homeSearchButtonEnabled by viewModel.homeSearchButtonEnabled.collectAsStateWithLifecycle()
    val sidebarMessageEnabled by viewModel.sidebarMessageEnabled.collectAsStateWithLifecycle()
    val searchDefaultKeywordEnabled by viewModel.searchDefaultKeywordEnabled.collectAsStateWithLifecycle()
    val hotSearchEnabled by viewModel.hotSearchEnabled.collectAsStateWithLifecycle()
    val playlistTagsEnabled by viewModel.playlistTagsEnabled.collectAsStateWithLifecycle()
    val searchSuggestionEnabled by viewModel.searchSuggestionEnabled.collectAsStateWithLifecycle()

    var showLanguageSheet by remember { mutableStateOf(false) }
    var showBottomBarSheet by remember { mutableStateOf(false) }
    var showPlayerModeSheet by remember { mutableStateOf(false) }
    var showSidePositionSheet by remember { mutableStateOf(false) }

    val playerPageModes = listOf(
        SettingsPreferences.PLAYER_PAGE_MODE_AUTO to settingsStrings.playerModeAuto,
        SettingsPreferences.PLAYER_PAGE_MODE_FULLSCREEN to settingsStrings.playerModeFullscreen,
        SettingsPreferences.PLAYER_PAGE_MODE_SIDE to settingsStrings.playerModeSide
    )
    val sidePlayerPositions = listOf(
        SettingsPreferences.SIDE_PLAYER_POSITION_RIGHT to settingsStrings.sidePositionRight,
        SettingsPreferences.SIDE_PLAYER_POSITION_LEFT to settingsStrings.sidePositionLeft
    )
    val playerModeLabel = playerPageModes.firstOrNull { it.first == playerPageMode }?.second
        ?: settingsStrings.playerModeAuto
    val sidePositionLabel = sidePlayerPositions.firstOrNull { it.first == sidePlayerPosition }?.second
        ?: settingsStrings.sidePositionRight
    val playerModeSubtitle = when (playerPageMode) {
        SettingsPreferences.PLAYER_PAGE_MODE_FULLSCREEN -> settingsStrings.playerModeFullscreenSubtitle
        SettingsPreferences.PLAYER_PAGE_MODE_SIDE -> settingsStrings.playerModeSideSubtitle(sidePositionLabel)
        else -> settingsStrings.playerModeAutoSubtitle
    }
    val currentLanguageLabel = when (appLanguage) {
        AppLanguage.SYSTEM -> settingsStrings.languageSystem
        AppLanguage.ZH_CN -> settingsStrings.languageZhCn
        AppLanguage.EN -> settingsStrings.languageEn
    }

    SettingsPageColumn {
            item {
                SettingsGroupCard(sectionTitles[0]) {
                    SettingsRow(
                        title = settingsStrings.languageTitle,
                        subtitle = currentLanguageLabel,
                        onClick = { showLanguageSheet = true }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    ThemeSettingSection(
                        settings = themeSettings,
                        onModeChange = viewModel::updateThemeMode,
                        onAccentChange = viewModel::updateThemeAccent,
                        onCustomColorChange = viewModel::updateThemeCustomColor,
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SkinSettingSection(settings = themeSettings, repository = viewModel.skins)
                    HorizontalDivider(color = MelodiaColors.Divider)
                    val fontSettings by viewModel.fontSettings.collectAsState()
                    FontSettingSection(
                        settings = fontSettings,
                        repository = viewModel.fonts,
                        store = viewModel.fontStore,
                        onSelectRoleFont = viewModel::setRoleFont
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    // 松手后才应用（会重建界面）；拖动中不应用，避免滑块在手指下移位
                    var pendingPercent by remember { mutableStateOf<Int?>(null) }
                    LaunchedEffect(uiScalePercent) { pendingPercent = null }
                    val displayPercent = pendingPercent ?: uiScalePercent
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(settingsStrings.uiScaleTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                            Text(
                                text = "$displayPercent%",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = settingsStrings.uiScaleSubtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LyricCapsuleSlider(
                            value = displayPercent,
                            onValueChange = { pendingPercent = it },
                            valueRange = UiScale.MIN_PERCENT.toFloat()..UiScale.MAX_PERCENT.toFloat(),
                            startLabel = "${UiScale.MIN_PERCENT}%",
                            endLabel = "${UiScale.MAX_PERCENT}%",
                            onValueChangeFinished = {
                                pendingPercent?.let { viewModel.updateUiScalePercent(it) }
                            }
                        )
                    }
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = settingsStrings.uiAnimationsTitle,
                        subtitle = settingsStrings.uiAnimationsSubtitle,
                        checked = uiAnimationsEnabled,
                        onCheckedChange = { viewModel.updateUiAnimationsEnabled(it) }
                    )
                    if (Build.VERSION.SDK_INT >= 34) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = settingsStrings.predictiveBackTitle,
                            subtitle = settingsStrings.predictiveBackSubtitle,
                            checked = predictiveBackEnabled,
                            onCheckedChange = { viewModel.updatePredictiveBackEnabled(it) }
                        )
                    }
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = settingsStrings.playlistTrackIndexTitle,
                        subtitle = settingsStrings.playlistTrackIndexSubtitle,
                        checked = playlistTrackIndexEnabled,
                        onCheckedChange = { viewModel.updatePlaylistTrackIndexEnabled(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = settingsStrings.alwaysShowLikedBadgeTitle,
                        subtitle = settingsStrings.alwaysShowLikedBadgeSubtitle,
                        checked = alwaysShowLikedBadge,
                        onCheckedChange = { viewModel.updateAlwaysShowLikedBadge(it) }
                    )
                }
            }

            item {
                SettingsGroupCard(sectionTitles[1]) {
                    val enabledItemsSummary = remember(bottomBarLayout, navStrings, settingsStrings) {
                        bottomBarLayout
                            .filter { it.visible }
                            .joinToString(settingsStrings.listSeparator) { it.item.localizedTitle(navStrings) }
                    }
                    SettingsRow(
                        title = settingsStrings.bottomBarCustomizationTitle,
                        subtitle = settingsStrings.bottomBarCustomizationSubtitle(enabledItemsSummary),
                        onClick = { showBottomBarSheet = true }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = settingsStrings.bottomBarGradientTitle,
                        subtitle = settingsStrings.bottomBarGradientSubtitle,
                        checked = bottomBarGradient,
                        onCheckedChange = { viewModel.updateBottomBarGradient(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = settingsStrings.startInLibraryTitle,
                        subtitle = settingsStrings.startInLibrarySubtitle,
                        checked = startInLibrary,
                        onCheckedChange = { viewModel.updateStartInLibrary(it) }
                    )
                }
            }

            item {
                SettingsGroupCard(sectionTitles[2]) {
                    SettingsRow(
                        title = settingsStrings.playerPageModeTitle(playerModeLabel),
                        subtitle = playerModeSubtitle,
                        onClick = { showPlayerModeSheet = true }
                    )
                    if (playerPageMode != SettingsPreferences.PLAYER_PAGE_MODE_FULLSCREEN) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsRow(
                            title = settingsStrings.sidePlayerPositionTitle(sidePositionLabel),
                            subtitle = settingsStrings.sidePlayerPositionSubtitle(sidePositionLabel),
                            onClick = { showSidePositionSheet = true }
                        )
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = settingsStrings.sidePlayerPinnedTitle,
                            subtitle = settingsStrings.sidePlayerPinnedSubtitle,
                            checked = sidePlayerPinned,
                            onCheckedChange = { viewModel.updateSidePlayerPinned(it) }
                        )
                    }
                }
            }

            item {
                SettingsGroupCard(sectionTitles[3]) {
                    SettingsSwitchRow(
                        title = settingsStrings.homeRecentPlayTitle,
                        subtitle = settingsStrings.homeRecentPlaySubtitle,
                        checked = homeRecentPlayEnabled,
                        onCheckedChange = { viewModel.updateHomeRecentPlayEnabled(it) }
                    )
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.APPEARANCE, settingsStrings.homeForYouTitle, localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = settingsStrings.homeForYouTitle,
                            subtitle = settingsStrings.homeForYouSubtitle,
                            checked = homeForYouEnabled,
                            onCheckedChange = { viewModel.updateHomeForYouEnabled(it) }
                        )
                    }
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = settingsStrings.homeSearchButtonTitle,
                        subtitle = settingsStrings.homeSearchButtonSubtitle,
                        checked = homeSearchButtonEnabled,
                        onCheckedChange = { viewModel.updateHomeSearchButtonEnabled(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = settingsStrings.sidebarMessageTitle,
                        subtitle = settingsStrings.sidebarMessageSubtitle,
                        checked = sidebarMessageEnabled,
                        onCheckedChange = { viewModel.updateSidebarMessageEnabled(it) }
                    )
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.APPEARANCE, settingsStrings.searchDefaultKeywordTitle, localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = settingsStrings.searchDefaultKeywordTitle,
                            subtitle = settingsStrings.searchDefaultKeywordSubtitle,
                            checked = searchDefaultKeywordEnabled,
                            onCheckedChange = { viewModel.updateSearchDefaultKeywordEnabled(it) }
                        )
                    }
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.APPEARANCE, settingsStrings.hotSearchTitle, localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = settingsStrings.hotSearchTitle,
                            subtitle = settingsStrings.hotSearchSubtitle,
                            checked = hotSearchEnabled,
                            onCheckedChange = { viewModel.updateHotSearchEnabled(it) }
                        )
                    }
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.APPEARANCE, settingsStrings.playlistTagsTitle, localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = settingsStrings.playlistTagsTitle,
                            subtitle = settingsStrings.playlistTagsSubtitle,
                            checked = playlistTagsEnabled,
                            onCheckedChange = { viewModel.updatePlaylistTagsEnabled(it) }
                        )
                    }
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.APPEARANCE, settingsStrings.searchSuggestionTitle, localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = settingsStrings.searchSuggestionTitle,
                            subtitle = settingsStrings.searchSuggestionSubtitle,
                            checked = searchSuggestionEnabled,
                            onCheckedChange = { viewModel.updateSearchSuggestionEnabled(it) }
                        )
                    }
                }
            }
    }

        if (showLanguageSheet) {
            LanguagePickerSheet(
                selected = appLanguage,
                onSelect = viewModel::setAppLanguage,
                onDismiss = { showLanguageSheet = false }
            )
        }

        if (showPlayerModeSheet) {
            OptionPickerSheet(
                title = settingsStrings.playerModePickerTitle,
                options = playerPageModes,
                selected = playerPageMode,
                onSelect = viewModel::updatePlayerPageMode,
                onDismiss = { showPlayerModeSheet = false }
            )
        }

        if (showSidePositionSheet) {
            OptionPickerSheet(
                title = settingsStrings.sidePositionPickerTitle,
                options = sidePlayerPositions,
                selected = sidePlayerPosition,
                onSelect = viewModel::updateSidePlayerPosition,
                onDismiss = { showSidePositionSheet = false }
            )
        }

        if (showBottomBarSheet) {
            BottomBarCustomizationSheet(
                layout = bottomBarLayout,
                iconOnly = bottomBarIconOnly,
                onLayoutChange = { viewModel.updateBottomBarLayout(it) },
                onIconOnlyChange = { viewModel.updateBottomBarIconOnly(it) },
                onDismiss = { showBottomBarSheet = false }
            )
        }
}

@Composable
fun SystemSettingsView(viewModel: SettingsViewModel) {
    val settingsStrings = S.settings
    val sectionTitles = SettingsSubMenu.SYSTEM.localizedSectionTitles()
    val showLockscreen by viewModel.showLockscreen.collectAsStateWithLifecycle()
    val carMode by viewModel.carMode.collectAsStateWithLifecycle()
    val clipboardLinkEnabled by viewModel.clipboardLinkEnabled.collectAsStateWithLifecycle()
    val localMode by viewModel.isLocalMode.collectAsStateWithLifecycle()
    val tabletImmersiveMode by viewModel.tabletImmersiveMode.collectAsStateWithLifecycle()
    val tabletEdgeToEdgeCards by viewModel.tabletEdgeToEdgeCards.collectAsStateWithLifecycle()
    val isExpanded = LocalMelodiaWindowSizeClass.current == MelodiaWindowSizeClass.Expanded
    val pluginRepository = koinInject<PluginRepository>()

    SettingsPageColumn {
            item {
                SettingsGroupCard(sectionTitles[0]) {
                    SettingsSwitchRow(
                        title = settingsStrings.systemLockscreenTitle,
                        subtitle = settingsStrings.systemLockscreenSubtitle,
                        checked = showLockscreen,
                        onCheckedChange = { viewModel.updateShowLockscreen(it) }
                    )
                }
            }

            item {
                SettingsGroupCard(sectionTitles[1]) {
                    SettingsSwitchRow(
                        title = settingsStrings.systemCarModeTitle,
                        subtitle = settingsStrings.systemCarModeSubtitle,
                        checked = carMode,
                        onCheckedChange = { viewModel.updateCarMode(it) }
                    )
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.SYSTEM, settingsStrings.systemClipboardLinkTitle, localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = settingsStrings.systemClipboardLinkTitle,
                            subtitle = settingsStrings.systemClipboardLinkSubtitle,
                            checked = clipboardLinkEnabled,
                            onCheckedChange = { viewModel.updateClipboardLinkEnabled(it) }
                        )
                    }
                }
            }

            if (isExpanded) {
                item {
                    SettingsGroupCard(sectionTitles[2]) {
                        SettingsSwitchRow(
                            title = settingsStrings.systemImmersiveTitle,
                            subtitle = settingsStrings.systemImmersiveSubtitle,
                            checked = tabletImmersiveMode,
                            onCheckedChange = { viewModel.updateTabletImmersiveMode(it) }
                        )
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = settingsStrings.systemEdgeToEdgeCardsTitle,
                            subtitle = settingsStrings.systemEdgeToEdgeCardsSubtitle,
                            checked = tabletEdgeToEdgeCards,
                            onCheckedChange = { viewModel.updateTabletEdgeToEdgeCards(it) }
                        )
                    }
                }
            }

            item {
                SettingsGroupCard(sectionTitles[3]) {
                    PluginSettingSection(repository = pluginRepository)
                }
            }
    }
}

// 语言选择底部弹窗，外层与首次引导页共用
@Composable
fun LanguagePickerSheet(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val settingsStrings = S.settings
    OptionPickerSheet(
        title = settingsStrings.languagePickerTitle,
        options = listOf(
            AppLanguage.SYSTEM.storageKey to settingsStrings.languageSystem,
            AppLanguage.ZH_CN.storageKey to settingsStrings.languageZhCn,
            AppLanguage.EN.storageKey to settingsStrings.languageEn
        ),
        selected = selected.storageKey,
        onSelect = { key -> onSelect(AppLanguage.fromStorageKey(key)) },
        onDismiss = onDismiss
    )
}

// 单选列表底部弹窗，选中即保存并关闭
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OptionPickerSheet(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = MelodiaSpacing.lg, end = MelodiaSpacing.lg, bottom = MelodiaSpacing.lg)
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(bottom = MelodiaSpacing.md)
            )
            options.forEach { (key, label) ->
                val isSelected = selected == key
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelect(key)
                            onDismiss()
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp
                    )
                    if (isSelected) {
                        Icon(MelodiaIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
