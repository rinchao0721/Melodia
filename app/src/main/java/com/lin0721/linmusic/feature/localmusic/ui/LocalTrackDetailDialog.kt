package com.lin0721.linmusic.feature.localmusic.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.feature.localmusic.domain.LocalTrack
import com.lin0721.linmusic.feature.localmusic.domain.LocalTrackSource
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.feature.cloud.domain.formatFileSize

private fun formatTrackDuration(durationMs: Long): String {
    if (durationMs <= 0) return "--:--"
    val totalSeconds = durationMs / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

@Composable
fun LocalTrackDetailDialog(track: LocalTrack, onDismiss: () -> Unit) {
    val strings = S.localMusic
    val extension = track.path?.substringAfterLast('.', "")?.uppercase()?.takeIf { it.isNotBlank() }
        ?: track.uri.toString().substringAfterLast('.', "").uppercase().takeIf { it.isNotBlank() }
        ?: strings.unknownValue
    val sourceLabel = if (track.source == LocalTrackSource.MELODIA_DOWNLOAD || track.source == LocalTrackSource.DOWNLOAD) {
        strings.sourceMelodiaDownload
    } else {
        strings.sourceDeviceLocalFile
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        title = { Text(track.title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)) {
                DetailRow(strings.detailArtistLabel, strings.displayArtist(track.artist))
                DetailRow(strings.detailAlbumLabel, strings.displayAlbum(track.album))
                DetailRow(strings.detailFormatLabel, extension)
                DetailRow(strings.detailDurationLabel, formatTrackDuration(track.durationMs))
                DetailRow(strings.detailSizeLabel, formatFileSize(track.sizeBytes))
                DetailRow(strings.detailSourceLabel, sourceLabel)
                if (track.path != null) {
                    DetailRow(strings.detailPathLabel, track.path)
                }
            }
        },
        confirmButton = {
            MelodiaTextButton(onClick = onDismiss) { Text(S.common.close, color = MaterialTheme.colorScheme.onSurface) }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
        Text(
            text = value,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(start = MelodiaSpacing.md)
        )
    }
}
