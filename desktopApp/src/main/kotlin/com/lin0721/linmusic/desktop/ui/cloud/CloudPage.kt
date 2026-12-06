package com.lin0721.linmusic.desktop.ui.cloud

import androidx.compose.animation.AnimatedVisibility
import com.lin0721.linmusic.core.ui.icons.Edit
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.model.Album
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.UnifiedCloudQuota
import com.lin0721.linmusic.core.platform.repository.UnifiedCloudTrack
import com.lin0721.linmusic.core.platform.toDisplayTrack
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.desktop.data.cloud.CloudLibraryState
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DesktopMenu
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.LocalUiMotion
import com.lin0721.linmusic.desktop.ui.components.MenuDivider
import com.lin0721.linmusic.desktop.ui.components.MenuItem
import com.lin0721.linmusic.desktop.ui.components.uiSpring
import com.lin0721.linmusic.desktop.ui.components.uiTween
import com.lin0721.linmusic.desktop.ui.library.CLOUD_TITLE
import com.lin0721.linmusic.desktop.ui.library.CreatePlaylistDialog
import com.lin0721.linmusic.desktop.ui.library.EMPTY_NAME_MESSAGE
import com.lin0721.linmusic.desktop.ui.local.SongMatchDialog
import com.lin0721.linmusic.desktop.ui.palette.FallbackCoverPalette
import com.lin0721.linmusic.desktop.ui.palette.extractCoverPaletteFromUrl
import com.lin0721.linmusic.desktop.ui.palette.headerCoverBackground
import com.lin0721.linmusic.desktop.ui.playlist.ActionIcon
import com.lin0721.linmusic.desktop.ui.playlist.PlayCircleButton
import com.lin0721.linmusic.desktop.ui.playlist.PlaylistPill
import com.lin0721.linmusic.desktop.ui.playlist.PlaylistSearchBox
import com.lin0721.linmusic.desktop.ui.playlist.PlaylistSortMenu
import com.lin0721.linmusic.desktop.ui.playlist.PlaylistStickyBar
import com.lin0721.linmusic.core.ui.theme.paneBackdrop
import com.lin0721.linmusic.desktop.ui.playlist.TrackColumnHeader
import com.lin0721.linmusic.desktop.ui.playlist.scrolledPast
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.shell.SongActionSources
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.desktop.ui.track.TrackRow
import com.lin0721.linmusic.desktop.ui.track.TrackRowSelection
import com.lin0721.linmusic.desktop.ui.track.TrackSelectionBar
import com.lin0721.linmusic.desktop.ui.track.rememberTrackActions
import com.lin0721.linmusic.feature.cloud.domain.CloudSong
import com.lin0721.linmusic.feature.cloud.domain.formatFileSize
import com.lin0721.linmusic.feature.cloud.ui.PlatformCloudUiState
import com.lin0721.linmusic.feature.playlist.presentation.PlaylistSortKey
import com.lin0721.linmusic.feature.playlist.presentation.PlaylistSortOrder
import com.lin0721.linmusic.feature.playlist.presentation.TrackSelection
import com.lin0721.linmusic.feature.playlist.presentation.filterTracks
import com.lin0721.linmusic.feature.playlist.presentation.sortTracks
import com.lin0721.linmusic.feature.playlist.ui.PlaylistImportState
import kotlinx.coroutines.launch
import java.util.IdentityHashMap
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Checklist
import com.lin0721.linmusic.core.ui.icons.CloudSync
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Shuffle
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.MoreHoriz
import com.lin0721.linmusic.core.ui.icons.Refresh
import com.lin0721.linmusic.core.ui.icons.Upload

private const val HERO_DARKEN_FRACTION = 0.35f
private const val STICKY_BAR_ANIMATION_MS = 200
private val HeaderPadding = 24.dp
private val ActionBarVerticalPadding = 16.dp
private val PlayButtonSize = 56.dp
private val StickyBarHeight = 64.dp
private val QuotaBarWidth = 280.dp

// sortKey 以云盘 songId 为 id 用于筛选排序；display 以正版 id 为 id，喜欢、收藏、评论都认它
private class CloudRow(val sortKey: Track, val display: Track, val song: CloudSong)

private fun CloudSong.toRow(): CloudRow {
    val sortKey = toTrack(songId)
    return CloudRow(sortKey, sortKey.copy(id = playSongId), this)
}

private fun CloudSong.toTrack(id: Long): Track = Track(
    id = id,
    name = name,
    ar = artist.split(" / ").filter { it.isNotBlank() }.map { Artist(name = it) },
    al = Album(name = album, picUrl = coverUrl.orEmpty()),
    dt = durationMs
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CloudPage(
    actions: CloudMusicActions,
    controller: PlaybackController,
    songActions: SongActionSources,
    modifier: Modifier = Modifier
) {
    val navigator = LocalDesktopNavigator.current
    // 云盘跟随当前账号所在平台
    Column(modifier.fillMaxSize()) {
        if (navigator.isKugouEnabled && navigator.browsePlatform == MusicPlatform.KUGOU) {
            KugouCloudPage(actions, controller, songActions, Modifier.weight(1f).fillMaxWidth())
        } else {
            NeteaseCloudPage(actions, controller, songActions, Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun NeteaseCloudPage(
    actions: CloudMusicActions,
    controller: PlaybackController,
    songActions: SongActionSources,
    modifier: Modifier = Modifier
) {
    val navigator = LocalDesktopNavigator.current
    val library = actions.library
    val state by library.state.collectAsState()
    LaunchedEffect(navigator.isLoggedIn) {
        if (navigator.isLoggedIn) library.ensureLoaded()
    }
    if (!navigator.isLoggedIn) {
        CenteredMessage("登录后即可查看和上传云盘歌曲", modifier) {
            TextButton(onClick = navigator.openLogin) { Text("登录", color = DesktopColors.TextPrimary) }
        }
        return
    }
    if (!state.loaded) {
        if (state.failed) {
            CenteredMessage("云盘加载失败", modifier) {
                TextButton(onClick = library::refresh) { Text("重试", color = DesktopColors.TextPrimary) }
            }
        } else {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DesktopColors.Accent)
            }
        }
        return
    }
    CloudSongList(state, actions, controller, songActions, modifier)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KugouCloudPage(
    actions: CloudMusicActions,
    controller: PlaybackController,
    songActions: SongActionSources,
    modifier: Modifier = Modifier
) {
    val navigator = LocalDesktopNavigator.current
    val holder = actions.kugouCloudHolder
    if (holder == null) {
        CenteredMessage("酷狗云盘服务不可用", modifier) {}
        return
    }
    if (!navigator.isKugouLoggedIn) {
        CenteredMessage("登录酷狗账号后即可查看酷狗云盘歌曲", modifier) {
            TextButton(onClick = navigator.openKugouLogin) { Text("登录酷狗", color = DesktopColors.TextPrimary) }
        }
        return
    }

    LaunchedEffect(holder, navigator.isKugouLoggedIn) {
        holder.selectPlatform(MusicPlatform.KUGOU)
        holder.load(refresh = false)
    }
    LaunchedEffect(holder) {
        holder.toastEvent.collect { navigator.showMessage(it) }
    }

    val state by holder.uiState.collectAsState()
    when (val s = state) {
        PlatformCloudUiState.Idle, PlatformCloudUiState.Loading -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DesktopColors.Accent)
            }
        }
        is PlatformCloudUiState.Error -> {
            CenteredMessage(s.message, modifier) {
                TextButton(onClick = { holder.load(refresh = true) }) { Text("重试", color = DesktopColors.TextPrimary) }
            }
        }
        is PlatformCloudUiState.Success -> {
            KugouCloudSongList(s, holder, actions, controller, songActions, modifier)
        }
    }
}

private data class KugouCloudRow(
    val cloudTrack: UnifiedCloudTrack,
    val display: Track
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KugouCloudSongList(
    state: PlatformCloudUiState.Success,
    holder: com.lin0721.linmusic.feature.cloud.ui.PlatformCloudStateHolder,
    actions: CloudMusicActions,
    controller: PlaybackController,
    songActions: SongActionSources,
    modifier: Modifier
) {
    val navigator = LocalDesktopNavigator.current
    val scope = rememberCoroutineScope()
    val nowPlaying by controller.nowPlaying.collectAsState()
    val playMode by controller.playMode.collectAsState()
    val playWhenReady by controller.playWhenReady.collectAsState()
    val playContext by controller.playContext.collectAsState()
    val likedSongIds by songActions.likes.likedSongIds.collectAsState()
    val likedTrackIds by songActions.likes.likedTrackIds.collectAsState()
    val collectState by songActions.collect.state.collectAsState()

    var query by remember { mutableStateOf("") }
    var order by remember { mutableStateOf(PlaylistSortOrder()) }
    var deleting by remember { mutableStateOf<UnifiedCloudTrack?>(null) }
    var selection by remember { mutableStateOf(TrackSelection()) }
    var importState by remember { mutableStateOf(PlaylistImportState()) }
    var showBatchCreate by remember { mutableStateOf(false) }
    var batchDeleting by remember { mutableStateOf(false) }

    val availableCreatePlatforms = remember(navigator.isLoggedIn, navigator.isKugouEnabled, navigator.isKugouLoggedIn) {
        buildList {
            if (navigator.isKugouEnabled && navigator.isKugouLoggedIn) add(MusicPlatform.KUGOU)
            if (navigator.isLoggedIn) add(MusicPlatform.NETEASE)
        }
    }

    val rows = remember(state.tracks) {
        state.tracks.map { ct -> KugouCloudRow(ct, ct.track.toDisplayTrack()) }
    }
    val trackById = remember(rows) { rows.associate { it.display.id to it.cloudTrack.track } }
    val rowLikedIds = remember(rows, likedSongIds, likedTrackIds) {
        buildSet {
            addAll(likedSongIds)
            rows.forEach { row ->
                if (row.cloudTrack.track.id in likedTrackIds || row.display.id in likedSongIds) {
                    add(row.display.id)
                }
            }
        }
    }
    val addedAt = remember(rows) { rows.associate { it.display.id to it.cloudTrack.addedAtMs } }
    val shown = remember(rows, query, order) {
        val byId = rows.associateBy { it.display.id }
        sortTracks(filterTracks(rows.map { it.display }, query), order, addedAt).mapNotNull { byId[it.id] }
    }
    val itemsByTrack = remember(rows) { IdentityHashMap<Track, KugouCloudRow>().apply { rows.forEach { put(it.display, it) } } }
    val isThisContext = playContext == CloudMusicActions.PLAY_CONTEXT_KUGOU
    val isShuffleActive = playMode == PlayMode.SHUFFLE

    val playFrom: (KugouCloudRow) -> Unit = { target ->
        val list = shown.map { it.cloudTrack.track }
        val idx = shown.indexOfFirst { it === target }.coerceAtLeast(0)
        if (isShuffleActive) {
            val rest = list.filterIndexed { i, _ -> i != idx }.shuffled()
            actions.playUnifiedTracks(listOf(target.cloudTrack.track) + rest, 0)
        } else {
            actions.playUnifiedTracks(list, idx)
        }
    }
    val onPlayClick: () -> Unit = {
        when {
            isThisContext -> controller.togglePlayPause()
            shown.isEmpty() -> navigator.showMessage("云盘里还没有歌曲")
            else -> {
                val list = shown.map { it.cloudTrack.track }
                actions.playUnifiedTracks(if (isShuffleActive) list.shuffled() else list, 0)
            }
        }
    }
    val trackActions = rememberTrackActions(
        likedSongIds = rowLikedIds,
        collectState = collectState,
        onQuickLike = { songId ->
            val unified = trackById[songId] ?: return@rememberTrackActions
            scope.launch {
                songActions.collect.quickLikeUnified(unified, legacySongId = songId) { navigator.showMessage(it) }
            }
        },
        onToggleLike = { songId, like ->
            val unified = trackById[songId] ?: return@rememberTrackActions
            scope.launch {
                songActions.likes.likeTrack(
                    trackId = unified.id,
                    like = like,
                    title = unified.name,
                    kugouMeta = unified.kugouMeta,
                    legacyExternalId = songId,
                    track = unified
                ).collect { result ->
                    result.onFailure { navigator.showMessage("操作失败") }
                }
            }
        },
        onPlayNext = { track ->
            itemsByTrack[track]?.let { actions.addUnifiedToPlayNext(listOf(it.cloudTrack.track)) }
            navigator.showMessage("已添加至下一首播放")
        },
        onPrepareCollect = { songId ->
            val unified = trackById[songId] ?: return@rememberTrackActions
            scope.launch {
                songActions.collect.prepareUnified(
                    track = unified,
                    likedSongIds = songActions.likes.likedSongIds.value,
                    displaySongIdOverride = songId
                ) { navigator.showMessage(it) }
            }
        },
        onSaveCollect = { songId, items ->
            val unified = trackById[songId] ?: return@rememberTrackActions
            scope.launch {
                songActions.collect.saveUnified(
                    track = unified,
                    items = items,
                    likedSongIds = songActions.likes.likedSongIds.value,
                    onToast = { navigator.showMessage(it) },
                    onLikedChanged = { songActions.likes.syncLikedSongIds(it) }
                )
            }
        },
        onCreateAndAdd = { name, songId ->
            val unified = trackById[songId] ?: return@rememberTrackActions
            scope.launch {
                songActions.collect.createAndAddUnified(
                    name = name,
                    track = unified,
                    targetPlatform = MusicPlatform.KUGOU,
                    likedSongIds = songActions.likes.likedSongIds.value
                ) { navigator.showMessage(it) }
            }
        },
        onDownloadAt = { track, level ->
            trackById[track.id]?.let { navigator.downloadUnifiedTrackAt(it, level) }
        },
        extraMenuItems = { track, dismiss ->
            val row = itemsByTrack[track]
            if (row != null) {
                MenuDivider()
                MenuItem("多选", icon = MelodiaIcons.Checklist, onClick = {
                    dismiss()
                    selection = selection.enter(row.display.id)
                })
                MenuItem("从云盘删除", icon = MelodiaIcons.Delete, danger = true, onClick = {
                    dismiss()
                    deleting = row.cloudTrack
                })
            }
        }
    )

    val heroCover = remember(rows) { rows.firstNotNullOfOrNull { it.display.al.picUrl.takeIf { url -> url.isNotBlank() } } }
    var heroBase by remember { mutableStateOf(FallbackCoverPalette.base) }
    LaunchedEffect(heroCover) {
        heroCover?.let { heroBase = extractCoverPaletteFromUrl(it).base }
    }
    val heroColor by animateColorAsState(headerCoverBackground(heroBase, HERO_DARKEN_FRACTION), uiSpring(), label = "kugouCloudHero")

    val listState = rememberLazyListState()
    val shouldLoadMore by remember(state.hasMore, state.isLoadingMore, query) {
        derivedStateOf {
            if (query.isNotBlank()) return@derivedStateOf false
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            state.hasMore && !state.isLoadingMore && lastVisible >= (listState.layoutInfo.totalItemsCount - 4).coerceAtLeast(0)
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) holder.loadMore()
    }

    HoverScrollbarBox(listState) {
        LazyColumn(state = listState, modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "header") {
                Column(
                    Modifier.fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(heroColor, DesktopColors.PageFill)))
                ) {
                    KugouCloudHero(state.quota, rows.size, heroCover)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = HeaderPadding, vertical = ActionBarVerticalPadding),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayCircleButton(PlayButtonSize, 24.dp, isThisContext && playWhenReady, onPlayClick)
                        ActionIcon(
                            MelodiaIcons.Shuffle,
                            if (isShuffleActive) "随机播放已开启" else "随机播放已关闭",
                            tint = if (isShuffleActive) DesktopColors.Accent else DesktopColors.TextGray,
                            onClick = controller::toggleShuffle
                        )
                        CloudMoreMenu(
                            onPlayNextAll = {
                                actions.addUnifiedToPlayNext(shown.map { it.cloudTrack.track })
                                navigator.showMessage(if (shown.isEmpty()) "云盘里还没有歌曲" else "已添加至下一首播放")
                            },
                            onRefresh = { holder.load(refresh = true) }
                        )
                        ActionIcon(MelodiaIcons.Checklist, "多选", iconSize = 20.dp) {
                            selection = selection.enter()
                        }
                        Spacer(Modifier.weight(1f))
                        PlaylistSearchBox(query) { query = it }
                        PlaylistSortMenu(order, showAdded = false) { key ->
                            order = if (key == PlaylistSortKey.CUSTOM) PlaylistSortOrder() else PlaylistSortOrder(key, true)
                        }
                    }
                }
            }
            stickyHeader(key = "columns") {
                Column(Modifier.paneBackdrop(DesktopColors.Pane)) {
                    if (selection.active) {
                        val shownIds = shown.map { it.display.id }
                        val selectedRows = rows.filter { it.display.id in selection.selectedIds }
                        TrackSelectionBar(
                            count = selection.count,
                            allSelected = shownIds.isNotEmpty() && selection.selectedIds.containsAll(shownIds),
                            importState = importState,
                            canRemove = true,
                            canCollect = true,
                            canLike = true,
                            onToggleAll = { selection = selection.toggleAll(shownIds) },
                            onPlayNext = {
                                if (selectedRows.isNotEmpty()) {
                                    actions.addUnifiedToPlayNext(selectedRows.map { it.cloudTrack.track })
                                    navigator.showMessage("已添加 ${selectedRows.size} 首歌曲至下一首播放")
                                    selection = TrackSelection()
                                }
                            },
                            onPrepareImport = {
                                scope.launch {
                                    importState = importState.copy(isLoading = true)
                                    val items = actions.loadTargetUnifiedPlaylists { navigator.showMessage(it) }
                                    importState = PlaylistImportState(unifiedItems = items.orEmpty(), isLoading = false)
                                }
                            },
                            onImportTo = {},
                            onCreateImport = { showBatchCreate = true },
                            onLike = {
                                if (selectedRows.isNotEmpty()) {
                                    scope.launch {
                                        val liked = actions.batchLikeUnified(
                                            selectedRows.map { it.display },
                                            trackById
                                        ) { navigator.showMessage(it) }
                                        if (liked > 0) selection = TrackSelection()
                                    }
                                }
                            },
                            onDownload = { level ->
                                if (selectedRows.isNotEmpty()) {
                                    scope.launch {
                                        actions.batchDownloadKugou(selectedRows.map { it.cloudTrack }, level) {
                                            navigator.showMessage(it)
                                        }
                                        selection = TrackSelection()
                                    }
                                }
                            },
                            onRemove = { if (selectedRows.isNotEmpty()) batchDeleting = true },
                            onExit = { selection = TrackSelection() },
                            onImportToUnified = { target ->
                                if (selectedRows.isNotEmpty()) {
                                    scope.launch {
                                        if (actions.batchAddToUnifiedPlaylist(
                                                target.id,
                                                selectedRows.map { it.display },
                                                trackById
                                            ) { navigator.showMessage(it) }
                                        ) {
                                            selection = TrackSelection()
                                        }
                                    }
                                }
                            }
                        )
                    }
                    TrackColumnHeader(order, showAdded = false) { order = order.toggled(it) }
                }
            }
            itemsIndexed(shown, key = { index, row -> "${row.cloudTrack.deleteKey}_${row.display.id}_$index" }) { index, row ->
                TrackRow(
                    index = index,
                    track = row.display,
                    sourcePlatform = MusicPlatform.KUGOU,
                    trackId = row.cloudTrack.track.id,
                    unifiedTrack = row.cloudTrack.track,
                    isCurrent = nowPlaying?.songId == row.display.id,
                    onPlay = { playFrom(row) },
                    selection = if (selection.active) {
                        TrackRowSelection(
                            checked = row.display.id in selection.selectedIds,
                            onToggle = { selection = selection.toggle(row.display.id) }
                        )
                    } else {
                        null
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                        .then(if (LocalUiMotion.current.enabled) Modifier.animateItem() else Modifier),
                    actions = trackActions
                )
            }
            if (state.isLoadingMore) {
                item(key = "loading_more") {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DesktopColors.Accent, modifier = Modifier.size(20.dp))
                    }
                }
            }
            if (shown.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (query.isNotBlank()) "未找到匹配的歌曲" else "酷狗云盘里还没有歌曲",
                            color = DesktopColors.TextGray,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }

    deleting?.let { target ->
        DesktopDialog(
            title = "从云盘删除",
            onDismiss = { if (!state.isDeleting) deleting = null },
            width = 360.dp,
            actions = {
                DialogButton("取消", onClick = { deleting = null }, enabled = !state.isDeleting)
                DialogButton(
                    "删除",
                    onClick = { holder.delete(listOf(target)) { deleting = null } },
                    enabled = !state.isDeleting,
                    danger = true,
                    loading = state.isDeleting
                )
            }
        ) {
            Text("确定从酷狗云盘删除《${target.track.name}》吗？删除后无法恢复。", color = DesktopColors.TextGray, fontSize = 14.sp)
        }
    }
    if (batchDeleting) {
        val selectedTracks = rows.filter { it.display.id in selection.selectedIds }.map { it.cloudTrack }
        DesktopDialog(
            title = "从云盘删除",
            onDismiss = { if (!state.isDeleting) batchDeleting = false },
            width = 360.dp,
            actions = {
                DialogButton("取消", onClick = { batchDeleting = false }, enabled = !state.isDeleting)
                DialogButton(
                    "删除",
                    onClick = {
                        holder.delete(selectedTracks) { ok ->
                            batchDeleting = false
                            if (ok) selection = TrackSelection()
                        }
                    },
                    enabled = !state.isDeleting,
                    danger = true,
                    loading = state.isDeleting
                )
            }
        ) {
            Text("确定从酷狗云盘删除选中的 ${selectedTracks.size} 首歌曲吗？删除后无法恢复。", color = DesktopColors.TextGray, fontSize = 14.sp)
        }
    }
    if (showBatchCreate) {
        val selectedTracks = rows.filter { it.display.id in selection.selectedIds }.map { it.display }
        CreatePlaylistDialog(
            onDismiss = { showBatchCreate = false },
            onCreate = { name, isPrivate ->
                showBatchCreate = false
                val target = availableCreatePlatforms.firstOrNull() ?: MusicPlatform.KUGOU
                if (selectedTracks.isNotEmpty()) {
                    scope.launch {
                        if (actions.batchCreatePlaylistAndAddUnified(
                                name = name,
                                isPrivate = isPrivate,
                                tracks = selectedTracks,
                                unifiedTracks = trackById,
                                targetPlatform = target
                            ) { navigator.showMessage(it) }
                        ) {
                            selection = TrackSelection()
                        }
                    }
                }
            },
            onEmptyName = { navigator.showMessage(EMPTY_NAME_MESSAGE) },
            availablePlatforms = availableCreatePlatforms,
            onCreateForPlatform = { name, isPrivate, targetPlatform ->
                showBatchCreate = false
                if (selectedTracks.isNotEmpty()) {
                    scope.launch {
                        if (actions.batchCreatePlaylistAndAddUnified(
                                name = name,
                                isPrivate = isPrivate,
                                tracks = selectedTracks,
                                unifiedTracks = trackById,
                                targetPlatform = targetPlatform
                            ) { navigator.showMessage(it) }
                        ) {
                            selection = TrackSelection()
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun KugouCloudHero(quota: UnifiedCloudQuota, fallbackCount: Int, cover: String?) {
    val totalCount = if (quota.totalCount > 0) quota.totalCount else fallbackCount
    val usedRatio = if (quota.maxBytes > 0L) (quota.usedBytes.toFloat() / quota.maxBytes.toFloat()).coerceIn(0f, 1f) else 0f
    Row(Modifier.fillMaxWidth().padding(HeaderPadding), verticalAlignment = Alignment.Bottom) {
        Cover(cover, 200.dp, shape = RoundedCornerShape(6.dp))
        Column(Modifier.weight(1f).padding(start = HeaderPadding)) {
            Text("酷狗云盘", color = DesktopColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(
                "酷狗音乐云盘",
                color = DesktopColors.TextPrimary,
                fontSize = 48.sp,
                lineHeight = 56.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Text(
                buildString {
                    append("$totalCount 首歌曲")
                    if (quota.maxBytes > 0L) {
                        append("，已用 ${formatFileSize(quota.usedBytes)} / ${formatFileSize(quota.maxBytes)}")
                    }
                },
                color = DesktopColors.TextGray,
                fontSize = 14.sp
            )
            if (quota.maxBytes > 0L) {
                LinearProgressIndicator(
                    progress = { usedRatio },
                    modifier = Modifier.padding(top = 8.dp).widthIn(max = QuotaBarWidth).fillMaxWidth().height(4.dp),
                    color = DesktopColors.AccentText,
                    trackColor = DesktopColors.SurfaceLight
                )
            }
        }
    }
}

@Composable
private fun CenteredMessage(text: String, modifier: Modifier, action: @Composable () -> Unit) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, color = DesktopColors.TextGray, fontSize = 14.sp)
            action()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CloudSongList(
    state: CloudLibraryState,
    actions: CloudMusicActions,
    controller: PlaybackController,
    songActions: SongActionSources,
    modifier: Modifier
) {
    val navigator = LocalDesktopNavigator.current
    val scope = rememberCoroutineScope()
    val library = actions.library
    val nowPlaying by controller.nowPlaying.collectAsState()
    val playMode by controller.playMode.collectAsState()
    val playWhenReady by controller.playWhenReady.collectAsState()
    val playContext by controller.playContext.collectAsState()
    val likedSongIds by songActions.likes.likedSongIds.collectAsState()
    val collectState by songActions.collect.state.collectAsState()

    var query by remember { mutableStateOf("") }
    var order by remember { mutableStateOf(PlaylistSortOrder()) }
    var deleting by remember { mutableStateOf<CloudSong?>(null) }
    var matching by remember { mutableStateOf<CloudSong?>(null) }
    var selection by remember { mutableStateOf(TrackSelection()) }
    var importState by remember { mutableStateOf(PlaylistImportState()) }
    var showBatchCreate by remember { mutableStateOf(false) }
    var batchDeleting by remember { mutableStateOf(false) }

    val rows = remember(state.songs) { state.songs.map { it.toRow() } }
    val addedAt = remember(state.songs) { state.songs.associate { it.songId to it.addedAtMs } }
    val shown = remember(rows, query, order) {
        val byId = rows.associateBy { it.sortKey.id }
        sortTracks(filterTracks(rows.map { it.sortKey }, query), order, addedAt).mapNotNull { byId[it.id] }
    }
    // 同一首正版歌可能对应多条云盘记录，菜单回调按行内 Track 实例找回对应记录
    val songsByTrack = remember(rows) { IdentityHashMap<Track, CloudSong>().apply { rows.forEach { put(it.display, it.song) } } }
    val isThisContext = playContext == CloudMusicActions.PLAY_CONTEXT
    val isShuffleActive = playMode == PlayMode.SHUFFLE

    val playFrom: (CloudSong) -> Unit = { song ->
        val list = shown.map { it.song }
        if (isShuffleActive) {
            actions.play(listOf(song) + list.filterNot { it.songId == song.songId }.shuffled(), 0)
        } else {
            actions.play(list, list.indexOfFirst { it.songId == song.songId })
        }
    }
    val onPlayClick: () -> Unit = {
        when {
            isThisContext -> controller.togglePlayPause()
            shown.isEmpty() -> navigator.showMessage("云盘里还没有歌曲")
            else -> {
                val list = shown.map { it.song }
                actions.play(if (isShuffleActive) list.shuffled() else list, 0)
            }
        }
    }
    val trackActions = rememberTrackActions(
        likedSongIds = likedSongIds,
        collectState = collectState,
        onQuickLike = { songId ->
            scope.launch {
                songActions.collect.quickLike(songId) { navigator.showMessage(it) }
            }
        },
        onToggleLike = { songId, like ->
            scope.launch {
                songActions.likes.likeSong(songId, like).collect { result ->
                    result.onFailure { navigator.showMessage("操作失败") }
                }
            }
        },
        onPlayNext = { track ->
            songsByTrack[track]?.let { actions.addToPlayNext(listOf(it)) }
            navigator.showMessage("已添加至下一首播放")
        },
        onPrepareCollect = { songId ->
            scope.launch {
                songActions.collect.prepare(songId, songActions.likes.likedSongIds.value) { navigator.showMessage(it) }
            }
        },
        onSaveCollect = { songId, items ->
            scope.launch {
                songActions.collect.save(
                    songId = songId,
                    items = items,
                    likedSongIds = songActions.likes.likedSongIds.value,
                    onToast = { navigator.showMessage(it) },
                    onLikedChanged = { songActions.likes.syncLikedSongIds(it) }
                )
            }
        },
        onCreateAndAdd = { name, songId ->
            scope.launch {
                songActions.collect.createAndAdd(name, songId, songActions.likes.likedSongIds.value) { navigator.showMessage(it) }
            }
        },
        extraMenuItems = { track, dismiss ->
            val song = songsByTrack[track]
            if (song != null) {
                MenuDivider()
                MenuItem("多选", icon = MelodiaIcons.Checklist, onClick = {
                    dismiss()
                    selection = selection.enter(song.songId)
                })
                MenuItem(if (song.isUnmatched) "匹配网易云歌曲" else "纠正匹配", icon = MelodiaIcons.CloudSync, onClick = {
                    dismiss()
                    matching = song
                })
                MenuItem("从云盘删除", icon = MelodiaIcons.Delete, danger = true, onClick = {
                    dismiss()
                    deleting = song
                })
            }
        }
    )

    val heroCover = remember(state.songs) { state.songs.firstNotNullOfOrNull { it.coverUrl } }
    var heroBase by remember { mutableStateOf(FallbackCoverPalette.base) }
    LaunchedEffect(heroCover) {
        heroCover?.let { heroBase = extractCoverPaletteFromUrl(it).base }
    }
    val heroColor by animateColorAsState(headerCoverBackground(heroBase, HERO_DARKEN_FRACTION), uiSpring(), label = "cloudHero")

    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val barHeightPx = with(density) { StickyBarHeight.roundToPx() }
    val playButtonBottomPx = with(density) { (ActionBarVerticalPadding + PlayButtonSize).roundToPx() }
    // 恢复页面现场时列表直接停在中间，大标题不会再测一次，高度要随现场保存
    var heroHeightPx by rememberSaveable { mutableIntStateOf(0) }
    var headerHeightPx by rememberSaveable { mutableIntStateOf(0) }
    val showTitleBar by remember(barHeightPx) {
        derivedStateOf { heroHeightPx > 0 && listState.scrolledPast(heroHeightPx - barHeightPx) }
    }
    val showPlayButton by remember(barHeightPx, playButtonBottomPx) {
        derivedStateOf { heroHeightPx > 0 && listState.scrolledPast(heroHeightPx + playButtonBottomPx - barHeightPx) }
    }

    HoverScrollbarBox(listState) {
        LazyColumn(state = listState, modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "header") {
                Column(
                    Modifier.fillMaxWidth().onSizeChanged { headerHeightPx = it.height }
                        .background(Brush.verticalGradient(listOf(heroColor, DesktopColors.PageFill)))
                ) {
                    Box(Modifier.onSizeChanged { heroHeightPx = it.height }) {
                        CloudHero(state, heroCover)
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = HeaderPadding, vertical = ActionBarVerticalPadding),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayCircleButton(PlayButtonSize, 24.dp, isThisContext && playWhenReady, onPlayClick)
                        ActionIcon(
                            MelodiaIcons.Shuffle,
                            if (isShuffleActive) "随机播放已开启" else "随机播放已关闭",
                            tint = if (isShuffleActive) DesktopColors.Accent else DesktopColors.TextGray,
                            onClick = controller::toggleShuffle
                        )
                        CloudMoreMenu(
                            onPlayNextAll = {
                                actions.addToPlayNext(shown.map { it.song })
                                navigator.showMessage(if (shown.isEmpty()) "云盘里还没有歌曲" else "已添加至下一首播放")
                            },
                            onRefresh = library::refresh
                        )
                        ActionIcon(MelodiaIcons.Checklist, "多选", iconSize = 20.dp) {
                            selection = selection.enter()
                        }
                        Spacer(Modifier.weight(1f))
                        PlaylistSearchBox(query) { query = it }
                        PlaylistSortMenu(order, showAdded = true) { key ->
                            order = if (key == PlaylistSortKey.CUSTOM) PlaylistSortOrder() else PlaylistSortOrder(key, true)
                        }
                    }
                    Row(
                        Modifier.padding(start = HeaderPadding, end = HeaderPadding, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlaylistPill(MelodiaIcons.Upload, "上传歌曲") { uploadFilesFromPicker(scope, actions, navigator) }
                        PlaylistPill(MelodiaIcons.Upload, "上传文件夹") { uploadFolderFromPicker(scope, actions, navigator) }
                        if (state.loading) {
                            Spacer(Modifier.width(4.dp))
                            CircularProgressIndicator(Modifier.size(14.dp), color = DesktopColors.TextGray, strokeWidth = 2.dp)
                            Text("正在加载全部歌曲", color = DesktopColors.TextGray, fontSize = 12.sp)
                        }
                    }
                }
            }
            stickyHeader(key = "columns") {
                Box(
                    Modifier.graphicsLayer {
                        if (headerHeightPx > 0) {
                            val naturalY = if (listState.firstVisibleItemIndex > 0) 0 else headerHeightPx - listState.firstVisibleItemScrollOffset
                            translationY = (barHeightPx - naturalY).coerceIn(0, barHeightPx).toFloat()
                        }
                    }
                ) {
                    Column(Modifier.paneBackdrop(DesktopColors.Pane)) {
                        if (selection.active) {
                            val shownIds = shown.map { it.song.songId }
                            val selectedRows = rows.filter { it.song.songId in selection.selectedIds }
                            TrackSelectionBar(
                                count = selection.count,
                                allSelected = shownIds.isNotEmpty() && selection.selectedIds.containsAll(shownIds),
                                importState = importState,
                                canRemove = true,
                                onToggleAll = { selection = selection.toggleAll(shownIds) },
                                onPlayNext = {
                                    if (selectedRows.isNotEmpty()) {
                                        actions.addToPlayNext(selectedRows.map { it.song })
                                        navigator.showMessage("已添加 ${selectedRows.size} 首歌曲至下一首播放")
                                        selection = TrackSelection()
                                    }
                                },
                                onPrepareImport = {
                                    scope.launch {
                                        importState = importState.copy(isLoading = true)
                                        val items = actions.loadTargetPlaylists { navigator.showMessage(it) }
                                        importState = PlaylistImportState(items = items.orEmpty(), isLoading = false)
                                    }
                                },
                                onImportTo = { target ->
                                    if (selectedRows.isNotEmpty()) {
                                        scope.launch {
                                            if (actions.batchAddToPlaylist(target.id, selectedRows.map { it.display }) { navigator.showMessage(it) }) {
                                                selection = TrackSelection()
                                            }
                                        }
                                    }
                                },
                                onCreateImport = { showBatchCreate = true },
                                onLike = {
                                    if (selectedRows.isNotEmpty()) {
                                        scope.launch {
                                            if (actions.batchLike(selectedRows.map { it.display }) { navigator.showMessage(it) } > 0) {
                                                selection = TrackSelection()
                                            }
                                        }
                                    }
                                },
                                onDownload = { level ->
                                    if (selectedRows.isNotEmpty()) {
                                        scope.launch {
                                            actions.batchDownloadNetease(selectedRows.map { it.song }, level) {
                                                navigator.showMessage(it)
                                            }
                                            selection = TrackSelection()
                                        }
                                    }
                                },
                                onRemove = { if (selectedRows.isNotEmpty()) batchDeleting = true },
                                onExit = { selection = TrackSelection() }
                            )
                        }
                        TrackColumnHeader(order, showAdded = true) { order = order.toggled(it) }
                    }
                }
            }
            itemsIndexed(shown, key = { _, row -> row.song.songId }) { index, row ->
                TrackRow(
                    index = index,
                    track = row.display,
                    isCurrent = nowPlaying?.songId == row.song.playSongId,
                    onPlay = { playFrom(row.song) },
                    selection = if (selection.active) {
                        TrackRowSelection(
                            checked = row.song.songId in selection.selectedIds,
                            onToggle = { selection = selection.toggle(row.song.songId) }
                        )
                    } else {
                        null
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                        .then(if (LocalUiMotion.current.enabled) Modifier.animateItem() else Modifier),
                    actions = trackActions,
                    addedAtText = row.song.addedAtText
                )
            }
            if (shown.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (query.isNotBlank()) "未找到匹配的歌曲" else "云盘里还没有歌曲，上传本地音乐即可随处收听",
                            color = DesktopColors.TextGray,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().clipToBounds()) {
            AnimatedVisibility(
                visible = showTitleBar,
                enter = fadeIn(uiTween(STICKY_BAR_ANIMATION_MS)) + slideInVertically(uiTween(STICKY_BAR_ANIMATION_MS)) { -it / 2 },
                exit = fadeOut(uiTween(STICKY_BAR_ANIMATION_MS)) + slideOutVertically(uiTween(STICKY_BAR_ANIMATION_MS)) { -it / 2 }
            ) {
                PlaylistStickyBar(CLOUD_TITLE, heroColor, showPlayButton, isThisContext && playWhenReady, listState, onPlayClick)
            }
        }
    }

    if (showBatchCreate) {
        val selectedTracks = rows.filter { it.song.songId in selection.selectedIds }.map { it.display }
        CreatePlaylistDialog(
            onDismiss = { showBatchCreate = false },
            onCreate = { name, isPrivate ->
                showBatchCreate = false
                if (selectedTracks.isNotEmpty()) {
                    scope.launch {
                        if (actions.batchCreatePlaylistAndAdd(name, isPrivate, selectedTracks) { navigator.showMessage(it) }) {
                            selection = TrackSelection()
                        }
                    }
                }
            },
            onEmptyName = { navigator.showMessage("歌单名不能为空") }
        )
    }
    if (batchDeleting) {
        val selectedSongs = rows.filter { it.song.songId in selection.selectedIds }.map { it.song }
        var busy by remember { mutableStateOf(false) }
        DesktopDialog(
            title = "从云盘删除",
            onDismiss = { if (!busy) batchDeleting = false },
            width = 360.dp,
            actions = {
                DialogButton("取消", { batchDeleting = false }, enabled = !busy)
                DialogButton("删除", {
                    busy = true
                    scope.launch {
                        var succeeded = 0
                        for (song in selectedSongs) {
                            if (library.delete(song).isSuccess) succeeded++
                        }
                        val failed = selectedSongs.size - succeeded
                        navigator.showMessage(
                            when {
                                failed == 0 -> "已从云盘移除 $succeeded 首歌曲"
                                succeeded == 0 -> "删除失败"
                                else -> "已从云盘移除 $succeeded 首歌曲，$failed 首失败"
                            }
                        )
                        busy = false
                        batchDeleting = false
                        if (succeeded > 0) selection = TrackSelection()
                    }
                }, danger = true, loading = busy)
            }
        ) {
            Text("确定要删除选中的 ${selectedSongs.size} 首云盘歌曲吗？删除后无法恢复。", color = DesktopColors.TextGray, fontSize = 13.sp)
        }
    }
    deleting?.let { song ->
        var busy by remember(song.songId) { mutableStateOf(false) }
        DesktopDialog(
            title = "从云盘删除",
            onDismiss = { if (!busy) deleting = null },
            width = 360.dp,
            actions = {
                DialogButton("取消", { deleting = null }, enabled = !busy)
                DialogButton("删除", {
                    busy = true
                    scope.launch {
                        val result = library.delete(song)
                        navigator.showMessage(if (result.isSuccess) "已从云盘删除" else "删除失败")
                        deleting = null
                    }
                }, danger = true, loading = busy)
            }
        ) {
            Text("确定要删除「${song.name}」吗？删除后无法恢复。", color = DesktopColors.TextGray, fontSize = 13.sp)
        }
    }
    matching?.let { song ->
        var busy by remember(song.songId) { mutableStateOf(false) }
        SongMatchDialog(
            key = song.songId,
            title = if (song.isUnmatched) "匹配网易云歌曲" else "纠正匹配",
            subtitle = "${song.name} · ${song.artist}",
            initialKeyword = "${song.name} ${song.artist}".trim(),
            currentSongId = song.playSongId.takeUnless { song.isUnmatched },
            search = actions::searchCandidates,
            onPick = { target ->
                if (!busy) {
                    busy = true
                    scope.launch {
                        val result = library.match(song, target)
                        navigator.showMessage(if (result.isSuccess) "匹配成功" else "匹配失败")
                        matching = null
                    }
                }
            },
            onDetach = null,
            onDismiss = { if (!busy) matching = null },
            busy = busy
        )
    }
}

@Composable
private fun CloudHero(state: CloudLibraryState, cover: String?) {
    val quota = state.quota
    Row(Modifier.fillMaxWidth().padding(HeaderPadding), verticalAlignment = Alignment.Bottom) {
        Cover(cover, 200.dp, shape = RoundedCornerShape(6.dp))
        Column(Modifier.weight(1f).padding(start = HeaderPadding)) {
            Text("云盘", color = DesktopColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(
                CLOUD_TITLE,
                color = DesktopColors.TextPrimary,
                fontSize = 48.sp,
                lineHeight = 56.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            if (quota != null) {
                Text(
                    "${quota.totalCount} 首歌曲，已用 ${formatFileSize(quota.usedBytes)} / ${formatFileSize(quota.maxBytes)}",
                    color = DesktopColors.TextGray,
                    fontSize = 14.sp
                )
                LinearProgressIndicator(
                    progress = { quota.usedRatio },
                    modifier = Modifier.padding(top = 8.dp).widthIn(max = QuotaBarWidth).fillMaxWidth().height(4.dp),
                    color = DesktopColors.AccentText,
                    trackColor = DesktopColors.SurfaceLight
                )
            }
        }
    }
}

@Composable
private fun CloudMoreMenu(onPlayNextAll: () -> Unit, onRefresh: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        ActionIcon(MelodiaIcons.MoreHoriz, "更多") { expanded = true }
        DesktopMenu(expanded = expanded, onDismiss = { expanded = false }) {
            MenuItem("全部加入下一首播放", icon = MelodiaIcons.Queue, onClick = {
                expanded = false
                onPlayNextAll()
            })
            MenuItem("刷新", icon = MelodiaIcons.Refresh, onClick = {
                expanded = false
                onRefresh()
            })
        }
    }
}
