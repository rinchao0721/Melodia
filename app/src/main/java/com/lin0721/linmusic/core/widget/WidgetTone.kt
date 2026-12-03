package com.lin0721.linmusic.core.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.lin0721.linmusic.core.ui.theme.FallbackBackdropPalette
import com.lin0721.linmusic.core.ui.theme.PaletteMemoryCache
import com.lin0721.linmusic.core.ui.theme.PlayerBackdropPalette
import com.lin0721.linmusic.core.ui.theme.darken
import com.lin0721.linmusic.core.ui.theme.extractBackdropPaletteFromUrl
import com.lin0721.linmusic.core.ui.theme.immersiveColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable

private const val EXTRACT_TIMEOUT_MS = 6_000L
private const val SHADE_FRACTION = 0.45f

// 小组件铺底与高亮色（ARGB）
@Serializable
data class WidgetTone(val fill: Int, val highlight: Int) {
    // 渐变末端与白色按钮上的图标色
    val shade: Int get() = Color(fill).darken(SHADE_FRACTION).toArgb()
}

internal val FallbackWidgetTone: WidgetTone by lazy { toneOf(FallbackBackdropPalette) }

internal object WidgetColors {
    val Primary = Color.White
    val Secondary = Color.White.copy(alpha = 0.7f)
    val Faint = Color.White.copy(alpha = 0.5f)
    val Track = Color.White.copy(alpha = 0.25f)
    val Chip = Color.White.copy(alpha = 0.18f)
}

// 浅色封面按播放页的中调明度压制，保证白字可读
private fun toneOf(palette: PlayerBackdropPalette): WidgetTone {
    val midTone = immersiveColors(palette.base, midTone = true).fill
    val fill = if (palette.base.luminance() > midTone.luminance()) midTone else palette.base
    return WidgetTone(fill.toArgb(), palette.textHighlight.toArgb())
}

internal fun cachedTone(mediaId: String): WidgetTone? = PaletteMemoryCache.get(mediaId)?.let(::toneOf)

// 与播放页共用取色缓存
internal suspend fun loadTone(context: Context, mediaId: String, coverUrl: String): WidgetTone {
    cachedTone(mediaId)?.let { return it }
    if (coverUrl.isBlank()) return FallbackWidgetTone
    val palette = withContext(Dispatchers.Default) {
        withTimeoutOrNull(EXTRACT_TIMEOUT_MS) { extractBackdropPaletteFromUrl(context, coverUrl) }
    }
    // 取色内部会吞掉取消异常
    currentCoroutineContext().ensureActive()
    if (palette == null || palette == FallbackBackdropPalette) return FallbackWidgetTone
    PaletteMemoryCache.put(mediaId, palette)
    return toneOf(palette)
}
