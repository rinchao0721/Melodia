package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.CloudStrings

internal object EnCloudStrings : CloudStrings {
    override val title = "My Cloud"
    override val kugouCloudTitle = "Kugou Music Cloud"
    override val kugouCloudStorageLabel = "Kugou Cloud Storage"
    override val kugouServiceUnavailable = "Kugou Cloud service unavailable"
    override val kugouDisabledToast = "Kugou Music is disabled"
    override val kugouLoginPromptTitle = "Sign in to Kugou"
    override val kugouLoginPromptSubtitle = "Sign in to view and play songs from your Kugou Cloud"
    override val kugouEmptyTitle = "No songs in Kugou Cloud"

    override val searchDesc = "Search"
    override val closeSearchDesc = "Close search"
    override val clearInputDesc = "Clear input"
    override val searchPlaceholder = "Search cloud songs by title, artist, or album"
    override val noMatchingSongs = "No matching songs"
    override val uploadToCloudDesc = "Upload to Cloud"
    override val unrecognizedBadge = "Unmatched"
    override val moreActionsDesc = "More options"
    override val deleteSongDesc = "Delete cloud song"

    override val actionPlayNext = "Play next"
    override val actionAddToPlaylist = "Add to playlist"
    override val actionLike = "Like"
    override val actionUnlike = "Unlike"
    override val actionDownload = "Download"
    override val actionMatch = "Rematch"
    override val actionDelete = "Delete"
    override val batchDownloadTitle = "Batch Download"

    override val deleteDialogTitle = "Delete Cloud Songs"
    override val deleteConfirmYes = "Delete"
    override val deletingLabel = "Deleting…"

    override val matchSearchPlaceholder = "Search official track title or artist"
    override val matchEmptyPrompt = "Enter a song title or artist to search"
    override val matchNoResults = "No matching tracks found"
    override val matchConfirmTitle = "Confirm Match"
    override val matchConfirmYes = "Match"
    override val matchingLabel = "Matching…"

    override val uploadingTitle = "Uploading"
    override val retryDesc = "Retry"
    override val uploadChannelName = "Cloud Upload"
    override val uploadAllFinishedTitle = "All uploads complete"
    override val uploadErrorOpenFile = "Unable to open file"
    override val uploadErrorEmptyOrUnreadable = "File is empty or unreadable"
    override val uploadErrorAllocToken = "Failed to allocate upload token"
    override val uploadErrorFetchHost = "Failed to fetch upload server host"
    override val uploadErrorFailed = "Upload failed"
    override val uploadUnknownAlbum = "Unknown Album"
    override val uploadUnknownArtist = "Unknown Artist"

    override val playContextNetease = "My Cloud"
    override val playContextKugou = "Kugou Cloud"
    override val toastAddedToLiked = "Added to Liked Songs"
    override val toastRemovedFromLiked = "Removed from Liked Songs"
    override val toastDeleted = "Deleted"
    override val toastMatchSuccess = "Matched"
    override val toastDeleteFailed = "Delete failed"
    override val justNow = "Just now"

    override fun gbUsedOfTotal(maxGb: Int) = "GB used / ${maxGb}GB"
    override fun totalSongCount(count: Int) = if (count == 1) "1 song" else "$count songs"
    override fun kugouQuotaSummary(count: Int, usedText: String) = "${totalSongCount(count)} · $usedText"
    override fun batchDownloadSupporting(count: Int) = if (count == 1) "1 song" else "$count songs"
    override fun deleteBatchMessage(count: Int) =
        "Delete the $count selected cloud ${if (count == 1) "song" else "songs"}? This cannot be undone."

    override fun deleteSingleMessage(songName: String) =
        "Delete \"$songName\"? This cannot be undone."

    override fun matchSheetTitle(songName: String) = "Rematch \"$songName\""
    override fun matchConfirmMessage(sourceName: String, targetName: String) =
        "Link \"$sourceName\" to \"$targetName\"?"

    override fun uploadProgressCount(done: Int, total: Int) = "$done / $total completed"
    override fun uploadNotificationTitle(done: Int, total: Int) = "Uploading ($done/$total)"
    override fun uploadNotificationFailedSummary(failedCount: Int) = "Finished with $failedCount failed"
    override fun uploadNotificationSucceededText(done: Int, total: Int) = "$done/$total succeeded"
    override fun uploadErrorCheckFailed(code: Int) = "Duplicate check failed (code=$code)"
    override fun uploadErrorRegisterFailed(code: Int) = "Failed to register track metadata (code=$code)"
    override fun uploadErrorPublishFailed(code: Int) = "Failed to publish track (code=$code)"
    override fun uploadErrorNosHttp(code: Int) = "NOS upload failed: HTTP $code"
    override fun toastAddedPlayNext(count: Int) =
        "Added $count ${if (count == 1) "song" else "songs"} to Play Next"

    override fun toastRemovedTracks(count: Int) =
        "Removed $count ${if (count == 1) "song" else "songs"} from Cloud"

    override fun toastRemovedTracksPartial(succeeded: Int, failed: Int) =
        "Removed $succeeded ${if (succeeded == 1) "song" else "songs"} from Cloud; $failed failed"

    override fun minutesAgo(minutes: Long) = if (minutes == 1L) "1 min ago" else "$minutes mins ago"
    override fun hoursAgo(hours: Long) = if (hours == 1L) "1 hr ago" else "$hours hrs ago"
    override fun daysAgo(days: Long) = if (days == 1L) "1 day ago" else "$days days ago"
}
