package com.lin0721.linmusic.feature.playlist.ui

import com.lin0721.linmusic.core.ui.components.showsPlatformBadge
import com.lin0721.linmusic.core.ui.components.PlatformBadge
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.plugin.isPluginCollectionId
import com.lin0721.linmusic.core.ui.components.PlayPauseIcon
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.CoverPreviewBounds
import com.lin0721.linmusic.core.ui.components.LikedHeartCoverOverlay
import com.lin0721.linmusic.core.ui.components.LocalCoverPreview
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.toCoverPreviewBounds
import com.lin0721.linmusic.core.ui.components.toSizedCoverUrl
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.extractBaseColorFromUrl
import com.lin0721.linmusic.core.ui.theme.headerCoverBase
import com.lin0721.linmusic.core.ui.theme.smoothVerticalGradient
import com.lin0721.linmusic.core.model.PlaylistDetail
import com.lin0721.linmusic.core.ui.theme.themedShadow
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.CheckCircleFilled
import com.lin0721.linmusic.core.ui.icons.Shuffle
import com.lin0721.linmusic.core.ui.icons.AddCircle
import com.lin0721.linmusic.core.ui.icons.CheckCircle
import com.lin0721.linmusic.core.ui.icons.ChevronRight
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.ui.icons.MoreVert
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.core.ui.icons.Comment
import com.lin0721.linmusic.core.ui.components.platformScopedLabel

// ────────────────────────────────────────────────────────────────────────────
// 全出血 Hero（LazyColumn Item 1）
// 封面区包含 overlayHeight 的内边距，使封面在透明 overlay 下方自然显示
// ────────────────────────────────────────────────────────────────────────────
@Composable
fun PlaylistHeaderItem(
    playlist: PlaylistDetail,
    coverSize: Dp,
    progressProvider: () -> Float,
    statusBarHeight: Dp,
    dominantColor: Color,
    onColorCalculated: (Color) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleToggle: () -> Unit,
    isShuffleActive: Boolean,
    isCurrentlyPlayingThis: Boolean,
    isSubscribed: Boolean,
    onSubscribeClick: () -> Unit,
    onCommentsClick: () -> Unit,
    onMoreClick: () -> Unit,
    // "我喜欢的音乐"是系统歌单，收藏/更多这两项对它没有意义，改成分享+下载
    isLikedSongsPlaylistView: Boolean = false,
    // 自建歌单不能收藏自己，隐藏收藏按钮；分享/下载对自建、订阅他人的歌单都通用
    isOwnedPlaylist: Boolean = false,
    onShareClick: () -> Unit = {},
    onDownloadClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    selectedHistoryDate: String = "今天",
    onCreatorClick: (Long) -> Unit = {},
    // 播放按钮在根坐标系下的实时位置（用于顶层叠加的按钮跟手滑动、到位后锁停）
    onPlayButtonPositioned: (Float) -> Unit = {},
    canSubscribe: Boolean = !isLikedSongsPlaylistView && !isOwnedPlaylist && !isPluginCollectionId(playlist.id),
    canComment: Boolean = !isPluginCollectionId(playlist.id),
    canShare: Boolean = !isPluginCollectionId(playlist.id),
    isKugou: Boolean = false,
    overlayLikedHeart: Boolean = false
) {
    val p = S.playlist
    val common = S.common
    var showDescriptionSheet by remember { mutableStateOf(false) }
    var hasDescOverflow by remember(playlist.description) { mutableStateOf(false) }

    val todayStr = remember(p) {
        val cal = java.util.Calendar.getInstance()
        p.historyFullDate(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }
    val displayDateStr = remember(selectedHistoryDate, todayStr, p) {
        if (selectedHistoryDate == "今天") {
            todayStr
        } else {
            val parts = selectedHistoryDate.split("-")
            val y = parts.getOrNull(0)?.toIntOrNull()
            val m = parts.getOrNull(1)?.toIntOrNull()
            val d = parts.getOrNull(2)?.toIntOrNull()
            if (parts.size == 3 && y != null && m != null && d != null) {
                p.historyFullDate(y, m, d)
            } else {
                selectedHistoryDate
            }
        }
    }
    // 只有标题随折叠渐隐（40%-80%），跟顶栏小标题的淡入
    // 区间（60%-100%）有重叠形成交错过渡；创建者/简介/歌曲数/操作按钮不做特殊处理，
    // 当作普通内容随手指滚动划走即可
    val animatedDominant by animateColorAsState(
        targetValue = dominantColor,
        animationSpec = uiTween(800),
        label = "playlist_header_color"
    )
    val gradientTop = headerCoverBase(animatedDominant, 0.35f) ?: MelodiaColors.PageFill
    val bgDark = MelodiaColors.PageFill
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 封面主色余弦平滑过渡到背景色，消除暗阶断层
            .background(Brush.smoothVerticalGradient(from = gradientTop, to = bgDark))
    ) {
        // 封面：与操作区的返回键水平对齐
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusBarHeight + MelodiaSpacing.md, bottom = MelodiaSpacing.md),
            contentAlignment = Alignment.Center
        ) {
            val context = LocalContext.current
            val coverPreview = LocalCoverPreview.current
            val haptic = LocalHapticFeedback.current
            var coverBounds by remember { mutableStateOf<CoverPreviewBounds?>(null) }
            val cachedCoverUrl = playlist.coverImgUrl.toSizedCoverUrl("400y400") ?: ""
            val coverRequest = remember(cachedCoverUrl) {
                ImageRequest.Builder(context)
                    .data(cachedCoverUrl.ifBlank { null })
                    .crossfade(true)
                    .build()
            }
            // 取色跟封面显示解码完全脱钩，单独发一次固定尺寸的请求
            LaunchedEffect(playlist.coverImgUrl) {
                if (playlist.coverImgUrl.isNotEmpty()) {
                    onColorCalculated(extractBaseColorFromUrl(context, playlist.coverImgUrl))
                }
            }
            Box(
                modifier = Modifier
                    .size(coverSize)
                    .onGloballyPositioned { coverBounds = it.toCoverPreviewBounds() }
                    .graphicsLayer {
                        alpha = 1f - (progressProvider() / 0.65f).coerceIn(0f, 1f)
                    }
                    .themedShadow(elevation = 16.dp, shape = RoundedCornerShape(RadiusCompact), clip = false)
                    .clip(RoundedCornerShape(RadiusCompact))
                    .then(
                        if (playlist.coverImgUrl.isNotBlank()) {
                            Modifier.pointerInput(cachedCoverUrl, playlist.name) {
                                detectTapGestures(
                                    onLongPress = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        coverPreview.open(cachedCoverUrl, playlist.name, coverBounds)
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                SubcomposeAsyncImage(
                    model              = coverRequest,
                    contentDescription = playlist.name,
                    contentScale       = ContentScale.Crop,
                    loading            = { CoverPlaceholder() },
                    error              = { CoverPlaceholder() },
                    modifier           = Modifier.fillMaxSize()
                )
                if (overlayLikedHeart && playlist.coverImgUrl.isNotBlank()) {
                    LikedHeartCoverOverlay(coverSize)
                }
            }
        }

        // 歌单信息与操作行：普通内容，随列表正常滚动划走，不做特殊处理
        Column(modifier = Modifier.padding(horizontal = MelodiaSpacing.md)) {
                    Text(playlist.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold,
                        fontSize = 22.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            alpha = 1f - ((progressProvider() - 0.4f) / 0.4f).coerceIn(0f, 1f)
                        })
                    Spacer(Modifier.height(6.dp))
                    if (playlist.id == -1L) {
                        Text(displayDateStr, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    } else if (playlist.id == -2L) {
                        Text(
                            platformScopedLabel(MusicPlatform.NETEASE, p.recordStatsSubtitle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    } else {
                        val creator = playlist.creator
                        val creatorModifier = if (!isKugou && creator != null && creator.userId > 0L) {
                            Modifier.clickable { onCreatorClick(creator.userId) }
                        } else {
                            Modifier
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = creatorModifier
                        ) {
                            if (creator != null) {
                                AsyncImage(
                                    model = if (isKugou) creator.avatarUrl.ifBlank { null } else "${creator.avatarUrl}?param=50y50",
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(creator.nickname, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                            } else {
                                Icon(MelodiaIcons.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isKugou) platformScopedLabel(MusicPlatform.KUGOU, S.artist.tabMusic) else p.madeForYouLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                            }
                            if (isKugou && showsPlatformBadge(MusicPlatform.KUGOU)) {
                                Spacer(Modifier.width(6.dp))
                                PlatformBadge(MusicPlatform.KUGOU)
                            }
                        }
                        val description = playlist.description
                        if (!description.isNullOrBlank()) {
                            Spacer(Modifier.height(MelodiaSpacing.xs))
                            Text(
                                text = description,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { textLayoutResult ->
                                    if (textLayoutResult.hasVisualOverflow) {
                                        hasDescOverflow = true
                                    }
                                },
                                modifier = if (hasDescOverflow) {
                                    Modifier.clickable { showDescriptionSheet = true }
                                } else {
                                    Modifier
                                }
                            )
                            if (hasDescOverflow) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clickable { showDescriptionSheet = true }
                                        .padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = common.expand,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(
                                        imageVector = MelodiaIcons.ChevronRight,
                                        contentDescription = p.expandDescriptionDesc,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(MelodiaSpacing.xs))
                    val playCountFormatted = playlist.playCount.takeIf { it > 0 }?.let { p.formatCompactPlayCount(it) }
                    // trackIds 是完整曲目表，tracks 分页加载中可能少于真实总数；trackIds 为空（专辑/日推等场景）才退回 tracks.size
                    val totalTrackCount = if (playlist.trackIds.isNotEmpty()) playlist.trackIds.size else playlist.tracks.size
                    Text(p.trackCountSummary(totalTrackCount, playCountFormatted), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }

                if (playlist.id != -1L && playlist.id != -2L) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = MelodiaSpacing.sm, end = MelodiaSpacing.md)
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                            if (canSubscribe) {
                                MelodiaIconButton(onClick = onSubscribeClick) {
                                    Icon(
                                        imageVector = if (isSubscribed) MelodiaIcons.CheckCircleFilled else MelodiaIcons.AddCircle,
                                        contentDescription = if (isSubscribed) p.unsubscribeDesc else p.subscribeDesc,
                                        tint = if (isSubscribed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            if (canComment) {
                                MelodiaIconButton(onClick = onCommentsClick) {
                                    Icon(
                                        imageVector = MelodiaIcons.Comment,
                                        contentDescription = p.commentsDesc,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            if (canShare) {
                                MelodiaIconButton(onClick = onShareClick) {
                                    Icon(
                                        imageVector = MelodiaIcons.Share,
                                        contentDescription = p.shareDesc,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            // 订阅他人的歌单不在顶部放下载入口，收进"更多"里；系统歌单和自建歌单顶部保留
                            if ((isLikedSongsPlaylistView || isOwnedPlaylist) && !isKugou) {
                                MelodiaIconButton(onClick = onDownloadClick) {
                                    Icon(
                                        imageVector = MelodiaIcons.Download,
                                        contentDescription = common.download,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            // "更多"固定放最右侧
                            if (!isLikedSongsPlaylistView) {
                                MelodiaIconButton(onClick = onMoreClick) {
                                    Icon(
                                        imageVector = MelodiaIcons.MoreVert,
                                        contentDescription = p.moreDesc,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                            MelodiaIconButton(
                                onClick = onShuffleToggle,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    MelodiaIcons.Shuffle,
                                    p.shufflePlay,
                                    tint = if (isShuffleActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            // 真实按钮永远透明，只用来占位和上报自身位置；
                            // 可见的播放按钮是顶层叠加的那一个，见 PlaylistTopBar 的 PlaylistDockedPlayButton
                            FloatingActionButton(
                                onClick        = onPlayAll,
                                containerColor = MaterialTheme.colorScheme.primary,
                                shape          = CircleShape,
                                modifier       = Modifier
                                    .size(56.dp)
                                    .onGloballyPositioned { coordinates ->
                                        onPlayButtonPositioned(coordinates.positionInRoot().y)
                                    }
                                    .alpha(0f)
                            ) {
                                PlayPauseIcon(
                                    isPlaying = isCurrentlyPlayingThis,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    size = 32.dp,
                                    contentDescription = if (isCurrentlyPlayingThis) p.pauseDesc else p.playDesc
                                )
                            }
                        }
                    }
                }
    }

    if (showDescriptionSheet) {
        PlaylistDescriptionSheet(
            playlist = playlist,
            overlayLikedHeart = overlayLikedHeart,
            onDismiss = { showDescriptionSheet = false }
        )
    }
}
