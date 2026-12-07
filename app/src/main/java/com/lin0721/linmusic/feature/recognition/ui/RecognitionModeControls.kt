package com.lin0721.linmusic.feature.recognition.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.InfoCardRadius
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.feature.recognition.domain.RecognitionMode
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ChevronRight
import com.lin0721.linmusic.core.ui.icons.Mic
import com.lin0721.linmusic.core.ui.icons.Phone

private data class ModeOption(
    val mode: RecognitionMode,
    val label: String,
    val description: String,
    val icon: ImageVector
)

@Composable
private fun rememberModeOptions(): List<ModeOption> {
    val recognition = S.recognition
    return listOf(
        ModeOption(RecognitionMode.MICROPHONE, recognition.modeMicTitle, recognition.modeMicSubtitle, MelodiaIcons.Mic),
        ModeOption(RecognitionMode.PLAYBACK, recognition.modePlaybackTitle, recognition.modePlaybackSubtitle, MelodiaIcons.Phone)
    )
}

// 聆听中顶部的方式切换，切换即按新方式重新开始
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecognitionModeSwitch(
    selected: RecognitionMode,
    onSelect: (RecognitionMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = rememberModeOptions()
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option.mode == selected,
                onClick = { if (option.mode != selected) onSelect(option.mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MelodiaColors.TextPrimary,
                    activeContentColor = MelodiaColors.Background,
                    activeBorderColor = MelodiaColors.Surface,
                    inactiveContainerColor = MelodiaColors.Surface,
                    inactiveContentColor = MelodiaColors.TextSecondary,
                    inactiveBorderColor = MelodiaColors.Surface
                ),
                icon = { Icon(option.icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
            ) {
                Text(text = option.label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// 进入识别页时的方式选择，点选即开始；不选直接关闭时由调用方一并关闭识别页
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecognitionModeChooserSheet(
    lastMode: RecognitionMode?,
    onChoose: (RecognitionMode) -> Unit,
    onDismiss: () -> Unit
) {
    val recognition = S.recognition
    val options = rememberModeOptions()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MelodiaColors.Surface,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = MelodiaSpacing.md, end = MelodiaSpacing.md, bottom = MelodiaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = recognition.chooseModeTitle, color = MelodiaColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(text = recognition.chooseModeSubtitle, color = MelodiaColors.TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(MelodiaSpacing.xs))
            options.forEach { option ->
                ModeOptionCard(option = option, isLastUsed = option.mode == lastMode, onClick = { onChoose(option.mode) })
            }
            Text(
                text = recognition.playbackCaptureHint,
                color = MelodiaColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun ModeOptionCard(option: ModeOption, isLastUsed: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(InfoCardRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .pressable(style = MelodiaPress.Card, shape = shape, role = Role.Button, onClick = onClick)
            .background(MelodiaColors.SurfaceLight, shape)
            .padding(horizontal = MelodiaSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(48.dp).background(MelodiaColors.Accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(option.icon, contentDescription = null, tint = MelodiaColors.OnAccent)
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = option.label, color = MelodiaColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                if (isLastUsed) {
                    Spacer(Modifier.width(MelodiaSpacing.sm))
                    Surface(shape = RoundedCornerShape(10.dp), color = MelodiaColors.AccentText.copy(alpha = 0.12f)) {
                        Text(
                            text = S.recognition.lastUsedBadge,
                            color = MelodiaColors.AccentText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = MelodiaSpacing.sm, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(text = option.description, color = MelodiaColors.TextSecondary, fontSize = 13.sp)
        }
        Icon(MelodiaIcons.ChevronRight, contentDescription = null, tint = MelodiaColors.TextSecondary)
    }
}
