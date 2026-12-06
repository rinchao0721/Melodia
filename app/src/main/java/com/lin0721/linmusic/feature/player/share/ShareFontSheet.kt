package com.lin0721.linmusic.feature.player.share

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.share.ui.ShareCardTypography
import com.lin0721.linmusic.core.share.ui.ShareCardTypographyOptions
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing

// 歌词字体：字形、字号倍率、字重、对齐，改动即时反映在预览上
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareFontSheet(
    typography: ShareCardTypography,
    onChange: (ShareCardTypography) -> Unit,
    onDismiss: () -> Unit
) {
    val shareStrings = S.player.share
    val lyricsStrings = S.player.lyrics
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = MelodiaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md)
        ) {
            Text(
                shareStrings.fontSheetTitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = MelodiaSpacing.lg)
            )
            OptionRow(shareStrings.fontOptionFamily) {
                ShareCardTypographyOptions.presetFonts.forEach { option ->
                    val label = when (option.family) {
                        null -> shareStrings.fontDefault
                        FontFamily.SansSerif -> shareStrings.fontSansSerif
                        FontFamily.Serif -> shareStrings.fontSerif
                        FontFamily.Monospace -> shareStrings.fontMonospace
                        FontFamily.Cursive -> shareStrings.fontCursive
                        else -> option.label
                    }
                    OptionChip(label, null, option.family == typography.family) {
                        onChange(typography.copy(family = option.family))
                    }
                }
            }
            OptionRow(shareStrings.fontOptionSize) {
                ShareCardTypographyOptions.scales.forEach { scale ->
                    OptionChip(ShareCardTypographyOptions.scaleLabel(scale), null, scale == typography.scale) {
                        onChange(typography.copy(scale = scale))
                    }
                }
            }
            OptionRow(shareStrings.fontOptionWeight) {
                ShareCardTypographyOptions.weights.forEach { (rawLabel, weight) ->
                    val label = when (weight) {
                        null -> shareStrings.fontDefault
                        FontWeight.Normal -> shareStrings.weightRegular
                        FontWeight.Medium -> shareStrings.weightMedium
                        FontWeight.Bold -> shareStrings.weightBold
                        FontWeight.Black -> shareStrings.weightBlack
                        else -> rawLabel
                    }
                    OptionChip(label, null, weight == typography.weight) { onChange(typography.copy(weight = weight)) }
                }
            }
            OptionRow(shareStrings.fontOptionAlign) {
                ShareCardTypographyOptions.aligns.forEach { (rawLabel, align) ->
                    val label = when (align) {
                        null -> shareStrings.fontDefault
                        TextAlign.Start -> lyricsStrings.alignLeft
                        TextAlign.Center -> lyricsStrings.alignCenter
                        TextAlign.End -> lyricsStrings.alignRight
                        else -> rawLabel
                    }
                    OptionChip(label, null, align == typography.align) { onChange(typography.copy(align = align)) }
                }
            }
        }
    }
}

@Composable
private fun OptionRow(label: String, content: @Composable () -> Unit) {
    Column {
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = MelodiaSpacing.lg)
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = MelodiaSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}
