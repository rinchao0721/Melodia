package com.lin0721.linmusic.feature.music.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.platform.UnifiedPlaylist
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.DiscoverySectionSkeleton
import com.lin0721.linmusic.core.ui.components.EmptyState
import com.lin0721.linmusic.core.ui.components.ErrorState
import com.lin0721.linmusic.core.ui.components.FilterChipsRow
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.rememberMelodiaGridColumns
import com.lin0721.linmusic.core.ui.theme.uiSpring
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.search.ui.CategoryBackButton
import com.lin0721.linmusic.feature.search.ui.tagFallbackColors
import org.koin.androidx.compose.koinViewModel

private const val LOAD_MORE_THRESHOLD = 3
private const val HEADER_EXPAND_MS = 240
private const val STATE_FADE_MS = 200

// 酷狗歌单二级分类详情页：纯色块头部（铺到状态栏下）+ 同级分类胶囊 + 两列歌单网格
@Composable
fun KugouCategoryScreen(
    parentCategoryId: Int,
    parentCategoryName: String,
    initialCategoryId: Int,
    initialCategoryName: String,
    initialColorIndex: Int,
    musicViewModel: KugouMusicViewModel = koinViewModel(),
    viewModel: KugouCategoryPlaylistsViewModel = koinViewModel(),
    onBack: () -> Unit,
    onPlaylistClick: (UnifiedPlaylist) -> Unit
) {
    val musicState by musicViewModel.uiState.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var activeCategoryId by rememberSaveable(initialCategoryId) { mutableIntStateOf(initialCategoryId) }
    var activeCategoryName by rememberSaveable(initialCategoryName) { mutableStateOf(initialCategoryName) }
    var activeColorIndex by rememberSaveable(initialColorIndex) { mutableIntStateOf(initialColorIndex) }
    var headerRevealed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        headerRevealed = true
        musicViewModel.loadIfNeeded()
    }
    LaunchedEffect(activeCategoryId) {
        viewModel.load(activeCategoryId)
    }

    val siblingCategories = remember(musicState, parentCategoryId) {
        (musicState as? KugouMusicUiState.Success)
            ?.categories
            ?.firstOrNull { it.id == parentCategoryId }
            ?.children
            .orEmpty()
    }
    val selectedChipIndex = remember(siblingCategories, activeCategoryId) {
        siblingCategories.indexOfFirst { it.id == activeCategoryId }.coerceAtLeast(0)
    }
    val headerCoverUrl = (uiState as? KugouCategoryPlaylistsUiState.Success)
        ?.playlists
        ?.firstOrNull()
        ?.coverUrl
        .orEmpty()
    val targetHeaderColor = tagFallbackColors[activeColorIndex.coerceAtLeast(0) % tagFallbackColors.size]
    val headerColor by animateColorAsState(
        targetValue = targetHeaderColor,
        animationSpec = uiSpring(),
        label = "kugou_category_header_color"
    )

    Box(modifier = Modifier.fillMaxSize().background(MelodiaColors.PageFill)) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = headerRevealed,
                enter = expandVertically(
                    animationSpec = uiTween(HEADER_EXPAND_MS),
                    expandFrom = Alignment.Top
                ) + fadeIn(uiTween(HEADER_EXPAND_MS))
            ) {
                KugouCategoryColorHeader(
                    title = activeCategoryName,
                    subtitle = parentCategoryName,
                    backgroundColor = headerColor,
                    decorCoverUrl = headerCoverUrl
                )
            }

            if (siblingCategories.isNotEmpty()) {
                FilterChipsRow(
                    items = siblingCategories.map { it.name },
                    selectedIndex = selectedChipIndex,
                    onSelected = { index ->
                        val target = siblingCategories.getOrNull(index) ?: return@FilterChipsRow
                        activeCategoryId = target.id
                        activeCategoryName = target.name
                        activeColorIndex = index
                        // 与标题同帧进入加载态，避免旧歌单在新分类下闪现
                        viewModel.load(target.id)
                    },
                    modifier = Modifier.padding(bottom = MelodiaSpacing.xs)
                )
            }

            val fadeSpec = uiTween<Float>(STATE_FADE_MS)
            AnimatedContent(
                targetState = activeCategoryId to uiState,
                contentKey = { (catId, state) -> "${catId}_${state::class}" },
                transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                label = "kugou_category_content_fade",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { (catId, state) ->
                when (state) {
                    KugouCategoryPlaylistsUiState.Loading -> Column(
                        modifier = Modifier.fillMaxSize().padding(top = MelodiaSpacing.md)
                    ) {
                        DiscoverySectionSkeleton()
                        Spacer(Modifier.height(MelodiaSpacing.lg))
                        DiscoverySectionSkeleton()
                    }

                    KugouCategoryPlaylistsUiState.Disabled -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(icon = MelodiaIcons.Library, title = S.search.kugouDisabledError)
                    }

                    KugouCategoryPlaylistsUiState.Empty -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(icon = MelodiaIcons.Library, title = S.home.kugouMusicEmptyPlaylists)
                    }

                    is KugouCategoryPlaylistsUiState.Error -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        ErrorState(message = state.message, onRetry = { viewModel.retry() })
                    }

                    is KugouCategoryPlaylistsUiState.Success -> {
                        val gridState = rememberLazyGridState()
                        val nearEnd by remember(gridState) {
                            derivedStateOf {
                                val info = gridState.layoutInfo
                                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                                info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - LOAD_MORE_THRESHOLD
                            }
                        }
                        // 只随触底与列表长度触发，加载失败后不会自动连续重试
                        LaunchedEffect(nearEnd, state.playlists.size) {
                            if (nearEnd) viewModel.loadMore()
                        }

                        var initialBatchLimit by remember(catId) { mutableIntStateOf(-1) }
                        if (initialBatchLimit < 0 && state.playlists.isNotEmpty()) {
                            initialBatchLimit = state.playlists.size
                        }
                        val animatedKeys = remember(catId) { HashSet<Any>() }

                        val columns = rememberMelodiaGridColumns(compact = 2, expandedPortrait = 4, expandedLandscape = 6)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            state = gridState,
                            horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm),
                            contentPadding = PaddingValues(
                                start = MelodiaSpacing.md,
                                end = MelodiaSpacing.md,
                                top = MelodiaSpacing.sm,
                                bottom = LocalBottomOverlayInset.current + 16.dp
                            ),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(
                                items = state.playlists,
                                key = { _, playlist -> playlist.id.canonical }
                            ) { index, playlist ->
                                val itemModifier = rememberFirstAppearModifier(
                                    key = "${catId}_${playlist.id.canonical}",
                                    index = index,
                                    animatedKeys = animatedKeys,
                                    initialBatchLimit = initialBatchLimit
                                )
                                KugouCoverCard(
                                    coverUrl = playlist.coverUrl,
                                    title = playlist.name,
                                    onClick = { onPlaylistClick(playlist) },
                                    modifier = itemModifier
                                ) {
                                    if (playlist.playCount > 0L) {
                                        PlayCount(playlist.playCount)
                                    }
                                }
                            }

                            if (state.isLoadingMore) {
                                item(key = "loading_more", span = { GridItemSpan(maxLineSpan) }) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(MelodiaSpacing.md),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        CategoryBackButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart))
    }
}

@Composable
private fun KugouCategoryColorHeader(
    title: String,
    subtitle: String,
    backgroundColor: Color,
    decorCoverUrl: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .statusBarsPadding()
            .padding(start = MelodiaSpacing.md, end = MelodiaSpacing.lg, top = 56.dp, bottom = MelodiaSpacing.lg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = MelodiaSpacing.md)) {
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(76.dp)
                    .rotate(16f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                if (decorCoverUrl.isNotBlank()) {
                    SubcomposeAsyncImage(
                        model = decorCoverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        loading = { CoverPlaceholder() },
                        error = { CoverPlaceholder() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
