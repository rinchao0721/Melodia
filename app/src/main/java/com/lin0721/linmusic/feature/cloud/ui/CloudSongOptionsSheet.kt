package com.lin0721.linmusic.feature.cloud.ui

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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import com.lin0721.linmusic.feature.cloud.domain.CloudSong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.ui.icons.Favorite
import com.lin0721.linmusic.core.ui.icons.FavoriteFilled
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Refresh

// 云盘歌曲的「更多操作」面板
@Composable
fun CloudSongOptionsSheet(
    song: CloudSong,
    isLiked: Boolean,
    onDismiss: () -> Unit,
    onToggleLikeClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onMatchClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    CloudSongOptionsSheet(
        title = song.name,
        artist = song.artist,
        coverUrl = song.coverUrl,
        isLiked = isLiked,
        onDismiss = onDismiss,
        onToggleLikeClick = onToggleLikeClick,
        onAddToPlaylistClick = onAddToPlaylistClick,
        onMatchClick = onMatchClick,
        onDeleteClick = onDeleteClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudSongOptionsSheet(
    title: String,
    artist: String,
    coverUrl: String?,
    isLiked: Boolean,
    onDismiss: () -> Unit,
    onAddToPlayNextClick: (() -> Unit)? = null,
    onToggleLikeClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onDownloadClick: (() -> Unit)? = null,
    onMatchClick: (() -> Unit)? = null,
    onDeleteClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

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
                        text = title,
                        color = MelodiaColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist,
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

            if (onAddToPlayNextClick != null) {
                CloudSheetOptionRow(
                    icon = MelodiaIcons.Queue,
                    text = "下一首播放",
                    sheetState = sheetState,
                    scope = scope,
                    onClick = onAddToPlayNextClick
                )
            }

            CloudSheetOptionRow(
                icon = if (isLiked) MelodiaIcons.FavoriteFilled else MelodiaIcons.Favorite,
                text = if (isLiked) "取消喜欢" else "喜欢",
                iconTint = if (isLiked) MaterialTheme.colorScheme.primary else MelodiaColors.TextPrimary.copy(alpha = 0.7f),
                sheetState = sheetState,
                scope = scope,
                onClick = onToggleLikeClick
            )

            CloudSheetOptionRow(
                icon = MelodiaIcons.PlaylistAdd,
                text = "添加到歌单",
                sheetState = sheetState,
                scope = scope,
                onClick = onAddToPlaylistClick
            )

            if (onDownloadClick != null) {
                CloudSheetOptionRow(
                    icon = MelodiaIcons.Download,
                    text = "下载",
                    sheetState = sheetState,
                    scope = scope,
                    onClick = onDownloadClick
                )
            }

            if (onMatchClick != null) {
                CloudSheetOptionRow(
                    icon = MelodiaIcons.Refresh,
                    text = "重新匹配",
                    sheetState = sheetState,
                    scope = scope,
                    onClick = onMatchClick
                )
            }

            CloudSheetOptionRow(
                icon = MelodiaIcons.Delete,
                text = "删除",
                iconTint = MelodiaColors.Accent,
                textColor = MelodiaColors.AccentText,
                sheetState = sheetState,
                scope = scope,
                onClick = onDeleteClick
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CloudSheetOptionRow(
    icon: ImageVector,
    text: String,
    iconTint: Color = MelodiaColors.TextPrimary.copy(alpha = 0.7f),
    textColor: Color = MelodiaColors.TextPrimary,
    sheetState: androidx.compose.material3.SheetState,
    scope: CoroutineScope,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                scope.launch {
                    sheetState.hide()
                    onClick()
                }
            }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = iconTint)
        Text(
            text = text,
            color = textColor,
            fontSize = 15.sp,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}
