package com.lin0721.linmusic.core.playlistexternal

import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.kugou.runCatchingCancellable
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.toDeterministicLegacyId
import com.lin0721.linmusic.core.platform.toUnified
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.math.absoluteValue

// 「我喜欢的音乐」的真实歌单 id 要联网才知道，外部歌曲红心改用账号派生的固定 key 存放，负数避开真实歌单 id
fun likedExternalKey(uid: Long): Long = -uid

// 外部歌曲的本机红心：等价于把歌曲放进「我喜欢的音乐」的外部条目
class ExternalSongLikes(
    private val store: PlaylistExternalTrackStore,
    private val userPreferences: UserPreferences,
    // 正在播放的搜索结果不在任何歌单里，红心时要从播放队列找回歌曲信息
    private val queueSnapshot: () -> List<QueueItem>
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    val likedTracks: Flow<List<ExternalTrack>> = userPreferences.userProfile.flatMapLatest { profile ->
        if (profile == null) {
            flowOf(emptyList())
        } else {
            store.entriesOf(likedExternalKey(profile.uid)).map { entries ->
                entries.map { it.track }
            }
        }
    }

    val likedIds: Flow<Set<Long>> = likedTracks.map { tracks ->
        tracks.mapTo(HashSet()) { it.queueSongId }
    }

    suspend fun setLiked(
        songId: Long,
        like: Boolean,
        fallback: ExternalTrack? = null,
        trackId: TrackId? = null
    ): Result<Unit> {
        val uid = userPreferences.userProfile.first()?.uid
            ?: return Result.failure(IllegalStateException("请先登录账号"))
        val key = likedExternalKey(uid)
        if (!like) {
            val entries = store.entriesOf(key).first()
            val idsToRemove = HashSet<Long>()
            idsToRemove.add(songId)
            entries.forEach { entry ->
                val unifiedId = entry.track.toUnified().id
                val kugouUpperLegacy = if (unifiedId.platform == MusicPlatform.KUGOU) {
                    -1L - "kugou:${unifiedId.rawId.uppercase()}".hashCode().toLong().absoluteValue
                } else {
                    null
                }
                if (entry.track.queueSongId == songId ||
                    (trackId != null && unifiedId == trackId) ||
                    unifiedId.toDeterministicLegacyId() == songId ||
                    kugouUpperLegacy == songId
                ) {
                    idsToRemove.add(entry.track.queueSongId)
                }
            }
            store.remove(key, idsToRemove)
            return Result.success(Unit)
        }
        val track = fallback?.takeIf { it.name.isNotBlank() }
            ?: find(songId)
            ?: fallback
            ?: return Result.failure(IllegalStateException("找不到该歌曲信息，无法收藏"))
        store.add(key, listOf(track))
        return Result.success(Unit)
    }

    // 酷狗为主平台时，其他平台歌曲的红心存为酷狗「我喜欢」歌单的混排条目，歌单页按同一 key 读取
    fun unifiedLikedTracks(likedPlaylistId: PlaylistId): Flow<List<UnifiedTrack>> =
        store.entriesOf(likedPlaylistId).map { entries -> entries.map { it.track } }

    suspend fun setUnifiedLiked(
        likedPlaylistId: PlaylistId,
        trackId: TrackId,
        track: UnifiedTrack?,
        like: Boolean
    ): Result<Unit> = runCatchingCancellable {
        if (like) {
            val target = track ?: throw IllegalStateException("找不到该歌曲信息，无法收藏")
            store.add(likedPlaylistId, listOf(target))
        } else {
            store.remove(likedPlaylistId, setOf(trackId))
        }
        Unit
    }

    suspend fun find(songId: Long): ExternalTrack? {
        queueSnapshot().firstOrNull { it.songId == songId }?.let { item ->
            item.external?.let { return it }
            if (item.effectivePlatform == MusicPlatform.KUGOU) {
                val trackId = item.effectiveTrackId
                return ExternalTrack(
                    id = trackId.rawId,
                    name = item.title,
                    artists = item.artist,
                    albumId = item.kugouMeta?.albumId.orEmpty(),
                    coverUrl = item.coverUrl,
                    platform = MusicPlatform.KUGOU,
                    hash = item.kugouMeta?.hash ?: trackId.rawId
                )
            }
        }
        return store.all.first().values.asSequence().flatten()
            .firstOrNull { it.track.queueSongId == songId }?.track
    }

    suspend fun findUnified(trackId: TrackId? = null, legacySongId: Long? = null): UnifiedTrack? {
        queueSnapshot().firstOrNull { item ->
            (trackId != null && item.effectiveTrackId == trackId) ||
                (legacySongId != null && item.songId == legacySongId)
        }?.let { return it.toUnifiedTrack() }

        store.allUnified.first().values.asSequence().flatten()
            .firstOrNull { entry ->
                (trackId != null && entry.track.id == trackId) ||
                    (legacySongId != null && entry.track.id.toDeterministicLegacyId() == legacySongId)
            }?.let { return it.track }

        return store.all.first().values.asSequence().flatten()
            .firstOrNull { entry ->
                (legacySongId != null && entry.track.queueSongId == legacySongId) ||
                    (trackId != null && entry.track.toUnified().id == trackId)
            }?.track?.toUnified()
    }
}
