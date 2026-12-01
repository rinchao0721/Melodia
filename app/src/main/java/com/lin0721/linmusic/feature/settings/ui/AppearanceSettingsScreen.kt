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
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.preferences.UiScale
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.feature.player.ui.LyricCapsuleSlider
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaWindowSizeClass
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.MelodiaWindowSizeClass
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Check

private val PlayerPageModes = listOf(
    SettingsPreferences.PLAYER_PAGE_MODE_AUTO to "自动",
    SettingsPreferences.PLAYER_PAGE_MODE_FULLSCREEN to "全屏式",
    SettingsPreferences.PLAYER_PAGE_MODE_SIDE to "侧边小窗式"
)

private val SidePlayerPositions = listOf(
    SettingsPreferences.SIDE_PLAYER_POSITION_RIGHT to "右侧",
    SettingsPreferences.SIDE_PLAYER_POSITION_LEFT to "左侧"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettingsView(viewModel: SettingsViewModel) {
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

    var showBottomBarSheet by remember { mutableStateOf(false) }
    var showPlayerModeSheet by remember { mutableStateOf(false) }
    var showSidePositionSheet by remember { mutableStateOf(false) }
    val playerModeLabel = PlayerPageModes.firstOrNull { it.first == playerPageMode }?.second ?: "自动"
    val sidePositionLabel = SidePlayerPositions.firstOrNull { it.first == sidePlayerPosition }?.second ?: "右侧"
    val playerModeSubtitle = when (playerPageMode) {
        SettingsPreferences.PLAYER_PAGE_MODE_FULLSCREEN -> "全屏式：点击展开，返回直接收起"
        SettingsPreferences.PLAYER_PAGE_MODE_SIDE -> "侧边小窗式：播放页固定在${sidePositionLabel}，与内容并排"
        else -> "自动：竖屏全屏式，横屏侧边小窗式"
    }

    SettingsPageColumn {
            item {
                SettingsGroupCard(SettingsSubMenu.APPEARANCE.sectionTitles[0]) {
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
                            Text("界面缩放", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                            Text(
                                text = "$displayPercent%",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "整体缩放界面，松手后生效，界面会重新加载一次",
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
                        title = "界面过渡动画",
                        subtitle = "关闭后切页、面板展开收起等直接切换，不影响歌词滚动",
                        checked = uiAnimationsEnabled,
                        onCheckedChange = { viewModel.updateUiAnimationsEnabled(it) }
                    )
                    if (Build.VERSION.SDK_INT >= 34) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = "预见式返回动画（测试）",
                            subtitle = "返回手势跟手预览上一级",
                            checked = predictiveBackEnabled,
                            onCheckedChange = { viewModel.updatePredictiveBackEnabled(it) }
                        )
                    }
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = "歌单显示序号",
                        subtitle = "在歌单和推荐歌曲的每首歌前显示序号",
                        checked = playlistTrackIndexEnabled,
                        onCheckedChange = { viewModel.updatePlaylistTrackIndexEnabled(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = "常驻显示已喜欢标记",
                        subtitle = "关闭后歌曲列表不再显示收藏按钮，播放页与迷你播放条不受影响",
                        checked = alwaysShowLikedBadge,
                        onCheckedChange = { viewModel.updateAlwaysShowLikedBadge(it) }
                    )
                }
            }

            item {
                SettingsGroupCard(SettingsSubMenu.APPEARANCE.sectionTitles[1]) {
                    val enabledItemsSummary = remember(bottomBarLayout) {
                        bottomBarLayout.filter { it.visible }.joinToString("、") { it.item.title }
                    }
                    SettingsRow(
                        title = "底栏自定义",
                        subtitle = "当前启用：$enabledItemsSummary",
                        onClick = { showBottomBarSheet = true }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = "底栏渐变透明",
                        subtitle = "底栏背景由透明向下渐变到主题背景色（仅手机布局）",
                        checked = bottomBarGradient,
                        onCheckedChange = { viewModel.updateBottomBarGradient(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = "启动默认打开音乐库",
                        subtitle = "冷启动时直接进入音乐库页面",
                        checked = startInLibrary,
                        onCheckedChange = { viewModel.updateStartInLibrary(it) }
                    )
                }
            }

            item {
                SettingsGroupCard(SettingsSubMenu.APPEARANCE.sectionTitles[2]) {
                    SettingsRow(
                        title = "播放页模式：$playerModeLabel",
                        subtitle = playerModeSubtitle,
                        onClick = { showPlayerModeSheet = true }
                    )
                    if (playerPageMode != SettingsPreferences.PLAYER_PAGE_MODE_FULLSCREEN) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsRow(
                            title = "侧边播放页位置：$sidePositionLabel",
                            subtitle = "侧边播放页与迷你播放条停靠在屏幕${sidePositionLabel}",
                            onClick = { showSidePositionSheet = true }
                        )
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = "侧边播放页钉住",
                            subtitle = "关闭后按返回键直接收起侧边播放页",
                            checked = sidePlayerPinned,
                            onCheckedChange = { viewModel.updateSidePlayerPinned(it) }
                        )
                    }
                }
            }

            item {
                SettingsGroupCard(SettingsSubMenu.APPEARANCE.sectionTitles[3]) {
                    SettingsSwitchRow(
                        title = "首页最近播放",
                        subtitle = "在首页顶部显示最近播放的歌单与专辑",
                        checked = homeRecentPlayEnabled,
                        onCheckedChange = { viewModel.updateHomeRecentPlayEnabled(it) }
                    )
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.APPEARANCE, "首页为你定制", localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = "首页为你定制",
                            subtitle = "热歌榜、私人FM、私人雷达、音乐漫游入口",
                            checked = homeForYouEnabled,
                            onCheckedChange = { viewModel.updateHomeForYouEnabled(it) }
                        )
                    }
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = "首页显示搜索按钮",
                        subtitle = "在首页顶栏右上角显示快捷搜索入口",
                        checked = homeSearchButtonEnabled,
                        onCheckedChange = { viewModel.updateHomeSearchButtonEnabled(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = "侧栏显示消息",
                        subtitle = "在侧边栏底部显示消息入口与最近私信",
                        checked = sidebarMessageEnabled,
                        onCheckedChange = { viewModel.updateSidebarMessageEnabled(it) }
                    )
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.APPEARANCE, "搜索框推荐词", localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = "搜索框推荐词",
                            subtitle = "搜索框为空时显示网易云推荐的关键词，关闭后显示固定提示",
                            checked = searchDefaultKeywordEnabled,
                            onCheckedChange = { viewModel.updateSearchDefaultKeywordEnabled(it) }
                        )
                    }
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.APPEARANCE, "热搜榜", localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = "热搜榜",
                            subtitle = "在搜索页显示网易云热搜榜",
                            checked = hotSearchEnabled,
                            onCheckedChange = { viewModel.updateHotSearchEnabled(it) }
                        )
                    }
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.APPEARANCE, "歌单分类", localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = "歌单分类",
                            subtitle = "在搜索页显示精品歌单分类",
                            checked = playlistTagsEnabled,
                            onCheckedChange = { viewModel.updatePlaylistTagsEnabled(it) }
                        )
                    }
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.APPEARANCE, "搜索联想", localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = "搜索联想",
                            subtitle = "输入时显示联想词与匹配的歌手、专辑，不影响搜索历史",
                            checked = searchSuggestionEnabled,
                            onCheckedChange = { viewModel.updateSearchSuggestionEnabled(it) }
                        )
                    }
                }
            }
    }

        if (showPlayerModeSheet) {
            OptionPickerSheet(
                title = "选择播放页模式",
                options = PlayerPageModes,
                selected = playerPageMode,
                onSelect = viewModel::updatePlayerPageMode,
                onDismiss = { showPlayerModeSheet = false }
            )
        }

        if (showSidePositionSheet) {
            OptionPickerSheet(
                title = "选择侧边播放页位置",
                options = SidePlayerPositions,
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
    val showLockscreen by viewModel.showLockscreen.collectAsStateWithLifecycle()
    val carMode by viewModel.carMode.collectAsStateWithLifecycle()
    val clipboardLinkEnabled by viewModel.clipboardLinkEnabled.collectAsStateWithLifecycle()
    val localMode by viewModel.isLocalMode.collectAsStateWithLifecycle()
    val tabletImmersiveMode by viewModel.tabletImmersiveMode.collectAsStateWithLifecycle()
    val isExpanded = LocalMelodiaWindowSizeClass.current == MelodiaWindowSizeClass.Expanded
    val pluginRepository = koinInject<PluginRepository>()

    SettingsPageColumn {
            item {
                SettingsGroupCard(SettingsSubMenu.SYSTEM.sectionTitles[0]) {
                    SettingsSwitchRow(
                        title = "启用系统锁屏显示",
                        subtitle = "在锁屏界面展示播放控制器与歌词面板",
                        checked = showLockscreen,
                        onCheckedChange = { viewModel.updateShowLockscreen(it) }
                    )
                }
            }

            item {
                SettingsGroupCard(SettingsSubMenu.SYSTEM.sectionTitles[1]) {
                    SettingsSwitchRow(
                        title = "车载模式蓝牙自动启动",
                        subtitle = "连接车载蓝牙设备时自动恢复媒体播放",
                        checked = carMode,
                        onCheckedChange = { viewModel.updateCarMode(it) }
                    )
                    if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.SYSTEM, "自动识别剪贴板链接", localMode)) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = "自动识别剪贴板链接",
                            subtitle = "切回应用时识别剪贴板中的网易云歌曲、歌单、专辑或歌手链接",
                            checked = clipboardLinkEnabled,
                            onCheckedChange = { viewModel.updateClipboardLinkEnabled(it) }
                        )
                    }
                }
            }

            if (isExpanded) {
                item {
                    SettingsGroupCard(SettingsSubMenu.SYSTEM.sectionTitles[2]) {
                        SettingsSwitchRow(
                            title = "全局沉浸",
                            subtitle = "隐藏系统状态栏与导航栏，边缘滑动呼出",
                            checked = tabletImmersiveMode,
                            onCheckedChange = { viewModel.updateTabletImmersiveMode(it) }
                        )
                    }
                }
            }

            item {
                SettingsGroupCard(SettingsSubMenu.SYSTEM.sectionTitles[3]) {
                    PluginSettingSection(repository = pluginRepository)
                }
            }
    }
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
