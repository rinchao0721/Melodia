package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 跨页面公共 UI 组件、歌单收藏弹窗、多选工具栏与更新检查提示文案
@Immutable
interface CoreUiStrings {
    val chooseArtistTitle: String
    val coverPreviewDesc: String
    val savingLabel: String
    val saveImageButton: String
    val saveImageFailedRetryToast: String
    val storagePermissionRequiredForImageToast: String

    val createPlaylistAndCollectTitle: String
    val createAndCollectButton: String
    val newPlaylistNamePrompt: String
    val playlistNamePlaceholder: String
    val playlistNameEmptyToast: String

    val sortDefault: String
    val sortByName: String
    val likedSongsTitle: String
    val noMatchingPlaylists: String
    val noOtherPlaylists: String
    val done: String
    val saveLocationTitle: String
    val newPlaylistAction: String
    val findPlaylistPlaceholder: String
    val sortDesc: String

    val copyLabelTitle: String
    val copyLabelArtist: String
    val downloadedFuzzyDesc: String
    val downloadedDesc: String

    val trackUnit: String
    val exitSelectionDesc: String
    val selectAll: String
    val deselectAll: String

    val updateCheckingToast: String
    val updateDevUnsupportedToast: String
    val updateAlreadyLatestToast: String
    val updateCheckFailedToast: String

    fun playlistSongCount(countText: String): String
    fun selectedCount(count: Int, unit: String): String
    fun selectedSongCount(count: Int): String
    fun copiedLabelToast(label: String): String
}
