package com.lin0721.linmusic.core.widget

import android.content.Context
import android.widget.Toast
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.lanlink.PlaybackTarget
import com.lin0721.linmusic.core.lanlink.RoutingPlaybackController
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.player.CurrentTrackLike
import com.lin0721.linmusic.core.player.MelodiaPlaybackService
import com.lin0721.linmusic.core.player.PlayerManager
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.feature.home.data.DailySong
import com.lin0721.linmusic.feature.home.data.HomeRepository
import com.lin0721.linmusic.feature.home.domain.IntelligenceStartResult
import com.lin0721.linmusic.feature.home.domain.StartIntelligenceModeUseCase
import com.lin0721.linmusic.feature.home.domain.toIntelligenceSeed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "WidgetCommandHandler"

// 点击回调运行在广播里，超时需留在系统时限内
private const val COMMAND_TIMEOUT_MS = 9_000L

// 执行小组件点击指令，播放服务未运行时按需拉起
class WidgetCommandHandler(
    private val context: Context,
    private val controller: RoutingPlaybackController,
    private val playerManager: PlayerManager,
    private val currentTrackLike: CurrentTrackLike,
    private val homeRepository: HomeRepository,
    private val userPreferences: UserPreferences,
    private val startIntelligenceMode: StartIntelligenceModeUseCase,
    private val resourceProvider: ResourceProvider
) {

    suspend fun togglePlay() = onCurrentTrack { controller.togglePlayPause() }

    suspend fun playPrevious() = onCurrentTrack { controller.playPrevious() }

    suspend fun playNext() = onCurrentTrack { controller.playNext() }

    suspend fun toggleLike() = onCurrentTrack {
        val songId = controller.nowPlaying.value?.songId ?: -1L
        currentTrackLike.toggle(songId).onFailure {
            AppLogger.w(TAG, "小组件切换喜欢失败", it)
            toast(it.toUserMessage(resourceProvider))
        }
    }

    suspend fun playDaily(songId: Long?) = startFromDaily { songs ->
        val items = songs.map { song ->
            QueueItem(song.id, song.name, song.ar.joinToString { it.name }, song.al.picUrl)
        }
        val index = songs.indexOfFirst { it.id == songId }.coerceAtLeast(0)
        controller.playQueue(items, index, AppI18n.current.system.widgetDailyLabel)
        null
    }

    suspend fun startHeartMode() = startFromDaily { songs ->
        val first = songs.first()
        when (val result = startIntelligenceMode(first.toIntelligenceSeed()).firstOrNull()) {
            IntelligenceStartResult.Started -> {
                toast(AppI18n.current.system.widgetHeartModeStarted(first.name))
                null
            }
            is IntelligenceStartResult.Failed -> result.error.toUserMessage(resourceProvider)
            else -> AppI18n.current.system.widgetHeartModeFailed
        }
    }

    private suspend fun onCurrentTrack(block: suspend () -> Unit) = guarded {
        playerManager.awaitQueueRestored()
        controller.initController()
        if (controller.nowPlaying.value == null) toast(AppI18n.current.system.widgetNoPlayableTrack) else block()
    }

    // start 返回错误提示，null 表示已起播
    private suspend fun startFromDaily(start: suspend (List<DailySong>) -> String?) {
        var pendingForeground = false
        var started = false
        try {
            guarded {
                val system = AppI18n.current.system
                if (userPreferences.activeUid.first() == null) {
                    toast(system.widgetLoginNeteaseFirst)
                    return@guarded
                }
                // 拉取日推前先占住前台资格
                if (controller.activeTarget.value !is PlaybackTarget.Remote && !controller.isPlaying.value) {
                    MelodiaPlaybackService.startForPendingPlay(context, system.widgetDailyLabel, "")
                    pendingForeground = true
                }
                playerManager.awaitQueueRestored()
                val result = homeRepository.getDailyRecommendSongs().firstOrNull()
                val songs = result?.getOrNull().orEmpty()
                val error = if (songs.isNotEmpty()) {
                    start(songs)
                } else {
                    result?.exceptionOrNull()?.toUserMessage(resourceProvider) ?: system.widgetDailyEmpty
                }
                if (error == null) started = true else toast(error)
            }
        } finally {
            if (pendingForeground && !started) MelodiaPlaybackService.stopPendingForeground(context)
        }
    }

    private suspend fun guarded(block: suspend () -> Unit) = withContext(Dispatchers.Main) {
        try {
            if (withTimeoutOrNull(COMMAND_TIMEOUT_MS) { block() } == null) toast(AppI18n.current.system.widgetActionTimeout)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.e(TAG, "执行小组件指令失败", e)
            toast(AppI18n.current.error.bizDefault)
        }
    }

    private fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
