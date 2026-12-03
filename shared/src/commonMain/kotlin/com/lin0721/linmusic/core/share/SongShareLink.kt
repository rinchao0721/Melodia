package com.lin0721.linmusic.core.share

import com.lin0721.linmusic.core.deeplink.NeteaseLink
import com.lin0721.linmusic.core.deeplink.SongLinkTarget
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import java.net.URLEncoder

// 统一构建多平台单曲分享网页链接、二维码中转链接与协议深链
object SongShareLink {

    const val SHARE_BRIDGE_BASE_URL = "https://rinchao0721.github.io/Melodia/share/"
    const val MELODIA_SONG_URL = "melodia://song"
    // 控制中文 UTF-8 编码后的中转链接长度，避免小尺寸二维码过密难扫
    private const val MAX_DISPLAY_META_LENGTH = 18
    private val INVALID_URL_SEGMENT_CHARS = charArrayOf('#', '?', '&', '/')

    private data class SharePayload(
        val platform: MusicPlatform,
        val id: String,
        val albumId: String? = null,
        val title: String? = null,
        val artist: String? = null
    )

    private fun cleanToken(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (value.any { it.isWhitespace() || it in INVALID_URL_SEGMENT_CHARS }) return null
        return value
    }

    private fun cleanAlbumId(raw: String?): String? =
        cleanToken(raw)?.takeIf { it != "0" }

    // 截断标题与歌手避免二维码过密，注意不拆断代理对
    private fun cleanDisplayMeta(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.length <= MAX_DISPLAY_META_LENGTH) return trimmed
        val end = if (Character.isHighSurrogate(trimmed[MAX_DISPLAY_META_LENGTH - 1])) {
            MAX_DISPLAY_META_LENGTH - 1
        } else {
            MAX_DISPLAY_META_LENGTH
        }
        return trimmed.substring(0, end).trimEnd().takeIf { it.isNotEmpty() }
    }

    // 酷狗私有云盘未匹配公开曲库时仅有私有文件 hash，不生成无效外链
    private fun isUnmatchedKugouCloud(meta: KugouTrackMeta?, fallbackAlbumId: String?): Boolean {
        if (meta?.isCloudTrack != true) return false
        val hasPublicAlbum = cleanAlbumId(meta.albumId) != null || cleanAlbumId(fallbackAlbumId) != null
        val hasPublicMixSong = (meta.mixSongId ?: 0L) > 0L
        return !hasPublicAlbum && !hasPublicMixSong
    }

    private fun encodeQueryValue(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun buildQuery(payload: SharePayload): String {
        val platformCode = when (payload.platform) {
            MusicPlatform.NETEASE -> "netease"
            MusicPlatform.QQ -> "qq"
            MusicPlatform.KUGOU -> "kugou"
            else -> return ""
        }
        val params = buildList {
            add("p" to platformCode)
            add("id" to payload.id)
            payload.albumId?.let { add("a" to it) }
            cleanDisplayMeta(payload.title)?.let { add("t" to it) }
            cleanDisplayMeta(payload.artist)?.let { add("ar" to it) }
        }
        return params.joinToString("&") { (k, v) -> "$k=${encodeQueryValue(v)}" }
    }

    private fun toBridgeUrl(payload: SharePayload): String? {
        val query = buildQuery(payload).takeIf { it.isNotEmpty() } ?: return null
        return "$SHARE_BRIDGE_BASE_URL?$query"
    }

    private fun toMelodiaUrl(payload: SharePayload): String? {
        val query = buildQuery(payload).takeIf { it.isNotEmpty() } ?: return null
        return "$MELODIA_SONG_URL?$query"
    }

    private fun payloadOf(
        platform: MusicPlatform,
        id: String?,
        albumId: String? = null,
        title: String? = null,
        artist: String? = null
    ): SharePayload? {
        val cleanId = when (platform) {
            MusicPlatform.NETEASE -> id?.trim()?.toLongOrNull()?.takeIf { it > 0L }?.toString()
            MusicPlatform.QQ, MusicPlatform.KUGOU -> cleanToken(id)
            else -> null
        } ?: return null
        val resolvedAlbumId = if (platform == MusicPlatform.KUGOU) cleanAlbumId(albumId) else null
        return SharePayload(
            platform = platform,
            id = cleanId,
            albumId = resolvedAlbumId,
            title = title,
            artist = artist
        )
    }

    private fun payloadOf(track: ExternalTrack?): SharePayload? {
        if (track == null) return null
        val rawId = when (track.platform) {
            MusicPlatform.KUGOU -> cleanToken(track.hash) ?: track.id
            else -> track.id
        }
        return payloadOf(
            platform = track.platform,
            id = rawId,
            albumId = track.albumId,
            title = track.name,
            artist = track.artists
        )
    }

    private fun payloadOf(track: UnifiedTrack?): SharePayload? {
        if (track == null) return null
        val artist = track.artistNames.ifBlank { track.artists.joinToString(" / ") { it.name } }
        return when (track.platform) {
            MusicPlatform.NETEASE -> track.id.neteaseIdOrNull()?.let {
                payloadOf(MusicPlatform.NETEASE, it.toString(), title = track.name, artist = artist)
            }
            MusicPlatform.QQ -> payloadOf(MusicPlatform.QQ, track.id.rawId, title = track.name, artist = artist)
            MusicPlatform.KUGOU -> {
                val fallbackAlbumId = track.album?.id?.rawId
                if (isUnmatchedKugouCloud(track.kugouMeta, fallbackAlbumId)) return null
                payloadOf(
                    platform = MusicPlatform.KUGOU,
                    id = cleanToken(track.kugouMeta?.hash) ?: track.id.rawId,
                    albumId = cleanAlbumId(track.kugouMeta?.albumId) ?: fallbackAlbumId,
                    title = track.name,
                    artist = artist
                )
            }
            else -> null
        }
    }

    private fun payloadOf(item: QueueItem?): SharePayload? {
        if (item == null || item.radioId > 0L) return null
        item.trackId?.let { tid ->
            return when (tid.platform) {
                MusicPlatform.NETEASE -> tid.neteaseIdOrNull()?.let {
                    payloadOf(MusicPlatform.NETEASE, it.toString(), title = item.title, artist = item.artist)
                }
                MusicPlatform.QQ -> payloadOf(MusicPlatform.QQ, tid.rawId, title = item.title, artist = item.artist)
                MusicPlatform.KUGOU -> {
                    val fallbackAlbumId = item.external?.albumId
                    if (isUnmatchedKugouCloud(item.kugouMeta, fallbackAlbumId)) return null
                    payloadOf(
                        platform = MusicPlatform.KUGOU,
                        id = cleanToken(item.kugouMeta?.hash) ?: tid.rawId,
                        albumId = cleanAlbumId(item.kugouMeta?.albumId) ?: fallbackAlbumId,
                        title = item.title,
                        artist = item.artist
                    )
                }
                else -> null
            }
        }
        // 外部曲目的 localUri 可能暂存预解析直链，优先按外部平台信息生成链接
        item.external?.let { ext ->
            val extPayload = payloadOf(ext) ?: return null
            return extPayload.copy(
                title = extPayload.title?.takeIf { it.isNotBlank() } ?: item.title,
                artist = extPayload.artist?.takeIf { it.isNotBlank() } ?: item.artist
            )
        }
        // 已匹配网易云的本地文件会带正数 songId，未匹配本地文件为负数占位，与列表入口保持一致
        return payloadOf(MusicPlatform.NETEASE, item.songId.toString(), title = item.title, artist = item.artist)
    }

    private fun payloadOf(track: Track?, isNetease: Boolean): SharePayload? {
        if (track == null || !isNetease || track.id <= 0L) return null
        return payloadOf(
            platform = MusicPlatform.NETEASE,
            id = track.id.toString(),
            title = track.name,
            artist = track.ar.joinToString(" / ") { it.name }
        )
    }

    private fun payloadFromLink(songLink: String?, title: String?, artist: String?): SharePayload? {
        val target = NeteaseLink.target(songLink) ?: return null
        return when (target) {
            is SongLinkTarget.Song -> payloadOf(
                platform = MusicPlatform.NETEASE,
                id = target.id.toString(),
                title = title ?: "",
                artist = artist ?: ""
            )
            is SongLinkTarget.ExternalSong -> payloadOf(
                platform = target.platform,
                id = target.id,
                albumId = target.albumId,
                title = title?.takeIf { it.isNotBlank() } ?: target.title,
                artist = artist?.takeIf { it.isNotBlank() } ?: target.artist
            )
            is SongLinkTarget.Playlist, is SongLinkTarget.Artist -> null
        }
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

    fun from(track: ExternalTrack?): String? = payloadOf(track)?.toWebUrl()

    fun from(track: UnifiedTrack?): String? = payloadOf(track)?.toWebUrl()

    fun from(item: QueueItem?): String? = payloadOf(item)?.toWebUrl()

    private fun SharePayload.toWebUrl(): String? = when (platform) {
        MusicPlatform.NETEASE -> id.toLongOrNull()?.let(::netease)
        MusicPlatform.QQ -> qq(id)
        MusicPlatform.KUGOU -> kugou(id, albumId)
        else -> null
    }

    fun qrShareUrl(
        platform: MusicPlatform,
        id: String?,
        albumId: String? = null,
        title: String? = null,
        artist: String? = null
    ): String? = payloadOf(platform, id, albumId, title, artist)?.let(::toBridgeUrl)

    fun qrShareUrl(songId: Long, title: String? = null, artist: String? = null): String? =
        payloadOf(MusicPlatform.NETEASE, songId.toString(), title = title, artist = artist)?.let(::toBridgeUrl)

    fun qrShareUrl(track: ExternalTrack?): String? = payloadOf(track)?.let(::toBridgeUrl)

    fun qrShareUrl(track: UnifiedTrack?): String? = payloadOf(track)?.let(::toBridgeUrl)

    fun qrShareUrl(item: QueueItem?): String? = payloadOf(item)?.let(::toBridgeUrl)

    fun qrShareUrl(track: Track?, isNetease: Boolean = (track?.id ?: 0L) > 0L): String? =
        payloadOf(track, isNetease)?.let(::toBridgeUrl)

    fun qrShareUrlFromLink(songLink: String?, title: String? = null, artist: String? = null): String? =
        payloadFromLink(songLink, title, artist)?.let(::toBridgeUrl)

    fun melodiaSongUrl(
        platform: MusicPlatform,
        id: String?,
        albumId: String? = null,
        title: String? = null,
        artist: String? = null
    ): String? = payloadOf(platform, id, albumId, title, artist)?.let(::toMelodiaUrl)

    fun melodiaSongUrl(songId: Long, title: String? = null, artist: String? = null): String? =
        payloadOf(MusicPlatform.NETEASE, songId.toString(), title = title, artist = artist)?.let(::toMelodiaUrl)

    fun melodiaSongUrl(track: ExternalTrack?): String? = payloadOf(track)?.let(::toMelodiaUrl)

    fun melodiaSongUrl(track: UnifiedTrack?): String? = payloadOf(track)?.let(::toMelodiaUrl)

    fun melodiaSongUrl(item: QueueItem?): String? = payloadOf(item)?.let(::toMelodiaUrl)

    fun melodiaSongUrl(track: Track?, isNetease: Boolean = (track?.id ?: 0L) > 0L): String? =
        payloadOf(track, isNetease)?.let(::toMelodiaUrl)
}
