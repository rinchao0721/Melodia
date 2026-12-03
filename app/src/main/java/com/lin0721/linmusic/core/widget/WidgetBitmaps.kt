package com.lin0721.linmusic.core.widget

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.ui.graphics.toArgb

private const val BACKGROUND_ENTRIES = 8
private const val BACKGROUND_MAX_SIDE = 320
private const val COLLAGE_CELLS = 2

// Glance 不支持渐变与整图圆角，背景与拼图在位图上绘制
internal object WidgetBitmaps {

    private val backgrounds = LruCache<String, Bitmap>(BACKGROUND_ENTRIES)

    fun background(tone: WidgetTone, width: Int, height: Int, radius: Float): Bitmap {
        val rawW = width.coerceAtLeast(1)
        val rawH = height.coerceAtLeast(1)
        val maxSide = maxOf(rawW, rawH)
        val scale = if (maxSide > BACKGROUND_MAX_SIDE) BACKGROUND_MAX_SIDE.toFloat() / maxSide else 1f
        val targetW = (rawW * scale).toInt().coerceAtLeast(1)
        val targetH = (rawH * scale).toInt().coerceAtLeast(1)
        val targetRadius = radius * scale
        val key = "${tone.fill}_${targetW}x${targetH}_${targetRadius.toInt()}"
        backgrounds.get(key)?.let { return it }
        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, targetW.toFloat(), targetH.toFloat(), tone.fill, tone.shade, Shader.TileMode.CLAMP)
        }
        Canvas(bitmap).drawRoundRect(0f, 0f, targetW.toFloat(), targetH.toFloat(), targetRadius, targetRadius, paint)
        backgrounds.put(key, bitmap)
        return bitmap
    }

    fun rounded(source: Bitmap, radius: Float): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        Canvas(output).drawRoundRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), radius, radius, paint)
        return output
    }

    // 缺图的格子留半透明占位
    fun collage(covers: List<Bitmap?>, size: Int, radius: Float, gap: Int): Bitmap {
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val cell = (size - gap) / COLLAGE_CELLS
        val placeholder = Paint().apply { color = WidgetColors.Chip.toArgb() }
        val imagePaint = Paint(Paint.FILTER_BITMAP_FLAG)
        repeat(COLLAGE_CELLS * COLLAGE_CELLS) { index ->
            val left = (index % COLLAGE_CELLS) * (cell + gap)
            val top = (index / COLLAGE_CELLS) * (cell + gap)
            val target = RectF(left.toFloat(), top.toFloat(), (left + cell).toFloat(), (top + cell).toFloat())
            val cover = covers.getOrNull(index)
            if (cover == null) {
                canvas.drawRect(target, placeholder)
            } else {
                canvas.drawBitmap(cover, Rect(0, 0, cover.width, cover.height), target, imagePaint)
            }
        }
        return rounded(output, radius)
    }
}
