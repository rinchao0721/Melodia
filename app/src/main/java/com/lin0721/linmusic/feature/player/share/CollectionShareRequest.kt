package com.lin0721.linmusic.feature.player.share

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.model.ArtistDetailInfo
import com.lin0721.linmusic.core.model.PlaylistDetail
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.share.CollectionShareLink
import com.lin0721.linmusic.core.share.ShareCardContent
import com.lin0721.linmusic.core.share.ShareCardKind
import com.lin0721.linmusic.core.share.ShareCollectionKind
import com.lin0721.linmusic.core.share.ShareTrackEntry
import com.lin0721.linmusic.core.source.MusicPlatform
import java.util.Calendar

private const val MAX_TRACK_ENTRIES = 10
private const val MAX_EXTRA_COVERS = 2

// 歌单、专辑、歌手分享面板所需的全部数据，id 与平台已通过 CollectionShareLink 校验
class CollectionShareRequest private constructor(
    val kind: ShareCollectionKind,
    val platform: MusicPlatform,
    val rawId: String,
    val content: ShareCardContent,
    val coverUrl: String,
    val extraCoverUrls: List<String>,
    // 中转链接里的创建者或歌手名
    private val linkArtist: String?
) {
    val cardKind: ShareCardKind = when (kind) {
        ShareCollectionKind.PLAYLIST -> ShareCardKind.PLAYLIST
        ShareCollectionKind.ALBUM -> ShareCardKind.ALBUM
        ShareCollectionKind.ARTIST -> ShareCardKind.ARTIST
    }

    val qrUrl: String? = CollectionShareLink.qrShareUrl(kind, platform, rawId, content.title, linkArtist)

    // 酷狗没有可靠的网页地址，退回中转页链接
    val copyLink: String? = CollectionShareLink.webUrl(kind, platform, rawId) ?: qrUrl

    companion object {
        // 歌单页、专辑页的分享入口；rawId 为网易云数字 id 或酷狗 global_collection_id / album_id
        fun forPlaylistOrAlbum(
            isAlbum: Boolean,
            platform: MusicPlatform,
            rawId: String?,
            detail: PlaylistDetail
        ): CollectionShareRequest? {
            val cleanId = CollectionShareLink.cleanId(platform, rawId) ?: return null
            val p = AppI18n.current.playlist
            val trackCount = maxOf(detail.trackIds.size, detail.tracks.size, detail.trackCount)
            val tracks = detail.tracks
            return if (isAlbum) {
                val artistNames = detail.artists.map { it.name }.filter { it.isNotBlank() }
                    .ifEmpty { tracks.firstOrNull()?.ar.orEmpty().map { it.name }.filter { it.isNotBlank() } }
                    .joinToString(" / ")
                val year = tracks.firstNotNullOfOrNull { t -> listOf(t.al.publishTime, t.publishTime).firstOrNull { it > 0L } }
                    ?.let(::yearOf)
                CollectionShareRequest(
                    kind = ShareCollectionKind.ALBUM,
                    platform = platform,
                    rawId = cleanId,
                    content = ShareCardContent(
                        title = detail.name,
                        artist = artistNames,
                        subtitle = listOfNotNull(artistNames.takeIf { it.isNotBlank() }, year?.toString()).joinToString(" · "),
                        stats = p.trackCountSummary(trackCount, null),
                        tracks = trackEntries(tracks, withArtist = false)
                    ),
                    coverUrl = detail.coverImgUrl,
                    extraCoverUrls = emptyList(),
                    linkArtist = artistNames
                )
            } else {
                val creator = detail.creator?.nickname.orEmpty()
                val playCount = detail.playCount.takeIf { it > 0L }?.let(p::formatCompactPlayCount)
                CollectionShareRequest(
                    kind = ShareCollectionKind.PLAYLIST,
                    platform = platform,
                    rawId = cleanId,
                    content = ShareCardContent(
                        title = detail.name,
                        artist = creator,
                        subtitle = creator,
                        stats = p.trackCountSummary(trackCount, playCount),
                        tracks = trackEntries(tracks, withArtist = true)
                    ),
                    coverUrl = detail.coverImgUrl,
                    extraCoverUrls = tracks.asSequence().map { it.al.picUrl }
                        .filter { it.isNotBlank() && it != detail.coverImgUrl }
                        .distinct().take(MAX_EXTRA_COVERS).toList(),
                    linkArtist = creator
                )
            }
        }

        // 歌手页的分享入口；topSongs 作为清单样式的热门歌曲
        fun forArtist(
            platform: MusicPlatform,
            rawId: String?,
            artist: ArtistDetailInfo,
            topSongs: List<Track>
        ): CollectionShareRequest? {
            val cleanId = CollectionShareLink.cleanId(platform, rawId) ?: return null
            val common = AppI18n.current.common
            val aliasText = (artist.alias.orEmpty() + listOfNotNull(artist.trans))
                .firstOrNull { it.isNotBlank() }
            val stats = when {
                artist.musicSize > 0 && artist.albumSize > 0 ->
                    AppI18n.current.localMusic.artistSummary(artist.musicSize, artist.albumSize)
                artist.musicSize > 0 -> AppI18n.current.playlist.songCountShort(artist.musicSize)
                else -> null
            }
            return CollectionShareRequest(
                kind = ShareCollectionKind.ARTIST,
                platform = platform,
                rawId = cleanId,
                content = ShareCardContent(
                    title = artist.name,
                    artist = artist.name,
                    subtitle = aliasText ?: common.linkTypeArtist,
                    stats = stats,
                    tracks = trackEntries(topSongs, withArtist = false)
                ),
                coverUrl = artist.avatar.ifBlank { artist.cover },
                extraCoverUrls = emptyList(),
                linkArtist = null
            )
        }

        private fun trackEntries(tracks: List<Track>, withArtist: Boolean): List<ShareTrackEntry> =
            tracks.asSequence()
                .filter { it.name.isNotBlank() }
                .take(MAX_TRACK_ENTRIES)
                .map { track ->
                    val artistText = if (withArtist) {
                        track.ar.map { it.name }.filter { it.isNotBlank() }.joinToString(" / ").ifEmpty { null }
                    } else {
                        null
                    }
                    ShareTrackEntry(track.name, artistText)
                }
                .toList()

        private fun yearOf(epochMillis: Long): Int =
            Calendar.getInstance().apply { timeInMillis = epochMillis }.get(Calendar.YEAR)
    }
}
