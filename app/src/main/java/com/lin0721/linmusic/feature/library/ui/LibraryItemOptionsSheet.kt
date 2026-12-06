package com.lin0721.linmusic.feature.library.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.toSizedCoverUrl
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.FavoriteFilled
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.ui.icons.PushPin
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.core.ui.icons.Sort

// 菜单单项数据模型
private data class LibraryOptionsMenuItem(
    val icon: ImageVector,
    val title: String,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit
)

// 音乐库条目快速编辑底部弹层
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryItemOptionsSheet(
    item: LibraryItem,
    onDismiss: () -> Unit,
    onTogglePin: (String) -> Unit,
    onEditOrder: () -> Unit,
    onShare: (LibraryItem) -> Unit,
    onDownload: (LibraryItem) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onUnsubscribePlaylist: (Long) -> Unit,
    onUnsubscribeAlbum: (Long) -> Unit,
    onUnsubscribeArtist: (Long) -> Unit,
    onDeleteItem: ((LibraryItem) -> Unit)? = null,
    onUnsubscribeItem: ((LibraryItem) -> Unit)? = null
) {
    val lib = S.library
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
        ) {
            // 1. 顶部条目头部（封面 + 标题 + 副标题）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.isLikedSongs) {
                    LibrarySpecialCover(SpecialCoverKind.Liked, Modifier.size(54.dp))
                } else {
                    val shape = if (item.type == LibraryItemType.ARTIST) CircleShape else RoundedCornerShape(RadiusCompact)
                    SubcomposeAsyncImage(
                        model = item.coverUrl.toSizedCoverUrl("150y150"),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        loading = { CoverPlaceholder() },
                        error = { CoverPlaceholder() },
                        modifier = Modifier
                            .size(54.dp)
                            .clip(shape)
                    )
                }

                Spacer(modifier = Modifier.width(MelodiaSpacing.md))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(MelodiaSpacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (item.isPinned) {
                            Icon(
                                imageVector = MelodiaIcons.PushPin,
                                contentDescription = lib.pinnedDesc,
                                tint = MelodiaColors.Success,
                                modifier = Modifier
                                    .size(12.dp)
                                    .padding(end = MelodiaSpacing.xs)
                            )
                        }
                        Text(
                            text = item.subtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MelodiaColors.Divider,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = MelodiaSpacing.sm)
            )

            // 2. 根据条目类型构建菜单项列表
            val isNetease = item.platform == MusicPlatform.NETEASE
            val isKugouRecent = item.entityId == KUGOU_RECENT_PLAYLIST_ID || item.id == KUGOU_RECENT_PLAYLIST_ID
            val menuItems = buildList {
                val pinTitle = if (item.isPinned) lib.unpinAction else lib.pinAction

                when (item.type) {
                    LibraryItemType.PLAYLIST -> {
                        add(
                            LibraryOptionsMenuItem(
                                icon = MelodiaIcons.PushPin,
                                title = pinTitle,
                                onClick = {
                                    onDismiss()
                                    onTogglePin(item.id)
                                }
                            )
                        )
                        if (!item.isLikedSongs && isNetease && !isKugouRecent) {
                            add(
                                LibraryOptionsMenuItem(
                                    icon = MelodiaIcons.Sort,
                                    title = lib.reorderAction,
                                    onClick = {
                                        onDismiss()
                                        onEditOrder()
                                    }
                                )
                            )
                        }
                        if (isNetease && !isKugouRecent && item.id.toLongOrNull() != null) {
                            add(
                                LibraryOptionsMenuItem(
                                    icon = MelodiaIcons.Share,
                                    title = lib.sharePlaylist,
                                    onClick = {
                                        onDismiss()
                                        onShare(item)
                                    }
                                )
                            )
                        }
                        if (isNetease && !isKugouRecent) {
                            add(
                                LibraryOptionsMenuItem(
                                    icon = MelodiaIcons.Download,
                                    title = lib.downloadPlaylist,
                                    onClick = {
                                        onDismiss()
                                        onDownload(item)
                                    }
                                )
                            )
                        }
                        if (!item.isLikedSongs && !isKugouRecent) {
                            if (item.isOwnedByMe) {
                                add(
                                    LibraryOptionsMenuItem(
                                        icon = MelodiaIcons.Delete,
                                        title = lib.deletePlaylistTitle,
                                        isDestructive = true,
                                        onClick = {
                                            onDismiss()
                                            if (onDeleteItem != null) {
                                                onDeleteItem(item)
                                            } else {
                                                item.id.toLongOrNull()?.let { onDeletePlaylist(it) }
                                            }
                                        }
                                    )
                                )
                            } else {
                                add(
                                    LibraryOptionsMenuItem(
                                        icon = MelodiaIcons.FavoriteFilled,
                                        title = lib.uncollectPlaylist,
                                        isDestructive = true,
                                        onClick = {
                                            onDismiss()
                                            if (onUnsubscribeItem != null) {
                                                onUnsubscribeItem(item)
                                            } else {
                                                item.id.toLongOrNull()?.let { onUnsubscribePlaylist(it) }
                                            }
                                        }
                                    )
                                )
                            }
                        }
                    }

                    LibraryItemType.ALBUM -> {
                        add(
                            LibraryOptionsMenuItem(
                                icon = MelodiaIcons.PushPin,
                                title = pinTitle,
                                onClick = {
                                    onDismiss()
                                    onTogglePin(item.id)
                                }
                            )
                        )
                        if (isNetease) {
                            add(
                                LibraryOptionsMenuItem(
                                    icon = MelodiaIcons.FavoriteFilled,
                                    title = lib.uncollectAlbum,
                                    isDestructive = true,
                                    onClick = {
                                        onDismiss()
                                        if (onUnsubscribeItem != null) {
                                            onUnsubscribeItem(item)
                                        } else {
                                            item.id.toLongOrNull()?.let { onUnsubscribeAlbum(it) }
                                        }
                                    }
                                )
                            )
                            if (item.id.toLongOrNull() != null) {
                                add(
                                    LibraryOptionsMenuItem(
                                        icon = MelodiaIcons.Share,
                                        title = lib.shareAlbum,
                                        onClick = {
                                            onDismiss()
                                            onShare(item)
                                        }
                                    )
                                )
                            }
                            add(
                                LibraryOptionsMenuItem(
                                    icon = MelodiaIcons.Download,
                                    title = lib.downloadAlbum,
                                    onClick = {
                                        onDismiss()
                                        onDownload(item)
                                    }
                                )
                            )
                        }
                    }

                    LibraryItemType.ARTIST -> {
                        add(
                            LibraryOptionsMenuItem(
                                icon = MelodiaIcons.PushPin,
                                title = pinTitle,
                                onClick = {
                                    onDismiss()
                                    onTogglePin(item.id)
                                }
                            )
                        )
                        add(
                            LibraryOptionsMenuItem(
                                icon = MelodiaIcons.Person,
                                title = lib.unfollowArtist,
                                isDestructive = true,
                                onClick = {
                                    onDismiss()
                                    if (onUnsubscribeItem != null) {
                                        onUnsubscribeItem(item)
                                    } else {
                                        item.id.toLongOrNull()?.let { onUnsubscribeArtist(it) }
                                    }
                                }
                            )
                        )
                        if (isNetease && item.id.toLongOrNull() != null) {
                            add(
                                LibraryOptionsMenuItem(
                                    icon = MelodiaIcons.Share,
                                    title = lib.shareArtist,
                                    onClick = {
                                        onDismiss()
                                        onShare(item)
                                    }
                                )
                            )
                        }
                    }
                }
            }

            // 3. 渲染菜单列表
            LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                items(menuItems, key = { it.title }) { menuItem ->
                    val iconColor = if (menuItem.isDestructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val titleColor = if (menuItem.isDestructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = menuItem.onClick)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = menuItem.icon,
                            contentDescription = menuItem.title,
                            tint = iconColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(MelodiaSpacing.md))
                        Text(
                            text = menuItem.title,
                            color = titleColor,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
