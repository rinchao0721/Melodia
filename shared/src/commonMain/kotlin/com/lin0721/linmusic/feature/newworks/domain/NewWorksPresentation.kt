package com.lin0721.linmusic.feature.newworks.domain

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.strings.NewWorksStrings
import com.lin0721.linmusic.core.platform.repository.UnifiedFollowNewAlbum
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS
private const val DAY_MS = 24 * HOUR_MS
private const val SUMMARY_NAME_LIMIT = 6

private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

// 发布时间的相对说法：不足 7 天用相对时间，更早用日期；无发布时间返回空串
fun formatRelativeTime(
    publishTime: Long,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    strings: NewWorksStrings = AppI18n.current.explore.newWorks
): String {
    if (publishTime <= 0) return ""
    val diff = nowMillis - publishTime
    return when {
        diff < MINUTE_MS -> strings.timeJustNow
        diff < HOUR_MS -> strings.timeMinutesAgo(diff / MINUTE_MS)
        diff < DAY_MS -> strings.timeHoursAgo(diff / HOUR_MS)
        diff < 7 * DAY_MS -> strings.timeDaysAgo(diff / DAY_MS)
        else -> Instant.ofEpochMilli(publishTime).atZone(zone).toLocalDate().format(dateFormatter)
    }
}

val NewWorksRelease.typeLabel: String get() = localizedTypeLabel()

fun NewWorksRelease.localizedTypeLabel(strings: NewWorksStrings = AppI18n.current.explore.newWorks): String =
    if (isAlbum) strings.typeAlbum else strings.typeSingle

// 「4 首歌曲 • 曲名 • 曲名」，曲目为空时只剩数量
fun NewWorksRelease.trackSummary(strings: NewWorksStrings = AppI18n.current.explore.newWorks): String {
    val names = tracks.take(SUMMARY_NAME_LIMIT).map { it.title }.filter { it.isNotBlank() }
    return (listOf(strings.trackCountPrefix(trackCount)) + names).joinToString(" • ")
}

fun formatPublishDateRelative(
    publishDate: String,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
    strings: NewWorksStrings = AppI18n.current.explore.newWorks
): String {
    // 备用字段可能带时分秒
    val clean = publishDate.trim().substringBefore(' ').substringBefore('T')
    if (clean.isEmpty()) return ""
    val epochMs = runCatching {
        LocalDate.parse(clean).atStartOfDay(zone).toInstant().toEpochMilli()
    }.getOrNull() ?: return ""
    return formatRelativeTime(epochMs, nowMillis, zone, strings)
}

fun UnifiedFollowNewAlbum.summaryText(strings: NewWorksStrings = AppI18n.current.explore.newWorks): String {
    val countPart = if (songCount > 0) strings.trackCountPrefix(songCount) else ""
    return listOf(albumType.trim(), countPart).filter { it.isNotEmpty() }.joinToString(" • ")
}
