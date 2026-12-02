package com.lin0721.linmusic.core.dlna

object DlnaTime {

    private val hmsRegex = Regex("""^(\d+):([0-5]?\d):([0-5]?\d)(?:\.(\d+))?$""")
    private val msRegex = Regex("""^(\d+):([0-5]?\d)(?:\.(\d+))?$""")
    private val secondsRegex = Regex("""^(\d+)(?:\.(\d+))?$""")

    // 兼容 H:MM:SS(.mmm)、MM:SS、纯秒数；空串和 NOT_IMPLEMENTED 返回 null
    fun parseDlnaTime(raw: String?): Long? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty() || text.equals("NOT_IMPLEMENTED", ignoreCase = true)) {
            return null
        }

        hmsRegex.matchEntire(text)?.let { match ->
            val hours = match.groupValues[1].toLongOrNull() ?: return null
            val minutes = match.groupValues[2].toLongOrNull() ?: return null
            val seconds = match.groupValues[3].toLongOrNull() ?: return null
            val millis = parseFractionMillis(match.groupValues[4])
            return ((hours * 3600L + minutes * 60L + seconds) * 1000L) + millis
        }

        msRegex.matchEntire(text)?.let { match ->
            val minutes = match.groupValues[1].toLongOrNull() ?: return null
            val seconds = match.groupValues[2].toLongOrNull() ?: return null
            val millis = parseFractionMillis(match.groupValues[3])
            return ((minutes * 60L + seconds) * 1000L) + millis
        }

        secondsRegex.matchEntire(text)?.let { match ->
            val seconds = match.groupValues[1].toLongOrNull() ?: return null
            val millis = parseFractionMillis(match.groupValues[2])
            return seconds * 1000L + millis
        }

        return null
    }

    fun formatDlnaTime(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatDidlDuration(ms: Long): String {
        val safeMs = ms.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val millis = safeMs % 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(java.util.Locale.ROOT, "%d:%02d:%02d.%03d", hours, minutes, seconds, millis)
    }

    private fun parseFractionMillis(fraction: String): Long {
        if (fraction.isEmpty()) return 0L
        val padded = fraction.take(3).padEnd(3, '0')
        return padded.toLongOrNull() ?: 0L
    }
}
