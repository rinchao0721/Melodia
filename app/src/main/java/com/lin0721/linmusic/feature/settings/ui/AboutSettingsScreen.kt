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
            Text("Melodia Player", color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(appVersionLabel(), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(16.dp))
        }

        item {
            val updateChecker: UpdateChecker = koinInject()
            val autoCheckUpdateEnabled by viewModel.autoCheckUpdateEnabled.collectAsStateWithLifecycle()
            val allowPrereleaseChannel by viewModel.allowPrereleaseChannel.collectAsStateWithLifecycle()

            SettingsGroupCard(SettingsSubMenu.ABOUT.sectionTitles[0]) {
                SettingsRow(
                    title = "检查更新",
                    subtitle = "发现新版本后前往 GitHub 发布页下载",
                    onClick = { updateChecker.checkForUpdate(manual = true) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = "自动检查更新",
                    subtitle = "启动应用时后台检查一次更新",
                    checked = autoCheckUpdateEnabled,
                    onCheckedChange = { viewModel.updateAutoCheckUpdateEnabled(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = "接收测试版更新",
                    subtitle = "包含 beta/rc 预览版本，可能不稳定",
                    checked = allowPrereleaseChannel,
                    onCheckedChange = { viewModel.updateAllowPrereleaseChannel(it) }
                )
            }
        }

        item {
            SettingsGroupCard(SettingsSubMenu.ABOUT.sectionTitles[1]) {
                Text(
                    text = "Melodia 是一款基于 Jetpack Compose 构建的第三方音乐播放器，支持网易云音乐与酷狗音乐。\n\n" +
                            "本项目基于开源协议发布。",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Start,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = "项目地址",
                    subtitle = PROJECT_URL,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PROJECT_URL)))
                        }.onFailure { ToastManager.showToast("无法打开浏览器") }
                    }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = "QQ 交流群",
                    subtitle = "$QQ_GROUP · 点击复制群号",
                    onClick = {
                        clipboard.setText(AnnotatedString(QQ_GROUP))
                        ToastManager.showToast("已复制群号")
                    }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Text("开源协议 (MIT LICENSE)", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files...",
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
            SettingsGroupCard(SettingsSubMenu.ABOUT.sectionTitles[2]) {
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
                        ToastManager.showToast(if (saved) "日志已保存到本地" else "保存日志失败或日志为空")
                    }
                }

                SettingsRow(
                    title = "日志级别",
                    subtitle = "当前: ${logLevelLabel(currentLogLevel)}，越详细越利于排查问题",
                    onClick = { showLogLevelSheet = true }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = "导出并分享日志",
                    subtitle = "当应用发生故障时，可将本地运行日志导出",
                    onClick = {
                        coroutineScope.launch {
                            exportAndShareLogs(context)
                        }
                    }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = "保存日志到本地",
                    subtitle = "通过系统文件选择器直接保存，避免部分系统分享保存为空",
                    onClick = {
                        coroutineScope.launch {
                            val hasLogs = withContext(Dispatchers.IO) { AppLogger.getLogsSize() > 0L }
                            if (!hasLogs) {
                                ToastManager.showToast("暂未产生诊断日志哦！")
                            } else {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                                saveLogsLauncher.launch("melodia_logs_$stamp.txt")
                            }
                        }
                    }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsRow(
                    title = "清空日志文件",
                    subtitle = "清除本地保存的运行日志，清空后将无法再导出",
                    onClick = {
                        coroutineScope.launch {
                            val cleared = withContext(Dispatchers.IO) { AppLogger.clearLogs() }
                            ToastManager.showToast(if (cleared) "日志已清空" else "清空日志失败")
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
                                text = "日志级别",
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
                                        text = logLevelLabel(level),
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
            SettingsGroupCard(SettingsSubMenu.ABOUT.sectionTitles[3]) {
                Text(
                    text = OpenSourceCredits.INTRO,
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
                        subtitle = credit.description,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(credit.url)))
                            }.onFailure { ToastManager.showToast("无法打开浏览器") }
                        }
                    )
                }
            }
        }
    }
}

private const val TAG = "AboutSettingsScreen"

// tag 里的 -beta.N/-rc.N 后缀原样带进 versionName
private fun appVersionLabel(): String {
    val name = BuildConfig.VERSION_NAME
    val isPrerelease = name.contains("beta", ignoreCase = true) || name.contains("rc", ignoreCase = true)
    return if (isPrerelease) "Version $name（测试版）" else "Version $name"
}

private fun logLevelLabel(level: AppLogger.LogLevel): String = when (level) {
    AppLogger.LogLevel.DEBUG -> "详细"
    AppLogger.LogLevel.INFO -> "标准"
    AppLogger.LogLevel.WARN -> "精简"
    AppLogger.LogLevel.ERROR -> "仅错误"
}

suspend fun exportAndShareLogs(context: Context) {
    try {
        val snapshotFile = withContext(Dispatchers.IO) { AppLogger.exportMergedLogFile() }
        if (snapshotFile == null) {
            ToastManager.showToast("暂未产生诊断日志哦！")
            return
        }
        val authority = "${context.packageName}.fileprovider"
        val fileUri = FileProvider.getUriForFile(context, authority, snapshotFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, fileUri)
            clipData = ClipData.newRawUri(null, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, "Melodia 诊断日志反馈")
            putExtra(Intent.EXTRA_TEXT, "这是来自用户的 Melodia 诊断日志文件。")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) // 授权目标 App 读取该 URI
        }
        context.startActivity(Intent.createChooser(shareIntent, "导出并提交日志"))
    } catch (e: Exception) {
        AppLogger.e(TAG, "日志导出分享失败", e)
        ToastManager.showToast("日志导出分享失败了...")
    }
}
