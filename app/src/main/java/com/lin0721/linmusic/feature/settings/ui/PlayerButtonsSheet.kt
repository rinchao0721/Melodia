package com.lin0721.linmusic.feature.settings.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.preferences.PlayerActionButtonSetting
import com.lin0721.linmusic.core.preferences.PlayerButton
import com.lin0721.linmusic.core.preferences.PlayerButtonLayout
import com.lin0721.linmusic.core.preferences.PlayerButtonLayoutConfig
import com.lin0721.linmusic.core.preferences.PlayerLayoutEditTarget
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.PlayPauseIcon
import com.lin0721.linmusic.core.ui.icons.Comment
import com.lin0721.linmusic.core.ui.icons.Devices
import com.lin0721.linmusic.core.ui.icons.Favorite
import com.lin0721.linmusic.core.ui.icons.Forward15
import com.lin0721.linmusic.core.ui.icons.HighQuality
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Menu
import com.lin0721.linmusic.core.ui.icons.Moon
import com.lin0721.linmusic.core.ui.icons.MoreVert
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Repeat
import com.lin0721.linmusic.core.ui.icons.RepeatOne
import com.lin0721.linmusic.core.ui.icons.Replay15
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.core.ui.icons.Shuffle
import com.lin0721.linmusic.core.ui.icons.SkipNext
import com.lin0721.linmusic.core.ui.icons.SkipPrevious
import com.lin0721.linmusic.core.ui.icons.Sparkle
import com.lin0721.linmusic.core.ui.icons.Subtitles
import com.lin0721.linmusic.core.ui.icons.ThumbDown
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.outlinedControls
import com.lin0721.linmusic.core.ui.theme.styledButtonShape
import com.lin0721.linmusic.core.ui.theme.themedShadow
import com.lin0721.linmusic.core.ui.theme.uiSpring
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.player.ui.PlayerSlotButton
import com.lin0721.linmusic.feature.player.ui.QualityBadgeText
import kotlin.math.roundToInt

private const val PREVIEW_ICON_ENTER_MS = 180
private const val PREVIEW_ICON_EXIT_MS = 150
private const val SHEET_SYNC_DURATION_MS = 220

// 播放页按钮可视化自定义弹层：顶部模拟播放页点选区域，下方展示候选网格与排序
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerButtonsSheet(
    config: PlayerButtonLayoutConfig,
    onConfigChange: (PlayerButtonLayoutConfig) -> Unit,
    onDismiss: () -> Unit,
    playMode: PlayMode = PlayMode.LIST_LOOP
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    val motion = LocalUiMotion.current
    val currentOnConfigChange by rememberUpdatedState(onConfigChange)

    var currentConfig by remember { mutableStateOf(PlayerButtonLayout.normalize(config)) }
    var editTarget by remember { mutableStateOf(PlayerLayoutEditTarget.LEFT_SLOT) }
    var draggedItem by remember { mutableStateOf<PlayerButton?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val rowHeights = remember { mutableStateMapOf<PlayerButton, Int>() }

    LaunchedEffect(config) {
        if (draggedItem == null) currentConfig = PlayerButtonLayout.normalize(config)
    }

    fun commit(next: PlayerButtonLayoutConfig) {
        val normalized = PlayerButtonLayout.normalize(next)
        currentConfig = normalized
        currentOnConfigChange(normalized)
    }

    fun onDrag(deltaY: Float) {
        val item = draggedItem ?: return
        dragOffset += deltaY
        val list = currentConfig.actionButtons
        var index = list.indexOfFirst { it.item == item }
        if (index < 0) return
        var swapped = false
        while (index < list.lastIndex) {
            val nextHeight = rowHeights[list[index + 1].item]?.toFloat() ?: break
            if (dragOffset <= nextHeight) break
            currentConfig = PlayerButtonLayout.moveActionButton(currentConfig, index, index + 1)
            dragOffset -= nextHeight
            index += 1
            swapped = true
        }
        while (index > 0) {
            val prevHeight = rowHeights[list[index - 1].item]?.toFloat() ?: break
            if (dragOffset >= -prevHeight) break
            currentConfig = PlayerButtonLayout.moveActionButton(currentConfig, index, index - 1)
            dragOffset += prevHeight
            index -= 1
            swapped = true
        }
        if (index == 0) dragOffset = dragOffset.coerceAtLeast(0f)
        if (index == list.lastIndex) dragOffset = dragOffset.coerceAtMost(0f)
        if (swapped) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun onDragEnd() {
        if (draggedItem == null) return
        draggedItem = null
        dragOffset = 0f
        commit(currentConfig)
    }

    // 防止全展开状态下继续上滑触发底栏物理回弹抽搐
    val blockUpwardOverScroll = remember(sheetState) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = if (sheetState.targetValue == SheetValue.Expanded && available.y < 0f) {
                Offset(0f, available.y)
            } else Offset.Zero

            override suspend fun onPreFling(available: Velocity): Velocity =
                if (sheetState.targetValue == SheetValue.Expanded && available.y < 0f) {
                    Velocity(0f, available.y)
                } else Velocity.Zero

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                if (sheetState.targetValue == SheetValue.Expanded && available.y < 0f) {
                    Velocity(0f, available.y)
                } else Velocity.Zero
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        val maxSheetContentHeight = (LocalConfiguration.current.screenHeightDp * 0.86f).dp
        val pd = S.settingsDetail.playbackDownload
        val common = S.common
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetContentHeight)
                .nestedScroll(blockUpwardOverScroll)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = MelodiaSpacing.lg)
                .padding(bottom = MelodiaSpacing.lg)
        ) {
            Text(
                text = pd.playerButtonsTitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = pd.playerButtonsSubtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = MelodiaSpacing.sm)
            )

            // 顶部模拟播放页预览卡片
            PlayerLayoutPreviewCard(
                config = currentConfig,
                playMode = playMode,
                editTarget = editTarget,
                onSelectTarget = { editTarget = it }
            )

            Spacer(modifier = Modifier.height(MelodiaSpacing.md))

            // 下方编辑区：单一 AnimatedContent 同步完成内容交叉淡变与 220ms 高度伸缩，与高亮框移动同步
            AnimatedContent(
                targetState = editTarget == PlayerLayoutEditTarget.ACTION_ROW,
                modifier = Modifier.fillMaxWidth(),
                transitionSpec = {
                    motion.transform(
                        (fadeIn(motion.tween(SHEET_SYNC_DURATION_MS)) togetherWith
                            fadeOut(motion.tween(SHEET_SYNC_DURATION_MS)))
                            .using(
                                SizeTransform(clip = false) { _, _ ->
                                    motion.tween(SHEET_SYNC_DURATION_MS)
                                }
                            )
                    )
                },
                label = "playerButtonsEditArea"
            ) { isActionRow ->
                    if (!isActionRow) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val isLeft = editTarget == PlayerLayoutEditTarget.LEFT_SLOT
                            val selectedSlot = if (isLeft) currentConfig.leftSlot else currentConfig.rightSlot
                            Text(
                                text = if (isLeft) pd.leftSlotCandidatesTitle else pd.rightSlotCandidatesTitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            ButtonCandidateGrid(
                                items = PlayerButton.SLOT_CANDIDATES,
                                columns = 3,
                                isSelected = { it == selectedSlot },
                                onItemClick = { candidate ->
                                    commit(PlayerButtonLayout.replaceSlot(currentConfig, editTarget, candidate))
                                }
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = pd.actionRowButtonsTitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            val visibleSet = remember(currentConfig.actionButtons) {
                                currentConfig.actionButtons.filter { it.visible }.map { it.item }.toSet()
                            }
                            ButtonCandidateGrid(
                                items = PlayerButton.ACTION_CANDIDATES,
                                columns = 4,
                                isSelected = { it in visibleSet },
                                onItemClick = { candidate ->
                                    commit(PlayerButtonLayout.toggleActionButton(currentConfig, candidate))
                                }
                            )

                            HorizontalDivider(
                                color = MelodiaColors.Divider,
                                modifier = Modifier.padding(vertical = MelodiaSpacing.sm)
                            )

                            Text(
                                text = pd.displayOrderHint,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )

                            currentConfig.actionButtons.forEach { setting ->
                                key(setting.item) {
                                    PlayerActionOrderRow(
                                        setting = setting,
                                        isDragging = draggedItem == setting.item,
                                        dragOffsetY = if (draggedItem == setting.item) dragOffset else 0f,
                                        onHeightMeasured = { rowHeights[setting.item] = it },
                                        onDragStart = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            draggedItem = setting.item
                                            dragOffset = 0f
                                        },
                                        onDrag = ::onDrag,
                                        onDragEnd = ::onDragEnd
                                    )
                                }
                            }
                        }
                    }
                }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = MelodiaSpacing.md),
                horizontalArrangement = Arrangement.Center
            ) {
                MelodiaButton(
                    onClick = { commit(PlayerButtonLayout.DEFAULT) },
                    enabled = draggedItem == null && currentConfig != PlayerButtonLayout.DEFAULT
                ) {
                    Text(common.resetToDefault)
                }
            }
        }
    }
}

private data class TargetBounds(
    val offset: IntOffset,
    val size: IntSize
)

@Composable
private fun PlayerLayoutPreviewCard(
    config: PlayerButtonLayoutConfig,
    playMode: PlayMode,
    editTarget: PlayerLayoutEditTarget,
    onSelectTarget: (PlayerLayoutEditTarget) -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    val slotShape = RoundedCornerShape(12.dp)
    val primary = MaterialTheme.colorScheme.primary
    val outlined = outlinedControls
    val motion = LocalUiMotion.current
    val density = LocalDensity.current
    val pd = S.settingsDetail.playbackDownload

    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val targetBounds = remember { mutableStateMapOf<PlayerLayoutEditTarget, TargetBounds>() }

    fun updateTargetBounds(target: PlayerLayoutEditTarget, coords: LayoutCoordinates) {
        val parent = containerCoords ?: return
        if (!parent.isAttached || !coords.isAttached) return
        val rect = parent.localBoundingBoxOf(coords, clipBounds = false)
        val next = TargetBounds(
            offset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt()),
            size = IntSize(rect.width.roundToInt(), rect.height.roundToInt())
        )
        if (targetBounds[target] != next) {
            targetBounds[target] = next
        }
    }

    val activeBounds = targetBounds[editTarget]

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .border(1.dp, MelodiaColors.Divider, cardShape)
            .padding(horizontal = MelodiaSpacing.sm, vertical = MelodiaSpacing.md)
            .onGloballyPositioned { containerCoords = it }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)
        ) {
            // 播控行预览：左槽位 / 上一首 / 播放 / 下一首 / 右槽位
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(slotShape)
                        .border(1.dp, MelodiaColors.Divider, slotShape)
                        .onGloballyPositioned { updateTargetBounds(PlayerLayoutEditTarget.LEFT_SLOT, it) }
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PreviewSlotButton(
                        buttonKey = config.leftSlot.key,
                        playMode = playMode,
                        onClick = { onSelectTarget(PlayerLayoutEditTarget.LEFT_SLOT) }
                    )
                }

                // 中间固定三键：固定不可点
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val transportOutline = if (outlined) Modifier.border(1.dp, MelodiaColors.Outline, CircleShape) else Modifier
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .then(transportOutline),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MelodiaIcons.SkipPrevious,
                            contentDescription = pd.controlPrevious,
                            tint = MelodiaColors.TextSecondary.copy(alpha = 0.55f),
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(styledButtonShape(CircleShape))
                            .background(
                                if (outlined) Color.Transparent
                                else MelodiaColors.TextPrimary.copy(alpha = 0.72f)
                            )
                            .then(
                                if (outlined) Modifier.border(2.dp, MelodiaColors.TextPrimary.copy(alpha = 0.72f), styledButtonShape(CircleShape))
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        PlayPauseIcon(
                            isPlaying = false,
                            tint = if (outlined) MelodiaColors.TextPrimary.copy(alpha = 0.72f) else MelodiaColors.InverseText,
                            size = 34.dp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .then(transportOutline),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MelodiaIcons.SkipNext,
                            contentDescription = pd.controlNext,
                            tint = MelodiaColors.TextSecondary.copy(alpha = 0.55f),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(slotShape)
                        .border(1.dp, MelodiaColors.Divider, slotShape)
                        .onGloballyPositioned { updateTargetBounds(PlayerLayoutEditTarget.RIGHT_SLOT, it) }
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PreviewSlotButton(
                        buttonKey = config.rightSlot.key,
                        playMode = playMode,
                        onClick = { onSelectTarget(PlayerLayoutEditTarget.RIGHT_SLOT) }
                    )
                }
            }

            // 工具行预览
            val visibleActions = remember(config) {
                PlayerButtonLayout.resolveActionButtons(emptyList(), config)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(slotShape)
                    .border(1.dp, MelodiaColors.Divider, slotShape)
                    .onGloballyPositioned { updateTargetBounds(PlayerLayoutEditTarget.ACTION_ROW, it) }
                    .pressable(MelodiaPress.Row) { onSelectTarget(PlayerLayoutEditTarget.ACTION_ROW) }
                    .padding(horizontal = MelodiaSpacing.sm, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = visibleActions,
                    contentKey = { it.joinToString(",") },
                    transitionSpec = {
                        motion.transform(
                            ContentTransform(
                                targetContentEnter = fadeIn(motion.tween(PREVIEW_ICON_ENTER_MS)) +
                                    scaleIn(initialScale = 0.85f, animationSpec = motion.tween(PREVIEW_ICON_ENTER_MS)),
                                initialContentExit = fadeOut(motion.tween(PREVIEW_ICON_EXIT_MS)) +
                                    scaleOut(targetScale = 0.85f, animationSpec = motion.tween(PREVIEW_ICON_EXIT_MS)),
                                sizeTransform = null
                            )
                        )
                    },
                    label = "previewActionRow"
                ) { actions ->
                    if (actions.isEmpty()) {
                        Text(
                            text = pd.noActionButtonsHint,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            actions.forEach { key ->
                                if (key == PlayerButton.QUALITY.key) {
                                    QualityBadgeText(label = "Hi-Res", onClick = null)
                                } else {
                                    val button = PlayerButton.fromKey(key)
                                    if (button != null) {
                                        Icon(
                                            imageVector = playerButtonIcon(button),
                                            contentDescription = pd.playerButtonTitle(button),
                                            tint = MelodiaColors.TextSecondary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 平滑移动与缩放的选中高亮框
        if (activeBounds != null) {
            val animOffset by animateIntOffsetAsState(
                targetValue = activeBounds.offset,
                animationSpec = uiTween(SHEET_SYNC_DURATION_MS),
                label = "previewHighlightOffset"
            )
            val animWidth by animateDpAsState(
                targetValue = with(density) { activeBounds.size.width.toDp() },
                animationSpec = uiTween(SHEET_SYNC_DURATION_MS),
                label = "previewHighlightWidth"
            )
            val animHeight by animateDpAsState(
                targetValue = with(density) { activeBounds.size.height.toDp() },
                animationSpec = uiTween(SHEET_SYNC_DURATION_MS),
                label = "previewHighlightHeight"
            )
            Box(
                modifier = Modifier
                    .offset { animOffset }
                    .size(width = animWidth, height = animHeight)
                    .clip(slotShape)
                    .background(primary.copy(alpha = 0.12f))
                    .border(1.5.dp, primary, slotShape)
            )
        }
    }
}

@Composable
private fun PreviewSlotButton(
    buttonKey: String,
    playMode: PlayMode,
    onClick: () -> Unit
) {
    val motion = LocalUiMotion.current
    AnimatedContent(
        targetState = buttonKey,
        transitionSpec = {
            motion.transform(
                ContentTransform(
                    targetContentEnter = fadeIn(motion.tween(PREVIEW_ICON_ENTER_MS)) +
                        scaleIn(initialScale = 0.85f, animationSpec = motion.tween(PREVIEW_ICON_ENTER_MS)),
                    initialContentExit = fadeOut(motion.tween(PREVIEW_ICON_EXIT_MS)) +
                        scaleOut(targetScale = 0.85f, animationSpec = motion.tween(PREVIEW_ICON_EXIT_MS)),
                    sizeTransform = null
                )
            )
        },
        label = "previewSlotIcon"
    ) { key ->
        PlayerSlotButton(
            buttonKey = key,
            playMode = playMode,
            onToggleShuffle = onClick,
            onToggleRepeat = onClick,
            isPersonalFm = false,
            onTrashFm = onClick,
            isLiked = false,
            onToggleLike = onClick,
            isHeartModeActive = false,
            isHeartModeAvailable = true,
            onToggleIntelligence = onClick,
            onSeekBack = onClick,
            onSeekForward = onClick,
            sleepTimerActive = false,
            onSleepTimerClick = onClick,
            onDislikeNotSupported = onClick,
            iconSize = 26.dp
        )
    }
}

@Composable
private fun ButtonCandidateGrid(
    items: List<PlayerButton>,
    columns: Int,
    isSelected: (PlayerButton) -> Boolean,
    onItemClick: (PlayerButton) -> Unit
) {
    val rows = remember(items, columns) { items.chunked(columns) }
    val itemShape = RoundedCornerShape(10.dp)
    val primary = MaterialTheme.colorScheme.primary
    val pd = S.settingsDetail.playbackDownload

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { item ->
                    val selected = isSelected(item)
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) primary.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        animationSpec = uiTween(PREVIEW_ICON_ENTER_MS),
                        label = "gridItemBg"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) primary else MelodiaColors.Divider,
                        animationSpec = uiTween(PREVIEW_ICON_ENTER_MS),
                        label = "gridItemBorder"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = uiTween(PREVIEW_ICON_ENTER_MS),
                        label = "gridItemIconTint"
                    )
                    val textTint by animateColorAsState(
                        targetValue = if (selected) primary else MaterialTheme.colorScheme.onSurface,
                        animationSpec = uiTween(PREVIEW_ICON_ENTER_MS),
                        label = "gridItemTextTint"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(itemShape)
                            .background(bgColor)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = borderColor,
                                shape = itemShape
                            )
                            .pressable(MelodiaPress.Card) { onItemClick(item) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (item == PlayerButton.PLAY_MODE) {
                            // 三态模式用三个小图标并排示意，与循环模式区分
                            Box(
                                modifier = Modifier.height(22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = MelodiaIcons.Repeat,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Icon(
                                        imageVector = MelodiaIcons.RepeatOne,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Icon(
                                        imageVector = MelodiaIcons.Shuffle,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = playerButtonIcon(item),
                                contentDescription = pd.playerButtonTitle(item),
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = pd.playerButtonTitle(item),
                            color = textTint,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PlayerActionOrderRow(
    setting: PlayerActionButtonSetting,
    isDragging: Boolean,
    dragOffsetY: Float,
    onHeightMeasured: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val liftSpec = uiSpring<Dp>(stiffness = Spring.StiffnessMediumLow)
    val elevation by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 0.dp,
        animationSpec = liftSpec,
        label = "player_action_order_elev"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isDragging) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f),
        animationSpec = uiSpring(),
        label = "player_action_order_bg"
    )
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val rowShape = RoundedCornerShape(8.dp)
    val pd = S.settingsDetail.playbackDownload

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { onHeightMeasured(it.height) }
            .then(
                if (isDragging) Modifier
                    .zIndex(1f)
                    .graphicsLayer { translationY = dragOffsetY }
                    .themedShadow(elevation, rowShape)
                else Modifier
            )
            .clip(rowShape)
            .background(bgColor)
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { currentOnDragStart() },
                    onDrag = { change, offset ->
                        change.consume()
                        currentOnDrag(offset.y)
                    },
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragEnd() }
                )
            }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = MelodiaIcons.Menu,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(MelodiaSpacing.sm))
        Icon(
            imageVector = playerButtonIcon(setting.item),
            contentDescription = null,
            tint = if (setting.visible) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(MelodiaSpacing.sm))
        Text(
            text = pd.playerButtonTitle(setting.item),
            color = if (setting.visible) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (setting.visible) pd.visibilityShow else pd.visibilityHide,
            color = if (setting.visible) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            fontSize = 12.sp
        )
    }
}

private fun playerButtonIcon(item: PlayerButton): ImageVector = when (item) {
    PlayerButton.SHUFFLE -> MelodiaIcons.Shuffle
    PlayerButton.REPEAT -> MelodiaIcons.Repeat
    PlayerButton.PLAY_MODE -> MelodiaIcons.RepeatOne
    PlayerButton.HEART_MODE -> MelodiaIcons.Sparkle
    PlayerButton.LIKE -> MelodiaIcons.Favorite
    PlayerButton.DISLIKE -> MelodiaIcons.ThumbDown
    PlayerButton.SEEK_BACK -> MelodiaIcons.Replay15
    PlayerButton.SEEK_FORWARD -> MelodiaIcons.Forward15
    PlayerButton.SLEEP_TIMER -> MelodiaIcons.Moon
    PlayerButton.DEVICE -> MelodiaIcons.Devices
    PlayerButton.QUALITY -> MelodiaIcons.HighQuality
    PlayerButton.SHARE -> MelodiaIcons.Share
    PlayerButton.QUEUE -> MelodiaIcons.Queue
    PlayerButton.MORE -> MelodiaIcons.MoreVert
    PlayerButton.COMMENTS -> MelodiaIcons.Comment
    PlayerButton.LYRICS -> MelodiaIcons.Subtitles
}
