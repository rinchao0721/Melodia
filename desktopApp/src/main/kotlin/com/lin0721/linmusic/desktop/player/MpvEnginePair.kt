package com.lin0721.linmusic.desktop.player

import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.player.CrossfadePolicy
import com.lin0721.linmusic.core.player.LoudnessPolicy
import com.lin0721.linmusic.desktop.player.mpv.LibMpv
import com.lin0721.linmusic.desktop.player.mpv.MpvGainFilter
import com.lin0721.linmusic.desktop.player.mpv.MpvAudioInfo
import com.lin0721.linmusic.desktop.player.mpv.MpvEngine
import java.io.File
import java.util.concurrent.CountDownLatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "MpvEnginePair"
private const val RAMP_STEP_MS = 20L

// af-command 原地调参的步进
private const val GAIN_STEP_MS = 50L

// 等渐出引擎读完的最长时间，录制读完才完整
private const val OUTGOING_DRAIN_TIMEOUT_MS = 2_500L
private const val OUTGOING_DRAIN_POLL_MS = 50L

private const val DELETE_ATTEMPTS = 30
private const val DELETE_RETRY_MS = 100L

// tag 为歌曲 id
internal class RecordRequest(val tag: Long, val path: String)

// 备用引擎预载下一首，交叉淡化时与主引擎换角色，事件只转发主引擎的
// onRecordingFinished 在无拖动自然播完后回调，临时文件此时可能仍被 mpv 占用
internal class MpvEnginePair(
    private val listener: MpvEngine.Listener,
    private val scope: CoroutineScope,
    private val engineOptions: Map<String, String> = emptyMap(),
    private val onRecordingFinished: (tag: Long, path: String) -> Unit = { _, _ -> }
) {

    private inner class Slot : MpvEngine.Listener {
        lateinit var engine: MpvEngine

        @Volatile var position = 0L
        @Volatile var duration = 0L
        @Volatile var loaded = false
        @Volatile var ended = false
        @Volatile var audioInfo: MpvAudioInfo? = null

        // 拖动过的录制不完整
        @Volatile var record: RecordRequest? = null
        @Volatile var seeked = false

        // 滤镜当前增益 (dB)，为空表示未安装
        @Volatile var gainDb: Double? = null

        private val isActive: Boolean get() = this === active

        fun resetProgress() {
            position = 0L
            duration = 0L
            loaded = false
            ended = false
            audioInfo = null
        }

        // 停引擎后 mpv 异步释放文件，删除需要重试直到释放
        fun discardRecord() {
            val request = record ?: return
            record = null
            engine.stop()
            deleteWhenReleased(File(request.path))
        }

        override fun onPositionChanged(positionMs: Long) {
            position = positionMs
            if (isActive) listener.onPositionChanged(positionMs)
        }

        override fun onDurationChanged(durationMs: Long) {
            duration = durationMs
            if (isActive) listener.onDurationChanged(durationMs)
        }

        override fun onPauseChanged(paused: Boolean) {
            if (isActive) listener.onPauseChanged(paused)
        }

        override fun onFileLoaded() {
            loaded = true
            if (isActive) {
                startFadeInIfNeeded()
                listener.onFileLoaded()
            }
        }

        override fun onAudioInfoChanged(info: MpvAudioInfo) {
            audioInfo = info
            if (isActive) listener.onAudioInfoChanged(info)
        }

        override fun onEnded(isError: Boolean) {
            ended = true
            val request = record
            if (request != null) {
                if (!isError && !seeked) {
                    record = null
                    onRecordingFinished(request.tag, request.path)
                } else {
                    discardRecord()
                }
            }
            if (isActive) {
                if (fadeInJob != null) scope.launch { cancelFadeIn(restoreVolume = true) }
                listener.onEnded(isError)
            }
        }

        override fun onAudioOutputFailed() {
            ended = true
            discardRecord()
            if (isActive) {
                if (fadeInJob != null) scope.launch { cancelFadeIn(restoreVolume = true) }
                listener.onAudioOutputFailed()
            }
        }
    }

    // 构造期立即校验 libmpv 可用性以保留 SilentPlaybackController 回退，实例创建放到后台线程预热
    private val mpv: LibMpv = LibMpv.load()
    private val activeInitLatch = CountDownLatch(1)
    private val stateLock = Any()
    @Volatile private var initError: Throwable? = null
    @Volatile private var released = false

    // 初始化期间事件线程可能先于赋值回调，视为非主引擎丢弃
    @Volatile private var active: Slot? = null
    private var spare: Slot? = null
    private var spareArmed = false
    private var spareUnavailable = false
    private var rampJob: Job? = null
    private var fadeInJob: Job? = null
    @Volatile private var pendingFadeInMs = 0L
    private var gainJob: Job? = null
    private var userVolume = 100.0
    private var deviceName: String? = null

    // 独占时设备只能被一个实例打开，不创建备用引擎
    @Volatile
    var exclusive = false
        private set

    private val activeSlot: Slot get() = awaitActiveSlot()

    init {
        Thread({
            try {
                val slot = newSlot()
                var releaseNow = false
                synchronized(stateLock) {
                    if (released) {
                        releaseNow = true
                    } else {
                        slot.engine.setVolume(userVolume)
                        if (exclusive) slot.engine.setExclusive(true)
                        deviceName?.let { slot.engine.setAudioDevice(it) }
                        active = slot
                    }
                }
                if (releaseNow) slot.engine.release()
            } catch (e: Throwable) {
                initError = e
                AppLogger.e(TAG, "mpv 主引擎异步初始化失败", e)
            } finally {
                activeInitLatch.countDown()
            }
        }, "mpv-init").apply {
            isDaemon = true
            start()
        }
    }

    private fun awaitActiveSlot(): Slot {
        activeInitLatch.await()
        initError?.let { throw it }
        return checkNotNull(active)
    }

    val isFading: Boolean get() = rampJob != null || fadeInJob != null

    // 仅测试用
    internal fun volumes(): Pair<Double?, Double?> = activeSlot.engine.volume() to spare?.engine?.volume()

    // 仅测试用：主引擎的 af 属性与记录的增益
    internal fun gainState(): Pair<String?, Double?> = activeSlot.engine.audioFilter() to activeSlot.gainDb

    val spareReady: Boolean get() = spareArmed && spare?.let { it.loaded && it.duration > 0L } == true

    private fun newSlot(): Slot {
        val slot = Slot()
        slot.engine = MpvEngine.createWith(slot, engineOptions, mpv)
        return slot
    }

    // 从中途起播的录制必然不完整，不应传 record
    fun load(
        url: String,
        startMs: Long,
        record: RecordRequest? = null,
        gainDb: Double? = null,
        fadeInMs: Long = 0L,
        paused: Boolean = false
    ) {
        reset()
        gainJob?.cancel()
        gainJob = null
        val slot = activeSlot
        slot.discardRecord()
        slot.resetProgress()
        slot.record = record
        slot.seeked = false
        installGain(slot, gainDb)
        pendingFadeInMs = fadeInMs.coerceAtLeast(0L)
        slot.engine.setVolume(if (pendingFadeInMs > 0L) 0.0 else userVolume)
        slot.engine.load(url, startMs, paused = paused, recordPath = record?.path)
    }

    private fun installGain(slot: Slot, gainDb: Double?) {
        slot.gainDb = gainDb
        slot.engine.setTrackGainFilter(gainDb)
    }

    // 播放中修正主引擎增益；gainDb 为空时移除滤镜
    fun setTrackGain(gainDb: Double?) {
        val slot = active ?: if (gainDb == null) return else awaitActiveSlot()
        gainJob?.cancel()
        gainJob = null
        if (gainDb == null) {
            if (slot.gainDb != null) installGain(slot, null)
            return
        }
        val from = slot.gainDb ?: 0.0.also { installGain(slot, it) }
        if (from == gainDb) return
        gainJob = scope.launch {
            val startedAt = System.nanoTime()
            while (true) {
                val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000.0
                val progress = MpvGainFilter.rampProgress(elapsedMs, LoudnessPolicy.RAMP_MS)
                val step = MpvGainFilter.interpolateGainDb(from, gainDb, progress)
                if (!slot.engine.tryLiveTrackGain(step)) {
                    // 逐步替换会反复重建滤镜链
                    slot.gainDb = gainDb
                    slot.engine.replaceTrackGain(gainDb)
                    break
                }
                slot.gainDb = step
                if (progress >= 1.0) break
                delay(GAIN_STEP_MS)
            }
            gainJob = null
        }
    }

    // 主引擎已载入文件的标签值
    fun activeMetadata(key: String): String? = activeSlot.engine.metadataValue(key)

    // 当前出声主引擎的流与输出参数快照
    fun activeAudioInfo(): MpvAudioInfo? = activeSlot.audioInfo ?: activeSlot.engine.currentAudioInfo()

    fun setPaused(paused: Boolean) {
        // 淡化期间暂停：直接收尾，避免恢复后音量跳变
        if (paused) reset()
        activeSlot.engine.setPaused(paused)
    }

    fun seekTo(positionMs: Long) {
        activeSlot.seeked = true
        activeSlot.engine.seekTo(positionMs)
    }

    fun stop() {
        reset()
        activeSlot.discardRecord()
        activeSlot.engine.stop()
    }

    fun setVolume(percent: Int) {
        val targetVolume = percent.toDouble()
        // 用户手动调音量时立即结束启动淡入
        cancelFadeIn(restoreVolume = false)
        val slot = synchronized(stateLock) {
            userVolume = targetVolume
            active
        }
        if (slot != null && rampJob == null) slot.engine.setVolume(targetVolume)
    }

    fun audioDevices(): List<AudioDevice> = activeSlot.engine.audioDevices()

    fun setAudioDevice(name: String): Boolean {
        val slot = activeSlot
        val ok = slot.engine.setAudioDevice(name)
        if (ok) {
            synchronized(stateLock) { deviceName = name }
            spare?.engine?.setAudioDevice(name)
        }
        return ok
    }

    // 开启时收尾淡化并释放备用引擎，暂停或预载中的备用引擎同样占着设备
    fun setExclusive(enabled: Boolean) {
        val slot = synchronized(stateLock) {
            exclusive = enabled
            active
        }
        if (enabled) {
            reset()
            spare?.let { spareSlot ->
                spare = null
                spareSlot.discardRecord()
                scope.launch(Dispatchers.IO) { spareSlot.engine.release() }
            }
        }
        slot?.engine?.setExclusive(enabled)
    }

    // 静音预载并停在 startMs，失败返回 false；从中途起播的录制必然不完整，不应传 record
    fun prepareSpare(url: String, record: RecordRequest? = null, startMs: Long = 0L, gainDb: Double? = null): Boolean {
        if (exclusive || spareUnavailable || rampJob != null) return false
        val slot = spare ?: try {
            newSlot().also { created ->
                spare = created
                deviceName?.let { created.engine.setAudioDevice(it) }
            }
        } catch (e: LinkageError) {
            return markSpareUnavailable(e)
        } catch (e: IllegalStateException) {
            return markSpareUnavailable(e)
        }
        slot.discardRecord()
        slot.resetProgress()
        slot.record = record
        slot.seeked = false
        installGain(slot, gainDb)
        slot.engine.setVolume(0.0)
        slot.engine.load(url, startMs, paused = true, recordPath = record?.path)
        spareArmed = true
        return true
    }

    private fun deleteWhenReleased(file: File) {
        scope.launch(Dispatchers.IO) {
            repeat(DELETE_ATTEMPTS) {
                if (!file.exists() || file.delete()) return@launch
                delay(DELETE_RETRY_MS)
            }
        }
    }

    private fun markSpareUnavailable(e: Throwable): Boolean {
        AppLogger.w(TAG, "备用引擎创建失败，淡入淡出不可用", e)
        spareUnavailable = true
        return false
    }

    fun discardSpare() {
        spareArmed = false
        spare?.discardRecord()
        spare?.engine?.stop()
    }

    // 备用引擎升为主引擎并开始交叉，返回新主引擎的进度与时长；未就绪返回 null
    fun promote(fadeMs: Long): Pair<Long, Long>? {
        val incoming = spare?.takeIf { spareArmed && it.loaded } ?: return null
        cancelFadeIn(restoreVolume = false)
        val outgoing = activeSlot
        spare = outgoing
        active = incoming
        spareArmed = false
        gainJob?.cancel()
        gainJob = null
        incoming.engine.setPaused(false)
        rampJob = scope.launch { ramp(outgoing, incoming, fadeMs) }
        return incoming.position to incoming.duration
    }

    private fun startFadeInIfNeeded() {
        val fadeMs = pendingFadeInMs
        if (fadeMs <= 0L) return
        pendingFadeInMs = 0L
        fadeInJob?.cancel()
        val slot = activeSlot
        fadeInJob = scope.launch {
            val startedAt = System.nanoTime()
            while (true) {
                val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000.0
                val progress = (elapsedMs / fadeMs).coerceIn(0.0, 1.0).toFloat()
                slot.engine.setVolume(userVolume * CrossfadePolicy.fadeInGain(progress))
                if (progress >= 1f) break
                delay(RAMP_STEP_MS)
            }
            slot.engine.setVolume(userVolume)
            fadeInJob = null
        }
    }

    private fun cancelFadeIn(restoreVolume: Boolean) {
        pendingFadeInMs = 0L
        fadeInJob?.cancel()
        fadeInJob = null
        if (restoreVolume) active?.engine?.setVolume(userVolume)
    }

    // 等功率交叉；录制缓存时渐出引擎多等它读完再停止
    private suspend fun ramp(outgoing: Slot, incoming: Slot, fadeMs: Long) {
        val startedAt = System.nanoTime()
        while (true) {
            val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000.0
            val progress = (elapsedMs / fadeMs).coerceIn(0.0, 1.0).toFloat()
            outgoing.engine.setVolume(userVolume * CrossfadePolicy.fadeOutGain(progress, 1f))
            incoming.engine.setVolume(userVolume * CrossfadePolicy.fadeInGain(progress))
            if (progress >= 1f) break
            delay(RAMP_STEP_MS)
        }
        incoming.engine.setVolume(userVolume)
        if (outgoing.record != null && !outgoing.seeked) {
            withTimeoutOrNull(OUTGOING_DRAIN_TIMEOUT_MS) {
                while (!outgoing.ended) delay(OUTGOING_DRAIN_POLL_MS)
            }
        }
        outgoing.discardRecord()
        outgoing.engine.stop()
        rampJob = null
    }

    private fun reset() {
        cancelFadeIn(restoreVolume = false)
        rampJob?.cancel()
        rampJob = null
        spareArmed = false
        spare?.discardRecord()
        spare?.engine?.stop()
        active?.engine?.setVolume(userVolume)
    }

    fun release() {
        synchronized(stateLock) {
            released = true
        }
        activeInitLatch.await()
        reset()
        active?.engine?.release()
        spare?.engine?.release()
    }
}
