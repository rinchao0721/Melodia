package com.lin0721.linmusic.desktop.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.awtEventOrNull
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.model.Album
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.SimilarRoamingController
import com.lin0721.linmusic.core.player.resolveQueueSourceDestination
import com.lin0721.linmusic.core.share.SongShareLink
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.theme.themedShadow
import com.lin0721.linmusic.desktop.ui.track.PlatformBadge
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DesktopMenu
import com.lin0721.linmusic.desktop.ui.components.DesktopTooltip
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.HoverReveal
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.LocalUiMotion
import com.lin0721.linmusic.desktop.ui.components.MenuDivider
import com.lin0721.linmusic.desktop.ui.components.MenuItem
import com.lin0721.linmusic.desktop.ui.components.OverlayPanelHeader
import com.lin0721.linmusic.desktop.ui.components.SubMenuItem
import com.lin0721.linmusic.desktop.ui.components.copyTextToClipboard
import com.lin0721.linmusic.desktop.ui.components.songInfoText
import com.lin0721.linmusic.desktop.ui.shell.DesktopAppState
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.shell.SongActionSources
import com.lin0721.linmusic.desktop.ui.shell.openQueueSource
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.desktop.ui.track.CollectSubmenuContent
import com.lin0721.linmusic.desktop.ui.track.TrackActions
import com.lin0721.linmusic.desktop.ui.track.rememberTrackActions
import com.lin0721.linmusic.feature.player.ui.PlayerViewModel
import com.lin0721.linmusic.feature.podcast.domain.formatQueuePodcastMeta
import kotlinx.coroutines.launch
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ChevronRight
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Close
import com.lin0721.linmusic.core.ui.icons.Copy
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Drag
import com.lin0721.linmusic.core.ui.icons.Link
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.core.ui.icons.Sort

private val HeaderButtonSize = 32.dp
private val RowButtonSize = 28.dp
private val DragHandleWidth = 20.dp

// 右侧栏的播放队列：已播放 / 正在播放 / 接下来播放，仅“接下来播放”段可拖动排序；
// 相似歌曲漫游与私人FM时队列由系统接管，只显示当前曲
@Composable
fun PlayQueuePanel(
    controller: PlaybackController,
    playerViewModel: PlayerViewModel,
    songActions: SongActionSources,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val queue by controller.queue.collectAsState()
    val currentIndex by controller.currentIndex.collectAsState()
    val playContext by controller.playContext.collectAsState()
    val playSource by controller.playSource.collectAsState()
    val playMode by controller.playMode.collectAsState()
    val personalFmMode by playerViewModel.personalFmMode.collectAsState()
    val podcastProgress by playerViewModel.podcastProgress.collectAsState()
    val isRoaming = playContext == SimilarRoamingController.CONTEXT_ROAMING
    val isPersonalFm = playContext == PlaybackController.CONTEXT_PERSONAL_FM
    val isIntelligence = playContext == PlaybackController.CONTEXT_INTELLIGENCE
    val isPodcastContext = playContext == PlaybackController.CONTEXT_PODCAST
    val singleTrackContext = isRoaming || isPersonalFm
    var showClearConfirm by remember { mutableStateOf(false) }
    var reverseRevision by remember { mutableIntStateOf(0) }

    val currentItem = queue.getOrNull(currentIndex)
    val sourceDestination = remember(playSource, playContext, currentItem, singleTrackContext, isIntelligence) {
        if (singleTrackContext || isIntelligence) {
            null
        } else {
            resolveQueueSourceDestination(playSource, playContext, currentItem)
        }
    }
    val sourceLabel = sourceDestination?.label ?: playContext?.takeIf {
        !singleTrackContext && !isIntelligence && it != PlaybackController.CONTEXT_PODCAST
    }

    // 翻转队列时重建 LazyListState，配合 key(reverseRevision) 彻底清理旧 animateItem 退场残留层
    val listState = remember(reverseRevision) { LazyListState() }
    val scope = rememberCoroutineScope()
    val hasCurrent = currentIndex in queue.indices
    val upcomingStart = currentIndex + 1
    // 列表内部下标：已播放段 = 标题 + 已播放曲目，正在播放段 = 标题 + 当前曲，再加“接下来播放”标题
    val playedBlockCount = if (!singleTrackContext && currentIndex > 0) 1 + currentIndex else 0
    val currentBlockCount = if (hasCurrent) 2 else 0
    val upcomingFirstLazyIndex = playedBlockCount + currentBlockCount + 1

    // 同一首歌可能重复入队，按出现次数区分 key
    val upcomingKeys = remember(queue, upcomingStart) {
        val seen = mutableMapOf<Long, Int>()
        queue.drop(upcomingStart).map { item ->
            val occurrence = seen.getOrElse(item.songId) { 0 }
            seen[item.songId] = occurrence + 1
            "upcoming_${item.songId}_$occurrence"
        }
    }

    LaunchedEffect(currentIndex, singleTrackContext, reverseRevision) {
        if (singleTrackContext) {
            listState.scrollToItem(0)
        } else if (hasCurrent) {
            listState.scrollToItem(if (currentIndex > 0) currentIndex + 1 else 0)
        }
    }

    val navigator = LocalDesktopNavigator.current
    val songCollectDelegate = songActions.collect
    val songLikeRepository = songActions.likes
    val likedSongIds by songLikeRepository.likedSongIds.collectAsState()
    val collectState by songCollectDelegate.state.collectAsState()

    val actions = rememberTrackActions(
        likedSongIds = likedSongIds,
        collectState = collectState,
        onQuickLike = { songId ->
            scope.launch {
                songCollectDelegate.quickLike(songId) { navigator.showMessage(it) }
            }
        },
        onToggleLike = { songId, like ->
            scope.launch {
                songLikeRepository.likeSong(songId, like).collect { result ->
                    result.onFailure { navigator.showMessage(AppI18n.current.home.dailyActionFailed) }
                }
            }
        },
        onPlayNext = { track ->
            controller.addToPlayNext(listOf(QueueItem(track.id, track.name, track.ar.joinToString("/") { it.name }, track.al.picUrl)))
            navigator.showMessage(AppI18n.current.playlist.toastAddedToPlayNext)
        },
        onPrepareCollect = { songId ->
            scope.launch {
                songCollectDelegate.prepare(songId, songLikeRepository.likedSongIds.value) { navigator.showMessage(it) }
            }
        },
        onSaveCollect = { songId, items ->
            scope.launch {
                songCollectDelegate.save(
                    songId = songId,
                    items = items,
                    likedSongIds = songLikeRepository.likedSongIds.value,
                    onToast = { navigator.showMessage(it) },
                    onLikedChanged = { songLikeRepository.syncLikedSongIds(it) }
                )
            }
        },
        onCreateAndAdd = { name, songId ->
            scope.launch {
                songCollectDelegate.createAndAdd(name, songId, songLikeRepository.likedSongIds.value) { navigator.showMessage(it) }
            }
        }
    )

    if (showClearConfirm) {
        DesktopDialog(
            title = S.player.queue.clearQueueDialogTitle,
            onDismiss = { showClearConfirm = false },
            width = 340.dp,
            actions = {
                DialogButton(S.common.cancel, { showClearConfirm = false })
                DialogButton(S.playlist.clearDesc, {
                    showClearConfirm = false
                    controller.clearQueue()
                }, primary = true)
            }
        ) {
            Text(S.desktop.clearThePlayQueueTheCurrent, color = DesktopColors.TextGray, fontSize = 13.sp)
        }
    }

    Column(modifier.fillMaxSize().padding(top = 16.dp)) {
        QueueHeader(
            queueSize = queue.size,
            showCount = !isPersonalFm,
            showReverse = !isPersonalFm && !isRoaming && !isIntelligence && queue.size > 1,
            showClear = !isPersonalFm && queue.size > 1,
            onReverse = {
                controller.reverseQueue()
                reverseRevision++
            },
            onClear = { showClearConfirm = true },
            onClose = onClose,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        if (isPersonalFm) {
            PersonalFmQueueBanner(
                mode = personalFmMode,
                onExitFm = playerViewModel::disablePersonalFm,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
            )
        } else if (!singleTrackContext && !sourceLabel.isNullOrBlank()) {
            QueueSourceRow(
                label = sourceLabel,
                isShuffle = playMode == PlayMode.SHUFFLE,
                onClick = sourceDestination?.let { dest -> { navigator.openQueueSource(dest) } },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp)
            )
        }
        key(reverseRevision) {
            val reorder = rememberQueueReorderState(
                listState = listState,
                upcomingStart = upcomingStart,
                queueSize = queue.size,
                upcomingFirstLazyIndex = upcomingFirstLazyIndex,
                onMove = controller::moveInQueue
            )
            LaunchedEffect(reorder.isDragging) {
                if (reorder.isDragging) reorder.runEdgeScroll()
            }
            HoverScrollbarBox(listState, Modifier.weight(1f).padding(top = 8.dp)) {
                LazyColumn(
                    state = listState,
                    // 拖动期间滚动完全交给边缘自动滚屏接管
                    userScrollEnabled = !reorder.isDragging,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 8.dp)
                ) {
                    if (!singleTrackContext && currentIndex > 0) {
                        item(key = "header_played") { SectionLabel(S.player.queue.sectionPlayed) }
                        itemsIndexed(
                            items = queue.subList(0, currentIndex),
                            key = { index, item -> "played_${item.songId}_$index" }
                        ) { index, item ->
                            QueueRow(
                                item = item,
                                isCurrent = false,
                                isPlayed = true,
                                canDrag = false,
                                canRemove = queue.size > 1,
                                dragging = false,
                                offsetY = 0f,
                                podcastMetaText = if (isPodcastContext || item.radioId > 0L) {
                                    formatQueuePodcastMeta(item.durationMs, podcastProgress[item.songId]).displayText
                                } else {
                                    null
                                },
                                onPlay = { controller.playAtIndex(index) },
                                onPlayNext = {
                                    controller.addToPlayNext(listOf(item))
                                    navigator.showMessage(AppI18n.current.playlist.toastAddedToPlayNext)
                                },
                                actions = actions,
                                onRemove = { controller.removeFromQueue(index) },
                                modifier = if (LocalUiMotion.current.enabled) Modifier.animateItem() else Modifier
                            )
                        }
                    }

                    if (hasCurrent) {
                        item(key = "header_current") { SectionLabel(S.desktop.nowPlayingTitle) }
                        item(key = "current_${queue[currentIndex].songId}") {
                            val currentItem = queue[currentIndex]
                            val isCurrentPodcast = isPodcastContext || currentItem.radioId > 0L
                            val podcastMetaText = if (isCurrentPodcast) {
                                val livePositionMs by controller.currentPosition.collectAsState()
                                val liveDurationMs by controller.duration.collectAsState()
                                formatQueuePodcastMeta(
                                    itemDurationMs = currentItem.durationMs,
                                    progress = podcastProgress[currentItem.songId],
                                    livePositionMs = livePositionMs,
                                    liveDurationMs = liveDurationMs
                                ).displayText
                            } else {
                                null
                            }
                            QueueRow(
                                item = currentItem,
                                isCurrent = true,
                                isPlayed = false,
                                canDrag = false,
                                canRemove = !singleTrackContext && queue.size > 1,
                                dragging = false,
                                offsetY = 0f,
                                podcastMetaText = podcastMetaText,
                                onPlay = { controller.playAtIndex(currentIndex) },
                                onPlayNext = {
                                    controller.addToPlayNext(listOf(currentItem))
                                    navigator.showMessage(AppI18n.current.playlist.toastAddedToPlayNext)
                                },
                                actions = actions,
                                onRemove = { controller.removeFromQueue(currentIndex) }
                            )
                        }
                    }

                    if (!singleTrackContext && upcomingStart < queue.size) {
                        item(key = "header_upcoming") {
                            SectionLabel(S.player.queue.sectionUpNext)
                        }
                        itemsIndexed(
                            items = queue.subList(upcomingStart, queue.size),
                            key = { index, item -> upcomingKeys.getOrElse(index) { "upcoming_${item.songId}_$index" } }
                        ) { index, item ->
                            val actualIndex = upcomingStart + index
                            val dragging = reorder.draggedIndex == actualIndex
                            val settling = reorder.settlingIndex == actualIndex
                            QueueRow(
                                item = item,
                                isCurrent = false,
                                isPlayed = false,
                                canDrag = true,
                                canRemove = true,
                                dragging = dragging,
                                offsetY = reorder.offsetOf(actualIndex),
                                podcastMetaText = if (isPodcastContext || item.radioId > 0L) {
                                    formatQueuePodcastMeta(item.durationMs, podcastProgress[item.songId]).displayText
                                } else {
                                    null
                                },
                                onPlay = { controller.playAtIndex(actualIndex) },
                                onPlayNext = {
                                    controller.addToPlayNext(listOf(item))
                                    navigator.showMessage(AppI18n.current.playlist.toastAddedToPlayNext)
                                },
                                actions = actions,
                                onRemove = { controller.removeFromQueue(actualIndex) },
                                onDragStart = { reorder.start(actualIndex) },
                                onDrag = { delta -> reorder.drag(actualIndex, delta) },
                                onDragEnd = { reorder.end(actualIndex, scope) },
                                // 抬起中的行自己负责位移，交给 animateItem 会和手动 translationY 打架
                                modifier = if (dragging || settling) Modifier.zIndex(1f) else Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueHeader(
    queueSize: Int,
    showCount: Boolean,
    showReverse: Boolean,
    showClear: Boolean,
    onReverse: () -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    OverlayPanelHeader(S.player.core.queueDesc, S.desktop.closePlayQueue, onClose, modifier) {
        if (showCount) {
            Text(S.playlist.batchCountSupporting(queueSize), color = DesktopColors.TextGray, fontSize = 12.sp)
        }
        if (showReverse) {
            DesktopTooltip(S.player.queue.reverseOrderDesc) {
                IconButton(onClick = onReverse, modifier = Modifier.padding(start = 4.dp).size(HeaderButtonSize)) {
                    Icon(MelodiaIcons.Sort, S.player.queue.reverseOrderDesc, tint = DesktopColors.TextGray, modifier = Modifier.size(20.dp))
                }
            }
        }
        if (showClear) {
            IconButton(onClick = onClear, modifier = Modifier.padding(start = 4.dp).size(HeaderButtonSize)) {
                Icon(MelodiaIcons.Delete, S.player.queue.clearQueueDesc, tint = DesktopColors.TextGray, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun PersonalFmQueueBanner(
    mode: PersonalFmMode,
    onExitFm: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(DesktopColors.Fill)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(MelodiaIcons.Radio, null, tint = DesktopColors.AccentText, modifier = Modifier.size(16.dp))
        Text(
            S.player.queue.queueModePersonalFm(mode.displayName),
            color = DesktopColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        )
        Text(
            S.player.queue.exitPersonalFm,
            color = DesktopColors.AccentText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(RoundedCornerShape(4.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(onClick = onExitFm)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun QueueSourceRow(
    label: String,
    isShuffle: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    val prefix = if (isShuffle) S.desktop.shufflePlayFromPrefix else S.desktop.playFromPrefix
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (onClick != null && hovered) DesktopColors.Hover else DesktopColors.Fill)
            .then(
                if (onClick != null) {
                    Modifier.hoverable(hoverSource)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$prefix$label",
            color = if (onClick != null && hovered) DesktopColors.TextPrimary else DesktopColors.TextGray,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onClick != null) {
            Icon(
                MelodiaIcons.ChevronRight,
                contentDescription = S.desktop.goToSourcePage,
                tint = if (hovered) DesktopColors.TextPrimary else DesktopColors.TextGray,
                modifier = Modifier.padding(start = 4.dp).size(16.dp)
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = DesktopColors.TextGray, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp))
}

// 双击跳播；悬停时显示拖动把手与移除按钮，拖动中保持显示
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun QueueRow(
    item: QueueItem,
    isCurrent: Boolean,
    isPlayed: Boolean,
    canDrag: Boolean,
    canRemove: Boolean,
    dragging: Boolean,
    offsetY: Float,
    podcastMetaText: String? = null,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    actions: TrackActions?,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {}
) {
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    val revealed = hovered || dragging
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val lifted = dragging || offsetY != 0f
    val shape = RoundedCornerShape(4.dp)
    val density = LocalDensity.current
    var rowHeightPx by remember { mutableIntStateOf(0) }
    var contextMenuOffset by remember { mutableStateOf<DpOffset?>(null) }

    Box(modifier = modifier) {
        Row(
            Modifier.fillMaxWidth()
                .then(
                    if (lifted) {
                        Modifier.zIndex(1f).graphicsLayer { translationY = offsetY }
                            .then(if (dragging) Modifier.themedShadow(8.dp, shape) else Modifier)
                    } else {
                        Modifier
                    }
                )
                .clip(shape)
                .background(
                    when {
                        dragging -> DesktopColors.Surface
                        revealed || contextMenuOffset != null -> DesktopColors.Hover
                        else -> Color.Transparent
                    }
                )
                .hoverable(hoverSource)
                .onSizeChanged { rowHeightPx = it.height }
                .onPointerEvent(PointerEventType.Press) { event ->
                    if (event.buttons.isSecondaryPressed) {
                        val position = event.changes.firstOrNull()?.position ?: return@onPointerEvent
                        contextMenuOffset = with(density) {
                            DpOffset(position.x.toDp(), (position.y - rowHeightPx).toDp())
                        }
                    } else if (event.awtEventOrNull?.clickCount == 2) {
                        onPlay()
                    }
                }
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .then(if (isPlayed) Modifier.alpha(0.5f) else Modifier),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(DragHandleWidth, RowButtonSize), contentAlignment = Alignment.Center) {
                if (canDrag) {
                    HoverReveal(revealed = revealed) {
                        Icon(
                            MelodiaIcons.Drag,
                            S.desktop.dragReorderTooltip,
                            tint = DesktopColors.TextGray,
                            modifier = Modifier.size(20.dp).pointerHoverIcon(PointerIcon.Hand).pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { currentOnDragStart() },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        currentOnDrag(amount.y)
                                    },
                                    onDragEnd = { currentOnDragEnd() },
                                    onDragCancel = { currentOnDragEnd() }
                                )
                            }
                        )
                    }
                }
            }
            Cover(item.coverUrl, 40.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    item.title,
                    color = if (isCurrent) DesktopColors.AccentText else DesktopColors.TextPrimary,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val platform = item.effectivePlatform
                    if (platform != MusicPlatform.NETEASE) {
                        PlatformBadge(platform, Modifier.padding(end = 6.dp))
                    }
                    Text(
                        item.artist,
                        color = DesktopColors.TextGray,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!podcastMetaText.isNullOrBlank()) {
                        Text(
                            podcastMetaText,
                            color = DesktopColors.TextGray,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
            if (canRemove) {
                HoverReveal(revealed = revealed && !dragging) {
                    IconButton(onClick = onRemove, modifier = Modifier.size(RowButtonSize)) {
                        Icon(MelodiaIcons.Close, S.desktop.removeFromQueue, tint = DesktopColors.TextGray, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        QueueItemMenu(
            expanded = contextMenuOffset != null,
            offset = contextMenuOffset ?: DpOffset.Zero,
            item = item,
            actions = actions,
            canRemove = canRemove,
            onPlayNext = onPlayNext,
            onRemove = onRemove,
            onDismiss = { contextMenuOffset = null }
        )
    }
}

@Composable
private fun QueueItemMenu(
    expanded: Boolean,
    offset: DpOffset,
    item: QueueItem,
    actions: TrackActions?,
    canRemove: Boolean,
    onPlayNext: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val navigator = LocalDesktopNavigator.current
    val track = remember(item) {
        Track(
            id = item.songId,
            name = item.title,
            ar = listOf(Artist(id = 0L, name = item.artist)),
            al = Album(id = 0L, name = "", picUrl = item.coverUrl),
            dt = 0L
        )
    }
    DesktopMenu(expanded = expanded, onDismiss = onDismiss, offset = offset) {
        MenuItem(S.common.clipboardPlayNext, icon = MelodiaIcons.Queue, onClick = {
            onDismiss()
            onPlayNext()
        })
        if (actions != null) {
            if (navigator.hasCloudAccount) {
                SubMenuItem(S.playlist.addToPlaylistTitle, icon = MelodiaIcons.PlaylistAdd, onOpen = { actions.onPrepareCollect(track) }) {
                    CollectSubmenuContent(track, actions, onDismiss)
                }
            } else {
                MenuItem(S.playlist.addToPlaylistTitle, icon = MelodiaIcons.PlaylistAdd, onClick = {
                    onDismiss()
                    navigator.showMessage(AppI18n.current.playlist.toastLoginRequired)
                })
            }
        }
        // 外部平台歌曲与网易云曲目通过 SongShareLink 统一生成网页链接与二维码链接
        val shareLink = SongShareLink.from(item)
        val shareQrUrl = SongShareLink.qrShareUrl(item)
        if (shareLink != null || item.songId > 0L) {
            MenuItem(S.playlist.shareDesc, icon = MelodiaIcons.Share, onClick = {
                onDismiss()
                navigator.openSongShareCard(
                    DesktopAppState.ShareSongInfo(
                        songId = item.songId,
                        title = item.title,
                        artist = item.artist,
                        coverUrl = item.coverUrl,
                        durationMs = item.durationMs,
                        songLink = shareLink,
                        qrUrl = shareQrUrl
                    )
                )
            })
        }
        if (shareLink != null) {
            MenuItem(S.desktop.copySongLink, icon = MelodiaIcons.Link, onClick = {
                onDismiss()
                val ok = copyTextToClipboard(shareLink)
                navigator.showMessage(if (ok) AppI18n.current.player.share.linkCopiedToast else AppI18n.current.desktop.copyFailedToast)
            })
        }
        MenuItem(S.desktop.copySongInfo, icon = MelodiaIcons.Copy, onClick = {
            onDismiss()
            val ok = copyTextToClipboard(songInfoText(item.title, item.artist))
            navigator.showMessage(if (ok) AppI18n.current.desktop.copiedSongInfoToast else AppI18n.current.desktop.copyFailedToast)
        })
        if (canRemove) {
            MenuDivider()
            MenuItem(S.desktop.removeFromQueue, icon = MelodiaIcons.Delete, danger = true, onClick = {
                onDismiss()
                onRemove()
            })
        }
    }
}
