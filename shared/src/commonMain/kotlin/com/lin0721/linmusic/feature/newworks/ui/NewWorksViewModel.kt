package com.lin0721.linmusic.feature.newworks.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.AccountEvents
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.librarystore.LibraryListStore
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.platform.repository.UnifiedCollectedAlbum
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.core.ui.components.CollectPromptEvent
import com.lin0721.linmusic.core.ui.components.PlaylistCollectItem
import com.lin0721.linmusic.core.ui.components.PlaylistCollectState
import com.lin0721.linmusic.core.userplaylist.UserPlaylist
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepository
import com.lin0721.linmusic.feature.library.data.LibraryRepository
import com.lin0721.linmusic.feature.newworks.data.NewWorksRepository
import com.lin0721.linmusic.feature.newworks.domain.NewWorksQueue
import com.lin0721.linmusic.feature.newworks.domain.NewWorksRelease
import com.lin0721.linmusic.feature.newworks.domain.NewWorksTrack
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import com.lin0721.linmusic.feature.create.data.playlistPrivacyOf
import com.lin0721.linmusic.feature.playlist.domain.CreatePlaylistAndAddSongUseCase
import com.lin0721.linmusic.feature.playlist.domain.SongCollectDelegate
import com.lin0721.linmusic.feature.playlist.ui.PlaylistImportState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "NewWorksViewModel"
private const val PLAY_CONTEXT = "音乐新作"

class NewWorksViewModel(
    private val repository: NewWorksRepository,
    private val playbackController: PlaybackController,
    private val resourceProvider: ResourceProvider,
    private val playlistRepository: PlaylistRepository,
    private val userPlaylistRepository: UserPlaylistRepository,
    private val createPlaylistAndAddSongUseCase: CreatePlaylistAndAddSongUseCase,
    private val songCollectDelegate: SongCollectDelegate,
    private val songLikeRepository: SongLikeRepository,
    private val userPreferences: UserPreferences,
    private val libraryRepository: LibraryRepository,
    private val libraryListStore: LibraryListStore? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow<NewWorksUiState>(NewWorksUiState.Loading)
    val uiState: StateFlow<NewWorksUiState> = _uiState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    val collectState: StateFlow<PlaylistCollectState> = songCollectDelegate.state
    val collectPromptEvent: SharedFlow<CollectPromptEvent> = songCollectDelegate.collectPromptEvent

    private val _importState = MutableStateFlow(PlaylistImportState())
    val importState: StateFlow<PlaylistImportState> = _importState.asStateFlow()

    private val libraryAlbumIds = MutableStateFlow<Set<Long>>(emptySet())

    // 卡片按钮状态：已收藏专辑、已喜欢单曲、当前播放曲目
    val releaseStatus: StateFlow<NewWorksReleaseStatus> = combine(
        libraryAlbumIds,
        songLikeRepository.likedSongIds,
        playbackController.nowPlaying,
        playbackController.playWhenReady
    ) { albumIds, likedIds, nowPlaying, playing ->
        NewWorksReleaseStatus(albumIds, likedIds, nowPlaying?.songId, playing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), currentStatus())

    // 动作里直接读各来源的当前值，不依赖 releaseStatus 是否有订阅者
    private fun currentStatus() = NewWorksReleaseStatus(
        libraryAlbumIds.value,
        songLikeRepository.likedSongIds.value,
        playbackController.nowPlaying.value?.songId,
        playbackController.playWhenReady.value
    )

    private var cursor: Long = System.currentTimeMillis()
    private var loaded = false
    private var job: Job? = null

    // 连续播放中的新作队列：endIndex 是已入队的最后一条发布在列表里的下标，songIds 用于追加时去重
    private class FeedQueue(val endIndex: Int, val songIds: Set<Long>)

    private var feedQueue: FeedQueue? = null
    private var extending = false

    init {
        // 队列接近末尾、翻页结果到达、播放上下文变化时都重新判断是否要追加
        viewModelScope.launch {
            combine(
                playbackController.queue,
                playbackController.currentIndex,
                playbackController.playContext,
                _uiState
            ) { _, _, _, _ -> }.collect { maybeExtendQueue() }
        }
        viewModelScope.launch {
            AccountEvents.switched.collect {
                if (loaded) {
                    load()
                } else {
                    libraryAlbumIds.value = emptySet()
                }
            }
        }
    }

    // 首页音乐 tab 每次挂载都会调，避免切来切去重复请求
    fun loadIfNeeded() {
        if (!loaded) load()
    }

    fun load() {
        loaded = true
        // 刷新后列表下标整体作废，不再按旧下标追加
        feedQueue = null
        cursor = System.currentTimeMillis()
        job?.cancel()
        viewModelScope.launch { refreshLibraryAlbums() }
        job = viewModelScope.launch {
            _uiState.value = NewWorksUiState.Loading

            fetch("新发布") { repository.getReleases(cursor, firstRequest = true) }
                .onSuccess { page ->
                    cursor = page.nextCursor
                    _uiState.value = NewWorksUiState.Success(
                        releases = page.items.distinctByReleaseKey(),
                        hasMore = page.hasMore,
                        isLoadingMore = false
                    )
                }.onFailure { error ->
                    _uiState.value = NewWorksUiState.Error(error.toUserMessage(resourceProvider))
                }
        }
    }

    fun loadMore() {
        val current = _uiState.value
        if (current !is NewWorksUiState.Success || current.isLoadingMore || !current.hasMore) return

        job?.cancel()
        job = viewModelScope.launch {
            _uiState.value = current.copy(isLoadingMore = true)
            fetch("新发布-翻页") { repository.getReleases(cursor, firstRequest = false) }
                .onSuccess { page ->
                    cursor = page.nextCursor
                    val latest = _uiState.value
                    if (latest is NewWorksUiState.Success) {
                        _uiState.value = latest.copy(
                            releases = (latest.releases + page.items).distinctByReleaseKey(),
                            hasMore = page.hasMore,
                            isLoadingMore = false
                        )
                    }
                }
                .onFailure {
                    val latest = _uiState.value
                    if (latest is NewWorksUiState.Success) {
                        _uiState.value = latest.copy(isLoadingMore = false)
                    }
                }
        }
    }

    // 该发布正在播放时切换暂停/继续，否则从头播放该发布
    fun togglePlayRelease(release: NewWorksRelease) {
        if (currentStatus().containsNowPlaying(release)) {
            playbackController.togglePlayPause()
        } else {
            playRelease(release)
        }
    }

    // 从该发布起，按列表顺序（由新到旧）连续播放后面所有已加载的发布，专辑展开成逐首曲目；
    // 播到接近队列末尾时自动翻页并追加
    fun playRelease(release: NewWorksRelease) {
        viewModelScope.launch {
            val releases = (_uiState.value as? NewWorksUiState.Success)?.releases.orEmpty()
            val start = releases.indexOfFirst { it.isAlbum == release.isAlbum && it.id == release.id }
            val queued = if (start >= 0) releases.drop(start) else listOf(release)
            val tracks = NewWorksQueue.build(queued, emptySet(), ::resolveTracks)
            if (tracks.isEmpty()) return@launch
            feedQueue = if (start >= 0) FeedQueue(releases.lastIndex, tracks.map { it.id }.toSet()) else null
            playbackController.playQueue(tracks.map { it.toQueueItem() }, 0, PLAY_CONTEXT)
        }
    }

    private fun maybeExtendQueue() {
        val queue = feedQueue ?: return
        if (extending) return
        if (playbackController.playContext.value != PLAY_CONTEXT) {
            feedQueue = null
            return
        }
        if (!NewWorksQueue.shouldExtend(playbackController.queue.value.size, playbackController.currentIndex.value)) return

        val state = _uiState.value as? NewWorksUiState.Success ?: return
        val pending = state.releases.drop(queue.endIndex + 1)
        if (pending.isEmpty()) {
            if (state.hasMore && !state.isLoadingMore) loadMore()
            return
        }
        extending = true
        viewModelScope.launch {
            try {
                val tracks = NewWorksQueue.build(pending, queue.songIds, ::resolveTracks)
                // 补拉期间用户可能已切走队列或刷新了列表
                if (feedQueue === queue && playbackController.playContext.value == PLAY_CONTEXT) {
                    feedQueue = FeedQueue(state.releases.lastIndex, queue.songIds + tracks.map { it.id })
                    playbackController.appendToQueue(tracks.map { it.toQueueItem() })
                }
            } finally {
                extending = false
            }
            // 追加的全是重复曲目时队列没变，主动再判断一次，避免卡在队尾
            maybeExtendQueue()
        }
    }

    fun addToPlayNext(release: NewWorksRelease) {
        viewModelScope.launch {
            val tracks = resolveTracks(release)
            if (tracks.isEmpty()) return@launch
            playbackController.addToPlayNext(tracks.map { it.toQueueItem() })
            _toastEvent.emit(AppI18n.current.explore.newWorks.toastAddedToPlayNext)
        }
    }

    // 专辑 = 收藏/取消收藏专辑，单曲 = 喜欢/取消喜欢歌曲，按卡片当前状态反向切换
    fun toggleInLibrary(release: NewWorksRelease) {
        viewModelScope.launch {
            if (!ensureLoggedIn()) return@launch
            val inLibrary = currentStatus().isInLibrary(release)
            if (release.isAlbum) {
                val uid = userPreferences.userProfile.firstOrNull()?.uid
                val optimisticAlbum = if (!inLibrary) {
                    UnifiedCollectedAlbum(
                        id = AlbumId.netease(release.id),
                        name = release.title,
                        coverUrl = release.coverUrl,
                        artists = release.artistName.takeIf { it.isNotBlank() }
                            ?.let { listOf(UnifiedArtist(id = null, name = it)) }
                            .orEmpty(),
                        size = release.trackCount
                    )
                } else {
                    null
                }
                val result = if (uid != null && libraryListStore != null) {
                    libraryListStore.setAlbumSubscribed(
                        accountId = AccountId.netease(uid),
                        albumId = AlbumId.netease(release.id),
                        subscribe = !inLibrary,
                        optimisticItem = optimisticAlbum
                    ) { playlistRepository.subscribeAlbum(release.id, subscribe = !inLibrary).first() }
                } else {
                    playlistRepository.subscribeAlbum(release.id, subscribe = !inLibrary).first()
                }
                result.onSuccess {
                    libraryAlbumIds.update { if (inLibrary) it - release.id else it + release.id }
                    val s = AppI18n.current.explore.newWorks
                    _toastEvent.emit(if (inLibrary) s.toastAlbumUncollected else s.toastAlbumCollected)
                }.onFailure { e -> _toastEvent.emit(e.toUserMessage(resourceProvider)) }
            } else {
                // 喜欢状态由 SongLikeRepository 乐观更新并在失败时回滚
                songLikeRepository.likeSong(release.id, like = !inLibrary).firstOrNull()
                    ?.onSuccess {
                        val s = AppI18n.current.explore.newWorks
                        _toastEvent.emit(if (inLibrary) s.toastRemovedFromLiked else s.toastAddedToLiked)
                    }
                    ?.onFailure { e -> _toastEvent.emit(e.toUserMessage(resourceProvider)) }
            }
        }
    }

    // 一键收藏到“已点赞的歌曲”
    fun quickLike(songId: Long) {
        viewModelScope.launch {
            songCollectDelegate.quickLike(songId) { _toastEvent.emit(it) }
        }
    }

    // 已登录才回调 onReady（由界面据此打开弹层），未登录只提示
    fun prepareCollectDialog(songId: Long, onReady: () -> Unit) {
        viewModelScope.launch {
            if (!ensureLoggedIn()) return@launch
            onReady()
            songCollectDelegate.prepare(songId, songLikeRepository.likedSongIds.value) { _toastEvent.emit(it) }
        }
    }

    fun savePlaylistCollection(songId: Long, items: List<PlaylistCollectItem>, silent: Boolean = false) {
        viewModelScope.launch {
            songCollectDelegate.save(
                songId = songId,
                items = items,
                silent = silent,
                likedSongIds = songLikeRepository.likedSongIds.value,
                onToast = { _toastEvent.emit(it) },
                onLikedChanged = { songLikeRepository.syncLikedSongIds(it) }
            )
        }
    }

    fun createPlaylistAndAddSong(name: String, songId: Long) {
        viewModelScope.launch {
            songCollectDelegate.createAndAdd(name, songId, songLikeRepository.likedSongIds.value) { _toastEvent.emit(it) }
        }
    }

    // 拉取自建歌单（不含「我喜欢的音乐」）作为「加入歌单」的目标
    fun prepareImportTargets(onReady: () -> Unit) {
        viewModelScope.launch {
            val profile = userPreferences.userProfile.first()
            if (profile == null) {
                _toastEvent.emit(AppI18n.current.explore.newWorks.toastLoginRequired)
                return@launch
            }
            onReady()
            _importState.update { it.copy(isLoading = true) }
            val result = if (libraryListStore != null) {
                val acc = AccountId.netease(profile.uid)
                val cached = libraryListStore.observeUserPlaylists(acc).value.data
                val listResult = cached?.let { Result.success(it) }
                    ?: libraryListStore.refreshUserPlaylists(acc, force = false)
                listResult.map { list ->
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
            } else {
                userPlaylistRepository.getUserPlaylists(profile.uid).firstOrNull()
            }
            result
                ?.onSuccess { playlists ->
                    _importState.value = PlaylistImportState(
                        items = playlists.filter { it.userId == profile.uid && it.id != profile.uid },
                        isLoading = false
                    )
                }
                ?.onFailure { e ->
                    _importState.update { it.copy(isLoading = false) }
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                }
                ?: _importState.update { it.copy(isLoading = false) }
        }
    }

    fun addToPlaylist(release: NewWorksRelease, playlistId: Long) {
        viewModelScope.launch {
            val ids = resolveTracks(release).map { it.id }
            if (ids.isEmpty()) return@launch
            playlistRepository.manipulatePlaylistTracks("add", playlistId, ids).firstOrNull()
                ?.onSuccess { _toastEvent.emit(AppI18n.current.explore.newWorks.toastAddedTracksToPlaylist(ids.size)) }
                ?.onFailure { e -> _toastEvent.emit(e.toUserMessage(resourceProvider)) }
        }
    }

    fun createPlaylistAndAdd(release: NewWorksRelease, name: String, isPrivate: Boolean = false) {
        viewModelScope.launch {
            val ids = resolveTracks(release).map { it.id }
            if (ids.isEmpty()) return@launch
            createPlaylistAndAddSongUseCase(name, ids, playlistPrivacyOf(isPrivate)).firstOrNull()
                ?.onSuccess { _toastEvent.emit(AppI18n.current.explore.newWorks.toastCreatedPlaylistAndAdded(ids.size)) }
                ?.onFailure { e -> _toastEvent.emit(e.toUserMessage(resourceProvider)) }
        }
    }

    // 接口没内联曲目的专辑，点开操作时再按需补拉专辑详情
    private suspend fun resolveTracks(release: NewWorksRelease): List<NewWorksTrack> {
        if (release.tracks.isNotEmpty() || !release.isAlbum) return release.tracks
        val detail = runCatching { playlistRepository.getAlbumDetail(release.id).firstOrNull() }
            .getOrNull()
            ?.onFailure { e -> _toastEvent.emit(e.toUserMessage(resourceProvider)) }
            ?.getOrNull()
        return detail?.tracks.orEmpty().map { track ->
            NewWorksTrack(
                id = track.id,
                title = track.name,
                artistName = track.ar.joinToString(" / ") { it.name },
                coverUrl = track.al.picUrl.ifBlank { release.coverUrl }
            )
        }
    }

    // 已收藏专辑列表只用于卡片状态展示，失败或未登录时按空集处理
    private suspend fun refreshLibraryAlbums() {
        val profile = userPreferences.userProfile.first()
        if (profile == null) {
            libraryAlbumIds.value = emptySet()
            return
        }
        if (libraryListStore != null) {
            val acc = AccountId.netease(profile.uid)
            val cached = libraryListStore.observeCollectedAlbums(acc).value.data
            if (cached != null) {
                libraryAlbumIds.value = cached.mapNotNull { it.id.neteaseIdOrNull() }.toSet()
                return
            }
            libraryListStore.refreshCollectedAlbums(acc, force = false)
                .onSuccess { albums -> libraryAlbumIds.value = albums.mapNotNull { it.id.neteaseIdOrNull() }.toSet() }
                .onFailure { AppLogger.w(TAG, "收藏专辑列表加载失败", it) }
            return
        }
        libraryRepository.getCollectedAlbums().firstOrNull()
            ?.onSuccess { albums -> libraryAlbumIds.value = albums.map { it.id }.toSet() }
            ?.onFailure { AppLogger.w(TAG, "收藏专辑列表加载失败", it) }
    }

    private suspend fun ensureLoggedIn(): Boolean {
        if (userPreferences.userProfile.first() != null) return true
        _toastEvent.emit(AppI18n.current.explore.newWorks.toastLoginRequired)
        return false
    }

    private fun NewWorksTrack.toQueueItem() = QueueItem(id, title, artistName, coverUrl)

    // 单类请求的异常兜底，避免一类失败连累另一类结果丢失
    private suspend fun <T> fetch(label: String, block: suspend () -> Flow<Result<T>>): Result<T> =
        runCatching { block().firstOrNull() ?: Result.failure(IllegalStateException("$label 无响应")) }
            .getOrElse { e -> Result.failure(e) }
            .onFailure { AppLogger.w(TAG, "$label 加载失败", it) }

    // 真机实测：同一专辑会在单页内重复出现，翻页游标边界重叠时也会跨页重复——
    // 网格用 (isAlbum, id) 做 key，重复项会直接让 LazyVerticalGrid 崩溃，必须去重
    private fun List<NewWorksRelease>.distinctByReleaseKey(): List<NewWorksRelease> =
        distinctBy { it.isAlbum to it.id }
}
