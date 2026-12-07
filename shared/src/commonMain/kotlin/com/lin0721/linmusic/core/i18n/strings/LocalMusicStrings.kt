package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable
import com.lin0721.linmusic.core.localmusic.ui.LocalLibraryTab
import com.lin0721.linmusic.core.localmusic.ui.LocalTrackSortOrder

// 本地音乐曲库、歌单、扫描设置与标签编辑文案
@Immutable
interface LocalMusicStrings {
    // 导航标题与分类标签
    val libraryTitle: String
    val allSongsTitle: String
    val downloadsTitle: String
    val artistsTitle: String
    val albumsTitle: String
    val tabSongs: String
    val tabAlbums: String
    val tabArtists: String
    val tabFolders: String

    // 排序与搜索
    val sortDateDesc: String
    val sortNameAsc: String
    val sortSizeDesc: String
    val sortDesc: String
    val searchLibraryPlaceholder: String
    val searchSongsPlaceholder: String
    val searchDesc: String
    val closeSearchDesc: String
    val clearSearchDesc: String
    val searchEmptyTitle: String
    val searchEmptySubtitle: String
    val noMatchingResults: String

    // 顶部菜单与通用操作
    val moreActionsDesc: String
    val moreDesc: String
    val backDesc: String
    val actionScanLocalMusic: String
    val actionImportAudioFiles: String
    val actionImportPlaylist: String
    val actionScanFilterSettings: String
    val play: String
    val shuffle: String
    val playAll: String
    val shufflePlayDesc: String
    val shufflePlayAllDesc: String
    val allAction: String
    val playContextLocalMusic: String

    // 未知兜底与系统常量展示名称
    val unknownSong: String
    val unknownTrack: String
    val unknownArtist: String
    val unknownAlbum: String
    val variousArtists: String
    val unknownValue: String
    val allFolders: String
    val likedPlaylistName: String

    // 权限、空态与错误态
    val permissionRequiredTitle: String
    val permissionDeniedSubtitle: String
    val permissionPromptSubtitle: String
    val grantPermissionAction: String
    val emptyNoLocalAudio: String
    val emptyDownloadsTitle: String
    val emptyDownloadsSubtitle: String
    val artistMissingTitle: String
    val albumMissingTitle: String
    val scanFailedError: String

    // 曲目菜单、详情与删除确认
    val optionPlayNext: String
    val optionLike: String
    val optionUnlike: String
    val optionAddToLocalPlaylist: String
    val optionRemoveFromPlaylist: String
    val optionShareFile: String
    val optionEditTags: String
    val optionViewDetails: String
    val optionDelete: String
    val optionDeleteLocalFile: String
    val removeTrackDialogTitle: String
    val deleteFileDialogTitle: String
    val removeAction: String

    val sourceMelodiaDownload: String
    val sourceDeviceLocalFile: String
    val detailArtistLabel: String
    val detailAlbumLabel: String
    val detailFormatLabel: String
    val detailDurationLabel: String
    val detailSizeLabel: String
    val detailSourceLabel: String
    val detailPathLabel: String

    // 批量多选
    val selectedDesc: String
    val unselectedDesc: String
    val multiSelectDesc: String
    val exitMultiSelectDesc: String
    val deleteSelectedDesc: String
    val batchProcessDialogTitle: String

    // 本地歌单
    val localPlaylistsTitle: String
    val newPlaylistAction: String
    val emptyPlaylistsTitle: String
    val emptyPlaylistsSubtitle: String
    val createEmptyPlaylist: String
    val createFromFolder: String
    val newLocalPlaylistDialogTitle: String
    val createAction: String
    val createAndAddAction: String
    val includedDesc: String
    val notIncludedDesc: String
    val editPlaylistTitle: String
    val renameAction: String
    val renamePlaylistDialogTitle: String
    val deletePlaylistAction: String
    val emptyPlaylistTracksTitle: String
    val emptyLikedPlaylistSubtitle: String
    val emptyCustomPlaylistSubtitle: String
    val playlistNotFoundTitle: String
    val removeFolderSourceTitle: String
    val folderSourcesTitle: String
    val removeFolderSourceDesc: String
    val discardChangesDesc: String
    val doneAction: String
    val dragToReorderHint: String
    val dragReorderDesc: String

    // 扫描与过滤设置
    val scanSettingsTitle: String
    val filterGroupTitle: String
    val ignoreShortAudioTitle: String
    val ignoreShortAudioSubtitleDefault: String
    val noFilterLabel: String
    val threeMinutesLabel: String
    val scanFoldersGroupTitle: String
    val noScannedAudioFolders: String
    val authorizedFoldersGroupTitle: String
    val importingLabel: String
    val addFolderTitle: String
    val addFolderSubtitle: String
    val removeAuthorizedFolderTitle: String

    // 标签编辑器与写入校验
    val tagEditorTitle: String
    val replaceCoverAction: String
    val removeCoverAction: String
    val tagFieldTitle: String
    val tagFieldArtist: String
    val tagFieldArtistHint: String
    val tagFieldAlbum: String
    val tagFieldAlbumArtist: String
    val tagFieldYear: String
    val tagFieldTrackNumber: String
    val tagFieldLyrics: String
    val tagReauthTitle: String
    val tagReauthMessage: String
    val goAuthorizeAction: String
    val discardEditTitle: String
    val discardEditMessage: String
    val toastNoEditPermission: String
    val toastTagSaved: String
    val toastReadCoverFailed: String
    val errorTrackNotFound: String
    val errorCannotReadTags: String
    val toastAcquirePermissionFailed: String
    val toastSelectSameFile: String
    val tagErrorCannotOpenFile: String
    val tagErrorUnsupportedFormat: String
    val tagErrorNoWritePermission: String
    val tagErrorFileNotFound: String
    val tagErrorWriteFailed: String
    val tagValidationTitleEmpty: String
    val tagValidationYearInvalid: String
    val tagValidationTrackNumberInvalid: String

    // 业务提示与 Toast
    val toastLoginSyncing: String
    val toastAddedToPlayNext: String
    val toastAddedToLiked: String
    val toastRemovedFromLiked: String
    val toastOperationFailed: String
    val importFilesEmptyTip: String
    val importFilesAllSkippedTip: String
    val importFolderEmptyTip: String
    val importFolderAllSkippedTip: String
    val unknownError: String
    val toastRemovedFromLocalMusic: String
    val toastDeleted: String
    val toastDeleteFailed: String
    val toastCreatePlaylistFailed: String
    val toastCreatePlaylistFromFolderFailed: String
    val toastFolderSourceRemoved: String
    val toastRemoveFolderSourceFailed: String
    val toastRenameFailed: String
    val toastDeletePlaylistFailed: String
    val toastRemovedFromPlaylist: String
    val toastSaveFailed: String
    val toastRemoveFailed: String

    fun libraryTabLabel(tab: LocalLibraryTab): String
    fun sortOrderLabel(order: LocalTrackSortOrder): String
    fun displayArtist(raw: String): String
    fun displayAlbum(raw: String?): String
    fun displayPlaylistName(isLiked: Boolean, name: String): String

    fun songCount(count: Int): String
    fun totalSongCount(count: Int): String
    fun totalSongsCount(count: Int): String
    fun totalAlbumsCount(count: Int): String
    fun totalArtistsCount(count: Int): String
    fun artistSummary(trackCount: Int, albumCount: Int): String
    fun artistLibrarySummary(trackCount: Int, albumCount: Int): String
    fun albumSummary(artist: String, trackCount: Int): String
    fun trackSubtitle(artist: String, albumOrNull: String?): String
    fun durationMinutes(minutes: Long): String
    fun resumePlaybackTitle(trackTitle: String): String
    fun resumePlaybackSubtitle(artist: String, count: Int): String

    fun searchSectionSongs(count: Int): String
    fun searchSectionAlbums(count: Int): String
    fun searchSectionArtists(count: Int): String

    fun shareTrackChooserTitle(title: String): String
    fun removeTrackDialogMessage(title: String): String
    fun deleteFileDialogMessage(title: String): String
    fun batchProcessDialogMessage(count: Int): String

    fun addToLocalPlaylistTitle(singleTitle: String?, count: Int): String
    fun playlistItemSubtitle(trackCount: Int, contained: Boolean): String
    fun playlistListSubtitle(trackCount: Int, folderCount: Int): String
    fun deletePlaylistMessage(name: String, importedCount: Int): String
    fun removeFolderSourceMessage(playlistName: String, folderName: String, importedCount: Int): String
    fun removeTrackFromPlaylistDesc(title: String): String

    fun hiddenTracksSubtitle(hiddenCount: Int): String
    fun secondsLabel(sec: Int): String
    fun folderTrackCountPath(trackCount: Int, path: String): String
    fun removeAuthorizedFolderMessage(importedCount: Int): String
    fun importedTrackCount(count: Int): String
    fun removeFolderDesc(name: String): String

    fun toastImportSummary(addedCount: Int, skippedCount: Int): String
    fun toastImportFailed(reason: String?): String
    fun toastBatchProcessed(count: Int): String
    fun toastPlaylistCreated(name: String, hasInitialTracks: Boolean): String
    fun toastImportedToExistingPlaylist(addedCount: Int, playlistName: String): String
    fun toastCreatedPlaylistFromFolder(addedCount: Int, playlistName: String): String
    fun toastAuthorizedFolderImportedToExisting(addedCount: Int, playlistName: String): String
    fun toastAuthorizedFolderCreatedPlaylist(addedCount: Int, playlistName: String): String
    fun toastPlaylistTrackToggled(playlistName: String, removed: Boolean): String
    fun toastAddedTracksToPlaylist(addedCount: Int, playlistName: String): String
    fun toastPlaylistDeleted(name: String): String
    fun toastRemovedFolder(name: String): String
}
