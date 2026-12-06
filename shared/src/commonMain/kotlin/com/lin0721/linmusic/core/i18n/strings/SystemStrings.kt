package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 桌面小组件、快捷磁贴、播放通知栏按钮与通知频道文案
@Immutable
interface SystemStrings {
    val widgetPlaybackLabel: String
    val widgetPlaybackDescription: String
    val widgetLyricLabel: String
    val widgetLyricDescription: String
    val widgetDailyLabel: String
    val widgetDailyDescription: String
    val widgetDailyPlay: String
    val widgetDailyHeart: String
    val widgetNotPlaying: String
    val widgetTapToOpen: String
    val widgetTapButtonsToPlay: String
    val widgetLikeDesc: String
    val widgetUnlikeDesc: String
    val widgetPlayDesc: String
    val widgetPauseDesc: String
    val widgetPreviousDesc: String
    val widgetNextDesc: String
    val widgetDailyDatePattern: String
    val widgetPreviewSongTitle: String
    val widgetPreviewSongArtist: String
    val widgetPreviewTrackTitle: String
    val widgetPreviewCurrentLyric: String
    val widgetPreviewNextLyric: String
    val widgetNoLyrics: String
    val widgetNoPlayableTrack: String
    val widgetLoginNeteaseFirst: String
    val widgetDailyEmpty: String
    val widgetActionTimeout: String
    val widgetHeartModeFailed: String

    val recognitionTileLabel: String
    val recognitionProgressChannelName: String
    val recognitionProgressChannelDesc: String
    val recognitionResultChannelName: String
    val recognitionResultChannelDesc: String
    val recognitionOngoingTitle: String
    val recognitionNotFoundTitle: String
    val recognitionFailedTitle: String
    val recognitionNotFoundSingleRound: String
    val recognitionFailedSilent: String
    val recognitionFailedNetwork: String
    val recognitionFailedEngine: String
    val recognitionFailedRecorder: String
    val recognitionFailedUnknown: String

    val playbackChannelName: String
    val playbackChannelDesc: String
    val lanLinkChannelName: String
    val lanLinkChannelDesc: String
    val lanLinkDefaultPeerName: String

    val notificationPlay: String
    val notificationPause: String
    val notificationPrevious: String
    val notificationNext: String
    val notificationLike: String
    val notificationUnlike: String
    val notificationDislike: String
    val notificationPlayMode: String
    val notificationModeListLoop: String
    val notificationModeSingleLoop: String
    val notificationModeShuffle: String
    val notificationDesktopLrc: String
    val notificationDesktopLrcOpen: String
    val notificationDesktopLrcClose: String
    val notificationDesktopLrcUnlock: String
    val notificationSleepTimer: String
    val notificationCloseApp: String
    val notificationSeekBack: String
    val notificationSeekForward: String
    val notificationHeartMode: String
    val notificationHeartModeClose: String

    fun recognitionRecordedSeconds(seconds: Long): String
    fun recognitionMatchingAttempt(seconds: Long, attempt: Int): String
    fun recognitionRoundPrefix(round: Int, detail: String): String
    fun recognitionFoundTitle(title: String): String
    fun recognitionFoundText(artists: String, position: String): String
    fun recognitionPlayFrom(position: String): String
    fun recognitionNotFoundMultiRound(rounds: Int): String
    fun lanLinkConnectedText(peerName: String): String
    fun widgetHeartModeStarted(songName: String): String
}
