package com.lin0721.linmusic.core.widget

import android.content.Context
import androidx.glance.GlanceId
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.feature.home.data.HomeRepository
import java.io.File
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString

private const val TAG = "DailyWidgetUpdater"
private const val DAILY_COVER_PX = 160
private const val REQUEST_THROTTLE_MS = 10 * 60 * 1000L

// 网易云日推每天 6 点换新
internal const val DAILY_RESET_HOUR = 6

// 日推小组件的数据拉取与分发，组件本身只读状态
class DailyWidgetUpdater(
    private val context: Context,
    private val homeRepository: HomeRepository,
    private val userPreferences: UserPreferences,
    private val covers: WidgetCoverStore
) {
    private val file = File(context.filesDir, "widget_daily.json")
    private val mutex = Mutex()
    @Volatile private var lastRequest: Pair<Long, Long>? = null

    suspend fun seed(id: GlanceId) {
        try {
            val uid = userPreferences.activeUid.first()
            writeSnapshot(context, id, load()?.takeIf { it.uid == uid } ?: DailySnapshot())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "补齐日推小组件状态失败", e)
        }
    }

    suspend fun refreshIfStale() {
        if (!isWidgetPlaced(context, DailyWidgetReceiver::class.java)) return
        try {
            val uid = userPreferences.activeUid.first() ?: return
            val cached = load()
            if (cached?.uid == uid && cached.day == recommendDay()) return
            val now = System.currentTimeMillis()
            // 拉取失败时组件重绘会再次进到这里
            val last = lastRequest
            if (last != null && last.first == uid && now - last.second < REQUEST_THROTTLE_MS) return
            lastRequest = uid to now
            DailyWidgetRefreshWorker.refreshNow(context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "检查日推小组件状态失败", e)
        }
    }

    suspend fun refresh(): Boolean = mutex.withLock {
        try {
            val uid = userPreferences.activeUid.first() ?: return@withLock true
            val songs = homeRepository.getDailyRecommendSongs().firstOrNull()?.getOrNull()
                ?.take(DAILY_WIDGET_SONGS)
            if (songs.isNullOrEmpty()) return@withLock false
            val items = songs.map { song ->
                DailySongItem(
                    id = song.id,
                    title = song.name,
                    artist = song.ar.joinToString("/") { it.name },
                    coverPath = covers.load(song.al.picUrl, DAILY_COVER_PX)
                )
            }
            // 拉取期间切了账号
            if (userPreferences.activeUid.first() != uid) return@withLock false
            val snapshot = DailySnapshot(uid = uid, day = recommendDay(), songs = items)
            save(snapshot)
            DailyWidget().publishSnapshot(context, snapshot)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "刷新日推小组件失败", e)
            false
        }
    }

    suspend fun clear() = mutex.withLock {
        lastRequest = null
        withContext(Dispatchers.IO) { file.delete() }
        DailyWidget().publishSnapshot(context, DailySnapshot())
    }

    private suspend fun load(): DailySnapshot? = withContext(Dispatchers.IO) {
        if (!file.isFile) return@withContext null
        runCatching { widgetJson.decodeFromString<DailySnapshot>(file.readText()) }
            .onFailure { AppLogger.w(TAG, "读取日推小组件缓存失败", it) }
            .getOrNull()
    }

    private suspend fun save(snapshot: DailySnapshot) = withContext(Dispatchers.IO) {
        runCatching { file.writeText(widgetJson.encodeToString(snapshot)) }
            .onFailure { AppLogger.w(TAG, "写入日推小组件缓存失败", it) }
    }

    private fun recommendDay(): String =
        LocalDateTime.now().minusHours(DAILY_RESET_HOUR.toLong()).toLocalDate().toString()
}
