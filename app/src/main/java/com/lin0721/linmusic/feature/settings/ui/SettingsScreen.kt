package com.lin0721.linmusic.feature.settings.ui

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.ui.back.BackTransitionGestureState
import com.lin0721.linmusic.core.ui.back.MelodiaTransitionBackHandler
import com.lin0721.linmusic.core.ui.back.PredictiveBackTransitionContainer
import com.lin0721.linmusic.core.ui.back.predictiveContentTransform
import com.lin0721.linmusic.core.ui.back.rememberPredictiveBackTransition
import com.lin0721.linmusic.core.ui.components.AdaptiveContentWidth
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaSwitch
import com.lin0721.linmusic.core.ui.components.PlaceholderTextField
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.LocalGlobalOverlayOpen
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.*
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import kotlinx.coroutines.flow.collectLatest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.SettingsStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsSubMenuText
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricRequests
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Subtitles
import com.lin0721.linmusic.core.ui.icons.ArrowBack
import com.lin0721.linmusic.core.ui.icons.ChevronRight
import com.lin0721.linmusic.core.ui.icons.HighQuality
import com.lin0721.linmusic.core.ui.icons.Link
import com.lin0721.linmusic.core.ui.icons.Comment
import com.lin0721.linmusic.core.ui.icons.Info
import com.lin0721.linmusic.core.ui.icons.Palette
import com.lin0721.linmusic.core.ui.icons.Phone
import com.lin0721.linmusic.core.ui.icons.PlayCircleOutline
import com.lin0721.linmusic.core.ui.icons.Storage
import com.lin0721.linmusic.core.ui.icons.Wifi
import com.lin0721.linmusic.core.ui.icons.FolderOpen
import com.lin0721.linmusic.feature.localmusic.ui.settings.LocalMusicSettingsContent

// 定义多级菜单类型。sectionTitles 与子页面 SettingsGroupCard 的标题及顺序一致，子页面按下标引用；主菜单预览取前两项
enum class SettingsSubMenu(val icon: ImageVector) {
    ACCOUNT(MelodiaIcons.Person),
    LOCAL_SCAN(MelodiaIcons.FolderOpen),
    PLAYBACK(MelodiaIcons.PlayCircleOutline),
    QUALITY_SOURCES(MelodiaIcons.HighQuality),
    DOWNLOAD_STORAGE(MelodiaIcons.Storage),
    NETWORK(MelodiaIcons.Wifi),
    LYRICS(MelodiaIcons.Subtitles),
    APPEARANCE(MelodiaIcons.Palette),
    SYSTEM(MelodiaIcons.Plugin),
    ABOUT(MelodiaIcons.Info);

    fun text(strings: SettingsStrings = AppI18n.current.settings): SettingsSubMenuText = when (this) {
        ACCOUNT -> strings.subMenuAccount
        LOCAL_SCAN -> strings.subMenuLocalScan
        PLAYBACK -> strings.subMenuPlayback
        QUALITY_SOURCES -> strings.subMenuQualitySources
        DOWNLOAD_STORAGE -> strings.subMenuDownloadStorage
        NETWORK -> strings.subMenuNetwork
        LYRICS -> strings.subMenuLyrics
        APPEARANCE -> strings.subMenuAppearance
        SYSTEM -> strings.subMenuSystem
        ABOUT -> strings.subMenuAbout
    }

    val title: String get() = text().title
    val sectionTitles: List<String> get() = text().sectionTitles

    @Composable
    @ReadOnlyComposable
    fun localizedTitle(): String = text(S.settings).title

    @Composable
    @ReadOnlyComposable
    fun localizedSectionTitles(): List<String> = text(S.settings).sectionTitles
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val context = LocalContext.current
    // 缩放变更会重建 Activity，当前打开的子菜单要随之保留
    var activeSubMenu by rememberSaveable { mutableStateOf<SettingsSubMenu?>(null) }
    val floatingLyricRequests: FloatingLyricRequests = koinInject()
    val pendingLyricSettings by floatingLyricRequests.pendingOpenSettings.collectAsStateWithLifecycle()
    LaunchedEffect(pendingLyricSettings) {
        if (pendingLyricSettings && floatingLyricRequests.consumeOpenSettings()) activeSubMenu = SettingsSubMenu.LYRICS
    }

    // 全局浮层开着时让位，避免抢先吞掉本该用来关浮层的返回事件
    val backGestureState = remember { BackTransitionGestureState<SettingsSubMenu?>() }
    MelodiaTransitionBackHandler(
        enabled = activeSubMenu != null && !LocalGlobalOverlayOpen.current,
        currentState = activeSubMenu,
        targetState = null,
        gestureState = backGestureState
    ) {
        activeSubMenu = null
    }
    
    // 监听 Toast 提示消息
    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collectLatest { msg ->
            ToastManager.showToast(msg)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = activeSubMenu?.localizedTitle() ?: S.settings.settingsTitle,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    MelodiaIconButton(
                        onClick = {
                            if (activeSubMenu != null) {
                                activeSubMenu = null
                            } else {
                                onBack()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = MelodiaIcons.ArrowBack,
                            contentDescription = S.common.back,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MelodiaColors.PageFill
                )
            )
        },
        containerColor = MelodiaColors.PageFill
    ) { innerPadding ->
        AdaptiveContentWidth(
            modifier = Modifier.padding(innerPadding)
        ) {
            // 使用 SeekableTransitionState 实现主菜单和子菜单的平滑切换及预见式跟手返回
            val motion = LocalUiMotion.current
            val menuTransition = rememberPredictiveBackTransition(
                currentState = activeSubMenu,
                gestureState = backGestureState,
                label = "SettingsMenuTransition"
            )
            menuTransition.AnimatedContent(
                transitionSpec = {
                    predictiveContentTransform(backGestureState) {
                        motion.transform(
                            if (targetState != null) {
                                // 进入子菜单：从右往左滑入
                                slideInHorizontally { width -> width } + fadeIn() togetherWith
                                        slideOutHorizontally { width -> -width } + fadeOut()
                            } else {
                                // 返回主菜单：从左向右滑入
                                slideInHorizontally { width -> -width } + fadeIn() togetherWith
                                        slideOutHorizontally { width -> width } + fadeOut()
                            }
                        )
                    }
                }
            ) { subMenu ->
                PredictiveBackTransitionContainer(
                    parentTransition = menuTransition,
                    itemState = subMenu,
                    gestureState = backGestureState,
                    containerColor = MelodiaColors.PageFill
                ) {
                    if (subMenu == null) {
                        // 主设置菜单
                        MainSettingsMenu(
                            onNavigate = { activeSubMenu = it },
                            onBack = onBack,
                            viewModel = viewModel
                        )
                    } else {
                        // 各分类子菜单内容
                        SubMenuContent(
                            subMenu = subMenu,
                            viewModel = viewModel,
                            context = context
                        )
                    }
                }
            }
        }
    }
}

// 主设置列表菜单
@Composable
private fun MainSettingsMenu(
    onNavigate: (SettingsSubMenu) -> Unit,
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val localMode by viewModel.isLocalMode.collectAsStateWithLifecycle()
    val settingsStrings = S.settings
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, localMode, settingsStrings) {
        SettingsSearchIndex.search(query, localMode, settingsStrings)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = MelodiaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md),
        contentPadding = PaddingValues(bottom = LocalBottomOverlayInset.current + 16.dp, top = 8.dp)
    ) {
        item {
            PlaceholderTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = settingsStrings.searchPlaceholder,
                modifier = Modifier.padding(horizontal = 0.dp),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            )
        }

        if (query.isNotBlank()) {
            if (results.isEmpty()) {
                item {
                    Text(
                        text = settingsStrings.searchNoResult,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(MelodiaSpacing.xs)
                    )
                }
            } else {
                items(results) { entry ->
                    SettingsRow(
                        title = entry.title,
                        subtitle = "${entry.subMenu.text(settingsStrings).title} · ${entry.section}",
                        onClick = { onNavigate(entry.subMenu) }
                    )
                }
            }
            return@LazyColumn
        }

        // 多级设置菜单入口组
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = settingsStrings.generalSettingsGroup,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = MelodiaSpacing.xs, bottom = MelodiaSpacing.sm)
                )
                SettingsPlatformFilter.visibleSubMenus(localMode).forEach { item ->
                    SettingsMainMenuRow(
                        icon = item.icon,
                        title = item.text(settingsStrings).title,
                        subtitle = SettingsPlatformFilter.subtitle(item, localMode, settingsStrings),
                        onClick = { onNavigate(item) }
                    )
                }
            }
        }

        // 底部账户操作按钮组，仅登录态显示
        if (isLoggedIn) item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = MelodiaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 退出登录按钮
                MelodiaButton(
                    onClick = {
                        viewModel.executeLogout {
                            onBack()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(PillRadiusLarge),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, MelodiaColors.Accent.copy(alpha = 0.6f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = MelodiaIcons.Logout,
                            contentDescription = null,
                            tint = MelodiaColors.Accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = settingsStrings.logoutCurrentAccount,
                            color = MelodiaColors.AccentText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// 统一子菜单内容分发器
@Composable
private fun SubMenuContent(
    subMenu: SettingsSubMenu,
    viewModel: SettingsViewModel,
    context: Context
) {
    val localMode by viewModel.isLocalMode.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = MelodiaSpacing.md)
    ) {
        when (subMenu) {
            SettingsSubMenu.ACCOUNT -> MultiPlatformAccountSettingsView(viewModel)
            SettingsSubMenu.LOCAL_SCAN -> LocalMusicSettingsContent(
                contentPadding = PaddingValues(top = 8.dp, bottom = LocalBottomOverlayInset.current + 16.dp)
            )
            SettingsSubMenu.PLAYBACK -> PlaybackSettingsView(viewModel)
            SettingsSubMenu.QUALITY_SOURCES -> SettingsMergedPage {
                AudioQualitySettingsView(viewModel)
                AudioSourcesSettingsView(viewModel)
            }
            SettingsSubMenu.DOWNLOAD_STORAGE -> SettingsMergedPage {
                if (SettingsPlatformFilter.isSectionVisible(subMenu, subMenu.sectionTitles[0], localMode)) {
                    DownloadSettingsView(viewModel)
                }
                StorageSettingsView(viewModel, context)
            }
            SettingsSubMenu.NETWORK -> NetworkSettingsView(viewModel)
            SettingsSubMenu.APPEARANCE -> AppearanceSettingsView(viewModel)
            SettingsSubMenu.SYSTEM -> SystemSettingsView(viewModel)
            SettingsSubMenu.LYRICS -> LyricsSettingsView(viewModel)
            SettingsSubMenu.ABOUT -> AboutSettingsView(viewModel)
        }
    }
}

// ─── 辅助卡片及布局小组件 (不带 private，以便同包子模块访问) ───

@Composable
fun SettingsGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = MelodiaSpacing.xs, bottom = MelodiaSpacing.sm)
        )
        Column(content = content)
    }
}

@Composable
private fun SettingsMainMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(MelodiaPress.Row, onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(MelodiaSpacing.md))
        Column(modifier = Modifier.weight(1f).padding(end = MelodiaSpacing.sm)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = MelodiaIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SettingsRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(MelodiaPress.Row, onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = MelodiaSpacing.sm)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        Icon(
            imageVector = MelodiaIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = MelodiaSpacing.md)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        MelodiaSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

fun getBindingIcon(type: Int): androidx.compose.ui.graphics.vector.ImageVector {
    return when (type) {
        1 -> MelodiaIcons.Phone
        10 -> MelodiaIcons.Comment
        20 -> MelodiaIcons.Person
        else -> MelodiaIcons.Link
    }
}
