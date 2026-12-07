package com.lin0721.linmusic.core.dlna

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.log.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "DlnaCastSession"
private const val POLL_PLAYING_MS = 1_000L
private const val POLL_INTERP_STEP_MS = 500L
private const val POLL_IDLE_MS = 3_000L
private const val POLL_VOLUME_MS = 5_000L
private const val VOLUME_THROTTLE_MS = 100L
private const val SEEK_AFTER_PLAY_WAIT_MS = 5_000L
private const val TRACK_END_MARGIN_MS = 1_500L

data class DlnaCastTrack(
    val id: String,
    val source: DlnaMediaSource,
    val mimeType: String?,
    val title: String,
    val artist: String,
    val album: String,
    val coverUrl: String?,
    val durationMs: Long?
)

sealed interface DlnaLoadResult {
    data object Success : DlnaLoadResult
    data class UnsupportedFormat(val mimeType: String) : DlnaLoadResult
    data class Failed(val reason: String) : DlnaLoadResult
}

sealed interface DlnaCastEvent {
    data object TrackEnded : DlnaCastEvent
    data class Disconnected(val lastPositionMs: Long, val takenOver: Boolean) : DlnaCastEvent
}

class DlnaCastSession(
    val device: DlnaDevice,
    private val scope: CoroutineScope,
    private val soapClient: DlnaSoapApi = DlnaSoapClient(),
    private val mediaServer: DlnaMediaServer = DlnaMediaServer(),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val delayFn: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) },
    private val localIpSelector: (String) -> String = { selectLocalIpForDevice(it) }
) {
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playWhenReady = MutableStateFlow(false)
    val playWhenReady: StateFlow<Boolean> = _playWhenReady.asStateFlow()

    private val _buffering = MutableStateFlow(false)
    val buffering: StateFlow<Boolean> = _buffering.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _volume = MutableStateFlow(-1)
    val volume: StateFlow<Int> = _volume.asStateFlow()

    private val _events = MutableSharedFlow<DlnaCastEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<DlnaCastEvent> = _events.asSharedFlow()

    private val generation = AtomicLong(0L)

    @Volatile
    private var sinkProtocols: List<String> = emptyList()

    @Volatile
    private var currentTrackToken: String? = null

    val currentTrackRequestCount: Int
        get() = currentTrackToken?.let { mediaServer.requestCount(it) } ?: 0

    @Volatile
    private var currentTrackDurationHintMs: Long? = null

    @Volatile
    private var lastTransportState: String? = null

    @Volatile
    private var wasPlaying: Boolean = false

    @Volatile
    private var userPausedOrStopped: Boolean = false

    @Volatile
    private var userInitiatedTransition: Boolean = false

    @Volatile
    private var trackEndedEmitted: Boolean = false

    @Volatile
    private var released: Boolean = false

    private var anchorPositionMs: Long = 0L
    private var anchorClockMs: Long = 0L
    private var lastKnownPositionMs: Long = 0L
    private var lastVolumePollClockMs: Long = 0L

    private var consecutiveStoppedCount: Int = 0
    private var consecutiveNetworkErrors: Int = 0
    private var consecutiveTakeoverCount: Int = 0

    private var pollingJob: Job? = null
    private var volumeThrottleJob: Job? = null

    @Volatile
    private var pendingVolume: Int = -1

    suspend fun connect(): Boolean {
        if (released) return false
        val localIp = localIpSelector(device.location)
        try {
            mediaServer.start(localIp)
        } catch (e: Exception) {
            AppLogger.w(TAG, "启动本地流转服务失败", e)
            return false
        }

        val info = soapClient.getTransportInfo(device.avTransportControlUrl)
        if (info !is DlnaSoapResult.Success) {
            mediaServer.stop()
            return false
        }

        device.connectionManagerUrl?.let { cmUrl ->
            val proto = soapClient.getProtocolInfo(cmUrl)
            if (proto is DlnaSoapResult.Success) {
                sinkProtocols = proto.value
            }
        }

        device.renderingControlUrl?.let { rcUrl ->
            val vol = soapClient.getVolume(rcUrl)
            if (vol is DlnaSoapResult.Success) {
                _volume.value = vol.value
            }
            lastVolumePollClockMs = clockMs()
        }

        startPollingLoop()
        return true
    }

    suspend fun load(
        track: DlnaCastTrack,
        startPositionMs: Long = 0L,
        playWhenReady: Boolean = true
    ): DlnaLoadResult {
        if (released) return DlnaLoadResult.Failed(AppI18n.current.connectivity.dlnaSessionReleased)

        val gen = generation.incrementAndGet()
        pollingJob?.cancel()
        pollingJob = null

        userInitiatedTransition = true
        userPausedOrStopped = !playWhenReady
        trackEndedEmitted = false
        wasPlaying = false
        consecutiveStoppedCount = 0
        consecutiveTakeoverCount = 0
        lastTransportState = null

        val safeStartMs = startPositionMs.coerceAtLeast(0L)
        currentTrackDurationHintMs = track.durationMs
        _playWhenReady.value = playWhenReady
        _buffering.value = playWhenReady
        _isPlaying.value = false
        _durationMs.value = track.durationMs ?: 0L
        _positionMs.value = safeStartMs
        anchorPositionMs = safeStartMs
        anchorClockMs = clockMs()
        lastKnownPositionMs = safeStartMs

        return try {
            val mime = track.mimeType?.takeIf { it.isNotBlank() }
                ?: mediaServer.probeMimeType(track.source)
                ?: "audio/mpeg"

            if (gen != generation.get() || released) {
                return DlnaLoadResult.Failed(AppI18n.current.connectivity.dlnaLoadCancelled)
            }

            if (sinkProtocols.isNotEmpty() && DlnaFormatPolicy.isSupported(sinkProtocols, mime) == false) {
                _buffering.value = false
                userInitiatedTransition = false
                return DlnaLoadResult.UnsupportedFormat(mime)
            }

            val ext = guessExtForTrack(mime, track.source)
            val audioUrl = mediaServer.register(track.source, mime, ext)
            val token = audioUrl.substringAfterLast("/m/").substringBefore('.')
            currentTrackToken = token

            val coverProxyUrl = track.coverUrl?.takeIf { it.isNotBlank() }?.let { cover ->
                val isPng = cover.contains(".png", ignoreCase = true)
                val coverExt = if (isPng) "png" else "jpg"
                val coverMime = if (isPng) "image/png" else "image/jpeg"
                mediaServer.register(DlnaMediaSource.Remote(cover), coverMime, coverExt)
            }

            val didl = DlnaDidl.buildAudioMetadata(
                url = audioUrl,
                title = track.title,
                artist = track.artist,
                album = track.album,
                albumArtUri = coverProxyUrl,
                mimeType = mime,
                durationMs = track.durationMs,
                itemId = track.id
            )

            loadOnDevice(track, safeStartMs, playWhenReady, gen, mime, audioUrl, didl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "加载曲目异常", e)
            _buffering.value = false
            userInitiatedTransition = false
            DlnaLoadResult.Failed(e.message ?: AppI18n.current.connectivity.dlnaLoadFailed)
        } finally {
            // 失败路径也要恢复轮询，否则后续掉线无法感知
            if (gen == generation.get() && !released) {
                startPollingLoop()
            }
        }
    }

    private suspend fun loadOnDevice(
        track: DlnaCastTrack,
        safeStartMs: Long,
        playWhenReady: Boolean,
        gen: Long,
        mime: String,
        audioUrl: String,
        didl: String
    ): DlnaLoadResult {
        if (gen != generation.get() || released) {
            return DlnaLoadResult.Failed(AppI18n.current.connectivity.dlnaLoadCancelled)
        }
        return run {
            // Stop（失败忽略）-> delay 200ms -> SetAVTransportURI
            runCatching { soapClient.stop(device.avTransportControlUrl) }
            delayFn(200L)
            if (gen != generation.get() || released) {
                return DlnaLoadResult.Failed(AppI18n.current.connectivity.dlnaLoadCancelled)
            }

            var setResult = soapClient.setAVTransportUri(device.avTransportControlUrl, audioUrl, didl)
            if (setResult is DlnaSoapResult.Failure.UpnpError && setResult.errorCode == 705) {
                runCatching { soapClient.stop(device.avTransportControlUrl) }
                delayFn(500L)
                if (gen != generation.get() || released) {
                    return DlnaLoadResult.Failed(AppI18n.current.connectivity.dlnaLoadCancelled)
                }
                setResult = soapClient.setAVTransportUri(device.avTransportControlUrl, audioUrl, didl)
            }

            if (setResult is DlnaSoapResult.Failure.UpnpError && setResult.errorCode == 714) {
                _buffering.value = false
                userInitiatedTransition = false
                return DlnaLoadResult.UnsupportedFormat(mime)
            }
            if (setResult !is DlnaSoapResult.Success) {
                _buffering.value = false
                userInitiatedTransition = false
                return DlnaLoadResult.Failed(describeSoapFailure(setResult))
            }

            if (playWhenReady) {
                val playResult = soapClient.play(device.avTransportControlUrl, speed = "1")
                if (playResult !is DlnaSoapResult.Success) {
                    _buffering.value = false
                    userInitiatedTransition = false
                    return DlnaLoadResult.Failed(describeSoapFailure(playResult))
                }
                if (safeStartMs > 3000L) {
                    waitUntilPlayingAndSeek(safeStartMs, gen)
                }
            }

            if (gen == generation.get() && !released) {
                userInitiatedTransition = false
            }
            DlnaLoadResult.Success
        }
    }

    suspend fun play() {
        if (released) return
        _playWhenReady.value = true
        userPausedOrStopped = false
        soapClient.play(device.avTransportControlUrl, speed = "1")
    }

    suspend fun pause() {
        if (released) return
        _playWhenReady.value = false
        userPausedOrStopped = true
        if (lastTransportState == "TRANSITIONING") return
        soapClient.pause(device.avTransportControlUrl)
    }

    suspend fun seekTo(ms: Long) {
        if (released) return
        val targetMs = ms.coerceAtLeast(0L)
        _positionMs.value = targetMs
        anchorPositionMs = targetMs
        anchorClockMs = clockMs()
        lastKnownPositionMs = targetMs
        if (lastTransportState == "TRANSITIONING") return
        soapClient.seek(device.avTransportControlUrl, DlnaTime.formatDlnaTime(targetMs))
    }

    fun setVolume(percent: Int) {
        if (released) return
        val rcUrl = device.renderingControlUrl ?: return
        val clamped = percent.coerceIn(0, 100)
        pendingVolume = clamped
        _volume.value = clamped
        if (volumeThrottleJob?.isActive == true) return
        volumeThrottleJob = scope.launch {
            delayFn(VOLUME_THROTTLE_MS)
            val targetVol = pendingVolume
            if (!released && targetVol >= 0) {
                soapClient.setVolume(rcUrl, targetVol)
            }
        }
    }

    suspend fun stopAndRelease() {
        if (released) return
        released = true
        userPausedOrStopped = true
        generation.incrementAndGet()
        pollingJob?.cancel()
        volumeThrottleJob?.cancel()
        runCatching { soapClient.stop(device.avTransportControlUrl) }
        mediaServer.stop()
    }

    private suspend fun waitUntilPlayingAndSeek(startMs: Long, expectedGen: Long) {
        val deadline = clockMs() + SEEK_AFTER_PLAY_WAIT_MS
        while (clockMs() < deadline && expectedGen == generation.get() && !released) {
            val info = soapClient.getTransportInfo(device.avTransportControlUrl)
            if (info is DlnaSoapResult.Success &&
                info.value.currentTransportState.equals("PLAYING", ignoreCase = true)
            ) {
                soapClient.seek(device.avTransportControlUrl, DlnaTime.formatDlnaTime(startMs))
                return
            }
            delayFn(250L)
        }
    }

    private fun startPollingLoop() {
        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch {
            while (isActive && !released) {
                val activePlayingOrTransitioning =
                    lastTransportState == "PLAYING" || lastTransportState == "TRANSITIONING"
                if (activePlayingOrTransitioning) {
                    delayFn(POLL_INTERP_STEP_MS)
                    if (!isActive || released) break
                    if (lastTransportState == "PLAYING") {
                        updateInterpolatedPosition()
                    }
                    delayFn(POLL_PLAYING_MS - POLL_INTERP_STEP_MS)
                } else {
                    delayFn(POLL_IDLE_MS)
                }
                if (!isActive || released) break
                pollOnce()
            }
        }
    }

    internal suspend fun pollOnce() {
        if (released) return
        val gen = generation.get()
        val transportRes = soapClient.getTransportInfo(device.avTransportControlUrl)
        val posRes = soapClient.getPositionInfo(device.avTransportControlUrl)

        if (gen != generation.get() || released) return

        if (transportRes is DlnaSoapResult.Failure.NetworkError) {
            consecutiveNetworkErrors++
            if (consecutiveNetworkErrors >= 3) {
                emitDisconnected(takenOver = false)
            }
            return
        }

        if (transportRes !is DlnaSoapResult.Success) return
        consecutiveNetworkErrors = 0

        val state = transportRes.value.currentTransportState.uppercase()
        val prevState = lastTransportState
        lastTransportState = state

        val now = clockMs()
        if (posRes is DlnaSoapResult.Success) {
            val pos = posRes.value
            val dur = pos.trackDurationMs?.takeIf { it > 0L } ?: currentTrackDurationHintMs ?: 0L
            if (dur > 0L) {
                _durationMs.value = dur
            }

            val token = currentTrackToken
            if (token != null && pos.trackUri.isNotBlank()) {
                if (!pos.trackUri.contains(token)) {
                    consecutiveTakeoverCount++
                    if (consecutiveTakeoverCount >= 2) {
                        emitDisconnected(takenOver = true)
                        return
                    }
                } else {
                    consecutiveTakeoverCount = 0
                }
            }

            val relMs = pos.relTimeMs
            if (relMs != null) {
                anchorPositionMs = relMs
                anchorClockMs = now
                lastKnownPositionMs = relMs
                _positionMs.value = relMs
            } else if (state == "PLAYING") {
                updateInterpolatedPosition()
            }
        } else if (state == "PLAYING") {
            updateInterpolatedPosition()
        }

        when (state) {
            "PLAYING" -> {
                _isPlaying.value = true
                _buffering.value = false
                wasPlaying = true
                consecutiveStoppedCount = 0
                if (userPausedOrStopped && _playWhenReady.value) {
                    userPausedOrStopped = false
                }
            }
            "TRANSITIONING" -> {
                _isPlaying.value = false
                _buffering.value = true
                consecutiveStoppedCount = 0
            }
            "PAUSED_PLAYBACK", "PAUSED" -> {
                _isPlaying.value = false
                _buffering.value = false
                wasPlaying = false
                consecutiveStoppedCount = 0
            }
            "STOPPED", "NO_MEDIA_PRESENT" -> {
                _isPlaying.value = false
                _buffering.value = false
                consecutiveStoppedCount++
            }
            else -> {
                _isPlaying.value = false
                _buffering.value = false
            }
        }

        evaluateTrackEnded(prevState, state)

        val rcUrl = device.renderingControlUrl
        if (rcUrl != null && now - lastVolumePollClockMs >= POLL_VOLUME_MS) {
            lastVolumePollClockMs = now
            val volRes = soapClient.getVolume(rcUrl)
            if (gen == generation.get() && !released && volRes is DlnaSoapResult.Success) {
                _volume.value = volRes.value
            }
        }
    }

    private fun updateInterpolatedPosition() {
        val elapsed = (clockMs() - anchorClockMs).coerceAtLeast(0L)
        val raw = anchorPositionMs + elapsed
        val dur = _durationMs.value
        val clamped = if (dur > 0L) raw.coerceAtMost(dur) else raw
        lastKnownPositionMs = clamped
        _positionMs.value = clamped
    }

    private fun evaluateTrackEnded(prevState: String?, currentState: String) {
        if (trackEndedEmitted || userPausedOrStopped || userInitiatedTransition || !wasPlaying) {
            return
        }
        val stoppedTwice = (currentState == "STOPPED" || currentState == "NO_MEDIA_PRESENT") &&
            consecutiveStoppedCount >= 2
        val dur = _durationMs.value
        val nearEndNonPlaying = dur > 0L &&
            lastKnownPositionMs >= dur - TRACK_END_MARGIN_MS &&
            currentState != "PLAYING" &&
            currentState != "TRANSITIONING" &&
            prevState != null

        if (stoppedTwice || nearEndNonPlaying) {
            trackEndedEmitted = true
            _events.tryEmit(DlnaCastEvent.TrackEnded)
        }
    }

    private fun emitDisconnected(takenOver: Boolean) {
        if (released) return
        released = true
        pollingJob?.cancel()
        volumeThrottleJob?.cancel()
        // released 置位后 stopAndRelease 会直接返回，服务端口必须在这里关掉
        runCatching { mediaServer.stop() }
        _isPlaying.value = false
        _buffering.value = false
        _events.tryEmit(
            DlnaCastEvent.Disconnected(
                lastPositionMs = lastKnownPositionMs,
                takenOver = takenOver
            )
        )
    }

    private fun guessExtForTrack(mime: String, source: DlnaMediaSource): String {
        val cleanMime = mime.substringBefore(';').trim().lowercase()
        val byMime = when (cleanMime) {
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/flac", "audio/x-flac" -> "flac"
            "audio/mp4", "audio/x-m4a", "audio/m4a" -> "m4a"
            "audio/aac" -> "aac"
            "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
            "audio/ogg", "application/ogg" -> "ogg"
            else -> ""
        }
        if (byMime.isNotEmpty()) return byMime
        val path = when (source) {
            is DlnaMediaSource.Remote -> source.url
            is DlnaMediaSource.LocalFile -> source.path
            is DlnaMediaSource.Platform -> source.uri
        }
        return path.substringBefore('?').substringAfterLast('.', "").lowercase()
            .filter { it.isLetterOrDigit() }
            .ifEmpty { "mp3" }
    }

    private fun describeSoapFailure(failure: DlnaSoapResult<*>): String = when (failure) {
        is DlnaSoapResult.Failure.UpnpError ->
            AppI18n.current.connectivity.dlnaUpnpError(failure.errorCode, failure.errorDescription)
        is DlnaSoapResult.Failure.HttpError -> "HTTP ${failure.httpCode}: ${failure.message}"
        is DlnaSoapResult.Failure.NetworkError -> failure.message
        is DlnaSoapResult.Failure.ParseError -> failure.message
        is DlnaSoapResult.Success<*> -> ""
    }

    companion object {
        internal fun selectLocalIpForDevice(deviceLocation: String): String {
            val candidates = DlnaDiscovery.findEligibleInterfaces()
            if (candidates.isEmpty()) return "127.0.0.1"

            val deviceAddr = runCatching {
                val host = URI(deviceLocation.trim()).host ?: return@runCatching null
                InetAddress.getByName(host) as? Inet4Address
            }.getOrNull()

            if (deviceAddr != null) {
                val deviceBytes = deviceAddr.address
                val sameSubnet = candidates.firstOrNull { candidate ->
                    val candBytes = candidate.ipv4Address.address
                    val prefixLen = candidate.networkInterface.interfaceAddresses
                        .firstOrNull { it.address == candidate.ipv4Address }
                        ?.networkPrefixLength
                        ?.toInt()
                        ?.takeIf { it in 1..32 }
                        ?: 24
                    isSameSubnet(candBytes, deviceBytes, prefixLen)
                }
                if (sameSubnet != null) {
                    return sameSubnet.ipv4Address.hostAddress ?: "127.0.0.1"
                }
            }
            return candidates.first().ipv4Address.hostAddress ?: "127.0.0.1"
        }

        private fun isSameSubnet(a: ByteArray, b: ByteArray, prefixLen: Int): Boolean {
            if (a.size != 4 || b.size != 4) return false
            val mask = if (prefixLen <= 0) 0 else (-1 shl (32 - prefixLen))
            val intA = ((a[0].toInt() and 0xFF) shl 24) or
                ((a[1].toInt() and 0xFF) shl 16) or
                ((a[2].toInt() and 0xFF) shl 8) or
                (a[3].toInt() and 0xFF)
            val intB = ((b[0].toInt() and 0xFF) shl 24) or
                ((b[1].toInt() and 0xFF) shl 16) or
                ((b[2].toInt() and 0xFF) shl 8) or
                (b[3].toInt() and 0xFF)
            return (intA and mask) == (intB and mask)
        }
    }
}