package com.lin0721.linmusic.desktop.ui.podcast

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.songquality.LocalDownloadedQualities
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DesktopTooltip
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.DialogLabel
import com.lin0721.linmusic.desktop.ui.components.DialogTextField
import com.lin0721.linmusic.desktop.ui.components.DownloadQualityDropdown
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.sizedCoverUrl
import com.lin0721.linmusic.desktop.ui.home.HomeTabError
import com.lin0721.linmusic.desktop.ui.home.HomeTabLoading
import com.lin0721.linmusic.desktop.ui.home.OutlineChip
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.feature.podcast.domain.PodcastRadioDetail
import com.lin0721.linmusic.feature.podcast.domain.formatSubCount
import com.lin0721.linmusic.feature.podcast.ui.RadioDetailUiState
import com.lin0721.linmusic.feature.podcast.ui.RadioDetailViewModel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Checklist
import com.lin0721.linmusic.core.ui.icons.Close
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.Queue

// 距离列表底部还剩几项时加载下一页节目
private const val PROGRAM_LOAD_MORE_THRESHOLD = 6
private val CoverSize = 200.dp

// 电台详情页：封面与简介 → 播放与订阅 → 排序 → 带期号的节目表（双击播放）
@Composable
fun RadioDetailPage(radioId: Long, viewModel: RadioDetailViewModel, modifier: Modifier = Modifier) {
    LaunchedEffect(radioId) { viewModel.load(radioId) }
    val uiState by viewModel.uiState.collectAsState()

    when (val state = uiState) {
        RadioDetailUiState.Loading -> HomeTabLoading(modifier)
        is RadioDetailUiState.Error -> HomeTabError(state.message, { viewModel.load(radioId) }, modifier)
        is RadioDetailUiState.Success -> RadioDetailContent(state, viewModel, modifier)
    }
}

@Composable
private fun RadioDetailContent(
    state: RadioDetailUiState.Success,
    viewModel: RadioDetailViewModel,
    modifier: Modifier
) {
    val listState = rememberLazyListState()
    val selection by viewModel.selection.collectAsState()
    val downloadedQualitiesState = LocalDownloadedQualities.current?.collectAsState()
    val downloadedQualities = downloadedQualitiesState?.value ?: emptyMap()
    var showRangeDialog by remember { mutableStateOf(false) }

    val shouldLoadMore by remember(
        state.hasMore,
        state.isLoadingMore,
        state.isReloadingPrograms,
        state.isLoadingRange,
        state.loadMoreError
    ) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            state.hasMore && !state.isLoadingMore && !state.isReloadingPrograms && !state.isLoadingRange &&
                state.loadMoreError == null &&
                lastVisible >= listState.layoutInfo.totalItemsCount - PROGRAM_LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(shouldLoadMore) { if (shouldLoadMore) viewModel.loadMore() }

    if (showRangeDialog) {
        ProgramRangeDialog(
            totalPrograms = maxOf(state.detail.programCount, state.programs.size),
            loadedCount = state.programs.size,
            sortAscending = state.sortAscending,
            onConfirm = { start, end ->
                showRangeDialog = false
                viewModel.selectEpisodeRange(start, end)
            },
            onDismiss = { showRangeDialog = false }
        )
    }

    Column(modifier.fillMaxSize()) {
        if (selection.active) {
            val loadedIds = state.programs.map { it.songId }
            PodcastSelectionBar(
                count = selection.count,
                allSelected = loadedIds.isNotEmpty() && selection.selectedIds.containsAll(loadedIds),
                isLoadingRange = state.isLoadingRange,
                onToggleAll = viewModel::toggleSelectAll,
                onOpenRange = { showRangeDialog = true },
                onPlayNext = viewModel::playSelectedNext,
                onDownload = viewModel::downloadSelected,
                onExit = viewModel::exitSelection
            )
        }
        if (state.isLoadingRange) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(Modifier.size(16.dp), color = DesktopColors.Accent, strokeWidth = 2.dp)
                Text(S.desktop.radioFetchingRangeText, color = DesktopColors.TextGray, fontSize = 13.sp)
            }
        }
        HoverScrollbarBox(listState, Modifier.weight(1f)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 24.dp, bottom = 24.dp)
            ) {
                item(key = "header") { RadioHeader(state.detail) }
                item(key = "actions") {
                    RadioActions(
                        state = state,
                        selectionActive = selection.active,
                        onPlay = viewModel::playPrimary,
                        onToggleSubscribe = viewModel::toggleSubscribe,
                        onEnterSelection = { viewModel.enterSelection() }
                    )
                }
                item(key = "sort") {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlineChip(S.podcast.sortNewestFirst, !state.sortAscending) { viewModel.setSortAscending(false) }
                        OutlineChip(S.podcast.sortOldestFirst, state.sortAscending) { viewModel.setSortAscending(true) }
                    }
                }
                if (state.isReloadingPrograms) {
                    item(key = "reloading") { PodcastInlineLoading() }
                } else {
                    itemsIndexed(state.programs, key = { index, program -> "${program.id}_$index" }) { index, program ->
                        val isSelected = selection.isSelected(program.songId)
                        val showRangeToChip = selection.active &&
                            selection.anchorId != null &&
                            selection.anchorId != program.songId
                        PodcastProgramRow(
                            program = program,
                            progress = state.progress[program.songId],
                            onPlay = { viewModel.playAt(index) },
                            index = program.serialNum.takeIf { it > 0 },
                            isDownloaded = program.songId > 0L && program.songId in downloadedQualities,
                            selectionActive = selection.active,
                            isSelected = isSelected,
                            showRangeToChip = showRangeToChip,
                            onToggleSelect = { viewModel.toggleSelected(program.songId) },
                            onSelectRangeTo = { viewModel.selectRangeTo(program.songId) },
                            onEnterSelection = { viewModel.enterSelection(program.songId) },
                            onDownloadAt = { level -> viewModel.downloadProgram(program, level) }
                        )
                    }
                }
                if (state.isLoadingMore) {
                    item(key = "loading_more") {
                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = DesktopColors.Accent)
                        }
                    }
                } else if (!state.isReloadingPrograms) {
                    state.loadMoreError?.let { message ->
                        item(key = "load_more_error") {
                            PodcastInlineError(message = message, onRetry = viewModel::loadMore)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadioHeader(detail: PodcastRadioDetail) {
    val navigator = LocalDesktopNavigator.current
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.Bottom) {
        Cover(
            detail.picUrl,
            CoverSize,
            shape = RoundedCornerShape(8.dp),
            onClick = detail.picUrl.takeIf { it.isNotBlank() }?.let { url ->
                { bounds -> navigator.openCoverPreview(sizedCoverUrl(url, 400) ?: url, detail.name, bounds) }
            }
        )
        Column(Modifier.weight(1f).padding(start = 24.dp)) {
            Text(S.search.typeRadio, color = DesktopColors.TextGray, fontSize = 13.sp)
            Text(
                text = detail.name,
                color = DesktopColors.TextPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (detail.djName.isNotBlank()) {
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (detail.djAvatarUrl.isNotBlank()) {
                        Cover(detail.djAvatarUrl, 24.dp, shape = CircleShape)
                    }
                    Text(
                        text = detail.djName,
                        color = DesktopColors.TextPrimary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = if (detail.djAvatarUrl.isNotBlank()) 8.dp else 0.dp)
                    )
                }
            }
            val stats = listOfNotNull(
                detail.category.takeIf { it.isNotBlank() },
                detail.programCount.takeIf { it > 0 }?.let { S.podcast.episodeCount(it) },
                formatSubCount(detail.subCount).takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (stats.isNotBlank()) {
                Text(stats, color = DesktopColors.TextGray, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            }
            if (detail.desc.isNotBlank()) {
                Text(
                    text = detail.desc,
                    color = DesktopColors.TextGray,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { expanded = !expanded }
                )
            }
        }
    }
}

@Composable
private fun RadioActions(
    state: RadioDetailUiState.Success,
    selectionActive: Boolean,
    onPlay: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onEnterSelection: () -> Unit
) {
    val playLabel = when {
        state.resumeProgram != null -> S.podcast.continuePlaying
        state.sortAscending -> S.podcast.playFromBeginning
        else -> S.podcast.playLatestEpisode
    }
    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onPlay,
            enabled = state.programs.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(
                containerColor = DesktopColors.Accent,
                contentColor = DesktopColors.OnAccent
            )
        ) {
            Icon(MelodiaIcons.Play, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(playLabel, modifier = Modifier.padding(start = 6.dp), fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(
            onClick = onToggleSubscribe,
            enabled = !state.isSubscribing,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DesktopColors.TextPrimary)
        ) {
            if (state.isSubscribing) {
                CircularProgressIndicator(Modifier.size(16.dp), color = DesktopColors.TextPrimary, strokeWidth = 2.dp)
            } else {
                Text(if (state.detail.subscribed) S.podcast.subscribedLabel else S.podcast.subscribeLabel)
            }
        }
        if (!selectionActive && state.programs.isNotEmpty()) {
            OutlinedButton(
                onClick = onEnterSelection,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DesktopColors.TextPrimary)
            ) {
                Icon(MelodiaIcons.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(S.desktop.radioBatchSelectAction, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun PodcastSelectionBar(
    count: Int,
    allSelected: Boolean,
    isLoadingRange: Boolean,
    onToggleAll: () -> Unit,
    onOpenRange: () -> Unit,
    onPlayNext: () -> Unit,
    onDownload: (String) -> Unit,
    onExit: () -> Unit
) {
    val hasSelection = count > 0
    var downloadMenuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(DesktopColors.CardSurface)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(S.podcast.selectedEpisodesCount(count), color = DesktopColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        TextButton(onClick = onToggleAll) {
            Text(if (allSelected) S.coreUi.deselectAll else S.coreUi.selectAll, color = DesktopColors.TextGray, fontSize = 13.sp)
        }
        Box(Modifier.weight(1f))
        PodcastSelectionButton(MelodiaIcons.Checklist, S.desktop.radioRangeSelectAction, enabled = !isLoadingRange, onClick = onOpenRange)
        PodcastSelectionButton(MelodiaIcons.Queue, S.common.clipboardPlayNext, enabled = hasSelection, onClick = onPlayNext)
        Box {
            PodcastSelectionButton(MelodiaIcons.Download, S.desktop.titleBarDownloads, enabled = hasSelection) {
                downloadMenuOpen = true
            }
            DownloadQualityDropdown(
                expanded = downloadMenuOpen,
                onDismiss = { downloadMenuOpen = false },
                onSelectQuality = onDownload
            )
        }
        DesktopTooltip(S.coreUi.exitSelectionDesc) {
            TextButton(onClick = onExit) {
                Icon(MelodiaIcons.Close, S.coreUi.exitSelectionDesc, tint = DesktopColors.TextGray, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PodcastSelectionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val color = if (enabled) DesktopColors.TextPrimary else DesktopColors.TextGray.copy(alpha = 0.4f)
    TextButton(onClick = onClick, enabled = enabled) {
        Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        Text(label, color = color, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramRangeDialog(
    totalPrograms: Int,
    loadedCount: Int,
    sortAscending: Boolean,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val safeTotal = totalPrograms.coerceAtLeast(1)
    var startText by remember { mutableStateOf("1") }
    var endText by remember { mutableStateOf(minOf(100, safeTotal).toString()) }
    val presets = remember(safeTotal, loadedCount) {
        listOfNotNull(
            10.takeIf { safeTotal >= 10 }?.let { AppI18n.current.podcast.presetFirstEpisodes(10) to (1 to it) },
            30.takeIf { safeTotal >= 30 }?.let { AppI18n.current.podcast.presetFirstEpisodes(30) to (1 to it) },
            50.takeIf { safeTotal >= 50 }?.let { AppI18n.current.podcast.presetFirstEpisodes(50) to (1 to it) },
            100.takeIf { safeTotal >= 100 }?.let { AppI18n.current.podcast.presetFirstEpisodes(100) to (1 to it) },
            AppI18n.current.podcast.presetLoadedEpisodes(loadedCount) to (1 to loadedCount.coerceAtLeast(1)),
            if (safeTotal in (loadedCount + 1)..500) AppI18n.current.podcast.presetAllEpisodes(safeTotal) to (1 to safeTotal) else null
        ).distinctBy { it.second }
    }
    val parsedStart = startText.toIntOrNull()?.takeIf { it >= 1 }
    val parsedEnd = endText.toIntOrNull()?.takeIf { it >= 1 }
    val valid = parsedStart != null && parsedEnd != null
    val selectedPreview = if (parsedStart != null && parsedEnd != null) {
        val from = minOf(parsedStart, parsedEnd)
        val to = maxOf(parsedStart, parsedEnd).coerceAtMost(safeTotal)
        if (from > safeTotal) 0 else (to - from + 1)
    } else {
        0
    }

    DesktopDialog(
        title = S.podcast.rangeSelectDialogTitle,
        onDismiss = onDismiss,
        width = 440.dp,
        actions = {
            DialogButton(S.common.cancel, onDismiss)
            DialogButton(
                text = if (selectedPreview > 0) S.desktop.radioConfirmSelectedCount(selectedPreview) else S.podcast.rangeConfirmAction,
                primary = true,
                enabled = valid,
                onClick = { if (parsedStart != null && parsedEnd != null) onConfirm(parsedStart, parsedEnd) }
            )
        }
    ) {
        Text(
            text = S.podcast.rangeSelectDialogHint(if (sortAscending) S.desktop.radioOldestFirstLabel else S.desktop.radioNewestFirstLabel, safeTotal),
            color = DesktopColors.TextGray,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
        FlowRow(
            modifier = Modifier.padding(top = 12.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (label, range) ->
                val selected = parsedStart == range.first && parsedEnd == range.second
                OutlineChip(label, selected) {
                    startText = range.first.toString()
                    endText = range.second.toString()
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                DialogLabel(S.desktop.radioRangeStartLabel)
                DialogTextField(
                    value = startText,
                    onValueChange = { startText = it.filter(Char::isDigit) },
                    placeholder = "1",
                    onEnter = { if (parsedStart != null && parsedEnd != null) onConfirm(parsedStart, parsedEnd) }
                )
            }
            Text("~", color = DesktopColors.TextGray, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
            Column(Modifier.weight(1f)) {
                DialogLabel(S.desktop.radioRangeEndLabel)
                DialogTextField(
                    value = endText,
                    onValueChange = { endText = it.filter(Char::isDigit) },
                    placeholder = safeTotal.toString(),
                    onEnter = { if (parsedStart != null && parsedEnd != null) onConfirm(parsedStart, parsedEnd) }
                )
            }
        }
    }
}
