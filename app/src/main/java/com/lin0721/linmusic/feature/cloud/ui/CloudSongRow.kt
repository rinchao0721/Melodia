package com.lin0721.linmusic.feature.cloud.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import com.lin0721.linmusic.core.ui.theme.contentColorOn
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.cloud.domain.CloudSong
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.MoreVert

private val CoverSize = 56.dp
private const val SELECTION_ANIMATION_MS = 250

@Composable
fun CloudSongRow(
    song: CloudSong,
    onClick: () -> Unit,
    onOptionsClick: () -> Unit,
    selectionChecked: Boolean? = null,
    onLongClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(MelodiaPress.Row, onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        var lastChecked by remember { mutableStateOf(false) }
        if (selectionChecked != null) lastChecked = selectionChecked
        AnimatedVisibility(
            visible = selectionChecked != null,
            enter = expandHorizontally(uiTween(SELECTION_ANIMATION_MS)) + fadeIn(uiTween(SELECTION_ANIMATION_MS)),
            exit = shrinkHorizontally(uiTween(SELECTION_ANIMATION_MS)) + fadeOut(uiTween(SELECTION_ANIMATION_MS))
        ) {
            Checkbox(
                checked = lastChecked,
                onCheckedChange = null,
                modifier = Modifier.padding(end = MelodiaSpacing.md)
            )
        }
        Box(modifier = Modifier.size(CoverSize)) {
            SubcomposeAsyncImage(
                model = song.coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                loading = { CoverPlaceholder() },
                error = { CoverPlaceholder() },
                modifier = Modifier
                    .size(CoverSize)
                    .clip(RoundedCornerShape(RadiusCompact))
            )
            if (song.isUnmatched) {
                Text(
                    text = S.cloud.unrecognizedBadge,
                    color = contentColorOn(MelodiaColors.Vip),
                    fontSize = 9.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(MelodiaColors.Vip, RoundedCornerShape(bottomStart = RadiusCompact, topEnd = 6.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }

        Column(modifier = Modifier.padding(start = MelodiaSpacing.sm).weight(1f)) {
            Text(
                text = song.name,
                color = MelodiaColors.TextPrimary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${song.artist} · ${song.fileSizeText}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        if (selectionChecked == null) {
            MelodiaIconButton(onClick = onOptionsClick) {
                Icon(
                    imageVector = MelodiaIcons.MoreVert,
                    contentDescription = S.cloud.moreActionsDesc,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
