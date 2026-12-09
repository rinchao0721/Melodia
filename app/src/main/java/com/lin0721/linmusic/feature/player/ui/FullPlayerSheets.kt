package com.lin0721.linmusic.feature.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.feature.listentogether.ui.ListenTogetherPlayerEntry
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.ui.components.PlaylistCollectItem
import com.lin0721.linmusic.core.ui.components.PlaylistCollectSheet
import com.lin0721.linmusic.core.ui.components.PlaylistCollectState
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.feature.podcast.domain.PodcastProgressEntry
import kotlinx.coroutines.flow.StateFlow

// 全屏播放器的底部弹层：播放队列、更多操作、收藏到歌单、睡眠定时、连接设备、私人FM模式、音质详情
@Composable
fun FullPlayerSheets(
    songState: PlayerSongDetailState,
    showQueueSheet: Boolean,
    showMoreOptionsSheet: Boolean,
    collectSongId: Long?,
    collectState: PlaylistCollectState,
    showTimerSheet: Boolean,
    showOutputDeviceSheet: Boolean,
    queue: List<QueueItem>,
    currentQueueIndex: Int,
    playMode: PlayMode,
    playContext: String?,
    playSource: PlaySource? = null,
    onSourceClick: (() -> Unit)? = null,
    isPlaying: Boolean,
    title: String,
    artist: String,
    coverUrl: String,
    sleepTimerRemaining: Long,
    activeQuality: String,
    defaultDownloadQuality: String = "lossless",
    askDownloadQuality: Boolean = true,
    showMiniLyric: Boolean = true,
    mvBackgroundEnabled: Boolean = false,
    isPodcast: Boolean = false,
    podcastProgress: Map<Long, PodcastProgressEntry> = emptyMap(),
    currentPositionFlow: StateFlow<Long>? = null,
    currentDurationMs: Long = 0L,
    playbackSpeed: Float = 1.0f,
    showSpeedSheet: Boolean = false,
    onSpeedClick: (() -> Unit)? = null,
    onSpeedSelected: (Float) -> Unit = {},
    onSpeedDismiss: () -> Unit = {},
    personalFmMode: PersonalFmMode = PersonalFmMode.DEFAULT,
    showPersonalFmModeSheet: Boolean = false,
    qualityDetail: PlaybackQualityDisplay? = null,
    onQualityDetailDismiss: () -> Unit = {},
    onToggleMiniLyric: (Boolean) -> Unit = {},
    onToggleMvBackground: (Boolean) -> Unit = {},
    onPlayAtIndex: (Int) -> Unit,
    onRemoveSong: (Long) -> Boolean,
    onMoveQueueItem: (from: Int, to: Int) -> Unit,
    onReverseQueue: (() -> Unit)? = null,
    onToggleShuffle: () -> Unit,
    onClearQueue: () -> Unit,
    onDisableRoaming: () -> Unit,
    onDisableIntelligence: () -> Unit,
    onDisablePersonalFm: () -> Unit = {},
    onPersonalFmModeClick: () -> Unit = {},
    onSelectPersonalFmMode: (PersonalFmMode) -> Unit = {},
    onPersonalFmModeDismiss: () -> Unit = {},
    onQueueDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onAlbumClick: () -> Unit,
    onArtistClick: () -> Unit,
    onShowTimerClick: () -> Unit,
    onQualitySelected: (String) -> Unit,
    onToggleIntelligence: (Boolean) -> Unit,
    onStartSimilarRoaming: () -> Unit,
    onInsertSimilarSongs: () -> Unit,
    onCollectClick: () -> Unit,
    onShareClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onDefaultDownloadClick: (() -> Unit)? = null,
    onSaveCollection: (Long, List<PlaylistCollectItem>) -> Unit,
    onSaveNewCollection: (String, Long) -> Unit,
    onCollectDismiss: () -> Unit,
    onMoreOptionsDismiss: () -> Unit,
    onSetTimer: (Int) -> Unit,
    onTimerDismiss: () -> Unit,
    onOutputDeviceSelected: (Int) -> Unit,
    onOutputDeviceDismiss: () -> Unit
) {
    if (showQueueSheet) {
        PlayQueueSheet(
            queue = queue,
            currentIndex = currentQueueIndex,
            playMode = playMode,
            playContext = playContext,
            playSource = playSource,
            onSourceClick = onSourceClick,
            isPlaying = isPlaying,
            sleepTimerRemaining = sleepTimerRemaining,
            podcastProgress = podcastProgress,
            currentPositionFlow = currentPositionFlow,
            currentDurationMs = currentDurationMs,
            onPlayAtIndex = onPlayAtIndex,
            onRemoveSong = onRemoveSong,
            onMoveItem = onMoveQueueItem,
            onReverseQueue = onReverseQueue,
            onToggleShuffle = onToggleShuffle,
            onClearQueue = onClearQueue,
            onDisableRoaming = onDisableRoaming,
            onDisableIntelligence = onDisableIntelligence,
            personalFmMode = personalFmMode,
            onDisablePersonalFm = onDisablePersonalFm,
            onPersonalFmModeClick = onPersonalFmModeClick,
            onShowTimerClick = onShowTimerClick,
            onDismiss = onQueueDismiss
        )
    }

    var listenTogetherRequested by remember { mutableStateOf(false) }
    ListenTogetherPlayerEntry(
        requested = listenTogetherRequested,
        onRequestHandled = { listenTogetherRequested = false }
    )

    if (showMoreOptionsSheet) {
        val albumName = songState.songDetail?.al?.name ?: songState.songWiki?.album ?: S.player.core.unknownAlbum
        val currentSongId = songState.songDetail?.id
        SongMoreOptionsSheet(
            title = title,
            artist = artist,
            coverUrl = coverUrl,
            albumName = albumName,
            isLiked = songState.isLiked,
            sleepTimerRemaining = sleepTimerRemaining,
            currentQuality = activeQuality,
            isLocalOnly = songState.isLocalOnly,
            isExternal = songState.isExternal,
            songId = currentSongId,
            isPodcast = isPodcast,
            playbackSpeed = playbackSpeed,
            onSpeedClick = onSpeedClick,
            defaultDownloadQuality = defaultDownloadQuality,
            askDownloadQuality = askDownloadQuality,
            showMiniLyric = showMiniLyric,
            onToggleMiniLyric = onToggleMiniLyric,
            mvBackgroundEnabled = mvBackgroundEnabled,
            onToggleMvBackground = onToggleMvBackground,
            onToggleLike = onToggleLike,
            onAlbumClick = onAlbumClick,
            onArtistClick = onArtistClick,
            onShowTimerClick = onShowTimerClick,
            onQualitySelected = onQualitySelected,
            isIntelligence = playContext == "intelligence",
            onToggleIntelligence = onToggleIntelligence,
            onStartSimilarRoaming = onStartSimilarRoaming,
            onInsertSimilarSongs = onInsertSimilarSongs,
            onCollectClick = onCollectClick,
            onShareClick = onShareClick,
            onDownloadClick = onDownloadClick,
            onDefaultDownloadClick = onDefaultDownloadClick,
            onDismiss = onMoreOptionsDismiss,
            onListenTogetherClick = { listenTogetherRequested = true },
            isPersonalFm = playContext == PlaybackController.CONTEXT_PERSONAL_FM,
            personalFmMode = personalFmMode,
            onPersonalFmModeClick = onPersonalFmModeClick,
            onDisablePersonalFm = onDisablePersonalFm
        )
    }

    if (collectSongId != null) {
        PlaylistCollectSheet(
            songId = collectSongId,
            collectState = collectState,
            onDismiss = onCollectDismiss,
            onSaveCollection = onSaveCollection,
            onSaveNewCollection = onSaveNewCollection,
            sheetShape = BottomSheetShape
        )
    }

    if (showTimerSheet) {
        SleepTimerSheet(
            sleepTimerRemaining = sleepTimerRemaining,
            onSetTimer = onSetTimer,
            onDismiss = onTimerDismiss
        )
    }

    if (showOutputDeviceSheet) {
        OutputDeviceSheet(
            onDeviceSelected = onOutputDeviceSelected,
            onDismiss = onOutputDeviceDismiss
        )
    }

    if (showPersonalFmModeSheet) {
        PersonalFmModeSheet(
            currentMode = personalFmMode,
            onSelectMode = onSelectPersonalFmMode,
            onDismiss = onPersonalFmModeDismiss
        )
    }

    if (qualityDetail != null) {
        PlaybackQualityDetailSheet(
            display = qualityDetail,
            onDismiss = onQualityDetailDismiss
        )
    }

    if (showSpeedSheet) {
        PodcastSpeedPickerSheet(
            currentSpeed = playbackSpeed,
            onSpeedSelected = onSpeedSelected,
            onDismiss = onSpeedDismiss
        )
    }
}
