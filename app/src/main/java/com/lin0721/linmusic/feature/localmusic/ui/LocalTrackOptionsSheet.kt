package com.lin0721.linmusic.feature.localmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.feature.localmusic.domain.LocalTrack
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import kotlinx.coroutines.launch
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.AddToQueue
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Edit
import com.lin0721.linmusic.core.ui.icons.Favorite
import com.lin0721.linmusic.core.ui.icons.FavoriteFilled
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.PlaylistRemove
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.core.ui.icons.Info

// 本地曲目操作面板
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalTrackOptionsSheet(
    track: LocalTrack,
    coverUrl: String?,
    onDismiss: () -> Unit,
    onPlayClick: () -> Unit,
    onPlayNextClick: () -> Unit,
    onShareClick: () -> Unit,
    onEditTagsClick: () -> Unit,
    onDetailClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    isLiked: Boolean = false,
    onToggleLikeClick: (() -> Unit)? = null,
    onRemoveFromPlaylistClick: (() -> Unit)? = null
) {
    val strings = S.localMusic
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    fun runThenHide(action: () -> Unit) {
        scope.launch {
            sheetState.hide()
            action()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MelodiaColors.Background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = MelodiaSpacing.md)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubcomposeAsyncImage(
                    model = coverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    loading = { CoverPlaceholder() },
                    error = { CoverPlaceholder() },
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(RadiusCompact))
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = MelodiaColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.displayArtist(track.artist),
                        color = MelodiaColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            HorizontalDivider(
                color = MelodiaColors.Divider,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = MelodiaSpacing.sm)
            )

            SheetOptionRow(icon = MelodiaIcons.Play, label = strings.play) {
                runThenHide(onPlayClick)
            }
            SheetOptionRow(icon = MelodiaIcons.AddToQueue, label = strings.optionPlayNext) {
                runThenHide(onPlayNextClick)
            }
            if (onToggleLikeClick != null) {
                SheetOptionRow(
                    icon = if (isLiked) MelodiaIcons.FavoriteFilled else MelodiaIcons.Favorite,
                    label = if (isLiked) strings.optionUnlike else strings.optionLike,
                    tint = if (isLiked) MaterialTheme.colorScheme.primary else MelodiaColors.TextPrimary.copy(alpha = 0.7f)
                ) {
                    runThenHide(onToggleLikeClick)
                }
            }
            SheetOptionRow(icon = MelodiaIcons.PlaylistAdd, label = strings.optionAddToLocalPlaylist) {
                runThenHide(onAddToPlaylistClick)
            }
            if (onRemoveFromPlaylistClick != null) {
                SheetOptionRow(icon = MelodiaIcons.PlaylistRemove, label = strings.optionRemoveFromPlaylist) {
                    runThenHide(onRemoveFromPlaylistClick)
                }
            }
            SheetOptionRow(icon = MelodiaIcons.Share, label = strings.optionShareFile) {
                runThenHide(onShareClick)
            }
            SheetOptionRow(icon = MelodiaIcons.Edit, label = strings.optionEditTags) {
                runThenHide(onEditTagsClick)
            }
            SheetOptionRow(icon = MelodiaIcons.Info, label = strings.optionViewDetails) {
                runThenHide(onDetailClick)
            }
            SheetOptionRow(icon = MelodiaIcons.Delete, label = strings.optionDelete, tint = MelodiaColors.Accent) {
                runThenHide(onDeleteClick)
            }
        }
    }
}

@Composable
private fun SheetOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MelodiaColors.TextPrimary.copy(alpha = 0.7f),
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Text(
            text = label,
            color = if (tint == MelodiaColors.AccentText) MelodiaColors.AccentText else MelodiaColors.TextPrimary,
            fontSize = 15.sp,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}
