package com.lin0721.linmusic.feature.player.presentation

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

// 弹簧单帧采样结果
data class SpringSample(
    val value: Float,
    val velocity: Float
)

private const val DEFAULT_DAMPING_RATIO = 0.8f
private const val DEFAULT_STIFFNESS = 240f
private const val FAR_STIFFNESS = 140f
private const val MIN_STIFFNESS = 120f
private const val MAX_STIFFNESS = 280f
private const val STIFFNESS_DISTANCE_RANGE_PX = 1000f
private const val DELAY_NS_PER_PX = 135_000L
private const val MAX_DELAY_NS = 360_000_000L
private const val VISIBILITY_THRESHOLD = 0.5f
private const val NEIGHBOR_BUFFER_COUNT = 3
private const val FALLBACK_STRIDE_PX = 120f
private const val UNSET_TIME_NANOS = Long.MIN_VALUE

// 纯 Kotlin 弹簧解析求解（目标平衡点为 0f）
fun solveSpring(
    playTimeSeconds: Float,
    initialOffset: Float,
    initialVelocity: Float,
    dampingRatio: Float = DEFAULT_DAMPING_RATIO,
    stiffness: Float = DEFAULT_STIFFNESS,
    visibilityThreshold: Float = VISIBILITY_THRESHOLD
): SpringSample {
    if (!playTimeSeconds.isFinite() ||
        !initialOffset.isFinite() ||
        !initialVelocity.isFinite() ||
        !dampingRatio.isFinite() ||
        !stiffness.isFinite() ||
        !visibilityThreshold.isFinite() ||
        stiffness <= 0f ||
        dampingRatio <= 0f ||
        visibilityThreshold < 0f
    ) {
        return SpringSample(0f, 0f)
    }

    val t = playTimeSeconds.toDouble().coerceAtLeast(0.0)
    val x0 = initialOffset.toDouble()
    val v0 = initialVelocity.toDouble()
    val zeta = dampingRatio.toDouble()
    val omega = sqrt(stiffness.toDouble())

    val value: Double
    val velocity: Double

    when {
        zeta < 1.0 - 1e-6 -> {
            val omegaD = omega * sqrt(1.0 - zeta * zeta)
            val decay = exp(-zeta * omega * t)
            val cosTerm = cos(omegaD * t)
            val sinTerm = sin(omegaD * t)
            val a = x0
            val b = (v0 + zeta * omega * x0) / omegaD
            value = decay * (a * cosTerm + b * sinTerm)
            velocity = decay * (v0 * cosTerm - ((zeta * omega * v0 + omega * omega * x0) / omegaD) * sinTerm)
        }
        abs(zeta - 1.0) <= 1e-6 -> {
            val decay = exp(-omega * t)
            val a = x0
            val b = v0 + omega * x0
            value = decay * (a + b * t)
            velocity = decay * (v0 - omega * b * t)
        }
        else -> {
            val d = omega * sqrt(zeta * zeta - 1.0)
            val r1 = -zeta * omega + d
            val r2 = -zeta * omega - d
            val c1 = (v0 - r2 * x0) / (2.0 * d)
            val c2 = x0 - c1
            val e1 = exp(r1 * t)
            val e2 = exp(r2 * t)
            value = c1 * e1 + c2 * e2
            velocity = c1 * r1 * e1 + c2 * r2 * e2
        }
    }

    if (!value.isFinite() || !velocity.isFinite()) {
        return SpringSample(0f, 0f)
    }

    val fValue = value.toFloat()
    val fVelocity = velocity.toFloat()
    return if (abs(fValue) <= visibilityThreshold && abs(fVelocity) <= visibilityThreshold) {
        SpringSample(0f, 0f)
    } else {
        SpringSample(fValue, fVelocity)
    }
}

// 逐行错峰弹簧歌词物理引擎：视口瞬移后按锚点距离计算错峰延迟与刚度，逐帧归位至 0
class LyricSpringEngine(
    private val dampingRatio: Float = DEFAULT_DAMPING_RATIO
) {
    private data class LineSpringState(
        var offset: Float = 0f,
        var velocity: Float = 0f,
        var initialOffset: Float = 0f,
        var initialVelocity: Float = 0f,
        var startTimeNanos: Long = 0L,
        var delayNanos: Long = 0L,
        var stiffness: Float = DEFAULT_STIFFNESS
    )

    private val states = HashMap<Int, LineSpringState>()

    val isActive: Boolean
        get() = states.isNotEmpty()

    // 列表发生瞬时滚动偏移 scrollDeltaPx（向下滚为正、向上滚为负）时更新各行弹簧初态
    // nowNanos 为空时延迟到首次 step 锚定，避免跨平台帧时钟与 System.nanoTime 基准不一致
    fun onScrollShift(
        anchorIndex: Int,
        scrollDeltaPx: Float,
        visibleItemPositions: Map<Int, Float>,
        nowNanos: Long? = null
    ) {
        if (!scrollDeltaPx.isFinite() || abs(scrollDeltaPx) < 0.01f) return
        val sanitizedPositions = visibleItemPositions.filterValues { it.isFinite() }
        if (sanitizedPositions.isEmpty() && states.isEmpty()) return

        val positions = buildTargetPositions(anchorIndex, sanitizedPositions)
        val anchorY = resolveAnchorY(anchorIndex, sanitizedPositions)

        for ((index, itemY) in positions) {
            val prev = states[index]
            val newInitialOffset = (prev?.offset ?: 0f) + scrollDeltaPx
            val prevVelocity = prev?.velocity ?: 0f

            if (abs(newInitialOffset) <= VISIBILITY_THRESHOLD && abs(prevVelocity) <= VISIBILITY_THRESHOLD) {
                states.remove(index)
                continue
            }

            // 向下滚时锚点及上方行立即跟进，下方行按距离递增延迟；向上滚时对称处理
            val directionalDistancePx = if (scrollDeltaPx > 0f) {
                (itemY - anchorY).coerceAtLeast(0f)
            } else {
                (anchorY - itemY).coerceAtLeast(0f)
            }
            val delayNanos = (directionalDistancePx * DELAY_NS_PER_PX).toLong().coerceIn(0L, MAX_DELAY_NS)

            // 有延迟的行会静止等待到 delayNanos 后才启跳，初速度归零避免唤醒瞬间速度跳变
            val newInitialVelocity = if (delayNanos > 0L) 0f else prevVelocity

            val absDistance = abs(itemY - anchorY)
            val ratio = (absDistance / STIFFNESS_DISTANCE_RANGE_PX).coerceIn(0f, 1f)
            val stiffness = (DEFAULT_STIFFNESS - (DEFAULT_STIFFNESS - FAR_STIFFNESS) * ratio)
                .coerceIn(MIN_STIFFNESS, MAX_STIFFNESS)

            states[index] = LineSpringState(
                offset = newInitialOffset,
                velocity = newInitialVelocity,
                initialOffset = newInitialOffset,
                initialVelocity = newInitialVelocity,
                startTimeNanos = nowNanos ?: UNSET_TIME_NANOS,
                delayNanos = delayNanos,
                stiffness = stiffness
            )
        }
    }

    // 推进一帧，返回是否仍有未收敛的行
    fun step(nowNanos: Long): Boolean {
        if (states.isEmpty()) return false
        val iterator = states.entries.iterator()
        var anyActive = false
        while (iterator.hasNext()) {
            val state = iterator.next().value
            if (state.startTimeNanos == UNSET_TIME_NANOS) {
                state.startTimeNanos = nowNanos
            }
            val elapsedNanos = (nowNanos - state.startTimeNanos).coerceAtLeast(0L)
            if (elapsedNanos < state.delayNanos) {
                // 等待延迟期间保持偏移静止，防止回跳到 0
                state.offset = state.initialOffset
                state.velocity = 0f
                anyActive = true
            } else {
                val activeSeconds = (elapsedNanos - state.delayNanos) / 1_000_000_000.0f
                val sample = solveSpring(
                    playTimeSeconds = activeSeconds,
                    initialOffset = state.initialOffset,
                    initialVelocity = state.initialVelocity,
                    dampingRatio = dampingRatio,
                    stiffness = state.stiffness
                )
                state.offset = sample.value
                state.velocity = sample.velocity
                if (sample.value == 0f && sample.velocity == 0f) {
                    iterator.remove()
                } else {
                    anyActive = true
                }
            }
        }
        return anyActive
    }

    fun offsetOf(index: Int): Float = states[index]?.offset ?: 0f

    fun reset() {
        states.clear()
    }

    private fun buildTargetPositions(
        anchorIndex: Int,
        visibleItemPositions: Map<Int, Float>
    ): Map<Int, Float> {
        val result = visibleItemPositions.toMutableMap()
        if (visibleItemPositions.isNotEmpty()) {
            val sorted = visibleItemPositions.entries.sortedBy { it.key }
            val avgStride = estimateStride(sorted)
            val first = sorted.first()
            val last = sorted.last()
            val startNeighbor = (first.key - NEIGHBOR_BUFFER_COUNT).coerceAtLeast(0)
            for (i in startNeighbor until first.key) {
                result.putIfAbsent(i, first.value - (first.key - i) * avgStride)
            }
            for (i in (last.key + 1)..(last.key + NEIGHBOR_BUFFER_COUNT)) {
                result.putIfAbsent(i, last.value + (i - last.key) * avgStride)
            }
            for (existingIndex in states.keys) {
                if (existingIndex !in result) {
                    val nearest = if (existingIndex < first.key) first else last
                    result[existingIndex] = nearest.value + (existingIndex - nearest.key) * avgStride
                }
            }
        } else {
            for (existingIndex in states.keys) {
                result[existingIndex] = (existingIndex - anchorIndex) * FALLBACK_STRIDE_PX
            }
        }
        return result
    }

    private fun resolveAnchorY(
        anchorIndex: Int,
        visibleItemPositions: Map<Int, Float>
    ): Float {
        visibleItemPositions[anchorIndex]?.let { return it }
        if (visibleItemPositions.isEmpty()) return 0f
        val sorted = visibleItemPositions.entries.sortedBy { it.key }
        val avgStride = estimateStride(sorted)
        val closest = sorted.minBy { abs(it.key - anchorIndex) }
        return closest.value + (anchorIndex - closest.key) * avgStride
    }

    private fun estimateStride(sorted: List<Map.Entry<Int, Float>>): Float {
        if (sorted.size < 2) return FALLBACK_STRIDE_PX
        val indexSpan = (sorted.last().key - sorted.first().key).coerceAtLeast(1)
        val distanceSpan = sorted.last().value - sorted.first().value
        val stride = distanceSpan / indexSpan
        return if (stride.isFinite() && stride > 1f) stride else FALLBACK_STRIDE_PX
    }
}
