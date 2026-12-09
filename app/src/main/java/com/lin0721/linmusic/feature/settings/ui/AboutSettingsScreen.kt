package com.lin0721.linmusic.feature.settings.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.BuildConfig
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.R
import com.lin0721.linmusic.core.about.OpenSourceCredits
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.SettingsAccountAboutStrings
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.update.UpdateChecker
import org.koin.compose.koinInject
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Check

private const val PROJECT_URL = "https://github.com/rinchao0721/Melodia"
private const val QQ_GROUP = "331832966"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSettingsView(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val accountAbout = S.settingsDetail.accountAbout
    val common = S.common
    val sectionTitles = SettingsSubMenu.ABOUT.localizedSectionTitles()

    // 渲染"关于"子设置项
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md),
        contentPadding = PaddingValues(top = 8.dp, bottom = LocalBottomOverlayInset.current + 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_background),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize()
                )
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize()
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(accountAbout.appDisplayTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(appVersionLabel(accountAbout), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(16.dp))
        }

        item {
            val updateChecker: UpdateChecker = koinInject()
            val autoCheckUpdateEnabled by viewModel.autoCheckUpdateEnabled.collectAsStateWithLifecycle()
            val allowPrereleaseChannel by viewModel.allowPrereleaseChannel.collectAsStateWithLifecycle()

            SettingsGroupCard(sectionTitles[0]) {
                SettingsRow(
                    title = accountAbout.checkUpdateTitle,
                    subtitle = accountAbout.checkUpdateSubtitle,
                    onClick = { updateChecker.checkForUpdate(manual = true) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = accountAbout.autoCheckUpdateTitle,
                    subtitle = accountAbout.autoCheckUpdateSubtitle,
                    checked = autoCheckUpdateEnabled,
                    onCheckedChange = { viewModel.updateAutoCheckUpdateEnabled(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = accountAbout.prereleaseChannelTitle,
                    subtitle = accountAbout.prereleaseChannelSubtitle,
                    checked = allowPrereleaseChannel,
                    onCheckedChange = { viewModel.updateAllowPrereleaseChannel(it) }
                )
            }
        }

        item {
            SettingsGroupCard(sectionTitles[1]) {
                Text(
                    text = accountAbout.aboutIntro,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Start,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = accountAbout.projectUrlTitle,
                    subtitle = PROJECT_URL,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PROJECT_URL)))
                        }.onFailure { ToastManager.showToast(common.cannotOpenBrowser) }
                    }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = accountAbout.qqGroupTitle,
                    subtitle = accountAbout.qqGroupSubtitle(QQ_GROUP),
                    onClick = {
                        clipboard.setText(AnnotatedString(QQ_GROUP))
                        ToastManager.showToast(accountAbout.qqGroupCopiedToast)
                    }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Text(accountAbout.openSourceLicenseTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Copyright (C) 2026 rinchao0721\n\nThis program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.\n\nThis program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Start,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                            .padding(10.dp)
                    )
                }
            }
        }

        item {
            SettingsGroupCard(sectionTitles[2]) {
                val logLevelStr by viewModel.logLevel.collectAsStateWithLifecycle()
                val currentLogLevel = runCatching { AppLogger.LogLevel.valueOf(logLevelStr) }
                    .getOrDefault(AppLogger.LogLevel.WARN)
                var showLogLevelSheet by remember { mutableStateOf(false) }
                val coroutineScope = rememberCoroutineScope()
                val saveLogsLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("text/plain")
                ) { uri: Uri? ->
                    if (uri == null) return@rememberLauncherForActivityResult
                    coroutineScope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openOutputStream(uri)?.use { output ->
                                    AppLogger.writeMergedLogsTo(output)
                                } ?: false
                            }.onFailure {
                                AppLogger.e(TAG, "保存日志到本地失败", it)
                            }.getOrDefault(false)
                        }
                        val strings = AppI18n.current.settingsDetail.accountAbout
                        ToastManager.showToast(if (saved) strings.logSavedToast else strings.logSaveFailedToast)
                    }
                }

                SettingsRow(
                    title = accountAbout.logLevelTitle,
                    subtitle = accountAbout.logLevelSubtitle(logLevelLabel(currentLogLevel, accountAbout)),
                    onClick = { showLogLevelSheet = true }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = accountAbout.exportShareLogTitle,
                    subtitle = accountAbout.exportShareLogSubtitle,
                    onClick = {
                        coroutineScope.launch {
                            exportAndShareLogs(context)
                        }
                    }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = accountAbout.saveLogLocalTitle,
                    subtitle = accountAbout.saveLogLocalSubtitle,
                    onClick = {
                        coroutineScope.launch {
                            val hasLogs = withContext(Dispatchers.IO) { AppLogger.getLogsSize() > 0L }
                            if (!hasLogs) {
                                ToastManager.showToast(AppI18n.current.settingsDetail.accountAbout.noDiagnosticLogsToast)
                            } else {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                                saveLogsLauncher.launch("melodia_logs_$stamp.txt")
                            }
                        }
                    }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = accountAbout.clearLogsTitle,
                    subtitle = accountAbout.clearLogsSubtitle,
                    onClick = {
                        coroutineScope.launch {
                            val cleared = withContext(Dispatchers.IO) { AppLogger.clearLogs() }
                            val strings = AppI18n.current.settingsDetail.accountAbout
                            ToastManager.showToast(if (cleared) strings.logClearedToast else strings.logClearFailedToast)
                        }
                    }
                )

                if (showLogLevelSheet) {
                    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ModalBottomSheet(
                        onDismissRequest = { showLogLevelSheet = false },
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
                                text = accountAbout.logLevelTitle,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(bottom = MelodiaSpacing.md)
                            )

                            AppLogger.LogLevel.entries.forEach { level ->
                                val isSelected = currentLogLevel == level
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.updateLogLevel(level)
                                            showLogLevelSheet = false
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = logLevelLabel(level, accountAbout),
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
        }

        item {
            SettingsGroupCard(sectionTitles[3]) {
                Text(
                    text = accountAbout.creditsIntro,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Start,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                OpenSourceCredits.all.forEach { credit ->
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsRow(
                        title = credit.name,
                        subtitle = accountAbout.creditDescription(credit.name),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(credit.url)))
                            }.onFailure { ToastManager.showToast(common.cannotOpenBrowser) }
                        }
                    )
                }
            }
        }
    }
}

private const val TAG = "AboutSettingsScreen"

// tag 里的 -beta.N/-rc.N 后缀原样带进 versionName
private fun appVersionLabel(accountAbout: SettingsAccountAboutStrings): String {
    val name = BuildConfig.VERSION_NAME
    val isPrerelease = name.contains("beta", ignoreCase = true) || name.contains("rc", ignoreCase = true)
    return if (isPrerelease) "Version $name${accountAbout.betaSuffix}" else "Version $name"
}

private fun logLevelLabel(level: AppLogger.LogLevel, accountAbout: SettingsAccountAboutStrings): String = when (level) {
    AppLogger.LogLevel.DEBUG -> accountAbout.logLevelVerbose
    AppLogger.LogLevel.INFO -> accountAbout.logLevelStandard
    AppLogger.LogLevel.WARN -> accountAbout.logLevelCompact
    AppLogger.LogLevel.ERROR -> accountAbout.logLevelErrorOnly
}

suspend fun exportAndShareLogs(context: Context) {
    val accountAbout = AppI18n.current.settingsDetail.accountAbout
    try {
        val snapshotFile = withContext(Dispatchers.IO) { AppLogger.exportMergedLogFile() }
        if (snapshotFile == null) {
            ToastManager.showToast(accountAbout.noDiagnosticLogsToast)
            return
        }
        val authority = "${context.packageName}.fileprovider"
        val fileUri = FileProvider.getUriForFile(context, authority, snapshotFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, fileUri)
            clipData = ClipData.newRawUri(null, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, accountAbout.shareLogEmailSubject)
            putExtra(Intent.EXTRA_TEXT, accountAbout.shareLogEmailBody)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) // 授权目标 App 读取该 URI
        }
        context.startActivity(Intent.createChooser(shareIntent, accountAbout.shareLogChooserTitle))
    } catch (e: Exception) {
        AppLogger.e(TAG, "日志导出分享失败", e)
        ToastManager.showToast(accountAbout.shareLogFailedToast)
    }
}
