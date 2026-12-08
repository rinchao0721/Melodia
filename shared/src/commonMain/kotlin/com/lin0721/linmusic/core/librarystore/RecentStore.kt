package com.lin0721.linmusic.core.librarystore

import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.cache.MetadataCache
import com.lin0721.linmusic.core.kugou.runCatchingCancellable
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.model.isLikedSongsPlaylist
import com.lin0721.linmusic.core.network.OnlineStateProvider
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRepository
import com.lin0721.linmusic.core.platform.toDeterministicLegacyId
import com.lin0721.linmusic.core.platform.toDisplayTrack
import com.lin0721.linmusic.core.player.LocalRecentPlaylist
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.PlaybackPreferences
import com.lin0721.linmusic.core.playlistexternal.PlaylistCoverResolver
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalTrackStore
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepository
import com.lin0721.linmusic.feature.recent.data.RecentRepository
import com.lin0721.linmusic.feature.recent.domain.RecentAlbum
import com.lin0721.linmusic.feature.recent.domain.RecentPlaylist
import com.lin0721.linmusic.feature.recent.domain.RecentSong
import com.lin0721.linmusic.feature.recent.domain.formatClockTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable

private const val TAG = "RecentStore"
private const val MAX_RECENT_ITEMS = 100

@Serializable
data class RecentStoreKey(
    val platform: MusicPlatform,
    val accountKey: String
) {
    val diskSuffix: String
        get() = "${platform.key}_${accountKey.ifBlank { "anon" }}"
}

@Serializable
data class RecentContent(
    val platform: MusicPlatform,
    val songs: List<RecentSong> = emptyList(),
    val playlists: List<RecentPlaylist> = emptyList(),
    val albums: List<RecentAlbum> = emptyList()
)

// 按曲目/歌单/专辑 ID 增量合并，未变项保留原对象引用，时间或封面等有更新时采用新对象
internal fun mergeRecentContent(old: RecentContent, new: RecentContent): RecentContent =
    new.copy(
        songs = mergeOrderedIfEqual(old.songs, new.songs) { it.track.id },
        playlists = mergeOrderedIfEqual(old.playlists, new.playlists) { it.id },
        albums = mergeOrderedIfEqual(old.albums, new.albums) { it.id }
    )

// 最近播放单一数据源 Store（歌曲、歌单、专辑统一缓存与同步）
class RecentStore(
    private val recentRepository: RecentRepository,
    private val userPreferences: UserPreferences? = null,
    private val playbackPreferences: PlaybackPreferences? = null,
    private val platformLibraryRepository: PlatformLibraryRepository? = null,
    private val externalStore: PlaylistExternalTrackStore? = null,
    private val userPlaylistRepository: UserPlaylistRepository? = null,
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
        serializer = RecentContent.serializer(),
        diskKey = { key -> "recent_${key.diskSuffix}" },
        fetcher = ::fetchRecent,
        merge = ::mergeRecentContent,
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

    fun observe(key: RecentStoreKey): StateFlow<Snapshot<RecentContent>> = store.observe(key)

    suspend fun refresh(key: RecentStoreKey, force: Boolean = false): Result<RecentContent> =
        store.refresh(key, force = force)

    fun markDirty(key: RecentStoreKey) {
        store.markDirty(key)
    }

    // 每首歌开播都会触发，只标过期不立即请求，避免常驻订阅的首页跟着每首歌重拉
    fun markPlatformStale(platform: MusicPlatform, accountKey: String? = null) {
        if (!accountKey.isNullOrBlank()) {
            store.markStale(RecentStoreKey(platform, accountKey))
            return
        }
        store.findCachedKeys { key, _ -> key.platform == platform }
            .forEach { store.markStale(it) }
    }

    // 播放歌单或专辑写入本地记录后，将最新项插到内存缓存最前并去重
    fun prependLocalPlaylist(
        platform: MusicPlatform,
        accountKey: String?,
        playlist: RecentPlaylist? = null,
        album: RecentAlbum? = null
    ) {
        val targets = if (!accountKey.isNullOrBlank()) {
            listOf(RecentStoreKey(platform, accountKey))
        } else {
            store.findCachedKeys { key, _ -> key.platform == platform }
        }
        targets.forEach { key ->
            store.updateIfPresent(key) { content ->
                val updatedPlaylists = if (playlist != null) {
                    (listOf(playlist) + content.playlists.filterNot { it.id == playlist.id })
                        .take(MAX_RECENT_ITEMS)
                } else {
                    content.playlists
                }
                val updatedAlbums = if (album != null) {
                    (listOf(album) + content.albums.filterNot { it.id == album.id })
                        .take(MAX_RECENT_ITEMS)
                } else {
                    content.albums
                }
                content.copy(playlists = updatedPlaylists, albums = updatedAlbums)
            }
        }
    }

    private suspend fun fetchRecent(key: RecentStoreKey): Result<RecentContent> = coroutineScope {
        if (key.platform == MusicPlatform.LOCAL) {
            return@coroutineScope Result.success(RecentContent(platform = MusicPlatform.LOCAL))
        }
        val isKugou = key.platform == MusicPlatform.KUGOU
        val kugouAccount = if (isKugou) {
            key.accountKey.takeIf { it.isNotBlank() }?.let { AccountId.parse(it) }
                ?: runCatchingCancellable {
                    userPreferences?.activeAccountOf(MusicPlatform.KUGOU)?.first()?.accountId
                }.getOrNull()
        } else {
            null
        }

        val songsDeferred = async {
            if (isKugou) fetch("酷狗听歌历史") { kugouSongs(kugouAccount) }
            else fetch("最近播放歌曲") { recentRepository.getRecentSongs().first() }
        }
        val playlistsDeferred = async {
            if (isKugou) fetch("酷狗最近歌单") { kugouRecentPlaylists(kugouAccount) }
            else fetch("最近播放歌单") { neteaseRecentPlaylists() }
        }
        val albumsDeferred = async {
            if (isKugou) fetch("酷狗最近专辑") { kugouRecentAlbums(kugouAccount) }
            else fetch("最近播放专辑") { recentRepository.getRecentAlbums().first() }
        }

        val songs = songsDeferred.await()
        val playlists = playlistsDeferred.await()
        val albums = albumsDeferred.await()

        // 三类全军覆没才算失败；只挂一两类时仍把拿到的展示出来
        if (songs.isFailure && playlists.isFailure && albums.isFailure) {
            val cause = songs.exceptionOrNull()
                ?: playlists.exceptionOrNull()
                ?: albums.exceptionOrNull()
                ?: Exception("加载失败")
            return@coroutineScope Result.failure(cause)
        }

        Result.success(
            RecentContent(
                platform = key.platform,
                songs = songs.getOrDefault(emptyList()),
                playlists = playlists.getOrDefault(emptyList()),
                albums = albums.getOrDefault(emptyList())
            )
        )
    }

    private suspend fun kugouSongs(account: AccountId?): Result<List<RecentSong>> {
        val repo = platformLibraryRepository
        if (account == null || repo == null) return Result.success(emptyList())
        return repo.getUserRecord(account, 0).first().map { records ->
            records.map { record ->
                RecentSong(
                    track = record.track.toDisplayTrack(),
                    playTime = 0L,
                    playedAtText = "",
                    unified = record.track
                )
            }.distinctBy { it.track.id }
        }
    }

    private suspend fun kugouLocalRecords(
        account: AccountId?,
        albums: Boolean
    ): List<LocalRecentPlaylist> {
        val prefs = playbackPreferences
        if (account == null || prefs == null) return emptyList()
        val accountKey = account.canonical
        return prefs.recentPlaylists.first()
            .filter { it.platform == MusicPlatform.KUGOU && it.accountKey == accountKey }
            .filter { (it.kind == PlaySource.Kind.ALBUM) == albums }
            .sortedByDescending { it.playTime }
    }

    private suspend fun neteaseRecentPlaylists(): Result<List<RecentPlaylist>> {
        val result = recentRepository.getRecentPlaylists().first()
        val store = externalStore ?: return result
        val list = result.getOrNull() ?: return result
        if (list.isEmpty()) return result

        val profile = runCatchingCancellable { userPreferences?.userProfile?.first() }.getOrNull()
        val userPlaylists = if (profile != null && userPlaylistRepository != null) {
            runCatchingCancellable {
                userPlaylistRepository.getUserPlaylists(profile.uid).first().getOrNull()
            }.getOrNull().orEmpty().associateBy { it.id }
        } else {
            emptyMap()
        }
        val legacyEntries = runCatchingCancellable { store.all.first() }.getOrNull().orEmpty()
        val unifiedEntries = runCatchingCancellable { store.allUnified.first() }.getOrNull().orEmpty()
        val coverMeta = runCatchingCancellable { store.allCoverMeta.first() }.getOrNull().orEmpty()

        return Result.success(
            list.map { playlist ->
                if (playlist.id <= 0L) return@map playlist
                val userPl = userPlaylists[playlist.id]
                val uid = profile?.uid
                val isOwnedByMe = userPl != null && uid != null &&
                    (userPl.userId == uid || userPl.creator?.userId == uid)
                val isLiked = if (userPl != null) {
                    isOwnedByMe && (userPl.isLikedPlaylist || isLikedSongsPlaylist(userPl.name, userPl.id, uid))
                } else {
                    userPlaylists.isEmpty() &&
                        uid != null &&
                        isLikedSongsPlaylist(playlist.name, playlist.id, uid) &&
                        (playlist.creatorName.isBlank() || playlist.creatorName == profile.nickname)
                }
                val remoteCover = userPl?.coverImgUrl?.takeIf { it.isNotBlank() } ?: playlist.coverUrl
                val pid = PlaylistId.netease(playlist.id)
                val candidates = PlaylistCoverResolver.collectNeteaseExternalCovers(
                    playlistId = playlist.id,
                    uid = profile?.uid,
                    isLikedPlaylist = isLiked,
                    legacyEntries = legacyEntries,
                    unifiedEntries = unifiedEntries
                )
                val resolved = PlaylistCoverResolver.resolveNeteaseListCover(
                    remoteCoverUrl = remoteCover,
                    remoteTrackCount = userPl?.trackCount ?: 1,
                    trackUpdateTime = userPl?.trackUpdateTime ?: 0L,
                    updateTime = userPl?.updateTime ?: 0L,
                    isLikedPlaylist = isLiked,
                    externalEntries = candidates,
                    cachedMeta = coverMeta[pid]
                )
                playlist.copy(coverUrl = resolved.coverUrl, overlayLikedHeart = resolved.overlayLikedHeart)
            }
        )
    }

    private suspend fun kugouRecentPlaylists(
        account: AccountId?
    ): Result<List<RecentPlaylist>> {
        val records = kugouLocalRecords(account, albums = false)
        if (records.isEmpty()) return Result.success(emptyList())
        val store = externalStore
        val kugouPlaylists = if (store != null && account != null && platformLibraryRepository != null) {
            runCatchingCancellable {
                platformLibraryRepository.getUserPlaylists(account).first().getOrNull()
            }.getOrNull().orEmpty().associateBy { it.id }
        } else {
            emptyMap()
        }
        val unifiedEntries = if (store != null) runCatchingCancellable { store.allUnified.first() }.getOrNull().orEmpty() else emptyMap()
        val coverMeta = if (store != null) runCatchingCancellable { store.allCoverMeta.first() }.getOrNull().orEmpty() else emptyMap()

        return Result.success(
            records.map { record ->
                val playlistId = PlaylistId.of(MusicPlatform.KUGOU, record.effectiveRawId)
                val resolved = if (store != null && record.kind == PlaySource.Kind.PLAYLIST) {
                    val kugouPl = kugouPlaylists[playlistId]
                    val remoteCover = if (kugouPl != null) kugouPl.coverUrl else record.coverUrl
                    PlaylistCoverResolver.resolveKugouListCover(
                        remoteCoverUrl = remoteCover,
                        hasCustomCover = kugouPl?.hasCustomCover ?: false,
                        remoteTrackCount = kugouPl?.trackCount ?: 1,
                        remoteTopTrackAt = kugouPl?.remoteTopTrackAt ?: 0L,
                        unifiedEntries = unifiedEntries[playlistId].orEmpty(),
                        cachedMeta = coverMeta[playlistId]
                    )
                } else {
                    null
                }
                RecentPlaylist(
                    id = playlistId.toDeterministicLegacyId(),
                    name = record.name,
                    coverUrl = resolved?.coverUrl ?: record.coverUrl,
                    creatorName = "",
                    playTime = record.playTime,
                    playedAtText = formatClockTime(record.playTime),
                    entityId = if (record.kind == PlaySource.Kind.RANK) record.effectiveRawId else playlistId.canonical,
                    overlayLikedHeart = resolved?.overlayLikedHeart ?: false
                )
            }
        )
    }

    private suspend fun kugouRecentAlbums(
        account: AccountId?
    ): Result<List<RecentAlbum>> = Result.success(
        kugouLocalRecords(account, albums = true).map { record ->
            val albumId = AlbumId.of(MusicPlatform.KUGOU, record.effectiveRawId)
            RecentAlbum(
                id = albumId.toDeterministicLegacyId(),
                name = record.name,
                coverUrl = record.coverUrl,
                artistName = "",
                playTime = record.playTime,
                playedAtText = formatClockTime(record.playTime),
                entityId = albumId.canonical
            )
        }
    )

    private suspend fun <T> fetch(label: String, block: suspend () -> Result<List<T>>): Result<List<T>> =
        try {
            block().onFailure { AppLogger.w(TAG, "$label 加载失败", it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            AppLogger.w(TAG, "$label 加载异常", e)
            Result.failure(e)
        }
}
