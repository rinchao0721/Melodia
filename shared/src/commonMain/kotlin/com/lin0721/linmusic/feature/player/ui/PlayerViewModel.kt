package com.lin0721.linmusic.feature.player.ui

import com.lin0721.linmusic.core.player.LyricsResolver
import com.lin0721.linmusic.core.player.LyricsSource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.preferences.FullPlayerCardLayout
import com.lin0721.linmusic.core.preferences.FullPlayerCardSetting
import com.lin0721.linmusic.core.preferences.PlayerButtonLayout
import com.lin0721.linmusic.core.preferences.PlayerButtonLayoutConfig
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.kugou.KugouArtistLink
import com.lin0721.linmusic.core.kugou.KugouArtistService
import com.lin0721.linmusic.core.kugou.KugouTrackLinkResolver
import com.lin0721.linmusic.core.kugou.KugouTrackLinks
import com.lin0721.linmusic.core.librarystore.LibraryListStore
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.ArtistId
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.download.DownloadTrackInfo
import com.lin0721.linmusic.core.download.SongDownloader
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.download.toDownloadTrackInfo
import com.lin0721.linmusic.core.model.getQualityDisplayName
import com.lin0721.linmusic.core.network.NetworkStateProvider
import com.lin0721.linmusic.core.model.ArtistAlbum
import com.lin0721.linmusic.core.model.ArtistDetailInfo
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.model.ArtistInfo
import com.lin0721.linmusic.core.player.domain.LyricLine
import com.lin0721.linmusic.core.player.domain.LyricProgressTracker
import com.lin0721.linmusic.feature.artist.data.ArtistRepository
import com.lin0721.linmusic.core.comment.data.CommentRepository
import com.lin0721.linmusic.core.comment.data.qqSongThreadId
import com.lin0721.linmusic.core.source.QQSongIdResolver
import com.lin0721.linmusic.core.songlike.LoadLikedSongIdsUseCase
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.core.ui.components.CollectPromptEvent
import com.lin0721.linmusic.core.ui.components.PlaylistCollectItem
import com.lin0721.linmusic.core.ui.components.PlaylistCollectState
import com.lin0721.linmusic.feature.playlist.domain.SongCollectDelegate
import com.lin0721.linmusic.feature.podcast.domain.PodcastProgressEntry
import com.lin0721.linmusic.feature.podcast.ui.PodcastPlayerController
import com.lin0721.linmusic.feature.podcast.ui.PodcastPlayerState
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.feature.player.data.PlayerRepository
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.feature.player.domain.SongWikiData
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import com.lin0721.linmusic.core.model.CommentItem
import com.lin0721.linmusic.core.model.CommentUser
import com.lin0721.linmusic.core.comment.data.CommentSortType
import com.lin0721.linmusic.core.comment.domain.CommentsSectionController
import com.lin0721.linmusic.core.comment.domain.CommentComposerState
import com.lin0721.linmusic.core.comment.domain.CommentFloorState
import com.lin0721.linmusic.core.comment.ui.CommentsState
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.platform.repository.CommentTarget
import com.lin0721.linmusic.core.platform.repository.PlatformCommentRouter
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRouter
import com.lin0721.linmusic.core.source.MusicPlatform

// 单个艺人的完整状态数据
data class ArtistCardItem(
    val artistId: Long,
    val artistName: String,
    val artistDetail: ArtistDetailInfo? = null,
    val fansCount: Long? = null,
    val isFollowed: Boolean = false,
    val isLoading: Boolean = false,
    val rawArtistId: String = ""
)

// 当前播放歌曲的详情聚合状态：歌词/歌曲详情/歌手资料等异步分别到达，各自保留独立的 loading/nullable 语义
data class PlayerSongDetailState(
    val songDetail: Track? = null,
    val lyrics: List<LyricLine> = emptyList(),
    val lyricsSource: LyricsSource? = null,
    val isLyricsLoading: Boolean = false,
    // 小歌词专用：多源择优会先后发出多批歌词，这里只在全部来源结束后写入，避免小歌词中途跳变
    val miniLyricLines: List<LyricLine> = emptyList(),
    val isMiniLyricLoading: Boolean = true,
    val songWiki: SongWikiData? = null,
    val isSongWikiLoading: Boolean = false,
    val chorusStartMs: Long? = null,
    val similarArtists: List<ArtistInfo> = emptyList(),
    val isSimilarArtistsLoading: Boolean = false,
    val artistAlbums: List<ArtistAlbum> = emptyList(),
    val isArtistAlbumsLoading: Boolean = false,
    val isLiked: Boolean = false,
    val artists: List<ArtistCardItem> = emptyList(),
    val selectedArtistIndex: Int = 0,
    // 未匹配网易云的本地歌曲，没有评论/百科等在线数据
    val isLocalOnly: Boolean = false,
    // 外部平台歌曲同样没有网易云在线数据，但评论取自 QQ 音乐或酷狗
    val isExternal: Boolean = false,
    val isKugou: Boolean = false,
    val albumName: String = "",
    // 酷狗曲目的专辑与歌手规范 id，供歌名、歌手跳转
    val kugouLinks: KugouTrackLinks? = null
) {
    val resolvedAlbumName: String
        get() = songDetail?.al?.name?.takeIf { it.isNotBlank() }
            ?: albumName.takeIf { it.isNotBlank() }
            ?: kugouLinks?.albumName?.takeIf { it.isNotBlank() }
            ?: songWiki?.album?.takeIf { it.isNotBlank() }
            ?: ""

    val currentArtistItem: ArtistCardItem?
        get() = artists.getOrNull(selectedArtistIndex) ?: artists.firstOrNull()

    val artistDetail: ArtistDetailInfo?
        get() = currentArtistItem?.artistDetail
    val isArtistDetailLoading: Boolean
        get() = currentArtistItem?.isLoading ?: false
    val artistFansCount: Long?
        get() = currentArtistItem?.fansCount
    val isArtistFollowed: Boolean
        get() = currentArtistItem?.isFollowed ?: false
}

class PlayerViewModel(
    private val loadLikedSongIdsUseCase: LoadLikedSongIdsUseCase,
    private val networkStateProvider: NetworkStateProvider,
    private val playerRepository: PlayerRepository,
    private val playbackRepository: PlaybackRepository,
    private val artistRepository: ArtistRepository,
    private val commentRepository: CommentRepository,
    private val songLikeRepository: SongLikeRepository,
    private val songCollectDelegate: SongCollectDelegate,
    val playerManager: PlaybackController,
    private val userPreferences: UserPreferences,
    private val settingsPreferences: SettingsPreferences,
    private val resourceProvider: ResourceProvider,
    private val songDownloadManager: SongDownloader,
    private val lyricsResolver: LyricsResolver,
    private val podcastPlayer: PodcastPlayerController,
    private val qqSongIdResolver: QQSongIdResolver,
    private val platformCommentRouter: PlatformCommentRouter? = null,
    private val platformDiscoverRouter: PlatformDiscoverRouter? = null,
    private val kugouArtistService: KugouArtistService? = null,
    private val kugouTrackLinkResolver: KugouTrackLinkResolver? = null,
    private val libraryListStore: LibraryListStore? = null
) : ViewModel() {

    // 监听 WiFi 下的播放音质设置
    val wifiQuality = settingsPreferences.wifiQuality.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "lossless"
    )

    // 监听移动网络下的播放音质设置
    val mobileQuality = settingsPreferences.mobileQuality.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "standard"
    )

    // 判断当前是否连接 WiFi
    fun isWifiConnected(): Boolean = networkStateProvider.isWifiConnected()

    val personalFmMode: StateFlow<PersonalFmMode> = settingsPreferences.personalFmMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PersonalFmMode.DEFAULT
    )

    // 根据网络状态动态获取并组合成当前的活动播放音质 Flow
    val activeQuality: StateFlow<String> = settingsPreferences.wifiQuality
        .combine(settingsPreferences.mobileQuality) { wifi, mobile ->
            if (isWifiConnected()) wifi else mobile
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "standard"
        )

    // 监听默认下载音质与下载前询问开关
    val defaultDownloadQuality: StateFlow<String> = settingsPreferences.downloadQuality.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "lossless"
    )

    val askDownloadQuality: StateFlow<Boolean> = settingsPreferences.askDownloadQuality.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    // 下载当前播放歌曲或播客节目
    fun downloadCurrentSong(
        songId: Long,
        songName: String,
        artistName: String,
        albumName: String,
        coverUrl: String?,
        albumYear: Int,
        level: String = defaultDownloadQuality.value,
        isPodcast: Boolean = false,
        radioId: Long = 0L
    ) {
        viewModelScope.launch {
            val currentItem = playerManager.currentQueueItem.value
                ?.takeIf { songId == 0L || it.songId == songId }
                ?: playerManager.queue.value.firstOrNull { it.songId == songId }
            val kugouItem = currentItem?.takeIf { !isPodcast && it.effectivePlatform == MusicPlatform.KUGOU }
            if (kugouItem != null) {
                val base = kugouItem.toUnifiedTrack().toDownloadTrackInfo()
                val resolvedAlbum = albumName.ifBlank {
                    base.albumName.ifBlank { _songDetailState.value.resolvedAlbumName }
                }
                songDownloadManager.enqueueSingle(
                    base.copy(
                        songName = songName.ifBlank { base.songName },
                        artistName = artistName.ifBlank { base.artistName },
                        albumName = resolvedAlbum,
                        coverUrl = coverUrl?.takeIf { it.isNotBlank() } ?: base.coverUrl,
                        albumYear = if (albumYear > 0) albumYear else base.albumYear
                    ),
                    level
                )
                _toastEvent.emit("已加入下载队列（${getQualityDisplayName(level)}）")
                return@launch
            }
            if (songId <= 0) {
                _toastEvent.emit(AppI18n.current.player.core.toastIncompleteDownloadSongInfo)
                return@launch
            }
            songDownloadManager.enqueueSingle(
                DownloadTrackInfo(
                    songId = songId,
                    songName = songName,
                    artistName = artistName,
                    albumName = albumName,
                    coverUrl = coverUrl,
                    albumYear = albumYear,
                    isPodcast = isPodcast,
                    radioId = radioId
                ),
                level
            )
            _toastEvent.emit(AppI18n.current.player.core.toastAddedToDownloadQueue(getQualityDisplayName(level)))
        }
    }

    // 全屏播放页信息卡片顺序与显隐
    val fullPlayerCardLayout: StateFlow<List<FullPlayerCardSetting>> = settingsPreferences.fullPlayerCardLayout.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FullPlayerCardLayout.DEFAULT
    )

    val playerButtonLayout: StateFlow<PlayerButtonLayoutConfig> = settingsPreferences.playerButtonLayout.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerButtonLayout.DEFAULT
    )

    // 播放页小歌词显隐
    val showMiniLyric: StateFlow<Boolean> = settingsPreferences.showMiniLyric.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    fun toggleMiniLyric(show: Boolean) {
        viewModelScope.launch {
            settingsPreferences.saveShowMiniLyric(show)
        }
    }

    // 播放页动态封面开关与当前动态封面视频地址
    val dynamicCoverEnabled: StateFlow<Boolean> = settingsPreferences.dynamicCoverEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    fun toggleDynamicCover(enabled: Boolean) {
        viewModelScope.launch {
            settingsPreferences.saveDynamicCoverEnabled(enabled)
        }
    }

    private val _dynamicCoverUrl = MutableStateFlow<String?>(null)
    val dynamicCoverUrl: StateFlow<String?> = _dynamicCoverUrl.asStateFlow()

    private val _dynamicCoverCacheKey = MutableStateFlow<String?>(null)
    val dynamicCoverCacheKey: StateFlow<String?> = _dynamicCoverCacheKey.asStateFlow()

    // 内存缓存：songId -> 动态封面视频地址（null 表示该歌曲无动态封面），切账号时清空
    private var dynamicCoverCachedUid: Long? = null
    private val dynamicCoverCache = object : LinkedHashMap<Long, String?>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, String?>): Boolean = size > 200
    }

    // 视频地址带签名会过期，播放失败时淘汰对应缓存，下次切回重新请求
    fun onDynamicCoverPlaybackFailed(videoUrl: String) {
        dynamicCoverCache.entries.removeAll { it.value == videoUrl }
        if (_dynamicCoverUrl.value == videoUrl) {
            _dynamicCoverUrl.value = null
            _dynamicCoverCacheKey.value = null
        }
    }

    // 播放页 MV 背景开关、清晰度与当前 MV 播放地址
    val mvBackgroundEnabled: StateFlow<Boolean> = settingsPreferences.mvBackgroundEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val mvBackgroundResolution: StateFlow<Int> = settingsPreferences.mvBackgroundResolution.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsPreferences.MV_RESOLUTION_720
    )

    val mvBackgroundDisplayMode: StateFlow<String> = settingsPreferences.mvBackgroundDisplayMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsPreferences.MV_DISPLAY_MODE_FILL
    )

    fun toggleMvBackground(enabled: Boolean) {
        viewModelScope.launch {
            settingsPreferences.saveMvBackgroundEnabled(enabled)
        }
    }

    private val _mvUrl = MutableStateFlow<String?>(null)
    val mvUrl: StateFlow<String?> = _mvUrl.asStateFlow()

    private val _mvCacheKey = MutableStateFlow<String?>(null)
    val mvCacheKey: StateFlow<String?> = _mvCacheKey.asStateFlow()

    private data class MvCacheKey(val songId: Long, val resolution: Int)

    // 内存缓存：(songId, resolution) -> MV 地址（null 表示该歌曲无 MV），切账号时清空
    private var mvCachedUid: Long? = null
    private val mvCache = object : LinkedHashMap<MvCacheKey, String?>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<MvCacheKey, String?>): Boolean = size > 200
    }

    // MV 地址带签名会过期，播放失败时淘汰对应缓存，下次切回重新请求
    fun onMvPlaybackFailed(videoUrl: String) {
        mvCache.entries.removeAll { it.value == videoUrl }
        if (_mvUrl.value == videoUrl) {
            _mvUrl.value = null
            _mvCacheKey.value = null
        }
    }

    // 歌词小卡片是否显示翻译
    val lyricsCardShowTranslation: StateFlow<Boolean> = settingsPreferences.lyricsCardShowTranslation.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    fun setLyricsCardShowTranslation(show: Boolean) {
        viewModelScope.launch {
            settingsPreferences.saveLyricsCardShowTranslation(show)
        }
    }

    // 播放页实际音质显隐
    val showPlaybackQuality: StateFlow<Boolean> = settingsPreferences.showPlaybackQuality.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    // 播放页播放来源显隐
    val showPlaybackSource: StateFlow<Boolean> = settingsPreferences.showPlaybackSource.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    // 更新当前环境的音质设置并重新加载当前歌曲播放
    fun updateQuality(quality: String) {
        viewModelScope.launch {
            if (isWifiConnected()) {
                settingsPreferences.saveWifiQuality(quality)
            } else {
                settingsPreferences.saveMobileQuality(quality)
            }
            playerManager.reloadCurrentTrack()
        }
    }

    private val _primaryLyricIndex = MutableStateFlow(-1)
    val primaryLyricIndex: StateFlow<Int> = _primaryLyricIndex.asStateFlow()
    val currentLyricIndex: StateFlow<Int> = primaryLyricIndex

    // 需要同时高亮的行集合。对唱与背景和声的时间区间会重叠，单个 index 表达不了，
    // 供全屏歌词与播放页歌词卡按 index in activeLyricIndices 判定。
    private val _activeLyricIndices = MutableStateFlow<Set<Int>>(emptySet())
    val activeLyricIndices: StateFlow<Set<Int>> = _activeLyricIndices.asStateFlow()

    // 有状态的歌词播放进度。advance() 的 displayIndices 需要「旧行在新行加入前继续保持显示」，
    // 这个判断依赖上一次的状态，所以必须跨进度回调持有；无状态的 activeIndices 表达不了。
    private val lyricProgress = LyricProgressTracker()

    private val _songDetailState = MutableStateFlow(PlayerSongDetailState())
    val songDetailState: StateFlow<PlayerSongDetailState> = _songDetailState.asStateFlow()

    private val commentsController = CommentsSectionController(
        scope = viewModelScope,
        repository = commentRepository,
        onToast = { message -> _toastEvent.emit(message) },
        resourceProvider = resourceProvider,
        platformCommentRouter = platformCommentRouter
    )
    val commentsState: StateFlow<CommentsState> = commentsController.commentsState
    val composerState: StateFlow<com.lin0721.linmusic.core.comment.domain.CommentComposerState> = commentsController.composerState
    val floorState: StateFlow<com.lin0721.linmusic.core.comment.domain.CommentFloorState> = commentsController.floorState

    val userProfile = userPreferences.userProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val kugouAccount: StateFlow<StoredAccount?> = userPreferences.activeAccountOf(MusicPlatform.KUGOU).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    val collectState: StateFlow<PlaylistCollectState> = songCollectDelegate.state
    val collectPromptEvent: SharedFlow<CollectPromptEvent> = songCollectDelegate.collectPromptEvent

    // 播客节目的电台订阅状态；非播客播放时 isPodcast 为假
    val podcastState: StateFlow<PodcastPlayerState> = podcastPlayer.state
    val podcastProgress: StateFlow<Map<Long, PodcastProgressEntry>> = podcastPlayer.progressMap

    fun toggleSubscribe() = podcastPlayer.toggleSubscribe { _toastEvent.emit(it) }

    private var currentSongId: Long = -1L
    private var currentQueueAlbumName: String = ""

    init {
        loadLikedSongIds()
        observeLikedState()
        observeTrackChanges()
        observeDynamicCover()
        observeMvBackground()
        observePosition()
    }

    private fun observeDynamicCover() {
        viewModelScope.launch {
            combine(
                settingsPreferences.dynamicCoverEnabled.distinctUntilChanged(),
                playerManager.nowPlaying.map { it?.songId ?: -1L }.distinctUntilChanged(),
                userPreferences.userProfile.map { it?.uid }.distinctUntilChanged()
            ) { enabled, songId, uid -> Triple(enabled, songId, uid) }
                .collectLatest { (enabled, songId, uid) ->
                    if (uid != dynamicCoverCachedUid) {
                        dynamicCoverCache.clear()
                        dynamicCoverCachedUid = uid
                        _dynamicCoverUrl.value = null
                        _dynamicCoverCacheKey.value = null
                    }
                    if (!enabled || songId <= 0L) {
                        _dynamicCoverUrl.value = null
                        _dynamicCoverCacheKey.value = null
                        return@collectLatest
                    }
                    val currentItem = playerManager.currentQueueItem.value?.takeIf { it.songId == songId }
                        ?: playerManager.queue.value.firstOrNull { it.songId == songId }
                    if (!isNeteaseDynamicCoverCandidate(songId, currentItem, playerManager.playContext.value)) {
                        _dynamicCoverUrl.value = null
                        _dynamicCoverCacheKey.value = null
                        return@collectLatest
                    }
                    if (dynamicCoverCache.containsKey(songId)) {
                        val cachedUrl = dynamicCoverCache[songId]
                        _dynamicCoverUrl.value = cachedUrl
                        _dynamicCoverCacheKey.value = if (cachedUrl != null) dynamicCoverCacheKey(songId) else null
                        return@collectLatest
                    }
                    // 切歌请求未命中缓存时先保留上一首视频，超时未返回再置空以免旧视频长时间滞留
                    coroutineScope {
                        val timeoutJob = if (_dynamicCoverUrl.value != null) {
                            launch {
                                delay(DYNAMIC_COVER_TIMEOUT_MS)
                                _dynamicCoverUrl.value = null
                                _dynamicCoverCacheKey.value = null
                            }
                        } else {
                            null
                        }
                        try {
                            playerRepository.getDynamicCover(songId).collect { result ->
                                timeoutJob?.cancel()
                                result.onSuccess { url ->
                                    dynamicCoverCache[songId] = url
                                    _dynamicCoverUrl.value = url
                                    _dynamicCoverCacheKey.value = if (url != null) dynamicCoverCacheKey(songId) else null
                                }.onFailure {
                                    _dynamicCoverUrl.value = null
                                    _dynamicCoverCacheKey.value = null
                                }
                            }
                        } finally {
                            timeoutJob?.cancel()
                        }
                    }
                }
        }
    }

    private fun observeMvBackground() {
        viewModelScope.launch {
            combine(
                settingsPreferences.mvBackgroundEnabled.distinctUntilChanged(),
                settingsPreferences.mvBackgroundResolution.distinctUntilChanged(),
                playerManager.nowPlaying.map { it?.songId ?: -1L }.distinctUntilChanged(),
                userPreferences.userProfile.map { it?.uid }.distinctUntilChanged()
            ) { enabled, resolution, songId, uid ->
                MvRequestParams(enabled, resolution, songId, uid)
            }
                .collectLatest { (enabled, resolution, songId, uid) ->
                    if (uid != mvCachedUid) {
                        mvCache.clear()
                        mvCachedUid = uid
                        _mvUrl.value = null
                        _mvCacheKey.value = null
                    }
                    if (!enabled || songId <= 0L) {
                        _mvUrl.value = null
                        _mvCacheKey.value = null
                        return@collectLatest
                    }
                    val currentItem = playerManager.currentQueueItem.value?.takeIf { it.songId == songId }
                        ?: playerManager.queue.value.firstOrNull { it.songId == songId }
                    if (!isNeteaseDynamicCoverCandidate(songId, currentItem, playerManager.playContext.value)) {
                        _mvUrl.value = null
                        _mvCacheKey.value = null
                        return@collectLatest
                    }
                    val cacheKey = MvCacheKey(songId, resolution)
                    if (mvCache.containsKey(cacheKey)) {
                        val cachedUrl = mvCache[cacheKey]
                        _mvUrl.value = cachedUrl
                        _mvCacheKey.value = if (cachedUrl != null) mvVideoCacheKey(songId, resolution) else null
                        return@collectLatest
                    }
                    // 切歌请求未命中缓存时先保留上一段 MV，超时未返回再置空以免旧视频长时间滞留
                    coroutineScope {
                        val timeoutJob = if (_mvUrl.value != null) {
                            launch {
                                delay(DYNAMIC_COVER_TIMEOUT_MS)
                                _mvUrl.value = null
                                _mvCacheKey.value = null
                            }
                        } else {
                            null
                        }
                        try {
                            playerRepository.getMvUrl(songId, resolution).collect { result ->
                                timeoutJob?.cancel()
                                result.onSuccess { url ->
                                    mvCache[cacheKey] = url
                                    _mvUrl.value = url
                                    _mvCacheKey.value = if (url != null) mvVideoCacheKey(songId, resolution) else null
                                }.onFailure {
                                    _mvUrl.value = null
                                    _mvCacheKey.value = null
                                }
                            }
                        } finally {
                            timeoutJob?.cancel()
                        }
                    }
                }
        }
    }

    private data class MvRequestParams(
        val enabled: Boolean,
        val resolution: Int,
        val songId: Long,
        val uid: Long?
    )

    private fun observeLikedState() {
        viewModelScope.launch {
            combine(
                playerManager.currentQueueItem,
                playerManager.nowPlaying,
                songLikeRepository.likedSongIds,
                songLikeRepository.likedTrackIds
            ) { queueItem, nowPlaying, likedIds, likedTrackIds ->
                val songId = queueItem?.songId ?: nowPlaying?.songId ?: -1L
                val trackId = queueItem?.effectiveTrackId
                (trackId != null && trackId in likedTrackIds) ||
                    ((songId > 0L || isExternalSong(songId)) && songId in likedIds)
            }.distinctUntilChanged()
                .collect { isLiked ->
                    _songDetailState.update { it.copy(isLiked = isLiked) }
                }
        }
    }

    private fun loadLikedSongIds() {
        viewModelScope.launch {
            userPreferences.userProfile.collect { profile ->
                if (profile != null) {
                    loadLikedSongIdsUseCase()
                }
            }
        }
    }

    // 负数 id 里只有外部平台/酷狗歌曲能喜欢，本地文件的占位 id 不行
    private fun isExternalSong(songId: Long): Boolean =
        songId < 0L && playerManager.queue.value.any {
            it.songId == songId && (it.external != null || it.trackId?.platform == MusicPlatform.KUGOU)
        }

    fun toggleLike() {
        val songId = currentSongId
        if (songId <= 0L && !isExternalSong(songId)) return

        val currentItem = playerManager.currentQueueItem.value?.takeIf { it.songId == songId }
            ?: playerManager.queue.value.firstOrNull { it.songId == songId }
        val newLiked = !_songDetailState.value.isLiked
        viewModelScope.launch {
            val flow = if (currentItem != null) {
                songLikeRepository.likeTrack(
                    trackId = currentItem.effectiveTrackId,
                    like = newLiked,
                    title = currentItem.title,
                    kugouMeta = currentItem.kugouMeta,
                    legacyExternalId = currentItem.songId,
                    track = currentItem.toUnifiedTrack()
                )
            } else {
                songLikeRepository.likeSong(songId, newLiked)
            }
            flow.collect { result ->
                result.onFailure {
                    _toastEvent.emit(it.toUserMessage(resourceProvider))
                }
            }
        }
    }

    // 一键收藏当前或指定歌曲到“已点赞的歌曲”，成功后发出 CollectPromptEvent 提示
    fun quickLike(songId: Long = currentSongId) {
        if (songId <= 0L && !isExternalSong(songId)) return
        val item = playerManager.currentQueueItem.value?.takeIf { it.songId == songId }
            ?: playerManager.queue.value.firstOrNull { it.songId == songId }
        viewModelScope.launch {
            if (item != null) {
                songCollectDelegate.quickLikeUnified(item.toUnifiedTrack(), legacySongId = songId) { _toastEvent.emit(it) }
            } else {
                songCollectDelegate.quickLike(songId) { _toastEvent.emit(it) }
            }
        }
    }

    // 打开"收藏到歌单"面板前先拉取歌单勾选状态
    fun prepareCollectDialog(songId: Long) {
        viewModelScope.launch {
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

    private fun observeTrackChanges() {
        viewModelScope.launch {
            playerManager.nowPlaying
                .map { it?.songId ?: -1L }
                .distinctUntilChanged()
                .collectLatest { songId ->
                    if (songId != -1L && songId != currentSongId) {
                        currentSongId = songId
                        val currentItem = playerManager.currentQueueItem.value?.takeIf { it.songId == songId }
                            ?: playerManager.queue.value.firstOrNull { it.songId == songId }
                        val external = currentItem?.external
                        val isKugouTrack = currentItem?.effectivePlatform == MusicPlatform.KUGOU
                        val isExternalTrack = external != null || isKugouTrack
                        val isLiked = (currentItem?.effectiveTrackId in songLikeRepository.likedTrackIds.value) ||
                            ((songId > 0L || isExternalSong(songId)) && songId in songLikeRepository.likedSongIds.value)
                        val isLocalOnly = songId <= 0L && !isExternalTrack
                        val queueAlbumName = currentItem?.albumName?.trim()?.takeIf { it.isNotEmpty() }
                            ?: currentItem?.kugouMeta?.albumName?.trim()?.takeIf { it.isNotEmpty() }
                            ?: external?.albumName?.trim()?.takeIf { it.isNotEmpty() }
                            ?: ""
                        currentQueueAlbumName = queueAlbumName
                        clearState(
                            isLiked = isLiked,
                            isLocalOnly = isLocalOnly,
                            isExternal = isExternalTrack,
                            isKugou = isKugouTrack,
                            albumName = queueAlbumName
                        )
                        val kugouEnabled = isKugouTrack && settingsPreferences.kugouPlatformEnabled.first()
                        // 酷狗曲目先带上队列里已有的专辑、歌手 id，界面据此判断是否可点
                        if (isKugouTrack) {
                            val known = kugouTrackLinkResolver?.known(currentItem!!) ?: KugouTrackLinks()
                            _songDetailState.update { state ->
                                state.copy(
                                    kugouLinks = known,
                                    albumName = resolveEffectiveAlbumName(
                                        songDetail = state.songDetail,
                                        kugouLinks = known,
                                        songWiki = state.songWiki
                                    )
                                )
                            }
                        }
                        // 全部挂在同一棵子协程树下并发拉取：下一首切歌到达时 collectLatest
                        // 会把这整棵树一起取消，不需要每个加载函数各自手写 songId 比对防止过期数据写回
                        coroutineScope {
                            launch { loadLyrics(songId) }
                            // 负数占位 id 请求网易接口必然失败，歌词由 LyricsResolver 另行处理
                            if (songId > 0L) {
                                launch { loadSongDetail(songId) }
                                launch { loadSongWiki(songId) }
                                launch { loadChorus(songId) }
                                launch { commentsController.load("R_SO_4_$songId") }
                            } else if (kugouEnabled && platformCommentRouter != null) {
                                launch {
                                    commentsController.loadTarget(
                                        CommentTarget.TrackTarget(
                                            trackId = currentItem!!.effectiveTrackId,
                                            kugouMixSongId = currentItem.kugouMeta?.mixSongId,
                                            title = currentItem.title,
                                            artists = currentItem.artist
                                        )
                                    )
                                }
                            } else if (external != null) {
                                launch { commentsController.load(qqSongThreadId(qqSongIdResolver.resolve(external) ?: 0L)) }
                            }
                            if (kugouEnabled) launch { loadKugouTrackSidebar(currentItem) }
                        }
                    }
                }
        }
    }

    private fun resolveEffectiveAlbumName(
        songDetail: Track?,
        kugouLinks: KugouTrackLinks?,
        songWiki: SongWikiData?
    ): String = songDetail?.al?.name?.takeIf { it.isNotBlank() }
        ?: currentQueueAlbumName.takeIf { it.isNotBlank() }
        ?: kugouLinks?.albumName?.takeIf { it.isNotBlank() }
        ?: songWiki?.album?.takeIf { it.isNotBlank() }
        ?: ""

    private fun clearState(
        isLiked: Boolean = false,
        isLocalOnly: Boolean = false,
        isExternal: Boolean = false,
        isKugou: Boolean = false,
        albumName: String = ""
    ) {
        _songDetailState.value = PlayerSongDetailState(
            isLiked = isLiked,
            isLocalOnly = isLocalOnly,
            isExternal = isExternal,
            isKugou = isKugou,
            albumName = albumName
        )
        resetLyricPlayback()
    }

    // 作废累积的歌词播放状态。换歌、换歌词、清空状态时都要调用，
    // 否则上一套歌词的暂留行会挂在新歌词上
    private fun resetLyricPlayback() {
        lyricProgress.reset()
        _primaryLyricIndex.value = -1
        _activeLyricIndices.value = emptySet()
    }

    private fun updateLyricPlayback(positionMs: Long, isSeek: Boolean = false) {
        val lines = _songDetailState.value.lyrics
        if (lines.isEmpty()) return
        val state = lyricProgress.update(lines, positionMs, isSeek)
        _activeLyricIndices.value = state.displayIndices
        // 与原版一致：锚点跟随过渡显示状态，重叠旧行暂留时不跳到后面的行；
        // 手动跳转由 advance(isSeek = true) 立即重置高亮集合与锚点。
        _primaryLyricIndex.value = state.primaryIndex
    }

    private fun observePosition() {
        viewModelScope.launch {
            playerManager.currentPosition.collectLatest { positionMs ->
                updateLyricPlayback(positionMs)
            }
        }
    }

    private suspend fun loadLyrics(songId: Long) {
        combine(
            settingsPreferences.amllLyricsEnabled,
            settingsPreferences.qqLyricsEnabled,
            settingsPreferences.neteaseLyricsEnabled
        ) { amll, qq, netease ->
            Triple(amll, qq, netease)
        }.distinctUntilChanged().collectLatest {
            reloadLyrics(songId)
        }
    }

    private suspend fun reloadLyrics(songId: Long) {
        _songDetailState.update { it.copy(isLyricsLoading = true, isMiniLyricLoading = true) }
        var finalLines: List<LyricLine> = emptyList()
        lyricsResolver.lyricsWithSourceFor(songId).collect { result ->
            finalLines = result.getOrNull()?.lines.orEmpty()
            result.onSuccess { resolved ->
                _songDetailState.update { it.copy(lyrics = resolved.lines, lyricsSource = resolved.source, isLyricsLoading = false) }
                // 换了一套歌词，上一套累积的暂留行必须作废；并按当前位置立即对齐一次，
                // 不等下一次进度回调，否则进入播放页时会短暂停留在上一首的残留行
                resetLyricPlayback()
                updateLyricPlayback(playerManager.currentPosition.value, isSeek = true)
            }.onFailure {
                _songDetailState.update { it.copy(lyrics = emptyList(), lyricsSource = null, isLyricsLoading = false) }
                resetLyricPlayback()
            }
        }
        _songDetailState.update {
            it.copy(isLyricsLoading = false, miniLyricLines = finalLines, isMiniLyricLoading = false)
        }
    }

    // 已加载的详情直接用，否则现取一次；失败返回 null
    suspend fun resolveSongDetail(songId: Long): Track? {
        _songDetailState.value.songDetail?.takeIf { it.id == songId }?.let { return it }
        return playerRepository.getSongDetail(songId).firstOrNull()?.getOrNull()
    }

    private suspend fun loadSongDetail(songId: Long) {
        playerRepository.getSongDetail(songId).collect { result ->
            result.onSuccess { track ->
                _songDetailState.update { state ->
                    state.copy(
                        songDetail = track,
                        albumName = resolveEffectiveAlbumName(
                            songDetail = track,
                            kugouLinks = state.kugouLinks,
                            songWiki = state.songWiki
                        )
                    )
                }
                val validArtists = track.ar.filter { it.id > 0 }
                if (validArtists.isNotEmpty()) {
                    val initialItems = validArtists.map { ar ->
                        ArtistCardItem(
                            artistId = ar.id,
                            artistName = ar.name,
                            isLoading = true
                        )
                    }
                    _songDetailState.update {
                        it.copy(
                            artists = initialItems,
                            selectedArtistIndex = 0
                        )
                    }
                    coroutineScope {
                        // 并发异步加载全部艺人的卡片详情与关注状态
                        validArtists.forEach { ar ->
                            launch { loadSingleArtistCard(ar.id) }
                        }
                        // 优先加载首位聚焦艺人的更多专辑与类似推荐
                        val firstId = validArtists.first().id
                        launch { loadArtistAlbums(firstId) }
                        launch { loadSimilarArtists(firstId) }
                    }
                } else {
                    _songDetailState.update {
                        it.copy(
                            artists = emptyList(),
                            selectedArtistIndex = 0,
                            artistAlbums = emptyList(),
                            similarArtists = emptyList()
                        )
                    }
                }
            }
        }
    }

    // 异步加载歌曲详情与音乐百科信息
    private suspend fun loadSongWiki(songId: Long) {
        _songDetailState.update { it.copy(isSongWikiLoading = true) }
        playerRepository.getSongWiki(songId).collect { result ->
            val wiki = result.getOrNull()
            _songDetailState.update { state ->
                state.copy(
                    songWiki = wiki,
                    albumName = resolveEffectiveAlbumName(
                        songDetail = state.songDetail,
                        kugouLinks = state.kugouLinks,
                        songWiki = wiki
                    )
                )
            }
        }
        _songDetailState.update { it.copy(isSongWikiLoading = false) }
    }

    // 本地歌曲 id 为负
    private suspend fun loadChorus(songId: Long) {
        if (songId <= 0L) return
        playerRepository.getChorusStartTime(songId).collect { result ->
            _songDetailState.update { it.copy(chorusStartMs = result.getOrNull()) }
        }
    }

    private suspend fun loadSimilarArtists(artistId: Long) {
        _songDetailState.update { it.copy(isSimilarArtistsLoading = true) }
        artistRepository.getSimilarArtists(artistId).collect { result ->
            result.onSuccess { artists ->
                _songDetailState.update { it.copy(similarArtists = artists) }
            }.onFailure {
                _songDetailState.update { it.copy(similarArtists = emptyList()) }
            }
        }
        _songDetailState.update { it.copy(isSimilarArtistsLoading = false) }
    }

    // 并发拉取单个艺人的详细资料、粉丝量与关注状态
    private suspend fun loadSingleArtistCard(artistId: Long) = coroutineScope {
        var detail: ArtistDetailInfo? = null
        var fans: Long? = null
        var followed = false

        val detailJob = launch {
            artistRepository.getArtistDetail(artistId).collect { res ->
                detail = res.getOrNull()
            }
        }
        val fansJob = launch {
            artistRepository.getArtistFansCount(artistId).collect { res ->
                fans = res.getOrNull()
            }
        }
        val followJob = launch {
            artistRepository.checkArtistFollowed(artistId).collect { res ->
                followed = res.getOrDefault(false)
            }
        }
        joinAll(detailJob, fansJob, followJob)

        _songDetailState.update { state ->
            val updated = state.artists.map { item ->
                if (item.artistId == artistId) {
                    item.copy(
                        artistDetail = detail,
                        fansCount = fans,
                        isFollowed = followed,
                        isLoading = false
                    )
                } else item
            }
            state.copy(artists = updated)
        }
    }

    // 补全专辑与歌手 id 后再拉全部艺人卡片与首个艺人专辑
    private suspend fun loadKugouTrackSidebar(item: QueueItem) {
        val links = kugouTrackLinkResolver?.resolve(item) ?: return
        _songDetailState.update { state ->
            state.copy(
                kugouLinks = links,
                albumName = resolveEffectiveAlbumName(
                    songDetail = state.songDetail,
                    kugouLinks = links,
                    songWiki = state.songWiki
                )
            )
        }
        val service = kugouArtistService ?: return
        if (links.artists.isEmpty()) return
        val initialItems = links.artists.map { artistLink ->
            ArtistCardItem(
                artistId = artistLink.id.toLongOrNull() ?: 0L,
                artistName = artistLink.name.ifBlank { item.artist },
                isLoading = true,
                rawArtistId = artistLink.id
            )
        }
        _songDetailState.update {
            it.copy(
                artists = initialItems,
                selectedArtistIndex = 0,
                isArtistAlbumsLoading = true
            )
        }
        coroutineScope {
            links.artists.forEachIndexed { index, artistLink ->
                launch { loadKugouSingleArtistCard(service, index, artistLink, item.artist) }
            }
            launch { loadKugouArtistAlbums(service, links.artists.first().id) }
        }
    }

    private suspend fun loadKugouSingleArtistCard(
        service: KugouArtistService,
        index: Int,
        artistLink: KugouArtistLink,
        fallbackArtistName: String
    ) {
        val dto = service.getArtistDetail(artistLink.id).getOrNull()
        val numericId = artistLink.id.toLongOrNull() ?: 0L
        _songDetailState.update { state ->
            val updated = state.artists.mapIndexed { idx, card ->
                val matched = idx == index || (card.rawArtistId.isNotBlank() && card.rawArtistId == artistLink.id)
                if (!matched) {
                    card
                } else if (dto != null) {
                    val detailInfo = ArtistDetailInfo(
                        id = numericId,
                        name = dto.name.ifBlank { artistLink.name.ifBlank { fallbackArtistName } },
                        cover = dto.coverUrl.ifBlank { dto.avatarUrl },
                        avatar = dto.avatarUrl.ifBlank { dto.coverUrl },
                        briefDesc = dto.intro,
                        albumSize = dto.albumCount,
                        musicSize = dto.songCount
                    )
                    card.copy(
                        artistId = numericId,
                        artistName = detailInfo.name,
                        artistDetail = detailInfo,
                        fansCount = dto.fansCount,
                        isFollowed = dto.isFollowed,
                        isLoading = false,
                        rawArtistId = artistLink.id
                    )
                } else {
                    card.copy(isLoading = false)
                }
            }
            state.copy(artists = updated)
        }
    }

    private suspend fun loadKugouArtistAlbums(service: KugouArtistService, singerId: String) {
        _songDetailState.update { it.copy(isArtistAlbumsLoading = true) }
        val albums = service.getArtistAlbums(singerId, page = 1, pageSize = 10)
            .getOrNull()
            ?.albums
            ?.map { album ->
                ArtistAlbum(
                    id = album.albumId.toLongOrNull() ?: 0L,
                    name = album.name,
                    picUrl = album.coverUrl,
                    publishTime = album.publishTimeMs,
                    size = album.songCount
                )
            }
            .orEmpty()
        _songDetailState.update {
            it.copy(artistAlbums = albums, isArtistAlbumsLoading = false)
        }
    }

    private suspend fun loadArtistAlbums(artistId: Long) {
        _songDetailState.update { it.copy(isArtistAlbumsLoading = true) }
        artistRepository.getArtistAlbums(artistId).collect { result ->
            result.onSuccess { page ->
                _songDetailState.update { it.copy(artistAlbums = page.albums) }
            }.onFailure {
                _songDetailState.update { it.copy(artistAlbums = emptyList()) }
            }
        }
        _songDetailState.update { it.copy(isArtistAlbumsLoading = false) }
    }

    fun retryComments() {
        commentsController.retry()
    }

    private suspend fun resolveCommentAuthor(): CommentUser? {
        return when (commentsController.activePlatform) {
            MusicPlatform.KUGOU -> {
                val account = userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
                if (account == null) {
                    _toastEvent.emit(AppI18n.current.home.toastLoginKugouFirst)
                    null
                } else {
                    CommentUser(
                        userId = account.uid,
                        nickname = account.nickname,
                        avatarUrl = account.avatarUrl,
                        platform = MusicPlatform.KUGOU
                    )
                }
            }
            else -> {
                val profile = userProfile.value
                if (profile == null) {
                    _toastEvent.emit(AppI18n.current.home.toastLoginAccountFirst)
                    null
                } else {
                    CommentUser(userId = profile.uid, nickname = profile.nickname, avatarUrl = profile.avatarUrl)
                }
            }
        }
    }

    fun likeComment(comment: CommentItem) {
        viewModelScope.launch {
            if (commentsController.activePlatform == MusicPlatform.KUGOU) {
                commentsController.like(comment)
                return@launch
            }
            if (userProfile.value == null) {
                _toastEvent.emit(AppI18n.current.home.toastLoginAccountFirst)
                return@launch
            }
            commentsController.like(comment)
        }
    }

    fun changeCommentSort(sortType: CommentSortType) = commentsController.changeSort(sortType)
    fun loadMoreComments() = commentsController.loadMore()
    fun submitComment(content: String) {
        viewModelScope.launch {
            val author = resolveCommentAuthor() ?: return@launch
            commentsController.submitComment(content, author)
        }
    }

    fun submitCommentReply(parentCommentId: Long, content: String) {
        viewModelScope.launch {
            val author = resolveCommentAuthor() ?: return@launch
            commentsController.submitReply(parentCommentId, content, author)
        }
    }
    fun deleteCommentItem(comment: CommentItem) = commentsController.deleteComment(comment)
    fun openCommentFloor(comment: CommentItem) = commentsController.openFloor(comment)
    fun loadMoreCommentFloor() = commentsController.loadMoreFloor()
    fun closeCommentFloor() = commentsController.closeFloor()

    private var artistRelatedJob: Job? = null

    // 切换聚焦选中的艺人，按当前曲目平台分流刷新专辑与相似艺人
    fun selectArtist(index: Int) {
        val state = _songDetailState.value
        if (index < 0 || index >= state.artists.size || index == state.selectedArtistIndex) return
        _songDetailState.update { it.copy(selectedArtistIndex = index) }
        val targetArtist = state.artists[index]
        val isKugou = state.isKugou || playerManager.currentQueueItem.value?.effectivePlatform == MusicPlatform.KUGOU
        artistRelatedJob?.cancel()
        artistRelatedJob = viewModelScope.launch {
            if (isKugou) {
                _songDetailState.update { it.copy(similarArtists = emptyList(), isSimilarArtistsLoading = false) }
                val service = kugouArtistService ?: return@launch
                val singerId = targetArtist.rawArtistId.takeIf { it.isNotBlank() }
                    ?: state.kugouLinks?.artists?.getOrNull(index)?.id
                    ?: targetArtist.artistId.takeIf { it > 0L }?.toString()
                    ?: return@launch
                launch { loadKugouArtistAlbums(service, singerId) }
                if (targetArtist.artistDetail == null && !targetArtist.isLoading) {
                    launch {
                        loadKugouSingleArtistCard(
                            service = service,
                            index = index,
                            artistLink = KugouArtistLink(singerId, targetArtist.artistName),
                            fallbackArtistName = targetArtist.artistName
                        )
                    }
                }
            } else {
                launch { loadArtistAlbums(targetArtist.artistId) }
                launch { loadSimilarArtists(targetArtist.artistId) }
            }
        }
    }

    // 切换指定歌手的关注状态（未传则针对当前选中的艺人）
    fun toggleArtistFollow(targetArtistId: Long? = null) {
        val state = _songDetailState.value
        val artistId = targetArtistId ?: state.currentArtistItem?.artistId ?: return
        val currentItem = playerManager.currentQueueItem.value
        val isKugou = currentItem?.effectivePlatform == MusicPlatform.KUGOU
        if (!isKugou && artistId <= 0) return

        val targetItem = state.artists.find { it.artistId == artistId } ?: state.currentArtistItem ?: return
        val targetFollow = !targetItem.isFollowed
        fun buildOptimisticArtist(id: ArtistId): UnifiedArtist? = if (targetFollow) {
            val avatar = targetItem.artistDetail?.avatar.orEmpty()
            val cover = targetItem.artistDetail?.cover.orEmpty()
            UnifiedArtist(
                id = id,
                name = targetItem.artistName,
                avatarUrl = avatar.ifBlank { cover },
                picUrl = cover.ifBlank { avatar }
            )
        } else {
            null
        }
        viewModelScope.launch {
            if (isKugou && kugouArtistService != null) {
                val singerId = targetItem.rawArtistId.takeIf { it.isNotBlank() }
                    ?: currentItem?.kugouSingerId?.takeIf { it.isNotBlank() }
                    ?: artistId.toString()
                val kugouAcc = userPreferences.activeAccountOf(MusicPlatform.KUGOU).firstOrNull()
                val kugouArtistId = ArtistId.kugou(singerId)
                val res = if (kugouAcc != null && libraryListStore != null) {
                    libraryListStore.setArtistFollowed(
                        accountId = kugouAcc.accountId,
                        artistId = kugouArtistId,
                        follow = targetFollow,
                        optimisticItem = buildOptimisticArtist(kugouArtistId)
                    ) {
                        if (targetFollow) kugouArtistService.followArtist(singerId)
                        else kugouArtistService.unfollowArtist(singerId)
                    }
                } else {
                    if (targetFollow) kugouArtistService.followArtist(singerId)
                    else kugouArtistService.unfollowArtist(singerId)
                }
                res.onSuccess {
                    _songDetailState.update { currState ->
                        val updated = currState.artists.map { item ->
                            if (item.artistId == artistId) item.copy(isFollowed = targetFollow) else item
                        }
                        currState.copy(artists = updated)
                    }
                }
                return@launch
            }
            val uid = userPreferences.userProfile.firstOrNull()?.uid
            val neteaseArtistId = ArtistId.netease(artistId)
            val result = if (uid != null && libraryListStore != null) {
                libraryListStore.setArtistFollowed(
                    accountId = AccountId.netease(uid),
                    artistId = neteaseArtistId,
                    follow = targetFollow,
                    optimisticItem = buildOptimisticArtist(neteaseArtistId)
                ) { artistRepository.subscribeArtist(artistId, targetFollow).first() }
            } else {
                artistRepository.subscribeArtist(artistId, targetFollow).first()
            }
            result.onSuccess {
                _songDetailState.update { currState ->
                    val updated = currState.artists.map { item ->
                        if (item.artistId == artistId) item.copy(isFollowed = targetFollow) else item
                    }
                    currState.copy(artists = updated)
                }
            }
        }
    }

    fun seekToTime(timeMs: Long) {
        playerManager.seekTo(timeMs)
        // 立刻按目标位置对齐，不等下一次进度回调。isSeek 会跳过旧行暂留，
        // 否则拖动进度条或点歌词行之后，原位置那一串行还会继续亮着
        updateLyricPlayback(timeMs, isSeek = true)
    }

    val sleepTimerRemaining: StateFlow<Long> = playerManager.sleepTimerRemaining

    fun setSleepTimer(minutes: Int) {
        playerManager.setSleepTimer(minutes)
    }

    // 开启相似歌曲漫游逻辑
    fun startSimilarSongsRoaming(songId: Long, currentTitle: String, currentArtist: String, currentCoverUrl: String) {
        viewModelScope.launch {
            playbackRepository.getSimilarSongs(songId).collect { result ->
                result.onSuccess { simiSongs ->
                    if (simiSongs.isNotEmpty()) {
                        val currentItem = QueueItem(songId, currentTitle, currentArtist, currentCoverUrl)
                        val simiItems = simiSongs.map { track ->
                            QueueItem(
                                songId = track.id,
                                title = track.name,
                                artist = track.ar.joinToString("/") { it.name },
                                coverUrl = track.al.picUrl
                            )
                        }
                        val roamingQueue = listOf(currentItem) + simiItems
                        playerManager.playQueue(roamingQueue, 0, playContext = "similar_roaming")
                        _toastEvent.emit(AppI18n.current.home.toastRoamingStarted)
                    } else {
                        _toastEvent.emit(AppI18n.current.home.toastRoamingNoSimilar)
                    }
                }.onFailure {
                    _toastEvent.emit(it.toUserMessage(resourceProvider))
                }
            }
        }
    }

    // 开启心动模式，以当前播放歌曲为种子
    fun startIntelligenceMode(songId: Long, currentTitle: String, currentArtist: String, currentCoverUrl: String) {
        viewModelScope.launch {
            playbackRepository.getIntelligenceSongs(songId, 0).collect { result ->
                result.onSuccess { tracks ->
                    if (tracks.isNotEmpty()) {
                        val currentItem = QueueItem(songId, currentTitle, currentArtist, currentCoverUrl)
                        val items = listOf(currentItem) + tracks.map { track ->
                            QueueItem(
                                songId = track.id,
                                title = track.name,
                                artist = track.ar.joinToString("/") { it.name },
                                coverUrl = track.al.picUrl
                            )
                        }
                        playerManager.setIntelligencePreferred(true)
                        playerManager.playQueue(items, 0, playContext = PlaybackController.CONTEXT_INTELLIGENCE)
                        _toastEvent.emit(AppI18n.current.home.toastHeartModeStarted)
                    } else {
                        _toastEvent.emit(AppI18n.current.home.toastHeartModeFailed)
                    }
                }.onFailure {
                    _toastEvent.emit(it.toUserMessage(resourceProvider))
                }
            }
        }
    }

    // 插播一首相似歌曲到下一首位置
    fun insertSimilarSongs(songId: Long) {
        viewModelScope.launch {
            playbackRepository.getSimilarSongs(songId).collect { result ->
                result.onSuccess { simiSongs ->
                    val firstSong = simiSongs.firstOrNull()
                    if (firstSong != null) {
                        val simiItem = QueueItem(
                            songId = firstSong.id,
                            title = firstSong.name,
                            artist = firstSong.ar.joinToString("/") { it.name },
                            coverUrl = firstSong.al.picUrl
                        )
                        playerManager.addToPlayNext(listOf(simiItem))
                        _toastEvent.emit(AppI18n.current.player.core.toastInsertedSimilarSong(firstSong.name))
                    } else {
                        _toastEvent.emit(AppI18n.current.player.core.toastNoSimilarToInsert)
                    }
                }.onFailure {
                    _toastEvent.emit(it.toUserMessage(resourceProvider))
                }
            }
        }
    }

    // 清空播放队列
    fun clearQueue() {
        playerManager.clearQueue()
    }

    private suspend fun resolveEffectiveBrowsePlatform(): MusicPlatform {
        val kugouEnabled = settingsPreferences.kugouPlatformEnabled.first()
        val platform = userPreferences.currentPlatform.first()
        return if (platform == MusicPlatform.KUGOU && !kugouEnabled) MusicPlatform.NETEASE else platform
    }

    // 开启私人FM；未登录时仅提示，不修改播放队列
    fun startPersonalFm(mode: PersonalFmMode? = null) {
        viewModelScope.launch {
            val targetPlatform = resolveEffectiveBrowsePlatform()
            if (targetPlatform == MusicPlatform.LOCAL) {
                _toastEvent.emit(AppI18n.current.player.core.toastUnavailableInLocalMode)
                return@launch
            }
            if (targetPlatform == MusicPlatform.KUGOU && platformDiscoverRouter != null) {
                if (userPreferences.activeAccountOf(MusicPlatform.KUGOU).first() == null) {
                    _toastEvent.emit(AppI18n.current.home.toastLoginKugouFirst)
                    return@launch
                }
                val targetMode = mode ?: settingsPreferences.personalFmMode.first()
                platformDiscoverRouter.getPersonalFmSongs(MusicPlatform.KUGOU, targetMode).first().fold(
                    onSuccess = { tracks ->
                        val items = tracks.map(QueueItem::fromUnified)
                            .filter { it.effectiveTrackId.rawId.isNotBlank() }
                            .distinctBy { it.effectiveTrackId.canonical }
                        if (items.isNotEmpty()) {
                            playerManager.startPersonalFm(items, MusicPlatform.KUGOU)
                        } else {
                            _toastEvent.emit(AppI18n.current.home.toastPersonalFmEmpty)
                        }
                    },
                    onFailure = { _toastEvent.emit(it.toUserMessage(resourceProvider)) }
                )
                return@launch
            }

            if (userPreferences.userProfile.first() == null) {
                _toastEvent.emit(AppI18n.current.home.toastLoginAccountFirst)
                return@launch
            }
            if (playerManager.playContext.value == PlaybackController.CONTEXT_PERSONAL_FM && mode != null) {
                playerManager.switchPersonalFmMode(mode)
                return@launch
            }
            val targetMode = mode ?: settingsPreferences.personalFmMode.first()
            playbackRepository.getPersonalFmSongs(targetMode).collect { result ->
                result.onSuccess { tracks ->
                    val items = tracks
                        .filter { it.id > 0L }
                        .distinctBy { it.id }
                        .map { track ->
                            QueueItem(
                                songId = track.id,
                                title = track.name,
                                artist = track.ar.joinToString("/") { it.name },
                                coverUrl = track.al.picUrl
                            )
                        }
                    if (items.isNotEmpty()) {
                        if (mode != null) {
                            playerManager.switchPersonalFmMode(targetMode)
                        }
                        playerManager.startPersonalFm(items, MusicPlatform.NETEASE)
                    } else {
                        _toastEvent.emit(AppI18n.current.home.toastPersonalFmEmpty)
                    }
                }.onFailure {
                    _toastEvent.emit(it.toUserMessage(resourceProvider))
                }
            }
        }
    }

    fun switchPersonalFmMode(mode: PersonalFmMode) {
        viewModelScope.launch {
            val targetPlatform = resolveEffectiveBrowsePlatform()
            if (targetPlatform == MusicPlatform.KUGOU) {
                if (userPreferences.activeAccountOf(MusicPlatform.KUGOU).first() == null) {
                    _toastEvent.emit(AppI18n.current.home.toastLoginKugouFirst)
                    return@launch
                }
            } else if (userPreferences.userProfile.first() == null) {
                _toastEvent.emit(AppI18n.current.home.toastLoginAccountFirst)
                return@launch
            }
            if (playerManager.playContext.value == PlaybackController.CONTEXT_PERSONAL_FM) {
                playerManager.switchPersonalFmMode(mode)
            } else {
                startPersonalFm(mode)
            }
        }
    }

    fun trashCurrentFmSong() {
        playerManager.trashCurrentFmSong()
    }

    fun disablePersonalFm() {
        playerManager.disablePersonalFm()
    }
}

internal const val DYNAMIC_COVER_TIMEOUT_MS = 1500L

internal fun mvVideoCacheKey(songId: Long, resolution: Int): String? =
    if (songId > 0L) "mv_${songId}_${resolution}" else null

internal fun dynamicCoverCacheKey(songId: Long): String? =
    if (songId > 0L) "dcover_${songId}" else null

// 仅网易云在线歌曲允许请求动态封面，排除播客、本地及外部平台曲目
internal fun isNeteaseDynamicCoverCandidate(
    songId: Long,
    queueItem: QueueItem?,
    playContext: String?
): Boolean {
    if (songId <= 0L) return false
    if (playContext == PlaybackController.CONTEXT_PODCAST) return false
    if (queueItem == null) return true
    if (queueItem.radioId > 0L) return false
    if (!queueItem.localUri.isNullOrBlank()) return false
    if (queueItem.external != null) return false
    return queueItem.effectivePlatform == MusicPlatform.NETEASE
}
