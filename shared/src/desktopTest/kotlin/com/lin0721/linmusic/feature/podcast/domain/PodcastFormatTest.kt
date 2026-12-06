package com.lin0721.linmusic.feature.podcast.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PodcastFormatTest {

    private fun entry(positionMs: Long, durationMs: Long = 3_600_000L) = PodcastProgressEntry(
        songId = 10L,
        title = "节目10",
        subtitle = "电台 · 主播",
        coverUrl = "",
        durationMs = durationMs,
        positionMs = positionMs,
        updatedAtMs = 1L,
        radioId = 7L
    )

    @Test
    fun `未播放且有时长时只显示时长不显示百分比`() {
        val meta = formatQueuePodcastMeta(itemDurationMs = 754_000L, progress = null)
        assertEquals("12:34", meta.durationText)
        assertNull(meta.progressText)
        assertFalse(meta.isFinished)
        assertEquals("12:34", meta.displayText)
    }

    @Test
    fun `未播放且无时长时返回空展示文本`() {
        val meta = formatQueuePodcastMeta(itemDurationMs = 0L, progress = null)
        assertNull(meta.durationText)
        assertNull(meta.progressText)
        assertNull(meta.displayText)
    }

    @Test
    fun `不足百分之一且已起播时按百分之一显示`() {
        val meta = formatQueuePodcastMeta(
            itemDurationMs = 6_000_000L,
            progress = entry(positionMs = 5_000L, durationMs = 6_000_000L)
        )
        assertEquals("1:40:00", meta.durationText)
        assertEquals("已播1%", meta.progressText)
        assertFalse(meta.isFinished)
        assertEquals("1:40:00  已播1%", meta.displayText)
    }

    @Test
    fun `播放至百分之九十时显示正确文案`() {
        val meta = formatQueuePodcastMeta(
            itemDurationMs = 3_600_000L,
            progress = entry(positionMs = 3_240_000L, durationMs = 3_600_000L)
        )
        assertEquals("1:00:00  已播90%", meta.displayText)
    }

    @Test
    fun `达到完播比例或剩余不足阈值时显示已播完`() {
        val byRatio = formatQueuePodcastMeta(
            itemDurationMs = 3_600_000L,
            progress = entry(positionMs = 3_420_000L, durationMs = 3_600_000L)
        )
        assertTrue(byRatio.isFinished)
        assertEquals("1:00:00  已播完", byRatio.displayText)

        val byRemaining = formatQueuePodcastMeta(
            itemDurationMs = 600_000L,
            progress = entry(positionMs = 595_000L, durationMs = 600_000L)
        )
        assertTrue(byRemaining.isFinished)
        assertEquals("10:00  已播完", byRemaining.displayText)
    }

    @Test
    fun `当前播放项优先使用实时进度，并在实时时长未就绪时回落到存储时长`() {
        val meta = formatQueuePodcastMeta(
            itemDurationMs = 0L,
            progress = entry(positionMs = 360_000L, durationMs = 3_600_000L),
            livePositionMs = 1_800_000L,
            liveDurationMs = 0L
        )
        assertEquals("1:00:00  已播50%", meta.displayText)

        val fallbackToStoredPos = formatQueuePodcastMeta(
            itemDurationMs = 3_600_000L,
            progress = entry(positionMs = 360_000L, durationMs = 3_600_000L),
            livePositionMs = 0L,
            liveDurationMs = 3_600_000L
        )
        assertEquals("1:00:00  已播10%", fallbackToStoredPos.displayText)
    }

    @Test
    fun `队列项缺少时长时回落到进度记录时长`() {
        val meta = formatQueuePodcastMeta(
            itemDurationMs = 0L,
            progress = entry(positionMs = 1_620_000L, durationMs = 3_600_000L)
        )
        assertEquals("1:00:00  已播45%", meta.displayText)
    }
}
