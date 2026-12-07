package com.lin0721.linmusic.core.deeplink

import com.lin0721.linmusic.core.kugou.KugouPlaybackService
import com.lin0721.linmusic.core.kugou.resolveKugouTitleAndSinger
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedAlbum
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.share.ShareCollectionKind
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.source.SourceHttpClient
import com.lin0721.linmusic.feature.artist.data.ArtistRepository
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

sealed interface LinkPreviewState {
    data object Loading : LinkPreviewState
    data class Ready(val preview: LinkPreview) : LinkPreviewState
    data object Failed : LinkPreviewState
}

data class LinkPreview(
    val target: SongLinkTarget,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val typeLabel: String,
    val isCircleCover: Boolean = false,
    val track: Track? = null,
    val queueItem: QueueItem? = null
)

// 为外链或剪贴板目标异步拉取轻量预览元信息，供浮条与搜索直达卡片展示
class LinkPreviewResolver(
    private val playbackRepository: PlaybackRepository,
    private val playlistRepository: PlaylistRepository,
    private val artistRepository: ArtistRepository,
    private val kugouPlaybackService: KugouPlaybackService? = null,
    private val qqSongDetailFetcher: suspend (String) -> UnifiedTrack? = ::fetchQqSongDetail
) {

    suspend fun resolve(target: SongLinkTarget): LinkPreview? = try {
        when (target) {
            is SongLinkTarget.Song -> {
                val track = playbackRepository.getSongDetail(target.id).firstOrNull()?.getOrNull()
                    ?: return null
                val artists = track.ar.joinToString(" / ") { it.name }
                val subtitle = listOf(artists, track.al.name)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                LinkPreview(
                    target = target,
                    title = track.name.ifBlank { com.lin0721.linmusic.core.i18n.AppI18n.current.common.unknownSong },
                    subtitle = subtitle,
                    coverUrl = track.al.picUrl,
                    typeLabel = target.typeLabel,
                    track = track,
                    queueItem = track.toLinkQueueItem()
                )
            }

            is SongLinkTarget.ExternalSong -> resolveExternalSong(target)

            is SongLinkTarget.Playlist -> {
                if (target.isAlbum) {
                    val detail = playlistRepository.getAlbumDetail(target.id).firstOrNull()?.getOrNull()
                        ?: return null
                    val artists = detail.artists.joinToString(" / ") { it.name }
                    val count = detail.trackCount.takeIf { it > 0 } ?: detail.tracks.size
                    val subtitle = listOfNotNull(
                        artists.takeIf { it.isNotBlank() },
                        count.takeIf { it > 0 }?.let { com.lin0721.linmusic.core.i18n.AppI18n.current.common.linkSongCount(it) }
                    ).joinToString(" · ")
                    LinkPreview(
                        target = target,
                        title = detail.name.ifBlank { com.lin0721.linmusic.core.i18n.AppI18n.current.common.unknownAlbum },
                        subtitle = subtitle,
                        coverUrl = detail.coverImgUrl,
                        typeLabel = target.typeLabel
                    )
                } else {
                    val detail = playlistRepository.getPlaylistDetail(target.id).firstOrNull()?.getOrNull()
                        ?: return null
                    val count = detail.trackIds.size.takeIf { it > 0 }
                        ?: detail.tracks.size.takeIf { it > 0 }
                        ?: detail.trackCount
                    val creator = detail.creator?.nickname.orEmpty()
                    val subtitle = listOfNotNull(
                        count.takeIf { it > 0 }?.let { com.lin0721.linmusic.core.i18n.AppI18n.current.common.linkSongCount(it) },
                        creator.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    LinkPreview(
                        target = target,
                        title = detail.name.ifBlank { com.lin0721.linmusic.core.i18n.AppI18n.current.common.unknownPlaylist },
                        subtitle = subtitle,
                        coverUrl = detail.coverImgUrl,
                        typeLabel = target.typeLabel
                    )
                }
            }

            is SongLinkTarget.Artist -> {
                val detail = artistRepository.getArtistDetail(target.id).firstOrNull()?.getOrNull()
                    ?: return null
                val tags = detail.identifyTag?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }?.joinToString(" · ")
                val counts = listOfNotNull(
                    detail.musicSize.takeIf { it > 0 }?.let { com.lin0721.linmusic.core.i18n.AppI18n.current.common.linkArtistSongCount(it) },
                    detail.albumSize.takeIf { it > 0 }?.let { com.lin0721.linmusic.core.i18n.AppI18n.current.common.linkArtistAlbumCount(it) }
                ).joinToString(" · ")
                LinkPreview(
                    target = target,
                    title = detail.name.ifBlank { com.lin0721.linmusic.core.i18n.AppI18n.current.common.unknownArtist },
                    subtitle = tags ?: counts,
                    coverUrl = detail.avatar.ifBlank { detail.cover },
                    typeLabel = target.typeLabel,
                    isCircleCover = true
                )
            }

            // 酷狗合集暂无详情接口，仅以链接携带的名称展示
            is SongLinkTarget.ExternalCollection -> LinkPreview(
                target = target,
                title = target.title?.takeIf { it.isNotBlank() } ?: target.typeLabel,
                subtitle = target.artist.orEmpty(),
                coverUrl = "",
                typeLabel = target.typeLabel,
                isCircleCover = target.kind == ShareCollectionKind.ARTIST
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        null
    }

    private suspend fun resolveExternalSong(target: SongLinkTarget.ExternalSong): LinkPreview? {
        return when (target.platform) {
            MusicPlatform.KUGOU -> resolveKugouSong(target)
            MusicPlatform.QQ -> resolveQqSong(target)
            MusicPlatform.NETEASE -> target.id.trim().toLongOrNull()?.takeIf { it > 0L }?.let { id ->
                resolve(SongLinkTarget.Song(id))
            }
            else -> null
        }
    }

    private suspend fun resolveKugouSong(target: SongLinkTarget.ExternalSong): LinkPreview? {
        val hash = target.id.trim().lowercase().takeIf { it.isNotEmpty() } ?: return null
        val albumArg = target.albumId?.trim()?.takeIf { it.isNotEmpty() && it != "0" }
        val priv = kugouPlaybackService
            ?.getPrivilegeLite(listOf(hash), albumIds = listOfNotNull(albumArg))
            ?.getOrNull()
            ?.firstOrNull()
        val needAudioMeta = priv == null ||
            (priv.name.isBlank() && priv.singerName.isBlank()) ||
            priv.coverUrl.isBlank()
        val audioMeta = if (needAudioMeta) {
            kugouPlaybackService?.getAudioMetadata(listOf(hash))?.getOrNull()?.firstOrNull()
        } else {
            null
        }

        val (privName, privSinger) = if (priv != null) {
            resolveKugouTitleAndSinger(priv.name, priv.singerName, "")
        } else {
            "" to ""
        }
        val (metaName, metaSinger) = if (audioMeta != null) {
            resolveKugouTitleAndSinger(audioMeta.songName, audioMeta.authorName, "")
        } else {
            "" to ""
        }
        val resolvedTitle = privName
            .ifBlank { metaName }
            .ifBlank { target.title.orEmpty().trim() }
        val resolvedArtist = privSinger
            .ifBlank { metaSinger }
            .ifBlank { target.artist.orEmpty().trim() }
        val resolvedAlbumId = priv?.albumId?.takeIf { it.isNotBlank() && it != "0" }
            ?: audioMeta?.albumId?.takeIf { it.isNotBlank() && it != "0" }
            ?: albumArg
        val resolvedAlbumName = priv?.albumName.orEmpty().ifBlank { audioMeta?.albumName.orEmpty() }
        val resolvedCover = priv?.coverUrl.orEmpty().ifBlank { audioMeta?.coverUrl.orEmpty() }
        val resolvedDuration = priv?.durationMs?.takeIf { it > 0L } ?: audioMeta?.durationMs ?: 0L

        // getPrivilegeLite 未命中时会返回全空占位对象，需校验存在实际元数据
        val hasPrivData = priv != null && (
            privName.isNotBlank() ||
                privSinger.isNotBlank() ||
                priv.albumName.isNotBlank() ||
                priv.coverUrl.isNotBlank() ||
                priv.durationMs > 0L ||
                (priv.mixSongId ?: 0L) > 0L ||
                priv.albumAudioId > 0L ||
                priv.qualities.any { it.exists }
            )
        val hasAudioMetaData = audioMeta != null && (
            metaName.isNotBlank() ||
                metaSinger.isNotBlank() ||
                audioMeta.albumName.isNotBlank() ||
                audioMeta.coverUrl.isNotBlank() ||
                audioMeta.durationMs > 0L ||
                audioMeta.albumAudioId > 0L
            )
        val hasNetworkInfo = hasPrivData || hasAudioMetaData
        if (!hasNetworkInfo && resolvedTitle.isBlank() && resolvedArtist.isBlank()) {
            return null
        }

        val unified = UnifiedTrack(
            id = TrackId.kugou(hash),
            name = resolvedTitle.ifBlank { com.lin0721.linmusic.core.i18n.AppI18n.current.common.unknownSong },
            artists = resolvedArtist.split(" / ", "/", "、", ",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { UnifiedArtist(name = it) },
            artistNames = resolvedArtist,
            album = if (!resolvedAlbumId.isNullOrBlank() || resolvedAlbumName.isNotBlank()) {
                UnifiedAlbum(
                    id = AlbumId.kugou(resolvedAlbumId ?: resolvedAlbumName),
                    name = resolvedAlbumName,
                    coverUrl = resolvedCover
                )
            } else {
                null
            },
            durationMs = resolvedDuration,
            coverUrl = resolvedCover,
            kugouMeta = KugouTrackMeta(
                hash = hash,
                albumId = resolvedAlbumId,
                albumAudioId = priv?.albumAudioId?.takeIf { it > 0L } ?: audioMeta?.albumAudioId?.takeIf { it > 0L },
                mixSongId = priv?.mixSongId?.takeIf { it > 0L }
            )
        )
        val subtitle = listOf(resolvedArtist, resolvedAlbumName)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        return LinkPreview(
            target = target,
            title = unified.name,
            subtitle = subtitle,
            coverUrl = resolvedCover,
            typeLabel = target.typeLabel,
            queueItem = QueueItem.fromUnified(unified)
        )
    }

    private suspend fun resolveQqSong(target: SongLinkTarget.ExternalSong): LinkPreview? {
        val mid = target.id.trim().takeIf { it.isNotEmpty() } ?: return null
        val fetched = runCatching { qqSongDetailFetcher(mid) }
            .onFailure { if (it is CancellationException) throw it }
            .getOrNull()
        if (fetched != null) {
            val subtitle = listOf(fetched.artistNames, fetched.album?.name.orEmpty())
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            return LinkPreview(
                target = target,
                title = fetched.name.ifBlank { target.title?.trim().orEmpty() }.ifBlank { com.lin0721.linmusic.core.i18n.AppI18n.current.common.unknownSong },
                subtitle = subtitle,
                coverUrl = fetched.coverUrl,
                typeLabel = target.typeLabel,
                queueItem = QueueItem.fromUnified(fetched)
            )
        }
        val fallbackTitle = target.title?.trim().orEmpty()
        val fallbackArtist = target.artist?.trim().orEmpty()
        if (fallbackTitle.isBlank() && fallbackArtist.isBlank()) return null
        return LinkPreview(
            target = target,
            title = fallbackTitle.ifBlank { com.lin0721.linmusic.core.i18n.AppI18n.current.common.unknownSong },
            subtitle = fallbackArtist,
            coverUrl = "",
            typeLabel = target.typeLabel,
            queueItem = target.toFallbackQueueItem()
        )
    }
}

// 参照 qq-music-api/src/controllers/getSongInfo.ts 通过 musicu.fcg 查询单曲详情
private suspend fun fetchQqSongDetail(songMid: String): UnifiedTrack? {
    val requestBody = buildJsonObject {
        putJsonObject("comm") {
            put("ct", 24)
            put("cv", 0)
        }
        putJsonObject("songinfo") {
            put("method", "get_song_detail_yqq")
            put("module", "music.pf_song_detail_svr")
            putJsonObject("param") {
                put("song_type", 0)
                put("song_mid", songMid)
                put("song_id", "")
            }
        }
    }
    val raw = SourceHttpClient.post(
        url = "https://u.y.qq.com/cgi-bin/musicu.fcg",
        body = requestBody.toString(),
        headers = mapOf("Referer" to "https://y.qq.com/")
    )
    val root = SourceHttpClient.json.parseToJsonElement(raw) as? JsonObject ?: return null
    if ((root["code"]?.jsonPrimitive?.intOrNull ?: -1) != 0) return null
    val songInfo = root["songinfo"] as? JsonObject ?: return null
    if ((songInfo["code"]?.jsonPrimitive?.intOrNull ?: -1) != 0) return null
    val dataObj = songInfo["data"] as? JsonObject ?: return null
    val trackInfo = dataObj["track_info"] as? JsonObject ?: return null

    val mid = trackInfo["mid"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: songMid
    val name = trackInfo["name"]?.jsonPrimitive?.contentOrNull?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: trackInfo["title"]?.jsonPrimitive?.contentOrNull?.trim()
        ?: return null
    val qqSongId = trackInfo["id"]?.jsonPrimitive?.longOrNull?.takeIf { it > 0L }
    val singerArray = trackInfo["singer"] as? JsonArray
    val singers = singerArray.orEmpty().mapNotNull { elem ->
        (elem as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    }
    val firstSingerMid = (singerArray?.firstOrNull() as? JsonObject)
        ?.get("mid")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
    val albumObj = trackInfo["album"] as? JsonObject
    val albumMid = albumObj?.get("mid")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
    val albumName = albumObj?.get("name")?.jsonPrimitive?.contentOrNull?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: albumObj?.get("title")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
    val coverUrl = when {
        albumMid.isNotBlank() && albumMid != "0" -> "https://y.gtimg.cn/music/photo_new/T002R300x300M000$albumMid.jpg"
        firstSingerMid.isNotBlank() -> "https://y.gtimg.cn/music/photo_new/T001R300x300M000$firstSingerMid.jpg"
        else -> ""
    }
    val durationMs = (trackInfo["interval"]?.jsonPrimitive?.longOrNull?.takeIf { it > 0L } ?: 0L) * 1000L

    return UnifiedTrack(
        id = TrackId.qq(mid),
        name = name,
        artists = singers.map { UnifiedArtist(name = it) },
        artistNames = singers.joinToString(" / "),
        album = if (albumMid.isNotBlank() || albumName.isNotBlank()) {
            UnifiedAlbum(
                id = AlbumId.of(MusicPlatform.QQ, albumMid.ifBlank { albumName }),
                name = albumName,
                coverUrl = coverUrl
            )
        } else {
            null
        },
        durationMs = durationMs,
        coverUrl = coverUrl,
        qqSongId = qqSongId
    )
}
