package com.lin0721.linmusic.core.player

import com.lin0721.linmusic.core.dlna.DlnaMediaSource
import com.lin0721.linmusic.core.dlna.DlnaQualityLadder
import com.lin0721.linmusic.core.platform.UnifiedAudioQuality
import java.net.URI

object DlnaPlaybackPolicy {

    sealed interface TrackEndAction {
        data object ReplayCurrent : TrackEndAction
        data object PlayNext : TrackEndAction
    }

    data class DisconnectAction(
        val resumePositionMs: Long,
        val playWhenReady: Boolean = false
    )

    sealed interface UnsupportedFormatAction {
        data class Downgrade(
            val nextQuality: UnifiedAudioQuality,
            val toastMessage: String
        ) : UnsupportedFormatAction

        data class Skip(val toastMessage: String) : UnsupportedFormatAction
    }

    fun onTrackEnded(playMode: PlayMode): TrackEndAction =
        if (playMode == PlayMode.SINGLE_LOOP) TrackEndAction.ReplayCurrent else TrackEndAction.PlayNext

    fun onDisconnected(lastPositionMs: Long): DisconnectAction =
        DisconnectAction(resumePositionMs = lastPositionMs.coerceAtLeast(0L), playWhenReady = false)

    fun onUnsupportedFormat(
        isLocalOrDownloaded: Boolean,
        currentCap: UnifiedAudioQuality?,
        resolvedQuality: UnifiedAudioQuality?,
        mimeType: String
    ): UnsupportedFormatAction {
        if (isLocalOrDownloaded) {
            return UnsupportedFormatAction.Skip(DlnaQualityLadder.skipToastMessage())
        }
        val nextQuality = DlnaQualityLadder.nextQuality(currentCap ?: resolvedQuality, mimeType)
        return if (nextQuality != null) {
            UnsupportedFormatAction.Downgrade(
                nextQuality = nextQuality,
                toastMessage = DlnaQualityLadder.downgradeMessage(nextQuality.displayName)
            )
        } else {
            UnsupportedFormatAction.Skip(DlnaQualityLadder.skipToastMessage())
        }
    }

    fun applyQualityCap(
        preferred: UnifiedAudioQuality,
        cap: UnifiedAudioQuality?
    ): UnifiedAudioQuality = if (cap != null && cap.rank < preferred.rank) cap else preferred

    fun mediaSourceForUri(uri: String, headers: Map<String, String> = emptyMap()): DlnaMediaSource = when {
        uri.startsWith("content://", ignoreCase = true) -> DlnaMediaSource.Platform(uri)
        uri.startsWith("file://", ignoreCase = true) -> {
            val path = runCatching { URI(uri).path }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: uri.removePrefix("file://")
            DlnaMediaSource.LocalFile(path)
        }
        uri.startsWith("http://", ignoreCase = true) || uri.startsWith("https://", ignoreCase = true) -> {
            DlnaMediaSource.Remote(uri, headers)
        }
        else -> DlnaMediaSource.LocalFile(uri)
    }
}
