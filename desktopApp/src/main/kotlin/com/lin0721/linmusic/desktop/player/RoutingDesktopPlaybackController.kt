package com.lin0721.linmusic.desktop.player

import com.lin0721.linmusic.core.dlna.DlnaCastManager
import com.lin0721.linmusic.core.lanlink.LanLinkRemoteCoordinator
import com.lin0721.linmusic.core.lanlink.PlaybackTarget
import com.lin0721.linmusic.core.lanlink.RoutingPlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// 桌面端播放路由控制器：继承共享路由能力并实现 DesktopPlaybackController，
// 将音量与提示消息按当前目标（联动对端 / DLNA 会话 / 本机）路由，而本机输出设备枚举仍固定指向本机播放器
class RoutingDesktopPlaybackController(
    private val localDesktopController: DesktopPlaybackController,
    coordinator: LanLinkRemoteCoordinator,
    scope: CoroutineScope,
    private val dlnaCastManager: DlnaCastManager? = null
) : RoutingPlaybackController(localDesktopController, coordinator, scope), DesktopPlaybackController {

    private val remoteController
        get() = coordinator.remoteController

    private val dlnaSessionState: StateFlow<com.lin0721.linmusic.core.dlna.DlnaCastSession?> =
        dlnaCastManager?.session ?: MutableStateFlow(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dlnaVolume: StateFlow<Int> = dlnaSessionState
        .flatMapLatest { session -> session?.volume ?: flowOf(-1) }
        .stateIn(scope, SharingStarted.Eagerly, -1)

    init {
        if (dlnaCastManager != null) {
            scope.launch {
                coordinator.activeTarget.collect { target ->
                    if (target is PlaybackTarget.Remote &&
                        dlnaCastManager.target.value is DlnaCastManager.CastTarget.Dlna
                    ) {
                        dlnaCastManager.stopCasting()
                    }
                }
            }
        }
    }

    override val volume: StateFlow<Int> =
        combine(
            activeTarget,
            localDesktopController.volume,
            remoteController.volume,
            dlnaSessionState,
            dlnaVolume
        ) { target, localVol, remoteVol, dlnaSession, dlnaVol ->
            when {
                target is PlaybackTarget.Remote -> remoteVol
                dlnaSession != null -> dlnaVol
                else -> localVol
            }
        }.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = when {
                activeTarget.value is PlaybackTarget.Remote -> remoteController.volume.value
                dlnaSessionState.value != null -> dlnaVolume.value
                else -> localDesktopController.volume.value
            }
        )

    override val lastAudibleVolume: StateFlow<Int> =
        combine(
            activeTarget,
            localDesktopController.lastAudibleVolume,
            remoteController.lastAudibleVolume,
            dlnaSessionState,
            dlnaVolume
        ) { target, localAudible, remoteAudible, dlnaSession, dlnaVol ->
            when {
                target is PlaybackTarget.Remote -> remoteAudible
                dlnaSession != null && dlnaVol > 0 -> dlnaVol
                else -> localAudible
            }
        }.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = if (activeTarget.value is PlaybackTarget.Remote) {
                remoteController.lastAudibleVolume.value
            } else {
                localDesktopController.lastAudibleVolume.value
            }
        )

    override fun setVolume(percent: Int) {
        if (activeTarget.value is PlaybackTarget.Remote) {
            remoteController.setVolume(percent)
        } else {
            val dlnaSession = dlnaSessionState.value
            if (dlnaSession != null) {
                dlnaSession.setVolume(percent)
            } else {
                localDesktopController.setVolume(percent)
            }
        }
    }

    override fun playNextNow(item: QueueItem, startPositionMs: Long) {
        super<RoutingPlaybackController>.playNextNow(item, startPositionMs)
    }

    override val messages: Flow<String> = merge(
        localDesktopController.messages,
        coordinator.messages,
        dlnaCastManager?.messages ?: emptyFlow()
    )

    val localUnavailableReason: String?
        get() = localDesktopController.unavailableReason

    override val unavailableReason: String?
        get() = if (activeTarget.value is PlaybackTarget.Remote || dlnaSessionState.value != null) {
            null
        } else {
            localDesktopController.unavailableReason
        }

    override val audioDevices: StateFlow<List<AudioDevice>>
        get() = localDesktopController.audioDevices

    override val audioDevice: StateFlow<String>
        get() = localDesktopController.audioDevice

    override fun refreshAudioDevices() {
        localDesktopController.refreshAudioDevices()
    }

    override fun setAudioDevice(name: String) {
        localDesktopController.setAudioDevice(name)
    }

    override fun release() {
        localDesktopController.release()
    }
}
