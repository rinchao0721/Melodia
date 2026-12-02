package com.lin0721.linmusic.feature.player.ui

import com.lin0721.linmusic.core.ui.theme.melodiaNumberStyle

import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.progressScaled
import com.lin0721.linmusic.core.ui.theme.uiTween
import kotlin.math.abs

// 副歌圆点的吸附半径
private val ChorusSnapRadius = 12.dp
private val ChorusDotSize = 6.dp

// 进度条与两端时间：按下即接管手势并跟随手指，松手才真正 seek；
// 副歌圆点播放越过后隐藏，拖动或点按靠近时吸附并震动一次
@Composable
fun ProgressSection(
    currentPositionProvider: () -> Long,
    duration: Long,
    onSeek: (Long) -> Unit,
    chorusStartMs: Long? = null,
    showTime: Boolean = true,
    horizontalPadding: Dp = MelodiaSpacing.lg
) {
    var isSeeking by remember { mutableStateOf(false) }
    // 吸附后的拖动位置
    var seekPosition by remember { mutableFloatStateOf(0f) }
    var isSnappedToChorus by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val currentOnSeek by rememberUpdatedState(onSeek)

    val chorusFraction = if (chorusStartMs != null && duration > 0L && chorusStartMs in 1 until duration) {
        chorusStartMs.toFloat() / duration
    } else null

    val currentPosition = currentPositionProvider()
    val progress = if (duration > 0) {
        if (isSeeking) seekPosition else (currentPosition.toFloat() / duration).coerceIn(0f, 1f)
    } else 0f

    val thumbSize by animateDpAsState(
        targetValue = if (isSeeking) 14.dp else 8.dp,
        animationSpec = uiTween(150),
        label = "thumb_size"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .padding(top = MelodiaSpacing.sm)
    ) {
        var trackWidthPx by remember { mutableFloatStateOf(0f) }
        val density = LocalDensity.current
        val snapRadiusPx = with(density) { ChorusSnapRadius.toPx() }

        fun updateSeek(fraction: Float) {
            val raw = fraction.coerceIn(0f, 1f)
            val snapped = chorusFraction != null && trackWidthPx > 0f &&
                abs(raw - chorusFraction) * trackWidthPx <= snapRadiusPx
            if (snapped && !isSnappedToChorus) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            isSnappedToChorus = snapped
            seekPosition = if (snapped && chorusFraction != null) chorusFraction else raw
        }

        fun endSeek(commit: Boolean) {
            isSeeking = false
            isSnappedToChorus = false
            if (commit) currentOnSeek((seekPosition * duration).toLong())
        }

        // 自定义全宽进度条（两端 0 缩进，精准对齐外边缘与时间）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat() }
                .pointerInput(duration, chorusFraction) {
                    // 点按与拖动合成一套手势并消费全部事件，避免外层列表滚动和下拉关闭中途接手
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (trackWidthPx <= 0f || duration <= 0L) return@awaitEachGesture
                        down.consume()
                        isSeeking = true
                        updateSeek(down.position.x / trackWidthPx)
                        var released = false
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    released = true
                                    break
                                }
                                if (change.positionChanged()) {
                                    updateSeek(change.position.x / trackWidthPx)
                                    change.consume()
                                }
                            }
                        } finally {
                            endSeek(commit = released)
                        }
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            // 背景轨道（满宽 4dp）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(progressScaled(4.dp))
                    .clip(RoundedCornerShape(progressScaled(2.dp)))
                    .background(MelodiaColors.SurfaceLight)
            )

            // 已播放进度轨道（满宽比例）
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(progressScaled(4.dp))
                    .clip(RoundedCornerShape(progressScaled(2.dp)))
                    .background(MelodiaColors.TextPrimary)
            )

            if (trackWidthPx > 0f && chorusFraction != null && progress < chorusFraction) {
                val dotOffsetDp = with(density) {
                    (chorusFraction * trackWidthPx - ChorusDotSize.toPx() / 2f).coerceIn(
                        0f,
                        trackWidthPx - ChorusDotSize.toPx()
                    ).toDp()
                }
                Box(
                    modifier = Modifier
                        .offset(x = dotOffsetDp)
                        .size(ChorusDotSize)
                        .background(MelodiaColors.TextPrimary, CircleShape)
                )
            }

            // 滑块圆点（居中跟随当前进度）
            if (trackWidthPx > 0f) {
                val thumbOffsetDp = with(density) {
                    (progress * trackWidthPx - thumbSize.toPx() / 2f).coerceIn(
                        0f,
                        trackWidthPx - thumbSize.toPx()
                    ).toDp()
                }
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffsetDp)
                        .size(thumbSize)
                        .background(MelodiaColors.TextPrimary, CircleShape)
                )
            }
        }

        if (showTime) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val displayPosition = if (isSeeking) (seekPosition * duration).toLong() else currentPosition
                Text(formatTime(displayPosition), color = MelodiaColors.TextSecondary, fontSize = 13.sp, style = melodiaNumberStyle())
                Text(formatTime(duration), color = MelodiaColors.TextSecondary, fontSize = 13.sp, style = melodiaNumberStyle())
            }
        }
    }
}
