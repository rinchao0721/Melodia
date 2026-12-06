package com.lin0721.linmusic.feature.listentogether.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.listentogether.ListenTogetherSession
import com.lin0721.linmusic.core.listentogether.ListenTogetherState
import com.lin0721.linmusic.core.listentogether.RoomTrackResolver
import com.lin0721.linmusic.core.listentogether.domain.ListenTogetherInvite
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.player.NowPlaying
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// 房间队列展示与解析的条数上限
internal const val ROOM_TRACK_LIMIT = 100

sealed interface JoinInviteEvent {
    data class Joined(val inviterId: Long) : JoinInviteEvent
    data class NeedLeaveCurrent(val roomId: String, val inviterId: Long) : JoinInviteEvent
    data class Failed(val message: String) : JoinInviteEvent
}

class ListenTogetherViewModel(
    private val session: ListenTogetherSession,
    private val controller: PlaybackController,
    private val resolver: RoomTrackResolver,
    private val userPreferences: UserPreferences,
    private val resourceProvider: ResourceProvider
) : ViewModel() {

    val state: StateFlow<ListenTogetherState> = session.state
    val nowPlaying: StateFlow<NowPlaying?> = controller.nowPlaying
    val position: StateFlow<Long> = controller.currentPosition
    val duration: StateFlow<Long> = controller.duration

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    // 房间队列曲目；解析失败时为空，界面退化为只显示数量
    private val _roomTracks = MutableStateFlow<List<QueueItem>>(emptyList())
    val roomTracks: StateFlow<List<QueueItem>> = _roomTracks.asStateFlow()

    // 房间页是否展开，供播放页标题与房间页入口共用
    private val _roomOpen = MutableStateFlow(false)
    val roomOpen: StateFlow<Boolean> = _roomOpen.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _joinEvents = MutableSharedFlow<JoinInviteEvent>(extraBufferCapacity = 4)
    val joinEvents: SharedFlow<JoinInviteEvent> = _joinEvents.asSharedFlow()

    init {
        // 轮询每轮都会刷新状态，只在 id 列表变化时才拉歌曲详情
        viewModelScope.launch {
            session.state
                .map { if (it.active) it.roomSongIds.take(ROOM_TRACK_LIMIT) else emptyList() }
                .distinctUntilChanged()
                .collectLatest { ids ->
                    _roomTracks.value = if (ids.isEmpty()) emptyList() else resolveTracks(ids)
                }
        }
        // 会话结束时收起房间页
        viewModelScope.launch {
            session.state.map { it.active }.distinctUntilChanged().collect { active -> if (!active) _roomOpen.value = false }
        }
    }

    fun openRoom() {
        if (session.state.value.active) _roomOpen.value = true
    }

    fun closeRoom() {
        _roomOpen.value = false
    }

    // 进入入口时接回服务端仍存在的房间，失败不打扰用户
    fun resumeExisting() {
        if (session.state.value.active) return
        viewModelScope.launch { runCatching { session.resumeExisting() } }
    }

    // 以当前播放队列中的网易云歌曲建房；成功后返回邀请文案
    fun startRoom(onCreated: (String) -> Unit) {
        if (_busy.value || session.state.value.active) return
        // 房间队列默认为空，靠成员手动添加；建房接口要求非空，只带上当前歌曲作为起播曲目
        val currentQueueItem = controller.queue.value.getOrNull(controller.currentIndex.value)
        val current = if (currentQueueItem != null) {
            if (ListenTogetherSession.isTrackSupported(currentQueueItem)) currentQueueItem.songId else null
        } else {
            controller.nowPlaying.value?.songId?.takeIf { it > 0L }
        }
        if (current == null) {
            _messages.tryEmit(AppI18n.current.social.listenTogether.toastPlayNeteaseFirst)
            return
        }
        val ids = listOf(current)
        viewModelScope.launch {
            _busy.value = true
            try {
                session.createRoom(ids)
                    .onSuccess { room -> onCreated(inviteText(room.id, selfUid())) }
                    .onFailure { _messages.tryEmit(it.toUserMessage(resourceProvider)) }
            } finally {
                _busy.value = false
            }
        }
    }

    fun joinByInvite(text: String) {
        if (_busy.value) return
        val target = ListenTogetherInvite.parse(text)
        if (target == null) {
            _messages.tryEmit(AppI18n.current.social.listenTogether.toastInvalidInviteText)
            return
        }
        joinInviteInternal(target.roomId, target.inviterId, emitToast = true)
    }

    fun joinInvite(roomId: String, inviterId: Long) {
        if (_busy.value) return
        joinInviteInternal(roomId, inviterId, emitToast = false)
    }

    fun leaveAndJoin(roomId: String, inviterId: Long) {
        if (_busy.value) return
        val id = roomId.trim()
        if (id.isEmpty() || inviterId < 0L) {
            _joinEvents.tryEmit(JoinInviteEvent.Failed(AppI18n.current.social.listenTogether.errorInvalidInvite))
            return
        }
        viewModelScope.launch {
            _busy.value = true
            try {
                val leaveResult = session.leave()
                if (leaveResult.isFailure) {
                    _joinEvents.tryEmit(
                        JoinInviteEvent.Failed(leaveResult.exceptionOrNull()!!.toUserMessage(resourceProvider))
                    )
                    return@launch
                }
                session.joinRoom(id, inviterId)
                    .onSuccess { _joinEvents.tryEmit(JoinInviteEvent.Joined(inviterId)) }
                    .onFailure { _joinEvents.tryEmit(JoinInviteEvent.Failed(it.toUserMessage(resourceProvider))) }
            } finally {
                _busy.value = false
            }
        }
    }

    private fun joinInviteInternal(roomId: String, inviterId: Long, emitToast: Boolean) {
        val id = roomId.trim()
        if (id.isEmpty() || inviterId < 0L) {
            val msg = AppI18n.current.social.listenTogether.errorInvalidInvite
            _joinEvents.tryEmit(JoinInviteEvent.Failed(msg))
            if (emitToast) _messages.tryEmit(msg)
            return
        }
        val current = session.state.value
        if (current.active) {
            if (current.roomId == id) {
                _joinEvents.tryEmit(JoinInviteEvent.Joined(inviterId))
            } else {
                _joinEvents.tryEmit(JoinInviteEvent.NeedLeaveCurrent(id, inviterId))
            }
            return
        }
        viewModelScope.launch {
            _busy.value = true
            try {
                session.joinRoom(id, inviterId)
                    .onSuccess {
                        _joinEvents.tryEmit(JoinInviteEvent.Joined(inviterId))
                        if (emitToast) _messages.tryEmit(AppI18n.current.social.listenTogether.toastJoinedFollowing)
                    }
                    .onFailure {
                        val msg = it.toUserMessage(resourceProvider)
                        _joinEvents.tryEmit(JoinInviteEvent.Failed(msg))
                        if (emitToast) _messages.tryEmit(msg)
                    }
            } finally {
                _busy.value = false
            }
        }
    }

    fun leave() {
        viewModelScope.launch {
            session.leave().onFailure { _messages.tryEmit(it.toUserMessage(resourceProvider)) }
        }
    }

    // 所有成员都可点播房间队列，其他人随之跟随；本地已有该曲目就跳转，否则追加后播放，不整份替换本地队列
    fun playRoomTrack(index: Int) {
        if (!session.state.value.active) return
        val track = _roomTracks.value.getOrNull(index) ?: return
        val existing = controller.queue.value.indexOfFirst { it.songId == track.songId }
        if (existing >= 0) {
            controller.playAtIndex(existing)
        } else {
            controller.appendToQueue(listOf(track))
            val appended = controller.queue.value.indexOfFirst { it.songId == track.songId }
            if (appended >= 0) controller.playAtIndex(appended)
        }
    }

    fun setAllowMemberControl(allowed: Boolean) = session.setAllowMemberControl(allowed)

    // 把歌曲追加到房间队列末尾，任何成员都可点歌
    fun addToRoomQueue(songIds: List<Long>, onResult: (String) -> Unit = { _messages.tryEmit(it) }) {
        if (!session.state.value.active) return
        val s = AppI18n.current.social.listenTogether
        if (songIds.isNotEmpty() && songIds.none { it > 0L }) {
            onResult(s.toastOnlyNeteaseTracksAddable)
            return
        }
        viewModelScope.launch {
            session.addToRoomQueue(songIds)
                .onSuccess { added ->
                    val latest = AppI18n.current.social.listenTogether
                    onResult(if (added > 0) latest.toastAddedToRoomQueue else latest.toastAlreadyInRoomQueue)
                }
                .onFailure { onResult(it.toUserMessage(resourceProvider)) }
        }
    }

    // 当前房间的邀请文案，不在房间内返回空串
    suspend fun currentInviteText(): String {
        val roomId = session.state.value.roomId ?: return ""
        return inviteText(roomId, selfUid())
    }

    private suspend fun resolveTracks(ids: List<Long>): List<QueueItem> = try {
        val resolved = resolver.resolve(ids).associateBy { it.songId }
        ids.mapNotNull { resolved[it] }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppLogger.w("ListenTogether", "房间队列解析失败", e)
        emptyList()
    }

    private fun currentSongName(): String? =
        controller.nowPlaying.value?.title?.takeIf { it.isNotBlank() }
            ?: controller.currentQueueItem.value?.title?.takeIf { it.isNotBlank() }

    private fun inviteText(roomId: String, uid: Long): String =
        ListenTogetherInvite.format(roomId, uid, currentSongName())

    private suspend fun selfUid(): Long = userPreferences.userProfile.first()?.uid ?: 0L
}
