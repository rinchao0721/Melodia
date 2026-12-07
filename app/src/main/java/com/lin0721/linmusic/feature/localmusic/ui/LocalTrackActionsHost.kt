package com.lin0721.linmusic.feature.localmusic.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.LoginBottomSheet
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.components.PlaylistCollectSheet
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.components.WebViewLoginScreen
import com.lin0721.linmusic.core.ui.theme.ScreenSlideDurationMs
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.localmusic.domain.LocalTrack
import com.lin0721.linmusic.feature.localmusic.domain.LocalTrackSource
import com.lin0721.linmusic.feature.localmusic.ui.components.rememberLocalCoverUrl
import com.lin0721.linmusic.feature.localmusic.ui.playlist.LocalPlaylistPickerSheet
import com.lin0721.linmusic.feature.playlist.ui.OptionRow
import com.lin0721.linmusic.feature.playlist.ui.PlaylistSongOptionsSheet
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.Edit
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.PlaylistRemove
import com.lin0721.linmusic.core.ui.icons.Info

// 同时负责投递 toast，每个本地页挂一个即可
@Composable
fun LocalTrackActionsHost(
    viewModel: LocalMusicViewModel,
    navigation: LocalMusicNavigation
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val likedSongIds by viewModel.likedSongIds.collectAsStateWithLifecycle()
    val likedLocations by viewModel.likedLocations.collectAsStateWithLifecycle()
    val collectState by viewModel.collectState.collectAsStateWithLifecycle()
    val isLocalMode by viewModel.isLocalMode.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val pickerTracks by viewModel.playlistPickerTracks.collectAsStateWithLifecycle()
    var deleteTarget by remember { mutableStateOf<LocalTrack?>(null) }
    var collectSongId by remember { mutableStateOf<Long?>(null) }
    var shareTarget by remember { mutableStateOf<com.lin0721.linmusic.core.model.Track?>(null) }
    var showLoginSheet by remember { mutableStateOf(false) }
    var showWebViewLogin by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collect { ToastManager.showToast(it) }
    }

    LaunchedEffect(showWebViewLogin) {
        navigation.onLoginScreenVisibilityChanged(showWebViewLogin)
    }

    shareTarget?.let { target ->
        com.lin0721.linmusic.feature.player.share.TrackShareCardSheet(
            track = target,
            isNetease = target.id > 0L,
            onDismiss = { shareTarget = null },
            onNavigateToPrivateChat = navigation.openPrivateChat
        )
    }

    val strings = S.localMusic
    val state = uiState as? LocalMusicUiState.Success ?: return

    when (val menu = state.menuState) {
        null -> Unit

        is LocalMusicMenuState.Matched -> {
            val track = menu.track
            val fullTrack = menu.fullTrack
            val isMatchedLiked = if (isLocalMode) track.uri.toString() in likedLocations else fullTrack.id in likedSongIds
            PlaylistSongOptionsSheet(
                track = fullTrack,
                isLiked = isMatchedLiked,
                isLoggedIn = !isLocalMode && userProfile != null,
                requireLoginForLike = !isLocalMode,
                onDismiss = { viewModel.closeTrackMenu() },
                onAddToPlayNext = { viewModel.addTrackToPlayNext(it) },
                onToggleLike = { songId, like ->
                    if (isLocalMode) viewModel.toggleLiked(track) else viewModel.toggleLikeSong(songId, like)
                },
                onCollectClick = { songId ->
                    if (isLocalMode) {
                        viewModel.openPlaylistPicker(listOf(track))
                    } else {
                        collectSongId = songId
                        viewModel.prepareCollectDialog(songId)
                    }
                },
                onArtistClick = { id ->
                    if (isLocalMode) navigation.openArtist(track.artist) else navigation.openOnlineArtist(id)
                },
                onAlbumClick = { id ->
                    if (!isLocalMode) navigation.openOnlineAlbum(id)
                },
                onRequireLogin = { showLoginSheet = true },
                onShareClick = { shareTarget = it },
                extraOptions = {
                    OptionRow(icon = MelodiaIcons.PlaylistAdd, text = strings.optionAddToLocalPlaylist) {
                        viewModel.openPlaylistPicker(listOf(track))
                    }
                    menu.playlistId?.let { playlistId ->
                        OptionRow(icon = MelodiaIcons.PlaylistRemove, text = strings.optionRemoveFromPlaylist) {
                            viewModel.removeFromPlaylist(playlistId, track)
                        }
                    }
                    OptionRow(icon = MelodiaIcons.Edit, text = strings.optionEditTags) {
                        viewModel.closeTrackMenu()
                        navigation.openTagEditor(track.uri.toString())
                    }
                    OptionRow(icon = MelodiaIcons.Info, text = strings.optionViewDetails) {
                        viewModel.openDetail(track)
                    }
                    OptionRow(
                        icon = MelodiaIcons.Delete,
                        text = strings.optionDeleteLocalFile,
                        iconTint = MaterialTheme.colorScheme.error
                    ) {
                        viewModel.closeTrackMenu()
                        deleteTarget = track
                    }
                }
            )
        }

        is LocalMusicMenuState.Unmatched -> {
            val track = menu.track
            val fallbackCoverUrl = rememberLocalCoverUrl(track.uri)
            LocalTrackOptionsSheet(
                track = track,
                coverUrl = menu.coverUrl ?: fallbackCoverUrl,
                onDismiss = { viewModel.closeTrackMenu() },
                onPlayClick = { viewModel.playTracks(menu.queue, start = track) },
                onPlayNextClick = { viewModel.playNext(track) },
                onShareClick = { shareLocalTrackFile(context, track) },
                onEditTagsClick = {
                    viewModel.closeTrackMenu()
                    navigation.openTagEditor(track.uri.toString())
                },
                onDetailClick = { viewModel.openDetail(track) },
                onDeleteClick = { deleteTarget = track },
                onAddToPlaylistClick = { viewModel.openPlaylistPicker(listOf(track)) },
                isLiked = track.uri.toString() in likedLocations,
                onToggleLikeClick = { viewModel.toggleLiked(track) },
                onRemoveFromPlaylistClick = menu.playlistId?.let { playlistId -> { viewModel.removeFromPlaylist(playlistId, track) } }
            )
        }
    }

    pickerTracks?.let { tracks ->
        LocalPlaylistPickerSheet(
            tracks = tracks,
            playlists = playlists.filterNot { it.isSystem },
            onDismiss = { viewModel.closePlaylistPicker() },
            onCreate = { name -> viewModel.createPlaylist(name, tracks) },
            onToggleSingle = { playlist, track -> viewModel.togglePlaylistMembership(playlist, track) },
            onAddBatch = { playlist -> viewModel.addTracksToPlaylist(playlist, tracks) }
        )
    }

    state.detailTrack?.let { track ->
        LocalTrackDetailDialog(track = track, onDismiss = { viewModel.closeDetail() })
    }

    collectSongId?.let { songId ->
        PlaylistCollectSheet(
            songId = songId,
            collectState = collectState,
            onDismiss = { collectSongId = null },
            onSaveCollection = { id, items -> viewModel.savePlaylistCollection(id, items, silent = true) },
            onSaveNewCollection = { name, id -> viewModel.createPlaylistAndAddSong(name, id) }
        )
    }

    deleteTarget?.let { target ->
        val imported = target.source == LocalTrackSource.IMPORTED
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            title = { Text(if (imported) strings.removeTrackDialogTitle else strings.deleteFileDialogTitle, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (imported) strings.removeTrackDialogMessage(target.title)
                    else strings.deleteFileDialogMessage(target.title)
                )
            },
            confirmButton = {
                MelodiaTextButton(onClick = {
                    viewModel.deleteTrack(target)
                    deleteTarget = null
                }) {
                    Text(if (imported) strings.removeAction else S.common.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                MelodiaTextButton(onClick = { deleteTarget = null }) { Text(S.common.cancel, color = MaterialTheme.colorScheme.onSurface) }
            }
        )
    }

    if (showLoginSheet) {
        LoginBottomSheet(
            onDismiss = { showLoginSheet = false },
            onWebLogin = {
                showLoginSheet = false
                showWebViewLogin = true
            },
            onLoginSuccess = { cookies ->
                showLoginSheet = false
                viewModel.handleLoginSuccess(cookies)
            }
        )
    }

    AnimatedVisibility(
        visible = showWebViewLogin,
        enter = slideInVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeIn(uiTween(ScreenSlideDurationMs)),
        exit = slideOutVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeOut(uiTween(ScreenSlideDurationMs))
    ) {
        WebViewLoginScreen(
            onClose = { showWebViewLogin = false },
            onLoginSuccess = { cookies ->
                showWebViewLogin = false
                viewModel.handleLoginSuccess(cookies)
            }
        )
    }
}

private fun shareLocalTrackFile(context: Context, track: LocalTrack) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "audio/*"
        putExtra(Intent.EXTRA_STREAM, track.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, AppI18n.current.localMusic.shareTrackChooserTitle(track.title)))
}
