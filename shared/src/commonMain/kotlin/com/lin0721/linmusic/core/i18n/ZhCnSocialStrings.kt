package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.comment.data.CommentSortType
import com.lin0721.linmusic.core.i18n.strings.CommentStrings
import com.lin0721.linmusic.core.i18n.strings.ListenDataStrings
import com.lin0721.linmusic.core.i18n.strings.ListenTogetherStrings
import com.lin0721.linmusic.core.i18n.strings.MessageStrings
import com.lin0721.linmusic.core.i18n.strings.ProfileStrings
import com.lin0721.linmusic.core.i18n.strings.SocialStrings
import com.lin0721.linmusic.feature.message.domain.PrivateCardKind
import com.lin0721.linmusic.feature.message.ui.MessageTab
import com.lin0721.linmusic.feature.profile.ui.FollowListMode
import java.util.Locale

private val ZhCnProfileStrings: ProfileStrings = object : ProfileStrings {
    override val followsTitle = "关注"
    override val followersTitle = "粉丝"
    override val emptyFollowsTitle = "还没有关注任何人"
    override val emptyFollowersTitle = "还没有粉丝关注"
    override val followsLabel = "关注"
    override val followersLabel = "粉丝"
    override val playlistsLabel = "歌单"
    override val followAction = "关注"
    override val followedAction = "已关注"
    override val sendMessageAction = "发私信"
    override val tabPlaylists = "歌单"
    override val tabListenRank = "听歌排行"
    override val emptyPlaylistsTitle = "暂无歌单"
    override val rankAllTime = "所有时间"
    override val rankRecentWeek = "最近一周"
    override val emptyListenRankTitle = "暂无听歌排行数据"
    override val backDesc = "返回"
    override val moreDesc = "更多"

    override val errorFetchFollows = "获取关注列表失败"
    override val errorFetchFollowers = "获取粉丝列表失败"
    override val errorFetchProfile = "获取用户信息失败"
    override val kugouNoAccountTitle = "未登录酷狗账号"
    override val toastFollowSuccess = "关注成功"
    override val toastUnfollowSuccess = "已取消关注"
    override val toastFollowFailed = "关注失败"
    override val toastUnfollowFailed = "取消关注失败"
    override val toastLoadMoreFailed = "加载更多失败"
    override val toastLoadPlaylistsFailed = "加载歌单失败"
    override val toastLoadMorePlaylistsFailed = "加载更多歌单失败"
    override val toastLoadListenRankFailed = "加载听歌排行失败"

    override fun followListTitle(mode: FollowListMode) = when (mode) {
        FollowListMode.FOLLOWS -> followsTitle
        FollowListMode.FOLLOWEDS -> followersTitle
    }

    override fun levelBadge(level: Int) = "Lv.$level"
    override fun playlistTrackCount(count: Int) = "${count}首"
    override fun playCountText(count: Int) = "${count}次"
}

private val ZhCnListenDataStrings: ListenDataStrings = object : ListenDataStrings {
    override val title = "听歌数据"
    override val tabToday = "今日"
    override val tabWeek = "本周"
    override val tabMonth = "本月"
    override val tabYear = "年度"
    override val todayEmptyTitle = "今天还没有收听记录"
    override val todayEmptySubtitle = "听几首歌之后再回来看看"
    override val todayPlayLabel = "今日播放"
    override val mostPlayedTitle = "最常听"
    override val collapseAction = "收起"
    override val yearEmptyTitle = "还没有历年收听记录"
    override val unitMinutes = "分钟"
    override val listenDaysLabel = "听歌天数"
    override val unitDays = "天"
    override val totalListeningLabel = "累计收听"
    override val unitHours = "小时"
    override val dailyDurationTitle = "每日时长"
    override val timePreferenceTitle = "时段偏好"
    override val topArtistsTitle = "最常听的歌手"
    override val preferencesTitle = "听歌偏好"
    override val prefGenre = "曲风"
    override val prefEra = "年代"
    override val prefLanguage = "语种"
    override val podcastLabel = "播客"
    override val vipUnlimitedLabel = "会员畅听"
    override val unitSongsFallback = "首"
    override val friendsListeningTitle = "好友在听"
    override val yearlyStatsTitle = "历年收听"
    override val loadFailed = "加载失败，请稍后重试"

    override val periodEarlyMorning = "凌晨"
    override val periodMorning = "早上"
    override val periodNoon = "中午"
    override val periodAfternoon = "下午"
    override val periodNight = "晚上"
    override val periodDeepNight = "深夜"
    override val weekdayShortNames = listOf("日", "一", "二", "三", "四", "五", "六")
    override val weekdayFullNames = listOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")

    override fun songCount(count: Int) = "$count 首"
    override fun totalSongCount(count: Int) = "共 $count 首"
    override fun playCountText(count: Int) = "${count}次"
    override fun expandAllSongs(count: Int) = "展开全部 $count 首"
    override fun periodListeningTitle(periodLabel: String) = "${periodLabel}收听"
    override fun heardSongsSuffix(count: Int) = " · 听过 $count 首"
    override fun periodHighlightsTitle(periodLabel: String) = "${periodLabel}亮点"
    override fun dailyDetailTrailing(fullLabel: String, minutes: Int) = "$fullLabel · $minutes 分钟"
    override fun shortMinutes(minutes: Int) = "${minutes}分"
    override fun periodShareTrailing(label: String, percent: Int) = "${label}占 $percent%"
    override fun podcastEpisodesCount(count: Int) = "$count 期节目"
    override fun friendSongPlayCount(songName: String, count: Int) = "$songName · 听了 $count 次"
    override fun yearStatSummary(playCount: Int, hoursText: String) = "$playCount 首 · $hoursText 小时"

    override fun periodLabel(periodKey: String) = when (periodKey) {
        "early_morning" -> periodEarlyMorning
        "morning" -> periodMorning
        "noon" -> periodNoon
        "afternoon" -> periodAfternoon
        "night" -> periodNight
        "deep_night" -> periodDeepNight
        else -> periodKey
    }

    override fun beyondPercentText(percent: String) = "超过了 $percent% 的用户"
    override fun monthDayDate(month: Int, day: Int) = "${month}月${day}日"
}

private val ZhCnMessageStrings: MessageStrings = object : MessageStrings {
    override val title = "消息"
    override val tabPrivate = "私信"
    override val tabNotice = "通知"
    override val tabForward = "@我"
    override val tabComment = "评论"
    override val loginRequiredTitle = "请先登录"
    override val loginRequiredSubtitle = "登录后查看私信、通知、@我与评论回复"
    override val loginRequiredError = "请先登录"
    override val emptyPrivateTitle = "还没有私信"
    override val emptyNoticeTitle = "还没有通知"
    override val emptyForwardTitle = "还没有人@你"
    override val emptyCommentTitle = "还没有收到评论回复"
    override val userFallbackLabel = "用户"
    override val peerFallbackName = "对方"
    override val actionRepliedComment = "回复了你的评论"
    override val actionMentionedYou = "@了你"
    override val actionLikedComment = "赞了你的评论"
    override val actionLikedEvent = "赞了你的动态"
    override val actionCollectedPlaylist = "收藏了你的歌单"
    override val unsupportedNoticeType = "暂不支持的消息类型"
    override val noMessagesSummary = "暂无消息"
    override val cardKindSong = "单曲"
    override val cardKindPlaylist = "歌单"
    override val cardKindAlbum = "专辑"
    override val cardKindMv = "MV"
    override val cardKindGeneral = "分享"
    override val listenInviteTitle = "一起听邀请"
    override val listenEndedNotice = "一起听已结束"
    override val unsupportedMessage = "暂不支持显示该消息"
    override val joinedListenPrefix = "已加入 "
    override val joinedListenSuffix = " 的一起听"
    override val goToRoomAction = "去房间 ›"
    override val joinConfirmNoSong = "加入后跟随房主播放"
    override val joinAction = "加入"
    override val leaveAndJoinTitle = "先退出当前一起听？"
    override val leaveAndJoinConfirm = "退出并加入"
    override val privateChatFallbackTitle = "私信"
    override val peerProfileDesc = "对方主页"
    override val emptyChatTitle = "还没有私信消息"
    override val emptyChatSubtitle = "发送一条消息开始聊天吧"
    override val inviteChecking = "检查中…"
    override val inviteJoinable = "● 房间进行中"
    override val inviteEnded = "已结束"
    override val inviteCheckFailed = "检查失败，点此重试"
    override val playDesc = "播放"
    override val chatInputPlaceholder = "发私信…"
    override val sendAction = "发送"
    override val shareToFriendTitle = "分享给好友"
    override val inviteToListenTitle = "邀请好友一起听"
    override val emptyShareFriends = "暂无可分享的好友"
    override val emptyInviteFriends = "暂无可邀请的好友"
    override val searchFriendsPlaceholder = "搜索好友"
    override val noMatchingFriends = "没有找到匹配的好友"
    override val sectionRecentContacts = "最近联系人"
    override val sectionFollowing = "关注列表"
    override val shareSongFallback = "分享单曲"
    override val toastNoShareableNeteaseSong = "当前没有可分享的网易云歌曲"
    override val toastSongDetailUnavailable = "这首歌取不到详情，暂时播不了"
    override val toastOnlyNeteaseSongShareable = "仅支持分享网易云歌曲"

    override fun tabLabel(tab: MessageTab) = when (tab) {
        MessageTab.PRIVATE -> tabPrivate
        MessageTab.NOTICE -> tabNotice
        MessageTab.FORWARD -> tabForward
        MessageTab.COMMENT -> tabComment
    }

    override fun cardKindLabel(kind: PrivateCardKind) = when (kind) {
        PrivateCardKind.Song -> cardKindSong
        PrivateCardKind.Playlist -> cardKindPlaylist
        PrivateCardKind.Album -> cardKindAlbum
        PrivateCardKind.Mv -> cardKindMv
        PrivateCardKind.General -> cardKindGeneral
    }

    override fun playlistTrackCount(count: Int) = "共 $count 首"
    override fun joinConfirmWithSong(songName: String) = "正在听「$songName」· 加入后跟随房主播放"
    override fun joinConfirmTitle(inviterName: String) = "加入 $inviterName 的一起听？"
    override fun leaveAndJoinMessage(inviterName: String) =
        "当前已在其他一起听房间中，退出后将加入 $inviterName 的一起听"
    override fun cardPlayingSubtitle(kindLabel: String) = "$kindLabel · 正在播放"
    override fun shareNowPlayingDesc(title: String) = "分享正在播放：$title"
    override fun listeningSongSubtitle(songName: String) = "正在听「$songName」"
    override fun sharedSongQuoted(songName: String) = "分享单曲《$songName》"
    override fun shareCardSummary(title: String) = "分享卡片：$title"
    override fun shareKindSummary(kindLabel: String, title: String) = "分享$kindLabel：$title"
    override fun shareSongMessage(songName: String) = "分享单曲：$songName"
}

private val ZhCnListenTogetherStrings: ListenTogetherStrings = object : ListenTogetherStrings {
    override val title = "一起听"
    override val activeBadgeDesc = "一起听中"
    override val controlHintMember = "你和房主都可以控制播放"
    override val controlHintHostAllowed = "成员可以一起控制播放"
    override val controlHintHostOnly = "仅你可以控制播放"
    override val allowMemberControlTitle = "允许成员控制"
    override val allowMemberControlSubtitle = "关闭后成员的切歌、暂停、点歌会被还原"
    override val roomQueueTitle = "房间队列"
    override val roomQueueEmpty = "还没有歌曲，点「添加歌曲」一起点歌"
    override val roomQueueLoading = "曲目信息加载中"
    override val toastInviteCopied = "邀请文案已复制，发给好友粘贴加入"
    override val inviteSentPrefix = "已发送给 "
    override val peerFallbackName = "对方"
    override val collapseRoomDesc = "收起房间"
    override val syncingStatus = "同步中"
    override val roleHostSuffix = " · 你是房主"
    override val roleGuestSuffix = " · 跟随中"
    override val notPlaying = "暂无播放"
    override val membersTitle = "成员"
    override val waitingForMembers = "等待好友加入"
    override val hostBadgeDesc = "房主"
    override val addSongsAction = "添加歌曲"
    override val inviteFriendsAction = "邀请好友"
    override val copyInviteDesc = "复制邀请文案"
    override val endRoomAction = "结束房间"
    override val leaveAction = "退出"
    override val leaveRoomAction = "退出一起听"
    override val introDescription = "与好友同步收听，房间队列由大家一起点歌，双方各自播放，互不占用流量。"
    override val startAndCopyInviteAction = "发起一起听并复制邀请"
    override val pasteInviteToJoinAction = "粘贴邀请加入"
    override val hostActiveHint = "你是房主，好友会跟随你的播放"
    override val guestActiveHint = "正在跟随房主播放"
    override val copyInviteAction = "复制邀请文案"
    override val followingLabel = "跟随中"
    override val pickerTitle = "添加歌曲到一起听"
    override val pickerSearchPlaceholder = "搜索歌曲、歌手"
    override val pickerEmptyLiked = "暂无喜欢的音乐，试试搜索"
    override val pickerEmptySearch = "没有找到相关歌曲"
    override val addedDesc = "已添加"
    override val addToRoomQueueDesc = "添加到一起听队列"
    override val pickerLikedTitle = "我喜欢的音乐"
    override val pickerSearchResultTitle = "搜索结果"

    override val toastPlayNeteaseFirst = "请先播放一首网易云歌曲再发起一起听"
    override val toastInvalidInviteText = "未识别到邀请内容，请粘贴完整的邀请文案"
    override val errorInvalidInvite = "无效的邀请信息"
    override val toastJoinedFollowing = "已加入，将跟随房主播放"
    override val toastOnlyNeteaseTracksAddable = "一起听仅支持网易云音乐曲目，无法添加非网易歌曲"
    override val toastAddedToRoomQueue = "已添加到一起听队列"
    override val toastAlreadyInRoomQueue = "歌曲已在一起听队列中"
    override val unsupportedTrackSkipped = "一起听仅支持网易云音乐曲目，已跳过同步非网易歌曲"
    override val errorNoSyncableSongs = "没有可同步的网易云歌曲"
    override val errorNoSyncableNeteaseSongs = "一起听仅支持网易云音乐曲目，当前没有可同步的网易云歌曲"
    override val errorRoomUnavailable = "房间已无法加入"
    override val errorNotInRoom = "当前不在一起听房间"
    override val errorNotLoggedIn = "未登录"
    override val errorQueueRejected = "房间队列未被服务端接受"
    override val errorNetworkLeft = "网络异常，已退出一起听"
    override val statusUnstableRetrying = "连接不稳定，重试中"
    override val statusRoomEnded = "房间已结束"
    override val errorRoomParseFailed = "房间信息解析失败"

    override fun roomQueueTitleWithCount(count: Int) = "房间队列 · $count 首"
    override fun memberCount(count: Int) = "$count 人"
    override fun membersLine(names: String) = "成员：$names"
    override fun hostMemberCount(count: Int) = "房主 · $count 人"
    override fun toastSongAdded(title: String) = "已添加《$title》"
    override fun toastSongAlreadyInQueue(title: String) = "《$title》已在一起听队列中"
}

private val ZhCnCommentStrings: CommentStrings = object : CommentStrings {
    override val deleteConfirmTitle = "删除评论"
    override val deleteConfirmMessage = "确定要删除这条评论吗？删除后无法恢复。"
    override val deletingAction = "删除中..."
    override val deleteConfirmAction = "是的"
    override val floorTitle = "评论详情"
    override val loadMoreAction = "加载更多"
    override val sectionTitle = "评论"
    override val emptyComments = "暂无评论"
    override val inputPlaceholder = "说点什么..."
    override val cancelReplyDesc = "取消回复"
    override val sendAction = "发送"
    override val sortRecommend = "推荐"
    override val sortHot = "最热"
    override val sortLatest = "最新"
    override val actionCopy = "复制"
    override val actionReply = "回复"
    override val actionShare = "分享"
    override val shareCommentChooserTitle = "分享评论"
    override val qqCommentNotFound = "未在 QQ 音乐找到这首歌的评论"
    override val qqCommentLoadFailed = "QQ 音乐评论加载失败"
    override val qqCommentReadOnly = "QQ 音乐评论只支持浏览"
    override val qqDateToday = "今天"
    override val toastKugouLikeUnsupported = "酷狗暂未开放评论点赞"
    override val toastSendSuccess = "发送成功"
    override val timeJustNow = "刚刚"

    override fun sortLabel(sortType: CommentSortType) = when (sortType) {
        CommentSortType.RECOMMEND -> sortRecommend
        CommentSortType.HOT -> sortHot
        CommentSortType.LATEST -> sortLatest
    }

    override fun commentsTitle(totalCount: Int) = if (totalCount > 0) "评论 ($totalCount)" else "评论"
    override fun allRepliesHeader(count: Int) = "全部回复 · $count"
    override fun replyToPlaceholder(nickname: String) = "回复 @$nickname..."
    override fun replyTargetLabel(nickname: String) = "回复 @$nickname:"
    override fun loadFailedMessage(message: String) = "加载失败: $message"
    override fun previewLoadFailedMessage(message: String) = "加载评论失败: $message"
    override fun viewAllComments(total: Int) = "查看全部 $total 条评论"
    override fun expandReplies(count: Int) = "展开 $count 条回复 ›"
    override fun quotedReply(nickname: String, content: String) = "回复 $nickname：$content"

    override fun formatLikedCount(count: Int): String = when {
        count >= 100_000 -> "${count / 10_000}w+"
        count >= 10_000 -> String.format(Locale.US, "%.1fw", count / 10_000f)
        count >= 1_000 -> "${count / 1_000}k+"
        else -> count.toString()
    }

    override fun formatQqDate(year: Int?, month: Int, day: Int): String =
        if (year == null) "${month}月${day}日" else "${year}年${month}月${day}日"
}

internal val ZhCnSocialStrings: SocialStrings = object : SocialStrings {
    override val profile: ProfileStrings = ZhCnProfileStrings
    override val listenData: ListenDataStrings = ZhCnListenDataStrings
    override val message: MessageStrings = ZhCnMessageStrings
    override val listenTogether: ListenTogetherStrings = ZhCnListenTogetherStrings
    override val comment: CommentStrings = ZhCnCommentStrings
}
