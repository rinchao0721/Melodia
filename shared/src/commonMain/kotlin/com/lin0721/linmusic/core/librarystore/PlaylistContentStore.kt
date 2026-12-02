package com.lin0721.linmusic.core.librarystore

import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.cache.MetadataCache
import com.lin0721.linmusic.core.model.PlaylistDetail
import com.lin0721.linmusic.core.model.PlaylistTrackId
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.model.isLikedSongsPlaylist
import com.lin0721.linmusic.core.network.OnlineStateProvider
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.platform.UnifiedPlaylist
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.PlatformAlbumRouter
import com.lin0721.linmusic.core.platform.repository.PlatformPlaylistRouter
import com.lin0721.linmusic.core.platform.toDeterministicLegacyId
import com.lin0721.linmusic.core.platform.toDisplayPlaylistDetail
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import com.lin0721.linmusic.feature.playlist.domain.withLoadedTracks
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import java.util.concurrent.ConcurrentHashMap

@Serializable
sealed interface PlaylistContentKey {
    val diskSuffix: String

    @Serializable
    data class Playlist(val playlistId: PlaylistId) : PlaylistContentKey {
        override val diskSuffix: String
            get() = "playlist_${playlistId.canonical}"
    }

    @Serializable
    data class Album(val albumId: AlbumId) : PlaylistContentKey {
        override val diskSuffix: String
            get() = "album_${albumId.canonical}"
    }
}

@Serializable
data class PlaylistContent(
    val key: PlaylistContentKey,
    val platform: MusicPlatform,
    val isAlbum: Boolean,
    val detail: PlaylistDetail,
    val unifiedPlaylist: UnifiedPlaylist? = null,
    val unifiedTracks: List<UnifiedTrack> = emptyList(),
    val artistEntityIds: Map<Long, String> = emptyMap(),
    val albumEntityIds: Map<Long, String> = emptyMap()
)

internal fun buildPlaylistEntityIdMaps(
    tracks: List<UnifiedTrack>,
    extraArtists: List<UnifiedArtist> = emptyList()
): Pair<Map<Long, String>, Map<Long, String>> {
    val artistIds = LinkedHashMap<Long, String>()
    val albumIds = LinkedHashMap<Long, String>()
    extraArtists.forEach { artist ->
        val id = artist.id ?: return@forEach
        artistIds[id.toDeterministicLegacyId()] = id.canonical
    }
    tracks.forEach { track ->
        track.artists.forEach { artist ->
            val id = artist.id ?: return@forEach
            artistIds[id.toDeterministicLegacyId()] = id.canonical
        }
        track.album?.let { album ->
            album.id?.let { id -> albumIds[id.toDeterministicLegacyId()] = id.canonical }
            album.artists.forEach { artist ->
                val id = artist.id ?: return@forEach
                artistIds[id.toDeterministicLegacyId()] = id.canonical
            }
        }
    }
    return artistIds to albumIds
}

// 刷新结果按曲目 ID 增量合并：保留未变曲目的原对象引用与已分页加载的曲目详情
internal fun mergePlaylistContent(old: PlaylistContent, new: PlaylistContent): PlaylistContent {
    if (new.platform == MusicPlatform.NETEASE && !new.isAlbum) {
        val mergedTracks = if (new.detail.trackIds.isNotEmpty()) {
            val oldLoaded = old.detail.tracks.associateBy { it.id }
            val newLoaded = new.detail.tracks.associateBy { it.id }
            val merged = mergePagedByRemoteIds(
                remoteIds = new.detail.trackIds.map { it.id },
                oldLoadedItems = oldLoaded,
                newLoadedItems = newLoaded
            )
            merged.orderedIds.mapNotNull { merged.loadedItems[it] }
        } else {
            mergeOrderedByKey(old.detail.tracks, new.detail.tracks) { it.id }
        }
        return new.copy(detail = new.detail.copy(tracks = mergedTracks))
    }

    if (new.platform == MusicPlatform.NETEASE && new.isAlbum) {
        val mergedTracks = mergeOrderedByKey(old.detail.tracks, new.detail.tracks) { it.id }
        return new.copy(detail = new.detail.copy(tracks = mergedTracks))
    }

    val mergedUnified = mergeOrderedByKey(old.unifiedTracks, new.unifiedTracks) { it.id }
    val mergedDisplay = mergeOrderedByKey(old.detail.tracks, new.detail.tracks) { it.id }
    val mergedPlaylist = new.unifiedPlaylist?.copy(tracks = mergedUnified)
    return new.copy(
        detail = new.detail.copy(tracks = mergedDisplay),
        unifiedPlaylist = mergedPlaylist,
        unifiedTracks = mergedUnified
    )
}

// 歌单与专辑内容单一数据源 Store（网易歌单/专辑、酷狗歌单/专辑、我喜欢的音乐）
class PlaylistContentStore(
    private val playlistRepository: PlaylistRepository,
    private val platformPlaylistRouter: PlatformPlaylistRouter? = null,
    private val platformAlbumRouter: PlatformAlbumRouter? = null,
    private val userPreferences: UserPreferences? = null,
    metadataCache: MetadataCache? = null,
    onlineState: OnlineStateProvider? = null,
    ttlMs: Long = LibraryStoreDefaults.PLAYLIST_CONTENT_TTL_MS,
    maxMemoryEntries: Int = LibraryStoreDefaults.DEFAULT_PLAYLIST_LRU_CAPACITY,
    diskWriteDebounceMs: Long = LibraryStoreDefaults.DEFAULT_DISK_WRITE_DEBOUNCE_MS,
    nowMs: () -> Long = { System.currentTimeMillis() },
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    coordinator: LibraryStoreCoordinator? = null,
    private val libraryListStoreProvider: (() -> LibraryListStore?)? = null
) {
    private val likedNeteasePlaylistIds = ConcurrentHashMap<Long, Long>()

    private val store = KeyedStore(
        serializer = PlaylistContent.serializer(),
        diskKey = { key -> "playlist_content_${key.diskSuffix}" },
        fetcher = ::fetchContent,
        merge = ::mergePlaylistContent,
        metadataCache = metadataCache,
        onlineState = onlineState,
        ttlMs = ttlMs,
        maxMemoryEntries = maxMemoryEntries,
        diskWriteDebounceMs = diskWriteDebounceMs,
        nowMs = nowMs,
        scope = scope,
        ioDispatcher = ioDispatcher,
        coordinator = coordinator
    )

    fun observe(key: PlaylistContentKey): StateFlow<Snapshot<PlaylistContent>> = store.observe(key)

    suspend fun refresh(key: PlaylistContentKey, force: Boolean = false): Result<PlaylistContent> =
        store.refresh(key, force = force)

    fun markDirty(key: PlaylistContentKey) {
        store.markDirty(key)
    }

    fun markPlaylistDirty(playlistId: PlaylistId) {
        store.markDirty(PlaylistContentKey.Playlist(playlistId))
        libraryListStoreProvider?.invoke()?.onPlaylistMarkedDirty(playlistId)
    }

    fun markNeteasePlaylistDirty(playlistId: Long) {
        if (playlistId > 0L) {
            val pid = PlaylistId.netease(playlistId)
            store.markDirty(PlaylistContentKey.Playlist(pid))
            libraryListStoreProvider?.invoke()?.onPlaylistMarkedDirty(pid)
        }
    }

    suspend fun addNeteaseTracks(
        playlistId: Long,
        tracks: List<Track>,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        val key = PlaylistContentKey.Playlist(PlaylistId.netease(playlistId))
        val result = store.mutateOrMarkDirty(
            key = key,
            transform = { applyAddNeteaseTracks(it, tracks) },
            remoteCall = remoteCall
        )
        if (result.isSuccess) {
            val cached = store.getCached(key)
            val topCover = cached?.detail?.tracks?.firstOrNull()?.al?.picUrl
                ?: tracks.firstOrNull()?.al?.picUrl
            libraryListStoreProvider?.invoke()?.onPlaylistTracksChanged(
                playlistId = PlaylistId.netease(playlistId),
                exactTrackCount = cached?.detail?.trackCount,
                trackCountDelta = tracks.size,
                topCoverUrl = topCover
            )
        }
        return result
    }

    suspend fun removeNeteaseTracks(
        playlistId: Long,
        trackIds: Set<Long>,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        val key = PlaylistContentKey.Playlist(PlaylistId.netease(playlistId))
        val result = store.mutateOrMarkDirty(
            key = key,
            transform = { applyRemoveNeteaseTracks(it, trackIds) },
            remoteCall = remoteCall
        )
        if (result.isSuccess) {
            val cached = store.getCached(key)
            val topCover = cached?.detail?.tracks?.firstOrNull()?.al?.picUrl
            val pid = PlaylistId.netease(playlistId)
            libraryListStoreProvider?.invoke()?.onPlaylistTracksChanged(
                playlistId = pid,
                exactTrackCount = cached?.detail?.trackCount,
                trackCountDelta = -trackIds.size,
                topCoverUrl = topCover
            )
            if (topCover.isNullOrBlank()) {
                libraryListStoreProvider?.invoke()?.onPlaylistMarkedDirty(pid)
            }
        }
        return result
    }

    suspend fun reorderNeteaseTracks(
        playlistId: Long,
        orderedTracks: List<Track>,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        val key = PlaylistContentKey.Playlist(PlaylistId.netease(playlistId))
        return store.mutateOrMarkDirty(
            key = key,
            transform = { content ->
                content.copy(
                    detail = content.detail.copy(
                        tracks = orderedTracks,
                        trackIds = orderedTracks.map { PlaylistTrackId(id = it.id) }
                    )
                )
            },
            remoteCall = remoteCall
        )
    }

    fun appendLoadedNeteaseTracks(
        playlistId: Long,
        requestedIds: List<Long>,
        loadedTracks: List<Track>
    ) {
        if (playlistId <= 0L) return
        val key = PlaylistContentKey.Playlist(PlaylistId.netease(playlistId))
        store.updateIfPresent(key) { content ->
            content.copy(detail = content.detail.withLoadedTracks(requestedIds, loadedTracks))
        }
    }

    fun updateNeteaseMetadata(
        playlistId: Long,
        name: String? = null,
        description: String? = null,
        coverUrl: String? = null,
        subscribed: Boolean? = null
    ) {
        if (playlistId <= 0L) return
        val key = PlaylistContentKey.Playlist(PlaylistId.netease(playlistId))
        store.updateIfPresent(key) { content ->
            content.copy(
                detail = content.detail.copy(
                    name = name ?: content.detail.name,
                    description = description ?: content.detail.description,
                    coverImgUrl = coverUrl ?: content.detail.coverImgUrl,
                    subscribed = subscribed ?: content.detail.subscribed
                )
            )
        }
    }

    fun updateAlbumSubscribed(albumId: AlbumId, subscribed: Boolean) {
        val key = PlaylistContentKey.Album(albumId)
        store.updateIfPresent(key) { content ->
            content.copy(detail = content.detail.copy(subscribed = subscribed))
        }
    }

    fun updateKugouMetadata(
        playlistId: PlaylistId,
        name: String? = null,
        description: String? = null,
        coverUrl: String? = null,
        subscribed: Boolean? = null,
        hasCustomCover: Boolean? = null
    ) {
        val key = PlaylistContentKey.Playlist(playlistId)
        store.updateIfPresent(key) { content ->
            content.copy(
                detail = content.detail.copy(
                    name = name ?: content.detail.name,
                    description = description ?: content.detail.description,
                    coverImgUrl = coverUrl ?: content.detail.coverImgUrl,
                    subscribed = subscribed ?: content.detail.subscribed
                ),
                unifiedPlaylist = content.unifiedPlaylist?.copy(
                    name = name ?: content.unifiedPlaylist.name,
                    description = description ?: content.unifiedPlaylist.description,
                    coverUrl = coverUrl ?: content.unifiedPlaylist.coverUrl,
                    subscribed = subscribed ?: content.unifiedPlaylist.subscribed,
                    hasCustomCover = hasCustomCover ?: content.unifiedPlaylist.hasCustomCover
                )
            )
        }
    }

    // 网易云红心变化时联动更新「我喜欢的音乐」缓存
    suspend fun onNeteaseSongLikeChanged(songId: Long, like: Boolean, track: Track? = null) {
        if (songId <= 0L) return
        val uid = userPreferences?.userProfile?.first()?.uid
        val targetKeys = LinkedHashSet<PlaylistContentKey>()
        uid?.let { likedNeteasePlaylistIds[it] }?.let { likedId ->
            targetKeys.add(PlaylistContentKey.Playlist(PlaylistId.netease(likedId)))
        }
        store.findCachedKeys { key, content ->
            key is PlaylistContentKey.Playlist &&
                content.platform == MusicPlatform.NETEASE &&
                !content.isAlbum &&
                uid != null &&
                isLikedSongsPlaylist(content.detail.name, content.detail.id, uid) &&
                (content.detail.creator?.userId == null || content.detail.creator.userId == 0L || content.detail.creator.userId == uid)
        }.forEach { targetKeys.add(it) }

        for (key in targetKeys) {
            if (!like) {
                store.updateIfPresent(key) { content ->
                    applyRemoveNeteaseTracks(content, setOf(songId))
                }
            } else if (track != null) {
                store.updateIfPresent(key) { content ->
                    applyPrependNeteaseTrack(content, track)
                }
            } else {
                store.markDirty(key)
            }
        }
        if (uid != null) {
            val likedId = likedNeteasePlaylistIds[uid]
            val cached = likedId?.let { store.getCached(PlaylistContentKey.Playlist(PlaylistId.netease(it))) }
            val topCover = cached?.detail?.tracks?.firstOrNull()?.al?.picUrl
                ?: if (like) track?.al?.picUrl else null
            libraryListStoreProvider?.invoke()?.onNeteaseSongLikeChanged(
                uid = uid,
                likedPlaylistId = likedId,
                like = like,
                exactTrackCount = cached?.detail?.trackCount,
                topCoverUrl = topCover
            )
        }
    }

    fun onKugouSongLikeChanged(likedPlaylistId: PlaylistId?) {
        if (likedPlaylistId != null) {
            store.markDirty(PlaylistContentKey.Playlist(likedPlaylistId))
        }
        libraryListStoreProvider?.invoke()?.onKugouSongLikeChanged(likedPlaylistId)
    }

    private suspend fun fetchContent(key: PlaylistContentKey): Result<PlaylistContent> {
        return when (key) {
            is PlaylistContentKey.Playlist -> fetchPlaylist(key)
            is PlaylistContentKey.Album -> fetchAlbum(key)
        }
    }

    private suspend fun fetchPlaylist(key: PlaylistContentKey.Playlist): Result<PlaylistContent> {
        val pid = key.playlistId
        if (pid.platform == MusicPlatform.NETEASE) {
            val id = pid.neteaseIdOrNull()
                ?: return Result.failure(IllegalArgumentException("无效网易云歌单 ID: ${pid.canonical}"))
            return playlistRepository.getPlaylistDetail(id).first().map { detail ->
                val uid = userPreferences?.userProfile?.first()?.uid
                if (uid != null &&
                    isLikedSongsPlaylist(detail.name, detail.id, uid) &&
                    (detail.creator?.userId == null || detail.creator.userId == 0L || detail.creator.userId == uid)
                ) {
                    likedNeteasePlaylistIds[uid] = detail.id
                }
                PlaylistContent(
                    key = key,
                    platform = MusicPlatform.NETEASE,
                    isAlbum = false,
                    detail = detail
                )
            }
        }
        val router = platformPlaylistRouter
            ?: return Result.failure(IllegalStateException("歌单服务不可用"))
        return router.getPlaylistDetail(pid).first().map { unifiedPlaylist ->
            val (artistIds, albumIds) = buildPlaylistEntityIdMaps(unifiedPlaylist.tracks, unifiedPlaylist.artists)
            PlaylistContent(
                key = key,
                platform = pid.platform,
                isAlbum = false,
                detail = unifiedPlaylist.toDisplayPlaylistDetail(),
                unifiedPlaylist = unifiedPlaylist,
                unifiedTracks = unifiedPlaylist.tracks,
                artistEntityIds = artistIds,
                albumEntityIds = albumIds
            )
        }
    }

    private suspend fun fetchAlbum(key: PlaylistContentKey.Album): Result<PlaylistContent> {
        val aid = key.albumId
        if (aid.platform == MusicPlatform.NETEASE) {
            val id = aid.neteaseIdOrNull()
                ?: return Result.failure(IllegalArgumentException("无效网易云专辑 ID: ${aid.canonical}"))
            return playlistRepository.getAlbumDetail(id).first().map { detail ->
                PlaylistContent(
                    key = key,
                    platform = MusicPlatform.NETEASE,
                    isAlbum = true,
                    detail = detail
                )
            }
        }
        val router = platformAlbumRouter
            ?: return Result.failure(IllegalStateException("专辑服务不可用"))
        return router.getAlbumDetail(aid).first().map { albumDetail ->
            val (artistIds, albumIds) = buildPlaylistEntityIdMaps(albumDetail.tracks, albumDetail.artists)
            PlaylistContent(
                key = key,
                platform = aid.platform,
                isAlbum = true,
                detail = albumDetail.toDisplayPlaylistDetail(),
                unifiedTracks = albumDetail.tracks,
                artistEntityIds = artistIds,
                albumEntityIds = albumIds
            )
        }
    }

    private fun applyPrependNeteaseTrack(content: PlaylistContent, track: Track): PlaylistContent {
        if (content.detail.tracks.any { it.id == track.id }) return content
        val updatedTracks = listOf(track) + content.detail.tracks
        val updatedTrackIds = if (content.detail.trackIds.any { it.id == track.id }) {
            content.detail.trackIds
        } else {
            listOf(PlaylistTrackId(id = track.id)) + content.detail.trackIds
        }
        val updatedCount = maxOf(
            content.detail.trackCount + 1,
            updatedTrackIds.size,
            updatedTracks.size
        )
        return content.copy(
            detail = content.detail.copy(
                tracks = updatedTracks,
                trackIds = updatedTrackIds,
                trackCount = updatedCount
            )
        )
    }

    private fun applyAddNeteaseTracks(content: PlaylistContent, tracksToAdd: List<Track>): PlaylistContent {
        if (tracksToAdd.isEmpty()) return content
        val existingIds = content.detail.tracks.mapTo(HashSet()) { it.id }
        val freshTracks = tracksToAdd.distinctBy { it.id }.filter { it.id !in existingIds }
        val existingTrackIdSet = content.detail.trackIds.mapTo(HashSet()) { it.id }
        val freshTrackIds = tracksToAdd.distinctBy { it.id }
            .filter { it.id !in existingTrackIdSet }
            .map { PlaylistTrackId(id = it.id) }
        if (freshTracks.isEmpty() && freshTrackIds.isEmpty()) return content
        // 网易新加的歌排在歌单最前，插到头部可避免后台刷新后整体跳位
        val updatedTracks = freshTracks + content.detail.tracks
        val updatedTrackIds = freshTrackIds + content.detail.trackIds
        val updatedCount = maxOf(
            content.detail.trackCount + freshTracks.size,
            updatedTrackIds.size,
            updatedTracks.size
        )
        return content.copy(
            detail = content.detail.copy(
                tracks = updatedTracks,
                trackIds = updatedTrackIds,
                trackCount = updatedCount
            )
        )
    }

    private fun applyRemoveNeteaseTracks(content: PlaylistContent, removeIds: Set<Long>): PlaylistContent {
        if (removeIds.isEmpty()) return content
        val updatedTracks = content.detail.tracks.filterNot { it.id in removeIds }
        val updatedTrackIds = content.detail.trackIds.filterNot { it.id in removeIds }
        if (updatedTracks.size == content.detail.tracks.size && updatedTrackIds.size == content.detail.trackIds.size) {
            return content
        }
        val removedCount = (content.detail.tracks.size - updatedTracks.size)
            .coerceAtLeast(content.detail.trackIds.size - updatedTrackIds.size)
        val updatedCount = (content.detail.trackCount - removedCount).coerceAtLeast(updatedTracks.size)
        return content.copy(
            detail = content.detail.copy(
                tracks = updatedTracks,
                trackIds = updatedTrackIds,
                trackCount = updatedCount
            )
        )
    }
}
