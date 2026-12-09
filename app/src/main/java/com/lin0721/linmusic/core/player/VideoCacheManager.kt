package com.lin0721.linmusic.core.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import java.io.File

private const val TAG = "VideoCacheManager"
private const val VIDEO_CACHE_DIR_NAME = "video_cache"

// MV 与动态封面共用的视频磁盘缓存（LRU），与音频缓存目录隔离
@UnstableApi
object VideoCacheManager {
    private var cache: SimpleCache? = null

    @Synchronized
    fun getCache(
        context: Context,
        maxSize: Long = SettingsPreferences.VIDEO_CACHE_SIZE_512_MB
    ): SimpleCache {
        if (cache == null) {
            val appContext = context.applicationContext
            val cacheDir = File(appContext.cacheDir, VIDEO_CACHE_DIR_NAME)
            val databaseProvider = StandaloneDatabaseProvider(appContext)
            val evictor = LeastRecentlyUsedCacheEvictor(SettingsPreferences.normalizeVideoCacheMaxSize(maxSize))
            cache = SimpleCache(cacheDir, evictor, databaseProvider)
        }
        return cache!!
    }

    @Synchronized
    fun recreateCache(context: Context, newMaxSize: Long) {
        val normalized = SettingsPreferences.normalizeVideoCacheMaxSize(newMaxSize)
        try {
            cache?.release()
            cache = null
            val newCache = getCache(context, normalized)
            trimToSize(newCache, normalized)
        } catch (e: Exception) {
            AppLogger.e(TAG, "视频缓存上限切换重建失败", e)
        }
    }

    // 上限下调后主动淘汰超出部分，不必等下次播放时才被 LRU 逐步驱逐
    private fun trimToSize(cache: SimpleCache, maxSize: Long) {
        if (cache.cacheSpace <= maxSize) return
        val spans = cache.keys.flatMap { key -> cache.getCachedSpans(key) }
            .sortedBy { it.lastTouchTimestamp }
        for (span in spans) {
            if (cache.cacheSpace <= maxSize) break
            runCatching { cache.removeSpan(span) }
        }
    }

    // 缓存尚未创建时无需淘汰，避免按默认上限提前建出实例
    @Synchronized
    fun removeResource(cacheKey: String?) {
        val key = cacheKey?.trim().orEmpty()
        if (key.isEmpty()) return
        val current = cache ?: return
        runCatching {
            current.removeResource(key)
        }.onFailure {
            AppLogger.w(TAG, "淘汰视频磁盘缓存失败 key=$key", it)
        }
    }

    @Synchronized
    fun clearCache(context: Context) {
        try {
            cache?.release()
            cache = null
            val cacheDir = File(context.applicationContext.cacheDir, VIDEO_CACHE_DIR_NAME)
            if (cacheDir.exists()) {
                cacheDir.deleteRecursively()
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "清除视频缓存失败", e)
        }
    }

    // 供储存空间页展示占用大小，直接读磁盘目录
    fun getCacheDirSize(context: Context): Long {
        val cacheDir = File(context.applicationContext.cacheDir, VIDEO_CACHE_DIR_NAME)
        return if (cacheDir.exists()) {
            cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else {
            0L
        }
    }
}
