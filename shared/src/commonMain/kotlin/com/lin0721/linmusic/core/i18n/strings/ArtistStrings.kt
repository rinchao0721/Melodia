package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 歌手详情页、操作弹层及业务提示文案
@Immutable
interface ArtistStrings {
    val tabMusic: String
    val tabAlbums: String
    val tabAbout: String
    val bioTitle: String
    val noBioFallback: String
    val tapToViewFullBio: String
    val similarArtistsTitle: String
    val followButton: String
    val followedButton: String
    val emptyAlbums: String
    val emptySongs: String
    val emptySearchResult: String
    val searchSongsPlaceholder: String
    val searchSongsDesc: String
    val closeSearchDesc: String
    val moreActionsDesc: String
    val detailDesc: String
    val loadFailed: String

    // 歌手操作弹窗与提示
    val artistOptionsTitle: String
    val blockDesc: String
    val unblockDesc: String
    val blockAllSongs: String
    val unblockAllSongs: String
    val blockHint: String
    val unblockHint: String
    val hotSongsFallbackContext: String

    // 业务提示与错误信息
    val toastArtistBlocked: String
    val toastArtistUnblocked: String
    val errorKugouDisabled: String
    val errorUnsupportedPlatform: String
    val errorRouterNotReady: String
    val toastLoginKugouFirst: String
    val toastLoginRequired: String
    val toastFollowed: String
    val toastUnfollowed: String
    val toastAddedToPlayNext: String
    val toastAddedToLiked: String
    val toastRemovedFromLiked: String

    fun aboutArtistTitle(name: String): String
    fun listenersCount(formattedCount: String): String
    fun formatFansCount(count: Long): String
    fun albumSongCount(count: Int): String
    fun errorInvalidArtistId(entityId: String): String
}
