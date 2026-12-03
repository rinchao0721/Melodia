package com.lin0721.linmusic.core.player

import com.lin0721.linmusic.core.localmusic.data.LocalPlaylistRepository
import com.lin0721.linmusic.core.songlike.LoadLikedSongIdsUseCase
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.feature.localmusic.data.LocalLibraryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class LikedSnapshot(
    val songIds: Set<Long> = emptySet(),
    val localLiked: Set<String> = emptySet(),
    val localLibrary: Set<String> = emptySet()
) {
    // 当前播放项属于本地曲库时返回其 location，喜欢走本地「我喜欢的音乐」
    fun localLocationOf(item: QueueItem?): String? =
        item?.takeIf { it.radioId == 0L }
            ?.localUri
            ?.takeIf { it.isNotBlank() && it in localLibrary }

    fun isLiked(songId: Long, item: QueueItem?): Boolean {
        localLocationOf(item)?.let { return it in localLiked }
        return songId != -1L && songId in songIds
    }
}

// 当前曲目的喜欢状态与切换，通知栏与桌面小组件共用
class CurrentTrackLike(
    private val playerManager: PlayerManager,
    private val songLikeRepository: SongLikeRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    localLibraryRepository: LocalLibraryRepository,
    private val loadLikedSongIds: LoadLikedSongIdsUseCase
) {
    val liked: Flow<LikedSnapshot> = combine(
        songLikeRepository.likedSongIds,
        localPlaylistRepository.likedLocations,
        localLibraryRepository.tracks.map { list -> list.mapTo(HashSet()) { it.uri.toString() } }
    ) { ids, localLiked, library -> LikedSnapshot(ids, localLiked, library) }

    suspend fun toggle(songId: Long): Result<Unit> {
        val item = playerManager.currentQueueItem.value
        val location = liked.first().localLocationOf(item)
        if (location != null) {
            return runCatching { localPlaylistRepository.toggleLiked(location) }.map { }
        }
        if (songId == -1L) return Result.success(Unit)
        // 冷启动时红心列表尚未拉取，直接切换会把已喜欢误判为未喜欢
        if (songLikeRepository.likedSongIds.value.isEmpty()) loadLikedSongIds()
        val targetLiked = songId !in songLikeRepository.likedSongIds.value
        return songLikeRepository.likeSong(songId, targetLiked).first()
    }
}
