package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable
import com.lin0721.linmusic.feature.podcast.ui.PodcastSubscribedSort
import com.lin0721.linmusic.feature.podcast.ui.PodcastToplistTab

// 播客首页、分类、榜单、我的订阅与电台详情页文案
@Immutable
interface PodcastStrings {
    val filterAll: String
    val seeAll: String
    val continueListeningTitle: String
    val todayPicksTitle: String
    val hotRadiosTitle: String
    val hotRadioChartTitle: String
    val mySubscriptionsTitle: String
    val emptyCategoryRadios: String
    val loginToViewSubsHint: String
    val loginToViewSubsTitle: String
    val goToLogin: String
    val emptySubsTitle: String
    val emptySubsSubtitle: String
    val loadFailed: String

    val subscribedLabel: String
    val subscribeLabel: String
    val newBadge: String
    val finishedLabel: String
    val playDesc: String
    val podcastFallbackName: String

    // 榜单与我的订阅排序
    val toplistTitle: String
    val tabRadioToplist: String
    val tabProgramToplist: String
    val sortRecentUpdate: String
    val sortDefaultOrder: String

    // 电台详情页
    val continuePlaying: String
    val playFromBeginning: String
    val playLatestEpisode: String
    val allEpisodesTitle: String
    val sortNewestFirst: String
    val sortOldestFirst: String
    val multiSelect: String
    val selectRangeAction: String
    val playNextAction: String
    val episodeUnit: String
    val loadingRangeText: String
    val batchDownloadTitle: String
    val selectedDesc: String
    val unselectedDesc: String
    val selectToHere: String
    val downloadedDesc: String
    val downloadEpisodeDesc: String
    val rangeSelectDialogTitle: String
    val rangeStartPlaceholder: String
    val rangeEndPlaceholder: String
    val rangeConfirmAction: String

    // 业务提示
    val toastLoginToSubscribe: String
    val toastSubscribed: String
    val toastUnsubscribed: String
    val toastRangeFetchFailed: String
    val toastNoDownloadableAudio: String
    val toastSelectEpisodesFirst: String

    fun subscribedSortLabel(sort: PodcastSubscribedSort): String
    fun toplistTabLabel(tab: PodcastToplistTab): String
    fun episodeCount(count: Int): String
    fun selectedEpisodesCount(count: Int): String
    fun presetFirstEpisodes(count: Int): String
    fun presetLoadedEpisodes(count: Int): String
    fun presetAllEpisodes(total: Int): String
    fun rangeSelectDialogHint(sortLabel: String, total: Int): String
    fun toastRangeStartExceedsTotal(maxLimit: Int): String
    fun toastRangeSelectedPartial(start: Int, end: Int, count: Int): String
    fun toastRangeSelected(start: Int, end: Int, count: Int): String
    fun toastAddedEpisodesPlayNext(count: Int): String
    fun toastDownloadStarted(name: String): String
    fun formatListenerCount(count: Long): String
    fun formatSubCount(count: Long): String
    fun formatRemaining(remainingMs: Long): String
}
