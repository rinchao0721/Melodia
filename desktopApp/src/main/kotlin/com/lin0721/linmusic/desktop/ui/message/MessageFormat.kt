package com.lin0721.linmusic.desktop.ui.message

import com.lin0721.linmusic.core.i18n.ZhCnStrings
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.feature.message.domain.PrivateCard
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

// 前缀匹配服务端下发的中文文案，前缀固定取简体中文，标签随界面语言
private val SHARE_PREFIXES: List<Pair<String, String>>
    get() = listOf(
        ZhCnStrings.social.message.shareSongFallback to AppI18n.current.common.linkTypeSong,
        ZhCnStrings.library.sharePlaylist to AppI18n.current.common.linkTypePlaylist,
        ZhCnStrings.library.shareAlbum to AppI18n.current.common.linkTypeAlbum,
        "分享MV" to "MV",
        "分享分享" to AppI18n.current.playlist.shareDesc
    )

internal data class ConversationSummaryDisplay(
    val musicTag: String?,
    val body: String
)

internal fun formatConversationSummary(raw: String?): ConversationSummaryDisplay {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return ConversationSummaryDisplay(musicTag = null, body = "")
    for ((prefix, label) in SHARE_PREFIXES) {
        if (trimmed == prefix) {
            return ConversationSummaryDisplay(musicTag = "♪ [$label]", body = "")
        }
        val withFullColon = "$prefix："
        if (trimmed.startsWith(withFullColon)) {
            return ConversationSummaryDisplay(
                musicTag = "♪ [$label]",
                body = trimmed.removePrefix(withFullColon).trim()
            )
        }
        val withHalfColon = "$prefix:"
        if (trimmed.startsWith(withHalfColon)) {
            return ConversationSummaryDisplay(
                musicTag = "♪ [$label]",
                body = trimmed.removePrefix(withHalfColon).trim()
            )
        }
    }
    return ConversationSummaryDisplay(musicTag = null, body = trimmed)
}

internal fun isRedundantShareText(text: String, card: PrivateCard): Boolean {
    val trimmed = text.trim()
    val kindLabel = card.kind.localizedLabel(ZhCnStrings.social.message)
    return trimmed == "分享$kindLabel" ||
        trimmed == "分享$kindLabel：${card.title}" ||
        trimmed == "分享$kindLabel:${card.title}"
}

internal fun formatConversationTime(
    timeMs: Long,
    nowMs: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()
): String {
    if (timeMs <= 0L) return ""
    val target = Instant.ofEpochMilli(timeMs).atZone(zone)
    val now = Instant.ofEpochMilli(nowMs).atZone(zone)
    val targetDate = target.toLocalDate()
    val nowDate = now.toLocalDate()
    val days = ChronoUnit.DAYS.between(targetDate, nowDate)
    return when {
        targetDate == nowDate -> target.format(TIME_FORMAT)
        days == 1L -> AppI18n.current.recognition.sectionYesterday
        days in 2L..6L -> weekdayLabel(targetDate.dayOfWeek)
        targetDate.year == nowDate.year -> "${targetDate.monthValue}/${targetDate.dayOfMonth}"
        else -> "${targetDate.year}/${targetDate.monthValue}/${targetDate.dayOfMonth}"
    }
}

internal fun formatChatTimeDivider(
    timeMs: Long,
    nowMs: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()
): String {
    if (timeMs <= 0L) return ""
    val target = Instant.ofEpochMilli(timeMs).atZone(zone)
    val now = Instant.ofEpochMilli(nowMs).atZone(zone)
    val targetDate = target.toLocalDate()
    val nowDate = now.toLocalDate()
    val hm = target.format(TIME_FORMAT)
    return when {
        targetDate == nowDate -> hm
        ChronoUnit.DAYS.between(targetDate, nowDate) == 1L -> AppI18n.current.desktop.yesterdayTimeText(hm)
        targetDate.year == nowDate.year -> AppI18n.current.desktop.text(targetDate.monthValue, targetDate.dayOfMonth, hm)
        else -> AppI18n.current.desktop.text2(targetDate.year, targetDate.monthValue, targetDate.dayOfMonth, hm)
    }
}

private fun weekdayLabel(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> AppI18n.current.desktop.weekdayMonLabel
    DayOfWeek.TUESDAY -> AppI18n.current.desktop.weekdayTueLabel
    DayOfWeek.WEDNESDAY -> AppI18n.current.desktop.weekdayWedLabel
    DayOfWeek.THURSDAY -> AppI18n.current.desktop.weekdayThuLabel
    DayOfWeek.FRIDAY -> AppI18n.current.desktop.weekdayFriLabel
    DayOfWeek.SATURDAY -> AppI18n.current.desktop.weekdaySatLabel
    DayOfWeek.SUNDAY -> AppI18n.current.desktop.weekdaySunLabel
}
