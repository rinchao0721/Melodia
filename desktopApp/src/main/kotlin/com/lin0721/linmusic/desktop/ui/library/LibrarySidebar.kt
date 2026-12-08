package com.lin0721.linmusic.desktop.ui.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.util.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.desktop.data.LibraryMode
import com.lin0721.linmusic.desktop.data.LibraryViewMode
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DesktopMenu
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.DesktopTooltip
import com.lin0721.linmusic.desktop.ui.components.DownloadQualitySubMenu
import com.lin0721.linmusic.desktop.ui.components.HoverReveal
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.LocalUiMotion
import com.lin0721.linmusic.desktop.ui.components.MenuDivider
import com.lin0721.linmusic.desktop.ui.components.MenuItem
import com.lin0721.linmusic.desktop.ui.components.TooltipSide
import com.lin0721.linmusic.desktop.ui.components.trackTextInputFocus
import com.lin0721.linmusic.desktop.ui.components.uiTween
import com.lin0721.linmusic.desktop.ui.local.LocalLibraryDesktopViewModel
import com.lin0721.linmusic.desktop.ui.local.LocalLibraryFilter
import com.lin0721.linmusic.desktop.ui.local.LocalLibrarySortOrder
import com.lin0721.linmusic.desktop.ui.local.RemoveLocalPlaylistDialog
import com.lin0721.linmusic.desktop.ui.local.RenameLocalPlaylistDialog
import com.lin0721.linmusic.desktop.ui.playlist.EditPlaylistDialog
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.desktop.ui.track.LocalCurrentAccountPlatform
import com.lin0721.linmusic.desktop.ui.track.DangerColor
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.library.ui.KUGOU_RECENT_PLAYLIST_ID
import com.lin0721.linmusic.feature.library.ui.LibraryFilter
import com.lin0721.linmusic.feature.library.ui.LibraryItem
import com.lin0721.linmusic.feature.library.ui.LibraryItemType
import com.lin0721.linmusic.feature.library.ui.LibrarySortOrder
import com.lin0721.linmusic.feature.library.ui.LibraryUiState
import com.lin0721.linmusic.feature.library.ui.LibraryViewModel
import com.lin0721.linmusic.desktop.ui.components.copyTextToClipboard
import com.lin0721.linmusic.core.ui.icons.CloseFullscreen
import com.lin0721.linmusic.core.ui.icons.OpenInFull
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Close
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Edit
import com.lin0721.linmusic.core.ui.icons.Link
import com.lin0721.linmusic.core.ui.icons.PushPin
import com.lin0721.linmusic.core.ui.icons.SidebarCollapse

private const val VIEW_SWITCH_MS = 150
private val SearchHeight = FilterChipDefaults.Height
private val ShadowHeight = 8.dp
// 网格单元内边距：越小封面越大
private val LargeCardInset = 6.dp
private val SmallTileInset = 2.dp
private const val LargeGridMinColumns = 2
private const val SmallGridMinColumns = 3
// 网格封面随栏宽连续变化，固定请求尺寸，避免拖动时每帧换缩略图地址而反复加载
private val GridCoverRequestSize = 320.dp

private val LibraryFilters: List<Pair<LibraryFilter, String>>
    get() = listOf(
        LibraryFilter.PLAYLIST to AppI18n.current.library.typePlaylist,
        LibraryFilter.ALBUM to AppI18n.current.library.typeAlbum,
        LibraryFilter.ARTIST to AppI18n.current.playlist.sortKeyArtist
    )

internal val LocalPureLocalMode = staticCompositionLocalOf { false }

internal data class LibraryFilterChipItem(
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit
)

// 默认态：标题栏 + 筛选 + 工具行 + 列表/网格
@Composable
fun LibrarySidebar(
    viewModel: LibraryViewModel,
    isLoggedIn: Boolean,
    onLoginClick: () -> Unit,
    onItemClick: (LibraryItem) -> Unit,
    onModeChange: (LibraryMode) -> Unit,
    viewMode: LibraryViewMode,
    onViewModeChange: (LibraryViewMode) -> Unit,
    onFilterToggle: (LibraryFilter) -> Unit,
    onSortOrderChange: (LibrarySortOrder) -> Unit,
    extras: LibraryExtrasEntry,
    shortcutsState: LibraryShortcutsState,
    modifier: Modifier = Modifier,
    localViewModel: LocalLibraryDesktopViewModel? = null,
    footer: @Composable () -> Unit = {}
) {
    val paneHover = remember { MutableInteractionSource() }
    val paneHovered by paneHover.collectIsHoveredAsState()
    CompositionLocalProvider(LocalPureLocalMode provides (localViewModel != null)) {
        Column(modifier.fillMaxSize().hoverable(paneHover).padding(top = 12.dp)) {
            val headerRow: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LibraryTitleToggle(
                        baseIcon = null,
                        hoverIcon = MelodiaIcons.SidebarCollapse,
                        hint = S.desktop.collapseLibraryDesc,
                        showTitle = true,
                        iconRevealed = paneHovered,
                        onTitleClick = { if (localViewModel != null) localViewModel.rescan() else viewModel.loadLibraryData(force = true) }
                    ) { onModeChange(LibraryMode.RAIL) }
                    if (localViewModel == null) {
                        LibraryShortcutRow(shortcutsState, Modifier.weight(1f))
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    LibraryCreateButton(viewModel, extras, isLoggedIn, pill = false, localViewModel = localViewModel)
                    Spacer(Modifier.width(4.dp))
                    LibraryIconButton(MelodiaIcons.OpenInFull, S.desktop.expandLibraryDesc) { onModeChange(LibraryMode.EXPANDED) }
                }
            }
            if (localViewModel == null) {
                LibraryShortcutsContextBox(shortcutsState) { headerRow() }
            } else {
                headerRow()
            }
            Column(Modifier.weight(1f)) {
                LibraryBody(
                    viewModel = viewModel,
                    isLoggedIn = isLoggedIn,
                    onLoginClick = onLoginClick,
                    onItemClick = onItemClick,
                    viewMode = viewMode,
                    onViewModeChange = onViewModeChange,
                    onFilterToggle = onFilterToggle,
                    onSortOrderChange = onSortOrderChange,
                    extras = extras,
                    localViewModel = localViewModel,
                    wideSearch = false,
                    edgePadding = 16.dp,
                    cardMinWidth = 128.dp,
                    smallTileMinWidth = 88.dp
                )
            }
            footer()
        }
    }
}

// 展开态：标题、快捷入口、创建按钮、收回，其余与默认态共用
@Composable
fun LibraryExpanded(
    viewModel: LibraryViewModel,
    isLoggedIn: Boolean,
    onLoginClick: () -> Unit,
    onItemClick: (LibraryItem) -> Unit,
    onModeChange: (LibraryMode) -> Unit,
    viewMode: LibraryViewMode,
    onViewModeChange: (LibraryViewMode) -> Unit,
    onFilterToggle: (LibraryFilter) -> Unit,
    onSortOrderChange: (LibrarySortOrder) -> Unit,
    extras: LibraryExtrasEntry,
    shortcutsState: LibraryShortcutsState,
    modifier: Modifier = Modifier,
    localViewModel: LocalLibraryDesktopViewModel? = null
) {
    CompositionLocalProvider(LocalPureLocalMode provides (localViewModel != null)) {
        Column(modifier.fillMaxSize().padding(top = 16.dp)) {
            val headerRow: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    DesktopTooltip(S.desktop.refreshLibraryDesc, side = TooltipSide.Bottom) {
                        Text(
                            S.library.libraryTitle,
                            color = DesktopColors.TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { if (localViewModel != null) localViewModel.rescan() else viewModel.loadLibraryData(force = true) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    if (localViewModel == null) {
                        LibraryShortcutRow(shortcutsState, Modifier.weight(1f))
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    LibraryCreateButton(viewModel, extras, isLoggedIn, pill = true, localViewModel = localViewModel)
                    Spacer(Modifier.width(8.dp))
                    LibraryIconButton(MelodiaIcons.CloseFullscreen, S.desktop.restoreLibraryDesc) { onModeChange(LibraryMode.DEFAULT) }
                }
            }
            if (localViewModel == null) {
                LibraryShortcutsContextBox(shortcutsState) { headerRow() }
            } else {
                headerRow()
            }
            LibraryBody(
                viewModel = viewModel,
                isLoggedIn = isLoggedIn,
                onLoginClick = onLoginClick,
                onItemClick = onItemClick,
                viewMode = viewMode,
                onViewModeChange = onViewModeChange,
                onFilterToggle = onFilterToggle,
                onSortOrderChange = onSortOrderChange,
                extras = extras,
                localViewModel = localViewModel,
                onCollapseExpanded = { onModeChange(LibraryMode.DEFAULT) },
                wideSearch = true,
                edgePadding = 24.dp,
                cardMinWidth = 190.dp,
                smallTileMinWidth = 120.dp
            )
        }
    }
}

@Composable
private fun LibraryBody(
    viewModel: LibraryViewModel,
    isLoggedIn: Boolean,
    onLoginClick: () -> Unit,
    onItemClick: (LibraryItem) -> Unit,
    viewMode: LibraryViewMode,
    onViewModeChange: (LibraryViewMode) -> Unit,
    onFilterToggle: (LibraryFilter) -> Unit,
    onSortOrderChange: (LibrarySortOrder) -> Unit,
    extras: LibraryExtrasEntry,
    localViewModel: LocalLibraryDesktopViewModel?,
    onCollapseExpanded: () -> Unit = {},
    wideSearch: Boolean,
    edgePadding: Dp,
    cardMinWidth: Dp,
    smallTileMinWidth: Dp
) {
    val navigator = LocalDesktopNavigator.current
    val isLocalMode = localViewModel != null
    val hasCloudAccount = isLoggedIn || navigator.hasCloudAccount
    // 在线模式下未登录任一云端账号时，提示登录并仅列表展示本地歌单
    if (!isLocalMode && !hasCloudAccount) {
        LoginPrompt(onLoginClick)
        LibraryItems(
            viewModel = viewModel,
            extras = extras,
            isLoggedIn = isLoggedIn,
            hasCloudAccount = hasCloudAccount,
            localViewModel = null,
            onCollapseExpanded = onCollapseExpanded,
            onItemClick = onItemClick,
            edgePadding = edgePadding,
            cardMinWidth = cardMinWidth,
            smallTileMinWidth = smallTileMinWidth,
            viewMode = LibraryViewMode.LIST
        )
        return
    }

    val onlineFilter by viewModel.selectedFilter.collectAsState()
    val onlineQuery by viewModel.searchQuery.collectAsState()
    val onlineSort by viewModel.sortOrder.collectAsState()

    val filterChips: List<LibraryFilterChipItem>
    val query: String
    val onQueryChange: (String) -> Unit
    val currentSortLabel: String
    val sortOptions: List<Pair<String, Boolean>>
    val onSelectSortIndex: (Int) -> Unit

    if (localViewModel != null) {
        val localFilter by localViewModel.sidebarFilter.collectAsState()
        val localQuery by localViewModel.sidebarQuery.collectAsState()
        val localSort by localViewModel.sidebarSortOrder.collectAsState()
        filterChips = LocalLibraryFilter.entries.map { f ->
            LibraryFilterChipItem(f.label, localFilter == f) { localViewModel.toggleSidebarFilter(f) }
        }
        query = localQuery
        onQueryChange = localViewModel::updateSidebarQuery
        currentSortLabel = localSort.label
        sortOptions = LocalLibrarySortOrder.entries.map { it.label to (it == localSort) }
        onSelectSortIndex = { idx -> LocalLibrarySortOrder.entries.getOrNull(idx)?.let(localViewModel::setSidebarSortOrder) }
    } else {
        filterChips = buildList {
            LibraryFilters.forEach { (filter, label) ->
                add(LibraryFilterChipItem(label, extras.selected == null && onlineFilter == filter) { onFilterToggle(filter) })
            }
            add(LibraryFilterChipItem(LOCAL_FILTER_LABEL, extras.selected == LibraryExtraFilter.LOCAL) {
                extras.onToggle(LibraryExtraFilter.LOCAL)
            })
            add(LibraryFilterChipItem(CLOUD_FILTER_LABEL, extras.selected == LibraryExtraFilter.CLOUD) {
                extras.onToggle(LibraryExtraFilter.CLOUD)
            })
        }
        query = onlineQuery
        onQueryChange = viewModel::updateSearchQuery
        currentSortLabel = sortLabel(onlineSort)
        sortOptions = LibrarySortOrder.entries.map { sortLabel(it) to (it == onlineSort) }
        onSelectSortIndex = { idx -> LibrarySortOrder.entries.getOrNull(idx)?.let(onSortOrderChange) }
    }

    if (wideSearch) {
        // 宽版：筛选标签、搜索框、排序与视图切换同一行
        Row(
            Modifier.fillMaxWidth().padding(start = edgePadding, end = edgePadding, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LibraryFilterChips(filterChips)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.width(260.dp).height(SearchHeight).clip(RoundedCornerShape(16.dp)).background(DesktopColors.Surface)
            ) {
                LibrarySearchInput(
                    query = query,
                    startPadding = 10.dp,
                    showClear = query.isNotEmpty(),
                    onQueryChange = onQueryChange,
                    onClear = { onQueryChange("") }
                )
            }
            Spacer(Modifier.width(12.dp))
            LibrarySortViewMenu(currentSortLabel, sortOptions, onSelectSortIndex, viewMode, onViewModeChange, showSortLabel = true)
        }
    } else {
        Box(Modifier.padding(start = edgePadding, end = edgePadding, top = 12.dp)) { LibraryFilterChips(filterChips) }
        LibraryCompactToolbar(
            query = query,
            onQueryChange = onQueryChange,
            currentSortLabel = currentSortLabel,
            sortOptions = sortOptions,
            onSelectSortIndex = onSelectSortIndex,
            edgePadding = edgePadding,
            viewMode = viewMode,
            onViewModeChange = onViewModeChange
        )
    }
    LibraryItems(
        viewModel = viewModel,
        extras = extras,
        isLoggedIn = isLoggedIn,
        hasCloudAccount = hasCloudAccount,
        localViewModel = localViewModel,
        onCollapseExpanded = onCollapseExpanded,
        onItemClick = onItemClick,
        edgePadding = edgePadding,
        cardMinWidth = cardMinWidth,
        smallTileMinWidth = smallTileMinWidth,
        viewMode = viewMode
    )
}

// 窄版工具行：搜索图标点击后展开成输入框（排序标签让位），清空或失焦且无内容时收回
@Composable
private fun LibraryCompactToolbar(
    query: String,
    onQueryChange: (String) -> Unit,
    currentSortLabel: String,
    sortOptions: List<Pair<String, Boolean>>,
    onSelectSortIndex: (Int) -> Unit,
    edgePadding: Dp,
    viewMode: LibraryViewMode,
    onViewModeChange: (LibraryViewMode) -> Unit
) {
    var searching by remember { mutableStateOf(query.isNotBlank()) }
    var focusedOnce by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(searching) {
        if (searching) runCatching { focusRequester.requestFocus() } else focusedOnce = false
    }
    val expandFraction by animateFloatAsState(
        if (searching) 1f else 0f,
        uiTween(SEARCH_ANIMATION_MS, easing = FastOutSlowInEasing),
        label = "librarySearchExpand"
    )
    val background by animateColorAsState(
        if (searching) DesktopColors.Surface else DesktopColors.Surface.copy(alpha = 0f),
        uiTween(SEARCH_ANIMATION_MS),
        label = "librarySearchBackground"
    )
    // 折叠与展开态均在布局阶段按比例计算宽度，避免缩放侧栏时重组工具行
    Row(
        Modifier.fillMaxWidth().padding(start = edgePadding, end = edgePadding, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) {
            Box(
                Modifier
                    .height(SearchHeight)
                    .layout { measurable, constraints ->
                        val collapsedPx = SearchHeight.roundToPx()
                        val expandedPx = constraints.maxWidth.coerceAtLeast(collapsedPx)
                        val widthPx = lerp(collapsedPx, expandedPx, expandFraction)
                        val placeable = measurable.measure(constraints.copy(minWidth = widthPx, maxWidth = widthPx))
                        layout(widthPx, placeable.height) { placeable.placeRelative(0, 0) }
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(background)
                    .then(
                        if (searching) Modifier else Modifier.pointerHoverIcon(PointerIcon.Hand).clickable { searching = true }
                    )
            ) {
                if (searching) {
                    LibrarySearchInput(
                        query = query,
                        startPadding = 7.dp,
                        showClear = true,
                        onQueryChange = onQueryChange,
                        onClear = {
                            onQueryChange("")
                            searching = false
                        },
                        focusRequester = focusRequester,
                        onFocusChange = { focused ->
                            if (focused) focusedOnce = true else if (focusedOnce && query.isEmpty()) searching = false
                        }
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(MelodiaIcons.Search, S.common.search, tint = DesktopColors.TextGray, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        LibrarySortViewMenu(currentSortLabel, sortOptions, onSelectSortIndex, viewMode, onViewModeChange, showSortLabel = !searching)
    }
}

// 输入框内容：图标、输入、清除；外层的宽度与底色由调用方决定。Esc 等同点击清除
@Composable
internal fun LibrarySearchInput(
    query: String,
    startPadding: Dp,
    showClear: Boolean,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onFocusChange: (Boolean) -> Unit = {},
    placeholder: String = S.desktop.librarySearchPlaceholder
) {
    Row(modifier.fillMaxSize().padding(start = startPadding), verticalAlignment = Alignment.CenterVertically) {
        Icon(MelodiaIcons.Search, null, tint = DesktopColors.TextGray, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(placeholder, color = DesktopColors.TextGray, fontSize = 13.sp, maxLines = 1, softWrap = false)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = DesktopColors.TextPrimary, fontSize = 13.sp),
                cursorBrush = SolidColor(DesktopColors.TextPrimary),
                modifier = Modifier.fillMaxWidth()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .trackTextInputFocus()
                    .onFocusChanged { onFocusChange(it.isFocused) }
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                            onClear()
                            true
                        } else {
                            false
                        }
                    }
            )
        }
        if (showClear) {
            Icon(
                MelodiaIcons.Close,
                S.desktop.clearSearchDesc,
                tint = DesktopColors.TextGray,
                modifier = Modifier.padding(horizontal = 8.dp).size(16.dp).pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onClear)
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LibraryFilterChips(chips: List<LibraryFilterChipItem>) {
    val scrollState = rememberScrollState()
    val wheelStepPx = with(LocalDensity.current) { CHIP_WHEEL_STEP.toPx() }
    // 窄栏放不下全部胶囊时可横向滚动，竖向滚轮也换算成横向
    Row(
        Modifier
            .onPointerEvent(PointerEventType.Scroll) { event ->
                val change = event.changes.firstOrNull() ?: return@onPointerEvent
                val delta = change.scrollDelta.let { if (it.x != 0f) it.x else it.y }
                if (delta != 0f && scrollState.maxValue > 0 && scrollState.dispatchRawDelta(delta * wheelStepPx) != 0f) {
                    change.consume()
                }
            }
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        chips.forEach { chip ->
            LibraryFilterChip(chip.label, selected = chip.selected, onClick = chip.onClick)
        }
    }
}

private val CHIP_WHEEL_STEP = 48.dp

@Composable
private fun LibraryFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 13.sp, maxLines = 1, softWrap = false) },
        shape = RoundedCornerShape(16.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = DesktopColors.Surface,
            labelColor = DesktopColors.TextPrimary,
            selectedContainerColor = DesktopColors.TextPrimary,
            selectedLabelColor = DesktopColors.Pane
        ),
        border = null
    )
}

@Composable
private fun LibraryItems(
    viewModel: LibraryViewModel,
    extras: LibraryExtrasEntry,
    isLoggedIn: Boolean,
    hasCloudAccount: Boolean,
    localViewModel: LocalLibraryDesktopViewModel?,
    onCollapseExpanded: () -> Unit,
    onItemClick: (LibraryItem) -> Unit,
    edgePadding: Dp,
    cardMinWidth: Dp,
    smallTileMinWidth: Dp,
    viewMode: LibraryViewMode
) {
    val navigator = LocalDesktopNavigator.current
    val isLocalMode = localViewModel != null
    val uiState by viewModel.uiState.collectAsState()
    val query by if (localViewModel != null) localViewModel.sidebarQuery.collectAsState() else viewModel.searchQuery.collectAsState()
    val displayItems = if (localViewModel != null) {
        rememberLocalLibraryDisplayItems(localViewModel, extras)
    } else {
        rememberLibraryDisplayItems(viewModel, extras, isLoggedIn, hasCloudAccount)
    }
    val handlers = rememberLibraryItemHandlers(viewModel, extras, localViewModel)
    val openItem: (LibraryItem) -> Unit = { item ->
        if (localViewModel != null) {
            openLocalModeItem(item, localViewModel, navigator, onCollapseExpanded)
        } else {
            extras.open(item, onItemClick)
        }
    }

    Box(Modifier.fillMaxSize()) {
        val state = uiState
        when {
            !isLocalMode && displayItems == null && state is LibraryUiState.Error -> CenteredBox {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.message, color = DesktopColors.TextGray, fontSize = 13.sp)
                    TextButton(onClick = { viewModel.loadLibraryData() }) {
                        Text(S.common.retry, color = DesktopColors.TextPrimary)
                    }
                }
            }
            displayItems == null -> CenteredBox { CircularProgressIndicator(color = DesktopColors.Accent) }
            !isLocalMode && extras.selected == LibraryExtraFilter.CLOUD && !isLoggedIn -> CenteredBox {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(S.desktop.cloudLoginPrompt, color = DesktopColors.TextGray, fontSize = 13.sp)
                    TextButton(onClick = LocalDesktopNavigator.current.openLogin) {
                        Text(S.auth.loginTitle, color = DesktopColors.TextPrimary)
                    }
                }
            }
            displayItems.isEmpty() && query.isNotBlank() -> CenteredBox {
                Text(S.desktop.noContentForQueryText(query), color = DesktopColors.TextGray, fontSize = 13.sp)
            }
            else -> {
                val coverTransition = LocalLibraryCoverTransition.current
                val motion = LocalUiMotion.current
                AnimatedContent(
                    targetState = viewMode,
                    transitionSpec = {
                        motion.transform(
                            fadeIn(tween(COVER_TRANSITION_MS)) togetherWith fadeOut(tween(COVER_TRANSITION_MS)) using null
                        )
                    },
                    label = "libraryView"
                ) { mode ->
                    CompositionLocalProvider(LocalLibraryCoverTransition provides coverTransition?.nested(this)) {
                        when (mode) {
                            LibraryViewMode.COMPACT_LIST -> LibraryList(displayItems, openItem, viewModel, handlers, compact = true)
                            LibraryViewMode.LIST -> LibraryList(displayItems, openItem, viewModel, handlers, compact = false)
                            LibraryViewMode.SMALL_GRID -> LibraryGrid(displayItems, openItem, viewModel, handlers, edgePadding, smallTileMinWidth, small = true)
                            LibraryViewMode.LARGE_GRID -> LibraryGrid(displayItems, openItem, viewModel, handlers, edgePadding, cardMinWidth, small = false)
                        }
                    }
                }
            }
        }
    }
}

// 条目右键菜单需要的回调；对话框由这里统一承载，默认态与收起态共用
@Immutable
internal class LibraryItemHandlers(
    val extras: LibraryExtrasEntry,
    val localViewModel: LocalLibraryDesktopViewModel? = null,
    val onEdit: (LibraryItem) -> Unit,
    val onDelete: (LibraryItem) -> Unit,
    val onRenameLocal: (LibraryItem) -> Unit,
    val onRemoveLocal: (LibraryItem) -> Unit
)

@Composable
internal fun rememberLibraryItemHandlers(
    viewModel: LibraryViewModel,
    extras: LibraryExtrasEntry,
    localViewModel: LocalLibraryDesktopViewModel? = null
): LibraryItemHandlers {
    var editingItem by remember { mutableStateOf<LibraryItem?>(null) }
    var deletingItem by remember { mutableStateOf<LibraryItem?>(null) }
    var renamingLocal by remember { mutableStateOf<LibraryItem?>(null) }
    var removingLocal by remember { mutableStateOf<LibraryItem?>(null) }
    var isSavingEdit by remember { mutableStateOf(false) }

    editingItem?.let { item ->
        val entityId = item.entityId.ifBlank { item.id }
        if (entityId != KUGOU_RECENT_PLAYLIST_ID && (entityId.toLongOrNull() != null || entityId.contains(':'))) {
            EditPlaylistDialog(
                initialName = item.title,
                initialDescription = "",
                coverUrl = item.coverUrl,
                isSaving = isSavingEdit,
                onDismiss = { editingItem = null },
                onConfirm = { name, desc, coverBytes ->
                    isSavingEdit = true
                    viewModel.updatePlaylistInfoByEntity(entityId, item.title, name, null, desc, coverBytes) { success ->
                        isSavingEdit = false
                        if (success) editingItem = null
                    }
                }
            )
        }
    }

    deletingItem?.let { item ->
        val entityId = item.entityId.ifBlank { item.id }
        if (entityId != KUGOU_RECENT_PLAYLIST_ID) {
            DesktopDialog(
                title = S.library.deletePlaylistTitle,
                onDismiss = { deletingItem = null },
                actions = {
                    DialogButton(S.common.cancel, { deletingItem = null })
                    DialogButton(
                        S.common.delete,
                        {
                            viewModel.deleteLibraryPlaylist(item)
                            deletingItem = null
                        },
                        danger = true
                    )
                }
            ) {
                Text(S.desktop.deletePlaylistConfirmMessage(item.title), color = DesktopColors.TextGray, fontSize = 13.sp)
            }
        }
    }

    renamingLocal?.let { item ->
        val id = item.localPlaylistId()
        if (id != null) {
            RenameLocalPlaylistDialog(item.title, onDismiss = { renamingLocal = null }) { name ->
                extras.local.repository.rename(id, name)
                renamingLocal = null
            }
        }
    }

    removingLocal?.let { item ->
        val id = item.localPlaylistId()
        if (id != null) {
            RemoveLocalPlaylistDialog(item.title, onDismiss = { removingLocal = null }) {
                extras.local.repository.removePlaylist(id)
                removingLocal = null
            }
        }
    }

    return remember(viewModel, extras, localViewModel) {
        LibraryItemHandlers(
            extras = extras,
            localViewModel = localViewModel,
            onEdit = { editingItem = it },
            onDelete = { item ->
                if (item.isOwnedByMe && item.type == LibraryItemType.PLAYLIST) {
                    deletingItem = item
                } else {
                    viewModel.unsubscribeLibraryItem(item)
                }
            },
            onRenameLocal = { renamingLocal = it },
            onRemoveLocal = { removingLocal = it }
        )
    }
}

// 与移动端一致的吸顶边缘弥散阴影，仅在列表已向下滚动时显示
@Composable
internal fun BoxScope.ListTopShadow(visible: Boolean) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, uiTween(VIEW_SWITCH_MS), label = "listTopShadow")
    // 浅色底上阴影需要淡很多
    val strength = if (DesktopColors.IsDark) 1f else 0.18f
    val shadow = DesktopColors.ShadowSpot
    Box(
        Modifier.fillMaxWidth().height(ShadowHeight).align(Alignment.TopCenter).graphicsLayer { this.alpha = alpha }
            .background(
                Brush.verticalGradient(
                    listOf(shadow.copy(alpha = 0.85f * strength), shadow.copy(alpha = 0.35f * strength), shadow.copy(alpha = 0f))
                )
            )
    )
}

internal val LazyListState.isScrolled: Boolean get() = firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0

internal val LazyGridState.isScrolled: Boolean get() = firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0

@Composable
private fun LibraryList(
    items: List<LibraryItem>,
    onItemClick: (LibraryItem) -> Unit,
    viewModel: LibraryViewModel,
    handlers: LibraryItemHandlers,
    compact: Boolean
) {
    val listState = rememberAnchoredListState(items)
    val scrolled by remember { derivedStateOf { listState.isScrolled } }
    Box(Modifier.fillMaxSize()) {
        HoverScrollbarBox(listState) {
            LazyColumn(Modifier.fillMaxSize(), state = listState) {
                items(items, key = { it.id }) { item ->
                    LibraryContextMenuBox(item, viewModel, handlers) {
                        if (compact) LibraryCompactRow(item) { onItemClick(item) } else LibraryRow(item) { onItemClick(item) }
                    }
                }
            }
        }
        ListTopShadow(scrolled)
    }
}

@Composable
private fun LibraryGrid(
    items: List<LibraryItem>,
    onItemClick: (LibraryItem) -> Unit,
    viewModel: LibraryViewModel,
    handlers: LibraryItemHandlers,
    edgePadding: Dp,
    cardMinWidth: Dp,
    small: Boolean
) {
    val gridState = rememberAnchoredGridState(items)
    val scrolled by remember { derivedStateOf { gridState.isScrolled } }
    Box(Modifier.fillMaxSize()) {
        HoverScrollbarBox(gridState) {
            LookaheadScope {
                CompositionLocalProvider(LocalLibraryGridLookahead provides this) {
                    val reflow = isGridReflowEnabled()
                    LazyVerticalGrid(
                        columns = AdaptiveAtLeast(cardMinWidth, if (small) SmallGridMinColumns else LargeGridMinColumns),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = edgePadding - if (small) SmallTileInset else LargeCardInset, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(items, key = { it.id }) { item ->
                            // 位移挂在格子上、尺寸挂在内层：animateBounds 不跟随父级位移，滚动不会被当成重排
                            Box(if (reflow) Modifier.animateItem(placementSpec = GridReflowPlacementSpec) else Modifier) {
                                Box(Modifier.libraryGridReflow()) {
                                    LibraryContextMenuBox(item, viewModel, handlers) {
                                        if (small) LibraryCoverTile(item) { onItemClick(item) } else LibraryCard(item) { onItemClick(item) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        ListTopShadow(scrolled)
    }
}

private fun copyLibraryItemLink(item: LibraryItem): Boolean {
    val id = item.id.toLongOrNull() ?: return false
    val path = when (item.type) {
        LibraryItemType.PLAYLIST -> "playlist"
        LibraryItemType.ALBUM -> "album"
        LibraryItemType.ARTIST -> "artist"
    }
    return copyTextToClipboard("https://music.163.com/$path?id=$id")
}

@Composable
private fun LibraryItemMenu(
    expanded: Boolean,
    offset: DpOffset,
    item: LibraryItem,
    viewModel: LibraryViewModel,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val navigator = LocalDesktopNavigator.current
    val isKugouRecent = item.entityId == KUGOU_RECENT_PLAYLIST_ID || item.id == KUGOU_RECENT_PLAYLIST_ID
    val isNetease = item.platform == MusicPlatform.NETEASE
    DesktopMenu(expanded = expanded, onDismiss = onDismiss, offset = offset) {
        MenuItem(S.playlist.playDesc, icon = MelodiaIcons.Play, onClick = {
            onDismiss()
            viewModel.playLibraryItem(item)
        })
        MenuItem(S.desktop.playAllNextAction, icon = MelodiaIcons.Queue, onClick = {
            onDismiss()
            viewModel.addLibraryItemToPlayNext(item)
        })
        if (item.type != LibraryItemType.ARTIST && isNetease && !isKugouRecent) {
            DownloadQualitySubMenu(
                onDismissParent = onDismiss,
                onSelectQuality = { level -> viewModel.downloadLibraryItem(item, level) }
            )
        }
        if (item.isOwnedByMe && !item.isLikedSongs && !isKugouRecent && item.type == LibraryItemType.PLAYLIST) {
            MenuItem(S.playlist.editPlaylistInfoTitle, icon = MelodiaIcons.Edit, onClick = {
                onDismiss()
                onEdit()
            })
        }
        MenuItem(
            if (item.isPinned) S.library.unpinAction else S.desktop.pinPlaylistAction,
            icon = MelodiaIcons.PushPin,
            onClick = {
                onDismiss()
                viewModel.togglePin(item.id)
            }
        )
        if (isNetease && item.id.toLongOrNull() != null) {
            MenuItem(
                when (item.type) {
                    LibraryItemType.PLAYLIST -> S.desktop.copyPlaylistLink
                    LibraryItemType.ALBUM -> S.desktop.copyAlbumLink
                    LibraryItemType.ARTIST -> S.desktop.copyArtistLink
                },
                icon = MelodiaIcons.Link,
                onClick = {
                    onDismiss()
                    val ok = copyLibraryItemLink(item)
                    navigator.showMessage(if (ok) AppI18n.current.player.share.linkCopiedToast else AppI18n.current.desktop.copyFailedToast)
                }
            )
        }
        if (!item.isLikedSongs && !isKugouRecent && (isNetease || item.type != LibraryItemType.ALBUM)) {
            MenuDivider()
            val isOwned = item.isOwnedByMe && item.type == LibraryItemType.PLAYLIST
            MenuItem(
                if (isOwned) S.library.deletePlaylistTitle else S.desktop.removeFromLibraryAction,
                icon = MelodiaIcons.Delete,
                danger = true,
                onClick = {
                    onDismiss()
                    onDelete()
                }
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun LibraryContextMenuBox(
    item: LibraryItem,
    viewModel: LibraryViewModel,
    handlers: LibraryItemHandlers,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    var contextMenuOffset by remember { mutableStateOf<DpOffset?>(null) }
    var heightPx by remember { mutableIntStateOf(0) }

    Box(
        modifier
            .onSizeChanged { heightPx = it.height }
            .onPointerEvent(PointerEventType.Press) { event ->
                if (event.buttons.isSecondaryPressed) {
                    val pos = event.changes.firstOrNull()?.position ?: return@onPointerEvent
                    contextMenuOffset = with(density) {
                        DpOffset(pos.x.toDp(), (pos.y - heightPx).toDp())
                    }
                }
            }
    ) {
        content()
        if (contextMenuOffset != null) {
            if (item.isCloud) {
                val cloudState by handlers.extras.cloud.library.state.collectAsState()
                CloudLibraryItemMenu(
                    expanded = true,
                    offset = contextMenuOffset ?: DpOffset.Zero,
                    cloud = handlers.extras.cloud,
                    state = cloudState,
                    onDismiss = { contextMenuOffset = null }
                )
            } else if (item.isLocal) {
                LocalLibraryItemMenu(
                    expanded = true,
                    offset = contextMenuOffset ?: DpOffset.Zero,
                    item = item,
                    extras = handlers.extras,
                    onRename = { handlers.onRenameLocal(item) },
                    onRemove = { handlers.onRemoveLocal(item) },
                    onDismiss = { contextMenuOffset = null },
                    isPureLocalMode = LocalPureLocalMode.current
                )
            } else if (item.isLocalCollection && handlers.localViewModel != null) {
                LocalCollectionItemMenu(
                    expanded = true,
                    offset = contextMenuOffset ?: DpOffset.Zero,
                    item = item,
                    localVm = handlers.localViewModel,
                    onDismiss = { contextMenuOffset = null }
                )
            } else {
                LibraryItemMenu(
                    expanded = true,
                    offset = contextMenuOffset ?: DpOffset.Zero,
                    item = item,
                    viewModel = viewModel,
                    onEdit = { handlers.onEdit(item) },
                    onDelete = { handlers.onDelete(item) },
                    onDismiss = { contextMenuOffset = null }
                )
            }
        }
    }
}

@Composable
private fun LibraryRow(item: LibraryItem, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp).clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(
            item.coverUrl,
            48.dp,
            modifier = Modifier.libraryCoverElement(item.id),
            shape = coverShape(item),
            overlayLikedHeart = item.overlayLikedHeart
        )
        Column(Modifier.padding(start = 12.dp)) {
            Text(
                item.title,
                color = DesktopColors.TextPrimary,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            LibrarySubtitle(item)
        }
    }
}

// 紧凑列表：单行标题 + 类型，无封面
@Composable
private fun LibraryCompactRow(item: LibraryItem, onClick: () -> Unit) {
    val isPureLocal = LocalPureLocalMode.current
    val showKugouBadge = !isPureLocal && !item.isLocal && !item.isCloud &&
        item.platform == MusicPlatform.KUGOU &&
        item.platform != LocalCurrentAccountPlatform.current &&
        LocalDesktopNavigator.current.isKugouEnabled
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(36.dp).clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (item.isPinned) {
            Icon(MelodiaIcons.PushPin, S.library.pinnedDesc, tint = DesktopColors.Accent, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            item.title,
            color = DesktopColors.TextPrimary,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (isPureLocal) {
            Text(" · ${localItemCompactLabel(item)}", color = DesktopColors.TextGray, fontSize = 13.sp, maxLines = 1, softWrap = false)
        } else if (item.isLocal) {
            Spacer(Modifier.width(LocalBadgeSpacing))
            LocalPlaylistBadge()
        } else {
            if (showKugouBadge) {
                Spacer(Modifier.width(LocalBadgeSpacing))
                KugouItemBadge()
            }
            Text(" · ${typeLabel(item.type)}", color = DesktopColors.TextGray, fontSize = 13.sp, maxLines = 1, softWrap = false)
        }
    }
}

private fun localItemCompactLabel(item: LibraryItem): String = when {
    item.localAlbumKey() != null -> AppI18n.current.library.typeAlbum
    item.localArtistName() != null -> AppI18n.current.library.typeArtist
    item.localFolderPath() != null -> AppI18n.current.localMusic.tabFolders
    item.localPlaylistId()?.let { it < 0L } == true -> item.subtitle
    else -> AppI18n.current.library.typePlaylist
}

private fun typeLabel(type: LibraryItemType): String = when (type) {
    LibraryItemType.PLAYLIST -> AppI18n.current.library.typePlaylist
    LibraryItemType.ALBUM -> AppI18n.current.library.typeAlbum
    LibraryItemType.ARTIST -> AppI18n.current.playlist.sortKeyArtist
}

// 小网格：只有封面，悬停显示标题与副信息
@Composable
private fun LibraryCoverTile(item: LibraryItem, onClick: () -> Unit) {
    DesktopTooltip(tooltipContent = { LibraryItemTooltipCard(item) }, side = TooltipSide.Right) {
        val shape = coverShape(item)
        Box(Modifier.padding(SmallTileInset).clip(shape).pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onClick)) {
            Cover(
                item.coverUrl,
                Dp.Unspecified,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).libraryCoverElement(item.id),
                shape = shape,
                requestSize = GridCoverRequestSize,
                overlayLikedHeart = item.overlayLikedHeart
            )
        }
    }
}

@Composable
private fun LibraryCard(item: LibraryItem, onClick: () -> Unit) {
    Column(Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onClick).padding(LargeCardInset)) {
        Cover(
            item.coverUrl,
            Dp.Unspecified,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).libraryCoverElement(item.id),
            shape = coverShape(item),
            requestSize = GridCoverRequestSize,
            overlayLikedHeart = item.overlayLikedHeart
        )
        Text(
            item.title,
            color = DesktopColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp)
        )
        LibrarySubtitle(item)
    }
}

// 侧边栏收起态与小网格悬停展示的富文本详情卡片，高与左侧封面 48.dp 保持一致
@Composable
internal fun LibraryItemTooltipCard(item: LibraryItem) {
    Column(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(DesktopColors.PopupSurface)
            .height(48.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text(
            text = item.title,
            color = DesktopColors.TextPrimary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        LibrarySubtitle(item, lineHeight = 16.sp)
    }
}

// 置顶项在副标题前显示置顶标记
@Composable
internal fun LibrarySubtitle(item: LibraryItem, lineHeight: TextUnit = TextUnit.Unspecified) {
    val isPureLocal = LocalPureLocalMode.current
    val showKugouBadge = !isPureLocal && !item.isLocal && !item.isCloud &&
        item.platform == MusicPlatform.KUGOU &&
        item.platform != LocalCurrentAccountPlatform.current &&
        LocalDesktopNavigator.current.isKugouEnabled
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (item.isPinned) {
            Icon(MelodiaIcons.PushPin, S.library.pinnedDesc, tint = DesktopColors.Accent, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
        }
        if (!isPureLocal) {
            if (item.isLocal) {
                LocalPlaylistBadge()
                Spacer(Modifier.width(LocalBadgeSpacing))
            } else if (showKugouBadge) {
                KugouItemBadge()
                Spacer(Modifier.width(LocalBadgeSpacing))
            }
        }
        Text(
            item.subtitle,
            color = DesktopColors.TextGray,
            fontSize = 12.sp,
            lineHeight = lineHeight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun coverShape(item: LibraryItem): Shape =
    if (item.type == LibraryItemType.ARTIST) CircleShape else RoundedCornerShape(4.dp)

// 形态切换入口：有 baseIcon 时悬停换成收起/展开图标，没有则只在 iconRevealed 时出现
@Composable
internal fun LibraryTitleToggle(
    baseIcon: ImageVector?,
    hoverIcon: ImageVector,
    hint: String,
    showTitle: Boolean,
    iconRevealed: Boolean = true,
    onTitleClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val tint = if (hovered) DesktopColors.TextPrimary else DesktopColors.TextGray

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 图标默认隐藏，面板悬停时出现并把标题推开；图标自身悬停时换成收起/展开图标
        HoverReveal(revealed = iconRevealed, reserveSpace = false) {
            DesktopTooltip(hint, side = TooltipSide.Right) {
                Box(
                    Modifier.clip(RoundedCornerShape(20.dp)).hoverable(source).pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.padding(end = if (showTitle) 4.dp else 0.dp).size(24.dp), contentAlignment = Alignment.Center) {
                        if (baseIcon != null) {
                            HoverReveal(revealed = !hovered) { Icon(baseIcon, null, tint = tint) }
                            HoverReveal(revealed = hovered) { Icon(hoverIcon, null, tint = tint) }
                        } else {
                            Icon(hoverIcon, null, tint = tint)
                        }
                    }
                }
            }
        }
        if (showTitle) {
            val titleSource = remember { MutableInteractionSource() }
            val titleHovered by titleSource.collectIsHoveredAsState()
            val titleTint = if (titleHovered) DesktopColors.TextPrimary else DesktopColors.TextGray
            DesktopTooltip(S.desktop.refreshLibraryDesc, side = TooltipSide.Bottom) {
                Text(
                    text = S.library.libraryTitle,
                    color = titleTint,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .hoverable(titleSource)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onTitleClick?.invoke() ?: onClick() }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
internal fun LibraryIconButton(icon: ImageVector, description: String, filled: Boolean = false, onClick: () -> Unit) {
    DesktopTooltip(description, side = TooltipSide.Right) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(32.dp),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (filled) DesktopColors.Surface else Color.Transparent,
                contentColor = DesktopColors.TextGray
            )
        ) {
            Icon(icon, description, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun LoginPrompt(onLoginClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(8.dp))
            .background(DesktopColors.CardSurface).padding(16.dp)
    ) {
        Text(S.desktop.loginToViewPlaylistsTitle, color = DesktopColors.TextPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.padding(top = 4.dp))
        Text(S.desktop.loginToViewPlaylistsHint, color = DesktopColors.TextGray, fontSize = 13.sp)
        Spacer(Modifier.padding(top = 12.dp))
        Box(
            Modifier.clip(RoundedCornerShape(20.dp)).background(DesktopColors.TextPrimary)
                .clickable(onClick = onLoginClick).padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(S.auth.loginTitle, color = DesktopColors.Pane, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
        content()
    }
}
