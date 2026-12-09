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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.ui.theme.MelodiaColors

private const val TAG = "DynamicCoverBackground"

// 播放页动态封面视频背景：独立静音循环 ExoPlayer，透明度由外部过渡进度驱动并叠加底部暗色渐变
@OptIn(UnstableApi::class)
@Composable
fun DynamicCoverBackground(
    videoUrl: String?,
    shouldPlay: Boolean,
    onVideoReadyChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onPlaybackFailed: (String) -> Unit = {},
    alphaProvider: () -> Float = { 1f },
    showScrim: Boolean = true
) {
    val context = LocalContext.current
    val currentVideoUrl by rememberUpdatedState(videoUrl)
    val currentOnPlaybackFailed by rememberUpdatedState(onPlaybackFailed)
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
        ExoPlayer.Builder(context)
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

    DisposableEffect(exoPlayer, textureView) {
        val layoutListener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            applyCenterCropTransform(textureView, latestVideoSize)
        }
        val playerListener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                isFirstFrameRendered = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                latestVideoSize = videoSize
                applyCenterCropTransform(textureView, videoSize)
            }

            override fun onPlayerError(error: PlaybackException) {
                AppLogger.w(TAG, "动态封面视频播放失败: ${error.errorCodeName}", error)
                hasError = true
                isFirstFrameRendered = false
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

    LaunchedEffect(exoPlayer, videoUrl) {
        hasError = false
        if (videoUrl.isNullOrBlank()) {
            isFirstFrameRendered = false
            latestVideoSize = VideoSize.UNKNOWN
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        } else {
            // 换源时不复位首帧就绪状态，让 TextureView 保留上一帧直至新首帧到达
            exoPlayer.setMediaItem(MediaItem.fromUri(videoUrl))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = currentEffectivePlay
        }
    }

    LaunchedEffect(exoPlayer, effectivePlay) {
        exoPlayer.playWhenReady = effectivePlay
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

    Box(
        modifier = modifier.graphicsLayer { alpha = alphaProvider().coerceIn(0f, 1f) }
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

private fun applyCenterCropTransform(textureView: TextureView, videoSize: VideoSize) {
    val vw = textureView.width.toFloat()
    val vh = textureView.height.toFloat()
    val rawW = videoSize.width * videoSize.pixelWidthHeightRatio
    val rawH = videoSize.height.toFloat()
    val rotated = videoSize.unappliedRotationDegrees % 180 != 0
    val videoW = if (rotated) rawH else rawW
    val videoH = if (rotated) rawW else rawH
    if (vw <= 0f || vh <= 0f || videoW <= 0f || videoH <= 0f) return

    val videoAspect = videoW / videoH
    val viewAspect = vw / vh
    val scaleX = if (videoAspect > viewAspect) videoAspect / viewAspect else 1f
    val scaleY = if (videoAspect > viewAspect) 1f else viewAspect / videoAspect
    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, vw / 2f, vh / 2f)
        if (videoSize.unappliedRotationDegrees != 0) {
            postRotate(videoSize.unappliedRotationDegrees.toFloat(), vw / 2f, vh / 2f)
        }
    }
    textureView.setTransform(matrix)
}
