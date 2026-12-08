package com.lin0721.linmusic.desktop.ui.lyricsview

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.MaskFilter
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.model.Album
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.player.NowPlaying
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueSourceDestination
import com.lin0721.linmusic.core.player.SimilarRoamingController
import com.lin0721.linmusic.core.player.resolveQueueSourceDestination
import com.lin0721.linmusic.core.player.domain.LyricLine
import com.lin0721.linmusic.core.ui.font.LocalMelodiaFonts
import com.lin0721.linmusic.core.plugin.HostAction
import com.lin0721.linmusic.core.plugin.LYRICS_SETTINGS
import com.lin0721.linmusic.core.plugin.LayoutAction
import com.lin0721.linmusic.core.plugin.LayoutAlign
import com.lin0721.linmusic.core.plugin.LayoutLyricsStyle
import com.lin0721.linmusic.core.plugin.LayoutNodeType
import com.lin0721.linmusic.core.plugin.LocalLayoutCoverColors
import com.lin0721.linmusic.core.plugin.LocalLayoutEnvironment
import com.lin0721.linmusic.core.plugin.LocalPlayerLayouts
import com.lin0721.linmusic.core.plugin.PlayerLayoutArea
import com.lin0721.linmusic.core.plugin.PlayerLayoutSpec
import com.lin0721.linmusic.core.plugin.PlayerLayoutView
import com.lin0721.linmusic.core.plugin.layoutShape
import com.lin0721.linmusic.core.plugin.resolve
import com.lin0721.linmusic.desktop.player.DesktopPlaybackController
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.nowplaying.rememberLayoutCoverColors
import com.lin0721.linmusic.desktop.ui.player.PlayerBarParts
import com.lin0721.linmusic.desktop.ui.player.VolumeControl
import com.lin0721.linmusic.desktop.ui.player.rememberPlaybackParts
import androidx.compose.runtime.CompositionLocalProvider
import com.lin0721.linmusic.core.share.ShareCardKind
import com.lin0721.linmusic.core.player.domain.lyricLineKey
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.ui.theme.canvasBackdrop
import com.lin0721.linmusic.core.ui.theme.playerBackdrop
import com.lin0721.linmusic.desktop.data.DesktopPreferences
import com.lin0721.linmusic.desktop.ui.components.DesktopTooltip
import com.lin0721.linmusic.desktop.ui.components.LocalUiMotion
import com.lin0721.linmusic.desktop.ui.components.uiEnter
import com.lin0721.linmusic.desktop.ui.components.uiExit
import com.lin0721.linmusic.desktop.ui.components.uiTween
import com.lin0721.linmusic.desktop.ui.nowplaying.NowPlayingMoreMenu
import com.lin0721.linmusic.desktop.ui.nowplaying.rememberCoverBase
import com.lin0721.linmusic.desktop.ui.nowplaying.verticalEdgeFade
import com.lin0721.linmusic.desktop.ui.palette.ImmersiveColors
import com.lin0721.linmusic.desktop.ui.palette.ImmersiveSurface
import com.lin0721.linmusic.desktop.ui.palette.LocalImmersiveColors
import com.lin0721.linmusic.desktop.ui.palette.rememberLyricsViewColors
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.shell.LocalWindowDragArea
import com.lin0721.linmusic.desktop.ui.shell.openQueueSource
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.desktop.ui.theme.DesktopDimens
import com.lin0721.linmusic.desktop.ui.track.artistLinks
import com.lin0721.linmusic.feature.player.presentation.LyricSpringEngine
import com.lin0721.linmusic.feature.player.presentation.LyricsPlaceholder
import com.lin0721.linmusic.feature.player.presentation.hasSecondaryText
import com.lin0721.linmusic.feature.player.presentation.isActiveLine
import com.lin0721.linmusic.feature.player.presentation.lyricsPlaceholder
import com.lin0721.linmusic.feature.player.presentation.secondaryText
import com.lin0721.linmusic.feature.player.ui.PlayerViewModel
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ChevronRight
import com.lin0721.linmusic.core.ui.icons.CloseFullscreen
import com.lin0721.linmusic.core.ui.icons.Fullscreen
import com.lin0721.linmusic.core.ui.icons.FullscreenExit
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.core.ui.icons.Tune

internal const val LYRICS_OVERLAY_SLIDE_MS = 300
private const val LYRICS_READY_TIMEOUT_MS = 1_500L
private const val NO_LYRICS_SETTLE_MS = 800L
private const val LYRICS_FADE_MS = 300
private const val RESUME_FOLLOW_MS = 3_000L
private const val AUTO_HIDE_MS = 5_000L
private const val HEADER_FADE_MS = 200
internal const val CHROME_ANIM_MS = 250
private const val MOVE_THRESHOLD_PX = 2f
private const val BLUR_FULL_DISTANCE = 3

// 当前行落在视口自上而下的这个比例处
private const val ANCHOR_FRACTION = 0.38f

// 歌词列占整体宽度的比例，居中
private const val COLUMN_WIDTH_FRACTION = 0.72f
private val EdgeFade = 48.dp
private val LightTopTintHeight = 360.dp
private val HeaderButtonSize = 32.dp
private val HeaderTopPadding = 16.dp
// 歌名行底边：阴影到此为止，歌词区也从这里起算（与顶栏下半部分重叠）
private val HeaderTitleRowBottom = HeaderTopPadding + HeaderButtonSize
private val InactiveColor: Color @Composable @ReadOnlyComposable get() = LocalImmersiveColors.current.let { if (it.onLight) it.inactive else it.content.copy(alpha = 0.55f) }

// 覆盖在标题栏与播放栏之间整个工作区的全屏歌词界面；不透明底并吞掉点击，收起后原样露出下层
@Composable
fun LyricsViewOverlay(
    state: LyricsViewState,
    controller: PlaybackController,
    playerViewModel: PlayerViewModel,
    settingsPreferences: SettingsPreferences,
    desktopPreferences: DesktopPreferences,
    isFullscreen: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state.isOpen,
        modifier = modifier,
        enter = uiEnter(slideInHorizontally(slideSpec()) { it }),
        exit = uiExit(slideOutHorizontally(slideSpec()) { it })
    ) {
        val nowPlaying by controller.nowPlaying.collectAsState()
        val track = nowPlaying ?: return@AnimatedVisibility
        val currentIndex by controller.currentIndex.collectAsState()
        val detail by playerViewModel.songDetailState.collectAsState()
        val primaryIndex by playerViewModel.primaryLyricIndex.collectAsState()
        val activeIndices by playerViewModel.activeLyricIndices.collectAsState()
        val isPlaying by controller.isPlaying.collectAsState()
        val clock = rememberLyricClock(controller)
        // 详情属于当前曲目时才可跳转，切歌瞬间的旧详情不能指向上一首的专辑
        val ownDetail = detail.songDetail?.takeIf { it.id == track.songId }
        val album = ownDetail?.al?.takeIf { it.id > 0 && it.name.isNotBlank() }
        val artists = if (ownDetail != null) detail.artists.map { Artist(id = it.artistId, name = it.artistName) } else emptyList()
        val (settings, actions) = rememberLyricsViewSettings(settingsPreferences, desktopPreferences)
        val pluginSpec = LocalPlayerLayouts.current[PlayerLayoutArea.DESKTOP_LYRICS_VIEW]
        val plugin = pluginSpec?.let { LyricsPlugin(it, rememberPlaybackParts(controller, playerViewModel)) }
        val fullBleed = plugin?.spec?.frame?.backdrop != null
        DisposableEffect(fullBleed) {
            state.fullBleed = fullBleed
            onDispose { state.fullBleed = false }
        }
        val desktopController = controller as? DesktopPlaybackController
        val rawVolume = desktopController?.volume?.collectAsState()?.value
        val volume = rawVolume?.takeIf { it >= 0 }
        val lastAudibleVolume = desktopController?.lastAudibleVolume?.collectAsState()?.value ?: 0
        LyricsViewContent(
            plugin = plugin,
            controller = controller,
            playerViewModel = playerViewModel,
            track = track,
            currentIndex = currentIndex,
            lines = detail.lyrics,
            isLoading = detail.isLyricsLoading,
            primaryIndex = primaryIndex,
            activeIndices = activeIndices,
            settings = settings,
            actions = actions,
            isPlaying = isPlaying,
            clock = clock,
            isFullscreen = isFullscreen,
            controlsHidden = state.controlsHidden,
            onControlsHiddenChange = { state.controlsHidden = it },
            pointerInWindow = state.pointerInWindow,
            album = album,
            artists = artists,
            volume = volume,
            lastAudibleVolume = lastAudibleVolume,
            onVolumeChange = { desktopController?.setVolume(it) },
            onSeek = playerViewModel::seekToTime,
            onToggleFullscreen = state::toggleFullscreen,
            onClose = onClose
        )
    }
}

private fun slideSpec() = tween<IntOffset>(LYRICS_OVERLAY_SLIDE_MS, easing = FastOutSlowInEasing)

private data class LyricsPage(
    val trackKey: String,
    val track: NowPlaying,
    val queueIndex: Int,
    val lines: List<LyricLine>,
    val isLoading: Boolean
)

private fun trackKey(track: NowPlaying): String =
    track.songId?.toString() ?: track.mediaId.ifBlank { "${track.title}|${track.artist}" }

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LyricsViewContent(
    controller: PlaybackController,
    playerViewModel: PlayerViewModel,
    track: NowPlaying,
    currentIndex: Int,
    lines: List<LyricLine>,
    isLoading: Boolean,
    primaryIndex: Int,
    activeIndices: Set<Int>,
    settings: LyricsViewSettings,
    actions: LyricsViewSettingsActions,
    isPlaying: Boolean,
    clock: () -> Long,
    isFullscreen: Boolean,
    controlsHidden: Boolean,
    onControlsHiddenChange: (Boolean) -> Unit,
    pointerInWindow: Boolean,
    album: Album?,
    artists: List<Artist>,
    onSeek: (Long) -> Unit,
    onToggleFullscreen: () -> Unit,
    onClose: () -> Unit,
    plugin: LyricsPlugin? = null,
    volume: Int? = null,
    lastAudibleVolume: Int = 0,
    onVolumeChange: (Int) -> Unit = {}
) {
    // 深色与移动端全屏歌词同一配方；浅色下封面浅调铺底配深字
    val base = rememberCoverBase(track.artworkUri)
    val immersive = rememberLyricsViewColors(base)
    val hasTranslation = remember(lines) { hasSecondaryText(lines, "translation") }
    val hasRoma = remember(lines) { hasSecondaryText(lines, "roma") }
    val playSource by controller.playSource.collectAsState()
    val playContext by controller.playContext.collectAsState()
    val currentQueueItem by controller.currentQueueItem.collectAsState()
    val sourceDestination = remember(playSource, playContext, currentQueueItem) {
        if (playContext == PlaybackController.CONTEXT_PERSONAL_FM ||
            playContext == PlaybackController.CONTEXT_INTELLIGENCE ||
            playContext == SimilarRoamingController.CONTEXT_ROAMING
        ) {
            null
        } else {
            resolveQueueSourceDestination(playSource, playContext, currentQueueItem)
        }
    }

    var settingsOpen by remember { mutableStateOf(false) }
    // 右键更多菜单的窗口坐标
    var moreMenuAnchor by remember { mutableStateOf<Offset?>(null) }
    val keepControlsVisible = settingsOpen || moreMenuAnchor != null
    var moveTick by remember { mutableIntStateOf(0) }
    // 点击空白处手动收起后，鼠标移动不再唤出，只能再点一次
    var manuallyHidden by remember { mutableStateOf(false) }
    // 鼠标移回窗口时无条件恢复
    LaunchedEffect(pointerInWindow) { if (pointerInWindow) manuallyHidden = false }
    // 开启自动隐藏后，鼠标 5 秒没有动作或移出窗口就收起全部控件；设置或更多菜单打开期间保持显示
    // 整窗背景的插件歌词页没有标题栏可退，控件始终随闲置自动收起
    val autoHideControls = settings.autoHideControls || plugin?.spec?.frame?.backdrop != null
    LaunchedEffect(autoHideControls, keepControlsVisible, moveTick, manuallyHidden, pointerInWindow) {
        if (!autoHideControls) manuallyHidden = false
        if (autoHideControls && !keepControlsVisible && (!pointerInWindow || manuallyHidden)) {
            onControlsHiddenChange(true)
            return@LaunchedEffect
        }
        onControlsHiddenChange(false)
        if (autoHideControls && !keepControlsVisible) {
            delay(AUTO_HIDE_MS)
            onControlsHiddenChange(true)
        }
    }

    // 切歌后 lyrics 仍是上一首的，等新歌词到达（引用变化或加载结束）再换页，超时兜底
    val currentTrackKey = trackKey(track)
    var page by remember { mutableStateOf(LyricsPage(currentTrackKey, track, currentIndex, lines, isLoading)) }
    var sawLoading by remember(currentTrackKey) { mutableStateOf(isLoading) }
    val latestPage by rememberUpdatedState(LyricsPage(currentTrackKey, track, currentIndex, lines, isLoading))
    LaunchedEffect(currentTrackKey, lines, isLoading, currentIndex) {
        if (isLoading) sawLoading = true
        // 插件页切歌后歌词清空但还没开始加载时，先留着上一页，等新歌词到达再换
        val clearedBeforeLoad = plugin != null && lines.isEmpty() && !isLoading && !sawLoading && page.trackKey != currentTrackKey
        if (!clearedBeforeLoad && (page.trackKey == currentTrackKey || lines !== page.lines || (sawLoading && !isLoading))) {
            page = LyricsPage(currentTrackKey, track, currentIndex, lines, isLoading)
        }
    }
    LaunchedEffect(currentTrackKey) {
        if (page.trackKey == currentTrackKey) return@LaunchedEffect
        delay(LYRICS_READY_TIMEOUT_MS)
        page = latestPage
    }

    var listScrolledUnderHeader by remember { mutableStateOf(false) }
    val showHeaderShadow = listScrolledUnderHeader && lyricsPlaceholder(page.lines, page.isLoading) == null
    val headerShadowAlpha by animateFloatAsState(if (showHeaderShadow) 1f else 0f, uiTween(HEADER_FADE_MS), label = "lyricsHeaderShadow")

    // 沉浸态没有标题栏与播放栏的间隙，上下补一圈与左右一致的边
    val verticalGap by animateDpAsState(if (controlsHidden) DesktopDimens.PaneGap else 0.dp, uiTween(CHROME_ANIM_MS), label = "lyricsVerticalGap")
    val headerInset by animateDpAsState(if (controlsHidden) 0.dp else HeaderTitleRowBottom, uiTween(CHROME_ANIM_MS), label = "lyricsHeaderInset")
    // 布局变化会合成同位置的移动事件，按窗口坐标过滤掉没有真实位移的移动
    var boxOrigin by remember { mutableStateOf(Offset.Zero) }
    var lastPointer by remember { mutableStateOf(Offset.Unspecified) }

    val windowBackground = DesktopColors.WindowBackground
    val fullBleed = plugin?.spec?.frame?.backdrop != null
    ImmersiveSurface(immersive) {
        Box(
            // 先铺窗口底色再留边，边里不会露出下层的侧栏和面板；圆角裁切在滑动容器外层；整窗背景不留边不裁角
            Modifier.fillMaxSize().canvasBackdrop(windowBackground)
                .then(if (fullBleed) Modifier else Modifier.padding(horizontal = DesktopDimens.PaneGap, vertical = verticalGap))
                .clip(if (fullBleed) RectangleShape else RoundedCornerShape(DesktopDimens.PaneRadius))
                .onGloballyPositioned { boxOrigin = it.positionInWindow() }
                .onPointerEvent(PointerEventType.Scroll) { if (!manuallyHidden) moveTick++ }
                .onPointerEvent(PointerEventType.Move) { event ->
                    val change = event.changes.firstOrNull() ?: return@onPointerEvent
                    val position = boxOrigin + change.position
                    if (lastPointer == Offset.Unspecified || (position - lastPointer).getDistance() > MOVE_THRESHOLD_PX) {
                        lastPointer = position
                        if (!manuallyHidden) moveTick++
                    }
                }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    if (autoHideControls) {
                        manuallyHidden = !controlsHidden
                        moveTick++
                    }
                }
        ) {
            val motion = LocalUiMotion.current
            val renderLyricsBody: @Composable (LyricsPage, Boolean, Modifier) -> Unit = { shown, isCurrentPage, bodyModifier ->
                Box(bodyModifier) {
                    when (lyricsPlaceholder(shown.lines, shown.isLoading)) {
                        LyricsPlaceholder.Loading -> CircularProgressIndicator(
                            color = LocalImmersiveColors.current.content,
                            modifier = Modifier.align(Alignment.Center).size(28.dp),
                            strokeWidth = 2.dp
                        )
                        LyricsPlaceholder.Empty -> Placeholder(S.player.lyrics.noLyrics)
                        LyricsPlaceholder.PureMusic -> Placeholder(S.player.lyrics.pureMusicEnjoy)
                        null -> LyricsList(
                            lines = shown.lines,
                            primaryIndex = if (isCurrentPage) primaryIndex else -1,
                            activeIndices = if (isCurrentPage) activeIndices else emptySet(),
                            settings = settings,
                            isPlaying = isPlaying,
                            clock = clock,
                            onSeek = onSeek,
                            frozen = !isCurrentPage,
                            onScrolledUnderHeaderChange = { listScrolledUnderHeader = it },
                            lyricsStyle = plugin?.spec?.frame?.lyricsStyle
                        )
                    }
                }
            }
            val lyricsAnimatedContent: @Composable (Modifier, Boolean) -> Unit = { areaModifier, standalonePage ->
                AnimatedContent(
                    targetState = page,
                    modifier = areaModifier,
                    transitionSpec = {
                        // 插件布局里歌词只占一块区域，横滑会盖到相邻的封面与控件上，改成淡入淡出
                        if (plugin != null) return@AnimatedContent motion.transform(
                            ContentTransform(fadeIn(motion.tween(LYRICS_FADE_MS)), fadeOut(motion.tween(LYRICS_FADE_MS)), sizeTransform = null)
                        )
                        // 返回上一首（队列索引变小）从左滑入，其余从右滑入
                        val forward = targetState.queueIndex < 0 || initialState.queueIndex < 0 || targetState.queueIndex >= initialState.queueIndex
                        val enterOffset: (Int) -> Int = if (forward) { { it } } else { { -it } }
                        val exitOffset: (Int) -> Int = if (forward) { { -it } } else { { it } }
                        motion.transform(
                            ContentTransform(
                                slideInHorizontally(slideSpec(), enterOffset),
                                slideOutHorizontally(slideSpec(), exitOffset),
                                sizeTransform = null
                            )
                        )
                    },
                    contentKey = { it.trackKey },
                    label = "lyricsPage"
                ) { shown ->
                    // 非当前曲目的页（滑出中或等待新歌词）不跟随新歌进度，也不提供专辑/歌手跳转
                    val isCurrentPage = shown.trackKey == currentTrackKey
                    if (!standalonePage) {
                        renderLyricsBody(shown, isCurrentPage, Modifier.fillMaxSize())
                    } else {
                        val pageBase = rememberCoverBase(shown.track.artworkUri)
                        val pageImmersive = rememberLyricsViewColors(pageBase)
                        ImmersiveSurface(pageImmersive) {
                            Box(Modifier.fillMaxSize().immersiveBackdrop(pageImmersive)) {
                                renderLyricsBody(shown, isCurrentPage, Modifier.fillMaxSize().padding(top = headerInset))
                                AnimatedVisibility(
                                    visible = !controlsHidden,
                                    modifier = Modifier.align(Alignment.TopCenter),
                                    enter = fadeIn(uiTween(HEADER_FADE_MS)),
                                    exit = fadeOut(uiTween(HEADER_FADE_MS))
                                ) {
                                    HeaderTrackInfo(
                                        track = shown.track,
                                        album = if (isCurrentPage) album else null,
                                        artists = if (isCurrentPage) artists else emptyList(),
                                        sourceDestination = if (isCurrentPage) sourceDestination else null,
                                        onClose = onClose,
                                        modifier = Modifier.drawBehind {
                                            if (headerShadowAlpha <= 0f) return@drawBehind
                                            // 阴影从顶边压到歌名行底部，越靠近顶边越深；歌词滚到顶栏下方才出现
                                            drawRect(
                                                Brush.verticalGradient(
                                                    0f to pageImmersive.scrim.copy(alpha = 0.75f),
                                                    0.5f to pageImmersive.scrim.copy(alpha = 0.32f),
                                                    1f to Color.Transparent,
                                                    endY = HeaderTitleRowBottom.toPx()
                                                ),
                                                size = Size(size.width, HeaderTitleRowBottom.toPx()),
                                                alpha = headerShadowAlpha
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            val onShowMoreMenu: (Offset) -> Unit = { moreMenuAnchor = it }
            if (plugin != null) {
                val backdrop = plugin.spec.frame.backdrop
                Box(
                    if (backdrop != null) Modifier.fillMaxSize()
                    else Modifier.fillMaxSize().immersiveBackdrop(immersive)
                ) {
                    if (backdrop != null) {
                        CoverBlurBackdrop(
                            coverUrl = track.artworkUri.orEmpty(),
                            style = backdrop,
                            playing = isPlaying
                        )
                        // 标题栏收起后顶部留一条拖动窗口的区域，垫在插件内容下方
                        LocalWindowDragArea.current(Modifier.fillMaxWidth().height(DesktopDimens.TitleBarHeight))
                    }
                    PluginLyricsContent(
                        plugin = plugin,
                        track = track,
                        lyricsArea = { areaModifier -> lyricsAnimatedContent(areaModifier, false) },
                        controlsVisible = !controlsHidden,
                        isFullscreen = isFullscreen,
                        settingsOpen = settingsOpen,
                        onSettingsOpenChange = { settingsOpen = it },
                        settingsContent = { LyricsSettingsPanel(settings, actions, hasTranslation, hasRoma) },
                        onShowMoreMenu = onShowMoreMenu,
                        onToggleFullscreen = onToggleFullscreen,
                        onClose = onClose,
                        volume = volume,
                        lastAudibleVolume = lastAudibleVolume,
                        onVolumeChange = onVolumeChange
                    )
                }
            } else {
                lyricsAnimatedContent(Modifier.fillMaxSize(), true)
                // 右上角按钮组固定在最上层，不随切歌页面滑动
                AnimatedVisibility(
                    visible = !controlsHidden,
                    modifier = Modifier.align(Alignment.TopEnd),
                    enter = fadeIn(uiTween(HEADER_FADE_MS)),
                    exit = fadeOut(uiTween(HEADER_FADE_MS))
                ) {
                    HeaderActions(
                        isFullscreen = isFullscreen,
                        settingsOpen = settingsOpen,
                        onSettingsOpenChange = { settingsOpen = it },
                        settingsContent = { LyricsSettingsPanel(settings, actions, hasTranslation, hasRoma) },
                        onShowMoreMenu = onShowMoreMenu,
                        onToggleFullscreen = onToggleFullscreen,
                        onClose = onClose
                    )
                }
            }
            // 菜单关闭后仍留在组合里，菜单内打开的对话框不会随之消失
            val menuOffset = moreMenuAnchor?.let { it - boxOrigin } ?: Offset.Zero
            Box(Modifier.offset { IntOffset(menuOffset.x.roundToInt(), menuOffset.y.roundToInt()) }.size(0.dp)) {
                NowPlayingMoreMenu(
                    track = track,
                    controller = controller,
                    playerViewModel = playerViewModel,
                    expanded = moreMenuAnchor != null,
                    onDismiss = { moreMenuAnchor = null }
                )
            }
        }
    }
}

@Composable
private fun Modifier.immersiveBackdrop(colors: ImmersiveColors): Modifier = this
    .then(if (colors.backdrop) Modifier.playerBackdrop(colors.fill) else Modifier.background(colors.fill))
    .then(if (colors.onLight && !colors.backdrop) Modifier.drawBehind { drawLightTopTint(colors) } else Modifier)

// 浅色顶部封面浅调，向下渐隐到整页淡底
private fun DrawScope.drawLightTopTint(colors: ImmersiveColors) {
    val height = LightTopTintHeight.toPx().coerceAtMost(size.height)
    drawRect(Brush.verticalGradient(0f to colors.blob, 1f to colors.fill, endY = height), size = Size(size.width, height))
}

@Composable
private fun HeaderTrackInfo(
    track: NowPlaying,
    album: Album?,
    artists: List<Artist>,
    sourceDestination: QueueSourceDestination?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navigator = LocalDesktopNavigator.current
    Row(
        modifier.fillMaxWidth().padding(start = 32.dp, end = 16.dp + HeaderButtonSize * 4, top = HeaderTopPadding, bottom = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        // 按钮顶对齐，与首行歌名垂直居中对齐；跳转后歌词界面收起，露出目标页
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Box(Modifier.height(HeaderButtonSize), contentAlignment = Alignment.CenterStart) {
                TitleLink(track.title, album) {
                    navigator.openAlbum(it.id, it.name)
                    onClose()
                }
            }
            if (artists.isEmpty()) {
                Text(track.artist, color = LocalImmersiveColors.current.content.copy(alpha = 0.7f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Text(
                    artistLinks(artists) { id, name ->
                        navigator.openArtist(id, name)
                        onClose()
                    },
                    color = LocalImmersiveColors.current.content.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (sourceDestination != null) {
                SourceLink(
                    destination = sourceDestination,
                    onClick = {
                        navigator.openQueueSource(sourceDestination)
                        onClose()
                    }
                )
            }
        }
    }
}

@Composable
private fun SourceLink(destination: QueueSourceDestination, onClick: () -> Unit) {
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    val tint = LocalImmersiveColors.current.content.copy(alpha = if (hovered) 0.9f else 0.58f)
    Row(
        modifier = Modifier
            .padding(top = 2.dp)
            .clip(RoundedCornerShape(4.dp))
            .hoverable(hoverSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = S.desktop.playFromLabelText(destination.label),
            color = tint,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (hovered) TextDecoration.Underline else TextDecoration.None,
            modifier = Modifier.weight(1f, fill = false)
        )
        Icon(
            MelodiaIcons.ChevronRight,
            contentDescription = S.desktop.goToSourcePage,
            tint = tint,
            modifier = Modifier.padding(start = 2.dp).size(14.dp)
        )
    }
}

@Composable
private fun HeaderActions(
    isFullscreen: Boolean,
    settingsOpen: Boolean,
    onSettingsOpenChange: (Boolean) -> Unit,
    settingsContent: @Composable () -> Unit,
    onShowMoreMenu: (Offset) -> Unit,
    onToggleFullscreen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navigator = LocalDesktopNavigator.current
    val density = LocalDensity.current
    val popupOffset = IntOffset(0, with(density) { (HeaderButtonSize + 8.dp).roundToPx() })
    Row(
        modifier.padding(end = 16.dp, top = HeaderTopPadding, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeaderButton(MelodiaIcons.Share, S.player.lyrics.shareLyricsDesc, onShowMoreMenu) { navigator.openShareCard(ShareCardKind.LYRIC) }
        Box {
            HeaderButton(MelodiaIcons.Tune, S.player.lyrics.lyricSettingsDesc, onShowMoreMenu) { onSettingsOpenChange(!settingsOpen) }
            if (settingsOpen) {
                Popup(
                    alignment = Alignment.TopEnd,
                    offset = popupOffset,
                    onDismissRequest = { onSettingsOpenChange(false) },
                    properties = PopupProperties(focusable = true)
                ) { settingsContent() }
            }
        }
        HeaderButton(
            if (isFullscreen) MelodiaIcons.FullscreenExit else MelodiaIcons.Fullscreen,
            if (isFullscreen) S.desktop.lyricsViewExitFullscreenDesc else S.desktop.lyricsViewFullscreenDesc,
            onShowMoreMenu,
            onToggleFullscreen
        )
        HeaderButton(MelodiaIcons.CloseFullscreen, S.common.collapse, onShowMoreMenu, onClose)
    }
}

// 歌名：有所属专辑时可点跳转，悬停加下划线
@Composable
private fun TitleLink(title: String, album: Album?, onOpenAlbum: (Album) -> Unit) {
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    Text(
        title,
        color = LocalImmersiveColors.current.content,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textDecoration = if (album != null && hovered) TextDecoration.Underline else TextDecoration.None,
        modifier = if (album != null) {
            Modifier.clip(RoundedCornerShape(4.dp)).hoverable(hoverSource).pointerHoverIcon(PointerIcon.Hand)
                .clickable { onOpenAlbum(album) }
        } else {
            Modifier
        }
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HeaderButton(
    icon: ImageVector,
    description: String,
    onSecondaryPress: (windowPosition: Offset) -> Unit,
    onClick: () -> Unit
) {
    var buttonOrigin by remember { mutableStateOf(Offset.Zero) }
    DesktopTooltip(description) {
        Box(
            Modifier
                .onGloballyPositioned { buttonOrigin = it.positionInWindow() }
                .onPointerEvent(PointerEventType.Press) { event ->
                    if (!event.buttons.isSecondaryPressed) return@onPointerEvent
                    val pos = event.changes.firstOrNull()?.position ?: return@onPointerEvent
                    onSecondaryPress(buttonOrigin + pos)
                }
        ) {
            IconButton(onClick = onClick, modifier = Modifier.size(HeaderButtonSize)) {
                Icon(icon, description, tint = LocalImmersiveColors.current.content.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun BoxScope.Placeholder(text: String) {
    Text(text, color = LocalImmersiveColors.current.content.copy(alpha = 0.7f), fontSize = 20.sp, modifier = Modifier.align(Alignment.Center))
}

// 可滚轮浏览：滚动后暂停跟随，停止操作 3 秒或点击歌词后回到当前行
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LyricsList(
    lines: List<LyricLine>,
    primaryIndex: Int,
    activeIndices: Set<Int>,
    settings: LyricsViewSettings,
    isPlaying: Boolean,
    clock: () -> Long,
    onSeek: (Long) -> Unit,
    frozen: Boolean,
    onScrolledUnderHeaderChange: (Boolean) -> Unit,
    lyricsStyle: LayoutLyricsStyle? = null
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val listState = rememberLazyListState()
        var following by remember { mutableStateOf(true) }
        var interactionTick by remember { mutableIntStateOf(0) }
        val sidePadding = maxWidth * ((1f - COLUMN_WIDTH_FRACTION) / 2f)
        val topPadding = maxHeight * ANCHOR_FRACTION
        val bottomPadding = maxHeight * (1f - ANCHOR_FRACTION)
        val density = LocalDensity.current
        val edgeFadePx = with(density) { EdgeFade.toPx() }
        val fontScale = lyricsStyle?.fontScale ?: 1f
        val lineSpacingDp = (settings.lineSpacing.coerceAtLeast(0) * (lyricsStyle?.lineSpacing ?: 1f)).dp
        val lineSpacingPx = with(density) { lineSpacingDp.toPx() }
        val effectiveAlignment = when (lyricsStyle?.align) {
            LayoutAlign.START -> "left"
            LayoutAlign.CENTER -> "center"
            else -> settings.alignment
        }
        val activeScale = lyricsStyle?.activeScale ?: 1f
        val inactiveBlur = if (!following) 0f else lyricsStyle?.inactiveBlur ?: 0f
        val motion = LocalUiMotion.current
        val motionEnabled = motion.enabled
        val springEnabled = motionEnabled && settings.springScroll
        val springEngine = remember { LyricSpringEngine() }
        var springFrameTick by remember { mutableLongStateOf(0L) }
        var springAnimating by remember { mutableStateOf(false) }
        var previousLines by remember { mutableStateOf<List<LyricLine>?>(null) }

        val resetSpring: () -> Unit = {
            val wasActive = springEngine.isActive || springAnimating
            springEngine.reset()
            springAnimating = false
            if (wasActive) {
                springFrameTick++
            }
        }
        val startSpring: () -> Unit = {
            springFrameTick++
            if (springEngine.isActive) {
                springAnimating = true
            }
        }

        // item.offset 不含顶部 contentPadding，加回后才是相对列表顶边的位置
        val scrolledUnderHeader by remember(listState, edgeFadePx) {
            derivedStateOf {
                val info = listState.layoutInfo
                val first = info.visibleItemsInfo.firstOrNull() ?: return@derivedStateOf false
                first.index > 0 || first.offset + info.beforeContentPadding <= edgeFadePx
            }
        }
        LaunchedEffect(scrolledUnderHeader, frozen) {
            if (!frozen) onScrolledUnderHeaderChange(scrolledUnderHeader)
        }

        LaunchedEffect(lines) {
            resetSpring()
        }
        LaunchedEffect(frozen) {
            if (frozen) resetSpring()
        }
        LaunchedEffect(springEnabled) {
            if (!springEnabled) resetSpring()
        }
        LaunchedEffect(springAnimating) {
            if (!springAnimating) return@LaunchedEffect
            while (true) {
                val active = withFrameNanos { frameNanos ->
                    val stillActive = springEngine.step(frameNanos)
                    springFrameTick++
                    stillActive
                }
                if (!active) {
                    springAnimating = false
                    break
                }
            }
        }

        LaunchedEffect(interactionTick) {
            if (interactionTick > 0) {
                delay(RESUME_FOLLOW_MS)
                following = true
            }
        }
        // 内容区顶部留出锚点高度，滚到某行即让它落在锚点处
        LaunchedEffect(primaryIndex, following, lines, frozen, motionEnabled, springEnabled) {
            if (frozen || !following) return@LaunchedEffect
            val linesChanged = lines !== previousLines
            if (linesChanged) {
                previousLines = lines
                resetSpring()
            }
            // 新歌前奏或歌词重载时当前行尚未开始：回到顶部，否则停在上一首的位置
            val targetIndex = when {
                primaryIndex < 0 -> if (lines.isNotEmpty()) 0 else -1
                primaryIndex in lines.indices -> primaryIndex
                else -> -1
            }
            if (targetIndex < 0) return@LaunchedEffect

            if (!linesChanged && springEnabled) {
                listState.springShiftScroll(
                    targetIndex = targetIndex,
                    lineSpacingPx = lineSpacingPx,
                    springEngine = springEngine,
                    onResetSpring = resetSpring,
                    onSpringStarted = startSpring,
                    fallbackScroll = { listState.animateScrollToItem(targetIndex) }
                )
            } else {
                resetSpring()
                if (motionEnabled) {
                    listState.animateScrollToItem(targetIndex)
                } else {
                    motion.scrollToItem(listState, targetIndex)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize()
                .verticalEdgeFade(top = EdgeFade, bottom = EdgeFade)
                .onPointerEvent(PointerEventType.Scroll) {
                    following = false
                    interactionTick++
                    resetSpring()
                },
            verticalArrangement = Arrangement.spacedBy(lineSpacingDp),
            contentPadding = PaddingValues(start = sidePadding, end = sidePadding, top = topPadding, bottom = bottomPadding)
        ) {
            itemsIndexed(lines, key = { index, line -> lyricLineKey(index, line) }) { index, line ->
                // 纯音乐段的空白占位行不占用位置
                if (line.text.isBlank()) return@itemsIndexed
                val springOffsetProvider = remember(index, springEngine) {
                    {
                        @Suppress("UNUSED_VARIABLE")
                        val tick = springFrameTick
                        springEngine.offsetOf(index)
                    }
                }
                val active = isActiveLine(index, primaryIndex, activeIndices)
                val rowBlurDp = if (!active && inactiveBlur > 0f && primaryIndex >= 0) {
                    val distance = abs(index - primaryIndex).coerceIn(0, BLUR_FULL_DISTANCE)
                    inactiveBlur * (distance / BLUR_FULL_DISTANCE.toFloat())
                } else {
                    0f
                }
                LyricsRow(
                    line = line,
                    active = active,
                    secondary = secondaryText(line, settings.secondaryMode),
                    settings = settings,
                    isPlaying = isPlaying,
                    clock = clock,
                    springOffsetProvider = springOffsetProvider,
                    fontScale = fontScale,
                    alignmentKey = effectiveAlignment,
                    activeScale = activeScale,
                    blurDp = rowBlurDp,
                    onClick = {
                        resetSpring()
                        following = true
                        onSeek(line.timeMs)
                    }
                )
            }
        }
    }
}

// 合理跨度内瞬时滚动列表，并交给弹簧物理引擎按行错峰弹性归位；大跨度跳转回退常规滚动
private suspend fun LazyListState.springShiftScroll(
    targetIndex: Int,
    lineSpacingPx: Float,
    springEngine: LyricSpringEngine,
    onResetSpring: () -> Unit,
    onSpringStarted: () -> Unit,
    fallbackScroll: suspend () -> Unit
) {
    val layoutInfo = this.layoutInfo
    if (layoutInfo.totalItemsCount == 0 || targetIndex !in 0 until layoutInfo.totalItemsCount) return
    val viewportHeightPx = layoutInfo.viewportSize.height.toFloat()
    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty() || viewportHeightPx <= 0f) {
        onResetSpring()
        fallbackScroll()
        return
    }

    val visibleItem = visibleItems.find { it.index == targetIndex }
    val initialDelta = if (visibleItem != null) {
        visibleItem.offset.toFloat()
    } else {
        val first = visibleItems.first()
        val last = visibleItems.last()
        when (targetIndex) {
            last.index + 1 -> last.offset + last.size + lineSpacingPx
            first.index - 1 -> first.offset - first.size - lineSpacingPx
            else -> null
        }
    }

    if (initialDelta == null || abs(initialDelta) > viewportHeightPx * 1.2f) {
        onResetSpring()
        fallbackScroll()
        return
    }

    if (abs(initialDelta) <= 1f) return

    val preScrollPositions = visibleItems.associate { it.index to it.offset.toFloat() }
    var totalConsumed = 0f
    this.scroll {
        totalConsumed += scrollBy(initialDelta)
        // 目标行刚进入视口时按真实尺寸补一次微调，避免行高估算偏差导致未对齐锚点
        if (visibleItem == null) {
            val landed = this@springShiftScroll.layoutInfo.visibleItemsInfo.find { it.index == targetIndex }
            if (landed != null) {
                val fineDelta = landed.offset.toFloat()
                if (abs(fineDelta) > 1f) {
                    totalConsumed += scrollBy(fineDelta)
                }
            }
        }
    }

    if (abs(totalConsumed) > 0.5f) {
        // 补齐滚后新入场的可见项，按总位移反推滚前位置，避免大跨度滚动时新行静止重叠
        val mergedPositions = preScrollPositions.toMutableMap()
        this.layoutInfo.visibleItemsInfo.forEach { item ->
            if (item.index !in mergedPositions) {
                mergedPositions[item.index] = item.offset.toFloat() + totalConsumed
            }
        }
        springEngine.onScrollShift(
            anchorIndex = targetIndex,
            scrollDeltaPx = totalConsumed,
            visibleItemPositions = mergedPositions
        )
        onSpringStarted()
    }
}

@Composable
private fun LyricsRow(
    line: LyricLine,
    active: Boolean,
    secondary: String?,
    settings: LyricsViewSettings,
    isPlaying: Boolean,
    clock: () -> Long,
    springOffsetProvider: () -> Float = { 0f },
    fontScale: Float = 1f,
    alignmentKey: String = settings.alignment,
    activeScale: Float = 1f,
    blurDp: Float = 0f,
    onClick: () -> Unit
) {
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    val color by animateColorAsState(
        when {
            active -> LocalImmersiveColors.current.highlight
            hovered -> LocalImmersiveColors.current.content.copy(alpha = 0.85f)
            else -> InactiveColor
        },
        tween(300),
        label = "lyricsRowColor"
    )
    val animatedScale by animateFloatAsState(
        targetValue = if (active) activeScale else 1f,
        animationSpec = uiTween(300),
        label = "lyricsRowScale"
    )
    val animatedBlurDp by animateFloatAsState(
        targetValue = blurDp,
        animationSpec = uiTween(250),
        label = "lyricsRowBlur"
    )
    val density = LocalDensity.current.density
    val alignment = effectiveAlignment(alignmentKey, line.alignment)
    val scaleOriginX = when (alignment) {
        RowAlignment.Start -> 0f
        RowAlignment.Center -> 0.5f
        RowAlignment.End -> 1f
    }
    val fontSize = (settings.fontSize * fontScale).sp

    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = springOffsetProvider()
                scaleX = animatedScale
                scaleY = animatedScale
                transformOrigin = TransformOrigin(scaleOriginX, 0.5f)
                val blurPx = animatedBlurDp * density
                if (blurPx > 0.5f) {
                    renderEffect = BlurEffect(blurPx, blurPx, TileMode.Clamp)
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .hoverable(hoverSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = alignment.horizontal
    ) {
        val lyricFont = LocalMelodiaFonts.current.lyrics
        if (active && line.words.isNotEmpty()) {
            KaraokeText(
                line = line,
                positionProvider = clock,
                inactiveColor = InactiveColor,
                activeColor = LocalImmersiveColors.current.highlight,
                fontSize = fontSize,
                lineHeight = fontSize * 1.3f,
                textAlign = alignment.textAlign,
                isPlaying = isPlaying,
                advancedEffect = settings.advancedEffect
            )
        } else {
            Text(
                line.text,
                color = color,
                fontSize = fontSize,
                lineHeight = fontSize * 1.3f,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = lyricFont,
                textAlign = alignment.textAlign,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (secondary != null) {
            val secondarySize = (settings.secondaryFontSize.value * fontScale).sp
            Text(
                secondary,
                color = color.copy(alpha = color.alpha * 0.8f),
                fontSize = secondarySize,
                lineHeight = secondarySize * 1.35f,
                fontFamily = lyricFont,
                textAlign = alignment.textAlign,
                modifier = Modifier.fillMaxWidth().padding(top = settings.secondarySpacing.dp)
            )
        }
        line.backgroundLine?.let { background ->
            BackgroundVocal(background, active, alignment, settings, isPlaying, clock, fontScale)
        }
    }
}

// AMLL 的背景和声：字号更小、颜色更淡，缩进到 90% 宽并随主声部对齐，避免和主声部抢视觉重心
@Composable
private fun BackgroundVocal(
    line: LyricLine,
    active: Boolean,
    alignment: RowAlignment,
    settings: LyricsViewSettings,
    isPlaying: Boolean,
    clock: () -> Long,
    fontScale: Float = 1f
) {
    // 未激活与本行激活但和声尚未开唱时用同一底色，避免状态切换变色
    val inactive = LocalImmersiveColors.current.content.copy(alpha = 0.22f)
    val activeColor = LocalImmersiveColors.current.content.copy(alpha = 0.82f)
    val fontSize = (settings.backgroundFontSize.value * fontScale).sp
    Column(Modifier.fillMaxWidth(0.9f).padding(top = 8.dp), horizontalAlignment = alignment.horizontal) {
        val lyricFont = LocalMelodiaFonts.current.lyrics
        if (active && line.words.isNotEmpty()) {
            KaraokeText(
                line = line,
                positionProvider = clock,
                inactiveColor = inactive,
                activeColor = activeColor,
                fontSize = fontSize,
                lineHeight = fontSize * 1.4f,
                textAlign = alignment.textAlign,
                isPlaying = isPlaying,
                advancedEffect = settings.advancedEffect,
                fontWeight = FontWeight.Bold
            )
        } else {
            Text(
                line.text,
                color = if (active) activeColor else inactive,
                fontSize = fontSize,
                lineHeight = fontSize * 1.4f,
                fontWeight = FontWeight.Bold,
                fontFamily = lyricFont,
                textAlign = alignment.textAlign,
                modifier = Modifier.fillMaxWidth()
            )
        }
        val tint = if (active) activeColor else inactive
        val secondarySize = (settings.backgroundSecondaryFontSize.value * fontScale).sp
        secondaryText(line, settings.secondaryMode)?.let {
            val spacing = if (settings.secondaryMode == "roma") 2.dp else 3.dp
            Text(
                text = it,
                color = tint,
                fontSize = secondarySize,
                fontFamily = lyricFont,
                textAlign = alignment.textAlign,
                modifier = Modifier.fillMaxWidth().padding(top = spacing)
            )
        }
    }
}

// 歌词页的插件布局与渲染组件所需的播放部件
internal class LyricsPlugin(val spec: PlayerLayoutSpec, val parts: PlayerBarParts)

// 插件布局替换标题栏与歌词区；收起、全屏、歌词设置与分享沿用歌词页的实现
@Composable
private fun PluginLyricsContent(
    plugin: LyricsPlugin,
    track: NowPlaying,
    lyricsArea: @Composable (Modifier) -> Unit,
    controlsVisible: Boolean,
    isFullscreen: Boolean,
    settingsOpen: Boolean,
    onSettingsOpenChange: (Boolean) -> Unit,
    settingsContent: @Composable () -> Unit,
    onShowMoreMenu: (Offset) -> Unit,
    onToggleFullscreen: () -> Unit,
    onClose: () -> Unit,
    volume: Int?,
    lastAudibleVolume: Int,
    onVolumeChange: (Int) -> Unit
) {
    val navigator = LocalDesktopNavigator.current
    val parts = plugin.parts
    val rawBinding = parts.bindingState()
    // 切歌时歌词先清空再开始加载，有歌词变成没有要稳定一会儿才切布局，避免来回跳
    var hasLyrics by remember { mutableStateOf(rawBinding.hasLyrics) }
    LaunchedEffect(rawBinding.hasLyrics) {
        if (!rawBinding.hasLyrics) delay(NO_LYRICS_SETTLE_MS)
        hasLyrics = rawBinding.hasLyrics
    }
    val binding = rawBinding.copy(hasLyrics = hasLyrics)
    val base = parts.environment(plugin.spec.pluginId, binding)
    val latestClose by rememberUpdatedState(onClose)
    val latestSettings by rememberUpdatedState(onSettingsOpenChange)
    val onAction = remember(base.onAction) {
        { action: LayoutAction ->
            when (action) {
                LayoutAction.Host(HostAction.CLOSE_LYRICS) -> latestClose()
                LayoutAction.Host(HostAction.OPEN_LYRICS_SETTINGS) -> latestSettings(true)
                else -> base.onAction(action)
            }
        }
    }
    val environment = base.copy(controlsVisible = controlsVisible, onAction = onAction)
    val coverColors = rememberLayoutCoverColors(track.artworkUri)
    val density = LocalDensity.current
    val popupOffset = IntOffset(0, with(density) { (HeaderButtonSize + 8.dp).roundToPx() })
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val root = plugin.spec.select(maxWidth.value, landscape = true)
        CompositionLocalProvider(LocalLayoutCoverColors provides coverColors, LocalLayoutEnvironment provides environment) {
            PlayerLayoutView(root, Modifier.fillMaxSize(), binding::prepare) { node, modifier ->
                when (node.type) {
                    LayoutNodeType.COVER -> BoxWithConstraints(modifier) {
                        val size = node.maxSize?.let { minOf(maxWidth, it.dp) } ?: maxWidth
                        val shape = node.layoutShape()
                        val glow = node.glow
                        val coverModifier = if (glow != null) {
                            val glowColor = glow.color.resolve().let { it.copy(alpha = it.alpha * glow.opacity) }
                            val glowPaint = remember { Paint() }
                            Modifier.drawBehind {
                                drawIntoCanvas { canvas ->
                                    val frameworkPaint = glowPaint.asFrameworkPaint()
                                    frameworkPaint.color = glowColor.toArgb()
                                    val radiusPx = glow.radius.dp.toPx()
                                    frameworkPaint.maskFilter = if (radiusPx > 0.5f) {
                                        MaskFilter.makeBlur(FilterBlurMode.NORMAL, radiusPx / 2f)
                                    } else {
                                        null
                                    }
                                    val outline = shape.createOutline(this.size, layoutDirection, this)
                                    canvas.save()
                                    canvas.translate(glow.offsetX.dp.toPx(), glow.offsetY.dp.toPx())
                                    canvas.drawOutline(outline, glowPaint)
                                    canvas.restore()
                                }
                            }
                        } else {
                            Modifier
                        }
                        Cover(
                            track.artworkUri,
                            size,
                            modifier = coverModifier,
                            shape = shape,
                            requestSize = DesktopDimens.NowPlayingMaxWidth,
                            holdPrevious = true,
                            onClick = track.artworkUri?.takeIf { it.isNotBlank() }?.let { url ->
                                { bounds -> navigator.openCoverPreview(url, track.title, bounds) }
                            }
                        )
                    }
                    LayoutNodeType.LYRICS_VIEW -> lyricsArea(modifier)
                    LayoutNodeType.COLLAPSE_BUTTON -> Box(modifier) { HeaderButton(MelodiaIcons.CloseFullscreen, S.common.collapse, onShowMoreMenu, onClose) }
                    LayoutNodeType.ACTIONS -> Row(modifier, verticalAlignment = Alignment.CenterVertically) {
                        node.buttons.forEach { button ->
                            when (button) {
                                LYRICS_SETTINGS -> Box {
                                    HeaderButton(MelodiaIcons.Tune, S.player.lyrics.lyricSettingsDesc, onShowMoreMenu) { onSettingsOpenChange(!settingsOpen) }
                                    if (settingsOpen) {
                                        Popup(
                                            alignment = Alignment.TopEnd,
                                            offset = popupOffset,
                                            onDismissRequest = { onSettingsOpenChange(false) },
                                            properties = PopupProperties(focusable = true)
                                        ) { settingsContent() }
                                    }
                                }
                                "fullscreen" -> HeaderButton(
                                    if (isFullscreen) MelodiaIcons.FullscreenExit else MelodiaIcons.Fullscreen,
                                    if (isFullscreen) S.desktop.lyricsViewExitFullscreenDesc else S.desktop.lyricsViewFullscreenDesc,
                                    onShowMoreMenu,
                                    onToggleFullscreen
                                )
                                "share" -> HeaderButton(MelodiaIcons.Share, S.player.lyrics.shareLyricsDesc, onShowMoreMenu) { navigator.openShareCard(ShareCardKind.LYRIC) }
                                "volume" -> if (volume != null) VolumeControl(volume, lastAudibleVolume, onVolumeChange, Modifier.weight(1f), fillWidth = true)
                            }
                        }
                    }
                    else -> parts.Component(node, modifier)
                }
            }
        }
        // 布局里没有一定看得见的收起按钮时由宿主补上，保证随时能关闭歌词页
        if (!root.reliablyShows { it.type == LayoutNodeType.COLLAPSE_BUTTON }) {
            Box(Modifier.align(Alignment.TopStart).padding(8.dp)) { HeaderButton(MelodiaIcons.CloseFullscreen, S.common.collapse, onShowMoreMenu, onClose) }
        }
    }
}
