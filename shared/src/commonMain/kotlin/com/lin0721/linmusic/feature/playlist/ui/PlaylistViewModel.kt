package com.lin0721.linmusic.feature.playlist.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.LoginSyncResult
import com.lin0721.linmusic.core.auth.SyncProfileAfterLoginUseCase
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.auth.UserProfile
import com.lin0721.linmusic.core.comment.data.CommentRepository
import com.lin0721.linmusic.core.comment.data.CommentSortType
import com.lin0721.linmusic.core.comment.domain.CommentComposerState
import com.lin0721.linmusic.core.comment.domain.CommentFloorState
import com.lin0721.linmusic.core.comment.domain.CommentsSectionController
import com.lin0721.linmusic.core.comment.ui.CommentsState
import com.lin0721.linmusic.core.download.SongDownloader
import com.lin0721.linmusic.core.download.recognition.DownloadRecognizer
import com.lin0721.linmusic.core.download.recognition.toRecognitionTarget
import com.lin0721.linmusic.core.download.toDownloadTrackInfo
import com.lin0721.linmusic.core.download.toToastMessage
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.MelodiaStrings
import com.lin0721.linmusic.core.librarystore.LibraryListStore
import com.lin0721.linmusic.core.librarystore.PlaylistContent
import com.lin0721.linmusic.core.librarystore.PlaylistContentKey
import com.lin0721.linmusic.core.librarystore.PlaylistContentStore
import com.lin0721.linmusic.core.librarystore.Snapshot
import com.lin0721.linmusic.core.model.CommentItem
import com.lin0721.linmusic.core.model.CommentUser
import com.lin0721.linmusic.core.model.PlaylistDetail
import com.lin0721.linmusic.core.model.PlaylistTrackId
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.model.isLikedSongsPlaylist
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.offline.OfflinePlayability
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedPlaylist
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.CommentTarget
import com.lin0721.linmusic.core.platform.repository.PlatformAlbumRouter
import com.lin0721.linmusic.core.platform.repository.PlatformCommentRouter
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRouter
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRouter
import com.lin0721.linmusic.core.platform.repository.PlatformPlaylistRouter
import com.lin0721.linmusic.core.platform.repository.PlatformSearchRouter
import com.lin0721.linmusic.core.platform.repository.UnifiedCollectedAlbum
import com.lin0721.linmusic.core.platform.repository.UnifiedRank
import com.lin0721.linmusic.core.platform.repository.UnifiedSearchResultItem
import com.lin0721.linmusic.core.platform.repository.UnifiedSearchType
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.platform.toDeterministicLegacyId
import com.lin0721.linmusic.core.platform.toDisplayPlaylistDetail
import com.lin0721.linmusic.core.platform.toDisplayTrack
import com.lin0721.linmusic.core.platform.toLegacyExternalTrackOrNull
import com.lin0721.linmusic.core.platform.toUnified
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.playlistexternal.PlaylistCoverMeta
import com.lin0721.linmusic.core.playlistexternal.PlaylistCoverResolver
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalEntry
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalTrackStore
import com.lin0721.linmusic.core.playlistexternal.PlaylistUnifiedEntry
import com.lin0721.linmusic.core.playlistexternal.ResolvedPlaylistCover
import com.lin0721.linmusic.core.playlistexternal.likedExternalKey
import com.lin0721.linmusic.core.playlistexternal.mergeExternalTracks
import com.lin0721.linmusic.core.playlistexternal.mergeUnifiedPlaylistTracks
import com.lin0721.linmusic.core.playlistexternal.toQueueItem
import com.lin0721.linmusic.core.playlistexternal.toTrackIds
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationBus
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationEvent
import com.lin0721.linmusic.core.plugin.PluginContent
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.songlike.LoadLikedSongIdsUseCase
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.core.songquality.SongQualityCache
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.components.CollectPromptEvent
import com.lin0721.linmusic.core.ui.components.PlaylistCollectItem
import com.lin0721.linmusic.core.ui.components.PlaylistCollectState
import com.lin0721.linmusic.feature.create.data.playlistPrivacyOf
import com.lin0721.linmusic.feature.home.data.DailySong
import com.lin0721.linmusic.feature.home.data.HomeRepository
import com.lin0721.linmusic.feature.library.data.LibraryRepository
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import com.lin0721.linmusic.feature.playlist.domain.CreatePlaylistAndAddSongUseCase
import com.lin0721.linmusic.feature.playlist.domain.SongCollectDelegate
import com.lin0721.linmusic.feature.playlist.domain.TrackBatchActionsDelegate
import com.lin0721.linmusic.feature.playlist.domain.UpdatePlaylistCoverUseCase
import com.lin0721.linmusic.feature.playlist.domain.pendingTrackIds
import com.lin0721.linmusic.feature.playlist.domain.withLoadedTracks
import com.lin0721.linmusic.feature.playlist.presentation.TrackSelection
import com.lin0721.linmusic.feature.search.data.SearchRepository
import com.lin0721.linmusic.feature.search.domain.SearchResultItem
import com.lin0721.linmusic.feature.search.domain.SearchType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// 歌单曲目分页补全每批数量，对齐服务端 song/detail 单次上限
private const val TRACK_PAGE_SIZE = 1000
const val KUGOU_DAILY_RECOMMEND_ID = "kugou_daily"
const val KUGOU_RANK_ENTITY_PREFIX = "kugou_rank:"

private const val HEX_CHARS = "0123456789abcdef"

private fun encodeHexUtf8(text: String): String {
    val bytes = text.encodeToByteArray()
    val sb = StringBuilder(bytes.size * 2)
    for (b in bytes) {
        val v = b.toInt() and 0xFF
        sb.append(HEX_CHARS[v ushr 4])
        sb.append(HEX_CHARS[v and 0x0F])
    }
    return sb.toString()
}

private fun decodeHexUtf8(hex: String): String {
    if (hex.length % 2 != 0) return ""
    val out = ByteArray(hex.length / 2)
    for (i in out.indices) {
        val hi = hex[i * 2].digitToIntOrNull(16) ?: return ""
        val lo = hex[i * 2 + 1].digitToIntOrNull(16) ?: return ""
        out[i] = ((hi shl 4) or lo).toByte()
    }
    return out.decodeToString()
}

fun kugouRankEntityId(rank: UnifiedRank): String =
    "$KUGOU_RANK_ENTITY_PREFIX${rank.rawRankId}:${rank.rankCid}:${encodeHexUtf8(rank.name)}"

internal data class ParsedKugouRankEntity(
    val rawRankId: Long,
    val rankCid: Long,
    val name: String
)

internal fun parseKugouRankEntityId(entityId: String): ParsedKugouRankEntity? {
    if (!entityId.startsWith(KUGOU_RANK_ENTITY_PREFIX)) return null
    val parts = entityId.removePrefix(KUGOU_RANK_ENTITY_PREFIX).split(':', limit = 3)
    if (parts.size < 2) return null
    val rawRankId = parts[0].toLongOrNull() ?: return null
    val rankCid = parts[1].toLongOrNull() ?: 0L
    val name = parts.getOrNull(2)?.let(::decodeHexUtf8).orEmpty().ifBlank { AppI18n.current.playlist.kugouRankDefaultName }
    return ParsedKugouRankEntity(rawRankId = rawRankId, rankCid = rankCid, name = name)
}

class PlaylistViewModel(
    private val songCollectDelegate: SongCollectDelegate,
    private val syncProfileAfterLoginUseCase: SyncProfileAfterLoginUseCase,
    private val loadLikedSongIdsUseCase: LoadLikedSongIdsUseCase,
    private val homeRepository: HomeRepository,
    private val libraryRepository: LibraryRepository,
    private val commentRepository: CommentRepository,
    private val playlistRepository: PlaylistRepository,
    private val songLikeRepository: SongLikeRepository,
    private val playbackRepository: PlaybackRepository,
    private val createPlaylistAndAddSongUseCase: CreatePlaylistAndAddSongUseCase,
    private val updatePlaylistCoverUseCase: UpdatePlaylistCoverUseCase,
    val playerManager: PlaybackController,
    private val userPreferences: UserPreferences,
    private val resourceProvider: ResourceProvider,
    private val playlistMutationBus: PlaylistMutationBus,
    private val searchRepository: SearchRepository,
    private val songDownloadManager: SongDownloader,
    private val offlinePlayability: OfflinePlayability,
    private val trackBatchActions: TrackBatchActionsDelegate,
    private val externalStore: PlaylistExternalTrackStore,
    private val pluginContent: PluginContent,
    private val downloadRecognizer: DownloadRecognizer,
    private val songQualityCache: SongQualityCache? = null,
    private val platformPlaylistRouter: PlatformPlaylistRouter? = null,
    private val platformAlbumRouter: PlatformAlbumRouter? = null,
    private val platformCommentRouter: PlatformCommentRouter? = null,
    private val platformLibraryRouter: PlatformLibraryRouter? = null,
    private val platformSearchRouter: PlatformSearchRouter? = null,
    private val settingsPreferences: SettingsPreferences? = null,
    private val platformDiscoverRouter: PlatformDiscoverRouter? = null,
    private val playlistContentStore: PlaylistContentStore? = null,
    private val libraryListStore: LibraryListStore? = null
) : ViewModel() {

    private val contentStore: PlaylistContentStore by lazy {
        playlistContentStore ?: PlaylistContentStore(
            playlistRepository = playlistRepository,
            platformPlaylistRouter = platformPlaylistRouter,
            platformAlbumRouter = platformAlbumRouter,
            userPreferences = userPreferences,
            scope = viewModelScope
        )
    }

    private var allRecommendedTracks = listOf<Track>()
    private var currentRecIndex = 0

    private var isAlbumMode = false
    private var loadJob: Job? = null
    // 起播/下载前补全全部曲目的任务，切换歌单时需一并取消，避免补全完成后误播上一个歌单
    private var fullTrackJob: Job? = null
    // 先播后补的补全任务不随页面销毁取消
    private val queueFillScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var queueFillJob: Job? = null

    val currentPlatform: StateFlow<MusicPlatform> = userPreferences.currentPlatform.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MusicPlatform.NETEASE
    )

    // 内部只保存远端基础曲目，跨平台/外部混排歌曲在 uiState 中动态合并展示
    private val _uiState = MutableStateFlow<PlaylistUiState>(PlaylistUiState.Loading)
    private val _syntheticErrorResolver = MutableStateFlow<((MelodiaStrings) -> String)?>(null)

    private fun setUiLoading() {
        _syntheticErrorResolver.value = null
        _uiState.value = PlaylistUiState.Loading
    }

    private fun setUiSuccess(state: PlaylistUiState.Success) {
        _syntheticErrorResolver.value = null
        _uiState.value = state
    }

    private fun setUiError(message: String) {
        _syntheticErrorResolver.value = null
        _uiState.value = PlaylistUiState.Error(message)
    }

    private fun setSyntheticError(resolver: (MelodiaStrings) -> String) {
        _syntheticErrorResolver.value = resolver
        _uiState.value = PlaylistUiState.Error(resolver(AppI18n.current))
    }

    private fun localizeSyntheticPlaylist(state: PlaylistUiState, strings: MelodiaStrings): PlaylistUiState {
        if (state !is PlaylistUiState.Success) return state
        val p = strings.playlist
        return when {
            state.playlist.id == -1L -> state.copy(
                playlist = state.playlist.copy(
                    name = p.dailyRecommendTitle,
                    description = p.neteaseDailyDescription
                )
            )
            state.entityId == KUGOU_DAILY_RECOMMEND_ID -> state.copy(
                playlist = state.playlist.copy(
                    name = p.dailyRecommendTitle,
                    description = p.kugouDailyDescription
                )
            )
            state.playlist.id == -2L -> state.copy(
                playlist = state.playlist.copy(
                    name = p.listenRankTitle,
                    description = p.listenRankDescription
                )
            )
            else -> state
        }
    }

    private val externalEntries = MutableStateFlow<List<PlaylistExternalEntry>>(emptyList())
    private val unifiedExternalEntries = MutableStateFlow<List<PlaylistUnifiedEntry>>(emptyList())
    private val _baseUnifiedTracks = MutableStateFlow<List<UnifiedTrack>>(emptyList())
    private val _baseKugouTracks = MutableStateFlow<List<UnifiedTrack>>(emptyList())
    private var kugouPlaylistTrackAddedAt: Map<TrackId, Long> = emptyMap()
    private var externalJob: Job? = null
    // 当前歌单的外部歌曲在本机存储里的 key，「我喜欢的音乐」用账号派生 key；不支持混排时为 null
    private var externalKey: Long? = null
    private var externalPlaylistId: PlaylistId? = null
    private var currentNeteaseIsLiked: Boolean = false

    val uiState: StateFlow<PlaylistUiState> = combine(
        _uiState,
        externalEntries,
        unifiedExternalEntries,
        externalStore.allCoverMeta,
        combine(_syntheticErrorResolver, AppI18n.stringsFlow) { resolver, strings -> resolver to strings }
    ) { state, entries, unifiedEntries, coverMeta, (errorResolver, strings) ->
        val resolved = when {
            state is PlaylistUiState.Error && errorResolver != null ->
                PlaylistUiState.Error(errorResolver(strings))
            state !is PlaylistUiState.Success -> state
            state.platform == MusicPlatform.KUGOU -> withKugouUnifiedExternalTracks(state, unifiedEntries, coverMeta)
            else -> withExternalTracks(state, mergeExternalEntries(entries, unifiedEntries), coverMeta)
        }
        localizeSyntheticPlaylist(resolved, strings)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PlaylistUiState.Loading)

    private fun buildUnifiedTrackMap(
        base: List<UnifiedTrack> = _baseUnifiedTracks.value,
        entries: List<PlaylistUnifiedEntry> = unifiedExternalEntries.value
    ): Map<Long, UnifiedTrack> {
        val map = LinkedHashMap<Long, UnifiedTrack>()
        base.forEach { t -> map[t.toDisplayTrack().id] = t }
        entries.forEach { e -> map[e.track.toDisplayTrack().id] = e.track }
        return map
    }

    // 当前歌单的完整跨平台 UnifiedTrack 索引，保留 trackId 与 kugouMeta
    val unifiedTracks: StateFlow<Map<Long, UnifiedTrack>> = combine(_baseUnifiedTracks, unifiedExternalEntries) { base, entries ->
        buildUnifiedTrackMap(base, entries)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    // 当前歌单里的外部平台歌曲，按展示用的 Track.id 索引，界面据此显示平台角标、隐藏网易云专属操作
    val externalTracks: StateFlow<Map<Long, ExternalTrack>> = combine(externalEntries, unifiedExternalEntries) { entries, unifiedEntries ->
        val map = LinkedHashMap<Long, ExternalTrack>()
        unifiedEntries.forEach { entry ->
            entry.track.toLegacyExternalTrackOrNull()?.let { ext ->
                map[ext.queueSongId] = ext
            }
        }
        entries.forEach { map[it.track.queueSongId] = it.track }
        map
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    // 离线时本机没有音频的曲目，列表据此置灰；在线时恒为空
    val unplayableIds: StateFlow<Set<Long>> = combine(
        offlinePlayability.online,
        uiState.map { state -> (state as? PlaylistUiState.Success)?.playlist?.tracks?.map { it.id } }.distinctUntilChanged()
    ) { _, ids -> ids }
        .map { ids -> if (ids == null) emptySet() else offlinePlayability.unplayableIds(ids) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    val userProfile = userPreferences.userProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val kugouAccount = userPreferences.activeAccountOf(MusicPlatform.KUGOU).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val isKugouEnabled: StateFlow<Boolean> = (settingsPreferences?.kugouPlatformEnabled ?: flowOf(true)).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val likedSongIds: StateFlow<Set<Long>> = songLikeRepository.likedSongIds

    val collectState: StateFlow<PlaylistCollectState> = songCollectDelegate.state
    val collectPromptEvent: SharedFlow<CollectPromptEvent> = songCollectDelegate.collectPromptEvent

    private val commentsController = CommentsSectionController(
        scope = viewModelScope,
        repository = commentRepository,
        onToast = { message -> _toastEvent.emit(message) },
        resourceProvider = resourceProvider,
        platformCommentRouter = platformCommentRouter
    )
    val commentsState: StateFlow<CommentsState> = commentsController.commentsState
    val composerState: StateFlow<CommentComposerState> = commentsController.composerState
    val floorState: StateFlow<CommentFloorState> = commentsController.floorState

    // 历史日推（每日推荐/听歌排行）浏览状态
    private val _historyRecommendState = MutableStateFlow(HistoryRecommendState())
    val historyRecommendState: StateFlow<HistoryRecommendState> = _historyRecommendState.asStateFlow()

    // "添加到歌单"批量导入目标选择状态
    private val _importState = MutableStateFlow(PlaylistImportState())
    val importState: StateFlow<PlaylistImportState> = _importState.asStateFlow()

    // 歌曲多选状态，按歌曲 id 记录，仅对当前歌单已加载的曲目生效
    private val _selection = MutableStateFlow(TrackSelection())
    val selection: StateFlow<TrackSelection> = _selection.asStateFlow()

    // 编辑歌单信息（名称/简介/封面）整体保存中的状态，供弹窗禁用保存按钮并显示进度
    private val _isSavingInfo = MutableStateFlow(false)
    val isSavingInfo: StateFlow<Boolean> = _isSavingInfo.asStateFlow()

    // 已比对过本地文件的曲目，分页补全时只比对新增部分
    private val recognizedTrackIds = HashSet<Long>()

    init {
        loadLikedSongIds()
        observeTracksForLocalFiles()
        observeKugouLifecycle()
    }

    private fun isViewingKugouContent(): Boolean {
        if ((_uiState.value as? PlaylistUiState.Success)?.platform == MusicPlatform.KUGOU) return true
        val target = requestedEntityId ?: return false
        if (target == KUGOU_DAILY_RECOMMEND_ID || target.startsWith(KUGOU_RANK_ENTITY_PREFIX)) return true
        return (PlaylistId.parseOrNull(target)?.platform ?: AlbumId.parseOrNull(target)?.platform) == MusicPlatform.KUGOU
    }

    private fun observeKugouLifecycle() {
        settingsPreferences?.kugouPlatformEnabled
            ?.drop(1)
            ?.onEach { enabled ->
                if (!enabled && isViewingKugouContent()) {
                    loadJob?.cancel()
                    fullTrackJob?.cancel()
                    stopExternalTracks()
                    _baseUnifiedTracks.value = emptyList()
                    _baseKugouTracks.value = emptyList()
                    kugouPlaylistTrackAddedAt = emptyMap()
                    activeKugouPlaylist = null
                    kugouRemoteTrackCount = 0
                    resetKugouRankPagination()
                    setSyntheticError { it.playlist.toastKugouDisabled }
                }
            }
            ?.launchIn(viewModelScope)

        userPreferences.activeAccountOf(MusicPlatform.KUGOU)
            .map { it?.accountId }
            .distinctUntilChanged()
            .drop(1)
            .onEach {
                if (isViewingKugouContent() && (settingsPreferences?.kugouPlatformEnabled?.first() ?: true)) {
                    val storeKey = activeStoreKey
                    if (storeKey != null) {
                        contentStore.markDirty(storeKey)
                    } else {
                        val target = requestedEntityId ?: return@onEach
                        loadEntity(target, isAlbum = isAlbumMode)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    internal fun buildKugouTrackAddedAt(
        tracks: List<UnifiedTrack>,
        previous: Map<TrackId, Long> = emptyMap(),
        nowMs: Long = System.currentTimeMillis()
    ): Map<TrackId, Long> {
        if (tracks.isEmpty()) return emptyMap()
        val raw = tracks.map { track ->
            track.kugouMeta?.playlistAddTimeMs?.takeIf { it > 0L }
                ?: previous[track.id]?.takeIf { it > 0L }
                ?: 0L
        }
        if (raw.all { it <= 0L }) {
            return tracks.mapIndexed { index, track ->
                track.id to (nowMs - index * 1000L).coerceAtLeast(1L)
            }.toMap()
        }
        val result = LinkedHashMap<TrackId, Long>(tracks.size)
        tracks.forEachIndexed { index, track ->
            val direct = raw[index]
            val resolved = if (direct > 0L) {
                direct
            } else {
                val prevIdx = (index - 1 downTo 0).firstOrNull { raw[it] > 0L }
                val nextIdx = (index + 1 until raw.size).firstOrNull { raw[it] > 0L }
                when {
                    prevIdx != null -> (raw[prevIdx] - (index - prevIdx) * 1000L).coerceAtLeast(1L)
                    nextIdx != null -> raw[nextIdx] + (nextIdx - index) * 1000L
                    else -> (nowMs - index * 1000L).coerceAtLeast(1L)
                }
            }
            result[track.id] = resolved
        }
        return result
    }

    // 曲目加载后把本地已有的同名文件补登记为已下载
    private fun observeTracksForLocalFiles() {
        viewModelScope.launch(Dispatchers.Default) {
            _uiState.collect { state ->
                val tracks = (state as? PlaylistUiState.Success)?.playlist?.tracks ?: return@collect
                val fresh = tracks.filter { it.id > 0 && recognizedTrackIds.add(it.id) }
                if (fresh.isNotEmpty()) downloadRecognizer.recognize(fresh.map { it.toRecognitionTarget() })
            }
        }
    }

    fun loadLikedSongIds() {
        viewModelScope.launch {
            loadLikedSongIdsUseCase()
        }
    }

    private var requestedPlaylistId: Long? = null
    private var requestedEntityId: String? = null
    private var activeStoreKey: PlaylistContentKey? = null
    private var recommendationsLoadedForId: Long? = null
    private var albumSubscribedCheckedId: Long? = null
    private var lastHandledSnapshotError: Throwable? = null
    private var activeKugouPlaylist: com.lin0721.linmusic.core.platform.UnifiedPlaylist? = null
    private var kugouRemoteTrackCount: Int = 0
    private var activeKugouRank: UnifiedRank? = null
    private var kugouRankHasMore: Boolean = false
    private var kugouRankNextPage: Int = 1

    private fun resetKugouRankPagination() {
        activeKugouRank = null
        kugouRankHasMore = false
        kugouRankNextPage = 1
    }

    // 页面重新进入组合（如从详情页返回）时复用已有数据，仅未加载或失败时才请求
    fun loadPlaylistIfNeeded(id: Long, isAlbum: Boolean = false) {
        val state = _uiState.value
        val inProgressOrLoaded = state is PlaylistUiState.Loading || state is PlaylistUiState.Success
        if (requestedPlaylistId == id && isAlbumMode == isAlbum && inProgressOrLoaded) return
        loadPlaylist(id, isAlbum)
    }

    // 按跨平台 entityId（"kugou:..."、或纯数字网易云 ID）加载歌单/专辑
    fun loadEntityIfNeeded(entityId: String, isAlbum: Boolean = false) {
        val legacyId = entityId.toLongOrNull()
        if (legacyId != null) {
            loadPlaylistIfNeeded(legacyId, isAlbum)
            return
        }
        val state = _uiState.value
        val inProgressOrLoaded = state is PlaylistUiState.Loading || state is PlaylistUiState.Success
        if (requestedEntityId == entityId && isAlbumMode == isAlbum && inProgressOrLoaded) return
        loadEntity(entityId, isAlbum)
    }

    fun loadEntity(entityId: String, isAlbum: Boolean = false) {
        val legacyId = entityId.toLongOrNull()
        if (legacyId != null) {
            requestedEntityId = entityId
            loadPlaylist(legacyId, isAlbum)
            return
        }
        if (requestedEntityId != entityId) {
            _selection.value = TrackSelection()
            stopExternalTracks()
            recommendationsLoadedForId = null
            albumSubscribedCheckedId = null
        }
        requestedEntityId = entityId
        isAlbumMode = isAlbum
        currentNeteaseIsLiked = false
        allRecommendedTracks = emptyList()
        _baseUnifiedTracks.value = emptyList()
        _baseKugouTracks.value = emptyList()
        kugouPlaylistTrackAddedAt = emptyMap()
        activeKugouPlaylist = null
        kugouRemoteTrackCount = 0
        resetKugouRankPagination()
        lastHandledSnapshotError = null
        loadJob?.cancel()
        fullTrackJob?.cancel()

        if (entityId == KUGOU_DAILY_RECOMMEND_ID) {
            activeStoreKey = null
            setUiLoading()
            requestedPlaylistId = KUGOU_DAILY_RECOMMEND_ID.hashCode().toLong()
            loadJob = viewModelScope.launch {
                loadKugouDailyTracks()
            }
            return
        }

        parseKugouRankEntityId(entityId)?.let { parsedRank ->
            activeStoreKey = null
            setUiLoading()
            requestedPlaylistId = entityId.hashCode().toLong()
            loadJob = viewModelScope.launch {
                loadKugouRankTracks(entityId, parsedRank)
            }
            return
        }

        val parsedAlbum = if (isAlbum) AlbumId.parseOrNull(entityId) else null
        val parsedPlaylist = if (!isAlbum) PlaylistId.parseOrNull(entityId) else null
        val platform = parsedAlbum?.platform ?: parsedPlaylist?.platform

        if (platform != MusicPlatform.KUGOU) {
            activeStoreKey = null
            setSyntheticError { it.playlist.unsupportedEntityError(entityId) }
            return
        }

        val key = if (isAlbum) {
            parsedAlbum?.let { PlaylistContentKey.Album(it) }
        } else {
            parsedPlaylist?.let { PlaylistContentKey.Playlist(it) }
        } ?: return

        loadJob = viewModelScope.launch {
            val enabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
            if (!enabled) {
                activeStoreKey = null
                setSyntheticError { it.playlist.toastKugouDisabled }
                return@launch
            }
            if (isAlbum && platformAlbumRouter == null) {
                activeStoreKey = null
                setSyntheticError { it.playlist.kugouAlbumServiceUnavailable }
                return@launch
            }
            if (!isAlbum && platformPlaylistRouter == null) {
                activeStoreKey = null
                setSyntheticError { it.playlist.kugouPlaylistServiceUnavailable }
                return@launch
            }
            observeContentStore(key)
        }
    }

    private suspend fun loadKugouDailyTracks() {
        val enabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
        if (!enabled) {
            setSyntheticError { it.playlist.toastKugouDisabled }
            return
        }
        val router = platformDiscoverRouter
        if (router == null) {
            setSyntheticError { it.playlist.kugouDailyServiceUnavailable }
            return
        }
        router.getDailyRecommendSongs(MusicPlatform.KUGOU).collect { result ->
            result.fold(
                onSuccess = { dailySongs ->
                    val unifiedList = dailySongs.map { it.track }
                    val displayTracks = unifiedList.map { it.toDisplayTrack() }
                    songQualityCache?.prefetchTracks(MusicPlatform.KUGOU, unifiedList)
                    _baseUnifiedTracks.value = unifiedList
                    val (artistIds, albumIds) = buildEntityIdMaps(unifiedList, emptyList())
                    val trackIdMap = buildTrackIdMap(unifiedList)
                    val legacyId = KUGOU_DAILY_RECOMMEND_ID.hashCode().toLong()
                    requestedPlaylistId = legacyId
                    val s = AppI18n.current.playlist
                    val detail = PlaylistDetail(
                        id = legacyId,
                        name = s.dailyRecommendTitle,
                        coverImgUrl = displayTracks.firstOrNull()?.al?.picUrl ?: "",
                        description = s.kugouDailyDescription,
                        playCount = 0L,
                        tracks = displayTracks,
                        trackCount = displayTracks.size
                    )
                    setUiSuccess(
                        PlaylistUiState.Success(
                            playlist = detail,
                            entityId = KUGOU_DAILY_RECOMMEND_ID,
                            platform = MusicPlatform.KUGOU,
                            artistEntityIds = artistIds,
                            albumEntityIds = albumIds,
                            isKugouDiscover = true,
                            trackIdByLegacyId = trackIdMap
                        )
                    )
                },
                onFailure = { error ->
                    setUiError(error.toUserMessage(resourceProvider))
                }
            )
        }
    }

    private suspend fun loadKugouRankTracks(entityId: String, parsed: ParsedKugouRankEntity) {
        val enabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
        if (!enabled) {
            setSyntheticError { it.playlist.toastKugouDisabled }
            return
        }
        val router = platformDiscoverRouter
        if (router == null) {
            setSyntheticError { it.playlist.kugouRankServiceUnavailable }
            return
        }
        val requestRank = UnifiedRank(
            platform = MusicPlatform.KUGOU,
            id = "kugou:rank:${parsed.rawRankId}",
            rawRankId = parsed.rawRankId,
            rankCid = parsed.rankCid,
            name = parsed.name,
            coverUrl = ""
        )
        router.getRankTracks(requestRank, page = 1, pageSize = 100).collect { result ->
            result.fold(
                onSuccess = { page ->
                    val unifiedList = page.tracks
                    val displayTracks = unifiedList.map { it.toDisplayTrack() }
                    songQualityCache?.prefetchTracks(MusicPlatform.KUGOU, unifiedList)
                    _baseUnifiedTracks.value = unifiedList
                    val (artistIds, albumIds) = buildEntityIdMaps(unifiedList, emptyList())
                    val trackIdMap = buildTrackIdMap(unifiedList)
                    val legacyId = entityId.hashCode().toLong()
                    requestedPlaylistId = legacyId
                    val detail = PlaylistDetail(
                        id = legacyId,
                        name = page.rank.name.ifBlank { parsed.name },
                        coverImgUrl = page.rank.coverUrl.ifBlank { displayTracks.firstOrNull()?.al?.picUrl.orEmpty() },
                        description = page.rank.intro.ifBlank { page.rank.updateFrequency },
                        playCount = 0L,
                        tracks = displayTracks,
                        trackCount = page.totalCount.coerceAtLeast(displayTracks.size)
                    )
                    activeKugouRank = page.rank
                    kugouRankHasMore = page.hasMore && page.tracks.isNotEmpty()
                    kugouRankNextPage = page.page + 1
                    setUiSuccess(
                        PlaylistUiState.Success(
                            playlist = detail,
                            entityId = entityId,
                            platform = MusicPlatform.KUGOU,
                            artistEntityIds = artistIds,
                            albumEntityIds = albumIds,
                            isKugouDiscover = true,
                            trackIdByLegacyId = trackIdMap
                        )
                    )
                },
                onFailure = { error ->
                    setUiError(error.toUserMessage(resourceProvider))
                }
            )
        }
    }

    fun loadPlaylist(id: Long, isAlbum: Boolean = false) {
        if (requestedPlaylistId != id || isAlbumMode != isAlbum) {
            _selection.value = TrackSelection()
            stopExternalTracks()
            recommendationsLoadedForId = null
            albumSubscribedCheckedId = null
        }
        requestedPlaylistId = id
        requestedEntityId = id.toString()
        activeKugouPlaylist = null
        kugouRemoteTrackCount = 0
        resetKugouRankPagination()
        _baseUnifiedTracks.value = emptyList()
        _baseKugouTracks.value = emptyList()
        kugouPlaylistTrackAddedAt = emptyMap()
        currentNeteaseIsLiked = false
        isAlbumMode = isAlbum
        allRecommendedTracks = emptyList()
        lastHandledSnapshotError = null
        loadJob?.cancel() // 取消之前的加载任务
        fullTrackJob?.cancel()
        if (id == -2L) {
            activeStoreKey = null
            setUiLoading()
            _historyRecommendState.update { it.copy(selectedDate = "最近一周") }
            loadJob = viewModelScope.launch {
                loadUserRecord(1)
            }
            return
        }
        if (id == -1L) {
            activeStoreKey = null
            setUiLoading()
            _historyRecommendState.update { it.copy(selectedDate = "今天") }
            loadJob = viewModelScope.launch {
                homeRepository.getDailyRecommendSongs().collect { result ->
                    result.fold(
                        onSuccess = { dailySongs ->
                            val tracks = dailySongs.map { song ->
                                Track(
                                    id = song.id,
                                    name = song.name,
                                    ar = song.ar,
                                    al = song.al,
                                    fee = song.fee,
                                    privilege = song.privilege,
                                    dt = song.dt
                                )
                            }
                            songQualityCache?.prefetch(tracks)
                            val s = AppI18n.current.playlist
                            val detail = PlaylistDetail(
                                id = -1L,
                                name = s.dailyRecommendTitle,
                                coverImgUrl = tracks.firstOrNull()?.al?.picUrl ?: "",
                                description = s.neteaseDailyDescription,
                                playCount = 0L,
                                tracks = tracks
                            )
                            setUiSuccess(PlaylistUiState.Success(detail))
                            allRecommendedTracks = emptyList()
                        },
                        onFailure = { error ->
                            setUiError(error.toUserMessage(resourceProvider))
                        }
                    )
                }
            }
            return
        }
        val key = if (isAlbum) {
            PlaylistContentKey.Album(AlbumId.netease(id))
        } else {
            PlaylistContentKey.Playlist(PlaylistId.netease(id))
        }
        loadJob = viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            observeContentStore(key)
        }
    }

    private suspend fun observeContentStore(key: PlaylistContentKey) {
        activeStoreKey = key
        val flow = contentStore.observe(key)
        if (flow.value.data == null) {
            setUiLoading()
        }
        flow.collect { snapshot ->
            if (activeStoreKey != key) return@collect
            applyContentSnapshot(key, snapshot)
        }
    }

    private suspend fun applyContentSnapshot(
        key: PlaylistContentKey,
        snapshot: Snapshot<PlaylistContent>
    ) {
        val content = snapshot.data
        if (content == null) {
            val err = snapshot.error
            if (err != null && !snapshot.isRefreshing) {
                setUiError(err.toUserMessage(resourceProvider))
            } else {
                setUiLoading()
            }
            return
        }

        val err = snapshot.error
        if (err != null && err !== lastHandledSnapshotError) {
            lastHandledSnapshotError = err
            _toastEvent.emit(err.toUserMessage(resourceProvider))
        }

        val currentSuccess = _uiState.value as? PlaylistUiState.Success
        val isSameTarget = currentSuccess?.playlist?.id == content.detail.id &&
            currentSuccess.platform == content.platform

        if (content.platform == MusicPlatform.NETEASE) {
            val detail = content.detail
            songQualityCache?.prefetch(detail.tracks)
            if (content.isAlbum) {
                val preservedSubscribed = if (isSameTarget) currentSuccess?.isSubscribed else null
                setUiSuccess(
                    PlaylistUiState.Success(
                        playlist = detail,
                        isSubscribed = preservedSubscribed ?: detail.subscribed,
                        pendingTrackIds = emptyList()
                    )
                )
                if (albumSubscribedCheckedId != detail.id) {
                    albumSubscribedCheckedId = detail.id
                    checkAlbumSubscribed(detail.id)
                }
            } else {
                val uid = if (detail.id > 0L) userPreferences.userProfile.first()?.uid else null
                val isLiked = uid != null &&
                    isLikedSongsPlaylist(detail.name, detail.id, uid) &&
                    (detail.creator?.userId == null || detail.creator.userId == 0L || detail.creator.userId == uid)
                val isOwned = uid != null && (detail.creator?.userId == uid || detail.id == uid || isLiked)
                currentNeteaseIsLiked = isLiked
                if (detail.id > 0L && isOwned) {
                    val pid = PlaylistId.netease(detail.id)
                    viewModelScope.launch {
                        val cachedMeta = externalStore.allCoverMeta.first()[pid]
                        val meta = PlaylistCoverResolver.resolveNeteaseDetailCover(
                            detail = detail,
                            mergedTracks = detail.tracks,
                            isLikedPlaylist = isLiked,
                            cachedMeta = cachedMeta
                        ).meta
                        externalStore.saveCoverMeta(pid, meta)
                    }
                }
                setUiSuccess(
                    PlaylistUiState.Success(
                        playlist = detail,
                        recommendedSongs = if (isSameTarget) currentSuccess?.recommendedSongs.orEmpty() else emptyList(),
                        isSubscribed = detail.subscribed,
                        pendingTrackIds = pendingTrackIds(detail),
                        isLoadingMoreTracks = if (isSameTarget) currentSuccess?.isLoadingMoreTracks == true else false
                    )
                )
                if (externalPlaylistId != PlaylistId.netease(detail.id)) {
                    observeExternalTracks(detail)
                }
                if (recommendationsLoadedForId != detail.id) {
                    recommendationsLoadedForId = detail.id
                    if (detail.tracks.isNotEmpty() && detail.id > 0L) {
                        loadRecommendations(detail.tracks)
                    } else {
                        allRecommendedTracks = emptyList()
                    }
                }
            }
            return
        }

        // 酷狗专辑
        if (content.isAlbum) {
            requestedPlaylistId = content.detail.id
            _baseUnifiedTracks.value = content.unifiedTracks
            songQualityCache?.prefetchTracks(MusicPlatform.KUGOU, content.unifiedTracks)
            setUiSuccess(
                PlaylistUiState.Success(
                    playlist = content.detail,
                    isSubscribed = content.detail.subscribed,
                    entityId = (key as PlaylistContentKey.Album).albumId.canonical,
                    platform = MusicPlatform.KUGOU,
                    artistEntityIds = content.artistEntityIds,
                    albumEntityIds = content.albumEntityIds,
                    trackIdByLegacyId = buildTrackIdMap(content.unifiedTracks)
                )
            )
            return
        }

        // 酷狗歌单
        val unifiedPlaylist = content.unifiedPlaylist ?: return
        val playlistId = unifiedPlaylist.id
        val localAtLoad = externalStore.entriesOf(playlistId).first()
        val localIds = localAtLoad.mapTo(HashSet()) { it.track.id }
        val baseRemote = unifiedPlaylist.tracks.filterNot { it.id in localIds }
        val removedLocalCount = unifiedPlaylist.tracks.size - baseRemote.size
        kugouRemoteTrackCount = (unifiedPlaylist.trackCount - removedLocalCount)
            .coerceAtLeast(baseRemote.size)
        val baseRemoteCover = resolveKugouRemoteCover(unifiedPlaylist, baseRemote)
        val basePlaylist = unifiedPlaylist.copy(
            coverUrl = baseRemoteCover,
            tracks = baseRemote,
            trackCount = kugouRemoteTrackCount
        )
        activeKugouPlaylist = basePlaylist
        saveKugouCoverMetaAsync(playlistId, baseRemoteCover, unifiedPlaylist.hasCustomCover, baseRemote)
        val displayDetail = basePlaylist.toDisplayPlaylistDetail()
        requestedPlaylistId = displayDetail.id
        kugouPlaylistTrackAddedAt = buildKugouTrackAddedAt(baseRemote, kugouPlaylistTrackAddedAt)
        _baseKugouTracks.value = baseRemote
        _baseUnifiedTracks.value = unifiedPlaylist.tracks
        songQualityCache?.prefetchTracks(MusicPlatform.KUGOU, unifiedPlaylist.tracks)
        val (artistIds, albumIds) = buildEntityIdMaps(unifiedPlaylist.tracks, unifiedPlaylist.artists)
        setUiSuccess(
            PlaylistUiState.Success(
                playlist = displayDetail,
                isSubscribed = unifiedPlaylist.subscribed,
                entityId = unifiedPlaylist.id.canonical,
                platform = MusicPlatform.KUGOU,
                creatorEntityId = unifiedPlaylist.creator?.id?.canonical,
                artistEntityIds = artistIds,
                albumEntityIds = albumIds,
                listVer = unifiedPlaylist.listVer,
                trackIdByLegacyId = buildTrackIdMap(unifiedPlaylist.tracks)
            )
        )
        if (externalPlaylistId != playlistId) {
            observeKugouExternalTracks(playlistId, displayDetail.id)
        }
    }

    private fun stopExternalTracks() {
        externalJob?.cancel()
        externalJob = null
        externalKey = null
        externalPlaylistId = null
        externalEntries.value = emptyList()
        unifiedExternalEntries.value = emptyList()
    }

    private fun observeExternalTracks(detail: PlaylistDetail) {
        if (detail.id <= 0L) return
        externalJob?.cancel()
        externalJob = viewModelScope.launch {
            val uid = userPreferences.userProfile.first()?.uid
            val key = if (uid != null && isLikedSongsPlaylist(detail.name, detail.id, uid)) likedExternalKey(uid) else detail.id
            val pid = PlaylistId.netease(detail.id)
            externalKey = key
            externalPlaylistId = pid
            combine(
                externalStore.entriesOf(key),
                externalStore.entriesOf(pid)
            ) { legacyEntries, unifiedEntries ->
                legacyEntries to unifiedEntries
            }.collect { (legacyEntries, unifiedEntries) ->
                if (requestedPlaylistId == detail.id) {
                    externalEntries.value = legacyEntries
                    unifiedExternalEntries.value = unifiedEntries
                    if (unifiedEntries.isNotEmpty()) {
                        launch { songQualityCache?.prefetchTracks(MusicPlatform.KUGOU, unifiedEntries.map { it.track }) }
                    }
                }
            }
        }
    }

    private fun observeKugouExternalTracks(playlistId: PlaylistId, legacyId: Long) {
        externalJob?.cancel()
        externalJob = viewModelScope.launch {
            externalPlaylistId = playlistId
            externalStore.entriesOf(playlistId).collect { entries ->
                if (requestedPlaylistId == legacyId) {
                    unifiedExternalEntries.value = entries
                }
            }
        }
    }

    private fun mergeExternalEntries(
        legacyEntries: List<PlaylistExternalEntry>,
        unifiedEntries: List<PlaylistUnifiedEntry>
    ): List<PlaylistExternalEntry> {
        if (unifiedEntries.isEmpty()) return legacyEntries
        val seenKeys = legacyEntries.mapTo(HashSet()) { it.track.queueSongId }
        val extra = unifiedEntries.mapNotNull { entry ->
            val ext = entry.track.toLegacyExternalTrackOrNull() ?: return@mapNotNull null
            if (seenKeys.add(ext.queueSongId)) PlaylistExternalEntry(ext, entry.addedAt) else null
        }
        return if (extra.isEmpty()) legacyEntries else legacyEntries + extra
    }

    private fun resolveKugouRemoteCover(
        unifiedPlaylist: UnifiedPlaylist,
        baseRemote: List<UnifiedTrack>
    ): String {
        if (unifiedPlaylist.hasCustomCover) return unifiedPlaylist.coverUrl
        return baseRemote.firstNotNullOfOrNull { track ->
            track.coverUrl.ifBlank { track.album?.coverUrl.orEmpty() }.takeIf { it.isNotBlank() }
        }.orEmpty()
    }

    private fun saveKugouCoverMetaAsync(
        playlistId: PlaylistId,
        baseRemoteCover: String,
        hasCustomCover: Boolean,
        baseRemote: List<UnifiedTrack>
    ) {
        viewModelScope.launch {
            val cachedMeta = externalStore.allCoverMeta.first()[playlistId]
            val meta = PlaylistCoverResolver.resolveKugouDetailCover(
                baseCoverUrl = baseRemoteCover,
                hasCustomCover = hasCustomCover,
                baseRemoteTracks = baseRemote,
                mergedTracks = baseRemote,
                cachedMeta = cachedMeta
            ).meta
            externalStore.saveCoverMeta(playlistId, meta)
        }
    }

    private fun withKugouUnifiedExternalTracks(
        state: PlaylistUiState.Success,
        entries: List<PlaylistUnifiedEntry>,
        coverMeta: Map<PlaylistId, PlaylistCoverMeta>
    ): PlaylistUiState {
        if (state.isReadOnlyKugou || isAlbumMode) return state
        val pid = PlaylistId.parseOrNull(state.entityId)
        val baseUnified = _baseKugouTracks.value
        val mergedUnified = if (entries.isEmpty()) {
            baseUnified
        } else {
            mergeUnifiedPlaylistTracks(
                baseTracks = baseUnified,
                trackAddedAt = kugouPlaylistTrackAddedAt,
                entries = entries,
                fullyLoaded = true
            )
        }
        val basePlaylist = activeKugouPlaylist
        val resolvedCover = if (basePlaylist != null && pid != null) {
            PlaylistCoverResolver.resolveKugouDetailCover(
                baseCoverUrl = basePlaylist.coverUrl,
                hasCustomCover = basePlaylist.hasCustomCover,
                baseRemoteTracks = baseUnified,
                mergedTracks = mergedUnified,
                cachedMeta = coverMeta[pid]
            ).resolved
        } else {
            ResolvedPlaylistCover(state.playlist.coverImgUrl, overlayLikedHeart = false)
        }
        if (entries.isEmpty()) {
            return if (resolvedCover.coverUrl == state.playlist.coverImgUrl && !state.overlayLikedHeart) {
                state
            } else {
                state.copy(
                    playlist = state.playlist.copy(coverImgUrl = resolvedCover.coverUrl),
                    overlayLikedHeart = false
                )
            }
        }
        val mergedDisplay = mergedUnified.map { it.toDisplayTrack() }
        val unseenCount = (mergedUnified.size - baseUnified.size).coerceAtLeast(0)
        val (artistIds, albumIds) = buildEntityIdMaps(mergedUnified, emptyList())
        return state.copy(
            playlist = state.playlist.copy(
                coverImgUrl = resolvedCover.coverUrl,
                tracks = mergedDisplay,
                trackIds = mergedDisplay.map { PlaylistTrackId(id = it.id) },
                trackCount = kugouRemoteTrackCount + unseenCount
            ),
            artistEntityIds = state.artistEntityIds + artistIds,
            albumEntityIds = state.albumEntityIds + albumIds,
            overlayLikedHeart = false,
            trackIdByLegacyId = state.trackIdByLegacyId + buildTrackIdMap(mergedUnified)
        )
    }

    private fun buildTrackIdMap(tracks: List<UnifiedTrack>): Map<Long, TrackId> =
        tracks.associate { it.toDisplayTrack().id to it.id }

    private fun buildEntityIdMaps(
        tracks: List<UnifiedTrack>,
        extraArtists: List<com.lin0721.linmusic.core.platform.UnifiedArtist>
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

    private fun withExternalTracks(
        state: PlaylistUiState,
        entries: List<PlaylistExternalEntry>,
        coverMeta: Map<PlaylistId, PlaylistCoverMeta>
    ): PlaylistUiState {
        if (state !is PlaylistUiState.Success ||
            isAlbumMode ||
            state.playlist.id <= 0L ||
            state.playlist.id != requestedPlaylistId ||
            entries.isEmpty()
        ) {
            return state
        }
        val playlist = state.playlist
        val mergedTracks = mergeExternalTracks(playlist.tracks, playlist.trackIds, entries, fullyLoaded = !state.hasMoreTracks)
        val pid = PlaylistId.netease(playlist.id)
        val resolvedCover = PlaylistCoverResolver.resolveNeteaseDetailCover(
            detail = playlist,
            mergedTracks = mergedTracks,
            isLikedPlaylist = currentNeteaseIsLiked,
            cachedMeta = coverMeta[pid]
        ).resolved
        return state.copy(
            playlist = playlist.copy(
                coverImgUrl = resolvedCover.coverUrl,
                tracks = mergedTracks,
                trackIds = playlist.trackIds + entries.toTrackIds(),
                trackCount = playlist.trackCount + entries.size
            ),
            overlayLikedHeart = resolvedCover.overlayLikedHeart,
            trackIdByLegacyId = state.trackIdByLegacyId + buildTrackIdMap(unifiedExternalEntries.value.map { it.track })
        )
    }

    // 网易云曲目已补全时，按同样规则混入外部歌曲，供起播、下一首播放等需要完整列表的操作使用
    private fun withExternal(neteaseTracks: List<Track>): List<Track> {
        val state = _uiState.value as? PlaylistUiState.Success
        if (state?.platform == MusicPlatform.KUGOU) {
            val entries = unifiedExternalEntries.value
            return if (entries.isEmpty() || _baseKugouTracks.value.isEmpty()) {
                state.playlist.tracks
            } else {
                mergeUnifiedPlaylistTracks(
                    baseTracks = _baseKugouTracks.value,
                    entries = entries,
                    fullyLoaded = true
                ).map { it.toDisplayTrack() }
            }
        }
        val trackIds = state?.playlist?.trackIds.orEmpty()
        val combined = mergeExternalEntries(externalEntries.value, unifiedExternalEntries.value)
        return mergeExternalTracks(neteaseTracks, trackIds, combined, fullyLoaded = true)
    }

    private fun Track.toQueueItem(separator: String = ", "): QueueItem {
        unifiedTracks.value[id]?.let { unified ->
            if (unified.platform != MusicPlatform.NETEASE) {
                return QueueItem.fromUnified(unified)
            }
        }
        return (externalTracks.value[id] ?: pluginContent.externalTrack(id))?.toQueueItem()
            ?: QueueItem(id, name, ar.joinToString(separator) { it.name }, al.picUrl)
    }

    private fun checkAlbumSubscribed(albumId: Long) {
        viewModelScope.launch {
            val uid = userPreferences.userProfile.firstOrNull()?.uid
            if (uid != null && libraryListStore != null) {
                val acc = AccountId.netease(uid)
                val cached = libraryListStore.observeCollectedAlbums(acc).value.data
                val albums = cached ?: libraryListStore.refreshCollectedAlbums(acc, force = false).getOrNull()
                if (albums != null) {
                    val subscribed = albums.any { it.id == AlbumId.netease(albumId) }
                    contentStore.updateAlbumSubscribed(AlbumId.netease(albumId), subscribed)
                    _uiState.update { state ->
                        if (state is PlaylistUiState.Success && state.playlist.id == albumId) {
                            state.copy(isSubscribed = subscribed)
                        } else state
                    }
                    return@launch
                }
            }
            libraryRepository.getCollectedAlbums().collect { result ->
                result.onSuccess { albums ->
                    val subscribed = albums.any { it.id == albumId }
                    contentStore.updateAlbumSubscribed(AlbumId.netease(albumId), subscribed)
                    _uiState.update { state ->
                        if (state is PlaylistUiState.Success && state.playlist.id == albumId) {
                            state.copy(isSubscribed = subscribed)
                        } else state
                    }
                }
            }
        }
    }

    // 歌单曲目超过服务端截断阈值时，滚动到底部触发分批补全
    fun loadMoreTracks() {
        val current = _uiState.value as? PlaylistUiState.Success ?: return
        if (!current.hasMoreTracks || current.isLoadingMoreTracks) return
        val nextIds = current.pendingTrackIds.take(TRACK_PAGE_SIZE)
        val playlistId = current.playlist.id
        _uiState.update { state -> if (state is PlaylistUiState.Success) state.copy(isLoadingMoreTracks = true) else state }
        viewModelScope.launch {
            playlistRepository.loadMoreTracks(nextIds).collect { result ->
                result.fold(
                    onSuccess = { newTracks ->
                        songQualityCache?.prefetch(newTracks)
                        _uiState.update { state ->
                            if (state is PlaylistUiState.Success && state.playlist.id == playlistId) {
                                state.copy(isLoadingMoreTracks = false)
                            } else state
                        }
                        contentStore.appendLoadedNeteaseTracks(playlistId, nextIds, newTracks)
                    },
                    onFailure = { e ->
                        _uiState.update { state -> if (state is PlaylistUiState.Success) state.copy(isLoadingMoreTracks = false) else state }
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                    }
                )
            }
        }
    }

    // 按批追加曲目直到 stopWhen 满足或者已加载全部；已成功的批次无论后面是否失败都写回 uiState，
    // 成功返回完整列表，失败返回 null 并提示 toast
    private suspend fun loadTracksUntil(stopWhen: (List<Track>) -> Boolean): List<Track>? {
        val current = _uiState.value as? PlaylistUiState.Success ?: return null
        val playlistId = current.playlist.id
        val loadedTracks = mutableListOf<Track>().apply { addAll(current.playlist.tracks) }
        var detail = current.playlist
        var pending = current.pendingTrackIds
        var failure: Throwable? = null
        while (pending.isNotEmpty() && !stopWhen(loadedTracks)) {
            val chunk = pending.take(TRACK_PAGE_SIZE)
            val result = playlistRepository.loadMoreTracks(chunk).first()
            val newTracks = result.getOrNull()
            if (newTracks == null) {
                failure = result.exceptionOrNull() ?: IllegalStateException(AppI18n.current.playlist.loadTracksFailed)
                break
            }
            loadedTracks.addAll(newTracks)
            detail = detail.withLoadedTracks(chunk, newTracks)
            pending = pending.drop(chunk.size)
            contentStore.appendLoadedNeteaseTracks(playlistId, chunk, newTracks)
        }
        val addedTracks = detail.tracks.drop(current.playlist.tracks.size)
        if (addedTracks.isNotEmpty()) songQualityCache?.prefetch(addedTracks)
        val droppedIds = current.playlist.trackIds.map { it.id }.toSet() - detail.trackIds.map { it.id }.toSet()
        _uiState.update { state ->
            if (state is PlaylistUiState.Success && state.playlist.id == playlistId) {
                // 期间用户可能删歌或改序，基于最新状态追加而不是整体覆盖
                state.copy(
                    playlist = state.playlist.copy(
                        tracks = state.playlist.tracks + addedTracks,
                        trackIds = state.playlist.trackIds.filter { it.id !in droppedIds }
                    ),
                    pendingTrackIds = pending,
                    isLoadingMoreTracks = false
                )
            } else state
        }
        val error = failure
        if (error != null) {
            _toastEvent.emit(error.toUserMessage(resourceProvider))
            return null
        }
        return loadedTracks
    }

    // 补全歌单全部曲目后再执行回调：拖拽排序（全量覆盖会删掉未加载部分）、导入全部歌曲等场景都必须先拿到完整列表，
    // 否则只会处理已加载的这一批，超过1000首的歌单会悄悄漏掉后面的曲目
    fun ensureAllTracksLoaded(onReady: (List<Track>) -> Unit) {
        val current = _uiState.value as? PlaylistUiState.Success ?: return
        if (!current.hasMoreTracks) {
            onReady(withExternal(current.playlist.tracks))
            return
        }
        if (current.isLoadingMoreTracks) return
        _uiState.update { state -> if (state is PlaylistUiState.Success) state.copy(isLoadingMoreTracks = true) else state }
        viewModelScope.launch {
            val result = loadTracksUntil { false }
            if (result != null) {
                onReady(withExternal(result))
            } else {
                _uiState.update { state -> if (state is PlaylistUiState.Success) state.copy(isLoadingMoreTracks = false) else state }
            }
        }
    }

    // 补全到目标曲目出现为止再执行回调：定位当前播放歌曲用，靠前的歌不用像 ensureAllTracksLoaded 那样拉完
    fun ensureTrackLoaded(trackId: Long, onReady: (List<Track>) -> Unit = {}) {
        val visible = (uiState.value as? PlaylistUiState.Success)?.playlist?.tracks
        if (visible != null && visible.any { it.id == trackId }) {
            onReady(visible)
            return
        }
        // 外部歌曲的插入点可能还在未加载部分，只能补全全部
        if (trackId < 0L) {
            if (externalTracks.value.containsKey(trackId)) ensureAllTracksLoaded(onReady)
            return
        }
        val current = _uiState.value as? PlaylistUiState.Success ?: return
        if (current.isLoadingMoreTracks) return
        _uiState.update { state -> if (state is PlaylistUiState.Success) state.copy(isLoadingMoreTracks = true) else state }
        viewModelScope.launch {
            val result = loadTracksUntil { tracks -> tracks.any { it.id == trackId } }
            if (result != null) {
                val latest = _uiState.value as? PlaylistUiState.Success
                onReady(
                    mergeExternalTracks(
                        result, latest?.playlist?.trackIds.orEmpty(),
                        mergeExternalEntries(externalEntries.value, unifiedExternalEntries.value),
                        fullyLoaded = latest?.hasMoreTracks == false
                    )
                )
            } else {
                _uiState.update { state -> if (state is PlaylistUiState.Success) state.copy(isLoadingMoreTracks = false) else state }
            }
        }
    }

    // 补全全部曲目后再交给 action 处理：超过服务端截断阈值（约1000首）的歌单，只用已加载部分会漏掉后面的曲目。
    // 补全失败时 toast 已由 loadTracksUntil 提示，退化为使用已加载部分，保证操作不至于完全没反应
    private fun withAllTracks(action: (tracks: List<Track>) -> Unit) {
        val initial = _uiState.value as? PlaylistUiState.Success ?: return
        val kugouPlaylist = activeKugouPlaylist
        val needsKugouPlaylistAll = initial.platform == MusicPlatform.KUGOU &&
            kugouPlaylist != null &&
            platformPlaylistRouter != null &&
            kugouPlaylist.tracks.size < kugouPlaylist.trackCount
        val kugouRank = activeKugouRank
        val needsKugouRankAll = initial.platform == MusicPlatform.KUGOU &&
            kugouRank != null &&
            kugouRankHasMore &&
            platformDiscoverRouter != null &&
            parseKugouRankEntityId(initial.entityId) != null

        if (!initial.hasMoreTracks && !needsKugouPlaylistAll && !needsKugouRankAll) {
            action(withExternal(initial.playlist.tracks))
            return
        }
        fullTrackJob?.cancel()
        fullTrackJob = viewModelScope.launch {
            val playlistId = initial.playlist.id
            if (needsKugouPlaylistAll) {
                loadAllKugouPlaylistTracks(initial, kugouPlaylist!!, action)
                return@launch
            }
            if (needsKugouRankAll) {
                loadAllKugouRankTracks(initial, kugouRank!!, action)
                return@launch
            }
            // 滚动触发的分批补全可能正在进行，等它结束再接手，避免重复请求同一批
            val settled = _uiState.first { it !is PlaylistUiState.Success || !it.isLoadingMoreTracks }
            if (settled !is PlaylistUiState.Success || settled.playlist.id != playlistId) return@launch
            _uiState.update { state ->
                if (state is PlaylistUiState.Success && state.playlist.id == playlistId) state.copy(isLoadingMoreTracks = true) else state
            }
            val loaded = try {
                loadTracksUntil { false }
            } finally {
                _uiState.update { state ->
                    if (state is PlaylistUiState.Success && state.playlist.id == playlistId) state.copy(isLoadingMoreTracks = false) else state
                }
            }
            val current = _uiState.value as? PlaylistUiState.Success
            if (current == null || current.playlist.id != playlistId) return@launch
            action(withExternal(loaded ?: current.playlist.tracks))
        }
    }

    private suspend fun loadAllKugouPlaylistTracks(
        initial: PlaylistUiState.Success,
        basePlaylist: com.lin0721.linmusic.core.platform.UnifiedPlaylist,
        action: (tracks: List<Track>) -> Unit
    ) {
        val router = platformPlaylistRouter ?: return
        val playlistId = initial.playlist.id
        _uiState.update { state ->
            if (state is PlaylistUiState.Success && state.playlist.id == playlistId) state.copy(isLoadingMoreTracks = true) else state
        }
        val allUnified = try {
            router.loadAllTracks(basePlaylist).first().getOrElse { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
                null
            }
        } finally {
            _uiState.update { state ->
                if (state is PlaylistUiState.Success && state.playlist.id == playlistId) state.copy(isLoadingMoreTracks = false) else state
            }
        }
        val current = _uiState.value as? PlaylistUiState.Success
        if (current == null || current.playlist.id != playlistId) return
        if (allUnified == null) {
            action(withExternal(current.playlist.tracks))
            return
        }
        val localIds = externalStore.entriesOf(basePlaylist.id).first().mapTo(HashSet()) { it.track.id }
        val baseRemote = allUnified.filterNot { it.id in localIds }
        val resolvedCount = maxOf(basePlaylist.trackCount, baseRemote.size)
        val updatedPlaylist = basePlaylist.copy(tracks = baseRemote, trackCount = resolvedCount)
        activeKugouPlaylist = updatedPlaylist
        kugouRemoteTrackCount = resolvedCount
        _baseKugouTracks.value = baseRemote
        _baseUnifiedTracks.value = allUnified
        val displayTracks = baseRemote.map { it.toDisplayTrack() }
        val (artistIds, albumIds) = buildEntityIdMaps(allUnified, updatedPlaylist.artists)
        val trackIdMap = buildTrackIdMap(allUnified)
        _uiState.update { state ->
            if (state is PlaylistUiState.Success && state.playlist.id == playlistId) {
                state.copy(
                    playlist = state.playlist.copy(tracks = displayTracks, trackCount = resolvedCount),
                    artistEntityIds = artistIds,
                    albumEntityIds = albumIds,
                    trackIdByLegacyId = trackIdMap
                )
            } else state
        }
        action(withExternal(displayTracks))
    }

    private suspend fun loadAllKugouRankTracks(
        initial: PlaylistUiState.Success,
        rank: UnifiedRank,
        action: (tracks: List<Track>) -> Unit
    ) {
        val router = platformDiscoverRouter ?: return
        val playlistId = initial.playlist.id
        _uiState.update { state ->
            if (state is PlaylistUiState.Success && state.playlist.id == playlistId) state.copy(isLoadingMoreTracks = true) else state
        }
        val accumulated = _baseUnifiedTracks.value.toMutableList()
        var nextPage = kugouRankNextPage
        var hasMore = kugouRankHasMore
        var totalCount = initial.playlist.trackCount
        var failure: Throwable? = null
        try {
            var guard = 0
            while (hasMore && guard < 50) {
                guard++
                val pageRes = router.getRankTracks(rank, page = nextPage, pageSize = 100).first()
                val pageData = pageRes.getOrNull()
                if (pageData == null) {
                    failure = pageRes.exceptionOrNull()
                    break
                }
                if (pageData.tracks.isEmpty()) {
                    hasMore = false
                    break
                }
                accumulated.addAll(pageData.tracks)
                totalCount = maxOf(totalCount, pageData.totalCount, accumulated.size)
                nextPage = pageData.page + 1
                hasMore = pageData.hasMore
            }
        } finally {
            _uiState.update { state ->
                if (state is PlaylistUiState.Success && state.playlist.id == playlistId) state.copy(isLoadingMoreTracks = false) else state
            }
        }
        val current = _uiState.value as? PlaylistUiState.Success
        if (current == null || current.playlist.id != playlistId) return
        if (failure != null) {
            _toastEvent.emit(failure.toUserMessage(resourceProvider))
            action(withExternal(current.playlist.tracks))
            return
        }
        kugouRankHasMore = hasMore
        kugouRankNextPage = nextPage
        _baseUnifiedTracks.value = accumulated
        val displayTracks = accumulated.map { it.toDisplayTrack() }
        val (artistIds, albumIds) = buildEntityIdMaps(accumulated, emptyList())
        val trackIdMap = buildTrackIdMap(accumulated)
        _uiState.update { state ->
            if (state is PlaylistUiState.Success && state.playlist.id == playlistId) {
                state.copy(
                    playlist = state.playlist.copy(tracks = displayTracks, trackCount = totalCount),
                    artistEntityIds = artistIds,
                    albumEntityIds = albumIds,
                    trackIdByLegacyId = trackIdMap
                )
            } else state
        }
        action(withExternal(displayTracks))
    }

    // 播放全部：shuffle 为真则打乱后起播
    fun playAll(shuffle: Boolean) {
        playLoadedThenFill(shuffle) { ordered ->
            // 离线时从第一首可播放的歌曲起播
            val unplayable = offlinePlayability.unplayableIds(ordered.map { it.id })
            ordered.firstOrNull { it.id !in unplayable }
        }
    }

    // 点击某首歌起播：队列最终包含歌单全部曲目，而不只是已滚动加载的部分
    fun playTrackInPlaylist(track: Track) {
        // 离线时置灰曲目点击无响应
        if (track.id in unplayableIds.value) return
        playLoadedThenFill(shuffle = false) { track }
    }

    // 超过截断阈值的大歌单逐批补全要好几秒，先用已加载部分起播，剩余曲目补全后接到队列末尾。
    // 补全跑在独立作用域里，起播后离开歌单页也能补完；队列已被换掉时由 extendQueue 按播放来源丢弃
    private fun playLoadedThenFill(shuffle: Boolean, pickStart: suspend (ordered: List<Track>) -> Track?) {
        val state = _uiState.value as? PlaylistUiState.Success ?: return
        val playlist = state.playlist
        val pendingIds = state.pendingTrackIds
        // 显示列表混入了两类外部条目，起播队列须一致，否则点中的歌不在队列里会回退播第一首
        val entries = mergeExternalEntries(externalEntries.value, unifiedExternalEntries.value)
        val loaded = if (state.platform == MusicPlatform.KUGOU) {
            (uiState.value as? PlaylistUiState.Success)?.playlist?.tracks ?: playlist.tracks
        } else {
            mergeExternalTracks(playlist.tracks, playlist.trackIds, entries, fullyLoaded = pendingIds.isEmpty())
        }
        val ordered = if (shuffle) loaded.shuffled() else loaded
        val source = currentPlaySource()
        queueFillJob?.cancel()
        queueFillJob = queueFillScope.launch {
            val start = pickStart(ordered) ?: return@launch
            playSongInList(start, ordered)
            if (pendingIds.isEmpty() || source == null) return@launch

            val fetched = ArrayList<Track>(pendingIds.size)
            for (chunk in pendingIds.chunked(TRACK_PAGE_SIZE)) {
                val result = playlistRepository.loadMoreTracks(chunk).first()
                val tracks = result.getOrNull()
                if (tracks == null) {
                    // 补全失败时保留已起播的部分队列
                    val error = result.exceptionOrNull() ?: IllegalStateException(AppI18n.current.playlist.loadTracksFailed)
                    _toastEvent.emit(error.toUserMessage(resourceProvider))
                    return@launch
                }
                fetched.addAll(tracks)
            }
            val queuedIds = ordered.mapTo(HashSet()) { it.id }
            val rest = mergeExternalTracks(playlist.tracks + fetched, playlist.trackIds, entries, fullyLoaded = true)
                .filter { it.id !in queuedIds }
            if (rest.isEmpty()) return@launch
            playerManager.extendQueue(source, (if (shuffle) rest.shuffled() else rest).map { it.toQueueItem() })
        }
    }

    private fun currentPlaySource(): PlaySource? {
        val state = (uiState.value as? PlaylistUiState.Success)
            ?: (_uiState.value as? PlaylistUiState.Success)
            ?: return null
        val playlist = state.playlist
        if (state.platform == MusicPlatform.NETEASE) {
            return PlaySource(
                if (isAlbumMode) PlaySource.Kind.ALBUM else PlaySource.Kind.PLAYLIST,
                playlist.id,
                playlist.name,
                playlist.coverImgUrl
            )
        }
        if (state.entityId == KUGOU_DAILY_RECOMMEND_ID) return null
        val isRank = state.entityId.startsWith(KUGOU_RANK_ENTITY_PREFIX)
        val kind = when {
            isAlbumMode -> PlaySource.Kind.ALBUM
            isRank -> PlaySource.Kind.RANK
            else -> PlaySource.Kind.PLAYLIST
        }
        val rawId = when {
            isRank -> state.entityId
            isAlbumMode -> AlbumId.parseOrNull(state.entityId)?.rawId ?: state.entityId
            else -> PlaylistId.parseOrNull(state.entityId)?.rawId ?: state.entityId
        }
        return PlaySource(
            kind = kind,
            id = if (isRank) 0L else playlist.id,
            name = playlist.name,
            coverUrl = playlist.coverImgUrl,
            platform = state.platform,
            rawId = rawId
        )
    }

    // 全部加入下一首播放
    fun addAllTracksToPlayNext() {
        withAllTracks { tracks -> addTracksToPlayNext(tracks) }
    }

    fun playSongInList(track: Track, allTracks: List<Track>) {
        val successState = uiState.value as? PlaylistUiState.Success
            ?: (_uiState.value as? PlaylistUiState.Success)
        val playlist = successState?.playlist
        val playContext = when {
            playlist?.id == -1L || successState?.entityId == KUGOU_DAILY_RECOMMEND_ID -> "每日推荐"
            playlist?.id == -2L -> "听歌排行"
            else -> playlist?.name
        }
        val queueItems = allTracks.map { it.toQueueItem() }
        val startIndex = allTracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playerManager.playQueue(queueItems, startIndex, playContext, currentPlaySource())
    }

    // 点击推荐歌曲：插播到当前队列的下一首并立即播放，保留原队列。推荐歌曲不在歌单里，
    // 不能走 playSongInList（找不到会回退到下标 0，播成歌单第一首）
    fun playRecommendedTrack(track: Track) {
        val item = QueueItem(track.id, track.name, track.ar.joinToString { it.name }, track.al.picUrl)
        if (playerManager.queue.value.isEmpty()) {
            playerManager.playQueue(listOf(item), 0)
            return
        }
        val insertIndex = playerManager.currentIndex.value + 1
        playerManager.addToPlayNext(listOf(item))
        playerManager.playAtIndex(insertIndex)
    }

    fun addTrackToPlayNext(track: Track) {
        val queueItem = track.toQueueItem("/")
        playerManager.addToPlayNext(listOf(queueItem))
        viewModelScope.launch { _toastEvent.emit(AppI18n.current.playlist.toastAddedToPlayNext) }
    }

    fun addTracksToPlayNext(tracks: List<Track>) {
        val queueItems = tracks.map { it.toQueueItem("/") }
        playerManager.addToPlayNext(queueItems)
        viewModelScope.launch { _toastEvent.emit(AppI18n.current.playlist.toastAddedToQueue(queueItems.size)) }
    }

    private fun resolveTrackForCollect(songId: Long): UnifiedTrack? {
        unifiedTracks.value[songId]?.let { return it }
        val success = _uiState.value as? PlaylistUiState.Success
        val track = success?.playlist?.tracks?.firstOrNull { it.id == songId && it.id > 0L }
            ?: allRecommendedTracks.firstOrNull { it.id == songId && it.id > 0L }
        return track?.toUnified()
    }

    // 一键收藏到“已点赞的歌曲”
    fun quickLike(songId: Long) {
        val unified = resolveTrackForCollect(songId)
        viewModelScope.launch {
            if (unified != null) {
                songCollectDelegate.quickLikeUnified(unified, legacySongId = songId) { _toastEvent.emit(it) }
            } else {
                songCollectDelegate.quickLike(songId) { _toastEvent.emit(it) }
            }
        }
    }

    fun prepareCollectDialog(songId: Long) {
        val unified = unifiedTracks.value[songId]
        viewModelScope.launch {
            if (unified != null && unified.platform != MusicPlatform.NETEASE) {
                songCollectDelegate.prepareUnified(unified, songLikeRepository.likedSongIds.value) { _toastEvent.emit(it) }
            } else {
                songCollectDelegate.prepare(songId, songLikeRepository.likedSongIds.value) { _toastEvent.emit(it) }
            }
        }
    }

    fun savePlaylistCollection(songId: Long, items: List<PlaylistCollectItem>, silent: Boolean = false) {
        val unified = resolveTrackForCollect(songId)
        viewModelScope.launch {
            val useUnified = unified != null && (
                unified.platform != MusicPlatform.NETEASE ||
                    items.any { it.platform != MusicPlatform.NETEASE }
                )
            if (useUnified) {
                songCollectDelegate.saveUnified(
                    track = unified!!,
                    items = items,
                    silent = silent,
                    likedSongIds = songLikeRepository.likedSongIds.value,
                    onToast = { _toastEvent.emit(it) },
                    onLikedChanged = { newLiked ->
                        songLikeRepository.syncLikedSongIds(newLiked)
                    }
                )
            } else {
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
    }

    fun createPlaylistAndAddSong(name: String, songId: Long) {
        val unified = resolveTrackForCollect(songId)
        viewModelScope.launch {
            if (unified != null && unified.platform != MusicPlatform.NETEASE) {
                songCollectDelegate.createAndAddUnified(
                    name = name,
                    track = unified,
                    likedSongIds = songLikeRepository.likedSongIds.value,
                    onToast = { _toastEvent.emit(it) }
                )
            } else {
                songCollectDelegate.createAndAdd(name, songId, songLikeRepository.likedSongIds.value) { _toastEvent.emit(it) }
            }
        }
    }

    fun createPlaylistAndAddSongForPlatform(platform: MusicPlatform, name: String, songId: Long) {
        val unified = resolveTrackForCollect(songId) ?: return createPlaylistAndAddSong(name, songId)
        viewModelScope.launch {
            songCollectDelegate.createAndAddUnified(
                name = name,
                track = unified,
                likedSongIds = songLikeRepository.likedSongIds.value,
                targetPlatform = platform,
                onToast = { _toastEvent.emit(it) }
            )
        }
    }

    fun handleLoginSuccess(cookies: String) {
        viewModelScope.launch {
            when (syncProfileAfterLoginUseCase.syncAccount(cookies)) {
                is LoginSyncResult.Success -> {
                    _toastEvent.emit(AppI18n.current.search.toastLoginSyncing)
                    loadLikedSongIds()
                }
                LoginSyncResult.LimitReached -> _toastEvent.emit(AppI18n.current.common.onboardingAccountLimitReached(5))
                LoginSyncResult.Failed -> _toastEvent.emit(AppI18n.current.common.onboardingLoginFailed)
            }
        }
    }

    // 网易没有「给歌单、出推荐歌曲」的接口：playlist/detail/rcmd/get 一类返回的是歌单而非歌曲，
    // 心动模式则只认「我喜欢的音乐」这类红心歌单，其余歌单一律回 400「不支持该歌单类型」。
    // 因此改为从歌单里采样几首各取相似歌曲再合并，比只拿首曲更能代表整张歌单的风格
    fun loadRecommendations(tracks: List<Track>) {
        val seedIds = pickRecommendSeedIds(tracks)
        if (seedIds.isEmpty()) {
            allRecommendedTracks = emptyList()
            setRecommendedSongs(emptyList())
            return
        }
        viewModelScope.launch {
            val results = seedIds.map { seedId ->
                async {
                    runCatching { playbackRepository.getSimilarSongs(seedId).first() }
                        .getOrElse { Result.failure(it) }
                }
            }.awaitAll()

            // 单个种子失败不影响整体，只有全部落空才当作失败提示
            val succeeded = results.filter { it.isSuccess }
            if (succeeded.isEmpty()) {
                allRecommendedTracks = emptyList()
                setRecommendedSongs(emptyList())
                results.firstNotNullOfOrNull { it.exceptionOrNull() }?.let {
                    _toastEvent.emit(it.toUserMessage(resourceProvider))
                }
                return@launch
            }

            val existingIds = tracks.mapTo(mutableSetOf()) { it.id }
            allRecommendedTracks = succeeded
                .flatMap { it.getOrDefault(emptyList()) }
                .distinctBy { it.id }
                .filterNot { it.id in existingIds }
            songQualityCache?.prefetch(allRecommendedTracks)
            currentRecIndex = 0
            updateCurrentRecommendations()
        }
    }

    // 取首、中、尾三首当种子，兼顾歌单前后风格；短歌单去重后不足三首也照常工作
    private fun pickRecommendSeedIds(tracks: List<Track>): List<Long> {
        if (tracks.isEmpty()) return emptyList()
        return listOf(0, tracks.size / 2, tracks.lastIndex)
            .distinct()
            .map { tracks[it].id }
            .distinct()
    }

    private fun setRecommendedSongs(songs: List<Track>) {
        _uiState.update { state ->
            if (state is PlaylistUiState.Success) state.copy(recommendedSongs = songs) else state
        }
    }

    private fun updateCurrentRecommendations() {
        if (allRecommendedTracks.isEmpty()) {
            setRecommendedSongs(emptyList())
            return
        }
        val size = allRecommendedTracks.size
        val start = currentRecIndex % size
        val list = mutableListOf<Track>()
        for (i in 0 until 5) {
            val idx = (start + i) % size
            val track = allRecommendedTracks[idx]
            if (!list.contains(track)) {
                list.add(track)
            }
            if (list.size >= size) break
        }
        setRecommendedSongs(list)
    }

    fun refreshRecommendations() {
        if (allRecommendedTracks.isNotEmpty()) {
            currentRecIndex = (currentRecIndex + 5) % allRecommendedTracks.size
            updateCurrentRecommendations()
        }
    }

    fun addRecommendSongToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            contentStore.addNeteaseTracks(playlistId, listOf(track)) {
                playlistRepository.manipulatePlaylistTracks("add", playlistId, listOf(track.id)).first()
            }.onSuccess {
                _toastEvent.emit(AppI18n.current.playlist.toastAddedToPlaylist)
                allRecommendedTracks = allRecommendedTracks.filter { it.id != track.id }
                updateCurrentRecommendations()
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
            }
        }
    }

    // 从当前歌单中删除一首歌，仅限歌单创建者可调用（由调用方按 UI 状态判断是否展示入口）
    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        val currentState = _uiState.value as? PlaylistUiState.Success
        if (currentState != null && currentState.platform == MusicPlatform.KUGOU) {
            val pid = PlaylistId.parseOrNull(currentState.entityId) ?: return
            val router = platformPlaylistRouter ?: return
            val unified = unifiedTracks.value[trackId] ?: return
            viewModelScope.launch {
                router.removeTracksFromPlaylist(pid, listOf(unified)).first().onSuccess {
                    _toastEvent.emit(AppI18n.current.playlist.toastRemovedFromPlaylist)
                    contentStore.markPlaylistDirty(pid)
                }.onFailure { e ->
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                }
            }
            return
        }
        if (trackId < 0L) {
            val key = externalKey
            val pid = externalPlaylistId
            val unified = unifiedTracks.value[trackId]
            if (key == null && pid == null) return
            viewModelScope.launch {
                if (key != null) externalStore.remove(key, setOf(trackId))
                if (pid != null && unified != null) externalStore.remove(pid, setOf(unified.id))
                _toastEvent.emit(AppI18n.current.playlist.toastRemovedFromPlaylist)
            }
            return
        }
        viewModelScope.launch {
            contentStore.removeNeteaseTracks(playlistId, setOf(trackId)) {
                playlistRepository.manipulatePlaylistTracks("del", playlistId, listOf(trackId)).first()
            }.onSuccess {
                _toastEvent.emit(AppI18n.current.playlist.toastRemovedFromPlaylist)
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
            }
        }
    }

    // 日推“减少推荐”：成功后仅把该歌从日推列表移除，不打断正在播放的歌曲
    fun reduceDailyRecommend(trackId: Long) {
        viewModelScope.launch {
            homeRepository.dislikeDailySong(trackId).collect { result ->
                result.onSuccess {
                    _toastEvent.emit(AppI18n.current.playlist.toastReducedRecommend)
                    _uiState.update { state ->
                        if (state is PlaylistUiState.Success && state.playlist.id == -1L) {
                            val updatedTracks = state.playlist.tracks.filter { it.id != trackId }
                            val updatedIds = state.playlist.trackIds.filter { it.id != trackId }
                            state.copy(playlist = state.playlist.copy(tracks = updatedTracks, trackIds = updatedIds))
                        } else state
                    }
                }.onFailure { e ->
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                }
            }
        }
    }

    // 拉取当前用户自建的歌单，供"添加到歌单"批量导入选择目标；排除当前歌单本身与"我喜欢的音乐"
    fun prepareImportTargets(excludePlaylistId: Long, excludeEntityId: String? = null) {
        viewModelScope.launch {
            _importState.update { it.copy(isLoading = true) }
            val excludePid = excludeEntityId?.let { PlaylistId.parseOrNull(it) }
                ?: excludePlaylistId.takeIf { it > 0L }?.let { PlaylistId.netease(it) }
            val unifiedItems = trackBatchActions.loadTargetUnifiedPlaylists(excludePid) { }
            val legacyItems = if (userProfile.value != null) {
                trackBatchActions.loadTargetPlaylists(excludePlaylistId) {
                    if (unifiedItems.isNullOrEmpty()) _toastEvent.emit(it)
                }
            } else {
                emptyList()
            }
            _importState.value = PlaylistImportState(
                items = legacyItems ?: _importState.value.items,
                isLoading = false,
                unifiedItems = unifiedItems ?: _importState.value.unifiedItems
            )
        }
    }

    fun enterSelection(firstTrackId: Long? = null) {
        _selection.update { if (it.active) it else it.enter(firstTrackId) }
    }

    fun toggleSelected(trackId: Long) {
        _selection.update { it.toggle(trackId) }
    }

    fun toggleSelectAll(visibleTrackIds: List<Long>) {
        _selection.update { it.toggleAll(visibleTrackIds) }
    }

    fun exitSelection() {
        _selection.value = TrackSelection()
    }

    private fun selectedTracks(): List<Track> {
        val state = uiState.value as? PlaylistUiState.Success ?: return emptyList()
        return _selection.value.pick(state.playlist.tracks)
    }

    // 批量操作成功后退出多选，失败保留已选便于重试；需要账号的操作先校验登录
    private fun runBatch(needLogin: Boolean = false, block: suspend (List<Track>) -> Boolean) {
        val tracks = selectedTracks()
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            if (needLogin && !hasActiveBatchAccount()) {
                _toastEvent.emit(AppI18n.current.playlist.toastLoginRequired)
                return@launch
            }
            if (block(tracks)) exitSelection()
        }
    }

    private suspend fun hasActiveBatchAccount(): Boolean {
        if (userPreferences.userProfile.first() != null) return true
        val enabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
        return enabled && userPreferences.activeAccountOf(MusicPlatform.KUGOU).first() != null
    }

    fun batchPlayNext() = runBatch { tracks ->
        trackBatchActions.playNext(tracks, unplayableIds.value, externalTracks.value, unifiedTracks.value) { _toastEvent.emit(it) }
    }

    fun batchAddToPlaylist(targetPlaylistId: Long) = runBatch(needLogin = true) { tracks ->
        trackBatchActions.addToPlaylist(targetPlaylistId, tracks, externalTracks.value, unifiedTracks.value) { _toastEvent.emit(it) }
    }

    fun batchAddToUnifiedPlaylist(targetPlaylistId: PlaylistId) = runBatch(needLogin = true) { tracks ->
        trackBatchActions.addToUnifiedPlaylist(targetPlaylistId, tracks, externalTracks.value, unifiedTracks.value) { _toastEvent.emit(it) }
    }

    fun batchCreatePlaylistAndAdd(name: String, isPrivate: Boolean = false, targetPlatform: MusicPlatform = MusicPlatform.NETEASE) = runBatch(needLogin = true) { tracks ->
        trackBatchActions.createPlaylistAndAdd(
            name = name,
            privacy = playlistPrivacyOf(isPrivate),
            tracks = tracks,
            externals = externalTracks.value,
            unifiedTracks = unifiedTracks.value,
            targetPlatform = targetPlatform
        ) { _toastEvent.emit(it) }
    }

    fun batchLike() = runBatch(needLogin = true) { tracks ->
        trackBatchActions.like(tracks, unifiedTracks.value) { _toastEvent.emit(it) } > 0
    }

    fun batchDownload(level: String) = runBatch { tracks ->
        val state = _uiState.value as? PlaylistUiState.Success ?: return@runBatch false
        val playlist = state.playlist
        trackBatchActions.download(
            tracks = tracks,
            level = level,
            batchTag = state.resolveBatchTag(),
            batchLabel = playlist.name,
            unifiedTracks = buildUnifiedTrackMap()
        ) { _toastEvent.emit(it) }
    }

    // 仅限歌单创建者可调用（由调用方按 UI 状态判断是否展示入口）
    fun batchRemove() = runBatch(needLogin = true) { tracks ->
        val state = _uiState.value as? PlaylistUiState.Success ?: return@runBatch false
        val playlistId = state.playlist.id
        if (state.platform == MusicPlatform.KUGOU) {
            val pid = PlaylistId.parseOrNull(state.entityId) ?: return@runBatch false
            trackBatchActions.removeFromUnifiedPlaylist(pid, tracks, unifiedTracks.value) { _toastEvent.emit(it) }
        } else {
            trackBatchActions.removeFromPlaylist(playlistId, tracks, externalKey ?: playlistId, unifiedTracks.value) { _toastEvent.emit(it) }
        }
    }

    // 把当前歌单全部歌曲一次性导入到已有的目标歌单
    fun importAllTracksTo(targetPlaylistId: Long) {
        ensureAllTracksLoaded { tracks ->
            if (tracks.isEmpty()) return@ensureAllTracksLoaded
            val externals = externalTracks.value
            val unified = unifiedTracks.value
            viewModelScope.launch {
                val ok = trackBatchActions.addToPlaylist(
                    targetPlaylistId = targetPlaylistId,
                    tracks = tracks,
                    externals = externals,
                    unifiedTracks = unified,
                    isImport = true,
                    showSuccessToast = false
                ) { message ->
                    _toastEvent.emit(message)
                }
                if (ok) _toastEvent.emit(AppI18n.current.playlist.toastImportedTracks(tracks.size))
            }
        }
    }

    fun importAllTracksToUnified(targetPlaylistId: PlaylistId) {
        ensureAllTracksLoaded { tracks ->
            if (tracks.isEmpty()) return@ensureAllTracksLoaded
            val externals = externalTracks.value
            val unified = unifiedTracks.value
            viewModelScope.launch {
                val ok = trackBatchActions.addToUnifiedPlaylist(
                    targetPlaylistId = targetPlaylistId,
                    tracks = tracks,
                    externals = externals,
                    unifiedTracks = unified,
                    showSuccessToast = false
                ) { message ->
                    _toastEvent.emit(message)
                }
                if (ok) _toastEvent.emit(AppI18n.current.playlist.toastImportedTracks(tracks.size))
            }
        }
    }

    // 新建歌单并把当前歌单全部歌曲导入进去
    fun createPlaylistAndImportAll(name: String, isPrivate: Boolean = false, targetPlatform: MusicPlatform = MusicPlatform.NETEASE) {
        ensureAllTracksLoaded { tracks ->
            if (tracks.isEmpty()) return@ensureAllTracksLoaded
            val externals = externalTracks.value
            val unified = unifiedTracks.value
            if (targetPlatform == MusicPlatform.KUGOU || tracks.any { unified[it.id]?.platform == MusicPlatform.KUGOU }) {
                viewModelScope.launch {
                    val ok = trackBatchActions.createPlaylistAndAdd(
                        name = name,
                        privacy = playlistPrivacyOf(isPrivate),
                        tracks = tracks,
                        externals = externals,
                        unifiedTracks = unified,
                        targetPlatform = targetPlatform,
                        showSuccessToast = false
                    ) { message ->
                        _toastEvent.emit(message)
                    }
                    if (ok) _toastEvent.emit(AppI18n.current.playlist.toastCreatedAndImportedTracks(tracks.size))
                }
                return@ensureAllTracksLoaded
            }
            val (externalRows, neteaseTracks) = tracks.partition { it.id in externals }
            viewModelScope.launch {
                createPlaylistAndAddSongUseCase(name, neteaseTracks.map { it.id }, playlistPrivacyOf(isPrivate)).collect { result ->
                    result.onSuccess { playlist ->
                        externalStore.add(playlist.id, externalRows.mapNotNull { externals[it.id] })
                        _toastEvent.emit(AppI18n.current.playlist.toastCreatedAndImportedTracks(tracks.size))
                    }.onFailure { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                    }
                }
            }
        }
    }

    fun toggleSubscribePlaylist() {
        val successState = _uiState.value as? PlaylistUiState.Success ?: return
        val id = successState.playlist.id
        val targetSubscribe = !successState.isSubscribed
        if (successState.platform == MusicPlatform.KUGOU) {
            if (isAlbumMode) {
                viewModelScope.launch { _toastEvent.emit(AppI18n.current.playlist.toastKugouSubscribeAlbumUnsupported) }
                return
            }
            val pid = PlaylistId.parseOrNull(successState.entityId) ?: return
            val router = platformPlaylistRouter ?: return
            viewModelScope.launch {
                val kugouAcc = userPreferences.activeAccountOf(MusicPlatform.KUGOU).firstOrNull()
                val optimisticPlaylist = if (targetSubscribe) {
                    val p = successState.playlist
                    UnifiedUserPlaylist(
                        id = pid,
                        name = p.name,
                        coverUrl = p.coverImgUrl,
                        playCount = p.playCount,
                        trackCount = maxOf(p.trackCount, p.tracks.size),
                        creator = p.creator?.toUnified(MusicPlatform.KUGOU),
                        isCollected = true
                    )
                } else {
                    null
                }
                val result = if (kugouAcc != null && libraryListStore != null) {
                    libraryListStore.setPlaylistSubscribed(
                        accountId = kugouAcc.accountId,
                        playlistId = pid,
                        subscribe = targetSubscribe,
                        optimisticItem = optimisticPlaylist
                    ) {
                        router.subscribePlaylist(pid, targetSubscribe).first()
                    }
                } else {
                    router.subscribePlaylist(pid, targetSubscribe).first()
                }
                result.onSuccess {
                    contentStore.updateKugouMetadata(pid, subscribed = targetSubscribe)
                    _uiState.update { state ->
                        if (state is PlaylistUiState.Success) state.copy(isSubscribed = targetSubscribe) else state
                    }
                    playlistMutationBus.emit(PlaylistMutationEvent.Subscribed(0L, targetSubscribe, entityId = pid))
                    _toastEvent.emit(AppI18n.current.playlist.toastSubscribedChanged(targetSubscribe, isAlbum = false))
                }.onFailure { e ->
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                }
            }
            return
        }
        viewModelScope.launch {
            val uid = userPreferences.userProfile.firstOrNull()?.uid
            val result = if (uid != null && libraryListStore != null) {
                val acc = AccountId.netease(uid)
                val p = successState.playlist
                if (isAlbumMode) {
                    val optimisticAlbum = if (targetSubscribe) {
                        UnifiedCollectedAlbum(
                            id = AlbumId.netease(id),
                            name = p.name,
                            coverUrl = p.coverImgUrl,
                            artists = p.artists.map { it.toUnified(MusicPlatform.NETEASE) },
                            size = maxOf(p.trackCount, p.tracks.size)
                        )
                    } else {
                        null
                    }
                    libraryListStore.setAlbumSubscribed(
                        accountId = acc,
                        albumId = AlbumId.netease(id),
                        subscribe = targetSubscribe,
                        optimisticItem = optimisticAlbum
                    ) {
                        playlistRepository.subscribeAlbum(id, targetSubscribe).first()
                    }
                } else {
                    val optimisticPlaylist = if (targetSubscribe) {
                        UnifiedUserPlaylist(
                            id = PlaylistId.netease(id),
                            name = p.name,
                            coverUrl = p.coverImgUrl,
                            playCount = p.playCount,
                            trackCount = maxOf(p.trackCount, p.trackIds.size, p.tracks.size),
                            ownerId = p.creator?.userId?.takeIf { it > 0L }?.let { AccountId.netease(it) },
                            creator = p.creator?.toUnified(MusicPlatform.NETEASE),
                            isCollected = true
                        )
                    } else {
                        null
                    }
                    libraryListStore.setPlaylistSubscribed(
                        accountId = acc,
                        playlistId = PlaylistId.netease(id),
                        subscribe = targetSubscribe,
                        optimisticItem = optimisticPlaylist
                    ) {
                        playlistRepository.subscribePlaylist(id, targetSubscribe).first()
                    }
                }
            } else {
                val flow = if (isAlbumMode) {
                    playlistRepository.subscribeAlbum(id, targetSubscribe)
                } else {
                    playlistRepository.subscribePlaylist(id, targetSubscribe)
                }
                flow.first()
            }
            result.onSuccess {
                if (isAlbumMode) {
                    contentStore.updateAlbumSubscribed(AlbumId.netease(id), targetSubscribe)
                } else {
                    contentStore.updateNeteaseMetadata(id, subscribed = targetSubscribe)
                }
                _uiState.update { state ->
                    if (state is PlaylistUiState.Success) state.copy(isSubscribed = targetSubscribe) else state
                }
                if (!isAlbumMode) {
                    playlistMutationBus.emit(PlaylistMutationEvent.Subscribed(id, targetSubscribe))
                }
                _toastEvent.emit(AppI18n.current.playlist.toastSubscribedChanged(targetSubscribe, isAlbumMode))
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
            }
        }
    }

    // 评论区 threadId：歌单为 A_PL_0_，专辑为 R_AL_3_，二者接口不通用
    private fun commentThreadId(id: Long): String = if (isAlbumMode) "R_AL_3_$id" else "A_PL_0_$id"

    fun loadPlaylistComments(playlistId: Long) {
        val currentState = _uiState.value as? PlaylistUiState.Success
        if (currentState != null && currentState.platform == MusicPlatform.KUGOU) {
            loadEntityComments()
            return
        }
        commentsController.load(commentThreadId(playlistId))
    }

    fun loadEntityComments() {
        val currentState = _uiState.value as? PlaylistUiState.Success ?: return
        if (currentState.platform != MusicPlatform.KUGOU) {
            commentsController.load(commentThreadId(currentState.playlist.id))
            return
        }
        if (currentState.isReadOnlyKugou) return
        val target = if (isAlbumMode) {
            AlbumId.parseOrNull(currentState.entityId)?.let { CommentTarget.AlbumTarget(albumId = it) }
        } else {
            PlaylistId.parseOrNull(currentState.entityId)?.let { CommentTarget.PlaylistTarget(playlistId = it) }
        } ?: return
        commentsController.loadTarget(target)
    }

    fun retryComments() {
        commentsController.retry()
    }

    private suspend fun activeCommentUser(): CommentUser? {
        return when (commentsController.activePlatform) {
            MusicPlatform.KUGOU -> {
                val acc = userPreferences.activeAccountOf(MusicPlatform.KUGOU).first() ?: return null
                CommentUser(
                    userId = acc.uid,
                    nickname = acc.nickname,
                    avatarUrl = acc.avatarUrl,
                    platform = MusicPlatform.KUGOU
                )
            }
            else -> {
                val profile = userPreferences.userProfile.first() ?: return null
                CommentUser(userId = profile.uid, nickname = profile.nickname, avatarUrl = profile.avatarUrl)
            }
        }
    }

    fun likeComment(comment: CommentItem) {
        viewModelScope.launch {
            if (activeCommentUser() == null) {
                _toastEvent.emit(AppI18n.current.playlist.toastLoginRequired)
                return@launch
            }
            commentsController.like(comment)
        }
    }

    fun changeCommentSort(sortType: CommentSortType) = commentsController.changeSort(sortType)
    fun loadMoreComments() = commentsController.loadMore()
    fun submitComment(content: String) {
        viewModelScope.launch {
            val user = activeCommentUser()
            if (user == null) {
                _toastEvent.emit(AppI18n.current.playlist.toastLoginRequired)
                return@launch
            }
            commentsController.submitComment(content, user)
        }
    }

    fun submitCommentReply(parentCommentId: Long, content: String) {
        viewModelScope.launch {
            val user = activeCommentUser()
            if (user == null) {
                _toastEvent.emit(AppI18n.current.playlist.toastLoginRequired)
                return@launch
            }
            commentsController.submitReply(parentCommentId, content, user)
        }
    }
    fun deleteCommentItem(comment: CommentItem) = commentsController.deleteComment(comment)
    fun openCommentFloor(comment: CommentItem) = commentsController.openFloor(comment)
    fun loadMoreCommentFloor() = commentsController.loadMoreFloor()
    fun closeCommentFloor() = commentsController.closeFloor()

    // 加载历史日推可用日期
    fun loadHistoryDates() {
        viewModelScope.launch {
            _historyRecommendState.update { it.copy(datesLoading = true) }
            homeRepository.getHistoryRecommendDates().collect { result ->
                result.onSuccess { dates ->
                    _historyRecommendState.update { it.copy(dates = dates) }
                }.onFailure {
                    _toastEvent.emit(it.toUserMessage(resourceProvider))
                }
                _historyRecommendState.update { it.copy(datesLoading = false) }
            }
        }
    }

    // 加载指定日期的历史日推歌曲
    fun loadHistoryDetail(date: String) {
        if (date == "weekly" || date == "all") {
            val type = if (date == "weekly") 1 else 0
            loadUserRecord(type)
            return
        }
        viewModelScope.launch {
            _historyRecommendState.update { it.copy(selectedDate = date, songsLoading = true) }
            homeRepository.getHistoryRecommendDetail(date).collect { result ->
                result.onSuccess { songs ->
                    val newTracks = songs.map { song ->
                        Track(
                            id = song.id,
                            name = song.name,
                            ar = song.ar,
                            al = song.al,
                            fee = song.fee,
                            privilege = song.privilege,
                            dt = song.dt
                        )
                    }
                    songQualityCache?.prefetch(newTracks)
                    _historyRecommendState.update { it.copy(songs = songs) }
                    _uiState.update { state ->
                        if (state is PlaylistUiState.Success && state.playlist.id == -1L) {
                            state.copy(playlist = state.playlist.copy(tracks = newTracks))
                        } else state
                    }
                }.onFailure {
                    _toastEvent.emit(it.toUserMessage(resourceProvider))
                }
                _historyRecommendState.update { it.copy(songsLoading = false) }
            }
        }
    }

    fun loadUserRecord(type: Int) {
        viewModelScope.launch {
            val dateLabel = if (type == 1) "最近一周" else "所有时间"
            _historyRecommendState.update { it.copy(selectedDate = dateLabel, songsLoading = true) }
            val profile = userPreferences.userProfile.first()
            if (profile == null) {
                _toastEvent.emit(AppI18n.current.playlist.toastLoginFirst)
                _historyRecommendState.update { it.copy(songsLoading = false) }
                return@launch
            }
            libraryRepository.getUserRecord(profile.uid, type).collect { result ->
                result.fold(
                    onSuccess = { records ->
                        val tracks = records.map { it.track }
                        songQualityCache?.prefetch(tracks)
                        val s = AppI18n.current.playlist
                        val detail = PlaylistDetail(
                            id = -2L,
                            name = s.listenRankTitle,
                            coverImgUrl = tracks.firstOrNull()?.al?.picUrl ?: "",
                            description = s.listenRankDescription,
                            playCount = 0L,
                            tracks = tracks
                        )
                        setUiSuccess(
                            PlaylistUiState.Success(
                                playlist = detail,
                                trackPlayCounts = records.associate { it.track.id to it.playCount }
                            )
                        )
                        _historyRecommendState.update { it.copy(songsLoading = false) }
                    },
                    onFailure = { error ->
                        _toastEvent.emit(error.toUserMessage(resourceProvider))
                        _historyRecommendState.update { it.copy(songsLoading = false) }
                    }
                )
            }
        }
    }

    fun playHistorySong(index: Int) {
        val songs = _historyRecommendState.value.songs
        if (songs.isEmpty()) return
        val queueItems = songs.map { song ->
            QueueItem(song.id, song.name, song.ar.joinToString { it.name }, song.al.picUrl)
        }
        playerManager.playQueue(queueItems, index.coerceIn(0, queueItems.size - 1), "历史日推")
    }

    fun toggleLikeSong(songId: Long, isLike: Boolean) {
        val unified = resolveTrackForCollect(songId)
        viewModelScope.launch {
            val flow = if (unified != null) {
                songLikeRepository.likeTrack(
                    trackId = unified.id,
                    like = isLike,
                    title = unified.name,
                    kugouMeta = unified.kugouMeta,
                    legacyExternalId = songId,
                    track = unified
                )
            } else {
                songLikeRepository.likeSong(songId, isLike)
            }
            flow.collect { result ->
                result.fold(
                    onSuccess = {
                        val s = AppI18n.current.playlist
                        _toastEvent.emit(if (isLike) s.toastAddedToLiked else s.toastRemovedFromLiked)
                    },
                    onFailure = { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                    }
                )
            }
        }
    }

    // 更新歌单信息（名称与简介）
    fun updatePlaylistInfo(
        id: Long,
        originalName: String,
        newName: String,
        originalDesc: String?,
        newDesc: String,
        coverBytes: ByteArray?,
        onComplete: (Boolean) -> Unit
    ) {
        if (_isSavingInfo.value) return
        val nameChanged = newName.isNotBlank() && newName != originalName
        val descChanged = newDesc != (originalDesc ?: "")

        if (!nameChanged && !descChanged && coverBytes == null) {
            onComplete(true)
            return
        }

        viewModelScope.launch {
            _isSavingInfo.value = true
            try {
            // 封面排在最前且失败即中止
            if (coverBytes != null) {
                val newCoverUrl = updatePlaylistCoverUseCase(id, coverBytes).getOrElse { e ->
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                    onComplete(false)
                    return@launch
                }
                externalStore.markCustomCover(PlaylistId.netease(id), newCoverUrl)
                contentStore.updateNeteaseMetadata(id, coverUrl = newCoverUrl)
                playlistMutationBus.emit(PlaylistMutationEvent.CoverUpdated(id, newCoverUrl))

                if (!nameChanged && !descChanged) {
                    _toastEvent.emit(AppI18n.current.playlist.toastCoverUpdated)
                    onComplete(true)
                    return@launch
                }
            }

            val nameDeferred = if (nameChanged) {
                async { playlistRepository.renamePlaylist(id, newName).first() }
            } else null

            val descDeferred = if (descChanged) {
                async { playlistRepository.updateDescription(id, newDesc).first() }
            } else null

            val nameResult = nameDeferred?.await()
            val descResult = descDeferred?.await()

            val nameSuccess = nameResult == null || nameResult.isSuccess
            val descSuccess = descResult == null || descResult.isSuccess

            if (nameSuccess || descSuccess) {
                contentStore.updateNeteaseMetadata(
                    playlistId = id,
                    name = if (nameSuccess && nameChanged) newName else null,
                    description = if (descSuccess && descChanged) newDesc else null
                )
            }

            if (nameSuccess && nameChanged) {
                playlistMutationBus.emit(PlaylistMutationEvent.Renamed(id, newName))
            }
            if (descSuccess && descChanged) {
                playlistMutationBus.emit(PlaylistMutationEvent.DescriptionUpdated(id, newDesc))
            }

            val s = AppI18n.current.playlist
            if (nameSuccess && descSuccess) {
                _toastEvent.emit(s.toastPlaylistInfoUpdated)
                onComplete(true)
            } else if (nameSuccess && !descSuccess) {
                val descMsg = descResult?.exceptionOrNull()?.toUserMessage(resourceProvider) ?: s.unknownError
                _toastEvent.emit(s.toastNameUpdatedDescFailed(descMsg))
                onComplete(false)
            } else if (!nameSuccess && descSuccess) {
                val nameMsg = nameResult?.exceptionOrNull()?.toUserMessage(resourceProvider) ?: s.unknownError
                _toastEvent.emit(s.toastDescUpdatedNameFailed(nameMsg))
                onComplete(false)
            } else {
                val err = nameResult?.exceptionOrNull() ?: descResult?.exceptionOrNull()
                _toastEvent.emit(err?.toUserMessage(resourceProvider) ?: s.toastUpdateFailed)
                onComplete(false)
            }
            } finally {
                _isSavingInfo.value = false
            }
        }
    }

    fun updatePlaylistInfoByEntity(
        entityId: String,
        originalName: String,
        newName: String,
        originalDesc: String?,
        newDesc: String,
        coverBytes: ByteArray?,
        onComplete: (Boolean) -> Unit
    ) {
        val legacyId = entityId.toLongOrNull()
        if (legacyId != null) {
            updatePlaylistInfo(legacyId, originalName, newName, originalDesc, newDesc, coverBytes, onComplete)
            return
        }
        val pid = PlaylistId.parseOrNull(entityId)
        val router = platformPlaylistRouter
        if (pid == null || router == null) {
            onComplete(false)
            return
        }
        if (_isSavingInfo.value) return
        val nameChanged = newName.isNotBlank() && newName != originalName
        val descChanged = newDesc != (originalDesc ?: "")
        if (!nameChanged && !descChanged && coverBytes == null) {
            onComplete(true)
            return
        }
        viewModelScope.launch {
            _isSavingInfo.value = true
            try {
                if (coverBytes != null) {
                    val newCoverUrl = router.updatePlaylistCover(pid, coverBytes).first().getOrElse { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                        onComplete(false)
                        return@launch
                    }
                    activeKugouPlaylist = activeKugouPlaylist?.copy(coverUrl = newCoverUrl, hasCustomCover = true)
                    externalStore.markCustomCover(pid, newCoverUrl)
                    contentStore.updateKugouMetadata(pid, coverUrl = newCoverUrl, hasCustomCover = true)
                    playlistMutationBus.emit(PlaylistMutationEvent.CoverUpdated(0L, newCoverUrl, entityId = pid))
                }
                if (nameChanged) {
                    router.renamePlaylist(pid, newName).first().getOrElse { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                        onComplete(false)
                        return@launch
                    }
                    contentStore.updateKugouMetadata(pid, name = newName)
                    playlistMutationBus.emit(PlaylistMutationEvent.Renamed(0L, newName, entityId = pid))
                }
                if (descChanged) {
                    router.updateDescription(pid, newDesc).first().getOrElse { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                        onComplete(false)
                        return@launch
                    }
                    contentStore.updateKugouMetadata(pid, description = newDesc)
                    playlistMutationBus.emit(PlaylistMutationEvent.DescriptionUpdated(0L, newDesc, entityId = pid))
                }
                _toastEvent.emit(AppI18n.current.playlist.toastPlaylistInfoUpdated)
                onComplete(true)
            } finally {
                _isSavingInfo.value = false
            }
        }
    }

    // 删除歌单
    fun deletePlaylist(id: Long, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val uid = userPreferences.userProfile.firstOrNull()?.uid
            val result = if (uid != null && libraryListStore != null) {
                libraryListStore.deletePlaylist(AccountId.netease(uid), PlaylistId.netease(id)) {
                    playlistRepository.deletePlaylist(id).first()
                }
            } else {
                playlistRepository.deletePlaylist(id).first()
            }
            result.fold(
                onSuccess = {
                    externalStore.clearPlaylist(id)
                    playlistMutationBus.emit(PlaylistMutationEvent.Deleted(id))
                    _toastEvent.emit(AppI18n.current.playlist.toastPlaylistDeleted)
                    onSuccess()
                },
                onFailure = { error ->
                    _toastEvent.emit(error.toUserMessage(resourceProvider))
                }
            )
        }
    }

    fun deletePlaylistByEntity(entityId: String, onSuccess: () -> Unit) {
        val legacyId = entityId.toLongOrNull()
        if (legacyId != null) {
            deletePlaylist(legacyId, onSuccess)
            return
        }
        val pid = PlaylistId.parseOrNull(entityId) ?: return
        val router = platformPlaylistRouter ?: return
        viewModelScope.launch {
            val kugouAcc = userPreferences.activeAccountOf(MusicPlatform.KUGOU).firstOrNull()
            val result = if (kugouAcc != null && libraryListStore != null) {
                libraryListStore.deletePlaylist(kugouAcc.accountId, pid) {
                    router.deletePlaylist(pid).first()
                }
            } else {
                router.deletePlaylist(pid).first()
            }
            result.fold(
                onSuccess = {
                    externalStore.clearPlaylist(pid)
                    playlistMutationBus.emit(PlaylistMutationEvent.Deleted(0L, entityId = pid))
                    _toastEvent.emit(AppI18n.current.playlist.toastPlaylistDeleted)
                    onSuccess()
                },
                onFailure = { error ->
                    _toastEvent.emit(error.toUserMessage(resourceProvider))
                }
            )
        }
    }

    // ==================== 半屏添加音乐搜索与添加 ====================

    private val _addMusicSearchQuery = MutableStateFlow("")
    val addMusicSearchQuery: StateFlow<String> = _addMusicSearchQuery.asStateFlow()

    private val _addMusicSearchState = MutableStateFlow<AddMusicSearchState>(AddMusicSearchState.Idle)
    val addMusicSearchState: StateFlow<AddMusicSearchState> = _addMusicSearchState.asStateFlow()

    private val _addMusicSource = MutableStateFlow(MusicPlatform.NETEASE)
    val addMusicSource: StateFlow<MusicPlatform> = _addMusicSource.asStateFlow()

    val availableAddMusicSources: StateFlow<List<MusicPlatform>> = isKugouEnabled
        .map { enabled ->
            if (enabled && platformSearchRouter != null) listOf(MusicPlatform.NETEASE, MusicPlatform.KUGOU)
            else listOf(MusicPlatform.NETEASE)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, listOf(MusicPlatform.NETEASE))

    private val _addMusicUnifiedTracks = LinkedHashMap<Long, UnifiedTrack>()
    private var addMusicSearchJob: Job? = null

    fun setAddMusicSource(platform: MusicPlatform) {
        val target = if (platform == MusicPlatform.KUGOU && (!isKugouEnabled.value || platformSearchRouter == null)) {
            MusicPlatform.NETEASE
        } else {
            platform
        }
        if (_addMusicSource.value == target) return
        _addMusicSource.value = target
        val current = _addMusicSearchQuery.value
        if (current.isNotBlank()) {
            updateAddMusicSearchQuery(current)
        }
    }

    fun updateAddMusicSearchQuery(query: String) {
        _addMusicSearchQuery.value = query
        addMusicSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _addMusicSearchState.value = AddMusicSearchState.Idle
            return
        }
        addMusicSearchJob = viewModelScope.launch {
            delay(300)
            _addMusicSearchState.value = AddMusicSearchState.Loading
            val source = _addMusicSource.value
            val kugouEnabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
            if (source == MusicPlatform.KUGOU && kugouEnabled && platformSearchRouter != null) {
                platformSearchRouter.search(MusicPlatform.KUGOU, trimmed, UnifiedSearchType.SONG, offset = 0, limit = 30)
                    .collect { result ->
                        result.fold(
                            onSuccess = { pageResult ->
                                val unifiedList = pageResult.items
                                    .filterIsInstance<UnifiedSearchResultItem.SongItem>()
                                    .map { it.track }
                                songQualityCache?.prefetchTracks(MusicPlatform.KUGOU, unifiedList)
                                val displayTracks = unifiedList.map { unified ->
                                    unified.toDisplayTrack().also { _addMusicUnifiedTracks[it.id] = unified }
                                }
                                _addMusicSearchState.value = AddMusicSearchState.Success(displayTracks)
                            },
                            onFailure = { error ->
                                _addMusicSearchState.value = AddMusicSearchState.Error(error.toUserMessage(resourceProvider))
                            }
                        )
                    }
            } else {
                searchRepository.search(trimmed, SearchType.SONG, offset = 0, limit = 30).collect { result ->
                    result.fold(
                        onSuccess = { pageResult ->
                            val tracks = pageResult.items.filterIsInstance<SearchResultItem.SongItem>().map { it.track }
                            songQualityCache?.prefetch(tracks)
                            _addMusicSearchState.value = AddMusicSearchState.Success(tracks)
                        },
                        onFailure = { error ->
                            _addMusicSearchState.value = AddMusicSearchState.Error(error.toUserMessage(resourceProvider))
                        }
                    )
                }
            }
        }
    }

    fun clearAddMusicSearch() {
        addMusicSearchJob?.cancel()
        _addMusicSearchQuery.value = ""
        _addMusicSearchState.value = AddMusicSearchState.Idle
        _addMusicUnifiedTracks.clear()
    }

    fun addTrackToPlaylist(playlistId: Long, track: Track, onComplete: (Boolean) -> Unit = {}) {
        val currentState = _uiState.value as? PlaylistUiState.Success
        if (currentState != null && currentState.platform == MusicPlatform.KUGOU) {
            addTrackToEntityPlaylist(currentState.entityId, track, onComplete = onComplete)
            return
        }
        val unified = _addMusicUnifiedTracks[track.id]
        if (unified != null && unified.platform != MusicPlatform.NETEASE && platformPlaylistRouter != null) {
            addTrackToEntityPlaylist(playlistId.toString(), track, onComplete = onComplete)
            return
        }
        viewModelScope.launch {
            contentStore.addNeteaseTracks(playlistId, listOf(track)) {
                playlistRepository.manipulatePlaylistTracks("add", playlistId, listOf(track.id)).first()
            }.onSuccess {
                _toastEvent.emit(AppI18n.current.playlist.toastAddedToPlaylist)
                onComplete(true)
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
                onComplete(false)
            }
        }
    }

    fun addTrackToEntityPlaylist(
        entityId: String,
        track: Track,
        unifiedTrack: UnifiedTrack? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val pid = entityId.toLongOrNull()?.let { PlaylistId.netease(it) } ?: PlaylistId.parseOrNull(entityId)
        val router = platformPlaylistRouter
        if (pid == null || router == null) {
            val legacyId = entityId.toLongOrNull()
            if (legacyId != null) {
                addTrackToPlaylist(legacyId, track, onComplete)
            } else {
                onComplete(false)
            }
            return
        }
        val unified = unifiedTrack
            ?: _addMusicUnifiedTracks[track.id]
            ?: unifiedTracks.value[track.id]
            ?: externalTracks.value[track.id]?.toUnified()
            ?: runCatching { track.toUnified() }.getOrElse {
                viewModelScope.launch { _toastEvent.emit(AppI18n.current.playlist.toastAddTrackUnsupported) }
                onComplete(false)
                return
            }
        if (pid.platform == MusicPlatform.NETEASE && unified.platform == MusicPlatform.NETEASE) {
            addTrackToPlaylist(pid.neteaseIdOrNull()!!, track, onComplete)
            return
        }
        viewModelScope.launch {
            router.addTracksToPlaylist(pid, listOf(unified)).first().fold(
                onSuccess = {
                    _toastEvent.emit(AppI18n.current.playlist.toastAddedToPlaylist)
                    contentStore.markPlaylistDirty(pid)
                    onComplete(true)
                },
                onFailure = { e ->
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                    onComplete(false)
                }
            )
        }
    }

    // ==================== 拖拽排序保存 ====================

    // 外部歌曲的位置由加入时间决定，不参与网易云的顺序覆盖
    fun updateTrackOrder(playlistId: Long, orderedTracks: List<Track>, onComplete: (Boolean) -> Unit) {
        val currentState = _uiState.value as? PlaylistUiState.Success
        if (currentState != null && currentState.platform == MusicPlatform.KUGOU) {
            updateTrackOrderByEntity(currentState.entityId, orderedTracks, onComplete)
            return
        }
        val newTracks = orderedTracks.filter { it.id > 0L }
        // op=update 是全量覆盖，空列表会把整个歌单清空
        if (newTracks.isEmpty()) {
            onComplete(false)
            return
        }
        viewModelScope.launch {
            contentStore.reorderNeteaseTracks(playlistId, newTracks) {
                playlistRepository.manipulatePlaylistTracks("update", playlistId, newTracks.map { it.id }).first()
            }.onSuccess {
                _toastEvent.emit(AppI18n.current.playlist.toastTrackOrderUpdated)
                onComplete(true)
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
                onComplete(false)
            }
        }
    }

    fun updateTrackOrderByEntity(entityId: String, orderedTracks: List<Track>, onComplete: (Boolean) -> Unit) {
        val legacyId = entityId.toLongOrNull()
        if (legacyId != null) {
            updateTrackOrder(legacyId, orderedTracks, onComplete)
            return
        }
        val pid = PlaylistId.parseOrNull(entityId)
        val router = platformPlaylistRouter
        if (pid == null || router == null) {
            onComplete(false)
            return
        }
        val currentUnifiedMap = unifiedTracks.value
        val samePlatformUnified = orderedTracks.mapNotNull { track ->
            currentUnifiedMap[track.id]?.takeIf { it.platform == pid.platform }
        }
        if (samePlatformUnified.isEmpty()) {
            onComplete(false)
            return
        }
        val listVer = (_uiState.value as? PlaylistUiState.Success)?.listVer ?: 0L
        viewModelScope.launch {
            router.sortPlaylistTracks(pid, samePlatformUnified, listVer).first().fold(
                onSuccess = {
                    _toastEvent.emit(AppI18n.current.playlist.toastTrackOrderUpdated)
                    contentStore.markPlaylistDirty(pid)
                    onComplete(true)
                },
                onFailure = { e ->
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                    onComplete(false)
                }
            )
        }
    }

    private fun PlaylistUiState.Success.resolveBatchTag(fallbackId: Long = playlist.id): String =
        if (platform == MusicPlatform.KUGOU && entityId.isNotBlank()) "playlist_$entityId" else "playlist_$fallbackId"

    // 批量下载歌单曲目：超过1000首的歌单先补全全部曲目再入队
    fun downloadPlaylist(playlistId: Long, playlistName: String, level: String) {
        val batchTag = (_uiState.value as? PlaylistUiState.Success)?.resolveBatchTag(playlistId)
            ?: "playlist_$playlistId"
        withAllTracks { all ->
            val unifiedMap = buildUnifiedTrackMap()
            val downloadTracks = all.mapNotNull { track ->
                val unified = unifiedMap[track.id]
                when {
                    unified != null && unified.platform == MusicPlatform.KUGOU -> unified.toDownloadTrackInfo()
                    track.id > 0L -> track.toDownloadTrackInfo()
                    else -> null
                }
            }
            if (downloadTracks.isEmpty()) {
                viewModelScope.launch { _toastEvent.emit(AppI18n.current.playlist.toastNoDownloadableTracks) }
                return@withAllTracks
            }
            viewModelScope.launch {
                val result = songDownloadManager.enqueueBatch(
                    downloadTracks, level, batchTag = batchTag, batchLabel = playlistName
                )
                _toastEvent.emit(result.toToastMessage())
            }
        }
    }

    // 下载单首歌曲
    fun downloadTrack(track: Track, level: String) {
        val unified = buildUnifiedTrackMap()[track.id]
        val downloadTrack = when {
            unified != null && unified.platform == MusicPlatform.KUGOU -> unified.toDownloadTrackInfo()
            track.id > 0L -> track.toDownloadTrackInfo()
            else -> {
                viewModelScope.launch { _toastEvent.emit(AppI18n.current.playlist.toastExternalDownloadUnsupported) }
                return
            }
        }
        songDownloadManager.enqueueSingle(downloadTrack, level)
        viewModelScope.launch { _toastEvent.emit(AppI18n.current.playlist.toastAddedToDownloadQueue) }
    }
}

// 半屏添加音乐搜索状态
sealed interface AddMusicSearchState {
    data object Idle : AddMusicSearchState
    data object Loading : AddMusicSearchState
    data class Success(val tracks: List<Track>) : AddMusicSearchState
    data class Error(val message: String) : AddMusicSearchState
}
