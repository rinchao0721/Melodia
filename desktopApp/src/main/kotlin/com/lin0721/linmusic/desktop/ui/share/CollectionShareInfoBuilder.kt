package com.lin0721.linmusic.desktop.ui.share

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.ArtistId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.share.CollectionShareLink
import com.lin0721.linmusic.core.share.ShareCollectionKind
import com.lin0721.linmusic.core.share.ShareTrackEntry
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.artist.ui.ArtistUiState
import com.lin0721.linmusic.feature.playlist.ui.PlaylistUiState
import java.time.Instant
import java.time.ZoneId

private const val MAX_TRACKS = 10
private const val MAX_EXTRA_COVERS = 2

private fun Track.toShareEntry(withArtist: Boolean) = ShareTrackEntry(
    title = name,
    artist = if (withArtist) ar.joinToString(" / ") { it.name }.takeIf { it.isNotBlank() } else null
)

private fun releaseYear(tracks: List<Track>): Int? {
    val millis = tracks.firstNotNullOfOrNull { track ->
        (track.al.publishTime.takeIf { it > 0L } ?: track.publishTime.takeIf { it > 0L })
    } ?: return null
    return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).year
}

// 仅网易云与酷狗的普通歌单、专辑可分享；本地、插件、酷狗发现/日推/排行等返回 null
internal fun playlistShareInfo(state: PlaylistUiState.Success, isAlbum: Boolean): CollectionShareInfo? {
    if (state.isReadOnlyKugou) return null
    val platform = state.platform
    val rawId = when (platform) {
        MusicPlatform.NETEASE -> state.playlist.id.toString()
        MusicPlatform.KUGOU ->
            (if (isAlbum) AlbumId.parseOrNull(state.entityId) else PlaylistId.parseOrNull(state.entityId))
                ?.takeIf { it.platform == MusicPlatform.KUGOU }?.rawId
        else -> null
    }
    val id = CollectionShareLink.cleanId(platform, rawId) ?: return null

    val playlist = state.playlist
    val kind = if (isAlbum) ShareCollectionKind.ALBUM else ShareCollectionKind.PLAYLIST
    val count = when {
        playlist.trackIds.isNotEmpty() -> playlist.trackIds.size
        playlist.trackCount > 0 -> playlist.trackCount
        else -> playlist.tracks.size
    }
    val strings = AppI18n.current.playlist
    val playCount = playlist.playCount.takeIf { !isAlbum && it > 0L }?.let(strings::formatCompactPlayCount)
    val stats = strings.trackCountSummary(count, playCount).takeIf { count > 0 || playCount != null }

    val owner = if (isAlbum) {
        playlist.artists.joinToString(" / ") { it.name }
    } else {
        playlist.creator?.nickname.orEmpty()
    }
    val subtitle = if (isAlbum) {
        listOfNotNull(owner.takeIf { it.isNotBlank() }, releaseYear(playlist.tracks)?.toString()).joinToString(" · ")
    } else {
        owner.takeIf { it.isNotBlank() }?.let { "by $it" }.orEmpty()
    }
    val coverUrl = playlist.coverImgUrl.takeIf { it.isNotBlank() }
    val extraCovers = if (isAlbum) {
        emptyList()
    } else {
        playlist.tracks.map { it.al.picUrl }.filter { it.isNotBlank() && it != coverUrl }.distinct().take(MAX_EXTRA_COVERS)
    }
    return CollectionShareInfo(
        kind = kind,
        platform = platform,
        id = id,
        title = playlist.name,
        subtitle = subtitle,
        linkArtist = owner.takeIf { it.isNotBlank() },
        stats = stats,
        coverUrl = coverUrl,
        extraCoverUrls = extraCovers,
        tracks = playlist.tracks.filter { it.name.isNotBlank() }.take(MAX_TRACKS).map { it.toShareEntry(withArtist = !isAlbum) }
    )
}

internal fun artistShareInfo(state: ArtistUiState.Success): CollectionShareInfo? {
    val platform = state.platform
    val rawId = when (platform) {
        MusicPlatform.NETEASE -> state.artist.id.toString()
        MusicPlatform.KUGOU -> ArtistId.parseOrNull(state.artistEntityId)?.takeIf { it.platform == MusicPlatform.KUGOU }?.rawId
        else -> null
    }
    val id = CollectionShareLink.cleanId(platform, rawId) ?: return null

    val artist = state.artist
    val stats = when {
        artist.musicSize > 0 && artist.albumSize > 0 ->
            AppI18n.current.localMusic.artistSummary(artist.musicSize, artist.albumSize)
        artist.musicSize > 0 -> AppI18n.current.playlist.songCountShort(artist.musicSize)
        else -> null
    }
    val subtitle = listOfNotNull(
        artist.trans?.takeIf { it.isNotBlank() },
        artist.alias?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }?.joinToString(" / ")
    ).joinToString(" · ")
    return CollectionShareInfo(
        kind = ShareCollectionKind.ARTIST,
        platform = platform,
        id = id,
        title = artist.name,
        subtitle = subtitle,
        linkArtist = null,
        stats = stats,
        coverUrl = artist.avatar.ifBlank { artist.cover }.takeIf { it.isNotBlank() },
        tracks = state.topSongs.filter { it.name.isNotBlank() }.take(MAX_TRACKS).map { it.toShareEntry(withArtist = false) }
    )
}
