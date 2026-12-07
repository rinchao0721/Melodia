package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.CoreUiStrings

internal object ZhCnCoreUiStrings : CoreUiStrings {
    override val chooseArtistTitle = "选择歌手"
    override val coverPreviewDesc = "封面预览"
    override val savingLabel = "保存中..."
    override val saveImageButton = "保存图片"
    override val saveImageFailedRetryToast = "保存失败，请稍后重试"
    override val storagePermissionRequiredForImageToast = "需要存储权限才能保存图片"

    override val createPlaylistAndCollectTitle = "新建歌单并收藏"
    override val createAndCollectButton = "创建并收藏"
    override val newPlaylistNamePrompt = "请输入新歌单的名称："
    override val playlistNamePlaceholder = "歌单名称"
    override val playlistNameEmptyToast = "名字不能为空哦！"

    override val sortDefault = "默认排序"
    override val sortByName = "按名称"
    override val likedSongsTitle = "已点赞的歌曲"
    override val noMatchingPlaylists = "没有找到相关歌单"
    override val noOtherPlaylists = "暂无其他可用歌单"
    override val done = "完成"
    override val saveLocationTitle = "保存位置"
    override val newPlaylistAction = "新建歌单"
    override val findPlaylistPlaceholder = "查找歌单"
    override val sortDesc = "排序"

    override val copyLabelTitle = "歌名"
    override val copyLabelArtist = "歌手"
    override val downloadedFuzzyDesc = "已下载（模糊匹配）"
    override val downloadedDesc = "已下载"

    override val trackUnit = "首"
    override val exitSelectionDesc = "退出多选"
    override val selectAll = "全选"
    override val deselectAll = "取消全选"

    override val updateCheckingToast = "正在检查更新…"
    override val updateDevUnsupportedToast = "开发版本不支持检查更新"
    override val updateAlreadyLatestToast = "当前已是最新版本"
    override val updateCheckFailedToast = "检查更新失败，请稍后重试"

    override fun playlistSongCount(countText: String) = "$countText 首歌曲"
    override fun selectedCount(count: Int, unit: String) = "已选 $count $unit"
    override fun selectedSongCount(count: Int) = "已选 $count 首"
    override fun copiedLabelToast(label: String) = "已复制$label"
}
