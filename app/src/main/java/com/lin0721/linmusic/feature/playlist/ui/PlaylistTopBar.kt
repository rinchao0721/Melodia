package com.lin0721.linmusic.feature.playlist.ui

import com.lin0721.linmusic.core.ui.components.PlayPauseIcon
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.interaction.pressScale
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.headerCoverBase
import com.lin0721.linmusic.core.ui.theme.paneBackdrop
import com.lin0721.linmusic.core.ui.theme.themedShadow
import com.lin0721.linmusic.core.ui.theme.uiTween
import kotlin.math.roundToInt
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ChevronLeft

// ────────────────────────────────────────────────────────────────────────────
// 固定 Overlay 顶栏
// 进入时背景 alpha=0（完全透明，视觉上不存在）
// 滚动后 alpha 随 progress 增大直到完全不透明
// ────────────────────────────────────────────────────────────────────────────
@Composable
fun PlaylistTopBar(
    title: String,
    progressProvider: () -> Float,
    overlayHeight: Dp,
    statusBarHeight: Dp,
    dominantColor: Color,
    onBack: () -> Unit,
    onScrollToTop: () -> Unit = {}
) {
    val isScrolled by remember(progressProvider) {
        derivedStateOf { progressProvider() > 0f }
    }
    // 取色完成时颜色平滑过渡，不直接跳变；跟顶栏同样的后处理，压暗一档再用
    val animatedDominant by animateColorAsState(
        targetValue = dominantColor,
        animationSpec = uiTween(800),
        label = "playlist_topbar_color"
    )
    val fillColor = headerCoverBase(animatedDominant, 0.35f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(overlayHeight)
            .then(
                if (fillColor == null) {
                    Modifier.paneBackdrop(MelodiaColors.Background, alpha = progressProvider)
                } else {
                    Modifier.drawBehind {
                        val a = progressProvider().coerceIn(0f, 1f)
                        if (a > 0f) {
                            drawRect(fillColor.copy(alpha = a))
                        }
                    }
                }
            )
            .zIndex(8f)
            // 页面滚动显色后拦截空白点击，触发返回顶部并防止手势穿透到下方歌曲
            .then(
                if (isScrolled) {
                    Modifier.pointerInput(onScrollToTop) {
                        detectTapGestures {
                            onScrollToTop()
                        }
                    }
                } else {
                    Modifier
                }
            )
            .padding(top = statusBarHeight) // 内容区域被挤到状态栏下方
    ) {
        // 返回键
        MelodiaIconButton(
            onClick  = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp)
        ) {
            Icon(MelodiaIcons.ChevronLeft, S.common.back,
                tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(32.dp))
        }
        // 歌单名称：随着滚动淡入及向上微移
        Text(
            text       = title,
            color      = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            fontSize   = 17.sp,
            maxLines   = 1,
            overflow   = TextOverflow.Ellipsis,
            modifier   = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 60.dp)
                .graphicsLayer {
                    val a = ((progressProvider() - 0.6f) / 0.4f).coerceIn(0f, 1f)
                    alpha = a
                    translationY = (1f - a) * 8.dp.toPx()
                }
        )
    }
}

// 播放按钮的"共享元素"式停靠：全程跟随它在歌单页里的真实位置，到达停靠位后锁停。
// 用 provider 而不是直接传 Float，是为了让状态读取发生在 offset{} 的布局阶段而不是
// 组合阶段，避免每次位置更新都触发整棵树重组导致跟手时明显的抖动
@Composable
fun BoxScope.PlaylistDockedPlayButton(
    dockedOffsetYProvider: () -> Float,
    isCurrentlyPlayingThis: Boolean,
    onPlayAll: () -> Unit
) {
    val playInteraction = remember { MutableInteractionSource() }
    FloatingActionButton(
        onClick        = onPlayAll,
        containerColor = MaterialTheme.colorScheme.primary,
        shape          = CircleShape,
        interactionSource = playInteraction,
        modifier       = Modifier
            .pressScale(MelodiaPress.Transport, playInteraction)
            .align(Alignment.TopEnd)
            .padding(end = MelodiaSpacing.md)
            .offset { IntOffset(0, dockedOffsetYProvider().roundToInt()) }
            .size(56.dp)
            .zIndex(10f)
            .themedShadow(8.dp, CircleShape)
    ) {
        val p = S.playlist
        PlayPauseIcon(
            isPlaying = isCurrentlyPlayingThis,
            tint = MaterialTheme.colorScheme.onPrimary,
            size = 32.dp,
            contentDescription = if (isCurrentlyPlayingThis) p.pauseDesc else p.playDesc
        )
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 拖拽调整歌曲顺序专属顶栏
// ────────────────────────────────────────────────────────────────────────────
@Composable
fun PlaylistReorderTopBar(
    overlayHeight: Dp,
    statusBarHeight: Dp,
    isSaving: Boolean,
    onCancel: () -> Unit,
    onDone: () -> Unit
) {
    val p = S.playlist
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(overlayHeight)
            .paneBackdrop(MaterialTheme.colorScheme.background)
            .zIndex(8f)
            // 拦截排序顶栏空白处点击，防止手势穿透到底层列表
            .pointerInput(Unit) {
                detectTapGestures { }
            }
            .padding(top = statusBarHeight)
    ) {
        // 左侧取消
        com.lin0721.linmusic.core.ui.components.MelodiaTextButton(
            onClick = onCancel,
            enabled = !isSaving,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = MelodiaSpacing.sm)
        ) {
            Text(
                text = S.common.cancel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 15.sp
            )
        }

        // 中间标题
        Text(
            text = p.reorderSongsTitle,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            modifier = Modifier.align(Alignment.Center)
        )

        // 右侧完成 / 保存中指示器
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = MelodiaSpacing.sm),
            contentAlignment = Alignment.Center
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp
                )
            } else {
                com.lin0721.linmusic.core.ui.components.MelodiaTextButton(
                    onClick = onDone
                ) {
                    Text(
                        text = p.doneAction,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

