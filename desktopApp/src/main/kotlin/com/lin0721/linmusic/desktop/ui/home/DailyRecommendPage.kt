package com.lin0721.linmusic.desktop.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.SizeTransform
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.ui.icons.Checklist
import com.lin0721.linmusic.core.ui.icons.ChevronLeft
import com.lin0721.linmusic.core.ui.icons.ChevronRight
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.MoreHoriz
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Shuffle
import com.lin0721.linmusic.core.ui.icons.Tune
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DesktopMenu
import com.lin0721.linmusic.desktop.ui.components.DesktopTooltip
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.DialogTextField
import com.lin0721.linmusic.desktop.ui.components.HoverReveal
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.SimpleMenuItem
import com.lin0721.linmusic.desktop.ui.components.sizedCoverUrl
import com.lin0721.linmusic.desktop.ui.playlist.ActionIcon
import com.lin0721.linmusic.desktop.ui.playlist.PlayCircleButton
import com.lin0721.linmusic.desktop.ui.playlist.PlaylistSearchBox
import com.lin0721.linmusic.desktop.ui.playlist.TrackColumnHeader
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.shell.SongActionSources
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.desktop.ui.track.TrackListPage
import com.lin0721.linmusic.desktop.ui.track.TrackRow
import com.lin0721.linmusic.desktop.ui.track.TrackRowSelection
import com.lin0721.linmusic.desktop.ui.track.TrackSelectionBar
import com.lin0721.linmusic.desktop.ui.track.rememberTrackActions
import com.lin0721.linmusic.desktop.ui.track.rememberTrackColumnState
import com.lin0721.linmusic.feature.home.data.DailySong
import com.lin0721.linmusic.feature.home.domain.DailySongCategory
import com.lin0721.linmusic.feature.home.ui.DailyRecommendHistoryState
import com.lin0721.linmusic.feature.home.ui.DailyRecommendReasonTone
import com.lin0721.linmusic.feature.home.ui.DailyRecommendSource
import com.lin0721.linmusic.feature.home.ui.DailyRecommendSourceState
import com.lin0721.linmusic.feature.home.ui.DailyRecommendUiState
import com.lin0721.linmusic.feature.home.ui.DailyRecommendViewModel
import com.lin0721.linmusic.feature.home.ui.resolveDailyRecommendReasonTone
import com.lin0721.linmusic.feature.playlist.presentation.PlaylistSortOrder
import com.lin0721.linmusic.feature.playlist.presentation.filterTracks
import com.lin0721.linmusic.feature.playlist.presentation.sortTracks
import com.lin0721.linmusic.feature.playlist.ui.PlaylistImportState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

private val HeroHeight = 300.dp
private val EdgePadding = 24.dp
private const val HERO_FADE_MS = 200
private const val HERO_TEXT_OUT_MS = 100
private const val HERO_COVER_CROSSFADE_MS = 450
// 连续切换只预加载最后停留的一组
private const val HERO_COVER_SETTLE_MS = 120L
private const val HERO_COVER_PRELOAD_TIMEOUT_MS = 2_500L
private const val HERO_BACKDROP_COVER_PX = 300
// 与 Cover 按 2 倍尺寸请求的地址一致
private const val HERO_THUMB_COVER_PX = 112
internal const val WHEEL_THROTTLE_MS = 280L
private const val WHEEL_DELTA_THRESHOLD = 0.05f

// 页头遮罩与前景色，封面亮暗不定需固定压暗
private val HeroForeground = Color.White
private val HeroSubtleForeground = Color.White.copy(alpha = 0.8f)
private val HeroScrimTop = Color.Black.copy(alpha = 0.35f)
private val HeroScrimMid = Color.Black.copy(alpha = 0.6f)
private val HeroPillBg = Color.White.copy(alpha = 0.16f)
private val HeroArrowBg = Color.Black.copy(alpha = 0.35f)

// 滚轮切页节流，返回 1 / -1 / 0
internal fun resolveWheelPageStep(
    deltaX: Float,
    deltaY: Float,
    nowMs: Long,
    lastSwitchMs: Long,
    throttleMs: Long = WHEEL_THROTTLE_MS
): Int {
    val dominant = if (abs(deltaX) > abs(deltaY)) deltaX else deltaY
    if (abs(dominant) <= WHEEL_DELTA_THRESHOLD) return 0
    if (nowMs - lastSwitchMs < throttleMs) return 0
    return if (dominant > 0f) 1 else -1
}

internal fun formatTodayBadge(date: LocalDate = LocalDate.now()): String {
    val weekText = AppI18n.current.home.weekdayShort(date.dayOfWeek.value)
    return AppI18n.current.home.dailyTodayBadge(date.monthValue, date.dayOfMonth, weekText)
}

@Composable
fun DailyRecommendPage(
    viewModel: DailyRecommendViewModel,
    controller: PlaybackController,
    songActions: SongActionSources,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val navigator = LocalDesktopNavigator.current

    when (val state = uiState) {
        DailyRecommendUiState.Loading -> HomeTabLoading(modifier.fillMaxSize())
        DailyRecommendUiState.LoginRequired -> DailyRecommendStatusPlaceholder(
            message = S.desktop.dailyLoginRequiredNetease,
            actionLabel = S.podcast.goToLogin,
            isPrimary = true,
            onAction = navigator.openLogin,
            modifier = modifier.fillMaxSize()
        )
        is DailyRecommendUiState.Error -> DailyRecommendStatusPlaceholder(
            message = state.message,
            actionLabel = S.common.retry,
            isPrimary = false,
            onAction = viewModel::retry,
            modifier = modifier.fillMaxSize()
        )
        is DailyRecommendUiState.Ready -> DailyRecommendReadyContent(
            state = state,
            viewModel = viewModel,
            controller = controller,
            songActions = songActions,
            modifier = modifier
        )
    }
}

@Composable
private fun DailyRecommendReadyContent(
    state: DailyRecommendUiState.Ready,
    viewModel: DailyRecommendViewModel,
    controller: PlaybackController,
    songActions: SongActionSources,
    modifier: Modifier = Modifier
) {
    val navigator = LocalDesktopNavigator.current
    val scope = rememberCoroutineScope()
    val nowPlaying by controller.nowPlaying.collectAsState()
    val likedSongIds by songActions.likes.likedSongIds.collectAsState()
    val collectState by songActions.collect.state.collectAsState()

    val isHistoryMode = state.historyState.isActive
    val currentSource = state.currentSource
    val activeContentState = if (isHistoryMode) state.historyState.contentState else state.currentSourceState

    var showStyleDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var query by remember(isHistoryMode, currentSource?.id) { mutableStateOf("") }
    var order by remember { mutableStateOf(PlaylistSortOrder()) }
    var selectionActive by remember(isHistoryMode, currentSource?.id) { mutableStateOf(false) }
    var selectedIds by remember(isHistoryMode, currentSource?.id) { mutableStateOf(emptySet<Long>()) }

    val successState = activeContentState as? DailyRecommendSourceState.Success
    val allItems = successState?.items.orEmpty()
    val allTracks = remember(allItems) { allItems.map { it.song.toTrack() } }
    val itemById = remember(allItems) { allItems.associateBy { it.song.id } }
    val indexById = remember(allItems) { allItems.mapIndexed { idx, item -> item.song.id to idx }.toMap() }
    val displayedTracks = remember(allTracks, query, order) {
        sortTracks(filterTracks(allTracks, query), order, emptyMap())
    }

    val trackActions = rememberTrackActions(
        likedSongIds = likedSongIds,
        collectState = collectState,
        onQuickLike = { songId ->
            scope.launch { songActions.collect.quickLike(songId) { navigator.showMessage(it) } }
        },
        onToggleLike = { songId, like ->
            scope.launch {
                songActions.likes.likeSong(songId, like).collect { res ->
                    res.onFailure { navigator.showMessage(AppI18n.current.home.dailyActionFailed) }
                }
            }
        },
        onPlayNext = { track ->
            controller.addToPlayNext(listOf(track.toQueueItem()))
            navigator.showMessage(AppI18n.current.home.toastAddedToPlayNext)
        },
        onPrepareCollect = { songId ->
            scope.launch {
                songActions.collect.prepare(songId, songActions.likes.likedSongIds.value) { navigator.showMessage(it) }
            }
        },
        onSaveCollect = { songId, items ->
            scope.launch {
                songActions.collect.save(
                    songId = songId,
                    items = items,
                    likedSongIds = songActions.likes.likedSongIds.value,
                    onToast = { navigator.showMessage(it) },
                    onLikedChanged = { songActions.likes.syncLikedSongIds(it) }
                )
            }
        },
        onCreateAndAdd = { name, songId ->
            scope.launch {
                songActions.collect.createAndAdd(name, songId, songActions.likes.likedSongIds.value) { navigator.showMessage(it) }
            }
        },
        onReduceRecommend = if (isHistoryMode) null else { track -> viewModel.dislike(track.id) }
    )

    val listState = rememberLazyListState()
    val columnState = rememberTrackColumnState(TrackListPage.DAILY_RECOMMEND, showAdded = false)
    val canPlay = successState != null && successState.songs.isNotEmpty()
    val isStyleSource = !isHistoryMode &&
        (currentSource is DailyRecommendSource.MyStyle || currentSource is DailyRecommendSource.RecentStyle)

    HoverScrollbarBox(listState, modifier = modifier.fillMaxSize(), horizontalState = columnState.scrollState) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "hero") {
                DailyRecommendHero(
                    state = state,
                    activeContentState = activeContentState,
                    onSelectSource = viewModel::selectSource,
                    onCloseHistory = viewModel::closeHistory
                )
            }
            item(key = "actions") {
                DailyRecommendActionRow(
                    canPlay = canPlay,
                    isStyleSource = isStyleSource,
                    query = query,
                    onQueryChange = { query = it },
                    onEnterSelection = {
                        if (canPlay) {
                            selectionActive = !selectionActive
                            if (!selectionActive) selectedIds = emptySet()
                        }
                    },
                    onPlay = viewModel::play,
                    onShuffle = viewModel::shuffle,
                    onAddAllToQueue = viewModel::addAllToQueue,
                    onPlayAllNext = viewModel::playAllNext,
                    onOpenHistory = { showHistoryDialog = true },
                    onOpenStyle = { showStyleDialog = true }
                )
            }
            when (activeContentState) {
                DailyRecommendSourceState.Idle,
                DailyRecommendSourceState.Loading -> {
                    item(key = "list_loading") {
                        Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = DesktopColors.Accent)
                        }
                    }
                }
                is DailyRecommendSourceState.Error -> {
                    item(key = "list_error") {
                        DailyRecommendStatusPlaceholder(
                            message = activeContentState.message,
                            actionLabel = S.common.retry,
                            isPrimary = false,
                            onAction = viewModel::retryCurrentSource,
                            modifier = Modifier.fillMaxWidth().height(240.dp)
                        )
                    }
                }
                is DailyRecommendSourceState.Success -> {
                    if (allTracks.isEmpty()) {
                        item(key = "list_empty") {
                            Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                                Text(S.home.dailyEmptySongs, color = DesktopColors.TextGray, fontSize = 14.sp)
                            }
                        }
                    } else {
                        stickyHeader(key = "column_header") {
                            Column(Modifier.fillMaxWidth()) {
                                if (selectionActive) {
                                    val allDisplayedIds = displayedTracks.map { it.id }.toSet()
                                    val selectedTracks = displayedTracks.filter { it.id in selectedIds }
                                    TrackSelectionBar(
                                        count = selectedIds.size,
                                        allSelected = allDisplayedIds.isNotEmpty() && selectedIds.containsAll(allDisplayedIds),
                                        importState = PlaylistImportState(),
                                        canRemove = false,
                                        onToggleAll = {
                                            selectedIds = if (selectedIds.containsAll(allDisplayedIds)) {
                                                selectedIds - allDisplayedIds
                                            } else {
                                                selectedIds + allDisplayedIds
                                            }
                                        },
                                        onPlayNext = {
                                            if (selectedTracks.isNotEmpty()) {
                                                controller.addToPlayNext(selectedTracks.map { it.toQueueItem() })
                                                navigator.showMessage(AppI18n.current.desktop.dailyAddedPlayNextToast(selectedTracks.size))
                                            }
                                        },
                                        onPrepareImport = {},
                                        onImportTo = {},
                                        onImportToUnified = {},
                                        onCreateImport = {},
                                        onLike = {
                                            if (!navigator.hasCloudAccount) {
                                                navigator.showMessage(AppI18n.current.home.toastLoginAccountFirst)
                                            } else if (selectedTracks.isNotEmpty()) {
                                                scope.launch {
                                                    selectedTracks.forEach { songActions.collect.quickLike(it.id) { } }
                                                    navigator.showMessage(AppI18n.current.desktop.dailyLikedManyToast(selectedTracks.size))
                                                }
                                            }
                                        },
                                        onDownload = { level ->
                                            selectedTracks.forEach { track -> navigator.downloadTrackAt(track, level) }
                                            selectionActive = false
                                            selectedIds = emptySet()
                                        },
                                        onRemove = {},
                                        onExit = {
                                            selectionActive = false
                                            selectedIds = emptySet()
                                        }
                                    )
                                }
                                TrackColumnHeader(order = order, showAdded = false, columns = columnState) { order = order.toggled(it) }
                            }
                        }
                        if (displayedTracks.isEmpty() && query.isNotBlank()) {
                            item(key = "search_empty") {
                                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    Text(S.desktop.localMatchStateNotFound, color = DesktopColors.TextGray, fontSize = 14.sp)
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = displayedTracks,
                                key = { idx, track -> "daily_${track.id}_$idx" }
                            ) { idx, track ->
                                val item = itemById[track.id]
                                val originalIndex = indexById[track.id] ?: idx
                                TrackRow(
                                    index = idx,
                                    track = track,
                                    qualitySongId = track.id.takeIf { it > 0L },
                                    isCurrent = nowPlaying?.songId == track.id,
                                    onPlay = { viewModel.play(originalIndex) },
                                    actions = trackActions,
                                    selection = if (selectionActive) {
                                        TrackRowSelection(
                                            checked = track.id in selectedIds,
                                            onToggle = {
                                                selectedIds = if (track.id in selectedIds) {
                                                    selectedIds - track.id
                                                } else {
                                                    selectedIds + track.id
                                                }
                                            }
                                        )
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    titleTrailingSlot = item?.reasonLabel?.takeIf { it.isNotBlank() }?.let { reason ->
                                        {
                                            DailyRecommendReasonInline(reason = reason, isStyleFallback = item.isStyleFallback)
                                        }
                                    },
                                    columns = columnState
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStyleDialog) {
        StylePickerDialog(
            state = state,
            onSearch = viewModel::searchStyles,
            onPickMyStyle = {
                val myIdx = state.sources.indexOfFirst { it is DailyRecommendSource.MyStyle }
                if (isHistoryMode) viewModel.closeHistory()
                if (myIdx >= 0) viewModel.selectSource(myIdx)
                showStyleDialog = false
            },
            onPickStyle = { catId, tagId ->
                viewModel.pickStyle(catId, tagId)
                showStyleDialog = false
            },
            onDismiss = { showStyleDialog = false }
        )
    }

    if (showHistoryDialog) {
        HistoryCalendarDialog(
            historyState = state.historyState,
            onSelectDate = { date ->
                viewModel.openHistory(date)
                showHistoryDialog = false
            },
            onDismiss = { showHistoryDialog = false }
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DailyRecommendHero(
    state: DailyRecommendUiState.Ready,
    activeContentState: DailyRecommendSourceState,
    onSelectSource: (Int) -> Unit,
    onCloseHistory: () -> Unit
) {
    val isHistoryMode = state.historyState.isActive
    val sources = state.sources
    val selectedIdx = state.selectedSourceIndex.coerceIn(0, (sources.lastIndex).coerceAtLeast(0))
    val currentSource = sources.getOrNull(selectedIdx)
    val loadedCoverUrls = (activeContentState as? DailyRecommendSourceState.Success)?.coverUrls.orEmpty()
    val coverUrls = rememberPreloadedHeroCovers(loadedCoverUrls)
    val songCount = (activeContentState as? DailyRecommendSourceState.Success)?.songs?.size

    var hovered by remember { mutableStateOf(false) }
    var lastWheelSwitchMs by remember { mutableLongStateOf(0L) }
    val canPrev = !isHistoryMode && selectedIdx > 0
    val canNext = !isHistoryMode && selectedIdx < sources.lastIndex

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(HeroHeight)
            .focusable()
            .onPointerEvent(PointerEventType.Enter) { hovered = true }
            .onPointerEvent(PointerEventType.Exit) { hovered = false }
            .onPointerEvent(PointerEventType.Scroll) { event ->
                if (isHistoryMode || sources.size <= 1) return@onPointerEvent
                val delta = event.changes.firstOrNull()?.scrollDelta ?: return@onPointerEvent
                val now = System.currentTimeMillis()
                val step = resolveWheelPageStep(delta.x, delta.y, now, lastWheelSwitchMs)
                if (step != 0) {
                    lastWheelSwitchMs = now
                    val next = (selectedIdx + step).coerceIn(0, sources.lastIndex)
                    if (next != selectedIdx) onSelectSource(next)
                }
                event.changes.forEach { it.consume() }
            }
            .onPreviewKeyEvent { keyEvent ->
                if (isHistoryMode || keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.DirectionLeft -> {
                        if (canPrev) onSelectSource(selectedIdx - 1)
                        true
                    }
                    Key.DirectionRight -> {
                        if (canNext) onSelectSource(selectedIdx + 1)
                        true
                    }
                    else -> false
                }
            }
    ) {
        BlurredCoverBackdrop(coverUrls = coverUrls)

        val badgeText = when {
            isHistoryMode -> S.home.dailyHistoryBadge
            currentSource is DailyRecommendSource.MyStyle -> S.home.dailyStyleCategoryBadge(currentSource.categoryName.ifBlank { S.home.dailyMyStyleLabel })
            currentSource is DailyRecommendSource.RecentStyle -> S.home.dailyStyleCategoryBadge(currentSource.categoryName.ifBlank { S.desktop.dailyFeaturedLabel })
            else -> formatTodayBadge()
        }
        val titleText = when {
            isHistoryMode -> state.historyState.activeDate.orEmpty()
            currentSource is DailyRecommendSource.MyStyle ->
                currentSource.tagNames.takeIf { it.isNotEmpty() }?.joinToString(" · ") ?: S.home.dailyMyStyleLabel
            currentSource is DailyRecommendSource.RecentStyle -> currentSource.name
            else -> S.home.dailyRecommendTitle
        }
        val descText = when (activeContentState) {
            is DailyRecommendSourceState.Success -> S.desktop.dailyPickedTodayText(songCount ?: 0)
            DailyRecommendSourceState.Idle,
            DailyRecommendSourceState.Loading -> S.desktop.dailyPickingSongsText
            is DailyRecommendSourceState.Error -> S.desktop.dailyLoadFailedRetryText
        }

        // 先淡出再淡入，避免新旧文字重叠
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .padding(horizontal = 60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedContent(
                    targetState = badgeText to titleText,
                    transitionSpec = { heroTextTransform() },
                    contentAlignment = Alignment.CenterStart,
                    label = "dailyHeroTitle"
                ) { (badge, title) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(HeroPillBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(badge, color = HeroForeground, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                        Text(
                            text = title,
                            color = HeroForeground,
                            fontSize = 40.sp,
                            lineHeight = 48.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                AnimatedContent(
                    targetState = descText,
                    transitionSpec = { heroTextTransform() },
                    contentAlignment = Alignment.CenterStart,
                    label = "dailyHeroDesc"
                ) { desc ->
                    Text(
                        text = desc,
                        color = HeroSubtleForeground,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Crossfade(
                targetState = coverUrls,
                animationSpec = tween(HERO_COVER_CROSSFADE_MS),
                label = "dailyHeroThumbs"
            ) { urls ->
                if (urls.isNotEmpty()) StackedCoverThumbnails(coverUrls = urls)
            }
        }

        if (!isHistoryMode) {
            Box(Modifier.align(Alignment.CenterStart).padding(start = 12.dp)) {
                HoverReveal(revealed = hovered && canPrev) {
                    HeroArrowButton(
                        icon = MelodiaIcons.ChevronLeft,
                        description = S.desktop.dailyPrevSourceDesc,
                        enabled = canPrev,
                        onClick = { onSelectSource(selectedIdx - 1) }
                    )
                }
            }
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) {
                HoverReveal(revealed = hovered && canNext) {
                    HeroArrowButton(
                        icon = MelodiaIcons.ChevronRight,
                        description = S.desktop.dailyNextSourceDesc,
                        enabled = canNext,
                        onClick = { onSelectSource(selectedIdx + 1) }
                    )
                }
            }
        }

        // 历史模式显示「回到今日」，否则显示前后来源与圆点
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = EdgePadding, vertical = 14.dp)
        ) {
            if (isHistoryMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(HeroPillBg)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onCloseHistory)
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(S.home.dailyBackToToday, color = HeroForeground, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            } else if (sources.size > 1) {
                val prevSource = sources.getOrNull(selectedIdx - 1)
                val nextSource = sources.getOrNull(selectedIdx + 1)
                if (prevSource != null) {
                    Text(
                        text = "‹ ${prevSource.label}",
                        color = HeroSubtleForeground,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clip(RoundedCornerShape(4.dp))
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { onSelectSource(selectedIdx - 1) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sources.forEachIndexed { idx, _ ->
                        val active = idx == selectedIdx
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 16.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) HeroForeground else HeroForeground.copy(alpha = 0.35f))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { onSelectSource(idx) }
                        )
                    }
                }
                if (nextSource != null) {
                    Text(
                        text = "${nextSource.label} ›",
                        color = HeroSubtleForeground,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clip(RoundedCornerShape(4.dp))
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { onSelectSource(selectedIdx + 1) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// 新封面预加载完再替换，加载中保留上一组
private fun heroTextTransform(): ContentTransform =
    ContentTransform(
        targetContentEnter = fadeIn(tween(HERO_FADE_MS, delayMillis = HERO_TEXT_OUT_MS)),
        initialContentExit = fadeOut(tween(HERO_TEXT_OUT_MS)),
        sizeTransform = SizeTransform(clip = false)
    )

@Composable
private fun rememberPreloadedHeroCovers(target: List<String>): List<String> {
    var displayed by remember { mutableStateOf(target) }
    LaunchedEffect(target) {
        if (target.isEmpty() || target == displayed) return@LaunchedEffect
        delay(HERO_COVER_SETTLE_MS)
        withTimeoutOrNull(HERO_COVER_PRELOAD_TIMEOUT_MS) {
            val context = PlatformContext.INSTANCE
            val loader = SingletonImageLoader.get(context)
            val urls = target.take(4).flatMap { url ->
                listOfNotNull(sizedCoverUrl(url, HERO_BACKDROP_COVER_PX), sizedCoverUrl(url, HERO_THUMB_COVER_PX))
            }
            coroutineScope {
                urls.distinct().forEach { model ->
                    launch {
                        try {
                            loader.execute(ImageRequest.Builder(context).data(model).build())
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }
        displayed = target
    }
    return displayed
}

@Composable
private fun BlurredCoverBackdrop(coverUrls: List<String>) {
    Crossfade(
        targetState = coverUrls,
        animationSpec = tween(HERO_COVER_CROSSFADE_MS),
        modifier = Modifier.fillMaxSize(),
        label = "dailyHeroBackdrop"
    ) { urls ->
        BlurredCoverMosaic(urls)
    }
}

@Composable
private fun BlurredCoverMosaic(coverUrls: List<String>) {
    Box(Modifier.fillMaxSize()) {
        if (coverUrls.isNotEmpty()) {
            val slots = List(4) { idx -> coverUrls[idx % coverUrls.size] }
            Column(Modifier.fillMaxSize().blur(36.dp)) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    slots.take(2).forEach { url ->
                        AsyncImage(
                            model = sizedCoverUrl(url, HERO_BACKDROP_COVER_PX) ?: url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    slots.drop(2).forEach { url ->
                        AsyncImage(
                            model = sizedCoverUrl(url, HERO_BACKDROP_COVER_PX) ?: url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(DesktopColors.Accent.copy(alpha = 0.35f), DesktopColors.Surface)
                    )
                )
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(HeroScrimTop, HeroScrimMid, DesktopColors.PageFill))
            )
        )
    }
}

@Composable
private fun StackedCoverThumbnails(coverUrls: List<String>) {
    val shown = coverUrls.take(4)
    val step = 36.dp
    val thumbSize = 56.dp
    val totalWidth = thumbSize + step * (shown.size - 1)
    Box(Modifier.width(totalWidth).height(thumbSize)) {
        shown.forEachIndexed { idx, url ->
            Cover(
                url = url,
                size = thumbSize,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .offset(x = step * idx)
                    .border(1.dp, HeroForeground.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            )
        }
    }
}

@Composable
private fun HeroArrowButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    DesktopTooltip(description) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(HeroArrowBg)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, description, tint = HeroForeground, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun DailyRecommendActionRow(
    canPlay: Boolean,
    isStyleSource: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onEnterSelection: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onAddAllToQueue: () -> Unit,
    onPlayAllNext: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenStyle: () -> Unit
) {
    var moreOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = EdgePadding, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.alpha(if (canPlay) 1f else 0.45f)) {
            PlayCircleButton(
                size = 48.dp,
                iconSize = 22.dp,
                isPlaying = false,
                onClick = { if (canPlay) onPlay() }
            )
        }
        ActionIcon(
            icon = MelodiaIcons.Shuffle,
            description = S.home.dailyShufflePlayDesc,
            tint = if (canPlay) DesktopColors.TextGray else DesktopColors.TextDisabled,
            onClick = { if (canPlay) onShuffle() }
        )
        Box {
            ActionIcon(
                icon = MelodiaIcons.MoreHoriz,
                description = S.home.dailyMoreDesc,
                tint = if (canPlay) DesktopColors.TextGray else DesktopColors.TextDisabled,
                onClick = { if (canPlay) moreOpen = true }
            )
            DesktopMenu(expanded = moreOpen, onDismiss = { moreOpen = false }) {
                SimpleMenuItem(
                    text = S.home.dailyAddAllToPlaylist,
                    icon = MelodiaIcons.PlaylistAdd,
                    onClick = {
                        moreOpen = false
                        onAddAllToQueue()
                    }
                )
                SimpleMenuItem(
                    text = S.home.playNext,
                    icon = MelodiaIcons.Queue,
                    onClick = {
                        moreOpen = false
                        onPlayAllNext()
                    }
                )
            }
        }
        Spacer(Modifier.weight(1f))
        ActionIcon(MelodiaIcons.Checklist, S.podcast.multiSelect, iconSize = 20.dp, onClick = onEnterSelection)
        PlaylistSearchBox(query = query, onQueryChange = onQueryChange)
        ActionPillButton(
            label = S.home.dailyActionHistory,
            icon = MelodiaIcons.History,
            showDot = false,
            onClick = onOpenHistory
        )
        ActionPillButton(
            label = S.home.dailyActionStyle,
            icon = MelodiaIcons.Tune,
            showDot = isStyleSource,
            onClick = onOpenStyle
        )
    }
}

@Composable
private fun ActionPillButton(
    label: String,
    icon: ImageVector,
    showDot: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(DesktopColors.Surface)
            .border(1.dp, DesktopColors.Outline, CircleShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showDot) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(DesktopColors.Accent))
        }
        Icon(icon, null, tint = DesktopColors.TextPrimary, modifier = Modifier.size(15.dp))
        Text(label, color = DesktopColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DailyRecommendReasonInline(reason: String, isStyleFallback: Boolean) {
    val tone = remember(reason, isStyleFallback) {
        resolveDailyRecommendReasonTone(reason, isStyleFallback)
    }
    val textColor = when (tone) {
        DailyRecommendReasonTone.ACCENT -> DesktopColors.AccentText.copy(alpha = 0.85f)
        DailyRecommendReasonTone.MUTED -> DesktopColors.TextGray.copy(alpha = 0.78f)
    }
    Text(
        text = " · ",
        color = DesktopColors.TextGray.copy(alpha = 0.5f),
        fontSize = 12.sp,
        maxLines = 1,
        softWrap = false
    )
    Text(
        text = reason,
        color = textColor,
        fontSize = 12.sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = 160.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StylePickerDialog(
    state: DailyRecommendUiState.Ready,
    onSearch: (String) -> Unit,
    onPickMyStyle: () -> Unit,
    onPickStyle: (categoryId: Long, tagId: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val recentStyles = state.sources.filterIsInstance<DailyRecommendSource.RecentStyle>()
    val myStyle = state.sources.filterIsInstance<DailyRecommendSource.MyStyle>().firstOrNull()
    val currentSourceId = state.currentSource?.id

    DesktopDialog(
        title = S.desktop.dailySelectStyleDialogTitle,
        onDismiss = onDismiss,
        width = 520.dp,
        actions = {
            DialogButton(S.desktop.windowCloseDesc, onClick = onDismiss)
        }
    ) {
        DialogTextField(
            value = state.styleSearchQuery,
            onValueChange = onSearch,
            placeholder = S.desktop.dailyStyleSearchHint
        )
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.styleSearchQuery.isBlank()) {
                Text(S.home.dailyStyleRecentlyUsed, color = DesktopColors.TextGray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (myStyle != null) {
                        item(key = "recent_my_style") {
                            val selected = currentSourceId == myStyle.id
                            StyleRecentChip(
                                title = S.home.dailyMyStyleLabel,
                                subtitle = myStyle.tagNames.joinToString(" · ").ifBlank { myStyle.categoryName },
                                selected = selected,
                                onClick = onPickMyStyle
                            )
                        }
                    }
                    items(recentStyles, key = { it.id }) { style ->
                        val selected = currentSourceId == style.id
                        StyleRecentChip(
                            title = style.name,
                            subtitle = style.categoryName.ifBlank { S.home.dailyActionStyle },
                            selected = selected,
                            onClick = { onPickStyle(style.categoryId, style.tagId) }
                        )
                    }
                }
            }
            if (state.filteredStyleCatalog.isEmpty()) {
                Text(S.desktop.dailyNoMatchingStyleTags, color = DesktopColors.TextGray, fontSize = 13.sp)
            } else {
                state.filteredStyleCatalog.forEach { category ->
                    StyleCategorySection(
                        category = category,
                        currentSourceId = currentSourceId,
                        onPickStyle = { tagId -> onPickStyle(category.categoryId, tagId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StyleRecentChip(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) DesktopColors.Accent.copy(alpha = 0.16f) else DesktopColors.Surface)
            .border(
                1.dp,
                if (selected) DesktopColors.Accent else DesktopColors.Outline,
                RoundedCornerShape(8.dp)
            )
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            color = if (selected) DesktopColors.AccentText else DesktopColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = DesktopColors.TextGray,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StyleCategorySection(
    category: DailySongCategory,
    currentSourceId: String?,
    onPickStyle: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(category.categoryName, color = DesktopColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            category.tags.forEach { tag ->
                val selected = currentSourceId == "style_${category.categoryId}_${tag.tagId}"
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) DesktopColors.Accent.copy(alpha = 0.16f) else DesktopColors.Surface)
                        .border(
                            1.dp,
                            if (selected) DesktopColors.Accent else DesktopColors.Outline,
                            CircleShape
                        )
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onPickStyle(tag.tagId) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = tag.tagName,
                        color = if (selected) DesktopColors.AccentText else DesktopColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryCalendarDialog(
    historyState: DailyRecommendHistoryState,
    onSelectDate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val availableSet = remember(historyState.availableDates) { historyState.availableDates.toSet() }
    val initialMonth = remember(historyState.activeDate, historyState.availableDates) {
        val anchor = historyState.activeDate ?: historyState.availableDates.firstOrNull()
        runCatching { anchor?.let { YearMonth.from(LocalDate.parse(it)) } }.getOrNull() ?: YearMonth.now()
    }
    var month by remember { mutableStateOf(initialMonth) }

    DesktopDialog(
        title = S.home.dailyHistoryBadge,
        onDismiss = onDismiss,
        width = 360.dp,
        actions = {
            DialogButton(S.desktop.windowCloseDesc, onClick = onDismiss)
        }
    ) {
        if (historyState.availableDates.isEmpty()) {
            Text(S.desktop.dailyHistoryEmptyRecords, color = DesktopColors.TextGray, fontSize = 13.sp)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { month = month.minusMonths(1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(MelodiaIcons.ChevronLeft, S.desktop.dailyCalendarPrevMonthDesc, tint = DesktopColors.TextPrimary, modifier = Modifier.size(18.dp))
                }
                Text(
                    S.home.dailyCalendarMonthTitle(month.year, month.monthValue),
                    color = DesktopColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { month = month.plusMonths(1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(MelodiaIcons.ChevronRight, S.desktop.dailyCalendarNextMonthDesc, tint = DesktopColors.TextPrimary, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                S.home.dailyCalendarWeekHeaders.forEach { label ->
                    Text(
                        text = label,
                        color = DesktopColors.TextGray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            val firstDay = month.atDay(1)
            val leadingEmpty = firstDay.dayOfWeek.value - 1
            val totalDays = month.lengthOfMonth()
            val rows = (leadingEmpty + totalDays + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (row in 0 until rows) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (col in 0 until 7) {
                            val dayNum = row * 7 + col - leadingEmpty + 1
                            if (dayNum !in 1..totalDays) {
                                Spacer(Modifier.weight(1f).height(34.dp))
                            } else {
                                val dateStr = month.atDay(dayNum).toString()
                                val available = dateStr in availableSet
                                val selected = dateStr == historyState.activeDate
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            when {
                                                selected -> DesktopColors.Accent
                                                available -> DesktopColors.Accent.copy(alpha = 0.14f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (available) {
                                                Modifier.pointerHoverIcon(PointerIcon.Hand).clickable { onSelectDate(dateStr) }
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$dayNum",
                                        color = when {
                                            selected -> DesktopColors.OnAccent
                                            available -> DesktopColors.AccentText
                                            else -> DesktopColors.TextDisabled
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = if (available || selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyRecommendStatusPlaceholder(
    message: String,
    actionLabel: String,
    isPrimary: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(message, color = DesktopColors.TextGray, fontSize = 14.sp)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isPrimary) DesktopColors.Accent else DesktopColors.Surface)
                    .then(if (isPrimary) Modifier else Modifier.border(1.dp, DesktopColors.Outline, RoundedCornerShape(50)))
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = if (isPrimary) DesktopColors.OnAccent else DesktopColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private fun DailySong.toTrack(): Track = Track(
    id = id,
    name = name,
    ar = ar,
    al = al,
    fee = fee,
    privilege = privilege,
    dt = dt
)

private fun Track.toQueueItem(): QueueItem = QueueItem(
    songId = id,
    title = name,
    artist = ar.joinToString("/") { it.name },
    coverUrl = al.picUrl
)
