package com.lin0721.linmusic.feature.newworks.ui

import android.content.Intent
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.NewWorksStrings
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.feature.home.ui.withCoverParam
import com.lin0721.linmusic.feature.newworks.domain.NewWorksRelease
import com.lin0721.linmusic.feature.newworks.domain.localizedTypeLabel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Favorite
import com.lin0721.linmusic.core.ui.icons.FavoriteFilled
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Share

private const val DISABLED_ALPHA = 0.38f

// 新发布卡片的「更多」菜单：添加到音乐库 / 加入播放队列 / 加入歌单 / 下载（暂不可用）/ 分享
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewWorksReleaseOptionsSheet(
    release: NewWorksRelease,
    inLibrary: Boolean,
    onDismiss: () -> Unit,
    onAddToLibrary: () -> Unit,
    onAddToPlayNext: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    val context = LocalContext.current
    val nw = S.explore.newWorks
    ReleaseOptionsSheet(
        title = release.title,
        subtitle = "${release.localizedTypeLabel(nw)} · ${release.artistName}",
        coverUrl = release.coverUrl,
        inLibrary = inLibrary,
        showAddToLibrary = true,
        onDismiss = onDismiss,
        onAddToLibrary = onAddToLibrary,
        onAddToPlayNext = onAddToPlayNext,
        onAddToPlaylist = onAddToPlaylist,
        onShare = { shareRelease(context, release, nw) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReleaseOptionsSheet(
    title: String,
    subtitle: String,
    coverUrl: String,
    inLibrary: Boolean = false,
    showAddToLibrary: Boolean = true,
    onDismiss: () -> Unit,
    onAddToLibrary: () -> Unit = {},
    onAddToPlayNext: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit
) {
    val nw = S.explore.newWorks
    val common = S.common
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .padding(bottom = MelodiaSpacing.md)
                // 无垂直滚动容器，全展开时消费向上拖拽，保留下滑关闭
                .pointerInput(sheetState) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var interceptUpward = false
                        val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                            if (over < 0f && sheetState.targetValue == SheetValue.Expanded) {
                                interceptUpward = true
                                change.consume()
                            }
                        }
                        if (drag != null && interceptUpward) {
                            verticalDrag(drag.id) { it.consume() }
                        }
                    }
                }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubcomposeAsyncImage(
                    model = coverUrl.withCoverParam("150y150"),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    loading = { CoverPlaceholder() },
                    error = { CoverPlaceholder() },
                    modifier = Modifier.size(54.dp).clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.width(MelodiaSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                color = MelodiaColors.Divider,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = MelodiaSpacing.sm)
            )

            if (showAddToLibrary) {
                OptionRow(
                    if (inLibrary) MelodiaIcons.FavoriteFilled else MelodiaIcons.Favorite,
                    if (inLibrary) nw.removeFromLibrary else nw.addToLibrary
                ) {
                    onDismiss()
                    onAddToLibrary()
                }
            }
            OptionRow(MelodiaIcons.Queue, nw.addToQueue) {
                onDismiss()
                onAddToPlayNext()
            }
            OptionRow(MelodiaIcons.PlaylistAdd, nw.addToPlaylist) {
                onDismiss()
                onAddToPlaylist()
            }
            OptionRow(MelodiaIcons.Download, common.download, enabled = false) {}
            OptionRow(MelodiaIcons.Share, nw.shareAction) {
                onDismiss()
                onShare()
            }
        }
    }
}

@Composable
private fun OptionRow(icon: ImageVector, title: String, enabled: Boolean = true, onClick: () -> Unit) {
    val alpha = if (enabled) 1f else DISABLED_ALPHA
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha))
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
            fontSize = 16.sp
        )
    }
}

private fun shareRelease(context: android.content.Context, release: NewWorksRelease, nw: NewWorksStrings) {
    val path = if (release.isAlbum) "album" else "song"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "${release.title} https://music.163.com/$path?id=${release.id}")
    }
    context.startActivity(Intent.createChooser(intent, nw.shareTitle(release.localizedTypeLabel(nw))))
}
