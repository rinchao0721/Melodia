package com.lin0721.linmusic.core.share

import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform

// 统一构建多平台单曲分享网页链接
object SongShareLink {

    private val INVALID_URL_SEGMENT_CHARS = charArrayOf('#', '?', '&', '/')

    private fun cleanToken(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (value.any { it.isWhitespace() || it in INVALID_URL_SEGMENT_CHARS }) return null
        return value
    }

    private fun cleanAlbumId(raw: String?): String? =
        cleanToken(raw)?.takeIf { it != "0" }

    // 酷狗私有云盘未匹配公开曲库时仅有私有文件 hash，不生成无效外链
    private fun isUnmatchedKugouCloud(meta: KugouTrackMeta?, fallbackAlbumId: String?): Boolean {
        if (meta?.isCloudTrack != true) return false
        val hasPublicAlbum = cleanAlbumId(meta.albumId) != null || cleanAlbumId(fallbackAlbumId) != null
        val hasPublicMixSong = (meta.mixSongId ?: 0L) > 0L
        return !hasPublicAlbum && !hasPublicMixSong
    }

    fun netease(songId: Long): String? =
        songId.takeIf { it > 0L }?.let { "https://music.163.com/song?id=$it" }

    fun qq(songMid: String?): String? =
        cleanToken(songMid)?.let { "https://y.qq.com/n/ryqq/songDetail/$it" }

    fun kugou(hash: String?, albumId: String? = null): String? {
        val cleanHash = cleanToken(hash) ?: return null
        val resolvedAlbumId = cleanAlbumId(albumId)
        return if (resolvedAlbumId != null) {
            "https://www.kugou.com/song/#hash=$cleanHash&album_id=$resolvedAlbumId"
        } else {
            "https://www.kugou.com/song/#hash=$cleanHash"
        }
    }

    fun from(track: ExternalTrack?): String? {
        if (track == null) return null
        return when (track.platform) {
            MusicPlatform.NETEASE -> track.id.trim().toLongOrNull()?.let(::netease)
            MusicPlatform.QQ -> qq(track.id)
            MusicPlatform.KUGOU -> kugou(
                hash = cleanToken(track.hash) ?: track.id,
                albumId = track.albumId
            )
            MusicPlatform.LOCAL,
            MusicPlatform.MIGU,
            MusicPlatform.KUWO,
            MusicPlatform.LX -> null
        }
    }

    fun from(track: UnifiedTrack?): String? {
        if (track == null) return null
        return when (track.platform) {
            MusicPlatform.NETEASE -> track.id.neteaseIdOrNull()?.let(::netease)
            MusicPlatform.QQ -> qq(track.id.rawId)
            MusicPlatform.KUGOU -> {
                val fallbackAlbumId = track.album?.id?.rawId
                if (isUnmatchedKugouCloud(track.kugouMeta, fallbackAlbumId)) return null
                kugou(
                    hash = cleanToken(track.kugouMeta?.hash) ?: track.id.rawId,
                    albumId = cleanAlbumId(track.kugouMeta?.albumId) ?: fallbackAlbumId
                )
            }
            MusicPlatform.LOCAL,
            MusicPlatform.MIGU,
            MusicPlatform.KUWO,
            MusicPlatform.LX -> null
        }
    }

    fun from(item: QueueItem?): String? {
        if (item == null || item.radioId > 0L) return null
        item.trackId?.let { tid ->
            return when (tid.platform) {
                MusicPlatform.NETEASE -> tid.neteaseIdOrNull()?.let(::netease)
                MusicPlatform.QQ -> qq(tid.rawId)
                MusicPlatform.KUGOU -> {
                    val fallbackAlbumId = item.external?.albumId
                    if (isUnmatchedKugouCloud(item.kugouMeta, fallbackAlbumId)) return null
                    kugou(
                        hash = cleanToken(item.kugouMeta?.hash) ?: tid.rawId,
                        albumId = cleanAlbumId(item.kugouMeta?.albumId) ?: fallbackAlbumId
                    )
                }
                MusicPlatform.LOCAL,
                MusicPlatform.MIGU,
                MusicPlatform.KUWO,
                MusicPlatform.LX -> null
            }
        }
        // 外部曲目的 localUri 可能暂存预解析直链，优先按外部平台信息生成链接
        item.external?.let { return from(it) }
        // 已匹配网易云的本地文件会带正数 songId，未匹配本地文件为负数占位，与列表入口保持一致
        return netease(item.songId)
    }
}
