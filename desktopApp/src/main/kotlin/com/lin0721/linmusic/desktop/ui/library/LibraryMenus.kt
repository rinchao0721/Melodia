package com.lin0721.linmusic.desktop.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Apps
import com.lin0721.linmusic.core.ui.icons.Check
import com.lin0721.linmusic.core.ui.icons.LibraryAdd
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.desktop.data.LibraryViewMode
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DesktopMenu
import com.lin0721.linmusic.desktop.ui.components.DesktopTooltip
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.DialogTextField
import com.lin0721.linmusic.desktop.ui.components.MenuScope
import com.lin0721.linmusic.desktop.ui.components.SimpleMenuItem
import com.lin0721.linmusic.desktop.ui.components.TooltipSide
import com.lin0721.linmusic.desktop.ui.components.uiTween
import com.lin0721.linmusic.desktop.ui.local.AddLocalPlaylistDialog
import com.lin0721.linmusic.desktop.ui.local.LocalLibraryDesktopViewModel
import com.lin0721.linmusic.desktop.ui.settings.SettingSwitch
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.feature.library.ui.LibrarySortOrder
import com.lin0721.linmusic.feature.library.ui.LibraryViewModel
import kotlinx.coroutines.launch
import com.lin0721.linmusic.core.ui.icons.Grid
import com.lin0721.linmusic.core.ui.icons.List as ListIcon
import com.lin0721.linmusic.core.ui.icons.Menu

private const val PLAYLIST_NAME_MAX_LENGTH = 40
internal val EMPTY_NAME_MESSAGE: String get() = AppI18n.current.library.playlistNameEmptyToast

private val SortMenuWidth = 232.dp
private val CreateMenuWidth = 176.dp
private val MenuGap = 6.dp

internal const val SEARCH_ANIMATION_MS = 220

internal fun sortLabel(order: LibrarySortOrder): String = when (order) {
    LibrarySortOrder.RECENTLY_PLAYED -> AppI18n.current.library.sortRecentlyPlayed
    LibrarySortOrder.NAME -> AppI18n.current.library.sortName
    LibrarySortOrder.CUSTOM -> AppI18n.current.library.sortCustom
}

internal fun viewModeIcon(mode: LibraryViewMode): ImageVector = when (mode) {
    LibraryViewMode.COMPACT_LIST -> MelodiaIcons.Menu
    LibraryViewMode.LIST -> MelodiaIcons.ListIcon
    LibraryViewMode.SMALL_GRID -> MelodiaIcons.Apps
    LibraryViewMode.LARGE_GRID -> MelodiaIcons.Grid
}

private fun viewModeLabel(mode: LibraryViewMode): String = when (mode) {
    LibraryViewMode.COMPACT_LIST -> AppI18n.current.desktop.viewModeCompactList
    LibraryViewMode.LIST -> AppI18n.current.desktop.viewModeList
    LibraryViewMode.SMALL_GRID -> AppI18n.current.desktop.viewModeSmallGrid
    LibraryViewMode.LARGE_GRID -> AppI18n.current.desktop.viewModeLargeGrid
}

// 音乐库内弹出的菜单统一样式：与触发按钮右缘对齐，保证落在音乐库范围内
@Composable
internal fun LibraryPopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchorWidth: Dp,
    menuWidth: Dp,
    content: @Composable MenuScope.() -> Unit
) {
    DesktopMenu(
        expanded = expanded,
        onDismiss = onDismissRequest,
        offset = DpOffset(anchorWidth - menuWidth, MenuGap),
        width = menuWidth,
        content = content
    )
}

// 排序名与当前视图图标合成一个按钮，点击弹出排序与视图菜单；showSortLabel 为 false 时只剩图标
@Composable
internal fun LibrarySortViewMenu(
    currentSortLabel: String,
    sortOptions: List<Pair<String, Boolean>>,
    onSelectSortIndex: (Int) -> Unit,
    viewMode: LibraryViewMode,
    onViewModeChange: (LibraryViewMode) -> Unit,
    showSortLabel: Boolean
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorWidth by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    Box(Modifier.onSizeChanged { anchorWidth = with(density) { it.width.toDp() } }) {
        DesktopTooltip(S.desktop.sortAndViewTooltip, side = TooltipSide.Right) {
            Row(
                Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).pointerHoverIcon(PointerIcon.Hand)
                    .clickable { expanded = true }.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = showSortLabel,
                    enter = fadeIn(uiTween(SEARCH_ANIMATION_MS)) + expandHorizontally(uiTween(SEARCH_ANIMATION_MS)),
                    exit = fadeOut(uiTween(SEARCH_ANIMATION_MS)) + shrinkHorizontally(uiTween(SEARCH_ANIMATION_MS))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(currentSortLabel, color = DesktopColors.TextGray, fontSize = 13.sp, maxLines = 1, softWrap = false)
                        Spacer(Modifier.width(6.dp))
                    }
                }
                Icon(viewModeIcon(viewMode), null, tint = DesktopColors.TextGray, modifier = Modifier.size(18.dp))
            }
        }
        LibraryPopupMenu(expanded, { expanded = false }, anchorWidth, SortMenuWidth) {
            MenuHeader(S.playlist.sortSheetTitle)
            sortOptions.forEachIndexed { index, (label, selected) ->
                MenuOption(label, selected = selected) {
                    onSelectSortIndex(index)
                    expanded = false
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = DesktopColors.SurfaceLight)
            MenuHeader(S.desktop.viewModeHeader, trailing = viewModeLabel(viewMode))
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(DesktopColors.Pane).padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                LibraryViewMode.entries.forEach { mode ->
                    ViewModeOption(mode, selected = mode == viewMode, Modifier.weight(1f)) { onViewModeChange(mode) }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
internal fun MenuHeader(text: String, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = DesktopColors.TextGray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            Text(trailing, color = DesktopColors.TextGray, fontSize = 12.sp)
        }
    }
}

@Composable
internal fun MenuOption(label: String, selected: Boolean, onClick: () -> Unit) {
    SimpleMenuItem(
        text = label,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 4.dp),
        selected = selected,
        trailing = if (selected) {
            { Icon(MelodiaIcons.Check, null, tint = DesktopColors.Accent, modifier = Modifier.size(16.dp)) }
        } else {
            null
        }
    )
}

@Composable
private fun ViewModeOption(mode: LibraryViewMode, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    DesktopTooltip(viewModeLabel(mode), modifier = modifier) {
        Box(
            Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(8.dp))
                .background(if (selected) DesktopColors.SurfaceLight else Color.Transparent)
                .pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                viewModeIcon(mode),
                viewModeLabel(mode),
                tint = if (selected) DesktopColors.Accent else DesktopColors.TextGray,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// 创建入口：“创建歌单”建云端歌单（需登录），“添加歌单”建本地歌单；纯本地模式下直接新建本地歌单
@Composable
internal fun LibraryCreateButton(
    viewModel: LibraryViewModel,
    extras: LibraryExtrasEntry,
    isLoggedIn: Boolean,
    pill: Boolean,
    localViewModel: LocalLibraryDesktopViewModel? = null
) {
    val navigator = LocalDesktopNavigator.current
    val scope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    var dialogOpen by remember { mutableStateOf(false) }
    var localDialogOpen by remember { mutableStateOf(false) }
    var anchorWidth by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val availablePlatforms = remember(isLoggedIn, navigator.isKugouEnabled, navigator.isKugouLoggedIn) {
        buildList {
            if (isLoggedIn) add(MusicPlatform.NETEASE)
            if (navigator.isKugouEnabled && navigator.isKugouLoggedIn) add(MusicPlatform.KUGOU)
        }
    }
    val onTriggerClick = {
        if (localViewModel != null) {
            localDialogOpen = true
        } else {
            menuOpen = true
        }
    }
    Box(Modifier.onSizeChanged { anchorWidth = with(density) { it.width.toDp() } }) {
        if (pill) {
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(DesktopColors.Surface)
                    .pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onTriggerClick)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(MelodiaIcons.Plus, null, tint = DesktopColors.TextPrimary, modifier = Modifier.size(18.dp))
                Text(
                    S.library.createAction,
                    color = DesktopColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        } else {
            LibraryIconButton(MelodiaIcons.Plus, if (localViewModel != null) S.desktop.createLocalPlaylistDesc else S.library.createAction, filled = true, onClick = onTriggerClick)
        }
        if (localViewModel == null) {
            LibraryPopupMenu(menuOpen, { menuOpen = false }, anchorWidth, CreateMenuWidth) {
                if (availablePlatforms.isNotEmpty()) {
                    SimpleMenuItem(
                        text = S.library.createPlaylistDesc,
                        icon = MelodiaIcons.PlaylistAdd,
                        modifier = Modifier.padding(horizontal = 4.dp),
                        onClick = {
                            menuOpen = false
                            dialogOpen = true
                        }
                    )
                }
                SimpleMenuItem(
                    text = S.desktop.addPlaylistMenu,
                    icon = MelodiaIcons.LibraryAdd,
                    modifier = Modifier.padding(horizontal = 4.dp),
                    onClick = {
                        menuOpen = false
                        localDialogOpen = true
                    }
                )
            }
        }
    }
    if (localDialogOpen) {
        AddLocalPlaylistDialog(
            onDismiss = { localDialogOpen = false },
            onCreate = { name, folder ->
                localDialogOpen = false
                if (localViewModel != null) {
                    localViewModel.createPlaylist(name, folder) { id ->
                        extras.onOpenLocal(id, name.ifBlank { folder?.name.orEmpty() })
                    }
                } else {
                    scope.launch {
                        val id = extras.local.repository.createPlaylist(name, folder)
                        extras.onOpenLocal(id, name.ifBlank { folder?.name.orEmpty() })
                    }
                }
            }
        )
    }
    if (dialogOpen) {
        CreatePlaylistDialog(
            onDismiss = { dialogOpen = false },
            onCreate = { name, isPrivate ->
                dialogOpen = false
                val target = availablePlatforms.firstOrNull() ?: MusicPlatform.NETEASE
                viewModel.createPlaylistForPlatform(target, name, isPrivate) { entityId, playlistName ->
                    navigator.openPlaylistEntity(entityId, playlistName, false)
                }
            },
            onEmptyName = { navigator.showMessage(EMPTY_NAME_MESSAGE) },
            availablePlatforms = availablePlatforms,
            onCreateForPlatform = { name, isPrivate, platform ->
                dialogOpen = false
                viewModel.createPlaylistForPlatform(platform, name, isPrivate) { entityId, playlistName ->
                    navigator.openPlaylistEntity(entityId, playlistName, false)
                }
            }
        )
    }
}

@Composable
internal fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, isPrivate: Boolean) -> Unit,
    onEmptyName: () -> Unit,
    // 仅创建后顺带加歌的入口不支持隐私选项
    showPrivacy: Boolean = true,
    availablePlatforms: List<MusicPlatform> = emptyList(),
    onCreateForPlatform: ((name: String, isPrivate: Boolean, platform: MusicPlatform) -> Unit)? = null
) {
    val defaultPrivate = LocalDesktopNavigator.current.defaultPlaylistPrivate
    var name by remember { mutableStateOf("") }
    var isPrivate by remember(defaultPrivate) { mutableStateOf(defaultPrivate) }
    var selectedPlatform by remember(availablePlatforms) {
        mutableStateOf(availablePlatforms.firstOrNull() ?: MusicPlatform.NETEASE)
    }
    val effectiveShowPrivacy = showPrivacy && selectedPlatform == MusicPlatform.NETEASE
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    val submit = {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            onEmptyName()
        } else if (onCreateForPlatform != null) {
            onCreateForPlatform(trimmed, effectiveShowPrivacy && isPrivate, selectedPlatform)
        } else {
            onCreate(trimmed, effectiveShowPrivacy && isPrivate)
        }
    }
    DesktopDialog(
        title = S.library.newPlaylistTitle,
        onDismiss = onDismiss,
        width = 360.dp,
        actions = {
            DialogButton(S.common.cancel, onDismiss)
            DialogButton(S.library.createAction, submit, primary = true)
        }
    ) {
        if (availablePlatforms.size > 1) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(10.dp))
                    .background(DesktopColors.Pane).padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                availablePlatforms.forEach { platform ->
                    val selected = platform == selectedPlatform
                    val label = if (platform == MusicPlatform.KUGOU) S.desktop.accountKugouGroup else S.desktop.accountNeteaseGroup
                    Box(
                        Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (selected) DesktopColors.SurfaceLight else Color.Transparent)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { selectedPlatform = platform },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (selected) DesktopColors.TextPrimary else DesktopColors.TextGray,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
        DialogTextField(
            value = name,
            onValueChange = { name = it.take(PLAYLIST_NAME_MAX_LENGTH) },
            placeholder = S.library.playlistNameLabel,
            focusRequester = focusRequester,
            onEnter = submit
        )
        if (effectiveShowPrivacy) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(S.desktop.setPrivatePlaylistTitle, color = DesktopColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(S.desktop.setPrivatePlaylistSubtitle, color = DesktopColors.TextGray, fontSize = 11.sp)
                }
                SettingSwitch(isPrivate) { isPrivate = it }
            }
        }
    }
}
