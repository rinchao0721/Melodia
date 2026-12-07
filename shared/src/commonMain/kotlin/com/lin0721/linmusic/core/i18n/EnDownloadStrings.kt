package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.DownloadStrings

private fun enTracks(count: Int) = if (count == 1) "1 track" else "$count tracks"

internal val EnDownloadStrings: DownloadStrings = object : DownloadStrings {
    override val title = "Downloads"
    override val emptyDownloadedTitle = "No downloaded songs yet"
    override val tasksCardTitle = "Download Tasks"
    override val noDownloadTasks = "No download tasks"
    override val openDownloadTasksDesc = "Open download tasks"
    override val downloadedSongsHeader = "Downloaded Songs"
    override val playAll = "Play All"
    override val podcastBadge = "Podcast"
    override val deleteDownloadDialogTitle = "Delete Download"
    override val deleteDownloadDesc = "Delete download"
    override val toastDeleteFailed = "Delete failed. Try removing it from your device file manager."
    override val playContextDownloaded = "Downloads"

    override val tabActive = "Active"
    override val tabSucceeded = "Completed"
    override val tabFailed = "Failed"
    override val editAction = "Edit"
    override val deselectAllAction = "Deselect All"
    override val selectAllAction = "Select All"
    override val selectTasksTitle = "Select Tasks"
    override val doneAction = "Done"
    override val reorderHint = "Drag the handle on the right to reorder. Active downloads stay unaffected."
    override val resumeAllAction = "Resume All"
    override val pauseAllAction = "Pause All"
    override val retryFailedAction = "Retry Failed"
    override val clearFailedAction = "Clear Failed"
    override val clearSucceededAction = "Clear Done"
    override val clearFailedDialogTitle = "Clear Failed Tasks"
    override val clearAction = "Clear"

    override val groupSingleLabel = "Single"
    override val pauseAction = "Pause"
    override val resumeAction = "Resume"
    override val cancelAction = "Cancel"
    override val retryAllAction = "Retry All"
    override val statusPaused = "Paused"
    override val statusQueued = "Queued"
    override val resumeDownloadDesc = "Resume download"
    override val pauseDownloadDesc = "Pause download"
    override val cancelDownloadDesc = "Cancel download"
    override val retryAction = "Retry"
    override val completedDesc = "Completed"
    override val prioritizeAction = "Download Next"
    override val removeRecordAction = "Remove Entry"
    override val selectDesc = "Select"
    override val deselectDesc = "Deselect"
    override val dragReorderDesc = "Drag to reorder"
    override val statusFailedFallback = "Download failed"

    override val pickQualityTitle = "Select Download Quality"
    override val pickQualityBatchHint = "Songs already downloaded at the same or higher quality will be skipped"
    override val qualityDescStandard = "128kbps · Smallest size"
    override val qualityDescHigher = "192kbps"
    override val qualityDescExHigh = "Up to 320kbps"
    override val qualityDescLossless = "FLAC · Up to 48kHz/16bit"
    override val qualityDescHiRes = "FLAC · Up to 192kHz/24bit"
    override val qualityDescSurround = "HD Surround Sound"
    override val qualityDescImmersive = "Immersive Spatial Audio"
    override val qualityDescDolby = "Dolby Atmos"
    override val qualityDescMaster = "Master · Up to 192kHz/24bit"
    override val qualityStatusDownloaded = "Downloaded"
    override val qualityStatusHigherExists = "Higher quality exists"
    override val qualityStatusLocalExists = "Local file exists"
    override val qualityStatusCalculating = "Checking…"
    override val qualityStatusAllDownloaded = "All downloaded"
    override val planBadgeMemberFallback = "VIP"

    override val bannerPausedTitle = "Downloads Paused"
    override val bannerEndedTitle = "Downloads Finished"
    override val bannerCompletedTitle = "Downloads Complete"
    override val bannerSavedSingleSubtitle = "Saved to Music/Melodia"

    override val notificationChannelName = "Song Downloads"
    override val notificationChannelDesc = "Download progress and completion alerts"
    override val notificationPreparing = "Preparing…"
    override val notificationSavedDefault = "Saved to Music/Melodia"
    override val notificationAlreadyDownloadedText = "Already downloaded at the same or higher quality"
    override val streamCacheBatchLabel = "Stream Cache"
    override val defaultBatchLabel = "Songs"
    override val workerErrorMissingParams = "Missing download parameters"
    override val workerErrorInterrupted = "Download interrupted"
    override val workerErrorCustomDirUnavailable = "Custom download folder unavailable. Please re-select it in Settings."
    override val workerErrorCreateFileFailed = "Failed to create local file"
    override val workerErrorNetwork = "Network error. Check your connection and retry."
    override val workerErrorUnknown = "Download error"

    override val errorPluginNotBetter = "Plugin quality is not higher than the existing download; original file kept"
    override val errorNoUrl = "Failed to get download URL"
    override val errorNeedVip = "VIP or purchase required to download this song"
    override val errorNoCopyrightOrRestricted = "Unavailable due to licensing or regional restrictions"
    override val errorTrialOnly = "Only a preview is available at this quality; VIP or purchase required"
    override val errorNeedHigherPlan = "A higher membership tier is required for this quality"
    override val errorPlatformDisabled = "This platform is disabled in Settings"

    override fun songCount(count: Int) = enTracks(count)
    override fun unknownSongWithId(songId: Long) = "Unknown Track $songId"
    override fun deleteDownloadDialogMessage(name: String) =
        "Delete \"$name\"? The local file will also be removed."
    override fun toastDeleted(name: String) = "Deleted \"$name\""
    override fun taskSummaryActive(count: Int) = "$count active"
    override fun taskSummaryPaused(count: Int) = "$count paused"
    override fun taskSummaryFailed(count: Int) = "$count failed"
    override fun taskSummarySucceeded(count: Int) = "$count done"

    override fun tabLabelWithCount(tabLabel: String, count: Int) = "$tabLabel $count"
    override fun emptyTabTasks(tabLabel: String) = "No ${tabLabel.lowercase()} tasks"
    override fun selectedCountTitle(count: Int) = "$count selected"
    override fun summaryTotalSuffix(total: Int) = " / ${enTracks(total)}"
    override fun legendSucceeded(count: Int) = "Done $count"
    override fun legendRunning(count: Int) = "Active $count"
    override fun legendWaiting(waiting: Int, paused: Int) =
        if (paused > 0) "Queued $waiting · Paused $paused" else "Queued $waiting"
    override fun legendFailed(count: Int) = "Failed $count"
    override fun retryFailedWithCount(count: Int) = "Retry Failed ($count)"
    override fun clearFailedDialogMessage(failedCount: Int) = if (failedCount > 0) {
        "Clear all $failedCount failed download ${if (failedCount == 1) "task" else "tasks"}?"
    } else {
        "Clear all failed download tasks?"
    }
    override fun statusQueuePosition(position: Int) = "#$position in queue"
    override fun statusSkippedExisting(artistName: String) = "$artistName · Already exists, skipped"

    override fun qualityDescription(quality: String) = when (quality) {
        "standard" -> qualityDescStandard
        "higher" -> qualityDescHigher
        "exhigh" -> qualityDescExHigh
        "lossless" -> qualityDescLossless
        "hires" -> qualityDescHiRes
        "jyeffect" -> qualityDescSurround
        "sky" -> qualityDescImmersive
        "dolby" -> qualityDescDolby
        "jymaster" -> qualityDescMaster
        else -> ""
    }

    override fun qualityStatusBatchSummary(toDownloadCount: Int, skipCount: Int) =
        "Download $toDownloadCount · Skip $skipCount"

    override fun toastAlreadyDownloadedQuality(qualityDisplayName: String) =
        "Already downloaded in $qualityDisplayName"

    override fun bannerPausedSubtitle(pausedCount: Int, failedCount: Int) = buildString {
        append("$pausedCount paused")
        if (failedCount > 0) append(", $failedCount failed")
        append(" · Tap to manage")
    }

    override fun bannerFinishedWithFailuresSubtitle(succeededCount: Int, failedCount: Int) =
        "$succeededCount succeeded, $failedCount failed · Tap to view"

    override fun bannerSavedBatchSubtitle(totalCount: Int) = "${enTracks(totalCount)} saved"
    override fun bannerWaitingSingleTitle(songName: String) = "Waiting: $songName"
    override fun bannerDownloadingSingleTitle(songName: String) = "Downloading $songName"

    override fun bannerMultiTaskSubtitle(singleLabelOrNull: String?, taskCount: Int, failedCount: Int) = buildString {
        append(singleLabelOrNull ?: if (taskCount == 1) "1 download task" else "$taskCount download tasks")
        if (failedCount > 0) append(" · $failedCount failed")
    }

    override fun bannerWaitingMultiTitle(activeCount: Int) = "Waiting for ${enTracks(activeCount)}"

    override fun notificationDownloadingTitle(name: String) = "Downloading $name"
    override fun notificationProgressText(percent: Int) = "$percent% downloaded"
    override fun notificationBatchProgressText(settled: Int, total: Int) = "$settled/$total completed"
    override fun notificationSuccessTitle(name: String) = "$name downloaded"
    override fun notificationAlreadyDownloadedTitle(songName: String) = "$songName already downloaded"
    override fun notificationFailedTitle(songName: String) = "$songName failed to download"
    override fun notificationBatchSummaryText(total: Int, batchLabel: String) =
        "${enTracks(total)} saved to Music/Melodia/$batchLabel"
}
