package com.lin0721.linmusic.feature.home.ui

import android.graphics.Matrix
import android.view.TextureView
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.core.ui.components.EmptyState
import com.lin0721.linmusic.core.ui.components.ErrorState
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.components.SongRow
import com.lin0721.linmusic.core.ui.components.SongRowData
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.icons.ArrowBack
import com.lin0721.linmusic.core.ui.icons.ChevronRight
import com.lin0721.linmusic.core.ui.icons.Lock
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.MoreVert
import com.lin0721.linmusic.core.ui.icons.MusicNote
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.PillRadius
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.home.data.DailySong
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

// 沉浸式全屏背景兜底渐变色板（高对比度深色调，确保白色前景可读）
private val StyleGradientPalettes = listOf(
    Color(0xFF1E293B) to Color(0xFF0F172A),
    Color(0xFF31102F) to Color(0xFF140A19),
    Color(0xFF1B2E2B) to Color(0xFF091412),
    Color(0xFF2E1F18) to Color(0xFF120C09),
    Color(0xFF1D2440) to Color(0xFF0B0E1D),
    Color(0xFF2B2138) to Color(0xFF110C18),
    Color(0xFF162C3B) to Color(0xFF09131B),
    Color(0xFF341C20) to Color(0xFF160B0D)
)

private val OverlayForeground = Color.White
private val OverlaySubtle = Color.White.copy(alpha = 0.72f)
private val OverlayGlass = Color.White.copy(alpha = 0.16f)
private val ScrimTop = Color.Black.copy(alpha = 0.42f)
private val ScrimBottom = Color.Black.copy(alpha = 0.82f)

private data class DailyStyleHeaderTab(
    val title: String,
    val startPageIndex: Int,
    val endPageIndex: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyStyleScreen(
    onBack: () -> Unit,
    viewModel: DailyStyleViewModel = koinViewModel()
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
            DailyStyleUiState.Loading -> {
                StyleGradientBackdrop(title = "我的风格")
                StyleTopBackOnly(onBack = onBack)
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            DailyStyleUiState.LoginRequired -> {
                StyleGradientBackdrop(title = "登录提示")
                StyleTopBackOnly(onBack = onBack)
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = MelodiaSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md)
                ) {
                    EmptyState(
                        icon = MelodiaIcons.Lock,
                        title = "请先登录网易云音乐账号"
                    )
                    MelodiaButton(onClick = onBack) {
                        Text("返回登录")
                    }
                }
            }
            is DailyStyleUiState.Error -> {
                StyleGradientBackdrop(title = "加载失败")
                StyleTopBackOnly(onBack = onBack)
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(message = state.message, onRetry = viewModel::retry)
                }
            }
            is DailyStyleUiState.Ready -> {
                DailyStyleReadyContent(
                    state = state,
                    viewModel = viewModel,
                    onBack = onBack
                )
            }
        }
    }
}

@Composable
private fun StyleTopBackOnly(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = MelodiaSpacing.sm, vertical = MelodiaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MelodiaIconButton(onClick = onBack) {
            Icon(
                imageVector = MelodiaIcons.ArrowBack,
                contentDescription = "返回",
                tint = OverlayForeground
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyStyleReadyContent(
    state: DailyStyleUiState.Ready,
    viewModel: DailyStyleViewModel,
    onBack: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { state.pages.size })
    val coroutineScope = rememberCoroutineScope()

    val headerTabs = remember(state.categories) {
        buildList {
            add(DailyStyleHeaderTab(title = "我的风格", startPageIndex = 0, endPageIndex = 0))
            state.categories.forEach { cat ->
                add(
                    DailyStyleHeaderTab(
                        title = cat.categoryName,
                        startPageIndex = cat.startPageIndex,
                        endPageIndex = cat.endPageIndex
                    )
                )
            }
        }
    }

    // 首次进入第 0 页及每次翻页稳定后通知 ViewModel
    LaunchedEffect(pagerState.settledPage) {
        viewModel.onPageSettled(pagerState.settledPage)
    }

    val currentPageIndex = pagerState.settledPage.coerceIn(0, state.pages.lastIndex.coerceAtLeast(0))
    val currentPageMeta = state.pages.getOrNull(currentPageIndex)
    val currentPageState = state.pageStates[currentPageIndex]
    val activeVideoUrl = (currentPageState as? DailyStylePageContentState.Success)?.videoUrl?.takeIf { it.isNotBlank() }

    var allSongsSheetPageIndex by remember { mutableStateOf<Int?>(null) }
    var moreSheetPageIndex by remember { mutableStateOf<Int?>(null) }

    // 底层：标签哈希渐变兜底 + 单实例背景视频
    Box(modifier = Modifier.fillMaxSize()) {
        StyleGradientBackdrop(title = currentPageMeta?.title ?: "我的风格")
        DailyStyleVideoBackground(videoUrl = activeVideoUrl)
        // 统一上下渐变遮罩，保证亮色视频下前景文字清晰
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to ScrimTop,
                            0.35f to Color.Transparent,
                            0.65f to Color.Black.copy(alpha = 0.45f),
                            1.0f to ScrimBottom
                        )
                    )
                )
        )

        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            val pageMeta = state.pages[pageIndex]
            val pageState = state.pageStates[pageIndex] ?: DailyStylePageContentState.Idle
            val categoryTab = headerTabs.firstOrNull { pageIndex in it.startPageIndex..it.endPageIndex }

            DailyStylePageOverlay(
                pageMeta = pageMeta,
                pageState = pageState,
                categoryTab = categoryTab,
                onPlayAll = { viewModel.playPage(pageIndex) },
                onPlaySongAt = { songIndex -> viewModel.playPage(pageIndex, songIndex) },
                onOpenMore = { moreSheetPageIndex = pageIndex },
                onOpenAllSongs = { allSongsSheetPageIndex = pageIndex },
                onRetryPage = { viewModel.retryPage(pageIndex) }
            )
        }

        // 顶部栏：返回按钮 + 横向类别页签
        val activeTabIndex = headerTabs.indexOfFirst {
            pagerState.currentPage in it.startPageIndex..it.endPageIndex
        }.coerceAtLeast(0)
        StyleTopHeaderBar(
            tabs = headerTabs,
            selectedTabIndex = activeTabIndex,
            onBack = onBack,
            onSelectTab = { tab ->
                coroutineScope.launch {
                    pagerState.animateScrollToPage(tab.startPageIndex)
                }
            }
        )

        // 右侧轻量细竖条指示当前在该类别内的位置
        val activeTab = headerTabs.getOrNull(activeTabIndex)
        if (activeTab != null && activeTab.endPageIndex > activeTab.startPageIndex) {
            CategoryPositionIndicator(
                current = pagerState.currentPage - activeTab.startPageIndex,
                total = activeTab.endPageIndex - activeTab.startPageIndex + 1,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
            )
        }
    }

    allSongsSheetPageIndex?.let { pageIdx ->
        val pageMeta = state.pages.getOrNull(pageIdx)
        val success = state.pageStates[pageIdx] as? DailyStylePageContentState.Success
        if (pageMeta != null && success != null) {
            DailyStyleAllSongsSheet(
                title = if (pageMeta.isMyStyle) "我的风格" else pageMeta.title,
                songs = success.songs,
                onSongClick = { songIndex ->
                    viewModel.playPage(pageIdx, songIndex)
                },
                onDismiss = { allSongsSheetPageIndex = null }
            )
        }
    }

    moreSheetPageIndex?.let { pageIdx ->
        val pageMeta = state.pages.getOrNull(pageIdx)
        val success = state.pageStates[pageIdx] as? DailyStylePageContentState.Success
        if (pageMeta != null && success != null && success.songs.isNotEmpty()) {
            DailyStyleMoreSheet(
                title = if (pageMeta.isMyStyle) "我的风格" else pageMeta.title,
                songCount = success.songs.size,
                onAddToQueue = {
                    moreSheetPageIndex = null
                    viewModel.addPageToQueue(pageIdx)
                },
                onPlayNext = {
                    moreSheetPageIndex = null
                    viewModel.playNextPage(pageIdx)
                },
                onDismiss = { moreSheetPageIndex = null }
            )
        }
    }
}

@Composable
private fun StyleGradientBackdrop(title: String) {
    val pair = remember(title) {
        val idx = (title.hashCode().absoluteValue) % StyleGradientPalettes.size
        StyleGradientPalettes[idx]
    }
    val topColor by animateColorAsState(pair.first, uiTween(420), label = "style_bg_top")
    val bottomColor by animateColorAsState(pair.second, uiTween(420), label = "style_bg_bottom")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
    )
}

@Composable
private fun DailyStyleVideoBackground(videoUrl: String?) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var videoSize by remember { mutableStateOf(VideoSize.UNKNOWN) }
    var isFirstFrameRendered by remember { mutableStateOf(false) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            // 仅作静默背景渲染，禁止抢占正在播放音乐的音频焦点
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                false
            )
            playWhenReady = true
        }
    }

    fun applyCenterCropTransform(view: TextureView?, size: VideoSize) {
        val tv = view ?: return
        if (size.width <= 0 || size.height <= 0 || tv.width <= 0 || tv.height <= 0) return
        val viewWidth = tv.width.toFloat()
        val viewHeight = tv.height.toFloat()
        val videoAspect = size.width.toFloat() / size.height.toFloat()
        val viewAspect = viewWidth / viewHeight
        val scaleX: Float
        val scaleY: Float
        if (videoAspect > viewAspect) {
            scaleX = videoAspect / viewAspect
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewAspect / videoAspect
        }
        val matrix = Matrix().apply {
            setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
        }
        tv.setTransform(matrix)
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(size: VideoSize) {
                videoSize = size
                applyCenterCropTransform(textureViewRef, size)
            }

            override fun onRenderedFirstFrame() {
                isFirstFrameRendered = true
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                isFirstFrameRendered = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.clearVideoTextureView(textureViewRef)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer, videoUrl) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> if (!videoUrl.isNullOrBlank()) exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(videoUrl) {
        isFirstFrameRendered = false
        if (videoUrl.isNullOrBlank()) {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        } else {
            exoPlayer.setMediaItem(MediaItem.fromUri(videoUrl))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    if (!videoUrl.isNullOrBlank()) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                        applyCenterCropTransform(this, videoSize)
                    }
                    textureViewRef = this
                    exoPlayer.setVideoTextureView(this)
                }
            },
            update = { view ->
                textureViewRef = view
                applyCenterCropTransform(view, videoSize)
            },
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isFirstFrameRendered) 1f else 0f)
        )
    }
}

@Composable
private fun StyleTopHeaderBar(
    tabs: List<DailyStyleHeaderTab>,
    selectedTabIndex: Int,
    onBack: () -> Unit,
    onSelectTab: (DailyStyleHeaderTab) -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedTabIndex) {
        if (selectedTabIndex in tabs.indices) {
            listState.animateScrollToItem(selectedTabIndex)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = MelodiaSpacing.xs, bottom = MelodiaSpacing.xs, end = MelodiaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MelodiaIconButton(onClick = onBack, modifier = Modifier.padding(start = MelodiaSpacing.xs)) {
            Icon(
                imageVector = MelodiaIcons.ArrowBack,
                contentDescription = "返回",
                tint = OverlayForeground
            )
        }
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = MelodiaSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(tabs, key = { _, tab -> "${tab.title}_${tab.startPageIndex}" }) { index, tab ->
                val isSelected = index == selectedTabIndex
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .pressable(MelodiaPress.Pill) { onSelectTab(tab) }
                        .clip(RoundedCornerShape(PillRadius))
                        .background(if (isSelected) OverlayForeground else OverlayGlass)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.title,
                        color = if (isSelected) Color.Black else OverlayForeground,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryPositionIndicator(
    current: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    if (total <= 1) return
    val trackHeight = 64.dp
    val thumbHeight = (64f / total).coerceAtLeast(10f).dp
    val maxOffset = trackHeight - thumbHeight
    val fraction = current.toFloat() / (total - 1).coerceAtLeast(1)

    Box(
        modifier = modifier
            .width(3.dp)
            .height(trackHeight)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f))
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(0, (maxOffset.toPx() * fraction).roundToInt()) }
                .fillMaxWidth()
                .height(thumbHeight)
                .clip(CircleShape)
                .background(OverlayForeground)
        )
    }
}

@Composable
private fun DailyStylePageOverlay(
    pageMeta: DailyStylePageMeta,
    pageState: DailyStylePageContentState,
    categoryTab: DailyStyleHeaderTab?,
    onPlayAll: () -> Unit,
    onPlaySongAt: (Int) -> Unit,
    onOpenMore: () -> Unit,
    onOpenAllSongs: () -> Unit,
    onRetryPage: () -> Unit
) {
    val subCounter = remember(pageMeta, categoryTab) {
        if (pageMeta.isMyStyle) {
            if (pageMeta.tagNames.isNotEmpty()) "当前组合" else "默认推荐"
        } else if (categoryTab != null && categoryTab.endPageIndex >= categoryTab.startPageIndex) {
            val pos = pageMeta.index - categoryTab.startPageIndex + 1
            val total = categoryTab.endPageIndex - categoryTab.startPageIndex + 1
            "${pageMeta.categoryName} · $pos / $total"
        } else {
            pageMeta.categoryName
        }
    }
    val headline = remember(pageMeta) {
        if (pageMeta.isMyStyle) {
            pageMeta.tagNames.takeIf { it.isNotEmpty() }?.joinToString(" · ") ?: "我的风格"
        } else {
            pageMeta.title
        }
    }
    val description = when (pageState) {
        DailyStylePageContentState.Idle, DailyStylePageContentState.Loading -> "正在为你挑选歌曲…"
        is DailyStylePageContentState.Error -> "加载失败，点击下方重试"
        is DailyStylePageContentState.Success -> {
            if (pageState.songs.isEmpty()) "该风格暂无推荐歌曲" else "今天为你挑了 ${pageState.songs.size} 首"
        }
    }
    val canPlay = pageState is DailyStylePageContentState.Success && pageState.songs.isNotEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.lg)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md)
        ) {
            // 中部信息 + 右侧竖排操作
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = MelodiaSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.xs)
                ) {
                    Text(
                        text = subCounter,
                        color = OverlaySubtle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = headline,
                        color = OverlayForeground,
                        fontSize = 28.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = description,
                        color = OverlaySubtle,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(
                                if (canPlay) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            )
                            .pressable(MelodiaPress.Icon, enabled = canPlay, onClick = onPlayAll),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MelodiaIcons.Play,
                            contentDescription = "播放全部",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(OverlayGlass)
                            .pressable(MelodiaPress.Icon, enabled = canPlay, onClick = onOpenMore),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MelodiaIcons.MoreVert,
                            contentDescription = "更多操作",
                            tint = if (canPlay) OverlayForeground else OverlaySubtle,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // 底部歌曲预览区
            when (pageState) {
                DailyStylePageContentState.Idle, DailyStylePageContentState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = OverlayForeground,
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp
                        )
                    }
                }
                is DailyStylePageContentState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(OverlayGlass)
                            .padding(MelodiaSpacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)
                    ) {
                        Text(
                            text = pageState.message,
                            color = OverlayForeground,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        MelodiaTextButton(onClick = onRetryPage) {
                            Text("重试", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                is DailyStylePageContentState.Success -> {
                    if (pageState.songs.isNotEmpty()) {
                        val previewSongs = pageState.songs.take(3)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(alpha = 0.36f))
                                .padding(vertical = MelodiaSpacing.xs)
                        ) {
                            previewSongs.forEachIndexed { idx, song ->
                                StylePreviewSongRow(
                                    song = song,
                                    onClick = { onPlaySongAt(idx) }
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressable(MelodiaPress.Row, onClick = onOpenAllSongs)
                                    .padding(horizontal = MelodiaSpacing.md, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "查看全部 ${pageState.songs.size} 首",
                                    color = OverlayForeground,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = MelodiaIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = OverlayForeground,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StylePreviewSongRow(
    song: DailySong,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(MelodiaPress.Row, onClick = onClick)
            .padding(horizontal = MelodiaSpacing.md, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val coverUrl = remember(song.al.picUrl) {
            val url = song.al.picUrl
            if (url.isNotBlank() && '?' !in url && ("126.net" in url || "163.com" in url)) "$url?param=120y120" else url
        }
        val placeholder = @Composable {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OverlayGlass),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MelodiaIcons.MusicNote,
                    contentDescription = null,
                    tint = OverlaySubtle,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(RadiusCompact))
        ) {
            if (coverUrl.isBlank()) {
                placeholder()
            } else {
                SubcomposeAsyncImage(
                    model = coverUrl,
                    contentDescription = song.name,
                    contentScale = ContentScale.Crop,
                    loading = { placeholder() },
                    error = { placeholder() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.name,
                color = OverlayForeground,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.ar.joinToString(" / ") { it.name },
                color = OverlaySubtle,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyStyleAllSongsSheet(
    title: String,
    songs: List<DailySong>,
    onSongClick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MelodiaColors.Background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        val nestedScrollConnection = rememberSheetExpandedUpwardLock(sheetState)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "$title · 共 ${songs.size} 首",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .nestedScroll(nestedScrollConnection),
                contentPadding = PaddingValues(bottom = MelodiaSpacing.md)
            ) {
                itemsIndexed(songs, key = { index, song -> "${song.id}_$index" }) { index, song ->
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
                        index = index + 1,
                        onClick = { onSongClick(index) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyStyleMoreSheet(
    title: String,
    songCount: Int,
    onAddToQueue: () -> Unit,
    onPlayNext: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MelodiaColors.Background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        val nestedScrollConnection = rememberSheetExpandedUpwardLock(sheetState)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = MelodiaSpacing.md)
        ) {
            Text(
                text = "$title · $songCount 首",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            StyleSheetOptionRow(
                icon = MelodiaIcons.PlaylistAdd,
                label = "全部添加到播放列表",
                onClick = onAddToQueue
            )
            StyleSheetOptionRow(
                icon = MelodiaIcons.Queue,
                label = "下一首播放",
                onClick = onPlayNext
            )
        }
    }
}

@Composable
private fun StyleSheetOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
private fun rememberSheetExpandedUpwardLock(sheetState: SheetState): NestedScrollConnection {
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
