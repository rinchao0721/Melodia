package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.CoreUiStrings

internal object EnCoreUiStrings : CoreUiStrings {
    override val chooseArtistTitle = "Choose Artist"
    override val coverPreviewDesc = "Cover preview"
    override val savingLabel = "Saving…"
    override val saveImageButton = "Save Image"
    override val saveImageFailedRetryToast = "Save failed. Please try again later"
    override val storagePermissionRequiredForImageToast = "Storage permission is required to save the image"

    override val createPlaylistAndCollectTitle = "New Playlist & Collect"
    override val createAndCollectButton = "Create & Collect"
    override val newPlaylistNamePrompt = "Enter a name for the new playlist:"
    override val playlistNamePlaceholder = "Playlist name"
    override val playlistNameEmptyToast = "Playlist name cannot be empty!"

    override val sortDefault = "Default"
    override val sortByName = "By Name"
    override val likedSongsTitle = "Liked Songs"
    override val noMatchingPlaylists = "No matching playlists found"
    override val noOtherPlaylists = "No other playlists available"
    override val done = "Done"
    override val saveLocationTitle = "Save to"
    override val newPlaylistAction = "New Playlist"
    override val findPlaylistPlaceholder = "Find playlist"
    override val sortDesc = "Sort"

    override val copyLabelTitle = "Title"
    override val copyLabelArtist = "Artist"
    override val downloadedFuzzyDesc = "Downloaded (fuzzy match)"
    override val downloadedDesc = "Downloaded"

    override val trackUnit = "tracks"
    override val exitSelectionDesc = "Exit selection"
    override val selectAll = "Select All"
    override val deselectAll = "Deselect All"

    override val updateCheckingToast = "Checking for updates…"
    override val updateDevUnsupportedToast = "Update checks are unavailable in dev builds"
    override val updateAlreadyLatestToast = "You're on the latest version"
    override val updateCheckFailedToast = "Failed to check for updates. Please try again later"

    override fun playlistSongCount(countText: String) =
        if (countText == "1") "1 song" else "$countText songs"

    override fun selectedCount(count: Int, unit: String) = "$count $unit selected"
    override fun selectedSongCount(count: Int) = "$count selected"
    override fun copiedLabelToast(label: String) = "Copied $label"
}
