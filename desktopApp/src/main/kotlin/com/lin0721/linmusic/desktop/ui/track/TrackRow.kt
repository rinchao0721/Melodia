package com.lin0721.linmusic.desktop.ui.track

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.plugin.LocalPluginCommands
import com.lin0721.linmusic.core.plugin.PluginMenuLocation
import com.lin0721.linmusic.core.plugin.rememberPluginCommands
import kotlinx.serialization.json.JsonObject
import com.lin0721.linmusic.core.plugin.pluginSongArgs
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import com.lin0721.linmusic.desktop.ui.components.LocalUiMotion
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.lin0721.linmusic.desktop.ui.listentogether.LocalListenTogetherViewModel
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.awtEventOrNull
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.lin0721.linmusic.core.format.formatDuration
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.model.QualityBadge
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.songquality.LocalSongQualityCache
import com.lin0721.linmusic.core.songquality.rememberSongQualityBadge
import androidx.compose.foundation.border
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.theme.densityScaled
import com.lin0721.linmusic.core.ui.theme.themedShadow
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.DesktopMenu
import com.lin0721.linmusic.desktop.ui.components.DownloadQualitySubMenu
import com.lin0721.linmusic.desktop.ui.components.HoverReveal
import com.lin0721.linmusic.desktop.ui.components.MenuDivider
import com.lin0721.linmusic.desktop.ui.components.MenuItem
import com.lin0721.linmusic.desktop.ui.components.MenuScope
import com.lin0721.linmusic.desktop.ui.components.SimpleMenuItem
import com.lin0721.linmusic.desktop.ui.components.SubMenuItem
import com.lin0721.linmusic.desktop.ui.components.copyTextToClipboard
import com.lin0721.linmusic.desktop.ui.components.songInfoText
import com.lin0721.linmusic.desktop.ui.components.detectLongPressReorder
import com.lin0721.linmusic.desktop.ui.shell.DesktopAppState
import com.lin0721.linmusic.desktop.ui.shell.DesktopNavigator
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.desktop.ui.theme.numericTextStyle
import com.lin0721.linmusic.desktop.ui.components.songLink
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.AddCircle
import com.lin0721.linmusic.core.ui.icons.CheckCircleFilled
import com.lin0721.linmusic.core.ui.icons.Favorite
import com.lin0721.linmusic.core.ui.icons.FavoriteFilled
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Copy
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Link
import com.lin0721.linmusic.core.ui.icons.MoreHoriz
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.core.ui.icons.Album
import com.lin0721.linmusic.core.ui.icons.Group
import com.lin0721.linmusic.core.ui.icons.HeartBroken

// 控制列表行已喜欢歌曲是否常驻显示 ✓（关闭时仅悬停显示）
val LocalAlwaysShowLikedBadge = compositionLocalOf { true }
// 控制列表行是否显示 VIP 徽标
val LocalShowSongVipBadge = compositionLocalOf { true }

// 双击播放，右键或悬停出现的更多按钮打开操作菜单
// 离线不可播放的歌曲行置灰程度
private const val DISABLED_ROW_ALPHA = 0.38f

// 与歌单页表头的“添加日期”列同宽
internal val ADDED_COLUMN_WIDTH = 120.dp

internal val DangerColor: Color @Composable @ReadOnlyComposable get() = DesktopColors.Error

// 多选态下的行勾选状态与切换回调
@Immutable
class TrackRowSelection(
    val checked: Boolean,
    val onToggle: () -> Unit
)

// 行内长按拖动排序：偏移与手势回调由列表页的 QueueReorderState 驱动
@Immutable
class TrackReorder(
    val dragging: Boolean,
    val offsetY: Float,
    val onDragStart: () -> Unit,
    val onDrag: (Float) -> Unit,
    val onDragEnd: () -> Unit
)

@Immutable
data class LocalLikeControl(
    val isLiked: Boolean,
    val onToggle: () -> Unit
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TrackRow(
    index: Int,
    track: Track,
    isCurrent: Boolean,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    actions: TrackActions? = null,
    localLike: LocalLikeControl? = null,
    enabled: Boolean = true,
    // 非 null 时在专辑后多一列“添加日期”（歌单页专用）
    addedAtText: String? = null,
    // 非 null 时整行可长按拖动
    reorder: TrackReorder? = null,
    // 无 actions 时行尾的自定义操作（推荐区的添加按钮）
    trailingAction: (@Composable () -> Unit)? = null,
    // 非 null 表示多选态：首列显示复选框，点击整行切换勾选，悬停操作与右键菜单停用
    selection: TrackRowSelection? = null,
    // 非 null 时用它替换默认的歌曲菜单（本地歌曲）
    menuContent: (@Composable MenuScope.(dismiss: () -> Unit) -> Unit)? = null,
    // 混排进歌单的外部平台歌曲，歌名后显示来源角标
    sourcePlatform: MusicPlatform? = null,
    // 网易云歌曲 id，非空时按开关在歌手前显示最高音质徽标；插件歌曲留空
    qualitySongId: Long? = null,
    // 本地未匹配歌曲的推断音质等级
    localQualityLevel: String? = null,
    // 跨平台歌手/专辑 entityId 映射，供非网易云条目点击跳转
    artistEntityIds: Map<Long, String> = emptyMap(),
    albumEntityIds: Map<Long, String> = emptyMap(),
    // 歌手行下方附加内容（如歌词搜歌命中的歌词行）
    extraSubtitle: (@Composable () -> Unit)? = null,
    // 标题行尾部内联附加内容，保持歌曲行严格两行高度
    titleTrailingSlot: (@Composable () -> Unit)? = null,
    // 非 null 时接入表头列宽联动与横向滚动
    columns: TrackColumnState? = null
) {
    val activeActions = actions.takeIf { selection == null }
    val activeMenu = menuContent.takeIf { selection == null }
    val hasMenu = activeActions != null || activeMenu != null
    val navigator = LocalDesktopNavigator.current
    val density = LocalDensity.current
    var hovered by remember { mutableStateOf(false) }
    var rowHeightPx by remember { mutableStateOf(0) }
    // 右键菜单相对行底部的偏移，null 为关闭
    var contextMenuOffset by remember { mutableStateOf<DpOffset?>(null) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    val currentDragStart by rememberUpdatedState(reorder?.onDragStart)
    val currentDrag by rememberUpdatedState(reorder?.onDrag)
    val currentDragEnd by rememberUpdatedState(reorder?.onDragEnd)
    val dragging = reorder?.dragging == true
    val lifted = reorder != null && (dragging || reorder.offsetY != 0f)
    val rowShape = RoundedCornerShape(4.dp)

    Box(
        modifier.fillMaxWidth()
            .then(
                if (lifted && reorder != null) {
                    Modifier.zIndex(1f).graphicsLayer { translationY = reorder.offsetY }
                        .then(if (dragging) Modifier.themedShadow(8.dp, rowShape) else Modifier)
                } else {
                    Modifier
                }
            )
            .alpha(if (enabled) 1f else DISABLED_ROW_ALPHA)
            .onSizeChanged { rowHeightPx = it.height }
    ) {
        Row(
            Modifier.fillMaxWidth().clip(rowShape)
                .background(
                    when {
                        dragging -> DesktopColors.Surface
                        hovered || contextMenuOffset != null || moreMenuOpen -> DesktopColors.Hover
                        else -> Color.Transparent
                    }
                )
                .onPointerEvent(PointerEventType.Enter) { hovered = true }
                .onPointerEvent(PointerEventType.Exit) { hovered = false }
                .onPointerEvent(PointerEventType.Press) { event ->
                    if (hasMenu && event.buttons.isSecondaryPressed) {
                        val position = event.changes.firstOrNull()?.position ?: return@onPointerEvent
                        contextMenuOffset = with(density) {
                            DpOffset(position.x.toDp(), (position.y - rowHeightPx).toDp())
                        }
                    } else if (selection == null && enabled && event.awtEventOrNull?.clickCount == 2) {
                        onPlay()
                    }
                }
                .then(
                    if (selection != null) {
                        Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = selection.onToggle)
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (reorder != null) {
                        Modifier.pointerInput(Unit) {
                            detectLongPressReorder(
                                onDragStart = { currentDragStart?.invoke() },
                                onDrag = { delta -> currentDrag?.invoke(delta) },
                                onDragEnd = { currentDragEnd?.invoke() }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 12.dp, vertical = densityScaled(6.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (columns != null) {
                val layout = columns.layout
                Box(
                    Modifier.weight(1f)
                        .onSizeChanged { columns.updateViewportWidth(with(density) { it.width.toDp() }, fromHeader = false) }
                        .horizontalScroll(columns.scrollState)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrackRowLeadingContent(
                            index = index,
                            track = track,
                            isCurrent = isCurrent,
                            onPlay = onPlay,
                            enabled = enabled,
                            addedAtText = addedAtText,
                            dragging = dragging,
                            hovered = hovered,
                            selection = selection,
                            sourcePlatform = sourcePlatform,
                            qualitySongId = qualitySongId,
                            localQualityLevel = localQualityLevel,
                            artistEntityIds = artistEntityIds,
                            albumEntityIds = albumEntityIds,
                            extraSubtitle = extraSubtitle,
                            titleTrailingSlot = titleTrailingSlot,
                            navigator = navigator,
                            titleModifier = Modifier.width(layout.titleWidth).padding(start = 12.dp),
                            albumModifier = Modifier.width(layout.albumWidth).padding(horizontal = 12.dp),
                            addedModifier = Modifier.width(layout.addedWidth)
                        )
                    }
                }
            } else {
                TrackRowLeadingContent(
                    index = index,
                    track = track,
                    isCurrent = isCurrent,
                    onPlay = onPlay,
                    enabled = enabled,
                    addedAtText = addedAtText,
                    dragging = dragging,
                    hovered = hovered,
                    selection = selection,
                    sourcePlatform = sourcePlatform,
                    qualitySongId = qualitySongId,
                    localQualityLevel = localQualityLevel,
                    artistEntityIds = artistEntityIds,
                    albumEntityIds = albumEntityIds,
                    extraSubtitle = extraSubtitle,
                    titleTrailingSlot = titleTrailingSlot,
                    navigator = navigator,
                    titleModifier = Modifier.weight(0.45f).padding(start = 12.dp),
                    albumModifier = Modifier.weight(0.35f).padding(horizontal = 12.dp),
                    addedModifier = Modifier.width(ADDED_COLUMN_WIDTH)
                )
            }
            if (activeActions != null) {
                TrackLikeButton(track, activeActions, hovered)
            } else if (localLike != null) {
                LocalTrackLikeButton(localLike, hovered)
            } else if (activeMenu != null) {
                Spacer(Modifier.width(32.dp))
            }
            Text(
                formatDuration(track.dt),
                color = DesktopColors.TextGray,
                fontSize = 13.sp,
                textAlign = TextAlign.End,
                style = numericTextStyle(),
                modifier = Modifier.width(48.dp)
            )
            if (!hasMenu) trailingAction?.invoke()
            if (hasMenu) {
                Box {
                    IconButton(
                        onClick = { moreMenuOpen = true },
                        enabled = hovered || moreMenuOpen,
                        modifier = Modifier.padding(start = 4.dp).size(32.dp)
                    ) {
                        if (hovered || moreMenuOpen) {
                            Icon(MelodiaIcons.MoreHoriz, S.desktop.playlistMoreOptionsForTrack(track.name), tint = DesktopColors.TextGray)
                        }
                    }
                    RowMenu(moreMenuOpen, DpOffset.Zero, track, activeActions, activeMenu, artistEntityIds, albumEntityIds, onPlay) {
                        moreMenuOpen = false
                    }
                }
            }
        }
        if (hasMenu) {
            RowMenu(contextMenuOffset != null, contextMenuOffset ?: DpOffset.Zero, track, activeActions, activeMenu, artistEntityIds, albumEntityIds, onPlay) {
                contextMenuOffset = null
            }
        }
    }
}

@Composable
private fun TrackRowLeadingContent(
    index: Int,
    track: Track,
    isCurrent: Boolean,
    onPlay: () -> Unit,
    enabled: Boolean,
    addedAtText: String?,
    dragging: Boolean,
    hovered: Boolean,
    selection: TrackRowSelection?,
    sourcePlatform: MusicPlatform?,
    qualitySongId: Long?,
    localQualityLevel: String?,
    artistEntityIds: Map<Long, String>,
    albumEntityIds: Map<Long, String>,
    extraSubtitle: (@Composable () -> Unit)?,
    titleTrailingSlot: (@Composable () -> Unit)?,
    navigator: DesktopNavigator,
    titleModifier: Modifier,
    albumModifier: Modifier,
    addedModifier: Modifier
) {
    if (selection != null) {
        Checkbox(
            checked = selection.checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = DesktopColors.Accent,
                uncheckedColor = DesktopColors.TextGray,
                checkmarkColor = DesktopColors.TextPrimary
            ),
            modifier = Modifier.width(32.dp)
        )
    } else if (enabled && hovered && !dragging) {
        Box(
            Modifier.width(32.dp).height(32.dp).pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onPlay),
            contentAlignment = Alignment.CenterEnd
        ) {
            Icon(
                MelodiaIcons.Play,
                S.desktop.homePlayTitleDesc(track.name),
                tint = DesktopColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    } else {
        Text(
            "${index + 1}",
            color = if (isCurrent) DesktopColors.AccentText else DesktopColors.TextGray,
            fontSize = 14.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.width(32.dp)
        )
    }
    Cover(track.al.picUrl, 40.dp, modifier = Modifier.padding(start = 16.dp))
    Column(titleModifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                track.name,
                color = if (isCurrent) DesktopColors.AccentText else DesktopColors.TextPrimary,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (sourcePlatform != null) {
                PlatformBadge(sourcePlatform, Modifier.padding(start = 6.dp))
            } else if (track.fee == 1 && LocalShowSongVipBadge.current) {
                SongVipBadgeTag(Modifier.padding(start = 6.dp))
            }
            titleTrailingSlot?.invoke()
        }
        val qualityBadge = rememberSongQualityBadge(
            cache = LocalSongQualityCache.current,
            songId = qualitySongId.takeIf { sourcePlatform == null },
            exactLevel = track.privilege?.maxBrLevel,
            localLevel = localQualityLevel.takeIf { sourcePlatform == null }
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedSongQualityBadge(qualityBadge)
            Text(
                artistLinks(
                    artists = track.ar,
                    onClick = { id, name ->
                        val eid = artistEntityIds[id]
                        if (eid != null) navigator.openArtistEntity(eid, name) else navigator.openArtist(id, name)
                    },
                    clickableIds = artistEntityIds.keys
                ),
                color = DesktopColors.TextGray,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        extraSubtitle?.invoke()
    }
    Text(
        albumLink(
            track = track,
            onClick = { id, name ->
                val eid = albumEntityIds[id]
                if (eid != null) navigator.openPlaylistEntity(eid, name, true) else navigator.openAlbum(id, name)
            },
            clickableIds = albumEntityIds.keys
        ),
        color = DesktopColors.TextGray,
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = albumModifier
    )
    if (addedAtText != null) {
        Text(
            addedAtText,
            color = DesktopColors.TextGray,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = addedModifier
        )
    }
}

@Composable
private fun RowMenu(
    expanded: Boolean,
    offset: DpOffset,
    track: Track,
    actions: TrackActions?,
    menuContent: (@Composable MenuScope.(dismiss: () -> Unit) -> Unit)?,
    artistEntityIds: Map<Long, String>,
    albumEntityIds: Map<Long, String>,
    onPlay: () -> Unit,
    onDismiss: () -> Unit
) {
    when {
        menuContent != null -> DesktopMenu(expanded = expanded, onDismiss = onDismiss, offset = offset) { menuContent(onDismiss) }
        actions != null -> TrackMenu(expanded, offset, track, actions, onPlay, onDismiss, artistEntityIds, albumEntityIds)
    }
}

private fun copySongLink(songId: Long): Boolean = copyTextToClipboard(songLink(songId))

@Composable
internal fun TrackMenu(
    expanded: Boolean,
    offset: DpOffset,
    track: Track,
    actions: TrackActions,
    onPlay: () -> Unit,
    onDismiss: () -> Unit,
    artistEntityIds: Map<Long, String> = emptyMap(),
    albumEntityIds: Map<Long, String> = emptyMap()
) {
    val navigator = LocalDesktopNavigator.current
    val pluginCommands = LocalPluginCommands.current
    val isLiked = track.id in actions.likedSongIds
    val artists = track.ar.filter { it.id > 0 || it.id in artistEntityIds }
    DesktopMenu(expanded = expanded, onDismiss = onDismiss, offset = offset) {
        MenuItem(S.playlist.playDesc, icon = MelodiaIcons.Play, onClick = {
            onDismiss()
            onPlay()
        })
        MenuItem(S.playlist.playNext, icon = MelodiaIcons.Queue, onClick = {
            onDismiss()
            actions.onPlayNext(track)
        })
        val listenTogether = LocalListenTogetherViewModel.current
        if (listenTogether != null && listenTogether.state.value.active && track.id > 0L) {
            MenuItem(S.playlist.addToListenTogetherQueue, icon = MelodiaIcons.Group, onClick = {
                onDismiss()
                listenTogether.addToRoomQueue(listOf(track.id)) { navigator.showMessage(it) }
            })
        }
        if (navigator.hasCloudAccount) {
            SubMenuItem(S.playlist.collectToPlaylist, icon = MelodiaIcons.PlaylistAdd, onOpen = { actions.onPrepareCollect(track) }) {
                CollectSubmenuContent(track, actions, onDismiss)
            }
        } else {
            MenuItem(S.playlist.collectToPlaylist, icon = MelodiaIcons.PlaylistAdd, onClick = {
                onDismiss()
                navigator.showMessage(AppI18n.current.playlist.toastLoginRequired)
            })
        }
        MenuItem(
            if (isLiked) S.playlist.unlikeAction else S.playlist.likeAction,
            icon = if (isLiked) MelodiaIcons.FavoriteFilled else MelodiaIcons.Favorite,
            onClick = {
                onDismiss()
                actions.onToggleLike(track)
            }
        )
        MenuDivider()
        when {
            artists.size > 1 -> SubMenuItem(S.desktop.viewArtistAction, icon = MelodiaIcons.Person) {
                artists.forEach { artist ->
                    SimpleMenuItem(artist.name, onClick = {
                        onDismiss()
                        val eid = artistEntityIds[artist.id]
                        if (eid != null) navigator.openArtistEntity(eid, artist.name) else navigator.openArtist(artist.id, artist.name)
                    })
                }
            }
            artists.size == 1 -> MenuItem(S.desktop.viewArtistAction, icon = MelodiaIcons.Person, onClick = {
                onDismiss()
                val artist = artists[0]
                val eid = artistEntityIds[artist.id]
                if (eid != null) navigator.openArtistEntity(eid, artist.name) else navigator.openArtist(artist.id, artist.name)
            })
        }
        if (track.al.id > 0 || track.al.id in albumEntityIds) {
            MenuItem(S.desktop.viewAlbumAction, icon = MelodiaIcons.Album, onClick = {
                onDismiss()
                val eid = albumEntityIds[track.al.id]
                if (eid != null) navigator.openPlaylistEntity(eid, track.al.name, true) else navigator.openAlbum(track.al.id, track.al.name)
            })
        }
        if (actions.canDownload(track)) {
            DownloadQualitySubMenu(
                onDismissParent = onDismiss,
                onSelectQuality = { level -> actions.onDownloadAt(track, level) }
            )
        }
        actions.onReduceRecommend?.let { reduce ->
            MenuItem(S.playlist.reduceRecommend, icon = MelodiaIcons.HeartBroken, onClick = {
                onDismiss()
                reduce(track)
            })
        }
        if (track.id > 0L) {
            MenuItem(S.playlist.shareDesc, icon = MelodiaIcons.Share, onClick = {
                onDismiss()
                navigator.openSongShareCard(
                    DesktopAppState.ShareSongInfo(
                        songId = track.id,
                        title = track.name,
                        artist = track.ar.joinToString(" / ") { it.name },
                        coverUrl = track.al.picUrl,
                        durationMs = track.dt
                    )
                )
            })
        }
        if (track.id > 0L) {
            MenuItem(S.desktop.copySongLink, icon = MelodiaIcons.Link, onClick = {
                onDismiss()
                val ok = copySongLink(track.id)
                navigator.showMessage(if (ok) AppI18n.current.player.share.linkCopiedToast else AppI18n.current.desktop.copyFailedToast)
            })
        }
        MenuItem(S.desktop.copySongInfo, icon = MelodiaIcons.Copy, onClick = {
            onDismiss()
            val ok = copyTextToClipboard(songInfoText(track.name, track.ar.joinToString(" / ") { it.name }))
            navigator.showMessage(if (ok) AppI18n.current.desktop.copiedSongInfoToast else AppI18n.current.desktop.copyFailedToast)
        })
        actions.onRemove?.let { remove ->
            MenuDivider()
            MenuItem(S.playlist.removeFromPlaylist, icon = MelodiaIcons.Delete, danger = true, onClick = {
                onDismiss()
                remove(track)
            })
        }
        actions.extraMenuItems?.invoke(this, track, onDismiss)
        val pluginItems = rememberPluginCommands(PluginMenuLocation.SONG)
        if (pluginItems.isNotEmpty()) MenuDivider()
        pluginItems.forEach { item ->
            MenuItem(item.title, icon = MelodiaIcons.Plugin, onClick = {
                onDismiss()
                pluginCommands?.run(item, track.toPluginArgs())
            })
        }
    }
}

private fun Track.toPluginArgs(): JsonObject =
    pluginSongArgs(id, name, ar.joinToString(" / ") { it.name }, al.name, al.picUrl)

private val LinkStyles: TextLinkStyles @Composable @ReadOnlyComposable get() = TextLinkStyles(hoveredStyle = SpanStyle(color = DesktopColors.TextPrimary, textDecoration = TextDecoration.Underline))

// 最高音质徽标出现/切换淡入淡出过渡，尊重减少动画设置
@Composable
private fun AnimatedSongQualityBadge(badge: QualityBadge?, modifier: Modifier = Modifier) {
    val motion = LocalUiMotion.current
    AnimatedContent(
        targetState = badge,
        transitionSpec = {
            motion.transform(
                (fadeIn(motion.tween(180)) togetherWith fadeOut(motion.tween(150)))
                    .using(SizeTransform(clip = false) { _, _ -> motion.tween(180) })
            )
        },
        contentAlignment = Alignment.CenterStart,
        label = "songQualityBadge",
        modifier = modifier
    ) { target ->
        if (target != null) {
            SongQualityBadgeTag(target, Modifier.padding(end = 6.dp))
        }
    }
}

// 列表行描边徽标共用样式
@Composable
private fun OutlinedBadgeTag(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(3.dp)
    Text(
        label,
        color = color,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .background(color.copy(alpha = 0.1f), shape)
            .border(0.5.dp, color, shape)
            .padding(horizontal = 4.dp, vertical = 1.dp)
    )
}

// 歌手名前的最高音质描边标签
@Composable
private fun SongQualityBadgeTag(badge: QualityBadge, modifier: Modifier = Modifier) {
    val color = badge.colorArgb?.let { Color(it) } ?: DesktopColors.TextGray
    OutlinedBadgeTag(badge.label, color, modifier)
}

// 歌名后的 VIP 描边标签
@Composable
private fun SongVipBadgeTag(modifier: Modifier = Modifier) {
    OutlinedBadgeTag("VIP", DesktopColors.Accent, modifier)
}

// 当前账号所在平台，同平台内容不显示平台标识
val LocalCurrentAccountPlatform = compositionLocalOf { MusicPlatform.NETEASE }

// 内容平台与当前账号平台不同时才带平台名前缀
@Composable
fun platformScopedLabel(platform: MusicPlatform, label: String): String =
    if (platform == LocalCurrentAccountPlatform.current) label else "${platform.badgeName}$label"

@Composable
fun PlatformBadge(platform: MusicPlatform, modifier: Modifier = Modifier) {
    if (platform == LocalCurrentAccountPlatform.current) return
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.size(6.dp).background(Color(platform.brandColorArgb), CircleShape))
        Text(platform.badgeName, color = DesktopColors.TextGray, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(start = 4.dp))
    }
}

// 多位歌手各自可点，无 id 的歌手只展示名字
@Composable
fun artistLinks(
    artists: List<Artist>,
    onClick: (Long, String) -> Unit
): AnnotatedString = artistLinks(artists, onClick, emptySet())

@Composable
fun artistLinks(
    artists: List<Artist>,
    onClick: (Long, String) -> Unit,
    clickableIds: Set<Long>
): AnnotatedString = buildAnnotatedString {
    artists.forEachIndexed { i, artist ->
        if (i > 0) append(" / ")
        if (artist.id > 0 || artist.id in clickableIds) {
            withLink(LinkAnnotation.Clickable("artist_${artist.id}", LinkStyles) { onClick(artist.id, artist.name) }) {
                append(artist.name)
            }
        } else {
            append(artist.name)
        }
    }
}

@Composable
private fun albumLink(
    track: Track,
    onClick: (Long, String) -> Unit,
    clickableIds: Set<Long> = emptySet()
): AnnotatedString = buildAnnotatedString {
    if (track.al.id > 0 || track.al.id in clickableIds) {
        withLink(LinkAnnotation.Clickable("album_${track.al.id}", LinkStyles) { onClick(track.al.id, track.al.name) }) {
            append(track.al.name)
        }
    } else {
        append(track.al.name)
    }
}

// 行尾加号：未喜欢时一键加入“已点赞的歌曲”，已喜欢时弹出收藏到歌单
@Composable
internal fun TrackLikeButton(track: Track, activeActions: TrackActions, hovered: Boolean) {
    val navigator = LocalDesktopNavigator.current
    val isLiked = track.id in activeActions.likedSongIds
    val alwaysShowLiked = LocalAlwaysShowLikedBadge.current
    var collectPopupOpen by remember(track.id) { mutableStateOf(false) }
    // 开启“常驻显示已喜欢标记”时已喜欢常亮，关闭后仅悬停（或弹窗展开中）出现
    val showLike = hovered || collectPopupOpen || (alwaysShowLiked && isLiked)
    Box {
        HoverReveal(revealed = showLike, reserveSpace = true) {
            IconButton(
                onClick = {
                    if (!navigator.hasCloudAccount) {
                        navigator.showMessage(AppI18n.current.playlist.toastLoginRequired)
                    } else if (isLiked) {
                        activeActions.onPrepareCollect(track)
                        collectPopupOpen = true
                    } else {
                        activeActions.onQuickLike(track)
                    }
                },
                enabled = showLike,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    if (isLiked) MelodiaIcons.CheckCircleFilled else MelodiaIcons.AddCircle,
                    if (isLiked) S.playlist.collectToPlaylist else S.desktop.addToLikedSongsAction,
                    tint = if (isLiked) DesktopColors.Accent else DesktopColors.TextGray,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (collectPopupOpen) {
            CollectToPlaylistPopup(
                songId = track.id,
                state = activeActions.collectState,
                onSave = { items ->
                    activeActions.onSaveCollect(track, items)
                    collectPopupOpen = false
                },
                onCreate = { name ->
                    activeActions.onCreateAndAdd(track, name)
                    collectPopupOpen = false
                },
                onDismiss = { collectPopupOpen = false }
            )
        }
    }
}

@Composable
private fun LocalTrackLikeButton(localLike: LocalLikeControl, hovered: Boolean) {
    val alwaysShowLiked = LocalAlwaysShowLikedBadge.current
    val showLike = hovered || (alwaysShowLiked && localLike.isLiked)
    HoverReveal(revealed = showLike, reserveSpace = true) {
        IconButton(
            onClick = localLike.onToggle,
            enabled = showLike,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                if (localLike.isLiked) MelodiaIcons.CheckCircleFilled else MelodiaIcons.AddCircle,
                if (localLike.isLiked) S.playlist.unlikeAction else S.desktop.addToMyFavoritesAction,
                tint = if (localLike.isLiked) DesktopColors.Accent else DesktopColors.TextGray,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
