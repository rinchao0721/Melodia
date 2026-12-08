package com.lin0721.linmusic.core.share

import com.lin0721.linmusic.core.deeplink.NeteaseLink
import com.lin0721.linmusic.core.deeplink.SongLinkTarget
import com.lin0721.linmusic.core.source.MusicPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionShareLinkTest {

    @Test
    fun bridgeUrlForNeteaseAllKinds() {
        assertEquals(
            "https://rinchao0721.github.io/Melodia/share/c/?k=playlist&p=netease&id=123&t=%E6%AD%8C%E5%8D%95&ar=%E5%B0%8F%E6%98%8E",
            CollectionShareLink.qrShareUrl(ShareCollectionKind.PLAYLIST, MusicPlatform.NETEASE, "123", "歌单", "小明")
        )
        assertEquals(
            "https://rinchao0721.github.io/Melodia/share/c/?k=album&p=netease&id=9",
            CollectionShareLink.qrShareUrl(ShareCollectionKind.ALBUM, MusicPlatform.NETEASE, " 9 ")
        )
        assertEquals(
            "https://rinchao0721.github.io/Melodia/share/c/?k=artist&p=kugou&id=3520",
            CollectionShareLink.qrShareUrl(ShareCollectionKind.ARTIST, MusicPlatform.KUGOU, "3520")
        )
    }

    @Test
    fun melodiaUrlUsesKindAsHost() {
        assertEquals(
            "melodia://playlist?p=kugou&id=collection_3_1_2&t=A%20%26%20B",
            CollectionShareLink.melodiaUrl(ShareCollectionKind.PLAYLIST, MusicPlatform.KUGOU, "collection_3_1_2", "A & B")
        )
        assertEquals(
            "melodia://album?p=netease&id=5",
            CollectionShareLink.melodiaUrl(ShareCollectionKind.ALBUM, MusicPlatform.NETEASE, "5")
        )
    }

    @Test
    fun rejectsInvalidIdsAndPlatforms() {
        val kind = ShareCollectionKind.PLAYLIST
        assertNull(CollectionShareLink.qrShareUrl(kind, MusicPlatform.NETEASE, "0"))
        assertNull(CollectionShareLink.qrShareUrl(kind, MusicPlatform.NETEASE, "-5"))
        assertNull(CollectionShareLink.qrShareUrl(kind, MusicPlatform.NETEASE, "abc"))
        assertNull(CollectionShareLink.qrShareUrl(kind, MusicPlatform.NETEASE, null))
        assertNull(CollectionShareLink.qrShareUrl(kind, MusicPlatform.KUGOU, "a b"))
        assertNull(CollectionShareLink.qrShareUrl(kind, MusicPlatform.KUGOU, "a/b"))
        assertNull(CollectionShareLink.qrShareUrl(kind, MusicPlatform.KUGOU, "a.b"))
        assertNull(CollectionShareLink.qrShareUrl(kind, MusicPlatform.KUGOU, "中文"))
        assertNull(CollectionShareLink.qrShareUrl(kind, MusicPlatform.QQ, "123"))
        assertNull(CollectionShareLink.melodiaUrl(kind, MusicPlatform.LOCAL, "123"))
    }

    @Test
    fun truncatesLongTitleAndCreator() {
        val longName = "一二三四五六七八九十一二三四五六七八九十"
        val url = CollectionShareLink.qrShareUrl(
            ShareCollectionKind.ALBUM, MusicPlatform.NETEASE, "1", longName, longName
        )!!
        val target = NeteaseLink.target(url) as SongLinkTarget.Playlist
        assertEquals(1L, target.id)
        val kugou = CollectionShareLink.qrShareUrl(
            ShareCollectionKind.ALBUM, MusicPlatform.KUGOU, "1", longName, longName
        )!!
        val ext = NeteaseLink.target(kugou) as SongLinkTarget.ExternalCollection
        assertEquals("一二三四五六七八九十一二三四五六七八", ext.title)
        assertEquals("一二三四五六七八九十一二三四五六七八", ext.artist)
    }

    @Test
    fun webUrlOnlyForVerifiedPlatforms() {
        assertEquals("https://music.163.com/playlist?id=1", CollectionShareLink.webUrl(ShareCollectionKind.PLAYLIST, MusicPlatform.NETEASE, "1"))
        assertEquals("https://music.163.com/album?id=2", CollectionShareLink.webUrl(ShareCollectionKind.ALBUM, MusicPlatform.NETEASE, "2"))
        assertEquals("https://music.163.com/artist?id=3", CollectionShareLink.webUrl(ShareCollectionKind.ARTIST, MusicPlatform.NETEASE, "3"))
        assertNull(CollectionShareLink.webUrl(ShareCollectionKind.ARTIST, MusicPlatform.NETEASE, "x"))
        ShareCollectionKind.entries.forEach {
            assertNull(CollectionShareLink.webUrl(it, MusicPlatform.KUGOU, "abc"))
            assertNull(CollectionShareLink.webUrl(it, MusicPlatform.QQ, "abc"))
        }
    }

    @Test
    fun roundTripParsesToSameTarget() {
        val netease = mapOf(
            ShareCollectionKind.PLAYLIST to SongLinkTarget.Playlist(77L, isAlbum = false),
            ShareCollectionKind.ALBUM to SongLinkTarget.Playlist(77L, isAlbum = true),
            ShareCollectionKind.ARTIST to SongLinkTarget.Artist(77L)
        )
        netease.forEach { (kind, expected) ->
            val bridge = CollectionShareLink.qrShareUrl(kind, MusicPlatform.NETEASE, "77", "名", "人")!!
            val scheme = CollectionShareLink.melodiaUrl(kind, MusicPlatform.NETEASE, "77", "名", "人")!!
            assertEquals(expected, NeteaseLink.target(bridge))
            assertEquals(expected, NeteaseLink.target(scheme))
        }
        ShareCollectionKind.entries.forEach { kind ->
            val expected = SongLinkTarget.ExternalCollection(
                MusicPlatform.KUGOU, kind, "collection_3_9-x", "晴天 & 雨天", "周杰伦"
            )
            val bridge = CollectionShareLink.qrShareUrl(kind, MusicPlatform.KUGOU, "collection_3_9-x", "晴天 & 雨天", "周杰伦")!!
            val scheme = CollectionShareLink.melodiaUrl(kind, MusicPlatform.KUGOU, "collection_3_9-x", "晴天 & 雨天", "周杰伦")!!
            assertEquals(expected, NeteaseLink.target(bridge))
            assertEquals(expected, NeteaseLink.target("分享给你 $scheme 快来听"))
            assertTrue(NeteaseLink.containsRecognizableLink(bridge))
        }
    }
}
