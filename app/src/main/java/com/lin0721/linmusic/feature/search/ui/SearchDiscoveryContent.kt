package com.lin0721.linmusic.feature.search.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.SearchStrings
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.components.AdaptiveContentWidth
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.DiscoverySectionSkeleton
import com.lin0721.linmusic.core.ui.components.ErrorState
import com.lin0721.linmusic.core.ui.components.FilterChipsRow
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.skin.CoverGroup
import com.lin0721.linmusic.core.ui.skin.isCoverBackdrop
import com.lin0721.linmusic.core.ui.theme.FallbackBase
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import com.lin0721.linmusic.core.ui.theme.coverCardFill
import com.lin0721.linmusic.core.ui.theme.coverCardGradient
import com.lin0721.linmusic.core.ui.theme.extractBaseColorFromUrl
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.search.domain.HotSearch
import com.lin0721.linmusic.feature.search.domain.PlaylistTag
import java.util.Locale
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.Fire

internal val tagFallbackColors = listOf(
    Color(0xFF1E3264),
    Color(0xFF8D67AB),
    Color(0xFF148A08),
    Color(0xFFE13300),
    Color(0xFF477D95),
    Color(0xFFE8115B),
    Color(0xFF537AA1),
    Color(0xFF7D4B32),
    Color(0xFF1A6B52),
    Color(0xFFE91429),
)

private const val HOT_LIST_SIZE = 10
private val TagSmallHeight = 72.dp

@Composable
internal fun SearchDiscoveryContent(
    state: DiscoveryUiState,
    featuredTrack: Track?,
    onHotSearchClick: (String) -> Unit,
    onPlayFeatured: () -> Unit,
    onPlaylistTagClick: (String) -> Unit,
    onRetry: () -> Unit,
    discoveryPlatforms: List<MusicPlatform> = emptyList(),
    selectedDiscoveryPlatform: MusicPlatform = MusicPlatform.NETEASE,
    onSelectDiscoveryPlatform: ((MusicPlatform) -> Unit)? = null
) {
    val searchStrings = S.search
    Column(modifier = Modifier.fillMaxSize()) {
        if (discoveryPlatforms.size > 1 && onSelectDiscoveryPlatform != null) {
            FilterChipsRow(
                items = remember(discoveryPlatforms, searchStrings) { discoveryPlatforms.map { searchStrings.platformShortName(it) } },
                selectedIndex = discoveryPlatforms.indexOf(selectedDiscoveryPlatform).coerceAtLeast(0),
                onSelected = { idx -> discoveryPlatforms.getOrNull(idx)?.let(onSelectDiscoveryPlatform) },
                modifier = Modifier.padding(top = MelodiaSpacing.xs, bottom = MelodiaSpacing.xs)
            )
        }
        when (state) {
            DiscoveryUiState.Loading -> {
                Column(modifier = Modifier.fillMaxSize().padding(top = MelodiaSpacing.md)) {
                    DiscoverySectionSkeleton()
                    Spacer(Modifier.height(MelodiaSpacing.lg))
                    DiscoverySectionSkeleton()
                }
            }
            is DiscoveryUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ErrorState(message = state.message, onRetry = onRetry)
                }
            }
            is DiscoveryUiState.Success -> {
                val hotSearches = state.hotSearches.take(HOT_LIST_SIZE)
                val tagGroups = state.playlistTags.chunked(3)
                AdaptiveContentWidth {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = MelodiaSpacing.md,
                            end = MelodiaSpacing.md,
                            top = MelodiaSpacing.sm,
                            bottom = LocalBottomOverlayInset.current + MelodiaSpacing.md
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        hotSearches.firstOrNull()?.let { top ->
                            item(key = "hot_featured") {
                                FeaturedHotCard(
                                    hot = top,
                                    track = featuredTrack,
                                    onClick = { onHotSearchClick(top.keyword) },
                                    onPlay = onPlayFeatured
                                )
                            }
                        }

                        if (hotSearches.size > 1) {
                            item(key = "hot_header") { SectionHeader(searchStrings.hotSearchHeader) }
                            itemsIndexed(hotSearches.drop(1), key = { index, _ -> "hot_${index + 2}" }) { index, hot ->
                                HotSearchRow(
                                    rank = index + 2,
                                    item = hot,
                                    onClick = { onHotSearchClick(hot.keyword) }
                                )
                            }
                        }

                        if (tagGroups.isNotEmpty()) {
                            item(key = "tags_header") { SectionHeader(searchStrings.hotTagsHeader) }
                            itemsIndexed(tagGroups, key = { index, _ -> "tag_group_$index" }) { groupIndex, group ->
                                PlaylistTagGroup(
                                    tags = group,
                                    groupIndex = groupIndex,
                                    onItemClick = { index, _ -> group.getOrNull(index)?.let { onPlaylistTagClick(it.name) } },
                                    modifier = Modifier.padding(bottom = MelodiaSpacing.sm)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = MelodiaSpacing.lg, bottom = MelodiaSpacing.sm)
    )
}

// 底色取首条单曲封面主色
@Composable
private fun FeaturedHotCard(
    hot: HotSearch,
    track: Track?,
    onClick: () -> Unit,
    onPlay: () -> Unit
) {
    val context = LocalContext.current
    val coverUrl = track?.al?.picUrl?.takeIf { it.isNotBlank() }
    var baseColor by remember { mutableStateOf(FallbackBase) }
    LaunchedEffect(coverUrl) {
        baseColor = if (coverUrl != null) extractBaseColorFromUrl(context, coverUrl) else FallbackBase
    }
    val animatedBase by animateColorAsState(baseColor, uiTween(500), label = "featured_hot_base")
    val secondaryText = MelodiaColors.OnCoverCard.copy(alpha = 0.72f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(MelodiaPress.Card, onClick = onClick)
            .clip(MaterialTheme.shapes.medium)
            .background(Brush.horizontalGradient(coverCardGradient(animatedBase, 0.45f)))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(RadiusCompact)),
            contentAlignment = Alignment.Center
        ) {
            if (coverUrl != null) {
                val modelUrl = remember(coverUrl) {
                    if ('?' !in coverUrl && "param=" !in coverUrl && ("126.net" in coverUrl || "163.com" in coverUrl)) {
                        "$coverUrl?param=200y200"
                    } else {
                        coverUrl
                    }
                }
                SubcomposeAsyncImage(
                    model = modelUrl,
                    contentDescription = hot.keyword,
                    contentScale = ContentScale.Crop,
                    loading = { CoverPlaceholder() },
                    error = { CoverPlaceholder() },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(MelodiaColors.OnCoverCard.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        MelodiaIcons.Fire,
                        contentDescription = null,
                        tint = MelodiaColors.OnCoverCard,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        val searchStrings = S.search
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = listOfNotNull(searchStrings.hotSearchNo1Tag, formatHotScore(hot.score, searchStrings)).joinToString(" · "),
                color = secondaryText,
                fontSize = 12.sp
            )
            Text(
                text = hot.keyword,
                color = MelodiaColors.OnCoverCard,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(vertical = 2.dp)
            )
            if (hot.description.isNotBlank()) {
                Text(
                    text = hot.description,
                    color = secondaryText,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (track != null) {
            Spacer(modifier = Modifier.width(MelodiaSpacing.sm))
            MelodiaIconButton(
                onClick = onPlay,
                containerColor = MelodiaColors.OnCoverCard,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    MelodiaIcons.Play,
                    contentDescription = searchStrings.playTrackDesc(track.name),
                    tint = if (isCoverBackdrop(CoverGroup.CARDS)) MelodiaColors.OnCoverCardInverse else coverCardFill(animatedBase, 0.3f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun HotSearchRow(
    rank: Int,
    item: HotSearch,
    onClick: () -> Unit
) {
    val isTop3 = rank <= 3
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(MelodiaPress.Row, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$rank",
            color = if (isTop3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isTop3) FontWeight.Bold else FontWeight.Normal,
            fontSize = 16.sp,
            modifier = Modifier.width(28.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.keyword,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (isTop3) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!item.iconUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    AsyncImage(
                        model = item.iconUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(13.dp).widthIn(max = 32.dp)
                    )
                }
            }
            if (isTop3 && item.description.isNotBlank()) {
                Text(
                    text = item.description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        formatHotScore(item.score, S.search)?.let { score ->
            Spacer(modifier = Modifier.width(MelodiaSpacing.sm))
            Text(
                text = score,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
    }
}

// 每组三张：一大两小，大卡左右交替摆放；末组不足三张时均分一行
@Composable
internal fun PlaylistTagGroup(
    tags: List<PlaylistTag>,
    groupIndex: Int,
    onItemClick: (index: Int, colorIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = MelodiaSpacing.sm
    val bigHeight: Dp = TagSmallHeight * 2 + spacing
    val colorOffset = groupIndex * 3

    if (tags.size < 3) {
        Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            tags.forEachIndexed { index, tag ->
                val colorIndex = colorOffset + index
                PlaylistTagCard(
                    tag = tag,
                    fallbackColor = tagFallbackColors[colorIndex % tagFallbackColors.size],
                    onClick = { onItemClick(index, colorIndex) },
                    modifier = Modifier.weight(1f).height(TagSmallHeight + 24.dp)
                )
            }
        }
        return
    }

    val bigOnLeft = groupIndex % 2 == 0
    Row(
        modifier = modifier.fillMaxWidth().height(bigHeight),
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        val big = @Composable { m: Modifier ->
            PlaylistTagCard(
                tag = tags[0],
                fallbackColor = tagFallbackColors[colorOffset % tagFallbackColors.size],
                onClick = { onItemClick(0, colorOffset) },
                large = true,
                modifier = m
            )
        }
        val smalls = @Composable { m: Modifier ->
            Column(modifier = m, verticalArrangement = Arrangement.spacedBy(spacing)) {
                for (i in 1..2) {
                    val colorIndex = colorOffset + i
                    PlaylistTagCard(
                        tag = tags[i],
                        fallbackColor = tagFallbackColors[colorIndex % tagFallbackColors.size],
                        onClick = { onItemClick(i, colorIndex) },
                        modifier = Modifier.fillMaxWidth().height(TagSmallHeight)
                    )
                }
            }
        }
        if (bigOnLeft) {
            big(Modifier.weight(1.3f).fillMaxHeight())
            smalls(Modifier.weight(1f).fillMaxHeight())
        } else {
            smalls(Modifier.weight(1f).fillMaxHeight())
            big(Modifier.weight(1.3f).fillMaxHeight())
        }
    }
}

@Composable
internal fun PlaylistTagCard(
    tag: PlaylistTag,
    fallbackColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false
) {
    Box(
        modifier = modifier
            .pressable(MelodiaPress.Card, onClick = onClick)
            .clip(RoundedCornerShape(10.dp))
            .background(if (tag.coverUrl.isBlank()) fallbackColor else MaterialTheme.colorScheme.surface)
    ) {
        if (tag.coverUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = tag.coverUrl,
                contentDescription = tag.name,
                contentScale = ContentScale.Crop,
                loading = { CoverPlaceholder() },
                error = { CoverPlaceholder() },
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                        )
                    )
            )
        }
        Text(
            text = tag.name,
            color = Color.White,
            fontSize = if (large) 20.sp else 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        )
    }
}

// 热度格式化，接口缺省为 0 时不显示
private fun formatHotScore(score: Int, searchStrings: SearchStrings): String? =
    if (score <= 0) null else searchStrings.formatCompactCount(score.toLong())
