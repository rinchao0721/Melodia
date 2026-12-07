package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 下载管理、队列控制、音质选择与下载通知文案
@Immutable
interface DownloadStrings {
    // 下载管理页
    val title: String
    val emptyDownloadedTitle: String
    val tasksCardTitle: String
    val noDownloadTasks: String
    val openDownloadTasksDesc: String
    val downloadedSongsHeader: String
    val playAll: String
    val podcastBadge: String
    val deleteDownloadDialogTitle: String
    val deleteDownloadDesc: String
    val toastDeleteFailed: String
    val playContextDownloaded: String

    // 下载管理面板与队列操作
    val tabActive: String
    val tabSucceeded: String
    val tabFailed: String
    val editAction: String
    val deselectAllAction: String
    val selectAllAction: String
    val selectTasksTitle: String
    val doneAction: String
    val reorderHint: String
    val resumeAllAction: String
    val pauseAllAction: String
    val retryFailedAction: String
    val clearFailedAction: String
    val clearSucceededAction: String
    val clearFailedDialogTitle: String
    val clearAction: String

    val groupSingleLabel: String
    val pauseAction: String
    val resumeAction: String
    val cancelAction: String
    val retryAllAction: String
    val statusPaused: String
    val statusQueued: String
    val resumeDownloadDesc: String
    val pauseDownloadDesc: String
    val cancelDownloadDesc: String
    val retryAction: String
    val completedDesc: String
    val prioritizeAction: String
    val removeRecordAction: String
    val selectDesc: String
    val deselectDesc: String
    val dragReorderDesc: String
    val statusFailedFallback: String

    // 下载音质选择弹层
    val pickQualityTitle: String
    val pickQualityBatchHint: String
    val qualityDescStandard: String
    val qualityDescHigher: String
    val qualityDescExHigh: String
    val qualityDescLossless: String
    val qualityDescHiRes: String
    val qualityDescSurround: String
    val qualityDescImmersive: String
    val qualityDescDolby: String
    val qualityDescMaster: String
    val qualityStatusDownloaded: String
    val qualityStatusHigherExists: String
    val qualityStatusLocalExists: String
    val qualityStatusCalculating: String
    val qualityStatusAllDownloaded: String
    val planBadgeMemberFallback: String

    // 悬浮下载进度条
    val bannerPausedTitle: String
    val bannerEndedTitle: String
    val bannerCompletedTitle: String
    val bannerSavedSingleSubtitle: String

    // 通知渠道与后台 Worker / 解析错误
    val notificationChannelName: String
    val notificationChannelDesc: String
    val notificationPreparing: String
    val notificationSavedDefault: String
    val notificationAlreadyDownloadedText: String
    val streamCacheBatchLabel: String
    val defaultBatchLabel: String
    val workerErrorMissingParams: String
    val workerErrorInterrupted: String
    val workerErrorCustomDirUnavailable: String
    val workerErrorCreateFileFailed: String
    val workerErrorNetwork: String
    val workerErrorUnknown: String

    val errorPluginNotBetter: String
    val errorNoUrl: String
    val errorNeedVip: String
    val errorNoCopyrightOrRestricted: String
    val errorTrialOnly: String
    val errorNeedHigherPlan: String
    val errorPlatformDisabled: String

    fun songCount(count: Int): String
    fun unknownSongWithId(songId: Long): String
    fun deleteDownloadDialogMessage(name: String): String
    fun toastDeleted(name: String): String
    fun taskSummaryActive(count: Int): String
    fun taskSummaryPaused(count: Int): String
    fun taskSummaryFailed(count: Int): String
    fun taskSummarySucceeded(count: Int): String

    fun tabLabelWithCount(tabLabel: String, count: Int): String
    fun emptyTabTasks(tabLabel: String): String
    fun selectedCountTitle(count: Int): String
    fun summaryTotalSuffix(total: Int): String
    fun legendSucceeded(count: Int): String
    fun legendRunning(count: Int): String
    fun legendWaiting(waiting: Int, paused: Int): String
    fun legendFailed(count: Int): String
    fun retryFailedWithCount(count: Int): String
    fun clearFailedDialogMessage(failedCount: Int): String
    fun statusQueuePosition(position: Int): String
    fun statusSkippedExisting(artistName: String): String

    fun qualityDescription(quality: String): String
    fun qualityStatusBatchSummary(toDownloadCount: Int, skipCount: Int): String
    fun toastAlreadyDownloadedQuality(qualityDisplayName: String): String

    fun bannerPausedSubtitle(pausedCount: Int, failedCount: Int): String
    fun bannerFinishedWithFailuresSubtitle(succeededCount: Int, failedCount: Int): String
    fun bannerSavedBatchSubtitle(totalCount: Int): String
    fun bannerWaitingSingleTitle(songName: String): String
    fun bannerDownloadingSingleTitle(songName: String): String
    fun bannerMultiTaskSubtitle(singleLabelOrNull: String?, taskCount: Int, failedCount: Int): String
    fun bannerWaitingMultiTitle(activeCount: Int): String

    fun notificationDownloadingTitle(name: String): String
    fun notificationProgressText(percent: Int): String
    fun notificationBatchProgressText(settled: Int, total: Int): String
    fun notificationSuccessTitle(name: String): String
    fun notificationAlreadyDownloadedTitle(songName: String): String
    fun notificationFailedTitle(songName: String): String
    fun notificationBatchSummaryText(total: Int, batchLabel: String): String
}
