package com.lin0721.linmusic.core.share

import com.lin0721.linmusic.core.model.Album
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedAlbum
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongShareLinkTest {

    @Test
    fun neteaseBuildsOnlyForPositiveId() {
        assertEquals("https://music.163.com/song?id=2023954033", SongShareLink.netease(2023954033L))
        assertNull(SongShareLink.netease(0L))
        assertNull(SongShareLink.netease(-1L))
    }

    @Test
    fun qqBuildsOnlyForNonBlankSongMid() {
        assertEquals("https://y.qq.com/n/ryqq/songDetail/0039MnYb0qxYhV", SongShareLink.qq(" 0039MnYb0qxYhV "))
        assertNull(SongShareLink.qq(null))
        assertNull(SongShareLink.qq(""))
        assertNull(SongShareLink.qq("   "))
        assertNull(SongShareLink.qq("0039MnYb?foo=1"))
        assertNull(SongShareLink.qq("0039MnYb 123"))
    }

    @Test
    fun kugouHandlesHashAndAlbumId() {
        assertEquals(
            "https://www.kugou.com/song/#hash=abc123&album_id=98765",
            SongShareLink.kugou(" abc123 ", " 98765 ")
        )
        assertEquals(
            "https://www.kugou.com/song/#hash=abc123",
            SongShareLink.kugou("abc123", null)
        )
        assertEquals(
            "https://www.kugou.com/song/#hash=abc123",
            SongShareLink.kugou("abc123", "")
        )
        assertEquals(
            "https://www.kugou.com/song/#hash=abc123",
            SongShareLink.kugou("abc123", "   ")
        )
        assertEquals(
            "https://www.kugou.com/song/#hash=abc123",
            SongShareLink.kugou("abc123", "0")
        )
        assertEquals(
            "https://www.kugou.com/song/#hash=abc123",
            SongShareLink.kugou("abc123", " 0 ")
        )
        assertEquals(
            "https://www.kugou.com/song/#hash=abc123",
            SongShareLink.kugou("abc123", "98765&evil=1")
        )
        assertNull(SongShareLink.kugou(null, "98765"))
        assertNull(SongShareLink.kugou("   ", "98765"))
        assertNull(SongShareLink.kugou("abc#123", "98765"))
    }

    @Test
    fun resolvesFromExternalTrack() {
        assertNull(SongShareLink.from(null as ExternalTrack?))

        val netease = ExternalTrack(id = "12345", name = "n", artists = "a", platform = MusicPlatform.NETEASE)
        assertEquals("https://music.163.com/song?id=12345", SongShareLink.from(netease))
        assertNull(SongShareLink.from(netease.copy(id = "0")))
        assertNull(SongShareLink.from(netease.copy(id = "invalid")))

        val qq = ExternalTrack(id = "001AbCdE2FgHiJ", name = "q", artists = "a", platform = MusicPlatform.QQ)
        assertEquals("https://y.qq.com/n/ryqq/songDetail/001AbCdE2FgHiJ", SongShareLink.from(qq))
        assertNull(SongShareLink.from(qq.copy(id = "  ")))

        val kugouWithHash = ExternalTrack(
            id = "legacy_id",
            name = "k",
            artists = "a",
            albumId = "5566",
            platform = MusicPlatform.KUGOU,
            hash = "b5e3ca48fc0d01f01db0b6bba570480f"
        )
        assertEquals(
            "https://www.kugou.com/song/#hash=b5e3ca48fc0d01f01db0b6bba570480f&album_id=5566",
            SongShareLink.from(kugouWithHash)
        )
        assertEquals(
            "https://www.kugou.com/song/#hash=legacy_id",
            SongShareLink.from(kugouWithHash.copy(hash = "  ", albumId = "0"))
        )
        assertNull(SongShareLink.from(kugouWithHash.copy(id = "", hash = null)))

        val migu = ExternalTrack(id = "999", name = "m", artists = "a", platform = MusicPlatform.MIGU)
        assertNull(SongShareLink.from(migu))
    }

    @Test
    fun resolvesFromUnifiedTrack() {
        assertNull(SongShareLink.from(null as UnifiedTrack?))

        val netease = UnifiedTrack(id = TrackId.netease(411314657L), name = "n")
        assertEquals("https://music.163.com/song?id=411314657", SongShareLink.from(netease))
        assertNull(SongShareLink.from(UnifiedTrack(id = TrackId.netease(0L), name = "zero")))

        val qq = UnifiedTrack(id = TrackId.qq("0039MnYb0qxYhV"), name = "q")
        assertEquals("https://y.qq.com/n/ryqq/songDetail/0039MnYb0qxYhV", SongShareLink.from(qq))

        val kugouFromMeta = UnifiedTrack(
            id = TrackId.kugou("ABC123"),
            name = "k1",
            album = UnifiedAlbum(id = AlbumId.kugou("111"), name = "alb"),
            kugouMeta = KugouTrackMeta(hash = "DEF456", albumId = "222")
        )
        assertEquals("https://www.kugou.com/song/#hash=DEF456&album_id=222", SongShareLink.from(kugouFromMeta))

        val kugouFallbackAlbum = UnifiedTrack(
            id = TrackId.kugou("ABC123"),
            name = "k2",
            album = UnifiedAlbum(id = AlbumId.kugou("333"), name = "alb")
        )
        assertEquals("https://www.kugou.com/song/#hash=abc123&album_id=333", SongShareLink.from(kugouFallbackAlbum))

        val kugouZeroAlbum = UnifiedTrack(
            id = TrackId.kugou("ABC123"),
            name = "k3",
            kugouMeta = KugouTrackMeta(hash = " ", albumId = " 0 ")
        )
        assertEquals("https://www.kugou.com/song/#hash=abc123", SongShareLink.from(kugouZeroAlbum))

        // kugouMeta.albumId 为 "0" 时应回退到 album.id.rawId
        val kugouZeroMetaFallbackAlbum = UnifiedTrack(
            id = TrackId.kugou("ABC123"),
            name = "k4",
            album = UnifiedAlbum(id = AlbumId.kugou("444"), name = "alb"),
            kugouMeta = KugouTrackMeta(hash = "DEF456", albumId = "0")
        )
        assertEquals("https://www.kugou.com/song/#hash=DEF456&album_id=444", SongShareLink.from(kugouZeroMetaFallbackAlbum))

        // 酷狗私有云盘未匹配公开曲库时返回 null；已匹配公开 mixSongId 时可生成链接
        val kugouPrivateCloud = UnifiedTrack(
            id = TrackId.kugou("CLOUD123"),
            name = "cloud",
            kugouMeta = KugouTrackMeta(hash = "CLOUD123", isCloudTrack = true)
        )
        assertNull(SongShareLink.from(kugouPrivateCloud))
        val kugouMatchedCloud = UnifiedTrack(
            id = TrackId.kugou("CLOUD123"),
            name = "cloudMatched",
            kugouMeta = KugouTrackMeta(hash = "CLOUD123", mixSongId = 12345L, isCloudTrack = true)
        )
        assertEquals("https://www.kugou.com/song/#hash=CLOUD123", SongShareLink.from(kugouMatchedCloud))

        val local = UnifiedTrack(id = TrackId.local("content://media/1"), name = "local", localUri = "content://media/1")
        assertNull(SongShareLink.from(local))

        val kuwo = UnifiedTrack(id = TrackId.of(MusicPlatform.KUWO, "888"), name = "kuwo")
        assertNull(SongShareLink.from(kuwo))
    }

    @Test
    fun resolvesFromQueueItemAndFiltersLocalOrPodcast() {
        assertNull(SongShareLink.from(null as QueueItem?))

        // 播客节目（radioId > 0）不生成歌曲链接
        val podcast = QueueItem(songId = 2023954033L, title = "pod", artist = "host", coverUrl = "", radioId = 99L)
        assertNull(SongShareLink.from(podcast))

        // 未匹配本地曲目（负数 songId 或 LOCAL TrackId）返回 null
        val unmatchedLocal = QueueItem(songId = -100L, title = "local", artist = "a", coverUrl = "", localUri = "content://media/1")
        assertNull(SongShareLink.from(unmatchedLocal))
        val localWithTrackId = QueueItem(songId = 100L, title = "local", artist = "a", coverUrl = "", trackId = TrackId.local("file:///a.flac"))
        assertNull(SongShareLink.from(localWithTrackId))

        // 已匹配网易云的本地文件（正数 songId + localUri）与列表入口保持一致，可生成网易云链接
        val matchedLocal = QueueItem(songId = 2023954033L, title = "matched", artist = "a", coverUrl = "", localUri = "content://media/1")
        assertEquals("https://music.163.com/song?id=2023954033", SongShareLink.from(matchedLocal))

        // 酷狗私有云盘队列项未匹配公开曲库时返回 null
        val kugouPrivateCloudQueue = QueueItem.fromUnified(
            UnifiedTrack(
                id = TrackId.kugou("CLOUD999"),
                name = "cloud",
                kugouMeta = KugouTrackMeta(hash = "CLOUD999", isCloudTrack = true)
            )
        )
        assertNull(SongShareLink.from(kugouPrivateCloudQueue))

        // 外部平台带预解析直链（localUri 暂存 URL）仍应正常解析链接
        val qqWithPlayUrl = QueueItem(
            songId = -100L,
            title = "qq",
            artist = "a",
            coverUrl = "",
            localUri = "https://stream.example.com/qq.mp3",
            external = ExternalTrack(id = "0039MnYb0qxYhV", name = "qq", artists = "a", platform = MusicPlatform.QQ)
        )
        assertEquals("https://y.qq.com/n/ryqq/songDetail/0039MnYb0qxYhV", SongShareLink.from(qqWithPlayUrl))

        val kugouUnified = QueueItem.fromUnified(
            UnifiedTrack(
                id = TrackId.kugou("B5E3CA48FC0D01F01DB0B6BBA570480F"),
                name = "kg",
                kugouMeta = KugouTrackMeta(hash = "b5e3ca48fc0d01f01db0b6bba570480f", albumId = "778899")
            )
        )
        assertEquals(
            "https://www.kugou.com/song/#hash=b5e3ca48fc0d01f01db0b6bba570480f&album_id=778899",
            SongShareLink.from(kugouUnified)
        )

        val legacyNetease = QueueItem(songId = 2023954033L, title = "wy", artist = "a", coverUrl = "")
        assertEquals("https://music.163.com/song?id=2023954033", SongShareLink.from(legacyNetease))

        val invalidNegative = QueueItem(songId = -1L, title = "bad", artist = "a", coverUrl = "")
        assertNull(SongShareLink.from(invalidNegative))
    }

    @Test
    fun buildsQrBridgeAndMelodiaUrlsWithUtf8EncodingAndTruncation() {
        assertEquals(
            "https://rinchao0721.github.io/Melodia/share/?p=netease&id=2023954033&t=%E6%99%B4%E5%A4%A9&ar=%E5%91%A8%E6%9D%B0%E4%BC%A6",
            SongShareLink.qrShareUrl(2023954033L, title = " 晴天 ", artist = " 周杰伦 ")
        )
        assertEquals(
            "melodia://song?p=netease&id=2023954033&t=%E6%99%B4%E5%A4%A9&ar=%E5%91%A8%E6%9D%B0%E4%BC%A6",
            SongShareLink.melodiaSongUrl(2023954033L, title = " 晴天 ", artist = " 周杰伦 ")
        )

        // 空格编码为 %20，特殊字符 &, ?, # 编码后不破坏查询结构
        val encoded = SongShareLink.qrShareUrl(
            platform = MusicPlatform.QQ,
            id = "0039MnYb0qxYhV",
            title = "A & B? #1",
            artist = "Jay / Chou"
        )!!
        assertTrue(encoded.contains("t=A%20%26%20B%3F%20%231"))
        assertTrue(encoded.contains("ar=Jay%20%2F%20Chou"))

        // 超过 18 字符自动截断
        val longTitle = "1234567890".repeat(3)
        val longArtist = "abcdefghij".repeat(3)
        val truncatedUrl = SongShareLink.qrShareUrl(12345L, title = longTitle, artist = longArtist)!!
        assertTrue(truncatedUrl.contains("t=${longTitle.take(18)}&"))
        assertTrue(truncatedUrl.endsWith("ar=${longArtist.take(18)}"))

        // 18 字符边界处遇到代理对不拆断
        val prefix17 = "a".repeat(17)
        val surrogateBoundary = SongShareLink.qrShareUrl(12345L, title = "$prefix17\uD83C\uDFB5")!!
        assertTrue(surrogateBoundary.endsWith("t=$prefix17"))

        // 酷狗包含有效 albumId，过滤 "0"
        assertEquals(
            "https://rinchao0721.github.io/Melodia/share/?p=kugou&id=abc123&a=98765&t=Song",
            SongShareLink.qrShareUrl(MusicPlatform.KUGOU, "abc123", "98765", "Song", "  ")
        )
        assertEquals(
            "https://rinchao0721.github.io/Melodia/share/?p=kugou&id=abc123",
            SongShareLink.qrShareUrl(MusicPlatform.KUGOU, "abc123", "0", null, null)
        )
        assertNull(SongShareLink.qrShareUrl(0L, "Song", "Artist"))
        assertNull(SongShareLink.qrShareUrl(MusicPlatform.LOCAL, "1", null, "Song", "Artist"))
    }

    @Test
    fun buildsQrUrlsFromModelsAndFiltersInvalidEntries() {
        val qqExternal = ExternalTrack(
            id = "0039MnYb0qxYhV",
            name = "晴天",
            artists = "周杰伦",
            platform = MusicPlatform.QQ
        )
        assertEquals(
            "https://rinchao0721.github.io/Melodia/share/?p=qq&id=0039MnYb0qxYhV&t=%E6%99%B4%E5%A4%A9&ar=%E5%91%A8%E6%9D%B0%E4%BC%A6",
            SongShareLink.qrShareUrl(qqExternal)
        )

        val kugouUnified = UnifiedTrack(
            id = TrackId.kugou("ABC123"),
            name = "以我",
            artists = listOf(UnifiedArtist(name = "张赫煊")),
            album = UnifiedAlbum(id = AlbumId.kugou("444"), name = "alb"),
            kugouMeta = KugouTrackMeta(hash = "DEF456", albumId = "0")
        )
        assertEquals(
            "https://rinchao0721.github.io/Melodia/share/?p=kugou&id=DEF456&a=444&t=%E4%BB%A5%E6%88%91&ar=%E5%BC%A0%E8%B5%AB%E7%85%8A",
            SongShareLink.qrShareUrl(kugouUnified)
        )

        val kugouPrivateCloud = UnifiedTrack(
            id = TrackId.kugou("CLOUD123"),
            name = "cloud",
            kugouMeta = KugouTrackMeta(hash = "CLOUD123", isCloudTrack = true)
        )
        assertNull(SongShareLink.qrShareUrl(kugouPrivateCloud))
        assertNull(SongShareLink.melodiaSongUrl(kugouPrivateCloud))

        val podcast = QueueItem(songId = 2023954033L, title = "pod", artist = "host", coverUrl = "", radioId = 99L)
        assertNull(SongShareLink.qrShareUrl(podcast))

        val unmatchedLocal = QueueItem(songId = -100L, title = "local", artist = "a", coverUrl = "", localUri = "file:///a.mp3")
        assertNull(SongShareLink.qrShareUrl(unmatchedLocal))

        val track = Track(id = 411314657L, name = "SongA", ar = listOf(Artist(id = 1L, name = "ArtistA")))
        assertEquals(
            "https://rinchao0721.github.io/Melodia/share/?p=netease&id=411314657&t=SongA&ar=ArtistA",
            SongShareLink.qrShareUrl(track)
        )
        assertNull(SongShareLink.qrShareUrl(track, isNetease = false))

        assertEquals(
            "https://rinchao0721.github.io/Melodia/share/?p=kugou&id=b5e3&a=5566&t=SongA&ar=ArtistA",
            SongShareLink.qrShareUrlFromLink("https://www.kugou.com/song/#hash=b5e3&album_id=5566", "SongA", "ArtistA")
        )
    }
}
