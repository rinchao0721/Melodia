package com.lin0721.linmusic.desktop.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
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
    showMessage(if (copyTextToClipboard(url)) AppI18n.current.player.share.linkCopiedToast else AppI18n.current.desktop.copyFailedToast)
}

private fun DesktopNavigator.requireLogin(action: () -> Unit) {
    if (isLoggedIn) action() else showMessage(AppI18n.current.playlist.toastLoginRequired)
}

private fun DesktopNavigator.requireCloudFor(isKugou: Boolean, action: () -> Unit) {
    if (isKugou) {
        if (isKugouEnabled && isKugouLoggedIn) action() else showMessage(AppI18n.current.search.loginKugouFirstToast)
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
    MenuItem(S.playlist.playDesc, icon = MelodiaIcons.Play, onClick = {
        dismiss()
        if (entityId != null) viewModel.playCollectionEntity(entityId, isAlbum)
        else viewModel.playCollection(id, isAlbum)
    })
    MenuItem(S.desktop.playAllNextAction, icon = MelodiaIcons.Queue, onClick = {
        dismiss()
        if (entityId != null) viewModel.addCollectionEntityToPlayNext(entityId, isAlbum)
        else viewModel.addCollectionToPlayNext(id, isAlbum)
    })
    if (!isAlbum) {
        MenuItem(S.desktop.collectPlaylistAction, icon = MelodiaIcons.PlaylistAdd, onClick = {
            dismiss()
            navigator.requireCloudFor(isKugou) {
                if (entityId != null) viewModel.subscribePlaylistEntity(entityId)
                else viewModel.subscribePlaylist(id)
            }
        })
    }
    if (!isKugou && id > 0L) {
        DownloadQualitySubMenu(
            onDismissParent = dismiss,
            onSelectQuality = { level -> viewModel.downloadCollection(id, isAlbum, level) }
        )
    }
    val artists = albumArtists.filter { it.id > 0L || entityIds.containsKey("artist_${it.id}") }
    if (isAlbum && artists.isNotEmpty()) {
        MenuDivider()
        if (artists.size > 1) {
            SubMenuItem(S.desktop.viewArtistAction, icon = MelodiaIcons.Person) {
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
            MenuItem(S.desktop.viewArtistAction, icon = MelodiaIcons.Person, onClick = {
                dismiss()
                if (artistEid != null) navigator.openArtistEntity(artistEid, artist.name)
                else navigator.openArtist(artist.id, artist.name)
            })
        }
    }
    if (!isKugou && id > 0L) {
        MenuItem(if (isAlbum) S.desktop.copyAlbumLink else S.desktop.copyPlaylistLink, icon = MelodiaIcons.Link, onClick = {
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
    MenuItem(S.desktop.openArtistAction, icon = MelodiaIcons.Person, onClick = {
        dismiss()
        if (entityId != null) navigator.openArtistEntity(entityId, artist.name)
        else navigator.openArtist(artist.id, artist.name)
    })
    MenuItem(
        if (followed == true) S.desktop.unfollowAction else S.artist.followButton,
        icon = if (followed == true) MelodiaIcons.PersonRemove else MelodiaIcons.PersonAdd,
        enabled = followed != null,
        onClick = {
            dismiss()
            navigator.requireCloudFor(isKugou) { viewModel.setArtistFollowed(artist.id, followed != true, entityId) }
        }
    )
    if (!isKugou && artist.id > 0L) {
        MenuItem(S.desktop.copyArtistLink, icon = MelodiaIcons.Link, onClick = {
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
    MenuItem(S.desktop.openRadioAction, icon = MelodiaIcons.Mic, onClick = {
        dismiss()
        navigator.openRadio(radioId)
    })
    MenuItem(
        if (subscribed == true) S.desktop.unsubscribeAction else S.podcast.subscribeLabel,
        icon = if (subscribed == true) MelodiaIcons.PersonRemove else MelodiaIcons.PersonAdd,
        enabled = subscribed != null,
        onClick = {
            dismiss()
            navigator.requireLogin { viewModel.setRadioSubscribed(radioId, subscribed != true) }
        }
    )
    MenuItem(S.desktop.copyRadioLink, icon = MelodiaIcons.Link, onClick = {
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
    MenuItem(S.playlist.playDesc, icon = MelodiaIcons.Play, onClick = {
        dismiss()
        onPlay()
    })
    MenuItem(S.playlist.playNext, icon = MelodiaIcons.Queue, onClick = {
        dismiss()
        viewModel.addProgramToPlayNext(program)
    })
    if (program.radioId > 0) {
        MenuItem(S.desktop.openRadioAction, icon = MelodiaIcons.Mic, onClick = {
            dismiss()
            navigator.openRadio(program.radioId)
        })
    }
    MenuItem(S.desktop.copyProgramLink, icon = MelodiaIcons.Link, onClick = {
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
    MenuItem(S.playlist.playDesc, icon = MelodiaIcons.Play, onClick = {
        dismiss()
        onPlay()
    })
    MenuItem(S.playlist.playNext, icon = MelodiaIcons.Queue, onClick = {
        dismiss()
        viewModel.addExternalToPlayNext(track)
    })
    val asTrack = track.toPlaylistTrack()
    if (navigator.isLoggedIn) {
        SubMenuItem(S.playlist.collectToPlaylist, icon = MelodiaIcons.PlaylistAdd, onOpen = { actions.onPrepareCollect(asTrack) }) {
            CollectSubmenuContent(asTrack, actions, dismiss)
        }
    } else {
        MenuItem(S.playlist.collectToPlaylist, icon = MelodiaIcons.PlaylistAdd, onClick = {
            dismiss()
            navigator.showMessage(AppI18n.current.playlist.toastLoginRequired)
        })
    }
    MenuDivider()
    MenuItem(S.search.searchInNetease, icon = MelodiaIcons.Search, onClick = {
        dismiss()
        viewModel.searchOnNetease(track)
    })
    MenuItem(S.desktop.copySongInfo, icon = MelodiaIcons.Copy, onClick = {
        dismiss()
        val ok = copyTextToClipboard(songInfoText(track.name, track.artists))
        navigator.showMessage(if (ok) AppI18n.current.desktop.copiedSongInfoToast else AppI18n.current.desktop.copyFailedToast)
    })
}
