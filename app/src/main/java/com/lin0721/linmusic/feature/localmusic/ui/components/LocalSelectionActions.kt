package com.lin0721.linmusic.feature.localmusic.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.feature.localmusic.domain.LocalTrack
import com.lin0721.linmusic.feature.localmusic.ui.LocalMusicUiState
import com.lin0721.linmusic.feature.localmusic.ui.LocalMusicViewModel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Checklist
import com.lin0721.linmusic.core.ui.icons.Close
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd

// 本地音乐详情页（专辑、歌手、文件夹）顶部的多选入口与多选态操作，与"全部歌曲"页的图标行为一致：
// 未多选时只有"多选"；多选后已选歌曲可加入本地歌单，删除/退出共用最后一个按钮
@Composable
fun RowScope.LocalSelectionActions(
    state: LocalMusicUiState.Success,
    tracks: List<LocalTrack>,
    viewModel: LocalMusicViewModel,
    onRequestDelete: () -> Unit
) {
    val strings = S.localMusic
    if (!state.isSelectionMode) {
        MelodiaIconButton(onClick = { viewModel.toggleSelectionMode() }) {
            Icon(MelodiaIcons.Checklist, contentDescription = strings.multiSelectDesc, tint = MelodiaColors.TextPrimary)
        }
        return
    }
    if (state.selectedUris.isNotEmpty()) {
        MelodiaIconButton(onClick = {
            viewModel.openPlaylistPicker(tracks.filter { it.uri.toString() in state.selectedUris })
        }) {
            Icon(MelodiaIcons.PlaylistAdd, contentDescription = strings.optionAddToLocalPlaylist, tint = MelodiaColors.TextPrimary)
        }
    }
    MelodiaIconButton(onClick = {
        if (state.selectedUris.isEmpty()) viewModel.exitSelectionMode() else onRequestDelete()
    }) {
        if (state.selectedUris.isEmpty()) {
            Icon(MelodiaIcons.Close, contentDescription = strings.exitMultiSelectDesc, tint = MelodiaColors.TextPrimary)
        } else {
            Icon(MelodiaIcons.Delete, contentDescription = strings.deleteSelectedDesc, tint = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun LocalBatchDeleteDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val strings = S.localMusic
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        title = { Text(strings.batchProcessDialogTitle, fontWeight = FontWeight.Bold) },
        text = { Text(strings.batchProcessDialogMessage(count)) },
        confirmButton = {
            MelodiaTextButton(onClick = onConfirm) { Text(S.common.confirm, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = {
            MelodiaTextButton(onClick = onDismiss) { Text(S.common.cancel, color = MaterialTheme.colorScheme.onSurface) }
        }
    )
}
