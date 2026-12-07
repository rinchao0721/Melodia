package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.RecognitionStrings

internal object EnRecognitionStrings : RecognitionStrings {
    override val title = "Identify Song"
    override val resultTitle = "Result"
    override val collapseDesc = "Collapse"
    override val historyTitle = "History"

    override val modeMicTitle = "Microphone"
    override val modeMicSubtitle = "Identify music playing around you"
    override val modePlaybackTitle = "Internal Audio"
    override val modePlaybackSubtitle = "Identify music playing in other apps"
    override val chooseModeTitle = "Choose Recognition Mode"
    override val chooseModeSubtitle = "Starts immediately after selection; switch anytime at the top"
    override val playbackCaptureHint =
        "Internal audio requires screen capture permission; some apps block capture and produce silence"
    override val lastUsedBadge = "Last used"

    override val listeningTitle = "Listening"
    override val playbackBackgroundHint =
        "You can switch back to the playing app; recognition continues in the background and notifies you"
    override val cancelRecognitionDesc = "Cancel recognition"
    override val matchProgressTitle = "Match Progress"
    override val otherMatchesTitle = "Other Possible Matches"
    override val identifyAgainButton = "Identify Again"
    override val bestMatchLabel = "Best Match"
    override val statusPlaying = "Playing"
    override val statusPaused = "Paused"
    override val retryTips = "Try moving closer to the sound source, turning up the volume, or waiting for the chorus"
    override val viewHistoryButton = "View History"
    override val retryButton = "Retry"

    override val failedNotFoundTitle = "No Match Found"
    override val failedTitle = "Recognition Failed"
    override val failedStoppedTitle = "Recognition Stopped"
    override val failedStoppedSubtitle = "Started playing the selected song"
    override val failedNetworkSubtitle = "Network error. Check your connection and try again"
    override val failedEngineSubtitle = "Failed to load recognition engine. Ensure system WebView is available"
    override val failedPlaybackRecorderSubtitle = "Failed to start internal audio capture. Please try again"
    override val failedMicRecorderSubtitle = "Microphone unavailable; it may be in use by another app"
    override val failedPlaybackSilentSubtitle =
        "No audio captured; the app may block internal recording. Try Microphone instead"
    override val failedMicSilentSubtitle = "No audio detected. Move closer to the source or check your microphone"
    override val failedUnknownSubtitle = "An unknown error occurred. Please try again"

    override val micPermissionTitle = "Microphone Permission Required"
    override val micPermissionDeniedSubtitle =
        "Microphone permission was denied. Enable it in System Settings to identify songs"
    override val micPermissionRationaleSubtitle =
        "Song recognition needs microphone access to record a short clip for matching only"
    override val openSettingsButton = "Open Settings"
    override val grantMicPermissionButton = "Allow Microphone"

    override val clearHistoryButton = "Clear"
    override val historyEmptyTitle = "No recognition history yet"
    override val historyEmptySubtitle = "Matched songs will appear here"
    override val clearHistoryDialogTitle = "Clear History"
    override val clearHistoryConfirmYes = "Clear"
    override val sectionToday = "Today"
    override val sectionYesterday = "Yesterday"
    override val sectionEarlier = "Earlier"

    override val toastNeedRecordPermission =
        "Microphone permission is required to identify songs. Enable it in Settings"
    override val toastPlaybackRequiresAndroid10 = "Internal audio recognition requires Android 10 or later"
    override val toastPlaybackUnsupported = "Internal audio capture is not supported on this device"
    override val toastCannotOpenProjectionConsent = "Unable to open screen capture authorization"

    override val errorPcmEmpty = "PCM data is empty"
    override val errorFingerprintPageTimeout = "Fingerprint engine page load timed out"
    override val errorFingerprintEngineReleased = "Fingerprint engine released"
    override val errorFingerprintComputeTimeout = "Fingerprint computation timed out"
    override val errorWebViewUnavailable = "System WebView is unavailable"
    override val errorFingerprintEmpty = "Fingerprint is empty"
    override val errorFingerprintFailed = "Fingerprint computation failed"
    override val errorRecorderBusy = "Audio recorder is busy and could not start"
    override val errorNoRecorderConfig = "No available audio recording configuration"
    override val errorMicPermissionDenied = "Microphone permission not granted"
    override val errorRecordPermissionDenied = "Recording permission not granted"
    override val errorNoCaptureConfig = "No available internal audio capture configuration"
    override val errorMatchRequestFailed = "Recognition request failed"
    override val errorMatchRequestTimeout = "Recognition request timed out"

    override fun recordedSeconds(seconds: Int) = "Recorded ${seconds}s"
    override fun recordedWaitWindow(seconds: Int, windowSeconds: Int) =
        "Recorded ${seconds}s · Matching starts at ${windowSeconds}s"

    override fun recordedMatchingAttempt(seconds: Int, attemptNumber: Int) =
        "Recorded ${seconds}s · Matching clip #$attemptNumber"

    override fun roundProgress(round: Int, detail: String) = "Round $round · $detail"
    override fun playbackListeningSubtitle(roundDetail: String) = "Listening to device audio · $roundDetail"
    override fun attemptRangeSeconds(startSecond: Int, endSecond: Int) = "${startSecond}–${endSecond}s"
    override fun attemptMatching(rangeText: String) = "$rangeText Matching"
    override fun attemptMissed(rangeText: String) = "$rangeText No match"
    override fun attemptSilent(rangeText: String) = "$rangeText Silent"
    override fun attemptHit(rangeText: String) = "$rangeText Matched"
    override fun hitAtSecond(hitSecond: Int, windowStartSecond: Int) =
        "Matched at ${hitSecond}s · Clip ${windowStartSecond}–${hitSecond}s"

    override fun candidateSubtitle(artists: String, position: String) = "$artists · Matched at $position"
    override fun playCandidateFromDesc(position: String, title: String) = "Play $title from $position"
    override fun coverContentDesc(title: String) = "$title cover"
    override fun matchedPosition(position: String) = "Matched at $position"
    override fun playFromPosition(position: String) = "Play from $position"
    override fun notFoundMultiRound(rounds: Int, maxSeconds: Int) =
        "Recorded $rounds rounds (${maxSeconds}s each) with no match"

    override fun notFoundSingleRound(maxSeconds: Int, attemptCount: Int) =
        "Recorded ${maxSeconds}s ($attemptCount clips) with no match"

    override fun clearHistoryDialogMessage(count: Int) =
        "Clear all $count recognition ${if (count == 1) "entry" else "entries"}?"

    override fun historyFooterNote(maxEntries: Int) =
        "Only matched songs are saved (up to $maxEntries) · Swipe left to delete"

    override fun formatHistoryDate(year: Int?, month: Int, day: Int): String {
        val monthShort = when (month) {
            1 -> "Jan"
            2 -> "Feb"
            3 -> "Mar"
            4 -> "Apr"
            5 -> "May"
            6 -> "Jun"
            7 -> "Jul"
            8 -> "Aug"
            9 -> "Sep"
            10 -> "Oct"
            11 -> "Nov"
            12 -> "Dec"
            else -> month.toString()
        }
        return if (year == null) "$monthShort $day" else "$monthShort $day, $year"
    }

    override fun errorRecorderReadFailed(code: Int) = "Failed to read audio stream: $code"
    override fun errorMatchServerCode(code: Int) = "Recognition service returned $code"
}
