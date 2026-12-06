package com.lin0721.linmusic.core.player

/**
 * 播客 15 秒快退 / 快进跳转策略，跨平台共用边界裁剪逻辑。
 */
object PodcastSeekPolicy {
    const val SEEK_STEP_MS = 15_000L

    fun seekBackTarget(positionMs: Long): Long =
        (positionMs.coerceAtLeast(0L) - SEEK_STEP_MS).coerceAtLeast(0L)

    fun seekForwardTarget(positionMs: Long, durationMs: Long): Long {
        val current = positionMs.coerceAtLeast(0L)
        if (durationMs <= 0L) return current
        return (current + SEEK_STEP_MS).coerceAtMost(durationMs)
    }
}
