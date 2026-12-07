package com.lin0721.linmusic.feature.localmusic.ui.settings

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.components.SecondaryScreenScaffold
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.feature.localmusic.domain.AuthorizedFolder
import com.lin0721.linmusic.feature.player.ui.LyricCapsuleSlider
import com.lin0721.linmusic.feature.settings.ui.SettingsGroupCard
import com.lin0721.linmusic.feature.settings.ui.SettingsRow
import com.lin0721.linmusic.feature.settings.ui.SettingsSwitchRow
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Close

private const val MAX_MIN_DURATION_SEC = 180
private const val MIN_DURATION_STEP_SEC = 10

private val DividerColor: Color @Composable @ReadOnlyComposable get() = MelodiaColors.Divider

@Composable
fun LocalMusicSettingsScreen(
    onBack: () -> Unit,
    viewModel: LocalMusicSettingsViewModel = koinViewModel()
) {
    SecondaryScreenScaffold(title = S.localMusic.scanSettingsTitle, onBack = onBack) {
        LocalMusicSettingsContent(
            contentPadding = PaddingValues(
                start = MelodiaSpacing.md,
                end = MelodiaSpacing.md,
                top = MelodiaSpacing.sm,
                bottom = LocalBottomOverlayInset.current + MelodiaSpacing.md
            ),
            viewModel = viewModel
        )
    }
}

// 扫描设置内容，独立页与设置页「扫描设置」分类共用
@Composable
fun LocalMusicSettingsContent(
    contentPadding: PaddingValues,
    viewModel: LocalMusicSettingsViewModel = koinViewModel()
) {
    val strings = S.localMusic
    val minDurationSec by viewModel.minDurationSec.collectAsStateWithLifecycle()
    val hiddenCount by viewModel.hiddenCount.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val authorizedFolders by viewModel.authorizedFolders.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()
    var removeTarget by remember { mutableStateOf<AuthorizedFolder?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collect { ToastManager.showToast(it) }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri != null) viewModel.addAuthorizedFolder(treeUri)
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.lg),
        contentPadding = contentPadding
    ) {
        item(key = "filter") {
            SettingsGroupCard(strings.filterGroupTitle) {
                Column(modifier = Modifier.padding(vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.ignoreShortAudioTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                            Text(
                                text = if (hiddenCount > 0) strings.hiddenTracksSubtitle(hiddenCount) else strings.ignoreShortAudioSubtitleDefault,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = if (minDurationSec == 0) strings.noFilterLabel else strings.secondsLabel(minDurationSec),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LyricCapsuleSlider(
                        value = minDurationSec,
                        onValueChange = { raw ->
                            val stepped = (raw.toFloat() / MIN_DURATION_STEP_SEC).roundToInt() * MIN_DURATION_STEP_SEC
                            if (stepped != minDurationSec) viewModel.setMinDurationSec(stepped)
                        },
                        valueRange = 0f..MAX_MIN_DURATION_SEC.toFloat(),
                        startLabel = "0",
                        endLabel = strings.threeMinutesLabel
                    )
                }
            }
        }

        item(key = "folders") {
            SettingsGroupCard(strings.scanFoldersGroupTitle) {
                if (folders.isEmpty()) {
                    Text(
                        text = strings.noScannedAudioFolders,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 14.dp)
                    )
                }
                folders.forEachIndexed { index, folder ->
                    if (index > 0) HorizontalDivider(color = DividerColor)
                    SettingsSwitchRow(
                        title = folder.name,
                        subtitle = strings.folderTrackCountPath(folder.trackCount, folder.path),
                        checked = !folder.excluded,
                        onCheckedChange = { viewModel.setFolderIncluded(folder, it) }
                    )
                }
            }
        }

        item(key = "authorized") {
            SettingsGroupCard(strings.authorizedFoldersGroupTitle) {
                authorizedFolders.forEach { folder ->
                    AuthorizedFolderRow(folder = folder, onRemove = { removeTarget = folder })
                    HorizontalDivider(color = DividerColor)
                }
                if (isImporting) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(MelodiaSpacing.sm))
                        Text(strings.importingLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                } else {
                    SettingsRow(
                        title = strings.addFolderTitle,
                        subtitle = strings.addFolderSubtitle,
                        onClick = { folderPicker.launch(null) }
                    )
                }
            }
        }
    }

    removeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            title = { Text(strings.removeAuthorizedFolderTitle, fontWeight = FontWeight.Bold) },
            text = {
                Text(strings.removeAuthorizedFolderMessage(target.importedCount))
            },
            confirmButton = {
                MelodiaTextButton(onClick = {
                    viewModel.removeAuthorizedFolder(target)
                    removeTarget = null
                }) {
                    Text(strings.removeAction, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                MelodiaTextButton(onClick = { removeTarget = null }) { Text(S.common.cancel, color = MaterialTheme.colorScheme.onSurface) }
            }
        )
    }
}

@Composable
private fun AuthorizedFolderRow(folder: AuthorizedFolder, onRemove: () -> Unit) {
    val strings = S.localMusic
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = MelodiaSpacing.sm)) {
            Text(
                text = folder.name,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = strings.importedTrackCount(folder.importedCount),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
        MelodiaIconButton(onClick = onRemove) {
            Icon(
                MelodiaIcons.Close,
                contentDescription = strings.removeFolderDesc(folder.name),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
