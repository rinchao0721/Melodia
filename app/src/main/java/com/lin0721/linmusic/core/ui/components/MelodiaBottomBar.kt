package com.lin0721.linmusic.core.ui.components

import com.lin0721.linmusic.core.plugin.layoutShape
import com.lin0721.linmusic.core.plugin.PlayerLayoutView
import com.lin0721.linmusic.core.plugin.PlayerLayoutArea
import com.lin0721.linmusic.core.plugin.LocalPlayerLayouts
import com.lin0721.linmusic.core.plugin.LayoutNodeType
import com.lin0721.linmusic.core.plugin.FrameBackground
import com.lin0721.linmusic.core.plugin.HostAction
import com.lin0721.linmusic.core.plugin.LayoutAction
import com.lin0721.linmusic.core.plugin.LayoutCoverColors
import com.lin0721.linmusic.core.plugin.LayoutEnvironment
import com.lin0721.linmusic.core.plugin.LocalLayoutEnvironment
import com.lin0721.linmusic.core.plugin.rememberLayoutScriptRunner
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.plugin.LocalLayoutCoverColors
import com.lin0721.linmusic.core.plugin.layoutFill
import androidx.compose.runtime.CompositionLocalProvider
import com.lin0721.linmusic.core.plugin.PlayerLayoutFrame
import com.lin0721.linmusic.core.plugin.toShape
import com.lin0721.linmusic.core.ui.theme.MelodiaOrientationClass
import com.lin0721.linmusic.core.ui.theme.rememberMelodiaOrientationClass
import android.media.AudioDeviceInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.NavStrings
import com.lin0721.linmusic.core.preferences.BottomBarItem
import com.lin0721.linmusic.core.preferences.BottomBarItemSetting
import com.lin0721.linmusic.core.preferences.BottomBarLayout
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import com.lin0721.linmusic.core.plugin.LayoutColor
import com.lin0721.linmusic.core.plugin.LayoutFill
import com.lin0721.linmusic.core.plugin.resolve
import com.lin0721.linmusic.core.plugin.withContentColor
import com.lin0721.linmusic.core.ui.skin.LocalImmersiveBasePalette
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaPalette
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import com.lin0721.linmusic.core.player.NowPlaying
import com.lin0721.linmusic.Screen
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.rememberQueueItemCoverUrl
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.skin.CoverGroup
import com.lin0721.linmusic.core.ui.skin.coverBase
import com.lin0721.linmusic.core.ui.skin.isCoverBackdrop
import com.lin0721.linmusic.core.ui.theme.ImmersiveTheme
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.canvasBackdrop
import com.lin0721.linmusic.core.ui.theme.extractBackdropPaletteFromUrl
import com.lin0721.linmusic.core.ui.theme.PaletteMemoryCache
import com.lin0721.linmusic.core.ui.theme.immersiveMidFill
import com.lin0721.linmusic.core.ui.theme.paneBackdrop
import com.lin0721.linmusic.core.ui.theme.playerBackdrop
import com.lin0721.linmusic.core.ui.theme.progressScaled
import com.lin0721.linmusic.core.ui.theme.uiTween
import dev.chrisbanes.haze.HazeState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import com.lin0721.linmusic.core.ui.theme.FallbackBackdropPalette
import com.lin0721.linmusic.core.ui.theme.InfoCardRadius
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import com.lin0721.linmusic.core.ui.theme.SwipeCoverSpringSpec
import com.lin0721.linmusic.core.ui.theme.darken
import com.lin0721.linmusic.core.player.domain.LyricLine
import com.lin0721.linmusic.core.plugin.LayoutTimeText
import com.lin0721.linmusic.core.plugin.PlayerBindingState
import com.lin0721.linmusic.feature.player.ui.MiniLyricLine
import com.lin0721.linmusic.feature.player.ui.PlayerViewModel
import com.lin0721.linmusic.feature.player.ui.deviceIcon
import com.lin0721.linmusic.core.player.playSourceText
import com.lin0721.linmusic.feature.player.ui.rememberPlaybackQualityLabel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel
import com.lin0721.linmusic.feature.listentogether.ui.ListenTogetherCoverBadge
import com.lin0721.linmusic.feature.player.ui.deviceLabel
import com.lin0721.linmusic.feature.player.ui.rememberCurrentOutputDevice
import kotlinx.coroutines.delay
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Computer
import com.lin0721.linmusic.core.ui.icons.Devices
import com.lin0721.linmusic.core.ui.icons.Favorite
import com.lin0721.linmusic.core.ui.icons.FavoriteFilled
import com.lin0721.linmusic.core.ui.icons.SkipNext
import com.lin0721.linmusic.core.ui.icons.SkipPrevious
import com.lin0721.linmusic.core.ui.icons.Download

//悬浮播放控制卡片

// 迷你条左侧动作：歌曲收藏到歌单、播客订阅电台，无法订阅时隐藏
enum class MiniPlayerLikeMode { Collect, Subscribe, Hidden }

@Composable
fun MiniPlayerCard(
    currentTrack: NowPlaying?,
    isPlaying: Boolean,
    currentPositionProvider: () -> Long,
    duration: Long,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    onDrag: ((Float) -> Unit)? = null,
    onDragEnd: ((Float) -> Unit)? = null,
    previousQueueItem: QueueItem? = null,
    nextQueueItem: QueueItem? = null,
    queueTarget: SwipeQueueTarget? = null,
    onPrevious: () -> Unit = {},
    onCancelPendingSkip: () -> Boolean = { false },
    isLiked: Boolean = false,
    onLikeClick: () -> Unit = {},
    likeMode: MiniPlayerLikeMode = MiniPlayerLikeMode.Collect,
    expanded: Boolean = false,
    remoteDeviceName: String? = null,
    onDeviceClick: (() -> Unit)? = null
) {
    val motion = LocalUiMotion.current
    if (currentTrack == null) return

    val context = LocalContext.current
    val cleanCoverUrl = remember(currentTrack.artworkUri) {
        currentTrack.artworkUri.orEmpty()
    }

    // 切歌时沿用上一首的配色直到新封面取色完成，避免闪回默认底色
    var colorPalette by remember {
        mutableStateOf(
            PaletteMemoryCache.get(currentTrack.mediaId) ?: FallbackBackdropPalette
        )
    }

    // 取色跟显示解码完全脱钩，单独发请求；缓存命中就不用再取一次
    LaunchedEffect(currentTrack.mediaId, cleanCoverUrl) {
        val cached = PaletteMemoryCache.get(currentTrack.mediaId)
        if (cached != null) {
            colorPalette = cached
        } else if (cleanCoverUrl.isNotEmpty()) {
            val palette = extractBackdropPaletteFromUrl(context, cleanCoverUrl)
            colorPalette = palette
            PaletteMemoryCache.put(currentTrack.mediaId, palette)
        } else {
            colorPalette = FallbackBackdropPalette
        }
    }

    // 平滑过渡背景色变化；卡片背景在 base 基础上再压暗一档才不会太扎眼。
    // 平板宽屏下悬浮在深色页面背景上，压暗幅度收窄一档，避免浅色封面取色后和背景融在一起
    val animatedBase by animateColorAsState(
        targetValue = coverBase(CoverGroup.PLAYER, colorPalette.base) ?: colorPalette.base,
        animationSpec = uiTween(800),
        label = "mini_player_base"
    )
    // 浅色下取中调，与播放页铺底一致
    val isDark = MelodiaColors.IsDark
    val fillColor = remember(animatedBase, expanded, isDark) {
        if (isDark) animatedBase.darken(if (expanded) 0.20f else 0.45f) else immersiveMidFill(animatedBase)
    }

    // 左右滑动切歌的手势识别区域是整条悬浮栏
    // 视觉上是封面+歌名歌手那一行整体跟手平移，靠 SwipeToSkipCoverState 把两者串起来
    val swipeState = rememberSwipeToSkipCoverState()
    val swipeDirection = swipeState.syncCurrentKey(
        key = currentTrack.mediaId,
        previousKey = previousQueueItem?.songId?.toString(),
        nextKey = nextQueueItem?.songId?.toString(),
        queueTarget = queueTarget
    )
    var displayedPreviousQueueItem by remember { mutableStateOf(previousQueueItem) }
    var displayedNextQueueItem by remember { mutableStateOf(nextQueueItem) }
    // "当前"这一层同样要冻结：过渡期间网络请求随时可能落地，直接用实时 currentTrack
    // 会让画面在手势进行中被悄悄换成新歌（封面/歌名瞬间跳变）
    var displayedCurrentTrack by remember { mutableStateOf(currentTrack) }
    if (!swipeState.isTransitioning) {
        displayedPreviousQueueItem = previousQueueItem
        displayedNextQueueItem = nextQueueItem
        displayedCurrentTrack = currentTrack
    }
    val canSwipeToPrevious = displayedPreviousQueueItem != null
    val canSwipeToNext = displayedNextQueueItem != null
    val displayedCleanCoverUrl = remember(displayedCurrentTrack.artworkUri) {
        displayedCurrentTrack.artworkUri.orEmpty()
    }
    var pendingSlideInKey by remember { mutableStateOf<Any?>(null) }
    if (swipeDirection != null) {
        pendingSlideInKey = currentTrack.mediaId
    }
    LaunchedEffect(pendingSlideInKey) {
        if (pendingSlideInKey != null) {
            animate(swipeState.offsetX, 0f, 0f, motion.spec(SwipeCoverSpringSpec)) { value, _ ->
                swipeState.offsetX = value
            }
        }
    }

    // 图标显示做一层去抖：暂停状态维持不到 400ms 就又变回播放的话，不体现在图标上
    var displayedIsPlaying by remember { mutableStateOf(isPlaying) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            delay(400)
        }
        displayedIsPlaying = isPlaying
    }

    val pluginSpec = LocalPlayerLayouts.current[PlayerLayoutArea.ANDROID_MINI_PLAYER]
    val pluginFrame = pluginSpec?.frame ?: PlayerLayoutFrame.Default
    // 按最终封面色解析插件颜色再做过渡，不能用过渡中的色相选色板
    val coverColors = LayoutCoverColors(
        coverBase(CoverGroup.PLAYER, colorPalette.base) ?: colorPalette.base,
        colorPalette.textHighlight
    )
    val animatedPluginFill = (pluginFrame.background as? FrameBackground.Fill)?.let { background ->
        @Composable fun animatedColor(expression: LayoutColor): LayoutColor.Fixed {
            val color by animateColorAsState(
                targetValue = expression.resolve(coverColors),
                animationSpec = uiTween(800),
                label = "mini_plugin_fill"
            )
            return LayoutColor.Fixed(color, color)
        }
        when (val fill = background.fill) {
            is LayoutFill.Solid -> LayoutFill.Solid(animatedColor(fill.color))
            is LayoutFill.Gradient -> fill.copy(colors = fill.colors.map { animatedColor(it) })
        }
    }
    val onCoverBackgrounds = when (val fill = animatedPluginFill) {
        is LayoutFill.Solid -> listOf(fill.color.resolve())
        is LayoutFill.Gradient -> fill.colors.map { it.resolve() }
        null -> listOf(fillColor)
    }
    val foreground = pluginFrame.contentColor?.resolve(coverColors)
    val isLandscape = rememberMelodiaOrientationClass() == MelodiaOrientationClass.Landscape
    val miniPlayerCornerRadius = 8.dp
    val miniPlayerShape = pluginFrame.corners?.toShape() ?: RoundedCornerShape(miniPlayerCornerRadius)
    val miniPlayerShadowAlpha = if (MelodiaColors.IsDark) 0.4f else 0.16f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                // 弥散阴影让卡片从背景上浮起来，避免边缘跟背景生硬贴死；浅色底上阴影需要淡很多
                if (pluginFrame.shadow) {
                    Modifier.shadow(
                        elevation = 16.dp,
                        shape = miniPlayerShape,
                        ambientColor = MelodiaColors.ShadowAmbient.copy(alpha = miniPlayerShadowAlpha),
                        spotColor = MelodiaColors.ShadowSpot.copy(alpha = miniPlayerShadowAlpha)
                    )
                } else Modifier
            )
            .clip(miniPlayerShape)
            .then(
                if (pluginFrame.border) {
                    Modifier.border(0.5.dp, MelodiaColors.OnPlayer.copy(alpha = if (expanded) 0.14f else 0.08f), miniPlayerShape)
                } else Modifier
            )
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    onDrag?.invoke(delta)
                },
                onDragStopped = { velocity ->
                    onDragEnd?.invoke(velocity)
                }
            )
            .then(
                rememberSwipeToSkipDragModifier(
                    state = swipeState,
                    canSwipeToPrevious = canSwipeToPrevious,
                    canSwipeToNext = canSwipeToNext,
                    onConfirmPrevious = onPrevious,
                    onConfirmNext = onNext,
                    onCancelPending = onCancelPendingSkip
                )
            )
            .clickable(onClick = onClick)
    ) {
        MiniPlayerBackdropTheme(foreground, onCoverBackgrounds) {
            when (val background = pluginFrame.background) {
                FrameBackground.Host -> Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(if (isCoverBackdrop(CoverGroup.PLAYER)) Modifier.playerBackdrop(fillColor) else Modifier.background(fillColor))
                )
                is FrameBackground.Fill -> {
                    Box(Modifier.matchParentSize().layoutFill(requireNotNull(animatedPluginFill)))
                }
                FrameBackground.None -> Unit
            }
            if (pluginSpec != null && !pluginSpec.hostContent) BoxWithConstraints(Modifier.fillMaxWidth()) {
                val pluginLayout = pluginSpec.select(maxWidth.value, isLandscape)
                val rootHeight = pluginLayout.height?.coerceIn(MIN_PLUGIN_MINI_HEIGHT, MAX_PLUGIN_MINI_HEIGHT)
                val title = displayedCurrentTrack.title.ifBlank { S.common.unknownTitle }
                val artist = displayedCurrentTrack.artist
                val pluginState = rememberMiniPluginState(
                    title = title,
                    artist = artist,
                    mediaId = displayedCurrentTrack.mediaId,
                    isPlaying = displayedIsPlaying,
                    isLiked = isLiked,
                    isPodcast = likeMode == MiniPlayerLikeMode.Subscribe
                )
                val runScript = rememberLayoutScriptRunner(pluginSpec.pluginId, pluginState.binding)
                val hostAction: (HostAction) -> Unit = { action ->
                    when (action) {
                        HostAction.TOGGLE_PLAY -> onTogglePlay()
                        HostAction.NEXT -> onNext()
                        HostAction.PREVIOUS -> onPrevious()
                        HostAction.SEEK_FORWARD -> pluginState.seekTo(currentPositionProvider() + MINI_SEEK_STEP_MS)
                        HostAction.SEEK_BACK -> pluginState.seekTo((currentPositionProvider() - MINI_SEEK_STEP_MS).coerceAtLeast(0L))
                        HostAction.TOGGLE_LIKE -> onLikeClick()
                        HostAction.CYCLE_PLAY_MODE -> pluginState.cyclePlayMode()
                        else -> Unit
                    }
                }
                // 回调读最新状态但自身不变，环境的其他值没变时不让整棵布局树跟着重组
                val latestHostAction by rememberUpdatedState(hostAction)
                val onAction = remember(runScript) {
                    { action: LayoutAction ->
                        when (action) {
                            is LayoutAction.Script -> runScript(action.name)
                            is LayoutAction.Host -> latestHostAction(action.action)
                        }
                    }
                }
                val environment = LayoutEnvironment(
                    playing = displayedIsPlaying,
                    songKey = displayedCurrentTrack.mediaId,
                    motionEnabled = motion.enabled,
                    onAction = onAction
                )
                CompositionLocalProvider(
                    LocalLayoutCoverColors provides LayoutCoverColors(animatedBase, colorPalette.textHighlight),
                    LocalLayoutEnvironment provides environment
                ) {
                    PlayerLayoutView(pluginLayout.copy(height = rootHeight), Modifier.fillMaxWidth(), pluginState.binding::prepare) { node, nodeModifier ->
                        val scale = node.size.scale
                        when (node.type) {
                            LayoutNodeType.COVER -> Box(nodeModifier) {
                                AntiFlickerCoverImage(
                                    url = miniThumbUrl(displayedCleanCoverUrl),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(((node.maxSize ?: MINI_COVER_SIZE) * scale).dp).clip(node.layoutShape())
                                )
                                ListenTogetherCoverBadge(Modifier.align(Alignment.BottomEnd))
                            }
                            LayoutNodeType.SONG_TITLE -> MiniTitleText(title, nodeModifier, node.maxLines, scale)
                            LayoutNodeType.ARTIST -> MiniArtistText(artist, nodeModifier, scale)
                            LayoutNodeType.SONG_INFO -> Column(nodeModifier) {
                                MiniTitleText(title, Modifier, node.maxLines, scale)
                                MiniArtistText(artist, Modifier, scale)
                            }
                            LayoutNodeType.LIKE_BUTTON -> MiniLikeButton(likeMode, isLiked, onLikeClick, nodeModifier)
                            LayoutNodeType.CONTROLS -> Row(nodeModifier, verticalAlignment = Alignment.CenterVertically) {
                                node.buttons.forEach { button ->
                                    when (button) {
                                        "previous" -> MelodiaIconButton(onClick = onPrevious) {
                                            Icon(MelodiaIcons.SkipPrevious, contentDescription = S.nav.miniPreviousDesc, tint = MelodiaColors.OnPlayer, modifier = Modifier.size(28.dp * scale))
                                        }
                                        "playPause" -> MelodiaIconButton(onClick = onTogglePlay, style = MelodiaPress.Transport) {
                                            // 参照 SP：播放三角略高于圆圈，切歌最轻
                            PlayPauseIcon(displayedIsPlaying, MelodiaColors.OnPlayer, size = 31.dp, contentDescription = S.nav.miniPlayPauseDesc)
                                        }
                                        "next" -> MelodiaIconButton(onClick = onNext) {
                                            Icon(MelodiaIcons.SkipNext, contentDescription = S.nav.miniNextDesc, tint = MelodiaColors.OnPlayer, modifier = Modifier.size(28.dp * scale))
                                        }
                                    }
                                }
                            }
                            LayoutNodeType.PROGRESS -> MiniPlayerProgress(currentPositionProvider, duration, nodeModifier)
                            LayoutNodeType.TIME -> LayoutTimeText(node, currentPositionProvider, duration, nodeModifier)
                            LayoutNodeType.MINI_LYRIC -> Box(nodeModifier) {
                                MiniLyricLine(
                                    lyrics = pluginState.lyrics,
                                    currentLyricIndex = pluginState.lyricIndex,
                                    isPlaying = displayedIsPlaying,
                                    horizontalPadding = 0.dp,
                                    textAlign = node.textAlign,
                                    marquee = node.marquee
                                )
                            }
                            else -> Unit
                        }
                    }
                }
            } else Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 12.dp,
                            end = 6.dp,
                            top = if (expanded) 10.dp else 6.dp,
                            bottom = if (expanded) 10.dp else 6.dp
                        )
                ) {
                    // 封面+歌名歌手整体跟手平移，播放/下一首按钮不参与滑动
                    val connectedDevice = rememberCurrentOutputDevice()
                    MiniPlayerSlidingContent(
                        state = swipeState,
                        currentKey = displayedCurrentTrack.mediaId,
                        currentTitle = displayedCurrentTrack.title.ifBlank { S.common.unknownTitle },
                        currentArtist = displayedCurrentTrack.artist,
                        currentCoverUrl = displayedCleanCoverUrl,
                        previousQueueItem = displayedPreviousQueueItem,
                        nextQueueItem = displayedNextQueueItem,
                        connectedDevice = connectedDevice,
                        remoteDeviceName = remoteDeviceName,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (expanded) 52.dp else 44.dp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy((-2).dp)) {
                        if (onDeviceClick != null) {
                            MelodiaIconButton(onClick = onDeviceClick) {
                                Icon(
                                    imageVector = if (remoteDeviceName != null) MelodiaIcons.Computer else MelodiaIcons.Devices,
                                    contentDescription = S.nav.miniDeviceDesc,
                                    tint = if (remoteDeviceName != null) MelodiaColors.OnCoverAccent else MelodiaColors.OnPlayer,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        // 歌曲：带圈图标弹出选歌单面板，已在喜欢中时着主色显示对勾；播客：♡ 直接订阅电台
                        MiniLikeButton(likeMode, isLiked, onLikeClick)
                        // 播放/暂停按钮
                        MelodiaIconButton(onClick = onTogglePlay, style = MelodiaPress.Transport) {
                            PlayPauseIcon(displayedIsPlaying, MelodiaColors.OnPlayer, contentDescription = S.nav.miniPlayPauseDesc)
                        }
                        // 下一首按钮
                        MelodiaIconButton(onClick = onNext) {
                            Icon(
                                imageVector = MelodiaIcons.SkipNext,
                                contentDescription = S.nav.miniNextDesc,
                                tint = MelodiaColors.OnPlayer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
        
                // 底部进度条：自圆角曲线与平直直线交点开始和结束
                MiniPlayerProgress(
                    currentPositionProvider = currentPositionProvider,
                    duration = duration,
                    modifier = Modifier.padding(horizontal = miniPlayerCornerRadius)
                )
            }
        }
    }
}

// 插件声明了内容色才覆盖，否则沿用沉浸配色
@Composable
private fun MiniPlayerBackdropTheme(foreground: Color?, backgrounds: List<Color>, content: @Composable () -> Unit) {
    if (foreground != null) {
        val palette = LocalMelodiaPalette.current.withContentColor(foreground)
        CompositionLocalProvider(LocalImmersiveBasePalette provides palette, LocalMelodiaPalette provides palette) {
            ImmersiveTheme(backgrounds, content)
        }
    } else {
        ImmersiveTheme(backgrounds, content)
    }
}

private const val MINI_COVER_SIZE = 44f
private const val MINI_SEEK_STEP_MS = 10_000L
private const val MIN_PLUGIN_MINI_HEIGHT = 48f
private const val MAX_PLUGIN_MINI_HEIGHT = 140f

private fun miniThumbUrl(coverUrl: String): String =
    if ((coverUrl.startsWith("http://") || coverUrl.startsWith("https://")) && !coverUrl.contains('?')) {
        "$coverUrl?param=150y150"
    } else {
        coverUrl
    }

@Composable
private fun MiniLikeButton(
    likeMode: MiniPlayerLikeMode,
    isLiked: Boolean,
    onLikeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (likeMode == MiniPlayerLikeMode.Hidden) return
    val subscribe = likeMode == MiniPlayerLikeMode.Subscribe
    MelodiaIconButton(onClick = onLikeClick, modifier = modifier) {
        if (subscribe) {
            Icon(
                imageVector = if (isLiked) MelodiaIcons.FavoriteFilled else MelodiaIcons.Favorite,
                contentDescription = S.nav.miniSubscribeRadioDesc,
                tint = if (isLiked) MelodiaColors.OnCoverAccent else MelodiaColors.OnPlayer,
                modifier = Modifier.size(25.dp)
            )
        } else {
            CollectToggleIcon(
                collected = isLiked,
                size = 25.dp,
                tint = MelodiaColors.OnPlayer,
                collectedTint = MelodiaColors.OnCoverAccent
            )
        }
    }
}

@Composable
private fun MiniTitleText(title: String, modifier: Modifier, lines: Int, scale: Float) {
    Text(
        text = title,
        color = MelodiaColors.OnPlayer,
        fontSize = (14 * scale).sp,
        fontWeight = FontWeight.Bold,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun MiniArtistText(artist: String, modifier: Modifier, scale: Float) {
    Text(
        text = artist,
        color = MelodiaColors.OnCoverSecondary,
        fontSize = (12 * scale).sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

// 单层的展示数据 + 位置：按 key驱动 Compose 复用，见 MiniPlayerSlidingContent 顶部注释
private class MiniPlayerSlideLayer(
    val key: Any,
    val title: String,
    val artist: String,
    val coverUrl: String,
    val connectedDevice: AudioDeviceInfo?,
    val remoteDeviceName: String?,
    val translationXProvider: () -> Float
)

// 封面+歌名歌手整体的跟手平移容器：当前/上一首/下一首三层叠放，靠 state.offsetX 联动。
@Composable
private fun MiniPlayerSlidingContent(
    state: SwipeToSkipCoverState,
    currentKey: Any,
    currentTitle: String,
    currentArtist: String,
    currentCoverUrl: String,
    previousQueueItem: QueueItem?,
    nextQueueItem: QueueItem?,
    connectedDevice: AudioDeviceInfo?,
    remoteDeviceName: String? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { state.containerWidthPx = it.width.toFloat() }
    ) {
        val shouldShowNeighbors = state.isDragActive || state.isTransitioning || state.offsetX != 0f
        val layers = buildList {
            if (shouldShowNeighbors) {
                previousQueueItem?.let { item ->
                    add(
                        MiniPlayerSlideLayer(
                            // QueueItem.songId 是 Long，currentKey（mediaId）是 String，
                            // 统一转成 String 才能在角色切换（下一首→当前）时被 Compose 判定为同一个 key
                            key = item.songId.toString(),
                            title = item.title,
                            artist = item.artist,
                            coverUrl = rememberQueueItemCoverUrl(item.coverUrl, item.songId, item.localUri),
                            connectedDevice = null,
                            remoteDeviceName = null,
                            translationXProvider = { state.offsetX - state.containerWidthPx }
                        )
                    )
                }
            }
            add(
                MiniPlayerSlideLayer(
                    key = currentKey,
                    title = currentTitle,
                    artist = currentArtist,
                    coverUrl = currentCoverUrl,
                    connectedDevice = connectedDevice,
                    remoteDeviceName = remoteDeviceName,
                    translationXProvider = { state.offsetX }
                )
            )
            if (shouldShowNeighbors) {
                nextQueueItem?.let { item ->
                    add(
                        MiniPlayerSlideLayer(
                            // 队列只有两首歌时上一首/下一首指向同一首曲目，key 会撞上前面那层，加个后缀区分开；
                            // 统一转成 String 才能在角色切换（下一首→当前）时被 Compose 判定为同一个 key
                            key = if (item.songId == previousQueueItem?.songId) "${item.songId}-next" else item.songId.toString(),
                            title = item.title,
                            artist = item.artist,
                            coverUrl = rememberQueueItemCoverUrl(item.coverUrl, item.songId, item.localUri),
                            connectedDevice = null,
                            remoteDeviceName = null,
                            translationXProvider = { state.offsetX + state.containerWidthPx }
                        )
                    )
                }
            }
        }
        layers.forEach { layer ->
            key(layer.key) {
                MiniPlayerContentRow(
                    title = layer.title,
                    artist = layer.artist,
                    coverUrl = layer.coverUrl,
                    connectedDevice = layer.connectedDevice,
                    remoteDeviceName = layer.remoteDeviceName,
                    translationXProvider = layer.translationXProvider
                )
            }
        }
    }
}

// 单层：封面 + 歌名/歌手
@Composable
private fun MiniPlayerContentRow(
    title: String,
    artist: String,
    coverUrl: String,
    connectedDevice: AudioDeviceInfo?,
    remoteDeviceName: String?,
    translationXProvider: () -> Float
) {
    val thumbUrl = remember(coverUrl) { miniThumbUrl(coverUrl) }
    val activeDeviceLabel = remoteDeviceName?.let { S.nav.playingOnDevice(it) } ?: connectedDevice?.let { deviceLabel(it) }
    val activeDeviceIcon = when {
        remoteDeviceName != null -> MelodiaIcons.Computer
        connectedDevice != null -> deviceIcon(connectedDevice.type)
        else -> null
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { translationX = translationXProvider() }
    ) {
        Box {
            AntiFlickerCoverImage(
                url = thumbUrl,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(RadiusCompact))
            )
            ListenTogetherCoverBadge(Modifier.align(Alignment.BottomEnd))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            val titleLine = if (activeDeviceLabel != null && artist.isNotBlank()) "$title · $artist" else title
            Text(
                text = titleLine,
                color = MelodiaColors.OnPlayer,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeight = 16.sp
                ),
                modifier = Modifier.fadingMarquee()
            )
            if (activeDeviceLabel != null && activeDeviceIcon != null) {
                Spacer(modifier = Modifier.height(1.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = activeDeviceIcon,
                        contentDescription = null,
                        tint = MelodiaColors.OnCoverAccent,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = activeDeviceLabel,
                        color = MelodiaColors.OnCoverAccent,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeight = 13.sp
                        )
                    )
                }
            } else if (artist.isNotBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = artist,
                    color = MelodiaColors.OnCoverSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeight = 14.sp
                    )
                )
            }
        }
    }
}

// 进度条组件
@Composable
fun MiniPlayerProgress(
    currentPositionProvider: () -> Long,
    duration: Long,
    modifier: Modifier = Modifier,
    trackColor: Color = MelodiaColors.OnPlayer.copy(alpha = 0.18f),
    progressColor: Color = MelodiaColors.Accent
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(progressScaled(2.dp))
            .clip(CircleShape)
            .background(trackColor)
    ) {
        val currentPosition = currentPositionProvider()
        val progress = if (duration > 0) currentPosition.toFloat() / duration else 0f
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(progressColor)
        )
    }
}

//底部导航栏。expanded=true 时用于平板宽屏下的独立悬浮卡片（圆角、不贴屏幕边缘），
//expanded=false 时是手机上贴底通栏的现状实现
@Composable
fun MelodiaNavigationBar(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit,
    bottomBarLayout: List<BottomBarItemSetting> = BottomBarLayout.DEFAULT,
    iconOnly: Boolean = false,
    activeTab: Screen? = null,
    expanded: Boolean = false,
    transparentBackground: Boolean = false,
    isLocalMode: Boolean = false,
    onOpenSidebar: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // 平板宽屏下用 MelodiaColors.Surface + 描边，避免和页面背景融为一体
    val hasBackdrop = !expanded && MelodiaColors.HasBackdrop
    Surface(
        color = when {
            expanded -> MelodiaColors.Surface
            hasBackdrop || transparentBackground -> Color.Transparent
            else -> MelodiaColors.NavigationBar
        },
        shape = if (expanded) RoundedCornerShape(InfoCardRadius) else RectangleShape,
        modifier = modifier
            .fillMaxWidth()
            .then(
                // 有皮肤背景图时底栏按原配色归属取对齐的背景：深色同页面，浅色同画布
                when {
                    !hasBackdrop -> Modifier
                    MelodiaColors.IsDark -> Modifier.paneBackdrop(MelodiaColors.NavigationBar)
                    else -> Modifier.canvasBackdrop(MelodiaColors.NavigationBar)
                }
            )
            .then(
                if (expanded) {
                    Modifier
                        .fillMaxHeight()
                        .border(0.5.dp, if (MelodiaColors.IsDark) MelodiaColors.TextPrimary.copy(alpha = 0.14f) else MelodiaColors.Outline, RoundedCornerShape(InfoCardRadius))
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (expanded) {
                        Modifier.fillMaxHeight()
                    } else {
                        Modifier.navigationBarsPadding().height(60.dp)
                    }
                )
                .padding(
                    top = if (iconOnly) 4.dp else 6.dp,
                    bottom = if (iconOnly) 4.dp else 4.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val navStrings = S.nav
            val navItems = if (isLocalMode) {
                listOf(
                    Triple(navStrings.localTabLibrary, MelodiaIcons.LocalMusic, Screen.Home),
                    Triple(navStrings.localTabPlaylists, MelodiaIcons.Library, Screen.LocalPlaylists),
                    Triple(navStrings.localTabDownloads, MelodiaIcons.Download, Screen.Downloads),
                    Triple(navStrings.localTabMe, MelodiaIcons.Person, Screen.MyProfile)
                )
            } else {
                bottomBarLayout.filter { it.visible }.map { setting ->
                    val label = setting.item.localizedTitle(navStrings)
                    when (setting.item) {
                        BottomBarItem.HOME -> Triple(label, MelodiaIcons.Home, Screen.Home)
                        BottomBarItem.SEARCH -> Triple(label, MelodiaIcons.Search, Screen.Search)
                        BottomBarItem.LIBRARY -> Triple(label, MelodiaIcons.Library, Screen.Library)
                        BottomBarItem.LOCAL_MUSIC -> Triple(label, MelodiaIcons.LocalMusic, Screen.LocalMusic)
                        BottomBarItem.DOWNLOADS -> Triple(label, MelodiaIcons.Download, Screen.Downloads)
                        BottomBarItem.CLOUD -> Triple(label, MelodiaIcons.Cloud, Screen.Cloud)
                        BottomBarItem.PROFILE -> Triple(label, MelodiaIcons.Person, Screen.MyProfile)
                    }
                }
            }

            navItems.forEach { (label, icon, targetScreen) ->
                val isSidebarAction = isLocalMode && targetScreen == Screen.MyProfile
                val isSelected = if (isSidebarAction) false else activeTab?.let { it == targetScreen } ?: (currentScreen == targetScreen)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .pressable(MelodiaPress.Tab) {
                            if (isSidebarAction) onOpenSidebar() else onNavigate(targetScreen)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // 参照 SP：无药丸底，主页选中切实心
                    Icon(
                        imageVector = if (isSelected && targetScreen == Screen.Home) MelodiaIcons.HomeFilled else icon,
                        contentDescription = label,
                        tint = if (isSelected) MelodiaColors.Accent else MelodiaColors.TextSecondary,
                        modifier = Modifier.size(26.dp)
                    )
                    if (!iconOnly) Spacer(modifier = Modifier.height(2.dp))
                    if (!iconOnly) {
                        Text(
                            text = label,
                            color = if (isSelected) MelodiaColors.AccentText else MelodiaColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

internal fun BottomBarItem.localizedTitle(nav: NavStrings): String = when (this) {
    BottomBarItem.HOME -> nav.tabHome
    BottomBarItem.SEARCH -> nav.tabSearch
    BottomBarItem.LIBRARY -> nav.tabLibrary
    BottomBarItem.LOCAL_MUSIC -> nav.tabLocalMusic
    BottomBarItem.DOWNLOADS -> nav.tabDownloads
    BottomBarItem.CLOUD -> nav.tabCloud
    BottomBarItem.PROFILE -> nav.tabProfile
}

// 插件迷你条用到的歌词与绑定状态；只在有插件布局时读取，和播放页共用同一个 PlayerViewModel
private class MiniPluginState(
    val binding: PlayerBindingState,
    val lyrics: List<LyricLine>,
    val lyricIndex: Int,
    private val viewModel: PlayerViewModel
) {
    fun seekTo(positionMs: Long) = viewModel.seekToTime(positionMs)

    // 列表循环 → 单曲循环 → 随机 → 列表循环
    fun cyclePlayMode() {
        if (binding.playMode == PlayMode.LIST_LOOP) viewModel.playerManager.toggleRepeat() else viewModel.playerManager.toggleShuffle()
    }
}

@Composable
private fun rememberMiniPluginState(
    title: String,
    artist: String,
    mediaId: String,
    isPlaying: Boolean,
    isLiked: Boolean,
    isPodcast: Boolean
): MiniPluginState {
    val playerViewModel: PlayerViewModel = koinViewModel()
    val songState by playerViewModel.songDetailState.collectAsStateWithLifecycle()
    val lyricIndex by playerViewModel.currentLyricIndex.collectAsStateWithLifecycle()
    val playMode by playerViewModel.playerManager.playMode.collectAsStateWithLifecycle()
    val playContext by playerViewModel.playerManager.playContext.collectAsStateWithLifecycle()
    val podcast by playerViewModel.podcastState.collectAsStateWithLifecycle()
    val qualityLabel = rememberPlaybackQualityLabel(playerViewModel, mediaId, isPodcast)
    val lyrics = songState.lyrics
    return MiniPluginState(
        binding = PlayerBindingState(
            title = title,
            artist = artist,
            album = songState.songDetail?.al?.name.orEmpty(),
            source = playSourceText(playContext, podcast.radioName).second.orEmpty(),
            quality = qualityLabel.orEmpty(),
            playing = isPlaying,
            liked = isLiked,
            isPodcast = isPodcast,
            hasLyrics = lyrics.isNotEmpty() && !(lyrics.size == 1 && lyrics[0].text == "纯音乐"),
            playMode = playMode
        ),
        lyrics = lyrics,
        lyricIndex = lyricIndex,
        viewModel = playerViewModel
    )
}
