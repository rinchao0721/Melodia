package com.lin0721.linmusic.core.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupAutoPlayPolicyTest {

    @Test
    fun `开启且有可恢复歌曲时仅在首次冷启动触发`() {
        val gate = StartupAutoPlayGate()
        assertTrue(gate.tryConsume(enabled = true, hasRestorableTrack = true, isAlreadyPlaying = false))
        // 再次进入不再触发
        assertFalse(gate.tryConsume(enabled = true, hasRestorableTrack = true, isAlreadyPlaying = false))
    }

    @Test
    fun `关闭开关时消费冷启动机会且后续不再触发`() {
        val gate = StartupAutoPlayGate()
        assertFalse(gate.tryConsume(enabled = false, hasRestorableTrack = true, isAlreadyPlaying = false))
        assertFalse(gate.tryConsume(enabled = true, hasRestorableTrack = true, isAlreadyPlaying = false))
    }

    @Test
    fun `无可恢复歌曲时不触发且后续不再触发`() {
        val gate = StartupAutoPlayGate()
        assertFalse(gate.tryConsume(enabled = true, hasRestorableTrack = false, isAlreadyPlaying = false))
        assertFalse(gate.tryConsume(enabled = true, hasRestorableTrack = true, isAlreadyPlaying = false))
    }

    @Test
    fun `已在播放时不触发`() {
        val gate = StartupAutoPlayGate()
        assertFalse(gate.tryConsume(enabled = true, hasRestorableTrack = true, isAlreadyPlaying = true))
        assertFalse(gate.tryConsume(enabled = true, hasRestorableTrack = true, isAlreadyPlaying = false))
    }

    @Test
    fun `非冷启动入口提前起播后不再触发冷启动自动播放`() {
        val gate = StartupAutoPlayGate()
        gate.markHandled()
        assertFalse(gate.tryConsume(enabled = true, hasRestorableTrack = true, isAlreadyPlaying = false))
    }
}
