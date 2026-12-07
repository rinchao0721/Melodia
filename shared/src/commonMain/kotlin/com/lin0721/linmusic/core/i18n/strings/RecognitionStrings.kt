package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 听歌识曲主界面、模式切换、结果展示、历史记录与权限错误文案
@Immutable
interface RecognitionStrings {
    val title: String
    val resultTitle: String
    val collapseDesc: String
    val historyTitle: String

    val modeMicTitle: String
    val modeMicSubtitle: String
    val modePlaybackTitle: String
    val modePlaybackSubtitle: String
    val chooseModeTitle: String
    val chooseModeSubtitle: String
    val playbackCaptureHint: String
    val lastUsedBadge: String

    val listeningTitle: String
    val playbackBackgroundHint: String
    val cancelRecognitionDesc: String
    val matchProgressTitle: String
    val otherMatchesTitle: String
    val identifyAgainButton: String
    val bestMatchLabel: String
    val statusPlaying: String
    val statusPaused: String
    val retryTips: String
    val viewHistoryButton: String
    val retryButton: String

    val failedNotFoundTitle: String
    val failedTitle: String
    val failedStoppedTitle: String
    val failedStoppedSubtitle: String
    val failedNetworkSubtitle: String
    val failedEngineSubtitle: String
    val failedPlaybackRecorderSubtitle: String
    val failedMicRecorderSubtitle: String
    val failedPlaybackSilentSubtitle: String
    val failedMicSilentSubtitle: String
    val failedUnknownSubtitle: String

    val micPermissionTitle: String
    val micPermissionDeniedSubtitle: String
    val micPermissionRationaleSubtitle: String
    val openSettingsButton: String
    val grantMicPermissionButton: String

    val clearHistoryButton: String
    val historyEmptyTitle: String
    val historyEmptySubtitle: String
    val clearHistoryDialogTitle: String
    val clearHistoryConfirmYes: String
    val sectionToday: String
    val sectionYesterday: String
    val sectionEarlier: String

    val toastNeedRecordPermission: String
    val toastPlaybackRequiresAndroid10: String
    val toastPlaybackUnsupported: String
    val toastCannotOpenProjectionConsent: String

    val errorPcmEmpty: String
    val errorFingerprintPageTimeout: String
    val errorFingerprintEngineReleased: String
    val errorFingerprintComputeTimeout: String
    val errorWebViewUnavailable: String
    val errorFingerprintEmpty: String
    val errorFingerprintFailed: String
    val errorRecorderBusy: String
    val errorNoRecorderConfig: String
    val errorMicPermissionDenied: String
    val errorRecordPermissionDenied: String
    val errorNoCaptureConfig: String
    val errorMatchRequestFailed: String
    val errorMatchRequestTimeout: String

    fun recordedSeconds(seconds: Int): String
    fun recordedWaitWindow(seconds: Int, windowSeconds: Int): String
    fun recordedMatchingAttempt(seconds: Int, attemptNumber: Int): String
    fun roundProgress(round: Int, detail: String): String
    fun playbackListeningSubtitle(roundDetail: String): String
    fun attemptRangeSeconds(startSecond: Int, endSecond: Int): String
    fun attemptMatching(rangeText: String): String
    fun attemptMissed(rangeText: String): String
    fun attemptSilent(rangeText: String): String
    fun attemptHit(rangeText: String): String
    fun hitAtSecond(hitSecond: Int, windowStartSecond: Int): String
    fun candidateSubtitle(artists: String, position: String): String
    fun playCandidateFromDesc(position: String, title: String): String
    fun coverContentDesc(title: String): String
    fun matchedPosition(position: String): String
    fun playFromPosition(position: String): String
    fun notFoundMultiRound(rounds: Int, maxSeconds: Int): String
    fun notFoundSingleRound(maxSeconds: Int, attemptCount: Int): String
    fun clearHistoryDialogMessage(count: Int): String
    fun historyFooterNote(maxEntries: Int): String
    fun formatHistoryDate(year: Int?, month: Int, day: Int): String
    fun errorRecorderReadFailed(code: Int): String
    fun errorMatchServerCode(code: Int): String
}
