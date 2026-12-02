package com.lin0721.linmusic.core.player

// 冷启动自动播放策略常量与单次触发守卫
object StartupAutoPlayPolicy {
    // 起播音量淡入时长（约 2~3 秒）
    const val FADE_IN_DURATION_MS = 2500L
}

// 进程内仅允许冷启动自动播放触发一次；任意非冷启动起播也会消费掉本次机会
class StartupAutoPlayGate {
    private val lock = Any()
    private var handled = false

    fun tryConsume(
        enabled: Boolean,
        hasRestorableTrack: Boolean,
        isAlreadyPlaying: Boolean
    ): Boolean = synchronized(lock) {
        if (handled) return@synchronized false
        handled = true
        enabled && hasRestorableTrack && !isAlreadyPlaying
    }

    fun markHandled() {
        synchronized(lock) {
            handled = true
        }
    }
}
