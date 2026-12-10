package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.HomeStrings
import com.lin0721.linmusic.core.i18n.strings.LibraryStrings
import com.lin0721.linmusic.core.i18n.strings.SearchStrings
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.search.domain.SearchType
import com.lin0721.linmusic.feature.search.ui.KugouSearchType
import java.util.Locale

internal val ZhCnHomeStrings: HomeStrings = object : HomeStrings {
    override val userAvatarDesc = "用户头像"
    override val notLoggedInDesc = "未登录"
    override val discoverTitle = "发现"
    override val filterAll = "全部"
    override val filterMusic = "音乐"
    override val filterPodcast = "播客"
    override val filterLatest = "最新"
    override val filterFollowNew = "关注新发"
    override val localModeTitle = "本地模式"
    override val localModeSubtitle = "当前处于完全离线状态，仅展示本地音乐与已下载内容"
    override val openLocalMusic = "打开本地音乐"
    override val showAll = "显示全部"
    override val loadErrorMessage = "哎呀，获取数据失败了哦！"
    override val kugouMusicEmptyCategories = "暂无歌单分类"
    override val kugouMusicEmptyPlaylists = "该分类下暂无歌单"
    override val kugouFollowNewEmpty = "暂无关注歌手新发作品"

    override val kindPlaylist = "歌单"
    override val kindAlbum = "专辑"
    override val kindSong = "单曲"
    override val kindVoice = "播客"
    override val kindRank = "榜单"
    override val playNow = "立即播放"
    override val playNext = "下一首播放"

    override val todayForYouTitle = "今日为你推荐"
    override val forYouSectionTitle = "为你定制"
    override val dailyRecommendTitle = "每日推荐"
    override val playDailyRecommendDesc = "播放每日推荐"
    override val personalFmTitle = "私人FM"
    override val fmModeDefaultName = "默认"
    override val fmModeDefaultDesc = "按你的口味"
    override val fmModeFamiliarName = "熟悉"
    override val fmModeFamiliarDesc = "多放喜欢过的"
    override val fmModeExploreName = "探索"
    override val fmModeExploreDesc = "发现新歌"
    override val fmModeExerciseName = "运动"
    override val fmModeExerciseDesc = "高能节奏"
    override val fmModeFocusName = "专注"
    override val fmModeFocusDesc = "安静不打扰"
    override val fmModeNightEmoName = "夜晚emo"
    override val fmModeNightEmoDesc = "深夜情绪"
    override val hotChartTitle = "热歌榜"
    override val hotChartSubtitle = "全站最热的歌，每天更新"
    override val privateRadarTitle = "私人雷达"
    override val privateRadarSubtitle = "你还没听过、但会喜欢"
    override val musicRoamingTitle = "音乐漫游"
    override val musicRoamingSubtitle = "无限探索相似歌曲"

    override val shelfRecommendPlaylists = "推荐歌单"
    override val shelfDiscoverNewSongs = "发现新歌"
    override val shelfNewSongExpress = "新歌速递"
    override val shelfStyleRecommend = "风格推荐"
    override val shelfNewAlbums = "新碟上架"
    override val shelfKugouToplists = "酷狗排行榜"
    override val sourceKugouDiscover = "酷狗发现"
    override val toastDailyNoSongs = "每日推荐暂无歌曲"
    override val toastDiscoverNoSongs = "暂无可播放的发现推荐歌曲"
    override val toastAddedToPlayNext = "已添加至下一首播放"
    override val toastToplistEmpty = "榜单暂无曲目"
    override val toastLoggedOut = "已退出当前账户"
    override val toastRoamingStarted = "已开启相似歌曲漫游"
    override val toastRoamingNoSimilar = "未找到相关相似歌曲"
    override val toastQueueAndDailyEmpty = "播放列表中没有歌曲且无法获取今日推荐"
    override val toastHeartModeStarted = "已开启心动模式"
    override val toastHeartModeFailed = "获取心动推荐失败"
    override val toastPlaySongFirst = "请先播放一首歌曲"
    override val toastLoginKugouFirst = "请先登录酷狗账号"
    override val toastLoginAccountFirst = "请先登录账号"
    override val toastPersonalFmEmpty = "暂无可播放的私人FM歌曲"

    override val dailyLoginRequired = "请先登录网易云音乐账号"
    override val dailyFilterPlaceholder = "搜索当前列表歌曲或歌手"
    override val dailyFilterClearDesc = "清除"
    override val dailyNoMatchingSongs = "没有匹配的歌曲"
    override val dailyEmptySongs = "暂无推荐歌曲"
    override val dailyAddedToLiked = "已添加到我喜欢的音乐"
    override val dailyActionFailed = "操作失败"
    override val dailyMoreActionsDesc = "更多操作"
    override val dailyMoreDesc = "更多"
    override val dailyAddToPlaylist = "添加到播放列表"
    override val dailyAddAllToPlaylist = "全部添加到播放列表"
    override val dailyLocatePlayingDesc = "定位到正在播放的歌曲"
    override val dailyHistoryBadge = "历史日推"
    override val dailyHistoryLoading = "正在加载历史日推…"
    override val dailyBackToToday = "回到今日"
    override val dailyPlayButton = "播放"
    override val dailyShufflePlayDesc = "随机播放"
    override val dailySearchListDesc = "搜索列表"
    override val dailyActionHistory = "历史"
    override val dailyActionStyle = "风格"
    override val dailyMultiSelect = "多选操作"
    override val dailyNoAvailableActions = "当前列表暂无可用操作"
    override val dailySelectStyleTitle = "选择推荐风格"
    override val dailyStyleSearchPlaceholder = "搜索风格标签"
    override val dailyStyleRecentlyUsed = "最近用过"
    override val dailyStyleCurrentCombo = "当前组合"
    override val dailyStyleLabel = "风格"
    override val dailyTodayLabel = "今日推荐"
    override val dailyMyStyleLabel = "我的风格"
    override val dailyCalendarPrevMonthDesc = "上个月"
    override val dailyCalendarNextMonthDesc = "下个月"
    override val dailyHistoryEmpty = "暂无可用历史日推"
    override val dailyCalendarWeekHeaders = listOf("一", "二", "三", "四", "五", "六", "日")
    override val dailyLoadingToday = "正在加载今日推荐…"
    override val dailyLoadFailed = "加载失败"
    override val dailyMyStyleDefaultSummary = "按你的偏好生成"
    override val dailySwitchingStyleLoading = "正在切换并生成推荐…"
    override val dailyToastAddedToQueue = "已添加到播放列表"
    override val dailyToastDislikedSimilar = "已减少此类推荐"

    override fun dailyRecommendDateSubtitle(month: Int, day: Int) = "根据你的口味 · ${month}月${day}日"
    override fun songCountBadge(count: Int) = "$count 首"
    override fun personalFmPlayingSubtitle(modeName: String) = "${modeName}模式 · 正在播放"
    override fun personalFmIdleSubtitle(modeName: String, modeDesc: String) = "${modeName}模式 · $modeDesc"

    override fun fmModeName(mode: PersonalFmMode) = when (mode) {
        PersonalFmMode.DEFAULT -> fmModeDefaultName
        PersonalFmMode.FAMILIAR -> fmModeFamiliarName
        PersonalFmMode.EXPLORE -> fmModeExploreName
        PersonalFmMode.EXERCISE -> fmModeExerciseName
        PersonalFmMode.FOCUS -> fmModeFocusName
        PersonalFmMode.NIGHT_EMO -> fmModeNightEmoName
    }

    override fun fmModeDesc(mode: PersonalFmMode) = when (mode) {
        PersonalFmMode.DEFAULT -> fmModeDefaultDesc
        PersonalFmMode.FAMILIAR -> fmModeFamiliarDesc
        PersonalFmMode.EXPLORE -> fmModeExploreDesc
        PersonalFmMode.EXERCISE -> fmModeExerciseDesc
        PersonalFmMode.FOCUS -> fmModeFocusDesc
        PersonalFmMode.NIGHT_EMO -> fmModeNightEmoDesc
    }

    override fun shelfStyleRecommendTitled(title: String) = "风格推荐 · $title"
    override fun toastWelcomeBack(nickname: String) = "登录成功，欢迎回来，${nickname}！"
    override fun toastRoamingTrackStarted(songName: String) = "已为您开启《${songName}》的漫游"
    override fun toastHeartModeFromTrack(songName: String) = "已从《${songName}》开启心动模式"
    override fun dailyAddedManyPlayNext(count: Int) = "已添加 $count 首至下一首播放"
    override fun dailyAddedManyToPlaylist(count: Int) = "已添加 $count 首到播放列表"
    override fun dailyHistorySubtitle(songsCount: Int) = "$songsCount 首 · 当日每日推荐歌单"
    override fun dailyCalendarMonthTitle(year: Int, month: Int) = "${year}年${month}月"

    override fun weekdayShort(isoDayOfWeek: Int) = when (isoDayOfWeek) {
        1 -> "周一"
        2 -> "周二"
        3 -> "周三"
        4 -> "周四"
        5 -> "周五"
        6 -> "周六"
        else -> "周日"
    }

    override fun dailyTodayBadge(month: Int, day: Int, weekdayLabel: String) = "${month}月${day}日 · $weekdayLabel"
    override fun dailyStyleCategoryBadge(categoryName: String) = "风格 · $categoryName"
    override fun dailyTodayDesc(countPrefix: String) = "${countPrefix}根据你最近的收听生成"
    override fun dailyRecentStyleDesc(countPrefix: String, styleName: String) = "${countPrefix}按「${styleName}」风格生成"
    override fun dailySongCountPrefix(count: Int) = "$count 首 · "
    override fun dailyHistoryContext(date: String) = "历史日推 · $date"
    override fun dailyStyleContext(styleName: String) = "风格日推 · $styleName"
}

internal val ZhCnLibraryStrings: LibraryStrings = object : LibraryStrings {
    override val libraryTitle = "音乐库"
    override val searchPlaceholder = "搜索您的收藏内容..."
    override val clearDesc = "清除"
    override val userAvatarDesc = "用户头像"
    override val createPlaylistDesc = "创建歌单"
    override val loginToCreatePlaylistToast = "请先登录以创建歌单！"
    override val emptySearchResult = "未找到相关收藏项"
    override val emptyListPrompt = "列表为空，快去添加吧！"
    override val deletePlaylistTitle = "删除歌单"
    override val adjustOrderTitle = "调整歌单顺序"
    override val doneAction = "完成"
    override val switchViewDesc = "切换视图"

    override val newPlaylistTitle = "新建歌单"
    override val newPlaylistPrompt = "请输入新歌单的名称："
    override val playlistNameLabel = "歌单名称"
    override val playlistNameEmptyToast = "名字不能为空哦！"
    override val createAction = "创建"
    override val sortOrderTitle = "选择排序方式"
    override val sortRecentlyPlayed = "最近播放"
    override val sortName = "字母排序"
    override val sortCustom = "自定义"
    override val selectedDesc = "已选择"

    override val pinnedDesc = "已置顶"
    override val pinAction = "置顶"
    override val unpinAction = "取消置顶"
    override val reorderAction = "修改位置"
    override val sharePlaylist = "分享歌单"
    override val downloadPlaylist = "下载歌单"
    override val uncollectPlaylist = "取消收藏歌单"
    override val uncollectAlbum = "取消收藏专辑"
    override val shareAlbum = "分享专辑"
    override val downloadAlbum = "下载专辑"
    override val unfollowArtist = "取消关注歌手"
    override val shareArtist = "分享歌手"
    override val typePlaylist = "歌单"
    override val typeAlbum = "专辑"
    override val typeArtist = "歌手"
    override val ownerFilterMine = "我创建的"
    override val ownerFilterOthers = "其他"
    override val clearFilterDesc = "清除筛选"
    override val localMusicChip = "本地音乐"
    override val dragReorderDesc = "拖拽调整顺序"

    override val loginCardTitle = "开启您的专属乐库"
    override val loginCardSubtitle = "登录后即可同步您的歌单、收藏的歌手与专辑。"
    override val loginNowButton = "立即登录"

    override val listenRankTitle = "听歌排行的歌单"
    override val listenRankSubtitle = "歌单 · 听歌排行统计"
    override val recentPlayTitle = "最近播放"
    override val recentPlaySubtitle = "最近听歌记录"
    override val toastPlaylistCreated = "歌单创建成功！"
    override val toastKugouDisabled = "酷狗音乐平台未启用"
    override val toastPlatformCreatePlaylistUnsupported = "暂不支持该平台创建歌单"
    override val toastLoginSyncingLibrary = "登录成功，正在同步乐库..."
    override val toastPlaylistOrderSaved = "歌单排序已保存"
    override val toastPlaylistDeleted = "歌单已删除"
    override val toastPlaylistUncollected = "已取消收藏歌单"
    override val toastAlbumUncollected = "已取消收藏专辑"
    override val toastArtistUnfollowed = "已取消关注歌手"
    override val toastPlatformUncollectAlbumUnsupported = "该平台暂不支持取消收藏专辑"
    override val toastIncompleteDownloadInfo = "歌单/专辑信息不完整，无法下载"
    override val toastNoDownloadableAlbumTracks = "该专辑没有可下载的歌曲"
    override val toastNoDownloadablePlaylistTracks = "该歌单没有可下载的歌曲"
    override val toastIncompletePlayInfo = "数据信息不完整，无法播放"
    override val toastNoPlayableAlbumTracks = "该专辑没有可播放的歌曲"
    override val toastNoPlayablePlaylistTracks = "该歌单没有可播放的歌曲"
    override val toastArtistNoHotTracks = "该歌手暂无热门歌曲"
    override val toastAddedToPlayNext = "已添加到下一首播放"
    override val toastIncompletePlayNextInfo = "数据信息不完整，无法添加到下一首"
    override val toastNoRecentPlays = "暂无最近播放记录"
    override val toastPlatformPlayAlbumUnsupported = "该平台暂不支持直接播放专辑"
    override val toastCoverUpdated = "封面已更新"
    override val toastUpdateNameAndDescFailed = "修改歌单名称和简介失败"
    override val toastUpdateNameFailed = "修改歌单名称失败"
    override val toastUpdateDescFailed = "修改歌单简介失败"
    override val toastPlaylistInfoUpdated = "歌单信息已更新"

    override fun shareChooserTitle(typeLabel: String) = "分享$typeLabel"
    override fun totalSongsSupportingText(count: Int) = "共 $count 首"
    override fun deletePlaylistConfirmMessage(title: String) = "确定要删除歌单「${title}」吗？删除后不可恢复。"
    override fun filterPlaylistLabel(count: Int) = if (count > 0) "歌单 $count" else "歌单"
    override fun filterAlbumLabel(count: Int) = if (count > 0) "专辑 $count" else "专辑"
    override fun filterArtistLabel(count: Int) = if (count > 0) "歌手 $count" else "歌手"
    override fun itemSubtitleWithCount(subtitle: String, trackCount: Int) = "$subtitle • ${trackCount}首"
    override fun playlistSubtitleWithCreator(creator: String) = "歌单 · $creator"
    override fun albumSubtitleWithArtists(artists: String) = "专辑 · $artists"
    override fun kugouCollectedPlaylistSubtitle(owner: String) = "收藏歌单" + if (owner.isNotBlank()) " · $owner" else ""
    override fun kugouPlaylistSubtitle(owner: String) = "歌单" + if (owner.isNotBlank()) " · $owner" else ""
    override fun toastPinned(title: String) = "已置顶: $title"
    override fun toastUnpinned(title: String) = "已取消置顶: $title"
}

internal val ZhCnSearchStrings: SearchStrings = object : SearchStrings {
    override val openSidebarDesc = "打开侧边栏"
    override val searchTitle = "搜索"
    override val defaultSearchHint = "搜索你想听的"
    override val audioRecognitionDesc = "听歌识曲"
    override val clearSearchBoxDesc = "清空搜索框"
    override val typingEmptyTitle = "搜索歌曲、歌手、专辑或歌单"
    override val recentSearchesTitle = "最近搜索"
    override val clearHistoryAction = "清空"
    override val suggestionArtist = "歌手"
    override val suggestionAlbum = "专辑"
    override val suggestionSong = "单曲"
    override val searchInNetease = "在网易云中搜索"
    override val loginKugouFirstToast = "请先登录酷狗账号"

    override val hotSearchHeader = "热搜榜"
    override val hotTagsHeader = "精品歌单"
    override val hotSearchNo1Tag = "热搜 No.1"
    override val categoryEmptyTitle = "该分类下暂时没有歌单"

    override val typeComplex = "综合"
    override val typeSong = "单曲"
    override val typeAlbum = "专辑"
    override val typeArtist = "歌手"
    override val typePlaylist = "歌单"
    override val typeRadio = "电台"
    override val typeProgram = "节目"
    override val typeLyric = "歌词"
    override val tabLoading = "加载中"
    override val tabFailed = "失败"
    override val moreActionsDesc = "更多操作"

    override val searchSourceLabel = "搜索"
    override val toastLoginSyncing = "登录成功，正在同步数据..."
    override val kugouHotLoadFailed = "酷狗热搜加载失败"
    override val externalServiceNotFound = "未找到该平台搜索服务"
    override val searchFailed = "搜索失败"
    override val noAudioSourcePlugin = "当前平台暂无可用换源插件"
    override val toastAddedToLiked = "已添加到我喜欢的音乐"
    override val toastRemovedFromLiked = "已从我喜欢的音乐中移除"
    override val toastFollowed = "已关注"
    override val toastUnfollowed = "已取消关注"
    override val toastSubscribed = "已订阅"
    override val toastUnsubscribed = "已取消订阅"
    override val kugouDisabledError = "酷狗音乐平台已关闭"

    override val platformNameNetease = "网易云音乐"
    override val platformNameKugou = "酷狗音乐"
    override val platformNameMigu = "咪咕音乐"
    override val platformNameKuwo = "酷我音乐"
    override val platformNameQq = "QQ音乐"
    override val platformNameLx = "自定义插件"
    override val platformNameLocal = "本地音乐"
    override val platformShortNetease = "网易云"
    override val platformShortKugou = "酷狗"
    override val platformShortMigu = "咪咕"
    override val platformShortKuwo = "酷我"
    override val platformShortQq = "QQ音乐"
    override val platformShortLx = "插件"
    override val platformShortLocal = "本地"

    override fun deleteHistoryDesc(keyword: String) = "删除搜索记录 $keyword"
    override fun searchExactQueryTitle(query: String) = "搜索“$query”"
    override fun fillSuggestionDesc(text: String) = "填入 $text"
    override fun playTrackDesc(trackName: String) = "播放 $trackName"

    override fun formatCompactCount(count: Long): String = when {
        count >= 100_000_000L -> "${(count / 10_000_000L) / 10.0}亿"
        count >= 10_000L -> {
            val wan = count / 10_000.0
            if (wan >= 100) "${wan.toInt()}万" else String.format(Locale.ROOT, "%.1f万", wan).replace(".0万", "万")
        }
        else -> count.toString()
    }

    override fun categoryTotalPlaylists(total: Int) = "共 $total 个精品歌单"
    override fun externalEmptyTitle(platformName: String) = "在${platformName}未找到相关歌曲"
    override fun externalResultCount(platformName: String, count: Int) = "在 $platformName 找到 $count 首歌曲"
    override fun resultEmptyTitle(typeLabel: String) = "没有找到相关$typeLabel"
    override fun resultTotalCount(count: Int, typeLabel: String) = "找到 $count 个$typeLabel"
    override fun playlistTrackCount(count: Int) = "${count}首"
    override fun radioProgramCount(count: Int) = "$count 期"

    override fun searchTypeLabel(type: SearchType) = when (type) {
        SearchType.SONG -> typeSong
        SearchType.ALBUM -> typeAlbum
        SearchType.ARTIST -> typeArtist
        SearchType.PLAYLIST -> typePlaylist
        SearchType.RADIO -> typeRadio
        SearchType.PROGRAM -> typeProgram
        SearchType.LYRIC -> typeLyric
    }

    override fun kugouSearchTypeLabel(type: KugouSearchType) = when (type) {
        KugouSearchType.COMPLEX -> typeComplex
        KugouSearchType.SONG -> typeSong
        KugouSearchType.PLAYLIST -> typePlaylist
        KugouSearchType.ALBUM -> typeAlbum
        KugouSearchType.ARTIST -> typeArtist
        KugouSearchType.LYRIC -> typeLyric
    }

    override fun platformDisplayName(platform: MusicPlatform) = when (platform) {
        MusicPlatform.NETEASE -> platformNameNetease
        MusicPlatform.KUGOU -> platformNameKugou
        MusicPlatform.MIGU -> platformNameMigu
        MusicPlatform.KUWO -> platformNameKuwo
        MusicPlatform.QQ -> platformNameQq
        MusicPlatform.LX -> platformNameLx
        MusicPlatform.LOCAL -> platformNameLocal
    }

    override fun platformShortName(platform: MusicPlatform) = when (platform) {
        MusicPlatform.NETEASE -> platformShortNetease
        MusicPlatform.KUGOU -> platformShortKugou
        MusicPlatform.MIGU -> platformShortMigu
        MusicPlatform.KUWO -> platformShortKuwo
        MusicPlatform.QQ -> platformShortQq
        MusicPlatform.LX -> platformShortLx
        MusicPlatform.LOCAL -> platformShortLocal
    }

    override fun platformBadgeName(platform: MusicPlatform) = if (platform == MusicPlatform.QQ) "QQ" else platformShortName(platform)
}
