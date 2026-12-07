package com.lin0721.linmusic.desktop.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.preferences.ThemeSettings
import com.lin0721.linmusic.core.ui.skin.BUILTIN_SKIN_ID
import com.lin0721.linmusic.core.ui.skin.PaletteToken
import com.lin0721.linmusic.core.ui.skin.SKIN_FILE_EXTENSION
import com.lin0721.linmusic.core.ui.skin.Skin
import com.lin0721.linmusic.core.ui.skin.SkinImportStep
import com.lin0721.linmusic.core.ui.skin.SkinMode
import com.lin0721.linmusic.core.ui.skin.SkinRepository
import com.lin0721.linmusic.core.ui.skin.StagedSkin
import com.lin0721.linmusic.core.ui.skin.coverSummary
import com.lin0721.linmusic.core.ui.skin.rememberSkinSettingsController
import com.lin0721.linmusic.core.ui.skin.resolveSkinPalette
import com.lin0721.linmusic.core.ui.skin.skinExportFileName
import com.lin0721.linmusic.core.ui.skin.skinSwitchChangesTheme
import com.lin0721.linmusic.core.ui.theme.rememberThemeSwitcher
import com.lin0721.linmusic.desktop.platform.chooseFile
import com.lin0721.linmusic.desktop.platform.chooseSaveFile
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DesktopTooltip
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.DialogLabel
import com.lin0721.linmusic.desktop.ui.components.HoverReveal
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.desktop.ui.theme.SystemDarkTheme
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Check
import com.lin0721.linmusic.core.ui.icons.Close

private val SkinCardWidth = 136.dp
private val SkinThumbHeight = 76.dp
private val SkinCardShape = RoundedCornerShape(10.dp)
private val SkinThumbShape = RoundedCornerShape(6.dp)

// 皮肤设置：默认、预设与已安装皮肤卡片 + 导入导出；导入先预览再确认
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SkinSetting(settings: ThemeSettings, repository: SkinRepository) {
    val controller = rememberSkinSettingsController(repository)
    val installed by controller.installed.collectAsState()
    val presets by controller.presets.collectAsState()
    val navigator = LocalDesktopNavigator.current
    var deleteTarget by remember { mutableStateOf<Skin?>(null) }
    val systemDark by SystemDarkTheme.isDark.collectAsState()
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

    LaunchedEffect(repository) { controller.refresh() }
    LaunchedEffect(controller.exportMessage) {
        controller.exportMessage?.let {
            navigator.showMessage(it)
            controller.dismissExportMessage()
        }
    }

    val settingsStrings = S.settings
    val common = S.common
    val desktop = S.desktop
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(settingsStrings.skinTitle, color = DesktopColors.TextPrimary, fontSize = 14.sp)
        Text(settingsStrings.skinSubtitle, color = DesktopColors.TextGray, fontSize = 12.sp)
        FlowRow(
            Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SkinCard(
                name = settingsStrings.skinDefaultName,
                subtitle = settingsStrings.skinDefaultSubtitle,
                skin = null,
                settings = settings,
                isDark = isDark,
                selected = activeSkin == null,
                onClick = { center -> switchTo(null, center) },
                onDelete = null
            )
            visiblePresets.forEach { skin ->
                SkinCard(
                    name = skin.name,
                    subtitle = settingsStrings.skinPresetSubtitle,
                    skin = skin,
                    settings = settings,
                    isDark = isDark,
                    selected = skin.id == activeSkin?.id,
                    onClick = { center -> switchTo(skin, center) },
                    onDelete = null
                )
            }
            visibleInstalled.forEach { skin ->
                SkinCard(
                    name = skin.name,
                    subtitle = skin.author ?: settingsStrings.skinUnknownAuthor,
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
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DialogButton(
                settingsStrings.skinImport,
                onClick = { controller.import { chooseFile(desktop.pickSkinFileTitle, "*.$SKIN_FILE_EXTENSION")?.inputStream() } },
                loading = controller.step == SkinImportStep.Working
            )
            DialogButton(
                settingsStrings.skinExportCurrent,
                onClick = {
                    controller.export(settings, activeSkin) {
                        chooseSaveFile(desktop.exportThemeTitle, skinExportFileName(activeSkin), SKIN_FILE_EXTENSION)?.outputStream()
                    }
                }
            )
        }
    }

    when (val step = controller.step) {
        is SkinImportStep.Preview -> SkinPreviewDialog(
            staged = step.staged,
            conflict = step.conflict,
            settings = settings,
            onCancel = controller::cancelImport,
            onConfirm = { replace -> controller.confirmImport(replace, isDark) }
        )
        is SkinImportStep.Failed -> DesktopDialog(
            title = settingsStrings.skinImportFailedTitle,
            onDismiss = controller::dismissFailure,
            actions = { DialogButton(common.gotIt, onClick = controller::dismissFailure, primary = true) }
        ) {
            Text(step.message, color = DesktopColors.TextGray, fontSize = 13.sp)
        }
        else -> Unit
    }

    deleteTarget?.let { skin ->
        DesktopDialog(
            title = settingsStrings.skinDeleteTitle,
            onDismiss = { deleteTarget = null },
            actions = {
                DialogButton(common.cancel, onClick = { deleteTarget = null })
                DialogButton(common.delete, onClick = {
                    deleteTarget = null
                    controller.delete(skin.id)
                }, danger = true)
            }
        ) {
            val hint = if (skin.id == activeSkin?.id) settingsStrings.skinDeleteActiveHint else ""
            Text(settingsStrings.skinDeleteConfirm(skin.name, hint), color = DesktopColors.TextGray, fontSize = 13.sp)
        }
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
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    var windowCenter by remember { mutableStateOf(Offset.Unspecified) }
    Box {
        Surface(
            onClick = { onClick(windowCenter) },
            shape = SkinCardShape,
            color = DesktopColors.CardSurface,
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) DesktopColors.Accent else DesktopColors.Outline),
            modifier = Modifier.width(SkinCardWidth).hoverable(hoverSource).pointerHoverIcon(PointerIcon.Hand)
                .onGloballyPositioned { windowCenter = it.boundsInWindow().center }
        ) {
            Column(Modifier.padding(8.dp)) {
                Box(Modifier.fillMaxWidth().height(SkinThumbHeight).clip(SkinThumbShape)) {
                    SkinThumb(skin, settings, isDark, Modifier.fillMaxSize())
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(name, color = DesktopColors.TextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subtitle, color = DesktopColors.TextTertiary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (selected) Icon(MelodiaIcons.Check, null, tint = DesktopColors.AccentText, modifier = Modifier.size(16.dp))
                }
            }
        }
        if (onDelete != null) {
            val settingsStrings = S.settings
            HoverReveal(hovered, Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                DesktopTooltip(S.common.delete) {
                    Surface(
                        onClick = onDelete,
                        shape = CircleShape,
                        color = DesktopColors.PopupSurface,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(22.dp).hoverable(hoverSource).pointerHoverIcon(PointerIcon.Hand)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(MelodiaIcons.Close, settingsStrings.skinDeleteDesc, tint = DesktopColors.TextPrimary, modifier = Modifier.size(14.dp))
                        }
                    }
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

@Composable
private fun SkinPreviewDialog(
    staged: StagedSkin,
    conflict: Boolean,
    settings: ThemeSettings,
    onCancel: () -> Unit,
    onConfirm: (replace: Boolean) -> Unit
) {
    val skin = staged.skin
    val settingsStrings = S.settings
    val common = S.common
    DesktopDialog(
        title = settingsStrings.skinImport,
        onDismiss = onCancel,
        width = 440.dp,
        actions = {
            DialogButton(common.cancel, onClick = onCancel)
            if (conflict) {
                DialogButton(settingsStrings.skinSaveAsNew, onClick = { onConfirm(false) })
                DialogButton(settingsStrings.skinReplaceAndApply, onClick = { onConfirm(true) }, primary = true)
            } else {
                DialogButton(settingsStrings.skinImportAndApply, onClick = { onConfirm(false) }, primary = true)
            }
        }
    ) {
        Text(skin.name, color = DesktopColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        val meta = listOfNotNull(skin.author, skin.version?.let { settingsStrings.skinVersion(it) }).joinToString(" · ")
        if (meta.isNotEmpty()) Text(meta, color = DesktopColors.TextGray, fontSize = 12.sp)
        Row(Modifier.padding(top = 12.dp).height(SkinThumbHeight), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SkinMode.entries.filter { it in skin.modes }.forEach { mode ->
                Box(Modifier.weight(1f).fillMaxHeight().clip(SkinThumbShape)) {
                    SkinThumb(skin, settings, mode == SkinMode.DARK, Modifier.fillMaxSize())
                }
            }
        }
        val features = buildList {
            add(
                when {
                    skin.modes.size == 2 -> settingsStrings.skinSupportsBothModes
                    SkinMode.DARK in skin.modes -> settingsStrings.skinDarkOnly
                    else -> settingsStrings.skinLightOnly
                }
            )
            if (skin.background != null) add(settingsStrings.skinIncludesBackdrop)
            if (skin.layouts != null) add(settingsStrings.skinIncludesLayouts)
            coverSummary(skin)?.let(::add)
        }
        Text(
            features.joinToString(S.settings.listSeparator),
            color = DesktopColors.TextGray,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 10.dp)
        )
        if (staged.fixDescriptions.isNotEmpty()) {
            DialogLabel(settingsStrings.skinContrastFixedTitle, Modifier.padding(top = 12.dp))
            ReportLines(staged.fixDescriptions)
        }
        if (staged.warnings.isNotEmpty()) {
            DialogLabel(settingsStrings.skinWarningsTitle, Modifier.padding(top = 12.dp))
            ReportLines(staged.warnings)
        }
        if (conflict) {
            Text(
                settingsStrings.skinConflictMessage,
                color = DesktopColors.TextPrimary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

private const val MAX_REPORT_LINES = 8

@Composable
private fun ReportLines(lines: List<String>) {
    lines.take(MAX_REPORT_LINES).forEach { Text(it, color = DesktopColors.TextGray, fontSize = 12.sp) }
    if (lines.size > MAX_REPORT_LINES) {
        Text(S.settings.skinMoreReportItems(lines.size), color = DesktopColors.TextTertiary, fontSize = 12.sp)
    }
}

// 皮肤锁定模式或指定主色时，提示主题设置里哪些选项暂不生效
@Composable
private fun SkinLockHints(skin: Skin, isDark: Boolean) {
    val hint = S.settings.skinLockAccentHint
    val hints = buildList {
        if (PaletteToken.ACCENT in skin.colors(isDark)) add(hint)
    }
    hints.forEach { Text(it, color = DesktopColors.TextTertiary, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
}
