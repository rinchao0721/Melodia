package com.lin0721.linmusic.desktop.ui.lyricsview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.theme.floatingOutline
import com.lin0721.linmusic.core.ui.theme.themedShadow
import com.lin0721.linmusic.desktop.ui.artist.TabBar
import com.lin0721.linmusic.desktop.ui.player.PlayerSlider
import com.lin0721.linmusic.desktop.ui.settings.SettingSwitch
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import kotlin.math.roundToInt

private val PanelWidth = 340.dp
private val PanelMaxHeight = 560.dp

private val AlignmentOptions: List<Pair<String, String>>
    get() = listOf("left" to AppI18n.current.player.lyrics.alignLeft, "center" to AppI18n.current.settingsDetail.lyrics.floatingAlignCenterShort, "right" to AppI18n.current.player.lyrics.alignRight)

// 副行可选项：没有对应数据的选项不出现，“仅原词”始终可选
fun secondaryOptions(hasTranslation: Boolean, hasRoma: Boolean): List<Pair<String, String>> = buildList {
    if (hasTranslation) add("translation" to AppI18n.current.player.lyrics.secondaryTranslation)
    if (hasRoma) add("roma" to AppI18n.current.player.lyrics.secondaryRoma)
    add("none" to AppI18n.current.player.lyrics.secondaryOriginalOnly)
}

// 全屏歌词的显示设置：字号、间距、对齐、副行与动效开关，改动立即生效并写入偏好
@Composable
fun LyricsSettingsPanel(
    settings: LyricsViewSettings,
    actions: LyricsViewSettingsActions,
    hasTranslation: Boolean,
    hasRoma: Boolean,
    modifier: Modifier = Modifier
) {
    val options = remember(hasTranslation, hasRoma) { secondaryOptions(hasTranslation, hasRoma) }
    Column(
        modifier.width(PanelWidth).heightIn(max = PanelMaxHeight)
            .themedShadow(16.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(DesktopColors.PopupSurface)
            .floatingOutline(RoundedCornerShape(12.dp))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(S.player.lyrics.fullscreenSettingsTitle, color = DesktopColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)

        SliderSetting(S.desktop.miniLyricFontSizeTitle, "sp", settings.fontSize, LyricsFontSizeRange, actions.setFontSize)
        SliderSetting(S.desktop.lyricLineSpacing, "dp", settings.lineSpacing, LyricsLineSpacingRange, actions.setLineSpacing)
        SliderSetting(
            S.desktop.spacingBetweenLyricsTranslationAndRomanization,
            "dp",
            settings.secondarySpacing,
            LyricsSecondarySpacingRange,
            actions.setSecondarySpacing
        )

        ChoiceSetting(S.settingsDetail.lyrics.alignTitle) {
            TabBar(AlignmentOptions.map { it.first }, settings.alignment, { key -> AlignmentOptions.first { it.first == key }.second }, actions.setAlignment, small = true)
        }
        ChoiceSetting(S.desktop.secondaryLyricText) {
            TabBar(options.map { it.first }, settings.secondaryMode, { key -> options.first { it.first == key }.second }, actions.setSecondaryMode, small = true)
        }

        SwitchSetting(S.player.lyrics.sourceNeteaseTitle, S.player.lyrics.sourceNeteaseSubtitle, settings.neteaseEnabled, actions.setNeteaseEnabled)
        SwitchSetting(S.player.lyrics.sourceQqTitle, S.player.lyrics.sourceQqSubtitle, settings.qqEnabled, actions.setQqEnabled)
        SwitchSetting(S.player.lyrics.sourceAmllTitle, S.desktop.supportsDuetSidesAndBackgroundVocals, settings.amllEnabled, actions.setAmllEnabled)
        SwitchSetting(S.player.lyrics.wordGlowTitle, S.player.lyrics.wordGlowSubtitle, settings.advancedEffect, actions.setAdvancedEffect)
        SwitchSetting(S.player.lyrics.springLyricsTitle, S.desktop.linesFollowWithAStaggeredSpring, settings.springScroll, actions.onSpringScroll)
        SwitchSetting(S.desktop.autoHideTopBar, S.desktop.lyricsViewAutoHideSubtitle, settings.autoHideControls, actions.setAutoHideControls)
    }
}

// 拖动期间显示本地值，整数变化才写入偏好，写入次数不超过取值个数
@Composable
private fun SliderSetting(label: String, unit: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    var dragging by remember { mutableStateOf<Int?>(null) }
    val shown = dragging ?: value
    val span = (range.last - range.first).coerceAtLeast(1)
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = DesktopColors.TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("$shown $unit", color = DesktopColors.TextGray, fontSize = 12.sp)
        }
        PlayerSlider(
            value = (shown - range.first).toFloat() / span,
            onValueChange = { fraction ->
                val next = (range.first + fraction * span).roundToInt().coerceIn(range)
                if (next != dragging) {
                    dragging = next
                    onChange(next)
                }
            },
            onValueChangeFinished = { dragging = null },
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun ChoiceSetting(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = DesktopColors.TextGray, fontSize = 13.sp)
        content()
    }
}

@Composable
private fun SwitchSetting(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = DesktopColors.TextPrimary, fontSize = 13.sp)
            Text(subtitle, color = DesktopColors.TextGray, fontSize = 11.sp)
        }
        SettingSwitch(checked, onChange = onChange)
    }
}
