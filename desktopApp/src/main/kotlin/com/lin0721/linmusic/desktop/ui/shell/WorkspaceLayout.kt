package com.lin0721.linmusic.desktop.ui.shell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lin0721.linmusic.desktop.data.LibraryMode
import com.lin0721.linmusic.desktop.ui.components.LocalUiMotion
import com.lin0721.linmusic.desktop.ui.nowplaying.NowPlayingDockState
import com.lin0721.linmusic.desktop.ui.theme.DesktopDimens
import kotlinx.coroutines.flow.first

// 略欠阻尼，松手回弹带一点过冲
private const val DRAG_SPRING_DAMPING = 0.8f

private class RefState<T>(var value: T)

// 三栏（音乐库 / 中间内容 / 正在播放）的宽度分配：音乐库展开时吃掉中间区域，中间区域宽度收到 0
@Stable
class WorkspaceLayout internal constructor(
    private val libraryWidthState: State<Dp>,
    private val centerGapState: State<Dp>
) {
    internal var defaultWidth: Dp = 0.dp
    internal var libraryTarget: Dp = 0.dp
    internal var libraryFrom: Dp = 0.dp
    var expandedWidth: Dp = 0.dp
        internal set
    internal lateinit var dock: NowPlayingDockState

    val libraryWidth: Dp get() = libraryWidthState.value

    // 音乐库与中间区域之间的间距，展开时收到 0
    val centerGap: Dp get() = centerGapState.value

    // 可见宽度加上该差值即中间内容的排版宽度。音乐库伸缩期间按起止两端中音乐库较窄、即内容较宽的一端冻结排版，
    // 多出部分被裁剪，结束后只重排一次；音乐库宽于默认宽度时按默认宽度冻结，展开态可见宽度为 0，内容原样被裁剪，返回后不必重建
    val centerWidthExtra: Dp
        get() {
            val settledLibrary = if (libraryWidth == libraryTarget) libraryTarget else minOf(libraryFrom, libraryTarget)
            // 弹簧过冲时音乐库会短暂窄于两端，冻结宽度不能超过当前宽度，否则内容右侧露空
            val frozenLibrary = minOf(settledLibrary, libraryWidth).coerceAtMost(defaultWidth)
            return (libraryWidth - frozenLibrary) + (centerGap - DesktopDimens.PaneGap) + dock.widthExtra
        }
}

@Composable
fun rememberWorkspaceLayout(
    mode: LibraryMode,
    availableWidth: Dp,
    dock: NowPlayingDockState,
    defaultWidth: Dp,
    stretch: Dp,
    spring: Boolean,
    dragging: Boolean,
    onSpringSettled: () -> Unit
): WorkspaceLayout {
    val motion = LocalUiMotion.current
    val expandedWidth = (availableWidth - dock.settledOccupied).coerceAtLeast(0.dp)
    val target = when (mode) {
        LibraryMode.RAIL -> DesktopDimens.LibraryRailWidth + stretch
        LibraryMode.DEFAULT -> defaultWidth + stretch
        LibraryMode.EXPANDED -> expandedWidth
    }
    val centerGapTarget = if (mode == LibraryMode.EXPANDED) 0.dp else DesktopDimens.PaneGap
    val libraryWidth = remember { Animatable(target, Dp.VectorConverter) }
    val centerGap = remember { Animatable(centerGapTarget, Dp.VectorConverter) }
    val lastMode = remember { RefState(mode) }
    val lastAvailableWidth = remember { RefState(availableWidth) }
    val currentOnSpringSettled by rememberUpdatedState(onSpringSettled)

    val modeChanged = lastMode.value != mode
    val windowResized = lastAvailableWidth.value != availableWidth
    // 目标切换那一帧动画尚未推进，此刻的宽度即本次过渡的起点
    val libraryFrom = remember(target) { libraryWidth.value }

    SideEffect {
        lastMode.value = mode
        lastAvailableWidth.value = availableWidth
    }

    LaunchedEffect(target, spring, motion.enabled) {
        if (!motion.enabled) {
            libraryWidth.snapTo(target)
            return@LaunchedEffect
        }
        when {
            spring -> libraryWidth.animateTo(
                target,
                motion.spring(dampingRatio = DRAG_SPRING_DAMPING, stiffness = Spring.StiffnessMedium)
            )
            // 仅窗口缩放导致的宽度自适应直接跟随目标值，避免每帧重启 260ms 动画产生滞后
            windowResized && !modeChanged -> libraryWidth.snapTo(target)
            else -> libraryWidth.animateTo(
                target,
                motion.tween(PANE_ANIMATION_MS, easing = FastOutSlowInEasing)
            )
        }
    }

    // 松手回弹到位后退出弹簧
    if (spring && !dragging) {
        LaunchedEffect(target) {
            snapshotFlow { libraryWidth.value == target }.first { it }
            currentOnSpringSettled()
        }
    }

    LaunchedEffect(centerGapTarget, spring, motion.enabled) {
        if (!motion.enabled) {
            centerGap.snapTo(centerGapTarget)
            return@LaunchedEffect
        }
        val spec = if (spring) {
            motion.spring<Dp>(dampingRatio = DRAG_SPRING_DAMPING, stiffness = Spring.StiffnessMedium)
        } else {
            motion.tween<Dp>(PANE_ANIMATION_MS, easing = FastOutSlowInEasing)
        }
        centerGap.animateTo(centerGapTarget, spec)
    }

    val layout = remember(libraryWidth, centerGap) {
        WorkspaceLayout(libraryWidth.asState(), centerGap.asState())
    }
    layout.defaultWidth = defaultWidth
    layout.libraryTarget = target
    layout.libraryFrom = libraryFrom
    layout.expandedWidth = expandedWidth
    layout.dock = dock
    return layout
}
