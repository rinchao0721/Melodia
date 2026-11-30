package com.lin0721.linmusic.desktop.player

import com.lin0721.linmusic.core.dlna.DlnaCastTrack
import com.lin0721.linmusic.core.dlna.DlnaFormatPolicy
import com.lin0721.linmusic.core.dlna.DlnaMediaSource
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.MusicPlatform
import java.io.File
import java.net.URI

internal object DlnaQualityFallback {

    fun nextDowngradeLevel(currentLevel: String?, mimeType: String?): String? {
        val normalized = currentLevel?.trim()?.lowercase()
        return when (normalized) {
            "higher", "standard" -> null
            "exhigh" -> "higher"
            "lossless", "hires", "jymaster", "sky", "jyeffect", "dolby" -> "exhigh"
            else -> {
                if (mimeType != null && DlnaFormatPolicy.isLossless(mimeType)) "exhigh" else "higher"
            }
        }
    }

    fun displayName(level: String): String = when (level.trim().lowercase()) {
        "exhigh" -> "极高"
        "higher" -> "较高"
        else -> level
    }

    fun toMediaSource(urlOrPath: String): DlnaMediaSource {
        val trimmed = urlOrPath.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return DlnaMediaSource.Remote(url = trimmed)
        }
        val localPath = if (trimmed.startsWith("file://", ignoreCase = true)) {
            runCatching { File(URI(trimmed)).absolutePath }.getOrElse { trimmed.removePrefix("file://") }
        } else {
            trimmed
        }
        return DlnaMediaSource.LocalFile(localPath)
    }

    fun guessMimeFromPath(urlOrPath: String): String? {
        val ext = urlOrPath.substringBefore('?').substringBefore('#').substringAfterLast('.', "").lowercase()
        return when (ext) {
            "mp3" -> "audio/mpeg"
            "flac" -> "audio/flac"
            "m4a", "mp4" -> "audio/mp4"
            "aac" -> "audio/aac"
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            else -> null
        }
    }

    fun buildCastTrack(
        item: QueueItem,
        urlOrPath: String,
        durationMs: Long?
    ): DlnaCastTrack {
        val source = toMediaSource(urlOrPath)
        val mimeHint = guessMimeFromPath(urlOrPath)
        return DlnaCastTrack(
            id = item.songId.toString(),
            source = source,
            mimeType = mimeHint,
            title = item.title,
            artist = item.artist,
            album = item.external?.albumName.orEmpty(),
            coverUrl = item.coverUrl.takeIf { it.isNotBlank() },
            durationMs = durationMs?.takeIf { it > 0L } ?: item.external?.durationMs?.takeIf { it > 0L }
        )
    }

    fun isLocalOnlyTrack(item: QueueItem): Boolean {
        if (!item.localUri.isNullOrBlank()) return true
        if (item.effectivePlatform == MusicPlatform.KUGOU) return false
        return item.songId <= 0L && item.external == null
    }
}
