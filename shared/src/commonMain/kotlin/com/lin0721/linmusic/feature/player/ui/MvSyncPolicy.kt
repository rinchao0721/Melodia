package com.lin0721.linmusic.feature.player.ui

import kotlin.math.abs

const val MV_SYNC_MAX_DIFF_MS = 20_000L
private const val MV_SYNC_SEEK_THRESHOLD_MS = 2_000L
private const val MV_SYNC_NUDGE_THRESHOLD_MS = 300L
private const val MV_SYNC_SETTLE_THRESHOLD_MS = 100L
const val MV_SYNC_SPEED_FAST = 1.05f
const val MV_SYNC_SPEED_SLOW = 0.95f
const val MV_SYNC_SPEED_NORMAL = 1.0f

data class MvSyncPlan(
    val shouldSync: Boolean,
    val offsetMs: Long,
    val targetPositionMs: Long
)

sealed interface MvSyncAction {
    data object NoOp : MvSyncAction
    data class SeekTo(val positionMs: Long) : MvSyncAction
    data class SetSpeed(val speed: Float) : MvSyncAction
}

// 计算 MV 与歌曲进度的同步策略：相差 20 秒以内时按规则对齐，超出则退回从头循环
fun computeMvSyncPlan(
    mvDurationMs: Long,
    songDurationMs: Long,
    songPositionMs: Long
): MvSyncPlan {
    if (mvDurationMs <= 0L || songDurationMs <= 0L) {
        return MvSyncPlan(shouldSync = false, offsetMs = 0L, targetPositionMs = 0L)
    }
    val diffMs = mvDurationMs - songDurationMs
    if (abs(diffMs) > MV_SYNC_MAX_DIFF_MS) {
        return MvSyncPlan(shouldSync = false, offsetMs = 0L, targetPositionMs = 0L)
    }
    val offsetMs = if (diffMs >= 0L) diffMs else 0L
    val targetPositionMs = (songPositionMs.coerceAtLeast(0L) + offsetMs).coerceIn(0L, mvDurationMs)
    return MvSyncPlan(
        shouldSync = true,
        offsetMs = offsetMs,
        targetPositionMs = targetPositionMs
    )
}

// 根据当前 MV 位置与目标位置的偏差决定校对动作（大偏差 seek，小偏差微调倍速）
fun resolveMvSyncAction(
    mvPositionMs: Long,
    targetPositionMs: Long,
    currentSpeed: Float
): MvSyncAction {
    val driftMs = targetPositionMs - mvPositionMs
    val absDriftMs = abs(driftMs)
    return when {
        absDriftMs > MV_SYNC_SEEK_THRESHOLD_MS -> MvSyncAction.SeekTo(targetPositionMs)
        absDriftMs >= MV_SYNC_NUDGE_THRESHOLD_MS -> {
            val desiredSpeed = if (driftMs > 0L) MV_SYNC_SPEED_FAST else MV_SYNC_SPEED_SLOW
            if (currentSpeed != desiredSpeed) MvSyncAction.SetSpeed(desiredSpeed) else MvSyncAction.NoOp
        }
        absDriftMs <= MV_SYNC_SETTLE_THRESHOLD_MS -> {
            if (currentSpeed != MV_SYNC_SPEED_NORMAL) MvSyncAction.SetSpeed(MV_SYNC_SPEED_NORMAL) else MvSyncAction.NoOp
        }
        else -> MvSyncAction.NoOp
    }
}

fun mvCacheKeyMatchesSong(cacheKey: String?, songId: Long): Boolean {
    if (songId <= 0L || cacheKey.isNullOrBlank()) return false
    return cacheKey.startsWith("mv_${songId}_")
}
