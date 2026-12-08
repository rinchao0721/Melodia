package com.lin0721.linmusic.desktop.ui.lyricsview

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.toBitmap
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.plugin.LayoutBackdrop
import com.lin0721.linmusic.desktop.ui.components.LocalUiMotion
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val TAG = "CoverBlurBackdrop"

// 背景只需要低分辨率封面，模糊后细节不可见
private const val BACKDROP_DECODE_EDGE = 256
private const val CROSSFADE_MS = 800
private const val DRIFT_TICK_MS = 32L

// 漂移的最大旋转角（弧度），其余余量留给平移
private const val MAX_DRIFT_ROTATION = 0.07f

private class CoverFrame(val image: ImageBitmap)

// 桌面端模糊封面背景：封面铺满放大，可选漂移，切歌时新旧封面交叉淡入淡出
@Composable
internal fun CoverBlurBackdrop(
    coverUrl: String,
    style: LayoutBackdrop,
    playing: Boolean,
    modifier: Modifier = Modifier
) {
    val motion = LocalUiMotion.current
    val canonical = remember(coverUrl) { coverUrl.substringBefore("?param=") }
    var shown by remember { mutableStateOf<CoverFrame?>(null) }
    var outgoing by remember { mutableStateOf<CoverFrame?>(null) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(canonical) {
        val next = loadBackdropImage(canonical)
        if (next == null && shown == null) return@LaunchedEffect
        outgoing = shown
        shown = next?.let(::CoverFrame)
        progress.snapTo(0f)
        progress.animateTo(1f, motion.tween(CROSSFADE_MS))
        outgoing = null
    }

    val drift = style.drift && playing && motion.enabled
    val phaseMs = rememberDriftPhaseMs(drift)
    val dim = if (DesktopColors.IsDark) style.dimDark else style.dimLight
    val density = LocalDensity.current.density
    val blurPx = style.blur * density
    val saturationFilter = remember(style.saturation) {
        if (style.saturation == 1f) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(style.saturation) })
    }
    val backdropBase = DesktopColors.WindowBackground
    val current = shown
    val previous = outgoing

    Box(modifier.fillMaxSize().background(backdropBase)) {
        previous?.let { frame ->
            CoverLayer(frame, style, blurPx, saturationFilter, { phaseMs.longValue }) {
                if (current == null) 1f - progress.value else 1f
            }
        }
        current?.let { frame ->
            CoverLayer(frame, style, blurPx, saturationFilter, { phaseMs.longValue }) { progress.value }
        }
        if (dim > 0f) {
            Box(Modifier.fillMaxSize().background(backdropBase.copy(alpha = dim)))
        }
    }
}

@Composable
private fun CoverLayer(
    frame: CoverFrame,
    style: LayoutBackdrop,
    blurPx: Float,
    saturationFilter: ColorFilter?,
    phaseMs: () -> Long,
    alphaProvider: () -> Float
) {
    // 放大倍数留出的余量一半给旋转、一半给平移，保证漂移时边缘不露底
    val margin = (style.scale - 1f).coerceAtLeast(0f)
    val translationFraction = margin / 4f
    val blurEffect = remember(blurPx) {
        if (blurPx > 0.5f) BlurEffect(blurPx, blurPx, TileMode.Clamp) else null
    }
    Image(
        bitmap = frame.image,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        filterQuality = FilterQuality.Medium,
        colorFilter = saturationFilter,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = alphaProvider().coerceIn(0f, 1f)
                scaleX = style.scale
                scaleY = style.scale
                if (style.drift && margin > 0f) {
                    val phase = phaseMs()
                    val longEdge = maxOf(size.width, size.height)
                    val shortEdge = minOf(size.width, size.height).coerceAtLeast(1f)
                    val maxRotation = (margin / 2f / (longEdge / shortEdge)).coerceAtMost(MAX_DRIFT_ROTATION)
                    rotationZ = Math.toDegrees(driftPingPong(phase, 24000L, -maxRotation, maxRotation).toDouble()).toFloat()
                    translationX = driftPingPong(phase, 31000L, -translationFraction, translationFraction) * size.width
                    translationY = driftPingPong(phase, 27000L, -translationFraction, translationFraction) * size.height
                }
                renderEffect = blurEffect
            }
    )
}

@Composable
private fun rememberDriftPhaseMs(animate: Boolean): LongState {
    val phaseMs = remember { mutableLongStateOf(0L) }
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (true) {
            delay(DRIFT_TICK_MS)
            val now = withFrameMillis { it }
            phaseMs.longValue += (now - last).coerceIn(0L, DRIFT_TICK_MS * 2)
            last = now
        }
    }
    return phaseMs
}

private fun driftPingPong(phaseMs: Long, periodMs: Long, from: Float, to: Float): Float {
    val t = (phaseMs % (periodMs * 2)).toFloat() / periodMs
    val fraction = if (t <= 1f) t else 2f - t
    return from + (to - from) * fraction
}

private suspend fun loadBackdropImage(canonicalUrl: String): ImageBitmap? {
    if (canonicalUrl.isBlank()) return null
    return withContext(Dispatchers.IO) {
        try {
            val context = PlatformContext.INSTANCE
            val request = ImageRequest.Builder(context)
                .data(canonicalUrl)
                .size(BACKDROP_DECODE_EDGE, BACKDROP_DECODE_EDGE)
                .build()
            SingletonImageLoader.get(context).execute(request).image?.toBitmap()?.asComposeImageBitmap()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.d(TAG, "背景封面解码失败", e)
            null
        }
    }
}
