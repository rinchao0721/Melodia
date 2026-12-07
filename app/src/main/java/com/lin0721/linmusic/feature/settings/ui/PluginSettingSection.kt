package com.lin0721.linmusic.feature.settings.ui

import org.koin.compose.koinInject
import com.lin0721.linmusic.core.plugin.PluginPagePlacement
import com.lin0721.linmusic.core.plugin.settingsPage
import com.lin0721.linmusic.core.plugin.PluginPageHost
import com.lin0721.linmusic.core.plugin.ActivePluginPage
import com.lin0721.linmusic.core.plugin.playerLayoutSummary
import com.lin0721.linmusic.core.plugin.playerLayoutOptions
import com.lin0721.linmusic.core.plugin.layoutAreasWithCandidates
import com.lin0721.linmusic.core.plugin.currentPlayerLayoutOption
import com.lin0721.linmusic.core.plugin.PlayerLayoutArea
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.plugin.InstalledPlugin
import com.lin0721.linmusic.core.plugin.LocalPluginCommands
import com.lin0721.linmusic.core.plugin.PluginManifest
import com.lin0721.linmusic.core.plugin.PluginMenuLocation
import com.lin0721.linmusic.core.plugin.rememberPluginCommands
import com.lin0721.linmusic.core.plugin.PluginImportStep
import com.lin0721.linmusic.core.plugin.PluginRepository
import com.lin0721.linmusic.core.plugin.PluginRuntimeStatus
import com.lin0721.linmusic.core.plugin.pluginExportFileName
import com.lin0721.linmusic.core.plugin.pluginFeatureSummary
import com.lin0721.linmusic.core.plugin.pluginRiskWarning
import com.lin0721.linmusic.core.plugin.pluginStatusLine
import com.lin0721.linmusic.core.plugin.pluginUpdates
import com.lin0721.linmusic.core.plugin.rememberPluginSettingsController
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.MelodiaOutlinedButton
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.MelodiaSwitch
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Restore
import com.lin0721.linmusic.core.ui.icons.Upload

private val PluginRowShape = RoundedCornerShape(12.dp)
private const val MAX_REPORT_LINES = 8
private const val LAYOUT_CHOICE_AUTO = "auto"

// 插件设置：已安装插件列表与启停、导入导出；导入先在底部弹窗预览权限再确认
@Composable
fun PluginSettingSection(repository: PluginRepository) {
    val controller = rememberPluginSettingsController(repository)
    val installed by controller.installed.collectAsState()
    val status by controller.status.collectAsState()
    val layouts by controller.layouts.collectAsState()
    val pages by controller.pages.collectAsState()
    val pageHost = koinInject<PluginPageHost>()
    var openPage by remember { mutableStateOf<ActivePluginPage?>(null) }
    var settingsTarget by remember { mutableStateOf<PluginManifest?>(null) }
    val pluginCommands = LocalPluginCommands.current
    val commandItems = rememberPluginCommands(PluginMenuLocation.TOOLBAR)
    var layoutPickerArea by remember { mutableStateOf<PlayerLayoutArea?>(null) }
    val context = LocalContext.current
    var deleteTarget by remember { mutableStateOf<InstalledPlugin?>(null) }
    var exportTarget by remember { mutableStateOf<InstalledPlugin?>(null) }
    var rollbackTarget by remember { mutableStateOf<InstalledPlugin?>(null) }
    var catalogOpen by remember { mutableStateOf(false) }
    val catalog by controller.catalog.collectAsState()
    val updates = pluginUpdates(installed, catalog.entries)
    val p = S.settingsDetail.plugins
    val common = S.common

    // 插件包扩展名不在系统 MIME 表里，只能放开类型由解包校验
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) controller.import { context.contentResolver.openInputStream(uri) }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val target = exportTarget
        exportTarget = null
        if (uri != null && target != null) controller.export(target) { context.contentResolver.openOutputStream(uri) }
    }

    LaunchedEffect(repository) {
        controller.refresh()
        controller.loadCatalog()
    }
    LaunchedEffect(controller.message) {
        controller.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            controller.dismissMessage()
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(p.sectionTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
        Text(
            p.sectionSubtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
        if (installed.isEmpty()) {
            Text(p.emptyInstalled, color = MelodiaColors.TextTertiary, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
        }
        Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            installed.forEach { plugin ->
                PluginRow(
                    plugin = plugin,
                    status = status[plugin.id],
                    onToggle = { controller.setEnabled(plugin.id, it) },
                    onExport = {
                        exportTarget = plugin
                        exportLauncher.launch(pluginExportFileName(plugin))
                    },
                    onDelete = { deleteTarget = plugin },
                    onSettings = { settingsTarget = plugin.manifest },
                    hasSettings = plugin.manifest?.contributes?.settings?.isNotEmpty() == true || pages.settingsPage(plugin.id) != null,
                    updateVersion = updates[plugin.id]?.version,
                    onRollback = { rollbackTarget = plugin }
                )
            }
        }
        val entryPages = pages.filter { it.page.placement == PluginPagePlacement.SIDEBAR }
        if (entryPages.isNotEmpty()) {
            Text(p.pluginPagesGroup, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp))
            entryPages.forEach { active ->
                SettingsRow(title = active.page.title, subtitle = active.manifest.name, onClick = { openPage = active })
            }
        }
        // 手机没有常驻顶栏，工具栏命令放在这里
        if (commandItems.isNotEmpty()) {
            Text(p.pluginCommandsGroup, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp))
            commandItems.forEach { item ->
                SettingsRow(title = item.title, subtitle = item.pluginName, onClick = { pluginCommands?.run(item) })
            }
        }
        val layoutAreas = layoutAreasWithCandidates(layouts, "android.")
        if (layoutAreas.isNotEmpty()) {
            Text(p.playerLayoutsGroup, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp))
            layoutAreas.forEach { area ->
                SettingsRow(
                    title = p.playerLayoutRowTitle(p.playerLayoutAreaLabel(area), currentPlayerLayoutOption(area, layouts).label),
                    subtitle = playerLayoutSummary(area, layouts),
                    onClick = { layoutPickerArea = area }
                )
            }
        }
        MelodiaOutlinedButton(
            onClick = { catalogOpen = true },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) {
            Text(p.catalogTitle, color = MelodiaColors.TextPrimary)
        }
        MelodiaOutlinedButton(
            onClick = { importLauncher.launch(arrayOf("*/*")) },
            enabled = controller.step != PluginImportStep.Working,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            Text(
                if (controller.step == PluginImportStep.Working) p.importingButton else p.importPluginButton,
                color = MelodiaColors.TextPrimary
            )
        }
    }

    if (catalogOpen) PluginCatalogSheet(controller, onDismiss = { catalogOpen = false })

    when (val step = controller.step) {
        is PluginImportStep.Preview -> PluginPreviewSheet(
            preview = step,
            onCancel = controller::cancelImport,
            onConfirm = controller::confirmImport
        )
        is PluginImportStep.Failed -> AlertDialog(
            onDismissRequest = controller::dismissFailure,
            title = { Text(p.cannotImportTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = { Text(step.message, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                MelodiaTextButton(
                    onClick = controller::dismissFailure,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) { Text(common.gotIt, fontWeight = FontWeight.Bold) }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium
        )
        else -> Unit
    }

    openPage?.let { active -> PluginPageDialog(active, pageHost, onDismiss = { openPage = null }) }

    settingsTarget?.let { manifest ->
        PluginSettingsDialog(manifest, pages.settingsPage(manifest.id), pageHost, onDismiss = { settingsTarget = null })
    }

    layoutPickerArea?.let { area ->
        val options = playerLayoutOptions(area, layouts)
        OptionPickerSheet(
            title = p.playerLayoutAreaLabel(area),
            options = options.map { option -> (option.choice ?: LAYOUT_CHOICE_AUTO) to option.label },
            selected = currentPlayerLayoutOption(area, layouts).choice ?: LAYOUT_CHOICE_AUTO,
            onSelect = { key -> controller.chooseLayout(area, key.takeIf { it != LAYOUT_CHOICE_AUTO }) },
            onDismiss = { layoutPickerArea = null }
        )
    }

    rollbackTarget?.let { plugin ->
        AlertDialog(
            onDismissRequest = { rollbackTarget = null },
            title = { Text(p.rollbackTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    p.rollbackMessage(plugin.name, plugin.previousVersion.orEmpty()),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                MelodiaTextButton(
                    onClick = {
                        rollbackTarget = null
                        controller.rollback(plugin)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) { Text(p.rollbackConfirm, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                MelodiaTextButton(onClick = { rollbackTarget = null }) { Text(common.cancel, color = MaterialTheme.colorScheme.onSurface) }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium
        )
    }

    deleteTarget?.let { plugin ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(p.deletePluginTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(p.deletePluginMessage(plugin.name), color = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            confirmButton = {
                MelodiaTextButton(
                    onClick = {
                        deleteTarget = null
                        controller.delete(plugin.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(common.delete, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                MelodiaTextButton(onClick = { deleteTarget = null }) { Text(common.cancel, color = MaterialTheme.colorScheme.onSurface) }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium
        )
    }
}

@Composable
private fun PluginRow(
    plugin: InstalledPlugin,
    status: PluginRuntimeStatus?,
    onToggle: (Boolean) -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onSettings: () -> Unit,
    hasSettings: Boolean,
    updateVersion: String?,
    onRollback: () -> Unit
) {
    val manifest = plugin.manifest
    val statusLine = pluginStatusLine(plugin, status)
    val p = S.settingsDetail.plugins
    Surface(shape = PluginRowShape, color = MelodiaColors.Surface, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val title = if (manifest != null) "${manifest.name}（v${manifest.version}）" else plugin.id
                Text(
                    title,
                    color = if (plugin.state.enabled) MelodiaColors.TextPrimary else MelodiaColors.TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (manifest != null) {
                    val meta = listOfNotNull(manifest.author, pluginFeatureSummary(manifest).takeIf { it.isNotEmpty() }).joinToString(" · ")
                    if (meta.isNotEmpty()) Text(meta, color = MelodiaColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                }
                Text(
                    statusLine.text,
                    color = if (statusLine.isError) MelodiaColors.Error else MelodiaColors.TextTertiary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
                updateVersion?.let {
                    Text(
                        p.updateAvailableRowSubtitle(it),
                        color = MelodiaColors.AccentText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (plugin.previousVersion != null) {
                MelodiaIconButton(onClick = onRollback, modifier = Modifier.size(36.dp)) {
                    Icon(MelodiaIcons.Restore, contentDescription = p.rollbackActionDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
            if (hasSettings) {
                MelodiaIconButton(onClick = onSettings, modifier = Modifier.size(36.dp)) {
                    Icon(MelodiaIcons.Settings, contentDescription = p.pluginSettingsDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
            if (manifest != null) {
                MelodiaIconButton(onClick = onExport, modifier = Modifier.size(36.dp)) {
                    Icon(MelodiaIcons.Upload, contentDescription = p.exportPluginDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
            MelodiaIconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(MelodiaIcons.Delete, contentDescription = p.deletePluginDesc, tint = MelodiaColors.TextSecondary, modifier = Modifier.size(20.dp))
            }
            MelodiaSwitch(
                checked = plugin.state.enabled,
                onCheckedChange = onToggle,
                enabled = plugin.state.enabled || plugin.canRun
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PluginPreviewSheet(
    preview: PluginImportStep.Preview,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val manifest = preview.staged.manifest
    val existing = preview.existing?.manifest
    val p = S.settingsDetail.plugins
    val common = S.common
    val listSeparator = S.settings.listSeparator
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MelodiaColors.Background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MelodiaSpacing.lg)
                .navigationBarsPadding()
                .padding(bottom = MelodiaSpacing.md)
        ) {
            Text(manifest.name, color = MelodiaColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            val version = if (existing != null) {
                p.versionUpgradeLabel(existing.version, manifest.version)
            } else {
                p.versionLabel(manifest.version)
            }
            Text(listOfNotNull(manifest.author, version).joinToString(" · "), color = MelodiaColors.TextSecondary, fontSize = 13.sp)
            manifest.description?.let {
                Text(it, color = MelodiaColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            }
            val features = pluginFeatureSummary(manifest)
            if (features.isNotEmpty()) {
                Text(p.providesLabel(features), color = MelodiaColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            }
            SectionLabel(p.requiredPermissionsLabel)
            if (manifest.permissions.isEmpty()) Text(p.noPermissions, color = MelodiaColors.TextSecondary, fontSize = 13.sp)
            val newPermissions = preview.newPermissions
            manifest.permissions.forEach { permission ->
                val isNew = existing != null && permission in newPermissions
                val label = p.permissionLabel(permission)
                Text(
                    if (isNew) p.addedPermissionItem(label) else "· $label",
                    color = if (isNew) MelodiaColors.AccentText else MelodiaColors.TextPrimary,
                    fontSize = 13.sp
                )
            }
            if (manifest.networkHosts.isNotEmpty()) {
                SectionLabel(p.allowedDomainsLabel)
                Text(manifest.networkHosts.joinToString(listSeparator), color = MelodiaColors.TextPrimary, fontSize = 13.sp)
            }
            pluginRiskWarning(manifest)?.let {
                Text(it, color = MelodiaColors.Error, fontSize = 13.sp, modifier = Modifier.padding(top = 14.dp))
            }
            val warnings = preview.staged.warnings
            if (warnings.isNotEmpty()) {
                SectionLabel(p.warningNoteLabel)
                warnings.take(MAX_REPORT_LINES).forEach { Text(it, color = MelodiaColors.TextSecondary, fontSize = 13.sp) }
                if (warnings.size > MAX_REPORT_LINES) {
                    Text(p.moreItemsSummary(warnings.size), color = MelodiaColors.TextTertiary, fontSize = 12.sp)
                }
            }
            Text(
                p.sandboxIsolationHint,
                color = MelodiaColors.TextTertiary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 14.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MelodiaTextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text(common.cancel, color = MelodiaColors.TextPrimary)
                }
                MelodiaButton(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = MelodiaColors.Accent, contentColor = MelodiaColors.OnAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (existing != null) p.upgradeButton else p.installAndEnableButton, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = MelodiaColors.TextTertiary, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
}
