package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 音乐库页面、弹层与操作提示文案
@Immutable
interface LibraryStrings {
    val libraryTitle: String
    val searchPlaceholder: String
    val clearDesc: String
    val userAvatarDesc: String
    val createPlaylistDesc: String
    val loginToCreatePlaylistToast: String
    val emptySearchResult: String
    val emptyListPrompt: String
    val deletePlaylistTitle: String
    val adjustOrderTitle: String
    val doneAction: String
    val switchViewDesc: String

    // 弹层：新建歌单与排序
    val newPlaylistTitle: String
    val newPlaylistPrompt: String
    val playlistNameLabel: String
    val playlistNameEmptyToast: String
    val createAction: String
    val sortOrderTitle: String
    val sortRecentlyPlayed: String
    val sortName: String
    val sortCustom: String
    val selectedDesc: String

    // 条目操作与分类筛选
    val pinnedDesc: String
    val pinAction: String
    val unpinAction: String
    val reorderAction: String
    val sharePlaylist: String
    val downloadPlaylist: String
    val uncollectPlaylist: String
    val uncollectAlbum: String
    val shareAlbum: String
    val downloadAlbum: String
    val unfollowArtist: String
    val shareArtist: String
    val typePlaylist: String
    val typeAlbum: String
    val typeArtist: String
    val ownerFilterMine: String
    val ownerFilterOthers: String
    val clearFilterDesc: String
    val localMusicChip: String
    val dragReorderDesc: String

    // 未登录引导卡片
    val loginCardTitle: String
    val loginCardSubtitle: String
    val loginNowButton: String

    // 列表虚拟项与业务提示
    val listenRankTitle: String
    val listenRankSubtitle: String
    val recentPlayTitle: String
    val recentPlaySubtitle: String
    val toastPlaylistCreated: String
    val toastKugouDisabled: String
    val toastPlatformCreatePlaylistUnsupported: String
    val toastLoginSyncingLibrary: String
    val toastPlaylistOrderSaved: String
    val toastPlaylistDeleted: String
    val toastPlaylistUncollected: String
    val toastAlbumUncollected: String
    val toastArtistUnfollowed: String
    val toastPlatformUncollectAlbumUnsupported: String
    val toastIncompleteDownloadInfo: String
    val toastNoDownloadableAlbumTracks: String
    val toastNoDownloadablePlaylistTracks: String
    val toastIncompletePlayInfo: String
    val toastNoPlayableAlbumTracks: String
    val toastNoPlayablePlaylistTracks: String
    val toastArtistNoHotTracks: String
    val toastAddedToPlayNext: String
    val toastIncompletePlayNextInfo: String
    val toastNoRecentPlays: String
    val toastPlatformPlayAlbumUnsupported: String
    val toastCoverUpdated: String
    val toastUpdateNameAndDescFailed: String
    val toastUpdateNameFailed: String
    val toastUpdateDescFailed: String
    val toastPlaylistInfoUpdated: String

    fun shareChooserTitle(typeLabel: String): String
    fun totalSongsSupportingText(count: Int): String
    fun deletePlaylistConfirmMessage(title: String): String
    fun filterPlaylistLabel(count: Int): String
    fun filterAlbumLabel(count: Int): String
    fun filterArtistLabel(count: Int): String
    fun itemSubtitleWithCount(subtitle: String, trackCount: Int): String
    fun playlistSubtitleWithCreator(creator: String): String
    fun albumSubtitleWithArtists(artists: String): String
    fun kugouCollectedPlaylistSubtitle(owner: String): String
    fun kugouPlaylistSubtitle(owner: String): String
    fun toastPinned(title: String): String
    fun toastUnpinned(title: String): String
}
