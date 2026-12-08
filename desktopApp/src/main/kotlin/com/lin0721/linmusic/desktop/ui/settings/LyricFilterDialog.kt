package com.lin0721.linmusic.desktop.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.SettingsLyricsStrings
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.player.domain.LyricFilterRules
import com.lin0721.linmusic.core.player.domain.isValidLyricFilterRegex
import com.lin0721.linmusic.desktop.platform.chooseFile
import com.lin0721.linmusic.desktop.platform.chooseSaveFile
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.DialogTextField
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Close

private const val TAG = "LyricFilterDialog"
private const val EXPORT_FILE_NAME = "melodia-lyric-filter.json"

private enum class RuleTab {
    Keywords,
    Regexes;

    fun localizedLabel(lyrics: SettingsLyricsStrings): String = when (this) {
        Keywords -> lyrics.tabKeywords
        Regexes -> lyrics.tabRegex
    }
}

// 编辑歌词过滤规则：本地草稿，保存时才写入设置
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LyricFilterDialog(
    rules: LyricFilterRules,
    onSave: (LyricFilterRules) -> Unit,
    onDismiss: () -> Unit
) {
    val lyricsStrings = S.settingsDetail.lyrics
    val desktopStrings = S.desktop
    val commonStrings = S.common
    val navigator = LocalDesktopNavigator.current
    val scope = rememberCoroutineScope()
    var keywords by remember { mutableStateOf(rules.keywords) }
    var regexes by remember { mutableStateOf(rules.regexes) }
    var tab by remember { mutableStateOf(RuleTab.Keywords) }
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val current = if (tab == RuleTab.Keywords) keywords else regexes
    val query = input.trim()
    val shown = if (query.isEmpty()) current else current.filter { it.contains(query, ignoreCase = true) }

    fun add() {
        val value = input.trim()
        if (value.isEmpty()) return
        when (tab) {
            RuleTab.Keywords -> if (value !in keywords) keywords = keywords + value
            RuleTab.Regexes -> {
                if (!isValidLyricFilterRegex(value)) {
                    error = AppI18n.current.settingsDetail.lyrics.invalidRegexError
                    return
                }
                if (value !in regexes) regexes = regexes + value
            }
        }
        input = ""
        error = null
    }

    fun remove(value: String) {
        when (tab) {
            RuleTab.Keywords -> keywords = keywords - value
            RuleTab.Regexes -> regexes = regexes - value
        }
    }

    fun importRules() {
        scope.launch {
            val cur = AppI18n.current
            val curLyrics = cur.settingsDetail.lyrics
            val file = chooseFile(cur.desktop.importLyricFilterTitle, "*.json") ?: return@launch
            val imported = try {
                withContext(Dispatchers.IO) { LyricFilterRules.decodeOrNull(file.readText()) }
            } catch (e: Exception) {
                AppLogger.w(TAG, "读取规则文件失败: ${e.message}")
                null
            }
            if (imported == null) {
                navigator.showMessage(curLyrics.importFailedToast)
                return@launch
            }
            val valid = imported.withoutInvalidRegexes()
            keywords = valid.keywords
            regexes = valid.regexes
            val skipped = imported.regexes.size - valid.regexes.size
            navigator.showMessage(
                if (skipped > 0) curLyrics.importedWithSkippedToast(skipped) else curLyrics.importedToast
            )
        }
    }

    fun exportRules() {
        scope.launch {
            val cur = AppI18n.current
            val file = chooseSaveFile(cur.desktop.exportLyricFilterTitle, EXPORT_FILE_NAME, "json") ?: return@launch
            val ok = try {
                withContext(Dispatchers.IO) { file.writeText(LyricFilterRules.encode(LyricFilterRules(keywords, regexes))) }
                true
            } catch (e: Exception) {
                AppLogger.w(TAG, "导出规则失败: ${e.message}")
                false
            }
            navigator.showMessage(
                if (ok) cur.desktop.exportedToFileToast(file.name) else cur.settingsDetail.lyrics.exportFailedToast
            )
        }
    }

    DesktopDialog(
        title = lyricsStrings.rulesSheetTitle,
        onDismiss = onDismiss,
        width = 560.dp,
        actions = {
            DialogButton(lyricsStrings.importButton, onClick = ::importRules)
            DialogButton(lyricsStrings.exportButton, onClick = ::exportRules)
            DialogButton(commonStrings.resetToDefault, onClick = {
                keywords = LyricFilterRules.DEFAULT.keywords
                regexes = LyricFilterRules.DEFAULT.regexes
                input = ""
                error = null
            })
            Spacer(Modifier.weight(1f))
            DialogButton(commonStrings.cancel, onClick = onDismiss)
            DialogButton(commonStrings.save, primary = true, onClick = {
                onSave(LyricFilterRules(keywords, regexes))
                onDismiss()
            })
        }
    ) {
        Text(
            lyricsStrings.rulesSheetHint,
            color = DesktopColors.TextGray,
            fontSize = 12.sp
        )
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RuleTab.entries.forEach { entry ->
                val count = if (entry == RuleTab.Keywords) keywords.size else regexes.size
                FilterChip(
                    selected = tab == entry,
                    onClick = {
                        tab = entry
                        input = ""
                        error = null
                    },
                    label = { Text(lyricsStrings.tabCountChip(entry.localizedLabel(lyricsStrings), count), fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = DesktopColors.Surface,
                        labelColor = DesktopColors.TextGray,
                        selectedContainerColor = DesktopColors.TextPrimary,
                        selectedLabelColor = DesktopColors.WindowBackground
                    ),
                    border = null
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            DialogTextField(
                value = input,
                onValueChange = {
                    input = it
                    error = null
                },
                modifier = Modifier.weight(1f),
                placeholder = if (tab == RuleTab.Keywords) lyricsStrings.keywordInputPlaceholder else lyricsStrings.regexInputPlaceholder,
                onEnter = ::add
            )
            Spacer(Modifier.size(8.dp))
            DialogButton(lyricsStrings.addRuleButton, onClick = ::add, enabled = input.isNotBlank())
        }
        error?.let { Text(it, color = DesktopColors.Accent, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
        Box(Modifier.fillMaxWidth().heightIn(max = 320.dp).padding(top = 10.dp).verticalScroll(rememberScrollState())) {
            if (shown.isEmpty()) {
                Text(
                    if (current.isEmpty()) lyricsStrings.rulesEmpty else lyricsStrings.rulesNoMatch,
                    color = DesktopColors.TextGray,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    shown.forEach { value ->
                        InputChip(
                            selected = false,
                            onClick = { remove(value) },
                            label = { Text(value, fontSize = 12.sp) },
                            trailingIcon = {
                                Icon(MelodiaIcons.Close, lyricsStrings.removeRuleDesc, tint = DesktopColors.TextGray, modifier = Modifier.size(14.dp))
                            },
                            colors = InputChipDefaults.inputChipColors(
                                containerColor = DesktopColors.Surface,
                                labelColor = DesktopColors.TextPrimary
                            ),
                            border = null,
                            modifier = Modifier.height(28.dp).pointerHoverIcon(PointerIcon.Hand)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            DialogButton(desktopStrings.lyricFilterClearCurrentList, danger = true, enabled = current.isNotEmpty(), onClick = {
                when (tab) {
                    RuleTab.Keywords -> keywords = emptyList()
                    RuleTab.Regexes -> regexes = emptyList()
                }
            })
        }
    }
}
