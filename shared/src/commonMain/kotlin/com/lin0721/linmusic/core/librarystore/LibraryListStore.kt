package com.lin0721.linmusic.core.librarystore

import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.cache.MetadataCache
import com.lin0721.linmusic.core.network.OnlineStateProvider
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.ArtistId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRouter
import com.lin0721.linmusic.core.platform.repository.UnifiedCollectedAlbum
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.platform.repository.UnifiedUserSubcount
import com.lin0721.linmusic.core.platform.toUnified
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.userartist.UserArtistRepository
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepository
import com.lin0721.linmusic.feature.library.data.LibraryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer

private const val DEFAULT_LIBRARY_STORE_CAPACITY = 16

// 音乐库列表单一数据源 Store：覆盖用户歌单、收藏专辑、收藏歌手与订阅统计
class LibraryListStore(
    private val userPlaylistRepository: UserPlaylistRepository,
    private val userArtistRepository: UserArtistRepository,
    private val libraryRepository: LibraryRepository,
    private val platformLibraryRouter: PlatformLibraryRouter? = null,
    private val userPreferences: UserPreferences? = null,
    metadataCache: MetadataCache? = null,
    onlineState: OnlineStateProvider? = null,
    ttlMs: Long = LibraryStoreDefaults.LIBRARY_LIST_TTL_MS,
    maxMemoryEntries: Int = DEFAULT_LIBRARY_STORE_CAPACITY,
    diskWriteDebounceMs: Long = LibraryStoreDefaults.DEFAULT_DISK_WRITE_DEBOUNCE_MS,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    coordinator: LibraryStoreCoordinator? = null
) {
    private val playlistsStore = KeyedStore(
        serializer = ListSerializer(UnifiedUserPlaylist.serializer()),
        diskKey = { accountId -> "library_playlists_${accountId.canonical}" },
        fetcher = ::fetchUserPlaylists,
        merge = { old, new -> mergeOrderedIfEqual(old, new) { it.id.canonical } },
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

    private val albumsStore = KeyedStore(
        serializer = ListSerializer(UnifiedCollectedAlbum.serializer()),
        diskKey = { accountId -> "library_albums_${accountId.canonical}" },
        fetcher = ::fetchCollectedAlbums,
        merge = { old, new -> mergeOrderedIfEqual(old, new) { it.id.canonical } },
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

    private val artistsStore = KeyedStore(
        serializer = ListSerializer(UnifiedArtist.serializer()),
        diskKey = { accountId -> "library_artists_${accountId.canonical}" },
        fetcher = ::fetchFavoriteArtists,
        merge = { old, new -> mergeOrderedIfEqual(old, new) { it.id?.canonical ?: it.name } },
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

    private val subcountStore = KeyedStore(
        serializer = UnifiedUserSubcount.serializer(),
        diskKey = { accountId -> "library_subcount_${accountId.canonical}" },
        fetcher = ::fetchUserSubcount,
        merge = { _, new -> new },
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

    fun observeUserPlaylists(accountId: AccountId): StateFlow<Snapshot<List<UnifiedUserPlaylist>>> =
        playlistsStore.observe(accountId)

    fun observeCollectedAlbums(accountId: AccountId): StateFlow<Snapshot<List<UnifiedCollectedAlbum>>> =
        albumsStore.observe(accountId)

    fun observeFavoriteArtists(accountId: AccountId): StateFlow<Snapshot<List<UnifiedArtist>>> =
        artistsStore.observe(accountId)

    fun observeUserSubcount(accountId: AccountId): StateFlow<Snapshot<UnifiedUserSubcount>> =
        subcountStore.observe(accountId)

    suspend fun refreshUserPlaylists(accountId: AccountId, force: Boolean = false): Result<List<UnifiedUserPlaylist>> =
        playlistsStore.refresh(accountId, force = force)

    suspend fun refreshCollectedAlbums(accountId: AccountId, force: Boolean = false): Result<List<UnifiedCollectedAlbum>> =
        albumsStore.refresh(accountId, force = force)

    suspend fun refreshFavoriteArtists(accountId: AccountId, force: Boolean = false): Result<List<UnifiedArtist>> =
        artistsStore.refresh(accountId, force = force)

    suspend fun refreshUserSubcount(accountId: AccountId, force: Boolean = false): Result<UnifiedUserSubcount> =
        subcountStore.refresh(accountId, force = force)

    suspend fun refreshAll(accountId: AccountId, force: Boolean = false) {
        coroutineScope {
            launch { playlistsStore.refresh(accountId, force = force) }
            launch { artistsStore.refresh(accountId, force = force) }
            if (accountId.platform == MusicPlatform.NETEASE) {
                launch { albumsStore.refresh(accountId, force = force) }
                launch { subcountStore.refresh(accountId, force = force) }
            }
        }
    }

    fun markPlaylistsDirty(accountId: AccountId) = playlistsStore.markDirty(accountId)

    fun markPlaylistsDirtyIfClean(accountId: AccountId) = playlistsStore.markDirtyIfClean(accountId)

    fun markAlbumsDirty(accountId: AccountId) = albumsStore.markDirty(accountId)

    fun markArtistsDirty(accountId: AccountId) = artistsStore.markDirty(accountId)

    fun markSubcountDirty(accountId: AccountId) = subcountStore.markDirty(accountId)

    fun markSubcountDirtyIfClean(accountId: AccountId) = subcountStore.markDirtyIfClean(accountId)

    fun getCachedPlaylists(accountId: AccountId): List<UnifiedUserPlaylist>? = playlistsStore.getCached(accountId)

    fun containsCachedPlaylist(accountId: AccountId, playlistId: PlaylistId): Boolean =
        playlistsStore.getCached(accountId)?.any { matchesPlaylistId(it, playlistId) } == true

    private fun updateSubcountOrMarkDirty(
        accountId: AccountId,
        transform: (UnifiedUserSubcount) -> UnifiedUserSubcount
    ) {
        if (subcountStore.getCached(accountId) != null) {
            subcountStore.updateIfPresent(accountId, transform)
        } else {
            subcountStore.markDirty(accountId)
        }
    }

    private fun kugouCollectionToken(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return trimmed.removePrefix("collection:").removePrefix("collection_").takeIf { it.isNotEmpty() }
    }

    // 酷狗公开歌单使用 collection_3_<uid>_<listid>_0 或 collection:<gid>，库列表缓存的主键为 listId、gid 存在 globalCollectionId
    private fun matchesPlaylistId(item: UnifiedUserPlaylist, target: PlaylistId): Boolean {
        if (item.id == target) return true
        if (item.id.platform != MusicPlatform.KUGOU || target.platform != MusicPlatform.KUGOU) return false
        val targetRaw = target.rawId
        val itemGid = item.globalCollectionId
        if (!itemGid.isNullOrBlank() && itemGid == targetRaw) return true
        val targetIsCollection = targetRaw.startsWith("collection_") || targetRaw.startsWith("collection:")
        val itemIsCollection = !itemGid.isNullOrBlank() ||
            item.id.rawId.startsWith("collection_") ||
            item.id.rawId.startsWith("collection:")
        if (!targetIsCollection || !itemIsCollection) return false
        val targetToken = kugouCollectionToken(targetRaw) ?: return false
        val itemToken = kugouCollectionToken(itemGid) ?: kugouCollectionToken(item.id.rawId) ?: return false
        return targetToken == itemToken
    }

    suspend fun deletePlaylist(
        accountId: AccountId,
        playlistId: PlaylistId,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        var removedItem: UnifiedUserPlaylist? = null
        val result = playlistsStore.mutateOrMarkDirty(
            key = accountId,
            transform = { list ->
                val target = list.firstOrNull { matchesPlaylistId(it, playlistId) }
                removedItem = target
                if (target != null) {
                    list.filterNot { matchesPlaylistId(it, playlistId) }
                } else {
                    list
                }
            },
            remoteCall = remoteCall
        )
        if (result.isSuccess) {
            val removed = removedItem
            if (removed != null) {
                updateSubcountOrMarkDirty(accountId) { count ->
                    if (removed.isCollected) {
                        count.copy(subPlaylistCount = (count.subPlaylistCount - 1).coerceAtLeast(0))
                    } else {
                        count.copy(createdPlaylistCount = (count.createdPlaylistCount - 1).coerceAtLeast(0))
                    }
                }
            } else if (playlistsStore.getCached(accountId) == null) {
                subcountStore.markDirty(accountId)
            }
        }
        return result
    }

    suspend fun setPlaylistSubscribed(
        accountId: AccountId,
        playlistId: PlaylistId,
        subscribe: Boolean,
        optimisticItem: UnifiedUserPlaylist? = null,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        if (!subscribe) {
            var removed = false
            val result = playlistsStore.mutateOrMarkDirty(
                key = accountId,
                transform = { list ->
                    val next = list.filterNot { matchesPlaylistId(it, playlistId) }
                    removed = next.size != list.size
                    next
                },
                remoteCall = remoteCall
            )
            if (result.isSuccess) {
                if (removed) {
                    updateSubcountOrMarkDirty(accountId) { count ->
                        count.copy(subPlaylistCount = (count.subPlaylistCount - 1).coerceAtLeast(0))
                    }
                } else if (playlistsStore.getCached(accountId) == null) {
                    subcountStore.markDirty(accountId)
                }
            }
            return result
        }
        if (optimisticItem != null) {
            val itemToInsert = if (optimisticItem.updateTimeMs > 0L) {
                optimisticItem
            } else {
                optimisticItem.copy(updateTimeMs = nowMs())
            }
            var inserted = false
            val result = playlistsStore.mutateOrMarkDirty(
                key = accountId,
                transform = { list ->
                    if (list.any { matchesPlaylistId(it, playlistId) }) {
                        inserted = false
                        list
                    } else {
                        inserted = true
                        val firstCollectedIndex = list.indexOfFirst { it.isCollected }
                        val insertIndex = if (firstCollectedIndex >= 0) firstCollectedIndex else list.size
                        list.toMutableList().apply { add(insertIndex, itemToInsert) }
                    }
                },
                remoteCall = remoteCall
            )
            if (result.isSuccess) {
                if (inserted) {
                    updateSubcountOrMarkDirty(accountId) { count ->
                        count.copy(subPlaylistCount = count.subPlaylistCount + 1)
                    }
                } else if (playlistsStore.getCached(accountId) == null) {
                    subcountStore.markDirty(accountId)
                }
            }
            return result
        }
        val result = remoteCall()
        if (result.isSuccess) {
            playlistsStore.markDirty(accountId)
            subcountStore.markDirty(accountId)
        }
        return result
    }

    suspend fun setAlbumSubscribed(
        accountId: AccountId,
        albumId: AlbumId,
        subscribe: Boolean,
        optimisticItem: UnifiedCollectedAlbum? = null,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        if (!subscribe) {
            return albumsStore.mutateOrMarkDirty(
                key = accountId,
                transform = { list -> list.filterNot { it.id == albumId } },
                remoteCall = remoteCall
            )
        }
        if (optimisticItem != null) {
            val itemToInsert = if (optimisticItem.subTimeMs > 0L) {
                optimisticItem
            } else {
                optimisticItem.copy(subTimeMs = nowMs())
            }
            return albumsStore.mutateOrMarkDirty(
                key = accountId,
                transform = { list ->
                    if (list.any { it.id == albumId }) list else listOf(itemToInsert) + list
                },
                remoteCall = remoteCall
            )
        }
        val result = remoteCall()
        if (result.isSuccess) {
            albumsStore.markDirty(accountId)
        }
        return result
    }

    suspend fun setArtistFollowed(
        accountId: AccountId,
        artistId: ArtistId,
        follow: Boolean,
        optimisticItem: UnifiedArtist? = null,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        if (!follow) {
            var removed = false
            val result = artistsStore.mutateOrMarkDirty(
                key = accountId,
                transform = { list ->
                    val next = list.filterNot { it.id == artistId }
                    removed = next.size != list.size
                    next
                },
                remoteCall = remoteCall
            )
            if (result.isSuccess) {
                if (removed) {
                    updateSubcountOrMarkDirty(accountId) { count ->
                        count.copy(artistCount = (count.artistCount - 1).coerceAtLeast(0))
                    }
                } else if (artistsStore.getCached(accountId) == null) {
                    subcountStore.markDirty(accountId)
                }
            }
            return result
        }
        if (optimisticItem != null) {
            var inserted = false
            val result = artistsStore.mutateOrMarkDirty(
                key = accountId,
                transform = { list ->
                    if (list.any { it.id == artistId }) {
                        inserted = false
                        list
                    } else {
                        inserted = true
                        listOf(optimisticItem) + list
                    }
                },
                remoteCall = remoteCall
            )
            if (result.isSuccess) {
                if (inserted) {
                    updateSubcountOrMarkDirty(accountId) { count ->
                        count.copy(artistCount = count.artistCount + 1)
                    }
                } else if (artistsStore.getCached(accountId) == null) {
                    subcountStore.markDirty(accountId)
                }
            }
            return result
        }
        val result = remoteCall()
        if (result.isSuccess) {
            artistsStore.markDirty(accountId)
            subcountStore.markDirty(accountId)
        }
        return result
    }

    suspend fun setPlaylistTop(
        accountId: AccountId,
        playlistId: PlaylistId,
        top: Boolean,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> = playlistsStore.mutateOrMarkDirty(
        key = accountId,
        transform = { list ->
            list.map { item -> if (matchesPlaylistId(item, playlistId)) item.copy(isTop = top) else item }
        },
        remoteCall = remoteCall
    )

    suspend fun updatePlaylistOrder(
        accountId: AccountId,
        orderedIds: List<PlaylistId>,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        val rankById = orderedIds.mapIndexed { idx, pid -> pid to idx }.toMap()
        return playlistsStore.mutateOrMarkDirty(
            key = accountId,
            transform = { list ->
                list.sortedWith(compareBy { rankById[it.id] ?: Int.MAX_VALUE })
            },
            remoteCall = remoteCall
        )
    }

    fun onPlaylistCreated(accountId: AccountId, playlist: UnifiedUserPlaylist) {
        val cached = playlistsStore.getCached(accountId)
        if (cached != null) {
            val itemToInsert = if (playlist.updateTimeMs > 0L) {
                playlist
            } else {
                playlist.copy(updateTimeMs = nowMs())
            }
            var inserted = false
            playlistsStore.updateIfPresent(accountId) { list ->
                if (list.any { matchesPlaylistId(it, itemToInsert.id) }) {
                    list
                } else {
                    inserted = true
                    val likedIndex = list.indexOfFirst { it.isLikedPlaylist }
                    if (likedIndex >= 0) {
                        list.toMutableList().apply { add(likedIndex + 1, itemToInsert) }
                    } else {
                        listOf(itemToInsert) + list
                    }
                }
            }
            if (inserted) {
                updateSubcountOrMarkDirty(accountId) { count ->
                    count.copy(createdPlaylistCount = count.createdPlaylistCount + 1)
                }
            }
        } else {
            playlistsStore.markDirty(accountId)
            subcountStore.markDirty(accountId)
        }
    }

    fun updatePlaylistMetadataIfPresent(
        playlistId: PlaylistId,
        name: String? = null,
        coverUrl: String? = null,
        hasCustomCover: Boolean? = null
    ) {
        val keys = playlistsStore.findCachedKeys { _, list -> list.any { matchesPlaylistId(it, playlistId) } }
        for (key in keys) {
            playlistsStore.updateIfPresent(key) { list ->
                list.map { item ->
                    if (matchesPlaylistId(item, playlistId)) {
                        item.copy(
                            name = name ?: item.name,
                            coverUrl = coverUrl ?: item.coverUrl,
                            hasCustomCover = hasCustomCover ?: item.hasCustomCover
                        )
                    } else {
                        item
                    }
                }
            }
        }
    }

    // 歌单内容增删后联动更新库列表里的歌曲数与封面
    fun onPlaylistTracksChanged(
        playlistId: PlaylistId,
        exactTrackCount: Int? = null,
        trackCountDelta: Int? = null,
        topCoverUrl: String? = null
    ) {
        val keys = playlistsStore.findCachedKeys { _, list -> list.any { matchesPlaylistId(it, playlistId) } }
        if (keys.isEmpty()) return
        val now = nowMs()
        for (key in keys) {
            playlistsStore.updateIfPresent(key) { list ->
                list.map { item ->
                    if (matchesPlaylistId(item, playlistId)) {
                        val nextCount = exactTrackCount
                            ?: (item.trackCount + (trackCountDelta ?: 0)).coerceAtLeast(0)
                        val nextCover = if (!item.hasCustomCover && !topCoverUrl.isNullOrBlank()) {
                            topCoverUrl
                        } else {
                            item.coverUrl
                        }
                        item.copy(
                            trackCount = nextCount,
                            coverUrl = nextCover,
                            updateTimeMs = maxOf(item.updateTimeMs, now),
                            trackUpdateTimeMs = maxOf(item.trackUpdateTimeMs, now)
                        )
                    } else {
                        item
                    }
                }
            }
        }
    }

    fun onPlaylistMarkedDirty(playlistId: PlaylistId) {
        val keys = playlistsStore.findCachedKeys { _, list -> list.any { matchesPlaylistId(it, playlistId) } }
        keys.forEach { key ->
            playlistsStore.markDirty(key)
            subcountStore.markDirty(key)
        }
    }

    // 红心变更时同步「我喜欢的音乐」歌曲数与封面
    fun onNeteaseSongLikeChanged(
        uid: Long,
        likedPlaylistId: Long? = null,
        like: Boolean,
        exactTrackCount: Int? = null,
        topCoverUrl: String? = null
    ) {
        val accountId = AccountId.netease(uid)
        val cached = playlistsStore.getCached(accountId)
        if (cached == null) {
            playlistsStore.markDirty(accountId)
            return
        }
        val target = cached.firstOrNull { item ->
            (likedPlaylistId != null && item.id == PlaylistId.netease(likedPlaylistId)) ||
                (item.isLikedPlaylist && !item.isCollected)
        }
        if (target == null) {
            playlistsStore.markDirty(accountId)
            return
        }
        val delta = if (like) 1 else -1
        onPlaylistTracksChanged(
            playlistId = target.id,
            exactTrackCount = exactTrackCount,
            trackCountDelta = delta,
            topCoverUrl = topCoverUrl
        )
        if (!like && topCoverUrl.isNullOrBlank()) {
            playlistsStore.markDirty(accountId)
        }
    }

    fun onKugouSongLikeChanged(likedPlaylistId: PlaylistId?) {
        val keys = if (likedPlaylistId != null) {
            playlistsStore.findCachedKeys { _, list -> list.any { it.id == likedPlaylistId } }
        } else {
            emptyList()
        }
        if (keys.isNotEmpty()) {
            keys.forEach { playlistsStore.markDirty(it) }
            return
        }
        scope.launch {
            val kugouAcc = userPreferences?.activeAccountOf(MusicPlatform.KUGOU)?.first()
            if (kugouAcc != null) {
                playlistsStore.markDirty(kugouAcc.accountId)
            }
        }
    }

    private suspend fun fetchUserPlaylists(accountId: AccountId): Result<List<UnifiedUserPlaylist>> {
        if (accountId.platform != MusicPlatform.NETEASE) {
            val router = platformLibraryRouter
                ?: return Result.failure(IllegalStateException("曲库服务不可用"))
            return router.getUserPlaylists(accountId).first()
        }
        val uid = accountId.neteaseIdOrNull()
            ?: return Result.failure(IllegalArgumentException("无效网易云账号 ID: ${accountId.canonical}"))
        return userPlaylistRepository.getUserPlaylists(uid).first().map { list ->
            list.map { item ->
                UnifiedUserPlaylist(
                    id = PlaylistId.netease(item.id),
                    name = item.name,
                    coverUrl = item.coverImgUrl,
                    playCount = item.playCount,
                    trackCount = item.trackCount,
                    ownerId = item.userId.takeIf { it > 0L }?.let { AccountId.netease(it) },
                    creator = item.creator?.toUnified(MusicPlatform.NETEASE),
                    updateTimeMs = item.updateTime,
                    isTop = item.top,
                    isLikedPlaylist = item.isLikedPlaylist,
                    isCollected = item.userId > 0L && item.userId != uid,
                    trackUpdateTimeMs = item.trackUpdateTime
                )
            }
        }
    }

    private suspend fun fetchCollectedAlbums(accountId: AccountId): Result<List<UnifiedCollectedAlbum>> {
        if (accountId.platform != MusicPlatform.NETEASE) {
            val router = platformLibraryRouter ?: return Result.success(emptyList())
            return router.getCollectedAlbums(accountId.platform).first()
        }
        return libraryRepository.getCollectedAlbums().first().map { list ->
            list.map { item ->
                UnifiedCollectedAlbum(
                    id = AlbumId.netease(item.id),
                    name = item.name,
                    coverUrl = item.picUrl,
                    artists = item.artists.map { it.toUnified(MusicPlatform.NETEASE) },
                    size = item.size,
                    subTimeMs = item.subTime
                )
            }
        }
    }

    private suspend fun fetchFavoriteArtists(accountId: AccountId): Result<List<UnifiedArtist>> {
        if (accountId.platform != MusicPlatform.NETEASE) {
            val router = platformLibraryRouter
                ?: return Result.failure(IllegalStateException("曲库服务不可用"))
            return router.getFavoriteArtists(accountId.platform).first()
        }
        return userArtistRepository.getFavoriteArtists().first().map { list ->
            list.map { artist ->
                UnifiedArtist(
                    id = if (artist.id > 0L) ArtistId.netease(artist.id) else null,
                    name = artist.name,
                    avatarUrl = artist.avatarUrl,
                    picUrl = artist.avatarUrl
                )
            }
        }
    }

    private suspend fun fetchUserSubcount(accountId: AccountId): Result<UnifiedUserSubcount> {
        if (accountId.platform != MusicPlatform.NETEASE) {
            val router = platformLibraryRouter ?: return Result.success(UnifiedUserSubcount())
            return router.getUserSubcount(accountId.platform).first()
        }
        return libraryRepository.getUserSubcount().first().map { resp ->
            UnifiedUserSubcount(
                artistCount = resp.artistCount,
                createdPlaylistCount = resp.createdPlaylistCount,
                subPlaylistCount = resp.subPlaylistCount,
                mvCount = resp.mvCount
            )
        }
    }
}
