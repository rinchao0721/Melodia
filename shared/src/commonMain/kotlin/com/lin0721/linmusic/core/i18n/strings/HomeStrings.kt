package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable
import com.lin0721.linmusic.core.player.PersonalFmMode

// 首页与每日推荐页文案
@Immutable
interface HomeStrings {
    // 顶部栏与内容筛选
    val userAvatarDesc: String
    val notLoggedInDesc: String
    val discoverTitle: String
    val filterAll: String
    val filterMusic: String
    val filterPodcast: String
    val filterLatest: String
    val filterFollowNew: String
    val localModeTitle: String
    val localModeSubtitle: String
    val openLocalMusic: String
    val showAll: String
    val loadErrorMessage: String
    val kugouMusicEmptyCategories: String
    val kugouMusicEmptyPlaylists: String
    val kugouFollowNewEmpty: String

    // 卡片类型与菜单
    val kindPlaylist: String
    val kindAlbum: String
    val kindSong: String
    val kindVoice: String
    val kindRank: String
    val playNow: String
    val playNext: String

    // 为你定制与每日推荐卡片
    val todayForYouTitle: String
    val forYouSectionTitle: String
    val dailyRecommendTitle: String
    val playDailyRecommendDesc: String
    val personalFmTitle: String
    val fmModeDefaultName: String
    val fmModeDefaultDesc: String
    val fmModeFamiliarName: String
    val fmModeFamiliarDesc: String
    val fmModeExploreName: String
    val fmModeExploreDesc: String
    val fmModeExerciseName: String
    val fmModeExerciseDesc: String
    val fmModeFocusName: String
    val fmModeFocusDesc: String
    val fmModeNightEmoName: String
    val fmModeNightEmoDesc: String
    val hotChartTitle: String
    val hotChartSubtitle: String
    val privateRadarTitle: String
    val privateRadarSubtitle: String
    val musicRoamingTitle: String
    val musicRoamingSubtitle: String

    // 首页货架与提示
    val shelfRecommendPlaylists: String
    val shelfDiscoverNewSongs: String
    val shelfNewSongExpress: String
    val shelfStyleRecommend: String
    val shelfNewAlbums: String
    val shelfKugouToplists: String
    val sourceKugouDiscover: String
    val toastDailyNoSongs: String
    val toastDiscoverNoSongs: String
    val toastAddedToPlayNext: String
    val toastToplistEmpty: String
    val toastLoggedOut: String
    val toastRoamingStarted: String
    val toastRoamingNoSimilar: String
    val toastQueueAndDailyEmpty: String
    val toastHeartModeStarted: String
    val toastHeartModeFailed: String
    val toastPlaySongFirst: String
    val toastLoginKugouFirst: String
    val toastLoginAccountFirst: String
    val toastPersonalFmEmpty: String

    // 每日推荐详情页
    val dailyLoginRequired: String
    val dailyFilterPlaceholder: String
    val dailyFilterClearDesc: String
    val dailyNoMatchingSongs: String
    val dailyEmptySongs: String
    val dailyAddedToLiked: String
    val dailyActionFailed: String
    val dailyMoreActionsDesc: String
    val dailyMoreDesc: String
    val dailyAddToPlaylist: String
    val dailyAddAllToPlaylist: String
    val dailyLocatePlayingDesc: String
    val dailyHistoryBadge: String
    val dailyHistoryLoading: String
    val dailyBackToToday: String
    val dailyPlayButton: String
    val dailyShufflePlayDesc: String
    val dailySearchListDesc: String
    val dailyActionHistory: String
    val dailyActionStyle: String
    val dailyMultiSelect: String
    val dailyNoAvailableActions: String
    val dailySelectStyleTitle: String
    val dailyStyleSearchPlaceholder: String
    val dailyStyleRecentlyUsed: String
    val dailyStyleCurrentCombo: String
    val dailyStyleLabel: String
    val dailyTodayLabel: String
    val dailyMyStyleLabel: String
    val dailyCalendarPrevMonthDesc: String
    val dailyCalendarNextMonthDesc: String
    val dailyHistoryEmpty: String
    val dailyCalendarWeekHeaders: List<String>
    val dailyLoadingToday: String
    val dailyLoadFailed: String
    val dailyMyStyleDefaultSummary: String
    val dailySwitchingStyleLoading: String
    val dailyToastAddedToQueue: String
    val dailyToastDislikedSimilar: String

    fun dailyRecommendDateSubtitle(month: Int, day: Int): String
    fun songCountBadge(count: Int): String
    fun personalFmPlayingSubtitle(modeName: String): String
    fun personalFmIdleSubtitle(modeName: String, modeDesc: String): String
    fun fmModeName(mode: PersonalFmMode): String
    fun fmModeDesc(mode: PersonalFmMode): String
    fun shelfStyleRecommendTitled(title: String): String
    fun toastWelcomeBack(nickname: String): String
    fun toastRoamingTrackStarted(songName: String): String
    fun toastHeartModeFromTrack(songName: String): String
    fun dailyAddedManyPlayNext(count: Int): String
    fun dailyAddedManyToPlaylist(count: Int): String
    fun dailyHistorySubtitle(songsCount: Int): String
    fun dailyCalendarMonthTitle(year: Int, month: Int): String
    fun weekdayShort(isoDayOfWeek: Int): String
    fun dailyTodayBadge(month: Int, day: Int, weekdayLabel: String): String
    fun dailyStyleCategoryBadge(categoryName: String): String
    fun dailyTodayDesc(countPrefix: String): String
    fun dailyRecentStyleDesc(countPrefix: String, styleName: String): String
    fun dailySongCountPrefix(count: Int): String
    fun dailyHistoryContext(date: String): String
    fun dailyStyleContext(styleName: String): String
}
