package com.lin0721.linmusic.feature.playlist.ui

import com.lin0721.linmusic.core.plugin.isPluginCollectionId
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.share.SongShareLink
import com.lin0721.linmusic.core.ui.back.MelodiaDismissBackHandler
import com.lin0721.linmusic.core.ui.back.backDismissPreview
import com.lin0721.linmusic.core.ui.back.rememberBackDismissState
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.LoginBottomSheet
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.ArtistPickerEntry
import com.lin0721.linmusic.core.ui.components.ArtistPickerSheet
import com.lin0721.linmusic.core.ui.components.WebViewLoginScreen
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.ScreenSlideDurationMs
import com.lin0721.linmusic.core.comment.ui.CommentFullScreen
import com.lin0721.linmusic.core.comment.domain.CommentFloorState
import com.lin0721.linmusic.core.comment.ui.CommentFloorScreen
import com.lin0721.linmusic.core.comment.ui.CommentsState
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.model.CommentItem
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.LikedHeartCoverOverlay
import com.lin0721.linmusic.core.ui.components.toSizedCoverUrl
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.LocalGlobalOverlayOpen
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.librarystore.LibraryListStore
import com.lin0721.linmusic.core.librarystore.Snapshot
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.model.isLikedSongsPlaylist
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.ui.components.DraggableSongRow
import com.lin0721.linmusic.core.ui.components.SelectionAction
import com.lin0721.linmusic.core.ui.components.SongRowData
import com.lin0721.linmusic.core.ui.components.TrackSelectionUi
import com.lin0721.linmusic.core.ui.theme.melodiaStatusBarTopPadding
import com.lin0721.linmusic.core.ui.theme.uiTween
import java.util.Collections
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.CheckCircleFilled
import com.lin0721.linmusic.core.ui.icons.Favorite
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.AddCircle
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.ui.icons.Edit
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Share

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    playlistId: Long,
    isAlbum: Boolean = false,
    viewModel: PlaylistViewModel = koinViewModel(),
    onBack: () -> Unit,
    onArtistClick: (Long) -> Unit,
    onAlbumClick: (Long) -> Unit,
    onNavigateToProfile: (Long) -> Unit = {},
    onNavigateToPrivateChat: (Long) -> Unit = {},
    entityId: String? = null,
    onArtistEntityClick: ((String) -> Unit)? = null,
    onAlbumEntityClick: ((String) -> Unit)? = null
) {
    val motion = LocalUiMotion.current
    val settingsPreferences = koinInject<com.lin0721.linmusic.core.preferences.SettingsPreferences>()
    val showTrackIndex by settingsPreferences.playlistTrackIndexEnabled.collectAsStateWithLifecycle(false)
    val uiState      by viewModel.uiState.collectAsStateWithLifecycle()
    val currentTrack by viewModel.playerManager.nowPlaying.collectAsStateWithLifecycle()
    val isPlaying by viewModel.playerManager.playWhenReady.collectAsStateWithLifecycle()
    val playMode by viewModel.playerManager.playMode.collectAsStateWithLifecycle()
    val playContext by viewModel.playerManager.playContext.collectAsStateWithLifecycle()
    val likedSongIds by viewModel.likedSongIds.collectAsStateWithLifecycle()
    val unplayableIds by viewModel.unplayableIds.collectAsStateWithLifecycle()
    val externalTracks by viewModel.externalTracks.collectAsStateWithLifecycle()
    val unifiedTracks by viewModel.unifiedTracks.collectAsStateWithLifecycle()
    val externalPlatforms = remember(externalTracks, unifiedTracks, uiState) {
        val currentPlatform = (uiState as? PlaylistUiState.Success)?.platform ?: com.lin0721.linmusic.core.source.MusicPlatform.NETEASE
        val map = LinkedHashMap<Long, com.lin0721.linmusic.core.source.MusicPlatform>()
        unifiedTracks.forEach { (id, u) -> if (u.platform != currentPlatform) map[id] = u.platform }
        externalTracks.forEach { (id, ext) -> map[id] = ext.platform }
        map
    }
    val collectState by viewModel.collectState.collectAsStateWithLifecycle()
    val userProfile  by viewModel.userProfile.collectAsStateWithLifecycle()
    val kugouAccount by viewModel.kugouAccount.collectAsStateWithLifecycle()
    val isKugouEnabled by viewModel.isKugouEnabled.collectAsStateWithLifecycle()
    val activeKugou = kugouAccount?.takeIf { isKugouEnabled }
    val libraryListStore = getKoin().getOrNull<LibraryListStore>()
    val kugouPlaylistsSnapshot by remember(libraryListStore, activeKugou?.accountId) {
        val acc = activeKugou?.accountId
        if (libraryListStore != null && acc != null) {
            libraryListStore.observeUserPlaylists(acc)
        } else {
            MutableStateFlow(Snapshot<List<UnifiedUserPlaylist>>())
        }
    }.collectAsStateWithLifecycle()
    val hasCloudAccount = userProfile != null || activeKugou != null
    val availableCreatePlatforms = remember(userProfile, activeKugou) {
        buildList {
            if (userProfile != null) add(com.lin0721.linmusic.core.source.MusicPlatform.NETEASE)
            if (activeKugou != null) add(com.lin0721.linmusic.core.source.MusicPlatform.KUGOU)
        }
    }
    val availableAddMusicSources by viewModel.availableAddMusicSources.collectAsStateWithLifecycle()
    val addMusicSource by viewModel.addMusicSource.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val historyRecommendState by viewModel.historyRecommendState.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val addMusicSearchQuery by viewModel.addMusicSearchQuery.collectAsStateWithLifecycle()
    val addMusicSearchState by viewModel.addMusicSearchState.collectAsStateWithLifecycle()
    val isSavingInfo by viewModel.isSavingInfo.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    fun sharePlaylistOrAlbum(name: String, id: Long) {
        val resourceLabel = if (isAlbum) "专辑" else "歌单"
        val urlPath = if (isAlbum) "album" else "playlist"
        val shareText = "$name https://music.163.com/$urlPath?id=$id"
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(android.content.Intent.createChooser(intent, "分享$resourceLabel"))
    }
    // 裁剪结果只暂存本地 uri 做预览，等用户点「保存」才读字节上传，
    // 与名称/简介保持同一套提交时机
    var pendingCoverUri by remember { mutableStateOf<Uri?>(null) }
    val coverCropLauncher = rememberLauncherForActivityResult(CropImageContract()) { result ->
        if (!result.isSuccessful) {
            result.error?.message?.let { com.lin0721.linmusic.core.ui.components.ToastManager.showToast(it) }
            return@rememberLauncherForActivityResult
        }
        pendingCoverUri = result.uriContent
    }
    val launchCoverCropper = {
        coverCropLauncher.launch(
            CropImageContractOptions(
                uri = null,
                cropImageOptions = CropImageOptions(
                    imageSourceIncludeCamera = false,
                    imageSourceIncludeGallery = true,
                    cropShape = CropImageView.CropShape.RECTANGLE,
                    fixAspectRatio = true,
                    aspectRatioX = 1,
                    aspectRatioY = 1,
                    outputCompressFormat = android.graphics.Bitmap.CompressFormat.JPEG,
                    outputCompressQuality = 90,
                    outputRequestWidth = 1024,
                    outputRequestHeight = 1024,
                    outputRequestSizeOptions = CropImageView.RequestSizeOptions.RESIZE_INSIDE,
                    // 默认工具栏是浅色主题、图标色跟未设置的深色背景撞色，看起来像没有确认按钮，这里强制统一成深色+白图标
                    activityBackgroundColor = android.graphics.Color.BLACK,
                    toolbarColor = android.graphics.Color.BLACK,
                    toolbarTintColor = android.graphics.Color.WHITE,
                    toolbarTitleColor = android.graphics.Color.WHITE,
                    toolbarBackButtonColor = android.graphics.Color.WHITE,
                    activityMenuIconColor = android.graphics.Color.WHITE
                )
            )
        )
    }

    var showLoginSheet by remember { mutableStateOf(false) }
    var showWebViewLogin by remember { mutableStateOf(false) }
    var showCommentsSheet by remember { mutableStateOf(false) }
    var showCommentFloor by remember { mutableStateOf(false) }
    val composerState by viewModel.composerState.collectAsStateWithLifecycle()
    val floorState by viewModel.floorState.collectAsStateWithLifecycle()
    var showMoreMenuSheet by remember { mutableStateOf(false) }
    var artistPickerEntries by remember { mutableStateOf<List<ArtistPickerEntry>>(emptyList()) }
    var showImportTargetSheet by remember { mutableStateOf(false) }
    var showEditInfoDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showAddMusicSheet by remember { mutableStateOf(false) }
    var showDownloadQualitySheet by remember { mutableStateOf(false) }
    var pendingDownloadTrack by remember { mutableStateOf<Track?>(null) }
    var showBatchTargetSheet by remember { mutableStateOf(false) }
    var showBatchDownloadSheet by remember { mutableStateOf(false) }
    var showBatchRemoveConfirm by remember { mutableStateOf(false) }
    var isReorderMode by remember { mutableStateOf(false) }
    var isSavingOrder by remember { mutableStateOf(false) }
    var showDiscardConfirmDialog by remember { mutableStateOf(false) }
    val reorderedTracks = remember { mutableStateListOf<Track>() }
    var selectedHistoryDate by remember { mutableStateOf("今天") }

    // reorderedTracks 是引用不变的 SnapshotStateList，remember(keys) 感知不到其内容变化，必须用 derivedStateOf 才能正确响应拖拽
    val isOrderChanged by remember {
        derivedStateOf {
            val s = uiState as? PlaylistUiState.Success
            val current = s?.playlist?.tracks.orEmpty().filter { track ->
                if (s?.platform == com.lin0721.linmusic.core.source.MusicPlatform.KUGOU) {
                    unifiedTracks[track.id]?.platform == com.lin0721.linmusic.core.source.MusicPlatform.KUGOU
                } else {
                    track.id > 0L
                }
            }
            reorderedTracks.isNotEmpty() && reorderedTracks != current
        }
    }

    // 全局浮层开着时让位，避免抢先吞掉本该用来关浮层的返回事件
    val isGlobalOverlayOpen = LocalGlobalOverlayOpen.current

    BackHandler(enabled = isReorderMode && !isGlobalOverlayOpen) {
        if (!isSavingOrder) {
            if (isOrderChanged) {
                showDiscardConfirmDialog = true
            } else {
                isReorderMode = false
            }
        }
    }

    val commentsDismissState = rememberBackDismissState()
    MelodiaDismissBackHandler(
        enabled = showCommentsSheet && !isGlobalOverlayOpen,
        state = commentsDismissState
    ) {
        showCommentsSheet = false
    }

    val commentFloorDismissState = rememberBackDismissState()
    MelodiaDismissBackHandler(
        enabled = showCommentFloor && !isGlobalOverlayOpen,
        state = commentFloorDismissState
    ) {
        showCommentFloor = false
    }

    LaunchedEffect(historyRecommendState.selectedDate) {
        selectedHistoryDate = historyRecommendState.selectedDate ?: "今天"
    }

    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collect { com.lin0721.linmusic.core.ui.components.ToastManager.showToast(it) }
    }
    LaunchedEffect(playlistId, isAlbum, entityId) {
        if (entityId != null) {
            viewModel.loadEntityIfNeeded(entityId, isAlbum)
        } else {
            viewModel.loadPlaylistIfNeeded(playlistId, isAlbum)
            if (playlistId == -1L) {
                viewModel.loadHistoryDates()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MelodiaColors.PageFill)) {
        when (val state = uiState) {
            is PlaylistUiState.Loading ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            is PlaylistUiState.Error ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("加载失败", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(MelodiaSpacing.sm))
                        Text(state.message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Spacer(Modifier.height(MelodiaSpacing.md))
                        MelodiaButton(onClick = {
                            if (entityId != null) viewModel.loadEntity(entityId, isAlbum)
                            else viewModel.loadPlaylist(playlistId, isAlbum)
                        },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                            Text("重试", color = MaterialTheme.colorScheme.onPrimary)
                        }
                        MelodiaTextButton(onClick = onBack) { Text("返回", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            is PlaylistUiState.Success -> {
                val isStale = if (entityId != null) {
                    state.entityId != entityId
                } else {
                    state.playlist.id != playlistId && !isAlbum
                }
                if (isStale) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                val isKugou = state.platform == com.lin0721.linmusic.core.source.MusicPlatform.KUGOU
                val profile = userProfile
                val isLikedSongsPlaylistView = if (isKugou) {
                    isKugouLikedSongsPlaylist(
                        state = state,
                        isAlbum = isAlbum,
                        activeKugou = activeKugou,
                        kugouPlaylists = kugouPlaylistsSnapshot.data
                    )
                } else {
                    profile != null && isLikedSongsPlaylist(state.playlist.name, state.playlist.id, profile.uid)
                }
                val isOwnedPlaylist = if (isKugou) {
                    !state.isReadOnlyKugou && !isAlbum && activeKugou != null &&
                        (state.creatorEntityId == activeKugou.accountId.canonical || state.playlist.creator?.userId == activeKugou.uid) &&
                        !isLikedSongsPlaylistView
                } else {
                    profile != null &&
                        !isAlbum &&
                        state.playlist.id > 0L &&
                        state.playlist.creator?.userId == profile.uid &&
                        !isLikedSongsPlaylistView
                }
                val canSubscribe = !state.isReadOnlyKugou && !isOwnedPlaylist && !isLikedSongsPlaylistView && (
                    if (isKugou) !isAlbum else state.playlist.id > 0L && !isPluginCollectionId(state.playlist.id)
                )
                val canComment = !state.isReadOnlyKugou && (isKugou || (state.playlist.id > 0L && !isPluginCollectionId(state.playlist.id)))
                val canShare = !isKugou && !state.isReadOnlyKugou && state.playlist.id > 0L && !isPluginCollectionId(state.playlist.id)
                val isShuffleActive = playMode == PlayMode.SHUFFLE
                // 当前播放队列的来源是否就是这个歌单（playContext 存的是歌单名）
                val isThisPlaylistContext = playContext == state.playlist.name
                val isCurrentlyPlayingThis = isThisPlaylistContext && isPlaying

                // 进入/退出重排模式复用 MelodiaNavHost 的整屏切换动效（滑入+淡入/滑出+淡出），
                // 不改动内部结构：分支条件从外层 isReorderMode 换成 lambda 参数 reordering，
                // 避免过渡途中退场那份内容跟着外层状态提前跳变
                AnimatedContent(
                    targetState = isReorderMode,
                    transitionSpec = {
                        val forward = targetState
                        val offsetY = 40
                        if (forward) {
                            (fadeIn(motion.tween(300, delayMillis = 100, easing = FastOutSlowInEasing))
                                    + slideInVertically(motion.tween(300, delayMillis = 100, easing = FastOutSlowInEasing)) { offsetY })
                                .togetherWith(
                                    fadeOut(motion.tween(200, easing = FastOutSlowInEasing))
                                            + slideOutVertically(motion.tween(200, easing = FastOutSlowInEasing)) { -offsetY }
                                )
                        } else {
                            (fadeIn(motion.tween(300, delayMillis = 100, easing = FastOutSlowInEasing))
                                    + slideInVertically(motion.tween(300, delayMillis = 100, easing = FastOutSlowInEasing)) { -offsetY })
                                .togetherWith(
                                    fadeOut(motion.tween(200, easing = FastOutSlowInEasing))
                                            + slideOutVertically(motion.tween(200, easing = FastOutSlowInEasing)) { offsetY }
                                )
                        }.using(SizeTransform(clip = false))
                    },
                    label = "playlist_reorder_transition"
                ) { reordering ->
                if (reordering) {
                    val statusBarHeight = melodiaStatusBarTopPadding()
                    val overlayHeight = 56.dp + statusBarHeight
                    val density = LocalDensity.current
                    val haptic = LocalHapticFeedback.current
                    val scope = rememberCoroutineScope()
                    val reorderListState = rememberLazyListState()

                    // 所有行结构一致，行高只随字体缩放整体变化，取任一已布局项的实测高度即可。
                    // 固定 60dp（44dp 封面 + 上下各 8dp）只作首帧兜底：字体放大后真实行高会超过它，
                    // 用估算值做位移补偿会让拖拽行每交换一次就相对手指漂移一点，长距离拖拽后明显脱手
                    val fallbackItemHeightPx = with(density) { 60.dp.toPx() }
                    var itemHeightPx by remember { mutableFloatStateOf(fallbackItemHeightPx) }
                    LaunchedEffect(reorderListState) {
                        snapshotFlow { reorderListState.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0 }
                            .collect { if (it > 0) itemHeightPx = it.toFloat() }
                    }

                    val topEdgeThreshold = with(density) { 80.dp.toPx() }
                    val bottomEdgeThreshold = with(density) { 100.dp.toPx() }
                    val bottomOverlayInsetPx = with(density) { LocalBottomOverlayInset.current.toPx() }

                    var draggedIndex by remember { mutableIntStateOf(-1) }
                    var dragOffset by remember { mutableFloatStateOf(0f) }
                    val isDraggingActive = draggedIndex >= 0

                    // 松手后把残留偏移动画收回 0 的落位态：直接归零会让拖拽行连同阴影一起硬切回槽位
                    var settlingIndex by remember { mutableIntStateOf(-1) }
                    val settleOffset = remember { Animatable(0f) }

                    // LazyColumn 只保留视口附近一小段 index 范围的组合状态，滚出这个范围的行会被直接销毁（连带杀死其
                    // pointerInput 手势协程）。swap 只根据 dragOffset/原始触摸位移推进 draggedIndex，本身并不关心列表
                    // 实际滚到了哪——必须拿这两个边界卡住，禁止把 draggedIndex 换到当前还没被组合出来的位置，否则拖拽
                    // 行迟早会被换到视口之外而断触。取不到布局信息时回退到列表自身边界，不能回退成 draggedIndex，
                    // 那会让上下两个方向同时被判定为越界而彻底钳死
                    fun maxComposedIndex(): Int =
                        reorderListState.layoutInfo.visibleItemsInfo.maxOfOrNull { it.index } ?: reorderedTracks.lastIndex
                    fun minComposedIndex(): Int =
                        reorderListState.layoutInfo.visibleItemsInfo.minOfOrNull { it.index } ?: 0

                    // 越界/待滚屏钳制：手指拖拽和自动滚屏两条路径都要走这里，避免各自实现不一致导致跳变。
                    // 不仅在首尾边界钳制，目标位置还没被组合出来（自动滚屏没跟上）时也要同样钳制——
                    // 否则 swap 被composed-range 挡住后 dragOffset 会无限增长，拖拽行会视觉上盖住好几行而不是贴着手指等滚屏赶上来。
                    // 回弹上限与下面的交换阈值同取 itemHeightPx：上限更小会在触边瞬间把 dragOffset 夹断产生可见回跳。
                    // 两处都直接读 itemHeightPx 而不另存 val，因为滚屏协程只在拖拽起止时重启，捕获的快照不会跟随实测行高更新
                    fun clampDragOffset(offset: Float): Float = when {
                        (draggedIndex <= 0 || draggedIndex <= minComposedIndex()) && offset < 0f -> max(offset, -itemHeightPx)
                        (draggedIndex >= reorderedTracks.lastIndex || draggedIndex >= maxComposedIndex()) && offset > 0f -> min(offset, itemHeightPx)
                        else -> offset
                    }

                    // 手势与自动滚屏共用的交换推进：dragOffset 每越过一整行就与相邻行交换并扣掉一行高，
                    // 使拖拽行的视觉位置在交换前后保持连续。阈值取整行高等价于拖拽行中心越过相邻行中心才交换，
                    // 与 ItemTouchHelper 判定一致；取半行高会让交换后的 dragOffset 正好落在反向交换的临界点上，
                    // 手指抖几像素就来回换
                    // LazyColumn 记的是视口首项的 key，重排后会让锚点跟着这个 key 跑到新 index，视口便整体
                    // 跳一行，把拖拽行顶出组合范围直接销毁掉，手势协程随之被杀而断触。
                    // 换位只是交换相邻两行内容，列表长度和行高都没变，滚动位置本就该原地不动，
                    // 因此换位涉及锚点时按原 index 重新钉一次（requestScrollToItem 只认 index、不再跟 key）
                    fun neutralizeAnchorShift(from: Int, to: Int) {
                        val anchor = reorderListState.firstVisibleItemIndex
                        if (from != anchor && to != anchor) return
                        reorderListState.requestScrollToItem(anchor, reorderListState.firstVisibleItemScrollOffset)
                    }

                    fun advanceSwaps() {
                        var swapped = false
                        while (dragOffset > itemHeightPx && draggedIndex < reorderedTracks.lastIndex && draggedIndex < maxComposedIndex()) {
                            neutralizeAnchorShift(draggedIndex, draggedIndex + 1)
                            Collections.swap(reorderedTracks, draggedIndex, draggedIndex + 1)
                            draggedIndex += 1
                            dragOffset = clampDragOffset(dragOffset - itemHeightPx)
                            swapped = true
                        }
                        while (dragOffset < -itemHeightPx && draggedIndex > 0 && draggedIndex > minComposedIndex()) {
                            neutralizeAnchorShift(draggedIndex, draggedIndex - 1)
                            Collections.swap(reorderedTracks, draggedIndex, draggedIndex - 1)
                            draggedIndex -= 1
                            dragOffset = clampDragOffset(dragOffset + itemHeightPx)
                            swapped = true
                        }
                        if (swapped) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }

                    // 拖拽到达屏幕边缘时的自动平滑滚屏协程（支持边缘停留渐进加速）。
                    // 按帧回调驱动而非 delay(16)：滚动速度以 px/秒 表达再乘真实帧间隔，
                    // 掉帧或非 60Hz 屏幕上速度和加速曲线都不会跟着变形
                    LaunchedEffect(isDraggingActive) {
                        if (!isDraggingActive) return@LaunchedEffect
                        var edgeDurationMs = 0f
                        var lastFrameNanos = 0L
                        while (isActive && draggedIndex >= 0) {
                            val frameNanos = withFrameNanos { it }
                            val deltaMs = if (lastFrameNanos == 0L) {
                                16f
                            } else {
                                ((frameNanos - lastFrameNanos) / 1_000_000f).coerceIn(1f, 64f)
                            }
                            lastFrameNanos = frameNanos

                            val layoutInfo = reorderListState.layoutInfo
                            val draggingItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == draggedIndex }
                            if (draggingItem == null) {
                                edgeDurationMs = 0f
                                continue
                            }

                            val currentTop = draggingItem.offset + dragOffset
                            val currentBottom = currentTop + draggingItem.size
                            val effectiveViewportEnd = layoutInfo.viewportEndOffset - bottomOverlayInsetPx

                            val isNearTop = currentTop < topEdgeThreshold && draggedIndex > 0
                            val isNearBottom = currentBottom > (effectiveViewportEnd - bottomEdgeThreshold) &&
                                draggedIndex < reorderedTracks.lastIndex
                            if (!isNearTop && !isNearBottom) {
                                edgeDurationMs = 0f
                                continue
                            }

                            edgeDurationMs += deltaMs
                            // 加速系数：边缘停留 1.5s 内从 1.0 渐进提升到 3.5 倍
                            val timeMultiplier = 1f + (edgeDurationMs / 600f).coerceAtMost(2.5f)
                            val depthRatio = if (isNearTop) {
                                ((topEdgeThreshold - currentTop) / topEdgeThreshold).coerceIn(0f, 1f)
                            } else {
                                ((currentBottom - (effectiveViewportEnd - bottomEdgeThreshold)) / bottomEdgeThreshold).coerceIn(0f, 1f)
                            }
                            val speedPxPerSec = (depthRatio * 1000f + 300f) * timeMultiplier
                            val stepPx = speedPxPerSec * deltaMs / 1000f

                            val scrolled = reorderListState.scrollBy(if (isNearTop) -stepPx else stepPx)
                            dragOffset = clampDragOffset(dragOffset + scrolled)
                            advanceSwaps()
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize().background(MelodiaColors.PageFill)) {
                        PlaylistReorderTopBar(
                            overlayHeight = overlayHeight,
                            statusBarHeight = statusBarHeight,
                            isSaving = isSavingOrder,
                            onCancel = {
                                if (!isSavingOrder) {
                                    if (isOrderChanged) {
                                        showDiscardConfirmDialog = true
                                    } else {
                                        isReorderMode = false
                                    }
                                }
                            },
                            onDone = {
                                if (!isOrderChanged) {
                                    isReorderMode = false
                                } else {
                                    isSavingOrder = true
                                    // 提交的是此刻的快照，进入保存态后行的手势会被卸载（enabled=false），
                                    // 这里一并收掉可能残留的拖拽态，避免快照与用户后续动作不一致
                                    draggedIndex = -1
                                    dragOffset = 0f
                                    settlingIndex = -1
                                    viewModel.updateTrackOrderByEntity(state.entityId, reorderedTracks.toList()) { success ->
                                        isSavingOrder = false
                                        if (success) {
                                            isReorderMode = false
                                        }
                                    }
                                }
                            }
                        )

                        LazyColumn(
                            state = reorderListState,
                            // 拖拽时滚动完全交给自动滚屏协程接管，避免和列表自身的滚动手势抢占同一个 scroll mutex 导致断触
                            userScrollEnabled = !isDraggingActive,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = overlayHeight),
                            contentPadding = PaddingValues(bottom = LocalBottomOverlayInset.current + 16.dp)
                        ) {
                            itemsIndexed(
                                items = reorderedTracks,
                                key = { _, item -> item.id }
                            ) { idx, item ->
                                val isDragging = draggedIndex == idx
                                val isSettling = settlingIndex == idx
                                Box(
                                    // 抬起中的行自己负责位移，交给 animateItem 会和手动 translationY 打架
                                    modifier = if (isDragging || isSettling) Modifier.zIndex(1f) else if (LocalUiMotion.current.enabled) Modifier.animateItem() else Modifier
                                ) {
                                    DraggableSongRow(
                                        data = SongRowData(
                                            id = item.id,
                                            title = item.name,
                                            artist = item.ar.joinToString("/") { it.name },
                                            coverUrl = item.al.picUrl,
                                            qualitySongId = item.id.takeIf { it > 0L },
                                            maxBrLevel = item.privilege?.maxBrLevel,
                                            trackId = state.trackIdByLegacyId[item.id]
                                        ),
                                        isCurrent = currentTrack?.mediaId == item.id.toString(),
                                        isPlaying = isPlaying,
                                        isPlayed = false,
                                        isDragging = isDragging,
                                        dragOffsetY = when {
                                            isDragging -> dragOffset
                                            isSettling -> settleOffset.value
                                            else -> 0f
                                        },
                                        enabled = !isSavingOrder,
                                        onClick = {},
                                        onDragStart = {
                                            // 同一时刻只允许一行处于拖拽态。多指分别长按两行时后者会覆盖 draggedIndex，
                                            // 而前一条手势协程仍然存活并继续推送位移，两条手势会同时驱动交换把列表搅乱
                                            if (draggedIndex < 0) {
                                                settlingIndex = -1
                                                draggedIndex = idx
                                                dragOffset = 0f
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        },
                                        onDrag = { delta ->
                                            // 交换后本行 idx 与 draggedIndex 同步变化，这个判等对拖拽行恒真，
                                            // 只会滤掉未被受理的那条并发手势
                                            if (draggedIndex == idx) {
                                                dragOffset = clampDragOffset(dragOffset + delta)
                                                advanceSwaps()
                                            }
                                        },
                                        onDragEnd = {
                                            if (draggedIndex == idx) {
                                                val releasedOffset = dragOffset
                                                draggedIndex = -1
                                                dragOffset = 0f
                                                if (releasedOffset != 0f) {
                                                    settlingIndex = idx
                                                    scope.launch {
                                                        settleOffset.snapTo(releasedOffset)
                                                        settleOffset.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = motion.spring(stiffness = Spring.StiffnessMediumLow)
                                                        )
                                                        settlingIndex = -1
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    PlaylistContent(
                        playlist       = state.playlist,
                        trackPlayCounts = state.trackPlayCounts,
                        canRemoveFromPlaylist = isOwnedPlaylist,
                        onRemoveFromPlaylist = { songId ->
                            viewModel.removeTrackFromPlaylist(state.playlist.id, songId)
                        },
                        onAddMusicClick = { showAddMusicSheet = true },
                        onEditOrderClick = {
                            // 排序保存是全量覆盖，必须先补全未加载的曲目，否则会把服务端剩余部分删掉
                            viewModel.ensureAllTracksLoaded { allTracks ->
                                reorderedTracks.clear()
                                val currentUnified = viewModel.unifiedTracks.value
                                // 外部混排歌曲的位置跟随加入时间，不参与手动排序
                                reorderedTracks.addAll(
                                    allTracks.filter { track ->
                                        if (isKugou) {
                                            currentUnified[track.id]?.platform == com.lin0721.linmusic.core.source.MusicPlatform.KUGOU
                                        } else {
                                            track.id > 0L
                                        }
                                    }
                                )
                                isReorderMode = true
                            }
                        },
                        onEditInfoClick = { showEditInfoDialog = true },
                        hasMoreTracks = state.hasMoreTracks,
                        isLoadingMoreTracks = state.isLoadingMoreTracks,
                        onLoadMoreTracks = { viewModel.loadMoreTracks() },
                        onLocateTrack = { trackId -> viewModel.ensureTrackLoaded(trackId) },
                        currentTrackId = currentTrack?.mediaId,
                        isPlaying      = isPlaying,
                        likedSongIds   = likedSongIds,
                        unplayableIds  = unplayableIds,
                        externalPlatforms = externalPlatforms,
                        showTrackIndex = showTrackIndex,
                        collectState   = collectState,
                        isLoggedIn     = hasCloudAccount,
                        recommendedSongs = state.recommendedSongs,
                        onBack         = onBack,
                        onArtistClick  = onArtistClick,
                        onAlbumClick   = onAlbumClick,
                        onToggleLike   = viewModel::toggleLikeSong,
                        onPlaySong     = { track ->
                            // 队列需包含歌单全部曲目，超过1000首时会先补全未加载的部分
                            viewModel.playTrackInPlaylist(track)
                        },
                        onPlayRecommendedSong = viewModel::playRecommendedTrack,
                        onAddToPlayNext = { track ->
                            viewModel.addTrackToPlayNext(track)
                        },
                        onPlayAll = {
                            if (isThisPlaylistContext) {
                                // 已经是当前播放队列，播放键只做暂停/继续切换
                                viewModel.playerManager.togglePlayPause()
                            } else {
                                // 随机开关是全局播放模式，起播时按当前开关状态决定顺序播放还是打乱播放；
                                // 超过1000首的歌单会先补全未加载的曲目再起播
                                viewModel.playAll(shuffle = isShuffleActive)
                            }
                        },
                        isShuffleActive = isShuffleActive,
                        isCurrentlyPlayingThis = isCurrentlyPlayingThis,
                        onShuffleToggle = {
                            // 纯开关，不直接触发播放；复用全局播放模式，跟全屏播放器的随机按钮保持一致
                            viewModel.playerManager.toggleShuffle()
                        },
                        onLikeClick = { songId ->
                            viewModel.prepareCollectDialog(songId)
                        },
                        onQuickLike = viewModel::quickLike,
                        collectPromptEvents = viewModel.collectPromptEvent,
                        onSaveCollection = { songId, items ->
                            viewModel.savePlaylistCollection(songId, items, silent = true)
                        },
                        onSaveNewCollection = { name, songId ->
                            viewModel.createPlaylistAndAddSong(name, songId)
                        },
                        onRequireLogin = {
                            showLoginSheet = true
                        },
                        onRefreshRecommendations = {
                            viewModel.refreshRecommendations()
                        },
                        onAddRecommendSong = { track ->
                            viewModel.addRecommendSongToPlaylist(state.playlist.id, track)
                        },
                        isSubscribed = state.isSubscribed,
                        onSubscribeClick = {
                            if (!hasCloudAccount) {
                                showLoginSheet = true
                            } else {
                                viewModel.toggleSubscribePlaylist()
                            }
                        },
                        onCommentsClick = {
                            showCommentsSheet = true
                            if (isKugou) viewModel.loadEntityComments() else viewModel.loadPlaylistComments(playlistId)
                        },
                        onMoreClick = {
                            showMoreMenuSheet = true
                        },
                        isLikedSongsPlaylistView = isLikedSongsPlaylistView,
                        onShareClick = { sharePlaylistOrAlbum(state.playlist.name, state.playlist.id) },
                        onDownloadClick = { showDownloadQualitySheet = true },
                        onDownloadSongClick = { pendingDownloadTrack = it },
                        onHistoryClick = {},
                        historyDates = historyRecommendState.dates,
                        historySongsLoading = historyRecommendState.songsLoading,
                        showHistoryDatePicker = true,
                        selectedHistoryDate = selectedHistoryDate,
                        onSelectedHistoryDateChange = { selectedHistoryDate = it },
                        onLoadHistoryDetail = { viewModel.loadHistoryDetail(it) },
                        onLoadDailyRecommend = { viewModel.loadPlaylist(-1L) },
                        onReduceRecommend = viewModel::reduceDailyRecommend,
                        onCreatorClick = onNavigateToProfile,
                        selectionUi = TrackSelectionUi(
                            active = selection.active,
                            selectedIds = selection.selectedIds,
                            onEnter = viewModel::enterSelection,
                            onToggle = viewModel::toggleSelected
                        ),
                        selectionActions = buildList {
                            add(SelectionAction("下一首播放", MelodiaIcons.Queue) { viewModel.batchPlayNext() })
                            add(SelectionAction("添加到歌单", MelodiaIcons.PlaylistAdd) {
                                if (!hasCloudAccount) {
                                    showLoginSheet = true
                                } else {
                                    viewModel.prepareImportTargets(state.playlist.id, state.entityId)
                                    showBatchTargetSheet = true
                                }
                            })
                            add(SelectionAction("喜欢", MelodiaIcons.Favorite) {
                                if (!hasCloudAccount) showLoginSheet = true else viewModel.batchLike()
                            })
                            add(SelectionAction("下载", MelodiaIcons.Download) { showBatchDownloadSheet = true })
                            if (isOwnedPlaylist) {
                                add(SelectionAction("删除", MelodiaIcons.Delete) { showBatchRemoveConfirm = true })
                            }
                        },
                        onToggleSelectAll = viewModel::toggleSelectAll,
                        onExitSelection = viewModel::exitSelection,
                        onNavigateToPrivateChat = onNavigateToPrivateChat,
                        artistEntityIds = state.artistEntityIds,
                        albumEntityIds = state.albumEntityIds,
                        onArtistEntityClick = onArtistEntityClick,
                        onAlbumEntityClick = onAlbumEntityClick,
                        canSubscribe = canSubscribe,
                        canComment = canComment,
                        canShare = canShare,
                        isKugou = isKugou,
                        overlayLikedHeart = state.overlayLikedHeart,
                        trackIdByLegacyId = state.trackIdByLegacyId,
                        resolveSongLink = { track ->
                            unifiedTracks[track.id]?.let(SongShareLink::from)
                                ?: externalTracks[track.id]?.let(SongShareLink::from)
                                ?: track.id.takeIf { it > 0L && !isKugou && it !in externalPlatforms }?.let(SongShareLink::netease)
                        }
                    )
                }
                }
                }
            }
        }

    if (showLoginSheet) {
            LoginBottomSheet(
                onDismiss = { showLoginSheet = false },
                onWebLogin = {
                    showLoginSheet = false
                    showWebViewLogin = true
                },
                onLoginSuccess = { cookies ->
                    showLoginSheet = false
                    viewModel.handleLoginSuccess(cookies)
                }
            )
        }

        AnimatedVisibility(
            visible = showWebViewLogin,
            enter = slideInVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeIn(uiTween(ScreenSlideDurationMs)),
            exit = slideOutVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeOut(uiTween(ScreenSlideDurationMs))
        ) {
            WebViewLoginScreen(
                onClose = { showWebViewLogin = false },
                onLoginSuccess = { cookies ->
                    showWebViewLogin = false
                    viewModel.handleLoginSuccess(cookies)
                }
            )
        }

        val commentSuccess = commentsState as? CommentsState.Success
        val isKugouComment = (uiState as? PlaylistUiState.Success)?.platform == com.lin0721.linmusic.core.source.MusicPlatform.KUGOU
        val currentCommentUserId = if (isKugouComment) {
            activeKugou?.uid
        } else {
            userProfile?.uid
        }
        val requireCommentLogin: () -> Unit = {
            if (isKugouComment) {
                ToastManager.showToast("请先登录酷狗账号")
            } else {
                showLoginSheet = true
            }
        }

        AnimatedVisibility(
            visible = showCommentsSheet,
            enter = slideInVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeIn(uiTween(ScreenSlideDurationMs)),
            exit = slideOutVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeOut(uiTween(ScreenSlideDurationMs))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .backDismissPreview(commentsDismissState, TransformOrigin(0.5f, 1f))
            ) {
                CommentFullScreen(
                    commentsState = commentsState,
                    currentUserId = currentCommentUserId,
                    composerState = composerState,
                    onBack = { showCommentsSheet = false },
                    onSortChange = viewModel::changeCommentSort,
                    onLikeComment = viewModel::likeComment,
                    onUserClick = { uid ->
                        if (!isKugouComment) {
                            onNavigateToProfile(uid)
                        }
                    },
                    onExpandFloor = { comment ->
                        showCommentFloor = true
                        viewModel.openCommentFloor(comment)
                    },
                    onDeleteClick = { comment -> viewModel.deleteCommentItem(comment) },
                    onSubmitComment = { content, target ->
                        if (target != null) {
                            viewModel.submitCommentReply(target.commentId, content)
                        } else {
                            viewModel.submitComment(content)
                        }
                    },
                    onRequireLogin = requireCommentLogin,
                    onLoadMore = viewModel::loadMoreComments,
                    onRetry = {
                        if (isKugouComment) {
                            viewModel.loadEntityComments()
                        } else {
                            viewModel.loadPlaylistComments(playlistId)
                        }
                    },
                    bottomOverlayInset = LocalBottomOverlayInset.current
                )
            }
        }

        AnimatedVisibility(
            visible = showCommentFloor,
            enter = slideInVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeIn(uiTween(ScreenSlideDurationMs)),
            exit = slideOutVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeOut(uiTween(ScreenSlideDurationMs))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .backDismissPreview(commentFloorDismissState, TransformOrigin(0.5f, 1f))
            ) {
                CommentFloorScreen(
                    floorState = floorState,
                    currentUserId = currentCommentUserId,
                    composerState = composerState,
                    onBack = { showCommentFloor = false },
                    onLoadMore = viewModel::loadMoreCommentFloor,
                    onSubmitReply = { parentCommentId, content ->
                        viewModel.submitCommentReply(parentCommentId, content)
                    },
                    onRequireLogin = requireCommentLogin,
                    onDeleteClick = { comment -> viewModel.deleteCommentItem(comment) },
                    onLikeClick = { comment -> viewModel.likeComment(comment) },
                    onRetry = { (floorState as? CommentFloorState.Success)?.ownerComment?.let(viewModel::openCommentFloor) },
                    onUserClick = { uid ->
                        if (!isKugouComment) {
                            onNavigateToProfile(uid)
                        }
                    },
                    isLikeClickable = commentSuccess?.canLike ?: true
                )
            }
        }



        val successState = uiState as? PlaylistUiState.Success
        if (showDownloadQualitySheet && successState != null) {
            val playlist = successState.playlist
            // 超过1000首的歌单 tracks 被截断，以完整的 trackIds 统计已下载数
            val batchSongIds = remember(playlist.trackIds, playlist.tracks) {
                playlist.trackIds.map { it.id }.ifEmpty { playlist.tracks.map { it.id } }
            }
            com.lin0721.linmusic.core.download.ui.DownloadQualityPickerSheet(
                onQualitySelected = { level ->
                    viewModel.downloadPlaylist(playlist.id, playlist.name, level)
                    showDownloadQualitySheet = false
                },
                onDismiss = { showDownloadQualitySheet = false },
                headline = playlist.name,
                supportingText = "共 ${batchSongIds.size} 首",
                batchSongIds = batchSongIds
            )
        }

        if (showBatchTargetSheet) {
            PlaylistImportTargetSheet(
                importState = importState,
                onDismiss = { showBatchTargetSheet = false },
                onSelectTarget = { targetId ->
                    viewModel.batchAddToPlaylist(targetId)
                    showBatchTargetSheet = false
                },
                onCreateAndImport = { name ->
                    viewModel.batchCreatePlaylistAndAdd(name)
                    showBatchTargetSheet = false
                },
                onSelectUnifiedTarget = { targetPid ->
                    viewModel.batchAddToUnifiedPlaylist(targetPid)
                    showBatchTargetSheet = false
                },
                availablePlatforms = availableCreatePlatforms,
                onCreateForPlatformAndImport = { name, platform ->
                    viewModel.batchCreatePlaylistAndAdd(name, targetPlatform = platform)
                    showBatchTargetSheet = false
                }
            )
        }

        if (showBatchDownloadSheet) {
            com.lin0721.linmusic.core.download.ui.DownloadQualityPickerSheet(
                onQualitySelected = { level ->
                    viewModel.batchDownload(level)
                    showBatchDownloadSheet = false
                },
                onDismiss = { showBatchDownloadSheet = false },
                headline = "批量下载",
                supportingText = "共 ${selection.count} 首",
                batchSongIds = selection.selectedIds.toList()
            )
        }

        if (showBatchRemoveConfirm) {
            AlertDialog(
                onDismissRequest = { showBatchRemoveConfirm = false },
                title = {
                    Text(
                        text = "从歌单中删除",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "确定要从歌单中删除选中的 ${selection.count} 首歌曲吗？",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    MelodiaTextButton(
                        onClick = {
                            showBatchRemoveConfirm = false
                            viewModel.batchRemove()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("删除", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    MelodiaTextButton(onClick = { showBatchRemoveConfirm = false }) {
                        Text("取消", color = MaterialTheme.colorScheme.onSurface)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium
            )
        }

        if (pendingDownloadTrack != null) {
            val trackToDownload = pendingDownloadTrack!!
            com.lin0721.linmusic.core.download.ui.DownloadQualityPickerSheet(
                onQualitySelected = { level ->
                    viewModel.downloadTrack(trackToDownload, level)
                    pendingDownloadTrack = null
                },
                onDismiss = { pendingDownloadTrack = null },
                songId = trackToDownload.id,
                maxDownloadLevel = trackToDownload.privilege?.dlLevel,
                headline = trackToDownload.name,
                supportingText = trackToDownload.ar.joinToString("/") { it.name }
            )
        }

        if (artistPickerEntries.isNotEmpty()) {
            ArtistPickerSheet(
                artists = artistPickerEntries,
                onArtistClick = onArtistClick,
                onDismiss = { artistPickerEntries = emptyList() },
                onArtistEntityClick = onArtistEntityClick
            )
        }

        if (showMoreMenuSheet && successState != null) {
            val playlist = successState.playlist
            val isKugou = successState.platform == com.lin0721.linmusic.core.source.MusicPlatform.KUGOU
            val moreMenuSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showMoreMenuSheet = false },
                sheetState = moreMenuSheetState,
                containerColor = MaterialTheme.colorScheme.background,
                shape = BottomSheetShape,
                dragHandle = { MelodiaDragHandle() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = MelodiaSpacing.md)
                ) {
                    // 优先用专辑署名歌手，旧数据/歌单退回首曲歌手；多位时全部保留供选择
                    val linkedArtists = playlist.artists
                        .ifEmpty { playlist.tracks.firstOrNull()?.ar.orEmpty() }
                        .filter { it.id > 0L || it.id in successState.artistEntityIds }
                        .distinctBy { it.id }
                    val artistName = linkedArtists.joinToString(" / ") { it.name }.ifBlank { "未知歌手" }
                    val resourceLabel = if (isAlbum) "专辑" else "歌单"

                    val subtitleText = buildString {
                        val author = if (isAlbum) artistName else playlist.creator?.nickname
                        if (!author.isNullOrBlank()) {
                            append(author)
                        }
                        val totalTrackCount = if (playlist.trackIds.isNotEmpty()) playlist.trackIds.size else playlist.tracks.size
                        if (totalTrackCount > 0) {
                            if (isNotEmpty()) append(" · ")
                            append("${totalTrackCount}首")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(MaterialTheme.shapes.small)
                        ) {
                            SubcomposeAsyncImage(
                                model = playlist.coverImgUrl.toSizedCoverUrl("150y150"),
                                contentDescription = playlist.name,
                                contentScale = ContentScale.Crop,
                                loading = { CoverPlaceholder() },
                                error = { CoverPlaceholder() },
                                modifier = Modifier.fillMaxSize()
                            )
                            if (successState.overlayLikedHeart && playlist.coverImgUrl.isNotBlank()) {
                                LikedHeartCoverOverlay(54.dp)
                            }
                        }
                        Spacer(modifier = Modifier.width(MelodiaSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playlist.name,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitleText.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(MelodiaSpacing.xs))
                                Text(
                                    text = subtitleText,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MelodiaColors.Divider,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = MelodiaSpacing.sm)
                    )

                    val isSuccessKugouLiked = isKugou && isKugouLikedSongsPlaylist(
                        state = successState,
                        isAlbum = isAlbum,
                        activeKugou = activeKugou,
                        kugouPlaylists = kugouPlaylistsSnapshot.data
                    )
                    val isManageable = if (isKugou) {
                        !successState.isReadOnlyKugou && !isAlbum && activeKugou != null &&
                            (successState.creatorEntityId == activeKugou.accountId.canonical || playlist.creator?.userId == activeKugou.uid) &&
                            !isSuccessKugouLiked
                    } else {
                        !isAlbum && userProfile != null &&
                            playlist.creator?.userId == userProfile?.uid &&
                            playlist.id > 0L &&
                            playlist.id != userProfile?.uid
                    }
                    val canSubscribeMore = !successState.isReadOnlyKugou && !isManageable && (
                        if (isKugou) !isAlbum else playlist.id > 0L && !isPluginCollectionId(playlist.id)
                    )

                    val menuItems = buildList {
                        if (canSubscribeMore) {
                            add(
                                PlaylistMenuItem(
                                    icon = if (successState.isSubscribed) MelodiaIcons.CheckCircleFilled else MelodiaIcons.AddCircle,
                                    title = if (successState.isSubscribed) "取消收藏$resourceLabel" else "收藏$resourceLabel"
                                ) {
                                    showMoreMenuSheet = false
                                    if (!hasCloudAccount) {
                                        showLoginSheet = true
                                    } else {
                                        viewModel.toggleSubscribePlaylist()
                                    }
                                }
                            )
                        }
                        add(
                            PlaylistMenuItem(
                                icon = MelodiaIcons.Person,
                                title = "跳转至艺人"
                            ) {
                                showMoreMenuSheet = false
                                when (linkedArtists.size) {
                                    0 -> com.lin0721.linmusic.core.ui.components.ToastManager.showToast("未找到关联艺人信息")
                                    1 -> {
                                        val first = linkedArtists.first()
                                        val eid = successState.artistEntityIds[first.id]
                                        if (eid != null && onArtistEntityClick != null) {
                                            onArtistEntityClick(eid)
                                        } else {
                                            onArtistClick(first.id)
                                        }
                                    }
                                    else -> artistPickerEntries = linkedArtists.map { artist ->
                                        ArtistPickerEntry(
                                            id = artist.id,
                                            name = artist.name,
                                            avatarUrl = artist.picUrl.ifBlank { artist.img1v1Url }.takeIf { it.isNotBlank() },
                                            entityId = successState.artistEntityIds[artist.id]
                                        )
                                    }
                                }
                            }
                        )
                        add(
                            PlaylistMenuItem(
                                icon = MelodiaIcons.Queue,
                                title = "加入播放队列"
                            ) {
                                showMoreMenuSheet = false
                                viewModel.addAllTracksToPlayNext()
                            }
                        )
                        add(
                            PlaylistMenuItem(
                                icon = MelodiaIcons.PlaylistAdd,
                                title = "添加到歌单"
                            ) {
                                showMoreMenuSheet = false
                                if (!hasCloudAccount) {
                                    showLoginSheet = true
                                } else {
                                    viewModel.prepareImportTargets(playlist.id, successState.entityId)
                                    showImportTargetSheet = true
                                }
                            }
                        )
                        if (!isKugou && !successState.isReadOnlyKugou && !isPluginCollectionId(playlist.id)) {
                            add(
                                PlaylistMenuItem(
                                    icon = MelodiaIcons.Share,
                                    title = "分享$resourceLabel"
                                ) {
                                    showMoreMenuSheet = false
                                    sharePlaylistOrAlbum(playlist.name, playlist.id)
                                }
                            )
                        }
                        if (!isPluginCollectionId(playlist.id)) {
                            add(
                                PlaylistMenuItem(
                                    icon = MelodiaIcons.Download,
                                    title = "下载$resourceLabel"
                                ) {
                                    showMoreMenuSheet = false
                                    showDownloadQualitySheet = true
                                }
                            )
                        }
                        if (isManageable) {
                            add(
                                PlaylistMenuItem(
                                    icon = MelodiaIcons.Edit,
                                    title = "编辑歌单信息"
                                ) {
                                    showMoreMenuSheet = false
                                    showEditInfoDialog = true
                                }
                            )
                            add(
                                PlaylistMenuItem(
                                    icon = MelodiaIcons.Delete,
                                    title = "删除歌单",
                                    isDestructive = true
                                ) {
                                    showMoreMenuSheet = false
                                    showDeleteConfirmDialog = true
                                }
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(menuItems, key = { it.title }) { item ->
                            val iconColor = if (item.isDestructive) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val titleColor = if (item.isDestructive) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = item.onClick)
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = iconColor,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(MelodiaSpacing.md))
                                Text(
                                    text = item.title,
                                    color = titleColor,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showImportTargetSheet) {
            PlaylistImportTargetSheet(
                importState = importState,
                onDismiss = { showImportTargetSheet = false },
                onSelectTarget = { targetId ->
                    viewModel.importAllTracksTo(targetId)
                    showImportTargetSheet = false
                },
                onCreateAndImport = { name ->
                    viewModel.createPlaylistAndImportAll(name)
                    showImportTargetSheet = false
                },
                onSelectUnifiedTarget = { targetPid ->
                    viewModel.importAllTracksToUnified(targetPid)
                    showImportTargetSheet = false
                },
                availablePlatforms = availableCreatePlatforms,
                onCreateForPlatformAndImport = { name, platform ->
                    viewModel.createPlaylistAndImportAll(name, targetPlatform = platform)
                    showImportTargetSheet = false
                }
            )
        }

        if (showAddMusicSheet && successState != null) {
            val playlist = successState.playlist
            AddMusicToPlaylistSheet(
                searchQuery = addMusicSearchQuery,
                searchState = addMusicSearchState,
                existingTrackIds = remember(playlist.tracks) {
                    playlist.tracks.map { it.id }.toSet()
                },
                recommendedSongs = successState.recommendedSongs,
                onQueryChange = viewModel::updateAddMusicSearchQuery,
                onClearQuery = viewModel::clearAddMusicSearch,
                onAddTrack = { track, onComplete ->
                    viewModel.addTrackToEntityPlaylist(successState.entityId, track) { onComplete() }
                },
                onDismiss = {
                    showAddMusicSheet = false
                    viewModel.clearAddMusicSearch()
                },
                availableSources = availableAddMusicSources,
                selectedSource = addMusicSource,
                onSourceChange = viewModel::setAddMusicSource
            )
        }

        if (showEditInfoDialog && successState != null) {
            val playlist = successState.playlist
            EditPlaylistInfoDialog(
                initialName = playlist.name,
                initialDescription = playlist.description.orEmpty(),
                coverImgUrl = playlist.coverImgUrl,
                pendingCoverUri = pendingCoverUri,
                isSaving = isSavingInfo,
                onEditCoverClick = launchCoverCropper,
                onDismiss = {
                    showEditInfoDialog = false
                    pendingCoverUri = null
                },
                onConfirm = { newName, newDesc ->
                    coroutineScope.launch {
                        val stagedUri = pendingCoverUri
                        val coverBytes = stagedUri?.let { uri ->
                            withContext(Dispatchers.IO) {
                                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            }
                        }
                        if (stagedUri != null && coverBytes == null) {
                            com.lin0721.linmusic.core.ui.components.ToastManager.showToast("读取裁剪后的图片失败")
                            return@launch
                        }
                        viewModel.updatePlaylistInfoByEntity(
                            entityId = successState.entityId,
                            originalName = playlist.name,
                            newName = newName,
                            originalDesc = playlist.description,
                            newDesc = newDesc,
                            coverBytes = coverBytes
                        ) { success ->
                            if (success) {
                                showEditInfoDialog = false
                                pendingCoverUri = null
                            }
                        }
                    }
                }
            )
        }

        if (showDeleteConfirmDialog && successState != null) {
            val playlist = successState.playlist
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = {
                    Text(
                        text = "删除歌单",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "确定要删除歌单「${playlist.name}」吗？删除后将无法恢复。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    MelodiaTextButton(
                        onClick = {
                            showDeleteConfirmDialog = false
                            viewModel.deletePlaylistByEntity(successState.entityId) {
                                onBack()
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("删除", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    MelodiaTextButton(onClick = { showDeleteConfirmDialog = false }) {
                        Text("取消", color = MaterialTheme.colorScheme.onSurface)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium
            )
        }

        if (showDiscardConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showDiscardConfirmDialog = false },
                title = {
                    Text(
                        text = "放弃修改？",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "当前调整的歌曲顺序尚未保存，确定要放弃修改吗？",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    MelodiaTextButton(
                        onClick = {
                            showDiscardConfirmDialog = false
                            isReorderMode = false
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("放弃", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    MelodiaTextButton(onClick = { showDiscardConfirmDialog = false }) {
                        Text("继续调整", color = MaterialTheme.colorScheme.onSurface)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium
            )
        }

    }
}

private fun isKugouLikedSongsPlaylist(
    state: PlaylistUiState.Success,
    isAlbum: Boolean,
    activeKugou: StoredAccount?,
    kugouPlaylists: List<UnifiedUserPlaylist>?
): Boolean {
    if (state.platform != com.lin0721.linmusic.core.source.MusicPlatform.KUGOU) return false
    if (isAlbum || state.isReadOnlyKugou || activeKugou == null) return false
    val eid = state.entityId?.trim().orEmpty()
    val byStore = eid.isNotEmpty() && kugouPlaylists.orEmpty().any {
        it.id.canonical == eid && it.isLikedPlaylist
    }
    val owned = state.creatorEntityId == activeKugou.accountId.canonical ||
        state.playlist.creator?.userId == activeKugou.uid
    return byStore || (owned && state.playlist.name == "我喜欢")
}

private data class PlaylistMenuItem(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit
)
