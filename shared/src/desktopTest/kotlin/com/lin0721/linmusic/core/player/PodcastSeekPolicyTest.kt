package com.lin0721.linmusic.core.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PodcastSeekPolicyTest {

    @Test
    fun `快退 15 秒在起点处夹紧到 0`() {
        assertEquals(0L, PodcastSeekPolicy.seekBackTarget(0L))
        assertEquals(0L, PodcastSeekPolicy.seekBackTarget(10_000L))
        assertEquals(0L, PodcastSeekPolicy.seekBackTarget(-500L))
        assertEquals(15_000L, PodcastSeekPolicy.seekBackTarget(30_000L))
    }

    @Test
    fun `快进 15 秒在总时长处夹紧且未知总时长不回跳归零`() {
        assertEquals(45_000L, PodcastSeekPolicy.seekForwardTarget(30_000L, 120_000L))
        assertEquals(120_000L, PodcastSeekPolicy.seekForwardTarget(112_000L, 120_000L))
        assertEquals(120_000L, PodcastSeekPolicy.seekForwardTarget(120_000L, 120_000L))
        assertEquals(30_000L, PodcastSeekPolicy.seekForwardTarget(30_000L, 0L))
        assertEquals(0L, PodcastSeekPolicy.seekForwardTarget(-100L, 0L))
    }
}
