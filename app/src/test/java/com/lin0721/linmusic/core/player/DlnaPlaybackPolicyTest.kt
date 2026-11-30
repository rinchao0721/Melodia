package com.lin0721.linmusic.core.player

import com.lin0721.linmusic.core.dlna.DlnaMediaSource
import com.lin0721.linmusic.core.platform.UnifiedAudioQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DlnaPlaybackPolicyTest {

    @Test
    fun `trackEnded replays current in single loop and plays next otherwise`() {
        assertEquals(
            DlnaPlaybackPolicy.TrackEndAction.ReplayCurrent,
            DlnaPlaybackPolicy.onTrackEnded(PlayMode.SINGLE_LOOP)
        )
        assertEquals(
            DlnaPlaybackPolicy.TrackEndAction.PlayNext,
            DlnaPlaybackPolicy.onTrackEnded(PlayMode.LIST_LOOP)
        )
        assertEquals(
            DlnaPlaybackPolicy.TrackEndAction.PlayNext,
            DlnaPlaybackPolicy.onTrackEnded(PlayMode.SHUFFLE)
        )
    }

    @Test
    fun `disconnected resumes at clamped lastPositionMs paused`() {
        val action = DlnaPlaybackPolicy.onDisconnected(45_120L)
        assertEquals(45_120L, action.resumePositionMs)
        assertEquals(false, action.playWhenReady)

        val negative = DlnaPlaybackPolicy.onDisconnected(-100L)
        assertEquals(0L, negative.resumePositionMs)
    }

    @Test
    fun `unsupportedFormat skips local or downloaded track immediately`() {
        val action = DlnaPlaybackPolicy.onUnsupportedFormat(
            isLocalOrDownloaded = true,
            currentCap = null,
            resolvedQuality = UnifiedAudioQuality.LOSSLESS,
            mimeType = "audio/flac"
        )
        assertTrue(action is DlnaPlaybackPolicy.UnsupportedFormatAction.Skip)
    }

    @Test
    fun `unsupportedFormat downgrades online track along lossless to exhigh to higher`() {
        val step1 = DlnaPlaybackPolicy.onUnsupportedFormat(
            isLocalOrDownloaded = false,
            currentCap = null,
            resolvedQuality = UnifiedAudioQuality.HIRES,
            mimeType = "audio/flac"
        )
        assertEquals(
            DlnaPlaybackPolicy.UnsupportedFormatAction.Downgrade(
                nextQuality = UnifiedAudioQuality.EXHIGH,
                toastMessage = "设备不支持该格式，已切换为 极高 音质"
            ),
            step1
        )

        val step2 = DlnaPlaybackPolicy.onUnsupportedFormat(
            isLocalOrDownloaded = false,
            currentCap = UnifiedAudioQuality.EXHIGH,
            resolvedQuality = UnifiedAudioQuality.EXHIGH,
            mimeType = "audio/mpeg"
        )
        assertEquals(
            DlnaPlaybackPolicy.UnsupportedFormatAction.Downgrade(
                nextQuality = UnifiedAudioQuality.HIGHER,
                toastMessage = "设备不支持该格式，已切换为 较高 音质"
            ),
            step2
        )

        val step3 = DlnaPlaybackPolicy.onUnsupportedFormat(
            isLocalOrDownloaded = false,
            currentCap = UnifiedAudioQuality.HIGHER,
            resolvedQuality = UnifiedAudioQuality.HIGHER,
            mimeType = "audio/mpeg"
        )
        assertTrue(step3 is DlnaPlaybackPolicy.UnsupportedFormatAction.Skip)
    }

    @Test
    fun `applyQualityCap never upgrades below preferred`() {
        assertEquals(
            UnifiedAudioQuality.EXHIGH,
            DlnaPlaybackPolicy.applyQualityCap(UnifiedAudioQuality.LOSSLESS, UnifiedAudioQuality.EXHIGH)
        )
        assertEquals(
            UnifiedAudioQuality.STANDARD,
            DlnaPlaybackPolicy.applyQualityCap(UnifiedAudioQuality.STANDARD, UnifiedAudioQuality.EXHIGH)
        )
    }

    @Test
    fun `mediaSourceForUri maps content file and remote uris`() {
        assertEquals(
            DlnaMediaSource.Platform("content://media/external/audio/media/42"),
            DlnaPlaybackPolicy.mediaSourceForUri("content://media/external/audio/media/42")
        )
        assertEquals(
            DlnaMediaSource.LocalFile("/storage/emulated/0/Music/a.flac"),
            DlnaPlaybackPolicy.mediaSourceForUri("file:///storage/emulated/0/Music/a.flac")
        )
        assertEquals(
            DlnaMediaSource.Remote("https://example.com/a.mp3"),
            DlnaPlaybackPolicy.mediaSourceForUri("https://example.com/a.mp3")
        )
    }
}
