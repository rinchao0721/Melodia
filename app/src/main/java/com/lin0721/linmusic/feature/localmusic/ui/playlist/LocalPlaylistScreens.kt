package com.lin0721.linmusic.feature.localmusic.ui.playlist

import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.components.rememberDragReorderState
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.CreatePlaylistDialog
import com.lin0721.linmusic.core.ui.components.EmptyState
import com.lin0721.linmusic.core.ui.components.CoverPreviewBounds
import com.lin0721.linmusic.core.ui.components.LocalCoverPreview
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.toCoverPreviewBounds
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.SecondaryScreenScaffold
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.feature.library.ui.LibrarySpecialCover
import com.lin0721.linmusic.feature.library.ui.SpecialCoverKind
import com.lin0721.linmusic.feature.localmusic.domain.LocalPlaylist
import com.lin0721.linmusic.feature.localmusic.domain.LocalTrack
import com.lin0721.linmusic.feature.localmusic.ui.LocalLibraryStateGate
import com.lin0721.linmusic.feature.localmusic.ui.LocalMusicNavigation
import com.lin0721.linmusic.feature.localmusic.ui.LocalMusicViewModel
import com.lin0721.linmusic.feature.localmusic.ui.LocalTrackActionsHost
import com.lin0721.linmusic.feature.localmusic.ui.components.LocalCover
import com.lin0721.linmusic.feature.localmusic.ui.components.LocalHeroHeader
import com.lin0721.linmusic.feature.localmusic.ui.components.LocalPlayShuffleButtons
import com.lin0721.linmusic.feature.localmusic.ui.components.LocalTrackRow
import org.koin.androidx.compose.koinViewModel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.ArrowBack
import com.lin0721.linmusic.core.ui.icons.Close
import com.lin0721.linmusic.core.ui.icons.Drag
import com.lin0721.linmusic.core.ui.icons.Edit
import com.lin0721.linmusic.core.ui.icons.FolderOpen
import com.lin0721.linmusic.core.ui.icons.MoreVert
import com.lin0721.linmusic.core.ui.icons.Remove

private val PlaylistHeroCoverSize = 132.dp

@Composable
fun LocalPlaylistsScreen(
    navigation: LocalMusicNavigation,
    isRootTab: Boolean = false,
    viewModel: LocalMusicViewModel = koinViewModel()
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var showTopCreateMenu by remember { mutableStateOf(false) }
    var showEmptyCreateMenu by remember { mutableStateOf(false) }
    val folderPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri != null) viewModel.createPlaylistFromFolder(treeUri)
    }

    LaunchedEffect(Unit) {
        viewModel.ensureLikedPlaylist()
    }

    val strings = S.localMusic
    SecondaryScreenScaffold(
        title = strings.localPlaylistsTitle,
        onBack = navigation.onBack,
        showBack = !isRootTab,
        actions = {
            Box {
                MelodiaIconButton(onClick = { showTopCreateMenu = true }) {
                    Icon(MelodiaIcons.Plus, contentDescription = strings.newPlaylistAction, tint = MelodiaColors.TextPrimary)
                }
                CreatePlaylistDropdownMenu(
                    expanded = showTopCreateMenu,
                    onDismiss = { showTopCreateMenu = false },
                    onCreateEmpty = { showCreate = true },
                    onCreateFromFolder = { folderPickerLauncher.launch(null) }
                )
            }
        }
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LocalLibraryStateGate(viewModel) {
                if (playlists.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            EmptyState(
                                icon = MelodiaIcons.Queue,
                                title = strings.emptyPlaylistsTitle,
                                subtitle = strings.emptyPlaylistsSubtitle
                            )
                            Box {
                                MelodiaButton(onClick = { showEmptyCreateMenu = true }) {
                                    Text(strings.newPlaylistAction, color = MaterialTheme.colorScheme.onPrimary)
                                }
                                CreatePlaylistDropdownMenu(
                                    expanded = showEmptyCreateMenu,
                                    onDismiss = { showEmptyCreateMenu = false },
                                    onCreateEmpty = { showCreate = true },
                                    onCreateFromFolder = { folderPickerLauncher.launch(null) }
                                )
                            }
                        }
                    }
                    return@LocalLibraryStateGate
                }
                LazyColumn(contentPadding = PaddingValues(bottom = LocalBottomOverlayInset.current + MelodiaSpacing.md)) {
                    items(playlists, key = { it.id }) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressable(MelodiaPress.Row) { navigation.openPlaylist(playlist.id) }
                                .padding(horizontal = MelodiaSpacing.md, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LocalPlaylistEntryCover(playlist, 52.dp)
                            Spacer(Modifier.width(MelodiaSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.displayPlaylistName(playlist.isLiked, playlist.name),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.playlistListSubtitle(playlist.tracks.size, playlist.folderSources.size),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreatePlaylistDialog(
            onDismiss = { showCreate = false },
            onCreate = { viewModel.createPlaylist(it) },
            title = strings.newLocalPlaylistDialogTitle,
            confirmText = strings.createAction
        )
    }

    LocalTrackActionsHost(viewModel = viewModel, navigation = navigation)
}

@Composable
private fun CreatePlaylistDropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onCreateEmpty: () -> Unit,
    onCreateFromFolder: () -> Unit
) {
    val strings = S.localMusic
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(strings.createEmptyPlaylist) },
            onClick = {
                onDismiss()
                onCreateEmpty()
            }
        )
        DropdownMenuItem(
            text = { Text(strings.createFromFolder) },
            onClick = {
                onDismiss()
                onCreateFromFolder()
            }
        )
    }
}

@Composable
fun LocalPlaylistScreen(
    playlistId: Long,
    navigation: LocalMusicNavigation,
    viewModel: LocalMusicViewModel = koinViewModel()
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playingMediaId by viewModel.playingMediaId.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val playlist = playlists.firstOrNull { it.id == playlistId }
    var editing by rememberSaveable { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var removeSourceTarget by remember { mutableStateOf<String?>(null) }

    val strings = S.localMusic
    BackHandler(enabled = editing) { editing = false }

    Box(modifier = Modifier.fillMaxSize().background(MelodiaColors.PageFill)) {
        LocalLibraryStateGate(viewModel) {
            when {
                playlist == null -> MissingPlaylist(onBack = navigation.onBack)
                editing -> EditPlaylistContent(
                    playlist = playlist,
                    onCancel = { editing = false },
                    onDone = { ordered ->
                        viewModel.savePlaylistTracks(playlist.id, ordered)
                        editing = false
                    }
                )
                else -> LazyColumn(contentPadding = PaddingValues(bottom = LocalBottomOverlayInset.current + MelodiaSpacing.md)) {
                    item(key = "hero") {
                        LocalHeroHeader(
                            coverSourceUri = playlist.tracks.firstOrNull()?.uri,
                            onBack = navigation.onBack,
                            actions = {
                                if (playlist.tracks.isNotEmpty()) {
                                    MelodiaIconButton(onClick = { editing = true }) {
                                        Icon(MelodiaIcons.Edit, contentDescription = strings.editPlaylistTitle, tint = MelodiaColors.TextPrimary)
                                    }
                                }
                                if (!playlist.isSystem) {
                                    Box {
                                        MelodiaIconButton(onClick = { showMenu = true }) {
                                            Icon(MelodiaIcons.MoreVert, contentDescription = strings.moreDesc, tint = MelodiaColors.TextPrimary)
                                        }
                                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                            DropdownMenuItem(text = { Text(strings.renameAction) }, onClick = {
                                                showMenu = false
                                                showRename = true
                                            })
                                            DropdownMenuItem(text = { Text(strings.deletePlaylistAction, color = MaterialTheme.colorScheme.error) }, onClick = {
                                                showMenu = false
                                                confirmDelete = true
                                            })
                                        }
                                    }
                                }
                            }
                        ) { coverUrl ->
                            PlaylistHeroInfo(playlist, coverUrl)
                            if (playlist.tracks.isNotEmpty()) {
                                Spacer(Modifier.height(MelodiaSpacing.md))
                                LocalPlayShuffleButtons(
                                    onPlay = { viewModel.playTracks(playlist.tracks) },
                                    onShuffle = { viewModel.playTracks(playlist.tracks, shuffle = true) }
                                )
                            }
                        }
                    }
                    if (playlist.folderSources.isNotEmpty() && !playlist.isSystem) {
                        item(key = "folder_sources") {
                            PlaylistFolderSourcesSection(
                                folderSources = playlist.folderSources,
                                resolveName = viewModel::folderDisplayName,
                                onRemoveSource = { removeSourceTarget = it }
                            )
                        }
                    }
                    if (playlist.tracks.isEmpty()) {
                        item(key = "empty") {
                            EmptyState(
                                icon = MelodiaIcons.Queue,
                                title = strings.emptyPlaylistTracksTitle,
                                subtitle = if (playlist.isLiked) strings.emptyLikedPlaylistSubtitle else strings.emptyCustomPlaylistSubtitle,
                                modifier = Modifier.padding(top = MelodiaSpacing.xl)
                            )
                        }
                    }
                    items(playlist.tracks, key = { "track_${it.uri}" }) { track ->
                        LocalTrackRow(
                            track = track,
                            subtitle = strings.displayArtist(track.artist),
                            playingMediaId = playingMediaId,
                            isPlaying = isPlaying,
                            onClick = { viewModel.playTracks(playlist.tracks, start = track) },
                            onMoreClick = { coverUrl ->
                                viewModel.openTrackMenu(track, playlist.tracks, coverUrl, playlistId = playlist.id)
                            }
                        )
                    }
                }
            }
        }
    }

    LocalTrackActionsHost(viewModel = viewModel, navigation = navigation)

    if (showRename && playlist != null) {
        CreatePlaylistDialog(
            onDismiss = { showRename = false },
            onCreate = { viewModel.renamePlaylist(playlist.id, it) },
            title = strings.renamePlaylistDialogTitle,
            confirmText = S.common.save,
            initialName = playlist.name
        )
    }

    if (confirmDelete && playlist != null) {
        val importedCount = remember(playlist.id, playlist.folderSources) {
            viewModel.countOrphanImportedTracks(playlist.id, playlist.folderSources)
        }
        val deleteMessage = strings.deletePlaylistMessage(
            strings.displayPlaylistName(playlist.isLiked, playlist.name),
            importedCount
        )
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            title = { Text(strings.deletePlaylistAction, fontWeight = FontWeight.Bold) },
            text = { Text(deleteMessage) },
            confirmButton = {
                MelodiaTextButton(onClick = {
                    confirmDelete = false
                    viewModel.deletePlaylist(playlist)
                    navigation.onBack()
                }) {
                    Text(S.common.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                MelodiaTextButton(onClick = { confirmDelete = false }) { Text(S.common.cancel, color = MaterialTheme.colorScheme.onSurface) }
            }
        )
    }

    if (removeSourceTarget != null && playlist != null) {
        val target = removeSourceTarget!!
        val folderName = remember(target) { viewModel.folderDisplayName(target) }
        val importedCount = remember(playlist.id, target) {
            viewModel.countOrphanImportedTracks(playlist.id, listOf(target))
        }
        val removeMessage = strings.removeFolderSourceMessage(
            strings.displayPlaylistName(playlist.isLiked, playlist.name),
            folderName,
            importedCount
        )
        AlertDialog(
            onDismissRequest = { removeSourceTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            title = { Text(strings.removeFolderSourceTitle, fontWeight = FontWeight.Bold) },
            text = { Text(removeMessage) },
            confirmButton = {
                MelodiaTextButton(onClick = {
                    removeSourceTarget = null
                    viewModel.removeFolderSource(playlist.id, target)
                }) {
                    Text(strings.removeAction, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                MelodiaTextButton(onClick = { removeSourceTarget = null }) { Text(S.common.cancel, color = MaterialTheme.colorScheme.onSurface) }
            }
        )
    }
}

@Composable
private fun PlaylistFolderSourcesSection(
    folderSources: List<String>,
    resolveName: (String) -> String,
    onRemoveSource: (String) -> Unit
) {
    val strings = S.localMusic
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = strings.folderSourcesTitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        folderSources.forEach { source ->
            val name = remember(source) { resolveName(source) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MelodiaColors.Surface)
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = MelodiaIcons.FolderOpen,
                    contentDescription = null,
                    tint = MelodiaColors.Accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                MelodiaIconButton(onClick = { onRemoveSource(source) }) {
                    Icon(
                        imageVector = MelodiaIcons.Close,
                        contentDescription = strings.removeFolderSourceDesc,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistHeroInfo(playlist: LocalPlaylist, coverUrl: String?) {
    val strings = S.localMusic
    val displayName = strings.displayPlaylistName(playlist.isLiked, playlist.name)
    val coverPreview = LocalCoverPreview.current
    val haptic = LocalHapticFeedback.current
    var coverBounds by remember { mutableStateOf<CoverPreviewBounds?>(null) }
    // 1~3 首显示单封面时才允许查看大图，4 首以上为拼图
    val singleCoverUrl = coverUrl?.takeIf { it.isNotBlank() && playlist.tracks.size in 1..3 }
    Row(verticalAlignment = Alignment.Bottom) {
        LocalPlaylistEntryCover(
            playlist = playlist,
            size = PlaylistHeroCoverSize,
            modifier = Modifier
                .onGloballyPositioned { coverBounds = it.toCoverPreviewBounds() }
                .then(
                    if (singleCoverUrl != null) {
                        Modifier.pointerInput(singleCoverUrl, displayName) {
                            detectTapGestures(
                                onLongPress = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    coverPreview.open(singleCoverUrl, displayName, coverBounds)
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        )
        Spacer(Modifier.width(MelodiaSpacing.md))
        Column {
            Text(
                text = displayName,
                color = MelodiaColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            val minutes = playlist.tracks.sumOf { it.durationMs } / 60_000
            Text(
                text = listOfNotNull(
                    strings.localPlaylistsTitle,
                    strings.songCount(playlist.tracks.size),
                    minutes.takeIf { it > 0 }?.let { strings.durationMinutes(it) }
                ).joinToString(" · "),
                color = MelodiaColors.TextPrimary.copy(alpha = 0.7f),
                fontSize = 13.sp,
                modifier = Modifier.padding(top = MelodiaSpacing.xs)
            )
        }
    }
}

// 改动只存在本地副本，"完成"才写库
@Composable
private fun EditPlaylistContent(
    playlist: LocalPlaylist,
    onCancel: () -> Unit,
    onDone: (List<LocalTrack>) -> Unit
) {
    val strings = S.localMusic
    var working by remember(playlist.id) { mutableStateOf(playlist.tracks) }
    val listState = rememberLazyListState()
    val reorder = rememberDragReorderState(listState) { from, to ->
        working = working.toMutableList().apply { add(to, removeAt(from)) }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = MelodiaSpacing.xs, vertical = MelodiaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MelodiaIconButton(onClick = onCancel) {
                Icon(MelodiaIcons.Close, contentDescription = strings.discardChangesDesc, tint = MelodiaColors.TextPrimary)
            }
            Text(
                text = strings.editPlaylistTitle,
                color = MelodiaColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(start = MelodiaSpacing.xs)
            )
            MelodiaTextButton(onClick = { onDone(working) }) {
                Text(strings.doneAction, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = strings.dragToReorderHint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.xs)
        )
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = LocalBottomOverlayInset.current + MelodiaSpacing.md),
            modifier = Modifier.weight(1f)
        ) {
            items(working, key = { it.uri.toString() }) { track ->
                val key = track.uri.toString()
                val dragging = reorder.draggingKey == key
                Row(
                    modifier = Modifier
                        .then(if (dragging) Modifier.zIndex(1f) else if (LocalUiMotion.current.enabled) Modifier.animateItem() else Modifier)
                        .graphicsLayer { translationY = if (dragging) reorder.dragOffset else 0f }
                        .fillMaxWidth()
                        .background(if (dragging) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .padding(start = MelodiaSpacing.xs, end = MelodiaSpacing.xs, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MelodiaIconButton(onClick = { working = working.filterNot { it.uri == track.uri } }) {
                        Icon(
                            MelodiaIcons.Remove,
                            contentDescription = strings.removeTrackFromPlaylistDesc(track.title),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    LocalCover(sourceUri = track.uri, size = 44.dp, shape = RoundedCornerShape(6.dp))
                    Spacer(Modifier.width(MelodiaSpacing.sm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(strings.displayArtist(track.artist), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .pointerInput(key) {
                                detectDragGestures(
                                    onDragStart = { reorder.start(key) },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        reorder.drag(amount.y)
                                    },
                                    onDragEnd = { reorder.end() },
                                    onDragCancel = { reorder.end() }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(MelodiaIcons.Drag, contentDescription = strings.dragReorderDesc, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingPlaylist(onBack: () -> Unit) {
    val strings = S.localMusic
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        MelodiaIconButton(onClick = onBack, modifier = Modifier.padding(MelodiaSpacing.xs)) {
            Icon(MelodiaIcons.ArrowBack, contentDescription = strings.backDesc, tint = MelodiaColors.TextPrimary)
        }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(icon = MelodiaIcons.Queue, title = strings.playlistNotFoundTitle)
        }
    }
}

// 「我喜欢的音乐」用统一的喜欢封面，其余按歌曲拼图
@Composable
private fun LocalPlaylistEntryCover(playlist: LocalPlaylist, size: Dp, modifier: Modifier = Modifier) {
    if (playlist.isLiked) {
        LibrarySpecialCover(kind = SpecialCoverKind.Liked, modifier = Modifier.size(size))
    } else {
        LocalPlaylistCover(tracks = playlist.tracks, size = size, modifier = modifier)
    }
}
