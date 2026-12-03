package com.lin0721.linmusic.core.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

const val ACTION_OPEN_PLAYER_PAGE = "com.lin0721.linmusic.action.OPEN_PLAYER_PAGE"

// 桌面小组件拉起 App 后，由主界面消费一次并展开播放页
class PlayerPageRequests {

    private val _pendingOpenPlayer = MutableStateFlow(false)
    val pendingOpenPlayer: StateFlow<Boolean> = _pendingOpenPlayer.asStateFlow()

    fun requestOpenPlayer() {
        _pendingOpenPlayer.value = true
    }

    fun consumeOpenPlayer(): Boolean = _pendingOpenPlayer.getAndUpdate { false }
}
