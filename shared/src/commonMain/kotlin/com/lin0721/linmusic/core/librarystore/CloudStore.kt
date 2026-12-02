package com.lin0721.linmusic.core.librarystore

import com.lin0721.linmusic.core.cache.MetadataCache
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.network.OnlineStateProvider
import com.lin0721.linmusic.core.platform.repository.PlatformCloudRouter
import com.lin0721.linmusic.core.platform.repository.UnifiedCloudQuota
import com.lin0721.linmusic.core.platform.repository.UnifiedCloudTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.cloud.data.CloudRepository
import com.lin0721.linmusic.feature.cloud.domain.CloudQuota
import com.lin0721.linmusic.feature.cloud.domain.CloudSong
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable

private const val DEFAULT_CLOUD_PAGE_SIZE = 30

@Serializable
data class CloudStoreKey(
    val platform: MusicPlatform,
    val accountKey: String
) {
    val diskSuffix: String
        get() = "${platform.key}_${accountKey.ifBlank { "anon" }}"
}

@Serializable
data class CloudContent(
    val platform: MusicPlatform,
    val neteaseSongs: List<CloudSong> = emptyList(),
    val neteaseQuota: CloudQuota? = null,
    val kugouTracks: List<UnifiedCloudTrack> = emptyList(),
    val kugouQuota: UnifiedCloudQuota? = null,
    val page: Int = 1,
    val hasMore: Boolean = false
)

// 增量合并云盘列表：第一页按 ID 保持旧对象引用；若旧缓存已翻更多页则保留后续未重复项
internal fun mergeCloudContent(old: CloudContent, new: CloudContent): CloudContent {
    if (new.platform == MusicPlatform.NETEASE) {
        val mergedHead = mergeOrderedByKey(old.neteaseSongs, new.neteaseSongs) { it.songId }
        val mergedSongs = if (new.hasMore && old.neteaseSongs.size > new.neteaseSongs.size) {
            val headIds = mergedHead.mapTo(HashSet()) { it.songId }
            mergedHead + old.neteaseSongs.filter { it.songId !in headIds }
        } else {
            mergedHead
        }
        val mergedHasMore = if (new.hasMore && old.neteaseSongs.size > new.neteaseSongs.size) {
            old.hasMore
        } else {
            new.hasMore
        }
        return new.copy(
            neteaseSongs = mergedSongs,
            hasMore = mergedHasMore
        )
    }

    val mergedHead = mergeOrderedByKey(old.kugouTracks, new.kugouTracks) { it.deleteKey }
    val mergedTracks = if (new.hasMore && old.kugouTracks.size > new.kugouTracks.size) {
        val headKeys = mergedHead.mapTo(HashSet()) { it.deleteKey }
        mergedHead + old.kugouTracks.filter { it.deleteKey !in headKeys }
    } else {
        mergedHead
    }
    val mergedPage = if (new.hasMore && old.page > new.page) old.page else new.page
    val mergedHasMore = if (new.hasMore && old.kugouTracks.size > new.kugouTracks.size) {
        old.hasMore
    } else {
        new.hasMore
    }
    return new.copy(
        kugouTracks = mergedTracks,
        page = mergedPage,
        hasMore = mergedHasMore
    )
}

// 跨平台云盘单一数据源 Store（支持网易云盘与酷狗云盘）
class CloudStore(
    private val cloudRepository: CloudRepository? = null,
    private val platformCloudRouter: PlatformCloudRouter? = null,
    private val pageSize: Int = DEFAULT_CLOUD_PAGE_SIZE,
    metadataCache: MetadataCache? = null,
    onlineState: OnlineStateProvider? = null,
    ttlMs: Long = LibraryStoreDefaults.LIBRARY_LIST_TTL_MS,
    maxMemoryEntries: Int = 8,
    diskWriteDebounceMs: Long = LibraryStoreDefaults.DEFAULT_DISK_WRITE_DEBOUNCE_MS,
    nowMs: () -> Long = { System.currentTimeMillis() },
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    coordinator: LibraryStoreCoordinator? = null
) {
    private val store = KeyedStore(
        serializer = CloudContent.serializer(),
        diskKey = { key -> "cloud_${key.diskSuffix}" },
        fetcher = ::fetchCloud,
        merge = ::mergeCloudContent,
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

    fun observe(key: CloudStoreKey): StateFlow<Snapshot<CloudContent>> = store.observe(key)

    suspend fun refresh(key: CloudStoreKey, force: Boolean = false): Result<CloudContent> =
        store.refresh(key, force = force)

    fun markDirty(key: CloudStoreKey) {
        store.markDirty(key)
    }

    fun markNeteaseDirty(accountKey: String) {
        if (accountKey.isBlank()) return
        store.markDirty(CloudStoreKey(MusicPlatform.NETEASE, accountKey))
    }

    fun markAllNeteaseDirty() {
        store.findCachedKeys { key, _ -> key.platform == MusicPlatform.NETEASE }
            .forEach { store.markDirty(it) }
    }

    // 乐观删除网易云盘歌曲，失败自动回滚
    suspend fun deleteNeteaseSongs(
        accountKey: String,
        songs: List<CloudSong>,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        if (songs.isEmpty()) return Result.success(Unit)
        val key = CloudStoreKey(MusicPlatform.NETEASE, accountKey)
        val removeIds = songs.mapTo(HashSet()) { it.songId }
        val removedBytes = songs.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
        return store.mutateOrMarkDirty(
            key = key,
            transform = { content ->
                val remaining = content.neteaseSongs.filterNot { it.songId in removeIds }
                val updatedQuota = content.neteaseQuota?.let { quota ->
                    quota.copy(
                        usedBytes = (quota.usedBytes - removedBytes).coerceAtLeast(0L),
                        totalCount = (quota.totalCount - songs.size).coerceAtLeast(remaining.size)
                    )
                }
                content.copy(
                    neteaseSongs = remaining,
                    neteaseQuota = updatedQuota
                )
            },
            remoteCall = remoteCall
        )
    }

    // 乐观删除酷狗云盘歌曲，失败自动回滚
    suspend fun deleteKugouTracks(
        accountKey: String,
        tracks: List<UnifiedCloudTrack>,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        if (tracks.isEmpty()) return Result.success(Unit)
        val key = CloudStoreKey(MusicPlatform.KUGOU, accountKey)
        val deleteKeys = tracks.mapTo(HashSet()) { it.deleteKey }
        val canonicalIds = tracks.mapTo(HashSet()) { it.track.id.canonical }
        val removedBytes = tracks.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
        return store.mutateOrMarkDirty(
            key = key,
            transform = { content ->
                val remaining = content.kugouTracks.filter {
                    it.deleteKey !in deleteKeys && it.track.id.canonical !in canonicalIds
                }
                val updatedQuota = content.kugouQuota?.let { quota ->
                    quota.copy(
                        usedBytes = (quota.usedBytes - removedBytes).coerceAtLeast(0L),
                        totalCount = (quota.totalCount - tracks.size).coerceAtLeast(remaining.size)
                    )
                }
                content.copy(
                    kugouTracks = remaining,
                    kugouQuota = updatedQuota
                )
            },
            remoteCall = remoteCall
        )
    }

    fun appendNeteasePage(
        accountKey: String,
        newSongs: List<CloudSong>,
        quota: CloudQuota,
        hasMore: Boolean
    ) {
        val key = CloudStoreKey(MusicPlatform.NETEASE, accountKey)
        store.updateIfPresent(key) { content ->
            val existingIds = content.neteaseSongs.mapTo(HashSet()) { it.songId }
            val merged = content.neteaseSongs + newSongs.filter { it.songId !in existingIds }
            content.copy(
                neteaseSongs = merged,
                neteaseQuota = quota,
                hasMore = hasMore
            )
        }
    }

    fun appendKugouPage(
        accountKey: String,
        newTracks: List<UnifiedCloudTrack>,
        quota: UnifiedCloudQuota,
        page: Int,
        hasMore: Boolean
    ) {
        val key = CloudStoreKey(MusicPlatform.KUGOU, accountKey)
        store.updateIfPresent(key) { content ->
            val existingKeys = content.kugouTracks.mapTo(HashSet()) { it.track.id.canonical }
            val merged = content.kugouTracks + newTracks.filter { it.track.id.canonical !in existingKeys }
            content.copy(
                kugouTracks = merged,
                kugouQuota = quota,
                page = page,
                hasMore = hasMore
            )
        }
    }

    fun updateNeteaseSongAfterMatch(
        accountKey: String,
        song: CloudSong,
        target: Track
    ) {
        val key = CloudStoreKey(MusicPlatform.NETEASE, accountKey)
        store.updateIfPresent(key) { content ->
            content.copy(
                neteaseSongs = content.neteaseSongs.map {
                    if (it.songId != song.songId) {
                        it
                    } else {
                        it.copy(
                            name = target.name,
                            artist = target.ar.joinToString(" / ") { artist -> artist.name },
                            album = target.al.name.ifBlank { it.album },
                            coverUrl = target.al.picUrl.ifBlank { null },
                            durationMs = if (target.dt > 0) target.dt else it.durationMs,
                            isUnmatched = false,
                            playSongId = target.id
                        )
                    }
                }
            )
        }
    }

    private suspend fun fetchCloud(key: CloudStoreKey): Result<CloudContent> = when (key.platform) {
        MusicPlatform.NETEASE -> {
            val repo = cloudRepository
                ?: return Result.failure(IllegalStateException("网易云盘仓储未注入"))
            repo.getCloudSongs(limit = pageSize, offset = 0).first().map { page ->
                CloudContent(
                    platform = MusicPlatform.NETEASE,
                    neteaseSongs = page.songs,
                    neteaseQuota = page.quota,
                    page = 1,
                    hasMore = page.hasMore
                )
            }
        }
        MusicPlatform.KUGOU -> {
            val router = platformCloudRouter
                ?: return Result.failure(IllegalStateException("酷狗云盘路由未注入"))
            router.getCloudTracks(MusicPlatform.KUGOU, page = 1, pageSize = pageSize).first().map { page ->
                CloudContent(
                    platform = page.platform,
                    kugouTracks = page.tracks,
                    kugouQuota = page.quota,
                    page = page.page,
                    hasMore = page.hasMore
                )
            }
        }
        else -> Result.failure(UnsupportedOperationException("不支持的云盘平台: ${key.platform.key}"))
    }
}
