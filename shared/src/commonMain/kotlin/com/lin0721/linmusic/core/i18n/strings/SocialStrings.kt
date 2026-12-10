package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable
import com.lin0721.linmusic.core.comment.data.CommentSortType
import com.lin0721.linmusic.feature.message.domain.PrivateCardKind
import com.lin0721.linmusic.feature.message.ui.MessageTab
import com.lin0721.linmusic.feature.profile.ui.FollowListMode

// 社交与互动域（个人主页、听歌数据、私信消息、一起听、评论）文案聚合
@Immutable
interface SocialStrings {
    val profile: ProfileStrings
    val listenData: ListenDataStrings
    val message: MessageStrings
    val listenTogether: ListenTogetherStrings
    val comment: CommentStrings
}

// 个人主页与关注/粉丝列表文案
@Immutable
interface ProfileStrings {
    val followsTitle: String
    val followersTitle: String
    val emptyFollowsTitle: String
    val emptyFollowersTitle: String
    val followsLabel: String
    val followersLabel: String
    val playlistsLabel: String
    val followAction: String
    val followedAction: String
    val sendMessageAction: String
    val tabPlaylists: String
    val tabListenRank: String
    val emptyPlaylistsTitle: String
    val rankAllTime: String
    val rankRecentWeek: String
    val emptyListenRankTitle: String
    val backDesc: String
    val moreDesc: String

    val errorFetchFollows: String
    val errorFetchFollowers: String
    val errorFetchProfile: String
    val kugouNoAccountTitle: String
    val toastFollowSuccess: String
    val toastUnfollowSuccess: String
    val toastFollowFailed: String
    val toastUnfollowFailed: String
    val toastLoadMoreFailed: String
    val toastLoadPlaylistsFailed: String
    val toastLoadMorePlaylistsFailed: String
    val toastLoadListenRankFailed: String

    fun followListTitle(mode: FollowListMode): String
    fun levelBadge(level: Int): String
    fun playlistTrackCount(count: Int): String
    fun playCountText(count: Int): String
}

// 听歌数据页与统计图表文案
@Immutable
interface ListenDataStrings {
    val title: String
    val tabToday: String
    val tabWeek: String
    val tabMonth: String
    val tabYear: String
    val todayEmptyTitle: String
    val todayEmptySubtitle: String
    val todayPlayLabel: String
    val mostPlayedTitle: String
    val collapseAction: String
    val yearEmptyTitle: String
    val unitMinutes: String
    val listenDaysLabel: String
    val unitDays: String
    val totalListeningLabel: String
    val unitHours: String
    val dailyDurationTitle: String
    val timePreferenceTitle: String
    val topArtistsTitle: String
    val preferencesTitle: String
    val prefGenre: String
    val prefEra: String
    val prefLanguage: String
    val podcastLabel: String
    val vipUnlimitedLabel: String
    val unitSongsFallback: String
    val friendsListeningTitle: String
    val yearlyStatsTitle: String
    val loadFailed: String

    val periodEarlyMorning: String
    val periodMorning: String
    val periodNoon: String
    val periodAfternoon: String
    val periodNight: String
    val periodDeepNight: String
    val weekdayShortNames: List<String>
    val weekdayFullNames: List<String>

    fun songCount(count: Int): String
    fun totalSongCount(count: Int): String
    fun playCountText(count: Int): String
    fun expandAllSongs(count: Int): String
    fun periodListeningTitle(periodLabel: String): String
    fun heardSongsSuffix(count: Int): String
    fun periodHighlightsTitle(periodLabel: String): String
    fun dailyDetailTrailing(fullLabel: String, minutes: Int): String
    fun shortMinutes(minutes: Int): String
    fun periodShareTrailing(label: String, percent: Int): String
    fun podcastEpisodesCount(count: Int): String
    fun friendSongPlayCount(songName: String, count: Int): String
    fun yearStatSummary(playCount: Int, hoursText: String): String
    fun periodLabel(periodKey: String): String
    fun beyondPercentText(percent: String): String
    fun monthDayDate(month: Int, day: Int): String
}

// 消息中心、私信聊天与分享给好友文案
@Immutable
interface MessageStrings {
    val title: String
    val tabPrivate: String
    val tabNotice: String
    val tabForward: String
    val tabComment: String
    val loginRequiredTitle: String
    val loginRequiredSubtitle: String
    val loginRequiredError: String
    val emptyPrivateTitle: String
    val emptyNoticeTitle: String
    val emptyForwardTitle: String
    val emptyCommentTitle: String
    val userFallbackLabel: String
    val peerFallbackName: String
    val actionRepliedComment: String
    val actionMentionedYou: String
    val actionLikedComment: String
    val actionLikedEvent: String
    val actionCollectedPlaylist: String
    val unsupportedNoticeType: String
    val noMessagesSummary: String
    val cardKindSong: String
    val cardKindPlaylist: String
    val cardKindAlbum: String
    val cardKindMv: String
    val cardKindGeneral: String
    val listenInviteTitle: String
    val listenEndedNotice: String
    val unsupportedMessage: String
    val joinedListenPrefix: String
    val joinedListenSuffix: String
    val goToRoomAction: String
    val joinConfirmNoSong: String
    val joinAction: String
    val leaveAndJoinTitle: String
    val leaveAndJoinConfirm: String
    val privateChatFallbackTitle: String
    val peerProfileDesc: String
    val emptyChatTitle: String
    val emptyChatSubtitle: String
    val inviteChecking: String
    val inviteJoinable: String
    val inviteEnded: String
    val inviteCheckFailed: String
    val playDesc: String
    val chatInputPlaceholder: String
    val sendAction: String
    val shareToFriendTitle: String
    val inviteToListenTitle: String
    val emptyShareFriends: String
    val emptyInviteFriends: String
    val searchFriendsPlaceholder: String
    val noMatchingFriends: String
    val sectionRecentContacts: String
    val sectionFollowing: String
    val shareSongFallback: String
    val toastNoShareableNeteaseSong: String
    val toastSongDetailUnavailable: String
    val toastOnlyNeteaseSongShareable: String

    fun tabLabel(tab: MessageTab): String
    fun cardKindLabel(kind: PrivateCardKind): String
    fun playlistTrackCount(count: Int): String
    fun joinConfirmWithSong(songName: String): String
    fun joinConfirmTitle(inviterName: String): String
    fun leaveAndJoinMessage(inviterName: String): String
    fun cardPlayingSubtitle(kindLabel: String): String
    fun shareNowPlayingDesc(title: String): String
    fun listeningSongSubtitle(songName: String): String
    fun sharedSongQuoted(songName: String): String
    fun shareCardSummary(title: String): String
    fun shareKindSummary(kindLabel: String, title: String): String
    fun shareSongMessage(songName: String): String
}

// 一起听房间、弹层、点歌面板与同步状态文案
@Immutable
interface ListenTogetherStrings {
    val title: String
    val activeBadgeDesc: String
    val controlHintMember: String
    val controlHintHostAllowed: String
    val controlHintHostOnly: String
    val allowMemberControlTitle: String
    val allowMemberControlSubtitle: String
    val roomQueueTitle: String
    val roomQueueEmpty: String
    val roomQueueLoading: String
    val toastInviteCopied: String
    val inviteSentPrefix: String
    val peerFallbackName: String
    val collapseRoomDesc: String
    val syncingStatus: String
    val roleHostSuffix: String
    val roleGuestSuffix: String
    val notPlaying: String
    val membersTitle: String
    val waitingForMembers: String
    val hostBadgeDesc: String
    val addSongsAction: String
    val inviteFriendsAction: String
    val copyInviteDesc: String
    val endRoomAction: String
    val leaveAction: String
    val leaveRoomAction: String
    val introDescription: String
    val startAndCopyInviteAction: String
    val pasteInviteToJoinAction: String
    val hostActiveHint: String
    val guestActiveHint: String
    val copyInviteAction: String
    val followingLabel: String
    val pickerTitle: String
    val pickerSearchPlaceholder: String
    val pickerEmptyLiked: String
    val pickerEmptySearch: String
    val addedDesc: String
    val addToRoomQueueDesc: String
    val pickerLikedTitle: String
    val pickerSearchResultTitle: String

    val toastPlayNeteaseFirst: String
    val toastInvalidInviteText: String
    val errorInvalidInvite: String
    val toastJoinedFollowing: String
    val toastOnlyNeteaseTracksAddable: String
    val toastAddedToRoomQueue: String
    val toastAlreadyInRoomQueue: String
    val unsupportedTrackSkipped: String
    val errorNoSyncableSongs: String
    val errorNoSyncableNeteaseSongs: String
    val errorRoomUnavailable: String
    val errorNotInRoom: String
    val errorNotLoggedIn: String
    val errorQueueRejected: String
    val errorNetworkLeft: String
    val statusUnstableRetrying: String
    val statusRoomEnded: String
    val errorRoomParseFailed: String

    fun roomQueueTitleWithCount(count: Int): String
    fun memberCount(count: Int): String
    fun membersLine(names: String): String
    fun hostMemberCount(count: Int): String
    fun toastSongAdded(title: String): String
    fun toastSongAlreadyInQueue(title: String): String
}

// 评论区、楼层详情与输入操作文案
@Immutable
interface CommentStrings {
    val deleteConfirmTitle: String
    val deleteConfirmMessage: String
    val deletingAction: String
    val deleteConfirmAction: String
    val floorTitle: String
    val loadMoreAction: String
    val sectionTitle: String
    val emptyComments: String
    val inputPlaceholder: String
    val cancelReplyDesc: String
    val sendAction: String
    val sortRecommend: String
    val sortHot: String
    val sortLatest: String
    val actionCopy: String
    val actionReply: String
    val actionShare: String
    val shareCommentChooserTitle: String
    val qqCommentNotFound: String
    val qqCommentLoadFailed: String
    val qqCommentReadOnly: String
    val qqDateToday: String
    val toastKugouLikeUnsupported: String
    val toastSendSuccess: String
    val timeJustNow: String

    fun sortLabel(sortType: CommentSortType): String
    fun commentsTitle(totalCount: Int): String
    fun allRepliesHeader(count: Int): String
    fun replyToPlaceholder(nickname: String): String
    fun replyTargetLabel(nickname: String): String
    fun loadFailedMessage(message: String): String
    fun previewLoadFailedMessage(message: String): String
    fun viewAllComments(total: Int): String
    fun expandReplies(count: Int): String
    fun quotedReply(nickname: String, content: String): String
    fun formatLikedCount(count: Int): String
    fun formatQqDate(year: Int?, month: Int, day: Int): String
}
