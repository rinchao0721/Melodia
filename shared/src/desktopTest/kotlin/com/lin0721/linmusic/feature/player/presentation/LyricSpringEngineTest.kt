package com.lin0721.linmusic.feature.player.presentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LyricSpringEngineTest {

    private fun msToNs(ms: Long): Long = ms * 1_000_000L

    @Test
    fun `solveSpring 在起始点保持初态，最终收敛归零`() {
        val start = solveSpring(
            playTimeSeconds = 0f,
            initialOffset = 120f,
            initialVelocity = 0f,
            dampingRatio = 0.8f,
            stiffness = 240f
        )
        assertEquals(120f, start.value, 0.01f)
        assertEquals(0f, start.velocity, 0.01f)

        val settled = solveSpring(
            playTimeSeconds = 2.0f,
            initialOffset = 120f,
            initialVelocity = 0f,
            dampingRatio = 0.8f,
            stiffness = 240f
        )
        assertEquals(0f, settled.value, 0f)
        assertEquals(0f, settled.velocity, 0f)
    }

    @Test
    fun `临界阻尼与过阻尼均能稳定收敛至零`() {
        val critical = solveSpring(
            playTimeSeconds = 2.0f,
            initialOffset = -100f,
            initialVelocity = 50f,
            dampingRatio = 1.0f,
            stiffness = 200f
        )
        assertEquals(0f, critical.value, 0f)
        assertEquals(0f, critical.velocity, 0f)

        val over = solveSpring(
            playTimeSeconds = 3.0f,
            initialOffset = 100f,
            initialVelocity = -20f,
            dampingRatio = 1.5f,
            stiffness = 200f
        )
        assertEquals(0f, over.value, 0f)
        assertEquals(0f, over.velocity, 0f)
    }

    @Test
    fun `向下滚动时锚点及上方行立即开始，下方行延迟期间保持初始偏移`() {
        val engine = LyricSpringEngine()
        val positions = mapOf(
            0 to 0f,
            1 to 200f,
            2 to 400f,
            3 to 600f,
            4 to 800f
        )
        val t0 = 1_000_000_000L
        engine.onScrollShift(
            anchorIndex = 2,
            scrollDeltaPx = 200f,
            visibleItemPositions = positions,
            nowNanos = t0
        )

        // 20ms 时：第 2 行与上方行已开始向下弹回，第 4 行距离锚点 400px（延迟约 54ms）仍保持 200f
        assertTrue(engine.step(t0 + msToNs(20)))
        assertTrue(engine.offsetOf(1) < 200f)
        assertTrue(engine.offsetOf(2) < 200f)
        assertEquals(200f, engine.offsetOf(4), 0.01f)

        // 100ms 时：第 4 行已过延迟并开始向 0 弹动，且进度滞后于第 2 行
        assertTrue(engine.step(t0 + msToNs(100)))
        assertTrue(engine.offsetOf(4) < 200f)
        assertTrue(engine.offsetOf(4) > engine.offsetOf(2))
    }

    @Test
    fun `向上滚动时锚点及下方行立即开始，上方行对称错峰延迟`() {
        val engine = LyricSpringEngine()
        val positions = mapOf(
            0 to 0f,
            1 to 200f,
            2 to 400f,
            3 to 600f,
            4 to 800f
        )
        val t0 = 1_000_000_000L
        engine.onScrollShift(
            anchorIndex = 2,
            scrollDeltaPx = -200f,
            visibleItemPositions = positions,
            nowNanos = t0
        )

        // 20ms 时：第 2 行和第 4 行无延迟，已从 -200f 向 0 回弹；第 0 行距离锚点 400px 仍保持 -200f
        assertTrue(engine.step(t0 + msToNs(20)))
        assertTrue(engine.offsetOf(2) > -200f)
        assertTrue(engine.offsetOf(4) > -200f)
        assertEquals(-200f, engine.offsetOf(0), 0.01f)

        // 100ms 时：第 0 行已越过延迟开始向 0 弹动
        assertTrue(engine.step(t0 + msToNs(100)))
        assertTrue(engine.offsetOf(0) > -200f)
    }

    @Test
    fun `连续触发换句时残余偏移叠加并平滑衔接不跳变`() {
        val engine = LyricSpringEngine()
        val positions = mapOf(1 to 200f, 2 to 400f, 3 to 600f)
        val t0 = 1_000_000_000L

        engine.onScrollShift(
            anchorIndex = 2,
            scrollDeltaPx = 150f,
            visibleItemPositions = positions,
            nowNanos = t0
        )
        engine.step(t0 + msToNs(80))
        val residualBeforeSecondShift = engine.offsetOf(2)
        assertTrue(residualBeforeSecondShift > 0f && residualBeforeSecondShift < 150f)

        // 在动画尚未结束时再次切到下一句
        val t1 = t0 + msToNs(80)
        engine.onScrollShift(
            anchorIndex = 3,
            scrollDeltaPx = 120f,
            visibleItemPositions = positions,
            nowNanos = t1
        )
        // 触发瞬间第 2 行位置应精确等于残余偏移 + 新位移，避免跳变
        assertEquals(residualBeforeSecondShift + 120f, engine.offsetOf(2), 0.01f)

        // 推进 1ms 后继续平滑运动，无瞬间归零或反向突变
        engine.step(t1 + msToNs(1))
        assertTrue(abs(engine.offsetOf(2) - (residualBeforeSecondShift + 120f)) < 5f)
    }

    @Test
    fun `全部收敛后 step 返回 false 且 reset 立即清零`() {
        val engine = LyricSpringEngine()
        val positions = mapOf(0 to 0f, 1 to 200f, 2 to 400f)
        val t0 = 1_000_000_000L

        engine.onScrollShift(
            anchorIndex = 1,
            scrollDeltaPx = 100f,
            visibleItemPositions = positions,
            nowNanos = t0
        )
        assertTrue(engine.isActive)

        // 经过足够长时间（最大延迟 360ms + 弹簧收敛时间），所有行应归零且返回 false
        val activeAfterLongTime = engine.step(t0 + msToNs(3000))
        assertFalse(activeAfterLongTime)
        assertFalse(engine.isActive)
        assertEquals(0f, engine.offsetOf(0), 0f)
        assertEquals(0f, engine.offsetOf(1), 0f)
        assertEquals(0f, engine.offsetOf(2), 0f)

        // 验证 reset 立即清除活跃状态
        engine.onScrollShift(
            anchorIndex = 1,
            scrollDeltaPx = 100f,
            visibleItemPositions = positions,
            nowNanos = t0
        )
        assertTrue(engine.isActive)
        engine.reset()
        assertFalse(engine.isActive)
        assertEquals(0f, engine.offsetOf(1), 0f)
        assertFalse(engine.step(t0 + msToNs(10)))
    }

    @Test
    fun `省略 nowNanos 时在首次 step 惰性锚定帧时钟并正常收敛`() {
        val engine = LyricSpringEngine()
        val positions = mapOf(0 to 0f, 1 to 200f, 2 to 400f)

        engine.onScrollShift(
            anchorIndex = 1,
            scrollDeltaPx = 120f,
            visibleItemPositions = positions
        )

        // 使用与 System.nanoTime 无关的小帧时间戳验证不会卡死在延迟阶段
        val frame0 = 5_000_000L
        assertTrue(engine.step(frame0))
        assertEquals(120f, engine.offsetOf(1), 0.01f)

        assertTrue(engine.step(frame0 + msToNs(60)))
        assertTrue(engine.offsetOf(1) < 120f)

        assertFalse(engine.step(frame0 + msToNs(3000)))
        assertEquals(0f, engine.offsetOf(1), 0f)
    }

    @Test
    fun `活跃期再次省略 nowNanos 触发换句仍平滑衔接`() {
        val engine = LyricSpringEngine()
        val positions = mapOf(0 to 0f, 1 to 200f, 2 to 400f)

        engine.onScrollShift(anchorIndex = 1, scrollDeltaPx = 150f, visibleItemPositions = positions)
        val frame0 = 10_000_000L
        assertTrue(engine.step(frame0))
        assertTrue(engine.step(frame0 + msToNs(60)))
        val residual = engine.offsetOf(1)
        assertTrue(residual > 0f && residual < 150f)

        engine.onScrollShift(anchorIndex = 2, scrollDeltaPx = 100f, visibleItemPositions = positions)
        assertEquals(residual + 100f, engine.offsetOf(1), 0.01f)
        assertTrue(engine.step(frame0 + msToNs(76)))
        assertFalse(engine.step(frame0 + msToNs(3500)))
    }

    @Test
    fun `非法数值与空输入安全兜底不产生 NaN`() {
        val nanSample = solveSpring(Float.NaN, 100f, 0f)
        assertEquals(0f, nanSample.value, 0f)
        assertEquals(0f, nanSample.velocity, 0f)

        val negativeThreshold = solveSpring(0.1f, 100f, 0f, visibilityThreshold = -1f)
        assertEquals(0f, negativeThreshold.value, 0f)

        val engine = LyricSpringEngine()
        engine.onScrollShift(anchorIndex = 0, scrollDeltaPx = Float.POSITIVE_INFINITY, visibleItemPositions = mapOf(0 to 0f))
        assertFalse(engine.isActive)

        engine.onScrollShift(anchorIndex = 0, scrollDeltaPx = 100f, visibleItemPositions = mapOf(0 to Float.NaN))
        assertFalse(engine.isActive)
    }
}
