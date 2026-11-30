package com.lin0721.linmusic.desktop.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.ui.icons.ChevronLeft
import com.lin0721.linmusic.core.ui.icons.ChevronRight
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.MoreHoriz
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.desktop.ui.components.DesktopMenu
import com.lin0721.linmusic.desktop.ui.components.DesktopTooltip
import com.lin0721.linmusic.desktop.ui.components.HoverReveal
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.SimpleMenuItem
import com.lin0721.linmusic.desktop.ui.playlist.PlayCircleButton
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.desktop.ui.track.TrackRow
import com.lin0721.linmusic.feature.home.data.DailySong
import com.lin0721.linmusic.feature.home.ui.DailyStyleCategoryTab
import com.lin0721.linmusic.feature.home.ui.DailyStylePageContentState
import com.lin0721.linmusic.feature.home.ui.DailyStylePageMeta
import com.lin0721.linmusic.feature.home.ui.DailyStyleUiState
import com.lin0721.linmusic.feature.home.ui.DailyStyleViewModel
import kotlin.math.abs

private val BannerHeight = 260.dp
private val EdgePadding = 24.dp
private const val BANNER_TRANSITION_MS = 200
internal const val WHEEL_THROTTLE_MS = 280L
private const val WHEEL_DELTA_THRESHOLD = 0.05f

// 桌面日推风格横幅渐变色板：按标签名哈希选取，深色基调保证浅色标题对比度
private val StyleBannerGradients: List<Pair<Color, Color>> = listOf(
    Color(0xFF4B2E83) to Color(0xFF1F1638),
    Color(0xFF1E4D6B) to Color(0xFF102436),
    Color(0xFF6B2D4B) to Color(0xFF2B1320),
    Color(0xFF255C4B) to Color(0xFF112922),
    Color(0xFF704224) to Color(0xFF2D1A10),
    Color(0xFF2E3F7A) to Color(0xFF151C38),
    Color(0xFF5D3566) to Color(0xFF241529)
)

internal fun styleBannerGradientColors(label: String): Pair<Color, Color> {
    val idx = (label.hashCode() and 0x7FFFFFFF) % StyleBannerGradients.size
    return StyleBannerGradients[idx]
}

// 节流判断：两次滚轮切页间隔达到阈值且滚动量有效时返回方向（1 下一页，-1 上一页，0 忽略）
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

@Composable
fun DailyStylePage(
    viewModel: DailyStyleViewModel,
    controller: PlaybackController,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val navigator = LocalDesktopNavigator.current

    when (val state = uiState) {
        DailyStyleUiState.Loading -> HomeTabLoading(modifier.fillMaxSize())
        DailyStyleUiState.LoginRequired -> DailyStyleStatusPlaceholder(
            message = "请先登录网易云账号后查看日推风格",
            actionLabel = "去登录",
            isPrimary = true,
            onAction = navigator.openLogin,
            modifier = modifier.fillMaxSize()
        )
        is DailyStyleUiState.Error -> DailyStyleStatusPlaceholder(
            message = state.message,
            actionLabel = "重试",
            isPrimary = false,
            onAction = viewModel::retry,
            modifier = modifier.fillMaxSize()
        )
        is DailyStyleUiState.Ready -> DailyStyleReadyContent(
            state = state,
            viewModel = viewModel,
            controller = controller,
            modifier = modifier
        )
    }
}

@Composable
private fun DailyStyleReadyContent(
    state: DailyStyleUiState.Ready,
    viewModel: DailyStyleViewModel,
    controller: PlaybackController,
    modifier: Modifier = Modifier
) {
    val pages = state.pages
    if (pages.isEmpty()) {
        DailyStyleStatusPlaceholder(
            message = "暂无可用的风格标签",
            actionLabel = "重试",
            isPrimary = false,
            onAction = viewModel::retry,
            modifier = modifier.fillMaxSize()
        )
        return
    }

    var currentPageIndex by rememberSaveable { mutableIntStateOf(0) }
    val safeIndex = currentPageIndex.coerceIn(0, pages.lastIndex)
    if (safeIndex != currentPageIndex) currentPageIndex = safeIndex

    LaunchedEffect(safeIndex) {
        viewModel.onPageSettled(safeIndex)
    }

    val currentPage = pages[safeIndex]
    val pageState = state.pageStates[safeIndex] ?: DailyStylePageContentState.Idle
    val nowPlaying by controller.nowPlaying.collectAsState()
    val listState = rememberLazyListState()

    val switchTo: (Int) -> Unit = { target ->
        val clamped = target.coerceIn(0, pages.lastIndex)
        if (clamped != currentPageIndex) currentPageIndex = clamped
    }

    HoverScrollbarBox(listState, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "banner") {
                DailyStyleBanner(
                    page = currentPage,
                    totalPages = pages.size,
                    categories = state.categories,
                    pageState = pageState,
                    onSelectPage = switchTo
                )
            }
            item(key = "actions") {
                DailyStyleActionRow(
                    canPlay = pageState is DailyStylePageContentState.Success && pageState.songs.isNotEmpty(),
                    onPlayAll = { viewModel.playPage(safeIndex) },
                    onAddToQueue = { viewModel.addPageToQueue(safeIndex) },
                    onPlayNext = { viewModel.playNextPage(safeIndex) }
                )
            }
            when (pageState) {
                DailyStylePageContentState.Idle,
                DailyStylePageContentState.Loading -> {
                    item(key = "page_loading") {
                        Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = DesktopColors.Accent)
                        }
                    }
                }
                is DailyStylePageContentState.Error -> {
                    item(key = "page_error") {
                        DailyStyleStatusPlaceholder(
                            message = pageState.message,
                            actionLabel = "重试",
                            isPrimary = false,
                            onAction = { viewModel.retryPage(safeIndex) },
                            modifier = Modifier.fillMaxWidth().height(220.dp)
                        )
                    }
                }
                is DailyStylePageContentState.Success -> {
                    if (pageState.songs.isEmpty()) {
                        item(key = "page_empty") {
                            Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                                Text("当前风格暂无推荐歌曲", color = DesktopColors.TextGray, fontSize = 14.sp)
                            }
                        }
                    } else {
                        item(key = "song_header") { DailyStyleColumnHeader() }
                        itemsIndexed(
                            items = pageState.songs,
                            key = { idx, song -> "style_${safeIndex}_${song.id}_$idx" }
                        ) { idx, song ->
                            val track = remember(song) { song.toTrack() }
                            TrackRow(
                                index = idx,
                                track = track,
                                qualitySongId = track.id.takeIf { it > 0L },
                                isCurrent = nowPlaying?.songId == track.id,
                                onPlay = { viewModel.playPage(safeIndex, idx) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DailyStyleBanner(
    page: DailyStylePageMeta,
    totalPages: Int,
    categories: List<DailyStyleCategoryTab>,
    pageState: DailyStylePageContentState,
    onSelectPage: (Int) -> Unit
) {
    val gradientKey = if (page.isMyStyle) "我的风格" else page.title
    val (targetTop, targetBottom) = remember(gradientKey) { styleBannerGradientColors(gradientKey) }
    val topColor by animateColorAsState(targetTop, tween(BANNER_TRANSITION_MS), label = "bannerTop")
    val bottomColor by animateColorAsState(targetBottom, tween(BANNER_TRANSITION_MS), label = "bannerBottom")

    var bannerHovered by remember { mutableStateOf(false) }
    var lastWheelSwitchMs by remember { mutableLongStateOf(0L) }
    val canGoPrev = page.index > 0
    val canGoNext = page.index < totalPages - 1

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(BannerHeight)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .focusable()
            .onPointerEvent(PointerEventType.Enter) { bannerHovered = true }
            .onPointerEvent(PointerEventType.Exit) { bannerHovered = false }
            .onPointerEvent(PointerEventType.Scroll) { event ->
                val delta = event.changes.firstOrNull()?.scrollDelta ?: return@onPointerEvent
                val now = System.currentTimeMillis()
                val step = resolveWheelPageStep(delta.x, delta.y, now, lastWheelSwitchMs)
                if (step != 0) {
                    lastWheelSwitchMs = now
                    onSelectPage(page.index + step)
                }
                event.changes.forEach { it.consume() }
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.DirectionLeft -> {
                        if (canGoPrev) onSelectPage(page.index - 1)
                        true
                    }
                    Key.DirectionRight -> {
                        if (canGoNext) onSelectPage(page.index + 1)
                        true
                    }
                    else -> false
                }
            }
    ) {
        // 顶部类别页签行
        LazyRow(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = EdgePadding, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "cat_my_style") {
                CategoryPillTab(
                    label = "我的风格",
                    selected = page.index == 0,
                    onClick = { onSelectPage(0) }
                )
            }
            items(categories, key = { it.categoryId }) { cat ->
                CategoryPillTab(
                    label = cat.categoryName,
                    selected = page.index in cat.startPageIndex..cat.endPageIndex,
                    onClick = { onSelectPage(cat.startPageIndex) }
                )
            }
        }

        // 中部风格信息，带轻量淡入与方向滑动过渡
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val dir = if (targetState.index >= initialState.index) 1 else -1
                (fadeIn(tween(BANNER_TRANSITION_MS)) +
                    slideInHorizontally(tween(BANNER_TRANSITION_MS)) { dir * it / 10 })
                    .togetherWith(
                        fadeOut(tween(150)) +
                            slideOutHorizontally(tween(150)) { -dir * it / 10 }
                    )
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 60.dp, end = 60.dp, bottom = 28.dp)
                .fillMaxWidth(),
            label = "dailyStyleBannerContent"
        ) { target ->
            val categoryLabel = if (target.isMyStyle) "我的风格" else target.categoryName
            val titleText = if (target.isMyStyle) {
                target.tagNames.takeIf { it.isNotEmpty() }?.joinToString(" · ") ?: "我的风格"
            } else {
                target.title
            }
            val descText = when (pageState) {
                is DailyStylePageContentState.Success -> "今天为你挑了 ${pageState.songs.size} 首"
                DailyStylePageContentState.Idle,
                DailyStylePageContentState.Loading -> "正在为你挑选歌曲…"
                is DailyStylePageContentState.Error -> "加载失败，请重试"
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "$categoryLabel · ${target.index + 1} / $totalPages",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = titleText,
                    color = Color.White,
                    fontSize = 36.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = descText,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 左右悬停切换箭头
        Box(Modifier.align(Alignment.CenterStart).padding(start = 12.dp)) {
            HoverReveal(revealed = bannerHovered && canGoPrev) {
                BannerArrowButton(
                    icon = MelodiaIcons.ChevronLeft,
                    description = "上一个风格",
                    enabled = canGoPrev,
                    onClick = { onSelectPage(page.index - 1) }
                )
            }
        }
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) {
            HoverReveal(revealed = bannerHovered && canGoNext) {
                BannerArrowButton(
                    icon = MelodiaIcons.ChevronRight,
                    description = "下一个风格",
                    enabled = canGoNext,
                    onClick = { onSelectPage(page.index + 1) }
                )
            }
        }
    }
}

@Composable
private fun CategoryPillTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (selected) 0.24f else 0.1f))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.8f),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun BannerArrowButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    DesktopTooltip(description) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, description, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun DailyStyleActionRow(
    canPlay: Boolean,
    onPlayAll: () -> Unit,
    onAddToQueue: () -> Unit,
    onPlayNext: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = EdgePadding, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayCircleButton(
            size = 48.dp,
            iconSize = 22.dp,
            isPlaying = false,
            onClick = { if (canPlay) onPlayAll() }
        )
        Box {
            DesktopTooltip("更多") {
                IconButton(onClick = { if (canPlay) menuOpen = true }, enabled = canPlay) {
                    Icon(
                        MelodiaIcons.MoreHoriz,
                        contentDescription = "更多",
                        tint = if (canPlay) DesktopColors.TextGray else DesktopColors.TextDisabled,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            DesktopMenu(expanded = menuOpen, onDismiss = { menuOpen = false }) {
                SimpleMenuItem(
                    text = "全部添加到播放列表",
                    icon = MelodiaIcons.PlaylistAdd,
                    onClick = {
                        menuOpen = false
                        onAddToQueue()
                    }
                )
                SimpleMenuItem(
                    text = "下一首播放",
                    icon = MelodiaIcons.Queue,
                    onClick = {
                        menuOpen = false
                        onPlayNext()
                    }
                )
            }
        }
    }
}

@Composable
private fun DailyStyleColumnHeader() {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("#", color = DesktopColors.TextGray, fontSize = 12.sp, modifier = Modifier.width(32.dp))
            Spacer(Modifier.width(56.dp))
            Text("标题", color = DesktopColors.TextGray, fontSize = 12.sp, modifier = Modifier.weight(0.45f).padding(start = 12.dp))
            Text("专辑", color = DesktopColors.TextGray, fontSize = 12.sp, modifier = Modifier.weight(0.35f).padding(horizontal = 12.dp))
            Spacer(Modifier.width(32.dp))
            Text("时长", color = DesktopColors.TextGray, fontSize = 12.sp, modifier = Modifier.width(48.dp))
        }
        HorizontalDivider(color = DesktopColors.Divider)
    }
}

@Composable
private fun DailyStyleStatusPlaceholder(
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
