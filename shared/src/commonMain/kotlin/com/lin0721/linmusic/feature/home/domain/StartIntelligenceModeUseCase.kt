package com.lin0721.linmusic.feature.home.domain

import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.feature.home.data.DailySong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

sealed interface IntelligenceStartResult {
    data object Started : IntelligenceStartResult
    data object NoRecommendation : IntelligenceStartResult
    data class Failed(val error: Throwable) : IntelligenceStartResult
}

fun DailySong.toIntelligenceSeed(): QueueItem =
    QueueItem(id, name, ar.joinToString("/") { it.name }, al.picUrl)

// 以种子曲目拉取心动推荐并起播
class StartIntelligenceModeUseCase(
    private val playbackRepository: PlaybackRepository,
    private val playbackController: PlaybackController
) {
    // requireRecommendations 为 false 时推荐为空也照常播放种子曲目
    operator fun invoke(seed: QueueItem, requireRecommendations: Boolean = false): Flow<IntelligenceStartResult> =
        playbackRepository.getIntelligenceSongs(seed.songId, 0).map { result ->
            result.fold(
                onSuccess = { tracks ->
                    if (requireRecommendations && tracks.isEmpty()) {
                        IntelligenceStartResult.NoRecommendation
                    } else {
                        val items = listOf(seed) + tracks.map { track ->
                            QueueItem(track.id, track.name, track.ar.joinToString("/") { it.name }, track.al.picUrl)
                        }
                        playbackController.setIntelligencePreferred(true)
                        playbackController.playQueue(items, 0, playContext = PlaybackController.CONTEXT_INTELLIGENCE)
                        IntelligenceStartResult.Started
                    }
                },
                onFailure = { IntelligenceStartResult.Failed(it) }
            )
        }
}
