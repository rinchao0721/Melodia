package com.lin0721.linmusic.core.dlna

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.log.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.launch

private const val TAG = "DlnaCastManager"

class DlnaCastManager(
    private val streamOpener: DlnaStreamOpener? = null,
    private val multicastHook: DlnaMulticastHook = NoOpDlnaMulticastHook,
    private val beforeCastStart: suspend () -> Unit = {},
    private val soapClient: DlnaSoapApi = DlnaSoapClient(),
    private val discovery: DlnaDiscovery = DlnaDiscovery(multicastHook = multicastHook)
) {
    sealed interface CastTarget {
        data object None : CastTarget
        data class Dlna(val device: DlnaDevice) : CastTarget
    }

    val devices: StateFlow<List<DlnaDevice>> = discovery.devices
    val scanning: StateFlow<Boolean> = discovery.scanning

    private val _target = MutableStateFlow<CastTarget>(CastTarget.None)
    val target: StateFlow<CastTarget> = _target.asStateFlow()

    private val _session = MutableStateFlow<DlnaCastSession?>(null)
    val session: StateFlow<DlnaCastSession?> = _session.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _events = MutableSharedFlow<DlnaCastEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<DlnaCastEvent> = _events.asSharedFlow()

    // 投放会话独立于发现的生命周期：界面关闭设备面板会取消发现作用域，但投放必须继续
    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var eventJob: Job? = null

    fun startDiscovery(scope: CoroutineScope) {
        discovery.start(scope)
    }

    fun stopDiscovery() {
        discovery.stop()
    }

    fun refresh() {
        discovery.refresh()
    }

    suspend fun startCasting(device: DlnaDevice): Boolean {
        try {
            beforeCastStart()
        } catch (e: Exception) {
            AppLogger.w(TAG, "beforeCastStart 回调异常", e)
        }

        if (_session.value != null) {
            stopCasting()
        }

        val newSession = DlnaCastSession(
            device = device,
            scope = sessionScope,
            soapClient = soapClient,
            mediaServer = DlnaMediaServer(streamOpener = streamOpener)
        )

        val connected = try {
            newSession.connect()
        } catch (e: Exception) {
            AppLogger.w(TAG, "连接设备异常: ${device.friendlyName}", e)
            false
        }

        if (!connected) {
            runCatching { newSession.stopAndRelease() }
            _target.value = CastTarget.None
            _session.value = null
            _messages.tryEmit(AppI18n.current.player.audio.dlnaCannotConnect(device.friendlyName))
            return false
        }

        _session.value = newSession
        _target.value = CastTarget.Dlna(device)

        eventJob?.cancel()
        eventJob = sessionScope.launch {
            newSession.events
                .transformWhile { event ->
                    emit(event)
                    event !is DlnaCastEvent.Disconnected
                }
                .collect { event ->
                    _events.tryEmit(event)
                    if (event is DlnaCastEvent.Disconnected) {
                        val audio = AppI18n.current.player.audio
                        val msg = if (event.takenOver) {
                            audio.dlnaTakenOver(device.friendlyName)
                        } else {
                            audio.dlnaDisconnected(device.friendlyName)
                        }
                        _messages.tryEmit(msg)
                        // 不能调用 stopCasting：它会取消当前收集协程本身
                        if (_session.value === newSession) {
                            _session.value = null
                            _target.value = CastTarget.None
                        }
                        runCatching { newSession.stopAndRelease() }
                    }
                }
        }
        return true
    }

    suspend fun stopCasting() {
        eventJob?.cancel()
        eventJob = null
        val oldSession = _session.value
        _session.value = null
        _target.value = CastTarget.None
        if (oldSession != null) {
            runCatching { oldSession.stopAndRelease() }
        }
    }
}