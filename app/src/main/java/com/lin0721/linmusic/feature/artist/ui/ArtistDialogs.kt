package com.lin0721.linmusic.feature.artist.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.model.ArtistDetailInfo
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.CheckCircle
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.core.ui.icons.Warning

// ────────────────────────────────────────────────────────────────────────────
// 艺人简介 Dialog
// ────────────────────────────────────────────────────────────────────────────
@Composable
fun ArtistBioDialog(
    artist: ArtistDetailInfo,
    onDismiss: () -> Unit
) {
    val a = S.artist
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = a.aboutArtistTitle(artist.name), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
        text = {
            Box(modifier = Modifier.heightIn(max = 300.dp)) {
                LazyColumn {
                    item {
                        Text(
                            text = artist.briefDesc.trim(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            MelodiaTextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(S.common.close, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium
    )
}

// ────────────────────────────────────────────────────────────────────────────
// "歌手操作" 更多菜单弹层（屏蔽/取消屏蔽歌手）
// ────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistMoreMenuSheet(
    isBlocked: Boolean,
    onBlockClick: () -> Unit,
    onShareClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val a = S.artist
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MelodiaSpacing.lg, vertical = MelodiaSpacing.md)
        ) {
            Text(
                text = a.artistOptionsTitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(bottom = MelodiaSpacing.md)
            )

            if (onShareClick != null) {
                ArtistMenuRow(
                    icon = MelodiaIcons.Share,
                    iconDescription = S.playlist.shareTitle(S.common.linkTypeArtist),
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    title = S.playlist.shareTitle(S.common.linkTypeArtist),
                    subtitle = null
                ) {
                    onDismiss()
                    onShareClick()
                }
            }
            ArtistMenuRow(
                icon = if (isBlocked) MelodiaIcons.CheckCircle else MelodiaIcons.Warning,
                iconDescription = if (isBlocked) a.unblockDesc else a.blockDesc,
                iconTint = if (isBlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                title = if (isBlocked) a.unblockAllSongs else a.blockAllSongs,
                subtitle = if (isBlocked) a.unblockHint else a.blockHint
            ) {
                onDismiss()
                onBlockClick()
            }
        }
    }
}

@Composable
private fun ArtistMenuRow(
    icon: ImageVector,
    iconDescription: String,
    iconTint: Color,
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = MelodiaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = iconDescription,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(MelodiaSpacing.md))
        Column {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }
    }
}
