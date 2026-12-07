package com.lin0721.linmusic.feature.recognition.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.EmptyState
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.components.SecondaryScreenScaffold
import com.lin0721.linmusic.core.ui.components.SongRow
import com.lin0721.linmusic.core.ui.components.SongRowData
import com.lin0721.linmusic.core.ui.components.SwipeDeleteBackground
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.paneBackdrop
import com.lin0721.linmusic.feature.player.ui.formatTime
import com.lin0721.linmusic.feature.recognition.data.MAX_RECOGNITION_HISTORY
import com.lin0721.linmusic.feature.recognition.domain.RecognitionHistoryEntry
import com.lin0721.linmusic.feature.recognition.domain.RecognitionNowPlaying
import java.time.ZoneId
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Play

@Composable
internal fun RecognitionHistoryPage(
    history: List<RecognitionHistoryEntry>,
    nowPlaying: RecognitionNowPlaying?,
    onBack: () -> Unit,
    onPlay: (RecognitionHistoryEntry) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit
) {
    val recognition = S.recognition
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val sections = remember(history, recognition) {
        groupRecognitionHistory(history, System.currentTimeMillis(), ZoneId.systemDefault())
    }

    SecondaryScreenScaffold(
        title = recognition.historyTitle,
        onBack = onBack,
        actions = {
            if (history.isNotEmpty()) {
                MelodiaTextButton(onClick = { confirmClear = true }) {
                    Text(text = recognition.clearHistoryButton, color = MelodiaColors.TextSecondary, fontSize = 15.sp)
                }
            }
        }
    ) {
        if (sections.isEmpty()) {
            EmptyState(
                icon = MelodiaIcons.History,
                title = recognition.historyEmptyTitle,
                subtitle = recognition.historyEmptySubtitle
            )
        } else {
            HistoryList(sections = sections, nowPlaying = nowPlaying, onPlay = onPlay, onRemove = onRemove)
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(recognition.clearHistoryDialogTitle, color = MelodiaColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text(recognition.clearHistoryDialogMessage(history.size), color = MelodiaColors.TextSecondary, fontSize = 14.sp) },
            confirmButton = {
                MelodiaTextButton(
                    onClick = {
                        confirmClear = false
                        onClear()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(recognition.clearHistoryConfirmYes, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                MelodiaTextButton(onClick = { confirmClear = false }) {
                    Text(S.common.cancel, color = MaterialTheme.colorScheme.onSurface)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium
        )
    }
}

@Composable
private fun HistoryList(
    sections: List<RecognitionHistorySection>,
    nowPlaying: RecognitionNowPlaying?,
    onPlay: (RecognitionHistoryEntry) -> Unit,
    onRemove: (String) -> Unit
) {
    LazyColumn {
        sections.forEach { section ->
            item(key = "header_${section.label}") {
                Text(
                    text = section.label,
                    color = MelodiaColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(
                        start = MelodiaSpacing.md,
                        end = MelodiaSpacing.md,
                        top = MelodiaSpacing.md,
                        bottom = MelodiaSpacing.xs
                    )
                )
            }
            items(items = section.rows, key = { it.entry.id }) { row ->
                HistoryRow(row = row, nowPlaying = nowPlaying, onPlay = onPlay, onRemove = onRemove)
            }
        }
        item(key = "footer") {
            Text(
                text = S.recognition.historyFooterNote(MAX_RECOGNITION_HISTORY),
                color = MelodiaColors.TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = MelodiaSpacing.lg)
            )
        }
    }
}

@Composable
private fun HistoryRow(
    row: RecognitionHistoryRow,
    nowPlaying: RecognitionNowPlaying?,
    onPlay: (RecognitionHistoryEntry) -> Unit,
    onRemove: (String) -> Unit
) {
    val entry = row.entry
    val isCurrent = nowPlaying?.songId == entry.songId
    val positionText = formatTime(entry.startTimeMs)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onRemove(entry.id)
                true
            } else {
                false
            }
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = { SwipeDeleteBackground(dismissState) },
        enableDismissFromStartToEnd = false
    ) {
        // 前景必须有底色，否则左滑前就会透出红色底层
        Box(modifier = Modifier.paneBackdrop(MelodiaColors.Background)) {
            SongRow(
                data = SongRowData(
                    id = entry.songId,
                    title = entry.title,
                    artist = "${entry.artists} · ${row.timeLabel}",
                    coverUrl = entry.coverUrl,
                    qualitySongId = entry.songId
                ),
                isActive = isCurrent,
                isPlaying = nowPlaying?.isPlaying == true,
                onClick = { onPlay(entry) },
                showDownloadBadge = false
            ) {
                // 同一首歌可能有多条历史，正在播放时这些行都标为播放态
                if (!isCurrent) MelodiaButton(
                    onClick = { onPlay(entry) },
                    colors = ButtonDefaults.buttonColors(containerColor = MelodiaColors.Surface, contentColor = MelodiaColors.TextPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.padding(start = MelodiaSpacing.sm).height(32.dp)
                ) {
                    Icon(
                        MelodiaIcons.Play,
                        contentDescription = S.recognition.playCandidateFromDesc(positionText, entry.title),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(MelodiaSpacing.xs))
                    Text(text = positionText, fontSize = 13.sp)
                }
            }
        }
    }
}
