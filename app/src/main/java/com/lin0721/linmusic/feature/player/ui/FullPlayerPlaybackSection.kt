package com.lin0721.linmusic.feature.player.ui

import android.media.AudioDeviceInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.lin0721.linmusic.core.ui.components.CoverPreviewBounds
import com.lin0721.linmusic.core.ui.components.SwipeQueueTarget
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.podcast.ui.PodcastPlayerState
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.PodcastSeekPolicy
import com.lin0721.linmusic.core.player.PodcastSpeedPolicy
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.PlayerBackdropPalette

// 播放器主区之间的留白项个数，与下方 fillGapItem 调用次数保持一致
const val FullPlayerFillGapCount = 4

// 撑满一屏时参与高度计算的主区项，需与下方 item key 保持一致
val FullPlayerPlaybackItemKeys = listOf("cover", "song_info", "mini_lyric", "progress", "controls", "actions")
val FullPlayerPlaybackItemKeysWithoutMiniLyric = listOf("cover", "song_info", "progress", "controls", "actions")

// 播放器主区：封面、歌名歌手、单行歌词、进度条、播放控制、快捷操作
// fillGap 非空时在各区块间插入等高留白，并在末尾补 fillTail 高度，使主区恰好铺满首屏、后续项留在屏外
fun LazyListScope.fullPlayerPlaybackSection(
    songState: PlayerSongDetailState,
    colors: PlayerBackdropPalette,
    coverUrl: String,
    previousCoverUrl: String?,
    nextCoverUrl: String?,
    onSwipeToPrevious: () -> Unit,
    onCancelSwipe: () -> Boolean,
    currentKey: Any,
    previousKey: Any? = null,
    nextKey: Any? = null,
    queueTarget: SwipeQueueTarget? = null,
    // 封面额外水平内缩，面板模式下由 FullPlayerScreen 按可用高度算出
    coverExtraInset: Dp = 0.dp,
    onToggleSidebarFullscreen: (() -> Unit)? = null,
    isSidebarFullscreen: Boolean = false,
    title: String,
    artist: String,
    playContext: String?,
    podcast: PodcastPlayerState = PodcastPlayerState(),
    onToggleSubscribe: () -> Unit = {},
    playbackSpeed: Float = PodcastSpeedPolicy.DEFAULT_SPEED,
    onSpeedClick: (() -> Unit)? = null,
    currentLyricIndex: Int,
    isPlaying: Boolean,
    // 大播放按钮专用：弱网缓冲期间也要立刻显示"暂停中"，不受歌词区仍用的严格 isPlaying 影响
    playWhenReady: Boolean,
    currentPositionProvider: () -> Long,
    duration: Long,
    playMode: PlayMode,
    onClose: () -> Unit,
    onMoreClick: () -> Unit,
    onToggleLike: () -> Unit,
    onArtistClick: () -> Unit,
    onAlbumClick: (() -> Unit)? = null,
    onPlaylistClick: (() -> Unit)? = null,
    onMiniLyricClick: (() -> Unit)? = null,
    onSeek: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onDisableRoaming: () -> Unit,
    onDisableIntelligence: () -> Unit,
    personalFmMode: PersonalFmMode = PersonalFmMode.DEFAULT,
    onPersonalFmModeClick: (() -> Unit)? = null,
    onTrashFm: () -> Unit = {},
    onOutputDeviceClick: () -> Unit,
    onQueueClick: () -> Unit,
    onShareClick: () -> Unit,
    connectedDevice: AudioDeviceInfo? = null,
    remoteDeviceName: String? = null,
    qualityLabel: String? = null,
    onQualityClick: (() -> Unit)? = null,
    showMiniLyric: Boolean = true,
    baseCoverPadding: Dp = MelodiaSpacing.lg,
    itemGap: Dp = 0.dp,
    fillGap: Dp? = null,
    fillTail: Dp = 0.dp,
    onCoverLongClick: ((CoverPreviewBounds?) -> Unit)? = null,
    playerButtonLayout: com.lin0721.linmusic.core.preferences.PlayerButtonLayoutConfig = com.lin0721.linmusic.core.preferences.PlayerButtonLayout.DEFAULT,
    isIntelligencePreferred: Boolean = false,
    isHeartModeAvailable: Boolean = true,
    onToggleIntelligence: () -> Unit = {},
    sleepTimerActive: Boolean = false,
    onSleepTimerClick: () -> Unit = {},
    onCommentsClick: () -> Unit = {},
    onLyricsClick: () -> Unit = {},
    onDislikeNotSupported: () -> Unit = {},
    dynamicCoverProgressProvider: () -> Float = { 0f },
    dynamicCoverSlotHeightPxProvider: () -> Int = { -1 },
    viewportCoordinatesProvider: () -> LayoutCoordinates? = { null },
    mvTargetBoundsProvider: () -> MvTargetBounds? = { null },
    staticCoverInteractive: Boolean = true,
    onSourceBarHeightChanged: (Int) -> Unit = {},
    dynamicCoverEnabled: Boolean = false,
    dynamicCoverUrl: String? = null,
    dynamicCoverCacheKey: String? = null,
    isDynamicCoverPlaying: Boolean = false,
    onDynamicCoverPlaybackFailed: (String) -> Unit = {},
    onSongInfoHeightChanged: (Int) -> Unit = {},
    onMiniLyricHeightChanged: (Int) -> Unit = {},
    onProgressHeightChanged: (Int) -> Unit = {},
    onControlsHeightChanged: (Int) -> Unit = {},
    onActionsHeightChanged: (Int) -> Unit = {}
) {
    fun fillGapItem(index: Int) {
        if (fillGap == null && itemGap <= 0.dp) return
        item(key = "$FullPlayerFillGapKeyPrefix$index") {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val p = dynamicCoverProgressProvider().coerceIn(0f, 1f)
                        val staticPx = (fillGap ?: itemGap).roundToPx()
                        val dynamicPx = itemGap.roundToPx()
                        val heightPx = (staticPx + (dynamicPx - staticPx) * p).roundToInt().coerceAtLeast(0)
                        val placeable = measurable.measure(constraints.copy(minHeight = heightPx, maxHeight = heightPx))
                        layout(placeable.width, heightPx) {
                            placeable.placeRelative(0, 0)
                        }
                    }
            )
        }
    }

    item(key = "cover") {
        FullPlayerItemEnterAnimation {
            FullPlayerCoverArt(
                coverUrl = coverUrl,
                playContext = playContext,
                podcastRadioName = podcast.radioName,
                onClose = onClose,
                onMoreClick = onMoreClick,
                previousCoverUrl = previousCoverUrl,
                nextCoverUrl = nextCoverUrl,
                onSwipeToPrevious = onSwipeToPrevious,
                onSwipeToNext = onPlayNext,
                currentKey = currentKey,
                previousKey = previousKey,
                nextKey = nextKey,
                queueTarget = queueTarget,
                coverExtraInset = coverExtraInset,
                baseCoverPadding = baseCoverPadding,
                onToggleSidebarFullscreen = onToggleSidebarFullscreen,
                isSidebarFullscreen = isSidebarFullscreen,
                onPlaylistClick = onPlaylistClick,
                onCancelSwipe = onCancelSwipe,
                onCoverLongClick = onCoverLongClick,
                dynamicCoverProgressProvider = dynamicCoverProgressProvider,
                dynamicCoverSlotHeightPxProvider = dynamicCoverSlotHeightPxProvider,
                viewportCoordinatesProvider = viewportCoordinatesProvider,
                mvTargetBoundsProvider = mvTargetBoundsProvider,
                staticCoverInteractive = staticCoverInteractive,
                onSourceBarHeightChanged = onSourceBarHeightChanged,
                dynamicCoverEnabled = dynamicCoverEnabled,
                dynamicCoverUrl = dynamicCoverUrl,
                dynamicCoverCacheKey = dynamicCoverCacheKey,
                isDynamicCoverPlaying = isDynamicCoverPlaying,
                onDynamicCoverPlaybackFailed = onDynamicCoverPlaybackFailed
            )
        }
    }

    fillGapItem(1)

    item(key = "song_info") {
        Box(modifier = Modifier.fillMaxWidth().onSizeChanged { onSongInfoHeightChanged(it.height) }) {
            SongInfo(
                title = title,
                artist = artist,
                isLiked = songState.isLiked,
                onToggleLike = onToggleLike,
                onArtistClick = onArtistClick,
                onAlbumClick = onAlbumClick,
                podcast = podcast,
                onToggleSubscribe = onToggleSubscribe,
                isPersonalFm = playContext == PlaybackController.CONTEXT_PERSONAL_FM,
                personalFmMode = personalFmMode,
                onPersonalFmModeClick = onPersonalFmModeClick
            )
        }
    }

    item(key = "mini_lyric") {
        Box(modifier = Modifier.fillMaxWidth().onSizeChanged { onMiniLyricHeightChanged(it.height) }) {
            AnimatedVisibility(
                visible = showMiniLyric,
                enter = expandVertically(
                    animationSpec = uiTween(300, easing = FastOutSlowInEasing)
                ) + fadeIn(
                    animationSpec = uiTween(200)
                ),
                exit = shrinkVertically(
                    animationSpec = uiTween(300, easing = FastOutSlowInEasing)
                ) + fadeOut(
                    animationSpec = uiTween(200)
                )
            ) {
                MiniLyricLine(
                    lyrics = songState.miniLyricLines,
                    currentLyricIndex = currentLyricIndex,
                    isPlaying = isPlaying,
                    isLoading = songState.isMiniLyricLoading,
                    onClick = onMiniLyricClick,
                    marquee = true
                )
            }
        }
    }

    fillGapItem(2)

    item(key = "progress") {
        // 播放器尚未拿到时长时退回歌曲详情里的时长
        val displayDuration = if (duration > 0L) duration else (songState.songDetail?.dt ?: 0L)
        Box(modifier = Modifier.fillMaxWidth().onSizeChanged { onProgressHeightChanged(it.height) }) {
            ProgressSection(
                currentPositionProvider = currentPositionProvider,
                duration = displayDuration,
                onSeek = onSeek,
                chorusStartMs = songState.chorusStartMs
            )
        }
    }

    fillGapItem(3)

    item(key = "controls") {
        val displayDuration = if (duration > 0L) duration else (songState.songDetail?.dt ?: 0L)
        Box(modifier = Modifier.fillMaxWidth().onSizeChanged { onControlsHeightChanged(it.height) }) {
            PlaybackControls(
                isPlaying = playWhenReady,
                onTogglePlay = onTogglePlay,
                onPlayNext = onPlayNext,
                onPlayPrevious = onPlayPrevious,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
                playMode = playMode,
                isRoaming = playContext == "similar_roaming",
                onDisableRoaming = onDisableRoaming,
                isIntelligence = playContext == "intelligence",
                onDisableIntelligence = onDisableIntelligence,
                isPersonalFm = playContext == PlaybackController.CONTEXT_PERSONAL_FM,
                onTrashFm = onTrashFm,
                showModeButtons = !podcast.isPodcast,
                playerButtonLayout = playerButtonLayout,
                isLiked = songState.isLiked,
                onToggleLike = onToggleLike,
                isIntelligencePreferred = isIntelligencePreferred,
                isHeartModeAvailable = isHeartModeAvailable,
                onToggleIntelligence = onToggleIntelligence,
                onSeekBack = { onSeek(PodcastSeekPolicy.seekBackTarget(currentPositionProvider())) },
                onSeekForward = { onSeek(PodcastSeekPolicy.seekForwardTarget(currentPositionProvider(), displayDuration)) },
                sleepTimerActive = sleepTimerActive,
                onSleepTimerClick = onSleepTimerClick,
                onDislikeNotSupported = onDislikeNotSupported
            )
        }
    }

    fillGapItem(4)

    item(key = "actions") {
        Box(modifier = Modifier.fillMaxWidth().onSizeChanged { onActionsHeightChanged(it.height) }) {
            ActionButtons(
                onOutputDeviceClick = onOutputDeviceClick,
                onQueueClick = onQueueClick,
                onShareClick = onShareClick,
                connectedDevice = connectedDevice,
                remoteDeviceName = remoteDeviceName,
                qualityLabel = qualityLabel,
                onQualityClick = onQualityClick,
                playerButtonLayout = playerButtonLayout,
                onMoreClick = onMoreClick,
                onSleepTimerClick = onSleepTimerClick,
                sleepTimerActive = sleepTimerActive,
                onCommentsClick = onCommentsClick,
                onLyricsClick = onLyricsClick,
                isPodcast = podcast.isPodcast,
                playbackSpeed = playbackSpeed,
                onSpeedClick = onSpeedClick
            )
        }
    }

    if (fillGap != null) {
        item(key = "${FullPlayerFillGapKeyPrefix}tail") {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val p = dynamicCoverProgressProvider().coerceIn(0f, 1f)
                        val tailPx = fillTail.roundToPx()
                        val heightPx = (tailPx * (1f - p)).roundToInt().coerceAtLeast(0)
                        val placeable = measurable.measure(constraints.copy(minHeight = heightPx, maxHeight = heightPx))
                        layout(placeable.width, heightPx) {
                            placeable.placeRelative(0, 0)
                        }
                    }
            )
        }
    }
}
