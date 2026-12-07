package com.lin0721.linmusic.core.deeplink

import com.lin0721.linmusic.core.share.ShareCollectionKind
import com.lin0721.linmusic.core.share.SongShareLink
import com.lin0721.linmusic.core.source.MusicPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NeteaseLinkTest {

    @Test
    fun `parses standard and hash and mobile song urls`() {
        assertEquals(SongLinkTarget.Song(2023954033L), NeteaseLink.target("https://music.163.com/song?id=2023954033"))
        assertEquals(SongLinkTarget.Song(2023954033L), NeteaseLink.target("https://music.163.com/#/song?id=2023954033"))
        assertEquals(SongLinkTarget.Song(2023954033L), NeteaseLink.target("https://music.163.com/#/m/song?id=2023954033"))
        assertEquals(SongLinkTarget.Song(2023954033L), NeteaseLink.target("https://y.music.163.com/m/song?id=2023954033"))
        assertEquals(
            SongLinkTarget.Song(411314657L),
            NeteaseLink.target("https://y.music.163.com/m/song?app_version=9.0&id=411314657&uct2=abc")
        )
    }

    @Test
    fun `parses restful path urls`() {
        assertEquals(SongLinkTarget.Song(12345L), NeteaseLink.target("https://music.163.com/song/12345"))
        assertEquals(SongLinkTarget.Song(12345L), NeteaseLink.target("https://music.163.com/m/song/12345?from=share"))
        assertEquals(SongLinkTarget.Playlist(67890L, isAlbum = false), NeteaseLink.target("https://music.163.com/playlist/67890"))
        assertEquals(SongLinkTarget.Playlist(24680L, isAlbum = true), NeteaseLink.target("https://music.163.com/#/album/24680"))
        assertEquals(SongLinkTarget.Artist(13579L), NeteaseLink.target("https://y.music.163.com/m/artist/13579"))
    }

    @Test
    fun `does not cross query boundary when matching path type`() {
        assertEquals(
            SongLinkTarget.Playlist(123L, isAlbum = false),
            NeteaseLink.target("https://music.163.com/playlist?from=song&id=123")
        )
        assertEquals(
            SongLinkTarget.Playlist(456L, isAlbum = true),
            NeteaseLink.target("https://music.163.com/album?from=song&id=456")
        )
        assertEquals(
            SongLinkTarget.Artist(789L),
            NeteaseLink.target("https://music.163.com/artist?tab=album&id=789")
        )
    }

    @Test
    fun `parses orpheus scheme and share copy`() {
        assertEquals(SongLinkTarget.Song(411314657L), NeteaseLink.target("orpheus://song/411314657"))
        assertEquals(SongLinkTarget.Playlist(9988L, isAlbum = false), NeteaseLink.target("orpheus://playlist/9988"))
        assertEquals(SongLinkTarget.Playlist(7766L, isAlbum = true), NeteaseLink.target("orpheus://album/7766"))
        assertEquals(SongLinkTarget.Artist(5544L), NeteaseLink.target("orpheus://artist/5544"))

        val shareCopy = "分享陈奕迅的单曲《十年》: https://music.163.com/song?id=65528&userid=12345 (来自@网易云音乐)"
        assertEquals(SongLinkTarget.Song(65528L), NeteaseLink.target(shareCopy))
    }

    @Test
    fun `extracts short links and rejects invalid schemes`() {
        assertEquals("https://163cn.tv/aBc123", NeteaseLink.shortLink("打开网易云音乐：https://163cn.tv/aBc123。"))
        assertEquals("http://163cn.tv/XYZ", NeteaseLink.shortLink("http://163cn.tv/XYZ"))

        assertNull(NeteaseLink.target("javascript:music.163.com/song?id=123"))
        assertNull(NeteaseLink.target("ftp://music.163.com/song?id=123"))
        assertNull(NeteaseLink.target("https://music.163.com/playlist?userid=999"))
        assertNull(NeteaseLink.target("普通搜索词"))
    }

    @Test
    fun `parses melodia bridge share urls and melodia scheme with utf8 decoding`() {
        val neteaseBridge = SongShareLink.qrShareUrl(2023954033L, title = "晴天", artist = "周杰伦")!!
        assertEquals(SongLinkTarget.Song(2023954033L), NeteaseLink.target(neteaseBridge))

        val qqBridge = SongShareLink.qrShareUrl(
            platform = MusicPlatform.QQ,
            id = "0039MnYb0qxYhV",
            title = "A & B?",
            artist = "周杰伦 / 费玉清"
        )!!
        assertEquals(
            SongLinkTarget.ExternalSong(
                platform = MusicPlatform.QQ,
                id = "0039MnYb0qxYhV",
                albumId = null,
                title = "A & B?",
                artist = "周杰伦 / 费玉清"
            ),
            NeteaseLink.target(qqBridge)
        )

        val kugouMelodia = SongShareLink.melodiaSongUrl(
            platform = MusicPlatform.KUGOU,
            id = "b5e3ca48fc0d01f01db0b6bba570480f",
            albumId = "215644565",
            title = "以我",
            artist = "张赫煊"
        )!!
        assertEquals(
            SongLinkTarget.ExternalSong(
                platform = MusicPlatform.KUGOU,
                id = "b5e3ca48fc0d01f01db0b6bba570480f",
                albumId = "215644565",
                title = "以我",
                artist = "张赫煊"
            ),
            NeteaseLink.target(kugouMelodia)
        )

        assertEquals(
            SongLinkTarget.Song(411314657L),
            NeteaseLink.target("melodia://song?p=netease&id=411314657")
        )
        assertTrue(NeteaseLink.containsRecognizableLink(qqBridge))
        assertTrue(NeteaseLink.containsRecognizableLink(kugouMelodia))

        // 无效平台或缺失 id 返回 null
        assertNull(NeteaseLink.target("https://rinchao0721.github.io/Melodia/share/?p=migu&id=123"))
        assertNull(NeteaseLink.target("https://rinchao0721.github.io/Melodia/share/?p=netease&id=abc"))
        assertNull(NeteaseLink.target("melodia://song?p=qq"))
    }

    @Test
    fun `parses qq and kugou single song urls`() {
        assertEquals(
            SongLinkTarget.ExternalSong(MusicPlatform.QQ, "0039MnYb0qxYhV"),
            NeteaseLink.target("https://y.qq.com/n/ryqq/songDetail/0039MnYb0qxYhV")
        )
        assertEquals(
            SongLinkTarget.ExternalSong(MusicPlatform.QQ, "0039MnYb0qxYhV"),
            NeteaseLink.target("分享周杰伦的单曲《晴天》 https://y.qq.com/n/ryqq/songDetail/0039MnYb0qxYhV?ADTAG=share")
        )

        assertEquals(
            SongLinkTarget.ExternalSong(MusicPlatform.KUGOU, "b5e3ca48fc0d01f01db0b6bba570480f", "98765"),
            NeteaseLink.target("https://www.kugou.com/song/#hash=b5e3ca48fc0d01f01db0b6bba570480f&album_id=98765")
        )
        assertEquals(
            SongLinkTarget.ExternalSong(MusicPlatform.KUGOU, "abc123", "555"),
            NeteaseLink.target("https://www.kugou.com/song/#album_id=555&hash=abc123")
        )
        assertEquals(
            SongLinkTarget.ExternalSong(MusicPlatform.KUGOU, "abc123", null),
            NeteaseLink.target("https://www.kugou.com/song/#hash=abc123&album_id=0")
        )
    }

    @Test
    fun `parses collection bridge and melodia scheme links`() {
        assertEquals(
            SongLinkTarget.Playlist(12345L, isAlbum = false),
            NeteaseLink.target("https://rinchao0721.github.io/Melodia/share/c/?k=playlist&p=netease&id=12345&t=%E6%AD%8C")
        )
        assertEquals(
            SongLinkTarget.Playlist(12345L, isAlbum = true),
            NeteaseLink.target("rinchao0721.github.io/Melodia/share/c?k=album&p=netease&id=12345")
        )
        assertEquals(SongLinkTarget.Artist(6452L), NeteaseLink.target("melodia://artist?p=netease&id=6452"))
        assertEquals(
            SongLinkTarget.ExternalCollection(MusicPlatform.KUGOU, ShareCollectionKind.PLAYLIST, "collection_3_1", "名", null),
            NeteaseLink.target("melodia://playlist/?p=kugou&id=collection_3_1&t=%E5%90%8D")
        )

        // 类型缺失、平台不支持或 id 非法时不识别
        assertNull(NeteaseLink.target("https://rinchao0721.github.io/Melodia/share/c/?p=netease&id=1"))
        assertNull(NeteaseLink.target("https://rinchao0721.github.io/Melodia/share/c/?k=song&p=netease&id=1"))
        assertNull(NeteaseLink.target("https://rinchao0721.github.io/Melodia/share/c/?k=playlist&p=qq&id=1"))
        assertNull(NeteaseLink.target("https://rinchao0721.github.io/Melodia/share/c/?k=playlist&p=netease&id=0"))
        assertNull(NeteaseLink.target("melodia://album?p=kugou&id=a.b"))
        assertNull(NeteaseLink.target("melodia://playlist?id=1"))
    }

    @Test
    fun `single song links are unaffected by collection routes`() {
        assertEquals(
            SongLinkTarget.Song(411314657L),
            NeteaseLink.target("https://rinchao0721.github.io/Melodia/share/?p=netease&id=411314657")
        )
        // 旧中转页不会把合集 id 当作歌曲
        assertNull(NeteaseLink.target("https://rinchao0721.github.io/Melodia/share/c/?p=netease&id=411314657"))
        assertEquals(
            SongLinkTarget.Song(411314657L),
            NeteaseLink.target("melodia://song?p=netease&id=411314657")
        )
    }
}
