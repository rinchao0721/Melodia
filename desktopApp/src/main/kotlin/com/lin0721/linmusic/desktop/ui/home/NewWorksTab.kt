package com.lin0721.linmusic.desktop.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.ui.components.PlaylistCollectItem
import com.lin0721.linmusic.core.ui.components.PlaylistCollectState
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.DesktopMenu
import com.lin0721.linmusic.desktop.ui.components.HoverReveal
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.MenuItem
import com.lin0721.linmusic.desktop.ui.components.PlayPauseIcon
import com.lin0721.linmusic.desktop.ui.components.SimpleMenuItem
import com.lin0721.linmusic.desktop.ui.components.StateIcon
import com.lin0721.linmusic.desktop.ui.components.SubMenuItem
import com.lin0721.linmusic.desktop.ui.components.sizedCoverUrl
import com.lin0721.linmusic.desktop.ui.library.CreatePlaylistDialog
import com.lin0721.linmusic.desktop.ui.library.EMPTY_NAME_MESSAGE
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.desktop.ui.track.CollectToPlaylistDialog
import com.lin0721.linmusic.feature.newworks.domain.NewWorksRelease
import com.lin0721.linmusic.feature.newworks.domain.typeLabel
import com.lin0721.linmusic.feature.newworks.ui.NewWorksReleaseStatus
import com.lin0721.linmusic.feature.newworks.ui.NewWorksUiState
import com.lin0721.linmusic.feature.playlist.ui.PlaylistImportState
import com.lin0721.linmusic.desktop.ui.components.copyTextToClipboard
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Favorite
import com.lin0721.linmusic.core.ui.icons.FavoriteFilled
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.ui.icons.MoreHoriz
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Share

// 距离末尾还剩几项时提前拉下一页
private const val LOAD_MORE_THRESHOLD = 2
private const val COVER_REQUEST_PX = 640
private const val COVER_BLUR_RADIUS_DP = 10
private const val CARD_ASPECT_RATIO = 0.8f
private val COPY_SUCCESS_MESSAGE: String get() = AppI18n.current.player.share.linkCopiedToast
private val COPY_FAILURE_MESSAGE: String get() = AppI18n.current.desktop.copyFailedToast
private val EdgePadding = 24.dp
private val ReleaseCardMinWidth = 300.dp
private val CardShape = RoundedCornerShape(8.dp)
private val PlayButtonSize = 56.dp
private val MenuWidth = 240.dp

class NewWorksTabActions(
    val onAlbumClick: (id: Long, title: String) -> Unit,
    val onTogglePlay: (NewWorksRelease) -> Unit,
    val onToggleLibrary: (NewWorksRelease) -> Unit,
    val onAddToPlayNext: (NewWorksRelease) -> Unit,
    val onPrepareCollect: (songId: Long, onReady: () -> Unit) -> Unit,
    val onSaveCollection: (songId: Long, items: List<PlaylistCollectItem>) -> Unit,
    val onSaveNewCollection: (name: String, songId: Long) -> Unit,
    val onPrepareImportTargets: (onReady: () -> Unit) -> Unit,
    val onAddToPlaylist: (NewWorksRelease, playlistId: Long) -> Unit,
    val onCreatePlaylistAndAdd: (NewWorksRelease, name: String, isPrivate: Boolean) -> Unit,
    val onRetry: () -> Unit,
    val onLoadMore: () -> Unit
)

// 音乐页「最新」：「最新发布」标题 + 大卡片网格。
// 卡片点击：专辑进专辑页，单曲直接播放；操作按钮悬停才显示
@Composable
fun NewWorksTab(
    uiState: NewWorksUiState,
    gridState: LazyGridState,
    collectState: PlaylistCollectState,
    importState: PlaylistImportState,
    status: NewWorksReleaseStatus,
    actions: NewWorksTabActions
) {
    when (uiState) {
        NewWorksUiState.Loading -> HomeTabLoading()
        is NewWorksUiState.Error -> HomeTabError(uiState.message, actions.onRetry)
        is NewWorksUiState.Success -> {
            if (uiState.releases.isEmpty()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(S.explore.newWorks.emptyTitle, color = DesktopColors.TextPrimary, fontWeight = FontWeight.Bold)
                    Text(
                        S.explore.newWorks.emptySubtitle,
                        color = DesktopColors.TextGray,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                return
            }
            NewWorksGrid(uiState, gridState, collectState, importState, status, actions)
        }
    }
}

@Composable
private fun NewWorksGrid(
    state: NewWorksUiState.Success,
    gridState: LazyGridState,
    collectState: PlaylistCollectState,
    importState: PlaylistImportState,
    status: NewWorksReleaseStatus,
    actions: NewWorksTabActions
) {
    val shouldLoadMore by remember(state.releases.size, state.hasMore, state.isLoadingMore) {
        derivedStateOf {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            state.hasMore && !state.isLoadingMore &&
                lastVisible >= gridState.layoutInfo.totalItemsCount - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) actions.onLoadMore()
    }

    // 弹窗放在网格外层，避免随卡片滚出视口被回收
    var collectSongId by remember { mutableStateOf<Long?>(null) }
    var createPlaylistFor by remember { mutableStateOf<NewWorksRelease?>(null) }
    val navigator = LocalDesktopNavigator.current

    HoverScrollbarBox(gridState) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(ReleaseCardMinWidth),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = EdgePadding, end = EdgePadding, top = 4.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    S.explore.newWorks.latestReleasesTitle,
                    color = DesktopColors.TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            items(state.releases, key = { "${it.isAlbum}_${it.id}" }) { release ->
                val sharePath = if (release.isAlbum) "album" else "song"
                ReleaseCard(
                    title = release.title,
                    subtitle = "${release.typeLabel} • ${release.artistName}",
                    coverUrl = release.coverUrl,
                    inLibrary = status.isInLibrary(release),
                    playing = status.isReleasePlaying(release),
                    showLibraryAction = true,
                    importState = importState,
                    onCardClick = { if (release.isAlbum) actions.onAlbumClick(release.id, release.title) else actions.onTogglePlay(release) },
                    onTogglePlay = { actions.onTogglePlay(release) },
                    onHeartClick = {
                        if (release.isAlbum) {
                            actions.onToggleLibrary(release)
                        } else {
                            actions.onPrepareCollect(release.id) { collectSongId = release.id }
                        }
                    },
                    onToggleLibrary = { actions.onToggleLibrary(release) },
                    onAddToPlayNext = { actions.onAddToPlayNext(release) },
                    onPrepareImportTargets = { actions.onPrepareImportTargets {} },
                    onAddToPlaylist = { playlistId -> actions.onAddToPlaylist(release, playlistId) },
                    onCreatePlaylist = { createPlaylistFor = release },
                    shareText = "https://music.163.com/$sharePath?id=${release.id}"
                )
            }
            if (state.isLoadingMore) {
                item(key = "loading_more", span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DesktopColors.Accent)
                    }
                }
            }
        }
    }

    collectSongId?.let { songId ->
        CollectToPlaylistDialog(
            songId = songId,
            state = collectState,
            onSave = { items ->
                actions.onSaveCollection(songId, items)
                collectSongId = null
            },
            onCreate = { name ->
                actions.onSaveNewCollection(name, songId)
                collectSongId = null
            },
            onDismiss = { collectSongId = null }
        )
    }

    createPlaylistFor?.let { release ->
        CreatePlaylistDialog(
            onDismiss = { createPlaylistFor = null },
            onCreate = { name, isPrivate ->
                actions.onCreatePlaylistAndAdd(release, name, isPrivate)
                createPlaylistFor = null
            },
            onEmptyName = { navigator.showMessage(EMPTY_NAME_MESSAGE) }
        )
    }
}

@Composable
internal fun ReleaseCard(
    title: String,
    subtitle: String,
    coverUrl: String,
    inLibrary: Boolean,
    playing: Boolean,
    showLibraryAction: Boolean = true,
    importState: PlaylistImportState,
    onCardClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onHeartClick: () -> Unit = {},
    onToggleLibrary: () -> Unit = {},
    onAddToPlayNext: () -> Unit,
    onPrepareImportTargets: () -> Unit,
    onAddToPlaylist: (playlistId: Long) -> Unit = {},
    onAddToUnifiedPlaylist: ((PlaylistId) -> Unit)? = null,
    onCreatePlaylist: () -> Unit,
    shareText: String,
    modifier: Modifier = Modifier
) {
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    var menuOpen by remember { mutableStateOf(false) }

    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(CARD_ASPECT_RATIO)
            .clip(CardShape)
            .background(DesktopColors.CoverPlaceholder)
            .hoverable(hoverSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onCardClick)
    ) {
        AsyncImage(
            model = sizedCoverUrl(coverUrl, COVER_REQUEST_PX),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().blur(COVER_BLUR_RADIUS_DP.dp, BlurredEdgeTreatment.Rectangle)
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.75f),
                    0.5f to Color.Black.copy(alpha = 0.15f),
                    1f to Color.Black.copy(alpha = 0.6f)
                )
            )
        )
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Cover(coverUrl, 72.dp, shape = RoundedCornerShape(4.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        title,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            subtitle,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            HoverReveal(revealed = hovered || menuOpen, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(MelodiaIcons.MoreHoriz, contentDescription = S.home.dailyMoreDesc, tint = Color.White)
                        }
                        ReleaseMenu(
                            expanded = menuOpen,
                            onDismiss = { menuOpen = false },
                            inLibrary = inLibrary,
                            showLibraryAction = showLibraryAction,
                            importState = importState,
                            onToggleLibrary = onToggleLibrary,
                            onAddToPlayNext = onAddToPlayNext,
                            onPrepareImportTargets = onPrepareImportTargets,
                            onAddToPlaylist = onAddToPlaylist,
                            onAddToUnifiedPlaylist = onAddToUnifiedPlaylist,
                            onCreatePlaylist = onCreatePlaylist,
                            shareText = shareText
                        )
                    }
                    if (showLibraryAction) {
                        IconButton(onClick = onHeartClick) {
                            StateIcon(inLibrary) { added ->
                                Icon(
                                    imageVector = if (added) MelodiaIcons.FavoriteFilled else MelodiaIcons.Favorite,
                                    contentDescription = if (added) S.playlist.unsubscribeDesc else S.playlist.subscribeDesc,
                                    tint = if (added) DesktopColors.Accent else Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(PlayButtonSize).clip(CircleShape).background(Color.White)
                            .pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onTogglePlay),
                        contentAlignment = Alignment.Center
                    ) {
                        PlayPauseIcon(
                            isPlaying = playing,
                            tint = Color.Black,
                            size = 32.dp,
                            contentDescription = if (playing) S.explore.newWorks.pauseDesc else S.home.dailyPlayButton
                        )
                    }
                }
            }
        }
    }
}

// 「更多」菜单：添加到音乐库 / 加入播放队列 / 加入歌单 ▸ / 下载（暂不可用）/ 分享 ▸
@Composable
private fun ReleaseMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    inLibrary: Boolean,
    showLibraryAction: Boolean,
    importState: PlaylistImportState,
    onToggleLibrary: () -> Unit,
    onAddToPlayNext: () -> Unit,
    onPrepareImportTargets: () -> Unit,
    onAddToPlaylist: (playlistId: Long) -> Unit,
    onAddToUnifiedPlaylist: ((PlaylistId) -> Unit)?,
    onCreatePlaylist: () -> Unit,
    shareText: String
) {
    val navigator = LocalDesktopNavigator.current
    val useUnified = onAddToUnifiedPlaylist != null && importState.unifiedItems.isNotEmpty()

    DesktopMenu(
        expanded = expanded,
        onDismiss = onDismiss,
        width = MenuWidth
    ) {
        if (showLibraryAction) {
            MenuItem(
                text = if (inLibrary) S.explore.newWorks.removeFromLibrary else S.explore.newWorks.addToLibrary,
                icon = if (inLibrary) MelodiaIcons.FavoriteFilled else MelodiaIcons.Favorite,
                onClick = {
                    onDismiss()
                    onToggleLibrary()
                }
            )
        }
        MenuItem(
            text = S.explore.newWorks.addToQueue,
            icon = MelodiaIcons.Queue,
            onClick = {
                onDismiss()
                onAddToPlayNext()
            }
        )
        SubMenuItem(
            text = S.explore.newWorks.addToPlaylist,
            icon = MelodiaIcons.PlaylistAdd,
            width = MenuWidth,
            onOpen = onPrepareImportTargets
        ) {
            SimpleMenuItem(
                text = S.playlist.newPlaylistAction,
                icon = MelodiaIcons.PlaylistAdd,
                onClick = {
                    onDismiss()
                    onCreatePlaylist()
                }
            )
            when {
                importState.isLoading -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = DesktopColors.Accent, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
                useUnified -> importState.unifiedItems.forEach { playlist ->
                    SimpleMenuItem(
                        text = playlist.name,
                        onClick = {
                            onDismiss()
                            onAddToUnifiedPlaylist?.invoke(playlist.id)
                        }
                    )
                }
                importState.items.isEmpty() -> SimpleMenuItem(text = S.social.profile.emptyPlaylistsTitle, enabled = false, onClick = {})
                else -> importState.items.forEach { playlist ->
                    SimpleMenuItem(
                        text = playlist.name,
                        onClick = {
                            onDismiss()
                            onAddToPlaylist(playlist.id)
                        }
                    )
                }
            }
        }
        MenuItem(text = S.desktop.titleBarDownloads, icon = MelodiaIcons.Download, enabled = false, onClick = {})
        SubMenuItem(
            text = S.explore.newWorks.shareAction,
            icon = MelodiaIcons.Share,
            width = MenuWidth
        ) {
            SimpleMenuItem(
                text = S.player.share.copyLinkChip,
                onClick = {
                    onDismiss()
                    navigator.showMessage(if (copyTextToClipboard(shareText)) COPY_SUCCESS_MESSAGE else COPY_FAILURE_MESSAGE)
                }
            )
        }
    }
}
