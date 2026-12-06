package com.lin0721.linmusic.feature.playlist.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.plugin.LocalPluginCommands
import com.lin0721.linmusic.core.plugin.PluginMenuLocation
import com.lin0721.linmusic.core.plugin.pluginSongArgs
import com.lin0721.linmusic.core.plugin.rememberPluginCommands
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.feature.listentogether.ui.ListenTogetherViewModel
import org.koin.androidx.compose.koinViewModel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Favorite
import com.lin0721.linmusic.core.ui.icons.FavoriteFilled
import com.lin0721.linmusic.core.ui.icons.HeartBroken
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.core.ui.icons.Album
import com.lin0721.linmusic.core.ui.icons.Group

// ────────────────────────────────────────────────────────────────────────────
// 歌曲"更多操作"弹层（下一首播放/喜欢/收藏到歌单/歌手/专辑）
// 注意：与 feature/player/ui/SongMoreOptionsSheet.kt 是完全不同的组件
// （那个含睡眠定时器/音质选择，服务于全屏播放页），不要混淆或合并。
// ────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistSongOptionsSheet(
    track: Track,
    isLiked: Boolean,
    isLoggedIn: Boolean,
    onDismiss: () -> Unit,
    onAddToPlayNext: (Track) -> Unit,
    onToggleLike: (Long, Boolean) -> Unit,
    onCollectClick: (Long) -> Unit,
    onArtistClick: (Long) -> Unit,
    onAlbumClick: (Long) -> Unit,
    onRequireLogin: () -> Unit,
    // 歌手详情页场景下点击「歌手」等于跳到当前页本身，传 false 隐藏该项
    showArtistOption: Boolean = true,
    // 外部平台搜索结果不在任何歌单与队列里，无法记住红心，也没有网易云专辑
    showLikeOption: Boolean = true,
    requireLoginForLike: Boolean = true,
    showAlbumOption: Boolean = true,
    // 仅当前歌单创建者可从歌单中移除歌曲，由调用方按登录态与创建者身份算好传入
    canRemoveFromPlaylist: Boolean = false,
    onRemoveFromPlaylist: (Long) -> Unit = {},
    onDownloadClick: ((Track) -> Unit)? = null,
    // 仅今天的日推传入，菜单才出现“减少推荐”
    onReduceRecommend: ((Track) -> Unit)? = null,
    // 统一分享入口（打开分享卡片页，非网易云歌曲不展示好友快发条）
    onShareClick: ((Track) -> Unit)? = null,
    // 额外操作项
    extraOptions: @Composable ColumnScope.() -> Unit = {},
    artistEntityIds: Map<Long, String> = emptyMap(),
    albumEntityIds: Map<Long, String> = emptyMap(),
    onArtistEntityClick: ((String) -> Unit)? = null,
    onAlbumEntityClick: ((String) -> Unit)? = null
) {
    val p = S.playlist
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
                val coverModel = remember(track.al.picUrl) {
                    val url = track.al.picUrl
                    if (url.startsWith("http://") || url.startsWith("https://")) {
                        "$url?param=150y150"
                    } else {
                        url
                    }
                }
                SubcomposeAsyncImage(
                    model = coverModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    loading = { CoverPlaceholder() },
                    error = { CoverPlaceholder() },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(MaterialTheme.shapes.small)
                )
                Spacer(modifier = Modifier.width(MelodiaSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.name,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(MelodiaSpacing.xs))
                    Text(
                        text = track.ar.joinToString(" • ") { it.name },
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

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                OptionRow(
                    icon = MelodiaIcons.Queue,
                    text = p.playNext,
                    onClick = {
                        onDismiss()
                        onAddToPlayNext(track)
                    }
                )

                val listenTogether: ListenTogetherViewModel = koinViewModel()
                val roomState by listenTogether.state.collectAsState()
                if (roomState.active && track.id > 0L) {
                    OptionRow(
                        icon = MelodiaIcons.Group,
                        text = p.addToListenTogetherQueue,
                        onClick = {
                            onDismiss()
                            listenTogether.addToRoomQueue(listOf(track.id)) { ToastManager.showToast(it) }
                        }
                    )
                }

                val likeIcon = if (isLiked) MelodiaIcons.FavoriteFilled else MelodiaIcons.Favorite
                val likeIconTint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                val likeText = if (isLiked) p.unlikeAction else p.likeAction

                if (showLikeOption) {
                    OptionRow(
                        icon = likeIcon,
                        text = likeText,
                        iconTint = likeIconTint,
                        onClick = {
                            onDismiss()
                            if (!isLoggedIn && requireLoginForLike) {
                                onRequireLogin()
                            } else {
                                onToggleLike(track.id, !isLiked)
                            }
                        }
                    )
                }

                OptionRow(
                    icon = MelodiaIcons.PlaylistAdd,
                    text = p.collectToPlaylist,
                    onClick = {
                        onDismiss()
                        if (!isLoggedIn) {
                            onRequireLogin()
                        } else {
                            onCollectClick(track.id)
                        }
                    }
                )

                if (onShareClick != null) {
                    OptionRow(
                        icon = MelodiaIcons.Share,
                        text = p.shareAction,
                        onClick = {
                            onDismiss()
                            onShareClick(track)
                        }
                    )
                }

                if (onDownloadClick != null) {
                    OptionRow(
                        icon = MelodiaIcons.Download,
                        text = common.download,
                        onClick = {
                            onDismiss()
                            onDownloadClick(track)
                        }
                    )
                }

                if (onReduceRecommend != null) {
                    OptionRow(
                        icon = MelodiaIcons.HeartBroken,
                        text = p.reduceRecommend,
                        onClick = {
                            onDismiss()
                            onReduceRecommend(track)
                        }
                    )
                }

                if (showArtistOption) {
                    val linkedArtists = track.ar.filter { it.id > 0 || it.id in artistEntityIds }.distinctBy { it.id }
                    if (linkedArtists.size > 1) {
                        // 多歌手逐个列出，避免只能进入第一位歌手主页
                        linkedArtists.forEach { artist ->
                            OptionRow(
                                icon = MelodiaIcons.Person,
                                text = p.artistWithName(artist.name),
                                onClick = {
                                    onDismiss()
                                    val eid = artistEntityIds[artist.id]
                                    if (eid != null && onArtistEntityClick != null) {
                                        onArtistEntityClick(eid)
                                    } else {
                                        onArtistClick(artist.id)
                                    }
                                }
                            )
                        }
                    } else {
                        val artistsText = track.ar.joinToString(" • ") { it.name }
                        OptionRow(
                            icon = MelodiaIcons.Person,
                            text = p.artistWithName(artistsText),
                            onClick = {
                                onDismiss()
                                val artist = linkedArtists.firstOrNull()
                                val eid = artist?.let { artistEntityIds[it.id] }
                                if (eid != null && onArtistEntityClick != null) {
                                    onArtistEntityClick(eid)
                                } else if (artist != null && artist.id > 0) {
                                    onArtistClick(artist.id)
                                } else {
                                    ToastManager.showToast(p.noArtistInfoToast)
                                }
                            }
                        )
                    }
                }

                if (canRemoveFromPlaylist) {
                    OptionRow(
                        icon = MelodiaIcons.Delete,
                        text = p.removeFromPlaylist,
                        onClick = {
                            onDismiss()
                            onRemoveFromPlaylist(track.id)
                        }
                    )
                }

                if (showAlbumOption) {
                    OptionRow(
                        icon = MelodiaIcons.Album,
                        text = p.albumWithName(track.al.name),
                        onClick = {
                            onDismiss()
                            val albumEid = albumEntityIds[track.al.id]
                            if (albumEid != null && onAlbumEntityClick != null) {
                                onAlbumEntityClick(albumEid)
                            } else if (track.al.id > 0) {
                                onAlbumClick(track.al.id)
                            } else {
                                ToastManager.showToast(p.noAlbumInfoToast)
                            }
                        }
                    )
                }

                extraOptions()

                val pluginCommands = LocalPluginCommands.current
                rememberPluginCommands(PluginMenuLocation.SONG).forEach { item ->
                    OptionRow(
                        icon = MelodiaIcons.Plugin,
                        text = item.title,
                        onClick = {
                            onDismiss()
                            pluginCommands?.run(item, pluginSongArgs(track.id, track.name, track.ar.joinToString(" / ") { it.name }, track.al.name, track.al.picUrl))
                        }
                    )
                }
            }
        }
    }
}
