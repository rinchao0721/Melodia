package com.lin0721.linmusic.core.widget

import android.content.Context
import androidx.glance.GlanceId
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.player.CurrentTrackLike
import com.lin0721.linmusic.core.player.LyricsResolver
import com.lin0721.linmusic.core.player.NowPlaying
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.PlayerManager
import com.lin0721.linmusic.core.player.domain.LyricLine
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricSession
import com.lin0721.linmusic.core.player.lyricSourceChanges
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "WidgetUpdateCoordinator"
private const val PLAYBACK_COVER_PX = 320
// 合并切歌瞬间的连续状态变化
private const val SETTLE_MS = 150L

// 随播放服务存活，把播放与歌词状态推给桌面小组件
class WidgetUpdateCoordinator(
    private val context: Context,
    private val controller: PlaybackController,
    private val playerManager: PlayerManager,
    private val currentTrackLike: CurrentTrackLike,
    private val lyricsResolver: LyricsResolver,
    private val settingsPreferences: SettingsPreferences,
    private val covers: WidgetCoverStore
) {
    // 服务销毁后的收尾推送仍需存活
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val widgetChanges = MutableStateFlow(0)
    private var runningJob: Job? = null
    private var latestPlayback: PlaybackSnapshot? = null
    private var latestLyric: LyricSnapshot? = null

    fun start(parent: CoroutineScope) {
        runningJob?.cancel()
        runningJob = parent.launch {
            launch { guard("播放状态刷新") { observePlayback() } }
            launch { guard("歌词刷新") { observeLyrics() } }
        }
    }

    fun stop() {
        val running = runningJob ?: return
        running.cancel()
        runningJob = null
        val playback = latestPlayback?.copy(isPlaying = false)
        val lyric = latestLyric?.copy(isPlaying = false)
        latestPlayback = null
        latestLyric = null
        scope.launch {
            playback?.let { PlaybackWidget().publishSnapshot(context, it) }
            lyric?.let { LyricWidget().publishSnapshot(context, it) }
        }
    }

    fun onWidgetsChanged() {
        widgetChanges.update { it + 1 }
    }

    // 新会话先按当前状态补齐，服务未运行时回落到上次播放记录
    suspend fun seedPlayback(context: Context, id: GlanceId) = withContext(Dispatchers.Main.immediate) {
        guard("补齐播放状态") {
            val snapshot = latestPlayback
                ?: controller.nowPlaying.value?.let(::currentPlayback)
                ?: restoredPlayback()
            val path = snapshot.coverPath ?: covers.load(snapshot.coverUrl, PLAYBACK_COVER_PX)
            writeSnapshot(context, id, snapshot.copy(coverPath = path))
        }
    }

    suspend fun seedLyric(context: Context, id: GlanceId) = withContext(Dispatchers.Main.immediate) {
        guard("补齐歌词状态") {
            writeSnapshot(context, id, latestLyric ?: restoredLyric())
        }
    }

    private suspend fun observePlayback() {
        val liked = combine(
            currentTrackLike.liked,
            controller.nowPlaying,
            controller.currentQueueItem
        ) { snapshot, track, item ->
            snapshot.isLiked(track?.songId ?: -1L, item)
        }.distinctUntilChanged()
        combine(
            controller.nowPlaying,
            controller.isPlaying,
            controller.duration,
            liked,
            widgetChanges
        ) { track, _, _, isLiked, _ ->
            track to isLiked
        }.collectLatest { (track, isLiked) ->
            if (!isWidgetPlaced(context, PlaybackWidgetReceiver::class.java)) {
                latestPlayback = null
                return@collectLatest
            }
            delay(SETTLE_MS)
            val snapshot = track
                ?.let { currentPlayback(it).copy(liked = isLiked) }
                ?: restoredPlayback()
            publishPlayback(snapshot)
            if (snapshot.coverPath == null) {
                covers.load(snapshot.coverUrl, PLAYBACK_COVER_PX)?.let { publishPlayback(snapshot.copy(coverPath = it)) }
            }
        }
    }

    private suspend fun publishPlayback(snapshot: PlaybackSnapshot) {
        latestPlayback = snapshot
        PlaybackWidget().publishSnapshot(context, snapshot)
    }

    private suspend fun observeLyrics() {
        widgetChanges.map { isWidgetPlaced(context, LyricWidgetReceiver::class.java) }
            .distinctUntilChanged()
            .collectLatest { placed ->
                if (!placed) {
                    latestLyric = null
                    return@collectLatest
                }
                // 取消时连同歌词进度源的常驻协程一起结束
                coroutineScope {
                    val session = FloatingLyricSession(controller, lyricsResolver, settingsPreferences.lyricSourceChanges())
                    session.start(this)
                    val snapshots = combine(
                        controller.nowPlaying,
                        controller.isPlaying,
                        session.lines,
                        session.primaryIndex
                    ) { track, isPlaying, lines, index ->
                        track?.let { lyricOf(it, isPlaying, lines, index) }
                    }.distinctUntilChanged()
                    combine(snapshots, widgetChanges) { snapshot, _ -> snapshot }.collectLatest { snapshot ->
                        delay(SETTLE_MS)
                        val resolved = snapshot ?: restoredLyric()
                        latestLyric = resolved
                        LyricWidget().publishSnapshot(context, resolved)
                    }
                }
            }
    }

    private fun currentPlayback(track: NowPlaying): PlaybackSnapshot {
        val coverUrl = track.artworkUri.orEmpty()
        return PlaybackSnapshot(
            title = track.title,
            artist = track.artist,
            coverUrl = coverUrl,
            coverPath = covers.cachedPath(coverUrl, PLAYBACK_COVER_PX),
            isPlaying = controller.isPlaying.value,
            positionMs = controller.currentPosition.value,
            durationMs = controller.duration.value
        )
    }

    private suspend fun restoredPlayback(): PlaybackSnapshot {
        val last = playerManager.loadLastTrack() ?: return PlaybackSnapshot()
        return PlaybackSnapshot(
            title = last.title,
            artist = last.artist,
            coverUrl = last.coverUrl,
            coverPath = covers.cachedPath(last.coverUrl, PLAYBACK_COVER_PX),
            positionMs = last.lastPositionMs,
            durationMs = last.durationMs
        )
    }

    private suspend fun restoredLyric(): LyricSnapshot {
        val last = playerManager.loadLastTrack() ?: return LyricSnapshot()
        return LyricSnapshot(title = last.title, artist = last.artist, current = last.title, next = last.artist)
    }

    private fun lyricOf(track: NowPlaying, isPlaying: Boolean, lines: List<LyricLine>, index: Int): LyricSnapshot {
        val base = LyricSnapshot(title = track.title, artist = track.artist, isPlaying = isPlaying)
        if (lines.isEmpty()) return base.copy(current = track.title, next = "暂无歌词")
        if (index !in lines.indices) return base.copy(current = track.title, next = textAt(lines, 0))
        return base.copy(
            previous = textAt(lines, index - 1),
            current = textAt(lines, index).ifBlank { "♪" },
            next = textAt(lines, index + 1),
            afterNext = textAt(lines, index + 2)
        )
    }

    private fun textAt(lines: List<LyricLine>, index: Int): String = lines.getOrNull(index)?.text?.trim().orEmpty()

    // 小组件刷新异常不能波及播放服务
    private suspend fun guard(label: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.e(TAG, "小组件${label}失败", e)
        }
    }
}
