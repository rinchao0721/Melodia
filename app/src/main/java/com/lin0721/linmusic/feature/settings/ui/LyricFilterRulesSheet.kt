package com.lin0721.linmusic.feature.settings.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.SettingsLyricsStrings
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.player.domain.LyricFilterRules
import com.lin0721.linmusic.core.player.domain.isValidLyricFilterRegex
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Close

private const val TAG = "LyricFilterRulesSheet"
private const val EXPORT_FILE_NAME = "melodia-lyric-filter.json"

private enum class RuleTab {
    Keywords,
    Regexes;

    fun label(s: SettingsLyricsStrings): String = if (this == Keywords) s.tabKeywords else s.tabRegex
}

// 编辑歌词过滤规则：本地草稿，保存时才写入设置
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LyricFilterRulesSheet(
    rules: LyricFilterRules,
    onSave: (LyricFilterRules) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lyricsStrings = S.settingsDetail.lyrics
    val common = S.common
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                    error = lyricsStrings.invalidRegexError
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

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val strings = AppI18n.current.settingsDetail.lyrics
            val imported = try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
                }?.let(LyricFilterRules::decodeOrNull)
            } catch (e: Exception) {
                AppLogger.w(TAG, "读取规则文件失败: ${e.message}")
                null
            }
            if (imported == null) {
                ToastManager.showToast(strings.importFailedToast)
                return@launch
            }
            val valid = imported.withoutInvalidRegexes()
            keywords = valid.keywords
            regexes = valid.regexes
            val skipped = imported.regexes.size - valid.regexes.size
            ToastManager.showToast(
                if (skipped > 0) strings.importedWithSkippedToast(skipped) else strings.importedToast
            )
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val content = LyricFilterRules.encode(LyricFilterRules(keywords, regexes))
        scope.launch {
            val ok = try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(content.toByteArray()) } != null
                }
            } catch (e: Exception) {
                AppLogger.w(TAG, "导出规则失败: ${e.message}")
                false
            }
            val strings = AppI18n.current.settingsDetail.lyrics
            ToastManager.showToast(if (ok) strings.exportedToast else strings.exportFailedToast)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MelodiaSpacing.lg)
                .padding(bottom = MelodiaSpacing.lg)
        ) {
            Text(
                text = lyricsStrings.rulesSheetTitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = lyricsStrings.rulesSheetHint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier.padding(top = MelodiaSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RuleTab.entries.forEach { entry ->
                    val count = if (entry == RuleTab.Keywords) keywords.size else regexes.size
                    FilterChip(
                        selected = tab == entry,
                        onClick = {
                            tab = entry
                            input = ""
                            error = null
                        },
                        label = { Text(lyricsStrings.tabCountChip(entry.label(lyricsStrings), count)) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        error = null
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = {
                        Text(
                            if (tab == RuleTab.Keywords) lyricsStrings.keywordInputPlaceholder
                            else lyricsStrings.regexInputPlaceholder
                        )
                    },
                    isError = error != null,
                    supportingText = error?.let { message -> { Text(message) } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() })
                )
                Spacer(Modifier.width(8.dp))
                MelodiaButton(onClick = ::add, enabled = input.isNotBlank()) { Text(lyricsStrings.addRuleButton) }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .padding(top = MelodiaSpacing.sm)
                    .verticalScroll(rememberScrollState())
            ) {
                if (shown.isEmpty()) {
                    Text(
                        text = if (current.isEmpty()) lyricsStrings.rulesEmpty else lyricsStrings.rulesNoMatch,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        shown.forEach { value ->
                            InputChip(
                                selected = false,
                                onClick = { remove(value) },
                                label = { Text(value) },
                                trailingIcon = {
                                    Icon(MelodiaIcons.Close, lyricsStrings.removeRuleDesc, modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = MelodiaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MelodiaTextButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }) {
                    Text(lyricsStrings.importButton)
                }
                MelodiaTextButton(onClick = { exportLauncher.launch(EXPORT_FILE_NAME) }) { Text(lyricsStrings.exportButton) }
                MelodiaTextButton(onClick = {
                    keywords = LyricFilterRules.DEFAULT.keywords
                    regexes = LyricFilterRules.DEFAULT.regexes
                    input = ""
                    error = null
                }) { Text(common.resetToDefault) }
                Spacer(Modifier.weight(1f))
                MelodiaTextButton(
                    onClick = {
                        when (tab) {
                            RuleTab.Keywords -> keywords = emptyList()
                            RuleTab.Regexes -> regexes = emptyList()
                        }
                    },
                    enabled = current.isNotEmpty()
                ) {
                    Text(
                        lyricsStrings.clearAllButton,
                        color = if (current.isNotEmpty()) MelodiaColors.AccentText else MelodiaColors.TextDisabled
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = MelodiaSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)
            ) {
                MelodiaTextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(common.cancel) }
                MelodiaButton(
                    onClick = {
                        onSave(LyricFilterRules(keywords, regexes))
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(common.save) }
            }
        }
    }
}
