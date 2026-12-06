package com.lin0721.linmusic.desktop.ui.shell

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.player.QueueSourceDestination
import com.lin0721.linmusic.core.share.ShareCardKind
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.components.CoverPreviewBounds
import com.lin0721.linmusic.desktop.ui.comments.CommentsHost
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
    val downloadUnifiedTrackAt: (UnifiedTrack, level: String) -> Unit = { _, _ -> },
    val showMessage: (String) -> Unit,
    val goBack: () -> Unit,
    // 在右侧栏打开（或关闭已打开的）歌单评论
    val toggleCommentsPanel: (CommentsHost) -> Unit,
    val isCommentsPanelOpen: (CommentsHost) -> Boolean,
    // 为当前播放的歌曲打开分享卡片
    val openShareCard: (ShareCardKind) -> Unit,
    // 为指定歌曲打开分享卡片
    val openSongShareCard: (DesktopAppState.ShareSongInfo) -> Unit = {},
    val openListenTogether: () -> Unit,
    // 当前页面是否为一起听房间页，状态标识据此在打开与返回间切换
    val isListenTogetherOpen: Boolean = false,
    val openMessages: (peerUid: Long?, peerName: String, peerAvatar: String) -> Unit = { _, _, _ -> },
    val openCloud: () -> Unit = {},
    val openLocalPlaylist: (id: Long, name: String) -> Unit = { _, _ -> },
    val openHome: () -> Unit = {},
    val openDailyRecommend: () -> Unit = {},
    val openCoverPreview: (url: String?, title: String, sourceBounds: CoverPreviewBounds?) -> Unit = { _, _, _ -> }
) {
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
