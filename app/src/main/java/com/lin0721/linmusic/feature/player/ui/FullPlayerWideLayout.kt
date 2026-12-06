package com.lin0721.linmusic.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.player.domain.LyricLine
import com.lin0721.linmusic.core.plugin.LayoutLyricsPadding
import com.lin0721.linmusic.core.plugin.LayoutLyricsStyle
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.PillRadius
import com.lin0721.linmusic.core.ui.theme.uiEnter
import com.lin0721.linmusic.core.ui.theme.uiExit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ChevronUp

private val LeftColumnMaxWidth = 420.dp
private val LeftColumnStartPadding = 48.dp
private val ColumnGap = 56.dp
private val RightColumnEndPadding = 24.dp
private val NoLyricsHeight = 56.dp

// 手动滚动歌词松手后停留多久再回到当前行，与全屏歌词页一致
internal const val LYRICS_RESUME_DELAY_MS = 3000L
private const val DEFAULT_LEFT_FRACTION = 0.4f
private const val DEFAULT_LYRICS_MAX_WIDTH = 760f

private const val WIDE_LYRICS_KEY = "wide_lyrics"
private const val WIDE_BOTTOM_SPACER_KEY = "wide_bottom_spacer"

// 平板横屏全屏播放器：左栏封面与播放控件固定不动；右栏可整体滚动，第一屏是歌词，往下接信息卡片网格。
// 按下点落在某行歌词文字上再拖动时滚动歌词，其余位置拖动滚动整栏
@Composable
fun FullPlayerWideLayout(
    sourceBar: @Composable (Modifier) -> Unit,
    cover: @Composable (Modifier) -> Unit,
    playbackControls: @Composable ColumnScope.() -> Unit,
    lyrics: List<LyricLine>,
    isLyricsLoading: Boolean,
    currentLyricIndex: Int,
    activeLyricIndices: Set<Int> = emptySet(),
    highlightColor: Color,
    lyricColors: PluginLyricColors = PluginLyricColors(),
    currentPositionProvider: () -> Long,
    isPlaying: Boolean,
    onLyricClick: (LyricLine) -> Unit,
    onSeek: (Long) -> Unit = {},
    onLyricsVisibleChange: (Boolean) -> Unit,
    infoCards: LazyListScope.() -> Unit,
    modifier: Modifier = Modifier,
    // 插件布局：替换左栏的封面与播放控件，leftFraction 为左栏宽度占比
    pluginLeftColumn: (@Composable () -> Unit)? = null,
    leftFraction: Float? = null,
    // 插件去掉宿主顶栏时为假；overlay 在整页左上角补收起按钮等
    showSourceBar: Boolean = true,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
    // 右栏歌词的插件排版，以及信息卡片开关
    lyricsStyle: LayoutLyricsStyle? = null,
    lyricsPadding: LayoutLyricsPadding? = null,
    lyricsMaxWidth: Float? = null,
    showCards: Boolean = true
) {
    val left = leftFraction ?: DEFAULT_LEFT_FRACTION
    Box(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (showSourceBar) sourceBar(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = MelodiaSpacing.lg)
                .padding(top = MelodiaSpacing.md)
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = MelodiaSpacing.sm, bottom = MelodiaSpacing.md)
        ) {
            Box(
                modifier = Modifier
                    .weight(left)
                    .fillMaxHeight()
                    .padding(start = LeftColumnStartPadding),
                contentAlignment = Alignment.Center
            ) {
                if (pluginLeftColumn != null) {
                    Box(modifier = Modifier.widthIn(max = LeftColumnMaxWidth).fillMaxSize()) {
                        pluginLeftColumn()
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = LeftColumnMaxWidth)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        // 封面取栏宽与扣掉控件后剩余高度中较小者，控件区始终完整可见
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            cover(Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true))
                        }
                        Spacer(modifier = Modifier.height(MelodiaSpacing.md))
                        playbackControls()
                    }
                }
            }
            Spacer(modifier = Modifier.width(ColumnGap))
            WideRightColumn(
                lyrics = lyrics,
                isLyricsLoading = isLyricsLoading,
                currentLyricIndex = currentLyricIndex,
                activeLyricIndices = activeLyricIndices,
                highlightColor = highlightColor,
                lyricColors = lyricColors,
                currentPositionProvider = currentPositionProvider,
                isPlaying = isPlaying,
                onLyricClick = onLyricClick,
                onSeek = onSeek,
                onLyricsVisibleChange = onLyricsVisibleChange,
                infoCards = infoCards,
                lyricsStyle = lyricsStyle,
                lyricsPadding = lyricsPadding,
                lyricsMaxWidth = lyricsMaxWidth,
                showCards = showCards,
                modifier = Modifier
                    .weight(1f - left)
                    .fillMaxHeight()
                    .padding(end = RightColumnEndPadding)
            )
        }
    }
    overlay?.invoke(this)
    }
}

@Composable
private fun WideRightColumn(
    lyrics: List<LyricLine>,
    isLyricsLoading: Boolean,
    currentLyricIndex: Int,
    activeLyricIndices: Set<Int> = emptySet(),
    highlightColor: Color,
    lyricColors: PluginLyricColors = PluginLyricColors(),
    currentPositionProvider: () -> Long,
    isPlaying: Boolean,
    onLyricClick: (LyricLine) -> Unit,
    onSeek: (Long) -> Unit = {},
    onLyricsVisibleChange: (Boolean) -> Unit,
    infoCards: LazyListScope.() -> Unit,
    lyricsStyle: LayoutLyricsStyle? = null,
    lyricsPadding: LayoutLyricsPadding? = null,
    lyricsMaxWidth: Float? = null,
    showCards: Boolean = true,
    modifier: Modifier = Modifier
) {
    val motion = LocalUiMotion.current
    val lyricsSettings = rememberLyricsDisplaySettings()

    val scope = rememberCoroutineScope()
    val columnState = rememberLazyListState()
    val lyricsListState = rememberLazyListState()
    val lyricsFling = ScrollableDefaults.flingBehavior()
    var lyricsViewportPx by remember { mutableFloatStateOf(0f) }
    var isUserScrollingLyrics by remember { mutableStateOf(false) }
    var resumeJob by remember { mutableStateOf<Job?>(null) }
    val isPlayingState = rememberUpdatedState(isPlaying)

    // 每行歌词文字的实际范围（根坐标），按下时据此判断拖动交给歌词还是整栏
    val lineTextBounds = remember { HashMap<Int, Rect>() }
    var lyricsOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    val isPureMusic = lyrics.size == 1 && lyrics[0].text == "纯音乐"
    val hasLyrics = lyrics.isNotEmpty() && !isPureMusic

    LaunchedEffect(isPlaying) {
        if (isPlaying && isUserScrollingLyrics) isUserScrollingLyrics = false
        if (!isPlaying) resumeJob?.cancel()
    }

    // 整栏滚到顶后剩余的下拉量在此吃掉，不再冒泡给播放器宿主触发下拉收起；收起走顶部下拉箭头
    val blockDragToClose = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
        }
    }

    val showBackToLyrics by remember(hasLyrics) {
        derivedStateOf { hasLyrics && columnState.firstVisibleItemIndex > 0 }
    }

    Box(modifier = modifier.nestedScroll(blockDragToClose)) {
        // 不用 contentPadding 留底：fillParentMaxHeight 会扣掉内边距，歌词区变矮后首张卡片会从底部露出一截
        LazyColumn(
            state = columnState,
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = WIDE_LYRICS_KEY) {
                DisposableEffect(Unit) {
                    onLyricsVisibleChange(true)
                    onDispose { onLyricsVisibleChange(false) }
                }
                when {
                    isLyricsLoading || hasLyrics -> Column(
                        modifier = Modifier
                            .fillParentMaxHeight()
                            .fillMaxWidth()
                            .padding(start = (lyricsPadding?.start ?: 0f).dp, end = (lyricsPadding?.end ?: 0f).dp)
                            .onGloballyPositioned { lyricsOriginInRoot = it.positionInRoot() }
                            .pointerInput(lyricsListState) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val downInRoot = down.position + lyricsOriginInRoot
                                    if (lineTextBounds.values.none { it.contains(downInRoot) }) return@awaitEachGesture

                                    val velocityTracker = VelocityTracker()
                                    velocityTracker.addPointerInputChange(down)
                                    var slopOvershoot = 0f
                                    val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                                        change.consume()
                                        slopOvershoot = overSlop
                                    } ?: return@awaitEachGesture

                                    resumeJob?.cancel()
                                    isUserScrollingLyrics = true
                                    lyricsListState.dispatchRawDelta(-slopOvershoot)
                                    verticalDrag(drag.id) { change ->
                                        velocityTracker.addPointerInputChange(change)
                                        lyricsListState.dispatchRawDelta(-change.positionChange().y)
                                        change.consume()
                                    }
                                    val velocityY = velocityTracker.calculateVelocity().y
                                    scope.launch {
                                        lyricsListState.scroll {
                                            with(lyricsFling) { performFling(-velocityY) }
                                        }
                                    }
                                    if (isPlayingState.value) {
                                        resumeJob = scope.launch {
                                            delay(LYRICS_RESUME_DELAY_MS)
                                            isUserScrollingLyrics = false
                                        }
                                    }
                                }
                            }
                    ) {
                        FullScreenLyricsList(
                            lyrics = lyrics,
                            currentIndex = currentLyricIndex,
                            activeIndices = activeLyricIndices,
                            isLoading = isLyricsLoading,
                            isUserScrolling = isUserScrollingLyrics,
                            highlightColor = lyricColors.unsung ?: highlightColor,
                            lyricsStyle = lyricsStyle,
                            maxContentWidth = (lyricsMaxWidth ?: DEFAULT_LYRICS_MAX_WIDTH).dp,
                            sungColor = lyricColors.sung,
                            harmonySungColor = lyricColors.harmonySung,
                            harmonyUnsungColor = lyricColors.harmonyUnsung,
                            translationColor = lyricColors.translation,
                            romanizationColor = lyricColors.romanization,
                            currentPositionProvider = currentPositionProvider,
                            lazyListState = lyricsListState,
                            viewportHeightPx = lyricsViewportPx,
                            onViewportHeightChange = { lyricsViewportPx = it },
                            gestureModifier = Modifier,
                            fontSize = lyricsSettings.fontSize,
                            alignment = lyricsSettings.alignment,
                            secondaryMode = lyricsSettings.secondaryMode,
                            lineSpacing = lyricsSettings.lineSpacing,
                            secondarySpacing = lyricsSettings.secondarySpacing,
                            advancedKaraokeEffect = lyricsSettings.karaokeAdvanced,
                            springScrollEnabled = lyricsSettings.springScroll,
                            isPlaying = isPlaying,
                            showSeekGuide = true,
                            userScrollEnabled = false,
                            onLineTextBounds = { index, bounds -> lineTextBounds[index] = bounds },
                            onSeek = { timeMs ->
                                resumeJob?.cancel()
                                isUserScrollingLyrics = false
                                onSeek(timeMs)
                            },
                            onLyricClick = { line ->
                                resumeJob?.cancel()
                                isUserScrollingLyrics = false
                                onLyricClick(line)
                            }
                        )
                    }
                    else -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(NoLyricsHeight)
                            .padding(horizontal = MelodiaSpacing.md),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        val lyricsStrings = S.player.lyrics
                        Text(
                            text = if (isPureMusic) lyricsStrings.pureMusicEnjoy else lyricsStrings.noLyrics,
                            color = highlightColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (showCards) {
                infoCards()
                item(key = WIDE_BOTTOM_SPACER_KEY) {
                    Spacer(modifier = Modifier.height(MelodiaSpacing.lg))
                }
            }
        }

        AnimatedVisibility(
            visible = showBackToLyrics,
            enter = uiEnter(fadeIn()),
            exit = uiExit(fadeOut()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = MelodiaSpacing.sm)
        ) {
            Surface(
                color = MelodiaColors.Overlay.copy(alpha = 0.16f),
                shape = RoundedCornerShape(PillRadius),
                modifier = Modifier.pressable(MelodiaPress.Pill) {
                    scope.launch { motion.scrollToItem(columnState, 0) }
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = MelodiaSpacing.md, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = MelodiaIcons.ChevronUp,
                        contentDescription = null,
                        tint = MelodiaColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(MelodiaSpacing.xs))
                    Text(text = S.player.lyrics.backToLyrics, color = MelodiaColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
