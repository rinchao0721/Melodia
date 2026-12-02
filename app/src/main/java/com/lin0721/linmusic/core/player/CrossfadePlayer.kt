package com.lin0721.linmusic.core.player

import android.media.AudioDeviceInfo
import android.os.Handler
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.DeviceInfo
import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.player.usb.ExclusiveVolumeControl

private const val TAG = "CrossfadePlayer"
private const val FADE_STEP_MS = 16L

// 会话播放器：内部两台 ExoPlayer 轮换，对外始终是同一个 Player。
// 带 crossfadeMs 的切歌先在空闲播放器里静音缓冲，就绪后才接管并等功率交叉淡化；
// 缓冲期间 setMediaItems 的 future 保持未完成，SimpleBasePlayer 用占位状态对外只报一次切歌。
// 曲目增益由输出层 TrackGainState 施加，player.volume 只管淡化包络
@OptIn(UnstableApi::class)
class CrossfadePlayer(
    private val primary: ExoPlayer,
    private val secondary: ExoPlayer,
    private val audioAttributes: AudioAttributes,
    private val primaryGainState: TrackGainState? = null,
    private val secondaryGainState: TrackGainState? = null,
    // USB 独占期间对外报告为远程播放，系统音量键改调独占音量
    private val exclusiveVolume: ExclusiveVolumeControl? = null
) : ForwardingSimpleBasePlayer(primary) {

    private val handler = Handler(primary.applicationLooper)

    private var handleAudioFocus = true

    // 静音前的独占音量，取消静音时恢复
    private var levelBeforeMute = 0
    private val exclusiveVolumeListener: () -> Unit = {
        handler.post {
            cancelStartupFadeIn(restoreVolume = true)
            invalidateState()
        }
    }
    private var metadataTransformer: ((String?, MediaMetadata) -> MediaMetadata)? = null

    private var pendingIncoming: ExoPlayer? = null
    private var pendingFuture: SettableFuture<Unit>? = null
    private var pendingFadeMs = 0L
    private var pendingGain = 1f

    private var outgoing: ExoPlayer? = null
    private var outgoingStartGain = 1f
    private var fadeStartElapsedMs = 0L
    private var fadeDurationMs = 0L

    private var pendingFadeInMs = 0L
    private var fadeInStartElapsedMs = 0L
    private var fadeInDurationMs = 0L
    private var isFadingIn = false

    private var trackGain = 1f

    private val active: ExoPlayer
        get() = if (player === secondary) secondary else primary

    private fun gainStateFor(exo: ExoPlayer): TrackGainState? =
        if (exo === secondary) secondaryGainState else primaryGainState

    // 逐字歌词读取当前接管播放的 ExoPlayer，切换两台播放器时自动跟随。
    // 与其余 Player API 一样，只能从 applicationLooper 所在线程调用。
    internal fun currentPositionSample(): PlaybackPositionSample? = active.run {
        currentMediaItem?.let { PlaybackPositionSample(it.mediaId, currentPosition) }
    }

    private val fadeStep = object : Runnable {
        override fun run() {
            val out = outgoing ?: return
            val progress = ((SystemClock.elapsedRealtime() - fadeStartElapsedMs).toFloat() / fadeDurationMs).coerceIn(0f, 1f)
            out.volume = CrossfadePolicy.fadeOutGain(progress, outgoingStartGain)
            active.volume = CrossfadePolicy.fadeInGain(progress)
            if (progress >= 1f) {
                releaseOutgoing()
            } else {
                handler.postDelayed(this, FADE_STEP_MS)
            }
        }
    }

    private val fadeInStep = object : Runnable {
        override fun run() {
            if (!isFadingIn) return
            val progress = ((SystemClock.elapsedRealtime() - fadeInStartElapsedMs).toFloat() / fadeInDurationMs).coerceIn(0f, 1f)
            active.volume = CrossfadePolicy.fadeInGain(progress)
            if (progress >= 1f) {
                isFadingIn = false
            } else {
                handler.postDelayed(this, FADE_STEP_MS)
            }
        }
    }

    init {
        primary.setAudioAttributes(audioAttributes, handleAudioFocus)
        secondary.setAudioAttributes(audioAttributes, false)
        val internalListener = InternalListener()
        primary.addListener(internalListener)
        secondary.addListener(internalListener)
        exclusiveVolume?.addVolumeListener(exclusiveVolumeListener)
    }

    fun setHandleAudioFocus(handle: Boolean) {
        handleAudioFocus = handle
        active.setAudioAttributes(audioAttributes, handle)
    }

    fun setPreferredAudioDevice(device: AudioDeviceInfo?) {
        primary.setPreferredAudioDevice(device)
        secondary.setPreferredAudioDevice(device)
    }

    // Player.setVolume 不能超过 1，曲目增益单独下发
    fun setTrackGainDb(gainDb: Double, immediate: Boolean = false) {
        applyTrackGain(LoudnessPolicy.amplitude(gainDb), immediate)
    }

    fun setMetadataTransformer(transformer: ((String?, MediaMetadata) -> MediaMetadata)?) {
        metadataTransformer = transformer
        invalidateState()
    }

    // 外部歌词等元数据来源变化时刷新对外状态
    fun notifyMetadataChanged() {
        invalidateState()
    }

    override fun getState(): State {
        val base = super.getState()
        // 通知栏上/下一首按钮依赖这两个命令，底层单曲播放器本身不会提供
        val commands = base.availableCommands.buildUpon()
            .add(Player.COMMAND_SEEK_TO_NEXT)
            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            .build()
        val exclusive = exclusiveVolume?.takeIf { it.isActive }
        val finalCommands = if (exclusive == null) commands else commands.buildUpon()
            .add(Player.COMMAND_GET_DEVICE_VOLUME)
            .add(Player.COMMAND_SET_DEVICE_VOLUME_WITH_FLAGS)
            .add(Player.COMMAND_ADJUST_DEVICE_VOLUME_WITH_FLAGS)
            .build()
        // 淡化期间音量每帧变化，对外固定为 1，避免向所有控制器高频广播
        val builder = base.buildUpon().setAvailableCommands(finalCommands).setVolume(1f)
        if (exclusive != null) {
            builder.setDeviceInfo(DeviceInfo.Builder(DeviceInfo.PLAYBACK_TYPE_REMOTE).setMaxVolume(exclusive.maxLevel).build())
                .setDeviceVolume(exclusive.level)
                .setIsDeviceMuted(exclusive.level == 0)
        }
        val transformer = metadataTransformer
        if (transformer != null && !base.timeline.isEmpty) {
            val activeIndex = active.currentMediaItemIndex
            val activeMediaId = active.currentMediaItem?.mediaId
            val transformedTimeline = TransformedTimeline(base.timeline, activeIndex, transformer)
            val transformedMetadata = transformer(activeMediaId, base.currentMetadata)
            builder.setPlaylist(transformedTimeline, base.currentTracks, transformedMetadata)
        }
        return builder.build()
    }

    // 父类在切歌等待期间把占位状态标成 BUFFERING；此时旧歌仍在出声，沿用 READY，
    // 否则 PlayerManager 会判定为未播放，连续切歌时不再下发淡化
    override fun getPlaceholderState(suggestedPlaceholderState: State): State {
        if (pendingIncoming == null) return suggestedPlaceholderState
        return suggestedPlaceholderState.buildUpon()
            .setPlaybackState(Player.STATE_READY)
            .build()
    }

    override fun handleSetMediaItems(
        mediaItems: MutableList<MediaItem>,
        startIndex: Int,
        startPositionMs: Long
    ): ListenableFuture<*> {
        val extras = mediaItems.getOrNull(startIndex.coerceAtLeast(0))?.mediaMetadata?.extras
        val fadeMs = extras?.getLong(CrossfadePolicy.EXTRA_CROSSFADE_MS, 0L) ?: 0L
        val startOffsetMs = extras?.getLong(CrossfadePolicy.EXTRA_CROSSFADE_START_MS, 0L) ?: 0L
        val startupFadeInMs = extras?.getLong(CrossfadePolicy.EXTRA_FADE_IN_MS, 0L) ?: 0L
        val gain = LoudnessPolicy.amplitude(extras?.getDouble(LoudnessPolicy.EXTRA_TRACK_GAIN_DB, 0.0) ?: 0.0)
        // 上一轮还在缓冲就被新请求顶替：缓冲中的播放器直接复用，旧 future 推迟到新操作入队后再完成，
        // 否则两次操作之间 SimpleBasePlayer 会读到旧播放器状态，多报一次切回旧歌
        pendingFuture?.let { stale -> handler.post { stale.set(Unit) } }
        pendingFuture = null
        val abandoned = pendingIncoming
        pendingIncoming = null
        if (fadeMs <= 0L || !active.isPlaying) {
            abandoned?.run {
                stop()
                clearMediaItems()
            }
            cancelStartupFadeIn(restoreVolume = false)
            releaseOutgoing()
            applyGainImmediately(gain, initialVolume = if (startupFadeInMs > 0L) 0f else 1f)
            pendingFadeInMs = startupFadeInMs.coerceAtLeast(0L)
            return super.handleSetMediaItems(mediaItems, startIndex, startPositionMs)
        }
        cancelStartupFadeIn(restoreVolume = false)
        // 新歌跳过开头静音，直接从有效开头起播
        return startCrossfade(mediaItems, startIndex, maxOf(startPositionMs, startOffsetMs), fadeMs, gain)
    }

    // 上/下一首已由会话回调 onPlayerCommandRequest 转给 PlayerManager；
    // 底层单曲播放器的上一首会退化成回到开头，这里直接吞掉
    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        return when (seekCommand) {
            Player.COMMAND_SEEK_TO_NEXT,
            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> Futures.immediateVoidFuture()
            else -> super.handleSeek(mediaItemIndex, positionMs, seekCommand)
        }
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        if (!playWhenReady) {
            cancelStartupFadeIn(restoreVolume = true)
            completePendingImmediately()
            releaseOutgoing()
        }
        return super.handleSetPlayWhenReady(playWhenReady)
    }

    override fun handleSetVolume(volume: Float, volumeOperationType: Int): ListenableFuture<*> {
        cancelStartupFadeIn(restoreVolume = true)
        // 音量由淡化包络独占
        return Futures.immediateVoidFuture()
    }

    override fun handleSetDeviceVolume(deviceVolume: Int, flags: Int): ListenableFuture<*> {
        cancelStartupFadeIn(restoreVolume = true)
        val exclusive = exclusiveVolume?.takeIf { it.isActive } ?: return super.handleSetDeviceVolume(deviceVolume, flags)
        exclusive.setLevel(deviceVolume)
        return Futures.immediateVoidFuture()
    }

    override fun handleIncreaseDeviceVolume(flags: Int): ListenableFuture<*> {
        cancelStartupFadeIn(restoreVolume = true)
        val exclusive = exclusiveVolume?.takeIf { it.isActive } ?: return super.handleIncreaseDeviceVolume(flags)
        exclusive.setLevel(exclusive.level + 1)
        return Futures.immediateVoidFuture()
    }

    override fun handleDecreaseDeviceVolume(flags: Int): ListenableFuture<*> {
        cancelStartupFadeIn(restoreVolume = true)
        val exclusive = exclusiveVolume?.takeIf { it.isActive } ?: return super.handleDecreaseDeviceVolume(flags)
        exclusive.setLevel(exclusive.level - 1)
        return Futures.immediateVoidFuture()
    }

    override fun handleSetDeviceMuted(muted: Boolean, flags: Int): ListenableFuture<*> {
        cancelStartupFadeIn(restoreVolume = true)
        val exclusive = exclusiveVolume?.takeIf { it.isActive } ?: return super.handleSetDeviceMuted(muted, flags)
        if (muted) {
            if (exclusive.level > 0) levelBeforeMute = exclusive.level
            exclusive.setLevel(0)
        } else if (exclusive.level == 0) {
            exclusive.setLevel(levelBeforeMute.coerceAtLeast(1))
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
        cancelStartupFadeIn(restoreVolume = true)
        completePendingImmediately()
        releaseOutgoing()
        return super.handleStop()
    }

    override fun handleSetRepeatMode(repeatMode: Int): ListenableFuture<*> {
        other(active).repeatMode = repeatMode
        return super.handleSetRepeatMode(repeatMode)
    }

    override fun handleSetPlaybackParameters(playbackParameters: PlaybackParameters): ListenableFuture<*> {
        other(active).playbackParameters = playbackParameters
        return super.handleSetPlaybackParameters(playbackParameters)
    }

    override fun handleRelease(): ListenableFuture<*> {
        exclusiveVolume?.removeVolumeListener(exclusiveVolumeListener)
        cancelStartupFadeIn(restoreVolume = false)
        handler.removeCallbacksAndMessages(null)
        pendingFuture?.set(Unit)
        pendingFuture = null
        pendingIncoming = null
        outgoing = null
        primary.release()
        secondary.release()
        return Futures.immediateVoidFuture()
    }

    private fun startCrossfade(
        mediaItems: List<MediaItem>,
        startIndex: Int,
        startPositionMs: Long,
        fadeMs: Long,
        gain: Float
    ): ListenableFuture<*> {
        // 上一轮淡出还没结束时先停掉它；正在淡入的当前播放器保持现有音量，成为新一轮的淡出方
        stopOutgoing()
        val incoming = other(active)
        incoming.stop()
        incoming.volume = 0f
        // 起播前设好，首帧即正确增益与倍速
        gainStateFor(incoming)?.setGainImmediate(gain)
        incoming.repeatMode = active.repeatMode
        incoming.playbackParameters = active.playbackParameters
        incoming.setMediaItems(mediaItems, startIndex, startPositionMs)
        incoming.playWhenReady = true
        incoming.prepare()

        val future = SettableFuture.create<Unit>()
        pendingIncoming = incoming
        pendingFuture = future
        pendingFadeMs = fadeMs
        pendingGain = gain
        return future
    }

    private fun onIncomingReady(incoming: ExoPlayer) {
        // 同一台播放器可能已被新请求复用并重新缓冲，以执行时的状态为准
        if (pendingIncoming !== incoming || incoming.playbackState != Player.STATE_READY) return
        val previous = active
        takeOver(incoming)
        outgoing = previous
        outgoingStartGain = previous.volume
        fadeStartElapsedMs = SystemClock.elapsedRealtime()
        fadeDurationMs = pendingFadeMs.coerceAtLeast(1L)
        trackGain = pendingGain
        handler.post(fadeStep)
        finishPending()
    }

    // 焦点必须先从旧播放器释放再交给新播放器，否则两台互抢焦点会被系统暂停
    private fun takeOver(incoming: ExoPlayer) {
        val previous = active
        previous.setAudioAttributes(audioAttributes, false)
        incoming.setAudioAttributes(audioAttributes, handleAudioFocus)
        setPlayer(incoming)
    }

    private fun completePendingImmediately(playWhenReady: Boolean = true) {
        val incoming = pendingIncoming ?: return
        val previous = active
        takeOver(incoming)
        trackGain = pendingGain
        incoming.volume = 1f
        if (!playWhenReady) incoming.playWhenReady = false
        previous.stop()
        previous.clearMediaItems()
        previous.volume = 1f
        finishPending()
    }

    private fun finishPending() {
        pendingIncoming = null
        val future = pendingFuture
        pendingFuture = null
        future?.set(Unit)
    }

    private fun releaseOutgoing() {
        val hadOutgoing = outgoing != null
        stopOutgoing()
        if (hadOutgoing) active.volume = 1f
    }

    private fun applyGainImmediately(gain: Float, initialVolume: Float = 1f) {
        trackGain = gain
        gainStateFor(active)?.setGainImmediate(gain)
        active.volume = initialVolume
    }

    private fun startStartupFadeInIfNeeded() {
        val fadeMs = pendingFadeInMs
        if (fadeMs <= 0L || !active.playWhenReady || active.playbackState != Player.STATE_READY) return
        pendingFadeInMs = 0L
        handler.removeCallbacks(fadeInStep)
        fadeInStartElapsedMs = SystemClock.elapsedRealtime()
        fadeInDurationMs = fadeMs.coerceAtLeast(1L)
        isFadingIn = true
        handler.post(fadeInStep)
    }

    private fun cancelStartupFadeIn(restoreVolume: Boolean) {
        // 等待就绪期间音量已压到 0，取消时同样要复原
        val wasFading = isFadingIn || pendingFadeInMs > 0L
        pendingFadeInMs = 0L
        isFadingIn = false
        handler.removeCallbacks(fadeInStep)
        if (restoreVolume && wasFading) {
            active.volume = 1f
        }
    }

    private fun applyTrackGain(target: Float, immediate: Boolean) {
        val incoming = pendingIncoming
        if (incoming != null) {
            pendingGain = target
            gainStateFor(incoming)?.setGainImmediate(target)
            return
        }
        if (immediate) {
            trackGain = target
            gainStateFor(active)?.setGainImmediate(target)
        } else if (target != trackGain) {
            trackGain = target
            gainStateFor(active)?.setGainSmooth(target)
        }
    }

    private fun stopOutgoing() {
        handler.removeCallbacks(fadeStep)
        val out = outgoing ?: return
        outgoing = null
        out.stop()
        out.clearMediaItems()
        out.volume = 1f
    }

    private fun other(player: ExoPlayer): ExoPlayer = if (player === primary) secondary else primary

    private inner class InternalListener : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val exo = player as? ExoPlayer ?: return
            if (exo === active && pendingFadeInMs > 0L && exo.playbackState == Player.STATE_READY && exo.playWhenReady) {
                handler.post { startStartupFadeInIfNeeded() }
            }
            if (exo === pendingIncoming && exo.playbackState == Player.STATE_READY) {
                // 在 ExoPlayer 回调内切换转发目标会重入其监听分发，推迟到下一帧
                handler.post { onIncomingReady(exo) }
            }
            // 新歌迟迟未就绪而旧歌已放完或出错：立即接管，让对外状态如实显示新歌在缓冲，避免一直停在占位的 READY
            if (exo === active && pendingIncoming != null &&
                (exo.playbackState == Player.STATE_ENDED || exo.playerError != null)
            ) {
                handler.post { completePendingImmediately() }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            // 新歌缓冲失败时直接接管，让错误经会话状态传给 PlayerManager 走原有的跳过逻辑
            val incoming = pendingIncoming ?: return
            if (incoming.playerError == null) return
            AppLogger.w(TAG, "交叉淡化目标加载失败，改为直接切换", error)
            completePendingImmediately()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            // 音频焦点丢失等系统暂停只作用于当前播放器：淡出方同步停掉，缓冲中的新歌接管后保持暂停
            if (playWhenReady || active.playWhenReady) return
            cancelStartupFadeIn(restoreVolume = true)
            completePendingImmediately(playWhenReady = false)
            releaseOutgoing()
        }
    }
}

@OptIn(UnstableApi::class)
private class TransformedTimeline(
    private val timeline: Timeline,
    private val activeMediaItemIndex: Int,
    private val transformer: (String?, MediaMetadata) -> MediaMetadata
) : Timeline() {

    override fun getWindowCount(): Int = timeline.windowCount

    override fun getNextWindowIndex(windowIndex: Int, repeatMode: Int, shuffleModeEnabled: Boolean): Int {
        return timeline.getNextWindowIndex(windowIndex, repeatMode, shuffleModeEnabled)
    }

    override fun getPreviousWindowIndex(windowIndex: Int, repeatMode: Int, shuffleModeEnabled: Boolean): Int {
        return timeline.getPreviousWindowIndex(windowIndex, repeatMode, shuffleModeEnabled)
    }

    override fun getLastWindowIndex(shuffleModeEnabled: Boolean): Int {
        return timeline.getLastWindowIndex(shuffleModeEnabled)
    }

    override fun getFirstWindowIndex(shuffleModeEnabled: Boolean): Int {
        return timeline.getFirstWindowIndex(shuffleModeEnabled)
    }

    override fun getWindow(
        windowIndex: Int,
        window: Window,
        defaultPositionProjectionUs: Long
    ): Window {
        val w = timeline.getWindow(windowIndex, window, defaultPositionProjectionUs)
        if (windowIndex == activeMediaItemIndex || activeMediaItemIndex == -1) {
            val originalItem = w.mediaItem
            w.mediaItem = originalItem.buildUpon()
                .setMediaMetadata(transformer(originalItem.mediaId, originalItem.mediaMetadata))
                .build()
        }
        return w
    }

    override fun getPeriodCount(): Int = timeline.periodCount

    override fun getPeriod(periodIndex: Int, period: Period, setIds: Boolean): Period {
        return timeline.getPeriod(periodIndex, period, setIds)
    }

    override fun getIndexOfPeriod(uid: Any): Int {
        return timeline.getIndexOfPeriod(uid)
    }

    override fun getUidOfPeriod(periodIndex: Int): Any {
        return timeline.getUidOfPeriod(periodIndex)
    }
}

