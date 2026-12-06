package com.lin0721.linmusic.core.widget

import android.content.Context
import androidx.glance.GlanceId
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.feature.home.data.HomeRepository
import java.io.File
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    @Volatile private var refreshJob: Job? = null
    @Volatile private var lastRequest: Pair<Long, Long>? = null

    suspend fun seed(id: GlanceId): DailySnapshot {
        return try {
            val uid = userPreferences.activeUid.first()
            mutex.withLock {
                val snapshot = load()?.takeIf { it.uid == uid } ?: DailySnapshot()
                writeSnapshot(context, id, snapshot)
                snapshot
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "补齐日推小组件状态失败", e)
            DailySnapshot()
        }
    }

    suspend fun preview(): DailySnapshot = load()?.takeIf { it.songs.isNotEmpty() } ?: run {
        val system = AppI18n.current.system
        DailySnapshot(
            day = recommendDay(),
            songs = List(DAILY_WIDGET_SONGS) {
                DailySongItem(id = it.toLong(), title = system.widgetPreviewSongTitle, artist = system.widgetPreviewSongArtist)
            }
        )
    }

    suspend fun refreshIfStale() {
        if (!isWidgetPlaced(context, DailyWidgetReceiver::class.java)) return
        try {
            val uid = userPreferences.activeUid.first() ?: return
            val cached = load()
            val isFresh = cached?.uid == uid &&
                cached.day == recommendDay() &&
                cached.songs.any { !it.coverPath.isNullOrBlank() } &&
                cached.toneExtracted
            if (isFresh) return
            // 切换了账号时取消旧账号在途任务并清空旧展示
            val switchedAccount = cached != null && cached.uid != uid
            if (switchedAccount) {
                refreshJob?.cancel()
                refreshJob = null
                lastRequest = null
                DailyWidget().publishSnapshot(context, DailySnapshot())
            }
            if (refreshJob?.isActive == true) return
            val now = System.currentTimeMillis()
            // 拉取失败时组件重绘会再次进到这里
            val last = lastRequest
            if (last != null && last.first == uid && now - last.second < REQUEST_THROTTLE_MS) return
            lastRequest = uid to now
            // 桌面添加组件时应用常在后台，WorkManager 易被系统延迟，优先进程内立即拉取，失败再交由 Worker 联网重试
            refreshJob = scope.launch {
                if (!refresh() && userPreferences.activeUid.first() != null) {
                    DailyWidgetRefreshWorker.refreshNow(context)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "检查日推小组件状态失败", e)
        }
    }

    suspend fun refresh(): Boolean = mutex.withLock {
        try {
            val uid = userPreferences.activeUid.first() ?: return@withLock true
            val result = homeRepository.getDailyRecommendSongs().firstOrNull()
            val songs = result?.getOrNull()?.take(DAILY_WIDGET_SONGS)
            if (songs.isNullOrEmpty()) {
                AppLogger.w(TAG, "日推小组件拉取为空或失败: ${result?.exceptionOrNull()?.message}")
                return@withLock false
            }
            val first = songs.first()
            val (items, tone) = coroutineScope {
                val toneDeferred = async { loadTone(context, first.id.toString(), first.al.picUrl) }
                val itemsDeferred = songs.map { song ->
                    async {
                        DailySongItem(
                            id = song.id,
                            title = song.name,
                            artist = song.ar.joinToString("/") { it.name },
                            coverPath = covers.load(song.al.picUrl, DAILY_COVER_PX)
                        )
                    }
                }
                itemsDeferred.awaitAll() to toneDeferred.await()
            }
            // 拉取期间切了账号
            if (userPreferences.activeUid.first() != uid) return@withLock false
            val snapshot = DailySnapshot(
                uid = uid,
                day = recommendDay(),
                songs = items,
                tone = tone,
                toneExtracted = true
            )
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

    suspend fun clear() {
        // 先取消在途拉取，避免被持有同一把锁的 refresh() 阻塞
        refreshJob?.cancel()
        refreshJob = null
        mutex.withLock {
            lastRequest = null
            withContext(Dispatchers.IO) { file.delete() }
            DailyWidget().publishSnapshot(context, DailySnapshot())
        }
    }

    private suspend fun load(): DailySnapshot? = withContext(Dispatchers.IO) {
        if (!file.isFile) return@withContext null
        runCatching { widgetJson.decodeFromString<DailySnapshot>(file.readText()) }
            .onFailure { AppLogger.w(TAG, "读取日推小组件缓存失败", it) }
            .getOrNull()
    }

    private suspend fun save(snapshot: DailySnapshot) = withContext(Dispatchers.IO) {
        runCatching {
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(widgetJson.encodeToString(snapshot))
            if (!temp.renameTo(file)) {
                file.writeText(widgetJson.encodeToString(snapshot))
                temp.delete()
            }
        }.onFailure { AppLogger.w(TAG, "写入日推小组件缓存失败", it) }
    }

    private fun recommendDay(): String =
        LocalDateTime.now().minusHours(DAILY_RESET_HOUR.toLong()).toLocalDate().toString()
}
