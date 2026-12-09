package com.lin0721.linmusic.feature.player.ui

import android.graphics.Matrix
import android.view.TextureView
import android.view.View
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.player.VideoCacheManager
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.compose.koinInject

private const val TAG = "DynamicCoverBackground"
private const val DEFAULT_FIT_ASPECT_RATIO = 16f / 9f

enum class DynamicCoverScaleMode {
    FILL,
    FIT
}

@Immutable
data class VideoSyncSource(
    val isCurrentTrack: Boolean,
    val songDurationMs: Long,
    val songPositionProvider: () -> Long
)

// 播放页动态封面/MV 视频层：独立静音 ExoPlayer，支持铺满裁切、完整显示及可选进度同步
@OptIn(UnstableApi::class)
@Composable
fun DynamicCoverBackground(
    videoUrl: String?,
    shouldPlay: Boolean,
    onVideoReadyChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    cacheKey: String? = null,
    onPlaybackFailed: (String) -> Unit = {},
    alphaProvider: () -> Float = { 1f },
    showScrim: Boolean = true,
    scaleMode: DynamicCoverScaleMode = DynamicCoverScaleMode.FILL,
    edgeFadeFraction: Float = 0f,
    onVideoAspectRatioChanged: (Float) -> Unit = {},
    syncSource: VideoSyncSource? = null
) {
    val context = LocalContext.current
    val settingsPreferences: SettingsPreferences = koinInject()
    val scope = rememberCoroutineScope()
    val currentVideoUrl by rememberUpdatedState(videoUrl)
    val currentCacheKey by rememberUpdatedState(cacheKey)
    val currentOnPlaybackFailed by rememberUpdatedState(onPlaybackFailed)
    val currentScaleMode by rememberUpdatedState(scaleMode)
    val currentOnAspectRatioChanged by rememberUpdatedState(onVideoAspectRatioChanged)
    val currentSyncSource by rememberUpdatedState(syncSource)
    val lifecycleOwner = LocalLifecycleOwner.current

    var isLifecycleStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> isLifecycleStarted = true
                Lifecycle.Event.ON_STOP -> isLifecycleStarted = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val exoPlayer = remember(context) {
        val upstreamFactory = DefaultDataSource.Factory(
            context,
            DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)
        )
        // 每次建数据源时取最新缓存实例：在加载线程执行可安全读设置，清缓存或改上限重建后也不会用到已释放的实例
        val cacheDataSourceFactory = DataSource.Factory {
            val maxVideoCacheSize = runBlocking { settingsPreferences.videoCacheMaxSize.first() }
            CacheDataSource.Factory()
                .setCache(VideoCacheManager.getCache(context, maxVideoCacheSize))
                .setUpstreamDataSourceFactory(upstreamFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                .createDataSource()
        }
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(cacheDataSourceFactory))
            .setHandleAudioBecomingNoisy(false)
            .build().apply {
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                // 不申请音频焦点，避免打断主音乐播放
                setAudioAttributes(AudioAttributes.DEFAULT, false)
            }
    }
    val textureView = remember(context) { TextureView(context) }

    var isFirstFrameRendered by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var latestVideoSize by remember { mutableStateOf(VideoSize.UNKNOWN) }
    var mvDurationMs by remember { mutableLongStateOf(C.TIME_UNSET) }
    var hasPerformedInitialSyncSeek by remember(videoUrl, cacheKey) { mutableStateOf(false) }

    DisposableEffect(exoPlayer, textureView) {
        val layoutListener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            applyVideoTransform(textureView, latestVideoSize, currentScaleMode)
        }
        val playerListener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                isFirstFrameRendered = true
                val d = exoPlayer.duration
                if (d != C.TIME_UNSET && d > 0L) {
                    mvDurationMs = d
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val d = exoPlayer.duration
                    if (d != C.TIME_UNSET && d > 0L) {
                        mvDurationMs = d
                    }
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                latestVideoSize = videoSize
                resolveVideoAspectRatio(videoSize)?.let(currentOnAspectRatioChanged)
                applyVideoTransform(textureView, videoSize, currentScaleMode)
            }

            override fun onPlayerError(error: PlaybackException) {
                AppLogger.w(TAG, "动态封面视频播放失败: ${error.errorCodeName}", error)
                hasError = true
                isFirstFrameRendered = false
                val failedCacheKey = currentCacheKey?.takeIf { it.isNotBlank() }
                    ?: currentVideoUrl?.takeIf { it.isNotBlank() }
                if (failedCacheKey != null) {
                    scope.launch(Dispatchers.IO) {
                        VideoCacheManager.removeResource(failedCacheKey)
                    }
                }
                currentVideoUrl?.takeIf { it.isNotBlank() }?.let(currentOnPlaybackFailed)
            }
        }
        textureView.addOnLayoutChangeListener(layoutListener)
        exoPlayer.addListener(playerListener)
        exoPlayer.setVideoTextureView(textureView)
        onDispose {
            textureView.removeOnLayoutChangeListener(layoutListener)
            exoPlayer.removeListener(playerListener)
            exoPlayer.clearVideoTextureView(textureView)
            exoPlayer.release()
        }
    }

    val effectivePlay = shouldPlay && isLifecycleStarted && !videoUrl.isNullOrBlank()
    val currentEffectivePlay by rememberUpdatedState(effectivePlay)

    LaunchedEffect(scaleMode, latestVideoSize) {
        applyVideoTransform(textureView, latestVideoSize, scaleMode)
    }

    LaunchedEffect(exoPlayer, videoUrl, cacheKey) {
        hasError = false
        mvDurationMs = C.TIME_UNSET
        if (videoUrl.isNullOrBlank()) {
            isFirstFrameRendered = false
            latestVideoSize = VideoSize.UNKNOWN
            currentOnAspectRatioChanged(DEFAULT_FIT_ASPECT_RATIO)
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        } else {
            // 换源时不复位首帧就绪状态，让 TextureView 保留上一帧直至新首帧到达
            val mediaItem = MediaItem.Builder()
                .setUri(videoUrl)
                .apply {
                    if (!cacheKey.isNullOrBlank()) {
                        setCustomCacheKey(cacheKey)
                    }
                }
                .build()
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = currentEffectivePlay
        }
    }

    LaunchedEffect(exoPlayer, effectivePlay) {
        exoPlayer.playWhenReady = effectivePlay
    }

    LaunchedEffect(
        exoPlayer,
        effectivePlay,
        syncSource?.isCurrentTrack,
        syncSource?.songDurationMs,
        mvDurationMs,
        isFirstFrameRendered
    ) {
        val activeSync = syncSource
        if (activeSync == null || !activeSync.isCurrentTrack) {
            exoPlayer.repeatMode = Player.REPEAT_MODE_ONE
            if (exoPlayer.playbackParameters.speed != MV_SYNC_SPEED_NORMAL) {
                exoPlayer.setPlaybackSpeed(MV_SYNC_SPEED_NORMAL)
            }
            return@LaunchedEffect
        }
        val initialPlan = computeMvSyncPlan(
            mvDurationMs = mvDurationMs,
            songDurationMs = activeSync.songDurationMs,
            songPositionMs = activeSync.songPositionProvider()
        )
        if (!initialPlan.shouldSync) {
            exoPlayer.repeatMode = Player.REPEAT_MODE_ONE
            if (exoPlayer.playbackParameters.speed != MV_SYNC_SPEED_NORMAL) {
                exoPlayer.setPlaybackSpeed(MV_SYNC_SPEED_NORMAL)
            }
            return@LaunchedEffect
        }
        exoPlayer.repeatMode = Player.REPEAT_MODE_OFF
        if (isFirstFrameRendered && !hasPerformedInitialSyncSeek) {
            exoPlayer.seekTo(initialPlan.targetPositionMs)
            hasPerformedInitialSyncSeek = true
        }
        if (!isFirstFrameRendered || !effectivePlay) {
            if (exoPlayer.playbackParameters.speed != MV_SYNC_SPEED_NORMAL) {
                exoPlayer.setPlaybackSpeed(MV_SYNC_SPEED_NORMAL)
            }
            return@LaunchedEffect
        }
        while (isActive) {
            delay(1_000L)
            val latestSync = currentSyncSource ?: break
            if (!latestSync.isCurrentTrack) break
            val plan = computeMvSyncPlan(
                mvDurationMs = mvDurationMs,
                songDurationMs = latestSync.songDurationMs,
                songPositionMs = latestSync.songPositionProvider()
            )
            if (!plan.shouldSync) break
            val mvPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            when (val action = resolveMvSyncAction(mvPos, plan.targetPositionMs, exoPlayer.playbackParameters.speed)) {
                is MvSyncAction.SeekTo -> {
                    if (exoPlayer.playbackParameters.speed != MV_SYNC_SPEED_NORMAL) {
                        exoPlayer.setPlaybackSpeed(MV_SYNC_SPEED_NORMAL)
                    }
                    exoPlayer.seekTo(action.positionMs)
                }
                is MvSyncAction.SetSpeed -> exoPlayer.setPlaybackSpeed(action.speed)
                MvSyncAction.NoOp -> Unit
            }
        }
    }

    val isVideoReady = isFirstFrameRendered && !hasError && !videoUrl.isNullOrBlank()
    val currentOnVideoReadyChanged by rememberUpdatedState(onVideoReadyChanged)
    LaunchedEffect(isVideoReady) {
        currentOnVideoReadyChanged(isVideoReady)
    }
    DisposableEffect(Unit) {
        onDispose {
            currentOnVideoReadyChanged(false)
        }
    }

    val scrimBase = MelodiaColors.Scrim

    val clampedFade = edgeFadeFraction.coerceIn(0f, 0.45f)

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = alphaProvider().coerceIn(0f, 1f)
                if (clampedFade > 0f) {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
            }
            .then(
                if (clampedFade > 0f) {
                    Modifier.drawWithContent {
                        drawContent()
                        // 上下边缘短渐隐，避免完整模式视频与背景之间出现硬边
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                clampedFade to Color.Black,
                                1f - clampedFade to Color.Black,
                                1f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        AndroidView(
            factory = { textureView },
            modifier = Modifier.fillMaxSize()
        )
        if (showScrim) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to scrimBase.copy(alpha = 0.35f),
                            0.22f to Color.Transparent,
                            0.42f to Color.Transparent,
                            0.70f to scrimBase.copy(alpha = 0.50f),
                            1.0f to scrimBase.copy(alpha = 0.80f)
                        )
                    )
            )
        }
    }
}

private fun resolveVideoAspectRatio(videoSize: VideoSize): Float? {
    val rawW = videoSize.width * videoSize.pixelWidthHeightRatio
    val rawH = videoSize.height.toFloat()
    val rotated = videoSize.unappliedRotationDegrees % 180 != 0
    val videoW = if (rotated) rawH else rawW
    val videoH = if (rotated) rawW else rawH
    if (videoW <= 0f || videoH <= 0f) return null
    return videoW / videoH
}

private fun applyVideoTransform(
    textureView: TextureView,
    videoSize: VideoSize,
    scaleMode: DynamicCoverScaleMode
) {
    val vw = textureView.width.toFloat()
    val vh = textureView.height.toFloat()
    val videoAspect = resolveVideoAspectRatio(videoSize) ?: return
    if (vw <= 0f || vh <= 0f) return

    val viewAspect = vw / vh
    val (scaleX, scaleY) = when (scaleMode) {
        DynamicCoverScaleMode.FILL -> {
            val sx = if (videoAspect > viewAspect) videoAspect / viewAspect else 1f
            val sy = if (videoAspect > viewAspect) 1f else viewAspect / videoAspect
            sx to sy
        }
        DynamicCoverScaleMode.FIT -> {
            val sx = if (videoAspect < viewAspect) videoAspect / viewAspect else 1f
            val sy = if (videoAspect < viewAspect) 1f else viewAspect / videoAspect
            sx to sy
        }
    }
    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, vw / 2f, vh / 2f)
        if (videoSize.unappliedRotationDegrees != 0) {
            postRotate(videoSize.unappliedRotationDegrees.toFloat(), vw / 2f, vh / 2f)
        }
    }
    textureView.setTransform(matrix)
}
