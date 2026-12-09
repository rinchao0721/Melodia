package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.PlayerAudioStrings
import com.lin0721.linmusic.core.i18n.strings.PlayerCoreStrings
import com.lin0721.linmusic.core.i18n.strings.PlayerLyricStrings
import com.lin0721.linmusic.core.i18n.strings.PlayerQueueStrings
import com.lin0721.linmusic.core.i18n.strings.PlayerShareStrings
import com.lin0721.linmusic.core.i18n.strings.PlayerStrings
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.preferences.FullPlayerCard
import com.lin0721.linmusic.core.share.ShareCardKind
import com.lin0721.linmusic.core.share.ShareCardStyle
import java.util.Locale

internal val EnPlayerStrings: PlayerStrings = object : PlayerStrings {

    override val core: PlayerCoreStrings = object : PlayerCoreStrings {
        override val playModeListLoop = "Repeat All"
        override val playModeSingleLoop = "Repeat One"
        override val playModeShuffle = "Shuffle"
        override val shuffleDesc = "Shuffle"
        override val repeatDesc = "Repeat Mode"
        override val heartModeDesc = "Heart Mode"
        override val likeActionDesc = "Like"
        override val unlikeActionDesc = "Unlike"
        override val dislikeActionDesc = "Dislike"
        override val seekBack15Desc = "Seek back 15s"
        override val seekForward15Desc = "Seek forward 15s"
        override val sleepTimerDesc = "Sleep Timer"
        override val previousDesc = "Previous"
        override val nextDesc = "Next"
        override val expandFullscreenDesc = "Expand full screen"
        override val collapseSidebarDesc = "Collapse sidebar"
        override val fullscreenLyricsDesc = "Full-screen lyrics"
        override val moreDesc = "More"
        override val queueDesc = "Queue"
        override val shareDesc = "Share"
        override val commentsDesc = "Comments"
        override val connectDeviceDesc = "Connect device"
        override val switchFmModeDesc = "Switch FM mode"
        override val subscribeRadioDesc = "Subscribe"
        override val unsubscribeRadioDesc = "Unsubscribe"

        override val fmOnlyDislikeToast = "Dislike is only available in Personal FM"
        override val artistNotFoundToast = "Artist info not found"
        override val albumNotFoundToast = "Album info not found"
        override val usbExclusiveSpeedUnsupportedToast = "Playback speed is unavailable while USB Exclusive Output is enabled"
        override val toastIncompleteDownloadSongInfo = "Incomplete song info; cannot download"
        override val toastNoSimilarToInsert = "No similar tracks to play next"
        override val toastUnavailableInLocalMode = "Unavailable in Local Mode"

        override val noResumableTrackError = "No track available to resume"
        override val pausedDueToWifiOnlyToast = "Playback paused (Wi-Fi only mode is on)"
        override val switchedToMobileDataToast = "Switched to mobile data playback"
        override val blockedOnMobileWifiOnlyToast = "On mobile data with Wi-Fi only mode enabled"
        override val heartModeFallbackToast = "Failed to fetch Heart Mode recommendations; playing original queue"
        override val fallbackFailedTrialOnlyToast = "Source switch failed; preview only"
        override val noPlayableSourceForPlatform = "No playable source available for this platform"
        override val offlineNoCachedSongsToast = "No cached songs available for offline playback"
        override val cannotGetSongUrlError = "Unable to get playback URL for this song"
        override val loginNeteaseFirstToast = "Sign in to NetEase Cloud Music first"
        override val heartModeNeteaseOnlyToast = "Heart Mode only supports NetEase songs"
        override val heartModeEnabledToast = "Heart Mode enabled"
        override val heartModeFetchFailedToast = "Failed to fetch Heart Mode tracks"
        override val heartModeLikedOnlyToast = "Works while playing Liked Songs"
        override val trackUnplayableAutoSkippedToast = "Track unplayable; skipped automatically"
        override val playerErrorFormatUnsupported = "Audio format is not supported on this device"
        override val playerErrorDecoderLowerQualityHint = "Unable to decode this quality; try lowering playback quality"
        override val playerErrorConsecutiveFailures = "Multiple consecutive tracks failed to play"
        override val ffmpegCreateDirFailed = "Failed to create decoder directory"
        override val ffmpegChecksumFailed = "Decoder SHA-256 verification failed"
        override val ffmpegInstalledFallback = "Installed"
        override val ffmpegNetworkError = "Network error"
        override val ffmpegWriteFileFailed = "Failed to write file"

        override val editCardsButton = "Edit Cards"
        override val editCardsTitle = "Edit Cards"
        override val editCardsDragHint = "Hold and drag to reorder"
        override val cardLyrics = "Lyrics"
        override val cardCommentsPreview = "Comments"
        override val cardSongDetail = "Song Info"
        override val cardMusicMemory = "Memory"
        override val cardAboutArtist = "About Artist"
        override val cardArtistAlbums = "Artist Albums"
        override val cardSimilarArtists = "Similar Artists"

        override val playingFromNowPlaying = "NOW PLAYING"
        override val playingFromPrefix = "PLAYING FROM"
        override val playingFromPodcastPrefix = "PLAYING PODCAST"
        override val playingFromPlaylistPrefix = "PLAYING FROM PLAYLIST"
        override val sourceSearch = "Search"
        override val sourceDailyRecommend = "Daily Mix"
        override val sourceDailyHistory = "Daily History"
        override val sourceHeartMode = "Heart Mode"
        override val sourcePersonalFm = "Personal FM"
        override val sourceStyleMix = "Style Mix"
        override val sourcePodcastFallback = "Podcast"
        override val containerPodcast = "Podcast"
        override val containerAlbum = "Album"
        override val containerPlaylist = "Playlist"
        override val containerRank = "Chart"

        override val localTrackLimitedHint = "Unmatched local track; limited options available"
        override val unknownAlbum = "Unknown Album"
        override val collectToPlaylist = "Add to Playlist"
        override val enableHeartMode = "Enable Heart Mode"
        override val disableHeartMode = "Turn Off Heart Mode"
        override val startSimilarRoaming = "Similar Track Roaming"
        override val insertSimilarTrack = "Play Similar Next"
        override val listenTogether = "Listen Together"
        override val downloadEpisode = "Download Episode"
        override val miniPlayerLyricsToggle = "Mini Lyrics Bar"
        override val dynamicCoverToggle = "Dynamic Cover"
        override val mvBackgroundToggle = "MV Background"

        override val songDetailTitle = "Song Info"
        override val detailGenre = "Genre"
        override val detailAlbum = "Album"
        override val detailLanguage = "Language"
        override val detailPublishTime = "Released"
        override val detailEntertainment = "Featured In"
        override val detailAwards = "Awards"
        override val detailCredits = "Credits"
        override val musicMemoryTitle = "Memory Coordinates"
        override val musicMemoryMomentJoiner = " · "
        override val musicMemoryMomentPrefix = ", on a "
        override val musicMemoryFirstHeardSuffix = ", you first heard this song. "
        override val musicMemorySinceThenPrefix = "Played "
        override val musicMemoryPlayedTotalPrefix = "You've played this song "
        override val creditsSheetTitle = "Credits"
        override val similarArtistsTitle = "Similar Artists"
        override val aboutArtistTitle = "About Artist"
        override val artistFansFallback = "-- followers"
        override val followButton = "Follow"
        override val followedButton = "Following"
        override val viewMoreAction = "More"
        override val collapseAction = "Less"
        override val moreAlbumsDefaultTitle = "More Albums"

        override fun playModeLabel(mode: PlayMode) = when (mode) {
            PlayMode.LIST_LOOP -> playModeListLoop
            PlayMode.SINGLE_LOOP -> playModeSingleLoop
            PlayMode.SHUFFLE -> playModeShuffle
        }

        override fun fmModeChipLabel(modeName: String) = "$modeName Mode"

        override fun fullPlayerCardTitle(card: FullPlayerCard) = when (card) {
            FullPlayerCard.LYRICS -> cardLyrics
            FullPlayerCard.COMMENTS_PREVIEW -> cardCommentsPreview
            FullPlayerCard.SONG_DETAIL -> cardSongDetail
            FullPlayerCard.MUSIC_MEMORY -> cardMusicMemory
            FullPlayerCard.ABOUT_ARTIST -> cardAboutArtist
            FullPlayerCard.ARTIST_ALBUMS -> cardArtistAlbums
            FullPlayerCard.SIMILAR_ARTISTS -> cardSimilarArtists
        }

        override fun toastAddedToDownloadQueue(qualityName: String) = "Added to downloads ($qualityName)"
        override fun toastInsertedSimilarSong(songName: String) = "Queued similar track \"$songName\" next"
        override fun albumInfoRow(albumName: String) = "Album: $albumName"
        override fun artistInfoRow(artist: String) = "Artist: $artist"
        override fun switchFmModeItem(modeName: String) = "Switch FM Mode ($modeName)"
        override fun defaultQualitySubtitle(qualityName: String) = "Default: $qualityName"
        override fun detailAwardTotal(total: Int) = "$total total"
        override fun musicMemoryPlayCountUnit(count: Int) = if (count == 1) "1 time" else "$count times"
        override fun musicMemorySentenceEnd(analogy: String) = if (analogy.isNotEmpty()) ", $analogy." else "."

        override fun artistFansCount(count: Long): String {
            val formatted = when {
                count >= 1_000_000L -> {
                    val raw = String.format(Locale.US, "%.1f", count / 1_000_000.0)
                    if (raw.endsWith(".0")) raw.substring(0, raw.length - 2) + "M" else raw + "M"
                }
                count >= 1_000L -> {
                    val raw = String.format(Locale.US, "%.1f", count / 1_000.0)
                    if (raw.endsWith(".0")) raw.substring(0, raw.length - 2) + "K" else raw + "K"
                }
                else -> count.toString()
            }
            return "$formatted followers"
        }

        override fun artistMoreAlbumsTitle(artistName: String) = "More from $artistName"
        override fun sourceUnreachableMessage(host: String) = "Audio source server unreachable ($host)"
        override fun sourceUnreachableAutoSkippedToast(unreachableMessage: String) =
            "$unreachableMessage; skipped automatically"

        override fun ffmpegSizeMismatch(expectedBytes: Long, actualBytes: Long) =
            "Decoder size mismatch (expected $expectedBytes bytes, got $actualBytes bytes)"

        override fun ffmpegDownloadFailed(reason: String) = "Failed to download decoder: $reason"
        override fun ffmpegInstallFailed(reason: String) = "Failed to install decoder: $reason"
    }

    override val lyrics: PlayerLyricStrings = object : PlayerLyricStrings {
        override val pureMusicShort = "Instrumental"
        override val pureMusicEnjoy = "Instrumental — enjoy the music"
        override val noLyrics = "No lyrics available"
        override val backToLyrics = "Back to Lyrics"
        override val lyricsPreviewTitle = "Lyrics"
        override val showLyricsButton = "Show Lyrics"
        override val exitFullscreenDesc = "Exit full screen"
        override val collapseLyricsDesc = "Collapse lyrics"
        override val seekHereDesc = "Jump to line"
        override val shareLyricsDesc = "Share lyrics"
        override val lyricSettingsDesc = "Lyric settings"
        override val moreOptionsDesc = "More options"
        override val songCopyLabel = "Title"
        override val artistCopyLabel = "Artist"

        override val fullscreenSettingsTitle = "Lyrics Settings"
        override val tabLayout = "Layout"
        override val tabEffects = "Effects"
        override val tabInterface = "Interface"
        override val fontSizeLabel = "Font Size"
        override val lineSpacingLabel = "Line Spacing"
        override val translationSpacingLabel = "Translation Gap"
        override val spacingNarrow = "Tight"
        override val spacingWide = "Wide"
        override val alignLabel = "Alignment"
        override val alignLeft = "Left"
        override val alignCenter = "Center"
        override val alignRight = "Right"
        override val secondaryTextLabel = "Second Line"
        override val secondaryTranslation = "Translation"
        override val secondaryRoma = "Romaji"
        override val secondaryOriginalOnly = "Original Only"

        override val sourceNeteaseTitle = "NetEase Lyrics"
        override val sourceNeteaseSubtitle = "Standard lyrics, translations, and word sync"
        override val sourceQqTitle = "QQ Music Lyrics"
        override val sourceQqSubtitle = "Additional word-by-word lyrics"
        override val sourceAmllTitle = "AMLL Lyrics"
        override val sourceAmllSubtitle = "Duet alignment and backing vocals"
        override val wordGlowTitle = "Word-by-Word Glow"
        override val wordGlowSubtitle = "Soft gradient highlight along active lyrics"
        override val springLyricsTitle = "Spring Physics Scrolling"
        override val springLyricsSubtitle = "Staggered elastic line follow during transitions"
        override val autoHideTitle = "Auto-Hide Controls"
        override val autoHideSubtitle = "Hide header and controls after 5s idle; tap to show"
        override val firstLineCenterTitle = "Center First Line"
        override val firstLineCenterSubtitle = "Center the first lyric line vertically instead of top pinning"
        override val keepScreenOnTitle = "Keep Screen On"
        override val keepScreenOnSubtitle = "Prevent screen sleep while viewing lyrics during playback"

        override val badgeRomaPrimary = "R"
        override val badgeTranslationPrimary = "T"
        override val badgeSecondaryChar = "A"

        override val statusBarLyricChannelName = "Status Bar Lyrics"
        override val statusBarLyricChannelDesc = "Display current lyrics in the status bar capsule"
        override val floatingResizeDesc = "Resize lyrics"
        override val floatingPlayDesc = "Play"
        override val floatingPauseDesc = "Pause"
        override val floatingLockDesc = "Lock lyrics"
        override val floatingSettingsDesc = "Lyric settings"
        override val floatingCloseDesc = "Close floating lyrics"

        override fun unavailableSuffix(label: String) = "$label (N/A)"
    }

    override val queue: PlayerQueueStrings = object : PlayerQueueStrings {
        override val queueTitle = "Queue"
        override val reverseOrderDesc = "Reverse order"
        override val clearQueueDesc = "Clear queue"
        override val clearQueueDialogTitle = "Clear Queue"
        override val clearQueueDialogMessage = "Remove all tracks from the current queue?"
        override val clearQueueConfirmYes = "Clear"
        override val sectionPlayed = "History"
        override val sectionNowPlaying = "Now Playing"
        override val sectionUpNext = "Up Next"
        override val queueModeRoaming = "Similar Roaming"
        override val queueModeHeart = "Heart Mode"
        override val exitPersonalFm = "Exit Personal FM"
        override val exitRoaming = "Stop Roaming"
        override val exitHeartMode = "Exit Heart Mode"
        override val timerShortcut = "Timer"
        override val jumpToSourceDesc = "Open source"

        override val fmSheetTitle = "Personal FM Mode"
        override val fmSheetSubtitle = "Applies from the next track"
        override val fmGroupRecommend = "Discovery"
        override val fmGroupScene = "Moods & Scenes"
        override val fmSelectedDesc = "Selected"

        override val sleepTimerTitle = "Sleep Timer"
        override val timerOff = "Off"
        override val timer10Min = "10 min"
        override val timer15Min = "15 min"
        override val timer30Min = "30 min"
        override val timer45Min = "45 min"
        override val timer1Hour = "1 hour"
        override val customTimeOption = "Custom time..."
        override val customTimerTitle = "Custom Sleep Timer"
        override val unitHour = "hr"
        override val unitMinute = "min"
        override val deltaMinus15Min = "-15m"
        override val deltaPlus15Min = "+15m"
        override val deltaPlus30Min = "+30m"
        override val deltaMinus1Hour = "-1h"
        override val deltaPlus1Hour = "+1h"
        override val resetButton = "Reset"
        override val selectTimePrompt = "Select duration"

        override fun queueTotalCount(count: Int) = if (count == 1) "1 track" else "$count tracks"
        override fun shuffleSourceHeader(playContext: String?) = "Shuffling: ${playContext.orEmpty()}"
        override fun queueModePersonalFm(modeName: String) = "Personal FM · $modeName"
        override fun fmModeName(mode: PersonalFmMode) = when (mode) {
            PersonalFmMode.DEFAULT -> "Default"
            PersonalFmMode.FAMILIAR -> "Familiar"
            PersonalFmMode.EXPLORE -> "Explore"
            PersonalFmMode.EXERCISE -> "Workout"
            PersonalFmMode.FOCUS -> "Focus"
            PersonalFmMode.NIGHT_EMO -> "Late Night"
        }
        override fun fmModeDescription(mode: PersonalFmMode) = when (mode) {
            PersonalFmMode.DEFAULT -> "Tailored to your taste"
            PersonalFmMode.FAMILIAR -> "More tracks you've liked"
            PersonalFmMode.EXPLORE -> "Discover new music"
            PersonalFmMode.EXERCISE -> "High-energy beats"
            PersonalFmMode.FOCUS -> "Calm & distraction-free"
            PersonalFmMode.NIGHT_EMO -> "Late-night moods"
        }
        override fun fromSourceLabel(sourceLabel: String) = "From: $sourceLabel"
        override fun sleepTimerActiveTitle(remaining: String) = "Sleep Timer ($remaining)"
        override fun startCustomTimer(hours: Int, minutes: Int) = "Start Timer (${hours}h ${minutes}m)"
    }

    override val audio: PlayerAudioStrings = object : PlayerAudioStrings {
        override val qualityDetailTitle = "Audio Details"
        override val channelMono = "Mono"
        override val channelStereo = "Stereo"
        override val labelSource = "Source"
        override val labelDetectedTier = "Actual Tier"
        override val labelApiTier = "API Tier"
        override val labelCodec = "Codec"
        override val labelSampleRate = "Sample Rate"
        override val labelBitDepth = "Bit Depth"
        override val labelBitrate = "Bitrate"
        override val labelChannels = "Channels"
        override val labelOutputDevice = "Output Device"

        override val sourceNeteaseShort = "NetEase"
        override val sourceKugouShort = "Kugou"
        override val sourceQqShort = "QQ"
        override val sourceOfficialFallback = "Official"
        override val sourceCommunityFallback = "Community"
        override val sourceLocal = "Local"
        override val sourceCache = "Cached"

        override val selectPlaybackQualityTitle = "Playback Quality"
        override val pickQualityButton = "Quality"
        override val podcastSpeedTitle = "Podcast Speed"
        override val podcastSpeedSubtitle = "Applies to podcasts only · Remembered automatically"
        override val podcastSpeedReset = "Reset 1.0x"
        override val speedSlow = "Slow"
        override val speedNormal = "Normal"
        override val speedSlightlyFast = "Slightly Fast"
        override val speedEfficient = "Efficient"
        override val speedFast = "Fast"
        override val speedUltra = "Ultra Fast"

        override val deviceTypeSpeaker = "Phone Speaker"
        override val deviceTypeBluetooth = "Bluetooth Audio"
        override val deviceTypeWired = "Wired Headphones"
        override val deviceTypeUsb = "USB Audio"
        override val deviceTypeGeneric = "Audio Device"
        override val connectDeviceTitle = "Connect Device"
        override val currentOutputDeviceGroup = "Current Device"
        override val statusPlaying = "Playing"
        override val deviceVolumeTitle = "Device Volume"
        override val thisDeviceTitle = "This Device"
        override val statusOutputting = "Active output"
        override val otherDevicesGroup = "Other Devices"
        override val lanLinkedDeviceSubtitle = "LAN Sync device"
        override val switchToThisDeviceSubtitle = "Switch playback here"
        override val connectingEllipsis = "Connecting…"
        override val notOnCurrentNetwork = "Not on this network"
        override val sameWifiLanRequiredToast = "Connect to the same Wi-Fi and enable LAN Sync"
        override val addNewDeviceTitle = "Add Device"
        override val dlnaSectionTitle = "DLNA Devices (Beta)"
        override val refreshDlnaDesc = "Refresh DLNA devices"
        override val dlnaSameWifiHint = "Ensure TV and phone share the same Wi-Fi with DLNA enabled"
        override val dlnaConnectingStatus = "Connecting…"
        override val dlnaDeviceFallback = "DLNA Cast Device"
        override val peerVolumeTitle = "Remote Volume"
        override val dlnaSkipFormatToast = "Format unsupported on device; skipped"
        override val remoteLocalSongUnsupportedToast = "Local tracks cannot be played on a remote device"
        override val remoteHeartModeUnsupportedToast = "Heart Mode is not supported during remote playback"

        override val outputDeviceUnknown = "Unknown Device"
        override val outputDeviceThisPhone = "This Phone"
        override val outputDeviceBluetooth = "Bluetooth Device"
        override val outputDeviceWired = "Wired Headphones"
        override val outputDeviceUsbHeadset = "USB Headset"
        override val outputDeviceUsbAudio = "USB Audio"
        override val usbFallbackNoPermission = "USB permission not granted; using system output"
        override val usbFallbackNotSupported = "USB device does not support exclusive output; using system output"
        override val usbFallbackOpenFailed = "Unable to claim USB device; using system output"

        override fun channelCount(count: Int) = when (count) {
            1 -> channelMono
            2 -> channelStereo
            else -> "$count Ch"
        }

        override fun sourceCommunityWithName(name: String) = "Community · $name"
        override fun currentQualityLabel(qualityName: String) = "Quality: $qualityName"
        override fun playbackSpeedLabel(speedText: String) = "Speed: $speedText"

        override fun speedPresetDescription(tenth: Int) = when {
            tenth < 10 -> speedSlow
            tenth == 10 -> speedNormal
            tenth <= 13 -> speedSlightlyFast
            tenth <= 18 -> speedEfficient
            tenth <= 23 -> speedFast
            else -> speedUltra
        }

        override fun dlnaPlayingOnDevice(deviceName: String) = "Playing on $deviceName"
        override fun deviceTypeOutputting(deviceType: String) = "$deviceType · Active"
        override fun dlnaDowngradedToast(qualityName: String) = "Format unsupported; switched to $qualityName"
        override fun dlnaCannotConnect(deviceName: String) = "Unable to connect to $deviceName"
        override fun dlnaTakenOver(deviceName: String) = "$deviceName is in use by another app; switched back"
        override fun dlnaDisconnected(deviceName: String) = "Disconnected from $deviceName; switched back"
        override fun usbFallbackUnsupportedFormat(rateText: String) =
            "USB device does not support $rateText; using system output for this track"
    }

    override val share: PlayerShareStrings = object : PlayerShareStrings {
        override val lyricSelectTitle = "Select Lyrics"
        override val continueButton = "Continue"
        override val savedToGalleryToast = "Saved to Gallery"
        override val saveFailedToast = "Save failed"
        override val generateImageFailedToast = "Failed to generate image"
        override val noStoragePermissionToast = "Storage permission required to save"
        override val shareImageChooserTitle = "Share Image"

        override val copyLinkChip = "Copy Link"
        override val linkCopiedToast = "Link copied"
        override val qrCodeChip = "QR Code"
        override val lyricFontChip = "Lyric Font"
        override val editLyricsChip = "Edit Lyrics"
        override val saveImageButton = "Save Image"
        override val sentToPrefix = "Sent to "
        override val sentRecipientFallback = "friend"
        override val goToChatAction = "Open Chat ›"
        override val autoBackgroundDesc = "Auto"
        override val blurCoverDesc = "Blur Cover"
        override val sendToFriendsHeader = "Send to Friend"
        override val friendFallback = "User"
        override val moreFriendsDesc = "More friends"
        override val moreFriendsButton = "More"

        override val fontSheetTitle = "Lyric Font"
        override val fontOptionFamily = "Font"
        override val fontOptionSize = "Size"
        override val fontOptionWeight = "Weight"
        override val fontOptionAlign = "Align"
        override val fontDefault = "Default"
        override val fontSansSerif = "Sans"
        override val fontSerif = "Serif"
        override val fontMonospace = "Mono"
        override val fontCursive = "Script"
        override val weightRegular = "Regular"
        override val weightMedium = "Medium"
        override val weightBold = "Bold"
        override val weightBlack = "Black"

        override val kindSong = "Song"
        override val kindLyric = "Lyrics"
        override val kindPlaylist = "Playlist"
        override val kindAlbum = "Album"
        override val kindArtist = "Artist"
        override val styleCover = "Cover"
        override val styleVinyl = "Vinyl"
        override val styleClassic = "Classic"
        override val styleAurora = "Aurora"
        override val stylePoster = "Poster"
        override val styleSnapshot = "Snapshot"
        override val styleScroll = "Scroll"
        override val styleList = "List"
        override val styleStack = "Stack"
        override val styleArtistPoster = "Poster"
        override val colorBlack = "Black"
        override val colorNeteaseRed = "Crimson"
        override val colorNavyBlue = "Navy"
        override val colorCream = "Cream"
        override val vinylNowPlayingHeader = "NOW PLAYING"
        override val shareMessageHumanLabel = "Shared card from Melodia"

        override fun selectedLyricLinesCount(count: Int) = if (count == 1) "1 line selected" else "$count lines selected"
        override fun maxLinesSelectedToast(maxLines: Int) = "Select up to $maxLines lines"
        override fun lyricCardSubtitle(artist: String) = "Song · $artist"

        override fun shareCardKindLabel(kind: ShareCardKind) = when (kind) {
            ShareCardKind.SONG -> kindSong
            ShareCardKind.LYRIC -> kindLyric
            ShareCardKind.PLAYLIST -> kindPlaylist
            ShareCardKind.ALBUM -> kindAlbum
            ShareCardKind.ARTIST -> kindArtist
        }

        override fun shareCardStyleLabel(style: ShareCardStyle) = when (style) {
            ShareCardStyle.COVER -> styleCover
            ShareCardStyle.VINYL -> styleVinyl
            ShareCardStyle.CLASSIC -> styleClassic
            ShareCardStyle.AURORA -> styleAurora
            ShareCardStyle.POSTER -> stylePoster
            ShareCardStyle.SNAPSHOT -> styleSnapshot
            ShareCardStyle.SCROLL -> styleScroll
            ShareCardStyle.PLAYLIST_COVER, ShareCardStyle.ALBUM_COVER, ShareCardStyle.ARTIST_COVER -> styleCover
            ShareCardStyle.PLAYLIST_LIST, ShareCardStyle.ALBUM_LIST, ShareCardStyle.ARTIST_LIST -> styleList
            ShareCardStyle.PLAYLIST_STACK -> styleStack
            ShareCardStyle.ALBUM_VINYL -> styleVinyl
            ShareCardStyle.ARTIST_POSTER -> styleArtistPoster
        }
    }
}
