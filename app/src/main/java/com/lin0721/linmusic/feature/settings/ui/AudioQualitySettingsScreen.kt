package com.lin0721.linmusic.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.model.DOWNLOAD_QUALITY_LEVELS
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Check

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioQualitySettingsView(viewModel: SettingsViewModel) {
    val wifiQuality by viewModel.wifiQuality.collectAsStateWithLifecycle()
    val mobileQuality by viewModel.mobileQuality.collectAsStateWithLifecycle()
    val downloadQuality by viewModel.downloadQuality.collectAsStateWithLifecycle()
    val downloadFallbackHighestQuality by viewModel.downloadFallbackHighestQuality.collectAsStateWithLifecycle()
    val showPlaybackQuality by viewModel.showPlaybackQuality.collectAsStateWithLifecycle()
    val showPlaybackSource by viewModel.showPlaybackSource.collectAsStateWithLifecycle()
    val showSongMaxQuality by viewModel.showSongMaxQuality.collectAsStateWithLifecycle()
    val showSongVipBadge by viewModel.showSongVipBadge.collectAsStateWithLifecycle()

    var qualityDialogTarget by remember { mutableStateOf<String?>(null) }
    val qs = S.settingsDetail.qualitySources
    val sectionTitles = SettingsSubMenu.QUALITY_SOURCES.localizedSectionTitles()

    // 渲染音质的子设置项
    SettingsPageColumn {
        item {
            SettingsGroupCard(sectionTitles[0]) {
                SettingsRow(
                    title = qs.wifiQualityTitle,
                    subtitle = qs.qualityDisplayName(wifiQuality),
                    onClick = { qualityDialogTarget = "wifi" }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = qs.mobileQualityTitle,
                    subtitle = qs.qualityDisplayName(mobileQuality),
                    onClick = { qualityDialogTarget = "mobile" }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = qs.downloadQualityTitle,
                    subtitle = qs.qualityDisplayName(downloadQuality),
                    onClick = { qualityDialogTarget = "download" }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = qs.downloadFallbackTitle,
                    subtitle = qs.downloadFallbackSubtitle,
                    checked = downloadFallbackHighestQuality,
                    onCheckedChange = { viewModel.updateDownloadFallbackHighestQuality(it) }
                )
            }
        }

        item {
            SettingsGroupCard(sectionTitles[1]) {
                SettingsSwitchRow(
                    title = qs.showActualQualityTitle,
                    subtitle = qs.showActualQualitySubtitle,
                    checked = showPlaybackQuality,
                    onCheckedChange = { viewModel.updateShowPlaybackQuality(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = qs.showPlaybackSourceTitle,
                    subtitle = qs.showPlaybackSourceSubtitle,
                    checked = showPlaybackSource,
                    onCheckedChange = { viewModel.updateShowPlaybackSource(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = qs.showSongMaxQualityTitle,
                    subtitle = qs.showSongMaxQualitySubtitle,
                    checked = showSongMaxQuality,
                    onCheckedChange = { viewModel.updateShowSongMaxQuality(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = qs.showSongVipBadgeTitle,
                    subtitle = qs.showSongVipBadgeSubtitle,
                    checked = showSongVipBadge,
                    onCheckedChange = { viewModel.updateShowSongVipBadge(it) }
                )
            }
        }
    }

    // 音质单选选择弹层
    val qualityTarget = qualityDialogTarget
    if (qualityTarget != null) {
        val qualities = DOWNLOAD_QUALITY_LEVELS.map { it to qs.qualityDisplayName(it) }
        val activeQuality = when (qualityTarget) {
            "wifi" -> wifiQuality
            "download" -> downloadQuality
            else -> mobileQuality
        }
        val titleText = when (qualityTarget) {
            "wifi" -> qs.wifiQualityPickerTitle
            "download" -> qs.downloadQualityPickerTitle
            else -> qs.mobileQualityPickerTitle
        }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { qualityDialogTarget = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            shape = BottomSheetShape,
            dragHandle = { MelodiaDragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = MelodiaSpacing.lg, end = MelodiaSpacing.lg, bottom = MelodiaSpacing.lg)
            ) {
                Text(
                    text = titleText,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(bottom = MelodiaSpacing.md)
                )

                qualities.forEach { (key, label) ->
                    val isSelected = activeQuality == key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (qualityTarget) {
                                    "wifi" -> viewModel.updateWifiQuality(key)
                                    "download" -> viewModel.updateDownloadQuality(key)
                                    else -> viewModel.updateMobileQuality(key)
                                }
                                qualityDialogTarget = null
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
}
