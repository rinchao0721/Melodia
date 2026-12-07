package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.LocalMusicStrings
import com.lin0721.linmusic.core.localmusic.domain.UNKNOWN_ALBUM_NAME
import com.lin0721.linmusic.core.localmusic.domain.UNKNOWN_ARTIST_NAME
import com.lin0721.linmusic.core.localmusic.ui.LocalLibraryTab
import com.lin0721.linmusic.core.localmusic.ui.LocalTrackSortOrder

private fun enTracks(count: Int) = if (count == 1) "1 track" else "$count tracks"
private fun enAlbums(count: Int) = if (count == 1) "1 album" else "$count albums"
private fun enFolders(count: Int) = if (count == 1) "1 folder" else "$count folders"

internal val EnLocalMusicStrings: LocalMusicStrings = object : LocalMusicStrings {
    override val libraryTitle = "Library"
    override val allSongsTitle = "All Tracks"
    override val downloadsTitle = "Downloads"
    override val artistsTitle = "Artists"
    override val albumsTitle = "Albums"
    override val tabSongs = "Tracks"
    override val tabAlbums = "Albums"
    override val tabArtists = "Artists"
    override val tabFolders = "Folders"

    override val sortDateDesc = "Recently Added"
    override val sortNameAsc = "By Name"
    override val sortSizeDesc = "By Size"
    override val sortDesc = "Sort"
    override val searchLibraryPlaceholder = "Search local tracks, albums, artists"
    override val searchSongsPlaceholder = "Search local files by title or artist"
    override val searchDesc = "Search"
    override val closeSearchDesc = "Close search"
    override val clearSearchDesc = "Clear"
    override val searchEmptyTitle = "No matches found"
    override val searchEmptySubtitle = "Try a different keyword"
    override val noMatchingResults = "No matching results"

    override val moreActionsDesc = "More options"
    override val moreDesc = "More"
    override val backDesc = "Back"
    override val actionScanLocalMusic = "Scan Local Music"
    override val actionImportAudioFiles = "Import Audio Files"
    override val actionImportPlaylist = "Import Playlist"
    override val actionScanFilterSettings = "Scan & Filter Settings"
    override val play = "Play"
    override val shuffle = "Shuffle"
    override val playAll = "Play All"
    override val shufflePlayDesc = "Shuffle"
    override val shufflePlayAllDesc = "Shuffle all"
    override val allAction = "All"
    override val playContextLocalMusic = "Local Music"

    override val unknownSong = "Unknown Track"
    override val unknownTrack = "Unknown Track"
    override val unknownArtist = "Unknown Artist"
    override val unknownAlbum = "Unknown Album"
    override val variousArtists = "Various Artists"
    override val unknownValue = "Unknown"
    override val allFolders = "All Folders"
    override val likedPlaylistName = "Liked Songs"

    override val permissionRequiredTitle = "Storage permission required"
    override val permissionDeniedSubtitle = "Enable storage access in system settings to scan and view audio files on your device"
    override val permissionPromptSubtitle = "Needed to scan and display audio files stored on your device"
    override val grantPermissionAction = "Grant Access"
    override val emptyNoLocalAudio = "No local audio files yet"
    override val emptyDownloadsTitle = "No downloaded songs"
    override val emptyDownloadsSubtitle = "Songs you download will appear here"
    override val artistMissingTitle = "No local tracks left for this artist"
    override val albumMissingTitle = "No local tracks left in this album"
    override val scanFailedError = "Failed to scan local music"

    override val optionPlayNext = "Play Next"
    override val optionLike = "Like"
    override val optionUnlike = "Unlike"
    override val optionAddToLocalPlaylist = "Add to Local Playlist"
    override val optionRemoveFromPlaylist = "Remove from Playlist"
    override val optionShareFile = "Share File"
    override val optionEditTags = "Edit Tags"
    override val optionViewDetails = "Details"
    override val optionDelete = "Delete"
    override val optionDeleteLocalFile = "Delete Local File"
    override val removeTrackDialogTitle = "Remove Track"
    override val deleteFileDialogTitle = "Delete File"
    override val removeAction = "Remove"

    override val sourceMelodiaDownload = "Melodia Download"
    override val sourceDeviceLocalFile = "Device Local File"
    override val detailArtistLabel = "Artist"
    override val detailAlbumLabel = "Album"
    override val detailFormatLabel = "Format"
    override val detailDurationLabel = "Duration"
    override val detailSizeLabel = "Size"
    override val detailSourceLabel = "Source"
    override val detailPathLabel = "Path"

    override val selectedDesc = "Selected"
    override val unselectedDesc = "Not selected"
    override val multiSelectDesc = "Multi-select"
    override val exitMultiSelectDesc = "Exit selection"
    override val deleteSelectedDesc = "Delete selected"
    override val batchProcessDialogTitle = "Batch Action"

    override val localPlaylistsTitle = "Local Playlists"
    override val newPlaylistAction = "New Playlist"
    override val emptyPlaylistsTitle = "Create your own playlist"
    override val emptyPlaylistsSubtitle = "You can also add tracks directly from any song's More menu."
    override val createEmptyPlaylist = "New Empty Playlist"
    override val createFromFolder = "Create from Folder"
    override val newLocalPlaylistDialogTitle = "New Local Playlist"
    override val createAction = "Create"
    override val createAndAddAction = "Create & Add"
    override val includedDesc = "Added"
    override val notIncludedDesc = "Not added"
    override val editPlaylistTitle = "Edit Playlist"
    override val renameAction = "Rename"
    override val renamePlaylistDialogTitle = "Rename Playlist"
    override val deletePlaylistAction = "Delete Playlist"
    override val emptyPlaylistTracksTitle = "No tracks in this playlist"
    override val emptyLikedPlaylistSubtitle = "Tap Like in a song's menu or the player screen."
    override val emptyCustomPlaylistSubtitle = "Choose \"Add to Local Playlist\" from a song's More menu."
    override val playlistNotFoundTitle = "Playlist not found or deleted"
    override val removeFolderSourceTitle = "Remove Folder Source"
    override val folderSourcesTitle = "Folder Sources"
    override val removeFolderSourceDesc = "Remove folder source"
    override val discardChangesDesc = "Discard changes"
    override val doneAction = "Done"
    override val dragToReorderHint = "Hold the handle on the right to reorder"
    override val dragReorderDesc = "Drag to reorder"

    override val scanSettingsTitle = "Scan Settings"
    override val filterGroupTitle = "Filters"
    override val ignoreShortAudioTitle = "Ignore Audio Shorter Than"
    override val ignoreShortAudioSubtitleDefault = "Skip ringtones, voice memos, and short clips"
    override val noFilterLabel = "Off"
    override val threeMinutesLabel = "3m"
    override val scanFoldersGroupTitle = "Scanned Folders"
    override val noScannedAudioFolders = "No audio folders scanned yet"
    override val authorizedFoldersGroupTitle = "Authorized Folders"
    override val importingLabel = "Importing…"
    override val addFolderTitle = "Add Folder"
    override val addFolderSubtitle = "Import songs and load matching .lrc lyrics"
    override val removeAuthorizedFolderTitle = "Remove Authorized Folder"

    override val tagEditorTitle = "Edit Tags"
    override val replaceCoverAction = "Change Cover"
    override val removeCoverAction = "Remove Cover"
    override val tagFieldTitle = "Title"
    override val tagFieldArtist = "Artist"
    override val tagFieldArtistHint = "Separate multiple artists with /"
    override val tagFieldAlbum = "Album"
    override val tagFieldAlbumArtist = "Album Artist"
    override val tagFieldYear = "Year"
    override val tagFieldTrackNumber = "Track Number"
    override val tagFieldLyrics = "Lyrics"
    override val tagReauthTitle = "Re-authorization Required"
    override val tagReauthMessage = "This track was imported. Re-select the file to grant write access."
    override val goAuthorizeAction = "Authorize"
    override val discardEditTitle = "Discard Changes?"
    override val discardEditMessage = "Are you sure you want to discard unsaved changes?"
    override val toastNoEditPermission = "Write permission not granted"
    override val toastTagSaved = "Saved"
    override val toastReadCoverFailed = "Failed to load cover image"
    override val errorTrackNotFound = "Track not found"
    override val errorCannotReadTags = "Unable to read tags from this file"
    override val toastAcquirePermissionFailed = "Failed to get permission"
    override val toastSelectSameFile = "Please select the same file"
    override val tagErrorCannotOpenFile = "Unable to open file"
    override val tagErrorUnsupportedFormat = "Failed to write; file format may not be supported"
    override val tagErrorNoWritePermission = "No write permission"
    override val tagErrorFileNotFound = "File not found"
    override val tagErrorWriteFailed = "Failed to write tags"
    override val tagValidationTitleEmpty = "Title cannot be empty"
    override val tagValidationYearInvalid = "Invalid year format"
    override val tagValidationTrackNumberInvalid = "Invalid track number"

    override val toastLoginSyncing = "Signed in. Syncing data…"
    override val toastAddedToPlayNext = "Added to play next"
    override val toastAddedToLiked = "Added to Liked Songs"
    override val toastRemovedFromLiked = "Removed from Liked Songs"
    override val toastOperationFailed = "Action failed"
    override val importFilesEmptyTip = "No valid audio files found"
    override val importFilesAllSkippedTip = "Selected tracks already exist and were skipped"
    override val importFolderEmptyTip = "No audio files found in this folder"
    override val importFolderAllSkippedTip = "All tracks in this folder already exist and were skipped"
    override val unknownError = "Unknown error"
    override val toastRemovedFromLocalMusic = "Removed from Local Music"
    override val toastDeleted = "Deleted"
    override val toastDeleteFailed = "Failed to delete"
    override val toastCreatePlaylistFailed = "Failed to create playlist"
    override val toastCreatePlaylistFromFolderFailed = "Failed to create playlist from folder"
    override val toastFolderSourceRemoved = "Folder source removed"
    override val toastRemoveFolderSourceFailed = "Failed to remove folder source"
    override val toastRenameFailed = "Failed to rename"
    override val toastDeletePlaylistFailed = "Failed to delete playlist"
    override val toastRemovedFromPlaylist = "Removed from playlist"
    override val toastSaveFailed = "Failed to save"
    override val toastRemoveFailed = "Failed to remove"

    override fun libraryTabLabel(tab: LocalLibraryTab) = when (tab) {
        LocalLibraryTab.SONGS -> tabSongs
        LocalLibraryTab.ALBUMS -> tabAlbums
        LocalLibraryTab.ARTISTS -> tabArtists
        LocalLibraryTab.FOLDERS -> tabFolders
    }

    override fun sortOrderLabel(order: LocalTrackSortOrder) = when (order) {
        LocalTrackSortOrder.DATE_DESC -> sortDateDesc
        LocalTrackSortOrder.NAME_ASC -> sortNameAsc
        LocalTrackSortOrder.SIZE_DESC -> sortSizeDesc
    }

    override fun displayArtist(raw: String): String = when {
        raw.isBlank() || raw == UNKNOWN_ARTIST_NAME -> unknownArtist
        raw == "多位歌手" -> variousArtists
        else -> raw
    }

    override fun displayAlbum(raw: String?): String = when {
        raw.isNullOrBlank() || raw == "<unknown>" || raw == UNKNOWN_ALBUM_NAME -> unknownAlbum
        else -> raw
    }

    override fun displayPlaylistName(isLiked: Boolean, name: String): String =
        if (isLiked) likedPlaylistName else name

    override fun songCount(count: Int) = enTracks(count)
    override fun totalSongCount(count: Int) = "$count total"
    override fun totalSongsCount(count: Int) = enTracks(count)
    override fun totalAlbumsCount(count: Int) = enAlbums(count)
    override fun totalArtistsCount(count: Int) = if (count == 1) "1 artist" else "$count artists"
    override fun artistSummary(trackCount: Int, albumCount: Int) = "${enTracks(trackCount)} · ${enAlbums(albumCount)}"
    override fun artistLibrarySummary(trackCount: Int, albumCount: Int) = "${enTracks(trackCount)} · ${enAlbums(albumCount)}"
    override fun albumSummary(artist: String, trackCount: Int) = "$artist · ${enTracks(trackCount)}"
    override fun trackSubtitle(artist: String, albumOrNull: String?) = "$artist · ${displayAlbum(albumOrNull)}"
    override fun durationMinutes(minutes: Long) = "$minutes min"
    override fun resumePlaybackTitle(trackTitle: String) = "Resume · $trackTitle"
    override fun resumePlaybackSubtitle(artist: String, count: Int) = "$artist · ${enTracks(count)}"

    override fun searchSectionSongs(count: Int) = "Tracks ($count)"
    override fun searchSectionAlbums(count: Int) = "Albums ($count)"
    override fun searchSectionArtists(count: Int) = "Artists ($count)"

    override fun shareTrackChooserTitle(title: String) = "Share \"$title\""

    override fun removeTrackDialogMessage(title: String) =
        "Remove \"$title\" from Local Music? Your original audio file will not be deleted."

    override fun deleteFileDialogMessage(title: String) =
        "Delete \"$title\"? The local file will be permanently deleted and cannot be recovered."

    override fun batchProcessDialogMessage(count: Int) =
        "Process ${enTracks(count)}? Regular local files will be permanently deleted, while imported tracks will be removed from the library."

    override fun addToLocalPlaylistTitle(singleTitle: String?, count: Int) =
        if (singleTitle != null) "Add \"$singleTitle\" to Local Playlist" else "Add ${enTracks(count)} to Local Playlist"

    override fun playlistItemSubtitle(trackCount: Int, contained: Boolean) =
        enTracks(trackCount) + if (contained) " · Added" else ""

    override fun playlistListSubtitle(trackCount: Int, folderCount: Int) =
        enTracks(trackCount) + if (folderCount > 0) " · ${enFolders(folderCount)}" else ""

    override fun deletePlaylistMessage(name: String, importedCount: Int) = if (importedCount > 0) {
        "Delete \"$name\"? The ${enTracks(importedCount)} imported by this playlist will also be removed from Local Music, without deleting the files."
    } else {
        "Delete \"$name\"? Audio files will not be deleted."
    }

    override fun removeFolderSourceMessage(playlistName: String, folderName: String, importedCount: Int) =
        if (importedCount > 0) {
            "Remove folder source \"$folderName\" from \"$playlistName\"? The ${enTracks(importedCount)} imported from it will also be removed from Local Music, without deleting the files."
        } else {
            "Remove folder source \"$folderName\" from \"$playlistName\"? Audio files will not be deleted."
        }

    override fun removeTrackFromPlaylistDesc(title: String) = "Remove $title"

    override fun hiddenTracksSubtitle(hiddenCount: Int) = "${enTracks(hiddenCount)} hidden"
    override fun secondsLabel(sec: Int) = "${sec}s"
    override fun folderTrackCountPath(trackCount: Int, path: String) = "${enTracks(trackCount)} · $path"

    override fun removeAuthorizedFolderMessage(importedCount: Int) = if (importedCount > 0) {
        "The ${enTracks(importedCount)} imported from this folder will also be removed from Local Music, without deleting the files."
    } else {
        "This folder will no longer be read once removed."
    }

    override fun importedTrackCount(count: Int) = "${enTracks(count)} imported"
    override fun removeFolderDesc(name: String) = "Remove $name"

    override fun toastImportSummary(addedCount: Int, skippedCount: Int) = if (skippedCount > 0) {
        "Imported ${enTracks(addedCount)}, skipped $skippedCount duplicate"
    } else {
        "Imported ${enTracks(addedCount)}"
    }

    override fun toastImportFailed(reason: String?) = "Import failed: ${reason ?: unknownError}"
    override fun toastBatchProcessed(count: Int) = "Processed ${enTracks(count)}"

    override fun toastPlaylistCreated(name: String, hasInitialTracks: Boolean) =
        if (!hasInitialTracks) "Created \"$name\"" else "Added to new playlist \"$name\""

    override fun toastImportedToExistingPlaylist(addedCount: Int, playlistName: String) = if (addedCount > 0) {
        "Imported ${enTracks(addedCount)} into \"$playlistName\""
    } else {
        "\"$playlistName\" already exists with no new tracks"
    }

    override fun toastCreatedPlaylistFromFolder(addedCount: Int, playlistName: String) = if (addedCount > 0) {
        "Created \"$playlistName\" and imported ${enTracks(addedCount)}"
    } else {
        "Created \"$playlistName\" from folder"
    }

    override fun toastAuthorizedFolderImportedToExisting(addedCount: Int, playlistName: String) =
        if (addedCount > 0) {
            "Imported ${enTracks(addedCount)} into \"$playlistName\""
        } else {
            "\"$playlistName\" already exists with no new tracks"
        }

    override fun toastAuthorizedFolderCreatedPlaylist(addedCount: Int, playlistName: String) =
        if (addedCount > 0) {
            "Created \"$playlistName\" and imported ${enTracks(addedCount)}"
        } else {
            "Folder authorized and \"$playlistName\" created"
        }

    override fun toastPlaylistTrackToggled(playlistName: String, removed: Boolean) =
        if (removed) "Removed from \"$playlistName\"" else "Added to \"$playlistName\""

    override fun toastAddedTracksToPlaylist(addedCount: Int, playlistName: String) = if (addedCount > 0) {
        "Added ${enTracks(addedCount)} to \"$playlistName\""
    } else {
        "Selected tracks are already in the playlist"
    }

    override fun toastPlaylistDeleted(name: String) = "Deleted \"$name\""
    override fun toastRemovedFolder(name: String) = "Removed $name"
}
