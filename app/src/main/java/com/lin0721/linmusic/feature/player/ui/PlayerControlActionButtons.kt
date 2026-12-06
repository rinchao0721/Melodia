package com.lin0721.linmusic.feature.player.ui

import android.media.AudioDeviceInfo
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.InfoCardRadius
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import com.lin0721.linmusic.core.player.PodcastSpeedPolicy
import com.lin0721.linmusic.core.preferences.PlayerButtonLayout
import com.lin0721.linmusic.core.preferences.PlayerButtonLayoutConfig
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Computer
import com.lin0721.linmusic.core.ui.icons.Devices
import com.lin0721.linmusic.core.ui.icons.Subtitles
import com.lin0721.linmusic.core.ui.icons.MoreVert
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.core.ui.icons.Comment
import com.lin0721.linmusic.core.ui.icons.Moon
import com.lin0721.linmusic.core.ui.icons.Tune

// 插件布局用的操作行：按给定按钮与顺序排布
@Composable
fun PlayerActionRow(
    buttons: List<String>,
    onOutputDeviceClick: () -> Unit,
    onQueueClick: () -> Unit,
    onShareClick: () -> Unit,
    onMoreClick: () -> Unit,
    connectedDevice: AudioDeviceInfo?,
    qualityLabel: String?,
    modifier: Modifier = Modifier,
    remoteDeviceName: String? = null,
    onQualityClick: (() -> Unit)? = null,
    onSleepTimerClick: () -> Unit = {},
    sleepTimerActive: Boolean = false,
    onCommentsClick: () -> Unit = {},
    onLyricsClick: () -> Unit = {},
    onLyricsSettingsClick: () -> Unit = {},
    playerButtonLayout: PlayerButtonLayoutConfig = PlayerButtonLayout.DEFAULT,
    isPodcast: Boolean = false,
    playbackSpeed: Float = PodcastSpeedPolicy.DEFAULT_SPEED,
    onSpeedClick: (() -> Unit)? = null
) {
    val resolvedButtons = remember(buttons, playerButtonLayout) {
        PlayerButtonLayout.resolveActionButtons(buttons, playerButtonLayout)
    }
    val coreStrings = S.player.core
    val lyricsStrings = S.player.lyrics
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        resolvedButtons.forEach { button ->
            when (button) {
                "device" -> MelodiaIconButton(onClick = onOutputDeviceClick) {
                    Icon(
                        when {
                            remoteDeviceName != null -> MelodiaIcons.Computer
                            connectedDevice != null -> deviceIcon(connectedDevice.type)
                            else -> MelodiaIcons.Devices
                        },
                        contentDescription = coreStrings.connectDeviceDesc,
                        tint = if (remoteDeviceName != null || connectedDevice != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MelodiaColors.TextSecondary
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }
                "queue" -> MelodiaIconButton(onClick = onQueueClick) {
                    Icon(MelodiaIcons.Queue, contentDescription = coreStrings.queueDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(24.dp))
                }
                "share" -> MelodiaIconButton(onClick = onShareClick) {
                    Icon(MelodiaIcons.Share, contentDescription = coreStrings.shareDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(24.dp))
                }
                "quality" -> if (isPodcast && onSpeedClick != null) {
                    PodcastSpeedChipButton(speed = playbackSpeed, onClick = onSpeedClick)
                } else {
                    QualityBadgeText(label = qualityLabel, onClick = onQualityClick)
                }
                "more" -> MelodiaIconButton(onClick = onMoreClick) {
                    Icon(MelodiaIcons.MoreVert, contentDescription = coreStrings.moreDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(24.dp))
                }
                "sleepTimer" -> MelodiaIconButton(onClick = onSleepTimerClick) {
                    Icon(
                        MelodiaIcons.Moon,
                        contentDescription = coreStrings.sleepTimerDesc,
                        tint = if (sleepTimerActive) MaterialTheme.colorScheme.primary else MelodiaColors.TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                "comments" -> MelodiaIconButton(onClick = onCommentsClick) {
                    Icon(MelodiaIcons.Comment, contentDescription = coreStrings.commentsDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(24.dp))
                }
                "lyrics" -> MelodiaIconButton(onClick = onLyricsClick) {
                    Icon(MelodiaIcons.Subtitles, contentDescription = coreStrings.fullscreenLyricsDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(24.dp))
                }
                "lyricsSettings" -> MelodiaIconButton(onClick = onLyricsSettingsClick) {
                    Icon(MelodiaIcons.Tune, contentDescription = lyricsStrings.lyricSettingsDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(24.dp))
                }
            }
        }
        if (isPodcast && onSpeedClick != null && "quality" !in resolvedButtons) {
            PodcastSpeedChipButton(speed = playbackSpeed, onClick = onSpeedClick)
        }
    }
}

// 音质短标签：跟随主题色，文案变化与出现/消失淡入淡出，点击弹出详情
@Composable
internal fun QualityBadgeText(
    label: String?,
    onClick: (() -> Unit)?
) {
    val motion = LocalUiMotion.current
    AnimatedContent(
        targetState = label,
        transitionSpec = {
            motion.transform(
                ContentTransform(
                    targetContentEnter = fadeIn(tween(220, delayMillis = 60)),
                    initialContentExit = fadeOut(tween(160)),
                    sizeTransform = null
                )
            )
        },
        label = "playbackQualityBadge"
    ) { text ->
        if (text != null) {
            Text(
                text = text,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .pressable(MelodiaPress.Pill, onClick = onClick)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                } else {
                    Modifier
                }
            )
        }
    }
}

// 控件区底部次级入口：输出设备、分享、播放队列，平板横屏下支持整合歌词控制（文A/音A切换、歌词设置）
// connectedDevice 非空时说明当前连着非扬声器设备（有线/蓝牙），图标换类型、变主题色，并在图标后显示设备名；扬声器播放时保持默认
@Composable
fun ActionButtons(
    onOutputDeviceClick: () -> Unit,
    onQueueClick: () -> Unit,
    onShareClick: () -> Unit,
    connectedDevice: AudioDeviceInfo? = null,
    remoteDeviceName: String? = null,
    // 实际音质短标签，为空时不显示
    qualityLabel: String? = null,
    onQualityClick: (() -> Unit)? = null,
    showLyricsControls: Boolean = false,
    secondaryMode: String = "translation",
    hasTranslation: Boolean = false,
    hasRoma: Boolean = false,
    onToggleSecondaryMode: (() -> Unit)? = null,
    onLyricsSettingsClick: (() -> Unit)? = null,
    playerButtonLayout: PlayerButtonLayoutConfig = PlayerButtonLayout.DEFAULT,
    onMoreClick: () -> Unit = {},
    onSleepTimerClick: () -> Unit = {},
    sleepTimerActive: Boolean = false,
    onCommentsClick: () -> Unit = {},
    onLyricsClick: () -> Unit = {},
    isPodcast: Boolean = false,
    playbackSpeed: Float = PodcastSpeedPolicy.DEFAULT_SPEED,
    onSpeedClick: (() -> Unit)? = null
) {
    val resolvedActions = remember(playerButtonLayout) {
        PlayerButtonLayout.resolveActionButtons(emptyList(), playerButtonLayout)
    }
    val showDevice = "device" in resolvedActions
    val showQuality = "quality" in resolvedActions
    val trailingActions = remember(resolvedActions) {
        resolvedActions.filter { it != "device" && it != "quality" }
    }
    val outputDeviceIcon = when {
        remoteDeviceName != null -> MelodiaIcons.Computer
        connectedDevice != null -> deviceIcon(connectedDevice.type)
        else -> MelodiaIcons.Devices
    }
    val isDeviceHighlighted = remoteDeviceName != null || connectedDevice != null
    val outputDeviceTint = if (isDeviceHighlighted) MaterialTheme.colorScheme.primary else MelodiaColors.TextSecondary
    val outputDeviceLabel = remoteDeviceName ?: connectedDevice?.let { deviceLabel(it) }

    val coreStrings = S.player.core
    val lyricsStrings = S.player.lyrics
    // 依次排入设备、音质/播客倍速、按钮三个槽位，见 ActionRowLayout
    ActionRowLayout(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.lg)
            .padding(top = MelodiaSpacing.sm, bottom = MelodiaSpacing.md)
    ) {
        Box {
            if (showDevice) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        // 反馈交给里面的图标按钮，外层只是把设备名也纳入点击区
                        .pressable(MelodiaPress.None, onClick = onOutputDeviceClick)
                ) {
                    MelodiaIconButton(
                        onClick = onOutputDeviceClick,
                        modifier = Modifier.offset(x = (-12).dp)
                    ) {
                        Icon(outputDeviceIcon, contentDescription = coreStrings.connectDeviceDesc, tint = outputDeviceTint, modifier = Modifier.size(24.dp))
                    }
                    if (outputDeviceLabel != null) {
                        Text(
                            text = outputDeviceLabel,
                            color = outputDeviceTint,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .offset(x = (-8).dp)
                                .widthIn(max = 140.dp)
                        )
                    }
                }
            }
        }
        Box {
            if (isPodcast && onSpeedClick != null) {
                PodcastSpeedChipButton(
                    speed = playbackSpeed,
                    onClick = onSpeedClick
                )
            } else if (showQuality) {
                QualityBadgeText(label = qualityLabel, onClick = onQualityClick)
            }
        }
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.xs)
            ) {
                if (showLyricsControls) {
                    val hasAnySecondary = hasTranslation || hasRoma
                    val (badgeText, badgeSub) = when (secondaryMode) {
                        "roma" -> lyricsStrings.badgeRomaPrimary to lyricsStrings.badgeSecondaryChar
                        else -> lyricsStrings.badgeTranslationPrimary to lyricsStrings.badgeSecondaryChar
                    }
                    val badgeTint = when {
                        !hasAnySecondary -> MelodiaColors.TextSecondary.copy(alpha = 0.35f)
                        secondaryMode == "none" -> MelodiaColors.TextSecondary.copy(alpha = 0.65f)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .pressable(if (hasAnySecondary && onToggleSecondaryMode != null) MelodiaPress.Icon else MelodiaPress.None) {
                                if (hasAnySecondary) onToggleSecondaryMode?.invoke()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = badgeText,
                                color = badgeTint,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = badgeSub,
                                color = badgeTint,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(start = 1.dp, bottom = 1.dp)
                            )
                        }
                    }

                    if (onLyricsSettingsClick != null) {
                        MelodiaIconButton(onClick = onLyricsSettingsClick) {
                            Icon(
                                imageVector = MelodiaIcons.Tune,
                                contentDescription = lyricsStrings.lyricSettingsDesc,
                                tint = MelodiaColors.TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                trailingActions.forEachIndexed { idx, actionKey ->
                    val isLast = idx == trailingActions.lastIndex
                    val btnModifier = if (isLast && !showLyricsControls) Modifier.offset(x = 12.dp) else Modifier
                    when (actionKey) {
                        "share" -> MelodiaIconButton(onClick = onShareClick, modifier = btnModifier) {
                            Icon(
                                imageVector = MelodiaIcons.Share,
                                contentDescription = coreStrings.shareDesc,
                                tint = MelodiaColors.TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        "queue" -> MelodiaIconButton(onClick = onQueueClick, modifier = btnModifier) {
                            Icon(MelodiaIcons.Queue, contentDescription = coreStrings.queueDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(24.dp))
                        }
                        "more" -> MelodiaIconButton(onClick = onMoreClick, modifier = btnModifier) {
                            Icon(MelodiaIcons.MoreVert, contentDescription = coreStrings.moreDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(24.dp))
                        }
                        "sleepTimer" -> MelodiaIconButton(onClick = onSleepTimerClick, modifier = btnModifier) {
                            Icon(
                                MelodiaIcons.Moon,
                                contentDescription = coreStrings.sleepTimerDesc,
                                tint = if (sleepTimerActive) MaterialTheme.colorScheme.primary else MelodiaColors.TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        "comments" -> MelodiaIconButton(onClick = onCommentsClick, modifier = btnModifier) {
                            Icon(MelodiaIcons.Comment, contentDescription = coreStrings.commentsDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(24.dp))
                        }
                        "lyrics" -> MelodiaIconButton(onClick = onLyricsClick, modifier = btnModifier) {
                            Icon(MelodiaIcons.Subtitles, contentDescription = coreStrings.fullscreenLyricsDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        }
    }
}

// 底部操作行：按钮按自身宽度靠右，音质尽量居中、碰到按钮就左移、仍放不下则隐藏，设备名只用音质左侧剩余宽度
@Composable
private fun ActionRowLayout(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val gap = MelodiaSpacing.sm.roundToPx()
        val buttons = measurables[2].measure(loose)
        val buttonsX = (width - buttons.width).coerceAtLeast(0)
        val quality = measurables[1].measure(loose.copy(maxWidth = buttonsX))
        val qualityX = minOf((width - quality.width) / 2, buttonsX - gap - quality.width)
        val showQuality = quality.width > 0 && qualityX >= 0
        val deviceMaxWidth = ((if (showQuality) qualityX else buttonsX) - gap).coerceAtLeast(0)
        val device = measurables[0].measure(loose.copy(maxWidth = deviceMaxWidth))
        val height = maxOf(device.height, quality.height, buttons.height)
        layout(width, height) {
            device.placeRelative(0, (height - device.height) / 2)
            if (showQuality) quality.placeRelative(qualityX, (height - quality.height) / 2)
            buttons.placeRelative(buttonsX, (height - buttons.height) / 2)
        }
    }
}
