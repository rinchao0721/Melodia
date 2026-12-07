package com.lin0721.linmusic.core.deeplink

import com.lin0721.linmusic.core.share.ShareCollectionKind

// 酷狗合集链接按跨平台 entityId（"kugou:原始id"）分发到歌手页或歌单、专辑页
internal inline fun SongLinkTarget.ExternalCollection.openEntity(
    onArtist: (entityId: String) -> Unit,
    onPlaylist: (entityId: String, isAlbum: Boolean) -> Unit
) {
    val entityId = "${platform.key}:$id"
    when (kind) {
        ShareCollectionKind.ARTIST -> onArtist(entityId)
        ShareCollectionKind.ALBUM -> onPlaylist(entityId, true)
        ShareCollectionKind.PLAYLIST -> onPlaylist(entityId, false)
    }
}
