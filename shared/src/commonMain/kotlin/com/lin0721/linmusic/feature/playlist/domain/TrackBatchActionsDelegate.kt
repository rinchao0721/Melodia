package com.lin0721.linmusic.feature.playlist.domain

import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.download.SongDownloader
import com.lin0721.linmusic.core.download.toDownloadTrackInfo
import com.lin0721.linmusic.core.download.toToastMessage
import com.lin0721.linmusic.core.librarystore.LibraryListStore
import com.lin0721.linmusic.core.librarystore.PlaylistContentStore
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRouter
import com.lin0721.linmusic.core.platform.repository.PlatformPlaylistRouter
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.platform.toUnified
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.playlistexternal.PlaylistCoverMeta
import com.lin0721.linmusic.core.playlistexternal.PlaylistCoverResolver
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalEntry
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalTrackStore
import com.lin0721.linmusic.core.playlistexternal.PlaylistUnifiedEntry
import com.lin0721.linmusic.core.playlistexternal.toQueueItem
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationBus
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationEvent
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.core.userplaylist.UserPlaylist
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepository
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import kotlinx.coroutines.flow.first

// 歌曲多选后的批量操作：歌单页与歌手页共用，结果文案经 onToast 回给调用方。
// externals 为所选歌曲里的外部平台歌曲（按 Track.id 索引），它们只写本机存储，不调网易云接口
class TrackBatchActionsDelegate(
    private val playlistRepository: PlaylistRepository,
    private val playerManager: PlaybackController,
    private val songDownloadManager: SongDownloader,
    private val songLikeRepository: SongLikeRepository,
    private val createPlaylistAndAddSongUseCase: CreatePlaylistAndAddSongUseCase,
    private val userPlaylistRepository: UserPlaylistRepository,
    private val userPreferences: UserPreferences,
    private val resourceProvider: ResourceProvider,
    private val externalStore: PlaylistExternalTrackStore,
    private val platformPlaylistRouter: PlatformPlaylistRouter? = null,
    private val platformLibraryRouter: PlatformLibraryRouter? = null,
    private val settingsPreferences: SettingsPreferences? = null,
    private val playlistMutationBus: PlaylistMutationBus? = null,
    private val playlistContentStore: PlaylistContentStore? = null,
    private val libraryListStore: LibraryListStore? = null
) {

    private fun Track.toQueueItem(
        externals: Map<Long, ExternalTrack>,
        unifiedTracks: Map<Long, UnifiedTrack> = emptyMap()
    ): QueueItem = unifiedTracks[id]?.let(QueueItem::fromUnified)
        ?: externals[id]?.toQueueItem()
        ?: QueueItem(id, name, ar.joinToString("/") { it.name }, al.picUrl)

    private fun Track.resolveUnified(
        externals: Map<Long, ExternalTrack>,
        unifiedTracks: Map<Long, UnifiedTrack>
    ): UnifiedTrack = unifiedTracks[id] ?: externals[id]?.toUnified() ?: toUnified()

    // 不可播放的歌曲不入队；全部不可播放时不做任何操作
    suspend fun playNext(
        tracks: List<Track>,
        unplayableIds: Set<Long>,
        externals: Map<Long, ExternalTrack> = emptyMap(),
        unifiedTracks: Map<Long, UnifiedTrack> = emptyMap(),
        onToast: suspend (String) -> Unit
    ): Boolean {
        val playable = tracks.filter { it.id !in unplayableIds }
        val s = AppI18n.current.playlist
        if (playable.isEmpty()) {
            onToast(s.toastNoPlayableSelected)
            return false
        }
        playerManager.addToPlayNext(playable.map { it.toQueueItem(externals, unifiedTracks) })
        val skipped = tracks.size - playable.size
        onToast(s.toastAddedPlayNext(playable.size, skipped))
        return true
    }

    suspend fun addToPlaylist(
        targetPlaylistId: Long,
        tracks: List<Track>,
        externals: Map<Long, ExternalTrack> = emptyMap(),
        unifiedTracks: Map<Long, UnifiedTrack> = emptyMap(),
        isImport: Boolean = false,
        showSuccessToast: Boolean = true,
        onToast: suspend (String) -> Unit
    ): Boolean {
        if (tracks.isEmpty()) return false
        val kugouSelected = tracks.filter { unifiedTracks[it.id]?.platform == MusicPlatform.KUGOU }
        if (kugouSelected.isNotEmpty() && platformPlaylistRouter != null) {
            return addToUnifiedPlaylist(
                targetPlaylistId = PlaylistId.netease(targetPlaylistId),
                tracks = tracks,
                externals = externals,
                unifiedTracks = unifiedTracks,
                showSuccessToast = showSuccessToast,
                onToast = onToast
            )
        }
        val (externalTracks, neteaseTracks) = tracks.partition { it.id in externals }
        if (neteaseTracks.isNotEmpty()) {
            val result = if (playlistContentStore != null && !isImport) {
                playlistContentStore.addNeteaseTracks(targetPlaylistId, neteaseTracks) {
                    playlistRepository.manipulatePlaylistTracks("add", targetPlaylistId, neteaseTracks.map { it.id }).first()
                }
            } else {
                playlistRepository.manipulatePlaylistTracks("add", targetPlaylistId, neteaseTracks.map { it.id }).first()
                    .onSuccess { playlistContentStore?.markNeteasePlaylistDirty(targetPlaylistId) }
            }
            result.exceptionOrNull()?.let {
                onToast(it.toUserMessage(resourceProvider))
                return false
            }
        }
        if (externalTracks.isNotEmpty()) {
            externalStore.add(targetPlaylistId, externalTracks.mapNotNull { externals[it.id] })
            playlistContentStore?.markNeteasePlaylistDirty(targetPlaylistId)
        }
        if (showSuccessToast) {
            onToast(AppI18n.current.playlist.toastAddedTracksToPlaylist(tracks.size))
        }
        return true
    }

    suspend fun addToUnifiedPlaylist(
        targetPlaylistId: PlaylistId,
        tracks: List<Track>,
        externals: Map<Long, ExternalTrack> = emptyMap(),
        unifiedTracks: Map<Long, UnifiedTrack> = emptyMap(),
        showSuccessToast: Boolean = true,
        onToast: suspend (String) -> Unit
    ): Boolean {
        if (tracks.isEmpty()) return false
        val s = AppI18n.current.playlist
        val router = platformPlaylistRouter ?: return if (targetPlaylistId.platform == MusicPlatform.NETEASE) {
            val id = targetPlaylistId.neteaseIdOrNull() ?: return false
            addToPlaylist(id, tracks, externals, unifiedTracks, showSuccessToast = showSuccessToast, onToast = onToast)
        } else {
            onToast(s.toastPlaylistRouterNotReady)
            false
        }
        val unifiedList = tracks.map { it.resolveUnified(externals, unifiedTracks) }
        val result = router.addTracksToPlaylist(targetPlaylistId, unifiedList).first()
        return result.fold(
            onSuccess = {
                playlistContentStore?.markPlaylistDirty(targetPlaylistId)
                if (showSuccessToast) {
                    onToast(s.toastAddedTracksToPlaylist(tracks.size))
                }
                true
            },
            onFailure = {
                onToast(it.toUserMessage(resourceProvider))
                false
            }
        )
    }

    suspend fun createPlaylistAndAdd(
        name: String,
        privacy: Int,
        tracks: List<Track>,
        externals: Map<Long, ExternalTrack> = emptyMap(),
        unifiedTracks: Map<Long, UnifiedTrack> = emptyMap(),
        targetPlatform: MusicPlatform = MusicPlatform.NETEASE,
        showSuccessToast: Boolean = true,
        onToast: suspend (String) -> Unit
    ): Boolean {
        if (tracks.isEmpty()) return false
        val s = AppI18n.current.playlist
        val router = platformPlaylistRouter
        if (targetPlatform == MusicPlatform.KUGOU && router != null) {
            val created = router.createPlaylist(MusicPlatform.KUGOU, name, isPrivate = privacy != 0).first().getOrElse {
                onToast(it.toUserMessage(resourceProvider))
                return false
            }
            val addRes = router.addTracksToPlaylist(created.id, tracks.map { it.resolveUnified(externals, unifiedTracks) }).first()
            val kugouAcc = userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
            if (kugouAcc != null && libraryListStore != null) {
                libraryListStore.onPlaylistCreated(
                    kugouAcc.accountId,
                    UnifiedUserPlaylist(
                        id = created.id,
                        name = created.name,
                        coverUrl = created.coverUrl,
                        playCount = created.playCount,
                        trackCount = if (addRes.isSuccess) maxOf(created.trackCount, tracks.size) else created.trackCount,
                        ownerId = kugouAcc.accountId,
                        isPrivate = privacy != 0
                    )
                )
            }
            playlistMutationBus?.emit(PlaylistMutationEvent.Created(0L, entityId = created.id))
            return addRes.fold(
                onSuccess = {
                    if (showSuccessToast) {
                        onToast(s.toastCreatedPlaylistAndAdded(tracks.size))
                    }
                    true
                },
                onFailure = {
                    onToast(it.toUserMessage(resourceProvider))
                    false
                }
            )
        }
        val (kugouTracks, restTracks) = tracks.partition { unifiedTracks[it.id]?.platform == MusicPlatform.KUGOU }
        val (externalTracks, neteaseTracks) = restTracks.partition { it.id in externals }
        return createPlaylistAndAddSongUseCase(name, neteaseTracks.map { it.id }, privacy).first().fold(
            onSuccess = { playlist ->
                externalStore.add(playlist.id, externalTracks.mapNotNull { externals[it.id] })
                if (kugouTracks.isNotEmpty()) {
                    externalStore.add(
                        PlaylistId.netease(playlist.id),
                        kugouTracks.mapNotNull { unifiedTracks[it.id] }
                    )
                }
                if (showSuccessToast) {
                    onToast(s.toastCreatedPlaylistAndAdded(tracks.size))
                }
                true
            },
            onFailure = {
                onToast(it.toUserMessage(resourceProvider))
                false
            }
        )
    }

    suspend fun download(
        tracks: List<Track>,
        level: String,
        batchTag: String,
        batchLabel: String,
        onToast: suspend (String) -> Unit
    ): Boolean = download(tracks, level, batchTag, batchLabel, emptyMap(), onToast)

    suspend fun download(
        tracks: List<Track>,
        level: String,
        batchTag: String,
        batchLabel: String,
        unifiedTracks: Map<Long, UnifiedTrack>,
        onToast: suspend (String) -> Unit
    ): Boolean {
        if (tracks.isEmpty()) return false
        val downloadable = tracks.mapNotNull { track ->
            val unified = unifiedTracks[track.id]
            when {
                unified != null && unified.platform == MusicPlatform.KUGOU -> unified.toDownloadTrackInfo()
                track.id > 0L -> track.toDownloadTrackInfo()
                else -> null
            }
        }
        if (downloadable.isEmpty()) {
            onToast(AppI18n.current.playlist.toastExternalDownloadUnsupported)
            return false
        }
        val result = songDownloadManager.enqueueBatch(downloadable, level, batchTag, batchLabel)
        onToast(result.toToastMessage())
        return true
    }

    // 红心接口没有批量版本，逐首请求；已喜欢的跳过，返回成功喜欢的首数
    suspend fun like(
        tracks: List<Track>,
        onToast: suspend (String) -> Unit
    ): Int = like(tracks, emptyMap(), onToast)

    suspend fun like(
        tracks: List<Track>,
        unifiedTracks: Map<Long, UnifiedTrack>,
        onToast: suspend (String) -> Unit
    ): Int {
        val liked = songLikeRepository.likedSongIds.value
        val likedUnified = songLikeRepository.likedTrackIds.value
        val targets = tracks.filter { track ->
            val u = unifiedTracks[track.id]
            track.id !in liked && (u == null || u.id !in likedUnified)
        }
        val s = AppI18n.current.playlist
        if (targets.isEmpty()) {
            onToast(s.toastAllAlreadyLiked)
            return 0
        }
        var succeeded = 0
        var firstError: Throwable? = null
        for (track in targets) {
            val u = unifiedTracks[track.id] ?: if (track.id > 0L) track.toUnified() else null
            val result = if (u != null) {
                songLikeRepository.likeTrack(u.id, true, u.name, u.kugouMeta, track.id, track = u).first()
            } else {
                songLikeRepository.likeSong(track.id, true).first()
            }
            if (result.isSuccess) succeeded++ else if (firstError == null) firstError = result.exceptionOrNull()
        }
        val failed = targets.size - succeeded
        onToast(
            when {
                succeeded == 0 -> firstError?.toUserMessage(resourceProvider) ?: AppI18n.current.error.bizDefault
                else -> s.toastBatchLikeResult(succeeded, failed)
            }
        )
        return succeeded
    }

    // externalKey 为该歌单外部歌曲在本机存储里的 key，「我喜欢的音乐」与歌单 id 不同
    suspend fun removeFromPlaylist(
        playlistId: Long,
        tracks: List<Track>,
        externalKey: Long = playlistId,
        unifiedTracks: Map<Long, UnifiedTrack> = emptyMap(),
        onToast: suspend (String) -> Unit
    ): Boolean {
        if (tracks.isEmpty()) return false
        val (externalTracks, neteaseTracks) = tracks.partition { it.id < 0L }
        if (neteaseTracks.isNotEmpty()) {
            val neteaseIds = neteaseTracks.map { it.id }
            val result = if (playlistContentStore != null) {
                playlistContentStore.removeNeteaseTracks(playlistId, neteaseIds.toSet()) {
                    playlistRepository.manipulatePlaylistTracks("del", playlistId, neteaseIds).first()
                }
            } else {
                playlistRepository.manipulatePlaylistTracks("del", playlistId, neteaseIds).first()
            }
            result.exceptionOrNull()?.let {
                onToast(it.toUserMessage(resourceProvider))
                return false
            }
        }
        if (externalTracks.isNotEmpty()) {
            externalStore.remove(externalKey, externalTracks.mapTo(HashSet()) { it.id })
            val extTrackIds = externalTracks.mapNotNullTo(HashSet()) { unifiedTracks[it.id]?.id }
            if (extTrackIds.isNotEmpty()) {
                externalStore.remove(PlaylistId.netease(externalKey), extTrackIds)
            }
        }
        onToast(AppI18n.current.playlist.toastRemovedTracksFromPlaylist(tracks.size))
        return true
    }

    suspend fun removeFromUnifiedPlaylist(
        playlistId: PlaylistId,
        tracks: List<Track>,
        unifiedTracks: Map<Long, UnifiedTrack> = emptyMap(),
        externalKey: Long? = null,
        onToast: suspend (String) -> Unit
    ): Boolean {
        if (tracks.isEmpty()) return false
        if (playlistId.platform == MusicPlatform.NETEASE) {
            val id = playlistId.neteaseIdOrNull() ?: return false
            return removeFromPlaylist(
                playlistId = id,
                tracks = tracks,
                externalKey = externalKey ?: id,
                unifiedTracks = unifiedTracks,
                onToast = onToast
            )
        }
        val router = platformPlaylistRouter ?: return false
        val unifiedList = tracks.map { unifiedTracks[it.id] ?: it.toUnified() }
        val result = router.removeTracksFromPlaylist(playlistId, unifiedList).first()
        return result.fold(
            onSuccess = {
                playlistContentStore?.markPlaylistDirty(playlistId)
                onToast(AppI18n.current.playlist.toastRemovedTracksFromPlaylist(tracks.size))
                true
            },
            onFailure = {
                onToast(it.toUserMessage(resourceProvider))
                false
            }
        )
    }

    private fun resolveNeteaseTargetCover(
        playlist: UserPlaylist,
        uid: Long,
        legacyEntries: Map<Long, List<PlaylistExternalEntry>>,
        unifiedEntries: Map<PlaylistId, List<PlaylistUnifiedEntry>>,
        coverMeta: Map<PlaylistId, PlaylistCoverMeta>
    ): String {
        val pid = PlaylistId.netease(playlist.id)
        val candidates = PlaylistCoverResolver.collectNeteaseExternalCovers(
            playlistId = playlist.id,
            uid = uid,
            isLikedPlaylist = false,
            legacyEntries = legacyEntries,
            unifiedEntries = unifiedEntries
        )
        return PlaylistCoverResolver.resolveNeteaseListCover(
            remoteCoverUrl = playlist.coverImgUrl,
            remoteTrackCount = playlist.trackCount,
            trackUpdateTime = playlist.trackUpdateTime,
            updateTime = playlist.updateTime,
            isLikedPlaylist = false,
            externalEntries = candidates,
            cachedMeta = coverMeta[pid]
        ).coverUrl
    }

    // 当前用户自建、可作为添加目标的歌单；排除指定歌单与"我喜欢的音乐"。未登录或失败时返回 null
    suspend fun loadTargetPlaylists(excludePlaylistId: Long?, onToast: suspend (String) -> Unit): List<UserPlaylist>? {
        val profile = userPreferences.userProfile.first()
        if (profile == null) {
            onToast(AppI18n.current.playlist.toastLoginRequired)
            return null
        }
        val playlistsResult = if (libraryListStore != null) {
            val acc = AccountId.netease(profile.uid)
            val cached = libraryListStore.observeUserPlaylists(acc).value.data
            if (cached != null) {
                Result.success(cached.filter { !it.isCollected }.map {
                    UserPlaylist(
                        id = it.id.neteaseIdOrNull() ?: 0L,
                        name = it.name,
                        coverImgUrl = it.coverUrl,
                        playCount = it.playCount,
                        trackCount = it.trackCount,
                        userId = profile.uid,
                        updateTime = it.updateTimeMs,
                        top = it.isTop,
                        specialType = if (it.isLikedPlaylist) UserPlaylist.SPECIAL_TYPE_LIKED else 0,
                        trackUpdateTime = it.trackUpdateTimeMs
                    )
                })
            } else {
                libraryListStore.refreshUserPlaylists(acc, force = false).map { list ->
                    list.filter { !it.isCollected }.map {
                        UserPlaylist(
                            id = it.id.neteaseIdOrNull() ?: 0L,
                            name = it.name,
                            coverImgUrl = it.coverUrl,
                            playCount = it.playCount,
                            trackCount = it.trackCount,
                            userId = profile.uid,
                            updateTime = it.updateTimeMs,
                            top = it.isTop,
                            specialType = if (it.isLikedPlaylist) UserPlaylist.SPECIAL_TYPE_LIKED else 0,
                            trackUpdateTime = it.trackUpdateTimeMs
                        )
                    }
                }
            }
        } else {
            userPlaylistRepository.getUserPlaylists(profile.uid).first()
        }
        return playlistsResult.fold(
            onSuccess = { playlists ->
                val filtered = playlists.filter { it.userId == profile.uid && it.id != excludePlaylistId && it.id != profile.uid }
                if (filtered.isEmpty()) return@fold emptyList()
                val legacyEntries = externalStore.all.first()
                val unifiedEntries = externalStore.allUnified.first()
                val coverMeta = externalStore.allCoverMeta.first()
                filtered.map { playlist ->
                    val resolvedCover = resolveNeteaseTargetCover(
                        playlist = playlist,
                        uid = profile.uid,
                        legacyEntries = legacyEntries,
                        unifiedEntries = unifiedEntries,
                        coverMeta = coverMeta
                    )
                    if (resolvedCover != playlist.coverImgUrl) playlist.copy(coverImgUrl = resolvedCover) else playlist
                }
            },
            onFailure = {
                onToast(it.toUserMessage(resourceProvider))
                null
            }
        )
    }

    // 跨平台加载可添加的目标自建歌单（按平台配置聚合网易与酷狗）
    suspend fun loadTargetUnifiedPlaylists(
        excludePlaylistId: PlaylistId?,
        onToast: suspend (String) -> Unit
    ): List<UnifiedUserPlaylist>? {
        val profile = userPreferences.userProfile.first()
        val kugouEnabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
        val kugouAccount = if (kugouEnabled) userPreferences.activeAccountOf(MusicPlatform.KUGOU).first() else null
        if (profile == null && kugouAccount == null) {
            onToast(AppI18n.current.playlist.toastLoginRequired)
            return null
        }

        val legacyEntries = externalStore.all.first()
        val unifiedEntries = externalStore.allUnified.first()
        val coverMeta = externalStore.allCoverMeta.first()

        val combined = mutableListOf<UnifiedUserPlaylist>()
        var firstError: Throwable? = null
        if (profile != null) {
            userPlaylistRepository.getUserPlaylists(profile.uid).first().fold(
                onSuccess = { playlists ->
                    playlists
                        .filter { it.userId == profile.uid && it.id != profile.uid && PlaylistId.netease(it.id) != excludePlaylistId }
                        .forEach { item ->
                            val resolvedCover = resolveNeteaseTargetCover(
                                playlist = item,
                                uid = profile.uid,
                                legacyEntries = legacyEntries,
                                unifiedEntries = unifiedEntries,
                                coverMeta = coverMeta
                            )
                            combined += UnifiedUserPlaylist(
                                id = PlaylistId.netease(item.id),
                                name = item.name,
                                coverUrl = resolvedCover,
                                playCount = item.playCount,
                                trackCount = item.trackCount
                            )
                        }
                },
                onFailure = { firstError = it }
            )
        }
        if (kugouAccount != null && (libraryListStore != null || platformLibraryRouter != null)) {
            val kugouResult = if (libraryListStore != null) {
                libraryListStore.observeUserPlaylists(kugouAccount.accountId).value.data?.let { Result.success(it) }
                    ?: libraryListStore.refreshUserPlaylists(kugouAccount.accountId, force = false)
            } else {
                platformLibraryRouter!!.getUserPlaylists(kugouAccount.accountId).first()
            }
            kugouResult.fold(
                onSuccess = { playlists ->
                    playlists
                        .filter { !it.isCollected && !it.isLikedPlaylist && it.id != excludePlaylistId }
                        .forEach { item ->
                            val resolvedCover = PlaylistCoverResolver.resolveKugouListCover(
                                remoteCoverUrl = item.coverUrl,
                                hasCustomCover = item.hasCustomCover,
                                remoteTrackCount = item.trackCount,
                                remoteTopTrackAt = item.remoteTopTrackAt,
                                unifiedEntries = unifiedEntries[item.id].orEmpty(),
                                cachedMeta = coverMeta[item.id]
                            ).coverUrl
                            combined += if (resolvedCover != item.coverUrl) item.copy(coverUrl = resolvedCover) else item
                        }
                },
                onFailure = { if (firstError == null) firstError = it }
            )
        }
        if (combined.isEmpty() && firstError != null) {
            onToast(firstError!!.toUserMessage(resourceProvider))
            return null
        }
        return combined
    }
}
