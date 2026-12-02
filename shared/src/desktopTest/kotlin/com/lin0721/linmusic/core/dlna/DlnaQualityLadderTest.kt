package com.lin0721.linmusic.core.dlna

import com.lin0721.linmusic.core.platform.UnifiedAudioQuality
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DlnaQualityLadderTest {

    @Test
    fun losslessAndAboveDowngradesToExhigh() {
        val losslessPlus = listOf(
            UnifiedAudioQuality.LOSSLESS,
            UnifiedAudioQuality.HIRES,
            UnifiedAudioQuality.SURROUND,
            UnifiedAudioQuality.IMMERSIVE,
            UnifiedAudioQuality.DOLBY,
            UnifiedAudioQuality.MASTER
        )
        for (quality in losslessPlus) {
            assertEquals(UnifiedAudioQuality.EXHIGH, DlnaQualityLadder.nextQuality(quality, "audio/flac"))
        }
    }

    @Test
    fun exhighDowngradesToHigherAndHigherOrBelowReturnsNull() {
        assertEquals(UnifiedAudioQuality.HIGHER, DlnaQualityLadder.nextQuality(UnifiedAudioQuality.EXHIGH, "audio/mpeg"))
        assertNull(DlnaQualityLadder.nextQuality(UnifiedAudioQuality.HIGHER, "audio/mpeg"))
        assertNull(DlnaQualityLadder.nextQuality(UnifiedAudioQuality.STANDARD, "audio/mpeg"))
    }

    @Test
    fun unknownCurrentFallsBackByMimeLosslessCheck() {
        assertEquals(UnifiedAudioQuality.EXHIGH, DlnaQualityLadder.nextQuality(null, "audio/flac"))
        assertEquals(UnifiedAudioQuality.EXHIGH, DlnaQualityLadder.nextQuality(null, "audio/wav"))
        assertEquals(UnifiedAudioQuality.HIGHER, DlnaQualityLadder.nextQuality(null, "audio/mpeg"))
        assertEquals(UnifiedAudioQuality.HIGHER, DlnaQualityLadder.nextQuality(null, null))
    }

    @Test
    fun messagesMatchExpectedCopy() {
        assertEquals("设备不支持该格式，已切换为 极高 音质", DlnaQualityLadder.downgradeMessage(UnifiedAudioQuality.EXHIGH.displayName))
        assertEquals("设备不支持该格式，已切换为 较高 音质", DlnaQualityLadder.downgradeMessage(UnifiedAudioQuality.HIGHER.displayName))
        assertEquals("设备不支持该格式，已跳过", DlnaQualityLadder.SKIP_TOAST_MESSAGE)
    }
}
