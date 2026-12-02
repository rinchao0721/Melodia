package com.lin0721.linmusic.feature.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.player.PodcastSpeedPolicy
import com.lin0721.linmusic.core.ui.components.PlayPauseIcon
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import com.lin0721.linmusic.core.plugin.ControlVariant
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lin0721.linmusic.core.plugin.CONTROL_BUTTONS
import com.lin0721.linmusic.core.preferences.PlayerButton
import com.lin0721.linmusic.core.preferences.PlayerButtonLayout
import com.lin0721.linmusic.core.preferences.PlayerButtonLayoutConfig
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.ui.interaction.pressScale
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.InfoCardRadius
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.outlinedControls
import com.lin0721.linmusic.core.ui.theme.styledButtonShape
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Repeat
import com.lin0721.linmusic.core.ui.icons.RepeatOne
import com.lin0721.linmusic.core.ui.icons.Shuffle
import com.lin0721.linmusic.core.ui.icons.SkipNext
import com.lin0721.linmusic.core.ui.icons.SkipPrevious
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Favorite
import com.lin0721.linmusic.core.ui.icons.FavoriteFilled
import com.lin0721.linmusic.core.ui.icons.Forward15
import com.lin0721.linmusic.core.ui.icons.Infinity
import com.lin0721.linmusic.core.ui.icons.Moon
import com.lin0721.linmusic.core.ui.icons.Replay15
import com.lin0721.linmusic.core.ui.icons.Sparkle
import com.lin0721.linmusic.core.ui.icons.ThumbDown

// 主控件行：左槽位、上一曲、播放暂停、下一曲、右槽位
@Composable
fun PlaybackControls(
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    playMode: PlayMode,
    isRoaming: Boolean = false,
    onDisableRoaming: () -> Unit = {},
    isIntelligence: Boolean = false,
    onDisableIntelligence: () -> Unit = {},
    isPersonalFm: Boolean = false,
    onTrashFm: () -> Unit = {},
    // 播客没有随机与循环，隐藏后用等宽占位保持播放键居中；左侧槽位在播客模式下放置倍速入口
    showModeButtons: Boolean = true,
    isPodcast: Boolean = false,
    playbackSpeed: Float = PodcastSpeedPolicy.DEFAULT_SPEED,
    onSpeedClick: (() -> Unit)? = null,
    playerButtonLayout: PlayerButtonLayoutConfig = PlayerButtonLayout.DEFAULT,
    isLiked: Boolean = false,
    onToggleLike: () -> Unit = {},
    isIntelligencePreferred: Boolean = false,
    isHeartModeAvailable: Boolean = true,
    onToggleIntelligence: () -> Unit = {},
    onSeekBack: () -> Unit = {},
    onSeekForward: () -> Unit = {},
    sleepTimerActive: Boolean = false,
    onSleepTimerClick: () -> Unit = {},
    onDislikeNotSupported: () -> Unit = {}
) {
    val resolvedButtons = remember(playerButtonLayout, isPersonalFm, showModeButtons) {
        PlayerButtonLayout.resolveControlButtons(
            buttons = CONTROL_BUTTONS,
            config = playerButtonLayout,
            isPersonalFm = isPersonalFm,
            isPodcast = !showModeButtons
        )
    }
    val prevIdx = resolvedButtons.indexOf("previous")
    val nextIdx = resolvedButtons.indexOf("next")
    val leftKey = if (prevIdx > 0) resolvedButtons[0] else null
    val rightKey = if (nextIdx >= 0 && nextIdx < resolvedButtons.lastIndex) resolvedButtons[nextIdx + 1] else null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.lg)
            .padding(top = MelodiaSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isPodcast && onSpeedClick != null) {
            PodcastSpeedChipButton(
                speed = playbackSpeed,
                onClick = onSpeedClick,
                modifier = Modifier.offset(x = (-6).dp)
            )
        } else if (leftKey != null) {
            if (!isPersonalFm && leftKey == PlayerButton.SHUFFLE.key && (isRoaming || isIntelligence)) {
                MelodiaIconButton(
                    onClick = {
                        if (isRoaming) onDisableRoaming() else onDisableIntelligence()
                    },
                    modifier = Modifier.offset(x = (-10).dp)
                ) {
                    Icon(
                        imageVector = if (isRoaming) MelodiaIcons.Infinity else MelodiaIcons.Sparkle,
                        contentDescription = null,
                        tint = MelodiaColors.TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                PlayerSlotButton(
                    buttonKey = leftKey,
                    playMode = playMode,
                    onToggleShuffle = onToggleShuffle,
                    onToggleRepeat = onToggleRepeat,
                    isPersonalFm = isPersonalFm,
                    onTrashFm = onTrashFm,
                    isLiked = isLiked,
                    onToggleLike = onToggleLike,
                    isHeartModeActive = isIntelligencePreferred || isIntelligence,
                    isHeartModeAvailable = isHeartModeAvailable,
                    onToggleIntelligence = onToggleIntelligence,
                    onSeekBack = onSeekBack,
                    onSeekForward = onSeekForward,
                    sleepTimerActive = sleepTimerActive,
                    onSleepTimerClick = onSleepTimerClick,
                    onDislikeNotSupported = onDislikeNotSupported,
                    modifier = Modifier.offset(x = (-10).dp)
                )
            }
        } else {
            Spacer(Modifier.size(ModeButtonSlot))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val outlined = outlinedControls
            val transportOutline = if (outlined) Modifier.border(1.dp, MelodiaColors.Outline, CircleShape) else Modifier
            MelodiaIconButton(
                onClick = onPlayPrevious,
                enabled = !isPersonalFm,
                style = MelodiaPress.Transport,
                modifier = transportOutline
            ) {
                Icon(
                    MelodiaIcons.SkipPrevious,
                    contentDescription = null,
                    tint = if (isPersonalFm) MelodiaColors.TextSecondary.copy(alpha = 0.35f) else MelodiaColors.TextPrimary,
                    modifier = Modifier.size(46.dp)
                )
            }
            PlayPauseFab(isPlaying, onTogglePlay)
            MelodiaIconButton(onClick = onPlayNext, style = MelodiaPress.Transport, modifier = transportOutline) {
                Icon(MelodiaIcons.SkipNext, contentDescription = null, tint = MelodiaColors.TextPrimary, modifier = Modifier.size(46.dp))
            }
        }

        if (rightKey != null) {
            PlayerSlotButton(
                buttonKey = rightKey,
                playMode = playMode,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
                isPersonalFm = isPersonalFm,
                onTrashFm = onTrashFm,
                isLiked = isLiked,
                onToggleLike = onToggleLike,
                isHeartModeActive = isIntelligencePreferred || isIntelligence,
                isHeartModeAvailable = isHeartModeAvailable,
                onToggleIntelligence = onToggleIntelligence,
                onSeekBack = onSeekBack,
                onSeekForward = onSeekForward,
                sleepTimerActive = sleepTimerActive,
                onSleepTimerClick = onSleepTimerClick,
                onDislikeNotSupported = onDislikeNotSupported,
                modifier = Modifier.offset(x = 10.dp)
            )
        } else {
            Spacer(Modifier.size(ModeButtonSlot))
        }
    }
}

// 播控行可自定义槽位按钮的统一渲染
@Composable
internal fun PlayerSlotButton(
    buttonKey: String,
    playMode: PlayMode,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    isPersonalFm: Boolean,
    onTrashFm: () -> Unit,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    isHeartModeActive: Boolean,
    isHeartModeAvailable: Boolean,
    onToggleIntelligence: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    sleepTimerActive: Boolean,
    onSleepTimerClick: () -> Unit,
    onDislikeNotSupported: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp,
    activeTint: Color = MelodiaColors.TextPrimary,
    inactiveTint: Color = MelodiaColors.TextSecondary
) {
    when (buttonKey) {
        PlayerButton.SHUFFLE.key -> MelodiaIconButton(onClick = onToggleShuffle, modifier = modifier) {
            Icon(
                MelodiaIcons.Shuffle,
                contentDescription = "随机播放",
                tint = if (playMode == PlayMode.SHUFFLE) activeTint else inactiveTint,
                modifier = Modifier.size(iconSize)
            )
        }
        PlayerButton.REPEAT.key -> MelodiaIconButton(onClick = onToggleRepeat, modifier = modifier) {
            Icon(
                if (playMode == PlayMode.SINGLE_LOOP) MelodiaIcons.RepeatOne else MelodiaIcons.Repeat,
                contentDescription = "循环模式",
                tint = if (playMode == PlayMode.SINGLE_LOOP) activeTint else inactiveTint,
                modifier = Modifier.size(iconSize)
            )
        }
        PlayerButton.PLAY_MODE.key -> MelodiaIconButton(
            onClick = if (playMode == PlayMode.LIST_LOOP) onToggleRepeat else onToggleShuffle,
            modifier = modifier
        ) {
            Icon(
                when (playMode) {
                    PlayMode.LIST_LOOP -> MelodiaIcons.Repeat
                    PlayMode.SINGLE_LOOP -> MelodiaIcons.RepeatOne
                    PlayMode.SHUFFLE -> MelodiaIcons.Shuffle
                },
                contentDescription = when (playMode) {
                    PlayMode.LIST_LOOP -> "列表循环"
                    PlayMode.SINGLE_LOOP -> "单曲循环"
                    PlayMode.SHUFFLE -> "随机播放"
                },
                tint = activeTint,
                modifier = Modifier.size(iconSize)
            )
        }
        PlayerButton.HEART_MODE.key -> {
            val motion = LocalUiMotion.current
            val targetTint = when {
                !isHeartModeAvailable -> inactiveTint.copy(alpha = 0.35f)
                isHeartModeActive -> MaterialTheme.colorScheme.primary
                else -> inactiveTint
            }
            val animatedTint by animateColorAsState(
                targetValue = targetTint,
                animationSpec = uiTween(200),
                label = "heartModeTint"
            )
            val heartScale = remember { Animatable(1f) }
            var hasInitialized by remember { mutableStateOf(false) }
            LaunchedEffect(isHeartModeActive) {
                if (!hasInitialized) {
                    hasInitialized = true
                    return@LaunchedEffect
                }
                if (motion.enabled) {
                    heartScale.snapTo(0.85f)
                    heartScale.animateTo(1f, motion.tween(200))
                } else {
                    heartScale.snapTo(1f)
                }
            }
            MelodiaIconButton(onClick = onToggleIntelligence, modifier = modifier) {
                Icon(
                    MelodiaIcons.Sparkle,
                    contentDescription = "心动模式",
                    tint = animatedTint,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            scaleX = heartScale.value
                            scaleY = heartScale.value
                        }
                )
            }
        }
        PlayerButton.LIKE.key -> MelodiaIconButton(onClick = onToggleLike, modifier = modifier) {
            Icon(
                if (isLiked) MelodiaIcons.FavoriteFilled else MelodiaIcons.Favorite,
                contentDescription = if (isLiked) "取消喜欢" else "喜欢",
                tint = if (isLiked) MaterialTheme.colorScheme.primary else inactiveTint,
                modifier = Modifier.size(iconSize)
            )
        }
        PlayerButton.DISLIKE.key -> MelodiaIconButton(
            onClick = { if (isPersonalFm) onTrashFm() else onDislikeNotSupported() },
            modifier = modifier
        ) {
            Icon(
                if (isPersonalFm) MelodiaIcons.Delete else MelodiaIcons.ThumbDown,
                contentDescription = "不喜欢",
                tint = if (isPersonalFm) inactiveTint else inactiveTint.copy(alpha = 0.65f),
                modifier = Modifier.size(iconSize)
            )
        }
        PlayerButton.SEEK_BACK.key -> MelodiaIconButton(onClick = onSeekBack, modifier = modifier) {
            Icon(
                MelodiaIcons.Replay15,
                contentDescription = "快退 15 秒",
                tint = inactiveTint,
                modifier = Modifier.size(iconSize)
            )
        }
        PlayerButton.SEEK_FORWARD.key -> MelodiaIconButton(onClick = onSeekForward, modifier = modifier) {
            Icon(
                MelodiaIcons.Forward15,
                contentDescription = "快进 15 秒",
                tint = inactiveTint,
                modifier = Modifier.size(iconSize)
            )
        }
        PlayerButton.SLEEP_TIMER.key -> MelodiaIconButton(onClick = onSleepTimerClick, modifier = modifier) {
            Icon(
                MelodiaIcons.Moon,
                contentDescription = "定时关闭",
                tint = if (sleepTimerActive) MaterialTheme.colorScheme.primary else inactiveTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

// 大播放键：按下变淡，松手或点击后恢复
@Composable
internal fun PlayPauseFab(isPlaying: Boolean, onTogglePlay: () -> Unit, scale: Float = 1f, outlined: Boolean = outlinedControls) {
    val motion = LocalUiMotion.current
    val playInteraction = remember { MutableInteractionSource() }
    val isPressed by playInteraction.collectIsPressedAsState()
    val buttonAlpha = remember { Animatable(1f) }
    var clickTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            buttonAlpha.animateTo(0.70f, motion.tween(durationMillis = 80))
        } else if (clickTrigger == 0) {
            buttonAlpha.animateTo(1f, motion.tween(durationMillis = 200, easing = FastOutSlowInEasing))
        }
    }

    LaunchedEffect(clickTrigger) {
        if (clickTrigger > 0) {
            buttonAlpha.snapTo(0.70f)
            buttonAlpha.animateTo(1f, motion.tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
    }

    FloatingActionButton(
        onClick = {
            clickTrigger++
            onTogglePlay()
        },
        containerColor = if (outlined) Color.Transparent else MelodiaColors.TextPrimary,
        shape = styledButtonShape(CircleShape),
        elevation = if (outlined) FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp) else FloatingActionButtonDefaults.elevation(),
        interactionSource = playInteraction,
        modifier = Modifier
            .size(72.dp * scale)
            .then(if (outlined) Modifier.border(2.dp, MelodiaColors.TextPrimary, styledButtonShape(CircleShape)) else Modifier)
            .graphicsLayer {
                alpha = buttonAlpha.value
            }
    ) {
        PlayPauseIcon(isPlaying, if (outlined) MelodiaColors.TextPrimary else MelodiaColors.InverseText, size = 42.dp * scale)
    }
}

// 插件布局用的控制行：按给定按钮与顺序排布，播客不显示模式类按钮
@Composable
fun PlaybackControlRow(
    buttons: List<String>,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    playMode: PlayMode,
    showModeButtons: Boolean,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    variant: ControlVariant = ControlVariant.DEFAULT,
    isPersonalFm: Boolean = false,
    onTrashFm: () -> Unit = {},
    playerButtonLayout: PlayerButtonLayoutConfig = PlayerButtonLayout.DEFAULT,
    isLiked: Boolean = false,
    onToggleLike: () -> Unit = {},
    isIntelligencePreferred: Boolean = false,
    isHeartModeAvailable: Boolean = true,
    onToggleIntelligence: () -> Unit = {},
    onSeekBack: () -> Unit = {},
    onSeekForward: () -> Unit = {},
    sleepTimerActive: Boolean = false,
    onSleepTimerClick: () -> Unit = {},
    onDislikeNotSupported: () -> Unit = {}
) {
    val outlined = variant == ControlVariant.OUTLINED || (variant == ControlVariant.DEFAULT && outlinedControls)
    val transportOutline = if (outlined) Modifier.border(1.dp, MelodiaColors.Outline, CircleShape) else Modifier
    val resolvedButtons = remember(buttons, playerButtonLayout, isPersonalFm, showModeButtons) {
        PlayerButtonLayout.resolveControlButtons(
            buttons = buttons,
            config = playerButtonLayout,
            isPersonalFm = isPersonalFm,
            isPodcast = !showModeButtons
        )
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp * scale),
        verticalAlignment = Alignment.CenterVertically
    ) {
        resolvedButtons.forEach { button ->
            when (button) {
                "previous" -> MelodiaIconButton(
                    onClick = onPlayPrevious,
                    enabled = !isPersonalFm,
                    style = MelodiaPress.Transport,
                    modifier = transportOutline
                ) {
                    Icon(
                        MelodiaIcons.SkipPrevious,
                        contentDescription = "上一首",
                        tint = if (isPersonalFm) MelodiaColors.TextSecondary.copy(alpha = 0.35f) else MelodiaColors.TextPrimary,
                        modifier = Modifier.size(46.dp * scale)
                    )
                }
                // plain：播放键与切歌键同样是无底色图标
                "playPause" -> if (variant == ControlVariant.PLAIN) {
                    MelodiaIconButton(onClick = onTogglePlay, style = MelodiaPress.Transport) {
                        PlayPauseIcon(isPlaying, MelodiaColors.TextPrimary, size = 46.dp * scale)
                    }
                } else {
                    PlayPauseFab(isPlaying, onTogglePlay, scale, outlined)
                }
                "next" -> MelodiaIconButton(onClick = onPlayNext, style = MelodiaPress.Transport, modifier = transportOutline) {
                    Icon(MelodiaIcons.SkipNext, contentDescription = "下一首", tint = MelodiaColors.TextPrimary, modifier = Modifier.size(46.dp * scale))
                }
                else -> PlayerSlotButton(
                    buttonKey = button,
                    playMode = playMode,
                    onToggleShuffle = onToggleShuffle,
                    onToggleRepeat = onToggleRepeat,
                    isPersonalFm = isPersonalFm,
                    onTrashFm = onTrashFm,
                    isLiked = isLiked,
                    onToggleLike = onToggleLike,
                    isHeartModeActive = isIntelligencePreferred,
                    isHeartModeAvailable = isHeartModeAvailable,
                    onToggleIntelligence = onToggleIntelligence,
                    onSeekBack = onSeekBack,
                    onSeekForward = onSeekForward,
                    sleepTimerActive = sleepTimerActive,
                    onSleepTimerClick = onSleepTimerClick,
                    onDislikeNotSupported = onDislikeNotSupported,
                    iconSize = 28.dp * scale
                )
            }
        }
    }
}

// 与图标按钮同宽的占位
private val ModeButtonSlot = 40.dp

@Composable
fun PodcastSpeedChipButton(
    speed: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = PodcastSpeedPolicy.toTenth(speed) != PodcastSpeedPolicy.DEFAULT_TENTH
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .width(ModeButtonSlot)
            .clip(CircleShape)
            .background(if (active) accent.copy(alpha = 0.2f) else MelodiaColors.Overlay.copy(alpha = 0.1f))
            .border(
                width = 1.dp,
                color = if (active) accent else MelodiaColors.Overlay.copy(alpha = 0.16f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = PodcastSpeedPolicy.format(speed),
            color = if (active) accent else MelodiaColors.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
