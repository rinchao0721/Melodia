package com.lin0721.linmusic.feature.recent.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.kugou.runCatchingCancellable
import com.lin0721.linmusic.core.librarystore.RecentStore
import com.lin0721.linmusic.core.librarystore.RecentStoreKey
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.model.isLikedSongsPlaylist
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRepository
import com.lin0721.linmusic.core.platform.toDeterministicLegacyId
import com.lin0721.linmusic.core.platform.toDisplayTrack
import com.lin0721.linmusic.core.player.LocalRecentPlaylist
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.PlaybackPreferences
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.playlistexternal.PlaylistCoverResolver
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalTrackStore
import com.lin0721.linmusic.core.songquality.SongQualityCache
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepository
import com.lin0721.linmusic.feature.recent.data.RecentRepository
import com.lin0721.linmusic.feature.recent.domain.RecentAlbum
import com.lin0721.linmusic.feature.recent.domain.RecentPlaylist
import com.lin0721.linmusic.feature.recent.domain.RecentSong
import com.lin0721.linmusic.feature.recent.domain.formatClockTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val TAG = "RecentPlayViewModel"

class RecentPlayViewModel(
    private val recentRepository: RecentRepository,
    val playerManager: PlaybackController,
    private val resourceProvider: ResourceProvider,
    private val songQualityCache: SongQualityCache? = null,
    private val userPreferences: UserPreferences? = null,
    private val playbackPreferences: PlaybackPreferences? = null,
    private val platformLibraryRepository: PlatformLibraryRepository? = null,
    private val externalStore: PlaylistExternalTrackStore? = null,
    private val userPlaylistRepository: UserPlaylistRepository? = null,
    private val recentStore: RecentStore? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow<RecentPlayUiState>(RecentPlayUiState.Loading)
    val uiState: StateFlow<RecentPlayUiState> = _uiState.asStateFlow()

    private val _selectedTab = MutableStateFlow(RecentTab.SONG)
    val selectedTab: StateFlow<RecentTab> = _selectedTab.asStateFlow()

    private var loadJob: Job? = null
    private var lastPrefetchedSongs: List<RecentSong>? = null

    init {
        if (recentStore != null) {
            observeStore()
        } else {
            load()
        }
    }

    fun selectTab(tab: RecentTab) {
        _selectedTab.value = tab
    }

    private fun observeStore() {
        val store = recentStore ?: return
        val platformFlow = userPreferences?.currentPlatform ?: flowOf(MusicPlatform.NETEASE)
        val accountsFlow = userPreferences?.activeAccountsByPlatform
            ?.map { map -> map.mapValues { it.value.accountId.canonical } }
            ?: flowOf(emptyMap())

        viewModelScope.launch {
            combine(platformFlow, accountsFlow) { platform, accounts ->
                val accountKey = accounts[platform].orEmpty()
                RecentStoreKey(platform, accountKey)
            }.distinctUntilChanged().collectLatest { key ->
                if (key.platform == MusicPlatform.LOCAL) {
                    _uiState.value = RecentPlayUiState.Success(
                        songs = emptyList(),
                        playlists = emptyList(),
                        albums = emptyList(),
                        platform = MusicPlatform.LOCAL
                    )
                    return@collectLatest
                }
                store.observe(key).collect { snapshot ->
                    val data = snapshot.data
                    if (data != null) {
                        if (lastPrefetchedSongs !== data.songs) {
                            lastPrefetchedSongs = data.songs
                            if (data.platform == MusicPlatform.KUGOU) {
                                songQualityCache?.prefetchTracks(MusicPlatform.KUGOU, data.songs.mapNotNull { it.unified })
                            } else {
                                songQualityCache?.prefetch(data.songs.map { it.track })
                            }
                        }
                        _uiState.value = RecentPlayUiState.Success(
                            songs = data.songs,
                            playlists = data.playlists,
                            albums = data.albums,
                            platform = data.platform,
                            trackIdByLegacyId = buildTrackIdMap(data.songs)
                        )
                    } else if (snapshot.error != null && !snapshot.isRefreshing) {
                        _uiState.value = RecentPlayUiState.Error(snapshot.error.toUserMessage(resourceProvider))
                    } else {
                        _uiState.value = RecentPlayUiState.Loading
                    }
                }
            }
        }
    }

    fun load() {
        val store = recentStore
        if (store != null) {
            loadJob?.cancel()
            loadJob = viewModelScope.launch {
                val key = currentStoreKey()
                if (key.platform == MusicPlatform.LOCAL) return@launch
                store.refresh(key, force = true)
            }
            return
        }

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = RecentPlayUiState.Loading

            val platform = currentPlatform()
            if (platform == MusicPlatform.LOCAL) {
                _uiState.value = RecentPlayUiState.Success(
                    songs = emptyList(),
                    playlists = emptyList(),
                    albums = emptyList(),
                    platform = MusicPlatform.LOCAL
                )
                return@launch
            }
            val isKugou = platform == MusicPlatform.KUGOU
            val kugouAccount = if (isKugou) activeKugouAccount() else null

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

            // 三类全军覆没才算失败；只挂一两类时仍把拿到的展示出来，对应 Tab 走空态
            val allFailed = songs.isFailure && playlists.isFailure && albums.isFailure
            if (allFailed) {
                val cause = songs.exceptionOrNull() ?: Exception(AppI18n.current.explore.recent.loadFailed)
                _uiState.value = RecentPlayUiState.Error(cause.toUserMessage(resourceProvider))
                return@launch
            }

            val songList = songs.getOrDefault(emptyList())
            if (isKugou) {
                songQualityCache?.prefetchTracks(MusicPlatform.KUGOU, songList.mapNotNull { it.unified })
            } else {
                songQualityCache?.prefetch(songList.map { it.track })
            }

            _uiState.value = RecentPlayUiState.Success(
                songs = songList,
                playlists = playlists.getOrDefault(emptyList()),
                albums = albums.getOrDefault(emptyList()),
                platform = platform,
                trackIdByLegacyId = buildTrackIdMap(songList)
            )
        }
    }

    private fun buildTrackIdMap(songs: List<RecentSong>) =
        songs.mapNotNull { song -> song.unified?.let { song.track.id to it.id } }.toMap()

    private suspend fun currentStoreKey(): RecentStoreKey {
        val platform = currentPlatform()
        val accountKey = runCatchingCancellable {
            userPreferences?.activeAccountOf(platform)?.first()?.accountId?.canonical
        }.getOrNull().orEmpty()
        return RecentStoreKey(platform, accountKey)
    }

    private suspend fun currentPlatform(): MusicPlatform =
        runCatchingCancellable { userPreferences?.currentPlatform?.first() }.getOrNull() ?: MusicPlatform.NETEASE

    private suspend fun activeKugouAccount() =
        runCatchingCancellable { userPreferences?.activeAccountOf(MusicPlatform.KUGOU)?.first()?.accountId }.getOrNull()

    // 酷狗听歌历史，未登录按空列表处理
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

    // 酷狗歌单与专辑只有本机记录，按账号过滤；榜单归入歌单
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
                    // 榜单沿用首页的约定，直接用原始 id 作为实体 id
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

    // 单类请求的异常兜底，避免任一类抛出后另外两类的结果一起丢失
    private suspend fun <T> fetch(label: String, block: suspend () -> Result<List<T>>): Result<List<T>> =
        runCatching { block() }
            .getOrElse { e ->
                AppLogger.w(TAG, "$label 加载异常", e)
                Result.failure(e)
            }
            .onFailure { AppLogger.w(TAG, "$label 加载失败", it) }

    // 以当前歌曲列表为播放队列，从点击项开始播
    fun playSong(song: RecentSong) {
        val state = _uiState.value as? RecentPlayUiState.Success ?: return
        if (state.songs.isEmpty()) return

        val queueItems = state.songs.map { item ->
            item.unified?.let { QueueItem.fromUnified(it) } ?: QueueItem(
                songId = item.track.id,
                title = item.track.name,
                artist = item.track.ar.joinToString(" / ") { artist -> artist.name },
                coverUrl = item.track.al.picUrl
            )
        }
        val startIndex = state.songs.indexOfFirst { it.track.id == song.track.id }.coerceAtLeast(0)
        playerManager.playQueue(queueItems, startIndex, "最近播放")
    }
}
