package com.lin0721.linmusic.desktop.ui.local

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.localmusic.data.LocalSearch
import com.lin0721.linmusic.core.localmusic.data.LocalSearchResult
import com.lin0721.linmusic.core.localmusic.domain.LocalAlbum
import com.lin0721.linmusic.core.localmusic.domain.LocalArtist
import com.lin0721.linmusic.core.localmusic.domain.LocalLibraryIndex
import com.lin0721.linmusic.core.localmusic.domain.LocalPlaylist
import com.lin0721.linmusic.core.localmusic.domain.LocalTrack
import com.lin0721.linmusic.core.localmusic.ui.LocalFolderNode
import com.lin0721.linmusic.core.localmusic.ui.LocalFolderTree
import com.lin0721.linmusic.core.localmusic.ui.LocalTrackSortOrder
import com.lin0721.linmusic.core.localmusic.ui.ResumePlaybackInfo
import com.lin0721.linmusic.core.localmusic.ui.filterDownloadTracks
import com.lin0721.linmusic.core.localmusic.ui.resolveResumePlayback
import com.lin0721.linmusic.core.localmusic.ui.sortLocalTracks
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.QueueState
import com.lin0721.linmusic.desktop.data.local.LocalLibraryRepository
import com.lin0721.linmusic.desktop.data.local.toDesktopTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class LocalLibraryNav(private val labelProvider: () -> String) {
    SONGS({ AppI18n.current.explore.music.songsTitle }),
    ALBUMS({ AppI18n.current.common.linkTypeAlbum }),
    ARTISTS({ AppI18n.current.common.linkTypeArtist }),
    FOLDERS({ AppI18n.current.localMusic.tabFolders }),
    DOWNLOADS({ AppI18n.current.common.download });

    val label: String get() = labelProvider()
}

enum class LocalLibraryFilter(private val labelProvider: () -> String) {
    PLAYLIST({ AppI18n.current.common.linkTypePlaylist }),
    ALBUM({ AppI18n.current.common.linkTypeAlbum }),
    ARTIST({ AppI18n.current.common.linkTypeArtist }),
    FOLDER({ AppI18n.current.localMusic.tabFolders });

    val label: String get() = labelProvider()
}

enum class LocalLibrarySortOrder(private val labelProvider: () -> String) {
    RECENTLY_ADDED({ AppI18n.current.localMusic.sortDateDesc }),
    NAME({ AppI18n.current.desktop.nameLabel }),
    CUSTOM({ AppI18n.current.desktop.themeCustomTooltip });

    val label: String get() = labelProvider()
}

// 桌面本地模式曲库状态与操作协调
class LocalLibraryDesktopViewModel(
    private val localLibrary: LocalLibraryRepository,
    private val controller: PlaybackController
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _selectedNav = MutableStateFlow(LocalLibraryNav.SONGS)
    val selectedNav: StateFlow<LocalLibraryNav> = _selectedNav.asStateFlow()

    private val _sortOrder = MutableStateFlow(LocalTrackSortOrder.DATE_DESC)
    val sortOrder: StateFlow<LocalTrackSortOrder> = _sortOrder.asStateFlow()

    private val _selectedFolderPath = MutableStateFlow("")
    val selectedFolderPath: StateFlow<String> = _selectedFolderPath.asStateFlow()

    private val _selectedAlbum = MutableStateFlow<LocalAlbum?>(null)
    val selectedAlbum: StateFlow<LocalAlbum?> = _selectedAlbum.asStateFlow()

    private val _selectedArtist = MutableStateFlow<LocalArtist?>(null)
    val selectedArtist: StateFlow<LocalArtist?> = _selectedArtist.asStateFlow()

    private val _sidebarFilter = MutableStateFlow<LocalLibraryFilter?>(null)
    val sidebarFilter: StateFlow<LocalLibraryFilter?> = _sidebarFilter.asStateFlow()

    private val _sidebarQuery = MutableStateFlow("")
    val sidebarQuery: StateFlow<String> = _sidebarQuery.asStateFlow()

    private val _sidebarSortOrder = MutableStateFlow(LocalLibrarySortOrder.RECENTLY_ADDED)
    val sidebarSortOrder: StateFlow<LocalLibrarySortOrder> = _sidebarSortOrder.asStateFlow()

    val index: StateFlow<LocalLibraryIndex> = localLibrary.sharedLibrary.observeIndex()
        .stateIn(scope, SharingStarted.Eagerly, LocalLibraryIndex(emptyList(), emptyList(), emptyList(), emptyList()))

    val playlists: StateFlow<List<LocalPlaylist>> = localLibrary.sharedPlaylists.observePlaylists()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val likedLocations: StateFlow<Set<String>> = localLibrary.likedLocations

    val nowPlaying = controller.nowPlaying

    val sortedTracks: StateFlow<List<LocalTrack>> = combine(index, _sortOrder) { idx, order ->
        sortLocalTracks(idx.tracks, order)
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val downloadTracks: StateFlow<List<LocalTrack>> = combine(index, _sortOrder) { idx, order ->
        sortLocalTracks(filterDownloadTracks(idx.tracks), order)
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val folderTree: StateFlow<LocalFolderNode> = index.map { idx ->
        LocalFolderTree.buildTree(idx.tracks)
    }.stateIn(scope, SharingStarted.Eagerly, LocalFolderTree.buildTree(emptyList()))

    val resumeInfo: StateFlow<ResumePlaybackInfo?> = combine(controller.queue, controller.currentIndex) { queue, idx ->
        resolveResumePlayback(QueueState(queue, idx))
    }.stateIn(scope, SharingStarted.Eagerly, null)

    fun selectNav(nav: LocalLibraryNav) {
        _selectedNav.value = nav
        if (nav != LocalLibraryNav.ALBUMS) _selectedAlbum.value = null
        if (nav != LocalLibraryNav.ARTISTS) _selectedArtist.value = null
    }

    fun setSortOrder(order: LocalTrackSortOrder) {
        _sortOrder.value = order
    }

    fun selectFolder(path: String) {
        _selectedFolderPath.value = path
    }

    fun selectAlbum(album: LocalAlbum?) {
        _selectedAlbum.value = album
    }

    fun selectArtist(artist: LocalArtist?) {
        _selectedArtist.value = artist
    }

    fun toggleSidebarFilter(filter: LocalLibraryFilter) {
        _sidebarFilter.value = if (_sidebarFilter.value == filter) null else filter
    }

    fun updateSidebarQuery(query: String) {
        _sidebarQuery.value = query
    }

    fun setSidebarSortOrder(order: LocalLibrarySortOrder) {
        _sidebarSortOrder.value = order
    }

    fun rescan() {
        localLibrary.rescan()
    }

    fun coverUriOf(track: LocalTrack): String? = localLibrary.coverUri(track.toDesktopTrack())

    fun searchLocal(query: String): LocalSearchResult = LocalSearch.search(query, index.value)

    fun shuffleAll(tracks: List<LocalTrack>) {
        if (tracks.isEmpty()) return
        val shuffled = tracks.shuffled()
        controller.playQueue(shuffled.map(::toQueueItem), 0)
    }

    fun playTracks(tracks: List<LocalTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        controller.playQueue(tracks.map(::toQueueItem), startIndex.coerceIn(0, tracks.lastIndex))
    }

    fun addTracksToPlayNext(tracks: List<LocalTrack>) {
        if (tracks.isEmpty()) return
        controller.addToPlayNext(tracks.map(::toQueueItem))
    }

    fun resumeLastQueue() {
        val queue = controller.queue.value
        if (queue.isEmpty()) return
        val index = controller.currentIndex.value.coerceIn(0, queue.lastIndex)
        controller.playQueue(queue, index)
    }

    fun reorderPlaylists(orderedIds: List<Long>) {
        scope.launch {
            localLibrary.sharedPlaylists.reorderPlaylists(orderedIds)
        }
    }

    fun createPlaylist(name: String, folder: File?, onCreated: (Long) -> Unit) {
        scope.launch {
            onCreated(localLibrary.createPlaylist(name, folder))
        }
    }

    fun renamePlaylist(id: Long, name: String) {
        localLibrary.rename(id, name)
    }

    fun setPinned(id: Long, pinned: Boolean) {
        localLibrary.setPinned(id, pinned)
    }

    fun deletePlaylist(id: Long) {
        localLibrary.removePlaylist(id)
    }

    fun addTrackToPlaylist(playlistId: Long, track: LocalTrack) {
        scope.launch {
            localLibrary.sharedPlaylists.addTracks(playlistId, listOf(track.location))
        }
    }

    fun isLiked(track: LocalTrack, liked: Set<String>): Boolean =
        localLibrary.isLiked(track.path ?: track.location, liked)

    fun toggleLiked(track: LocalTrack) {
        localLibrary.toggleLiked(track.path ?: track.location)
    }

    fun openLikedPlaylist(onReady: (Long) -> Unit) {
        scope.launch {
            onReady(localLibrary.ensureLikedPlaylist())
        }
    }

    fun isDownloadedFile(track: LocalTrack): Boolean =
        localLibrary.isDownloadedFile(track.path ?: track.location)

    // 与歌单页共用同一套占位 id 与封面，保证按 songId 反查本地路径一致
    fun toQueueItem(track: LocalTrack): QueueItem = localLibrary.toQueueItem(track.toDesktopTrack())
}
