package com.lin0721.linmusic.desktop.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.playlistexternal.toPlaylistTrack
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.desktop.ui.components.DownloadQualitySubMenu
import com.lin0721.linmusic.desktop.ui.components.MenuDivider
import com.lin0721.linmusic.desktop.ui.components.MenuItem
import com.lin0721.linmusic.desktop.ui.components.MenuScope
import com.lin0721.linmusic.desktop.ui.components.SubMenuItem
import com.lin0721.linmusic.desktop.ui.components.SimpleMenuItem
import com.lin0721.linmusic.desktop.ui.components.copyTextToClipboard
import com.lin0721.linmusic.desktop.ui.components.songInfoText
import com.lin0721.linmusic.desktop.ui.shell.DesktopNavigator
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.track.CollectSubmenuContent
import com.lin0721.linmusic.desktop.ui.track.TrackActions
import com.lin0721.linmusic.feature.podcast.domain.PodcastProgram
import com.lin0721.linmusic.feature.search.ui.SearchViewModel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Copy
import com.lin0721.linmusic.core.ui.icons.Link
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Mic
import com.lin0721.linmusic.core.ui.icons.PersonRemove

private const val NETEASE_WEB = "https://music.163.com"

private fun DesktopNavigator.copyLink(url: String) {
    showMessage(if (copyTextToClipboard(url)) "已复制链接" else "复制失败")
}

private fun DesktopNavigator.requireLogin(action: () -> Unit) {
    if (isLoggedIn) action() else showMessage("请先登录账号")
}

private fun DesktopNavigator.requireCloudFor(isKugou: Boolean, action: () -> Unit) {
    if (isKugou) {
        if (isKugouEnabled && isKugouLoggedIn) action() else showMessage("请先登录酷狗账号")
    } else {
        requireLogin(action)
    }
}

// 歌单与专辑共用：整体播放、下一首、下载，歌单可收藏，专辑可跳到署名歌手
@Composable
internal fun MenuScope.CollectionMenuItems(
    id: Long,
    isAlbum: Boolean,
    albumArtists: List<Artist>,
    viewModel: SearchViewModel,
    dismiss: () -> Unit,
    entityId: String? = null,
    entityIds: Map<String, String> = emptyMap()
) {
    val navigator = LocalDesktopNavigator.current
    val isKugou = entityId?.startsWith("kugou:") == true || id < 0L
    MenuItem("播放", icon = MelodiaIcons.Play, onClick = {
        dismiss()
        if (entityId != null) viewModel.playCollectionEntity(entityId, isAlbum)
        else viewModel.playCollection(id, isAlbum)
    })
    MenuItem("全部加入下一首播放", icon = MelodiaIcons.Queue, onClick = {
        dismiss()
        if (entityId != null) viewModel.addCollectionEntityToPlayNext(entityId, isAlbum)
        else viewModel.addCollectionToPlayNext(id, isAlbum)
    })
    if (!isAlbum) {
        MenuItem("收藏歌单", icon = MelodiaIcons.PlaylistAdd, onClick = {
            dismiss()
            navigator.requireCloudFor(isKugou) {
                if (entityId != null) viewModel.subscribePlaylistEntity(entityId)
                else viewModel.subscribePlaylist(id)
            }
        })
    }
    if (isKugou && entityId != null) {
        DownloadQualitySubMenu(
            onDismissParent = dismiss,
            onSelectQuality = { level -> viewModel.downloadCollectionEntity(entityId, isAlbum, level) }
        )
    } else if (!isKugou && id > 0L) {
        DownloadQualitySubMenu(
            onDismissParent = dismiss,
            onSelectQuality = { level -> viewModel.downloadCollection(id, isAlbum, level) }
        )
    }
    val artists = albumArtists.filter { it.id > 0L || entityIds.containsKey("artist_${it.id}") }
    if (isAlbum && artists.isNotEmpty()) {
        MenuDivider()
        if (artists.size > 1) {
            SubMenuItem("查看歌手", icon = MelodiaIcons.Person) {
                artists.forEach { artist ->
                    val artistEid = entityIds["artist_${artist.id}"]
                    SimpleMenuItem(artist.name, onClick = {
                        dismiss()
                        if (artistEid != null) navigator.openArtistEntity(artistEid, artist.name)
                        else navigator.openArtist(artist.id, artist.name)
                    })
                }
            }
        } else {
            val artist = artists[0]
            val artistEid = entityIds["artist_${artist.id}"]
            MenuItem("查看歌手", icon = MelodiaIcons.Person, onClick = {
                dismiss()
                if (artistEid != null) navigator.openArtistEntity(artistEid, artist.name)
                else navigator.openArtist(artist.id, artist.name)
            })
        }
    }
    if (!isKugou && id > 0L) {
        MenuItem(if (isAlbum) "复制专辑链接" else "复制歌单链接", icon = MelodiaIcons.Link, onClick = {
            dismiss()
            navigator.copyLink("$NETEASE_WEB/${if (isAlbum) "album" else "playlist"}?id=$id")
        })
    }
}

// 关注状态在菜单展开时才查询，查到之前“关注”置灰
@Composable
internal fun MenuScope.ArtistMenuItems(
    artist: Artist,
    viewModel: SearchViewModel,
    dismiss: () -> Unit,
    entityId: String? = null
) {
    val navigator = LocalDesktopNavigator.current
    val isKugou = entityId?.startsWith("kugou:") == true || artist.id < 0L
    val accountReady = if (isKugou) navigator.isKugouEnabled && navigator.isKugouLoggedIn else navigator.isLoggedIn
    val followed by produceState<Boolean?>(null, artist.id, entityId, accountReady) {
        value = if (accountReady) viewModel.isArtistFollowed(artist.id, entityId) else false
    }
    MenuItem("打开歌手", icon = MelodiaIcons.Person, onClick = {
        dismiss()
        if (entityId != null) navigator.openArtistEntity(entityId, artist.name)
        else navigator.openArtist(artist.id, artist.name)
    })
    MenuItem(
        if (followed == true) "取消关注" else "关注",
        icon = if (followed == true) MelodiaIcons.PersonRemove else MelodiaIcons.PersonAdd,
        enabled = followed != null,
        onClick = {
            dismiss()
            navigator.requireCloudFor(isKugou) { viewModel.setArtistFollowed(artist.id, followed != true, entityId) }
        }
    )
    if (!isKugou && artist.id > 0L) {
        MenuItem("复制歌手链接", icon = MelodiaIcons.Link, onClick = {
            dismiss()
            navigator.copyLink("$NETEASE_WEB/artist?id=${artist.id}")
        })
    }
}

@Composable
internal fun MenuScope.RadioMenuItems(radioId: Long, viewModel: SearchViewModel, dismiss: () -> Unit) {
    val navigator = LocalDesktopNavigator.current
    val subscribed by produceState<Boolean?>(null, radioId, navigator.isLoggedIn) {
        value = if (navigator.isLoggedIn) viewModel.isRadioSubscribed(radioId) else false
    }
    MenuItem("打开电台", icon = MelodiaIcons.Mic, onClick = {
        dismiss()
        navigator.openRadio(radioId)
    })
    MenuItem(
        if (subscribed == true) "取消订阅" else "订阅",
        icon = if (subscribed == true) MelodiaIcons.PersonRemove else MelodiaIcons.PersonAdd,
        enabled = subscribed != null,
        onClick = {
            dismiss()
            navigator.requireLogin { viewModel.setRadioSubscribed(radioId, subscribed != true) }
        }
    )
    MenuItem("复制电台链接", icon = MelodiaIcons.Link, onClick = {
        dismiss()
        navigator.copyLink("$NETEASE_WEB/djradio?id=$radioId")
    })
}

@Composable
internal fun MenuScope.ProgramMenuItems(
    program: PodcastProgram,
    viewModel: SearchViewModel,
    onPlay: () -> Unit,
    dismiss: () -> Unit
) {
    val navigator = LocalDesktopNavigator.current
    MenuItem("播放", icon = MelodiaIcons.Play, onClick = {
        dismiss()
        onPlay()
    })
    MenuItem("下一首播放", icon = MelodiaIcons.Queue, onClick = {
        dismiss()
        viewModel.addProgramToPlayNext(program)
    })
    if (program.radioId > 0) {
        MenuItem("打开电台", icon = MelodiaIcons.Mic, onClick = {
            dismiss()
            navigator.openRadio(program.radioId)
        })
    }
    MenuItem("复制节目链接", icon = MelodiaIcons.Link, onClick = {
        dismiss()
        navigator.copyLink("$NETEASE_WEB/program?id=${program.id}")
    })
}

// 外部平台歌曲没有网易云 id，不提供喜欢、下载；收藏到歌单只存本机
@Composable
internal fun MenuScope.ExternalTrackMenuItems(
    track: ExternalTrack,
    viewModel: SearchViewModel,
    actions: TrackActions,
    onPlay: () -> Unit,
    dismiss: () -> Unit
) {
    val navigator = LocalDesktopNavigator.current
    MenuItem("播放", icon = MelodiaIcons.Play, onClick = {
        dismiss()
        onPlay()
    })
    MenuItem("下一首播放", icon = MelodiaIcons.Queue, onClick = {
        dismiss()
        viewModel.addExternalToPlayNext(track)
    })
    val asTrack = track.toPlaylistTrack()
    if (navigator.isLoggedIn) {
        SubMenuItem("收藏到歌单", icon = MelodiaIcons.PlaylistAdd, onOpen = { actions.onPrepareCollect(asTrack) }) {
            CollectSubmenuContent(asTrack, actions, dismiss)
        }
    } else {
        MenuItem("收藏到歌单", icon = MelodiaIcons.PlaylistAdd, onClick = {
            dismiss()
            navigator.showMessage("请先登录账号")
        })
    }
    MenuDivider()
    MenuItem("在网易云中搜索", icon = MelodiaIcons.Search, onClick = {
        dismiss()
        viewModel.searchOnNetease(track)
    })
    MenuItem("复制歌曲信息", icon = MelodiaIcons.Copy, onClick = {
        dismiss()
        val ok = copyTextToClipboard(songInfoText(track.name, track.artists))
        navigator.showMessage(if (ok) "已复制歌曲信息" else "复制失败")
    })
}
