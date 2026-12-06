package com.lin0721.linmusic.feature.settings.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.CommonStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsStrings
import com.lin0721.linmusic.core.preferences.ThemeSettings
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.MelodiaOutlinedButton
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.skin.BUILTIN_SKIN_ID
import com.lin0721.linmusic.core.ui.skin.CoverGroup
import com.lin0721.linmusic.core.ui.skin.CoverSource
import com.lin0721.linmusic.core.ui.skin.PaletteToken
import com.lin0721.linmusic.core.ui.skin.Skin
import com.lin0721.linmusic.core.ui.skin.SkinImportStep
import com.lin0721.linmusic.core.ui.skin.SkinMode
import com.lin0721.linmusic.core.ui.skin.SkinRepository
import com.lin0721.linmusic.core.ui.skin.StagedSkin
import com.lin0721.linmusic.core.ui.skin.rememberSkinSettingsController
import com.lin0721.linmusic.core.ui.skin.resolveSkinPalette
import com.lin0721.linmusic.core.ui.skin.skinExportFileName
import com.lin0721.linmusic.core.ui.skin.skinSwitchChangesTheme
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.rememberThemeSwitcher
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Check
import com.lin0721.linmusic.core.ui.icons.Close

private val SkinCardWidth = 112.dp
private val SkinThumbHeight = 72.dp
private val SkinCardShape = RoundedCornerShape(12.dp)
private val SkinThumbShape = RoundedCornerShape(8.dp)
private const val MAX_REPORT_LINES = 8

// 皮肤设置：默认、预设与已安装皮肤横向卡片 + 导入导出；导入先在底部弹窗预览再确认
@Composable
fun SkinSettingSection(settings: ThemeSettings, repository: SkinRepository) {
    val strings = S.settings
    val common = S.common
    val controller = rememberSkinSettingsController(repository)
    val installed by controller.installed.collectAsState()
    val presets by controller.presets.collectAsState()
    val context = LocalContext.current
    var deleteTarget by remember { mutableStateOf<Skin?>(null) }
    val systemDark = isSystemInDarkTheme()
    // 皮肤按深浅分槽位保存，只列出并修改当前生效模式的那一组
    val isDark = settings.mode.isDark(systemDark)
    val visiblePresets = presets.filter { it.supports(isDark) }
    val visibleInstalled = installed.filter { it.supports(isDark) }
    val skinId = settings.skinId(isDark)
    val activeSkin = visiblePresets.firstOrNull { it.id == skinId } ?: visibleInstalled.firstOrNull { it.id == skinId }
    val switcher = rememberThemeSwitcher()
    val switchTo: (Skin?, Offset) -> Unit = { target, center ->
        val changes = skinSwitchChangesTheme(settings, systemDark, activeSkin, target)
        switcher.switch(center, changesTheme = changes) { controller.apply(target?.id ?: BUILTIN_SKIN_ID, isDark) }
    }

    // 皮肤包扩展名不在系统 MIME 表里，只能放开类型由解包校验
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) controller.import { context.contentResolver.openInputStream(uri) }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) controller.export(settings, activeSkin) { context.contentResolver.openOutputStream(uri) }
    }

    LaunchedEffect(repository) { controller.refresh() }
    LaunchedEffect(controller.exportMessage) {
        controller.exportMessage?.let {
            Toast.makeText(context, localizedSkinMessage(it, common), Toast.LENGTH_SHORT).show()
            controller.dismissExportMessage()
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(strings.skinTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
        Text(strings.skinSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = BUILTIN_SKIN_ID) {
                SkinCard(
                    name = strings.skinDefaultName,
                    subtitle = strings.skinDefaultSubtitle,
                    skin = null,
                    settings = settings,
                    isDark = isDark,
                    selected = activeSkin == null,
                    onClick = { center -> switchTo(null, center) },
                    onDelete = null
                )
            }
            items(visiblePresets, key = { it.id }) { skin ->
                SkinCard(
                    name = skin.name,
                    subtitle = strings.skinPresetSubtitle,
                    skin = skin,
                    settings = settings,
                    isDark = isDark,
                    selected = skin.id == activeSkin?.id,
                    onClick = { center -> switchTo(skin, center) },
                    onDelete = null
                )
            }
            items(visibleInstalled, key = { it.id }) { skin ->
                SkinCard(
                    name = skin.name,
                    subtitle = skin.author ?: strings.skinUnknownAuthor,
                    skin = skin,
                    settings = settings,
                    isDark = isDark,
                    selected = skin.id == activeSkin?.id,
                    onClick = { center -> switchTo(skin, center) },
                    onDelete = { deleteTarget = skin }
                )
            }
        }
        activeSkin?.let { SkinLockHints(it, isDark) }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MelodiaOutlinedButton(
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                enabled = controller.step != SkinImportStep.Working,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    if (controller.step == SkinImportStep.Working) strings.skinImporting else strings.skinImport,
                    color = MelodiaColors.TextPrimary
                )
            }
            MelodiaOutlinedButton(
                onClick = { exportLauncher.launch(skinExportFileName(activeSkin)) },
                modifier = Modifier.weight(1f)
            ) {
                Text(strings.skinExportCurrent, color = MelodiaColors.TextPrimary)
            }
        }
    }

    when (val step = controller.step) {
        is SkinImportStep.Preview -> SkinPreviewSheet(
            staged = step.staged,
            conflict = step.conflict,
            settings = settings,
            onCancel = controller::cancelImport,
            onConfirm = { replace -> controller.confirmImport(replace, isDark) }
        )
        is SkinImportStep.Failed -> AlertDialog(
            onDismissRequest = controller::dismissFailure,
            title = { Text(strings.skinImportFailedTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = { Text(localizedSkinMessage(step.message, common), color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                MelodiaTextButton(onClick = controller::dismissFailure) {
                    Text(common.gotIt, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium
        )
        else -> Unit
    }

    deleteTarget?.let { skin ->
        val hint = if (skin.id == activeSkin?.id) strings.skinDeleteActiveHint else ""
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(strings.skinDeleteTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = { Text(strings.skinDeleteConfirm(skin.name, hint), color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                MelodiaTextButton(onClick = {
                    deleteTarget = null
                    controller.delete(skin.id)
                }) { Text(common.delete, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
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
private fun SkinCard(
    name: String,
    subtitle: String,
    skin: Skin?,
    settings: ThemeSettings,
    isDark: Boolean,
    selected: Boolean,
    onClick: (windowCenter: Offset) -> Unit,
    onDelete: (() -> Unit)?
) {
    var windowCenter by remember { mutableStateOf(Offset.Unspecified) }
    Box {
        Surface(
            onClick = { onClick(windowCenter) },
            shape = SkinCardShape,
            color = MelodiaColors.Surface,
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MelodiaColors.Accent else MelodiaColors.Outline),
            modifier = Modifier.width(SkinCardWidth).onGloballyPositioned { windowCenter = it.boundsInWindow().center }
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(SkinThumbHeight).clip(SkinThumbShape)) {
                    SkinThumb(skin, settings, isDark, Modifier.fillMaxSize())
                }
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, color = MelodiaColors.TextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subtitle, color = MelodiaColors.TextTertiary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (selected) Icon(MelodiaIcons.Check, contentDescription = null, tint = MelodiaColors.AccentText, modifier = Modifier.size(16.dp))
                }
            }
        }
        if (onDelete != null) {
            Surface(
                onClick = onDelete,
                shape = CircleShape,
                color = MelodiaColors.PopupSurface,
                shadowElevation = 2.dp,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(MelodiaIcons.Close, contentDescription = S.settings.skinDeleteDesc, tint = MelodiaColors.TextPrimary, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun SkinThumb(skin: Skin?, settings: ThemeSettings, isDark: Boolean, modifier: Modifier) {
    val palette = remember(skin, settings, isDark) {
        resolveSkinPalette(isDark, settings.accentId(isDark), settings.customHex(isDark), skin)
    }
    ModeThumb(palette, palette.accent, modifier)
}

// 皮肤锁定模式或指定主色时，提示主题设置里哪些选项暂不生效
@Composable
private fun SkinLockHints(skin: Skin, isDark: Boolean) {
    val hints = buildList {
        if (PaletteToken.ACCENT in skin.colors(isDark)) add(S.settings.skinLockAccentHint)
    }
    hints.forEach { Text(it, color = MelodiaColors.TextTertiary, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SkinPreviewSheet(
    staged: StagedSkin,
    conflict: Boolean,
    settings: ThemeSettings,
    onCancel: () -> Unit,
    onConfirm: (replace: Boolean) -> Unit
) {
    val strings = S.settings
    val common = S.common
    val skin = staged.skin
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
            Text(skin.name, color = MelodiaColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            val meta = listOfNotNull(skin.author, skin.version?.let { strings.skinVersion(it) }).joinToString(" · ")
            if (meta.isNotEmpty()) Text(meta, color = MelodiaColors.TextSecondary, fontSize = 13.sp)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(SkinThumbHeight + 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SkinMode.entries.filter { it in skin.modes }.forEach { mode ->
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().clip(SkinThumbShape)) {
                        SkinThumb(skin, settings, mode == SkinMode.DARK, Modifier.fillMaxSize())
                    }
                }
            }
            val features = buildList {
                add(
                    when {
                        skin.modes.size == 2 -> strings.skinSupportsBothModes
                        SkinMode.DARK in skin.modes -> strings.skinDarkOnly
                        else -> strings.skinLightOnly
                    }
                )
                if (skin.background != null) add(strings.skinIncludesBackdrop)
                if (skin.layouts != null) add(strings.skinIncludesLayouts)
                localizedCoverSummary(skin, strings)?.let(::add)
            }
            Text(
                features.joinToString(strings.listSeparator),
                color = MelodiaColors.TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
            ReportSection(strings.skinContrastFixedTitle, staged.fixDescriptions)
            ReportSection(strings.skinWarningsTitle, staged.warnings)
            if (conflict) {
                Text(
                    strings.skinConflictMessage,
                    color = MelodiaColors.TextPrimary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (conflict) {
                    MelodiaOutlinedButton(onClick = { onConfirm(false) }, modifier = Modifier.weight(1f)) {
                        Text(strings.skinSaveAsNew, color = MelodiaColors.TextPrimary)
                    }
                } else {
                    MelodiaTextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                        Text(common.cancel, color = MelodiaColors.TextPrimary)
                    }
                }
                MelodiaButton(
                    onClick = { onConfirm(conflict) },
                    colors = ButtonDefaults.buttonColors(containerColor = MelodiaColors.Accent, contentColor = MelodiaColors.OnAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (conflict) strings.skinReplaceAndApply else strings.skinImportAndApply, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ReportSection(title: String, lines: List<String>) {
    if (lines.isEmpty()) return
    Text(title, color = MelodiaColors.TextTertiary, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
    lines.take(MAX_REPORT_LINES).forEach { Text(it, color = MelodiaColors.TextSecondary, fontSize = 13.sp) }
    if (lines.size > MAX_REPORT_LINES) Text(S.settings.skinMoreReportItems(lines.size), color = MelodiaColors.TextTertiary, fontSize = 12.sp)
}

private fun localizedCoverSummary(skin: Skin, strings: SettingsStrings): String? {
    val labels = mapOf(
        CoverGroup.HEADER to strings.skinCoverHeader,
        CoverGroup.CARDS to strings.skinCoverCards,
        CoverGroup.PLAYER to strings.skinCoverPlayer
    )
    val parts = CoverGroup.entries.mapNotNull { group ->
        when (skin.cover.rule(group).source) {
            CoverSource.COVER -> null
            CoverSource.COLOR -> strings.skinCoverFixedColor(labels.getValue(group))
            CoverSource.BACKDROP -> if (skin.background != null) strings.skinCoverBackdrop(labels.getValue(group)) else null
        }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(strings.listSeparator)
}

private fun localizedSkinMessage(raw: String, common: CommonStrings): String = when (raw) {
    "无法打开所选文件" -> common.skinCannotOpenFile
    "没有读取所选文件的权限" -> common.skinNoReadPermission
    "安装皮肤失败" -> common.skinInstallFailed
    "无法写入所选位置" -> common.skinCannotWriteFile
    "没有写入所选位置的权限" -> common.skinNoWritePermission
    "已导出当前主题" -> common.skinExported
    "导出失败" -> common.skinExportFailed
    else -> raw
}
