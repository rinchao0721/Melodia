package com.lin0721.linmusic.desktop.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.lin0721.linmusic.core.download.toDownloadTrackInfo
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.share.ShareCardKind
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.components.CoverPreviewRequest
import com.lin0721.linmusic.desktop.ui.navigation.DesktopRoute

// 把应用状态与下载能力包装成页面使用的跳转与提示入口，缓存稳定实例避免触发全树重组
@Composable
internal fun desktopNavigator(
    state: DesktopAppState,
    deps: DesktopAppDependencies,
    isLoggedIn: Boolean,
    downloadLevel: String,
    defaultPlaylistPrivate: Boolean,
    isKugouLoggedIn: Boolean = false,
    isKugouEnabled: Boolean = false,
    browsePlatform: MusicPlatform = MusicPlatform.NETEASE
): DesktopNavigator = remember(
    state,
    deps,
    isLoggedIn,
    downloadLevel,
    defaultPlaylistPrivate,
    isKugouLoggedIn,
    isKugouEnabled,
    browsePlatform
) {
    val downloadAt: (Track, String) -> Unit = { track, level ->
        deps.downloader.enqueueSingle(
            track.toDownloadTrackInfo(),
            level
        )
        state.showMessage(AppI18n.current.playlist.toastAddedToDownloadQueue)
    }
    DesktopNavigator(
        isLoggedIn = isLoggedIn,
        isKugouLoggedIn = isKugouLoggedIn,
        isKugouEnabled = isKugouEnabled,
        browsePlatform = browsePlatform,
        openArtist = { id, name -> state.navigate(DesktopRoute.Artist(id, name)) },
        openArtistEntity = state::openArtistEntity,
        openPlaylist = { id, name -> state.navigate(DesktopRoute.Playlist(id, name)) },
        openPlaylistEntity = state::openPlaylistEntity,
        openLocalPlaylist = state::openLocalPlaylist,
        openHome = state::goHomeAll,
        openDailyRecommend = state::openDailyRecommend,
        openAlbum = { id, name -> state.navigate(DesktopRoute.Playlist(id, name, isAlbum = true)) },
        openRadio = { id -> state.navigate(DesktopRoute.Radio(id)) },
        openProfile = { uid -> state.navigate(DesktopRoute.Profile(uid)) },
        openFollowList = { uid, mode -> state.navigate(DesktopRoute.FollowList(uid, mode)) },
        openPodcastSubscribed = { state.navigate(DesktopRoute.PodcastSubscribed) },
        openPodcastToplist = { state.navigate(DesktopRoute.PodcastToplist) },
        openPodcastCategory = { id, name -> state.navigate(DesktopRoute.PodcastCategory(id, name)) },
        openLogin = { state.showLogin = true },
        openKugouLogin = {
            state.kugouLoginAddAccount = false
            state.showKugouLogin = true
        },
        downloadLevel = downloadLevel,
        defaultPlaylistPrivate = defaultPlaylistPrivate,
        downloadTrackAt = downloadAt,
        showMessage = state::showMessage,
        goBack = state::popBack,
        toggleCommentsPanel = state::toggleCommentsPanel,
        isCommentsPanelOpen = state::isCommentsPanelOpen,
        openShareCard = { kind -> state.shareCardTarget = DesktopAppState.ShareCardTarget(kind) },
        openSongShareCard = { song -> state.shareCardTarget = DesktopAppState.ShareCardTarget(ShareCardKind.SONG, song) },
        openCollectionShareCard = { info -> state.collectionShareTarget = info },
        openListenTogether = { state.navigate(DesktopRoute.ListenTogether) },
        checkListenTogetherOpen = { state.backStack.current == DesktopRoute.ListenTogether },
        openMessages = { peerUid, peerName, peerAvatar ->
            if (isLoggedIn) {
                state.navigate(DesktopRoute.Messages(peerUid, peerName, peerAvatar))
            } else {
                state.showMessage(AppI18n.current.playlist.toastLoginRequired)
                state.showLogin = true
            }
        },
        openCloud = state::openCloud,
        openCoverPreview = { url, title, bounds ->
            if (!url.isNullOrBlank()) state.coverPreview = CoverPreviewRequest(url, title, bounds)
        }
    )
}
