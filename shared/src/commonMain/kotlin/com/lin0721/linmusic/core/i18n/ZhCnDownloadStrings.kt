package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.DownloadStrings

internal val ZhCnDownloadStrings: DownloadStrings = object : DownloadStrings {
    override val title = "下载管理"
    override val emptyDownloadedTitle = "还没有下载过歌曲"
    override val tasksCardTitle = "下载任务"
    override val noDownloadTasks = "暂无下载任务"
    override val openDownloadTasksDesc = "打开下载任务"
    override val downloadedSongsHeader = "已下载的歌曲"
    override val playAll = "播放全部"
    override val podcastBadge = "播客"
    override val deleteDownloadDialogTitle = "删除下载"
    override val deleteDownloadDesc = "删除下载"
    override val toastDeleteFailed = "删除失败，可在系统文件管理中删除"
    override val playContextDownloaded = "已下载"

    override val tabActive = "进行中"
    override val tabSucceeded = "已完成"
    override val tabFailed = "失败"
    override val editAction = "编辑"
    override val deselectAllAction = "全不选"
    override val selectAllAction = "全选"
    override val selectTasksTitle = "选择任务"
    override val doneAction = "完成"
    override val reorderHint = "拖动右侧把手调整下载顺序，正在下载的任务不受影响"
    override val resumeAllAction = "全部继续"
    override val pauseAllAction = "全部暂停"
    override val retryFailedAction = "重试失败"
    override val clearFailedAction = "清除失败"
    override val clearSucceededAction = "清除已完成"
    override val clearFailedDialogTitle = "清除失败任务"
    override val clearAction = "清除"

    override val groupSingleLabel = "单曲"
    override val pauseAction = "暂停"
    override val resumeAction = "继续"
    override val cancelAction = "取消"
    override val retryAllAction = "全部重试"
    override val statusPaused = "已暂停"
    override val statusQueued = "排队中"
    override val resumeDownloadDesc = "继续下载"
    override val pauseDownloadDesc = "暂停下载"
    override val cancelDownloadDesc = "取消下载"
    override val retryAction = "重试"
    override val completedDesc = "已完成"
    override val prioritizeAction = "优先下载"
    override val removeRecordAction = "移除记录"
    override val selectDesc = "选择"
    override val deselectDesc = "取消选择"
    override val dragReorderDesc = "拖动排序"
    override val statusFailedFallback = "下载失败"

    override val pickQualityTitle = "选择下载音质"
    override val pickQualityBatchHint = "已下载同等或更高音质的歌曲会自动跳过"
    override val qualityDescStandard = "128kbps · 体积最小"
    override val qualityDescHigher = "192kbps"
    override val qualityDescExHigh = "最高 320kbps"
    override val qualityDescLossless = "FLAC · 最高 48kHz/16bit"
    override val qualityDescHiRes = "FLAC · 最高 192kHz/24bit"
    override val qualityDescSurround = "高清环绕声效"
    override val qualityDescImmersive = "沉浸式空间音频"
    override val qualityDescDolby = "杜比全景声效"
    override val qualityDescMaster = "母带级 · 最高 192kHz/24bit"
    override val qualityStatusDownloaded = "已下载"
    override val qualityStatusHigherExists = "已有更高音质"
    override val qualityStatusLocalExists = "已存在本地文件"
    override val qualityStatusCalculating = "统计中…"
    override val qualityStatusAllDownloaded = "已全部下载"
    override val planBadgeMemberFallback = "会员"

    override val bannerPausedTitle = "下载已暂停"
    override val bannerEndedTitle = "下载结束"
    override val bannerCompletedTitle = "下载完成"
    override val bannerSavedSingleSubtitle = "已保存到 Music/Melodia"

    override val notificationChannelName = "歌曲下载"
    override val notificationChannelDesc = "歌曲下载进度与结果提示"
    override val notificationPreparing = "准备下载…"
    override val notificationSavedDefault = "已保存到 Music/Melodia"
    override val notificationAlreadyDownloadedText = "本地已有同等或更高音质，无需重复下载"
    override val streamCacheBatchLabel = "边听边存"
    override val defaultBatchLabel = "歌曲"
    override val workerErrorMissingParams = "参数缺失"
    override val workerErrorInterrupted = "下载中断"
    override val workerErrorCustomDirUnavailable = "自定义下载目录不可用，请到设置里重新选择"
    override val workerErrorCreateFileFailed = "创建本地文件失败"
    override val workerErrorNetwork = "网络异常，请检查网络后重试"
    override val workerErrorUnknown = "下载异常"

    override val errorPluginNotBetter = "插件提供的音质不高于已下载的文件，已保留原文件"
    override val errorNoUrl = "获取下载链接失败"
    override val errorNeedVip = "需要 VIP 或购买后才能下载该歌曲"
    override val errorNoCopyrightOrRestricted = "暂无版权或当前网络/地区受限，无法下载"
    override val errorTrialOnly = "该音质仅支持试听，需要 VIP/购买后才能完整下载"
    override val errorNeedHigherPlan = "需要更高会员等级才能下载该音质"
    override val errorPlatformDisabled = "该平台总开关已关闭"

    override fun songCount(count: Int) = "$count 首"
    override fun unknownSongWithId(songId: Long) = "未知歌曲 $songId"
    override fun deleteDownloadDialogMessage(name: String) = "确定删除「$name」吗？本地文件将一并删除。"
    override fun toastDeleted(name: String) = "已删除「$name」"
    override fun taskSummaryActive(count: Int) = "进行中 $count"
    override fun taskSummaryPaused(count: Int) = "已暂停 $count"
    override fun taskSummaryFailed(count: Int) = "失败 $count"
    override fun taskSummarySucceeded(count: Int) = "已完成 $count"

    override fun tabLabelWithCount(tabLabel: String, count: Int) = "$tabLabel $count"
    override fun emptyTabTasks(tabLabel: String) = "没有${tabLabel}的任务"
    override fun selectedCountTitle(count: Int) = "已选 $count 项"
    override fun summaryTotalSuffix(total: Int) = " / $total 首"
    override fun legendSucceeded(count: Int) = "完成 $count"
    override fun legendRunning(count: Int) = "下载中 $count"
    override fun legendWaiting(waiting: Int, paused: Int) =
        if (paused > 0) "等待 $waiting · 暂停 $paused" else "等待 $waiting"
    override fun legendFailed(count: Int) = "失败 $count"
    override fun retryFailedWithCount(count: Int) = "重试失败 $count"
    override fun clearFailedDialogMessage(failedCount: Int) =
        if (failedCount > 0) "确定清除全部 $failedCount 首失败的下载任务吗？" else "确定清除全部失败的下载任务吗？"
    override fun statusQueuePosition(position: Int) = "排队第 $position"
    override fun statusSkippedExisting(artistName: String) = "$artistName · 已存在，已跳过"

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
        "将下载 $toDownloadCount 首 · 跳过 $skipCount 首"

    override fun toastAlreadyDownloadedQuality(qualityDisplayName: String) =
        "已下载${qualityDisplayName}，无需重复下载"

    override fun bannerPausedSubtitle(pausedCount: Int, failedCount: Int) = buildString {
        append("剩余 $pausedCount 首")
        if (failedCount > 0) append("，失败 $failedCount 首")
        append("，点击管理")
    }

    override fun bannerFinishedWithFailuresSubtitle(succeededCount: Int, failedCount: Int) =
        "成功 $succeededCount 首，失败 $failedCount 首，点击查看"

    override fun bannerSavedBatchSubtitle(totalCount: Int) = "共 $totalCount 首已保存"
    override fun bannerWaitingSingleTitle(songName: String) = "等待下载 $songName"
    override fun bannerDownloadingSingleTitle(songName: String) = "正在下载 $songName"

    override fun bannerMultiTaskSubtitle(singleLabelOrNull: String?, taskCount: Int, failedCount: Int) = buildString {
        append(singleLabelOrNull ?: "$taskCount 个下载任务")
        if (failedCount > 0) append(" · 失败 $failedCount")
    }

    override fun bannerWaitingMultiTitle(activeCount: Int) = "等待下载 $activeCount 首歌曲"

    override fun notificationDownloadingTitle(name: String) = "正在下载 $name"
    override fun notificationProgressText(percent: Int) = "已下载 $percent%"
    override fun notificationBatchProgressText(settled: Int, total: Int) = "已完成 $settled/$total"
    override fun notificationSuccessTitle(name: String) = "$name 下载完成"
    override fun notificationAlreadyDownloadedTitle(songName: String) = "$songName 已下载"
    override fun notificationFailedTitle(songName: String) = "$songName 下载失败"
    override fun notificationBatchSummaryText(total: Int, batchLabel: String) =
        "共 $total 首，已保存到 Music/Melodia/$batchLabel"
}
