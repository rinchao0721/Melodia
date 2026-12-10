package com.lin0721.linmusic.feature.music.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.EmptyState
import com.lin0721.linmusic.core.ui.components.FilterChipsRow
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.home.ui.ErrorContent
import com.lin0721.linmusic.feature.home.ui.LoadingIndicator
import com.lin0721.linmusic.feature.search.domain.PlaylistTag
import com.lin0721.linmusic.feature.search.ui.PlaylistTagGroup
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val CATEGORY_FADE_MS = 200
private const val ENTRANCE_DURATION_MS = 220
private const val ENTRANCE_STAGGER_MS = 24L
private const val ENTRANCE_MAX_STAGGER_INDEX = 8

// 酷狗首页「音乐」标签页：一级分类胶囊 + 二级分类拼贴卡片
@Composable
fun KugouMusicContent(
    uiState: KugouMusicUiState,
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
        label = "kugou_music_state_fade",
        modifier = modifier.fillMaxSize()
    ) { state ->
        when (state) {
            KugouMusicUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingIndicator()
            }

            KugouMusicUiState.Disabled -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(icon = MelodiaIcons.Library, title = S.search.kugouDisabledError)
            }

            KugouMusicUiState.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(icon = MelodiaIcons.Library, title = S.home.kugouMusicEmptyCategories)
            }

            is KugouMusicUiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorContent(message = state.message, onRetry = onRetryCategories)
            }

            is KugouMusicUiState.Success -> {
                val selectedCategoryIndex = remember(state.categories, state.selectedCategoryId) {
                    state.categories.indexOfFirst { it.id == state.selectedCategoryId }.coerceAtLeast(0)
                }
                val selectedCategory = state.categories.getOrNull(selectedCategoryIndex)

                Column(modifier = Modifier.fillMaxSize()) {
                    FilterChipsRow(
                        items = state.categories.map { it.name },
                        selectedIndex = selectedCategoryIndex,
                        onSelected = { index ->
                            state.categories.getOrNull(index)?.let { onSelectCategory(it.id) }
                        }
                    )

                    val fadeSpec = uiTween<Float>(CATEGORY_FADE_MS)
                    val slideSpec = uiTween<androidx.compose.ui.unit.IntOffset>(ENTRANCE_DURATION_MS)
                    AnimatedContent(
                        targetState = selectedCategory?.id ?: 0,
                        transitionSpec = {
                            (fadeIn(fadeSpec) + slideInVertically(slideSpec) { 12 }) togetherWith fadeOut(fadeSpec)
                        },
                        label = "kugou_category_fade",
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) { categoryId ->
                        val parentCategory = remember(state.categories, categoryId) {
                            state.categories.firstOrNull { it.id == categoryId }
                        }
                        val subCategories = parentCategory?.children.orEmpty()
                        if (subCategories.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                EmptyState(icon = MelodiaIcons.Library, title = S.home.kugouMusicEmptyCategories)
                            }
                        } else {
                            val subGroups = remember(subCategories) { subCategories.chunked(3) }
                            val animatedKeys = remember(categoryId) { HashSet<Any>() }
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = MelodiaSpacing.md,
                                    end = MelodiaSpacing.md,
                                    top = MelodiaSpacing.md,
                                    bottom = LocalBottomOverlayInset.current + MelodiaSpacing.md
                                ),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(
                                    items = subGroups,
                                    key = { groupIndex, group -> "${categoryId}_${groupIndex}_${group.first().id}" }
                                ) { groupIndex, group ->
                                    val rowKey = "${categoryId}_$groupIndex"
                                    val animModifier = rememberFirstAppearModifier(
                                        key = rowKey,
                                        index = groupIndex,
                                        animatedKeys = animatedKeys,
                                        initialBatchLimit = subGroups.size
                                    )
                                    PlaylistTagGroup(
                                        tags = group.map { PlaylistTag(name = it.name) },
                                        groupIndex = groupIndex,
                                        onItemClick = { index, colorIndex ->
                                            val sub = group.getOrNull(index) ?: return@PlaylistTagGroup
                                            val parent = parentCategory ?: return@PlaylistTagGroup
                                            onSubCategoryClick(sub.id, sub.name, parent.id, parent.name, colorIndex)
                                        },
                                        modifier = animModifier.padding(bottom = MelodiaSpacing.sm)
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

// 仅在首次入场时错峰渐显，滚动回看或分页追加不再重播
@Composable
internal fun rememberFirstAppearModifier(
    key: Any,
    index: Int,
    animatedKeys: MutableSet<Any>,
    initialBatchLimit: Int,
    offsetPx: Float = 18f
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

// 酷狗「音乐」页的封面卡片
@Composable
internal fun KugouCoverCard(
    coverUrl: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    details: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.pressable(MelodiaPress.Card, onClick = onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (coverUrl.isNotBlank()) {
                SubcomposeAsyncImage(
                    model = coverUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    loading = { CoverPlaceholder() },
                    error = { CoverPlaceholder() },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CoverPlaceholder()
            }
        }
        Spacer(Modifier.height(MelodiaSpacing.xs))
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        details()
    }
}

@Composable
internal fun PlayCount(playCount: Long) {
    Spacer(Modifier.height(2.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            MelodiaIcons.Play,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = S.search.formatCompactCount(playCount),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = TextStyle(fontSize = 12.sp, fontFeatureSettings = "tnum"),
            maxLines = 1
        )
    }
}
