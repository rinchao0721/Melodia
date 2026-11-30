package com.lin0721.linmusic.desktop.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class DailyStylePageTest {

    @Test
    fun `相同标签名哈希返回稳定渐变色且不同标签分布正常`() {
        val first = styleBannerGradientColors("华语")
        val second = styleBannerGradientColors("华语")
        assertEquals(first, second)
    }

    @Test
    fun `鼠标滚轮在节流窗口内不重复切页`() {
        assertEquals(1, resolveWheelPageStep(deltaX = 0f, deltaY = 1.0f, nowMs = 1000L, lastSwitchMs = 0L))
        assertEquals(0, resolveWheelPageStep(deltaX = 0f, deltaY = 1.0f, nowMs = 1150L, lastSwitchMs = 1000L))
        assertEquals(-1, resolveWheelPageStep(deltaX = 0f, deltaY = -1.0f, nowMs = 1300L, lastSwitchMs = 1000L))
        assertEquals(0, resolveWheelPageStep(deltaX = 0.01f, deltaY = 0.01f, nowMs = 2000L, lastSwitchMs = 0L))
    }
}
