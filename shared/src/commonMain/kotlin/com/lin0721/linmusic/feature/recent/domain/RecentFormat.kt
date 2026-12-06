package com.lin0721.linmusic.feature.recent.domain

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.strings.RecentPlayStrings
import java.util.Calendar
import java.util.Locale

// 区块内的行内时间，仅到分钟——所在日期已由分区头承担
fun formatClockTime(timeMs: Long): String {
    if (timeMs <= 0) return ""
    val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
    return String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
}

// 按天分区块的头部文案，按当前语言输出日期+星期，跨年补年份
fun formatDayHeaderLabel(
    timeMs: Long,
    nowMs: Long = System.currentTimeMillis(),
    strings: RecentPlayStrings = AppI18n.current.explore.recent
): String {
    if (timeMs <= 0) return ""
    val target = Calendar.getInstance().apply { timeInMillis = timeMs }
    val now = Calendar.getInstance().apply { timeInMillis = nowMs }
    val month = target.get(Calendar.MONTH) + 1
    val day = target.get(Calendar.DAY_OF_MONTH)
    val weekdayIndex = target.get(Calendar.DAY_OF_WEEK) - 1
    val year = if (target.get(Calendar.YEAR) == now.get(Calendar.YEAR)) null else target.get(Calendar.YEAR)
    return strings.formatDayHeader(year = year, month = month, day = day, weekdayIndex = weekdayIndex)
}
