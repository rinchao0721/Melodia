package com.lin0721.linmusic.core.dislike

import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.network.OnlineStateProvider
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.home.data.HomeApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val TAG = "DislikeCache"
const val DISLIKE_REFRESH_INTERVAL_MS = 30L * 60 * 1000

data class DislikeSnapshot(
    val songIds: Set<Long> = emptySet(),
    val artistIds: Set<Long> = emptySet()
)

// 内存缓存用户「不感兴趣」的歌曲与歌手 ID，随账号登录态切换清空重拉并定时刷新
class DislikeCache(
    private val homeApi: HomeApi,
    private val userPreferences: UserPreferences,
    private val onlineStateProvider: OnlineStateProvider? = null,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val refreshIntervalMs: Long = DISLIKE_REFRESH_INTERVAL_MS,
    autoStart: Boolean = true
) {
    private val refreshMutex = Mutex()
    private val _snapshot = MutableStateFlow(DislikeSnapshot())
    val snapshot: StateFlow<DislikeSnapshot> = _snapshot.asStateFlow()

    val songIds: Set<Long> get() = _snapshot.value.songIds
    val artistIds: Set<Long> get() = _snapshot.value.artistIds

    private var watchJob: Job? = null
    private var periodicJob: Job? = null

    init {
        if (autoStart) start()
    }

    fun start() {
        if (watchJob != null) return
        watchJob = scope.launch {
            userPreferences.activeAccountOf(MusicPlatform.NETEASE)
                .map { acc -> acc?.let { it.uid to it.cookies } }
                .distinctUntilChanged()
                .collect { account ->
                    periodicJob?.cancel()
                    _snapshot.value = DislikeSnapshot()
                    if (account != null && account.second.isNotBlank()) {
                        launch { refreshAuthenticated() }
                        if (refreshIntervalMs > 0L) {
                            periodicJob = launch {
                                while (isActive) {
                                    delay(refreshIntervalMs)
                                    if (onlineStateProvider?.isOnline() != false) {
                                        refreshNow()
                                    }
                                }
                            }
                        }
                    }
                }
        }
    }

    fun isDisliked(songId: Long, trackArtistIds: List<Long>): Boolean {
        val current = _snapshot.value
        if (current.songIds.isEmpty() && current.artistIds.isEmpty()) return false
        if (songId in current.songIds) return true
        return trackArtistIds.any { it in current.artistIds }
    }

    fun <T> filterDisliked(
        items: List<T>,
        songId: (T) -> Long,
        artistIds: (T) -> List<Long>
    ): List<T> {
        val current = _snapshot.value
        if (current.songIds.isEmpty() && current.artistIds.isEmpty()) return items
        return items.filter { item ->
            val sid = songId(item)
            sid !in current.songIds && artistIds(item).none { it in current.artistIds }
        }
    }

    fun addDislikedSong(songId: Long) {
        if (songId <= 0L) return
        _snapshot.update { it.copy(songIds = it.songIds + songId) }
    }

    suspend fun refreshNow() {
        val account = userPreferences.activeAccountOf(MusicPlatform.NETEASE).first()
        if (account == null || account.cookies.isBlank()) {
            refreshMutex.withLock {
                _snapshot.value = DislikeSnapshot()
            }
            return
        }
        refreshAuthenticated()
    }

    private suspend fun refreshAuthenticated() {
        refreshMutex.withLock {
            try {
                val response = homeApi.getDislikeList()
                val data = response.data
                if (response.isSuccess && data != null) {
                    _snapshot.value = DislikeSnapshot(
                        songIds = data.songIdList.toSet(),
                        artistIds = data.artistIdList.toSet()
                    )
                } else {
                    AppLogger.w(TAG, "拉取不感兴趣列表业务失败 code=${response.code}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "拉取不感兴趣列表失败，保留现有缓存", e)
            }
        }
    }
}
