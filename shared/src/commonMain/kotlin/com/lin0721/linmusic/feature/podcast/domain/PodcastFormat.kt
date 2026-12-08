package com.lin0721.linmusic.feature.podcast.domain

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.strings.PodcastStrings
import java.util.Calendar
import java.util.Locale

// 节目时长：服务端给毫秒，超过一小时才补时位
fun formatProgramDuration(durationMs: Long): String {
    if (durationMs <= 0) return ""
    val totalSeconds = durationMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

// 收听人数，按当前语言格式化
fun formatListenerCount(count: Long, strings: PodcastStrings = AppI18n.current.podcast): String =
    strings.formatListenerCount(count)

// 订阅数，用于电台卡副标题
fun formatSubCount(count: Long, strings: PodcastStrings = AppI18n.current.podcast): String =
    strings.formatSubCount(count)

// 发布日期。跨年才带年份，当年只显示月日
fun formatProgramDate(timeMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timeMs <= 0) return ""
    val target = Calendar.getInstance().apply { timeInMillis = timeMs }
    val now = Calendar.getInstance().apply { timeInMillis = nowMs }
    val month = target.get(Calendar.MONTH) + 1
    val day = target.get(Calendar.DAY_OF_MONTH)
    return if (target.get(Calendar.YEAR) == now.get(Calendar.YEAR)) {
        String.format(Locale.US, "%02d-%02d", month, day)
    } else {
        String.format(Locale.US, "%d-%02d-%02d", target.get(Calendar.YEAR), month, day)
    }
}

// 剩余时长，不足一分钟按一分钟计
fun formatRemaining(remainingMs: Long, strings: PodcastStrings = AppI18n.current.podcast): String =
    strings.formatRemaining(remainingMs)

// 播放队列单行在主播/电台名后附加的时长与进度文案（未播不显示百分比）
data class QueuePodcastMeta(
    val durationText: String? = null,
    val progressText: String? = null,
    val isFinished: Boolean = false
) {
    val displayText: String?
        get() = listOfNotNull(durationText, progressText)
            .takeIf { it.isNotEmpty() }
            ?.joinToString("  ")
}

fun formatQueuePodcastMeta(
    itemDurationMs: Long,
    progress: PodcastProgressEntry?,
    livePositionMs: Long? = null,
    liveDurationMs: Long? = null
): QueuePodcastMeta {
    val effectiveDurationMs = liveDurationMs?.takeIf { it > 0L }
        ?: progress?.durationMs?.takeIf { it > 0L }
        ?: itemDurationMs.takeIf { it > 0L }
        ?: 0L
    val durationText = formatProgramDuration(effectiveDurationMs).takeIf { it.isNotBlank() }
    val effectivePositionMs = if (livePositionMs != null) {
        if (livePositionMs > 0L) livePositionMs else progress?.positionMs ?: 0L
    } else {
        progress?.positionMs ?: 0L
    }
    val isFinished = if (livePositionMs != null) {
        effectiveDurationMs > 0L && (
            effectivePositionMs >= effectiveDurationMs * PodcastProgressRules.FINISHED_RATIO ||
                effectiveDurationMs - effectivePositionMs < PodcastProgressRules.FINISHED_REMAINING_MS
            )
    } else {
        progress?.isFinished == true
    }
    val progressText = when {
        isFinished -> "已播完"
        effectiveDurationMs > 0L && effectivePositionMs > 0L && (livePositionMs != null || progress != null) -> {
            val percent = ((effectivePositionMs * 100L) / effectiveDurationMs).toInt().coerceIn(1, 99)
            "已播${percent}%"
        }
        else -> null
    }
    return QueuePodcastMeta(
        durationText = durationText,
        progressText = progressText,
        isFinished = isFinished
    )
}
