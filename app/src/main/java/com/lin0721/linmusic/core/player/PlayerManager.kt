package com.lin0721.linmusic.core.player

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlaybackException
import java.io.File
import java.util.Collections
import kotlin.math.abs
import com.lin0721.linmusic.core.dlna.DlnaCastEvent
import com.lin0721.linmusic.core.dlna.DlnaCastManager
import com.lin0721.linmusic.core.dlna.DlnaCastSession
import com.lin0721.linmusic.core.dlna.DlnaCastTrack
import com.lin0721.linmusic.core.dlna.DlnaLoadResult
import com.lin0721.linmusic.core.download.DownloadPreferences
import com.lin0721.linmusic.core.download.DownloadRecord
import com.lin0721.linmusic.core.download.DownloadTrackInfo
import com.lin0721.linmusic.core.download.SongDownloadManager
import com.lin0721.linmusic.core.download.recognition.DownloadRecognizer
import com.lin0721.linmusic.core.download.recognition.RecognitionTarget
import com.lin0721.linmusic.core.download.yearFromEpochMillis
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.localmusic.LocalMusicApi
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.model.OutputAudioInfo
import com.lin0721.linmusic.core.model.PlaybackQuality
import com.lin0721.linmusic.core.model.PlaybackSourceInfo
import com.lin0721.linmusic.core.model.PlaybackSourceKind
import com.lin0721.linmusic.core.model.StreamAudioInfo
import com.lin0721.linmusic.core.player.ffmpeg.FfmpegComponentManager
import com.lin0721.linmusic.core.player.ffmpeg.PlaybackErrorAction
import com.lin0721.linmusic.core.player.ffmpeg.classifyPlaybackErrorForFfmpeg
import com.lin0721.linmusic.core.player.ffmpeg.formatPlayerErrorMessage
import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedAudioQuality
import com.lin0721.linmusic.core.source.ExternalTrackResolver
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.network.AppError
import com.lin0721.linmusic.core.network.OnlineStateProvider
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRouter
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.player.data.SongPlaybackInfo
import com.lin0721.linmusic.core.player.PodcastSpeedPolicy
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.feature.podcast.data.PodcastProgressPreferences
import com.lin0721.linmusic.feature.podcast.domain.PodcastProgressEntry
import com.lin0721.linmusic.feature.podcast.domain.buildPodcastFlushEntry
import com.lin0721.linmusic.feature.podcast.domain.resolvePodcastResumePosition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "PlayerManager"

// 网络类失败原地重试同一首的退避间隔，耗尽后转为等待网络恢复
private val NETWORK_RETRY_DELAYS_MS = longArrayOf(2000L, 5000L, 10000L)

// 队列拖拽排序的落盘合并窗口，覆盖一次连续拖拽的间隔
private const val QUEUE_MOVE_SAVE_DEBOUNCE_MS = 400L
private const val PODCAST_SPEED_SAVE_DEBOUNCE_MS = 400L

// 与已下发增益相差小于该值不再修正
private const val GAIN_SYNC_EPSILON_DB = 0.05

// 播放中自动持久化进度的周期，覆盖直接划掉应用强退场景
private const val PERIODIC_STATE_SAVE_INTERVAL_MS = 3000L

// 预取到的下一首播放链接，按 songId 校验有效性
private data class PrefetchedUrl(
    val songId: Long,
    val url: String,
    val level: String? = null,
    val source: PlaybackSourceInfo? = null
)

// 播放遇系统不支持格式时弹窗引导下载 ffmpeg 组件的上下文
data class FfmpegInstallPrompt(
    val failedIndex: Int,
    val errorCode: Int,
    val mediaId: String,
    val mimeType: String,
    val codecLabel: String
)

// 播放门面：对外暴露播放状态与控制入口，队列、控制器、进度、持久化等职责交由协作者承担
class PlayerManager(
    private val context: Context,
    private val playbackPreferences: PlaybackPreferences,
    private val repository: PlaybackRepository,
    private val settingsPreferences: SettingsPreferences,
    private val downloadPreferences: DownloadPreferences,
    private val localMusicApi: LocalMusicApi,
    private val songDownloadManager: SongDownloadManager,
    private val externalInterruptionResumeController: ExternalInterruptionResumeController,
    private val onlineState: OnlineStateProvider,
    private val externalResolver: ExternalTrackResolver,
    private val downloadRecognizer: DownloadRecognizer,
    private val ffmpegComponentManager: FfmpegComponentManager,
    private val platformPlaybackRouter: PlatformPlaybackRouter? = null,
    private val userPreferences: UserPreferences? = null,
    private val platformDiscoverRouter: PlatformDiscoverRouter? = null,
    private val podcastProgressPreferences: PodcastProgressPreferences? = null
) : Player.Listener, PlaybackController {

    companion object {
        const val CONTEXT_INTELLIGENCE = PlaybackController.CONTEXT_INTELLIGENCE
        private const val PREVIOUS_RESTART_THRESHOLD_MS = 3_000L
        private const val BUFFERING_STALL_WARN_MS = 10_000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _isPlaying = MutableStateFlow(false)
    // 主动跳转事件：外部歌词服务靠它立刻重建时基，不用等下一次 1s 轮询
    private val _seekEvents = MutableSharedFlow<Long>(extraBufferCapacity = 8)
    val seekEvents: SharedFlow<Long> = _seekEvents.asSharedFlow()
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    // 播放意图：点了播放就立即置真，不等音频真正流出。弱网缓冲期间 isPlaying 还是 false，
    private val _playWhenReady = MutableStateFlow(false)
    override val playWhenReady: StateFlow<Boolean> = _playWhenReady.asStateFlow()

    // 播放器真实已加载的曲目，内部逻辑一律读它；对外的 currentTrack 在有待播曲目时优先显示待播曲目
    private val _currentTrack = MutableStateFlow<MediaItem?>(null)
    private val pendingTrack = PendingTrackState<MediaItem> { it.mediaId }
    private val _displayTrack = MutableStateFlow<MediaItem?>(null)
    val currentTrack: StateFlow<MediaItem?> = _displayTrack.asStateFlow()

    // 当前曲目的实际流参数与输出音质快照，按 mediaId 绑定
    private val _playbackQuality = MutableStateFlow<PlaybackQuality?>(null)
    override val playbackQuality: StateFlow<PlaybackQuality?> = _playbackQuality.asStateFlow()

    // 当前曲目的播放来源，按 mediaId 绑定
    private val _playbackSource = MutableStateFlow<PlaybackSourceInfo?>(null)
    override val playbackSource: StateFlow<PlaybackSourceInfo?> = _playbackSource.asStateFlow()
    private var previousPlaybackSource: PlaybackSourceInfo? = null

    // 接口下发的声明档位，按 mediaId 绑定（本地、离线缓存与换源为 null）
    private var declaredQualityLevel: Pair<String, String?>? = null
    private var previousDeclaredQualityLevel: Pair<String, String?>? = null

    // 当前有效播放倍速（仅播客模式应用记忆倍速，普通音乐固定 1.0x）
    private val _playbackSpeed = MutableStateFlow(PodcastSpeedPolicy.DEFAULT_SPEED)
    override val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()
    private var speedSaveJob: Job? = null

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var audioDeviceCallback: AudioDeviceCallback? = null

    // 与 currentTrack 同步写入，保证读取 value 时两者一致
    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    override val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying.asStateFlow()

    // 用户在"连接设备"弹层里手动选过的输出设备 id；null 表示本次会话还没手动选过，交给启发式猜测
    private val _preferredOutputDeviceId = MutableStateFlow<Int?>(null)
    val preferredOutputDeviceId: StateFlow<Int?> = _preferredOutputDeviceId.asStateFlow()

    private val _ffmpegInstallPrompt = MutableStateFlow<FfmpegInstallPrompt?>(null)
    val ffmpegInstallPrompt: StateFlow<FfmpegInstallPrompt?> = _ffmpegInstallPrompt.asStateFlow()

    // 服务端本地 ExoPlayer 报错时先缓存底层 Format MIME（MediaController IPC 会丢失 ExoPlaybackException 字段）
    @Volatile
    private var lastRendererErrorMime: Pair<String?, String>? = null

    // 同一首只按"音轨均不受支持"处理一次，避免轨道重复回调反复弹窗或连跳
    private var unplayableAudioHandledMediaId: String? = null

    @Volatile
    private var podcastProgressMap: Map<Long, PodcastProgressEntry> = emptyMap()

    fun recordRendererErrorMime(mediaId: String?, mimeType: String?) {
        if (mimeType.isNullOrBlank()) return
        lastRendererErrorMime = mediaId to mimeType
    }

    private fun consumeRendererErrorMime(mediaId: String?): String? {
        val recorded = lastRendererErrorMime ?: return null
        lastRendererErrorMime = null
        if (recorded.first != null && mediaId != null && recorded.first != mediaId) return null
        return recorded.second
    }

    private val controllerHolder = MediaControllerHolder(context)
    private val playbackQueue = PlaybackQueue()
    private val progress = PlaybackProgressTracker(scope, controllerHolder)
    private val stateStore = PlaybackStateStore(scope, playbackPreferences)
    private val coverPreloader = TrackCoverPreloader(context)
    // elapsedRealtime 含深度睡眠时间
    private val sleepTimer = SleepTimer(scope, SystemClock::elapsedRealtime) { pause() }
    private val roaming = SimilarRoamingController(scope, repository, settingsPreferences, playbackQueue, stateStore)
    private val personalFm = PersonalFmController(
        scope, repository, settingsPreferences, playbackQueue, stateStore,
        userPreferences = userPreferences,
        discoverRepository = platformDiscoverRouter
    )
    private val networkGuard = PlaybackNetworkGuard(
        context = context,
        scope = scope,
        settingsPreferences = settingsPreferences,
        isPlaying = { _isPlaying.value },
        onPauseRequested = { pause() }
    )

    override val currentPosition: StateFlow<Long> = progress.currentPosition
    private var playbackPositionSource: (() -> PlaybackPositionSample?)? = null
    private val lyricRenderClock = LyricRenderClock()

    internal fun setPlaybackPositionSource(source: (() -> PlaybackPositionSample?)?) {
        playbackPositionSource = source
    }

    internal fun attachLocalPlayer(player: Player?) {
        controllerHolder.attachLocalPlayer(player)
    }

    // 外部歌词服务要的是"此刻"的进度：直接读控制器，绕开 1s 一次的业务轮询
    fun currentPositionExact(): Long {
        return controllerHolder.currentPositionOrNull ?: currentPositionNow()
    }

    // 直接读时钟仍可能得到离散采样值；用共享绘制时钟逐帧推进，并渐进校正。
    override fun currentPositionNow(): Long {
        if (isDlnaCasting) {
            val raw = activeDlnaSession()?.positionMs?.value ?: progress.currentPosition.value
            return lyricRenderClock.sample(
                raw, SystemClock.elapsedRealtime(), _isPlaying.value,
                mediaId = _currentTrack.value?.mediaId
            )
        }
        val sample = playbackPositionSource?.invoke()
        val raw = sample?.positionMs
            ?: controllerHolder.currentPositionOrNull
            ?: progress.currentPosition.value
        return lyricRenderClock.sample(
            raw, SystemClock.elapsedRealtime(), _isPlaying.value,
            mediaId = sample?.mediaId ?: _currentTrack.value?.mediaId
        )
    }

    override val duration: StateFlow<Long> = progress.duration
    val positionUpdateInterval: StateFlow<Long> = progress.updateInterval
    override val sleepTimerRemaining: StateFlow<Long> = sleepTimer.remaining
    override val playContext: StateFlow<String?> = playbackQueue.playContext
    override val playSource: StateFlow<PlaySource?> = playbackQueue.playSource
    private val _intelligencePreferred = MutableStateFlow(false)
    override val intelligencePreferred: StateFlow<Boolean> = _intelligencePreferred.asStateFlow()
    private var intelligenceRequestSeq = 0L
    override val currentIndex: StateFlow<Int> = playbackQueue.currentIndex
    override val playMode: StateFlow<PlayMode> = playbackQueue.playMode
    override val queue: StateFlow<List<QueueItem>> = playbackQueue.items

    // 当前播放队列项，便于界面提取 localUri 等额外上下文
    override val currentQueueItem: StateFlow<QueueItem?> = combine(playbackQueue.items, playbackQueue.currentIndex) { items, index ->
        if (index in items.indices) items[index] else null
    }.stateIn(scope, SharingStarted.Eagerly, null)

    // 滑动切歌手势预览用：队列头尾按循环取相邻曲目，不足两首或私人FM下为 null
    override val previousQueueItem: StateFlow<QueueItem?> = combine(
        playbackQueue.items,
        playbackQueue.currentIndex,
        playbackQueue.playContext
    ) { items, index, ctx ->
        if (ctx != PlaybackController.CONTEXT_PERSONAL_FM && items.size > 1 && index in items.indices) {
            items[(index - 1 + items.size) % items.size]
        } else null
    }.stateIn(scope, SharingStarted.Eagerly, null)

    override val nextQueueItem: StateFlow<QueueItem?> = combine(playbackQueue.items, playbackQueue.currentIndex) { items, index ->
        if (items.size > 1 && index in items.indices) items[(index + 1) % items.size] else null
    }.stateIn(scope, SharingStarted.Eagerly, null)

    private var activePlayJob: Job? = null
    private var moveSaveJob: Job? = null
    private var consecutiveErrors = 0

    // 滑动切歌手势撤销窗口：记录最近一次 fetchUrlAndPlay 之前的队列位置，playItem 真正调用前有效
    private var pendingSkipFromIndex: Int? = null

    // 断点续播暂存位置，用于在底层触发切歌转场时防止进度被重置为 0
    private var pendingStartPosition: Long = 0L

    // 取新歌播放地址期间已暂停旧歌：此时底层 playWhenReady=false 是自己造成的，不能当作用户暂停同步出去
    private var pausedForPendingPlay = false

    // 已对该曲目做过一次"换新链接原地续播"的错误恢复，恢复后真正播起来才清空，防止同一首反复重试
    private var streamErrorRecoverySongId: Long? = null

    // 播放中周期性保存的上次时间戳
    private var lastPeriodicSaveElapsedMs: Long = 0L

    private val startupAutoPlayGate = StartupAutoPlayGate()

    // 切歌交叉淡化设置，由 DataStore 持续同步
    @Volatile private var crossfadeEnabled = false
    @Volatile private var crossfadeDurationMs = CrossfadePolicy.DEFAULT_DURATION_MS
    @Volatile private var smartCrossfadeEnabled = false
    @Volatile private var loudnessEnabled = false
    @Volatile private var previousRestartsTrack = true

    // 已提前触发自动交叉淡化的歌曲，防止随后到达的 ENDED 再推进一次队列
    private var autoCrossfadeTriggeredSongId: Long = -1L
    private var pendingAutoFadeMs: Long = 0L
    private var autoCrossfadeScheduledSongId: Long = -1L
    private var autoCrossfadeJob: Job? = null
    private val pcmDecoder = PcmWindowDecoder(context)
    private val edgeAnalyzer = TrackEdgeAnalyzer(pcmDecoder)

    // 音量平衡：每首歌只测一次，结果持久缓存
    private val loudnessMeter = TrackLoudnessMeter(LoudnessStore(File(context.filesDir, "loudness_v2.json")), pcmDecoder)
    private val replayGainReader = ReplayGainReader(context)
    // 已核对增益的当前歌与已下发的增益
    private var loudnessSyncedSongId: Long = -1L
    private var appliedGainSongId: Long = -1L
    private var appliedGainDb: Double = 0.0
    private var loudnessPremeasuredSongId: Long = -1L

    // 最近一次下发的播放源 (songId, uri)，供尾部分析读取当前歌的实际音频
    private var requestedSource: Pair<Long, String>? = null
    // 下一首的有效开头 (songId, 起播位置)，随自动切歌传给服务
    private var pendingStartOffset: Pair<Long, Long>? = null

    private var prefetchJob: Job? = null
    private var bufferingStallJob: Job? = null
    private var bufferingStartElapsedMs: Long = 0L
    private var bufferingStallWarned = false
    private var prefetchedNextUrl: PrefetchedUrl? = null
    private var prefetchTriggeredForSongId: Long = -1L

    private val streamCacheTriggeredSongIds = Collections.synchronizedSet(mutableSetOf<Long>())

    // 打卡上报用的挂钟计时：轮询到的播放位置在后台/锁屏场景下不可靠（真机验证过，间歇性追不上进度），改用挂钟时间差，不依赖控制器状态同步
    private var trackStartElapsedMs: Long = 0L
    private var trackPausedAccumMs: Long = 0L
    private var trackLastPauseElapsedMs: Long? = null

    // 冷启动时队列异步恢复，插播前须等它完成，否则插入的歌会被恢复结果覆盖
    private val queueRestored = CompletableDeferred<Unit>()

    @Volatile private var dlnaCastManager: DlnaCastManager? = null
    private var dlnaObserveJob: Job? = null
    private var dlnaSessionJob: Job? = null
    @Volatile private var lastDlnaDisconnectPosMs: Long? = null

    private val isDlnaCasting: Boolean
        get() = dlnaCastManager?.target?.value is DlnaCastManager.CastTarget.Dlna

    private fun activeDlnaSession(): DlnaCastSession? =
        if (isDlnaCasting) dlnaCastManager?.session?.value else null

    fun attachDlnaCastManager(manager: DlnaCastManager) {
        if (dlnaCastManager === manager) return
        dlnaCastManager = manager
        dlnaObserveJob?.cancel()
        dlnaObserveJob = scope.launch {
            launch {
                manager.events.collect { event ->
                    when (event) {
                        is DlnaCastEvent.TrackEnded -> handleDlnaTrackEnded()
                        is DlnaCastEvent.Disconnected -> {
                            lastDlnaDisconnectPosMs = event.lastPositionMs
                        }
                    }
                }
            }
            launch {
                var prevTarget: DlnaCastManager.CastTarget = manager.target.value
                manager.target.collect { target ->
                    when {
                        target is DlnaCastManager.CastTarget.Dlna &&
                            (prevTarget !is DlnaCastManager.CastTarget.Dlna ||
                                (prevTarget as DlnaCastManager.CastTarget.Dlna).device.udn != target.device.udn) -> {
                            val idx = playbackQueue.currentIndex.value
                            val item = playbackQueue.currentItem()
                            val startPos = if (prevTarget is DlnaCastManager.CastTarget.Dlna) {
                                progress.currentPosition.value
                            } else {
                                controllerHolder.currentPositionOrNull ?: progress.currentPosition.value
                            }.coerceAtLeast(0L)
                            val shouldPlay = _playWhenReady.value
                            activePlayJob?.cancel()
                            autoCrossfadeJob?.cancel()
                            controllerHolder.stopAndClear()
                            MelodiaPlaybackService.stopPendingForeground(context)
                            if (item != null && idx in playbackQueue.items.value.indices) {
                                fetchUrlAndPlay(idx, startPosition = startPos, playWhenReady = shouldPlay)
                            }
                        }
                        target is DlnaCastManager.CastTarget.None && prevTarget is DlnaCastManager.CastTarget.Dlna -> {
                            val action = DlnaPlaybackPolicy.onDisconnected(
                                lastDlnaDisconnectPosMs ?: progress.currentPosition.value
                            )
                            lastDlnaDisconnectPosMs = null
                            _playWhenReady.value = action.playWhenReady
                            _isPlaying.value = false
                            val idx = playbackQueue.currentIndex.value
                            if (playbackQueue.currentItem() != null && idx in playbackQueue.items.value.indices) {
                                fetchUrlAndPlay(
                                    idx,
                                    startPosition = action.resumePositionMs,
                                    playWhenReady = action.playWhenReady
                                )
                            }
                        }
                    }
                    prevTarget = target
                }
            }
            launch {
                manager.session.collect { session ->
                    dlnaSessionJob?.cancel()
                    if (session == null) return@collect
                    dlnaSessionJob = launch {
                        launch {
                            session.isPlaying.collect { playing ->
                                updatePlaybackStateAndSyncClock(playing)
                                if (playing) {
                                    consecutiveErrors = 0
                                    trackLastPauseElapsedMs?.let { trackPausedAccumMs += SystemClock.elapsedRealtime() - it }
                                    trackLastPauseElapsedMs = null
                                } else {
                                    saveState()
                                    trackLastPauseElapsedMs = SystemClock.elapsedRealtime()
                                }
                            }
                        }
                        launch {
                            session.playWhenReady.collect { ready ->
                                _playWhenReady.value = ready
                            }
                        }
                        launch {
                            session.positionMs.collect { pos ->
                                progress.setPosition(pos)
                                lyricRenderClock.reset(pos, SystemClock.elapsedRealtime(), session.isPlaying.value)
                            }
                        }
                        launch {
                            session.durationMs.collect { dur ->
                                if (dur > 0L) progress.setDuration(dur)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun handleDlnaTrackEnded() {
        if (!isDlnaCasting || playbackQueue.isEmpty) return
        when (DlnaPlaybackPolicy.onTrackEnded(playbackQueue.playMode.value)) {
            DlnaPlaybackPolicy.TrackEndAction.ReplayCurrent -> {
                val idx = playbackQueue.currentIndex.value
                if (idx in playbackQueue.items.value.indices) {
                    fetchUrlAndPlay(idx, startPosition = 0L, playWhenReady = true, autoTransition = true)
                }
            }
            DlnaPlaybackPolicy.TrackEndAction.PlayNext -> {
                playNextOnEnded()
            }
        }
    }

    suspend fun awaitQueueRestored() = queueRestored.await()

    init {
        AppLogger.i(TAG, "PlayerManager 初始化 instanceId=${System.identityHashCode(this)}")
        networkGuard.register()
        registerAudioDeviceCallback()
        controllerHolder.onDisconnected = ::onControllerDisconnected

        scope.launch {
            playbackPreferences.intelligencePreferred.collect { _intelligencePreferred.value = it }
        }

        scope.launch {
            playbackQueue.setPlayMode(stateStore.loadPlayMode())
            // 恢复队列
            try {
                val qs = stateStore.loadQueueState()
                playbackQueue.restore(qs.queue, qs.currentIndex, qs.playContext, qs.playSource)
            } finally {
                queueRestored.complete(Unit)
            }
        }

        // 监听 playMode 同步，newValue != oldValue 判定防止死循环写入
        scope.launch {
            stateStore.playModeChanges.collectLatest { newMode ->
                if (!personalFm.isPersonalFm && playbackQueue.playMode.value != newMode) {
                    applyMode(newMode, playbackQueue.currentItem())
                }
            }
        }

        scope.launch {
            settingsPreferences.crossfadeEnabled.collect { crossfadeEnabled = it }
        }
        scope.launch {
            settingsPreferences.crossfadeDurationMs.collect { crossfadeDurationMs = it }
        }
        scope.launch {
            settingsPreferences.smartCrossfadeEnabled.collect { smartCrossfadeEnabled = it }
        }
        scope.launch {
            settingsPreferences.previousRestartsTrack.collect { previousRestartsTrack = it }
        }
        scope.launch {
            settingsPreferences.loudnessNormalizationEnabled.collect { enabled ->
                loudnessEnabled = enabled
                // 关闭时立即恢复 0 dB；开启后由进度回调补测当前歌
                loudnessSyncedSongId = -1L
                loudnessPremeasuredSongId = -1L
                if (!enabled) applyGainToPlayer(-1L, 0.0)
                scheduleQueueLoudness()
            }
        }

        // 播客专属记忆倍速：在播客上下文应用记忆值，切回普通音乐恢复 1.0x
        scope.launch {
            combine(
                settingsPreferences.podcastSpeed,
                playbackQueue.playContext
            ) { storedSpeed, ctx ->
                if (ctx == PlaybackController.CONTEXT_PODCAST) storedSpeed else PodcastSpeedPolicy.DEFAULT_SPEED
            }.distinctUntilChanged().collect { effective ->
                applyEffectivePlaybackSpeed(effective)
            }
        }

        if (podcastProgressPreferences != null) {
            scope.launch {
                podcastProgressPreferences.entries.collect { entries ->
                    podcastProgressMap = entries.associateBy(PodcastProgressEntry::songId)
                }
            }
        }

        progress.start(
            isPlaying = { _isPlaying.value },
            onTick = { positionMs ->
                val dur = progress.duration.value
                val songId = _currentTrack.value?.mediaId?.toLongOrNull() ?: -1L
                val isKugouCurrent = playbackQueue.currentItem()?.effectivePlatform == MusicPlatform.KUGOU
                if (dur > 0L && (songId != -1L || isKugouCurrent)) {
                    val remainingMs = dur - positionMs
                    if (songId > 0L) roaming.onProgressTick(songId, remainingMs)
                    personalFm.onProgressTick(songId, remainingMs)
                    maybePrefetchNextTrackUrl(remainingMs)
                    maybeScheduleAutoCrossfade(songId, remainingMs, dur)
                    maybeMeasureCurrentLoudness(songId)
                    maybePremeasureNextLoudness(remainingMs)
                    maybeCheckStreamCacheProgress(songId, positionMs, dur)
                }

                val now = SystemClock.elapsedRealtime()
                if (now - lastPeriodicSaveElapsedMs >= PERIODIC_STATE_SAVE_INTERVAL_MS) {
                    lastPeriodicSaveElapsedMs = now
                    saveState()
                }
            }
        )
    }

    override fun setPositionUpdateInterval(intervalMs: Long) {
        progress.setUpdateInterval(intervalMs)
    }

    override fun setSleepTimer(minutes: Int) {
        sleepTimer.start(minutes)
    }

    val isControllerConnected: Boolean get() = controllerHolder.isConnected

    override suspend fun initController() {
        networkGuard.register()
        registerAudioDeviceCallback()
        if (controllerHolder.isConnected) return

        val lastTrack = stateStore.loadLastTrack()
        if (lastTrack != null && _currentTrack.value == null) {
            setCurrentTrack(lastTrack.toRestoredMediaItem())
            progress.setPosition(lastTrack.lastPositionMs)
            if (lastTrack.durationMs > 0L) {
                progress.setDuration(lastTrack.durationMs)
            }
            resetTrackTiming(startPlaying = false)
        }

        controllerHolder.connect(this) { mediaController ->
            if (mediaController.currentMediaItem != null) {
                setCurrentTrack(mediaController.currentMediaItem)
                _isPlaying.value = mediaController.isPlaying
                progress.setPosition(mediaController.currentPosition)
                progress.setDuration(mediaController.duration)
                resetTrackTiming(startPlaying = mediaController.isPlaying)
                refreshPlaybackQuality(mediaController.currentMediaItem, mediaController.currentTracks)
            }

            mediaController.repeatMode = if (playbackQueue.playMode.value == PlayMode.SINGLE_LOOP)
                Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            controllerHolder.setPlaybackSpeed(_playbackSpeed.value)
        }
    }

    override fun setPlaybackSpeed(speed: Float) {
        val normalized = PodcastSpeedPolicy.normalize(speed)
        if (playbackQueue.playContext.value == PlaybackController.CONTEXT_PODCAST) {
            // 刻度尺滑动时逐格回调，停下后再落盘
            speedSaveJob?.cancel()
            speedSaveJob = scope.launch {
                delay(PODCAST_SPEED_SAVE_DEBOUNCE_MS)
                settingsPreferences.savePodcastSpeed(normalized)
            }
        }
        applyEffectivePlaybackSpeed(normalized)
    }

    private fun applyEffectivePlaybackSpeed(speed: Float) {
        val normalized = PodcastSpeedPolicy.normalize(speed)
        _playbackSpeed.value = normalized
        if (!isDlnaCasting) {
            controllerHolder.setPlaybackSpeed(normalized)
        }
    }

    // 服务被回收后控制器断开，下发指令前重连拉起新服务
    private suspend fun ensureControllerConnected() {
        if (controllerHolder.isConnected) return
        try {
            initController()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.e(TAG, "重连 MediaController 失败", e)
        }
    }

    // 新服务的播放器是空的，去掉播放地址让下次播放走重新取链
    private fun onControllerDisconnected() {
        updatePlaybackStateAndSyncClock(false)
        val item = _currentTrack.value
        if (item?.localConfiguration != null) {
            setCurrentTrack(item.buildUpon().setUri(null as android.net.Uri?).build())
        }
        saveState()
    }

    suspend fun loadLastTrack(): PlaybackState? = stateStore.loadLastTrack()

    // 耳机键等外部入口拉起进程时恢复上次播放；没有可恢复的歌曲返回 false
    suspend fun resumeLastSession(): Boolean {
        startupAutoPlayGate.markHandled()
        awaitQueueRestored()
        initController()
        if (_currentTrack.value == null) return false
        if (!_isPlaying.value && !_playWhenReady.value) togglePlayPause()
        return true
    }

    override suspend fun autoPlayOnStartupIfNeeded() {
        awaitQueueRestored()
        val enabled = settingsPreferences.autoPlayOnStartup.first()
        val item = _currentTrack.value
        val alreadyActive = _isPlaying.value || _playWhenReady.value || item?.localConfiguration != null
        if (!startupAutoPlayGate.tryConsume(enabled, item != null, alreadyActive)) return
        if (playbackQueue.isEmpty) {
            val songId = item?.mediaId?.toLongOrNull() ?: return
            val qi = QueueItem(
                songId = songId,
                title = item.mediaMetadata.title?.toString() ?: "",
                artist = item.mediaMetadata.artist?.toString() ?: "",
                coverUrl = item.mediaMetadata.artworkUri?.toString() ?: ""
            )
            playbackQueue.replaceWithSingle(qi)
        }
        _playWhenReady.value = true
        val indexToPlay = playbackQueue.currentIndex.value.coerceAtLeast(0)
        fetchUrlAndPlay(
            index = indexToPlay,
            startPosition = progress.currentPosition.value,
            fadeInMs = StartupAutoPlayPolicy.FADE_IN_DURATION_MS
        )
    }

    // 设置队列并从指定位置开始播放
    override fun playQueue(
        items: List<QueueItem>,
        startIndex: Int,
        playContext: String?,
        source: PlaySource?,
        startPositionMs: Long
    ) {
        if (items.isEmpty()) return
        val seq = ++intelligenceRequestSeq
        playQueueInternal(items, startIndex, playContext, source, startPositionMs)
        if (playContext == null && _intelligencePreferred.value &&
            IntelligenceModePolicy.isNeteaseLikedPlaylistSource(source)
        ) {
            val seedItem = items.getOrNull(startIndex.coerceIn(items.indices)) ?: return
            scope.launch {
                val likedId = repository.getLikedPlaylistId().getOrNull() ?: return@launch
                if (!IntelligenceModePolicy.canAutoEnter(
                        intelligencePreferred = _intelligencePreferred.value,
                        playContext = playContext,
                        source = source,
                        likedPlaylistId = likedId,
                        seedItem = seedItem
                    ) || intelligenceRequestSeq != seq
                ) return@launch
                val tracks = repository.getIntelligenceSongs(seedItem.songId, likedId).first().getOrNull()
                // 请求期间用户已切歌则放弃替换，避免切回种子歌曲
                if (intelligenceRequestSeq != seq || playbackQueue.currentItem()?.songId != seedItem.songId) return@launch
                if (!tracks.isNullOrEmpty()) {
                    val intelligenceItems = listOf(seedItem) + tracks.map { track ->
                        QueueItem(
                            songId = track.id,
                            title = track.name,
                            artist = track.ar.joinToString("/") { it.name },
                            coverUrl = track.al.picUrl
                        )
                    }
                    playQueueInternal(intelligenceItems, 0, CONTEXT_INTELLIGENCE, source, startPositionMs)
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, AppI18n.current.player.core.heartModeFallbackToast, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun playQueueInternal(
        items: List<QueueItem>,
        startIndex: Int,
        playContext: String?,
        source: PlaySource?,
        startPositionMs: Long
    ) {
        if (items.isEmpty()) return

        if (playContext != PlaybackController.CONTEXT_PERSONAL_FM) {
            personalFm.cancel()
        }

        when (playContext) {
            SimilarRoamingController.CONTEXT_ROAMING -> roaming.prepare()
            PlaybackController.CONTEXT_PERSONAL_FM -> personalFm.prepare()
            CONTEXT_INTELLIGENCE -> {
                // 备份进入心动模式前的队列，供关闭时还原
                playbackQueue.takeSnapshot()
            }
        }

        // 记录替换前正在播放的歌曲 ID（优先取底层已加载的曲目，次选原队列当前曲目）
        val loadedMediaIdBeforeReplace = _currentTrack.value?.mediaId
        val playingSongId = loadedMediaIdBeforeReplace?.toLongOrNull()
            ?: playbackQueue.currentItem()?.songId
        val loadedItemBeforeReplace = playbackQueue.currentItem()
        val isLoadedBeforeReplace = isCurrentTrackLoaded()
        val isPendingBeforeReplace = pendingSkipFromIndex != null
        val targetBeforeReplace = items[startIndex.coerceIn(items.indices)]
        val willReuseLoaded = canReuseLoadedTrack(
            loadedMediaId = loadedMediaIdBeforeReplace,
            loadedItem = loadedItemBeforeReplace,
            isLoaded = isLoadedBeforeReplace,
            isPendingSwitch = isPendingBeforeReplace,
            target = targetBeforeReplace,
            playContext = playContext,
            startPositionMs = startPositionMs
        )
        val willReusePending = _playWhenReady.value && isSamePendingTrack(
            isPendingSwitch = isPendingBeforeReplace,
            pendingItem = loadedItemBeforeReplace,
            target = targetBeforeReplace,
            playContext = playContext,
            startPositionMs = startPositionMs
        )
        val isSeedBeforeReplace = (playContext == CONTEXT_INTELLIGENCE || playContext == SimilarRoamingController.CONTEXT_ROAMING) &&
            targetBeforeReplace.songId == playingSongId
        if (!willReuseLoaded && !willReusePending && !isSeedBeforeReplace) {
            flushCurrentPodcastProgress(markFinished = false)
        }

        playbackQueue.setPlayContext(playContext)
        playbackQueue.setPlaySource(source)
        playbackQueue.replaceAll(items, startIndex)
        consecutiveErrors = 0
        saveQueueState()
        scheduleQueueLoudness()

        val currentIndex = playbackQueue.currentIndex.value
        val targetItem = playbackQueue.itemAt(currentIndex)
        val isCurrentPlayingTrack = targetItem != null && targetItem.songId == playingSongId

        if ((playContext == CONTEXT_INTELLIGENCE || playContext == SimilarRoamingController.CONTEXT_ROAMING) && isCurrentPlayingTrack) {
            // 以当前正在播放的曲目为种子时平滑衔接，不重载音频与重置进度
            roaming.prefetchOnPlay(targetItem.songId)
            return
        }

        // 重复点击正在播放的歌曲：只换队列，不重载、不重置进度，点击即暂停/继续
        if (canReuseLoadedTrack(
                loadedMediaId = loadedMediaIdBeforeReplace,
                loadedItem = loadedItemBeforeReplace,
                isLoaded = isLoadedBeforeReplace,
                isPendingSwitch = isPendingBeforeReplace,
                target = targetItem,
                playContext = playContext,
                startPositionMs = startPositionMs
            )
        ) {
            toggleCurrentTrackPlayback()
            return
        }
        if (_playWhenReady.value && isSamePendingTrack(
                isPendingSwitch = isPendingBeforeReplace,
                pendingItem = loadedItemBeforeReplace,
                target = targetItem,
                playContext = playContext,
                startPositionMs = startPositionMs
            )
        ) {
            pause()
            return
        }

        fetchUrlAndPlay(currentIndex, podcastStartPositionFor(currentIndex, startPositionMs, playContext))
    }

    // 单曲播放（向后兼容，创建 1 项队列）
    override fun playAudio(songId: Long, url: String, title: String, artist: String, coverUrl: String, startPosition: Long, playContext: String?) {
        if (playContext != PlaybackController.CONTEXT_PERSONAL_FM) {
            personalFm.cancel()
        }
        val item = QueueItem(songId, title, artist, coverUrl)
        playbackQueue.replaceWithSingle(item)
        playbackQueue.setPlayContext(playContext)
        playbackQueue.setPlaySource(null)
        consecutiveErrors = 0
        pendingStartPosition = startPosition
        declaredQualityLevel = null
        previousDeclaredQualityLevel = null
        _playbackQuality.value = null
        _ffmpegInstallPrompt.value = null
        lastRendererErrorMime = null
        unplayableAudioHandledMediaId = null

        externalInterruptionResumeController.onExplicitUserPlay()
        val mediaItem = item.toMediaItem(url, playContext)
        if (isDlnaCasting) {
            scope.launch {
                playOnActiveOutput(
                    mediaItem = mediaItem,
                    rawUri = url,
                    item = item,
                    index = 0,
                    startPosition = startPosition,
                    playWhenReady = true,
                    autoTransition = false,
                    fadeInMs = 0L,
                    isLocalOrDownloaded = !url.startsWith("http", ignoreCase = true),
                    resolvedQuality = null,
                    maxQualityCap = null
                )
            }
        } else if (controllerHolder.isConnected) {
            controllerHolder.playItem(mediaItem, playbackQueue.playMode.value, startPosition)
        } else {
            scope.launch {
                ensureControllerConnected()
                controllerHolder.playItem(mediaItem, playbackQueue.playMode.value, startPosition)
            }
        }
    }

    // 批量插播歌曲到“下一首”播放位置
    override fun addToPlayNext(items: List<QueueItem>) {
        if (items.isEmpty()) return
        if (playbackQueue.isEmpty) {
            playQueue(items, 0)
            return
        }

        playbackQueue.insertNext(items)
        saveQueueState()
    }

    override fun appendToQueue(items: List<QueueItem>) {
        if (items.isEmpty()) return
        if (playbackQueue.isEmpty) {
            playQueue(items, 0)
            return
        }
        playbackQueue.append(items)
        saveQueueState()
    }

    override fun extendQueue(source: PlaySource, items: List<QueueItem>) {
        if (playbackQueue.playSource.value != source) return
        if (playbackQueue.extend(items)) saveQueueState()
    }

    // 插播到"下一首"并立即从指定位置播放，保留原队列
    override fun playNextNow(item: QueueItem, startPositionMs: Long) {
        val targetIndex = if (playbackQueue.isEmpty) {
            playbackQueue.replaceAll(listOf(item), 0)
            0
        } else {
            playbackQueue.insertNext(listOf(item))
            playbackQueue.currentIndex.value + 1
        }
        consecutiveErrors = 0
        saveQueueState()
        fetchUrlAndPlay(targetIndex, startPositionMs.coerceAtLeast(0L))
    }

    override fun playNext() {
        if (playbackQueue.isEmpty) return
        flushCurrentPodcastProgress(markFinished = false)
        consecutiveErrors = 0
        val nextIndex = playbackQueue.nextIndex()
        fetchUrlAndPlay(nextIndex, podcastStartPositionFor(nextIndex))
    }

    override fun playPrevious() {
        if (personalFm.isPersonalFm || playbackQueue.isEmpty) return
        if (previousRestartsTrack &&
            playbackQueue.playContext.value != PlaybackController.CONTEXT_PODCAST &&
            controllerHolder.currentPosition > PREVIOUS_RESTART_THRESHOLD_MS
        ) {
            seekTo(0)
            return
        }
        flushCurrentPodcastProgress(markFinished = false)
        consecutiveErrors = 0
        val prevIndex = playbackQueue.previousIndex()
        fetchUrlAndPlay(prevIndex, podcastStartPositionFor(prevIndex))
    }

    // 滑动切歌专用
    override fun skipToPrevious() {
        if (personalFm.isPersonalFm || playbackQueue.isEmpty) return
        flushCurrentPodcastProgress(markFinished = false)
        consecutiveErrors = 0
        val prevIndex = playbackQueue.previousIndex()
        fetchUrlAndPlay(prevIndex, podcastStartPositionFor(prevIndex))
    }

    override fun playAtIndex(index: Int) {
        if (index < 0 || index >= playbackQueue.size) return
        consecutiveErrors = 0
        if (index == playbackQueue.currentIndex.value) {
            val currentItem = playbackQueue.currentItem()
            val targetItem = playbackQueue.itemAt(index)
            val playContext = playbackQueue.playContext.value
            if (canReuseLoadedTrack(
                    loadedMediaId = _currentTrack.value?.mediaId,
                    loadedItem = currentItem,
                    isLoaded = isCurrentTrackLoaded(),
                    isPendingSwitch = pendingSkipFromIndex != null,
                    target = targetItem,
                    playContext = playContext,
                    startPositionMs = 0L
                )
            ) {
                toggleCurrentTrackPlayback()
                return
            }
            if (_playWhenReady.value && isSamePendingTrack(
                    isPendingSwitch = pendingSkipFromIndex != null,
                    pendingItem = currentItem,
                    target = targetItem,
                    playContext = playContext,
                    startPositionMs = 0L
                )
            ) {
                pause()
                return
            }
        }
        flushCurrentPodcastProgress(markFinished = false)
        fetchUrlAndPlay(index, podcastStartPositionFor(index))
    }

    // 重复点击当前曲目：播放或缓冲中暂停，已暂停则继续
    private fun toggleCurrentTrackPlayback() {
        if (_isPlaying.value || _playWhenReady.value) pause() else resume()
    }

    override fun removeFromQueue(index: Int) {
        if (index < 0 || index >= playbackQueue.size || playbackQueue.size <= 1) return
        if (index == playbackQueue.currentIndex.value) {
            flushCurrentPodcastProgress(markFinished = false)
        }
        val replayIndex = playbackQueue.removeAt(index)
        if (replayIndex >= 0) fetchUrlAndPlay(replayIndex, podcastStartPositionFor(replayIndex))
        saveQueueState()
    }

    override fun moveInQueue(from: Int, to: Int) {
        if (!playbackQueue.move(from, to)) return
        moveSaveJob?.cancel()
        moveSaveJob = scope.launch {
            delay(QUEUE_MOVE_SAVE_DEBOUNCE_MS)
            saveQueueState()
        }
    }

    override fun reverseQueue() {
        val ctx = playbackQueue.playContext.value
        if (personalFm.isPersonalFm || ctx == SimilarRoamingController.CONTEXT_ROAMING || ctx == PlaybackController.CONTEXT_INTELLIGENCE) return
        val wasShuffle = playbackQueue.playMode.value == PlayMode.SHUFFLE
        if (!playbackQueue.reverseOrder()) return
        if (wasShuffle) {
            controllerHolder.setRepeatMode(PlayMode.LIST_LOOP)
            stateStore.savePlayMode(PlayMode.LIST_LOOP)
        }
        prefetchJob?.cancel()
        prefetchedNextUrl = null
        prefetchTriggeredForSongId = -1L
        saveQueueState()
    }

    override fun toggleShuffle() {
        if (personalFm.isPersonalFm) return
        val currentItem = playbackQueue.currentItem()
        when (playbackQueue.playMode.value) {
            PlayMode.SHUFFLE -> applyMode(PlayMode.LIST_LOOP, currentItem)
            else -> applyMode(PlayMode.SHUFFLE, currentItem)
        }
    }

    override fun toggleRepeat() {
        if (personalFm.isPersonalFm) return
        val currentItem = playbackQueue.currentItem()
        when (playbackQueue.playMode.value) {
            PlayMode.LIST_LOOP -> applyMode(PlayMode.SINGLE_LOOP, currentItem)
            PlayMode.SINGLE_LOOP -> applyMode(PlayMode.LIST_LOOP, currentItem)
            PlayMode.SHUFFLE -> applyMode(PlayMode.SINGLE_LOOP, currentItem)
        }
    }

    override fun rotatePlayMode() {
        if (personalFm.isPersonalFm) return
        val currentItem = playbackQueue.currentItem()
        val nextMode = when (playbackQueue.playMode.value) {
            PlayMode.LIST_LOOP -> PlayMode.SHUFFLE
            PlayMode.SHUFFLE -> PlayMode.SINGLE_LOOP
            PlayMode.SINGLE_LOOP -> PlayMode.LIST_LOOP
        }
        applyMode(nextMode, currentItem)
    }

    private fun applyMode(newMode: PlayMode, currentItem: QueueItem?) {
        playbackQueue.applyMode(newMode, currentItem)
        controllerHolder.setRepeatMode(newMode)
        stateStore.savePlayMode(newMode)
        saveQueueState()
    }

    override fun pause() {
        // 播放地址尚未返回时按暂停，取消拉链并还原待播状态
        if (pendingSkipFromIndex != null) {
            activePlayJob?.cancel()
            pendingSkipFromIndex = null
            pausedForPendingPlay = false
            clearPendingTrack(restorePlayWhenReady = false)
            restorePlaybackQualityOnPendingCancel()
            MelodiaPlaybackService.stopPendingForeground(context)
        }
        flushCurrentPodcastProgress(markFinished = false)
        _playWhenReady.value = false
        externalInterruptionResumeController.onExplicitUserPause()
        val dlna = activeDlnaSession()
        if (dlna != null) {
            scope.launch { dlna.pause() }
        } else {
            controllerHolder.pause()
        }
        saveState()
    }

    override fun resume() {
        startupAutoPlayGate.markHandled()
        _playWhenReady.value = true
        externalInterruptionResumeController.onExplicitUserPlay()
        val dlna = activeDlnaSession()
        if (dlna != null) {
            scope.launch { dlna.play() }
        } else {
            controllerHolder.play()
        }
    }

    override fun seekTo(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0L)
        lyricRenderClock.reset(target, SystemClock.elapsedRealtime(), _isPlaying.value, awaitSeek = true)
        val dlna = activeDlnaSession()
        if (dlna != null) {
            scope.launch { dlna.seekTo(target) }
        } else {
            controllerHolder.seekTo(target)
        }
        progress.setPosition(target)
        _seekEvents.tryEmit(target)
        val songId = _currentTrack.value?.mediaId?.toLongOrNull() ?: -1L
        if (songId != -1L) {
            maybeCheckStreamCacheProgress(songId, target, progress.duration.value)
        }
        saveState()
    }

    fun setPreferredAudioDevice(deviceId: Int) {
        controllerHolder.setPreferredAudioDevice(deviceId)
        _preferredOutputDeviceId.value = deviceId
        refreshOutputDeviceInQuality()
    }

    override fun togglePlayPause() {
        val item = _currentTrack.value ?: return
        if (_isPlaying.value || _playWhenReady.value) {
            pause()
            return
        }
        if (!isDlnaCasting && item.localConfiguration == null) {
            // 重启后队列为空，从恢复的 track 元数据重建 1 项队列
            if (playbackQueue.isEmpty) {
                val songId = item.mediaId.toLongOrNull() ?: return
                val qi = QueueItem(
                    songId = songId,
                    title = item.mediaMetadata.title?.toString() ?: "",
                    artist = item.mediaMetadata.artist?.toString() ?: "",
                    coverUrl = item.mediaMetadata.artworkUri?.toString() ?: ""
                )
                playbackQueue.replaceWithSingle(qi)
            }
            _playWhenReady.value = true
            val indexToPlay = playbackQueue.currentIndex.value.coerceAtLeast(0)
            val startPos = progress.currentPosition.value.takeIf { it > 0L }
                ?: podcastStartPositionFor(indexToPlay)
            fetchUrlAndPlay(indexToPlay, startPos)
            return
        }
        resume()
    }

    fun saveState() {
        val item = _currentTrack.value ?: return
        val songId = item.mediaId.toLongOrNull() ?: -1L
        if (songId == -1L) return

        val duration = controllerHolder.duration.takeIf { it > 0L } ?: progress.duration.value

        stateStore.savePlaybackState {
            PlaybackState(
                songId = songId,
                title = item.mediaMetadata.title?.toString() ?: "",
                artist = item.mediaMetadata.artist?.toString() ?: "",
                coverUrl = item.mediaMetadata.artworkUri?.toString() ?: "",
                lastPositionMs = controllerHolder.currentPositionOrNull ?: progress.currentPosition.value,
                durationMs = duration
            )
        }
    }

    // 退出前先同步等待当前进度落盘，再断开控制器以解除服务绑定
    suspend fun saveStateNowAndDisconnect() {
        val item = _currentTrack.value
        val songId = item?.mediaId?.toLongOrNull() ?: -1L
        if (item != null && songId != -1L) {
            val duration = controllerHolder.duration.takeIf { it > 0L } ?: progress.duration.value
            val position = controllerHolder.currentPositionOrNull ?: progress.currentPosition.value
            stateStore.savePlaybackStateNow(
                PlaybackState(
                    songId = songId,
                    title = item.mediaMetadata.title?.toString() ?: "",
                    artist = item.mediaMetadata.artist?.toString() ?: "",
                    coverUrl = item.mediaMetadata.artworkUri?.toString() ?: "",
                    lastPositionMs = position,
                    durationMs = duration
                )
            )
        }
        controllerHolder.disconnect()
    }

    // 清空播放队列中除当前播放歌曲外的其他歌曲，重置播放状态并同步本地持久化状态
    override fun clearQueue() {
        val currentTrackItem = playbackQueue.keepOnlyCurrent()

        if (currentTrackItem != null) {
            _isPlaying.value = false
            progress.setPosition(0L)

            controllerHolder.pauseAndRewind()

            saveQueueState()
            stateStore.savePlaybackState {
                PlaybackState(
                    songId = currentTrackItem.songId,
                    title = currentTrackItem.title,
                    artist = currentTrackItem.artist,
                    // 优先使用当前 MediaItem 解析出的封面
                    coverUrl = _currentTrack.value?.mediaMetadata?.artworkUri?.toString() ?: currentTrackItem.coverUrl,
                    lastPositionMs = 0L,
                    durationMs = progress.duration.value
                )
            }
        } else {
            declaredQualityLevel = null
            previousDeclaredQualityLevel = null
            _playbackQuality.value = null
            setCurrentTrack(null)
            _isPlaying.value = false
            progress.setPosition(0L)
            progress.setDuration(0L)

            controllerHolder.stopAndClear()

            saveQueueState()
            stateStore.savePlaybackState {
                PlaybackState(
                    songId = -1L,
                    title = "",
                    artist = "",
                    coverUrl = "",
                    lastPositionMs = 0L,
                    durationMs = 0L
                )
            }
        }
    }

    // 切换或退出账户时彻底停止播放并清空队列、进度与持久化状态
    override fun stopAndClearQueue() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            performStopAndClearQueue()
        } else {
            scope.launch { performStopAndClearQueue() }
        }
    }

    private fun performStopAndClearQueue() {
        activePlayJob?.cancel()
        prefetchJob?.cancel()
        autoCrossfadeJob?.cancel()
        roaming.cancel()
        personalFm.cancel()
        networkGuard.cancelRecoveryWait()
        MelodiaPlaybackService.stopPendingForeground(context)

        reportPlayedTrack()
        resetTrackTiming(startPlaying = false)

        pendingSkipFromIndex = null
        pausedForPendingPlay = false
        clearPendingTrack(restorePlayWhenReady = false)
        prefetchedNextUrl = null
        prefetchTriggeredForSongId = -1L
        autoCrossfadeTriggeredSongId = -1L
        autoCrossfadeScheduledSongId = -1L
        pendingAutoFadeMs = 0L
        requestedSource = null
        pendingStartOffset = null
        pendingStartPosition = 0L
        declaredQualityLevel = null
        previousDeclaredQualityLevel = null
        _playbackQuality.value = null
        _ffmpegInstallPrompt.value = null
        lastRendererErrorMime = null
        unplayableAudioHandledMediaId = null

        playbackQueue.clear()
        setCurrentTrack(null)
        _isPlaying.value = false
        _playWhenReady.value = false
        progress.setPosition(0L)
        progress.setDuration(0L)
        controllerHolder.stopAndClear()

        saveQueueState()
        stateStore.savePlaybackState {
            PlaybackState(
                songId = -1L,
                title = "",
                artist = "",
                coverUrl = "",
                lastPositionMs = 0L,
                durationMs = 0L
            )
        }
    }

    private fun saveQueueState() {
        stateStore.saveQueue(playbackQueue)
    }

    // 播放器已带播放地址加载了曲目，且未处于空闲或播完状态
    private fun isCurrentTrackLoaded(): Boolean {
        if (_currentTrack.value?.localConfiguration == null || !controllerHolder.isConnected) return false
        val state = controllerHolder.playbackState
        return state != Player.STATE_IDLE && state != Player.STATE_ENDED
    }

    private fun playbackSourceOf(item: QueueItem, info: SongPlaybackInfo): PlaybackSourceInfo =
        PlaybackSourceInfo(
            item.songId.toString(),
            info.source ?: PlaybackSourceKind.OFFICIAL,
            item.effectivePlatform,
            info.sourceName
        )

    private fun publishPlaybackSource(
        item: QueueItem,
        kind: PlaybackSourceKind,
        name: String? = null
    ) {
        _playbackSource.value = PlaybackSourceInfo(item.songId.toString(), kind, item.effectivePlatform, name)
    }

    private fun fetchUrlAndPlay(
        index: Int,
        startPosition: Long = 0,
        networkRetryAttempt: Int = 0,
        prefetchedUrl: String? = null,
        prefetchedLevel: String? = null,
        prefetchedSource: PlaybackSourceInfo? = null,
        playWhenReady: Boolean = true,
        autoTransition: Boolean = false,
        fadeInMs: Long = 0L,
        maxQualityCap: UnifiedAudioQuality? = null
    ) {
        val item = playbackQueue.itemAt(index) ?: return
        if (playWhenReady) startupAutoPlayGate.markHandled()

        activePlayJob?.cancel()
        pendingSkipFromIndex = null
        roaming.cancel()
        networkGuard.cancelRecoveryWait()
        _ffmpegInstallPrompt.value = null
        lastRendererErrorMime = null
        unplayableAudioHandledMediaId = null
        pendingStartPosition = startPosition

        val fromIndex = playbackQueue.currentIndex.value
        if (playWhenReady) {
            externalInterruptionResumeController.onExplicitUserPlay()
            if (networkRetryAttempt == 0 && item.localUri == null) {
                MelodiaPlaybackService.startForPendingPlay(context, item.title, item.artist)
            }
        }

        activePlayJob = scope.launch {
            ensureControllerConnected()
            if (_currentTrack.value?.mediaId != null && _currentTrack.value?.mediaId == declaredQualityLevel?.first) {
                previousDeclaredQualityLevel = declaredQualityLevel
            }
            declaredQualityLevel = null
            _playbackQuality.value = null
            if (_currentTrack.value?.mediaId != null && _playbackSource.value?.mediaId == _currentTrack.value?.mediaId) {
                previousPlaybackSource = _playbackSource.value
            }
            _playbackSource.value = null
            // 本地外部音频直接播放
            val localUri = item.localUri
            if (localUri != null) {
                playbackQueue.setCurrentIndex(index)
                saveQueueState()
                progress.resetTo(startPosition, preserveDuration = startPosition > 0L)
                if (playWhenReady) showPendingTrack(item)
                val artworkUri = localMusicApi.coverUriFor(android.net.Uri.parse(localUri))?.toString()
                    ?: item.coverUrl
                val mediaItem = item.toMediaItem(localUri, playbackQueue.playContext.value, artworkUri)
                publishPlaybackSource(item, PlaybackSourceKind.LOCAL)
                playOnActiveOutput(
                    mediaItem = mediaItem,
                    rawUri = localUri,
                    item = item,
                    index = index,
                    startPosition = startPosition,
                    playWhenReady = playWhenReady,
                    autoTransition = autoTransition,
                    fadeInMs = fadeInMs,
                    isLocalOrDownloaded = true,
                    resolvedQuality = null,
                    maxQualityCap = maxQualityCap
                )
                return@launch
            }

            // 本地已下载文件优先播放
            val localRecord = localRecordOf(item)

            // 离线时只能播已缓存的歌曲，没有缓存的沿当前方向跳到下一首可播放的
            if (localRecord == null && !onlineState.isOnline()) {
                val cacheKey = findOfflineCacheKey(item.songId)
                if (cacheKey == null) {
                    skipUnplayableOffline(index, fromIndex, playWhenReady, autoTransition)
                    return@launch
                }
                playbackQueue.setCurrentIndex(index)
                saveQueueState()
                progress.resetTo(startPosition, preserveDuration = startPosition > 0L)
                if (playWhenReady) showPendingTrack(item)
                val mediaItem = item.toOfflineCachedMediaItem(cacheKey, playbackQueue.playContext.value)
                publishPlaybackSource(item, PlaybackSourceKind.CACHE)
                playOnActiveOutput(
                    mediaItem = mediaItem,
                    rawUri = mediaItem.localConfiguration?.uri?.toString().orEmpty(),
                    item = item,
                    index = index,
                    startPosition = startPosition,
                    playWhenReady = playWhenReady,
                    autoTransition = autoTransition,
                    fadeInMs = fadeInMs,
                    isLocalOrDownloaded = true,
                    resolvedQuality = null,
                    maxQualityCap = maxQualityCap
                )
                return@launch
            }

            if (localRecord == null && networkGuard.blockPlaybackOnMobile()) {
                pendingStartPosition = 0L
                MelodiaPlaybackService.stopPendingForeground(context)
                return@launch
            }

            playbackQueue.setCurrentIndex(index)
            saveQueueState()
            // 目标歌曲的播放地址还没请求回来之前，允许滑动手势整个撤销这次切歌
            pendingSkipFromIndex = fromIndex

            // 立即重置当前进度与时长；断点续播时保留已有时长避免进度条闪烁
            progress.resetTo(startPosition, preserveDuration = startPosition > 0L)
            if (playWhenReady) showPendingTrack(item)
            personalFm.prefetchOnPlay(item.songId)

            // 酷狗曲目优先走官方播放路由（直链/响度/声明档位），失败或试听时回退换源插件
            if (item.effectivePlatform == MusicPlatform.KUGOU && platformPlaybackRouter != null) {
                if (localRecord != null) {
                    val artworkUri = localMusicApi.coverUriFor(android.net.Uri.parse(localRecord.mediaStoreUri))?.toString()
                        ?: item.coverUrl
                    val mediaItem = item.toMediaItem(localRecord.mediaStoreUri, playbackQueue.playContext.value, artworkUri)
                    pendingSkipFromIndex = null
                    publishPlaybackSource(item, PlaybackSourceKind.LOCAL)
                    playOnActiveOutput(
                        mediaItem = mediaItem,
                        rawUri = localRecord.mediaStoreUri,
                        item = item,
                        index = index,
                        startPosition = startPosition,
                        playWhenReady = playWhenReady,
                        autoTransition = autoTransition,
                        fadeInMs = fadeInMs,
                        isLocalOrDownloaded = true,
                        resolvedQuality = null,
                        maxQualityCap = maxQualityCap
                    )
                    return@launch
                }
                if (prefetchedUrl != null && maxQualityCap == null) {
                    val mediaItem = item.toMediaItem(prefetchedUrl, playbackQueue.playContext.value)
                    setDeclaredQualityLevel(mediaItem.mediaId, prefetchedLevel)
                    _playbackSource.value = prefetchedSource
                    pendingSkipFromIndex = null
                    playOnActiveOutput(
                        mediaItem = mediaItem,
                        rawUri = prefetchedUrl,
                        item = item,
                        index = index,
                        startPosition = startPosition,
                        playWhenReady = playWhenReady,
                        autoTransition = autoTransition,
                        fadeInMs = fadeInMs,
                        isLocalOrDownloaded = false,
                        resolvedQuality = UnifiedAudioQuality.fromCode(prefetchedLevel, MusicPlatform.KUGOU),
                        maxQualityCap = maxQualityCap
                    )
                    return@launch
                }
                if (playWhenReady && !autoTransition && _currentTrack.value?.mediaId?.toLongOrNull() != item.songId) {
                    pauseOutgoingWhilePending()
                }
                val qualityCode = if (isWifiConnected()) {
                    settingsPreferences.wifiQuality.first()
                } else {
                    settingsPreferences.mobileQuality.first()
                }
                val configuredQuality = UnifiedAudioQuality.fromNeteaseCode(qualityCode) ?: UnifiedAudioQuality.EXHIGH
                val preferredQuality = DlnaPlaybackPolicy.applyQualityCap(configuredQuality, maxQualityCap)
                val officialResult = platformPlaybackRouter.resolvePlayback(
                    item.effectiveTrackId,
                    preferredQuality,
                    buildPlaybackTrackMeta(item)
                )
                val officialInfo = officialResult.getOrNull()
                if (officialInfo != null && officialInfo.url.isNotBlank() && !officialInfo.isFreeTrial) {
                    val mediaItem = item.toMediaItem(officialInfo.url, playbackQueue.playContext.value)
                    setDeclaredQualityLevel(mediaItem.mediaId, officialInfo.level)
                    rememberTrackGain(item.effectiveTrackId, officialInfo)
                    pendingSkipFromIndex = null
                    publishPlaybackSource(item, PlaybackSourceKind.OFFICIAL)
                    playOnActiveOutput(
                        mediaItem = mediaItem,
                        rawUri = officialInfo.url,
                        item = item,
                        index = index,
                        startPosition = startPosition,
                        playWhenReady = playWhenReady,
                        autoTransition = autoTransition,
                        fadeInMs = fadeInMs,
                        isLocalOrDownloaded = false,
                        resolvedQuality = UnifiedAudioQuality.fromCode(officialInfo.level, MusicPlatform.KUGOU) ?: preferredQuality,
                        maxQualityCap = maxQualityCap
                    )
                    return@launch
                }
                val fallbackUrl = item.external?.let { externalResolver.resolve(it) }
                if (fallbackUrl != null) {
                    pendingSkipFromIndex = null
                    val mediaItem = item.toMediaItem(fallbackUrl, playbackQueue.playContext.value)
                    publishPlaybackSource(item, PlaybackSourceKind.COMMUNITY)
                    playOnActiveOutput(
                        mediaItem = mediaItem,
                        rawUri = fallbackUrl,
                        item = item,
                        index = index,
                        startPosition = startPosition,
                        playWhenReady = playWhenReady,
                        autoTransition = autoTransition,
                        fadeInMs = fadeInMs,
                        isLocalOrDownloaded = false,
                        resolvedQuality = null,
                        maxQualityCap = maxQualityCap
                    )
                    return@launch
                }
                if (officialInfo != null && officialInfo.url.isNotBlank()) {
                    val mediaItem = item.toMediaItem(officialInfo.url, playbackQueue.playContext.value)
                    setDeclaredQualityLevel(mediaItem.mediaId, officialInfo.level)
                    rememberTrackGain(item.effectiveTrackId, officialInfo)
                    pendingSkipFromIndex = null
                    publishPlaybackSource(item, PlaybackSourceKind.OFFICIAL)
                    if (playWhenReady) {
                        Toast.makeText(context, AppI18n.current.player.core.fallbackFailedTrialOnlyToast, Toast.LENGTH_SHORT).show()
                    }
                    playOnActiveOutput(
                        mediaItem = mediaItem,
                        rawUri = officialInfo.url,
                        item = item,
                        index = index,
                        startPosition = startPosition,
                        playWhenReady = playWhenReady,
                        autoTransition = autoTransition,
                        fadeInMs = fadeInMs,
                        isLocalOrDownloaded = false,
                        resolvedQuality = UnifiedAudioQuality.fromCode(officialInfo.level, MusicPlatform.KUGOU) ?: preferredQuality,
                        maxQualityCap = maxQualityCap
                    )
                    return@launch
                }
                val throwable = officialResult.exceptionOrNull()
                AppLogger.w(TAG, "酷狗歌曲解析失败 songId=${item.songId} trackId=${item.effectiveTrackId}", throwable)
                if (throwable is AppError.NetworkError) {
                    handleNetworkFailure(index, startPosition, networkRetryAttempt, playWhenReady, autoTransition)
                } else {
                    val message = item.external?.let { externalResolver.explainFailure(it) }
                        ?: throwable?.message
                        ?: AppI18n.current.player.core.noPlayableSourceForPlatform
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    skipToNextOnError(index, message)
                }
                return@launch
            }

            // 外部平台歌曲轮到时才经换源插件解析，解析失败按播放失败跳下一首
            val external = item.external
            if (external != null) {
                if (playWhenReady && !autoTransition && _currentTrack.value?.mediaId?.toLongOrNull() != item.songId) {
                    pauseOutgoingWhilePending()
                }
                val url = (if (maxQualityCap == null) prefetchedUrl else null) ?: externalResolver.resolve(external)
                if (url == null) {
                    AppLogger.w(TAG, "外部歌曲解析失败 songId=${item.songId} platform=${external.platform.key}")
                    Toast.makeText(context, externalResolver.explainFailure(external), Toast.LENGTH_SHORT).show()
                    skipToNextOnError(index)
                    return@launch
                }
                pendingSkipFromIndex = null
                val mediaItem = item.toMediaItem(url, playbackQueue.playContext.value)
                _playbackSource.value = prefetchedSource ?: PlaybackSourceInfo(
                    item.songId.toString(), PlaybackSourceKind.COMMUNITY, item.effectivePlatform
                )
                playOnActiveOutput(
                    mediaItem = mediaItem,
                    rawUri = url,
                    item = item,
                    index = index,
                    startPosition = startPosition,
                    playWhenReady = playWhenReady,
                    autoTransition = autoTransition,
                    fadeInMs = fadeInMs,
                    isLocalOrDownloaded = false,
                    resolvedQuality = null,
                    maxQualityCap = maxQualityCap
                )
                return@launch
            }

            roaming.prefetchOnPlay(item.songId)

            if (localRecord != null) {
                val artworkUri = localMusicApi.coverUriFor(android.net.Uri.parse(localRecord.mediaStoreUri))?.toString()
                    ?: item.coverUrl
                val mediaItem = item.toMediaItem(localRecord.mediaStoreUri, playbackQueue.playContext.value, artworkUri)
                pendingSkipFromIndex = null
                publishPlaybackSource(item, PlaybackSourceKind.LOCAL)
                playOnActiveOutput(
                    mediaItem = mediaItem,
                    rawUri = localRecord.mediaStoreUri,
                    item = item,
                    index = index,
                    startPosition = startPosition,
                    playWhenReady = playWhenReady,
                    autoTransition = autoTransition,
                    fadeInMs = fadeInMs,
                    isLocalOrDownloaded = true,
                    resolvedQuality = null,
                    maxQualityCap = maxQualityCap
                )
                return@launch
            }

            // 命中预取缓存时跳过网络请求，最大限度缩短切歌间隙
            if (prefetchedUrl != null && maxQualityCap == null) {
                val mediaItem = item.toMediaItem(prefetchedUrl, playbackQueue.playContext.value)
                setDeclaredQualityLevel(mediaItem.mediaId, prefetchedLevel)
                _playbackSource.value = prefetchedSource
                pendingSkipFromIndex = null
                playOnActiveOutput(
                    mediaItem = mediaItem,
                    rawUri = prefetchedUrl,
                    item = item,
                    index = index,
                    startPosition = startPosition,
                    playWhenReady = playWhenReady,
                    autoTransition = autoTransition,
                    fadeInMs = fadeInMs,
                    isLocalOrDownloaded = false,
                    resolvedQuality = UnifiedAudioQuality.fromCode(prefetchedLevel, MusicPlatform.NETEASE),
                    maxQualityCap = maxQualityCap
                )
                return@launch
            }

            // 弱网下取播放地址可能耗时很久，界面已切到新歌，旧歌不能继续出声
            if (playWhenReady && !autoTransition && _currentTrack.value?.mediaId?.toLongOrNull() != item.songId) {
                pauseOutgoingWhilePending()
            }

            val qualityOverride = if (maxQualityCap != null) {
                val configuredCode = if (isWifiConnected()) {
                    settingsPreferences.wifiQuality.first()
                } else {
                    settingsPreferences.mobileQuality.first()
                }
                val configured = UnifiedAudioQuality.fromNeteaseCode(configuredCode) ?: UnifiedAudioQuality.EXHIGH
                DlnaPlaybackPolicy.applyQualityCap(configured, maxQualityCap).neteaseCode
            } else {
                null
            }

            repository.getSongPlaybackInfo(
                songId = item.songId,
                qualityOverride = qualityOverride,
                expectedDurationMs = item.durationMs
            ).collect { result ->
                result.onSuccess { info ->
                    val mediaItem = item.toMediaItem(info.url, playbackQueue.playContext.value)
                    setDeclaredQualityLevel(mediaItem.mediaId, info.level)
                    rememberNeteaseGain(item.songId, info)
                    _playbackSource.value = playbackSourceOf(item, info)
                    pendingSkipFromIndex = null
                    if (info.trialFallback && playWhenReady) {
                        Toast.makeText(context, AppI18n.current.player.core.fallbackFailedTrialOnlyToast, Toast.LENGTH_SHORT).show()
                    }
                    playOnActiveOutput(
                        mediaItem = mediaItem,
                        rawUri = info.url,
                        item = item,
                        index = index,
                        startPosition = startPosition,
                        playWhenReady = playWhenReady,
                        autoTransition = autoTransition,
                        fadeInMs = fadeInMs,
                        isLocalOrDownloaded = false,
                        resolvedQuality = UnifiedAudioQuality.fromCode(info.level, MusicPlatform.NETEASE),
                        maxQualityCap = maxQualityCap
                    )
                }.onFailure { throwable ->
                    AppLogger.w(TAG, "获取播放URL失败 songId=${item.songId} index=$index networkRetryAttempt=$networkRetryAttempt", throwable)
                    if (throwable is AppError.NetworkError) {
                        handleNetworkFailure(index, startPosition, networkRetryAttempt, playWhenReady, autoTransition)
                    } else {
                        skipToNextOnError(index)
                    }
                }
            }
        }
    }

    private suspend fun playOnActiveOutput(
        mediaItem: MediaItem,
        rawUri: String,
        item: QueueItem,
        index: Int,
        startPosition: Long,
        playWhenReady: Boolean,
        autoTransition: Boolean,
        fadeInMs: Long,
        isLocalOrDownloaded: Boolean,
        resolvedQuality: UnifiedAudioQuality?,
        maxQualityCap: UnifiedAudioQuality?
    ) {
        val dlnaSession = activeDlnaSession()
        if (dlnaSession == null) {
            controllerHolder.playItem(
                mediaItem.withPlaybackExtras(autoTransition, startPosition, fadeInMs),
                playbackQueue.playMode.value,
                startPosition,
                playWhenReady
            )
            return
        }

        controllerHolder.stopAndClear()
        MelodiaPlaybackService.stopPendingForeground(context)
        setCurrentTrack(mediaItem)
        progress.resetTo(startPosition, preserveDuration = startPosition > 0L)
        reportStartPlay(mediaItem)

        val track = DlnaCastTrack(
            id = item.songId.toString(),
            source = DlnaPlaybackPolicy.mediaSourceForUri(rawUri),
            mimeType = null,
            title = item.title,
            artist = item.artist,
            album = item.external?.albumName.orEmpty(),
            coverUrl = mediaItem.mediaMetadata.artworkUri?.toString()?.takeIf { it.startsWith("http", ignoreCase = true) },
            durationMs = progress.duration.value.takeIf { it > 0L }
        )
        when (val result = dlnaSession.load(track, startPositionMs = startPosition, playWhenReady = playWhenReady)) {
            is DlnaLoadResult.Success -> {
                consecutiveErrors = 0
                _playWhenReady.value = playWhenReady
                saveState()
            }
            is DlnaLoadResult.UnsupportedFormat -> {
                when (val action = DlnaPlaybackPolicy.onUnsupportedFormat(
                    isLocalOrDownloaded = isLocalOrDownloaded,
                    currentCap = maxQualityCap,
                    resolvedQuality = resolvedQuality,
                    mimeType = result.mimeType
                )) {
                    is DlnaPlaybackPolicy.UnsupportedFormatAction.Downgrade -> {
                        com.lin0721.linmusic.core.ui.components.ToastManager.showToast(action.toastMessage)
                        fetchUrlAndPlay(
                            index = index,
                            startPosition = startPosition,
                            playWhenReady = playWhenReady,
                            autoTransition = autoTransition,
                            maxQualityCap = action.nextQuality
                        )
                    }
                    is DlnaPlaybackPolicy.UnsupportedFormatAction.Skip -> {
                        com.lin0721.linmusic.core.ui.components.ToastManager.showToast(action.toastMessage)
                        skipToNextOnError(index, action.toastMessage)
                    }
                }
            }
            is DlnaLoadResult.Failed -> {
                val msg = result.reason.ifBlank { AppI18n.current.connectivity.dlnaCastLoadFailed }
                skipToNextOnError(index, msg)
            }
        }
    }

    private fun registerAudioDeviceCallback() {
        if (audioDeviceCallback != null) return
        val manager = audioManager ?: return
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                refreshOutputDeviceInQuality()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                refreshOutputDeviceInQuality()
            }
        }
        runCatching {
            manager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
            audioDeviceCallback = callback
        }
    }

    private fun currentOutputAudioInfo(): OutputAudioInfo? =
        resolveCurrentMediaOutputDeviceName(audioManager, _preferredOutputDeviceId.value)
            ?.let { OutputAudioInfo(deviceName = it) }

    private fun setDeclaredQualityLevel(mediaId: String, level: String?) {
        declaredQualityLevel = mediaId to level
        val existingStream = _playbackQuality.value?.takeIf { it.mediaId == mediaId }?.stream
        publishPlaybackQuality(mediaId, level, existingStream)
    }

    private fun refreshPlaybackQuality(
        mediaItem: MediaItem? = _currentTrack.value,
        tracks: Tracks = controllerHolder.currentTracks
    ) {
        val mediaId = mediaItem?.mediaId ?: run {
            _playbackQuality.value = null
            return
        }
        val declaredLevel = declaredQualityLevel?.takeIf { it.first == mediaId }?.second
        val stream = extractStreamAudioInfo(tracks)
        publishPlaybackQuality(mediaId, declaredLevel, stream)
    }

    private fun publishPlaybackQuality(
        mediaId: String,
        declaredLevel: String?,
        stream: StreamAudioInfo?
    ) {
        if (declaredLevel == null && stream == null) {
            _playbackQuality.value = null
            return
        }
        _playbackQuality.value = PlaybackQuality(
            mediaId = mediaId,
            declaredLevel = declaredLevel,
            stream = stream,
            output = currentOutputAudioInfo()
        )
    }

    private fun refreshOutputDeviceInQuality() {
        val current = _playbackQuality.value ?: return
        _playbackQuality.value = current.copy(output = currentOutputAudioInfo())
    }

    private fun restorePlaybackQualityOnPendingCancel() {
        val realMediaId = _currentTrack.value?.mediaId ?: return
        declaredQualityLevel = previousDeclaredQualityLevel?.takeIf { it.first == realMediaId }
        _playbackSource.value = previousPlaybackSource?.takeIf { it.mediaId == realMediaId }
        refreshPlaybackQuality(_currentTrack.value, controllerHolder.currentTracks)
    }

    @OptIn(UnstableApi::class)
    private suspend fun findOfflineCacheKey(songId: Long): String? {
        val maxSize = settingsPreferences.audioCacheMaxSize.first()
        return withContext(Dispatchers.IO) {
            AudioCacheManager.findCompleteKeys(context, maxSize, setOf(songId))[songId]
        }
    }

    // 队列中离线可播放的歌曲：本地音频、已下载、播放缓存已完整
    @OptIn(UnstableApi::class)
    private suspend fun offlinePlayableSongIds(): Set<Long> {
        val items = playbackQueue.original
        val playable = items.filter { it.localUri != null }.mapTo(HashSet()) { it.songId }
        val remaining = items.mapTo(HashSet()) { it.songId } - playable
        playable += downloadPreferences.findVerifiedRecords(remaining).map { it.songId }
        val maxSize = settingsPreferences.audioCacheMaxSize.first()
        playable += withContext(Dispatchers.IO) {
            AudioCacheManager.findCompleteKeys(context, maxSize, remaining - playable).keys
        }
        return playable
    }

    // 目标歌曲离线不可播放：沿切歌方向找下一首可播放的；整队都没有则保持现状并提示
    private suspend fun skipUnplayableOffline(failedIndex: Int, fromIndex: Int, playWhenReady: Boolean, autoTransition: Boolean) {
        val size = playbackQueue.size
        val playable = offlinePlayableSongIds()
        val backward = failedIndex < fromIndex
        var candidate = failedIndex
        repeat(size - 1) {
            candidate = if (backward) (candidate - 1 + size) % size else playbackQueue.nextIndexFrom(candidate)
            val item = playbackQueue.itemAt(candidate) ?: return@repeat
            if (item.songId in playable) {
                fetchUrlAndPlay(candidate, playWhenReady = playWhenReady, autoTransition = autoTransition)
                return
            }
        }
        pendingStartPosition = 0L
        restorePlaybackQualityOnPendingCancel()
        MelodiaPlaybackService.stopPendingForeground(context)
        Toast.makeText(context, AppI18n.current.player.core.offlineNoCachedSongsToast, Toast.LENGTH_SHORT).show()
    }

    private fun pauseOutgoingWhilePending() {
        if (!controllerHolder.playWhenReady) return
        pausedForPendingPlay = true
        controllerHolder.pause()
    }

    // 滑动切歌手势专用：目标歌曲的播放地址还没请求回来、还没真正调用播放前可以整个撤销，
    // 旧歌曲回到撤销前的播放状态；已经来不及（播放已经切过去）就返回 false
    override fun cancelPendingSkip(): Boolean {
        val fromIndex = pendingSkipFromIndex ?: return false
        activePlayJob?.cancel()
        pendingSkipFromIndex = null
        playbackQueue.setCurrentIndex(fromIndex)
        saveQueueState()
        clearPendingTrack(restorePlayWhenReady = true)
        restorePlaybackQualityOnPendingCancel()
        if (pausedForPendingPlay) {
            pausedForPendingPlay = false
            controllerHolder.play()
        } else if (!_isPlaying.value) {
            MelodiaPlaybackService.stopPendingForeground(context)
        }
        // resetTo() 已经把进度条乐观置零/清空时长，撤销后按播放器的真实位置纠正回来
        progress.setPosition(controllerHolder.currentPosition)
        progress.updateDurationFromController()
        return true
    }

    private fun isWifiConnected(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)

    // 播放进度达标时触发边听边存
    private fun maybeCheckStreamCacheProgress(songId: Long, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0L || positionMs * 5 < durationMs * 4) return
        if (streamCacheTriggeredSongIds.contains(songId)) return
        val currentItem = playbackQueue.currentItem() ?: return
        if (currentItem.songId != songId || currentItem.localUri != null) return
        maybeTriggerStreamCache(currentItem)
    }

    private fun maybeTriggerStreamCache(item: QueueItem) {
        if (item.songId <= 0L || item.localUri != null) return
        if (!streamCacheTriggeredSongIds.add(item.songId)) return
        scope.launch(Dispatchers.IO) {
            val enabled = settingsPreferences.streamCacheEnabled.first()
            if (!enabled) {
                streamCacheTriggeredSongIds.remove(item.songId)
                return@launch
            }
            val isDownloaded = downloadPreferences.findVerifiedRecord(item.songId) != null
            if (isDownloaded) return@launch

            val quality = if (isWifiConnected()) {
                settingsPreferences.wifiQuality.first()
            } else {
                settingsPreferences.mobileQuality.first()
            }

            // 队列项不含专辑信息，入队前补查详情；失败则按无专辑保存
            val detail = repository.getSongDetail(item.songId).first().getOrNull()
            val trackInfo = DownloadTrackInfo(
                songId = item.songId,
                songName = item.title,
                artistName = item.artist,
                albumName = detail?.al?.name.orEmpty(),
                coverUrl = detail?.al?.picUrl?.takeIf { it.isNotBlank() } ?: item.coverUrl,
                albumYear = yearFromEpochMillis(detail?.publishTime ?: 0L)
            )
            songDownloadManager.enqueueStreamCache(trackInfo, quality)
        }
    }

    // 临近播完时提前预取下一首链接，供 playNextOnEnded 命中缓存零等待衔接
    private fun maybePrefetchNextTrackUrl(remainingMs: Long) {
        if (remainingMs > CrossfadePolicy.prefetchWindowMs(crossfadeEnabled)) return
        if (playbackQueue.playMode.value == PlayMode.SINGLE_LOOP) return
        val nextItem = playbackQueue.nextItemByMode() ?: return
        if (nextItem.localUri != null) return
        if (prefetchTriggeredForSongId == nextItem.songId) return
        prefetchTriggeredForSongId = nextItem.songId

        prefetchJob?.cancel()
        prefetchJob = scope.launch {
            if (nextItem.effectivePlatform == MusicPlatform.KUGOU && platformPlaybackRouter != null) {
                if (localRecordOf(nextItem) != null) return@launch
                val qualityCode = if (isWifiConnected()) {
                    settingsPreferences.wifiQuality.first()
                } else {
                    settingsPreferences.mobileQuality.first()
                }
                val preferredQuality = UnifiedAudioQuality.fromNeteaseCode(qualityCode) ?: UnifiedAudioQuality.EXHIGH
                val officialInfo = platformPlaybackRouter.resolvePlayback(
                    nextItem.effectiveTrackId,
                    preferredQuality,
                    buildPlaybackTrackMeta(nextItem)
                ).getOrNull()
                if (officialInfo != null && officialInfo.url.isNotBlank() && !officialInfo.isFreeTrial) {
                    prefetchedNextUrl = PrefetchedUrl(
                        nextItem.songId, officialInfo.url, officialInfo.level,
                        PlaybackSourceInfo(nextItem.songId.toString(), PlaybackSourceKind.OFFICIAL, nextItem.effectivePlatform)
                    )
                    rememberTrackGain(nextItem.effectiveTrackId, officialInfo)
                    return@launch
                }
                nextItem.external?.let { externalResolver.resolve(it) }?.let {
                    prefetchedNextUrl = PrefetchedUrl(
                        nextItem.songId, it,
                        source = PlaybackSourceInfo(nextItem.songId.toString(), PlaybackSourceKind.COMMUNITY, nextItem.effectivePlatform)
                    )
                }
                return@launch
            }
            val external = nextItem.external
            if (external != null) {
                externalResolver.resolve(external)?.let {
                    prefetchedNextUrl = PrefetchedUrl(
                        nextItem.songId, it,
                        source = PlaybackSourceInfo(nextItem.songId.toString(), PlaybackSourceKind.COMMUNITY, nextItem.effectivePlatform)
                    )
                }
                return@launch
            }
            // 下一首已下载时跳过网络预取
            if (localRecordOf(nextItem) != null) return@launch
            repository.getSongPlaybackInfo(
                songId = nextItem.songId,
                qualityOverride = null,
                expectedDurationMs = nextItem.durationMs
            ).collect { result ->
                result.onSuccess { info ->
                    // 退回试听的结果不缓存，真正切歌时重新取链并提示
                    if (info.trialFallback) return@onSuccess
                    prefetchedNextUrl = PrefetchedUrl(
                        nextItem.songId, info.url, info.level,
                        PlaybackSourceInfo(
                            nextItem.songId.toString(),
                            info.source ?: PlaybackSourceKind.OFFICIAL,
                            nextItem.effectivePlatform,
                            info.sourceName
                        )
                    )
                    rememberNeteaseGain(nextItem.songId, info)
                }
            }
        }
    }

    private fun flushCurrentPodcastProgress(markFinished: Boolean = false) {
        if (playbackQueue.playContext.value != PlaybackController.CONTEXT_PODCAST) return
        if (!markFinished && !isCurrentTrackLoaded() && !isDlnaCasting) return
        val currentItem = playbackQueue.currentItem() ?: return
        val loadedSongId = _currentTrack.value?.mediaId?.toLongOrNull()
        if (!isDlnaCasting && loadedSongId != null && loadedSongId != currentItem.songId) return
        val pos = if (isDlnaCasting) {
            progress.currentPosition.value
        } else {
            controllerHolder.currentPositionOrNull ?: progress.currentPosition.value
        }
        val dur = (if (isDlnaCasting) {
            progress.duration.value
        } else {
            controllerHolder.duration.takeIf { it > 0L } ?: progress.duration.value
        }).coerceAtLeast(currentItem.durationMs)
        val entry = buildPodcastFlushEntry(
            songId = currentItem.songId,
            title = currentItem.title,
            subtitle = currentItem.artist,
            coverUrl = currentItem.coverUrl,
            radioId = currentItem.radioId,
            positionMs = pos,
            durationMs = dur,
            nowMs = System.currentTimeMillis(),
            markFinished = markFinished
        ) ?: return
        podcastProgressMap = podcastProgressMap + (entry.songId to entry)
        val prefs = podcastProgressPreferences ?: return
        scope.launch {
            try {
                prefs.upsert(entry)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "播客进度立即落盘失败 songId=${entry.songId}", e)
            }
        }
    }

    private fun podcastStartPositionFor(
        index: Int,
        explicitStartPositionMs: Long = 0L,
        playContext: String? = playbackQueue.playContext.value
    ): Long {
        val item = playbackQueue.itemAt(index) ?: return 0L
        return resolvePodcastResumePosition(item.songId, playContext, explicitStartPositionMs, podcastProgressMap)
    }

    // 歌曲自然播完时自动切下一首，优先使用预取缓存实现无缝衔接
    private fun playNextOnEnded() {
        if (playbackQueue.isEmpty) return
        flushCurrentPodcastProgress(markFinished = true)
        consecutiveErrors = 0
        val nextIndex = playbackQueue.nextIndex()
        val nextItem = playbackQueue.itemAt(nextIndex)
        val cached = prefetchedNextUrl?.takeIf { it.songId == nextItem?.songId }
        prefetchedNextUrl = null
        fetchUrlAndPlay(
            nextIndex,
            startPosition = podcastStartPositionFor(nextIndex),
            prefetchedUrl = cached?.url,
            prefetchedLevel = cached?.level,
            prefetchedSource = cached?.source,
            autoTransition = true
        )
    }

    // 智能过渡开启时，临近结尾分析当前歌的有效结尾与下一首的有效开头，在"有效结尾 - 淡化时长"处精确触发自动切歌；
    // 仅 Wi-Fi 下预分析，否则按歌曲时长倒推
    private fun maybeScheduleAutoCrossfade(songId: Long, remainingMs: Long, durationMs: Long) {
        if (!canAutoCrossfade()) return
        if (autoCrossfadeScheduledSongId == songId || autoCrossfadeTriggeredSongId == songId) return
        if (remainingMs > CrossfadePolicy.ANALYSIS_WINDOW_MS) return
        autoCrossfadeScheduledSongId = songId
        autoCrossfadeJob?.cancel()
        autoCrossfadeJob = scope.launch {
            val analyze = smartCrossfadeEnabled && isWifiConnected()
            val sourceUri = requestedSource?.takeIf { it.first == songId }?.second
            // 尾部与下一首开头并行分析
            val endDeferred = async {
                if (analyze && sourceUri != null) edgeAnalyzer.effectiveEndMs(songId.toString(), sourceUri, durationMs) else null
            }
            val startDeferred = async { if (analyze) analyzeNextTrackStart() else null }
            val effectiveEndMs = endDeferred.await()?.coerceAtMost(durationMs) ?: durationMs
            val nextStart = startDeferred.await()
            val fadeMs = CrossfadePolicy.autoFadeMs(crossfadeDurationMs, effectiveEndMs)
            if (fadeMs <= 0L) return@launch
            val triggerMs = CrossfadePolicy.triggerPositionMs(effectiveEndMs, fadeMs)
            AppLogger.i(TAG, "自动交叉淡化已排期 songId=$songId end=$effectiveEndMs/$durationMs fadeMs=$fadeMs nextStart=$nextStart")

            // 按真实位置分段等待，拖动进度、暂停后自动顺延；越过有效结尾则交给 ENDED 兜底
            while (true) {
                if (!canAutoCrossfade() || _currentTrack.value?.mediaId?.toLongOrNull() != songId) return@launch
                val positionMs = controllerHolder.currentPosition
                if (positionMs >= effectiveEndMs) return@launch
                if (!_isPlaying.value) {
                    delay(500L)
                    continue
                }
                val waitMs = triggerMs - positionMs
                if (waitMs <= 0L) break
                delay(waitMs.coerceAtMost(1000L))
            }

            autoCrossfadeTriggeredSongId = songId
            pendingAutoFadeMs = effectiveEndMs - controllerHolder.currentPosition
            AppLogger.i(TAG, "触发自动交叉淡化 songId=$songId fadeMs=$pendingAutoFadeMs")
            playNextOnEnded()
        }
    }

    // 已下载记录；没有时查本地扫描索引补登记，不联网
    private suspend fun localRecordOf(item: QueueItem): DownloadRecord? {
        downloadPreferences.findVerifiedRecord(item.effectiveTrackId)?.let { return it }
        if (item.songId <= 0 || item.radioId != 0L || item.external != null) return null
        val target = RecognitionTarget(item.songId, item.title, listOf(item.artist))
        return downloadRecognizer.recognizeSingle(target)
    }

    private fun canAutoCrossfade(): Boolean =
        !isDlnaCasting && crossfadeEnabled && playbackQueue.playMode.value != PlayMode.SINGLE_LOOP && playbackQueue.size > 1

    // 下一首的可解码音频：本地 > 已下载 > 预取到的在线链接
    private suspend fun nextTrackSourceUri(nextItem: QueueItem): String? =
        nextItem.localUri
            ?: localRecordOf(nextItem)?.mediaStoreUri
            ?: run {
                prefetchJob?.join()
                prefetchedNextUrl?.takeIf { it.songId == nextItem.songId }?.url
            }

    private suspend fun analyzeNextTrackStart(): Long? {
        val nextItem = playbackQueue.nextItemByMode() ?: return null
        val uri = nextTrackSourceUri(nextItem) ?: return null
        val startMs = edgeAnalyzer.effectiveStartMs(nextItem.songId.toString(), uri) ?: return null
        pendingStartOffset = nextItem.songId to startMs
        return startMs
    }

    // 写入交叉淡化参数、启动淡入参数与曲目增益，供服务侧切歌或起播时使用
    private suspend fun MediaItem.withPlaybackExtras(
        autoTransition: Boolean,
        startPosition: Long,
        fadeInMs: Long = 0L
    ): MediaItem {
        val songId = mediaId.toLongOrNull()
        val uri = localConfiguration?.uri?.toString()
        if (songId != null && uri != null) requestedSource = songId to uri
        val fadeMs = CrossfadePolicy.fadeMsFor(
            autoTransition = autoTransition,
            enabled = crossfadeEnabled,
            isPlaying = _isPlaying.value,
            startPositionMs = startPosition,
            autoFadeMs = pendingAutoFadeMs
        )
        val startupFadeInMs = if (!autoTransition && fadeMs <= 0L) fadeInMs.coerceAtLeast(0L) else 0L
        val gainDb = if (songId != null && uri != null) startGainDb(songId, uri) else null
        if (songId != null && gainDb != null) {
            appliedGainSongId = songId
            appliedGainDb = gainDb
        }
        if (fadeMs <= 0L && startupFadeInMs <= 0L && gainDb == null) return this
        val startOffsetMs = pendingStartOffset?.takeIf { it.first == songId }?.second ?: 0L
        val extras = Bundle(mediaMetadata.extras ?: Bundle()).apply {
            if (fadeMs > 0L) putLong(CrossfadePolicy.EXTRA_CROSSFADE_MS, fadeMs)
            if (fadeMs > 0L && startOffsetMs > 0L) putLong(CrossfadePolicy.EXTRA_CROSSFADE_START_MS, startOffsetMs)
            if (startupFadeInMs > 0L) putLong(CrossfadePolicy.EXTRA_FADE_IN_MS, startupFadeInMs)
            if (gainDb != null) putDouble(LoudnessPolicy.EXTRA_TRACK_GAIN_DB, gainDb)
        }
        return buildUpon()
            .setMediaMetadata(mediaMetadata.buildUpon().setExtras(extras).build())
            .build()
    }

    private fun queueItemFor(songId: Long): QueueItem? =
        playbackQueue.currentItem()?.takeIf { it.songId == songId }
            ?: playbackQueue.items.value.firstOrNull { it.songId == songId }

    private fun effectiveTrackIdFor(songId: Long): TrackId =
        queueItemFor(songId)?.effectiveTrackId
            ?: if (songId >= 0L) TrackId.netease(songId) else TrackId(MusicPlatform.NETEASE, songId.toString())

    private fun buildPlaybackTrackMeta(item: QueueItem, source: PlaySource? = playbackQueue.playSource.value): PlaybackTrackMeta {
        val ext = item.external
        val effectiveKugouMeta = item.kugouMeta ?: if (item.effectivePlatform == MusicPlatform.KUGOU) {
            val hash = ext?.hash?.trim()?.takeIf { it.isNotEmpty() } ?: item.effectiveTrackId.rawId
            KugouTrackMeta(
                hash = hash,
                albumId = ext?.albumId?.takeIf { it.isNotBlank() }
            )
        } else null
        return PlaybackTrackMeta(
            title = item.title,
            artists = item.artist,
            albumName = ext?.albumName.orEmpty(),
            durationMs = ext?.durationMs ?: 0L,
            kugouMeta = effectiveKugouMeta,
            playSource = source
        )
    }

    private suspend fun rememberTrackGain(trackId: TrackId, info: SongPlaybackInfo) {
        if (!loudnessEnabled) return
        info.loudness?.let { loudnessMeter.remember(trackId, it, LoudnessSource.NETEASE) }
    }

    // 网易/平台返回的有效响度优先于自测，覆盖已缓存的值
    private suspend fun rememberNeteaseGain(songId: Long, info: SongPlaybackInfo) {
        rememberTrackGain(effectiveTrackIdFor(songId), info)
    }

    private fun isRemoteUri(uri: String): Boolean = uri.startsWith("http")

    // 缓存（含网易/酷狗值）优先，本地文件再读标签；音量平衡关闭时为 null
    private suspend fun knownGainDb(songId: Long, uri: String, trackId: TrackId = effectiveTrackIdFor(songId)): Double? {
        if (!loudnessEnabled) return null
        loudnessMeter.cachedGainDb(trackId)?.let { return it }
        if (isRemoteUri(uri)) return null
        val tagged = replayGainReader.trackLoudness(uri) ?: return null
        loudnessMeter.remember(trackId, tagged, LoudnessSource.TAG)
        return LoudnessPolicy.gainDb(tagged)
    }

    // 离线缓存的占位地址无法直接解码
    private fun canMeasure(uri: String): Boolean = !uri.startsWith(OFFLINE_PLACEHOLDER_URI_PREFIX)

    // 已知值优先，否则起播前限时测量；超时用兜底值，结果迟到再平滑修正
    private suspend fun startGainDb(songId: Long, uri: String): Double? {
        if (!loudnessEnabled) return null
        val trackId = effectiveTrackIdFor(songId)
        knownGainDb(songId, uri, trackId)?.let { return it }
        if (!canMeasure(uri)) return LoudnessPolicy.FALLBACK_GAIN_DB
        return loudnessMeter.measureBeforeStart(
            trackId = trackId,
            uri = uri,
            fullTrack = !isRemoteUri(uri),
            onDelayedResult = { gainDb -> scope.launch { applyGainToPlayer(songId, gainDb) } }
        ) ?: LoudnessPolicy.FALLBACK_GAIN_DB
    }

    // songId 为 -1 表示无条件复位
    private fun applyGainToPlayer(songId: Long, gainDb: Double) {
        if (songId != -1L) {
            if (!loudnessEnabled || _currentTrack.value?.mediaId?.toLongOrNull() != songId) return
        }
        appliedGainSongId = songId
        appliedGainDb = gainDb
        controllerHolder.setTrackGainDb(gainDb)
    }

    // 缓存值与已下发值不一致时修正，没有缓存则补测
    private fun maybeMeasureCurrentLoudness(songId: Long) {
        if (!loudnessEnabled || loudnessSyncedSongId == songId) return
        val uri = requestedSource?.takeIf { it.first == songId }?.second ?: return
        loudnessSyncedSongId = songId
        val trackId = effectiveTrackIdFor(songId)
        scope.launch {
            val gainDb = knownGainDb(songId, uri, trackId)
                ?: (if (canMeasure(uri)) loudnessMeter.measure(trackId, uri, fullTrack = !isRemoteUri(uri)) else null)
                ?: return@launch
            val unchanged = appliedGainSongId == songId && abs(appliedGainDb - gainDb) < GAIN_SYNC_EPSILON_DB
            if (!unchanged) applyGainToPlayer(songId, gainDb)
        }
    }

    // 临近结尾时预测下一首，切过去时直接带上增益
    private fun maybePremeasureNextLoudness(remainingMs: Long) {
        if (!loudnessEnabled || remainingMs > CrossfadePolicy.prefetchWindowMs(crossfadeEnabled)) return
        val nextItem = playbackQueue.nextItemByMode() ?: return
        if (loudnessPremeasuredSongId == nextItem.songId) return
        loudnessPremeasuredSongId = nextItem.songId
        scope.launch {
            val uri = nextTrackSourceUri(nextItem) ?: return@launch
            val trackId = nextItem.effectiveTrackId
            if (knownGainDb(nextItem.songId, uri, trackId) != null || !canMeasure(uri)) return@launch
            loudnessMeter.measure(trackId, uri, fullTrack = !isRemoteUri(uri))
        }
    }

    // 从当前曲往后串行预测本地与已下载歌曲
    private fun scheduleQueueLoudness() {
        loudnessMeter.cancelAll()
        if (!loudnessEnabled) return
        val items = playbackQueue.items.value
        if (items.isEmpty()) return
        val start = playbackQueue.currentIndex.value.coerceIn(0, items.lastIndex)
        val ordered = items.drop(start) + items.take(start)
        scope.launch {
            val requests = ArrayList<LoudnessMeasureRequest>()
            for (item in ordered) {
                val uri = item.localUri ?: localRecordOf(item)?.mediaStoreUri ?: continue
                if (!canMeasure(uri)) continue
                requests += LoudnessMeasureRequest(item.songId, uri, fullTrack = true, trackId = item.effectiveTrackId)
            }
            if (loudnessEnabled) loudnessMeter.enqueue(requests)
        }
    }

    // 网络类失败原地重试同一首（退避延迟），重试耗尽后不放弃，转为等待网络恢复自动续播
    private fun handleNetworkFailure(index: Int, startPosition: Long, attempt: Int, playWhenReady: Boolean, autoTransition: Boolean) {
        if (attempt < NETWORK_RETRY_DELAYS_MS.size) {
            val delayMs = NETWORK_RETRY_DELAYS_MS[attempt]
            activePlayJob = scope.launch {
                delay(delayMs)
                fetchUrlAndPlay(index, startPosition, attempt + 1, playWhenReady = playWhenReady, autoTransition = autoTransition)
            }
            return
        }

        val songId = playbackQueue.itemAt(index)?.songId
        AppLogger.e(TAG, "网络异常重试 $attempt 次后仍失败，等待网络恢复后自动续播 songId=$songId index=$index")
        networkGuard.awaitNetworkRecovery {
            fetchUrlAndPlay(index, startPosition, playWhenReady = playWhenReady)
        }
    }

    private fun setCurrentTrack(item: MediaItem?) {
        val normalized = item?.let(::restoreCanonicalTrackMetadata)
        _currentTrack.value = normalized
        pendingTrack.onRealTrack(normalized)
        publishDisplayTrack()
    }

    // 蓝牙歌词开启时会话层会把 MediaMetadata.title 改成当前歌词行；回写内部曲目状态前还原真实歌名，避免应用内歌名跟着变成歌词
    private fun restoreCanonicalTrackMetadata(item: MediaItem): MediaItem {
        val songId = item.mediaId.toLongOrNull()
        val queueTitle = if (songId != null) {
            (playbackQueue.currentItem()?.takeIf { it.songId == songId }
                ?: playbackQueue.items.value.firstOrNull { it.songId == songId })
                ?.title?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val canonicalTitle = pendingTrack.pending?.takeIf { it.mediaId == item.mediaId }?.mediaMetadata?.title
            ?: queueTitle
            ?: return item
        if (item.mediaMetadata.title?.toString() == canonicalTitle.toString()) return item
        val restoredMeta = item.mediaMetadata.buildUpon()
            .setTitle(canonicalTitle)
            .build()
        return item.buildUpon()
            .setMediaMetadata(restoredMeta)
            .build()
    }

    private fun publishDisplayTrack() {
        val item = pendingTrack.display(_currentTrack.value)
        _displayTrack.value = item
        _nowPlaying.value = item?.let {
            NowPlaying(
                mediaId = it.mediaId,
                title = it.mediaMetadata.title?.toString().orEmpty(),
                artist = it.mediaMetadata.artist?.toString().orEmpty(),
                artworkUri = it.mediaMetadata.artworkUri?.toString()
            )
        }
    }

    // 点击播放后立即显示目标曲目并置播放意图，不等播放地址返回
    private fun showPendingTrack(item: QueueItem) {
        val pending = item.toPendingMediaItem(playbackQueue.playContext.value)
        if (!pendingTrack.show(pending, _currentTrack.value, _playWhenReady.value)) return
        _playWhenReady.value = true
        publishDisplayTrack()
    }

    // 失败或撤销时退回真实曲目；restorePlayWhenReady 为真时同时还原播放意图
    private fun clearPendingTrack(restorePlayWhenReady: Boolean) {
        val restore = pendingTrack.clear() ?: return
        if (restorePlayWhenReady) _playWhenReady.value = restore
        publishDisplayTrack()
    }

    // 服务随时可能被系统回收，单例资源与在途任务要留给后续重连
    fun onServiceDestroyed() {
        reportPlayedTrack()
        // 已结算的时长不能在下次切歌时重复上报
        resetTrackTiming(startPlaying = false)
        saveState()
    }

    // 仅用于用户主动关闭应用
    fun release() {
        reportPlayedTrack()
        resetTrackTiming(startPlaying = false)
        networkGuard.unregister()
        audioDeviceCallback?.let { callback ->
            runCatching { audioManager?.unregisterAudioDeviceCallback(callback) }
        }
        audioDeviceCallback = null
        sleepTimer.cancel()
        activePlayJob?.cancel()
        prefetchJob?.cancel()
        bufferingStallJob?.cancel()
        roaming.cancel()
        personalFm.cancel()
    }

    // 当前曲目开始上报时的来源与队列项，切歌后补报时长要沿用它而不是新队列的来源
    private var reportingSource: PlaySource? = null
    private var reportingItem: QueueItem? = null

    // 歌曲一开始播放就立即打卡（进「最近播放」），跟切歌时补报的时长上报分开、各自独立失败互不影响
    // 酷狗曲目通过跨平台路由上报历史；其余负数 id 为外部换源或未匹配本地曲目，不上报网易打卡
    private fun reportStartPlay(mediaItem: MediaItem) {
        val songId = mediaItem.mediaId.toLongOrNull() ?: return
        val item = queueItemFor(songId)
        val source = playbackQueue.playSource.value
        reportingSource = source
        if (item?.effectivePlatform == MusicPlatform.KUGOU) {
            reportingItem = item
            scope.launch {
                platformPlaybackRouter?.reportPlayStart(item.effectiveTrackId, buildPlaybackTrackMeta(item, source))
                    ?.onFailure { AppLogger.w(TAG, "酷狗打卡上报 startplay 失败 trackId=${item.effectiveTrackId}", it) }
            }
            return
        }
        if (songId <= 0L) {
            reportingItem = null
            return
        }
        reportingItem = item
        scope.launch {
            repository.reportStartPlay(songId, source).collect { result ->
                result.onFailure { AppLogger.w(TAG, "打卡上报 startplay 失败 songId=$songId", it) }
            }
        }
    }

    // 切歌/退出播放时把刚播完的这首上报播放时长打卡（用挂钟时间差算出的播放时长）；听不满 5 秒的跳过不算
    private fun reportPlayedTrack() {
        val songId = _currentTrack.value?.mediaId?.toLongOrNull() ?: return
        val item = reportingItem ?: queueItemFor(songId)
        val isKugou = item?.effectivePlatform == MusicPlatform.KUGOU
        if (!isKugou && songId <= 0L) return
        val playedSeconds = currentTrackPlayedMs() / 1000
        if (playedSeconds < 5) {
            AppLogger.i(TAG, "打卡上报跳过（未满5秒）songId=$songId playedSeconds=$playedSeconds")
            reportingItem = null
            return
        }
        val source = reportingSource
        reportingItem = null
        if (isKugou && item != null) {
            AppLogger.i(TAG, "酷狗播放历史上传触发 trackId=${item.effectiveTrackId} playedSeconds=$playedSeconds")
            scope.launch {
                platformPlaybackRouter?.reportPlayEnd(item.effectiveTrackId, playedSeconds, buildPlaybackTrackMeta(item, source))
                    ?.onFailure { AppLogger.w(TAG, "酷狗播放历史上传失败 trackId=${item.effectiveTrackId}", it) }
            }
            return
        }
        AppLogger.i(TAG, "打卡上报触发 songId=$songId playedSeconds=$playedSeconds")
        scope.launch {
            repository.reportPlayEnd(songId, playedSeconds, source).collect { result ->
                result.onFailure { AppLogger.w(TAG, "打卡上报 play 失败 songId=$songId", it) }
            }
        }
    }

    // 当前曲目从开始播放到现在的挂钟时长，扣掉暂停期间（含正在暂停中的这一段）
    private fun currentTrackPlayedMs(): Long {
        val now = SystemClock.elapsedRealtime()
        val ongoingPauseMs = trackLastPauseElapsedMs?.let { now - it } ?: 0L
        return (now - trackStartElapsedMs - trackPausedAccumMs - ongoingPauseMs).coerceAtLeast(0L)
    }

    // 切换到新曲目/从持久化状态恢复播放进度时，重置计时基准
    private fun resetTrackTiming(startPlaying: Boolean = _isPlaying.value) {
        trackStartElapsedMs = SystemClock.elapsedRealtime()
        trackPausedAccumMs = 0L
        trackLastPauseElapsedMs = if (startPlaying) null else trackStartElapsedMs
    }

    private fun skipToNextOnError(
        failedIndex: Int,
        giveUpMessage: String = AppI18n.current.player.core.cannotGetSongUrlError
    ) {
        consecutiveErrors++
        if (consecutiveErrors >= 3 || playbackQueue.size <= 1) {
            AppLogger.e(TAG, "连续 $consecutiveErrors 次播放失败，放弃自动切歌 failedIndex=$failedIndex queueSize=${playbackQueue.size}")
            _playWhenReady.value = false
            pausedForPendingPlay = false
            clearPendingTrack(restorePlayWhenReady = false)
            restorePlaybackQualityOnPendingCancel()
            MelodiaPlaybackService.stopPendingForeground(context)
            scope.launch {
                Toast.makeText(context, giveUpMessage, Toast.LENGTH_SHORT).show()
            }
            return
        }
        fetchUrlAndPlay(playbackQueue.nextIndexFrom(failedIndex))
    }

    // 重新加载当前歌曲（用于切换音质时立即生效）
    override fun reloadCurrentTrack() {
        val index = playbackQueue.currentIndex.value
        if (index >= 0 && index < playbackQueue.size) {
            val currentPos = controllerHolder.currentPosition
            fetchUrlAndPlay(index, currentPos)
        }
    }

    // 关闭漫游并还原备份的队列数据
    override fun disableRoaming() {
        roaming.disable()
    }

    // 关闭心动模式并还原进入前备份的队列数据
    override fun disableIntelligence() {
        setIntelligencePreferred(false)
        if (playbackQueue.playContext.value != CONTEXT_INTELLIGENCE) return
        playbackQueue.exitSpecialContext()
        saveQueueState()
    }

    override fun setIntelligencePreferred(enabled: Boolean) {
        _intelligencePreferred.value = enabled
        scope.launch { playbackPreferences.saveIntelligencePreferred(enabled) }
    }

    override fun toggleIntelligence() {
        // 旧版本遗留的心动队列没有偏好记录，同样视为开启
        if (_intelligencePreferred.value || playbackQueue.playContext.value == CONTEXT_INTELLIGENCE) {
            setIntelligencePreferred(false)
            disableIntelligence()
            return
        }
        val seq = ++intelligenceRequestSeq
        scope.launch {
            val isLoggedIn = userPreferences?.userProfile?.first()?.uid != null
            if (!isLoggedIn) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, AppI18n.current.player.core.loginNeteaseFirstToast, Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            val currentItem = playbackQueue.currentItem()
            if (currentItem != null && currentItem.effectivePlatform != MusicPlatform.NETEASE) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, AppI18n.current.player.core.heartModeNeteaseOnlyToast, Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            setIntelligencePreferred(true)
            val source = playbackQueue.playSource.value
            // 手动开启不限歌单，以当前歌为种子立即进入；playlistId 传 0 由仓库取红心歌单
            if (currentItem != null) {
                val tracks = repository.getIntelligenceSongs(currentItem.songId, 0L).first().getOrNull()
                if (intelligenceRequestSeq != seq || playbackQueue.currentItem()?.songId != currentItem.songId) return@launch
                if (!tracks.isNullOrEmpty()) {
                    val intelligenceItems = listOf(currentItem) + tracks.map { track ->
                        QueueItem(
                            songId = track.id,
                            title = track.name,
                            artist = track.ar.joinToString("/") { it.name },
                            coverUrl = track.al.picUrl
                        )
                    }
                    playQueueInternal(intelligenceItems, 0, CONTEXT_INTELLIGENCE, source, 0L)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, AppI18n.current.player.core.heartModeEnabledToast, Toast.LENGTH_SHORT).show()
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, AppI18n.current.player.core.heartModeFetchFailedToast, Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, AppI18n.current.player.core.heartModeLikedOnlyToast, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun startPersonalFm(items: List<QueueItem>) {
        if (items.isEmpty()) return
        val inferred = if (items.first().effectivePlatform == MusicPlatform.KUGOU) {
            MusicPlatform.KUGOU
        } else {
            MusicPlatform.NETEASE
        }
        startPersonalFm(items, inferred)
    }

    override fun startPersonalFm(items: List<QueueItem>, platform: MusicPlatform) {
        if (items.isEmpty()) return
        personalFm.setPlatform(platform)
        playQueue(items, 0, playContext = PlaybackController.CONTEXT_PERSONAL_FM)
    }

    override fun disablePersonalFm() {
        personalFm.disable()
    }

    override fun trashCurrentFmSong() {
        if (!personalFm.isPersonalFm) return
        val playedSeconds = currentTrackPlayedMs() / 1000L
        personalFm.trashCurrent(playedSeconds) { nextIndex ->
            consecutiveErrors = 0
            fetchUrlAndPlay(nextIndex)
        }
    }

    override fun switchPersonalFmMode(mode: PersonalFmMode) {
        personalFm.switchMode(mode)
    }

    override fun switchPersonalFmPlatform(platform: MusicPlatform) {
        personalFm.switchPlatform(platform)
    }

    // 镜像 ExoPlayer 真实的 playWhenReady：覆盖手动置位覆盖不到的场景（音频焦点丢失、耳机拔出等系统触发的暂停）
    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (isDlnaCasting) return
        if (playWhenReady) pausedForPendingPlay = false else if (pausedForPendingPlay) return
        _playWhenReady.value = playWhenReady
    }

    // 状态切换前后各采样一次：切换前结算旧状态进度，切换后确立新状态时钟基准
    private fun updatePlaybackStateAndSyncClock(isPlaying: Boolean) {
        currentPositionNow()
        _isPlaying.value = isPlaying
        currentPositionNow()
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isDlnaCasting) return
        updatePlaybackStateAndSyncClock(isPlaying)
        if (isPlaying) {
            consecutiveErrors = 0
            streamErrorRecoverySongId = null
            trackLastPauseElapsedMs?.let { trackPausedAccumMs += SystemClock.elapsedRealtime() - it }
            trackLastPauseElapsedMs = null
        } else {
            saveState()
            trackLastPauseElapsedMs = SystemClock.elapsedRealtime()
        }
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int
    ) {
        if (reason == Player.DISCONTINUITY_REASON_SEEK ||
            reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT ||
            reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
            lyricRenderClock.reset(newPosition.positionMs, SystemClock.elapsedRealtime(), _isPlaying.value)
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (isDlnaCasting) return
        lyricRenderClock.reset(controllerHolder.currentPosition, SystemClock.elapsedRealtime(), _isPlaying.value)
        AppLogger.i(TAG, "切歌: songId=${mediaItem?.mediaId} reason=${transitionReasonName(reason)}")
        reportPlayedTrack()
        resetTrackTiming()
        // 同一首歌之后再次播放时仍需能触发自动淡化
        val newSongId = mediaItem?.mediaId?.toLongOrNull()
        if (newSongId != autoCrossfadeTriggeredSongId) {
            autoCrossfadeTriggeredSongId = -1L
            pendingAutoFadeMs = 0L
        }
        if (newSongId != autoCrossfadeScheduledSongId) {
            autoCrossfadeJob?.cancel()
            autoCrossfadeScheduledSongId = -1L
        }
        if (pendingStartOffset?.first != newSongId) pendingStartOffset = null
        setCurrentTrack(mediaItem)
        refreshPlaybackQuality(mediaItem, controllerHolder.currentTracks)
        playbackQueue.setPlayContext(mediaItem?.mediaMetadata?.extras?.getString("playContext"))
        if (mediaItem != null) {
            reportStartPlay(mediaItem)
            // 切歌过渡时：若存在断点续播位置则恢复断点，否则重置为 0
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
                if (pendingStartPosition > 0L) {
                    progress.setPosition(pendingStartPosition)
                    pendingStartPosition = 0L
                } else {
                    progress.setPosition(0L)
                }
            }
            progress.updateDurationFromController()
            saveState()
        }
    }

    override fun onTracksChanged(tracks: Tracks) {
        refreshPlaybackQuality(_currentTrack.value, tracks)
        checkUnplayableAudio(tracks)
    }

    // 系统解不了的音轨（如 ALAC）不会被选中，ExoPlayer 照常推进进度但没有声音且不报错，需主动按解码失败处理
    private fun checkUnplayableAudio(tracks: Tracks) {
        val mime = findUnplayableAudioMime(tracks) ?: return
        val mediaId = _currentTrack.value?.mediaId ?: return
        if (unplayableAudioHandledMediaId == mediaId) return
        unplayableAudioHandledMediaId = mediaId
        AppLogger.w(TAG, "音轨均不受支持，按解码失败处理 songId=$mediaId mime=$mime")
        handleDecodeFailure(PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED, mime, mediaId)
    }

    // 交叉淡化接管时状态始终为 READY，不会再触发 onPlaybackStateChanged，时长需随时间线补取
    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        progress.updateDurationFromController()
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (isDlnaCasting) return
        AppLogger.i(TAG, "播放状态变化: ${playbackStateName(playbackState)}")
        trackBufferingStall(playbackState)
        if (playbackState == Player.STATE_READY) {
            progress.updateDurationFromController()
            playbackQueue.nextItemByMode()?.let { coverPreloader.preload(it.coverUrl) }
        }
        // 单曲循环由 ExoPlayer REPEAT_MODE_ONE 处理，不会到达 STATE_ENDED
        if (playbackState == Player.STATE_ENDED && playbackQueue.playMode.value != PlayMode.SINGLE_LOOP) {
            val endedSongId = _currentTrack.value?.mediaId?.toLongOrNull()
            if (endedSongId != null && endedSongId == autoCrossfadeTriggeredSongId) {
                AppLogger.i(TAG, "已提前触发交叉淡化，忽略 ENDED songId=$endedSongId")
                return
            }
            playNextOnEnded()
        }
    }

    @OptIn(UnstableApi::class)
    override fun onPlayerError(error: PlaybackException) {
        super.onPlayerError(error)
        if (isDlnaCasting) return
        val currentMediaId = _currentTrack.value?.mediaId
        AppLogger.e(TAG, "播放器报错 errorCode=${error.errorCodeName} songId=$currentMediaId", error)
        if (tryRecoverStreamError(error)) return

        val failedMime = (error as? ExoPlaybackException)?.rendererFormat?.sampleMimeType
            ?: consumeRendererErrorMime(currentMediaId)
            ?: extractAudioMimeForError(controllerHolder.currentTracks)
        handleDecodeFailure(error.errorCode, failedMime, currentMediaId)
    }

    // 组件未装且格式可由 ffmpeg 解时暂停并弹窗引导下载，其余提示后跳下一首
    private fun handleDecodeFailure(errorCode: Int, failedMime: String?, currentMediaId: String?) {
        when (val action = classifyPlaybackErrorForFfmpeg(errorCode, failedMime, ffmpegComponentManager.isInstalled)) {
            is PlaybackErrorAction.PromptFfmpegInstall -> {
                AppLogger.i(TAG, "检测到可由 ffmpeg 解码的格式，提示安装组件 mime=${action.mimeType}")
                _playWhenReady.value = false
                _isPlaying.value = false
                pausedForPendingPlay = false
                pendingSkipFromIndex = null
                clearPendingTrack(restorePlayWhenReady = false)
                controllerHolder.pause()
                MelodiaPlaybackService.stopPendingForeground(context)
                _ffmpegInstallPrompt.value = FfmpegInstallPrompt(
                    failedIndex = playbackQueue.currentIndex.value,
                    errorCode = errorCode,
                    mediaId = currentMediaId.orEmpty(),
                    mimeType = action.mimeType,
                    codecLabel = action.codecLabel
                )
                if (ffmpegComponentManager.catalogInfo.value.remoteSizeBytes == null) {
                    scope.launch { ffmpegComponentManager.refreshCatalog() }
                }
                return
            }
            PlaybackErrorAction.Skip -> Unit
        }

        val failedUri = requestedSource?.takeIf { it.first.toString() == currentMediaId }?.second
        val unreachableMessage = thirdPartySourceUnreachableHost(errorCode, failedUri)
            ?.let(::formatSourceUnreachableMessage)
        scope.launch {
            val core = AppI18n.current.player.core
            val toast = unreachableMessage?.let { core.sourceUnreachableAutoSkippedToast(it) }
                ?: core.trackUnplayableAutoSkippedToast
            Toast.makeText(context, toast, Toast.LENGTH_SHORT).show()
        }
        skipToNextOnError(playbackQueue.currentIndex.value, unreachableMessage ?: playerErrorMessage(errorCode))
    }

    // 组件安装完成后原地重播当前失败曲目，FfmpegLibrary.isAvailable() 动态生效
    fun replayAfterFfmpegInstall() {
        val prompt = _ffmpegInstallPrompt.value
        _ffmpegInstallPrompt.value = null
        ffmpegComponentManager.restoreLocalStateIfIdle()
        consecutiveErrors = 0
        val targetIndex = prompt?.failedIndex
            ?.takeIf { it in 0 until playbackQueue.size }
            ?: playbackQueue.currentIndex.value
        if (targetIndex in 0 until playbackQueue.size) {
            fetchUrlAndPlay(targetIndex, startPosition = 0L, playWhenReady = true)
        }
    }

    // 用户取消安装弹窗后恢复原有跳过/报错逻辑
    fun dismissFfmpegInstallPromptAndSkip() {
        val prompt = _ffmpegInstallPrompt.value ?: return
        _ffmpegInstallPrompt.value = null
        ffmpegComponentManager.restoreLocalStateIfIdle()
        scope.launch {
            Toast.makeText(context, AppI18n.current.player.core.trackUnplayableAutoSkippedToast, Toast.LENGTH_SHORT).show()
        }
        val index = prompt.failedIndex.takeIf { it in 0 until playbackQueue.size }
            ?: playbackQueue.currentIndex.value
        skipToNextOnError(index, playerErrorMessage(prompt.errorCode))
    }

    private fun isCurrentTrackCloudOrLocal(): Boolean {
        val item = playbackQueue.currentItem()
        if (item?.localUri != null) return true
        val ctx = playbackQueue.playContext.value
            ?: _currentTrack.value?.mediaMetadata?.extras?.getString("playContext")
        if (ctx == "我的云盘") return true
        val uri = requestedSource?.takeIf { it.first == item?.songId }?.second
            ?: _currentTrack.value?.localConfiguration?.uri?.toString()
        return uri != null && !uri.startsWith("http") && !uri.startsWith(OFFLINE_PLACEHOLDER_URI_PREFIX)
    }

    // 链接已拿到、是播放器本身出错，不能沿用取链接失败的提示（#172 硬解 FLAC 失败被误报为取链接失败）
    private fun playerErrorMessage(errorCode: Int): String =
        formatPlayerErrorMessage(errorCode, isCurrentTrackCloudOrLocal())

    // 播放链接带时效签名，暂停较久后续播/续缓冲会拿过期链接请求（403 或连接被断开）而报 IO 错误；
    // 此时先原地换新链接、从断点位置续播当前曲目，同一首只尝试一次，仍失败才走跳过下一首的兜底
    private fun tryRecoverStreamError(error: PlaybackException): Boolean {
        if (error.errorCode !in PlaybackException.ERROR_CODE_IO_UNSPECIFIED until PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED) return false
        val index = playbackQueue.currentIndex.value
        val item = playbackQueue.itemAt(index) ?: return false
        if (item.localUri != null) return false
        if (_currentTrack.value?.mediaId?.toLongOrNull() != item.songId) return false
        if (streamErrorRecoverySongId == item.songId) return false
        streamErrorRecoverySongId = item.songId

        val position = controllerHolder.currentPositionOrNull ?: progress.currentPosition.value
        AppLogger.i(TAG, "播放链接疑似失效，换新链接原地续播 songId=${item.songId} positionMs=$position")
        fetchUrlAndPlay(index, position, playWhenReady = _playWhenReady.value)
        return true
    }

    // 正式版只落 W 级日志，缓冲卡住不报错时靠这里留痕
    private fun trackBufferingStall(playbackState: Int) {
        if (playbackState == Player.STATE_BUFFERING) {
            if (bufferingStallJob?.isActive == true) return
            bufferingStartElapsedMs = SystemClock.elapsedRealtime()
            bufferingStallWarned = false
            bufferingStallJob = scope.launch {
                delay(BUFFERING_STALL_WARN_MS)
                if (controllerHolder.playbackState != Player.STATE_BUFFERING) return@launch
                bufferingStallWarned = true
                AppLogger.w(
                    TAG,
                    "缓冲超过 ${BUFFERING_STALL_WARN_MS}ms 仍未恢复 songId=${_currentTrack.value?.mediaId} " +
                        "positionMs=${controllerHolder.currentPositionOrNull} playWhenReady=${controllerHolder.playWhenReady} " +
                        "network=${currentNetworkLabel()}"
                )
            }
            return
        }
        bufferingStallJob?.cancel()
        bufferingStallJob = null
        if (bufferingStallWarned) {
            bufferingStallWarned = false
            val stalledMs = SystemClock.elapsedRealtime() - bufferingStartElapsedMs
            AppLogger.w(
                TAG,
                "缓冲结束 state=${playbackStateName(playbackState)} 耗时=${stalledMs}ms " +
                    "songId=${_currentTrack.value?.mediaId} network=${currentNetworkLabel()}"
            )
        }
    }

    private fun currentNetworkLabel(): String = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "unknown"
        val network = cm.activeNetwork ?: return "none"
        val caps = cm.getNetworkCapabilities(network) ?: return "none"
        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
            else -> "other"
        }
        val vpn = if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) "+vpn" else ""
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        "$transport$vpn validated=$validated"
    }.getOrDefault("unknown")

    private fun playbackStateName(state: Int) = when (state) {
        Player.STATE_IDLE -> "IDLE"
        Player.STATE_BUFFERING -> "BUFFERING"
        Player.STATE_READY -> "READY"
        Player.STATE_ENDED -> "ENDED"
        else -> "UNKNOWN($state)"
    }

    private fun transitionReasonName(reason: Int) = when (reason) {
        Player.MEDIA_ITEM_TRANSITION_REASON_AUTO -> "AUTO"
        Player.MEDIA_ITEM_TRANSITION_REASON_SEEK -> "SEEK"
        Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT -> "REPEAT"
        Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED -> "PLAYLIST_CHANGED"
        else -> "UNKNOWN($reason)"
    }
}
