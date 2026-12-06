package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.search.domain.SearchType
import com.lin0721.linmusic.feature.search.ui.KugouSearchType

// 搜索页、发现词与分类歌单页文案
@Immutable
interface SearchStrings {
    // 顶部栏与输入面板
    val openSidebarDesc: String
    val searchTitle: String
    val defaultSearchHint: String
    val audioRecognitionDesc: String
    val clearSearchBoxDesc: String
    val typingEmptyTitle: String
    val recentSearchesTitle: String
    val clearHistoryAction: String
    val suggestionArtist: String
    val suggestionAlbum: String
    val suggestionSong: String
    val searchInNetease: String
    val loginKugouFirstToast: String

    // 发现区与分类歌单
    val hotSearchHeader: String
    val hotTagsHeader: String
    val hotSearchNo1Tag: String
    val categoryEmptyTitle: String

    // 结果类型与角标
    val typeComplex: String
    val typeSong: String
    val typeAlbum: String
    val typeArtist: String
    val typePlaylist: String
    val typeRadio: String
    val typeProgram: String
    val typeLyric: String
    val tabLoading: String
    val tabFailed: String
    val moreActionsDesc: String

    // 业务提示与平台名称
    val searchSourceLabel: String
    val toastLoginSyncing: String
    val kugouHotLoadFailed: String
    val externalServiceNotFound: String
    val searchFailed: String
    val noAudioSourcePlugin: String
    val toastAddedToLiked: String
    val toastRemovedFromLiked: String
    val toastFollowed: String
    val toastUnfollowed: String
    val toastSubscribed: String
    val toastUnsubscribed: String
    val kugouDisabledError: String

    val platformNameNetease: String
    val platformNameKugou: String
    val platformNameMigu: String
    val platformNameKuwo: String
    val platformNameQq: String
    val platformNameLx: String
    val platformNameLocal: String
    val platformShortNetease: String
    val platformShortKugou: String
    val platformShortMigu: String
    val platformShortKuwo: String
    val platformShortQq: String
    val platformShortLx: String
    val platformShortLocal: String

    fun deleteHistoryDesc(keyword: String): String
    fun searchExactQueryTitle(query: String): String
    fun fillSuggestionDesc(text: String): String
    fun playTrackDesc(trackName: String): String
    fun formatCompactCount(count: Long): String
    fun categoryTotalPlaylists(total: Int): String
    fun externalEmptyTitle(platformName: String): String
    fun externalResultCount(platformName: String, count: Int): String
    fun resultEmptyTitle(typeLabel: String): String
    fun resultTotalCount(count: Int, typeLabel: String): String
    fun playlistTrackCount(count: Int): String
    fun radioProgramCount(count: Int): String
    fun searchTypeLabel(type: SearchType): String
    fun kugouSearchTypeLabel(type: KugouSearchType): String
    fun platformDisplayName(platform: MusicPlatform): String
    fun platformShortName(platform: MusicPlatform): String
    fun platformBadgeName(platform: MusicPlatform): String
}
