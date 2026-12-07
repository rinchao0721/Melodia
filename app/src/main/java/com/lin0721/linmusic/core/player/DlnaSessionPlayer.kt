package com.lin0721.linmusic.core.player

import android.net.Uri
import android.os.Bundle
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.lin0721.linmusic.core.dlna.DlnaCastManager
import com.lin0721.linmusic.core.i18n.AppI18n
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val DLNA_VOLUME_STEP = 5

// 投放时代替 ExoPlayer 接入 MediaSession：队列取本机，音量键调设备音量
@OptIn(UnstableApi::class, ExperimentalCoroutinesApi::class)
class DlnaSessionPlayer(
    private val playerManager: PlayerManager,
    private val dlnaCastManager: DlnaCastManager,
    private val scope: CoroutineScope
) : SimpleBasePlayer(Looper.getMainLooper()) {

    @Volatile
    private var lastAudibleVolume: Int = 50

    private val observeJob: Job

    init {
        val stateFlowPart = combine(
            playerManager.isPlaying,
            playerManager.playWhenReady,
            playerManager.nowPlaying,
            playerManager.duration,
            playerManager.playMode
        ) { playing, ready, nowPlaying, duration, playMode ->
            StateMeta(playing, ready, nowPlaying, duration, playMode)
        }
        val queueFlowPart = combine(
            playerManager.playContext,
            playerManager.queue,
            playerManager.currentIndex,
            dlnaCastManager.target
        ) { playContext, queue, index, target ->
            StateQueue(playContext, queue, index, target)
        }
        val volumeFlow = dlnaCastManager.session.flatMapLatest { session ->
            session?.volume ?: MutableStateFlow(-1)
        }

        var lastPositionMs = -1L
        observeJob = scope.launch(Dispatchers.Main.immediate) {
            launch {
                combine(stateFlowPart, queueFlowPart, volumeFlow) { meta, queue, volume ->
                    if (volume > 0) lastAudibleVolume = volume
                    Triple(meta, queue, volume)
                }
                    .distinctUntilChanged()
                    .collect { invalidateState() }
            }
            launch {
                playerManager.currentPosition.collect { pos ->
                    val jumped = lastPositionMs < 0L || abs(pos - lastPositionMs) > 1_200L
                    lastPositionMs = pos
                    if (!playerManager.isPlaying.value || jumped) {
                        invalidateState()
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun getState(): State {
        val deviceName = (dlnaCastManager.target.value as? DlnaCastManager.CastTarget.Dlna)
            ?.device?.friendlyName
            ?.takeIf { it.isNotBlank() }
            ?: AppI18n.current.connectivity.dlnaDeviceFallback

        val isPlaying = playerManager.isPlaying.value
        val playWhenReady = playerManager.playWhenReady.value
        val nowPlaying = playerManager.nowPlaying.value
        val durationMs = playerManager.duration.value.coerceAtLeast(0L)
        val durationUs = if (durationMs > 0L) durationMs * 1_000L else C.TIME_UNSET
        val playContext = playerManager.playContext.value
        val isPersonalFm = playContext == PlaybackController.CONTEXT_PERSONAL_FM
        val playMode = playerManager.playMode.value
        val queueItems = playerManager.queue.value
        val rawIndex = playerManager.currentIndex.value

        val currentIndex: Int
        val playlist: List<MediaItemData>
        if (queueItems.isNotEmpty()) {
            currentIndex = rawIndex.coerceIn(0, queueItems.lastIndex)
            playlist = queueItems.mapIndexed { idx, item ->
                val isCurrent = idx == currentIndex
                val title = if (isCurrent) nowPlaying?.title?.ifBlank { item.title } ?: item.title else item.title
                val artist = if (isCurrent) nowPlaying?.artist?.ifBlank { item.artist } ?: item.artist else item.artist
                val artwork = if (isCurrent) nowPlaying?.artworkUri ?: item.coverUrl else item.coverUrl
                val mediaId = if (isCurrent) nowPlaying?.mediaId ?: item.songId.toString() else item.songId.toString()
                val metadata = buildDlnaMetadata(item.songId, title, artist, artwork, playContext, deviceName)
                val mediaItem = MediaItem.Builder()
                    .setMediaId(mediaId)
                    .setMediaMetadata(metadata)
                    .build()
                MediaItemData.Builder("${idx}_${item.songId}")
                    .setMediaItem(mediaItem)
                    .setMediaMetadata(metadata)
                    .setIsSeekable(true)
                    .setDurationUs(if (isCurrent) durationUs else C.TIME_UNSET)
                    .build()
            }
        } else if (nowPlaying != null) {
            currentIndex = 0
            val songId = nowPlaying.mediaId.toLongOrNull() ?: -1L
            val metadata = buildDlnaMetadata(
                songId = songId,
                title = nowPlaying.title,
                artist = nowPlaying.artist,
                artworkUri = nowPlaying.artworkUri,
                playContext = playContext,
                deviceName = deviceName
            )
            val mediaItem = MediaItem.Builder()
                .setMediaId(nowPlaying.mediaId)
                .setMediaMetadata(metadata)
                .build()
            playlist = listOf(
                MediaItemData.Builder("now_${nowPlaying.mediaId}")
                    .setMediaItem(mediaItem)
                    .setMediaMetadata(metadata)
                    .setIsSeekable(true)
                    .setDurationUs(durationUs)
                    .build()
            )
        } else {
            currentIndex = C.INDEX_UNSET
            playlist = emptyList()
        }

        val playbackState = when {
            playlist.isEmpty() -> Player.STATE_IDLE
            playWhenReady && !isPlaying -> Player.STATE_BUFFERING
            else -> Player.STATE_READY
        }

        val (repeatMode, shuffleEnabled) = when (playMode) {
            PlayMode.SINGLE_LOOP -> Player.REPEAT_MODE_ONE to false
            PlayMode.SHUFFLE -> Player.REPEAT_MODE_ALL to true
            PlayMode.LIST_LOOP -> Player.REPEAT_MODE_ALL to false
        }

        val commandsBuilder = Player.Commands.Builder().addAll(
            Player.COMMAND_PLAY_PAUSE,
            Player.COMMAND_PREPARE,
            Player.COMMAND_STOP,
            Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_DEFAULT_POSITION,
            Player.COMMAND_SEEK_BACK,
            Player.COMMAND_SEEK_FORWARD,
            Player.COMMAND_SEEK_TO_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_NEXT,
            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SET_REPEAT_MODE,
            Player.COMMAND_SET_SHUFFLE_MODE,
            Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
            Player.COMMAND_GET_TIMELINE,
            Player.COMMAND_GET_METADATA,
            Player.COMMAND_GET_AUDIO_ATTRIBUTES,
            Player.COMMAND_GET_DEVICE_VOLUME,
            Player.COMMAND_SET_DEVICE_VOLUME,
            Player.COMMAND_SET_DEVICE_VOLUME_WITH_FLAGS,
            Player.COMMAND_ADJUST_DEVICE_VOLUME,
            Player.COMMAND_ADJUST_DEVICE_VOLUME_WITH_FLAGS
        )
        if (!isPersonalFm) {
            commandsBuilder.add(Player.COMMAND_SEEK_TO_PREVIOUS)
            commandsBuilder.add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
        }

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val rawVolume = dlnaCastManager.session.value?.volume?.value ?: -1
        val deviceVolume = if (rawVolume >= 0) rawVolume.coerceIn(0, 100) else lastAudibleVolume
        val isDeviceMuted = rawVolume == 0
        val deviceInfo = DeviceInfo.Builder(DeviceInfo.PLAYBACK_TYPE_REMOTE)
            .setMinVolume(0)
            .setMaxVolume(100)
            .build()

        val stateBuilder = State.Builder()
            .setAvailableCommands(commandsBuilder.build())
            .setAudioAttributes(audioAttributes)
            .setDeviceInfo(deviceInfo)
            .setDeviceVolume(deviceVolume)
            .setIsDeviceMuted(isDeviceMuted)
            .setPlayWhenReady(playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(playbackState)
            .setRepeatMode(repeatMode)
            .setShuffleModeEnabled(shuffleEnabled)
            .setPlaylist(playlist)
            .setContentPositionMs { playerManager.currentPositionNow().coerceAtLeast(0L) }

        if (currentIndex != C.INDEX_UNSET) {
            stateBuilder.setCurrentMediaItemIndex(currentIndex)
        }
        return stateBuilder.build()
    }

    override fun handleSetDeviceVolume(deviceVolume: Int, flags: Int): ListenableFuture<*> {
        val target = deviceVolume.coerceIn(0, 100)
        if (target > 0) lastAudibleVolume = target
        dlnaCastManager.session.value?.setVolume(target)
        return Futures.immediateVoidFuture()
    }

    override fun handleIncreaseDeviceVolume(flags: Int): ListenableFuture<*> {
        val cur = dlnaCastManager.session.value?.volume?.value?.takeIf { it >= 0 } ?: lastAudibleVolume
        val next = (cur + DLNA_VOLUME_STEP).coerceAtMost(100)
        if (next > 0) lastAudibleVolume = next
        dlnaCastManager.session.value?.setVolume(next)
        return Futures.immediateVoidFuture()
    }

    override fun handleDecreaseDeviceVolume(flags: Int): ListenableFuture<*> {
        val cur = dlnaCastManager.session.value?.volume?.value?.takeIf { it >= 0 } ?: lastAudibleVolume
        val next = (cur - DLNA_VOLUME_STEP).coerceAtLeast(0)
        if (next > 0) lastAudibleVolume = next
        dlnaCastManager.session.value?.setVolume(next)
        return Futures.immediateVoidFuture()
    }

    override fun handleSetDeviceMuted(muted: Boolean, flags: Int): ListenableFuture<*> {
        val target = if (muted) 0 else lastAudibleVolume.coerceIn(1, 100)
        dlnaCastManager.session.value?.setVolume(target)
        return Futures.immediateVoidFuture()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        if (playWhenReady) {
            playerManager.resume()
        } else {
            playerManager.pause()
        }
        return Futures.immediateVoidFuture()
    }

    override fun handlePrepare(): ListenableFuture<*> = Futures.immediateVoidFuture()

    override fun handleStop(): ListenableFuture<*> {
        playerManager.pause()
        return Futures.immediateVoidFuture()
    }

    override fun handleRelease(): ListenableFuture<*> {
        observeJob.cancel()
        return Futures.immediateVoidFuture()
    }

    override fun handleSetRepeatMode(repeatMode: Int): ListenableFuture<*> {
        playerManager.toggleRepeat()
        return Futures.immediateVoidFuture()
    }

    override fun handleSetShuffleModeEnabled(shuffleModeEnabled: Boolean): ListenableFuture<*> {
        playerManager.toggleShuffle()
        return Futures.immediateVoidFuture()
    }

    override fun handleSeek(
        mediaItemIndex: Int,
        positionMs: Long,
        seekCommand: Int
    ): ListenableFuture<*> {
        when (seekCommand) {
            Player.COMMAND_SEEK_TO_NEXT,
            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> {
                playerManager.playNext()
            }

            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> {
                if (playerManager.playContext.value != PlaybackController.CONTEXT_PERSONAL_FM) {
                    playerManager.playPrevious()
                }
            }

            Player.COMMAND_SEEK_TO_MEDIA_ITEM -> {
                if (mediaItemIndex >= 0 && mediaItemIndex != currentMediaItemIndex) {
                    playerManager.playAtIndex(mediaItemIndex)
                } else {
                    val target = if (positionMs == C.TIME_UNSET) 0L else positionMs.coerceAtLeast(0L)
                    playerManager.seekTo(target)
                }
            }

            else -> {
                val target = if (positionMs == C.TIME_UNSET) 0L else positionMs.coerceAtLeast(0L)
                playerManager.seekTo(target)
            }
        }
        return Futures.immediateVoidFuture()
    }

    private fun buildDlnaMetadata(
        songId: Long,
        title: String,
        artist: String,
        artworkUri: String?,
        playContext: String?,
        deviceName: String
    ): MediaMetadata {
        val extras = Bundle().apply {
            if (songId != -1L) putLong("songId", songId)
            if (playContext != null) putString("playContext", playContext)
        }
        return MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setSubtitle(AppI18n.current.connectivity.dlnaPlayingOnDevice(deviceName))
            .setArtworkUri(artworkUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
            .setExtras(extras)
            .build()
    }

    private data class StateMeta(
        val isPlaying: Boolean,
        val playWhenReady: Boolean,
        val nowPlaying: NowPlaying?,
        val duration: Long,
        val playMode: PlayMode
    )

    private data class StateQueue(
        val playContext: String?,
        val queue: List<QueueItem>,
        val index: Int,
        val target: DlnaCastManager.CastTarget
    )
}
