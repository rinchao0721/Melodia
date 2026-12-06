package com.lin0721.linmusic.core.widget

import android.content.Context
import androidx.glance.GlanceId
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRouter
import com.lin0721.linmusic.core.platform.toDisplayTrack
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.MusicPlatform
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

internal data class DailyAccountTarget(
    val platform: MusicPlatform,
    val uid: Long,
    val accountKey: String
)

internal suspend fun resolveDailyAccountTarget(
    userPreferences: UserPreferences,
    settingsPreferences: SettingsPreferences?
): DailyAccountTarget? {
    val currentPlatform = userPreferences.currentPlatform.first()
    val netease = userPreferences.activeAccountOf(MusicPlatform.NETEASE).first()
    val kugouEnabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
    val kugou = if (kugouEnabled) userPreferences.activeAccountOf(MusicPlatform.KUGOU).first() else null
    if (currentPlatform == MusicPlatform.KUGOU && kugou != null) {
        return DailyAccountTarget(
            platform = MusicPlatform.KUGOU,
            uid = kugou.uid,
            accountKey = "kugou:${kugou.platformUid.ifBlank { kugou.uid.toString() }}"
        )
    }
    if (netease != null) {
        return DailyAccountTarget(
            platform = MusicPlatform.NETEASE,
            uid = netease.uid,
            accountKey = "netease:${netease.uid}"
        )
    }
    if (kugou != null) {
        return DailyAccountTarget(
            platform = MusicPlatform.KUGOU,
            uid = kugou.uid,
            accountKey = "kugou:${kugou.platformUid.ifBlank { kugou.uid.toString() }}"
        )
    }
    return null
}

private fun DailySnapshot.matchesAccount(target: DailyAccountTarget): Boolean =
    if (accountKey.isNotEmpty()) accountKey == target.accountKey
    else target.platform == MusicPlatform.NETEASE && uid == target.uid

// 日推小组件的数据拉取与分发，组件本身只读状态
class DailyWidgetUpdater(
    private val context: Context,
    private val homeRepository: HomeRepository,
    private val userPreferences: UserPreferences,
    private val covers: WidgetCoverStore,
    private val platformDiscoverRouter: PlatformDiscoverRouter? = null,
    private val settingsPreferences: SettingsPreferences? = null
) {
    private val file = File(context.filesDir, "widget_daily.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    @Volatile private var refreshJob: Job? = null
    @Volatile private var lastRequest: Pair<String, Long>? = null

    suspend fun seed(id: GlanceId): DailySnapshot {
        return try {
            val target = resolveDailyAccountTarget(userPreferences, settingsPreferences)
            mutex.withLock {
                val snapshot = if (target != null) {
                    load()?.takeIf { it.matchesAccount(target) } ?: DailySnapshot()
                } else {
                    DailySnapshot()
                }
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

    suspend fun preview(): DailySnapshot = load()?.takeIf { it.songs.isNotEmpty() } ?: DailySnapshot(
        day = recommendDay(),
        songs = List(DAILY_WIDGET_SONGS) { DailySongItem(id = it.toLong(), title = "推荐歌曲", artist = "歌手") }
    )

    suspend fun refreshIfStale() {
        if (!isWidgetPlaced(context, DailyWidgetReceiver::class.java)) return
        try {
            val target = resolveDailyAccountTarget(userPreferences, settingsPreferences) ?: return
            val cached = load()
            val isFresh = cached != null &&
                cached.matchesAccount(target) &&
                cached.day == recommendDay() &&
                cached.songs.any { !it.coverPath.isNullOrBlank() } &&
                cached.toneExtracted
            if (isFresh) return
            // 切换了账号或平台时取消旧在途任务并清空旧展示
            val switchedAccount = cached != null && !cached.matchesAccount(target)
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
            if (last != null && last.first == target.accountKey && now - last.second < REQUEST_THROTTLE_MS) return
            lastRequest = target.accountKey to now
            // 桌面添加组件时应用常在后台，WorkManager 易被系统延迟，优先进程内立即拉取，失败再交由 Worker 联网重试
            refreshJob = scope.launch {
                if (!refresh() && resolveDailyAccountTarget(userPreferences, settingsPreferences) != null) {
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
            val target = resolveDailyAccountTarget(userPreferences, settingsPreferences) ?: return@withLock true
            val (items, tone) = when (target.platform) {
                MusicPlatform.KUGOU -> {
                    val result = platformDiscoverRouter?.getDailyRecommendSongs(MusicPlatform.KUGOU)?.firstOrNull()
                    val tracks = result?.getOrNull()?.map { it.track }?.take(DAILY_WIDGET_SONGS)
                    if (tracks.isNullOrEmpty()) {
                        AppLogger.w(TAG, "酷狗日推小组件拉取为空或失败: ${result?.exceptionOrNull()?.message}")
                        return@withLock false
                    }
                    val first = tracks.first()
                    coroutineScope {
                        val toneDeferred = async { loadTone(context, first.id.canonical, first.coverUrl) }
                        val itemsDeferred = tracks.map { track ->
                            async {
                                val display = track.toDisplayTrack()
                                DailySongItem(
                                    id = display.id,
                                    title = track.name,
                                    artist = track.artistNames.ifBlank { track.artists.joinToString("/") { it.name } },
                                    coverPath = covers.load(track.coverUrl, DAILY_COVER_PX)
                                )
                            }
                        }
                        itemsDeferred.awaitAll() to toneDeferred.await()
                    }
                }
                else -> {
                    val result = homeRepository.getDailyRecommendSongs().firstOrNull()
                    val songs = result?.getOrNull()?.take(DAILY_WIDGET_SONGS)
                    if (songs.isNullOrEmpty()) {
                        AppLogger.w(TAG, "日推小组件拉取为空或失败: ${result?.exceptionOrNull()?.message}")
                        return@withLock false
                    }
                    val first = songs.first()
                    coroutineScope {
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
                }
            }
            // 拉取期间切了账号或平台
            if (resolveDailyAccountTarget(userPreferences, settingsPreferences)?.accountKey != target.accountKey) {
                return@withLock false
            }
            val snapshot = DailySnapshot(
                uid = target.uid,
                accountKey = target.accountKey,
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
