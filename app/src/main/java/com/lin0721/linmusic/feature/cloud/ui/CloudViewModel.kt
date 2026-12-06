package com.lin0721.linmusic.feature.cloud.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.auth.UserProfile
import com.lin0721.linmusic.core.download.SongDownloader
import com.lin0721.linmusic.core.download.toDownloadTrackInfo
import com.lin0721.linmusic.core.download.toToastMessage
import com.lin0721.linmusic.core.kugou.runCatchingCancellable
import com.lin0721.linmusic.core.librarystore.CloudStore
import com.lin0721.linmusic.core.librarystore.CloudStoreKey
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.feature.cloud.domain.CloudQuota
import com.lin0721.linmusic.core.model.Album
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.PlatformCloudRouter
import com.lin0721.linmusic.core.platform.repository.UnifiedCloudTrack
import com.lin0721.linmusic.core.platform.toDisplayTrack
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.songlike.LoadLikedSongIdsUseCase
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.core.ui.components.PlaylistCollectItem
import com.lin0721.linmusic.core.ui.components.PlaylistCollectState
import com.lin0721.linmusic.feature.cloud.data.CloudRepository
import com.lin0721.linmusic.feature.cloud.domain.CloudSong
import com.lin0721.linmusic.feature.cloud.upload.ACTION_CLOUD_UPLOAD_ENQUEUE
import com.lin0721.linmusic.feature.cloud.upload.ACTION_CLOUD_UPLOAD_RETRY
import com.lin0721.linmusic.feature.cloud.upload.CloudUploadManager
import com.lin0721.linmusic.feature.cloud.upload.CloudUploadService
import com.lin0721.linmusic.feature.cloud.upload.EXTRA_CLOUD_UPLOAD_TASK_ID
import com.lin0721.linmusic.feature.cloud.upload.EXTRA_CLOUD_UPLOAD_URIS
import com.lin0721.linmusic.feature.cloud.upload.UploadTask
import com.lin0721.linmusic.feature.playlist.domain.SongCollectDelegate
import com.lin0721.linmusic.feature.playlist.domain.TrackBatchActionsDelegate
import com.lin0721.linmusic.feature.playlist.presentation.TrackSelection
import com.lin0721.linmusic.feature.playlist.ui.PlaylistImportState
import com.lin0721.linmusic.feature.search.data.SearchRepository
import com.lin0721.linmusic.feature.search.domain.SearchResultItem
import com.lin0721.linmusic.feature.search.domain.SearchType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "CloudViewModel"
private const val PAGE_SIZE = 30
private const val BATCH_FETCH_SIZE = 100
private const val MATCH_SEARCH_DEBOUNCE_MS = 400L

class CloudViewModel(
    private val cloudRepository: CloudRepository,
    private val searchRepository: SearchRepository,
    private val songCollectDelegate: SongCollectDelegate,
    private val loadLikedSongIdsUseCase: LoadLikedSongIdsUseCase,
    private val songLikeRepository: SongLikeRepository,
    private val trackBatchActions: TrackBatchActionsDelegate,
    private val songDownloader: SongDownloader,
    private val uploadManager: CloudUploadManager,
    private val userPreferences: UserPreferences,
    val playerManager: PlaybackController,
    private val resourceProvider: ResourceProvider,
    private val context: Context,
    private val platformCloudRouter: PlatformCloudRouter? = null,
    private val settingsPreferences: SettingsPreferences? = null,
    private val cloudStore: CloudStore? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow<CloudUiState>(CloudUiState.Loading)
    val uiState: StateFlow<CloudUiState> = _uiState.asStateFlow()

    val isKugouEnabled: StateFlow<Boolean> = (settingsPreferences?.kugouPlatformEnabled ?: flowOf(true))
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val userProfile: StateFlow<UserProfile?> = userPreferences.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val kugouAccount: StateFlow<StoredAccount?> = userPreferences.activeAccountOf(MusicPlatform.KUGOU)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _selectedCloudPlatform = MutableStateFlow(MusicPlatform.NETEASE)
    val selectedCloudPlatform: StateFlow<MusicPlatform> = _selectedCloudPlatform.asStateFlow()

    private val kugouCloudHolder: PlatformCloudStateHolder? by lazy {
        val router = platformCloudRouter
        val prefs = settingsPreferences
        if (router != null && prefs != null) {
            PlatformCloudStateHolder(
                cloudRouter = router,
                settingsPreferences = prefs,
                resourceProvider = resourceProvider,
                scope = viewModelScope,
                cloudStore = cloudStore,
                userPreferences = userPreferences
            )
        } else {
            null
        }
    }

    val kugouUiState: StateFlow<PlatformCloudUiState> =
        kugouCloudHolder?.uiState ?: MutableStateFlow(PlatformCloudUiState.Error("酷狗云盘服务不可用", MusicPlatform.KUGOU))

    private val _overlay = MutableStateFlow<CloudOverlay>(CloudOverlay.Hidden)
    val overlay: StateFlow<CloudOverlay> = _overlay.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    val likedSongIds: StateFlow<Set<Long>> = songLikeRepository.likedSongIds
    val likedTrackIds: StateFlow<Set<TrackId>> = songLikeRepository.likedTrackIds

    val collectState: StateFlow<PlaylistCollectState> = songCollectDelegate.state
    val uploadTasks: StateFlow<List<UploadTask>> = uploadManager.state

    private val _selection = MutableStateFlow(TrackSelection())
    val selection: StateFlow<TrackSelection> = _selection.asStateFlow()

    private val _importState = MutableStateFlow(PlaylistImportState())
    val importState: StateFlow<PlaylistImportState> = _importState.asStateFlow()

    private val _isBatchDeleting = MutableStateFlow(false)
    val isBatchDeleting: StateFlow<Boolean> = _isBatchDeleting.asStateFlow()

    private var matchSearchJob: Job? = null
    private var fetchAllSongsJob: Job? = null
    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        if (cloudStore != null) {
            observeNeteaseCloud()
        } else {
            load()
        }
        loadLikedSongIds()
        // 云盘平台跟随当前账号平台；本地模式不改动云盘标签
        viewModelScope.launch {
            userPreferences.currentPlatform.distinctUntilChanged().collect { platform ->
                if (platform != MusicPlatform.NETEASE && platform != MusicPlatform.KUGOU) return@collect
                if (platform == MusicPlatform.KUGOU && kugouCloudHolder == null) return@collect
                if (platform != _selectedCloudPlatform.value) selectCloudPlatform(platform)
            }
        }
        viewModelScope.launch {
            userPreferences.activeUid.drop(1).collect {
                exitSelection()
                dismissOverlay()
                if (cloudStore != null) {
                    fetchAllSongsJob?.cancel()
                    loadMoreJob?.cancel()
                    loadJob?.cancel()
                } else {
                    load()
                }
                loadLikedSongIds()
            }
        }
        viewModelScope.launch {
            userPreferences.activeAccountOf(MusicPlatform.KUGOU)
                .map { it?.platformUid }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    if (_selectedCloudPlatform.value == MusicPlatform.KUGOU) {
                        exitSelection()
                        kugouCloudHolder?.load(refresh = true)
                    }
                }
        }
        viewModelScope.launch {
            kugouCloudHolder?.toastEvent?.collect { _toastEvent.emit(it) }
        }
        viewModelScope.launch {
            settingsPreferences?.kugouPlatformEnabled?.collect { enabled ->
                if (!enabled && _selectedCloudPlatform.value == MusicPlatform.KUGOU) {
                    _selectedCloudPlatform.value = MusicPlatform.NETEASE
                }
            }
        }
        // 每个文件发布成功就立刻刷一次列表第一页，不等整批上传结束
        viewModelScope.launch {
            uploadManager.publishedEvent.collect {
                if (cloudStore != null) {
                    cloudStore.markNeteaseDirty(currentNeteaseAccountKey())
                } else {
                    load()
                }
            }
        }
    }

    private suspend fun currentNeteaseAccountKey(): String =
        runCatchingCancellable {
            userPreferences.activeAccountOf(MusicPlatform.NETEASE).first()?.accountId?.canonical
        }.getOrNull().orEmpty()

    private fun observeNeteaseCloud() {
        val store = cloudStore ?: return
        viewModelScope.launch {
            userPreferences.activeAccountOf(MusicPlatform.NETEASE)
                .map { it?.accountId?.canonical.orEmpty() }
                .distinctUntilChanged()
                .collectLatest { accountKey ->
                    store.observe(CloudStoreKey(MusicPlatform.NETEASE, accountKey)).collect { snapshot ->
                        val data = snapshot.data
                        val currentSuccess = _uiState.value as? CloudUiState.Success
                        if (data != null && data.platform == MusicPlatform.NETEASE) {
                            val newState = CloudUiState.Success(
                                songs = data.neteaseSongs,
                                quota = data.neteaseQuota ?: CloudQuota(0L, 0L, 0),
                                hasMore = data.hasMore,
                                isLoadingMore = currentSuccess?.isLoadingMore ?: false,
                                isSearchActive = currentSuccess?.isSearchActive ?: false,
                                searchQuery = currentSuccess?.searchQuery ?: "",
                                isFetchingAll = currentSuccess?.isFetchingAll ?: false
                            )
                            _uiState.value = newState
                            if (newState.isSearchActive && newState.hasMore) {
                                fetchAllSongs()
                            }
                        } else {
                            val err = snapshot.error
                            if (err != null && !snapshot.isRefreshing) {
                                _uiState.value = CloudUiState.Error(err.toUserMessage(resourceProvider))
                            } else {
                                _uiState.value = CloudUiState.Loading
                            }
                        }
                    }
                }
        }
    }

    fun selectCloudPlatform(platform: MusicPlatform) {
        val effective = if (platform == MusicPlatform.KUGOU && !isKugouEnabled.value) MusicPlatform.NETEASE else platform
        if (_selectedCloudPlatform.value != effective) {
            exitSelection()
        }
        _selectedCloudPlatform.value = effective
        if (effective == MusicPlatform.KUGOU) {
            kugouCloudHolder?.selectPlatform(MusicPlatform.KUGOU)
            kugouCloudHolder?.load(refresh = true)
        }
    }

    fun loadKugou(refresh: Boolean = false) {
        kugouCloudHolder?.load(refresh = refresh)
    }

    fun loadMoreKugou() {
        kugouCloudHolder?.loadMore()
    }

    fun playKugouTrack(target: UnifiedTrack, list: List<UnifiedTrack>) {
        if (list.isEmpty()) return
        val items = list.map(QueueItem::fromUnified)
        val index = list.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
        playerManager.playQueue(items, index, "酷狗云盘")
    }

    fun deleteKugouTrack(track: UnifiedCloudTrack, onComplete: () -> Unit = {}) {
        kugouCloudHolder?.delete(listOf(track)) { _ -> onComplete() }
    }

    // ======================= 上传 =======================

    fun startUpload(uris: List<Uri>) {
        if (uris.isEmpty()) return
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val intent = Intent(context, CloudUploadService::class.java).apply {
            action = ACTION_CLOUD_UPLOAD_ENQUEUE
            putParcelableArrayListExtra(EXTRA_CLOUD_UPLOAD_URIS, ArrayList(uris))
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun retryUpload(taskId: String) {
        val intent = Intent(context, CloudUploadService::class.java).apply {
            action = ACTION_CLOUD_UPLOAD_RETRY
            putExtra(EXTRA_CLOUD_UPLOAD_TASK_ID, taskId)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    private fun loadLikedSongIds() {
        viewModelScope.launch {
            loadLikedSongIdsUseCase()
        }
    }

    fun load() {
        fetchAllSongsJob?.cancel()
        loadMoreJob?.cancel()
        loadJob?.cancel()
        val store = cloudStore
        if (store != null) {
            loadJob = viewModelScope.launch {
                val accountKey = currentNeteaseAccountKey()
                store.refresh(CloudStoreKey(MusicPlatform.NETEASE, accountKey), force = true)
            }
            return
        }
        loadJob = viewModelScope.launch {
            val currentSuccess = _uiState.value as? CloudUiState.Success
            _uiState.value = CloudUiState.Loading
            cloudRepository.getCloudSongs(limit = PAGE_SIZE, offset = 0).first()
                .onSuccess { page ->
                    val newState = CloudUiState.Success(
                        songs = page.songs,
                        quota = page.quota,
                        hasMore = page.hasMore,
                        isSearchActive = currentSuccess?.isSearchActive ?: false,
                        searchQuery = currentSuccess?.searchQuery ?: ""
                    )
                    _uiState.value = newState
                    if (newState.isSearchActive && newState.hasMore) {
                        fetchAllSongs()
                    }
                }
                .onFailure { e ->
                    _uiState.value = CloudUiState.Error(e.toUserMessage(resourceProvider))
                }
        }
    }

    fun loadMore() {
        val state = _uiState.value as? CloudUiState.Success ?: return
        if (!state.hasMore || state.isLoadingMore || state.isSearchActive) return

        loadMoreJob = viewModelScope.launch {
            _uiState.value = state.copy(isLoadingMore = true)
            cloudRepository.getCloudSongs(limit = PAGE_SIZE, offset = state.songs.size).first()
                .onSuccess { page ->
                    val store = cloudStore
                    if (store != null) {
                        (_uiState.value as? CloudUiState.Success)?.let { latest ->
                            _uiState.value = latest.copy(isLoadingMore = false)
                        }
                        store.appendNeteasePage(currentNeteaseAccountKey(), page.songs, page.quota, page.hasMore)
                    } else {
                        _uiState.value = state.copy(
                            songs = state.songs + page.songs,
                            quota = page.quota,
                            hasMore = page.hasMore,
                            isLoadingMore = false
                        )
                    }
                }
                .onFailure { e ->
                    AppLogger.w(TAG, "加载更多失败", e)
                    val latest = _uiState.value as? CloudUiState.Success ?: state
                    _uiState.value = latest.copy(isLoadingMore = false)
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                }
        }
    }

    // 搜索开关
    fun toggleSearch() {
        val state = _uiState.value as? CloudUiState.Success ?: return
        val nextActive = !state.isSearchActive
        _uiState.value = state.copy(
            isSearchActive = nextActive,
            searchQuery = if (nextActive) state.searchQuery else ""
        )
        if (nextActive && state.hasMore) {
            fetchAllSongs()
        }
    }

    // 更新搜索关键词
    fun updateSearchQuery(query: String) {
        val state = _uiState.value as? CloudUiState.Success ?: return
        _uiState.value = state.copy(searchQuery = query)
        if (query.isNotEmpty() && state.hasMore) {
            fetchAllSongs()
        }
    }

    // 全量拉取云盘歌曲
    private fun fetchAllSongs() {
        if (fetchAllSongsJob?.isActive == true) return
        fetchAllSongsJob = viewModelScope.launch {
            val initialState = _uiState.value as? CloudUiState.Success ?: return@launch
            if (!initialState.hasMore) return@launch

            _uiState.value = initialState.copy(isFetchingAll = true)

            while (true) {
                val currentState = _uiState.value as? CloudUiState.Success ?: break
                if (!currentState.hasMore) break

                val offset = currentState.songs.size
                val result = cloudRepository.getCloudSongs(limit = BATCH_FETCH_SIZE, offset = offset).first()
                if (result.isSuccess) {
                    val page = result.getOrThrow()
                    val store = cloudStore
                    if (store != null) {
                        store.appendNeteasePage(currentNeteaseAccountKey(), page.songs, page.quota, page.hasMore)
                    } else {
                        val latestState = _uiState.value as? CloudUiState.Success ?: break
                        _uiState.value = latestState.copy(
                            songs = latestState.songs + page.songs,
                            quota = page.quota,
                            hasMore = page.hasMore
                        )
                    }
                    if (!page.hasMore) break
                } else {
                    break
                }
            }

            val finalState = _uiState.value as? CloudUiState.Success
            if (finalState != null) {
                _uiState.value = finalState.copy(isFetchingAll = false)
            }
        }
    }

    // 以当前可见列表为播放队列，从点击项开始播
    fun playSong(song: CloudSong) {
        val state = _uiState.value as? CloudUiState.Success ?: return
        val currentList = if (state.isSearchActive && state.searchQuery.isNotBlank()) {
            state.filteredSongs
        } else {
            state.songs
        }
        val queueItems = currentList.map { item ->
            QueueItem(
                songId = item.playSongId,
                title = item.name,
                artist = item.artist,
                coverUrl = item.coverUrl.orEmpty(),
                durationMs = item.durationMs
            )
        }
        val startIndex = currentList.indexOfFirst { it.songId == song.songId }.coerceAtLeast(0)
        playerManager.playQueue(queueItems, startIndex, "我的云盘")
    }

    // ======================= 三点菜单 / 删除 =======================

    fun openOptions(song: CloudSong) {
        _overlay.value = CloudOverlay.Options(song)
    }

    fun openKugouOptions(cloudTrack: UnifiedCloudTrack) {
        _overlay.value = CloudOverlay.KugouOptions(cloudTrack)
    }

    fun addKugouToPlayNext(cloudTrack: UnifiedCloudTrack) {
        _overlay.value = CloudOverlay.Hidden
        playerManager.addToPlayNext(listOf(QueueItem.fromUnified(cloudTrack.track)))
        viewModelScope.launch { _toastEvent.emit("已添加至下一首播放") }
    }

    fun toggleKugouLike(cloudTrack: UnifiedCloudTrack) {
        _overlay.value = CloudOverlay.Hidden
        val track = cloudTrack.track
        val displayId = track.toDisplayTrack().id
        val isLiked = (track.id in songLikeRepository.likedTrackIds.value) ||
            (displayId in songLikeRepository.likedSongIds.value)
        viewModelScope.launch {
            songLikeRepository.likeTrack(
                trackId = track.id,
                like = !isLiked,
                title = track.name,
                kugouMeta = track.kugouMeta,
                legacyExternalId = displayId,
                track = track
            ).first()
                .onSuccess {
                    _toastEvent.emit(if (!isLiked) "已添加到我喜欢的音乐" else "已从我喜欢的音乐中移除")
                }
                .onFailure { e ->
                    AppLogger.w(TAG, "切换酷狗云盘喜欢状态失败", e)
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                }
        }
    }

    fun openKugouAddToPlaylist(cloudTrack: UnifiedCloudTrack) {
        val displaySongId = cloudTrack.track.toDisplayTrack().id
        _overlay.value = CloudOverlay.KugouAddToPlaylist(cloudTrack, displaySongId)
        viewModelScope.launch {
            songCollectDelegate.prepareUnified(
                track = cloudTrack.track,
                likedSongIds = songLikeRepository.likedSongIds.value,
                displaySongIdOverride = displaySongId,
                onToast = { _toastEvent.emit(it) }
            )
        }
    }

    fun saveKugouAddToPlaylist(
        cloudTrack: UnifiedCloudTrack,
        items: List<PlaylistCollectItem>,
        silent: Boolean = false
    ) {
        viewModelScope.launch {
            songCollectDelegate.saveUnified(
                track = cloudTrack.track,
                items = items,
                likedSongIds = songLikeRepository.likedSongIds.value,
                onToast = { _toastEvent.emit(it) },
                onLikedChanged = { songLikeRepository.syncLikedSongIds(it) },
                silent = silent
            )
        }
    }

    fun createPlaylistAndAddKugouSong(name: String, cloudTrack: UnifiedCloudTrack) {
        viewModelScope.launch {
            songCollectDelegate.createAndAddUnified(
                name = name,
                track = cloudTrack.track,
                likedSongIds = songLikeRepository.likedSongIds.value,
                onToast = { _toastEvent.emit(it) }
            )
        }
    }

    fun downloadKugouTrack(cloudTrack: UnifiedCloudTrack, level: String) {
        songDownloader.enqueueSingle(cloudTrack.track.toDownloadTrackInfo(), level)
        viewModelScope.launch { _toastEvent.emit("已加入下载队列") }
    }

    fun dismissOverlay() {
        matchSearchJob?.cancel()
        _overlay.value = CloudOverlay.Hidden
    }

    // 喜欢是即时切换，不像添加到歌单/重新匹配那样需要跳到下一个浮层，直接收起面板
    fun toggleLike() {
        val song = (_overlay.value as? CloudOverlay.Options)?.song ?: return
        val isLike = song.playSongId !in songLikeRepository.likedSongIds.value
        _overlay.value = CloudOverlay.Hidden

        viewModelScope.launch {
            songLikeRepository.likeSong(song.playSongId, isLike).first()
                .onSuccess {
                    _toastEvent.emit(if (isLike) "已添加到我喜欢的音乐" else "已从我喜欢的音乐中移除")
                }
                .onFailure { e ->
                    AppLogger.w(TAG, "切换喜欢状态失败", e)
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                }
        }
    }

    fun requestDelete() {
        val song = (_overlay.value as? CloudOverlay.Options)?.song ?: return
        _overlay.value = CloudOverlay.DeleteConfirm(song)
    }

    fun confirmDelete() {
        val current = _overlay.value as? CloudOverlay.DeleteConfirm ?: return
        if (current.isDeleting) return

        viewModelScope.launch {
            _overlay.value = current.copy(isDeleting = true)
            val store = cloudStore
            val res = if (store != null) {
                store.deleteNeteaseSongs(currentNeteaseAccountKey(), listOf(current.song)) {
                    cloudRepository.deleteCloudSong(current.song.songId).first()
                }
            } else {
                cloudRepository.deleteCloudSong(current.song.songId).first().also { r ->
                    if (r.isSuccess) removeSongFromList(current.song)
                }
            }
            res.onSuccess {
                _overlay.value = CloudOverlay.Hidden
                _toastEvent.emit("已删除")
            }.onFailure { e ->
                AppLogger.w(TAG, "删除云盘歌曲失败", e)
                _overlay.value = current.copy(isDeleting = false)
                _toastEvent.emit(e.toUserMessage(resourceProvider))
            }
        }
    }

    private fun removeSongFromList(song: CloudSong) {
        val state = _uiState.value as? CloudUiState.Success ?: return
        _uiState.value = state.copy(
            songs = state.songs.filterNot { it.songId == song.songId },
            quota = state.quota.copy(
                usedBytes = (state.quota.usedBytes - song.fileSizeBytes).coerceAtLeast(0),
                totalCount = (state.quota.totalCount - 1).coerceAtLeast(0)
            )
        )
    }

    // ======================= 重新匹配 =======================

    fun openMatch() {
        val song = (_overlay.value as? CloudOverlay.Options)?.song ?: return
        _overlay.value = CloudOverlay.Match(song = song)
    }

    fun updateMatchQuery(query: String) {
        val current = _overlay.value as? CloudOverlay.Match ?: return
        _overlay.value = current.copy(query = query, confirmTarget = null)
        matchSearchJob?.cancel()

        if (query.isBlank()) {
            _overlay.value = (_overlay.value as? CloudOverlay.Match)?.copy(results = emptyList(), isSearching = false) ?: return
            return
        }

        matchSearchJob = viewModelScope.launch {
            delay(MATCH_SEARCH_DEBOUNCE_MS)
            _overlay.value = (_overlay.value as? CloudOverlay.Match)?.copy(isSearching = true) ?: return@launch
            searchRepository.search(query, SearchType.SONG, offset = 0, limit = 20).first()
                .onSuccess { result ->
                    val tracks = result.items.filterIsInstance<SearchResultItem.SongItem>().map { it.track }
                    _overlay.value = (_overlay.value as? CloudOverlay.Match)?.copy(
                        results = tracks,
                        isSearching = false
                    ) ?: return@onSuccess
                }
                .onFailure { e ->
                    AppLogger.w(TAG, "重新匹配搜索失败", e)
                    _overlay.value = (_overlay.value as? CloudOverlay.Match)?.copy(isSearching = false) ?: return@onFailure
                }
        }
    }

    fun selectMatchCandidate(track: Track) {
        val current = _overlay.value as? CloudOverlay.Match ?: return
        _overlay.value = current.copy(confirmTarget = track)
    }

    fun cancelMatchConfirm() {
        val current = _overlay.value as? CloudOverlay.Match ?: return
        _overlay.value = current.copy(confirmTarget = null)
    }

    fun confirmMatch() {
        val current = _overlay.value as? CloudOverlay.Match ?: return
        val target = current.confirmTarget ?: return
        if (current.isMatching) return

        viewModelScope.launch {
            val uid = userPreferences.userProfile.first()?.uid ?: return@launch
            _overlay.value = current.copy(isMatching = true)
            cloudRepository.matchCloudSong(userId = uid, songId = current.song.songId, adjustSongId = target.id).first()
                .onSuccess {
                    val store = cloudStore
                    if (store != null) {
                        store.updateNeteaseSongAfterMatch(currentNeteaseAccountKey(), current.song, target)
                    } else {
                        updateSongAfterMatch(current.song, target)
                    }
                    _overlay.value = CloudOverlay.Hidden
                    _toastEvent.emit("匹配成功")
                }
                .onFailure { e ->
                    AppLogger.w(TAG, "重新匹配失败", e)
                    _overlay.value = current.copy(isMatching = false)
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                }
        }
    }

    // ======================= 添加到歌单 =======================

    fun openAddToPlaylist() {
        val song = (_overlay.value as? CloudOverlay.Options)?.song ?: return
        _overlay.value = CloudOverlay.AddToPlaylist(song)
        viewModelScope.launch {
            songCollectDelegate.prepare(song.playSongId, songLikeRepository.likedSongIds.value) { _toastEvent.emit(it) }
        }
    }

    fun saveAddToPlaylist(songId: Long, items: List<PlaylistCollectItem>, silent: Boolean = false) {
        viewModelScope.launch {
            songCollectDelegate.save(
                songId = songId,
                items = items,
                silent = silent,
                likedSongIds = songLikeRepository.likedSongIds.value,
                onToast = { _toastEvent.emit(it) },
                onLikedChanged = { newLiked ->
                    songLikeRepository.syncLikedSongIds(newLiked)
                }
            )
        }
    }

    fun createPlaylistAndAddSong(name: String, songId: Long) {
        viewModelScope.launch {
            songCollectDelegate.createAndAdd(name, songId, songLikeRepository.likedSongIds.value) { _toastEvent.emit(it) }
        }
    }

    // 匹配接口不回显新数据，直接用选中的候选曲目信息更新本地这一行
    private fun updateSongAfterMatch(song: CloudSong, target: Track) {
        val state = _uiState.value as? CloudUiState.Success ?: return
        _uiState.value = state.copy(
            songs = state.songs.map {
                if (it.songId == song.songId) {
                    it.copy(
                        name = target.name,
                        artist = target.ar.joinToString(" / ") { artist -> artist.name },
                        coverUrl = target.al.picUrl.ifBlank { null },
                        isUnmatched = false,
                        playSongId = target.id
                    )
                } else {
                    it
                }
            }
        )
    }

    // ======================= 多选与批量操作 =======================

    fun enterSelection(firstId: Long? = null) {
        _selection.update { if (it.active) it else it.enter(firstId) }
    }

    fun toggleSelected(id: Long) {
        _selection.update { it.toggle(id) }
    }

    fun toggleSelectAll(visibleIds: List<Long>) {
        _selection.update { it.toggleAll(visibleIds) }
    }

    fun exitSelection() {
        _selection.value = TrackSelection()
    }

    private fun selectedNeteaseSongs(): List<CloudSong> {
        val songs = (_uiState.value as? CloudUiState.Success)?.songs ?: return emptyList()
        val ids = _selection.value.selectedIds
        return songs.filter { it.songId in ids }
    }

    private fun selectedKugouTracks(): List<UnifiedCloudTrack> {
        val tracks = (kugouUiState.value as? PlatformCloudUiState.Success)?.tracks ?: return emptyList()
        val ids = _selection.value.selectedIds
        return tracks.filter { it.track.toDisplayTrack().id in ids }
    }

    fun selectedDownloadSongIds(): List<Long> =
        if (_selectedCloudPlatform.value == MusicPlatform.KUGOU) {
            selectedKugouTracks().map { it.track.toDownloadTrackInfo().songId }
        } else {
            selectedNeteaseSongs().map { it.playSongId }
        }

    private fun CloudSong.toPlayTrack(): Track = Track(
        id = playSongId,
        name = name,
        ar = artist.split(" / ").filter { it.isNotBlank() }.map { Artist(name = it) },
        al = Album(name = album, picUrl = coverUrl.orEmpty()),
        dt = durationMs
    )

    fun batchPlayNext() {
        viewModelScope.launch {
            if (_selectedCloudPlatform.value == MusicPlatform.KUGOU) {
                val selected = selectedKugouTracks()
                if (selected.isEmpty()) return@launch
                playerManager.addToPlayNext(selected.map { QueueItem.fromUnified(it.track) })
                _toastEvent.emit("已添加 ${selected.size} 首歌曲至下一首播放")
                exitSelection()
            } else {
                val selected = selectedNeteaseSongs()
                if (selected.isEmpty()) return@launch
                val items = selected.map {
                    QueueItem(
                        songId = it.playSongId,
                        title = it.name,
                        artist = it.artist,
                        coverUrl = it.coverUrl.orEmpty(),
                        durationMs = it.durationMs
                    )
                }
                playerManager.addToPlayNext(items)
                _toastEvent.emit("已添加 ${items.size} 首歌曲至下一首播放")
                exitSelection()
            }
        }
    }

    private fun selectedBatchPayload(): Pair<List<Track>, Map<Long, UnifiedTrack>> =
        if (_selectedCloudPlatform.value == MusicPlatform.KUGOU) {
            val pairs = selectedKugouTracks().map { cloudTrack ->
                cloudTrack.track.toDisplayTrack() to cloudTrack.track
            }
            pairs.map { it.first } to pairs.associate { it.first.id to it.second }
        } else {
            selectedNeteaseSongs().map { it.toPlayTrack() } to emptyMap()
        }

    fun prepareImportTargets() {
        viewModelScope.launch {
            _importState.value = _importState.value.copy(isLoading = true)
            val neteaseItems = if (userPreferences.userProfile.first() != null) {
                trackBatchActions.loadTargetPlaylists(excludePlaylistId = null) { _toastEvent.emit(it) }
            } else {
                null
            }
            val unifiedItems = trackBatchActions.loadTargetUnifiedPlaylists(excludePlaylistId = null) {
                if (neteaseItems == null) _toastEvent.emit(it)
            }
            _importState.value = PlaylistImportState(
                items = neteaseItems ?: _importState.value.items,
                unifiedItems = unifiedItems ?: _importState.value.unifiedItems,
                isLoading = false
            )
        }
    }

    fun batchAddToPlaylist(targetPlaylistId: Long) {
        val (tracks, unifiedMap) = selectedBatchPayload()
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val ok = trackBatchActions.addToPlaylist(
                targetPlaylistId = targetPlaylistId,
                tracks = tracks,
                unifiedTracks = unifiedMap
            ) { _toastEvent.emit(it) }
            if (ok) exitSelection()
        }
    }

    fun batchAddToUnifiedPlaylist(targetPlaylistId: PlaylistId) {
        val (tracks, unifiedMap) = selectedBatchPayload()
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val ok = trackBatchActions.addToUnifiedPlaylist(
                targetPlaylistId = targetPlaylistId,
                tracks = tracks,
                unifiedTracks = unifiedMap
            ) { _toastEvent.emit(it) }
            if (ok) exitSelection()
        }
    }

    fun batchCreatePlaylistAndAdd(
        name: String,
        isPrivate: Boolean = false,
        targetPlatform: MusicPlatform = MusicPlatform.NETEASE
    ) {
        val (tracks, unifiedMap) = selectedBatchPayload()
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val ok = trackBatchActions.createPlaylistAndAdd(
                name = name,
                privacy = if (isPrivate) 10 else 0,
                tracks = tracks,
                unifiedTracks = unifiedMap,
                targetPlatform = targetPlatform
            ) { _toastEvent.emit(it) }
            if (ok) exitSelection()
        }
    }

    fun batchLike() {
        val (tracks, unifiedMap) = selectedBatchPayload()
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            if (trackBatchActions.like(tracks, unifiedMap) { _toastEvent.emit(it) } > 0) {
                exitSelection()
            }
        }
    }

    fun batchDownload(level: String) {
        viewModelScope.launch {
            if (_selectedCloudPlatform.value == MusicPlatform.KUGOU) {
                val selected = selectedKugouTracks()
                if (selected.isEmpty()) return@launch
                val result = songDownloader.enqueueBatch(
                    tracks = selected.map { it.track.toDownloadTrackInfo() },
                    level = level,
                    batchTag = "cloud_kugou",
                    batchLabel = "酷狗云盘"
                )
                _toastEvent.emit(result.toToastMessage())
                exitSelection()
            } else {
                val selected = selectedNeteaseSongs()
                if (selected.isEmpty()) return@launch
                val result = songDownloader.enqueueBatch(
                    tracks = selected.map { it.toDownloadTrackInfo() },
                    level = level,
                    batchTag = "cloud_netease",
                    batchLabel = "我的云盘"
                )
                _toastEvent.emit(result.toToastMessage())
                exitSelection()
            }
        }
    }

    fun batchDelete(onComplete: () -> Unit = {}) {
        if (_isBatchDeleting.value) return
        if (_selectedCloudPlatform.value == MusicPlatform.KUGOU) {
            val selected = selectedKugouTracks()
            if (selected.isEmpty()) {
                onComplete()
                return
            }
            _isBatchDeleting.value = true
            kugouCloudHolder?.delete(selected) { ok ->
                _isBatchDeleting.value = false
                if (ok) {
                    exitSelection()
                    onComplete()
                }
            } ?: run {
                _isBatchDeleting.value = false
                onComplete()
            }
            return
        }

        val selected = selectedNeteaseSongs()
        if (selected.isEmpty()) {
            onComplete()
            return
        }
        viewModelScope.launch {
            _isBatchDeleting.value = true
            var succeeded = 0
            var firstError: Throwable? = null
            val store = cloudStore
            val accountKey = if (store != null) currentNeteaseAccountKey() else ""
            for (song in selected) {
                val res = if (store != null) {
                    store.deleteNeteaseSongs(accountKey, listOf(song)) {
                        cloudRepository.deleteCloudSong(song.songId).first()
                    }
                } else {
                    cloudRepository.deleteCloudSong(song.songId).first().also { r ->
                        if (r.isSuccess) removeSongFromList(song)
                    }
                }
                res.onSuccess {
                    succeeded++
                }.onFailure { e ->
                    AppLogger.w(TAG, "批量删除云盘歌曲失败 songId=${song.songId}", e)
                    if (firstError == null) firstError = e
                }
            }
            _isBatchDeleting.value = false
            val failed = selected.size - succeeded
            _toastEvent.emit(
                when {
                    failed == 0 -> "已从云盘移除 $succeeded 首歌曲"
                    succeeded == 0 -> firstError?.toUserMessage(resourceProvider) ?: "删除失败"
                    else -> "已从云盘移除 $succeeded 首歌曲，$failed 首失败"
                }
            )
            if (succeeded > 0) {
                exitSelection()
                onComplete()
            }
        }
    }
}
