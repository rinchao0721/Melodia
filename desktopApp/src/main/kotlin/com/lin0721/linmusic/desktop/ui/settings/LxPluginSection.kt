package com.lin0721.linmusic.desktop.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.source.ArchiveScript
import com.lin0721.linmusic.core.source.LxArchiveReader
import com.lin0721.linmusic.core.source.LxPluginItem
import com.lin0721.linmusic.core.source.LxPluginManager
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.desktop.platform.chooseFile
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.DialogTextField
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.feature.settings.ui.LxPluginSettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ArrowDown
import com.lin0721.linmusic.core.ui.icons.ArrowUp
import com.lin0721.linmusic.core.ui.icons.ChevronDown
import com.lin0721.linmusic.core.ui.icons.ChevronUp
import com.lin0721.linmusic.core.ui.icons.Delete

private const val CollapsedPluginCount = 3

// 设置页「音源与换源」分区内的社区源（LX）插件管理：启用开关、插件列表与导入入口
@Composable
internal fun ColumnScope.LxPluginSection(viewModel: LxPluginSettingsViewModel) {
    val navigator = LocalDesktopNavigator.current
    val scope = rememberCoroutineScope()
    val enabled by viewModel.pluginEnabled.collectAsState()
    val plugins by viewModel.plugins.collectAsState()
    val importing by viewModel.importing.collectAsState()
    val duplicates by viewModel.pendingDuplicates.collectAsState()
    var showImportDialog by remember { mutableStateOf(false) }
    var pendingScripts by remember { mutableStateOf<List<ArchiveScript>>(emptyList()) }
    var fileReading by remember { mutableStateOf(false) }
    var listExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) { viewModel.messages.collect { navigator.showMessage(it) } }

    val qs = S.settingsDetail.qualitySources
    val d = S.desktop
    val c = S.common

    val handleResult: (LxPluginManager.ImportCheckResult) -> Unit = { result ->
        val curQs = AppI18n.current.settingsDetail.qualitySources
        when (result) {
            is LxPluginManager.ImportCheckResult.Success -> navigator.showMessage(curQs.pluginImportSuccessToast(result.item.name))
            is LxPluginManager.ImportCheckResult.Duplicate -> viewModel.addDuplicate(result)
            is LxPluginManager.ImportCheckResult.Failure -> navigator.showMessage(curQs.pluginParseFailedToast(result.message))
        }
    }

    val pickFile: () -> Unit = {
        scope.launch {
            val cur = AppI18n.current
            val curQs = cur.settingsDetail.qualitySources
            val file = chooseFile(cur.desktop.pickLxScriptTitle, "*.js;*.zip;*.7z") ?: return@launch
            fileReading = true
            try {
                val read = withContext(Dispatchers.IO) { file.inputStream().use { LxArchiveReader.readScripts(file.name, it) } }
                val scripts = read.getOrNull()
                when {
                    scripts == null -> navigator.showMessage(curQs.readFileFailedWithReason(read.exceptionOrNull()?.message.orEmpty()))
                    scripts.size == 1 -> handleResult(viewModel.importFrom(scripts[0].content))
                    else -> pendingScripts = scripts
                }
            } catch (e: Exception) {
                navigator.showMessage(curQs.readFileFailedWithReason(e.message.orEmpty()))
            } finally {
                fileReading = false
            }
        }
    }

    SettingRow(
        title = qs.enableCommunityPluginsTitle,
        subtitle = if (plugins.isEmpty()) qs.noScriptsImportedHint else qs.enableCommunityPluginsSubtitle
    ) {
        SettingSwitch(enabled && plugins.isNotEmpty()) {
            if (plugins.isEmpty()) navigator.showMessage(AppI18n.current.settingsDetail.qualitySources.importScriptFirstToast)
            else viewModel.setEnabled(it)
        }
    }

    val collapsible = plugins.size > CollapsedPluginCount
    val shown = if (collapsible && !listExpanded) plugins.take(CollapsedPluginCount) else plugins
    shown.forEachIndexed { index, plugin ->
        PluginRow(
            index = index,
            count = plugins.size,
            plugin = plugin,
            onToggle = { viewModel.toggle(plugin.id) },
            onMoveUp = { viewModel.moveUp(plugin.id) },
            onMoveDown = { viewModel.moveDown(plugin.id) },
            onRemove = { viewModel.remove(plugin.id) }
        )
    }
    if (collapsible) {
        PluginExpandToggle(
            expanded = listExpanded,
            hiddenCount = plugins.size - CollapsedPluginCount,
            onToggle = { listExpanded = !listExpanded }
        )
    }

    Row(
        Modifier.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsActionButton(d.lxPickFileButton, enabled = !fileReading && !importing, onClick = pickFile)
        SettingsActionButton(d.lxPasteImportButton, enabled = !fileReading && !importing, onClick = { showImportDialog = true })
        if (fileReading || importing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = DesktopColors.Accent)
    }

    if (showImportDialog) {
        ImportDialog(
            viewModel = viewModel,
            onDismiss = { showImportDialog = false },
            onResult = handleResult
        )
    }

    if (pendingScripts.isNotEmpty()) {
        ScriptPickerDialog(
            scripts = pendingScripts,
            onDismiss = { pendingScripts = emptyList() },
            onConfirm = { selected ->
                pendingScripts = emptyList()
                viewModel.importScriptsInBackground(selected)
            }
        )
    }

    duplicates.firstOrNull()?.let { dup ->
        DesktopDialog(
            title = qs.duplicatePluginTitle,
            onDismiss = viewModel::skipFirstDuplicate,
            width = 440.dp,
            actions = {
                DialogButton(c.cancel, viewModel::skipFirstDuplicate)
                DialogButton(qs.duplicateKeepCopyButton, { viewModel.resolveFirstDuplicate(overwrite = false) })
                DialogButton(qs.duplicateOverwriteButton, { viewModel.resolveFirstDuplicate(overwrite = true) }, primary = true)
            }
        ) {
            Text(
                text = qs.duplicatePluginMessage(dup.existing.name),
                color = DesktopColors.TextPrimary,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = qs.duplicateExistingVersion(dup.existing.version, dup.existing.author.ifBlank { qs.platformUnknown }),
                color = DesktopColors.TextGray,
                fontSize = 12.sp
            )
            Text(
                text = qs.duplicateIncomingVersion(dup.newInfo.version, dup.newInfo.author.ifBlank { qs.platformUnknown }),
                color = DesktopColors.TextPrimary,
                fontSize = 12.sp
            )
        }
    }
}

// 压缩包里有多个脚本时让用户勾选要导入的，默认全选
@Composable
private fun ScriptPickerDialog(
    scripts: List<ArchiveScript>,
    onDismiss: () -> Unit,
    onConfirm: (List<ArchiveScript>) -> Unit
) {
    val qs = S.settingsDetail.qualitySources
    val c = S.common
    var selected by remember(scripts) { mutableStateOf(scripts.map { it.path }.toSet()) }

    DesktopDialog(
        title = qs.scriptPickerTitle,
        onDismiss = onDismiss,
        width = 480.dp,
        actions = {
            DialogButton(c.cancel, onDismiss)
            DialogButton(
                text = qs.scriptPickerImportButton(selected.size),
                onClick = { onConfirm(scripts.filter { it.path in selected }) },
                primary = true,
                enabled = selected.isNotEmpty()
            )
        }
    ) {
        Text(
            text = qs.scriptPickerSubtitle(scripts.size),
            color = DesktopColors.TextGray,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Column(Modifier.fillMaxWidth().heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
            scripts.forEach { script ->
                val checked = script.path in selected
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { selected = if (checked) selected - script.path else selected + script.path }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { selected = if (it) selected + script.path else selected - script.path },
                        colors = CheckboxDefaults.colors(
                            checkedColor = DesktopColors.Accent,
                            uncheckedColor = DesktopColors.TextGray,
                            checkmarkColor = DesktopColors.TextPrimary
                        )
                    )
                    Text(script.path, color = DesktopColors.TextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ImportDialog(
    viewModel: LxPluginSettingsViewModel,
    onDismiss: () -> Unit,
    onResult: (LxPluginManager.ImportCheckResult) -> Unit
) {
    val qs = S.settingsDetail.qualitySources
    val c = S.common
    val navigator = LocalDesktopNavigator.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var processing by remember { mutableStateOf(false) }

    DesktopDialog(
        title = qs.lxImportDialogTitle,
        onDismiss = { if (!processing) onDismiss() },
        width = 520.dp,
        actions = {
            DialogButton(c.cancel, onDismiss, enabled = !processing)
            DialogButton(
                text = qs.lxParseAndImportButton,
                onClick = {
                    processing = true
                    scope.launch {
                        val curQs = AppI18n.current.settingsDetail.qualitySources
                        try {
                            val result = viewModel.importFrom(text)
                            if (result is LxPluginManager.ImportCheckResult.Failure) {
                                navigator.showMessage(curQs.pluginParseFailedToast(result.message))
                            } else {
                                onResult(result)
                                onDismiss()
                            }
                        } catch (e: Exception) {
                            navigator.showMessage(curQs.importExceptionToast(e.message.orEmpty()))
                        } finally {
                            processing = false
                        }
                    }
                },
                primary = true,
                enabled = text.isNotBlank(),
                loading = processing
            )
        }
    ) {
        Text(
            text = qs.lxImportDialogDesc,
            color = DesktopColors.TextGray,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        DialogTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth().height(180.dp),
            placeholder = qs.lxImportDialogPlaceholder,
            singleLine = false,
            minLines = 8,
            maxLines = 8,
            enabled = !processing
        )
    }
}

@Composable
private fun PluginRow(
    index: Int,
    count: Int,
    plugin: LxPluginItem,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val qs = S.settingsDetail.qualitySources
    val searchStrings = S.search
    val primary = if (plugin.isEnabled) DesktopColors.TextPrimary else DesktopColors.TextGray
    Row(
        Modifier.fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(DesktopColors.CardSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${index + 1}", color = DesktopColors.AccentText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text("${plugin.name}（v${plugin.version}）", color = primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            if (plugin.author.isNotBlank()) {
                Text(qs.pluginAuthorLabel(plugin.author), color = DesktopColors.TextGray, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
            }
            if (plugin.description.isNotBlank()) {
                Text(plugin.description, color = DesktopColors.TextGray, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
            }
            if (plugin.sources.isNotEmpty()) {
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(qs.supportedPlatformsLabel, color = DesktopColors.TextGray, fontSize = 10.sp)
                    plugin.sources.forEach { key ->
                        Box(Modifier.clip(RoundedCornerShape(4.dp)).background(DesktopColors.SurfaceLight).padding(horizontal = 5.dp, vertical = 1.dp)) {
                            Text(MusicPlatform.fromLxKey(key)?.let { searchStrings.platformShortName(it) } ?: key, color = primary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
        SettingSwitch(plugin.isEnabled) { onToggle() }
        PluginIconButton(MelodiaIcons.ArrowUp, qs.moveUpDesc, enabled = index > 0, onClick = onMoveUp)
        PluginIconButton(MelodiaIcons.ArrowDown, qs.moveDownDesc, enabled = index < count - 1, onClick = onMoveDown)
        PluginIconButton(MelodiaIcons.Delete, qs.uninstallDesc, enabled = true, danger = true, onClick = onRemove)
    }
}

@Composable
private fun PluginExpandToggle(expanded: Boolean, hiddenCount: Int, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onToggle)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (expanded) S.common.collapse else S.desktop.lxExpandRemaining(hiddenCount), color = DesktopColors.TextGray, fontSize = 13.sp)
        Icon(
            if (expanded) MelodiaIcons.ChevronUp else MelodiaIcons.ChevronDown,
            null,
            tint = DesktopColors.TextGray,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PluginIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(32.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = when {
                !enabled -> DesktopColors.SurfaceLight
                danger -> DesktopColors.Accent
                else -> DesktopColors.TextPrimary
            },
            modifier = Modifier.size(18.dp)
        )
    }
}

