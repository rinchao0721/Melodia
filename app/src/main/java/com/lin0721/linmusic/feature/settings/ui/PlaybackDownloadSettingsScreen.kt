package com.lin0721.linmusic.feature.settings.ui

import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.download.DownloadFolderScanner
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.player.CrossfadePolicy
import com.lin0721.linmusic.core.player.ffmpeg.FfmpegCatalogInfo
import com.lin0721.linmusic.core.player.ffmpeg.FfmpegComponentState
import com.lin0721.linmusic.core.player.ffmpeg.formatComponentSize
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.feature.player.ui.LyricCapsuleSlider
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import org.koin.compose.koinInject

private fun resolveDisplayPath(
    context: android.content.Context,
    uriString: String?,
    customDirectoryLabel: String
): String {
    if (uriString.isNullOrBlank()) {
        return "${Environment.getExternalStorageDirectory().absolutePath}/Music/Melodia"
    }
    val uri = Uri.parse(uriString)
    return runCatching {
        val treeDocId = DocumentsContract.getTreeDocumentId(uri)
        val (volumeId, relativePath) = treeDocId.split(":", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
        if (volumeId == "primary") {
            "${Environment.getExternalStorageDirectory().absolutePath}/$relativePath".trimEnd('/')
        } else {
            "$volumeId/$relativePath".trimEnd('/')
        }
    }.getOrElse {
        DocumentFile.fromTreeUri(context, uri)?.name ?: customDirectoryLabel
    }
}

private fun resolveInitialFolderUri(uriString: String?): Uri {
    if (!uriString.isNullOrBlank()) {
        return Uri.parse(uriString)
    }
    runCatching {
        val defaultDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Melodia")
        if (!defaultDir.exists()) {
            defaultDir.mkdirs()
        }
    }
    return DocumentsContract.buildDocumentUri(
        "com.android.externalstorage.documents",
        "primary:Music/Melodia"
    )
}

@Composable
fun PlaybackSettingsView(viewModel: SettingsViewModel) {
    val autoPlayNext by viewModel.autoPlayNext.collectAsStateWithLifecycle()
    val localMode by viewModel.isLocalMode.collectAsStateWithLifecycle()
    val playWithOtherApps by viewModel.playWithOtherApps.collectAsStateWithLifecycle()
    val audioOffload by viewModel.audioOffload.collectAsStateWithLifecycle()
    val exclusiveOutput by viewModel.exclusiveOutput.collectAsStateWithLifecycle()
    val resumeAfterExternalInterruption by viewModel.resumeAfterExternalInterruption.collectAsStateWithLifecycle()
    val autoPlayOnStartup by viewModel.autoPlayOnStartup.collectAsStateWithLifecycle()
    val previousRestartsTrack by viewModel.previousRestartsTrack.collectAsStateWithLifecycle()
    val crossfadeEnabled by viewModel.crossfadeEnabled.collectAsStateWithLifecycle()
    val crossfadeDurationMs by viewModel.crossfadeDurationMs.collectAsStateWithLifecycle()
    val smartCrossfadeEnabled by viewModel.smartCrossfadeEnabled.collectAsStateWithLifecycle()
    val loudnessNormalizationEnabled by viewModel.loudnessNormalizationEnabled.collectAsStateWithLifecycle()
    val dynamicCoverEnabled by viewModel.dynamicCoverEnabled.collectAsStateWithLifecycle()
    val mvBackgroundEnabled by viewModel.mvBackgroundEnabled.collectAsStateWithLifecycle()
    val mvBackgroundResolution by viewModel.mvBackgroundResolution.collectAsStateWithLifecycle()
    val mvBackgroundDisplayMode by viewModel.mvBackgroundDisplayMode.collectAsStateWithLifecycle()
    val notificationButtons by viewModel.notificationButtons.collectAsStateWithLifecycle()
    val playerButtonLayout by viewModel.playerButtonLayout.collectAsStateWithLifecycle()
    val playbackController: com.lin0721.linmusic.core.player.PlaybackController = koinInject()
    val playMode by playbackController.playMode.collectAsStateWithLifecycle()
    val ffmpegState by viewModel.ffmpegComponentState.collectAsStateWithLifecycle()
    val ffmpegCatalogInfo by viewModel.ffmpegCatalogInfo.collectAsStateWithLifecycle()
    var showNotificationButtonsSheet by remember { mutableStateOf(false) }
    var showPlayerButtonsSheet by remember { mutableStateOf(false) }
    var showFfmpegDialog by remember { mutableStateOf(false) }
    var showMvResolutionSheet by remember { mutableStateOf(false) }
    var showMvDisplayModeSheet by remember { mutableStateOf(false) }
    val pd = S.settingsDetail.playbackDownload
    val sys = S.system
    val listSeparator = S.settings.listSeparator
    val sectionTitles = SettingsSubMenu.PLAYBACK.localizedSectionTitles()

    LaunchedEffect(Unit) {
        viewModel.refreshFfmpegCatalog()
    }

    // 渲染播放的子设置项
    SettingsPageColumn {
        item {
            SettingsGroupCard(sectionTitles[0]) {
                val enabledButtonsSummary = remember(notificationButtons, pd, sys, listSeparator) {
                    val titles = notificationButtons.filter { it.visible }.map { notificationButtonTitle(it.item, sys) }
                    if (titles.isEmpty()) pd.onlyFixedNotificationButtons
                    else pd.notificationButtonsEnabledSummary(titles.joinToString(listSeparator))
                }
                SettingsRow(
                    title = pd.notificationButtonsTitle,
                    subtitle = enabledButtonsSummary,
                    onClick = { showNotificationButtonsSheet = true }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                val playerButtonsSummary = remember(playerButtonLayout, pd, listSeparator) {
                    val actionTitles = playerButtonLayout.actionButtons.filter { it.visible }.map { pd.playerButtonTitle(it.item) }
                    pd.playerButtonsSummary(
                        pd.playerButtonTitle(playerButtonLayout.leftSlot),
                        pd.playerButtonTitle(playerButtonLayout.rightSlot)
                    ) + if (actionTitles.isNotEmpty()) pd.playerButtonsToolsSuffix(actionTitles.joinToString(listSeparator)) else ""
                }
                SettingsRow(
                    title = pd.playerButtonsTitle,
                    subtitle = playerButtonsSummary,
                    onClick = { showPlayerButtonsSheet = true }
                )
                if (SettingsPlatformFilter.isItemVisible(SettingsSubMenu.PLAYBACK, pd.autoPlayRecommendTitle, localMode)) {
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = pd.autoPlayRecommendTitle,
                        subtitle = pd.autoPlayRecommendSubtitle,
                        checked = autoPlayNext,
                        onCheckedChange = { viewModel.updateAutoPlayNext(it) }
                    )
                }
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.playWithOthersTitle,
                    subtitle = pd.playWithOthersSubtitle,
                    checked = playWithOtherApps,
                    onCheckedChange = { viewModel.updatePlayWithOtherApps(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.hardwareDecodeTitle,
                    subtitle = pd.hardwareDecodeSubtitle,
                    checked = audioOffload,
                    onCheckedChange = { viewModel.updateAudioOffload(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.usbExclusiveTitle,
                    subtitle = pd.usbExclusiveSubtitle,
                    checked = exclusiveOutput,
                    onCheckedChange = { viewModel.updateExclusiveOutput(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.resumeAfterInterruptTitle,
                    subtitle = pd.resumeAfterInterruptSubtitle,
                    checked = resumeAfterExternalInterruption,
                    onCheckedChange = { viewModel.updateResumeAfterExternalInterruption(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.autoPlayOnStartupTitle,
                    subtitle = pd.autoPlayOnStartupSubtitle,
                    checked = autoPlayOnStartup,
                    onCheckedChange = { viewModel.updateAutoPlayOnStartup(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.previousRestartsTrackTitle,
                    subtitle = pd.previousRestartsTrackSubtitle,
                    checked = previousRestartsTrack,
                    onCheckedChange = { viewModel.updatePreviousRestartsTrack(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.loudnessNormTitle,
                    subtitle = pd.loudnessNormSubtitle,
                    checked = loudnessNormalizationEnabled,
                    onCheckedChange = { viewModel.updateLoudnessNormalizationEnabled(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.crossfadeTitle,
                    subtitle = pd.crossfadeSubtitle,
                    checked = crossfadeEnabled,
                    onCheckedChange = { viewModel.updateCrossfadeEnabled(it) }
                )
                if (crossfadeEnabled) {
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
                            Text(pd.crossfadeDurationLabel, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                            Text(
                                text = "${crossfadeDurationMs} ms",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LyricCapsuleSlider(
                            value = crossfadeDurationMs,
                            onValueChange = { viewModel.updateCrossfadeDurationMs(CrossfadePolicy.normalizeDurationMs(it)) },
                            valueRange = CrossfadePolicy.MIN_DURATION_MS.toFloat()..CrossfadePolicy.MAX_DURATION_MS.toFloat(),
                            startLabel = pd.crossfadeShort,
                            endLabel = pd.crossfadeLong
                        )
                    }
                    SettingsSwitchRow(
                        title = pd.smartCrossfadeTitle,
                        subtitle = pd.smartCrossfadeSubtitle,
                        checked = smartCrossfadeEnabled,
                        onCheckedChange = { viewModel.updateSmartCrossfadeEnabled(it) }
                    )
                }
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.dynamicCoverTitle,
                    subtitle = pd.dynamicCoverSubtitle,
                    checked = dynamicCoverEnabled,
                    onCheckedChange = { viewModel.updateDynamicCoverEnabled(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.mvBackgroundTitle,
                    subtitle = pd.mvBackgroundSubtitle,
                    checked = mvBackgroundEnabled,
                    onCheckedChange = { viewModel.updateMvBackgroundEnabled(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = pd.mvResolutionTitle,
                    subtitle = pd.mvResolutionLabel(mvBackgroundResolution),
                    onClick = { showMvResolutionSheet = true }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = pd.mvDisplayModeTitle,
                    subtitle = pd.mvDisplayModeLabel(mvBackgroundDisplayMode),
                    onClick = { showMvDisplayModeSheet = true }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                val hasFfmpegUpdate = viewModel.hasFfmpegUpdate(ffmpegState, ffmpegCatalogInfo)
                val ffmpegStatusText = when (val state = ffmpegState) {
                    FfmpegComponentState.NotInstalled ->
                        ffmpegCatalogInfo.remoteSizeBytes?.let { pd.ffmpegStatusNotInstalledSized(formatComponentSize(it)) }
                            ?: pd.ffmpegStatusNotInstalled
                    is FfmpegComponentState.Downloading -> {
                        val pct = state.progress?.let { (it * 100).toInt() } ?: 0
                        pd.ffmpegStatusDownloading(pct)
                    }
                    is FfmpegComponentState.Installed -> buildString {
                        append(pd.ffmpegStatusInstalled(state.version, formatComponentSize(state.sizeBytes)))
                        if (hasFfmpegUpdate && ffmpegCatalogInfo.remoteVersion != null) {
                            append(pd.ffmpegUpdateAvailableSuffix(ffmpegCatalogInfo.remoteVersion!!))
                        }
                    }
                    is FfmpegComponentState.Failed -> pd.ffmpegStatusFailed(state.reason)
                }
                SettingsRow(
                    title = pd.ffmpegTitle,
                    subtitle = pd.ffmpegSubtitle(ffmpegStatusText),
                    onClick = {
                        viewModel.refreshFfmpegCatalog()
                        showFfmpegDialog = true
                    }
                )
            }
        }
    }

    if (showNotificationButtonsSheet) {
        NotificationButtonsSheet(
            layout = notificationButtons,
            onLayoutChange = { viewModel.updateNotificationButtons(it) },
            onDismiss = { showNotificationButtonsSheet = false }
        )
    }

    if (showPlayerButtonsSheet) {
        PlayerButtonsSheet(
            config = playerButtonLayout,
            onConfigChange = { viewModel.updatePlayerButtonLayout(it) },
            onDismiss = { showPlayerButtonsSheet = false },
            playMode = playMode
        )
    }

    if (showFfmpegDialog) {
        FfmpegComponentDialog(
            state = ffmpegState,
            catalogInfo = ffmpegCatalogInfo,
            hasUpdate = viewModel.hasFfmpegUpdate(ffmpegState, ffmpegCatalogInfo),
            onInstallOrUpdate = { viewModel.installOrUpdateFfmpegComponent() },
            onRefreshCatalog = { viewModel.refreshFfmpegCatalog() },
            onDelete = {
                viewModel.deleteFfmpegComponent()
                showFfmpegDialog = false
            },
            onDismiss = {
                viewModel.cancelFfmpegInstallOrRestore()
                showFfmpegDialog = false
            }
        )
    }

    if (showMvResolutionSheet) {
        OptionPickerSheet(
            title = pd.mvResolutionPickerTitle,
            options = SettingsPreferences.MV_RESOLUTION_OPTIONS.map { it.toString() to pd.mvResolutionLabel(it) },
            selected = mvBackgroundResolution.toString(),
            onSelect = { selected ->
                selected.toIntOrNull()?.let(viewModel::updateMvBackgroundResolution)
                showMvResolutionSheet = false
            },
            onDismiss = { showMvResolutionSheet = false }
        )
    }

    if (showMvDisplayModeSheet) {
        OptionPickerSheet(
            title = pd.mvDisplayModePickerTitle,
            options = SettingsPreferences.MV_DISPLAY_MODE_OPTIONS.map { it to pd.mvDisplayModeLabel(it) },
            selected = mvBackgroundDisplayMode,
            onSelect = { selected ->
                viewModel.updateMvBackgroundDisplayMode(selected)
                showMvDisplayModeSheet = false
            },
            onDismiss = { showMvDisplayModeSheet = false }
        )
    }
}

@Composable
private fun FfmpegComponentDialog(
    state: FfmpegComponentState,
    catalogInfo: FfmpegCatalogInfo,
    hasUpdate: Boolean,
    onInstallOrUpdate: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDownloading = state is FfmpegComponentState.Downloading
    val isInstalled = state is FfmpegComponentState.Installed
    val pd = S.settingsDetail.playbackDownload
    val common = S.common

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        title = {
            Text(pd.ffmpegTitle, color = MelodiaColors.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = pd.ffmpegDialogBody,
                    color = MelodiaColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                when (state) {
                    FfmpegComponentState.NotInstalled -> {
                        Text(pd.ffmpegDialogStateNotInstalled, color = MelodiaColors.TextPrimary, fontSize = 13.sp)
                    }
                    is FfmpegComponentState.Installed -> {
                        Text(
                            text = pd.ffmpegDialogInstalledVersion(state.version, formatComponentSize(state.sizeBytes)),
                            color = MelodiaColors.TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                    is FfmpegComponentState.Downloading -> {
                        val progress = state.progress
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = common.ffmpegDownloadingProgress(
                                    (progress * 100).toInt(),
                                    formatComponentSize(state.downloadedBytes),
                                    formatComponentSize(state.totalBytes)
                                ),
                                color = MelodiaColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(common.ffmpegConnecting, color = MelodiaColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                    is FfmpegComponentState.Failed -> {
                        Text(
                            text = state.reason,
                            color = MelodiaColors.Error,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
                when {
                    catalogInfo.checking -> {
                        Text(pd.ffmpegCheckingRemote, color = MelodiaColors.TextTertiary, fontSize = 12.sp)
                    }
                    catalogInfo.remoteVersion != null -> {
                        val sizeText = catalogInfo.remoteSizeBytes?.let { formatComponentSize(it) }
                        Text(
                            text = pd.ffmpegRemoteVersion(catalogInfo.remoteVersion!!, sizeText),
                            color = MelodiaColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    catalogInfo.error != null -> {
                        Text(
                            text = pd.ffmpegDirectoryCheckFailed(catalogInfo.error!!),
                            color = MelodiaColors.TextTertiary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            when {
                isDownloading -> {
                    MelodiaTextButton(enabled = false, onClick = {}) {
                        Text(common.downloading, color = MelodiaColors.TextTertiary)
                    }
                }
                isInstalled && !hasUpdate -> {
                    MelodiaTextButton(
                        enabled = !catalogInfo.checking,
                        onClick = onRefreshCatalog
                    ) {
                        Text(
                            text = if (catalogInfo.checking) pd.ffmpegButtonChecking else pd.ffmpegButtonCheckUpdate,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                else -> {
                    val label = when {
                        isInstalled && hasUpdate -> pd.ffmpegButtonUpdate
                        state is FfmpegComponentState.Failed -> common.retry
                        else -> common.download
                    }
                    MelodiaTextButton(onClick = onInstallOrUpdate) {
                        Text(label, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isInstalled && !isDownloading) {
                    MelodiaTextButton(onClick = onDelete) {
                        Text(common.delete, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
                MelodiaTextButton(onClick = onDismiss) {
                    Text(if (isDownloading) common.cancel else common.close, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium
    )
}

@Composable
fun DownloadSettingsView(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val streamCacheEnabled by viewModel.streamCacheEnabled.collectAsStateWithLifecycle()
    val downloadFolderUri by viewModel.downloadFolderUri.collectAsStateWithLifecycle()
    val downloadLyricsEnabled by viewModel.downloadLyricsEnabled.collectAsStateWithLifecycle()
    val downloadFuzzyLegacyId by viewModel.downloadFuzzyLegacyId.collectAsStateWithLifecycle()
    val askDownloadQuality by viewModel.askDownloadQuality.collectAsStateWithLifecycle()
    val folderScanner: DownloadFolderScanner = koinInject()
    val scanning by folderScanner.scanning.collectAsStateWithLifecycle()
    val pd = S.settingsDetail.playbackDownload
    val sectionTitles = SettingsSubMenu.DOWNLOAD_STORAGE.localizedSectionTitles()

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        // 保留旧目录持久权限，避免已有下载文件丢失读取授权
        viewModel.updateDownloadFolderUri(uri.toString())
        ToastManager.showToast(AppI18n.current.settingsDetail.playbackDownload.downloadFolderUpdatedToast)
    }

    val scanPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        folderScanner.launchScan(uri) { count ->
            val strings = AppI18n.current.settingsDetail.playbackDownload
            ToastManager.showToast(
                when {
                    count == null -> strings.downloadFolderReadFailedToast
                    count == 0 -> strings.downloadFolderNoAudioToast
                    else -> strings.downloadScanSuccessToast(count)
                }
            )
        }
    }

    val downloadFolderSubtitle = remember(downloadFolderUri, pd) {
        resolveDisplayPath(context, downloadFolderUri, pd.customDirectoryLabel)
    }

    SettingsPageColumn {
        item {
            SettingsGroupCard(sectionTitles[0]) {
                SettingsSwitchRow(
                    title = pd.streamCacheTitle,
                    subtitle = pd.streamCacheSubtitle,
                    checked = streamCacheEnabled,
                    onCheckedChange = { viewModel.updateStreamCacheEnabled(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = pd.downloadFolderTitle,
                    subtitle = downloadFolderSubtitle,
                    onClick = {
                        val initialUri = resolveInitialFolderUri(downloadFolderUri)
                        folderPickerLauncher.launch(initialUri)
                    }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = pd.scanDownloadedTitle,
                    subtitle = if (scanning) pd.scanDownloadedScanning else pd.scanDownloadedSubtitle,
                    onClick = {
                        if (!scanning) scanPickerLauncher.launch(resolveInitialFolderUri(downloadFolderUri))
                    }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.legacyMatchTitle,
                    subtitle = pd.legacyMatchSubtitle,
                    checked = downloadFuzzyLegacyId,
                    onCheckedChange = { viewModel.updateDownloadFuzzyLegacyId(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.embedLyricsTitle,
                    subtitle = pd.embedLyricsSubtitle,
                    checked = downloadLyricsEnabled,
                    onCheckedChange = { viewModel.updateDownloadLyricsEnabled(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = pd.askDownloadQualityTitle,
                    subtitle = pd.askDownloadQualitySubtitle,
                    checked = askDownloadQuality,
                    onCheckedChange = { viewModel.updateAskDownloadQuality(it) }
                )
                if (!downloadFolderUri.isNullOrBlank()) {
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsRow(
                        title = pd.resetDownloadFolderTitle,
                        subtitle = pd.resetDownloadFolderSubtitle,
                        onClick = {
                            viewModel.updateDownloadFolderUri(null)
                            ToastManager.showToast(pd.resetDownloadFolderToast)
                        }
                    )
                }
            }
        }
    }
}
