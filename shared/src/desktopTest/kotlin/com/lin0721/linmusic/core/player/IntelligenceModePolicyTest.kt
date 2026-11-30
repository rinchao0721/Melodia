package com.lin0721.linmusic.core.player

import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.source.MusicPlatform
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntelligenceModePolicyTest {

    private val neteaseTrack = QueueItem(songId = 1001L, title = "Song", artist = "Artist", coverUrl = "")
    private val kugouTrack = QueueItem(
        songId = -1L,
        title = "Kugou",
        artist = "Artist",
        coverUrl = "",
        trackId = TrackId.of(MusicPlatform.KUGOU, "kg_1")
    )
    private val likedSource = PlaySource(PlaySource.Kind.PLAYLIST, id = 888L, name = "我喜欢的音乐")
    private val normalSource = PlaySource(PlaySource.Kind.PLAYLIST, id = 999L, name = "普通歌单")

    @Test
    fun `偏好开启且播红心歌单时进入心动`() {
        assertTrue(
            IntelligenceModePolicy.canAutoEnter(
                intelligencePreferred = true,
                playContext = null,
                source = likedSource,
                likedPlaylistId = 888L,
                seedItem = neteaseTrack
            )
        )
    }

    @Test
    fun `偏好开启但播普通歌单时不进入心动`() {
        assertFalse(
            IntelligenceModePolicy.canAutoEnter(
                intelligencePreferred = true,
                playContext = null,
                source = normalSource,
                likedPlaylistId = 888L,
                seedItem = neteaseTrack
            )
        )
    }

    @Test
    fun `偏好关闭时播红心歌单也不进入心动`() {
        assertFalse(
            IntelligenceModePolicy.canAutoEnter(
                intelligencePreferred = false,
                playContext = null,
                source = likedSource,
                likedPlaylistId = 888L,
                seedItem = neteaseTrack
            )
        )
    }

    @Test
    fun `非网易曲目或已有特殊上下文时不进入心动`() {
        assertFalse(
            IntelligenceModePolicy.canAutoEnter(
                intelligencePreferred = true,
                playContext = null,
                source = likedSource,
                likedPlaylistId = 888L,
                seedItem = kugouTrack
            )
        )
        assertFalse(
            IntelligenceModePolicy.canAutoEnter(
                intelligencePreferred = true,
                playContext = PlaybackController.CONTEXT_PERSONAL_FM,
                source = likedSource,
                likedPlaylistId = 888L,
                seedItem = neteaseTrack
            )
        )
    }
}
