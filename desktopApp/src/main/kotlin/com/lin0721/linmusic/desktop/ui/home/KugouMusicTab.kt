package com.lin0721.linmusic.desktop.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.uiTween
import com.lin0721.linmusic.desktop.ui.search.TagColors
import com.lin0721.linmusic.desktop.ui.search.TagTile
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.feature.music.ui.KugouMusicUiState
import com.lin0721.linmusic.feature.search.domain.PlaylistTag
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val CATEGORY_FADE_MS = 200
private const val ENTRANCE_DURATION_MS = 220
private const val ENTRANCE_STAGGER_MS = 20L
private const val ENTRANCE_MAX_STAGGER_INDEX = 10
private val TagGridMinWidth = 180.dp

// 酷狗首页「音乐」页：一级分类胶囊 + 二级分类色块网格
@Composable
fun KugouMusicTab(
    uiState: KugouMusicUiState,
    gridState: LazyGridState,
    onSelectCategory: (Int) -> Unit,
    onSubCategoryClick: (
        categoryId: Int,
        categoryName: String,
        parentCategoryId: Int,
        parentCategoryName: String,
        colorIndex: Int
    ) -> Unit,
    onRetryCategories: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stateFade = uiTween<Float>(CATEGORY_FADE_MS)
    val stateSlide = uiTween<androidx.compose.ui.unit.IntOffset>(ENTRANCE_DURATION_MS)
    AnimatedContent(
        targetState = uiState,
        contentKey = { it::class },
        transitionSpec = {
            (fadeIn(stateFade) + slideInVertically(stateSlide) { 16 }) togetherWith fadeOut(stateFade)
        },
        label = "kugou_desktop_music_state",
        modifier = modifier.fillMaxSize()
    ) { state ->
        when (state) {
            KugouMusicUiState.Loading -> HomeTabLoading()

            KugouMusicUiState.Disabled -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(S.search.kugouDisabledError, color = DesktopColors.TextGray)
            }

            KugouMusicUiState.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(S.home.kugouMusicEmptyCategories, color = DesktopColors.TextGray)
            }

            is KugouMusicUiState.Error -> HomeTabError(state.message, onRetryCategories)

            is KugouMusicUiState.Success -> {
                Column(Modifier.fillMaxSize()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.categories, key = { it.id }) { category ->
                            HomePill(
                                text = category.name,
                                selected = category.id == state.selectedCategoryId,
                                onClick = { onSelectCategory(category.id) }
                            )
                        }
                    }

                    val fadeSpec = uiTween<Float>(CATEGORY_FADE_MS)
                    val slideSpec = uiTween<androidx.compose.ui.unit.IntOffset>(ENTRANCE_DURATION_MS)
                    AnimatedContent(
                        targetState = state.selectedCategoryId,
                        transitionSpec = {
                            (fadeIn(fadeSpec) + slideInVertically(slideSpec) { 12 }) togetherWith fadeOut(fadeSpec)
                        },
                        label = "kugou_desktop_category_fade",
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) { categoryId ->
                        // 淡出中的旧网格保留自己的滚动状态
                        val contentGridState = remember { gridState }
                        val parentCategory = remember(state.categories, categoryId) {
                            state.categories.firstOrNull { it.id == categoryId }
                        }
                        val subCategories = parentCategory?.children.orEmpty()
                        if (subCategories.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(S.home.kugouMusicEmptyCategories, color = DesktopColors.TextGray)
                            }
                        } else {
                            val animatedKeys = remember(categoryId) { HashSet<Any>() }
                            HoverScrollbarBox(contentGridState) {
                                LazyVerticalGrid(
                                    state = contentGridState,
                                    columns = GridCells.Adaptive(TagGridMinWidth),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    itemsIndexed(subCategories, key = { _, sub -> sub.id }) { index, sub ->
                                        val itemModifier = rememberDesktopFirstAppearModifier(
                                            key = "${categoryId}_${sub.id}",
                                            index = index,
                                            animatedKeys = animatedKeys,
                                            initialBatchLimit = subCategories.size
                                        )
                                        Box(itemModifier) {
                                            TagTile(
                                                tag = PlaylistTag(name = sub.name),
                                                color = TagColors[index % TagColors.size],
                                                onClick = {
                                                    val parent = parentCategory ?: return@TagTile
                                                    onSubCategoryClick(sub.id, sub.name, parent.id, parent.name, index)
                                                }
                                            )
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
}

// 仅在首次入场时错峰渐显，滚动回看或分页追加不再重播
@Composable
internal fun rememberDesktopFirstAppearModifier(
    key: Any,
    index: Int,
    animatedKeys: MutableSet<Any>,
    initialBatchLimit: Int,
    offsetPx: Float = 16f
): Modifier {
    val shouldAnimate = remember(key) {
        key !in animatedKeys && index < initialBatchLimit
    }
    if (!shouldAnimate) return Modifier

    val alpha = remember(key) { Animatable(0f) }
    val translateY = remember(key) { Animatable(offsetPx) }
    val alphaSpec = uiTween<Float>(ENTRANCE_DURATION_MS)
    val slideSpec = uiTween<Float>(ENTRANCE_DURATION_MS)

    LaunchedEffect(key) {
        animatedKeys.add(key)
        val delayMs = (index.coerceAtMost(ENTRANCE_MAX_STAGGER_INDEX)) * ENTRANCE_STAGGER_MS
        if (delayMs > 0L) delay(delayMs)
        launch { alpha.animateTo(1f, alphaSpec) }
        launch { translateY.animateTo(0f, slideSpec) }
    }

    return Modifier.graphicsLayer {
        this.alpha = alpha.value
        this.translationY = translateY.value
    }
}
