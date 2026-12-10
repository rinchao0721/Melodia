package com.lin0721.linmusic.feature.music.ui

import android.content.Intent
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.repository.UnifiedFollowNewAlbum
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.components.EmptyState
import com.lin0721.linmusic.core.ui.icons.Album
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.rememberMelodiaGridColumns
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.home.ui.ErrorContent
import com.lin0721.linmusic.feature.home.ui.LoadingIndicator
import com.lin0721.linmusic.feature.newworks.domain.formatPublishDateRelative
import com.lin0721.linmusic.feature.newworks.domain.summaryText
import com.lin0721.linmusic.feature.newworks.ui.ReleaseFeedCard
import com.lin0721.linmusic.feature.newworks.ui.ReleaseOptionsSheet
import com.lin0721.linmusic.feature.playlist.ui.PlaylistImportState
import com.lin0721.linmusic.feature.playlist.ui.PlaylistImportTargetSheet

private const val LOAD_MORE_THRESHOLD = 2
private const val STATE_FADE_MS = 200

// 酷狗首页「音乐 -> 关注新发」：复用网易云发布卡片与更多菜单
@Composable
fun KugouFollowNewContent(
    uiState: KugouFollowNewUiState,
    status: KugouFollowNewStatus,
    importState: PlaylistImportState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onAlbumClick: (UnifiedFollowNewAlbum) -> Unit,
    onTogglePlay: (UnifiedFollowNewAlbum) -> Unit,
    onAddToPlayNext: (UnifiedFollowNewAlbum) -> Unit,
    onPrepareImportTargets: (onReady: () -> Unit) -> Unit,
    onAddToPlaylist: (UnifiedFollowNewAlbum, PlaylistId) -> Unit,
    onCreatePlaylistAndAdd: (UnifiedFollowNewAlbum, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val fadeSpec = uiTween<Float>(STATE_FADE_MS)
    AnimatedContent(
        targetState = uiState,
        contentKey = { it::class },
        transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
        label = "kugou_follow_new_state_fade",
        modifier = modifier.fillMaxSize()
    ) { state ->
        when (state) {
            KugouFollowNewUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingIndicator()
            }

            KugouFollowNewUiState.NotLoggedIn -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(icon = MelodiaIcons.Person, title = S.home.toastLoginKugouFirst)
            }

            KugouFollowNewUiState.Disabled -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(icon = MelodiaIcons.Album, title = S.search.kugouDisabledError)
            }

            KugouFollowNewUiState.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(icon = MelodiaIcons.Album, title = S.home.kugouFollowNewEmpty)
            }

            is KugouFollowNewUiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorContent(message = state.message, onRetry = onRetry)
            }

            is KugouFollowNewUiState.Success -> KugouFollowNewList(
                state = state,
                status = status,
                importState = importState,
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
private fun KugouFollowNewList(
    state: KugouFollowNewUiState.Success,
    status: KugouFollowNewStatus,
    importState: PlaylistImportState,
    onLoadMore: () -> Unit,
    onAlbumClick: (UnifiedFollowNewAlbum) -> Unit,
    onTogglePlay: (UnifiedFollowNewAlbum) -> Unit,
    onAddToPlayNext: (UnifiedFollowNewAlbum) -> Unit,
    onPrepareImportTargets: (onReady: () -> Unit) -> Unit,
    onAddToPlaylist: (UnifiedFollowNewAlbum, PlaylistId) -> Unit,
    onCreatePlaylistAndAdd: (UnifiedFollowNewAlbum, String) -> Unit
) {
    val gridState = rememberLazyGridState()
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

    var optionsAlbum by remember { mutableStateOf<UnifiedFollowNewAlbum?>(null) }
    var importAlbum by remember { mutableStateOf<UnifiedFollowNewAlbum?>(null) }

    var initialBatchLimit by remember { mutableIntStateOf(-1) }
    if (initialBatchLimit < 0 && state.albums.isNotEmpty()) {
        initialBatchLimit = state.albums.size
    }
    val animatedKeys = remember { HashSet<Any>() }

    val nw = S.explore.newWorks
    val context = LocalContext.current
    val columns = rememberMelodiaGridColumns(compact = 1, expandedPortrait = 2, expandedLandscape = 3)

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md),
        contentPadding = PaddingValues(
            start = MelodiaSpacing.md,
            end = MelodiaSpacing.md,
            top = MelodiaSpacing.sm,
            bottom = LocalBottomOverlayInset.current + 16.dp
        ),
        modifier = Modifier.fillMaxSize()
    ) {
        if (state.label.isNotBlank()) {
            item(key = "follow_new_label", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = state.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = MelodiaSpacing.xs)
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
            val itemModifier = rememberFirstAppearModifier(
                key = album.id.canonical,
                index = index,
                animatedKeys = animatedKeys,
                initialBatchLimit = initialBatchLimit
            )
            ReleaseFeedCard(
                title = album.name,
                artistName = album.artistName,
                coverUrl = album.coverUrl,
                timeText = timeText,
                trackSummary = summary,
                playing = status.isAlbumPlaying(album),
                moreDesc = nw.moreDesc,
                addToPlaylistDesc = nw.addToPlaylistDesc,
                playDesc = nw.playDesc,
                pauseDesc = nw.pauseDesc,
                onClick = { onAlbumClick(album) },
                onPlay = { onTogglePlay(album) },
                onAdd = { onPrepareImportTargets { importAlbum = album } },
                onMore = { optionsAlbum = album },
                modifier = itemModifier
            )
        }

        if (state.isLoadingMore) {
            item(key = "loading_more", span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(MelodiaSpacing.md),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                }
            }
        }
    }

    optionsAlbum?.let { album ->
        val subtitle = listOf(album.albumType.trim().ifBlank { nw.typeAlbum }, album.artistName)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        ReleaseOptionsSheet(
            title = album.name,
            subtitle = subtitle,
            coverUrl = album.coverUrl,
            showAddToLibrary = false,
            onDismiss = { optionsAlbum = null },
            onAddToPlayNext = { onAddToPlayNext(album) },
            onAddToPlaylist = { onPrepareImportTargets { importAlbum = album } },
            onShare = {
                val shareText = listOf(album.name, album.artistName).filter { it.isNotBlank() }.joinToString(" - ")
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, nw.shareTitle(nw.typeAlbum)))
            }
        )
    }

    importAlbum?.let { album ->
        PlaylistImportTargetSheet(
            importState = importState,
            onDismiss = { importAlbum = null },
            onSelectTarget = {},
            onCreateAndImport = {},
            onSelectUnifiedTarget = { playlistId ->
                onAddToPlaylist(album, playlistId)
                importAlbum = null
            },
            availablePlatforms = listOf(MusicPlatform.KUGOU),
            onCreateForPlatformAndImport = { name, _ ->
                onCreatePlaylistAndAdd(album, name)
                importAlbum = null
            }
        )
    }
}
