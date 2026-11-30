package com.lin0721.linmusic.core.player

import com.lin0721.linmusic.core.source.MusicPlatform

// 心动模式自动进入判定策略（供两端播放器复用）
object IntelligenceModePolicy {
    fun isNeteaseLikedPlaylistSource(source: PlaySource?): Boolean =
        source != null &&
            source.kind == PlaySource.Kind.PLAYLIST &&
            source.platform == MusicPlatform.NETEASE

    fun canAutoEnter(
        intelligencePreferred: Boolean,
        playContext: String?,
        source: PlaySource?,
        likedPlaylistId: Long?,
        seedItem: QueueItem?
    ): Boolean {
        if (!intelligencePreferred) return false
        if (playContext != null) return false
        if (!isNeteaseLikedPlaylistSource(source)) return false
        if (likedPlaylistId == null || source?.id != likedPlaylistId) return false
        if (seedItem == null || seedItem.effectivePlatform != MusicPlatform.NETEASE || seedItem.songId <= 0L) {
            return false
        }
        return true
    }
}
