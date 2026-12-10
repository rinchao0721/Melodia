package com.lin0721.linmusic.desktop.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.repository.UnifiedFollowNewAlbum
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.uiTween
import com.lin0721.linmusic.desktop.ui.library.CreatePlaylistDialog
import com.lin0721.linmusic.desktop.ui.library.EMPTY_NAME_MESSAGE
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.feature.music.ui.KugouFollowNewStatus
import com.lin0721.linmusic.feature.music.ui.KugouFollowNewUiState
import com.lin0721.linmusic.feature.newworks.domain.formatPublishDateRelative
import com.lin0721.linmusic.feature.newworks.domain.summaryText
import com.lin0721.linmusic.feature.playlist.ui.PlaylistImportState

private const val LOAD_MORE_THRESHOLD = 2
private const val STATE_FADE_MS = 200
private val ReleaseCardMinWidth = 300.dp

// 酷狗首页「音乐 -> 关注新发」：复用网易云发布卡片与更多菜单
@Composable
fun KugouFollowNewTab(
    uiState: KugouFollowNewUiState,
    status: KugouFollowNewStatus,
    importState: PlaylistImportState,
    gridState: LazyGridState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onAlbumClick: (UnifiedFollowNewAlbum) -> Unit,
    onTogglePlay: (UnifiedFollowNewAlbum) -> Unit,
    onAddToPlayNext: (UnifiedFollowNewAlbum) -> Unit,
    onPrepareImportTargets: (onReady: () -> Unit) -> Unit,
    onAddToPlaylist: (UnifiedFollowNewAlbum, PlaylistId) -> Unit,
    onCreatePlaylistAndAdd: (UnifiedFollowNewAlbum, String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val fadeSpec = uiTween<Float>(STATE_FADE_MS)
    AnimatedContent(
        targetState = uiState,
        contentKey = { it::class },
        transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
        label = "kugou_desktop_follow_new_state",
        modifier = modifier.fillMaxSize()
    ) { state ->
        when (state) {
            KugouFollowNewUiState.Loading -> HomeTabLoading()

            KugouFollowNewUiState.NotLoggedIn -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(S.home.toastLoginKugouFirst, color = DesktopColors.TextGray)
            }

            KugouFollowNewUiState.Disabled -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(S.search.kugouDisabledError, color = DesktopColors.TextGray)
            }

            KugouFollowNewUiState.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(S.home.kugouFollowNewEmpty, color = DesktopColors.TextGray)
            }

            is KugouFollowNewUiState.Error -> HomeTabError(state.message, onRetry)

            is KugouFollowNewUiState.Success -> KugouFollowNewGrid(
                state = state,
                status = status,
                importState = importState,
                gridState = gridState,
                onLoadMore = onLoadMore,
                onAlbumClick = onAlbumClick,
                onTogglePlay = onTogglePlay,
                onAddToPlayNext = onAddToPlayNext,
                onPrepareImportTargets = onPrepareImportTargets,
                onAddToPlaylist = onAddToPlaylist,
                onCreatePlaylistAndAdd = onCreatePlaylistAndAdd
            )
        }
    }
}

@Composable
private fun KugouFollowNewGrid(
    state: KugouFollowNewUiState.Success,
    status: KugouFollowNewStatus,
    importState: PlaylistImportState,
    gridState: LazyGridState,
    onLoadMore: () -> Unit,
    onAlbumClick: (UnifiedFollowNewAlbum) -> Unit,
    onTogglePlay: (UnifiedFollowNewAlbum) -> Unit,
    onAddToPlayNext: (UnifiedFollowNewAlbum) -> Unit,
    onPrepareImportTargets: (onReady: () -> Unit) -> Unit,
    onAddToPlaylist: (UnifiedFollowNewAlbum, PlaylistId) -> Unit,
    onCreatePlaylistAndAdd: (UnifiedFollowNewAlbum, String, Boolean) -> Unit
) {
    val nearEnd by remember(gridState) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(nearEnd, state.albums.size) {
        if (nearEnd) onLoadMore()
    }

    var createPlaylistFor by remember { mutableStateOf<UnifiedFollowNewAlbum?>(null) }
    val navigator = LocalDesktopNavigator.current
    val nw = S.explore.newWorks

    var initialBatchLimit by remember { mutableIntStateOf(-1) }
    if (initialBatchLimit < 0 && state.albums.isNotEmpty()) {
        initialBatchLimit = state.albums.size
    }
    val animatedKeys = remember { HashSet<Any>() }

    HoverScrollbarBox(gridState) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(ReleaseCardMinWidth),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (state.label.isNotBlank()) {
                item(key = "follow_new_label", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = state.label,
                        color = DesktopColors.TextGray,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            itemsIndexed(state.albums, key = { _, album -> album.id.canonical }) { index, album ->
                val timeText = remember(album.publishDate, nw) {
                    formatPublishDateRelative(album.publishDate, System.currentTimeMillis(), strings = nw)
                }
                val summary = remember(album.albumType, album.songCount, nw) {
                    album.summaryText(nw)
                }
                val subtitle = listOf(summary, album.artistName, timeText)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                val itemModifier = rememberDesktopFirstAppearModifier(
                    key = album.id.canonical,
                    index = index,
                    animatedKeys = animatedKeys,
                    initialBatchLimit = initialBatchLimit
                )
                Box(itemModifier) {
                    ReleaseCard(
                        title = album.name,
                        subtitle = subtitle,
                        coverUrl = album.coverUrl,
                        inLibrary = false,
                        playing = status.isAlbumPlaying(album),
                        showLibraryAction = false,
                        importState = importState,
                        onCardClick = { onAlbumClick(album) },
                        onTogglePlay = { onTogglePlay(album) },
                        onAddToPlayNext = { onAddToPlayNext(album) },
                        onPrepareImportTargets = { onPrepareImportTargets {} },
                        onAddToUnifiedPlaylist = { playlistId -> onAddToPlaylist(album, playlistId) },
                        onCreatePlaylist = { createPlaylistFor = album },
                        shareText = listOf(album.name, album.artistName).filter { it.isNotBlank() }.joinToString(" - ")
                    )
                }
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

    createPlaylistFor?.let { album ->
        CreatePlaylistDialog(
            onDismiss = { createPlaylistFor = null },
            onCreate = { name, isPrivate ->
                onCreatePlaylistAndAdd(album, name, isPrivate)
                createPlaylistFor = null
            },
            onEmptyName = { navigator.showMessage(EMPTY_NAME_MESSAGE) }
        )
    }
}
