package com.lin0721.linmusic.desktop.player

import com.lin0721.linmusic.core.dlna.DlnaMediaSource
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DlnaPlaybackSupportTest {

    @Test
    fun nextDowngradeLevelFollowsLadder() {
        assertEquals("exhigh", DlnaQualityFallback.nextDowngradeLevel("lossless", "audio/flac"))
        assertEquals("exhigh", DlnaQualityFallback.nextDowngradeLevel("hires", "audio/flac"))
        assertEquals("exhigh", DlnaQualityFallback.nextDowngradeLevel("jymaster", "audio/flac"))
        assertEquals("higher", DlnaQualityFallback.nextDowngradeLevel("exhigh", "audio/mpeg"))
        assertNull(DlnaQualityFallback.nextDowngradeLevel("higher", "audio/mpeg"))
        assertNull(DlnaQualityFallback.nextDowngradeLevel("standard", "audio/mpeg"))
        assertEquals("exhigh", DlnaQualityFallback.nextDowngradeLevel(null, "audio/flac"))
        assertEquals("higher", DlnaQualityFallback.nextDowngradeLevel(null, "audio/mpeg"))
    }

    @Test
    fun downgradeMessageUsesQualityLabels() {
        assertEquals("设备不支持该格式，已切换为 极高 音质", DlnaQualityFallback.downgradeMessage("exhigh"))
        assertEquals("设备不支持该格式，已切换为 较高 音质", DlnaQualityFallback.downgradeMessage("higher"))
    }

    @Test
    fun toMediaSourceDistinguishesRemoteAndLocal() {
        val remote = DlnaQualityFallback.toMediaSource("https://example.com/a.mp3?token=1")
        assertTrue(remote is DlnaMediaSource.Remote)
        assertEquals("https://example.com/a.mp3?token=1", (remote as DlnaMediaSource.Remote).url)

        val local = DlnaQualityFallback.toMediaSource("C:\\Music\\track.flac")
        assertTrue(local is DlnaMediaSource.LocalFile)
        assertEquals("C:\\Music\\track.flac", (local as DlnaMediaSource.LocalFile).path)
    }

    @Test
    fun guessMimeFromPathHandlesExtensionsAndQuery() {
        assertEquals("audio/flac", DlnaQualityFallback.guessMimeFromPath("https://cdn.test/song.FLAC?v=2"))
        assertEquals("audio/mpeg", DlnaQualityFallback.guessMimeFromPath("C:\\audio\\song.mp3"))
        assertEquals("audio/mp4", DlnaQualityFallback.guessMimeFromPath("song.m4a"))
        assertNull(DlnaQualityFallback.guessMimeFromPath("https://cdn.test/stream"))
    }

    @Test
    fun buildCastTrackPopulatesMetadata() {
        val item = QueueItem(
            songId = 12345L,
            title = "测试曲目",
            artist = "测试歌手",
            coverUrl = "https://img.test/cover.jpg",
            external = ExternalTrack(
                id = "ext-1",
                name = "测试曲目",
                artists = "测试歌手",
                albumName = "测试专辑",
                durationMs = 210_000L,
                platform = MusicPlatform.KUGOU
            )
        )
        val track = DlnaQualityFallback.buildCastTrack(item, "https://cdn.test/audio.mp3", durationMs = null)
        assertEquals("12345", track.id)
        assertEquals("测试曲目", track.title)
        assertEquals("测试歌手", track.artist)
        assertEquals("测试专辑", track.album)
        assertEquals("https://img.test/cover.jpg", track.coverUrl)
        assertEquals(210_000L, track.durationMs)
        assertEquals("audio/mpeg", track.mimeType)
    }

    @Test
    fun isLocalOnlyTrackIdentifiesLocalVsOnline() {
        val localItem = QueueItem(songId = -1L, title = "本地", artist = "歌手", coverUrl = "", localUri = "C:\\a.flac")
        val onlineNetease = QueueItem(songId = 1001L, title = "在线", artist = "歌手", coverUrl = "")
        val onlineKugou = QueueItem(
            songId = -2L,
            title = "酷狗",
            artist = "歌手",
            coverUrl = "",
            trackId = TrackId.of(MusicPlatform.KUGOU, "hash123")
        )

        assertTrue(DlnaQualityFallback.isLocalOnlyTrack(localItem))
        assertFalse(DlnaQualityFallback.isLocalOnlyTrack(onlineNetease))
        assertFalse(DlnaQualityFallback.isLocalOnlyTrack(onlineKugou))
    }
}
