package com.lin0721.linmusic.desktop.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.platform.UnifiedPlaylist
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.uiSpring
import com.lin0721.linmusic.desktop.ui.components.uiTween
import com.lin0721.linmusic.desktop.ui.search.TagColors
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.feature.music.ui.KugouCategoryPlaylistsUiState
import com.lin0721.linmusic.feature.music.ui.KugouCategoryPlaylistsViewModel
import com.lin0721.linmusic.feature.music.ui.KugouMusicUiState
import com.lin0721.linmusic.feature.music.ui.KugouMusicViewModel

private const val CATEGORY_LOAD_MORE_THRESHOLD = 6
private const val STATE_FADE_MS = 200

// 酷狗歌单二级分类详情页：纯色块头部 + 同级分类胶囊 + CardTile 网格
@Composable
fun KugouCategoryPage(
    parentCategoryId: Int,
    parentCategoryName: String,
    initialCategoryId: Int,
    initialCategoryName: String,
    initialColorIndex: Int,
    musicViewModel: KugouMusicViewModel,
    viewModel: KugouCategoryPlaylistsViewModel,
    onPlaylistClick: (UnifiedPlaylist) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeCategoryId by rememberSaveable(initialCategoryId) { mutableIntStateOf(initialCategoryId) }
    var activeCategoryName by rememberSaveable(initialCategoryName) { mutableStateOf(initialCategoryName) }
    var activeColorIndex by rememberSaveable(initialColorIndex) { mutableIntStateOf(initialColorIndex) }

    LaunchedEffect(Unit) { musicViewModel.loadIfNeeded() }
    LaunchedEffect(activeCategoryId) { viewModel.load(activeCategoryId) }

    val musicState by musicViewModel.uiState.collectAsState()
    val state by viewModel.uiState.collectAsState()

    val siblingCategories = remember(musicState, parentCategoryId) {
        (musicState as? KugouMusicUiState.Success)
            ?.categories
            ?.firstOrNull { it.id == parentCategoryId }
            ?.children
            .orEmpty()
    }
    val headerCoverUrl = (state as? KugouCategoryPlaylistsUiState.Success)
        ?.playlists
        ?.firstOrNull()
        ?.coverUrl
        .orEmpty()
    val targetHeaderColor = TagColors[activeColorIndex.coerceAtLeast(0) % TagColors.size]
    val headerColor by animateColorAsState(
        targetValue = targetHeaderColor,
        animationSpec = uiSpring(),
        label = "kugou_desktop_category_header_color"
    )

    Column(modifier.fillMaxSize()) {
        KugouDesktopCategoryHeader(
            title = activeCategoryName,
            subtitle = parentCategoryName,
            backgroundColor = headerColor,
            decorCoverUrl = headerCoverUrl
        )

        if (siblingCategories.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(siblingCategories, key = { _, sub -> sub.id }) { index, sub ->
                    HomePill(
                        text = sub.name,
                        selected = sub.id == activeCategoryId,
                        onClick = {
                            activeCategoryId = sub.id
                            activeCategoryName = sub.name
                            activeColorIndex = index
                            // 与标题同帧进入加载态，避免旧歌单在新分类下闪现
                            viewModel.load(sub.id)
                        }
                    )
                }
            }
        }

        val fadeSpec = uiTween<Float>(STATE_FADE_MS)
        AnimatedContent(
            targetState = activeCategoryId to state,
            contentKey = { (catId, s) -> "${catId}_${s::class}" },
            transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
            label = "kugou_desktop_category_content",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { (catId, s) ->
            when (s) {
                KugouCategoryPlaylistsUiState.Loading -> HomeTabLoading()

                KugouCategoryPlaylistsUiState.Disabled -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(S.search.kugouDisabledError, color = DesktopColors.TextGray)
                }

                KugouCategoryPlaylistsUiState.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(S.home.kugouMusicEmptyPlaylists, color = DesktopColors.TextGray)
                }

                is KugouCategoryPlaylistsUiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.message, color = DesktopColors.TextGray)
                        Spacer(Modifier.height(8.dp))
                        DialogButton(text = S.common.retry, onClick = viewModel::retry)
                    }
                }

                is KugouCategoryPlaylistsUiState.Success -> {
                    val gridState = rememberLazyGridState()
                    val nearEnd by remember(gridState) {
                        derivedStateOf {
                            val info = gridState.layoutInfo
                            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - CATEGORY_LOAD_MORE_THRESHOLD
                        }
                    }
                    // 只随触底与列表长度触发，加载失败后不会自动连续重试
                    LaunchedEffect(nearEnd, s.playlists.size) {
                        if (nearEnd) viewModel.loadMore()
                    }

                    var initialBatchLimit by remember(catId) { mutableIntStateOf(-1) }
                    if (initialBatchLimit < 0 && s.playlists.isNotEmpty()) {
                        initialBatchLimit = s.playlists.size
                    }
                    val animatedKeys = remember(catId) { HashSet<Any>() }

                    HoverScrollbarBox(gridState) {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Adaptive(CardWidth),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            itemsIndexed(s.playlists, key = { _, playlist -> playlist.id.canonical }) { index, playlist ->
                                val itemModifier = rememberDesktopFirstAppearModifier(
                                    key = "${catId}_${playlist.id.canonical}",
                                    index = index,
                                    animatedKeys = animatedKeys,
                                    initialBatchLimit = initialBatchLimit
                                )
                                Box(itemModifier) {
                                    CardTile(
                                        coverUrl = playlist.coverUrl,
                                        title = playlist.name,
                                        caption = playlist.creator?.nickname.orEmpty(),
                                        onClick = { onPlaylistClick(playlist) }
                                    )
                                }
                            }
                            if (s.isLoadingMore) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = DesktopColors.Accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KugouDesktopCategoryHeader(
    title: String,
    subtitle: String,
    backgroundColor: Color,
    decorCoverUrl: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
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
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(84.dp)
                .rotate(16f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            if (decorCoverUrl.isNotBlank()) {
                Cover(decorCoverUrl, 84.dp, shape = RoundedCornerShape(8.dp))
            }
        }
    }
}
