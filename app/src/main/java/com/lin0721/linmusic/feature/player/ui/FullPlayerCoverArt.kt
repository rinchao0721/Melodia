package com.lin0721.linmusic.feature.player.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.player.playSourceText
import com.lin0721.linmusic.core.ui.components.CoverPreviewBounds
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.SwipeQueueTarget
import com.lin0721.linmusic.core.ui.components.SwipeToSkipCover
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaPlayerPanelAtStart
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.feature.listentogether.ui.ListenTogetherTitleLabel
import com.lin0721.linmusic.feature.listentogether.ui.ListenTogetherViewModel
import org.koin.androidx.compose.koinViewModel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Fullscreen
import com.lin0721.linmusic.core.ui.icons.ChevronDown
import com.lin0721.linmusic.core.ui.icons.MoreVert
import com.lin0721.linmusic.core.ui.icons.Sidebar

private val SidebarToggleGap = 4.dp

data class MvTargetBounds(
    val widthPx: Float,
    val heightPx: Float,
    val centerYPx: Float
)

// 封面区：播放来源标题栏 + 方形封面
@Composable
fun FullPlayerCoverArt(
    coverUrl: String,
    playContext: String?,
    podcastRadioName: String = "",
    onClose: () -> Unit,
    onMoreClick: () -> Unit = {},
    previousCoverUrl: String? = null,
    nextCoverUrl: String? = null,
    onSwipeToPrevious: () -> Unit = {},
    onSwipeToNext: () -> Unit = {},
    currentKey: Any,
    previousKey: Any? = null,
    nextKey: Any? = null,
    queueTarget: SwipeQueueTarget? = null,
    // 在默认左右留白之外再内缩的距离，封面随之居中缩小
    coverExtraInset: Dp = 0.dp,
    // 封面默认基础水平边距，默认 MelodiaSpacing.lg (24dp)，关闭小歌词时可自适应缩窄以放大封面
    baseCoverPadding: Dp = MelodiaSpacing.lg,
    // 平板常驻面板用：侧栏与全屏互切，为 null 时不显示该按钮
    onToggleSidebarFullscreen: (() -> Unit)? = null,
    isSidebarFullscreen: Boolean = false,
    onPlaylistClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onCancelSwipe: () -> Boolean = { false },
    onCoverLongClick: ((CoverPreviewBounds?) -> Unit)? = null,
    dynamicCoverProgressProvider: () -> Float = { 0f },
    dynamicCoverSlotHeightPxProvider: () -> Int = { -1 },
    viewportCoordinatesProvider: () -> LayoutCoordinates? = { null },
    mvTargetBoundsProvider: () -> MvTargetBounds? = { null },
    staticCoverInteractive: Boolean = true,
    onSourceBarHeightChanged: (Int) -> Unit = {},
    dynamicCoverEnabled: Boolean = false,
    dynamicCoverUrl: String? = null,
    dynamicCoverCacheKey: String? = null,
    isDynamicCoverPlaying: Boolean = false,
    onDynamicCoverPlaybackFailed: (String) -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = MelodiaSpacing.md, bottom = MelodiaSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FullPlayerSourceBar(
            playContext = playContext,
            podcastRadioName = podcastRadioName,
            onClose = onClose,
            onMoreClick = onMoreClick,
            onToggleSidebarFullscreen = onToggleSidebarFullscreen,
            isSidebarFullscreen = isSidebarFullscreen,
            onPlaylistClick = onPlaylistClick,
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .onSizeChanged { onSourceBarHeightChanged(it.height) }
                .padding(horizontal = MelodiaSpacing.lg)
        )

        var coverContainerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

        // 槽位节点常驻，仅在布局/图层阶段读取过渡进度，避免每帧整页重组或节点重建
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val p = dynamicCoverProgressProvider().coerceIn(0f, 1f)
                    val childConstraints = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                    val placeable = measurable.measure(childConstraints)
                    val staticHeightPx = placeable.height
                    val dynamicHeightPx = dynamicCoverSlotHeightPxProvider()
                    val targetHeightPx = if (dynamicHeightPx >= 0) dynamicHeightPx else staticHeightPx
                    val slotHeightPx = if (p <= 0f) {
                        staticHeightPx
                    } else {
                        (staticHeightPx + (targetHeightPx - staticHeightPx) * p)
                            .roundToInt()
                            .coerceAtLeast(0)
                    }
                    layout(constraints.maxWidth, slotHeightPx) {
                        placeable.placeRelative(0, 0)
                    }
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(44.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coverContainerCoords = it }
                ) {
                    val motion = LocalUiMotion.current
                    var isBoxDynamicCoverReady by remember { mutableStateOf(false) }
                    LaunchedEffect(dynamicCoverEnabled, dynamicCoverUrl) {
                        if (!dynamicCoverEnabled || dynamicCoverUrl.isNullOrBlank()) {
                            isBoxDynamicCoverReady = false
                        }
                    }
                    val showBoxDynamicCover = dynamicCoverEnabled && !dynamicCoverUrl.isNullOrBlank() && isBoxDynamicCoverReady
                    val boxDynamicCoverAlpha by animateFloatAsState(
                        targetValue = if (showBoxDynamicCover) 1f else 0f,
                        animationSpec = motion.tween(durationMillis = if (showBoxDynamicCover) 380 else 260),
                        label = "box_dynamic_cover_alpha"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val p = dynamicCoverProgressProvider().coerceIn(0f, 1f)
                                if (p <= 0f) {
                                    alpha = 1f
                                    scaleX = 1f
                                    scaleY = 1f
                                    translationX = 0f
                                    translationY = 0f
                                    return@graphicsLayer
                                }
                                val vpCoords = viewportCoordinatesProvider()?.takeIf { it.isAttached }
                                val cvCoords = coverContainerCoords?.takeIf { it.isAttached }
                                if (vpCoords != null && cvCoords != null &&
                                    cvCoords.size.height > 0 && vpCoords.size.width > 0 && vpCoords.size.height > 0
                                ) {
                                    val vpWidth = vpCoords.size.width.toFloat()
                                    val vpHeight = vpCoords.size.height.toFloat()
                                    // SwipeToSkipCover 内含左右边距与 1:1 比例，高度即方形封面边长
                                    val coverEdge = cvCoords.size.height.toFloat()
                                    val topLeft = vpCoords.localPositionOf(cvCoords, Offset.Zero)
                                    val coverCenterX = topLeft.x + cvCoords.size.width / 2f
                                    val coverCenterY = topLeft.y + coverEdge / 2f
                                    val customBounds = mvTargetBoundsProvider()
                                    val targetW = customBounds?.widthPx ?: vpWidth
                                    val targetH = customBounds?.heightPx ?: vpHeight
                                    val targetCenterY = customBounds?.centerYPx ?: (vpHeight / 2f)
                                    val targetScale = maxOf(targetW / coverEdge, targetH / coverEdge).coerceAtLeast(1f)
                                    val scale = 1f + (targetScale - 1f) * p
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = (vpWidth / 2f - coverCenterX) * p
                                    translationY = (targetCenterY - coverCenterY) * p
                                }
                                // 进度后半段淡出露出下方全屏 MV 视频
                                alpha = (1f - ((p - 0.5f) / 0.5f)).coerceIn(0f, 1f)
                            }
                    ) {
                        SwipeToSkipCover(
                            coverUrl = coverUrl,
                            previousCoverUrl = previousCoverUrl,
                            nextCoverUrl = nextCoverUrl,
                            onConfirmPrevious = onSwipeToPrevious,
                            onConfirmNext = onSwipeToNext,
                            currentKey = currentKey,
                            previousKey = previousKey,
                            nextKey = nextKey,
                            contentPadding = baseCoverPadding + coverExtraInset,
                            contentScale = ContentScale.Crop,
                            shape = RoundedCornerShape(RadiusCompact),
                            elevation = 6.dp,
                            modifier = Modifier.fillMaxWidth(),
                            onCancelPending = onCancelSwipe,
                            queueTarget = queueTarget,
                            onLongClick = onCoverLongClick,
                            gesturesEnabled = staticCoverInteractive,
                            primaryOverlay = if (dynamicCoverEnabled || boxDynamicCoverAlpha > 0f) {
                                {
                                    DynamicCoverBackground(
                                        videoUrl = if (dynamicCoverEnabled) dynamicCoverUrl else null,
                                        cacheKey = if (dynamicCoverEnabled) dynamicCoverCacheKey else null,
                                        shouldPlay = isDynamicCoverPlaying,
                                        onVideoReadyChanged = { isBoxDynamicCoverReady = it },
                                        onPlaybackFailed = onDynamicCoverPlaybackFailed,
                                        alphaProvider = { boxDynamicCoverAlpha },
                                        showScrim = false,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
    }
}

// 播放来源标题栏：侧栏/全屏切换、收起、播放来源、全屏歌词、更多
@Composable
fun FullPlayerSourceBar(
    playContext: String?,
    onClose: () -> Unit,
    onMoreClick: () -> Unit,
    onToggleSidebarFullscreen: (() -> Unit)?,
    isSidebarFullscreen: Boolean,
    onFullscreenLyricsClick: (() -> Unit)? = null,
    podcastRadioName: String = "",
    onPlaylistClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FullPlayerCollapseButtons(onClose, onToggleSidebarFullscreen, isSidebarFullscreen)
        FullPlayerSourceLabel(
            playContext = playContext,
            podcastRadioName = podcastRadioName,
            onPlaylistClick = onPlaylistClick,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onFullscreenLyricsClick != null) {
                MelodiaIconButton(
                    onClick = onFullscreenLyricsClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        MelodiaIcons.Fullscreen,
                        contentDescription = S.player.core.fullscreenLyricsDesc,
                        tint = MelodiaColors.TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(SidebarToggleGap))
            } else if (onToggleSidebarFullscreen != null) {
                // 左侧有切换按钮且右侧无全屏按钮时补等宽留白，播放来源标题保持居中
                Spacer(modifier = Modifier.width(32.dp + SidebarToggleGap))
            }
            FullPlayerMoreButton(onMoreClick)
        }
    }
}

// 侧栏 / 全屏切换与收起按钮；插件布局的 collapseButton 也用它
@Composable
fun FullPlayerCollapseButtons(
    onClose: () -> Unit,
    onToggleSidebarFullscreen: (() -> Unit)?,
    isSidebarFullscreen: Boolean,
    modifier: Modifier = Modifier
) {
    val isPanelAtStart = LocalMelodiaPlayerPanelAtStart.current
    val coreStrings = S.player.core
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (onToggleSidebarFullscreen != null) {
            MelodiaIconButton(
                onClick = onToggleSidebarFullscreen,
                modifier = Modifier
                    .size(32.dp)
                    .offset(x = (-4).dp)
            ) {
                // 图标里的侧栏画在右侧，面板停靠左侧时水平翻转
                Icon(
                    if (isSidebarFullscreen) MelodiaIcons.Sidebar else MelodiaIcons.Sidebar,
                    contentDescription = if (isSidebarFullscreen) coreStrings.collapseSidebarDesc else coreStrings.expandFullscreenDesc,
                    tint = MelodiaColors.TextPrimary,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer { scaleX = if (isPanelAtStart) -1f else 1f }
                )
            }
            Spacer(modifier = Modifier.width(SidebarToggleGap))
        }
        MelodiaIconButton(
            onClick = onClose,
            modifier = Modifier
                .size(32.dp)
                .offset(x = (-4).dp)
        ) {
            Icon(
                MelodiaIcons.ChevronDown,
                contentDescription = null,
                tint = MelodiaColors.TextPrimary,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

// 播放来源，点击跳转到来源歌单
@Composable
fun FullPlayerSourceLabel(
    playContext: String?,
    podcastRadioName: String,
    onPlaylistClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val motion = LocalUiMotion.current
    val listenTogether: ListenTogetherViewModel = koinViewModel()
    val roomState by listenTogether.state.collectAsState()
    if (roomState.active) {
        ListenTogetherTitleLabel(roomState, onClick = listenTogether::openRoom, modifier = modifier)
        return
    }
    AnimatedContent(
        targetState = playContext,
        transitionSpec = {
            (fadeIn(animationSpec = motion.tween(260)) +
                    slideInVertically(animationSpec = motion.tween(260)) { height -> height / 3 })
                .togetherWith(
                    fadeOut(animationSpec = motion.tween(200)) +
                            slideOutVertically(animationSpec = motion.tween(200)) { height -> -height / 3 }
                ).using(
                    SizeTransform(
                        clip = false,
                        sizeAnimationSpec = { _, _ -> motion.tween(280) }
                    )
                )
        },
        label = "play_source_transition",
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) { context ->
        // 订阅语言变化，保证切换语言后来源文案即时刷新
        S.player.core
        val (sourceText, detailText) = playSourceText(context, podcastRadioName)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = if (onPlaylistClick != null) {
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onPlaylistClick)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            } else Modifier
        ) {
            Text(
                text = sourceText,
                color = MelodiaColors.TextPrimary.copy(alpha = 0.6f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (detailText != null) {
                Text(
                    text = "“$detailText”",
                    color = MelodiaColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun FullPlayerMoreButton(onMoreClick: () -> Unit, modifier: Modifier = Modifier) {
    MelodiaIconButton(
        onClick = onMoreClick,
        modifier = modifier
            .size(32.dp)
            .offset(x = 4.dp)
    ) {
        Icon(
            MelodiaIcons.MoreVert,
            contentDescription = null,
            tint = MelodiaColors.TextPrimary,
            modifier = Modifier.size(24.dp)
        )
    }
}
