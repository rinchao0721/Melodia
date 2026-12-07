package com.lin0721.linmusic.feature.recognition.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.RecognitionStrings
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.PlayingEqualizerBars
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.components.SongRow
import com.lin0721.linmusic.core.ui.components.SongRowData
import com.lin0721.linmusic.core.ui.theme.FallbackBase
import com.lin0721.linmusic.core.ui.theme.InfoCardRadius
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.PillRadius
import com.lin0721.linmusic.core.ui.theme.TimerWarningRed
import com.lin0721.linmusic.core.ui.theme.coverCardGradient
import com.lin0721.linmusic.core.ui.theme.extractBaseColorFromUrl
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.player.ui.formatTime
import com.lin0721.linmusic.feature.recognition.domain.AttemptStatus
import com.lin0721.linmusic.feature.recognition.domain.MatchAttempt
import com.lin0721.linmusic.feature.recognition.domain.RecognitionCandidate
import com.lin0721.linmusic.feature.recognition.domain.RecognitionMode
import com.lin0721.linmusic.feature.recognition.domain.RecognitionNowPlaying
import com.lin0721.linmusic.feature.recognition.domain.RecognitionProgress
import com.lin0721.linmusic.feature.recognition.engine.RecognitionSession
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.Close
import com.lin0721.linmusic.core.ui.icons.Refresh

private val WaveformHeight = 160.dp
private val PillShape = RoundedCornerShape(PillRadius)

@Composable
private fun Headline(title: String, subtitle: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)) {
        Text(text = title, color = MelodiaColors.TextPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        if (subtitle != null) {
            Text(text = subtitle, color = MelodiaColors.TextSecondary, fontSize = 15.sp)
        }
    }
}

// ─── 聆听中 ───

@Composable
internal fun RecognitionListeningContent(
    progress: RecognitionProgress,
    mode: RecognitionMode?,
    showModeSwitch: Boolean,
    onSwitchMode: (RecognitionMode) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recognition = S.recognition
    val recordedSeconds = (progress.recordedMs / 1000).toInt()
    val matching = progress.attempts.lastOrNull { it.status == AttemptStatus.MATCHING }
    val progressText = when {
        matching != null -> recognition.recordedMatchingAttempt(recordedSeconds, progress.attempts.indexOf(matching) + 1)
        progress.recordedMs < RecognitionSession.WINDOW_SECONDS * 1000L ->
            recognition.recordedWaitWindow(recordedSeconds, RecognitionSession.WINDOW_SECONDS)
        else -> recognition.recordedSeconds(recordedSeconds)
    }
    val isPlayback = mode == RecognitionMode.PLAYBACK
    val roundText = if (progress.round > 1) recognition.roundProgress(progress.round, progressText) else progressText
    val subtitle = if (isPlayback) recognition.playbackListeningSubtitle(roundText) else roundText

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        if (showModeSwitch && mode != null) {
            Spacer(Modifier.height(MelodiaSpacing.md))
            RecognitionModeSwitch(selected = mode, onSelect = onSwitchMode)
            Spacer(Modifier.height(MelodiaSpacing.lg))
        } else {
            Spacer(Modifier.height(28.dp))
        }
        Headline(title = recognition.listeningTitle, subtitle = subtitle)
        if (isPlayback) {
            Spacer(Modifier.height(MelodiaSpacing.md))
            Surface(shape = RoundedCornerShape(12.dp), color = MelodiaColors.Surface.copy(alpha = 0.6f)) {
                Text(
                    text = recognition.playbackBackgroundHint,
                    color = MelodiaColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
            Spacer(Modifier.height(28.dp))
        } else {
            Spacer(Modifier.height(if (showModeSwitch) 48.dp else 72.dp))
        }
        RecognitionWaveform(
            levels = progress.levels,
            highlightStartSecond = matching?.startSecond,
            modifier = Modifier.fillMaxWidth().height(WaveformHeight)
        )
        Spacer(Modifier.height(14.dp))
        RecognitionTimeAxis()
        if (progress.attempts.isNotEmpty()) {
            Spacer(Modifier.height(44.dp))
            AttemptChips(progress.attempts)
        }
        Spacer(Modifier.weight(1f))
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = MelodiaSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)
        ) {
            MelodiaIconButton(
                onClick = onCancel,
                containerColor = MelodiaColors.Surface,
                modifier = Modifier.size(64.dp)
            ) {
                Icon(MelodiaIcons.Close, contentDescription = recognition.cancelRecognitionDesc, tint = MelodiaColors.TextPrimary, modifier = Modifier.size(26.dp))
            }
            Text(text = S.common.cancel, color = MelodiaColors.TextSecondary, fontSize = 13.sp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttemptChips(attempts: List<MatchAttempt>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = S.recognition.matchProgressTitle, color = MelodiaColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)
        ) {
            attempts.forEach { AttemptChip(it) }
        }
    }
}

@Composable
private fun AttemptChip(attempt: MatchAttempt) {
    val recognition = S.recognition
    val range = recognition.attemptRangeSeconds(attempt.startSecond, attempt.startSecond + RecognitionSession.WINDOW_SECONDS)
    val active = attempt.status == AttemptStatus.MATCHING || attempt.status == AttemptStatus.HIT
    val label = when (attempt.status) {
        AttemptStatus.MATCHING -> recognition.attemptMatching(range)
        AttemptStatus.MISSED -> recognition.attemptMissed(range)
        AttemptStatus.SILENT -> recognition.attemptSilent(range)
        AttemptStatus.HIT -> recognition.attemptHit(range)
    }
    Surface(
        shape = PillShape,
        color = if (active) MelodiaColors.AccentText.copy(alpha = 0.16f) else MelodiaColors.Surface,
        modifier = if (active) Modifier.border(1.dp, MelodiaColors.Accent.copy(alpha = 0.75f), PillShape) else Modifier
    ) {
        Row(
            modifier = Modifier.height(32.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (active) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(TimerWarningRed))
            } else {
                Icon(MelodiaIcons.Close, contentDescription = null, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(14.dp))
            }
            Text(text = label, color = if (active) MelodiaColors.TextPrimary else MelodiaColors.TextSecondary, fontSize = 13.sp)
        }
    }
}

// ─── 识别结果 ───

@Composable
internal fun RecognitionFoundContent(
    state: RecognitionUiState.Found,
    nowPlaying: RecognitionNowPlaying?,
    positionProvider: () -> Long,
    onOpen: (RecognitionCandidate) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recognition = S.recognition
    val best = state.candidates.first()
    val others = state.candidates.drop(1)
    val hitSecond = state.windowStartSecond + RecognitionSession.WINDOW_SECONDS

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(MelodiaSpacing.md))
                RecognitionWaveform(
                    levels = state.progress.levels,
                    highlightStartSecond = state.windowStartSecond,
                    highlight = WaveformHighlight.Bars,
                    showPendingSlots = false,
                    barColor = MelodiaColors.TextPrimary.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                )
                Spacer(Modifier.height(MelodiaSpacing.sm))
                Text(
                    text = recognition.hitAtSecond(hitSecond, state.windowStartSecond),
                    color = MelodiaColors.TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(20.dp))
                BestMatchCard(
                    candidate = best,
                    nowPlaying = nowPlaying?.takeIf { it.songId == best.songId },
                    positionProvider = positionProvider,
                    onOpen = { onOpen(best) }
                )
            }
            if (others.isNotEmpty()) {
                Spacer(Modifier.height(MelodiaSpacing.lg))
                Text(
                    text = recognition.otherMatchesTitle,
                    color = MelodiaColors.TextSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = MelodiaSpacing.xs)
                )
                others.forEach { candidate ->
                    val isCurrent = nowPlaying?.songId == candidate.songId
                    val position = formatTime(candidate.startTimeMs)
                    SongRow(
                        data = SongRowData(
                            id = candidate.songId,
                            title = candidate.title,
                            artist = recognition.candidateSubtitle(candidate.artists, position),
                            coverUrl = candidate.coverUrl,
                            qualitySongId = candidate.songId
                        ),
                        isActive = isCurrent,
                        isPlaying = nowPlaying?.isPlaying == true,
                        onClick = { onOpen(candidate) },
                        showDownloadBadge = false
                    ) {
                        // 正在播放时由行内音柱与红色歌名表示，不再显示播放按钮
                        if (!isCurrent) MelodiaIconButton(
                            onClick = { onOpen(candidate) },
                            containerColor = MelodiaColors.Surface,
                            modifier = Modifier.padding(start = MelodiaSpacing.sm).size(44.dp)
                        ) {
                            Icon(
                                MelodiaIcons.Play,
                                contentDescription = recognition.playCandidateFromDesc(position, candidate.title),
                                tint = MelodiaColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }
        MelodiaButton(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = MelodiaColors.Surface, contentColor = MelodiaColors.TextPrimary),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.md)
                .height(48.dp)
        ) {
            Icon(MelodiaIcons.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(MelodiaSpacing.sm))
            Text(text = recognition.identifyAgainButton, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun BestMatchCard(
    candidate: RecognitionCandidate,
    nowPlaying: RecognitionNowPlaying?,
    positionProvider: () -> Long,
    onOpen: () -> Unit
) {
    val recognition = S.recognition
    val context = LocalContext.current
    var baseColor by remember(candidate.coverUrl) { mutableStateOf(FallbackBase) }
    LaunchedEffect(candidate.coverUrl) {
        baseColor = extractBaseColorFromUrl(context, candidate.coverUrl)
    }
    val animatedBase by animateColorAsState(baseColor, uiTween(400), label = "recognition_card_color")
    val positionText = formatTime(candidate.startTimeMs)

    val cardShape = RoundedCornerShape(InfoCardRadius)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(style = MelodiaPress.Card, shape = cardShape, role = Role.Button, onClick = onOpen)
            .clip(cardShape)
            .background(Brush.linearGradient(coverCardGradient(animatedBase, 0.4f)))
            .padding(MelodiaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(96.dp).clip(RoundedCornerShape(8.dp))) {
                AsyncImage(
                    model = "${candidate.coverUrl}?param=300y300",
                    contentDescription = recognition.coverContentDesc(candidate.title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (nowPlaying != null) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        PlayingEqualizerBars(color = MelodiaColors.OnCoverCard, animate = nowPlaying.isPlaying)
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.xs)) {
                Text(text = recognition.bestMatchLabel, color = MelodiaColors.OnCoverCard.copy(alpha = 0.72f), fontSize = 12.sp)
                Text(
                    text = candidate.title,
                    color = MelodiaColors.OnCoverCard,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = candidate.artists,
                    color = MelodiaColors.OnCoverCard.copy(alpha = 0.72f),
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (candidate.durationMs > 0) {
            // 正在播放时跟随实际进度，否则停在命中位置
            val displayMs = if (nowPlaying != null) positionProvider() else candidate.startTimeMs
            val fraction = (displayMs.toFloat() / candidate.durationMs).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)) {
                HitPositionBar(fraction)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (nowPlaying != null) formatTime(displayMs) else recognition.matchedPosition(positionText),
                        color = MelodiaColors.OnCoverCard.copy(alpha = 0.72f),
                        fontSize = 12.sp
                    )
                    Text(text = formatTime(candidate.durationMs), color = MelodiaColors.OnCoverCard.copy(alpha = 0.72f), fontSize = 12.sp)
                }
            }
        }
        MelodiaButton(
            onClick = onOpen,
            colors = ButtonDefaults.buttonColors(containerColor = MelodiaColors.TextPrimary, contentColor = MelodiaColors.Background),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            if (nowPlaying != null) {
                PlayingEqualizerBars(color = MelodiaColors.Background, animate = nowPlaying.isPlaying)
                Spacer(Modifier.width(MelodiaSpacing.sm))
                Text(
                    text = if (nowPlaying.isPlaying) recognition.statusPlaying else recognition.statusPaused,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(MelodiaIcons.Play, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(MelodiaSpacing.sm))
                Text(text = recognition.playFromPosition(positionText), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HitPositionBar(fraction: Float) {
    Box(modifier = Modifier.fillMaxWidth().height(12.dp), contentAlignment = Alignment.CenterStart) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MelodiaColors.OnCoverCard.copy(alpha = 0.25f))
        )
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MelodiaColors.OnCoverCard)
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .offset(x = (maxWidth - 12.dp) * fraction)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(MelodiaColors.OnCoverCard)
            )
        }
    }
}

// ─── 未识别到 / 失败 / 已停止 ───

@Composable
internal fun RecognitionFailedContent(
    reason: RecognitionFailedReason,
    progress: RecognitionProgress,
    mode: RecognitionMode?,
    onRetry: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recognition = S.recognition
    val (title, subtitle) = failureCopy(reason, progress, mode, recognition)
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(28.dp))
        Headline(title = title, subtitle = subtitle)
        if (progress.levels.isNotEmpty()) {
            Spacer(Modifier.height(72.dp))
            RecognitionWaveform(
                levels = progress.levels,
                barColor = MelodiaColors.TextPrimary.copy(alpha = 0.28f),
                modifier = Modifier.fillMaxWidth().height(WaveformHeight)
            )
            Spacer(Modifier.height(14.dp))
            RecognitionTimeAxis()
        }
        if (progress.attempts.isNotEmpty()) {
            Spacer(Modifier.height(44.dp))
            AttemptChips(progress.attempts)
        }
        if (reason == RecognitionFailedReason.NOT_FOUND || reason == RecognitionFailedReason.SILENT) {
            Spacer(Modifier.height(MelodiaSpacing.md))
            Text(text = recognition.retryTips, color = MelodiaColors.TextSecondary, fontSize = 14.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = MelodiaSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MelodiaButton(
                onClick = onOpenHistory,
                colors = ButtonDefaults.buttonColors(containerColor = MelodiaColors.Surface, contentColor = MelodiaColors.TextPrimary),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Text(text = recognition.viewHistoryButton, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            MelodiaButton(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = MelodiaColors.Accent, contentColor = MelodiaColors.OnAccent),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Icon(MelodiaIcons.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(MelodiaSpacing.sm))
                Text(text = recognition.retryButton, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun failureCopy(
    reason: RecognitionFailedReason,
    progress: RecognitionProgress,
    mode: RecognitionMode?,
    recognition: RecognitionStrings
): Pair<String, String?> =
    when (reason) {
        RecognitionFailedReason.NOT_FOUND -> recognition.failedNotFoundTitle to if (progress.round > 1) {
            recognition.notFoundMultiRound(progress.round, RecognitionSession.MAX_SECONDS)
        } else {
            recognition.notFoundSingleRound(RecognitionSession.MAX_SECONDS, progress.attempts.size)
        }
        RecognitionFailedReason.SILENT -> recognition.failedNotFoundTitle to if (mode == RecognitionMode.PLAYBACK) {
            recognition.failedPlaybackSilentSubtitle
        } else {
            recognition.failedMicSilentSubtitle
        }
        RecognitionFailedReason.NETWORK -> recognition.failedTitle to recognition.failedNetworkSubtitle
        RecognitionFailedReason.ENGINE_UNAVAILABLE -> recognition.failedTitle to recognition.failedEngineSubtitle
        RecognitionFailedReason.RECORDER_UNAVAILABLE -> recognition.failedTitle to if (mode == RecognitionMode.PLAYBACK) {
            recognition.failedPlaybackRecorderSubtitle
        } else {
            recognition.failedMicRecorderSubtitle
        }
        RecognitionFailedReason.STOPPED -> recognition.failedStoppedTitle to recognition.failedStoppedSubtitle
        RecognitionFailedReason.UNKNOWN -> recognition.failedTitle to recognition.failedUnknownSubtitle
    }

// ─── 麦克风权限 ───

@Composable
internal fun RecognitionPermissionContent(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recognition = S.recognition
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(28.dp))
        Headline(
            title = recognition.micPermissionTitle,
            subtitle = if (permanentlyDenied) {
                recognition.micPermissionDeniedSubtitle
            } else {
                recognition.micPermissionRationaleSubtitle
            }
        )
        Spacer(Modifier.weight(1f))
        MelodiaButton(
            onClick = if (permanentlyDenied) onOpenSettings else onRequestPermission,
            colors = ButtonDefaults.buttonColors(containerColor = MelodiaColors.Accent, contentColor = MelodiaColors.OnAccent),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = MelodiaSpacing.lg).height(52.dp)
        ) {
            Text(
                text = if (permanentlyDenied) recognition.openSettingsButton else recognition.grantMicPermissionButton,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
