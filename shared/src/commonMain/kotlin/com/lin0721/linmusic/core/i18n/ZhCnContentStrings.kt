package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.ArtistStrings
import com.lin0721.linmusic.core.i18n.strings.ExploreStrings
import com.lin0721.linmusic.core.i18n.strings.MusicExploreStrings
import com.lin0721.linmusic.core.i18n.strings.NewWorksStrings
import com.lin0721.linmusic.core.i18n.strings.PlaylistStrings
import com.lin0721.linmusic.core.i18n.strings.PodcastStrings
import com.lin0721.linmusic.core.i18n.strings.RecentPlayStrings
import com.lin0721.linmusic.feature.music.domain.StyleSort
import com.lin0721.linmusic.feature.playlist.presentation.PlaylistSortKey
import com.lin0721.linmusic.feature.podcast.ui.PodcastSubscribedSort
import com.lin0721.linmusic.feature.podcast.ui.PodcastToplistTab
import com.lin0721.linmusic.feature.recent.ui.RecentTab
import java.text.NumberFormat
import java.util.Locale

internal val ZhCnPlaylistStrings: PlaylistStrings = object : PlaylistStrings {
    override val typePlaylist = "歌单"
    override val typeAlbum = "专辑"
    override val loadFailed = "加载失败"
    override val madeForYouLabel = "为你打造"
    override val recordStatsSubtitle = "个人听歌记录统计"
    override val expandDescriptionDesc = "展开完整介绍"
    override val subscribeDesc = "收藏"
    override val unsubscribeDesc = "取消收藏"
    override val commentsDesc = "评论"
    override val shareDesc = "分享"
    override val moreDesc = "更多"
    override val moreActionsDesc = "更多操作"
    override val shufflePlay = "随机播放"
    override val playDesc = "播放"
    override val pauseDesc = "暂停"
    override val locatePlayingDesc = "定位到正在播放的歌曲"
    override val doneAction = "完成"
    override val reorderSongsTitle = "调整歌曲顺序"
    override val searchInPlaylistPlaceholder = "在歌单中搜索"
    override val clearDesc = "清空"

    override val addAction = "添加"
    override val editAction = "编辑"
    override val playlistInfoAction = "歌单信息"
    override val sortSheetTitle = "排序方式"
    override val sortDefault = "排序"
    override val sortTitle = "歌曲名"
    override val sortArtist = "歌手名"
    override val sortDuration = "时长"
    override val sortKeyCustom = "自定义顺序"
    override val sortKeyTitle = "标题"
    override val sortKeyArtist = "艺人"
    override val sortKeyAlbum = "专辑"
    override val sortKeyAdded = "添加日期"
    override val sortKeyDuration = "时长"

    override val historyToday = "今天"
    override val recordRecentWeek = "最近一周"
    override val recordAllTime = "所有时间"
    override val dailyRecommendTitle = "每日推荐"
    override val kugouDailyDescription = "酷狗每日精选推荐"
    override val neteaseDailyDescription = "为您量身定制的每日歌曲"
    override val listenRankTitle = "听歌排行的歌单"
    override val listenRankDescription = "根据您的听歌记录统计"
    override val kugouRankDefaultName = "酷狗排行榜"

    override val recommendedSongsTitle = "推荐歌曲"
    override val addSongToPlaylistDesc = "添加歌曲到歌单"
    override val refreshRecommendationsDesc = "刷新推荐"
    override val refreshAction = "刷新"
    override val addMusicTitle = "添加音乐到歌单"
    override val addMusicSearchPlaceholder = "搜索你想添加的歌曲"
    override val addMusicEmptyQueryHint = "输入关键词搜索歌曲"
    override val addMusicNoResults = "未找到相关歌曲"
    override val addedDesc = "已添加"

    override val editPlaylistInfoTitle = "编辑歌单信息"
    override val playlistNameLabel = "歌单名称"
    override val playlistCoverDesc = "歌单封面"
    override val changeCoverDesc = "更换封面"
    override val playlistNamePlaceholder = "请输入歌单名称"
    override val playlistDescLabel = "歌单简介"
    override val playlistDescPlaceholder = "修改歌单简介"
    override val playlistNameEmptyToast = "歌单名称不能为空"
    override val addToPlaylistTitle = "添加到歌单"
    override val newPlaylistAction = "新建歌单"
    override val noOtherPlaylists = "暂无其他可用歌单"

    override val playNext = "下一首播放"
    override val addToListenTogetherQueue = "添加到一起听队列"
    override val likeAction = "喜欢"
    override val unlikeAction = "取消喜欢"
    override val collectToPlaylist = "收藏到歌单"
    override val shareAction = "分享"
    override val reduceRecommend = "减少推荐"
    override val noArtistInfoToast = "暂无歌手信息"
    override val removeFromPlaylist = "从歌单中删除"
    override val noAlbumInfoToast = "暂无专辑信息"
    override val goToArtist = "跳转至艺人"
    override val noLinkedArtistToast = "未找到关联艺人信息"
    override val addToQueue = "加入播放队列"
    override val deletePlaylistTitle = "删除歌单"

    override val batchDownloadHeadline = "批量下载"
    override val batchRemoveTitle = "从歌单中删除"
    override val discardReorderTitle = "放弃修改？"
    override val discardReorderMessage = "当前调整的歌曲顺序尚未保存，确定要放弃修改吗？"
    override val discardAction = "放弃"
    override val continueEditingAction = "继续调整"
    override val readCroppedCoverFailedToast = "读取裁剪后的图片失败"

    override val toastNoPlayableTracks = "暂无可播放的歌曲"
    override val toastAddedToPlayNext = "已添加至下一首播放"
    override val toastNoDownloadableAlbumTracks = "该专辑没有可下载的歌曲"
    override val toastNoDownloadablePlaylistTracks = "该歌单没有可下载的歌曲"
    override val toastPlaylistSubscribed = "已收藏歌单"
    override val toastKugouDisabled = "酷狗音乐平台已关闭"
    override val toastLoginKugouFirst = "请先登录酷狗账号"
    override val toastLoginRequired = "请先登录账号"
    override val toastLoginFirst = "请先登录"
    override val toastSongNotFound = "找不到该歌曲信息"
    override val toastCollectionUpdated = "歌单收藏更新成功"
    override val toastCreatedAndAdded = "创建并加入歌单成功"
    override val toastNoPlayableSelected = "所选歌曲暂无可播放的版本"
    override val toastPlaylistRouterNotReady = "歌单路由未就绪"
    override val toastExternalDownloadUnsupported = "外部平台歌曲暂不支持下载"
    override val toastAllAlreadyLiked = "所选歌曲都已在我喜欢的音乐中"
    override val toastKugouSubscribeAlbumUnsupported = "酷狗暂不支持收藏专辑"
    override val toastAddedToPlaylist = "已添加到歌单"
    override val toastRemovedFromPlaylist = "已从歌单中删除"
    override val toastReducedRecommend = "已减少此类推荐"
    override val toastAddedToLiked = "已添加到我喜欢的音乐"
    override val toastRemovedFromLiked = "已从我喜欢的音乐中移除"
    override val toastCoverUpdated = "封面已更新"
    override val toastPlaylistInfoUpdated = "歌单信息已更新"
    override val unknownError = "未知错误"
    override val toastUpdateFailed = "修改失败"
    override val toastPlaylistDeleted = "歌单已删除"
    override val toastAddTrackUnsupported = "暂不支持添加该曲目"
    override val toastTrackOrderUpdated = "歌曲顺序已更新"
    override val toastNoDownloadableTracks = "没有可下载的歌曲"
    override val toastAddedToDownloadQueue = "已加入下载队列"
    override val kugouAlbumServiceUnavailable = "酷狗专辑服务不可用"
    override val kugouPlaylistServiceUnavailable = "酷狗歌单服务不可用"
    override val kugouDailyServiceUnavailable = "酷狗每日推荐服务不可用"
    override val kugouRankServiceUnavailable = "酷狗榜单服务不可用"
    override val loadTracksFailed = "补全歌单曲目失败"
    override val coverUploadTokenFailed = "获取封面上传凭证失败"
    override val coverUploadHostNotFound = "未获取到可用的封面上传地址"
    override val coverUploadMissingDocId = "封面上传成功但未获取到图片 ID"

    override fun sortKeyLabel(key: PlaylistSortKey) = when (key) {
        PlaylistSortKey.CUSTOM -> sortKeyCustom
        PlaylistSortKey.TITLE -> sortKeyTitle
        PlaylistSortKey.ARTIST -> sortKeyArtist
        PlaylistSortKey.ALBUM -> sortKeyAlbum
        PlaylistSortKey.ADDED -> sortKeyAdded
        PlaylistSortKey.DURATION -> sortKeyDuration
    }

    override fun totalDurationHoursMinutes(hours: Long, minutes: Long) = "$hours 小时 $minutes 分钟"
    override fun totalDurationMinutes(minutes: Long) = "$minutes 分钟"
    override fun totalDurationSeconds(seconds: Long) = "$seconds 秒"
    override fun addedDate(year: Int, month: Int, day: Int) = "${year}年${month}月${day}日"
    override fun historyFullDate(year: Int, month: Int, day: Int) =
        String.format(Locale.US, "%04d年%02d月%02d日", year, month, day)

    override fun formatCompactPlayCount(count: Long): String = when {
        count >= 100_000_000 -> "${(count / 10_000_000) / 10.0}亿"
        count >= 10_000 -> "${(count / 1_000) / 10.0}万"
        else -> count.toString()
    }

    override fun trackCountSummary(trackCount: Int, playCountFormatted: String?): String {
        val playPart = playCountFormatted?.let { " • 播放 $it 次" }.orEmpty()
        return "$trackCount 首歌曲$playPart"
    }

    override fun playTimesCount(count: Int) = "${count}次"
    override fun shareTitle(typeLabel: String) = "分享$typeLabel"
    override fun batchCountSupporting(count: Int) = "共 $count 首"
    override fun batchRemoveConfirmMessage(count: Int) = "确定要从歌单中删除选中的 $count 首歌曲吗？"
    override fun songCountShort(count: Int) = "${count}首"
    override fun toggleSubscribeTitle(isSubscribed: Boolean, typeLabel: String) =
        if (isSubscribed) "取消收藏$typeLabel" else "收藏$typeLabel"

    override fun downloadResourceTitle(typeLabel: String) = "下载$typeLabel"
    override fun deletePlaylistConfirmMessage(name: String) = "确定要删除歌单「$name」吗？删除后将无法恢复。"
    override fun artistWithName(name: String) = "歌手: $name"
    override fun albumWithName(name: String) = "专辑: $name"
    override fun unsupportedEntityError(entityId: String) = "不支持的歌单或专辑标识: $entityId"

    override fun toastAddedPlayNext(added: Int, skipped: Int): String =
        if (skipped > 0) "已添加 $added 首歌曲至下一首播放，跳过 $skipped 首不可播放"
        else "已添加 $added 首歌曲至下一首播放"

    override fun toastAddedTracksToPlaylist(count: Int) = "已添加 $count 首歌曲到歌单"
    override fun toastCreatedPlaylistAndAdded(count: Int) = "已创建歌单并添加 $count 首歌曲"

    override fun toastBatchLikeResult(succeeded: Int, failed: Int): String =
        if (failed == 0) "已喜欢 $succeeded 首歌曲"
        else "已喜欢 $succeeded 首歌曲，$failed 首失败"

    override fun toastRemovedTracksFromPlaylist(count: Int) = "已从歌单中删除 $count 首歌曲"
    override fun toastAddedToQueue(count: Int) = "已添加 $count 首歌曲至播放队列"
    override fun toastImportedTracks(count: Int) = "已导入 $count 首歌曲"
    override fun toastCreatedAndImportedTracks(count: Int) = "已创建歌单并导入 $count 首歌曲"

    override fun toastSubscribedChanged(subscribed: Boolean, isAlbum: Boolean): String {
        val label = if (isAlbum) typeAlbum else typePlaylist
        return if (subscribed) "已收藏$label" else "已取消收藏$label"
    }

    override fun toastNameUpdatedDescFailed(reason: String) = "歌单名称已更新，简介修改失败: $reason"
    override fun toastDescUpdatedNameFailed(reason: String) = "简介已更新，歌单名称修改失败: $reason"
}

internal val ZhCnArtistStrings: ArtistStrings = object : ArtistStrings {
    override val tabMusic = "音乐"
    override val tabAlbums = "专辑"
    override val tabAbout = "关于艺人"
    override val bioTitle = "艺人简介"
    override val noBioFallback = "暂无艺人简介信息"
    override val tapToViewFullBio = "点击查看完整介绍"
    override val similarArtistsTitle = "相似艺人推荐"
    override val followButton = "关注"
    override val followedButton = "已关注"
    override val emptyAlbums = "暂无专辑"
    override val emptySongs = "暂无歌曲"
    override val emptySearchResult = "没有找到相关歌曲"
    override val searchSongsPlaceholder = "搜索歌手的歌曲"
    override val searchSongsDesc = "搜索歌曲"
    override val closeSearchDesc = "关闭搜索"
    override val moreActionsDesc = "更多操作"
    override val detailDesc = "详情"
    override val loadFailed = "加载失败"

    override val artistOptionsTitle = "歌手操作"
    override val blockDesc = "屏蔽歌手"
    override val unblockDesc = "取消屏蔽"
    override val blockAllSongs = "屏蔽该艺人所有歌曲"
    override val unblockAllSongs = "取消屏蔽该艺人所有歌曲"
    override val blockHint = "屏蔽后，其歌曲将不再在推荐和搜索中展示"
    override val unblockHint = "取消屏蔽后，其歌曲将重新显示在推荐和搜索中"
    override val hotSongsFallbackContext = "歌手热门歌曲"

    override val toastArtistBlocked = "已屏蔽该艺人所有歌曲"
    override val toastArtistUnblocked = "已取消屏蔽该艺人所有歌曲"
    override val errorKugouDisabled = "酷狗音乐平台已关闭"
    override val errorUnsupportedPlatform = "暂不支持该平台歌手详情"
    override val errorRouterNotReady = "歌手路由未就绪"
    override val toastLoginKugouFirst = "请先登录酷狗账号"
    override val toastLoginRequired = "请先登录账号"
    override val toastFollowed = "已关注歌手"
    override val toastUnfollowed = "已取消关注歌手"
    override val toastAddedToPlayNext = "已添加至下一首播放"
    override val toastAddedToLiked = "已添加到我喜欢的音乐"
    override val toastRemovedFromLiked = "已从我喜欢的音乐中移除"

    override fun aboutArtistTitle(name: String) = "关于 $name"
    override fun listenersCount(formattedCount: String) = "共有 $formattedCount 位听众"

    override fun formatFansCount(count: Long): String = if (count >= 10_000) {
        String.format(Locale.US, "%.1f万", count / 10_000.0)
    } else {
        NumberFormat.getNumberInstance(Locale.US).format(count)
    }

    override fun albumSongCount(count: Int) = "${count}首歌曲"
    override fun errorInvalidArtistId(entityId: String) = "无效歌手标识: $entityId"
}

internal val ZhCnPodcastStrings: PodcastStrings = object : PodcastStrings {
    override val filterAll = "全部"
    override val seeAll = "全部"
    override val continueListeningTitle = "继续收听"
    override val todayPicksTitle = "今日优选"
    override val hotRadiosTitle = "热门电台"
    override val hotRadioChartTitle = "热门电台榜"
    override val mySubscriptionsTitle = "我的订阅"
    override val emptyCategoryRadios = "这个分类暂时没有电台"
    override val loginToViewSubsHint = "登录后查看你订阅的电台"
    override val loginToViewSubsTitle = "登录后查看订阅的电台"
    override val goToLogin = "去登录"
    override val emptySubsTitle = "还没有订阅的电台"
    override val emptySubsSubtitle = "在电台详情页点「订阅」，更新会出现在这里"
    override val loadFailed = "加载失败"

    override val subscribedLabel = "已订阅"
    override val subscribeLabel = "订阅"
    override val newBadge = "新"
    override val finishedLabel = "已听完"
    override val playDesc = "播放"
    override val podcastFallbackName = "播客"

    override val toplistTitle = "播客榜单"
    override val tabRadioToplist = "电台榜"
    override val tabProgramToplist = "节目榜"
    override val sortRecentUpdate = "最近更新"
    override val sortDefaultOrder = "默认顺序"

    override val continuePlaying = "继续播放"
    override val playFromBeginning = "从头播放"
    override val playLatestEpisode = "播放最新一期"
    override val allEpisodesTitle = "全部节目"
    override val sortNewestFirst = "最新 · 倒序"
    override val sortOldestFirst = "最早 · 正序"
    override val multiSelect = "多选"
    override val selectRangeAction = "选区间"
    override val playNextAction = "下一首"
    override val episodeUnit = "期"
    override val loadingRangeText = "正在拉取指定区间节目..."
    override val batchDownloadTitle = "批量下载节目"
    override val selectedDesc = "已选中"
    override val unselectedDesc = "未选中"
    override val selectToHere = "连选到此"
    override val downloadedDesc = "已下载"
    override val downloadEpisodeDesc = "下载节目"
    override val rangeSelectDialogTitle = "按位置区间选择节目"
    override val rangeStartPlaceholder = "起始序号"
    override val rangeEndPlaceholder = "结束序号"
    override val rangeConfirmAction = "确认选中"

    override val toastLoginToSubscribe = "登录后才能订阅电台"
    override val toastSubscribed = "已订阅"
    override val toastUnsubscribed = "已取消订阅"
    override val toastRangeFetchFailed = "拉取区间节目失败，请稍后重试"
    override val toastNoDownloadableAudio = "该节目暂无可下载音频"
    override val toastSelectEpisodesFirst = "请先选择要下载的节目"

    override fun subscribedSortLabel(sort: PodcastSubscribedSort) = when (sort) {
        PodcastSubscribedSort.RECENT_UPDATE -> sortRecentUpdate
        PodcastSubscribedSort.DEFAULT -> sortDefaultOrder
    }

    override fun toplistTabLabel(tab: PodcastToplistTab) = when (tab) {
        PodcastToplistTab.RADIO -> tabRadioToplist
        PodcastToplistTab.PROGRAM -> tabProgramToplist
    }

    override fun episodeCount(count: Int) = "$count 期"
    override fun selectedEpisodesCount(count: Int) = "已选 $count 期"
    override fun presetFirstEpisodes(count: Int) = "前 $count 期"
    override fun presetLoadedEpisodes(count: Int) = "已加载 ($count 期)"
    override fun presetAllEpisodes(total: Int) = "全部 ($total 期)"
    override fun rangeSelectDialogHint(sortLabel: String, total: Int) =
        "按当前列表排序（$sortLabel，共 $total 期），未加载的期数会自动向后拉取。"

    override fun toastRangeStartExceedsTotal(maxLimit: Int) = "起始期数超过总节目数（$maxLimit 期）"
    override fun toastRangeSelectedPartial(start: Int, end: Int, count: Int) =
        "网络波动，已为您选中第 $start ~ $end 期（共 $count 期）"

    override fun toastRangeSelected(start: Int, end: Int, count: Int) =
        "已选中第 $start ~ $end 期（共 $count 期）"

    override fun toastAddedEpisodesPlayNext(count: Int) = "已将 $count 期添加到下一首播放"
    override fun toastDownloadStarted(name: String) = "开始下载：$name"

    override fun formatListenerCount(count: Long): String = when {
        count <= 0 -> ""
        count >= 100_000_000 -> "${count / 100_000_000} 亿人听过"
        count >= 10_000 -> String.format(Locale.US, "%.1f 万人听过", count / 10_000.0)
        else -> "$count 人听过"
    }

    override fun formatSubCount(count: Long): String = when {
        count <= 0 -> ""
        count >= 100_000_000 -> "${count / 100_000_000} 亿订阅"
        count >= 10_000 -> String.format(Locale.US, "%.1f 万订阅", count / 10_000.0)
        else -> "$count 订阅"
    }

    override fun formatRemaining(remainingMs: Long): String {
        if (remainingMs <= 0) return ""
        val totalMinutes = (remainingMs + 59_999) / 60_000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours == 0L -> "剩 $minutes 分钟"
            minutes == 0L -> "剩 $hours 小时"
            else -> "剩 $hours 小时 $minutes 分钟"
        }
    }
}

internal val ZhCnExploreStrings: ExploreStrings = object : ExploreStrings {
    override val music: MusicExploreStrings = object : MusicExploreStrings {
        override val yourPreferences = "你的偏好"
        override val allStyles = "全部曲风"
        override val expandPortraitDesc = "展开画像"
        override val collapsePortraitDesc = "收起画像"
        override val subStyleAll = "全部"
        override val styleEyebrow = "曲风"
        override val favouriteInStyle = "你在此曲风最爱"
        override val hotPlaylists = "热门歌单"
        override val hotAlbums = "热门专辑"
        override val featuredArtists = "代表歌手"
        override val songsTitle = "歌曲"
        override val playAllDesc = "播放全部"
        override val sortDesc = "排序方式"
        override val sortHot = "热门"
        override val sortLatest = "最新"

        override fun sortLabel(sort: StyleSort) = when (sort) {
            StyleSort.Hot -> sortHot
            StyleSort.Latest -> sortLatest
        }

        override fun artistSongCount(count: Int) = "$count 首"

        override fun formatStylePlayCount(count: Long): String = when {
            count >= 100_000_000 -> "${count / 100_000_000} 亿次播放"
            count >= 10_000 -> "${count / 10_000} 万次播放"
            else -> "$count 次播放"
        }

        override fun styleSongCount(countText: String) = "$countText 首歌"
        override fun styleArtistCount(countText: String) = "$countText 位歌手"
    }

    override val newWorks: NewWorksStrings = object : NewWorksStrings {
        override val sourceName = "音乐新作"
        override val emptyTitle = "还没有关注歌手的新作"
        override val emptySubtitle = "多关注几位歌手，新歌会出现在这里"
        override val latestReleasesTitle = "最新发布"
        override val moreDesc = "更多"
        override val addToPlaylistDesc = "添加到歌单"
        override val playDesc = "播放"
        override val pauseDesc = "暂停"
        override val addToLibrary = "添加到音乐库"
        override val removeFromLibrary = "从音乐库移除"
        override val addToQueue = "加入播放队列"
        override val addToPlaylist = "加入歌单"
        override val shareAction = "分享"
        override val typeAlbum = "专辑"
        override val typeSingle = "单曲"
        override val timeJustNow = "刚刚"
        override val toastAddedToPlayNext = "已添加至下一首播放"
        override val toastAlbumCollected = "已收藏专辑"
        override val toastAlbumUncollected = "已取消收藏专辑"
        override val toastAddedToLiked = "已添加到我喜欢的音乐"
        override val toastRemovedFromLiked = "已从我喜欢的音乐中移除"
        override val toastLoginRequired = "请先登录账号"

        override fun shareTitle(typeLabel: String) = "分享$typeLabel"
        override fun timeMinutesAgo(minutes: Long) = "$minutes 分钟前"
        override fun timeHoursAgo(hours: Long) = "$hours 小时前"
        override fun timeDaysAgo(days: Long) = "$days 天前"
        override fun trackCountPrefix(count: Int) = "$count 首歌曲"
        override fun toastAddedTracksToPlaylist(count: Int) = "已添加 $count 首歌曲到歌单"
        override fun toastCreatedPlaylistAndAdded(count: Int) = "已创建歌单并添加 $count 首歌曲"
    }

    override val recent: RecentPlayStrings = object : RecentPlayStrings {
        override val title = "最近播放"
        override val tabSong = "歌曲"
        override val tabPlaylist = "歌单"
        override val tabAlbum = "专辑"
        override val loadFailed = "加载失败"
        override val weekdayNames = listOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")

        override fun tabLabel(tab: RecentTab) = when (tab) {
            RecentTab.SONG -> tabSong
            RecentTab.PLAYLIST -> tabPlaylist
            RecentTab.ALBUM -> tabAlbum
        }

        override fun emptyTitle(tabLabel: String) = "还没有${tabLabel}播放记录"

        override fun formatDayHeader(year: Int?, month: Int, day: Int, weekdayIndex: Int): String {
            val weekday = weekdayNames[weekdayIndex.coerceIn(0, weekdayNames.lastIndex)]
            val datePart = if (year == null) "${month}月${day}日" else "${year}年${month}月${day}日"
            return "$datePart $weekday"
        }
    }
}
