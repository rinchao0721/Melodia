package com.lin0721.linmusic.feature.settings.ui

import android.net.Uri
import com.lin0721.linmusic.core.ui.icons.Edit
import com.lin0721.linmusic.core.ui.icons.Upload
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.SettingsQualitySourcesStrings
import com.lin0721.linmusic.core.source.ArchiveScript
import com.lin0721.linmusic.core.source.LxArchiveReader
import com.lin0721.linmusic.core.source.LxPluginManager
import com.lin0721.linmusic.core.source.SourcePreferences
import com.lin0721.linmusic.core.source.UnmApiClient
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.MelodiaOutlinedButton
import com.lin0721.linmusic.core.ui.components.MelodiaSwitch
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.components.PlaceholderTextField
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.PillRadius
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ArrowDown
import com.lin0721.linmusic.core.ui.icons.ArrowUp
import com.lin0721.linmusic.core.ui.icons.Code
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Refresh

@Composable
fun AudioSourcesSettingsView(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val searchAggregationEnabled by viewModel.searchAggregationEnabled.collectAsStateWithLifecycle()
    val fallbackEnabled by viewModel.fallbackEnabled.collectAsStateWithLifecycle()
    val unmServerUrl by viewModel.unmServerUrl.collectAsStateWithLifecycle()
    val unmRemoteFallbackEnabled by viewModel.unmRemoteFallbackEnabled.collectAsStateWithLifecycle()
    val unmAutoMatch by viewModel.unmAutoMatch.collectAsStateWithLifecycle()
    val communityPriority by viewModel.communityPriority.collectAsStateWithLifecycle()
    val pluginBeforeOfficial by viewModel.pluginBeforeOfficial.collectAsStateWithLifecycle()
    val lxPluginEnabled by viewModel.lxPluginEnabled.collectAsStateWithLifecycle()
    val lxPlugins by viewModel.lxPlugins.collectAsStateWithLifecycle()

    var showServerUrlDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var duplicateQueue by remember { mutableStateOf<List<LxPluginManager.ImportCheckResult.Duplicate>>(emptyList()) }
    val duplicateCheckResult = duplicateQueue.firstOrNull()
    var pendingScripts by remember { mutableStateOf<List<ArchiveScript>>(emptyList()) }
    val qs = S.settingsDetail.qualitySources
    val sectionTitles = SettingsSubMenu.QUALITY_SOURCES.localizedSectionTitles()

    // 系统文件选取器 (选取 .js 文件)
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val strings = AppI18n.current.settingsDetail.qualitySources
                try {
                    val name = uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "script.js" }
                    val read = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { LxArchiveReader.readScripts(name, it) }
                    }
                    val scripts = read?.getOrNull()
                    when {
                        read == null -> ToastManager.showToast(strings.readFileFailedToast)
                        scripts == null -> ToastManager.showToast(
                            strings.readFileFailedWithReason(read.exceptionOrNull()?.message.orEmpty())
                        )
                        scripts.size > 1 -> pendingScripts = scripts
                        else -> when (val result = viewModel.precheckAndImportScript(scripts[0].content)) {
                            is LxPluginManager.ImportCheckResult.Success -> {
                                ToastManager.showToast(strings.pluginImportSuccessToast(result.item.name))
                            }
                            is LxPluginManager.ImportCheckResult.Duplicate -> {
                                duplicateQueue = duplicateQueue + result
                            }
                            is LxPluginManager.ImportCheckResult.Failure -> {
                                ToastManager.showToast(strings.pluginParseFailedToast(result.message))
                            }
                        }
                    }
                } catch (e: Exception) {
                    ToastManager.showToast(strings.readFileFailedWithReason(e.message.orEmpty()))
                }
            }
        }
    }

    SettingsPageColumn {
        // 分组 1：换源基础设置
        item {
            SettingsGroupCard(sectionTitles[2]) {
                SettingsSwitchRow(
                    title = qs.multiPlatformSearchTitle,
                    subtitle = qs.multiPlatformSearchSubtitle,
                    checked = searchAggregationEnabled,
                    onCheckedChange = { viewModel.updateSearchAggregationEnabled(it) }
                )
                HorizontalDivider(color = MelodiaColors.Divider)
                SettingsSwitchRow(
                    title = qs.autoFallbackTitle,
                    subtitle = qs.autoFallbackSubtitle,
                    checked = fallbackEnabled,
                    onCheckedChange = { viewModel.updateFallbackEnabled(it) }
                )
                if (fallbackEnabled) {
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = qs.communityPriorityTitle,
                        subtitle = qs.communityPrioritySubtitle,
                        checked = communityPriority,
                        onCheckedChange = { viewModel.updateCommunityPriority(it) }
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)
                    SettingsSwitchRow(
                        title = qs.pluginBeforeOfficialTitle,
                        subtitle = qs.pluginBeforeOfficialSubtitle,
                        checked = pluginBeforeOfficial,
                        onCheckedChange = { viewModel.updatePluginBeforeOfficial(it) }
                    )
                }
            }
        }

        // 分组 2：社区扩展源
        item {
            SettingsGroupCard(sectionTitles[3]) {
                val hasPlugins = lxPlugins.isNotEmpty()

                SettingsSwitchRow(
                    title = qs.enableCommunityPluginsTitle,
                    subtitle = if (hasPlugins) qs.enableCommunityPluginsSubtitle else qs.noScriptsImportedHint,
                    checked = lxPluginEnabled && hasPlugins,
                    onCheckedChange = {
                        if (hasPlugins) {
                            viewModel.updateLxPluginEnabled(it)
                        } else {
                            ToastManager.showToast(qs.importScriptFirstToast)
                        }
                    }
                )

                if (hasPlugins) {
                    Spacer(modifier = Modifier.height(MelodiaSpacing.xs))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        lxPlugins.forEachIndexed { index, plugin ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (plugin.isEnabled) 0.5f else 0.25f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = if (plugin.isEnabled) 0.15f else 0.05f),
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "${index + 1}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (plugin.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${plugin.name} (v${plugin.version})",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (plugin.isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                            )
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            MelodiaSwitch(
                                                checked = plugin.isEnabled,
                                                onCheckedChange = { viewModel.toggleLxPlugin(plugin.id) }
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            MelodiaIconButton(
                                                onClick = { viewModel.moveLxPluginUp(plugin.id) },
                                                enabled = index > 0
                                            ) {
                                                Icon(
                                                    imageVector = MelodiaIcons.ArrowUp,
                                                    contentDescription = qs.moveUpDesc,
                                                    tint = if (index > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            MelodiaIconButton(
                                                onClick = { viewModel.moveLxPluginDown(plugin.id) },
                                                enabled = index < lxPlugins.size - 1
                                            ) {
                                                Icon(
                                                    imageVector = MelodiaIcons.ArrowDown,
                                                    contentDescription = qs.moveDownDesc,
                                                    tint = if (index < lxPlugins.size - 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            MelodiaIconButton(
                                                onClick = { viewModel.removeLxPlugin(plugin.id) }
                                            ) {
                                                Icon(
                                                    imageVector = MelodiaIcons.Delete,
                                                    contentDescription = qs.uninstallDesc,
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (plugin.author.isNotBlank()) {
                                        Text(
                                            text = qs.pluginAuthorLabel(plugin.author),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (plugin.isEnabled) 1f else 0.5f),
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                    if (plugin.description.isNotBlank()) {
                                        Text(
                                            text = plugin.description,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (plugin.isEnabled) 1f else 0.5f),
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }

                                    if (plugin.sources.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = qs.supportedPlatformsLabel,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (plugin.isEnabled) 1f else 0.5f)
                                            )
                                            plugin.sources.forEach { sourceKey ->
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (plugin.isEnabled) 0.15f else 0.05f)
                                                ) {
                                                    Text(
                                                        text = formatSourceBadge(sourceKey, qs),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = if (plugin.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(MelodiaSpacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)
                ) {
                    MelodiaOutlinedButton(
                        onClick = { filePickerLauncher.launch("*/*") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(PillRadius),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Icon(MelodiaIcons.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(qs.pickScriptFileButton, fontSize = 13.sp)
                    }

                    MelodiaOutlinedButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(PillRadius),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Icon(MelodiaIcons.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(qs.pasteScriptImportButton, fontSize = 13.sp)
                    }
                }
            }
        }

        // 分组 3：远程 UNM 服务
        item {
            SettingsGroupCard(sectionTitles[4]) {
                SettingsSwitchRow(
                    title = qs.enableRemoteUnmTitle,
                    subtitle = qs.enableRemoteUnmSubtitle,
                    checked = unmRemoteFallbackEnabled,
                    onCheckedChange = { viewModel.updateUnmRemoteFallbackEnabled(it) }
                )

                if (unmRemoteFallbackEnabled) {
                    HorizontalDivider(color = MelodiaColors.Divider)

                    SettingsRow(
                        title = qs.remoteUnmUrlTitle,
                        subtitle = unmServerUrl.ifBlank { qs.remoteUnmUrlUnconfigured },
                        onClick = { showServerUrlDialog = true }
                    )

                    HorizontalDivider(color = MelodiaColors.Divider)

                    SettingsSwitchRow(
                        title = qs.serverAutoModeTitle,
                        subtitle = qs.serverAutoModeSubtitle,
                        checked = unmAutoMatch,
                        onCheckedChange = { viewModel.updateUnmAutoMatch(it) }
                    )
                }
            }
        }
    }

    // 服务器地址配置弹窗
    if (showServerUrlDialog) {
        ServerUrlEditDialog(
            currentUrl = unmServerUrl,
            onDismiss = { showServerUrlDialog = false },
            onSave = { newUrl ->
                viewModel.updateUnmServerUrl(newUrl)
                showServerUrlDialog = false
            },
            onReset = {
                viewModel.resetUnmServerUrl()
                showServerUrlDialog = false
            }
        )
    }

    // 粘贴/下载脚本导入弹窗
    if (showImportDialog) {
        LxScriptImportDialog(
            viewModel = viewModel,
            onDismiss = { showImportDialog = false },
            onDuplicate = { duplicate ->
                duplicateQueue = duplicateQueue + duplicate
            }
        )
    }

    // 压缩包内多脚本勾选弹窗
    if (pendingScripts.isNotEmpty()) {
        ScriptPickerDialog(
            scripts = pendingScripts,
            onDismiss = { pendingScripts = emptyList() },
            onConfirm = { selected ->
                pendingScripts = emptyList()
                // 在 ViewModel 作用域里导入，离开设置页不会中断
                viewModel.importScriptsInBackground(selected) { batch ->
                    duplicateQueue = duplicateQueue + batch.duplicates
                    ToastManager.showToast(batch.summary())
                    batch.failures.firstOrNull()?.let {
                        ToastManager.showToast(AppI18n.current.settingsDetail.qualitySources.pluginParseFailedToast(it))
                    }
                }
            }
        )
    }

    // 重名插件处理选择弹窗
    duplicateCheckResult?.let { duplicate ->
        DuplicatePluginDialog(
            duplicate = duplicate,
            onDismiss = { duplicateQueue = duplicateQueue.drop(1) },
            onOverwrite = {
                coroutineScope.launch {
                    viewModel.confirmImportPlugin(
                        info = duplicate.newInfo,
                        script = duplicate.rawScript,
                        overwriteExistingId = duplicate.existing.id
                    )
                    ToastManager.showToast(
                        AppI18n.current.settingsDetail.qualitySources.duplicateOverwrittenToast(duplicate.newInfo.name)
                    )
                    duplicateQueue = duplicateQueue.drop(1)
                }
            },
            onKeepBoth = {
                coroutineScope.launch {
                    viewModel.confirmImportPlugin(
                        info = duplicate.newInfo,
                        script = duplicate.rawScript,
                        overwriteExistingId = null
                    )
                    ToastManager.showToast(
                        AppI18n.current.settingsDetail.qualitySources.duplicateAddedAsCopyToast(duplicate.newInfo.name)
                    )
                    duplicateQueue = duplicateQueue.drop(1)
                }
            }
        )
    }
}

// 格式化平台支持角标
private fun formatSourceBadge(key: String, qs: SettingsQualitySourcesStrings): String = when (key) {
    "kw" -> qs.platformBadgeKuwo
    "kg" -> qs.platformBadgeKugou
    "tx" -> qs.platformBadgeQq
    "mg" -> qs.platformBadgeMigu
    "wy" -> qs.platformBadgeNetease
    else -> key.uppercase()
}

// 服务器地址配置弹窗
@Composable
private fun ServerUrlEditDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onReset: () -> Unit
) {
    var textValue by remember { mutableStateOf(currentUrl) }
    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()
    val qs = S.settingsDetail.qualitySources
    val common = S.common

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = qs.serverUrlDialogTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = qs.serverUrlDialogDesc,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = MelodiaSpacing.sm)
                )
                PlaceholderTextField(
                    value = textValue,
                    onValueChange = {
                        // 复制来的地址常带换行，单行输入框只显示首行会像是空的
                        textValue = it.filterNot(Char::isWhitespace)
                        testResult = null
                    },
                    placeholder = qs.serverUrlPlaceholder,
                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MelodiaTextButton(
                        onClick = {
                            scope.launch {
                                isTesting = true
                                testResult = UnmApiClient().testConnection(textValue.trim())
                                isTesting = false
                            }
                        },
                        enabled = !isTesting && textValue.isNotBlank()
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(qs.serverUrlTesting, fontSize = 12.sp)
                        } else {
                            Text(qs.serverUrlTestAction, fontSize = 12.sp)
                        }
                    }

                    testResult?.let { success ->
                        Text(
                            text = if (success) qs.serverUrlOk else qs.serverUrlFailed,
                            color = if (success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            MelodiaTextButton(
                onClick = { onSave(textValue.trim()) },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(common.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                MelodiaTextButton(onClick = {
                    textValue = ""
                    testResult = null
                    onReset()
                }) {
                    Icon(MelodiaIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(qs.clearAction, color = MaterialTheme.colorScheme.onSurface)
                }
                MelodiaTextButton(onClick = onDismiss) {
                    Text(common.cancel, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium
    )
}

// 粘贴脚本或远程 URL 导入弹窗
@Composable
private fun LxScriptImportDialog(
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
    onDuplicate: (LxPluginManager.ImportCheckResult.Duplicate) -> Unit
) {
    var textValue by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val qs = S.settingsDetail.qualitySources
    val common = S.common

    AlertDialog(
        onDismissRequest = {
            if (!isProcessing) onDismiss()
        },
        title = {
            Text(text = qs.lxImportDialogTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = qs.lxImportDialogDesc,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = MelodiaSpacing.sm)
                )
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    placeholder = { Text(qs.lxImportDialogPlaceholder, fontSize = 13.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    enabled = !isProcessing,
                    maxLines = 10
                )

                if (isProcessing) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = statusText,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            MelodiaButton(
                onClick = {
                    val input = textValue.trim()
                    if (input.isBlank()) return@MelodiaButton
                    val strings = AppI18n.current.settingsDetail.qualitySources
                    isProcessing = true
                    val isRemote = input.startsWith("http://", ignoreCase = true) || input.startsWith("https://", ignoreCase = true)
                    statusText = if (isRemote) strings.lxDownloadingRemote else strings.lxValidatingSandbox

                    scope.launch {
                        try {
                            val contentRes = viewModel.resolveScriptContent(input)
                            if (contentRes.isFailure) {
                                isProcessing = false
                                ToastManager.showToast(
                                    strings.lxDownloadFailed(contentRes.exceptionOrNull()?.message.orEmpty())
                                )
                                return@launch
                            }
                            statusText = strings.lxLoadingAndValidating
                            val script = contentRes.getOrThrow()
                            when (val result = viewModel.precheckAndImportScript(script)) {
                                is LxPluginManager.ImportCheckResult.Success -> {
                                    isProcessing = false
                                    ToastManager.showToast(strings.pluginImportSuccessToast(result.item.name))
                                    onDismiss()
                                }
                                is LxPluginManager.ImportCheckResult.Duplicate -> {
                                    isProcessing = false
                                    onDuplicate(result)
                                    onDismiss()
                                }
                                is LxPluginManager.ImportCheckResult.Failure -> {
                                    isProcessing = false
                                    ToastManager.showToast(strings.pluginParseFailedToast(result.message))
                                }
                            }
                        } catch (e: Exception) {
                            isProcessing = false
                            ToastManager.showToast(strings.importExceptionToast(e.message.orEmpty()))
                        }
                    }
                },
                enabled = !isProcessing && textValue.isNotBlank()
            ) {
                Text(qs.lxParseAndImportButton, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            MelodiaTextButton(
                onClick = onDismiss,
                enabled = !isProcessing
            ) {
                Text(common.cancel, color = MaterialTheme.colorScheme.onSurface)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium
    )
}

// 重名插件冲突处理弹窗
@Composable
private fun DuplicatePluginDialog(
    duplicate: LxPluginManager.ImportCheckResult.Duplicate,
    onDismiss: () -> Unit,
    onOverwrite: () -> Unit,
    onKeepBoth: () -> Unit
) {
    val qs = S.settingsDetail.qualitySources
    val common = S.common
    val existingAuthor = duplicate.existing.author.ifBlank { qs.platformUnknown }
    val incomingAuthor = duplicate.newInfo.author.ifBlank { qs.platformUnknown }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = qs.duplicatePluginTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = qs.duplicatePluginMessage(duplicate.existing.name),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = qs.duplicateExistingVersion(duplicate.existing.version, existingAuthor),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = qs.duplicateIncomingVersion(duplicate.newInfo.version, incomingAuthor),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MelodiaButton(
                    onClick = onOverwrite,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(qs.duplicateOverwriteButton, fontSize = 12.sp)
                }
                MelodiaOutlinedButton(
                    onClick = onKeepBoth
                ) {
                    Text(qs.duplicateKeepCopyButton, fontSize = 12.sp)
                }
            }
        },
        dismissButton = {
            MelodiaTextButton(onClick = onDismiss) {
                Text(common.cancel, color = MaterialTheme.colorScheme.onSurface)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium
    )
}

// 压缩包里有多个脚本时让用户勾选要导入的，默认全选
@Composable
private fun ScriptPickerDialog(
    scripts: List<ArchiveScript>,
    onDismiss: () -> Unit,
    onConfirm: (List<ArchiveScript>) -> Unit
) {
    var selected by remember(scripts) { mutableStateOf(scripts.map { it.path }.toSet()) }
    val qs = S.settingsDetail.qualitySources
    val common = S.common

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = qs.scriptPickerTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = qs.scriptPickerSubtitle(scripts.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = MelodiaSpacing.sm)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    scripts.forEach { script ->
                        val checked = script.path in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selected = if (checked) selected - script.path else selected + script.path },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { selected = if (it) selected + script.path else selected - script.path }
                            )
                            Text(
                                text = script.path,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            MelodiaButton(
                onClick = { onConfirm(scripts.filter { it.path in selected }) },
                enabled = selected.isNotEmpty()
            ) {
                Text(qs.scriptPickerImportButton(selected.size), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            MelodiaTextButton(onClick = onDismiss) {
                Text(common.cancel, color = MaterialTheme.colorScheme.onSurface)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium
    )
}
