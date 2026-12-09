package com.lin0721.linmusic.desktop.ui.track

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lin0721.linmusic.desktop.ui.components.HoverReveal
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import java.awt.Cursor

internal val COLUMN_RESIZE_HANDLE_WIDTH = 8.dp
private const val DOUBLE_CLICK_TIMEOUT_MS = 320L

// 列表头列间分隔线手柄：悬停表头时显现，支持水平拖动调宽与双击恢复默认
@Composable
internal fun TrackColumnResizeHandle(
    headerHovered: Boolean,
    onDragStart: () -> Unit,
    onDrag: (delta: Dp) -> Unit,
    onDragEnd: () -> Unit,
    onDoubleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val hoverSource = remember { MutableInteractionSource() }
    val handleHovered by hoverSource.collectIsHoveredAsState()
    var dragging by remember { mutableStateOf(false) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDoubleClick by rememberUpdatedState(onDoubleClick)

    Box(
        modifier = modifier
            .width(COLUMN_RESIZE_HANDLE_WIDTH)
            .fillMaxHeight()
            .onGloballyPositioned { coordinates = it }
            .hoverable(hoverSource)
            .pointerHoverIcon(PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR)))
            .pointerInput(Unit) {
                var lastTapTimeMs = 0L
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val origin = coordinates?.takeIf { it.isAttached } ?: return@awaitEachGesture
                    val startX = origin.localToRoot(down.position).x
                    var startedDrag = false
                    val afterSlop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                        startedDrag = true
                        change.consume()
                    }
                    if (startedDrag && afterSlop != null) {
                        dragging = true
                        currentOnDragStart()
                        try {
                            if (origin.isAttached) {
                                val deltaPx = origin.localToRoot(afterSlop.position).x - startX
                                currentOnDrag(with(density) { deltaPx.toDp() })
                            }
                            drag(afterSlop.id) { change ->
                                if (origin.isAttached) {
                                    val deltaPx = origin.localToRoot(change.position).x - startX
                                    currentOnDrag(with(density) { deltaPx.toDp() })
                                }
                                change.consume()
                            }
                        } finally {
                            dragging = false
                            currentOnDragEnd()
                        }
                        lastTapTimeMs = 0L
                    } else if (!startedDrag) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapTimeMs <= DOUBLE_CLICK_TIMEOUT_MS) {
                            lastTapTimeMs = 0L
                            currentOnDoubleClick()
                        } else {
                            lastTapTimeMs = now
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val active = handleHovered || dragging
        HoverReveal(revealed = headerHovered || active) {
            Box(
                Modifier
                    .width(if (active) 2.dp else 1.dp)
                    .height(16.dp)
                    .background(
                        color = if (active) DesktopColors.TextPrimary.copy(alpha = 0.75f) else DesktopColors.TextGray.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}
