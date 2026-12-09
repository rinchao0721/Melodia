package com.lin0721.linmusic.feature.podcast.domain

import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.feature.podcast.ui.FakePlaybackController
import com.lin0721.linmusic.feature.podcast.ui.testProgram
import com.lin0721.linmusic.feature.podcast.ui.testProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PodcastPlaybackTest {

    @Test
    fun `默认不反转队列并保持原顺序与续播进度`() {
        val controller = FakePlaybackController()
        val programs = listOf(testProgram(1), testProgram(2), testProgram(3))
        val progress = mapOf(20L to testProgress(20L, positionMs = 45_000L))

        controller.playPodcastPrograms(programs, index = 1, progress = progress)

        val call = controller.queueCalls.single()
        assertEquals(listOf(10L, 20L, 30L), call.items.map { it.songId })
        assertEquals(1, call.startIndex)
        assertEquals(PlaybackController.CONTEXT_PODCAST, call.playContext)
        assertEquals(45_000L, call.startPositionMs)
    }

    @Test
    fun `开启队列反转时按逆序入队并正确映射起播下标与续播进度`() {
        val controller = FakePlaybackController()
        val programs = listOf(testProgram(4), testProgram(3), testProgram(2), testProgram(1))
        val progress = mapOf(20L to testProgress(20L, positionMs = 72_000L))

        controller.playPodcastPrograms(programs, index = 2, progress = progress, reverseQueue = true)

        val call = controller.queueCalls.single()
        assertEquals(listOf(10L, 20L, 30L, 40L), call.items.map { it.songId })
        assertEquals(1, call.startIndex)
        assertEquals(20L, call.items[call.startIndex].songId)
        assertEquals(72_000L, call.startPositionMs)
    }

    @Test
    fun `反转队列在边界与越界下标下安全裁剪并映射`() {
        val controller = FakePlaybackController()
        val programs = listOf(testProgram(3), testProgram(2), testProgram(1))

        controller.playPodcastPrograms(emptyList(), index = 0, progress = emptyMap(), reverseQueue = true)
        assertTrue(controller.queueCalls.isEmpty())

        controller.playPodcastPrograms(listOf(testProgram(9)), index = 0, progress = emptyMap(), reverseQueue = true)
        assertEquals(0, controller.queueCalls.last().startIndex)
        assertEquals(listOf(90L), controller.queueCalls.last().items.map { it.songId })

        controller.playPodcastPrograms(programs, index = -5, progress = emptyMap(), reverseQueue = true)
        assertEquals(2, controller.queueCalls.last().startIndex)
        assertEquals(30L, controller.queueCalls.last().items[2].songId)

        controller.playPodcastPrograms(programs, index = 99, progress = emptyMap(), reverseQueue = true)
        assertEquals(0, controller.queueCalls.last().startIndex)
        assertEquals(10L, controller.queueCalls.last().items[0].songId)
    }
}
