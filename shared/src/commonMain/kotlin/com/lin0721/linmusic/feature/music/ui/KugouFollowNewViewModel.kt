package com.lin0721.linmusic.feature.music.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.kugou.runCatchingCancellable
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.PlatformAlbumRepository
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRepository
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRepository
import com.lin0721.linmusic.core.platform.repository.PlatformPlaylistRepository
import com.lin0721.linmusic.core.platform.repository.UnifiedFollowNewAlbum
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.playlist.ui.PlaylistImportState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface KugouFollowNewUiState {
    data object Loading : KugouFollowNewUiState
    data object NotLoggedIn : KugouFollowNewUiState
    data object Disabled : KugouFollowNewUiState
    data object Empty : KugouFollowNewUiState
    data class Error(val message: String) : KugouFollowNewUiState
    data class Success(
        val label: String = "",
        val albums: List<UnifiedFollowNewAlbum> = emptyList(),
        val lastAlbumId: Long = 0L,
        val hasMore: Boolean = false,
        val isLoadingMore: Boolean = false
    ) : KugouFollowNewUiState
}

data class KugouFollowNewStatus(
    val currentAlbumId: AlbumId? = null,
    val isPlaying: Boolean = false
) {
    fun isAlbumPlaying(album: UnifiedFollowNewAlbum): Boolean =
        isPlaying && currentAlbumId == album.id
}

// 酷狗首页「音乐 -> 关注新发」ViewModel：切到该页才加载，支持未登录/空态/分页、单张专辑播放与加入歌单
class KugouFollowNewViewModel(
    private val discoverRepository: PlatformDiscoverRepository,
    private val albumRepository: PlatformAlbumRepository,
    private val libraryRepository: PlatformLibraryRepository,
    private val playlistRepository: PlatformPlaylistRepository,
    private val playbackController: PlaybackController,
    private val userPreferences: UserPreferences,
    private val resourceProvider: ResourceProvider,
    private val settingsPreferences: SettingsPreferences? = null,
    private val kugouEnabledFlow: Flow<Boolean>? = settingsPreferences?.kugouPlatformEnabled
) : ViewModel() {

    private val _uiState = MutableStateFlow<KugouFollowNewUiState>(KugouFollowNewUiState.Loading)
    val uiState: StateFlow<KugouFollowNewUiState> = _uiState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private val _importState = MutableStateFlow(PlaylistImportState())
    val importState: StateFlow<PlaylistImportState> = _importState.asStateFlow()

    // 本页最近一次起播的专辑及其曲目
    private val startedAlbum = MutableStateFlow<Pair<AlbumId, Set<TrackId>>?>(null)
    private var playJob: Job? = null

    val status: StateFlow<KugouFollowNewStatus> = combine(
        startedAlbum,
        playbackController.currentQueueItem,
        playbackController.playWhenReady
    ) { _, _, playing ->
        KugouFollowNewStatus(currentAlbumId = currentAlbumId(), isPlaying = playing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KugouFollowNewStatus())

    private var hasActivated = false
    private var accountInitialized = false
    private var lastAccountId: AccountId? = null
    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null
    private var importJob: Job? = null

    init {
        viewModelScope.launch {
            userPreferences.activeAccountOf(MusicPlatform.KUGOU).collect { account ->
                val currentId = account?.accountId
                if (!accountInitialized) {
                    accountInitialized = true
                    lastAccountId = currentId
                } else if (currentId != lastAccountId) {
                    lastAccountId = currentId
                    resetImportTargets()
                    if (hasActivated) {
                        if (isAccountUsable(account)) {
                            load()
                        } else {
                            cancelAllJobs()
                            _uiState.value = KugouFollowNewUiState.NotLoggedIn
                        }
                    }
                }
            }
        }
        kugouEnabledFlow?.let { flow ->
            viewModelScope.launch {
                flow.collect { enabled ->
                    if (!enabled) {
                        cancelAllJobs()
                        resetImportTargets()
                        _uiState.value = KugouFollowNewUiState.Disabled
                    } else if (_uiState.value is KugouFollowNewUiState.Disabled && hasActivated) {
                        load()
                    }
                }
            }
        }
    }

    fun loadIfNeeded() {
        hasActivated = true
        if (_uiState.value is KugouFollowNewUiState.Success || loadJob?.isActive == true) return
        load()
    }

    fun load() {
        hasActivated = true
        cancelAllJobs()
        _uiState.value = KugouFollowNewUiState.Loading

        loadJob = viewModelScope.launch {
            if (!isKugouEnabled()) {
                _uiState.value = KugouFollowNewUiState.Disabled
                return@launch
            }
            val account = userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
            val targetAccountId = account?.accountId
            // 账号流的首次发射可能晚于这里
            if (!accountInitialized) {
                accountInitialized = true
                lastAccountId = targetAccountId
            }
            if (!isAccountUsable(account)) {
                _uiState.value = KugouFollowNewUiState.NotLoggedIn
                return@launch
            }

            val result = runCatchingCancellable {
                discoverRepository.getFollowNewAlbums(
                    platform = MusicPlatform.KUGOU,
                    lastAlbumId = 0L,
                    pageSize = PAGE_SIZE
                ).first().getOrThrow()
            }
            if (lastAccountId != targetAccountId) return@launch

            result.fold(
                onSuccess = { page ->
                    _uiState.value = if (page.albums.isEmpty()) {
                        KugouFollowNewUiState.Empty
                    } else {
                        KugouFollowNewUiState.Success(
                            label = page.label,
                            albums = page.albums,
                            lastAlbumId = page.lastAlbumId,
                            hasMore = page.hasMore
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.value = KugouFollowNewUiState.Error(error.toUserMessage(resourceProvider))
                }
            )
        }
    }

    fun loadMore() {
        val current = _uiState.value as? KugouFollowNewUiState.Success ?: return
        if (current.isLoadingMore || !current.hasMore || current.lastAlbumId <= 0L) return
        if (loadMoreJob?.isActive == true) return

        val cursor = current.lastAlbumId
        val targetAccountId = lastAccountId
        _uiState.update { state ->
            if (state is KugouFollowNewUiState.Success && state.lastAlbumId == cursor) {
                state.copy(isLoadingMore = true)
            } else {
                state
            }
        }

        loadMoreJob = viewModelScope.launch {
            if (!isKugouEnabled()) {
                _uiState.value = KugouFollowNewUiState.Disabled
                return@launch
            }
            val result = runCatchingCancellable {
                discoverRepository.getFollowNewAlbums(
                    platform = MusicPlatform.KUGOU,
                    lastAlbumId = cursor,
                    pageSize = PAGE_SIZE
                ).first().getOrThrow()
            }
            _uiState.update { state ->
                if (state !is KugouFollowNewUiState.Success ||
                    state.lastAlbumId != cursor ||
                    lastAccountId != targetAccountId
                ) {
                    return@update state
                }
                result.fold(
                    onSuccess = { page ->
                        val existingIds = state.albums.asSequence().map { it.id.canonical }.toHashSet()
                        val appended = page.albums.filter { existingIds.add(it.id.canonical) }
                        state.copy(
                            albums = state.albums + appended,
                            lastAlbumId = page.lastAlbumId.takeIf { it > 0L } ?: state.lastAlbumId,
                            hasMore = page.hasMore && appended.isNotEmpty(),
                            isLoadingMore = false
                        )
                    },
                    onFailure = {
                        state.copy(isLoadingMore = false)
                    }
                )
            }
        }
    }

    // 当前曲目属于该专辑时切换暂停/继续，否则拉取并播放该专辑的全部曲目
    fun togglePlayAlbum(album: UnifiedFollowNewAlbum) {
        if (currentAlbumId() == album.id) {
            playbackController.togglePlayPause()
            return
        }
        playJob?.cancel()
        playJob = viewModelScope.launch {
            val items = resolveAlbumTracks(album)?.map(QueueItem::fromUnified) ?: return@launch
            startedAlbum.value = album.id to items.mapTo(HashSet()) { it.effectiveTrackId }
            playbackController.playQueue(items, 0, album.name)
        }
    }

    private fun currentAlbumId(): AlbumId? {
        val (albumId, trackIds) = startedAlbum.value ?: return null
        val current = playbackController.currentQueueItem.value ?: return null
        return albumId.takeIf { current.effectiveTrackId in trackIds }
    }

    fun addToPlayNext(album: UnifiedFollowNewAlbum) {
        viewModelScope.launch {
            val tracks = resolveAlbumTracks(album) ?: return@launch
            playbackController.addToPlayNext(tracks.map(QueueItem::fromUnified))
            _toastEvent.emit(AppI18n.current.home.toastAddedToPlayNext)
        }
    }

    fun prepareImportTargets(onReady: () -> Unit) {
        importJob?.cancel()
        importJob = viewModelScope.launch {
            val account = userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
            if (!isAccountUsable(account)) {
                _toastEvent.emit(AppI18n.current.home.toastLoginKugouFirst)
                return@launch
            }
            onReady()
            _importState.update { it.copy(isLoading = true) }
            val result = runCatchingCancellable {
                libraryRepository.getUserPlaylists(account!!.accountId).first().getOrThrow()
            }
            result.fold(
                onSuccess = { list ->
                    _importState.value = PlaylistImportState(
                        unifiedItems = list.filter { !it.isCollected },
                        isLoading = false
                    )
                },
                onFailure = { error ->
                    _importState.update { it.copy(isLoading = false) }
                    _toastEvent.emit(error.toUserMessage(resourceProvider))
                }
            )
        }
    }

    fun addToPlaylist(album: UnifiedFollowNewAlbum, playlistId: PlaylistId) {
        viewModelScope.launch {
            val tracks = resolveAlbumTracks(album) ?: return@launch
            val result = runCatchingCancellable {
                playlistRepository.addTracksToPlaylist(playlistId, tracks).first().getOrThrow()
            }
            result.fold(
                onSuccess = {
                    _toastEvent.emit(AppI18n.current.explore.newWorks.toastAddedTracksToPlaylist(tracks.size))
                },
                onFailure = { error ->
                    _toastEvent.emit(error.toUserMessage(resourceProvider))
                }
            )
        }
    }

    fun createPlaylistAndAdd(album: UnifiedFollowNewAlbum, name: String, isPrivate: Boolean = false) {
        viewModelScope.launch {
            val account = userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
            if (!isAccountUsable(account)) {
                _toastEvent.emit(AppI18n.current.home.toastLoginKugouFirst)
                return@launch
            }
            val tracks = resolveAlbumTracks(album) ?: return@launch
            val created = runCatchingCancellable {
                playlistRepository.createPlaylist(MusicPlatform.KUGOU, name, isPrivate).first().getOrThrow()
            }.getOrElse { error ->
                _toastEvent.emit(error.toUserMessage(resourceProvider))
                return@launch
            }
            val added = runCatchingCancellable {
                playlistRepository.addTracksToPlaylist(created.id, tracks).first().getOrThrow()
            }
            added.fold(
                onSuccess = {
                    _toastEvent.emit(AppI18n.current.explore.newWorks.toastCreatedPlaylistAndAdded(tracks.size))
                },
                onFailure = { error ->
                    _toastEvent.emit(error.toUserMessage(resourceProvider))
                }
            )
        }
    }

    private suspend fun resolveAlbumTracks(album: UnifiedFollowNewAlbum): List<UnifiedTrack>? {
        if (!isKugouEnabled()) {
            _toastEvent.emit(AppI18n.current.search.kugouDisabledError)
            return null
        }
        val account = userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
        if (!isAccountUsable(account)) {
            _toastEvent.emit(AppI18n.current.home.toastLoginKugouFirst)
            return null
        }
        val detail = runCatchingCancellable {
            albumRepository.getAlbumDetail(album.id).first().getOrThrow()
        }.getOrElse { error ->
            _toastEvent.emit(error.toUserMessage(resourceProvider))
            return null
        }
        if (detail.tracks.isEmpty()) {
            _toastEvent.emit(AppI18n.current.artist.emptySongs)
            return null
        }
        return detail.tracks
    }

    private fun isAccountUsable(account: StoredAccount?): Boolean {
        if (account == null) return false
        val token = account.credentials["token"].orEmpty().trim()
        val uid = account.credentials["userid"]?.trim()?.toLongOrNull()
            ?: account.effectivePlatformUid.trim().toLongOrNull()
            ?: 0L
        return token.isNotEmpty() && uid > 0L
    }

    private suspend fun isKugouEnabled(): Boolean =
        kugouEnabledFlow?.first() ?: true

    private fun resetImportTargets() {
        importJob?.cancel()
        _importState.value = PlaylistImportState()
    }

    private fun cancelAllJobs() {
        loadJob?.cancel()
        loadMoreJob?.cancel()
    }

    private companion object {
        const val PAGE_SIZE = 30
    }
}
