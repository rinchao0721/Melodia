package com.lin0721.linmusic.core.kugou

import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.ArtistId
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.MusicPlatform

private const val TAG = "KugouTrackLink"

data class KugouArtistLink(val id: String, val name: String) {
    val entityId: String get() = ArtistId.kugou(id).canonical
}

// 酷狗曲目可跳转的专辑与歌手规范 id
data class KugouTrackLinks(
    val albumId: String? = null,
    val artists: List<KugouArtistLink> = emptyList(),
    val albumName: String? = null
) {
    val albumEntityId: String? get() = albumId?.let { AlbumId.kugou(it).canonical }
}

// hash 查到的专辑 id 与 mixsongid
data class KugouHashLookup(
    val albumId: String? = null,
    val mixSongId: Long? = null,
    val albumName: String? = null
)

// 歌曲所属专辑与歌手
data class KugouAudioMeta(
    val albumId: String? = null,
    val authors: List<KugouArtistLink> = emptyList(),
    val albumName: String? = null
)

// 队列项缺专辑或歌手 id 时补查：hash -> privilege/lite 取专辑 id 与 mixsongid，
// mixsongid -> 歌曲信息取歌手（部分歌曲 privilege/lite 不带专辑 id），最后用专辑详情 authors 兜底
class KugouTrackLinkResolver(
    private val lookupHash: suspend (hash: String) -> KugouHashLookup?,
    private val authorsOfAlbum: suspend (albumId: String) -> List<KugouArtistLink>,
    private val audioMetaOfMix: suspend (mixSongId: Long) -> KugouAudioMeta? = { null }
) {

    // 只用队列项里已有的信息，不请求网络
    fun known(item: QueueItem): KugouTrackLinks {
        var artists = item.kugouArtists
            .filter { validId(it.id) != null }
            .map { KugouArtistLink(it.id.trim(), it.name) }
        if (artists.isEmpty()) {
            validId(item.kugouSingerId)?.let { artists = listOf(KugouArtistLink(it, firstName(item.artist))) }
        }
        val albumId = validId(item.kugouMeta?.albumId) ?: validId(item.external?.albumId)
        val albumName = item.albumName.trim().takeIf { it.isNotEmpty() }
            ?: item.kugouMeta?.albumName?.trim()?.takeIf { it.isNotEmpty() }
            ?: item.external?.albumName?.trim()?.takeIf { it.isNotEmpty() }
        return KugouTrackLinks(albumId = albumId, artists = artists, albumName = albumName)
    }

    suspend fun resolve(item: QueueItem): KugouTrackLinks {
        val known = known(item)
        var albumId = known.albumId
        var albumName = known.albumName
        var artists = known.artists
        // 非主平台搜索播放的酷狗歌曲是外部条目，没有 kugouMeta 与显式 trackId，hash 取外部条目原值
        val hash = item.kugouMeta?.hash?.trim().orEmpty()
            .ifEmpty { item.external?.takeIf { it.platform == MusicPlatform.KUGOU }?.hash?.trim().orEmpty() }
            .ifEmpty { item.effectiveTrackId.takeIf { it.platform == MusicPlatform.KUGOU }?.rawId?.trim().orEmpty() }
        var mixSongId = item.kugouMeta?.mixSongId?.takeIf { it > 0L }
        if ((albumId == null || albumName == null) && hash.isNotEmpty()) {
            val lookup = runCatchingCancellable { lookupHash(hash) }.getOrNull()
            if (albumId == null) albumId = validId(lookup?.albumId)
            if (albumName == null) albumName = lookup?.albumName?.trim()?.takeIf { it.isNotEmpty() }
            if (mixSongId == null) mixSongId = lookup?.mixSongId?.takeIf { it > 0L }
        }
        if (artists.isEmpty() && albumId != null) {
            val authors = runCatchingCancellable { authorsOfAlbum(albumId) }.getOrNull().orEmpty()
            artists = matchAuthors(authors, item.artist)
        }
        if ((artists.isEmpty() || albumId == null || albumName == null) && mixSongId != null) {
            val meta = runCatchingCancellable { audioMetaOfMix(mixSongId) }.getOrNull()
            if (albumId == null) albumId = validId(meta?.albumId)
            if (albumName == null) albumName = meta?.albumName?.trim()?.takeIf { it.isNotEmpty() }
            if (artists.isEmpty() && meta != null) {
                // 歌曲自身的歌手，名字对不上时全部采用
                val usable = meta.authors.filter { validId(it.id) != null }
                artists = matchAuthors(usable, item.artist).ifEmpty { usable }
            }
        }
        AppLogger.d(TAG, "补查结果 hash=$hash mix=$mixSongId album=$albumId artists=${artists.joinToString { "${it.name}(${it.id})" }}")
        return KugouTrackLinks(albumId = albumId, artists = artists, albumName = albumName)
    }

    private fun validId(raw: String?): String? = raw?.trim()?.takeIf { it.isNotEmpty() && it != "0" }

    private fun splitNames(artist: String): List<String> =
        artist.split(" / ", "/", "、", ",", "&").map { it.trim() }.filter { it.isNotEmpty() }

    private fun firstName(artist: String): String = splitNames(artist).firstOrNull() ?: artist

    // 专辑作者按歌手名对上歌曲；对不上且只有一位作者时取该作者
    private fun matchAuthors(authors: List<KugouArtistLink>, artist: String): List<KugouArtistLink> {
        val usable = authors.filter { validId(it.id) != null }
        val names = splitNames(artist)
        val matched = usable.filter { author -> names.any { it.equals(author.name, ignoreCase = true) } }
        return matched.ifEmpty { usable.takeIf { it.size == 1 }.orEmpty() }
    }
}
