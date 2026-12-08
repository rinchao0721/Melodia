package com.lin0721.linmusic.desktop.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.VolumeDown
import com.lin0721.linmusic.core.ui.icons.VolumeOff
import com.lin0721.linmusic.core.ui.icons.VolumeUp
import com.lin0721.linmusic.desktop.ui.components.TooltipLabel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val VOLUME_THROTTLE_MS = 100L
private const val VOLUME_HOLD_MS = 450L
private val VolumeSliderWidth = 120.dp
private val VolumeTooltipGap = 8.dp
private val FillVolumeIconSize = 16.dp
private val FillVolumeGap = 8.dp

// 桌面端音量控制：播放栏显示单个动态喇叭+滑条；歌词页传 fillWidth=true 显示小喇叭+撑满宽度的滑条
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun VolumeControl(
    volume: Int,
    lastAudible: Int,
    onVolumeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false
) {
    var scrollDeltaAccumulator by remember { mutableStateOf(0f) }
    var isScrollingVolume by remember { mutableStateOf(false) }
    var lastScrollPosition by remember { mutableStateOf<Offset?>(null) }
    var controlWidthPx by remember { mutableStateOf(0) }

    var dragVolume by remember { mutableStateOf<Int?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var lastSentAtMs by remember { mutableStateOf(0L) }
    var pendingEmitVolume by remember { mutableStateOf<Int?>(null) }
    var holdGeneration by remember { mutableStateOf(0) }

    val displayVolume = dragVolume ?: volume
    val currentDisplayVolume by rememberUpdatedState(displayVolume)
    val currentLastAudible by rememberUpdatedState(lastAudible)
    val currentOnVolumeChange by rememberUpdatedState(onVolumeChange)

    fun applyImmediate(target: Int) {
        val clamped = target.coerceIn(0, 100)
        isDragging = false
        pendingEmitVolume = null
        dragVolume = clamped
        holdGeneration++
        lastSentAtMs = System.currentTimeMillis()
        currentOnVolumeChange(clamped)
    }

    LaunchedEffect(isDragging, volume, dragVolume) {
        if (!isDragging && dragVolume != null && volume == dragVolume) {
            dragVolume = null
        }
    }

    LaunchedEffect(holdGeneration, isDragging) {
        if (!isDragging && dragVolume != null) {
            delay(VOLUME_HOLD_MS)
            dragVolume = null
        }
    }

    LaunchedEffect(pendingEmitVolume, isDragging) {
        val pending = pendingEmitVolume ?: return@LaunchedEffect
        if (!isDragging) return@LaunchedEffect
        val waitMs = (VOLUME_THROTTLE_MS - (System.currentTimeMillis() - lastSentAtMs)).coerceAtLeast(0L)
        if (waitMs > 0L) delay(waitMs)
        if (isDragging && pendingEmitVolume != null) {
            val latest = pendingEmitVolume!!
            pendingEmitVolume = null
            lastSentAtMs = System.currentTimeMillis()
            currentOnVolumeChange(latest)
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { controlWidthPx = it.width }
            .onPointerEvent(PointerEventType.Scroll) { event ->
                val deltaY = event.changes.firstOrNull()?.scrollDelta?.y ?: return@onPointerEvent
                if (deltaY == 0f) return@onPointerEvent
                event.changes.forEach { it.consume() }

                isScrollingVolume = true
                lastScrollPosition = event.changes.firstOrNull()?.position

                scrollDeltaAccumulator += deltaY
                val steps = scrollDeltaAccumulator.toInt()
                if (steps != 0) {
                    scrollDeltaAccumulator -= steps
                    val currentVol = currentDisplayVolume
                    val audible = currentLastAudible
                    val newVolume = if (steps < 0) {
                        if (currentVol == 0) {
                            val base = if (audible > 0) audible else 0
                            (base + (-steps - 1) * 5 + if (base == 0) 5 else 0).coerceIn(0, 100)
                        } else {
                            (currentVol - steps * 5).coerceIn(0, 100)
                        }
                    } else {
                        (currentVol - steps * 5).coerceIn(0, 100)
                    }
                    if (newVolume != currentVol) applyImmediate(newVolume)
                }
            }
            .onPointerEvent(PointerEventType.Move) { event ->
                val currentPos = event.changes.firstOrNull()?.position
                val anchor = lastScrollPosition
                if (anchor != null && currentPos != null && (currentPos - anchor).getDistance() > 3f) {
                    isScrollingVolume = false
                    lastScrollPosition = null
                }
            }
            .onPointerEvent(PointerEventType.Exit) {
                isScrollingVolume = false
                lastScrollPosition = null
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            if (fillWidth) Modifier.fillMaxWidth() else Modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarIconButton(
                icon = when {
                    displayVolume == 0 -> MelodiaIcons.VolumeOff
                    fillWidth || displayVolume < 50 -> MelodiaIcons.VolumeDown
                    else -> MelodiaIcons.VolumeUp
                },
                description = if (displayVolume == 0) S.desktop.volumeUnmuteDesc else S.desktop.volumeMuteDesc,
                // 撑满模式的喇叭与滑条两端贴边，视觉上和上方进度条齐边
                size = if (fillWidth) FillVolumeIconSize else SideButtonSize,
                iconSize = if (fillWidth) FillVolumeIconSize else SideIconSize,
                onClick = { applyImmediate(if (displayVolume > 0) 0 else lastAudible) }
            )
            if (fillWidth) Spacer(Modifier.width(FillVolumeGap))
            PlayerSlider(
                value = displayVolume / 100f,
                onValueChange = { fraction ->
                    val target = (fraction * 100).roundToInt().coerceIn(0, 100)
                    isDragging = true
                    dragVolume = target
                    val now = System.currentTimeMillis()
                    if (now - lastSentAtMs >= VOLUME_THROTTLE_MS) {
                        lastSentAtMs = now
                        pendingEmitVolume = null
                        currentOnVolumeChange(target)
                    } else {
                        pendingEmitVolume = target
                    }
                },
                onValueChangeFinished = {
                    val finalVol = pendingEmitVolume ?: dragVolume
                    pendingEmitVolume = null
                    isDragging = false
                    holdGeneration++
                    if (finalVol != null) {
                        lastSentAtMs = System.currentTimeMillis()
                        currentOnVolumeChange(finalVol)
                    }
                },
                modifier = if (fillWidth) Modifier.weight(1f) else Modifier.width(VolumeSliderWidth),
                previewLabel = { "${(it * 100).roundToInt()}%" },
                externalActive = isScrollingVolume
            )
        }

        if (isScrollingVolume && controlWidthPx > 0) {
            val scrollX = lastScrollPosition?.x ?: (controlWidthPx / 2f)
            Box(
                Modifier.align(Alignment.TopStart).layout { measurable, _ ->
                    val placeable = measurable.measure(Constraints())
                    val minX = 0
                    val maxX = (controlWidthPx - placeable.width).coerceAtLeast(0)
                    val left = (scrollX.roundToInt() - placeable.width / 2).coerceIn(minX, maxX)
                    layout(0, 0) {
                        placeable.place(left, -placeable.height - VolumeTooltipGap.roundToPx())
                    }
                }
            ) {
                TooltipLabel("$displayVolume%")
            }
        }
    }
}
