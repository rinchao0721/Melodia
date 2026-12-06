package com.lin0721.linmusic.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.SettingsLyricsStrings
import com.lin0721.linmusic.core.player.external.FlymeStatusBarLyric
import com.lin0721.linmusic.core.player.external.FluidCloudLyricNotifier
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricAlign
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricPalette
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricSecondary
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricShadow
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricStyle
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaWindowSizeClass
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.MelodiaWindowSizeClass
import com.lin0721.linmusic.feature.player.ui.LyricCapsuleSlider
import kotlin.math.roundToInt
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Check

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsSettingsView(viewModel: SettingsViewModel) {
    val showDesktopLrc by viewModel.showDesktopLrc.collectAsStateWithLifecycle()
    val floatingStyle by viewModel.floatingLyricStyle.collectAsStateWithLifecycle()
    val floatingLocked by viewModel.floatingLyricLocked.collectAsStateWithLifecycle()
    val superLyricEnabled by viewModel.superLyricEnabled.collectAsStateWithLifecycle()
    val lyricInfoEnabled by viewModel.lyricInfoEnabled.collectAsStateWithLifecycle()
    val bluetoothLyricEnabled by viewModel.bluetoothLyricEnabled.collectAsStateWithLifecycle()
    val lyriconEnabled by viewModel.lyriconEnabled.collectAsStateWithLifecycle()
    val fullScreenLyricTextSize by viewModel.fullScreenLyricTextSize.collectAsStateWithLifecycle()
    val fullScreenLyricAlignment by viewModel.fullScreenLyricAlignment.collectAsStateWithLifecycle()
    val fullScreenKaraokeAdvancedEffect by viewModel.fullScreenKaraokeAdvancedEffect.collectAsStateWithLifecycle()
    val fullScreenLyricSpringScroll by viewModel.fullScreenLyricSpringScroll.collectAsStateWithLifecycle()
    val fullScreenLyricKeepScreenOn by viewModel.fullScreenLyricKeepScreenOn.collectAsStateWithLifecycle()
    val fluidCloudLyricEnabled by viewModel.fluidCloudLyricEnabled.collectAsStateWithLifecycle()
    val flymeStatusBarLyricEnabled by viewModel.flymeStatusBarLyricEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var floatingSheet by remember { mutableStateOf<FloatingSheet?>(null) }
    var showAlignmentSheet by remember { mutableStateOf(false) }
    val lyricFilter by viewModel.lyricFilterConfig.collectAsStateWithLifecycle()
    var showLyricFilterSheet by remember { mutableStateOf(false) }
    val lyricsStrings = S.settingsDetail.lyrics
    val sectionTitles = SettingsSubMenu.LYRICS.localizedSectionTitles()

    val alignmentLabel = when (fullScreenLyricAlignment) {
        "center" -> lyricsStrings.alignCenter
        "right" -> lyricsStrings.alignRight
        else -> lyricsStrings.alignLeft
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md),
            contentPadding = PaddingValues(top = 8.dp, bottom = LocalBottomOverlayInset.current + 16.dp)
        ) {
            item {
                SettingsGroupCard(sectionTitles[0]) {
                    val isExpanded = LocalMelodiaWindowSizeClass.current == MelodiaWindowSizeClass.Expanded
                    val fontSizeRange = if (isExpanded) 20f..40f else 16f..32f
                    val displayFontSize = fullScreenLyricTextSize.coerceIn(
                        fontSizeRange.start.roundToInt(),
                        fontSizeRange.endInclusive.roundToInt()
                    )

                    LaunchedEffect(fontSizeRange) {
                        if (fullScreenLyricTextSize !in fontSizeRange.start.roundToInt()..fontSizeRange.endInclusive.roundToInt()) {
                            viewModel.updateFullScreenLyricTextSize(displayFontSize)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(lyricsStrings.fontSizeTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                            Text(
                                text = lyricsStrings.fontSizeValue(displayFontSize),
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LyricCapsuleSlider(
                            value = displayFontSize,
                            onValueChange = { viewModel.updateFullScreenLyricTextSize(it) },
                            valueRange = fontSizeRange
                        )
                    }
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsRow(
                        title = lyricsStrings.alignTitle,
                        subtitle = alignmentLabel,
                        onClick = { showAlignmentSheet = true }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = lyricsStrings.wordByWordGlowTitle,
                        subtitle = lyricsStrings.wordByWordGlowSubtitle,
                        checked = fullScreenKaraokeAdvancedEffect,
                        onCheckedChange = { viewModel.updateFullScreenKaraokeAdvancedEffect(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = lyricsStrings.springLyricsTitle,
                        subtitle = lyricsStrings.springLyricsSubtitle,
                        checked = fullScreenLyricSpringScroll,
                        onCheckedChange = { viewModel.updateFullScreenLyricSpringScroll(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = lyricsStrings.keepScreenOnTitle,
                        subtitle = lyricsStrings.keepScreenOnSubtitle,
                        checked = fullScreenLyricKeepScreenOn,
                        onCheckedChange = { viewModel.updateFullScreenLyricKeepScreenOn(it) }
                    )
                }
            }

            item {
                SettingsGroupCard(sectionTitles[1]) {
                    SettingsSwitchRow(
                        title = lyricsStrings.floatingEnableTitle,
                        subtitle = lyricsStrings.floatingEnableSubtitle,
                        checked = showDesktopLrc,
                        onCheckedChange = { viewModel.updateShowDesktopLrc(it) }
                    )
                    if (showDesktopLrc) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = lyricsStrings.floatingLockTitle,
                            subtitle = lyricsStrings.floatingLockSubtitle,
                            checked = floatingLocked,
                            onCheckedChange = { viewModel.updateFloatingLyricLocked(it) }
                        )
                        FloatingSheet.entries.filterNot { it.shadowDetail }.forEach { sheet ->
                            HorizontalDivider(color = MelodiaColors.Divider)
                            SettingsRow(
                                title = sheet.title(lyricsStrings),
                                subtitle = sheet.currentLabel(floatingStyle, lyricsStrings),
                                onClick = { floatingSheet = sheet }
                            )
                        }
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = lyricsStrings.floatingShadowTitle,
                            subtitle = lyricsStrings.floatingShadowSubtitle,
                            checked = floatingStyle.shadow,
                            onCheckedChange = { on -> viewModel.updateFloatingLyricStyle { it.copy(shadow = on) } }
                        )
                        if (floatingStyle.shadow) {
                            FloatingSheet.entries.filter { it.shadowDetail }.forEach { sheet ->
                                HorizontalDivider(color = MelodiaColors.Divider)
                                SettingsRow(
                                    title = sheet.title(lyricsStrings),
                                    subtitle = sheet.currentLabel(floatingStyle, lyricsStrings),
                                    onClick = { floatingSheet = sheet }
                                )
                            }
                        }
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = lyricsStrings.floatingBoldTitle,
                            subtitle = lyricsStrings.floatingBoldSubtitle,
                            checked = floatingStyle.bold,
                            onCheckedChange = { on -> viewModel.updateFloatingLyricStyle { it.copy(bold = on) } }
                        )
                    }
                }
            }

            item {
                SettingsGroupCard(sectionTitles[2]) {
                    SettingsSwitchRow(
                        title = lyricsStrings.superLyricTitle,
                        subtitle = lyricsStrings.superLyricSubtitle,
                        checked = superLyricEnabled,
                        onCheckedChange = { viewModel.updateSuperLyricEnabled(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = lyricsStrings.lyricInfoTitle,
                        subtitle = lyricsStrings.lyricInfoSubtitle,
                        checked = lyricInfoEnabled,
                        onCheckedChange = { viewModel.updateLyricInfoEnabled(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = lyricsStrings.bluetoothLyricTitle,
                        subtitle = lyricsStrings.bluetoothLyricSubtitle,
                        checked = bluetoothLyricEnabled,
                        onCheckedChange = { viewModel.updateBluetoothLyricEnabled(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = lyricsStrings.lyriconTitle,
                        subtitle = lyricsStrings.lyriconSubtitle,
                        checked = lyriconEnabled,
                        onCheckedChange = { viewModel.updateLyriconEnabled(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = lyricsStrings.statusBarCapsuleTitle,
                        subtitle = lyricsStrings.statusBarCapsuleSubtitle,
                        checked = fluidCloudLyricEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !FluidCloudLyricNotifier.isSupported()) {
                                android.widget.Toast.makeText(
                                    context,
                                    lyricsStrings.requiresAndroid16Toast,
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                                return@SettingsSwitchRow
                            }
                            viewModel.updateFluidCloudLyricEnabled(enabled)
                            if (enabled && !FluidCloudLyricNotifier.canPostPromoted(context)) {
                                FluidCloudLyricNotifier.buildManagePromotedIntent(context)?.let { intent ->
                                    runCatching { context.startActivity(intent) }
                                }
                            }
                        }
                    )
                    if (FlymeStatusBarLyric.isSupported) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = lyricsStrings.meizuStatusBarTitle,
                            subtitle = lyricsStrings.meizuStatusBarSubtitle,
                            checked = flymeStatusBarLyricEnabled,
                            onCheckedChange = { viewModel.updateFlymeStatusBarLyricEnabled(it) }
                        )
                    }
                }
            }

            item {
                SettingsGroupCard(sectionTitles[3]) {
                    SettingsSwitchRow(
                        title = lyricsStrings.filterEnableTitle,
                        subtitle = lyricsStrings.filterEnableSubtitle,
                        checked = lyricFilter.enabled,
                        onCheckedChange = { viewModel.updateLyricFilterEnabled(it) }
                    )
                    if (lyricFilter.enabled) {
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsRow(
                            title = lyricsStrings.editFilterRulesTitle,
                            subtitle = lyricsStrings.filterRulesSummary(
                                lyricFilter.rules.keywords.size,
                                lyricFilter.rules.regexes.size
                            ),
                            onClick = { showLyricFilterSheet = true }
                        )
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = lyricsStrings.filterAmllTitle,
                            subtitle = lyricsStrings.filterAmllSubtitle,
                            checked = lyricFilter.filterAmll,
                            onCheckedChange = { viewModel.updateLyricFilterAmll(it) }
                        )
                        HorizontalDivider(color = MelodiaColors.Divider)
                        SettingsSwitchRow(
                            title = lyricsStrings.filterLocalTitle,
                            subtitle = lyricsStrings.filterLocalSubtitle,
                            checked = lyricFilter.filterLocal,
                            onCheckedChange = { viewModel.updateLyricFilterLocal(it) }
                        )
                    }
                }
            }
        }

        if (showLyricFilterSheet) {
            LyricFilterRulesSheet(
                rules = lyricFilter.rules,
                onSave = viewModel::updateLyricFilterRules,
                onDismiss = { showLyricFilterSheet = false }
            )
        }

        if (showAlignmentSheet) {
            val alignments = listOf(
                "left" to lyricsStrings.alignLeft,
                "center" to lyricsStrings.alignCenter,
                "right" to lyricsStrings.alignRight
            )
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

            ModalBottomSheet(
                onDismissRequest = { showAlignmentSheet = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.background,
                shape = BottomSheetShape,
                dragHandle = { MelodiaDragHandle() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = MelodiaSpacing.lg, end = MelodiaSpacing.lg, bottom = MelodiaSpacing.lg)
                ) {
                    Text(
                        text = lyricsStrings.alignPickerTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(bottom = MelodiaSpacing.md)
                    )

                    alignments.forEach { (key, label) ->
                        val isSelected = fullScreenLyricAlignment == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateFullScreenLyricAlignment(key)
                                    showAlignmentSheet = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp
                            )
                            if (isSelected) {
                                Icon(MelodiaIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        floatingSheet?.let { sheet ->
            FloatingOptionSheet(
                sheet = sheet,
                style = floatingStyle,
                onSelect = { transform ->
                    viewModel.updateFloatingLyricStyle(transform)
                    floatingSheet = null
                },
                onDismiss = { floatingSheet = null }
            )
        }
    }
}

// 悬浮歌词各项样式的选项弹层，选项与当前值都从样式对象读写
// shadowDetail 为真的项只在开启文字阴影后显示
private enum class FloatingSheet(val shadowDetail: Boolean = false) {
    SIZE,
    PLAYED_COLOR,
    UNPLAYED_COLOR,
    SECONDARY,
    ALIGN,
    BACKGROUND,
    SHADOW_ALPHA(shadowDetail = true),
    SHADOW_BLUR(shadowDetail = true),
    SHADOW_COLOR(shadowDetail = true);

    val isColor: Boolean get() = this == PLAYED_COLOR || this == UNPLAYED_COLOR || this == SHADOW_COLOR

    fun title(s: SettingsLyricsStrings): String = when (this) {
        SIZE -> s.floatingSheetSize
        PLAYED_COLOR -> s.floatingSheetPlayedColor
        UNPLAYED_COLOR -> s.floatingSheetUnplayedColor
        SECONDARY -> s.floatingSheetSecondary
        ALIGN -> s.floatingSheetAlign
        BACKGROUND -> s.floatingSheetBgOpacity
        SHADOW_ALPHA -> s.floatingSheetShadowAlpha
        SHADOW_BLUR -> s.floatingSheetShadowBlur
        SHADOW_COLOR -> s.floatingSheetShadowColor
    }

    fun options(s: SettingsLyricsStrings): List<Pair<String, String>> = when (this) {
        SIZE -> FloatingLyricFontSizes.map { it.toString() to s.fontSizeValue(it) }
        PLAYED_COLOR -> FloatingLyricPalette.played.map { it.hex to s.floatingColorLabel(it.hex) }
        UNPLAYED_COLOR -> FloatingLyricPalette.unplayed.map { it.hex to s.floatingColorLabel(it.hex) }
        SECONDARY -> FloatingLyricSecondary.entries.map { it.key to s.floatingSecondaryLabel(it) }
        ALIGN -> FloatingLyricAlign.entries.map { it.key to s.floatingAlignLabel(it) }
        BACKGROUND -> FloatingLyricBackgroundAlphas.map { it.toString() to "$it%" }
        SHADOW_ALPHA -> FloatingLyricShadow.alphas.map { it.toString() to "$it%" }
        SHADOW_BLUR -> FloatingLyricShadow.blursDp.map { it.toString() to s.floatingBlurLabel(it) }
        SHADOW_COLOR -> FloatingLyricShadow.colors.map { it.hex to s.floatingColorLabel(it.hex) }
    }

    fun currentKey(style: FloatingLyricStyle): String = when (this) {
        SIZE -> style.fontSizeSp.toString()
        PLAYED_COLOR -> style.playedColor
        UNPLAYED_COLOR -> style.unplayedColor
        SECONDARY -> style.secondary.key
        ALIGN -> style.align.key
        BACKGROUND -> style.backgroundAlpha.toString()
        SHADOW_ALPHA -> style.shadowAlpha.toString()
        SHADOW_BLUR -> style.shadowBlurDp.toString()
        SHADOW_COLOR -> style.shadowColor
    }

    fun currentLabel(style: FloatingLyricStyle, s: SettingsLyricsStrings): String {
        val key = currentKey(style)
        return options(s).firstOrNull { it.first.equals(key, ignoreCase = true) }?.second ?: key
    }

    // 选项 key 均由 options() 生成，数字解析失败时保持原样式
    fun apply(style: FloatingLyricStyle, key: String): FloatingLyricStyle = when (this) {
        SIZE -> key.toIntOrNull()?.let { style.copy(fontSizeSp = it) } ?: style
        PLAYED_COLOR -> style.copy(playedColor = key)
        UNPLAYED_COLOR -> style.copy(unplayedColor = key)
        SECONDARY -> style.copy(secondary = FloatingLyricSecondary.fromKey(key))
        ALIGN -> style.copy(align = FloatingLyricAlign.fromKey(key))
        BACKGROUND -> key.toIntOrNull()?.let { style.copy(backgroundAlpha = it) } ?: style
        SHADOW_ALPHA -> key.toIntOrNull()?.let { style.copy(shadowAlpha = it) } ?: style
        SHADOW_BLUR -> key.toIntOrNull()?.let { style.copy(shadowBlurDp = it) } ?: style
        SHADOW_COLOR -> style.copy(shadowColor = key)
    }
}

private val FloatingLyricFontSizes = listOf(12, 14, 16, 18, 20, 22, 24)
private val FloatingLyricBackgroundAlphas = listOf(0, 20, 40, 60, 70, 80)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FloatingOptionSheet(
    sheet: FloatingSheet,
    style: FloatingLyricStyle,
    onSelect: ((FloatingLyricStyle) -> FloatingLyricStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val lyricsStrings = S.settingsDetail.lyrics
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentKey = sheet.currentKey(style)
    val isColor = sheet.isColor
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = MelodiaSpacing.lg, end = MelodiaSpacing.lg, bottom = MelodiaSpacing.lg)
        ) {
            Text(
                text = lyricsStrings.floatingPickerTitle(sheet.title(lyricsStrings)),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(bottom = MelodiaSpacing.md)
            )
            sheet.options(lyricsStrings).forEach { (key, label) ->
                val isSelected = key.equals(currentKey, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect { sheet.apply(it, key) } }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isColor) {
                            Box(
                                Modifier
                                    .padding(end = 12.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, MelodiaColors.Overlay.copy(alpha = 0.3f), CircleShape)
                                    .background(Color((FloatingLyricPalette.parseArgb(key) ?: 0xFFFFFFFFL).toInt()))
                            )
                        }
                        Text(
                            text = label,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp
                        )
                    }
                    if (isSelected) {
                        Icon(MelodiaIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
