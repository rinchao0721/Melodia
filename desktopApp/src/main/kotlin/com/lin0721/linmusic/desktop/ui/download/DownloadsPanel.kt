package com.lin0721.linmusic.desktop.ui.download

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.desktop.data.download.DesktopSongDownloader
import com.lin0721.linmusic.desktop.data.download.DownloadTask
import com.lin0721.linmusic.desktop.data.download.DownloadTaskStatus
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.DesktopTooltip
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.OverlayPanelHeader
import com.lin0721.linmusic.desktop.ui.components.TooltipSide
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Pause
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.Close
import com.lin0721.linmusic.core.ui.icons.Refresh

private val CoverSize = 44.dp
private val RowButtonSize = 28.dp

private enum class DownloadFilter(private val labelProvider: () -> String) {
    ALL({ AppI18n.current.desktop.downloadsTabAll }),
    ACTIVE({ AppI18n.current.download.tabActive }),
    FAILED({ AppI18n.current.search.tabFailed }),
    DONE({ AppI18n.current.download.tabSucceeded });
    val label: String get() = labelProvider()

    fun matches(task: DownloadTask): Boolean = when (this) {
        ALL -> true
        ACTIVE -> task.isLive
        FAILED -> task.status == DownloadTaskStatus.FAILED
        DONE -> task.status == DownloadTaskStatus.SUCCEEDED
    }
}

private fun List<DownloadTask>.ordered(): List<DownloadTask> = sortedWith(
    compareBy<DownloadTask> {
        when (it.status) {
            DownloadTaskStatus.DOWNLOADING -> 0
            DownloadTaskStatus.QUEUED -> 1
            DownloadTaskStatus.PAUSED -> 2
            DownloadTaskStatus.FAILED -> 3
            DownloadTaskStatus.SUCCEEDED -> 4
        }
    }.thenBy { it.createdAt }
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadsPanel(
    downloader: DesktopSongDownloader,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tasks by downloader.tasks.collectAsState()
    var filter by remember { mutableStateOf(DownloadFilter.ALL) }
    val shown = remember(tasks, filter) { tasks.filter(filter::matches).ordered() }
    val finishedCount = tasks.count { it.status == DownloadTaskStatus.SUCCEEDED }
    val failedCount = tasks.count { it.status == DownloadTaskStatus.FAILED }
    val hasActive = tasks.any { it.isActive }
    val hasPaused = tasks.any { it.status == DownloadTaskStatus.PAUSED }
    val hasLive = hasActive || hasPaused
    val hasFailed = failedCount > 0
    val hasFinished = finishedCount > 0
    val listState = rememberLazyListState()

    Column(modifier.fillMaxSize().padding(top = 16.dp)) {
        OverlayPanelHeader(S.desktop.downloadsPanelTitle, S.desktop.downloadsPanelCloseDesc, onClose, Modifier.padding(horizontal = 16.dp)) {
            Text(
                S.desktop.downloadsFinishedCount(finishedCount, tasks.size),
                color = DesktopColors.TextGray,
                fontSize = 12.sp,
                maxLines = 1,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
        if (hasLive || hasFailed || hasFinished) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (hasActive) {
                    BatchActionButton(S.download.pauseAllAction, onClick = downloader::pauseAll)
                } else if (hasPaused) {
                    BatchActionButton(S.download.resumeAllAction, onClick = downloader::resumeAll)
                }
                if (hasLive) {
                    BatchActionButton(S.desktop.downloadsCancelAll, color = DesktopColors.Error, onClick = downloader::cancelAll)
                }
                if (hasFailed) {
                    BatchActionButton(S.download.retryAllAction, color = DesktopColors.AccentText, onClick = downloader::retryAllFailed)
                    BatchActionButton(S.download.clearFailedAction, color = DesktopColors.TextGray, onClick = downloader::clearFailed)
                }
                if (hasFinished) {
                    BatchActionButton(S.download.clearSucceededAction, color = DesktopColors.TextGray, onClick = downloader::clearFinished)
                }
            }
        } else {
            Spacer(Modifier.height(8.dp))
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DownloadFilter.entries.forEach { entry ->
                val count = tasks.count(entry::matches)
                FilterChip(
                    selected = filter == entry,
                    onClick = { filter = entry },
                    label = { Text(if (count > 0) "${entry.label} $count" else entry.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = DesktopColors.Surface,
                        labelColor = DesktopColors.TextGray,
                        selectedContainerColor = DesktopColors.TextPrimary,
                        selectedLabelColor = DesktopColors.WindowBackground
                    ),
                    border = null
                )
            }
        }
        if (shown.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (tasks.isEmpty()) S.download.noDownloadTasks else S.desktop.downloadsEmptyFilter(filter.label),
                    color = DesktopColors.TextGray,
                    fontSize = 14.sp
                )
            }
        } else {
            HoverScrollbarBox(listState, Modifier.weight(1f).padding(top = 8.dp)) {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                    items(shown, key = { it.id }) { task ->
                        DownloadTaskRow(
                            task = task,
                            onPause = { downloader.pause(task.id) },
                            onResume = { downloader.resume(task.id) },
                            onCancel = { downloader.cancel(task.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadTaskRow(task: DownloadTask, onPause: () -> Unit, onResume: () -> Unit, onCancel: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Cover(task.coverUrl, CoverSize)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(task.songName, color = DesktopColors.TextPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (task.isPodcast) {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .border(1.dp, DesktopColors.Accent, RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(text = S.home.filterPodcast, color = DesktopColors.AccentText, fontSize = 10.sp, maxLines = 1)
                    }
                }
                Text(
                    listOfNotNull(task.artistName.takeIf { it.isNotBlank() }, task.batchLabel).joinToString(" · "),
                    color = DesktopColors.TextGray,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TaskStatusLine(task)
        }
        when (task.status) {
            DownloadTaskStatus.DOWNLOADING, DownloadTaskStatus.QUEUED -> RowAction(MelodiaIcons.Pause, S.playlist.pauseDesc, onPause)
            DownloadTaskStatus.PAUSED -> RowAction(MelodiaIcons.Play, S.player.share.continueButton, onResume)
            DownloadTaskStatus.FAILED -> RowAction(MelodiaIcons.Refresh, S.common.retry, onResume)
            DownloadTaskStatus.SUCCEEDED -> Unit
        }
        RowAction(MelodiaIcons.Close, if (task.status == DownloadTaskStatus.SUCCEEDED) S.localMusic.removeAction else S.download.cancelDownloadDesc, onCancel)
    }
}

@Composable
private fun TaskStatusLine(task: DownloadTask) {
    when (task.status) {
        DownloadTaskStatus.DOWNLOADING -> Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            LinearProgressIndicator(
                progress = { task.progress / 100f },
                modifier = Modifier.weight(1f).height(3.dp),
                color = DesktopColors.AccentText,
                trackColor = DesktopColors.SurfaceLight
            )
            Text("${task.progress}%", color = DesktopColors.TextGray, fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp))
        }
        DownloadTaskStatus.QUEUED -> StatusText(S.download.statusQueued, DesktopColors.TextGray)
        DownloadTaskStatus.PAUSED -> StatusText(S.download.statusPaused, DesktopColors.TextGray)
        DownloadTaskStatus.FAILED -> StatusText(task.failureReason ?: S.download.statusFailedFallback, DesktopColors.Accent)
        DownloadTaskStatus.SUCCEEDED -> StatusText(if (task.skipped) S.desktop.downloadsSkippedExisting else S.download.tabSucceeded, DesktopColors.TextGray)
    }
}

@Composable
private fun BatchActionButton(
    text: String,
    color: Color = DesktopColors.TextPrimary,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.textButtonColors(
            containerColor = DesktopColors.Surface,
            contentColor = color
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 28.dp)
    ) {
        Text(text, fontSize = 12.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun StatusText(text: String, color: Color) {
    Text(text, color = color, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun RowAction(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    DesktopTooltip(description, side = TooltipSide.Left) {
        IconButton(onClick = onClick, modifier = Modifier.size(RowButtonSize)) {
            Icon(icon, description, tint = DesktopColors.TextGray, modifier = Modifier.size(18.dp))
        }
    }
}
