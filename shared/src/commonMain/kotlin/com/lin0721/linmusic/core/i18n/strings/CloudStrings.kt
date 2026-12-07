package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 云盘列表、容量配额、上传、匹配、批量操作与通知文案
@Immutable
interface CloudStrings {
    val title: String
    val kugouCloudTitle: String
    val kugouCloudStorageLabel: String
    val kugouServiceUnavailable: String
    val kugouDisabledToast: String
    val kugouLoginPromptTitle: String
    val kugouLoginPromptSubtitle: String
    val kugouEmptyTitle: String

    val searchDesc: String
    val closeSearchDesc: String
    val clearInputDesc: String
    val searchPlaceholder: String
    val noMatchingSongs: String
    val uploadToCloudDesc: String
    val unrecognizedBadge: String
    val moreActionsDesc: String
    val deleteSongDesc: String

    val actionPlayNext: String
    val actionAddToPlaylist: String
    val actionLike: String
    val actionUnlike: String
    val actionDownload: String
    val actionMatch: String
    val actionDelete: String
    val batchDownloadTitle: String

    val deleteDialogTitle: String
    val deleteConfirmYes: String
    val deletingLabel: String

    val matchSearchPlaceholder: String
    val matchEmptyPrompt: String
    val matchNoResults: String
    val matchConfirmTitle: String
    val matchConfirmYes: String
    val matchingLabel: String

    val uploadingTitle: String
    val retryDesc: String
    val uploadChannelName: String
    val uploadAllFinishedTitle: String
    val uploadErrorOpenFile: String
    val uploadErrorEmptyOrUnreadable: String
    val uploadErrorAllocToken: String
    val uploadErrorFetchHost: String
    val uploadErrorFailed: String
    val uploadUnknownAlbum: String
    val uploadUnknownArtist: String

    val playContextNetease: String
    val playContextKugou: String
    val toastAddedToLiked: String
    val toastRemovedFromLiked: String
    val toastDeleted: String
    val toastMatchSuccess: String
    val toastDeleteFailed: String
    val justNow: String

    fun gbUsedOfTotal(maxGb: Int): String
    fun totalSongCount(count: Int): String
    fun kugouQuotaSummary(count: Int, usedText: String): String
    fun batchDownloadSupporting(count: Int): String
    fun deleteBatchMessage(count: Int): String
    fun deleteSingleMessage(songName: String): String
    fun matchSheetTitle(songName: String): String
    fun matchConfirmMessage(sourceName: String, targetName: String): String
    fun uploadProgressCount(done: Int, total: Int): String
    fun uploadNotificationTitle(done: Int, total: Int): String
    fun uploadNotificationFailedSummary(failedCount: Int): String
    fun uploadNotificationSucceededText(done: Int, total: Int): String
    fun uploadErrorCheckFailed(code: Int): String
    fun uploadErrorRegisterFailed(code: Int): String
    fun uploadErrorPublishFailed(code: Int): String
    fun uploadErrorNosHttp(code: Int): String
    fun toastAddedPlayNext(count: Int): String
    fun toastRemovedTracks(count: Int): String
    fun toastRemovedTracksPartial(succeeded: Int, failed: Int): String
    fun minutesAgo(minutes: Long): String
    fun hoursAgo(hours: Long): String
    fun daysAgo(days: Long): String
}
