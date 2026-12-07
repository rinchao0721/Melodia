package com.lin0721.linmusic.desktop.ui.shell

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.player.QueueSourceDestination
import com.lin0721.linmusic.core.deeplink.SongLinkTarget
import com.lin0721.linmusic.core.share.ShareCardKind
import com.lin0721.linmusic.core.share.ShareCollectionKind
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.components.CoverPreviewBounds
import com.lin0721.linmusic.desktop.ui.comments.CommentsHost
import com.lin0721.linmusic.desktop.ui.share.CollectionShareInfo
import com.lin0721.linmusic.feature.profile.ui.FollowListMode

// 跨页面跳转与全局提示，避免逐层透传回调
@Immutable
class DesktopNavigator(
    val isLoggedIn: Boolean,
    val isKugouLoggedIn: Boolean = false,
    val isKugouEnabled: Boolean = false,
    val browsePlatform: MusicPlatform = MusicPlatform.NETEASE,
    val openArtist: (id: Long, name: String) -> Unit,
    val openArtistEntity: (entityId: String, name: String) -> Unit = { _, _ -> },
    val openPlaylist: (id: Long, name: String) -> Unit,
    val openPlaylistEntity: (entityId: String, name: String, isAlbum: Boolean) -> Unit = { _, _, _ -> },
    val openAlbum: (id: Long, name: String) -> Unit,
    val openRadio: (id: Long) -> Unit,
    val openProfile: (uid: Long) -> Unit,
    val openFollowList: (uid: Long, mode: FollowListMode) -> Unit,
    val openPodcastSubscribed: () -> Unit,
    val openPodcastToplist: () -> Unit,
    val openPodcastCategory: (id: Long, name: String) -> Unit,
    val openLogin: () -> Unit,
    val openKugouLogin: () -> Unit = {},
    // 下载音质跟随播放音质设置
    val downloadLevel: String,
    // 新建歌单对话框里隐私开关的初始值
    val defaultPlaylistPrivate: Boolean,
    // 指定下载音质，供需要先选音质的入口使用
    val downloadTrackAt: (Track, level: String) -> Unit,
    val showMessage: (String) -> Unit,
    val goBack: () -> Unit,
    // 在右侧栏打开（或关闭已打开的）歌单评论
    val toggleCommentsPanel: (CommentsHost) -> Unit,
    val isCommentsPanelOpen: (CommentsHost) -> Boolean,
    // 为当前播放的歌曲打开分享卡片
    val openShareCard: (ShareCardKind) -> Unit,
    // 为指定歌曲打开分享卡片
    val openSongShareCard: (DesktopAppState.ShareSongInfo) -> Unit = {},
    // 为歌单、专辑、歌手打开分享卡片
    val openCollectionShareCard: (CollectionShareInfo) -> Unit = {},
    val openListenTogether: () -> Unit,
    // 当前页面是否为一起听房间页，惰性读取避免导航器随路由切换重建
    private val checkListenTogetherOpen: () -> Boolean = { false },
    val openMessages: (peerUid: Long?, peerName: String, peerAvatar: String) -> Unit = { _, _, _ -> },
    val openCloud: () -> Unit = {},
    val openLocalPlaylist: (id: Long, name: String) -> Unit = { _, _ -> },
    val openHome: () -> Unit = {},
    val openDailyRecommend: () -> Unit = {},
    val openCoverPreview: (url: String?, title: String, sourceBounds: CoverPreviewBounds?) -> Unit = { _, _, _ -> }
) {
    val isListenTogetherOpen: Boolean get() = checkListenTogetherOpen()
    val hasCloudAccount: Boolean get() = isLoggedIn || (isKugouEnabled && isKugouLoggedIn)
}

val LocalDesktopNavigator = compositionLocalOf<DesktopNavigator> {
    error("DesktopNavigator 未提供")
}

// 按播放队列来源目标统一跳转回歌单、专辑、排行榜或电台详情页
fun DesktopNavigator.openQueueSource(destination: QueueSourceDestination) {
    when (destination) {
        is QueueSourceDestination.Radio -> openRadio(destination.radioId)
        is QueueSourceDestination.Playlist -> {
            if (destination.isAlbum) openAlbum(destination.id, destination.label)
            else openPlaylist(destination.id, destination.label)
        }
        is QueueSourceDestination.PlaylistEntity -> {
            openPlaylistEntity(destination.entityId, destination.label, destination.isAlbum)
        }
    }
}

// 酷狗等非网易云平台的合集链接，按平台实体标识跳到对应页面
fun DesktopNavigator.openExternalCollection(target: SongLinkTarget.ExternalCollection) {
    val entityId = "${target.platform.key}:${target.id}"
    val title = target.title.orEmpty()
    when (target.kind) {
        ShareCollectionKind.PLAYLIST -> openPlaylistEntity(entityId, title, false)
        ShareCollectionKind.ALBUM -> openPlaylistEntity(entityId, title, true)
        ShareCollectionKind.ARTIST -> openArtistEntity(entityId, title)
    }
}
