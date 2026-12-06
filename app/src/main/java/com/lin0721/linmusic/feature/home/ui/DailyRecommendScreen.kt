package com.lin0721.linmusic.feature.home.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.LocalGlobalOverlayOpen
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.HomeStrings
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.songlike.SongLikeRepository
import com.lin0721.linmusic.core.ui.components.ArtistPickerEntry
import com.lin0721.linmusic.core.ui.components.ArtistPickerSheet
import com.lin0721.linmusic.core.ui.components.CollectPromptEffect
import com.lin0721.linmusic.core.ui.components.CollectToggleButton
import com.lin0721.linmusic.core.ui.components.EmptyState
import com.lin0721.linmusic.core.ui.components.ErrorState
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.PlaceholderTextField
import com.lin0721.linmusic.core.ui.components.PlaylistCollectSheet
import com.lin0721.linmusic.core.ui.components.SearchResultRowSkeleton
import com.lin0721.linmusic.core.ui.components.SelectionAction
import com.lin0721.linmusic.core.ui.components.SongRow
import com.lin0721.linmusic.core.ui.components.SongRowData
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.components.TrackSelectionOverlay
import com.lin0721.linmusic.core.ui.components.TrackSelectionUi
import com.lin0721.linmusic.core.ui.components.rememberSelectionBottomPadding
import com.lin0721.linmusic.core.ui.components.rememberShowLikedBadge
import com.lin0721.linmusic.core.ui.icons.ArrowBack
import com.lin0721.linmusic.core.ui.icons.Checklist
import com.lin0721.linmusic.core.ui.icons.ChevronLeft
import com.lin0721.linmusic.core.ui.icons.ChevronRight
import com.lin0721.linmusic.core.ui.icons.Close
import com.lin0721.linmusic.core.ui.icons.Locate
import com.lin0721.linmusic.core.ui.icons.Lock
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.MoreVert
import com.lin0721.linmusic.core.ui.icons.MusicNote
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Shuffle
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaWindowSizeClass
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.MelodiaWindowSizeClass
import com.lin0721.linmusic.core.ui.theme.PillRadius
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import com.lin0721.linmusic.core.ui.theme.headerCoverBase
import com.lin0721.linmusic.feature.home.data.DailySong
import com.lin0721.linmusic.feature.player.share.TrackShareCardSheet
import com.lin0721.linmusic.feature.playlist.domain.SongCollectDelegate
import com.lin0721.linmusic.feature.playlist.ui.PlaylistSongOptionsSheet
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

// 页头遮罩与前景色，封面亮暗不定需固定压暗
private val HeaderForeground = Color.White
private val HeaderSubtle = Color.White.copy(alpha = 0.78f)
private val HeaderGlass = Color.White.copy(alpha = 0.16f)
private val HeaderScrimTop = Color.Black.copy(alpha = 0.36f)
private val HeaderBlurDim = Color.Black.copy(alpha = 0.28f)

// 风格弹层「最近用过」色卡渐变组
private val RecentStyleCardPalettes = listOf(
    Color(0xFF283548) to Color(0xFF16202C),
    Color(0xFF3E233A) to Color(0xFF211220),
    Color(0xFF1F3834) to Color(0xFF11211E),
    Color(0xFF3B2A20) to Color(0xFF201610)
)

@Composable
fun DailyRecommendScreen(
    onBack: () -> Unit,
    onArtistClick: (Long) -> Unit,
    onAlbumClick: (Long) -> Unit,
    onNavigateToPrivateChat: (Long) -> Unit = {},
    viewModel: DailyRecommendViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collect { ToastManager.showToast(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MelodiaColors.PageFill)
    ) {
        when (val state = uiState) {
            DailyRecommendUiState.Loading -> {
                DailyRecommendTopOnlyBar(onBack = onBack)
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            DailyRecommendUiState.LoginRequired -> {
                val h = S.home
                val common = S.common
                DailyRecommendTopOnlyBar(onBack = onBack)
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = MelodiaSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md)
                ) {
                    EmptyState(
                        icon = MelodiaIcons.Lock,
                        title = h.dailyLoginRequired
                    )
                    MelodiaButton(onClick = onBack) {
                        Text(common.back)
                    }
                }
            }
            is DailyRecommendUiState.Error -> {
                DailyRecommendTopOnlyBar(onBack = onBack)
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ErrorState(message = state.message, onRetry = viewModel::retry)
                }
            }
            is DailyRecommendUiState.Ready -> {
                DailyRecommendReadyContent(
                    ready = state,
                    viewModel = viewModel,
                    onBack = onBack,
                    onArtistClick = onArtistClick,
                    onAlbumClick = onAlbumClick,
                    onNavigateToPrivateChat = onNavigateToPrivateChat
                )
            }
        }
    }
}

@Composable
private fun DailyRecommendTopOnlyBar(onBack: () -> Unit) {
    val common = S.common
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = MelodiaSpacing.sm, vertical = MelodiaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MelodiaIconButton(onClick = onBack) {
            Icon(
                imageVector = MelodiaIcons.ArrowBack,
                contentDescription = common.back,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyRecommendReadyContent(
    ready: DailyRecommendUiState.Ready,
    viewModel: DailyRecommendViewModel,
    onBack: () -> Unit,
    onArtistClick: (Long) -> Unit,
    onAlbumClick: (Long) -> Unit,
    onNavigateToPrivateChat: (Long) -> Unit
) {
    val playerManager: PlaybackController = koinInject()
    val songLikeRepository: SongLikeRepository = koinInject()
    val songCollectDelegate: SongCollectDelegate = koinInject()
    val settingsPreferences: SettingsPreferences = koinInject()

    val currentTrack by playerManager.nowPlaying.collectAsStateWithLifecycle()
    val isPlaying by playerManager.playWhenReady.collectAsStateWithLifecycle()
    val likedSongIds by songLikeRepository.likedSongIds.collectAsStateWithLifecycle()
    val collectState by songCollectDelegate.state.collectAsStateWithLifecycle()
    val showTrackIndex by settingsPreferences.playlistTrackIndexEnabled.collectAsStateWithLifecycle(false)
    val showLikedBadge = rememberShowLikedBadge()
    val scope = rememberCoroutineScope()
    val h = S.home

    var collectSongId by remember { mutableStateOf<Long?>(null) }
    CollectPromptEffect(songCollectDelegate.collectPromptEvent) { songId ->
        collectSongId = songId
        scope.launch { songCollectDelegate.prepare(songId, likedSongIds) { ToastManager.showToast(it) } }
    }

    var activeMoreTrack by remember { mutableStateOf<Track?>(null) }
    var shareTarget by remember { mutableStateOf<Track?>(null) }
    var artistPickerEntries by remember { mutableStateOf<List<ArtistPickerEntry>>(emptyList()) }
    var showHeaderMoreSheet by remember { mutableStateOf(false) }
    var showStyleSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var selectionActive by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val isHistoryMode = ready.historyState.isActive
    val activeSourceState = if (isHistoryMode) ready.historyState.contentState else ready.currentSourceState
    val allItems = (activeSourceState as? DailyRecommendSourceState.Success)?.items.orEmpty()
    val coverUrls = (activeSourceState as? DailyRecommendSourceState.Success)?.coverUrls.orEmpty()
    val filteredItems = remember(allItems, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) allItems
        else allItems.filter { item ->
            item.song.name.contains(q, ignoreCase = true) ||
                item.song.ar.any { it.name.contains(q, ignoreCase = true) }
        }
    }
    val visibleTrackIds = remember(filteredItems) { filteredItems.map { it.song.id } }

    // 返回键：先退出多选或搜索，再回退历史模式，最后退出页面
    BackHandler(enabled = (selectionActive || searchExpanded || isHistoryMode) && !LocalGlobalOverlayOpen.current) {
        when {
            selectionActive -> {
                selectionActive = false
                selectedIds = emptySet()
            }
            searchExpanded -> {
                searchExpanded = false
                searchQuery = ""
            }
            isHistoryMode -> viewModel.closeHistory()
        }
    }

    val listState = rememberLazyListState()
    val targetTrackId = currentTrack?.mediaId?.toLongOrNull()
    val belongsToCurrentList = remember(allItems, targetTrackId) {
        targetTrackId != null && allItems.any { it.song.id == targetTrackId }
    }
    val trackListStartIndex = 2 + (if (searchExpanded) 1 else 0)
    val targetIndexInFiltered = remember(filteredItems, targetTrackId) {
        if (targetTrackId == null) -1 else filteredItems.indexOfFirst { it.song.id == targetTrackId }
    }
    val isTargetVisible by remember(targetIndexInFiltered, trackListStartIndex) {
        derivedStateOf {
            if (targetIndexInFiltered < 0) return@derivedStateOf false
            val itemIdx = trackListStartIndex + targetIndexInFiltered
            listState.layoutInfo.visibleItemsInfo.any { it.index == itemIdx }
        }
    }
    val showLocateButton = belongsToCurrentList && !isTargetVisible && !selectionActive

    val selectionUi = TrackSelectionUi(
        active = selectionActive,
        selectedIds = selectedIds,
        onEnter = { firstId ->
            selectionActive = true
            selectedIds = setOf(firstId)
        },
        onToggle = { id ->
            selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
        }
    )

    val selectionBottomPadding = rememberSelectionBottomPadding(selectionActive)
    val bottomPadding = maxOf(LocalBottomOverlayInset.current + 16.dp, selectionBottomPadding)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            item(key = "daily_header") {
                DailyRecommendHeader(
                    ready = ready,
                    coverUrls = coverUrls,
                    activeSourceState = activeSourceState,
                    onBack = onBack,
                    onOpenMore = { showHeaderMoreSheet = true },
                    onSelectSource = viewModel::selectSource,
                    onCloseHistory = viewModel::closeHistory
                )
            }

            item(key = "action_bar") {
                val canPlay = activeSourceState is DailyRecommendSourceState.Success && activeSourceState.songs.isNotEmpty()
                val isStyleSource = !isHistoryMode &&
                    (ready.currentSource is DailyRecommendSource.MyStyle || ready.currentSource is DailyRecommendSource.RecentStyle)
                DailyRecommendActionBar(
                    canPlay = canPlay,
                    isHistoryActive = isHistoryMode,
                    isStyleActive = isStyleSource,
                    searchExpanded = searchExpanded,
                    onPlayAll = { viewModel.play() },
                    onShuffle = { viewModel.shuffle() },
                    onToggleSearch = {
                        if (searchExpanded) searchQuery = ""
                        searchExpanded = !searchExpanded
                    },
                    onOpenHistory = { showHistorySheet = true },
                    onOpenStyle = { showStyleSheet = true }
                )
            }

            if (searchExpanded) {
                item(key = "inline_search") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlaceholderTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = h.dailyFilterPlaceholder,
                            modifier = Modifier.weight(1f)
                        )
                        if (searchQuery.isNotEmpty()) {
                            MelodiaIconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = MelodiaIcons.Close,
                                    contentDescription = h.dailyFilterClearDesc,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            when (activeSourceState) {
                DailyRecommendSourceState.Idle, DailyRecommendSourceState.Loading -> {
                    items(6, key = { "skeleton_$it" }) {
                        SearchResultRowSkeleton()
                    }
                }
                is DailyRecommendSourceState.Error -> {
                    item(key = "source_error") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ErrorState(
                                message = activeSourceState.message,
                                onRetry = viewModel::retryCurrentSource
                            )
                        }
                    }
                }
                is DailyRecommendSourceState.Success -> {
                    if (filteredItems.isEmpty()) {
                        item(key = "empty_list") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 56.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyState(
                                    icon = MelodiaIcons.MusicNote,
                                    title = if (searchQuery.isNotBlank()) h.dailyNoMatchingSongs else h.dailyEmptySongs
                                )
                            }
                        }
                    } else {
                        val indexDigits = filteredItems.size.toString().length
                        itemsIndexed(
                            items = filteredItems,
                            key = { idx, item -> "${item.song.id}_$idx" }
                        ) { idx, item ->
                            val song = item.song
                            val track = remember(song) { song.toTrack() }
                            val originalIndex = remember(allItems, song.id) {
                                allItems.indexOfFirst { it.song.id == song.id }.coerceAtLeast(0)
                            }
                            val isLiked = song.id in likedSongIds
                            val isActive = currentTrack?.mediaId == song.id.toString()

                            SongRow(
                                data = SongRowData(
                                    id = song.id,
                                    title = song.name,
                                    artist = song.ar.joinToString(" / ") { it.name },
                                    coverUrl = song.al.picUrl,
                                    isVip = song.fee == 1,
                                    qualitySongId = song.id.takeIf { it > 0L },
                                    maxBrLevel = song.privilege?.maxBrLevel
                                ),
                                isActive = isActive,
                                isPlaying = isPlaying,
                                index = if (showTrackIndex) idx + 1 else null,
                                indexDigits = indexDigits,
                                copyable = true,
                                selectionChecked = if (selectionUi.active) song.id in selectionUi.selectedIds else null,
                                onClick = {
                                    if (selectionUi.active) {
                                        selectionUi.onToggle(song.id)
                                    } else {
                                        viewModel.play(originalIndex)
                                    }
                                },
                                onArtistClick = {
                                    if (selectionUi.active) {
                                        selectionUi.onToggle(song.id)
                                    } else {
                                        handleArtistNavigation(
                                            track = track,
                                            onArtistClick = onArtistClick,
                                            onPickMultiple = { artistPickerEntries = it }
                                        )
                                    }
                                },
                                subtitleTrailingSlot = item.reasonLabel?.takeIf { it.isNotBlank() }?.let { reason ->
                                    {
                                        DailyRecommendReasonInline(
                                            label = reason,
                                            isStyleFallback = item.isStyleFallback
                                        )
                                    }
                                },
                                trailingSlot = {
                                    if (!selectionUi.active) {
                                        if (showLikedBadge) {
                                            CollectToggleButton(
                                                collected = isLiked,
                                                onClick = {
                                                    if (isLiked) {
                                                        collectSongId = song.id
                                                        scope.launch {
                                                            songCollectDelegate.prepare(song.id, likedSongIds) { ToastManager.showToast(it) }
                                                        }
                                                    } else {
                                                        scope.launch {
                                                            val homeStrings = AppI18n.current.home
                                                            songLikeRepository.likeSong(song.id, true).first()
                                                                .onSuccess { ToastManager.showToast(homeStrings.dailyAddedToLiked) }
                                                                .onFailure { ToastManager.showToast(homeStrings.dailyActionFailed) }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                        MelodiaIconButton(
                                            onClick = { activeMoreTrack = track },
                                            modifier = Modifier.size(32.dp).padding(end = MelodiaSpacing.xs)
                                        ) {
                                            Icon(
                                                imageVector = MelodiaIcons.MoreVert,
                                                contentDescription = h.dailyMoreActionsDesc,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        TrackSelectionOverlay(
            selectionUi = selectionUi,
            actions = remember(allItems, selectedIds, h) {
                listOf(
                    SelectionAction(h.playNext, MelodiaIcons.Queue) {
                        val picked = allItems.map { it.song }.filter { it.id in selectedIds }
                        if (picked.isNotEmpty()) {
                            playerManager.addToPlayNext(picked.map { it.toQueueItem() })
                            ToastManager.showToast(AppI18n.current.home.dailyAddedManyPlayNext(picked.size))
                        }
                        selectionActive = false
                        selectedIds = emptySet()
                    },
                    SelectionAction(h.dailyAddToPlaylist, MelodiaIcons.PlaylistAdd) {
                        val picked = allItems.map { it.song }.filter { it.id in selectedIds }
                        if (picked.isNotEmpty()) {
                            playerManager.appendToQueue(picked.map { it.toQueueItem() })
                            ToastManager.showToast(AppI18n.current.home.dailyAddedManyToPlaylist(picked.size))
                        }
                        selectionActive = false
                        selectedIds = emptySet()
                    }
                )
            },
            visibleIds = visibleTrackIds,
            headerColor = headerCoverBase(MelodiaColors.CardSurface, 0.35f) ?: MelodiaColors.Background,
            onToggleSelectAll = { ids ->
                selectedIds = if (ids.all { it in selectedIds }) selectedIds - ids.toSet() else selectedIds + ids
            },
            onExit = {
                selectionActive = false
                selectedIds = emptySet()
            }
        )

        if (showLocateButton) {
            FloatingActionButton(
                onClick = {
                    val id = targetTrackId ?: return@FloatingActionButton
                    val idx = filteredItems.indexOfFirst { it.song.id == id }
                    if (idx >= 0) {
                        scope.launch {
                            listState.animateScrollToItem(trackListStartIndex + idx)
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = LocalBottomOverlayInset.current + 16.dp)
                    .size(48.dp)
            ) {
                Icon(
                    imageVector = MelodiaIcons.Locate,
                    contentDescription = h.dailyLocatePlayingDesc,
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }

    if (showHeaderMoreSheet) {
        val hasSongs = activeSourceState is DailyRecommendSourceState.Success && activeSourceState.songs.isNotEmpty()
        DailyRecommendHeaderMoreSheet(
            hasSongs = hasSongs,
            onAddAllToQueue = {
                showHeaderMoreSheet = false
                viewModel.addAllToQueue()
            },
            onPlayAllNext = {
                showHeaderMoreSheet = false
                viewModel.playAllNext()
            },
            onEnterSelection = {
                showHeaderMoreSheet = false
                val firstId = allItems.firstOrNull()?.song?.id
                if (firstId != null) {
                    selectionActive = true
                    selectedIds = emptySet()
                }
            },
            onDismiss = { showHeaderMoreSheet = false }
        )
    }

    if (showStyleSheet) {
        DailyRecommendStyleSheet(
            ready = ready,
            onSearchQueryChange = viewModel::searchStyles,
            onSelectExistingSource = { idx ->
                showStyleSheet = false
                if (isHistoryMode) viewModel.closeHistory()
                viewModel.selectSource(idx)
            },
            onPickStyle = { catId, tagId ->
                showStyleSheet = false
                viewModel.pickStyle(catId, tagId)
            },
            onDismiss = { showStyleSheet = false }
        )
    }

    if (showHistorySheet) {
        DailyRecommendHistorySheet(
            historyState = ready.historyState,
            onSelectDate = { date ->
                showHistorySheet = false
                viewModel.openHistory(date)
            },
            onDismiss = { showHistorySheet = false }
        )
    }

    collectSongId?.let { songId ->
        PlaylistCollectSheet(
            songId = songId,
            collectState = collectState,
            onDismiss = { collectSongId = null },
            onSaveCollection = { id, items ->
                scope.launch {
                    songCollectDelegate.save(
                        songId = id,
                        items = items,
                        likedSongIds = likedSongIds,
                        onToast = { ToastManager.showToast(it) },
                        onLikedChanged = { songLikeRepository.syncLikedSongIds(it) },
                        silent = true
                    )
                }
            },
            onSaveNewCollection = { name, id ->
                scope.launch {
                    songCollectDelegate.createAndAdd(name, id, likedSongIds) { ToastManager.showToast(it) }
                }
            }
        )
    }

    activeMoreTrack?.let { track ->
        PlaylistSongOptionsSheet(
            track = track,
            isLiked = track.id in likedSongIds,
            isLoggedIn = true,
            onDismiss = { activeMoreTrack = null },
            onAddToPlayNext = {
                playerManager.addToPlayNext(listOf(it.toQueueItem()))
                ToastManager.showToast(AppI18n.current.home.toastAddedToPlayNext)
            },
            onToggleLike = { songId, like ->
                scope.launch {
                    val homeStrings = AppI18n.current.home
                    songLikeRepository.likeSong(songId, like).first()
                        .onFailure { ToastManager.showToast(homeStrings.dailyActionFailed) }
                }
            },
            onCollectClick = { songId ->
                collectSongId = songId
                scope.launch { songCollectDelegate.prepare(songId, likedSongIds) { ToastManager.showToast(it) } }
            },
            onArtistClick = onArtistClick,
            onAlbumClick = onAlbumClick,
            onRequireLogin = {},
            onReduceRecommend = if (!isHistoryMode) {
                { viewModel.dislike(it.id) }
            } else {
                null
            },
            onShareClick = { shareTarget = it }
        )
    }

    shareTarget?.let { targetTrack ->
        TrackShareCardSheet(
            track = targetTrack,
            isNetease = true,
            onDismiss = { shareTarget = null },
            onNavigateToPrivateChat = onNavigateToPrivateChat
        )
    }

    if (artistPickerEntries.isNotEmpty()) {
        ArtistPickerSheet(
            artists = artistPickerEntries,
            onArtistClick = onArtistClick,
            onDismiss = { artistPickerEntries = emptyList() }
        )
    }
}

@Composable
private fun DailyRecommendHeader(
    ready: DailyRecommendUiState.Ready,
    coverUrls: List<String>,
    activeSourceState: DailyRecommendSourceState,
    onBack: () -> Unit,
    onOpenMore: () -> Unit,
    onSelectSource: (Int) -> Unit,
    onCloseHistory: () -> Unit
) {
    val pagerState = rememberPagerState(
        initialPage = ready.selectedSourceIndex.coerceIn(0, ready.sources.lastIndex.coerceAtLeast(0)),
        pageCount = { ready.sources.size }
    )
    val scope = rememberCoroutineScope()
    val h = S.home
    val common = S.common
    val isHistory = ready.historyState.isActive
    val displayedCovers = rememberPreloadedHeaderCovers(coverUrls)

    LaunchedEffect(pagerState.settledPage, isHistory) {
        if (!isHistory && pagerState.settledPage != ready.selectedSourceIndex) {
            onSelectSource(pagerState.settledPage)
        }
    }

    LaunchedEffect(ready.selectedSourceIndex) {
        if (ready.selectedSourceIndex in ready.sources.indices &&
            pagerState.currentPage != ready.selectedSourceIndex
        ) {
            pagerState.animateScrollToPage(ready.selectedSourceIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(308.dp)
    ) {
        Crossfade(
            targetState = displayedCovers,
            animationSpec = tween(HEADER_COVER_CROSSFADE_MS),
            modifier = Modifier.fillMaxSize(),
            label = "header_backdrop"
        ) { urls ->
            HeaderBlurredBackdrop(coverUrls = urls)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MelodiaSpacing.sm, vertical = MelodiaSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MelodiaIconButton(onClick = onBack) {
                    Icon(
                        imageVector = MelodiaIcons.ArrowBack,
                        contentDescription = common.back,
                        tint = HeaderForeground
                    )
                }
                MelodiaIconButton(onClick = onOpenMore) {
                    Icon(
                        imageVector = MelodiaIcons.MoreVert,
                        contentDescription = h.dailyMoreDesc,
                        tint = HeaderForeground
                    )
                }
            }

            if (isHistory) {
                val activeDate = ready.historyState.activeDate.orEmpty()
                val songsCount = (activeSourceState as? DailyRecommendSourceState.Success)?.songs?.size
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = MelodiaSpacing.lg),
                    contentAlignment = Alignment.CenterStart
                ) {
                    HeaderSlideContent(
                        badgeText = h.dailyHistoryBadge,
                        title = activeDate,
                        subtitle = if (songsCount != null) h.dailyHistorySubtitle(songsCount) else h.dailyHistoryLoading,
                        coverUrls = displayedCovers.takeIf { it == coverUrls }.orEmpty()
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MelodiaSpacing.lg, vertical = MelodiaSpacing.md),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier
                            .height(30.dp)
                            .pressable(MelodiaPress.Pill, onClick = onCloseHistory)
                            .clip(RoundedCornerShape(PillRadius))
                            .background(HeaderGlass)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = MelodiaIcons.ChevronLeft,
                            contentDescription = null,
                            tint = HeaderForeground,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(h.dailyBackToToday, color = HeaderForeground, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isHistory,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { pageIdx ->
                    val source = ready.sources.getOrNull(pageIdx)
                    val pageState = source?.let { ready.sourceStates[it.id] } ?: DailyRecommendSourceState.Idle
                    val pageCovers = (pageState as? DailyRecommendSourceState.Success)?.coverUrls.orEmpty()
                    val songCount = (pageState as? DailyRecommendSourceState.Success)?.songs?.size

                    val (badge, title, subtitle) = remember(source, songCount, pageState, h) {
                        buildHeaderTexts(source, songCount, pageState, h)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = MelodiaSpacing.lg),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        // 当前页小封面等预加载完成再出现
                        val pageThumbs = when {
                            pageIdx != ready.selectedSourceIndex -> pageCovers
                            pageCovers.isNotEmpty() && pageCovers == displayedCovers -> pageCovers
                            else -> emptyList()
                        }
                        HeaderSlideContent(
                            badgeText = badge,
                            title = title,
                            subtitle = subtitle,
                            coverUrls = pageThumbs
                        )
                    }
                }

                val currentIdx = pagerState.currentPage
                val prevSource = ready.sources.getOrNull(currentIdx - 1)
                val nextSource = ready.sources.getOrNull(currentIdx + 1)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (prevSource != null) {
                            Text(
                                text = "‹ ${prevSource.localizedLabel(h)}",
                                color = HeaderSubtle,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(PillRadius))
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(currentIdx - 1) }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(ready.sources.size) { idx ->
                            val selected = idx == currentIdx
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 6.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) HeaderForeground else HeaderForeground.copy(alpha = 0.35f))
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        if (nextSource != null) {
                            Text(
                                text = "${nextSource.localizedLabel(h)} ›",
                                color = HeaderSubtle,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(PillRadius))
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(currentIdx + 1) }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val HEADER_COVER_CROSSFADE_MS = 450
private const val HEADER_TEXT_IN_MS = 220
private const val HEADER_TEXT_OUT_MS = 100
// 连续切换只预加载最后停留的一组
private const val HEADER_COVER_SETTLE_MS = 120L
private const val HEADER_COVER_PRELOAD_TIMEOUT_MS = 2_500L
private const val BACKDROP_COVER_PX = 200
private const val MINI_COVER_PX = 120

private fun headerTextTransform(): ContentTransform =
    ContentTransform(
        targetContentEnter = fadeIn(tween(HEADER_TEXT_IN_MS, delayMillis = HEADER_TEXT_OUT_MS)),
        initialContentExit = fadeOut(tween(HEADER_TEXT_OUT_MS)),
        sizeTransform = SizeTransform(clip = false)
    )

private fun neteaseSizedCover(url: String, px: Int): String =
    if ('?' !in url && ("126.net" in url || "163.com" in url)) "$url?param=${px}y$px" else url

// 新封面预加载完再替换，加载中保留上一组
@Composable
private fun rememberPreloadedHeaderCovers(target: List<String>): List<String> {
    val context = LocalPlatformContext.current
    var displayed by remember { mutableStateOf(target) }
    LaunchedEffect(target) {
        if (target.isEmpty() || target == displayed) return@LaunchedEffect
        delay(HEADER_COVER_SETTLE_MS)
        withTimeoutOrNull(HEADER_COVER_PRELOAD_TIMEOUT_MS) {
            val loader = SingletonImageLoader.get(context)
            val models = target.take(4).flatMap { url ->
                listOf(neteaseSizedCover(url, BACKDROP_COVER_PX), neteaseSizedCover(url, MINI_COVER_PX))
            }.distinct()
            coroutineScope {
                models.forEach { model ->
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
private fun HeaderBlurredBackdrop(coverUrls: List<String>) {
    Box(modifier = Modifier.fillMaxSize()) {
        val covers = remember(coverUrls) {
            if (coverUrls.isEmpty()) emptyList()
            else List(4) { idx -> coverUrls[idx % coverUrls.size] }
        }

        if (covers.isNotEmpty()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(26.dp)
                ) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        BackdropTile(covers[0], Modifier.weight(1f).fillMaxHeight())
                        BackdropTile(covers[1], Modifier.weight(1f).fillMaxHeight())
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        BackdropTile(covers[2], Modifier.weight(1f).fillMaxHeight())
                        BackdropTile(covers[3], Modifier.weight(1f).fillMaxHeight())
                    }
                }
            } else {
                // API < 31 不支持 blur，退化为首封面
                BackdropTile(covers[0], Modifier.fillMaxSize())
            }
            Box(modifier = Modifier.fillMaxSize().background(HeaderBlurDim))
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                MelodiaColors.PageFill
                            )
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to HeaderScrimTop,
                            0.55f to Color.Transparent,
                            1.0f to MelodiaColors.PageFill
                        )
                    )
                )
        )
    }
}

@Composable
private fun BackdropTile(url: String, modifier: Modifier) {
    val model = remember(url) { neteaseSizedCover(url, BACKDROP_COVER_PX) }
    SubcomposeAsyncImage(
        model = model,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

@Composable
private fun HeaderSlideContent(
    badgeText: String,
    title: String,
    subtitle: String,
    coverUrls: List<String>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = MelodiaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 先淡出再淡入，避免新旧文字重叠
            AnimatedContent(
                targetState = badgeText to title,
                transitionSpec = { headerTextTransform() },
                contentAlignment = Alignment.CenterStart,
                label = "header_title_fade"
            ) { (badge, titleText) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(PillRadius))
                            .background(HeaderGlass)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badge,
                            color = HeaderForeground,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = titleText,
                        color = HeaderForeground,
                        fontSize = 26.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            AnimatedContent(
                targetState = subtitle,
                transitionSpec = { headerTextTransform() },
                contentAlignment = Alignment.CenterStart,
                label = "header_subtitle_fade"
            ) { text ->
                Text(
                    text = text,
                    color = HeaderSubtle,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Crossfade(
            targetState = coverUrls,
            animationSpec = tween(HEADER_COVER_CROSSFADE_MS),
            label = "header_mini_covers"
        ) { urls ->
            if (urls.isNotEmpty()) StackedMiniCovers(coverUrls = urls)
        }
    }
}

@Composable
private fun StackedMiniCovers(coverUrls: List<String>) {
    val displayUrls = remember(coverUrls) { coverUrls.take(4).reversed() }
    Box(
        modifier = Modifier
            .width(86.dp)
            .height(64.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        displayUrls.forEachIndexed { index, url ->
            val offsetX = -(displayUrls.lastIndex - index) * 10
            val model = remember(url) { neteaseSizedCover(url, MINI_COVER_PX) }
            SubcomposeAsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .offset(x = offsetX.dp)
                    .size(54.dp)
                    .clip(RoundedCornerShape(RadiusCompact))
                    .border(1.dp, HeaderForeground.copy(alpha = 0.45f), RoundedCornerShape(RadiusCompact))
            )
        }
    }
}

@Composable
private fun DailyRecommendActionBar(
    canPlay: Boolean,
    isHistoryActive: Boolean,
    isStyleActive: Boolean,
    searchExpanded: Boolean,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onToggleSearch: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenStyle: () -> Unit
) {
    val h = S.home
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(PillRadius))
                    .background(
                        if (canPlay) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    )
                    .pressable(MelodiaPress.Pill, enabled = canPlay, onClick = onPlayAll)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = MelodiaIcons.Play,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = h.dailyPlayButton,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .pressable(MelodiaPress.Icon, enabled = canPlay, onClick = onShuffle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MelodiaIcons.Shuffle,
                    contentDescription = h.dailyShufflePlayDesc,
                    tint = if (canPlay) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (searchExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant)
                    .pressable(MelodiaPress.Icon, onClick = onToggleSearch),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MelodiaIcons.Search,
                    contentDescription = h.dailySearchListDesc,
                    tint = if (searchExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Row(
            horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActionPillChip(
                label = h.dailyActionHistory,
                showDot = isHistoryActive,
                onClick = onOpenHistory
            )
            ActionPillChip(
                label = h.dailyActionStyle,
                showDot = isStyleActive,
                onClick = onOpenStyle
            )
        }
    }
}

@Composable
private fun ActionPillChip(
    label: String,
    showDot: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(PillRadius))
            .background(MelodiaColors.Overlay.copy(alpha = 0.1f))
            .pressable(MelodiaPress.Pill, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Text(
            text = label,
            color = MelodiaColors.PillContent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun DailyRecommendReasonInline(
    label: String,
    isStyleFallback: Boolean
) {
    val isExpanded = LocalMelodiaWindowSizeClass.current == MelodiaWindowSizeClass.Expanded
    val fontSize = if (isExpanded) 13.sp else 12.sp
    val maxWidth = if (isExpanded) 160.dp else 96.dp
    val tone = remember(label, isStyleFallback) {
        resolveDailyRecommendReasonTone(label, isStyleFallback)
    }
    val textColor = when (tone) {
        DailyRecommendReasonTone.ACCENT -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
        DailyRecommendReasonTone.MUTED -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    }

    Text(
        text = " · ",
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        fontSize = fontSize,
        maxLines = 1,
        softWrap = false
    )
    Text(
        text = label,
        color = textColor,
        fontSize = fontSize,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = maxWidth)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyRecommendHeaderMoreSheet(
    hasSongs: Boolean,
    onAddAllToQueue: () -> Unit,
    onPlayAllNext: () -> Unit,
    onEnterSelection: () -> Unit,
    onDismiss: () -> Unit
) {
    val h = S.home
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MelodiaColors.Background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        val nestedScrollConnection = rememberSheetUpwardLock(sheetState)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = MelodiaSpacing.md)
        ) {
            if (hasSongs) {
                SheetActionRow(
                    icon = MelodiaIcons.PlaylistAdd,
                    label = h.dailyAddAllToPlaylist,
                    onClick = onAddAllToQueue
                )
                SheetActionRow(
                    icon = MelodiaIcons.Queue,
                    label = h.playNext,
                    onClick = onPlayAllNext
                )
                SheetActionRow(
                    icon = MelodiaIcons.Checklist,
                    label = h.dailyMultiSelect,
                    onClick = onEnterSelection
                )
            } else {
                Text(
                    text = h.dailyNoAvailableActions,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DailyRecommendStyleSheet(
    ready: DailyRecommendUiState.Ready,
    onSearchQueryChange: (String) -> Unit,
    onSelectExistingSource: (Int) -> Unit,
    onPickStyle: (Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val h = S.home
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val recentStyleSources = remember(ready.sources) {
        ready.sources.mapIndexedNotNull { idx, src ->
            if (src is DailyRecommendSource.MyStyle || src is DailyRecommendSource.RecentStyle) {
                idx to src
            } else {
                null
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MelodiaColors.Background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        val nestedScrollConnection = rememberSheetUpwardLock(sheetState)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = h.dailySelectStyleTitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.xs)
            )
            PlaceholderTextField(
                value = ready.styleSearchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = h.dailyStyleSearchPlaceholder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.xs)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .nestedScroll(nestedScrollConnection),
                contentPadding = PaddingValues(bottom = MelodiaSpacing.lg)
            ) {
                if (recentStyleSources.isNotEmpty() && ready.styleSearchQuery.isBlank()) {
                    item(key = "recent_styles") {
                        Text(
                            text = h.dailyStyleRecentlyUsed,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = MelodiaSpacing.md),
                            horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)
                        ) {
                            itemsIndexed(recentStyleSources, key = { _, pair -> pair.second.id }) { idx, (sourceIdx, source) ->
                                val palette = RecentStyleCardPalettes[idx % RecentStyleCardPalettes.size]
                                val isCurrent = !ready.historyState.isActive && ready.selectedSourceIndex == sourceIdx
                                val subText = when (source) {
                                    is DailyRecommendSource.MyStyle -> source.tagNames.joinToString(" · ").ifBlank { h.dailyStyleCurrentCombo }
                                    is DailyRecommendSource.RecentStyle -> source.categoryName.ifBlank { h.dailyStyleLabel }
                                    DailyRecommendSource.Today -> ""
                                }
                                Column(
                                    modifier = Modifier
                                        .width(124.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.linearGradient(listOf(palette.first, palette.second)))
                                        .then(
                                            if (isCurrent) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                                            else Modifier
                                        )
                                        .pressable(MelodiaPress.Card) { onSelectExistingSource(sourceIdx) }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = source.localizedLabel(h),
                                        color = HeaderForeground,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = subText,
                                        color = HeaderSubtle,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                items(ready.filteredStyleCatalog, key = { it.categoryId }) { category ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm)
                    ) {
                        Text(
                            text = category.categoryName,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = MelodiaSpacing.xs)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)
                        ) {
                            category.tags.forEach { tag ->
                                val isSelected = !ready.historyState.isActive &&
                                    (ready.currentSource as? DailyRecommendSource.RecentStyle)?.let {
                                        it.categoryId == category.categoryId && it.tagId == tag.tagId
                                    } == true
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(PillRadius))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .pressable(MelodiaPress.Pill) {
                                            onPickStyle(category.categoryId, tag.tagId)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = tag.tagName,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyRecommendHistorySheet(
    historyState: DailyRecommendHistoryState,
    onSelectDate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableSet = remember(historyState.availableDates) { historyState.availableDates.toSet() }
    val parsedDates = remember(historyState.availableDates) {
        historyState.availableDates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    val months = remember(parsedDates) {
        parsedDates.map { YearMonth.from(it) }.distinct().sorted().ifEmpty { listOf(YearMonth.now()) }
    }
    var monthIndex by remember(months) { mutableStateOf(months.lastIndex) }
    val currentMonth = months[monthIndex.coerceIn(0, months.lastIndex)]
    val h = S.home

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MelodiaColors.Background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        val nestedScrollConnection = rememberSheetUpwardLock(sheetState)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = h.dailyCalendarMonthTitle(currentMonth.year, currentMonth.monthValue),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.xs)) {
                    MelodiaIconButton(
                        onClick = { if (monthIndex > 0) monthIndex-- },
                        enabled = monthIndex > 0
                    ) {
                        Icon(
                            imageVector = MelodiaIcons.ChevronLeft,
                            contentDescription = h.dailyCalendarPrevMonthDesc,
                            tint = if (monthIndex > 0) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }
                    MelodiaIconButton(
                        onClick = { if (monthIndex < months.lastIndex) monthIndex++ },
                        enabled = monthIndex < months.lastIndex
                    ) {
                        Icon(
                            imageVector = MelodiaIcons.ChevronRight,
                            contentDescription = h.dailyCalendarNextMonthDesc,
                            tint = if (monthIndex < months.lastIndex) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }
                }
            }

            if (historyState.availableDates.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(icon = MelodiaIcons.MusicNote, title = h.dailyHistoryEmpty)
                }
            } else {
                Spacer(Modifier.height(MelodiaSpacing.sm))
                Row(modifier = Modifier.fillMaxWidth()) {
                    h.dailyCalendarWeekHeaders.forEach { dayName ->
                        Text(
                            text = dayName,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(MelodiaSpacing.xs))

                val firstDay = currentMonth.atDay(1)
                val leadingEmpty = firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value
                val totalDays = currentMonth.lengthOfMonth()
                val totalCells = ((leadingEmpty + totalDays + 6) / 7) * 7

                for (rowStart in 0 until totalCells step 7) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = rowStart + col
                            val dayNum = cellIndex - leadingEmpty + 1
                            if (dayNum in 1..totalDays) {
                                val dateStr = currentMonth.atDay(dayNum).toString()
                                val isAvailable = dateStr in availableSet
                                val isSelected = historyState.activeDate == dateStr
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                isAvailable -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (isAvailable) Modifier.pressable(MelodiaPress.Icon) { onSelectDate(dateStr) }
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isAvailable -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = if (isAvailable || isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(MelodiaSpacing.md))
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(MelodiaPress.Row, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp
        )
    }
}

// 防止全展开状态下继续上滑触发底栏物理回弹抽搐
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberSheetUpwardLock(sheetState: SheetState): NestedScrollConnection {
    return remember(sheetState) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                return if (available.y < 0f && sheetState.targetValue == SheetValue.Expanded) {
                    available
                } else {
                    Offset.Zero
                }
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                return if (available.y < 0f && sheetState.targetValue == SheetValue.Expanded) {
                    available
                } else {
                    Velocity.Zero
                }
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                return if (available.y < 0f && sheetState.targetValue == SheetValue.Expanded) {
                    available
                } else {
                    Velocity.Zero
                }
            }
        }
    }
}

private fun DailyRecommendSource.localizedLabel(h: HomeStrings): String = when (this) {
    DailyRecommendSource.Today -> h.dailyTodayLabel
    is DailyRecommendSource.MyStyle -> h.dailyMyStyleLabel
    is DailyRecommendSource.RecentStyle -> name
}

private fun buildHeaderTexts(
    source: DailyRecommendSource?,
    songCount: Int?,
    pageState: DailyRecommendSourceState,
    h: HomeStrings
): Triple<String, String, String> {
    val countPrefix = if (songCount != null) h.dailySongCountPrefix(songCount) else ""
    return when (source) {
        DailyRecommendSource.Today -> {
            val today = LocalDate.now()
            val weekday = h.weekdayShort(today.dayOfWeek.value)
            val desc = when (pageState) {
                is DailyRecommendSourceState.Success -> h.dailyTodayDesc(countPrefix)
                DailyRecommendSourceState.Idle, DailyRecommendSourceState.Loading -> h.dailyLoadingToday
                is DailyRecommendSourceState.Error -> h.dailyLoadFailed
            }
            Triple(h.dailyTodayBadge(today.monthValue, today.dayOfMonth, weekday), h.dailyTodayLabel, desc)
        }
        is DailyRecommendSource.MyStyle -> {
            val catBadge = if (
                source.categoryName.isNotBlank() &&
                source.categoryName != "我的风格" &&
                source.categoryName != h.dailyMyStyleLabel
            ) {
                h.dailyStyleCategoryBadge(source.categoryName)
            } else {
                h.dailyStyleLabel
            }
            val tagSummary = source.tagNames.takeIf { it.isNotEmpty() }?.joinToString(" · ") ?: h.dailyMyStyleDefaultSummary
            val desc = when (pageState) {
                is DailyRecommendSourceState.Success -> "${countPrefix}$tagSummary"
                DailyRecommendSourceState.Idle, DailyRecommendSourceState.Loading -> h.dailySwitchingStyleLoading
                is DailyRecommendSourceState.Error -> h.dailyLoadFailed
            }
            Triple(catBadge, h.dailyMyStyleLabel, desc)
        }
        is DailyRecommendSource.RecentStyle -> {
            val catBadge = if (source.categoryName.isNotBlank()) h.dailyStyleCategoryBadge(source.categoryName) else h.dailyStyleLabel
            val desc = when (pageState) {
                is DailyRecommendSourceState.Success -> h.dailyRecentStyleDesc(countPrefix, source.name)
                DailyRecommendSourceState.Idle, DailyRecommendSourceState.Loading -> h.dailySwitchingStyleLoading
                is DailyRecommendSourceState.Error -> h.dailyLoadFailed
            }
            Triple(catBadge, source.name, desc)
        }
        null -> Triple(h.dailyRecommendTitle, h.dailyTodayLabel, "")
    }
}

private fun handleArtistNavigation(
    track: Track,
    onArtistClick: (Long) -> Unit,
    onPickMultiple: (List<ArtistPickerEntry>) -> Unit
) {
    val valid = track.ar.filter { it.id > 0L }.distinctBy { it.id }
    when (valid.size) {
        0 -> Unit
        1 -> onArtistClick(valid.first().id)
        else -> onPickMultiple(
            valid.map { artist ->
                ArtistPickerEntry(
                    id = artist.id,
                    name = artist.name,
                    avatarUrl = artist.picUrl.ifBlank { artist.img1v1Url }.takeIf { it.isNotBlank() }
                )
            }
        )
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

private fun DailySong.toQueueItem(): QueueItem = QueueItem(
    songId = id,
    title = name,
    artist = ar.joinToString("/") { it.name },
    coverUrl = al.picUrl
)

private fun Track.toQueueItem(): QueueItem = QueueItem(
    songId = id,
    title = name,
    artist = ar.joinToString("/") { it.name },
    coverUrl = al.picUrl
)
