package com.lin0721.linmusic.desktop.player.mpv

import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.desktop.player.AUTO_AUDIO_DEVICE
import com.lin0721.linmusic.desktop.player.AudioDevice
import com.lin0721.linmusic.desktop.player.parseAudioDevices
import com.sun.jna.Pointer
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToLong

private const val TAG = "MpvEngine"

private const val OBSERVE_TIME_POS = 1L
private const val OBSERVE_DURATION = 2L
private const val OBSERVE_PAUSE = 3L
private const val OBSERVE_AUDIO_CODEC = 4L
private const val OBSERVE_AUDIO_PARAMS = 5L
private const val OBSERVE_AUDIO_OUT_PARAMS = 6L
private const val OBSERVE_AUDIO_BITRATE = 7L
private const val OBSERVE_CURRENT_AO = 8L
private const val OBSERVE_AUDIO_DEVICE = 9L
private const val OBSERVE_TRACK_LIST = 10L
private const val OBSERVE_PAUSED_FOR_CACHE = 11L

private const val CACHE_STALL_WARN_MS = 10_000L

// 纯音频播放内核：只负责“播这个地址/暂停/跳转/音量”，队列与取地址由上层决定
// 仅测试用：初始化前写入的额外选项
class MpvEngine private constructor(
    private val listener: Listener,
    extraOptions: Map<String, String>,
    private val mpv: LibMpv
) {

    constructor(listener: Listener, extraOptions: Map<String, String> = emptyMap()) : this(
        listener,
        extraOptions,
        LibMpv.load()
    )

    internal companion object {
        internal fun createWith(
            listener: Listener,
            extraOptions: Map<String, String>,
            mpv: LibMpv
        ): MpvEngine = MpvEngine(listener, extraOptions, mpv)
    }

    interface Listener {
        fun onPositionChanged(positionMs: Long)
        fun onDurationChanged(durationMs: Long)
        fun onPauseChanged(paused: Boolean)
        fun onFileLoaded()
        fun onAudioInfoChanged(info: MpvAudioInfo) = Unit

        // 自然播完或解码失败；主动 stop/替换文件不回调
        fun onEnded(isError: Boolean)

        // 打不开输出设备（独占被占用、设备不支持等），文件随之结束
        fun onAudioOutputFailed() = onEnded(isError = true)
    }

    private val ctx: Pointer = mpv.mpv_create() ?: throw IllegalStateException("mpv_create 返回空句柄")
    private val running = AtomicBoolean(true)
    private val eventThread: Thread
    @Volatile private var lastAudioInfo: MpvAudioInfo? = null
    @Volatile private var cachedDeviceListJson: String? = null
    @Volatile private var afCommandUsable = true
    @Volatile private var currentHost: String = ""
    private var cacheStallStartMs = 0L
    private var cacheStallWarned = false

    init {
        setOption("vid", "no")
        setOption("video", "no")
        setOption("terminal", "no")
        setOption("idle", "yes")
        setOption("audio-display", "no")
        setOption("keep-open", "no")
        // 在线播放的读取缓存默认前向 150MiB、后向 50MiB，两个实例并存时占用可观；单曲文件通常远小于此
        setOption("demuxer-max-bytes", "32MiB")
        setOption("demuxer-max-back-bytes", "16MiB")
        extraOptions.forEach { (name, value) -> setOption(name, value) }
        check(mpv.mpv_initialize(ctx) >= 0) { "mpv_initialize 失败" }
        mpv.mpv_observe_property(ctx, OBSERVE_TIME_POS, "time-pos", MpvConst.FORMAT_DOUBLE)
        mpv.mpv_observe_property(ctx, OBSERVE_DURATION, "duration", MpvConst.FORMAT_DOUBLE)
        mpv.mpv_observe_property(ctx, OBSERVE_PAUSE, "pause", MpvConst.FORMAT_FLAG)
        mpv.mpv_observe_property(ctx, OBSERVE_AUDIO_CODEC, "audio-codec-name", MpvConst.FORMAT_NONE)
        mpv.mpv_observe_property(ctx, OBSERVE_AUDIO_PARAMS, "audio-params", MpvConst.FORMAT_NONE)
        mpv.mpv_observe_property(ctx, OBSERVE_AUDIO_OUT_PARAMS, "audio-out-params", MpvConst.FORMAT_NONE)
        mpv.mpv_observe_property(ctx, OBSERVE_AUDIO_BITRATE, "audio-bitrate", MpvConst.FORMAT_NONE)
        mpv.mpv_observe_property(ctx, OBSERVE_CURRENT_AO, "current-ao", MpvConst.FORMAT_NONE)
        mpv.mpv_observe_property(ctx, OBSERVE_AUDIO_DEVICE, "audio-device", MpvConst.FORMAT_NONE)
        mpv.mpv_observe_property(ctx, OBSERVE_TRACK_LIST, "track-list", MpvConst.FORMAT_NONE)
        mpv.mpv_observe_property(ctx, OBSERVE_PAUSED_FOR_CACHE, "paused-for-cache", MpvConst.FORMAT_FLAG)
        eventThread = Thread(::eventLoop, "mpv-events").apply {
            isDaemon = true
            start()
        }
    }

    // paused 为真时载入后停在开头，用于预载
    // recordPath 非空时把读到的流录成该文件（容器由扩展名决定），空串关闭录制
    fun load(url: String, startMs: Long, paused: Boolean = false, recordPath: String? = null) {
        lastAudioInfo = null
        currentHost = hostOf(url)
        setProperty("stream-record", recordPath.orEmpty())
        // start 为全局选项，对下一个载入的文件生效
        setProperty("start", if (startMs > 0) "+${startMs / 1000.0}" else "none")
        setProperty("pause", if (paused) "yes" else "no")
        command("loadfile", url, "replace")
    }

    // 分析用：start 按 mpv 语法给出，如 "+12.5" 或 "25%"
    fun loadSegment(url: String, start: String) {
        lastAudioInfo = null
        currentHost = hostOf(url)
        setProperty("stream-record", "")
        setProperty("start", start)
        setProperty("pause", "no")
        command("loadfile", url, "replace")
    }

    // 已载入文件的标签值，mpv 按键名不区分大小写匹配
    fun metadataValue(key: String): String? = getProperty("metadata/by-key/$key")

    fun currentAudioInfo(): MpvAudioInfo? = lastAudioInfo

    fun setPaused(paused: Boolean) = setProperty("pause", if (paused) "yes" else "no")

    fun seekTo(positionMs: Long) = command("seek", (positionMs.coerceAtLeast(0) / 1000.0).toString(), "absolute")

    fun setVolume(percent: Int) = setVolume(percent.toDouble())

    // 淡入淡出需要小数步进，整数档位在低音量下有台阶感
    fun setVolume(percent: Double) = setProperty("volume", "%.3f".format(java.util.Locale.ROOT, percent.coerceIn(0.0, 100.0)))

    // 仅测试用
    internal fun volume(): Double? = getProperty("volume")?.toDoubleOrNull()

    // 仅测试用
    internal fun audioFilter(): String? = getProperty("af")

    // gainDb 为空时移除滤镜
    fun setTrackGainFilter(gainDb: Double?) {
        afCommandUsable = true
        setProperty("af", gainDb?.let(MpvGainFilter::buildAfSpec).orEmpty())
    }

    // 实测 lavfi 滤镜不接受 af-command，失败后不再重试；volume-gain 会与滤镜重复施加，不可用
    fun tryLiveTrackGain(gainDb: Double): Boolean {
        if (!running.get() || !afCommandUsable) return false
        val arg = MpvGainFilter.formatVolumeArg(gainDb)
        val code = mpv.mpv_command(ctx, arrayOf("af-command", MpvGainFilter.LABEL, MpvGainFilter.COMMAND_VOLUME, arg, null))
        if (code >= 0) return true
        afCommandUsable = false
        AppLogger.d(TAG, "af-command 不可用，改为整体替换 af：${mpv.mpv_error_string(code)}")
        return false
    }

    // 会重建滤镜链
    fun replaceTrackGain(gainDb: Double) {
        if (!running.get()) return
        setProperty("af", MpvGainFilter.buildAfSpec(gainDb))
    }

    // 播放中切换会由 mpv 自动重开输出，进度不中断
    fun setExclusive(enabled: Boolean) = setProperty("audio-exclusive", if (enabled) "yes" else "no")

    // node 类型属性按字符串读取得到 JSON；读不到返回 null
    fun audioDevices(): List<AudioDevice> = getProperty("audio-device-list")?.also { cachedDeviceListJson = it }
        ?.let(::parseAudioDevices).orEmpty()

    // 切换失败（设备不存在等）返回 false，原设备保持不变
    fun setAudioDevice(name: String): Boolean {
        if (!running.get()) return false
        val code = mpv.mpv_set_property_string(ctx, "audio-device", name)
        if (code < 0) AppLogger.w(TAG, "切换输出设备失败 $name：${mpv.mpv_error_string(code)}")
        return code >= 0
    }

    fun stop() {
        lastAudioInfo = null
        command("stop")
    }

    fun release() {
        if (!running.compareAndSet(true, false)) return
        mpv.mpv_wakeup(ctx)
        eventThread.join(1000)
        mpv.mpv_terminate_destroy(ctx)
    }

    private fun eventLoop() {
        while (running.get()) {
            val event = mpv.mpv_wait_event(ctx, 0.5) ?: continue
            try {
                when (event.getInt(MpvConst.EVENT_OFFSET_ID)) {
                    MpvConst.EVENT_NONE -> Unit
                    MpvConst.EVENT_SHUTDOWN -> running.set(false)
                    MpvConst.EVENT_FILE_LOADED -> {
                        publishAudioInfo(refreshDevices = true)
                        listener.onFileLoaded()
                    }
                    MpvConst.EVENT_END_FILE -> handleEndFile(event)
                    MpvConst.EVENT_PROPERTY_CHANGE -> handlePropertyChange(event)
                }
            } catch (e: Exception) {
                AppLogger.w(TAG, "处理 mpv 事件异常", e)
            }
            checkCacheStall()
        }
    }

    private fun onPausedForCacheChanged(stalled: Boolean) {
        if (stalled) {
            if (cacheStallStartMs == 0L) {
                cacheStallStartMs = System.currentTimeMillis()
                cacheStallWarned = false
            }
            return
        }
        if (cacheStallStartMs == 0L) return
        if (cacheStallWarned) {
            AppLogger.w(
                TAG,
                "缓冲结束 耗时=${System.currentTimeMillis() - cacheStallStartMs}ms host=$currentHost timePos=${getProperty("time-pos")}"
            )
        }
        cacheStallStartMs = 0L
        cacheStallWarned = false
    }

    // 正式版只落 W 级日志，网络卡住不报错时靠这里留痕；事件循环每 0.5s 至少醒一次
    private fun checkCacheStall() {
        if (cacheStallStartMs == 0L || cacheStallWarned) return
        if (System.currentTimeMillis() - cacheStallStartMs < CACHE_STALL_WARN_MS) return
        cacheStallWarned = true
        AppLogger.w(
            TAG,
            "缓冲超过 ${CACHE_STALL_WARN_MS}ms 仍未恢复 host=$currentHost timePos=${getProperty("time-pos")} " +
                "cacheDuration=${getProperty("demuxer-cache-duration")} cacheSpeed=${getProperty("cache-speed")}"
        )
    }

    // 地址带鉴权参数，日志只留主机名
    private fun hostOf(url: String): String =
        runCatching { java.net.URI(url).host }.getOrNull() ?: if (url.contains("://")) "unknown" else "local"

    private fun handleEndFile(event: Pointer) {
        lastAudioInfo = null
        val data = event.getPointer(MpvConst.EVENT_OFFSET_DATA) ?: return
        when (data.getInt(0)) {
            MpvConst.END_FILE_REASON_EOF -> listener.onEnded(isError = false)
            MpvConst.END_FILE_REASON_ERROR -> {
                val error = data.getInt(MpvConst.END_FILE_OFFSET_ERROR)
                if (error == MpvConst.ERROR_AO_INIT_FAILED) {
                    AppLogger.w(TAG, "音频输出初始化失败 exclusive=${getProperty("audio-exclusive")}")
                    listener.onAudioOutputFailed()
                } else {
                    listener.onEnded(isError = true)
                }
            }
        }
    }

    private fun handlePropertyChange(event: Pointer) {
        val property = event.getPointer(MpvConst.EVENT_OFFSET_DATA) ?: return
        val value = property.getPointer(MpvConst.PROPERTY_OFFSET_DATA)
        val format = property.getInt(MpvConst.PROPERTY_OFFSET_FORMAT)
        when (event.getLong(MpvConst.EVENT_OFFSET_USERDATA)) {
            OBSERVE_TIME_POS -> if (format == MpvConst.FORMAT_DOUBLE && value != null) {
                listener.onPositionChanged((value.getDouble(0) * 1000).roundToLong())
            }
            OBSERVE_DURATION -> if (format == MpvConst.FORMAT_DOUBLE && value != null) {
                listener.onDurationChanged((value.getDouble(0) * 1000).roundToLong())
            }
            OBSERVE_PAUSE -> if (format == MpvConst.FORMAT_FLAG && value != null) {
                listener.onPauseChanged(value.getInt(0) != 0)
            }
            // 文件结束后属性变为不可用（FORMAT_NONE），按未卡住处理以复位计时
            OBSERVE_PAUSED_FOR_CACHE -> onPausedForCacheChanged(
                format == MpvConst.FORMAT_FLAG && value != null && value.getInt(0) != 0
            )
            OBSERVE_AUDIO_CODEC,
            OBSERVE_AUDIO_PARAMS,
            OBSERVE_AUDIO_OUT_PARAMS,
            OBSERVE_AUDIO_BITRATE,
            OBSERVE_TRACK_LIST -> publishAudioInfo(refreshDevices = false)
            OBSERVE_CURRENT_AO,
            OBSERVE_AUDIO_DEVICE -> publishAudioInfo(refreshDevices = true)
        }
    }

    private fun publishAudioInfo(refreshDevices: Boolean) {
        val audioDevice = getProperty("audio-device")
        if (refreshDevices || (cachedDeviceListJson == null && !audioDevice.isNullOrBlank() && audioDevice != AUTO_AUDIO_DEVICE)) {
            cachedDeviceListJson = getProperty("audio-device-list")
        }
        val info = parseMpvAudioInfo(
            audioCodecName = getProperty("audio-codec-name"),
            audioParamsJson = getProperty("audio-params"),
            audioOutParamsJson = getProperty("audio-out-params"),
            audioBitrateRaw = getProperty("audio-bitrate"),
            trackListJson = getProperty("track-list"),
            currentAo = getProperty("current-ao"),
            audioDevice = audioDevice,
            audioDeviceListJson = cachedDeviceListJson
        )
        if (info.stream == null && info.output == null) return
        if (info != lastAudioInfo) {
            lastAudioInfo = info
            listener.onAudioInfoChanged(info)
        }
    }

    private fun setOption(name: String, value: String) {
        val code = mpv.mpv_set_option_string(ctx, name, value)
        if (code < 0) AppLogger.w(TAG, "设置选项失败 $name=$value：${mpv.mpv_error_string(code)}")
    }

    private fun setProperty(name: String, value: String) {
        if (!running.get()) return
        val code = mpv.mpv_set_property_string(ctx, name, value)
        if (code < 0) AppLogger.w(TAG, "设置属性失败 $name=$value：${mpv.mpv_error_string(code)}")
    }

    private fun getProperty(name: String): String? {
        if (!running.get()) return null
        val pointer = mpv.mpv_get_property_string(ctx, name) ?: return null
        return try {
            pointer.getString(0, "UTF-8")
        } finally {
            mpv.mpv_free(pointer)
        }
    }

    private fun command(vararg args: String) {
        if (!running.get()) return
        val code = mpv.mpv_command(ctx, arrayOf(*args, null))
        if (code < 0) AppLogger.w(TAG, "命令失败 ${args.joinToString(" ")}：${mpv.mpv_error_string(code)}")
    }
}
