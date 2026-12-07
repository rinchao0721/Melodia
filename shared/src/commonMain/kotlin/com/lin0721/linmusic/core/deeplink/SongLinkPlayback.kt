package com.lin0721.linmusic.core.deeplink

import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedAlbum
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.MusicPlatform

fun Track.toLinkQueueItem(): QueueItem = QueueItem(
    songId = id,
    title = name,
    artist = ar.joinToString(" / ") { it.name },
    coverUrl = al.picUrl
)

// 网络查询失败或缺少详情时，使用外链本身携带的标识与可选标题/歌手构造可播放队列项
fun SongLinkTarget.ExternalSong.toFallbackQueueItem(): QueueItem? {
    val cleanId = id.trim().takeIf { it.isNotEmpty() } ?: return null
    val cleanArtist = artist?.trim().orEmpty()
    val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() }
    val cleanAlbumId = albumId?.trim()?.takeIf { it.isNotEmpty() && it != "0" }
    return when (platform) {
        MusicPlatform.KUGOU -> QueueItem.fromUnified(
            UnifiedTrack(
                id = TrackId.kugou(cleanId),
                name = cleanTitle ?: com.lin0721.linmusic.core.i18n.AppI18n.current.common.linkFallbackKugouTrack,
                artists = splitArtistNames(cleanArtist).map { UnifiedArtist(name = it) },
                artistNames = cleanArtist,
                album = cleanAlbumId?.let { UnifiedAlbum(id = AlbumId.kugou(it), name = "") },
                kugouMeta = KugouTrackMeta(hash = cleanId, albumId = cleanAlbumId)
            )
        )
        MusicPlatform.QQ -> QueueItem.fromUnified(
            UnifiedTrack(
                id = TrackId.qq(cleanId),
                name = cleanTitle ?: com.lin0721.linmusic.core.i18n.AppI18n.current.common.linkFallbackQqTrack,
                artists = splitArtistNames(cleanArtist).map { UnifiedArtist(name = it) },
                artistNames = cleanArtist
            )
        )
        MusicPlatform.NETEASE -> cleanId.toLongOrNull()?.takeIf { it > 0L }?.let { songId ->
            QueueItem(
                songId = songId,
                title = cleanTitle ?: com.lin0721.linmusic.core.i18n.AppI18n.current.common.linkFallbackNeteaseTrack,
                artist = cleanArtist,
                coverUrl = ""
            )
        }
        else -> null
    }
}

private fun splitArtistNames(raw: String): List<String> =
    raw.split(" / ", "/", "、", ",").map { it.trim() }.filter { it.isNotEmpty() }

private fun sameLinkQueueItem(existing: QueueItem, incoming: QueueItem): Boolean =
    if (incoming.songId > 0L && existing.songId > 0L) {
        existing.songId == incoming.songId
    } else {
        existing.effectiveTrackId == incoming.effectiveTrackId
    }

// 非破坏性地播放外链单曲：队列为空直接建单曲队列；已在队列中则切换并续播；否则插到下一首位置并立即播放
fun PlaybackController.playLinkQueueItem(queueItem: QueueItem, playContext: String = "链接") {
    val currentQueue = queue.value
    if (currentQueue.isEmpty()) {
        playQueue(listOf(queueItem), 0, playContext, null, 0L)
        return
    }
    val existingIndex = currentQueue.indexOfFirst { sameLinkQueueItem(it, queueItem) }
    if (existingIndex >= 0) {
        if (existingIndex == currentIndex.value) {
            if (!playWhenReady.value) {
                togglePlayPause()
            }
        } else {
            playAtIndex(existingIndex)
        }
    } else {
        playNextNow(queueItem, 0L)
    }
}

// 非破坏性地播放外链单曲：队列为空直接建单曲队列；已在队列中则切换并续播；否则插到下一首位置并立即播放
fun PlaybackController.playLinkTrack(track: Track, playContext: String = "链接") {
    playLinkQueueItem(track.toLinkQueueItem(), playContext)
}

// 将外链队列项加入当前队列的下一首位置，不打断正在播放的歌曲
fun PlaybackController.enqueueLinkQueueItemNext(queueItem: QueueItem) {
    addToPlayNext(listOf(queueItem))
}

// 将外链单曲加入当前队列的下一首位置，不打断正在播放的歌曲
fun PlaybackController.enqueueLinkTrackNext(track: Track) {
    enqueueLinkQueueItemNext(track.toLinkQueueItem())
}
