package com.lin0721.linmusic.desktop.ui.home

import com.lin0721.linmusic.core.ui.icons.Favorite
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Repeat
import com.lin0721.linmusic.core.ui.icons.Sparkle
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DailyRecommendPageTest {

    @Test
    fun `横向滚轮在节流窗口内不重复切页`() {
        assertEquals(1, resolveWheelPageStep(deltaX = 1.0f, deltaY = 0f, nowMs = 1000L, lastSwitchMs = 0L))
        assertEquals(0, resolveWheelPageStep(deltaX = 1.0f, deltaY = 0f, nowMs = 1150L, lastSwitchMs = 1000L))
        assertEquals(-1, resolveWheelPageStep(deltaX = -1.0f, deltaY = 0f, nowMs = 1300L, lastSwitchMs = 1000L))
        assertEquals(0, resolveWheelPageStep(deltaX = 0.01f, deltaY = 0.01f, nowMs = 2000L, lastSwitchMs = 0L))
    }

    @Test
    fun `推荐理由按文案匹配对应图标`() {
        assertEquals(MelodiaIcons.Favorite, resolveReasonIcon("根据你喜欢的歌曲推荐"))
        assertEquals(MelodiaIcons.Repeat, resolveReasonIcon("最近常听"))
        assertEquals(MelodiaIcons.Repeat, resolveReasonIcon("你的常听风格"))
        assertEquals(MelodiaIcons.Sparkle, resolveReasonIcon("编辑精选"))
    }

    @Test
    fun `今日日期标签格式为月日与周几`() {
        assertEquals("12月1日 · 周二", formatTodayBadge(LocalDate.of(2026, 12, 1)))
        assertEquals("12月6日 · 周日", formatTodayBadge(LocalDate.of(2026, 12, 6)))
    }
}
