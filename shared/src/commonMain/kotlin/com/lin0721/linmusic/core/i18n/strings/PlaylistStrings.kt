package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable
import com.lin0721.linmusic.feature.playlist.presentation.PlaylistSortKey

// 歌单与专辑详情页、操作弹层及业务提示文案
@Immutable
interface PlaylistStrings {
    // 顶部栏、头部与通用状态
    val typePlaylist: String
    val typeAlbum: String
    val loadFailed: String
    val madeForYouLabel: String
    val recordStatsSubtitle: String
    val expandDescriptionDesc: String
    val subscribeDesc: String
    val unsubscribeDesc: String
    val commentsDesc: String
    val shareDesc: String
    val moreDesc: String
    val moreActionsDesc: String
    val shufflePlay: String
    val playDesc: String
    val pauseDesc: String
    val locatePlayingDesc: String
    val doneAction: String
    val reorderSongsTitle: String
    val searchInPlaylistPlaceholder: String
    val clearDesc: String

    // 操作胶囊与排序弹层
    val addAction: String
    val editAction: String
    val playlistInfoAction: String
    val sortSheetTitle: String
    val sortDefault: String
    val sortTitle: String
    val sortArtist: String
    val sortDuration: String
    val sortKeyCustom: String
    val sortKeyTitle: String
    val sortKeyArtist: String
    val sortKeyAlbum: String
    val sortKeyAdded: String
    val sortKeyDuration: String

    // 日推历史与听歌排行筛选
    val historyToday: String
    val recordRecentWeek: String
    val recordAllTime: String
    val dailyRecommendTitle: String
    val kugouDailyDescription: String
    val neteaseDailyDescription: String
    val listenRankTitle: String
    val listenRankDescription: String
    val kugouRankDefaultName: String

    // 推荐歌曲与添加音乐弹窗
    val recommendedSongsTitle: String
    val addSongToPlaylistDesc: String
    val refreshRecommendationsDesc: String
    val refreshAction: String
    val addMusicTitle: String
    val addMusicSearchPlaceholder: String
    val addMusicEmptyQueryHint: String
    val addMusicNoResults: String
    val addedDesc: String

    // 编辑歌单信息与导入目标弹窗
    val editPlaylistInfoTitle: String
    val playlistNameLabel: String
    val playlistCoverDesc: String
    val changeCoverDesc: String
    val playlistNamePlaceholder: String
    val playlistDescLabel: String
    val playlistDescPlaceholder: String
    val playlistNameEmptyToast: String
    val addToPlaylistTitle: String
    val newPlaylistAction: String
    val noOtherPlaylists: String

    // 歌曲更多操作与歌单更多菜单
    val playNext: String
    val addToListenTogetherQueue: String
    val likeAction: String
    val unlikeAction: String
    val collectToPlaylist: String
    val shareAction: String
    val reduceRecommend: String
    val noArtistInfoToast: String
    val removeFromPlaylist: String
    val noAlbumInfoToast: String
    val goToArtist: String
    val noLinkedArtistToast: String
    val addToQueue: String
    val deletePlaylistTitle: String

    // 弹窗与多选批量操作
    val batchDownloadHeadline: String
    val batchRemoveTitle: String
    val discardReorderTitle: String
    val discardReorderMessage: String
    val discardAction: String
    val continueEditingAction: String
    val readCroppedCoverFailedToast: String

    // 业务提示与错误信息
    val toastNoPlayableTracks: String
    val toastAddedToPlayNext: String
    val toastNoDownloadableAlbumTracks: String
    val toastNoDownloadablePlaylistTracks: String
    val toastPlaylistSubscribed: String
    val toastKugouDisabled: String
    val toastLoginKugouFirst: String
    val toastLoginRequired: String
    val toastLoginFirst: String
    val toastSongNotFound: String
    val toastCollectionUpdated: String
    val toastCreatedAndAdded: String
    val toastNoPlayableSelected: String
    val toastPlaylistRouterNotReady: String
    val toastExternalDownloadUnsupported: String
    val toastAllAlreadyLiked: String
    val toastKugouSubscribeAlbumUnsupported: String
    val toastAddedToPlaylist: String
    val toastRemovedFromPlaylist: String
    val toastReducedRecommend: String
    val toastAddedToLiked: String
    val toastRemovedFromLiked: String
    val toastCoverUpdated: String
    val toastPlaylistInfoUpdated: String
    val unknownError: String
    val toastUpdateFailed: String
    val toastPlaylistDeleted: String
    val toastAddTrackUnsupported: String
    val toastTrackOrderUpdated: String
    val toastNoDownloadableTracks: String
    val toastAddedToDownloadQueue: String
    val kugouAlbumServiceUnavailable: String
    val kugouPlaylistServiceUnavailable: String
    val kugouDailyServiceUnavailable: String
    val kugouRankServiceUnavailable: String
    val loadTracksFailed: String
    val coverUploadTokenFailed: String
    val coverUploadHostNotFound: String
    val coverUploadMissingDocId: String

    fun sortKeyLabel(key: PlaylistSortKey): String
    fun totalDurationHoursMinutes(hours: Long, minutes: Long): String
    fun totalDurationMinutes(minutes: Long): String
    fun totalDurationSeconds(seconds: Long): String
    fun addedDate(year: Int, month: Int, day: Int): String
    fun historyFullDate(year: Int, month: Int, day: Int): String
    fun formatCompactPlayCount(count: Long): String
    fun trackCountSummary(trackCount: Int, playCountFormatted: String?): String
    fun playTimesCount(count: Int): String
    fun shareTitle(typeLabel: String): String
    fun batchCountSupporting(count: Int): String
    fun batchRemoveConfirmMessage(count: Int): String
    fun songCountShort(count: Int): String
    fun toggleSubscribeTitle(isSubscribed: Boolean, typeLabel: String): String
    fun downloadResourceTitle(typeLabel: String): String
    fun deletePlaylistConfirmMessage(name: String): String
    fun artistWithName(name: String): String
    fun albumWithName(name: String): String
    fun unsupportedEntityError(entityId: String): String
    fun toastAddedPlayNext(added: Int, skipped: Int): String
    fun toastAddedTracksToPlaylist(count: Int): String
    fun toastCreatedPlaylistAndAdded(count: Int): String
    fun toastBatchLikeResult(succeeded: Int, failed: Int): String
    fun toastRemovedTracksFromPlaylist(count: Int): String
    fun toastAddedToQueue(count: Int): String
    fun toastImportedTracks(count: Int): String
    fun toastCreatedAndImportedTracks(count: Int): String
    fun toastSubscribedChanged(subscribed: Boolean, isAlbum: Boolean): String
    fun toastNameUpdatedDescFailed(reason: String): String
    fun toastDescUpdatedNameFailed(reason: String): String
}
