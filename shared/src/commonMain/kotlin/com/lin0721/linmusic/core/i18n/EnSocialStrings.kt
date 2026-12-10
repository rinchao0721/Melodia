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

private val EnSocialMonthsShort = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

private val EnProfileStrings: ProfileStrings = object : ProfileStrings {
    override val followsTitle = "Following"
    override val followersTitle = "Followers"
    override val emptyFollowsTitle = "Not following anyone yet"
    override val emptyFollowersTitle = "No followers yet"
    override val followsLabel = "Following"
    override val followersLabel = "Followers"
    override val playlistsLabel = "Playlists"
    override val followAction = "Follow"
    override val followedAction = "Following"
    override val sendMessageAction = "Message"
    override val tabPlaylists = "Playlists"
    override val tabListenRank = "Top Tracks"
    override val emptyPlaylistsTitle = "No playlists"
    override val rankAllTime = "All Time"
    override val rankRecentWeek = "Past Week"
    override val emptyListenRankTitle = "No listening stats yet"
    override val backDesc = "Back"
    override val moreDesc = "More"

    override val errorFetchFollows = "Failed to load following"
    override val errorFetchFollowers = "Failed to load followers"
    override val errorFetchProfile = "Failed to load profile"
    override val kugouNoAccountTitle = "Not logged in to KuGou"
    override val toastFollowSuccess = "Followed"
    override val toastUnfollowSuccess = "Unfollowed"
    override val toastFollowFailed = "Failed to follow"
    override val toastUnfollowFailed = "Failed to unfollow"
    override val toastLoadMoreFailed = "Failed to load more"
    override val toastLoadPlaylistsFailed = "Failed to load playlists"
    override val toastLoadMorePlaylistsFailed = "Failed to load more playlists"
    override val toastLoadListenRankFailed = "Failed to load top tracks"

    override fun followListTitle(mode: FollowListMode) = when (mode) {
        FollowListMode.FOLLOWS -> followsTitle
        FollowListMode.FOLLOWEDS -> followersTitle
    }

    override fun levelBadge(level: Int) = "Lv.$level"
    override fun playlistTrackCount(count: Int) = if (count == 1) "1 track" else "$count tracks"
    override fun playCountText(count: Int) = if (count == 1) "1 play" else "$count plays"
}

private val EnListenDataStrings: ListenDataStrings = object : ListenDataStrings {
    override val title = "Listening Stats"
    override val tabToday = "Today"
    override val tabWeek = "Week"
    override val tabMonth = "Month"
    override val tabYear = "Year"
    override val todayEmptyTitle = "No plays today"
    override val todayEmptySubtitle = "Listen to some songs and check back"
    override val todayPlayLabel = "Played Today"
    override val mostPlayedTitle = "Most Played"
    override val collapseAction = "Show Less"
    override val yearEmptyTitle = "No yearly stats yet"
    override val unitMinutes = "min"
    override val listenDaysLabel = "Days Active"
    override val unitDays = "days"
    override val totalListeningLabel = "Total Time"
    override val unitHours = "hrs"
    override val dailyDurationTitle = "Daily Time"
    override val timePreferenceTitle = "Time of Day"
    override val topArtistsTitle = "Top Artists"
    override val preferencesTitle = "Taste"
    override val prefGenre = "Genre"
    override val prefEra = "Era"
    override val prefLanguage = "Language"
    override val podcastLabel = "Podcasts"
    override val vipUnlimitedLabel = "VIP Tracks"
    override val unitSongsFallback = "tracks"
    override val friendsListeningTitle = "Friends Listening"
    override val yearlyStatsTitle = "Yearly Stats"
    override val loadFailed = "Failed to load. Please try again later."

    override val periodEarlyMorning = "Late Night"
    override val periodMorning = "Morning"
    override val periodNoon = "Noon"
    override val periodAfternoon = "Afternoon"
    override val periodNight = "Evening"
    override val periodDeepNight = "Midnight"
    override val weekdayShortNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    override val weekdayFullNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    override fun songCount(count: Int) = if (count == 1) "1 track" else "$count tracks"
    override fun totalSongCount(count: Int) = "$count total"
    override fun playCountText(count: Int) = if (count == 1) "1 play" else "$count plays"
    override fun expandAllSongs(count: Int) = "Show all $count"
    override fun periodListeningTitle(periodLabel: String) = "Listening · $periodLabel"
    override fun heardSongsSuffix(count: Int) = if (count == 1) " · 1 track" else " · $count tracks"
    override fun periodHighlightsTitle(periodLabel: String) = "$periodLabel Highlights"
    override fun dailyDetailTrailing(fullLabel: String, minutes: Int) = "$fullLabel · $minutes min"
    override fun shortMinutes(minutes: Int) = "${minutes}m"
    override fun periodShareTrailing(label: String, percent: Int) = "$label $percent%"
    override fun podcastEpisodesCount(count: Int) = if (count == 1) "1 episode" else "$count episodes"
    override fun friendSongPlayCount(songName: String, count: Int) =
        if (count == 1) "$songName · 1 play" else "$songName · $count plays"
    override fun yearStatSummary(playCount: Int, hoursText: String) =
        if (playCount == 1) "1 track · $hoursText hrs" else "$playCount tracks · $hoursText hrs"

    override fun periodLabel(periodKey: String) = when (periodKey) {
        "early_morning" -> periodEarlyMorning
        "morning" -> periodMorning
        "noon" -> periodNoon
        "afternoon" -> periodAfternoon
        "night" -> periodNight
        "deep_night" -> periodDeepNight
        else -> periodKey
    }

    override fun beyondPercentText(percent: String) = "Ahead of $percent% of listeners"
    override fun monthDayDate(month: Int, day: Int) = "$month/$day"
}

private val EnMessageStrings: MessageStrings = object : MessageStrings {
    override val title = "Messages"
    override val tabPrivate = "Chats"
    override val tabNotice = "Notices"
    override val tabForward = "@Me"
    override val tabComment = "Comments"
    override val loginRequiredTitle = "Sign in required"
    override val loginRequiredSubtitle = "Sign in to view chats, notices, mentions, and replies"
    override val loginRequiredError = "Please sign in first"
    override val emptyPrivateTitle = "No messages yet"
    override val emptyNoticeTitle = "No notices yet"
    override val emptyForwardTitle = "No mentions yet"
    override val emptyCommentTitle = "No comment replies yet"
    override val userFallbackLabel = "User"
    override val peerFallbackName = "Friend"
    override val actionRepliedComment = "Replied to your comment"
    override val actionMentionedYou = "Mentioned you"
    override val actionLikedComment = "Liked your comment"
    override val actionLikedEvent = "Liked your post"
    override val actionCollectedPlaylist = "Saved your playlist"
    override val unsupportedNoticeType = "Unsupported notice type"
    override val noMessagesSummary = "No messages"
    override val cardKindSong = "Song"
    override val cardKindPlaylist = "Playlist"
    override val cardKindAlbum = "Album"
    override val cardKindMv = "MV"
    override val cardKindGeneral = "Share"
    override val listenInviteTitle = "Listen Together Invite"
    override val listenEndedNotice = "Listen Together ended"
    override val unsupportedMessage = "Unsupported message"
    override val joinedListenPrefix = "Joined "
    override val joinedListenSuffix = "'s room"
    override val goToRoomAction = "Open Room ›"
    override val joinConfirmNoSong = "Playback will sync with the host"
    override val joinAction = "Join"
    override val leaveAndJoinTitle = "Leave current room?"
    override val leaveAndJoinConfirm = "Leave & Join"
    override val privateChatFallbackTitle = "Chat"
    override val peerProfileDesc = "Profile"
    override val emptyChatTitle = "No messages yet"
    override val emptyChatSubtitle = "Send a message to start chatting"
    override val inviteChecking = "Checking…"
    override val inviteJoinable = "● Live"
    override val inviteEnded = "Ended"
    override val inviteCheckFailed = "Check failed, tap to retry"
    override val playDesc = "Play"
    override val chatInputPlaceholder = "Message…"
    override val sendAction = "Send"
    override val shareToFriendTitle = "Share to Friend"
    override val inviteToListenTitle = "Invite to Listen Together"
    override val emptyShareFriends = "No friends available to share"
    override val emptyInviteFriends = "No friends available to invite"
    override val searchFriendsPlaceholder = "Search friends"
    override val noMatchingFriends = "No matching friends"
    override val sectionRecentContacts = "Recent"
    override val sectionFollowing = "Following"
    override val shareSongFallback = "Shared a song"
    override val toastNoShareableNeteaseSong = "No shareable NetEase song playing"
    override val toastSongDetailUnavailable = "Song details unavailable"
    override val toastOnlyNeteaseSongShareable = "Only NetEase songs can be shared"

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

    override fun playlistTrackCount(count: Int) = if (count == 1) "1 track" else "$count tracks"
    override fun joinConfirmWithSong(songName: String) = "Listening to \"$songName\" · Syncs with host"
    override fun joinConfirmTitle(inviterName: String) = "Join $inviterName's room?"
    override fun leaveAndJoinMessage(inviterName: String) =
        "You're already in another room. Leave it to join $inviterName?"
    override fun cardPlayingSubtitle(kindLabel: String) = "$kindLabel · Playing"
    override fun shareNowPlayingDesc(title: String) = "Share now playing: $title"
    override fun listeningSongSubtitle(songName: String) = "Listening to \"$songName\""
    override fun sharedSongQuoted(songName: String) = "Shared \"$songName\""
    override fun shareCardSummary(title: String) = "Share Card: $title"
    override fun shareKindSummary(kindLabel: String, title: String) = "Shared $kindLabel: $title"
    override fun shareSongMessage(songName: String) = "Shared song: $songName"
}

private val EnListenTogetherStrings: ListenTogetherStrings = object : ListenTogetherStrings {
    override val title = "Listen Together"
    override val activeBadgeDesc = "Listening together"
    override val controlHintMember = "Both you and the host can control playback"
    override val controlHintHostAllowed = "Members can also control playback"
    override val controlHintHostOnly = "Only you can control playback"
    override val allowMemberControlTitle = "Allow Member Control"
    override val allowMemberControlSubtitle = "When off, member skips, pauses, and adds are reverted"
    override val roomQueueTitle = "Room Queue"
    override val roomQueueEmpty = "No songs yet. Tap Add Songs to queue together."
    override val roomQueueLoading = "Loading tracks…"
    override val toastInviteCopied = "Invite copied. Send it to a friend to join."
    override val inviteSentPrefix = "Sent to "
    override val peerFallbackName = "Friend"
    override val collapseRoomDesc = "Minimize room"
    override val syncingStatus = "Synced"
    override val roleHostSuffix = " · Host"
    override val roleGuestSuffix = " · Following"
    override val notPlaying = "Not playing"
    override val membersTitle = "Members"
    override val waitingForMembers = "Waiting for friends to join"
    override val hostBadgeDesc = "Host"
    override val addSongsAction = "Add Songs"
    override val inviteFriendsAction = "Invite"
    override val copyInviteDesc = "Copy invite"
    override val endRoomAction = "End Room"
    override val leaveAction = "Leave"
    override val leaveRoomAction = "Leave Room"
    override val introDescription =
        "Listen in sync with friends. Everyone can add to the shared queue while streaming independently."
    override val startAndCopyInviteAction = "Start & Copy Invite"
    override val pasteInviteToJoinAction = "Paste Invite to Join"
    override val hostActiveHint = "You're the host; friends follow your playback"
    override val guestActiveHint = "Syncing with host playback"
    override val copyInviteAction = "Copy Invite"
    override val followingLabel = "Following"
    override val pickerTitle = "Add Songs to Room"
    override val pickerSearchPlaceholder = "Search songs or artists"
    override val pickerEmptyLiked = "No liked songs yet. Try searching."
    override val pickerEmptySearch = "No matching songs"
    override val addedDesc = "Added"
    override val addToRoomQueueDesc = "Add to room queue"
    override val pickerLikedTitle = "Liked Songs"
    override val pickerSearchResultTitle = "Search Results"

    override val toastPlayNeteaseFirst = "Play a NetEase song before starting a room"
    override val toastInvalidInviteText = "Invalid invite. Paste the full invite text."
    override val errorInvalidInvite = "Invalid invite"
    override val toastJoinedFollowing = "Joined. Syncing with host."
    override val toastOnlyNeteaseTracksAddable = "Only NetEase songs are supported in Listen Together"
    override val toastAddedToRoomQueue = "Added to room queue"
    override val toastAlreadyInRoomQueue = "Already in room queue"
    override val unsupportedTrackSkipped = "Only NetEase songs are supported; skipped syncing this track"
    override val errorNoSyncableSongs = "No syncable NetEase songs"
    override val errorNoSyncableNeteaseSongs = "Only NetEase songs are supported; no syncable song found"
    override val errorRoomUnavailable = "Room is no longer available"
    override val errorNotInRoom = "Not in a Listen Together room"
    override val errorNotLoggedIn = "Not signed in"
    override val errorQueueRejected = "Room queue update was rejected"
    override val errorNetworkLeft = "Network error. Left Listen Together."
    override val statusUnstableRetrying = "Unstable connection, retrying…"
    override val statusRoomEnded = "Room ended"
    override val errorRoomParseFailed = "Failed to parse room info"

    override fun roomQueueTitleWithCount(count: Int) = "Room Queue · $count"
    override fun memberCount(count: Int) = if (count == 1) "1 member" else "$count members"
    override fun membersLine(names: String) = "Members: $names"
    override fun hostMemberCount(count: Int) = "Host · $count"
    override fun toastSongAdded(title: String) = "Added \"$title\""
    override fun toastSongAlreadyInQueue(title: String) = "\"$title\" is already in the room queue"
}

private val EnCommentStrings: CommentStrings = object : CommentStrings {
    override val deleteConfirmTitle = "Delete Comment"
    override val deleteConfirmMessage = "Delete this comment? This cannot be undone."
    override val deletingAction = "Deleting…"
    override val deleteConfirmAction = "Delete"
    override val floorTitle = "Replies"
    override val loadMoreAction = "Load More"
    override val sectionTitle = "Comments"
    override val emptyComments = "No comments yet"
    override val inputPlaceholder = "Write a comment…"
    override val cancelReplyDesc = "Cancel reply"
    override val sendAction = "Send"
    override val sortRecommend = "Top"
    override val sortHot = "Hot"
    override val sortLatest = "Latest"
    override val actionCopy = "Copy"
    override val actionReply = "Reply"
    override val actionShare = "Share"
    override val shareCommentChooserTitle = "Share comment"
    override val qqCommentNotFound = "No QQ Music comments found for this song"
    override val qqCommentLoadFailed = "Failed to load QQ Music comments"
    override val qqCommentReadOnly = "QQ Music comments are read-only"
    override val qqDateToday = "Today"
    override val toastKugouLikeUnsupported = "Liking comments isn't supported on Kugou"
    override val toastSendSuccess = "Posted"
    override val timeJustNow = "Just now"

    override fun sortLabel(sortType: CommentSortType) = when (sortType) {
        CommentSortType.RECOMMEND -> sortRecommend
        CommentSortType.HOT -> sortHot
        CommentSortType.LATEST -> sortLatest
    }

    override fun commentsTitle(totalCount: Int) = if (totalCount > 0) "Comments ($totalCount)" else "Comments"
    override fun allRepliesHeader(count: Int) = "All Replies · $count"
    override fun replyToPlaceholder(nickname: String) = "Reply to @$nickname…"
    override fun replyTargetLabel(nickname: String) = "Replying to @$nickname:"
    override fun loadFailedMessage(message: String) = "Failed to load: $message"
    override fun previewLoadFailedMessage(message: String) = "Failed to load comments: $message"
    override fun viewAllComments(total: Int) = if (total == 1) "View 1 comment" else "View all $total comments"
    override fun expandReplies(count: Int) = if (count == 1) "View 1 reply ›" else "View $count replies ›"
    override fun quotedReply(nickname: String, content: String) =
        if (nickname.isBlank()) content else "Reply @$nickname: $content"

    override fun formatLikedCount(count: Int): String = when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000f)
        count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000f)
        else -> count.toString()
    }

    override fun formatQqDate(year: Int?, month: Int, day: Int): String {
        val monthLabel = EnSocialMonthsShort[(month - 1).coerceIn(0, 11)]
        return if (year == null) "$monthLabel $day" else "$monthLabel $day, $year"
    }
}

internal val EnSocialStrings: SocialStrings = object : SocialStrings {
    override val profile: ProfileStrings = EnProfileStrings
    override val listenData: ListenDataStrings = EnListenDataStrings
    override val message: MessageStrings = EnMessageStrings
    override val listenTogether: ListenTogetherStrings = EnListenTogetherStrings
    override val comment: CommentStrings = EnCommentStrings
}
