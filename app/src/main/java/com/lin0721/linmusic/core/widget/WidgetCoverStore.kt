package com.lin0721.linmusic.core.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.util.LruCache
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.player.normalizeFullPlayerCoverUrl
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "WidgetCoverStore"
private const val MAX_FILES = 40
private const val MEMORY_ENTRIES = 12
private const val LOAD_TIMEOUT_MS = 6_000L
// 低版本不支持组件圆角，按边长比例直接裁到图里
private const val LEGACY_CORNER_RATIO = 0.12f

// 小组件无法加载网络图，封面缩放后落盘供组件读取
class WidgetCoverStore(context: Context) {

    private val appContext = context.applicationContext
    private val directory = File(appContext.cacheDir, "widget_covers")
    private val memory = LruCache<String, Bitmap>(MEMORY_ENTRIES)

    fun cachedPath(url: String?, sizePx: Int): String? {
        if (url.isNullOrBlank()) return null
        return fileFor(url, sizePx).takeIf { it.isFile && it.length() > 0L }?.absolutePath
    }

    suspend fun load(url: String?, sizePx: Int): String? {
        if (url.isNullOrBlank()) return null
        cachedPath(url, sizePx)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                withTimeoutOrNull(LOAD_TIMEOUT_MS) { fetch(url, sizePx) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "小组件封面加载失败 url=$url", e)
                null
            }
        }
    }

    fun bitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        memory.get(path)?.let { return it }
        return runCatching { BitmapFactory.decodeFile(path) }
            .onFailure { AppLogger.w(TAG, "小组件封面解码失败", it) }
            .getOrNull()
            ?.also { memory.put(path, it) }
    }

    private suspend fun fetch(url: String, sizePx: Int): String? {
        val isHttp = url.startsWith("http://") || url.startsWith("https://")
        val request = ImageRequest.Builder(appContext)
            .data(if (isHttp) normalizeFullPlayerCoverUrl(url) else Uri.parse(url))
            .size(sizePx, sizePx)
            .allowHardware(false)
            .build()
        val source = SingletonImageLoader.get(appContext).execute(request).image?.toBitmap() ?: return null
        val side = minOf(source.width, source.height)
        if (side <= 0) return null
        val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
        val scaled = Bitmap.createScaledBitmap(square, sizePx, sizePx, true)
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) scaled else rounded(scaled)

        if (!directory.isDirectory && !directory.mkdirs()) return null
        val target = fileFor(url, sizePx)
        val temp = File.createTempFile("cover", ".tmp", directory)
        try {
            temp.outputStream().use { result.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (!temp.renameTo(target)) return null
        } finally {
            if (temp.exists()) temp.delete()
        }
        prune()
        return target.absolutePath
    }

    private fun rounded(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = source.width * LEGACY_CORNER_RATIO
        Canvas(output).drawRoundRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), radius, radius, paint)
        return output
    }

    private fun fileFor(url: String, sizePx: Int): File {
        val digest = MessageDigest.getInstance("MD5").digest(url.toByteArray())
        val name = digest.joinToString("") { "%02x".format(it) }
        return File(directory, "${name}_$sizePx.png")
    }

    private fun prune() {
        val files = directory.listFiles() ?: return
        if (files.size <= MAX_FILES) return
        files.sortedBy { it.lastModified() }.take(files.size - MAX_FILES).forEach { it.delete() }
    }
}
