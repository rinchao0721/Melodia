package com.lin0721.linmusic.core.playlistexternal

import com.lin0721.linmusic.core.model.Album
import com.lin0721.linmusic.core.model.PlaylistDetail
import com.lin0721.linmusic.core.model.PlaylistTrackId
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedAlbum
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistCoverResolverTest {

    private fun neteaseTrack(id: Long, picUrl: String) = Track(
        id = id,
        name = "网易曲-$id",
        al = Album(picUrl = picUrl)
    )

    private fun externalNeteaseViewTrack(id: Long, picUrl: String) = Track(
        id = id,
        name = "外部曲-$id",
        al = Album(picUrl = picUrl)
    )

    private fun unifiedTrack(
        platform: MusicPlatform,
        rawId: String,
        coverUrl: String = "",
        albumCoverUrl: String = "",
        playlistAddTimeMs: Long? = null
    ) = UnifiedTrack(
        id = TrackId.of(platform, rawId),
        name = "曲目-$rawId",
        coverUrl = coverUrl,
        album = albumCoverUrl.takeIf { it.isNotBlank() }?.let { UnifiedAlbum(coverUrl = it) },
        kugouMeta = if (platform == MusicPlatform.KUGOU) {
            KugouTrackMeta(hash = rawId, playlistAddTimeMs = playlistAddTimeMs)
        } else {
            null
        }
    )

    @Test
    fun `封面身份归一化支持网易 CDN 子域协议查询串与酷狗 QQ 路径`() {
        val n1 = "http://p1.music.126.net/abc/109951168912345.jpg?param=300y300"
        val n2 = "https://p2.music.126.net/xyz/109951168912345.jpg?imageView=1#frag"
        val n3 = " https://music.126.net/dir/109951168912345.jpg/ "
        assertEquals("109951168912345.jpg", PlaylistCoverResolver.normalizeCoverIdentity(n1))
        assertEquals(
            PlaylistCoverResolver.normalizeCoverIdentity(n1),
            PlaylistCoverResolver.normalizeCoverIdentity(n2)
        )
        assertEquals(
            PlaylistCoverResolver.normalizeCoverIdentity(n1),
            PlaylistCoverResolver.normalizeCoverIdentity(n3)
        )

        val kugou = "https://imge.kugou.com/stdmusic/2024/CoverA.jpg?size=400"
        assertEquals("imge.kugou.com/stdmusic/2024/covera.jpg", PlaylistCoverResolver.normalizeCoverIdentity(kugou))

        val qq = "http://y.gtimg.cn/music/photo_new/T002R300x300M000ABC.jpg?max_age=2592000#anchor"
        assertEquals("y.gtimg.cn/music/photo_new/t002r300x300m000abc.jpg", PlaylistCoverResolver.normalizeCoverIdentity(qq))

        assertEquals("", PlaylistCoverResolver.normalizeCoverIdentity("   "))
    }

    @Test
    fun `网易云我喜欢的音乐首曲为外部曲目时替换封面并叠加白心`() {
        val remoteTrack = neteaseTrack(101L, "https://p1.music.126.net/a/111.jpg")
        val extTrack = externalNeteaseViewTrack(-201L, "https://imge.kugou.com/ext.jpg")
        val detail = PlaylistDetail(
            id = 888L,
            name = "我喜欢的音乐",
            coverImgUrl = "https://p1.music.126.net/liked/heart_cover.jpg",
            tracks = listOf(remoteTrack),
            trackCount = 1,
            trackIds = listOf(PlaylistTrackId(101L, at = 1000L))
        )

        val result = PlaylistCoverResolver.resolveNeteaseDetailCover(
            detail = detail,
            mergedTracks = listOf(extTrack, remoteTrack),
            isLikedPlaylist = true,
            cachedMeta = null
        )

        assertEquals("https://imge.kugou.com/ext.jpg", result.resolved.coverUrl)
        assertTrue(result.resolved.overlayLikedHeart)
        assertTrue(result.meta.isAutoCover)
        assertTrue(result.meta.isLikedPlaylist)
        assertEquals(1000L, result.meta.remoteTopTrackAt)
    }

    @Test
    fun `网易云我喜欢的音乐首曲为本平台曲目时保留原图且不叠加白心`() {
        val remoteTrack = neteaseTrack(101L, "https://p1.music.126.net/a/111.jpg")
        val extTrack = externalNeteaseViewTrack(-201L, "https://imge.kugou.com/ext.jpg")
        val detail = PlaylistDetail(
            id = 888L,
            name = "我喜欢的音乐",
            coverImgUrl = "https://p1.music.126.net/liked/heart_cover.jpg",
            tracks = listOf(remoteTrack),
            trackCount = 1,
            trackIds = listOf(PlaylistTrackId(101L, at = 3000L))
        )

        val result = PlaylistCoverResolver.resolveNeteaseDetailCover(
            detail = detail,
            mergedTracks = listOf(remoteTrack, extTrack),
            isLikedPlaylist = true,
            cachedMeta = null
        )

        assertEquals("https://p1.music.126.net/liked/heart_cover.jpg", result.resolved.coverUrl)
        assertFalse(result.resolved.overlayLikedHeart)
        assertTrue(result.meta.isAutoCover)
    }

    @Test
    fun `网易云普通歌单自动封面随外部首曲替换且不叠加白心`() {
        val remoteTrack = neteaseTrack(101L, "https://p2.music.126.net/other/999.jpg?param=200y200")
        val extTrack = externalNeteaseViewTrack(-301L, "https://y.gtimg.cn/qq_ext.jpg")
        val detail = PlaylistDetail(
            id = 2001L,
            name = "日常",
            coverImgUrl = "http://p1.music.126.net/cdn/999.jpg",
            tracks = listOf(remoteTrack),
            trackCount = 1,
            trackIds = listOf(PlaylistTrackId(101L, at = 1500L))
        )

        val result = PlaylistCoverResolver.resolveNeteaseDetailCover(
            detail = detail,
            mergedTracks = listOf(extTrack, remoteTrack),
            isLikedPlaylist = false,
            cachedMeta = null
        )

        assertEquals("https://y.gtimg.cn/qq_ext.jpg", result.resolved.coverUrl)
        assertFalse(result.resolved.overlayLikedHeart)
        assertTrue(result.meta.isAutoCover)
        assertEquals("999.jpg", result.meta.observedRemoteCover)
    }

    @Test
    fun `网易云普通歌单自定义封面不被外部首曲覆盖并反哺缓存`() {
        val remoteTrack = neteaseTrack(101L, "https://p1.music.126.net/a/111.jpg")
        val extTrack = externalNeteaseViewTrack(-301L, "https://y.gtimg.cn/qq_ext.jpg")
        val detail = PlaylistDetail(
            id = 2002L,
            name = "手工封面歌单",
            coverImgUrl = "https://p1.music.126.net/custom/777.jpg",
            tracks = listOf(remoteTrack),
            trackCount = 1,
            trackIds = listOf(PlaylistTrackId(101L, at = 1500L))
        )

        val result = PlaylistCoverResolver.resolveNeteaseDetailCover(
            detail = detail,
            mergedTracks = listOf(extTrack, remoteTrack),
            isLikedPlaylist = false,
            cachedMeta = null
        )

        assertEquals("https://p1.music.126.net/custom/777.jpg", result.resolved.coverUrl)
        assertFalse(result.resolved.overlayLikedHeart)
        assertFalse(result.meta.isAutoCover)
    }

    @Test
    fun `网易云云端空歌单加入外部曲目时替换封面但已标记自定义封面时保留`() {
        val extTrack = externalNeteaseViewTrack(-401L, "https://imge.kugou.com/empty_fill.jpg")
        val detail = PlaylistDetail(
            id = 2003L,
            name = "新建空歌单",
            coverImgUrl = "https://p1.music.126.net/default/000.jpg",
            tracks = emptyList(),
            trackCount = 0
        )

        val autoResult = PlaylistCoverResolver.resolveNeteaseDetailCover(
            detail = detail,
            mergedTracks = listOf(extTrack),
            isLikedPlaylist = false,
            cachedMeta = null
        )
        assertEquals("https://imge.kugou.com/empty_fill.jpg", autoResult.resolved.coverUrl)
        assertTrue(autoResult.meta.isAutoCover)

        val customCached = PlaylistCoverMeta(
            isAutoCover = false,
            observedRemoteCover = "000.jpg"
        )
        val customResult = PlaylistCoverResolver.resolveNeteaseDetailCover(
            detail = detail,
            mergedTracks = listOf(extTrack),
            isLikedPlaylist = false,
            cachedMeta = customCached
        )
        assertEquals("https://p1.music.126.net/default/000.jpg", customResult.resolved.coverUrl)
        assertFalse(customResult.meta.isAutoCover)
    }

    @Test
    fun `酷狗详情页无自定义封面时替换外部首曲且不叠加白心_有自定义封面时保留`() {
        val remote = unifiedTrack(MusicPlatform.KUGOU, "k1", coverUrl = "https://kg/k1.jpg", playlistAddTimeMs = 1000L)
        val ext = unifiedTrack(MusicPlatform.NETEASE, "101", albumCoverUrl = "https://p1.music.126.net/a/ne.jpg")

        val autoRes = PlaylistCoverResolver.resolveKugouDetailCover(
            baseCoverUrl = "https://kg/k1.jpg",
            hasCustomCover = false,
            baseRemoteTracks = listOf(remote),
            mergedTracks = listOf(ext, remote),
            cachedMeta = null
        )
        assertEquals("https://p1.music.126.net/a/ne.jpg", autoRes.resolved.coverUrl)
        assertFalse(autoRes.resolved.overlayLikedHeart)
        assertTrue(autoRes.meta.isAutoCover)
        assertEquals(1000L, autoRes.meta.remoteTopTrackAt)

        val customRes = PlaylistCoverResolver.resolveKugouDetailCover(
            baseCoverUrl = "https://kg/custom.jpg",
            hasCustomCover = true,
            baseRemoteTracks = listOf(remote),
            mergedTracks = listOf(ext, remote),
            cachedMeta = null
        )
        assertEquals("https://kg/custom.jpg", customRes.resolved.coverUrl)
        assertFalse(customRes.resolved.overlayLikedHeart)
        assertFalse(customRes.meta.isAutoCover)
    }

    @Test
    fun `网易云列表页解析覆盖我喜欢时间戳对比_普通歌单缓存与远端换图失效`() {
        val uid = 10L
        val likedPid = 100L
        val legacyExt = ExternalTrack(id = "q1", name = "Q1", artists = "A", coverUrl = "https://qq/q1.jpg", platform = MusicPlatform.QQ)
        val unifiedExt = unifiedTrack(MusicPlatform.KUGOU, "k9", coverUrl = "https://kg/k9.jpg")
        val candidates = PlaylistCoverResolver.collectNeteaseExternalCovers(
            playlistId = likedPid,
            uid = uid,
            isLikedPlaylist = true,
            legacyEntries = mapOf(likedExternalKey(uid) to listOf(PlaylistExternalEntry(legacyExt, addedAt = 2000L))),
            unifiedEntries = mapOf(PlaylistId.netease(likedPid) to listOf(PlaylistUnifiedEntry(unifiedExt, addedAt = 3000L)))
        )

        // 外部最新加入时间 > remoteTopTrackAt，应替换为最新外部封面并叠加白心
        val likedReplaced = PlaylistCoverResolver.resolveNeteaseListCover(
            remoteCoverUrl = "https://p1.music.126.net/liked/orig.jpg",
            remoteTrackCount = 5,
            trackUpdateTime = 5000L,
            updateTime = 5000L,
            isLikedPlaylist = true,
            externalEntries = candidates,
            cachedMeta = PlaylistCoverMeta(isAutoCover = true, observedRemoteCover = "orig.jpg", remoteTopTrackAt = 2500L, isLikedPlaylist = true)
        )
        assertEquals("https://kg/k9.jpg", likedReplaced.coverUrl)
        assertTrue(likedReplaced.overlayLikedHeart)

        // 远端最新加入时间 >= 外部最新时间，保留云端原图且不叠加白心
        val likedKept = PlaylistCoverResolver.resolveNeteaseListCover(
            remoteCoverUrl = "https://p1.music.126.net/liked/orig.jpg",
            remoteTrackCount = 5,
            trackUpdateTime = 4000L,
            updateTime = 4000L,
            isLikedPlaylist = true,
            externalEntries = candidates,
            cachedMeta = null
        )
        assertEquals("https://p1.music.126.net/liked/orig.jpg", likedKept.coverUrl)
        assertFalse(likedKept.overlayLikedHeart)

        // 普通歌单：缓存自动封面且外部更新 -> 替换
        val normalCandidates = listOf(ExternalCoverCandidate("https://qq/n1.jpg", addedAt = 5000L))
        val normalReplaced = PlaylistCoverResolver.resolveNeteaseListCover(
            remoteCoverUrl = "https://p2.music.126.net/a/111.jpg",
            remoteTrackCount = 3,
            trackUpdateTime = 2000L,
            updateTime = 2000L,
            isLikedPlaylist = false,
            externalEntries = normalCandidates,
            cachedMeta = PlaylistCoverMeta(isAutoCover = true, observedRemoteCover = "111.jpg", remoteTopTrackAt = 2000L)
        )
        assertEquals("https://qq/n1.jpg", normalReplaced.coverUrl)
        assertFalse(normalReplaced.overlayLikedHeart)

        // 远端换了新自定义封面后，observedRemoteCover 不匹配导致旧自动缓存自动失效，保守保留新封面
        val invalidated = PlaylistCoverResolver.resolveNeteaseListCover(
            remoteCoverUrl = "https://p2.music.126.net/b/new_custom.jpg",
            remoteTrackCount = 3,
            trackUpdateTime = 2000L,
            updateTime = 2000L,
            isLikedPlaylist = false,
            externalEntries = normalCandidates,
            cachedMeta = PlaylistCoverMeta(isAutoCover = true, observedRemoteCover = "111.jpg", remoteTopTrackAt = 2000L)
        )
        assertEquals("https://p2.music.126.net/b/new_custom.jpg", invalidated.coverUrl)

        // 无缓存且非空歌单 -> 保守保留原图
        val noCacheNonEmpty = PlaylistCoverResolver.resolveNeteaseListCover(
            remoteCoverUrl = "https://p2.music.126.net/a/111.jpg",
            remoteTrackCount = 3,
            trackUpdateTime = 2000L,
            updateTime = 2000L,
            isLikedPlaylist = false,
            externalEntries = normalCandidates,
            cachedMeta = null
        )
        assertEquals("https://p2.music.126.net/a/111.jpg", noCacheNonEmpty.coverUrl)
    }

    @Test
    fun `酷狗列表页解析区分自定义封面_空歌单与首曲时间基线`() {
        val entries = listOf(
            PlaylistUnifiedEntry(unifiedTrack(MusicPlatform.NETEASE, "1", coverUrl = "https://ne/1.jpg"), addedAt = 4000L)
        )

        val customKept = PlaylistCoverResolver.resolveKugouListCover(
            remoteCoverUrl = "https://kg/custom.jpg",
            hasCustomCover = true,
            remoteTrackCount = 5,
            remoteTopTrackAt = 1000L,
            unifiedEntries = entries,
            cachedMeta = null
        )
        assertEquals("https://kg/custom.jpg", customKept.coverUrl)
        assertFalse(customKept.overlayLikedHeart)

        val autoReplaced = PlaylistCoverResolver.resolveKugouListCover(
            remoteCoverUrl = "https://kg/first.jpg",
            hasCustomCover = false,
            remoteTrackCount = 5,
            remoteTopTrackAt = 2000L,
            unifiedEntries = entries,
            cachedMeta = null
        )
        assertEquals("https://ne/1.jpg", autoReplaced.coverUrl)
        assertFalse(autoReplaced.overlayLikedHeart)

        val remoteNewerKept = PlaylistCoverResolver.resolveKugouListCover(
            remoteCoverUrl = "https://kg/newer.jpg",
            hasCustomCover = false,
            remoteTrackCount = 5,
            remoteTopTrackAt = 5000L,
            unifiedEntries = entries,
            cachedMeta = null
        )
        assertEquals("https://kg/newer.jpg", remoteNewerKept.coverUrl)

        val emptyReplaced = PlaylistCoverResolver.resolveKugouListCover(
            remoteCoverUrl = "",
            hasCustomCover = false,
            remoteTrackCount = 0,
            remoteTopTrackAt = 0L,
            unifiedEntries = entries,
            cachedMeta = null
        )
        assertEquals("https://ne/1.jpg", emptyReplaced.coverUrl)
    }
}
