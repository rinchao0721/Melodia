package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.LocalMusicStrings
import com.lin0721.linmusic.core.localmusic.domain.LocalPlaylist
import com.lin0721.linmusic.core.localmusic.domain.UNKNOWN_ALBUM_NAME
import com.lin0721.linmusic.core.localmusic.domain.UNKNOWN_ARTIST_NAME
import com.lin0721.linmusic.core.localmusic.ui.LocalLibraryTab
import com.lin0721.linmusic.core.localmusic.ui.LocalTrackSortOrder

internal val ZhCnLocalMusicStrings: LocalMusicStrings = object : LocalMusicStrings {
    override val libraryTitle = "曲库"
    override val allSongsTitle = "全部歌曲"
    override val downloadsTitle = "下载"
    override val artistsTitle = "歌手"
    override val albumsTitle = "专辑"
    override val tabSongs = "歌曲"
    override val tabAlbums = "专辑"
    override val tabArtists = "歌手"
    override val tabFolders = "文件夹"

    override val sortDateDesc = "最近添加"
    override val sortNameAsc = "按名称"
    override val sortSizeDesc = "按大小"
    override val sortDesc = "排序"
    override val searchLibraryPlaceholder = "搜索本地歌曲、专辑、歌手"
    override val searchSongsPlaceholder = "按歌名/歌手搜索本地文件"
    override val searchDesc = "搜索"
    override val closeSearchDesc = "关闭搜索"
    override val clearSearchDesc = "清空"
    override val searchEmptyTitle = "没有找到匹配内容"
    override val searchEmptySubtitle = "换个关键词试试"
    override val noMatchingResults = "没有匹配的结果"

    override val moreActionsDesc = "更多操作"
    override val moreDesc = "更多"
    override val backDesc = "返回"
    override val actionScanLocalMusic = "扫描本地音乐"
    override val actionImportAudioFiles = "导入音频文件"
    override val actionImportPlaylist = "导入歌单"
    override val actionScanFilterSettings = "扫描与过滤设置"
    override val play = "播放"
    override val shuffle = "随机"
    override val playAll = "播放全部"
    override val shufflePlayDesc = "随机播放"
    override val shufflePlayAllDesc = "随机播放全部"
    override val allAction = "全部"
    override val playContextLocalMusic = "本地音乐"

    override val unknownSong = "未知歌曲"
    override val unknownTrack = "未知曲目"
    override val unknownArtist = "未知艺术家"
    override val unknownAlbum = "未知专辑"
    override val variousArtists = "多位歌手"
    override val unknownValue = "未知"
    override val allFolders = "全部文件夹"
    override val likedPlaylistName = LocalPlaylist.LIKED_PLAYLIST_NAME

    override val permissionRequiredTitle = "需要访问设备存储权限"
    override val permissionDeniedSubtitle = "才能扫描并展示手机里的音频文件，请到系统设置里手动开启"
    override val permissionPromptSubtitle = "用于扫描并展示手机里已有的音频文件"
    override val grantPermissionAction = "授权"
    override val emptyNoLocalAudio = "还没有本地音频文件"
    override val emptyDownloadsTitle = "暂无已下载歌曲"
    override val emptyDownloadsSubtitle = "下载的本地歌曲会自动显示在这里"
    override val artistMissingTitle = "该歌手已没有本地歌曲"
    override val albumMissingTitle = "该专辑已没有本地歌曲"
    override val scanFailedError = "扫描本地音乐失败"

    override val optionPlayNext = "下一首播放"
    override val optionLike = "喜欢"
    override val optionUnlike = "取消喜欢"
    override val optionAddToLocalPlaylist = "加入本地歌单"
    override val optionRemoveFromPlaylist = "从歌单移除"
    override val optionShareFile = "分享文件"
    override val optionEditTags = "编辑标签"
    override val optionViewDetails = "查看详情"
    override val optionDelete = "删除"
    override val optionDeleteLocalFile = "删除本地文件"
    override val removeTrackDialogTitle = "移除歌曲"
    override val deleteFileDialogTitle = "删除文件"
    override val removeAction = "移除"

    override val sourceMelodiaDownload = "Melodia 下载"
    override val sourceDeviceLocalFile = "设备本地文件"
    override val detailArtistLabel = "歌手"
    override val detailAlbumLabel = "专辑"
    override val detailFormatLabel = "格式"
    override val detailDurationLabel = "时长"
    override val detailSizeLabel = "大小"
    override val detailSourceLabel = "来源"
    override val detailPathLabel = "路径"

    override val selectedDesc = "已选中"
    override val unselectedDesc = "未选中"
    override val multiSelectDesc = "多选"
    override val exitMultiSelectDesc = "退出多选"
    override val deleteSelectedDesc = "删除选中"
    override val batchProcessDialogTitle = "批量处理"

    override val localPlaylistsTitle = "本地歌单"
    override val newPlaylistAction = "新建歌单"
    override val emptyPlaylistsTitle = "建一个自己的歌单"
    override val emptyPlaylistsSubtitle = "在歌曲的更多菜单里也能直接加入歌单。"
    override val createEmptyPlaylist = "新建空歌单"
    override val createFromFolder = "从文件夹创建"
    override val newLocalPlaylistDialogTitle = "新建本地歌单"
    override val createAction = "创建"
    override val createAndAddAction = "创建并加入"
    override val includedDesc = "已包含"
    override val notIncludedDesc = "未包含"
    override val editPlaylistTitle = "编辑歌单"
    override val renameAction = "重命名"
    override val renamePlaylistDialogTitle = "重命名歌单"
    override val deletePlaylistAction = "删除歌单"
    override val emptyPlaylistTracksTitle = "歌单里还没有歌"
    override val emptyLikedPlaylistSubtitle = "在歌曲菜单或播放页点击喜欢。"
    override val emptyCustomPlaylistSubtitle = "在歌曲的更多菜单里选择「加入本地歌单」。"
    override val playlistNotFoundTitle = "歌单不存在或已删除"
    override val removeFolderSourceTitle = "移除文件夹来源"
    override val folderSourcesTitle = "文件夹来源"
    override val removeFolderSourceDesc = "移除文件夹来源"
    override val discardChangesDesc = "放弃修改"
    override val doneAction = "完成"
    override val dragToReorderHint = "按住右侧把手拖动排序"
    override val dragReorderDesc = "拖动排序"

    override val scanSettingsTitle = "扫描设置"
    override val filterGroupTitle = "过滤"
    override val ignoreShortAudioTitle = "忽略短于此时长的音频"
    override val ignoreShortAudioSubtitleDefault = "过滤铃声、录音等短音频"
    override val noFilterLabel = "不过滤"
    override val threeMinutesLabel = "3分"
    override val scanFoldersGroupTitle = "扫描目录"
    override val noScannedAudioFolders = "还没有扫描到音频文件"
    override val authorizedFoldersGroupTitle = "授权文件夹"
    override val importingLabel = "正在导入…"
    override val addFolderTitle = "添加文件夹"
    override val addFolderSubtitle = "导入其中的歌曲，并读取同名 .lrc 歌词"
    override val removeAuthorizedFolderTitle = "移除授权文件夹"

    override val tagEditorTitle = "编辑标签"
    override val replaceCoverAction = "更换封面"
    override val removeCoverAction = "移除封面"
    override val tagFieldTitle = "标题"
    override val tagFieldArtist = "歌手"
    override val tagFieldArtistHint = "多位歌手用 / 分隔"
    override val tagFieldAlbum = "专辑"
    override val tagFieldAlbumArtist = "专辑歌手"
    override val tagFieldYear = "年份"
    override val tagFieldTrackNumber = "音轨号"
    override val tagFieldLyrics = "歌词"
    override val tagReauthTitle = "需要重新授权"
    override val tagReauthMessage = "这首歌是导入的，需要重新选择该文件授权写入。"
    override val goAuthorizeAction = "去授权"
    override val discardEditTitle = "放弃修改？"
    override val discardEditMessage = "确认放弃未保存的更改吗？"
    override val toastNoEditPermission = "未获得修改权限"
    override val toastTagSaved = "已保存"
    override val toastReadCoverFailed = "读取封面失败"
    override val errorTrackNotFound = "找不到这首歌"
    override val errorCannotReadTags = "无法读取该文件的标签"
    override val toastAcquirePermissionFailed = "获取权限失败"
    override val toastSelectSameFile = "请选择同一个文件"
    override val tagErrorCannotOpenFile = "无法打开文件"
    override val tagErrorUnsupportedFormat = "写入失败，文件格式可能不支持"
    override val tagErrorNoWritePermission = "没有写入权限"
    override val tagErrorFileNotFound = "找不到该文件"
    override val tagErrorWriteFailed = "写入失败"
    override val tagValidationTitleEmpty = "标题不能为空"
    override val tagValidationYearInvalid = "年份格式不正确"
    override val tagValidationTrackNumberInvalid = "音轨号格式不正确"

    override val toastLoginSyncing = "登录成功，正在同步数据..."
    override val toastAddedToPlayNext = "已加入下一首播放"
    override val toastAddedToLiked = "已添加到我喜欢的音乐"
    override val toastRemovedFromLiked = "已从我喜欢的音乐中移除"
    override val toastOperationFailed = "操作失败"
    override val importFilesEmptyTip = "未找到有效音频文件"
    override val importFilesAllSkippedTip = "所选歌曲已存在，已全部跳过"
    override val importFolderEmptyTip = "该文件夹下未找到音频文件"
    override val importFolderAllSkippedTip = "文件夹中歌曲已全部存在，已跳过"
    override val unknownError = "未知错误"
    override val toastRemovedFromLocalMusic = "已从本地音乐移除"
    override val toastDeleted = "已删除"
    override val toastDeleteFailed = "删除失败"
    override val toastCreatePlaylistFailed = "新建歌单失败"
    override val toastCreatePlaylistFromFolderFailed = "从文件夹创建歌单失败"
    override val toastFolderSourceRemoved = "已移除文件夹来源"
    override val toastRemoveFolderSourceFailed = "移除文件夹来源失败"
    override val toastRenameFailed = "重命名失败"
    override val toastDeletePlaylistFailed = "删除歌单失败"
    override val toastRemovedFromPlaylist = "已从歌单移除"
    override val toastSaveFailed = "保存失败"
    override val toastRemoveFailed = "移除失败"

    override fun libraryTabLabel(tab: LocalLibraryTab) = when (tab) {
        LocalLibraryTab.SONGS -> tabSongs
        LocalLibraryTab.ALBUMS -> tabAlbums
        LocalLibraryTab.ARTISTS -> tabArtists
        LocalLibraryTab.FOLDERS -> tabFolders
    }

    override fun sortOrderLabel(order: LocalTrackSortOrder) = when (order) {
        LocalTrackSortOrder.DATE_DESC -> sortDateDesc
        LocalTrackSortOrder.NAME_ASC -> sortNameAsc
        LocalTrackSortOrder.SIZE_DESC -> sortSizeDesc
    }

    override fun displayArtist(raw: String): String = when {
        raw.isBlank() || raw == UNKNOWN_ARTIST_NAME -> unknownArtist
        raw == "多位歌手" -> variousArtists
        else -> raw
    }

    override fun displayAlbum(raw: String?): String = when {
        raw.isNullOrBlank() || raw == "<unknown>" || raw == UNKNOWN_ALBUM_NAME -> unknownAlbum
        else -> raw
    }

    override fun displayPlaylistName(isLiked: Boolean, name: String): String =
        if (isLiked) likedPlaylistName else name

    override fun songCount(count: Int) = "$count 首"
    override fun totalSongCount(count: Int) = "共 $count 首"
    override fun totalSongsCount(count: Int) = "共 $count 首歌曲"
    override fun totalAlbumsCount(count: Int) = "共 $count 张专辑"
    override fun totalArtistsCount(count: Int) = "共 $count 位歌手"
    override fun artistSummary(trackCount: Int, albumCount: Int) = "$trackCount 首 · $albumCount 张专辑"
    override fun artistLibrarySummary(trackCount: Int, albumCount: Int) = "$trackCount 首歌曲 · $albumCount 张专辑"
    override fun albumSummary(artist: String, trackCount: Int) = "$artist · $trackCount 首"
    override fun trackSubtitle(artist: String, albumOrNull: String?) = "$artist · ${displayAlbum(albumOrNull)}"
    override fun durationMinutes(minutes: Long) = "$minutes 分钟"
    override fun resumePlaybackTitle(trackTitle: String) = "继续播放 · $trackTitle"
    override fun resumePlaybackSubtitle(artist: String, count: Int) = "$artist · 共 $count 首"

    override fun searchSectionSongs(count: Int) = "歌曲 ($count)"
    override fun searchSectionAlbums(count: Int) = "专辑 ($count)"
    override fun searchSectionArtists(count: Int) = "歌手 ($count)"

    override fun shareTrackChooserTitle(title: String) = "分享「$title」"

    override fun removeTrackDialogMessage(title: String) =
        "确定要从本地音乐移除「$title」吗？不会删除您的原始音频文件。"

    override fun deleteFileDialogMessage(title: String) =
        "确定要删除「$title」吗？本地文件会被永久删除，不可恢复。"

    override fun batchProcessDialogMessage(count: Int) =
        "确定要处理选中的 $count 首歌曲吗？普通本地文件会被永久删除，导入的歌曲将被移出列表。"

    override fun addToLocalPlaylistTitle(singleTitle: String?, count: Int) =
        if (singleTitle != null) "「$singleTitle」加入本地歌单" else "$count 首加入本地歌单"

    override fun playlistItemSubtitle(trackCount: Int, contained: Boolean) =
        "$trackCount 首" + if (contained) " · 已包含" else ""

    override fun playlistListSubtitle(trackCount: Int, folderCount: Int) =
        "$trackCount 首" + if (folderCount > 0) " · $folderCount 个文件夹" else ""

    override fun deletePlaylistMessage(name: String, importedCount: Int) = if (importedCount > 0) {
        "确定要删除「$name」吗？该歌单导入的 $importedCount 首歌曲会一并移出本地音乐，文件本身不会删除。"
    } else {
        "确定要删除「$name」吗？歌曲文件不会被删除。"
    }

    override fun removeFolderSourceMessage(playlistName: String, folderName: String, importedCount: Int) =
        if (importedCount > 0) {
            "确定要从「$playlistName」移除文件夹来源「$folderName」吗？该歌单导入的 $importedCount 首歌曲会一并移出本地音乐，文件本身不会删除。"
        } else {
            "确定要从「$playlistName」移除文件夹来源「$folderName」吗？歌曲文件不会被删除。"
        }

    override fun removeTrackFromPlaylistDesc(title: String) = "移出 $title"

    override fun hiddenTracksSubtitle(hiddenCount: Int) = "当前已隐藏 $hiddenCount 首"
    override fun secondsLabel(sec: Int) = "$sec 秒"
    override fun folderTrackCountPath(trackCount: Int, path: String) = "$trackCount 首 · $path"

    override fun removeAuthorizedFolderMessage(importedCount: Int) = if (importedCount > 0) {
        "从该文件夹导入的 $importedCount 首歌曲会一并移出本地音乐，文件本身不会删除。"
    } else {
        "移除后将不再读取该文件夹。"
    }

    override fun importedTrackCount(count: Int) = "已导入 $count 首"
    override fun removeFolderDesc(name: String) = "移除 $name"

    override fun toastImportSummary(addedCount: Int, skippedCount: Int) = if (skippedCount > 0) {
        "成功导入 $addedCount 首歌曲，已跳过 $skippedCount 首重复歌曲"
    } else {
        "成功导入 $addedCount 首歌曲"
    }

    override fun toastImportFailed(reason: String?) = "导入失败：${reason ?: unknownError}"
    override fun toastBatchProcessed(count: Int) = "已处理 $count 首"

    override fun toastPlaylistCreated(name: String, hasInitialTracks: Boolean) =
        if (!hasInitialTracks) "已创建「$name」" else "已加入新歌单「$name」"

    override fun toastImportedToExistingPlaylist(addedCount: Int, playlistName: String) = if (addedCount > 0) {
        "已导入 $addedCount 首歌曲到「$playlistName」"
    } else {
        "歌单「$playlistName」已存在，无新增歌曲"
    }

    override fun toastCreatedPlaylistFromFolder(addedCount: Int, playlistName: String) = if (addedCount > 0) {
        "已创建「$playlistName」，导入 $addedCount 首歌曲"
    } else {
        "已从文件夹创建「$playlistName」"
    }

    override fun toastAuthorizedFolderImportedToExisting(addedCount: Int, playlistName: String) =
        if (addedCount > 0) {
            "已导入 $addedCount 首歌曲到「$playlistName」"
        } else {
            "歌单「$playlistName」已存在，没有新的歌曲"
        }

    override fun toastAuthorizedFolderCreatedPlaylist(addedCount: Int, playlistName: String) =
        if (addedCount > 0) {
            "已创建「$playlistName」，导入 $addedCount 首歌曲"
        } else {
            "文件夹已授权，已创建「$playlistName」"
        }

    override fun toastPlaylistTrackToggled(playlistName: String, removed: Boolean) =
        if (removed) "已从「$playlistName」移除" else "已加入「$playlistName」"

    override fun toastAddedTracksToPlaylist(addedCount: Int, playlistName: String) = if (addedCount > 0) {
        "已加入 $addedCount 首到「$playlistName」"
    } else {
        "所选歌曲已在歌单中"
    }

    override fun toastPlaylistDeleted(name: String) = "已删除「$name」"
    override fun toastRemovedFolder(name: String) = "已移除 $name"
}
