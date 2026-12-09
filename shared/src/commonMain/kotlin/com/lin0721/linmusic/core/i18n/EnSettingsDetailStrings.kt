package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.SettingsAccountAboutStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsDetailStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsLyricsStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsNetworkStorageStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsPlaybackDownloadStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsPluginStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsQualitySourcesStrings
import com.lin0721.linmusic.core.model.QualityBadge
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricAlign
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricSecondary
import com.lin0721.linmusic.core.plugin.PlayerLayoutArea
import com.lin0721.linmusic.core.plugin.PluginPermission
import com.lin0721.linmusic.core.preferences.PlayerButton

internal val EnSettingsDetailStrings: SettingsDetailStrings = object : SettingsDetailStrings {

    override val qualitySources: SettingsQualitySourcesStrings = object : SettingsQualitySourcesStrings {
        override val wifiQualityTitle = "Wi-Fi Streaming Quality"
        override val mobileQualityTitle = "Mobile Data Streaming Quality"
        override val downloadQualityTitle = "Default Download Quality"
        override val downloadFallbackTitle = "Auto-download highest available quality"
        override val downloadFallbackSubtitle = "If the selected quality (e.g. Lossless) is unavailable, step down to the highest available tier"
        override val showActualQualityTitle = "Show Actual Quality"
        override val showActualQualitySubtitle = "Display the delivered audio quality at the bottom of the full-screen player"
        override val showPlaybackSourceTitle = "Show Playback Source"
        override val showPlaybackSourceSubtitle = "Display whether audio comes from an official platform or a community plugin"
        override val showSongMaxQualityTitle = "Show Max Song Quality"
        override val showSongMaxQualitySubtitle = "Show the highest available quality badge before artist names in track lists"
        override val showSongVipBadgeTitle = "Show VIP Badge"
        override val showSongVipBadgeSubtitle = "Mark songs that require a membership after the title in track lists"
        override val wifiQualityPickerTitle = "Select Wi-Fi Quality"
        override val downloadQualityPickerTitle = "Select Download Quality"
        override val mobileQualityPickerTitle = "Select Mobile Data Quality"

        override val qualityStandard = "Standard"
        override val qualityHigher = "Higher"
        override val qualityExHigh = "ExHigh"
        override val qualityLossless = "Lossless (FLAC)"
        override val qualityHiRes = "Hi-Res"
        override val qualitySurround = "Surround"
        override val qualityImmersive = "Immersive"
        override val qualityDolby = "Dolby Atmos"
        override val qualityMaster = "Master"

        override val badgeStandard = "Standard"
        override val badgeExHigh = "HQ"
        override val badgeLossless = "SQ"
        override val badgeHiRes = "Hi-Res"
        override val badgeSurround = "Surround"
        override val badgeImmersive = "Spatial"
        override val badgeDolby = "Dolby"
        override val badgeMaster = "Master"

        override val multiPlatformSearchTitle = "Multi-platform Search"
        override val multiPlatformSearchSubtitle = "Show Kugou, Kuwo, and QQ Music tabs in search results; searches run when switching tabs"
        override val autoFallbackTitle = "Auto Source Fallback"
        override val autoFallbackSubtitle = "Resolve full streams from fallback sources when official NetEase tracks are unavailable or preview-only"
        override val communityPriorityTitle = "Prefer Community Scripts"
        override val communityPrioritySubtitle = "Try LX scripts before falling back to the remote UNM server; otherwise try UNM first"
        override val pluginBeforeOfficialTitle = "Prefer Plugins Over Official"
        override val pluginBeforeOfficialSubtitle = "Resolve every track via community plugins first. Plugin audio may be lower quality, lack loudness normalization, mismatch versions, or start slower"
        override val enableCommunityPluginsTitle = "Enable Community Source Plugins"
        override val enableCommunityPluginsSubtitle = "Include imported scripts in source fallback resolution"
        override val noScriptsImportedHint = "No scripts imported yet. Import a .js script first."
        override val moveUpDesc = "Move up"
        override val moveDownDesc = "Move down"
        override val uninstallDesc = "Uninstall"
        override val supportedPlatformsLabel = "Platforms:"
        override val platformBadgeKuwo = "Kuwo"
        override val platformBadgeKugou = "Kugou"
        override val platformBadgeQq = "QQ"
        override val platformBadgeMigu = "Migu"
        override val platformBadgeNetease = "NetEase"
        override val platformUnknown = "Unknown"
        override val pickScriptFileButton = "Choose File (.js/.zip/.7z)"
        override val pasteScriptImportButton = "Paste Script"
        override val readFileFailedToast = "Failed to read file"
        override val importScriptFirstToast = "Please import a source script first"

        override val enableRemoteUnmTitle = "Enable Remote UNM Service"
        override val enableRemoteUnmSubtitle = "Request audio URLs from a self-hosted or third-party UnblockNeteaseMusic server"
        override val remoteUnmUrlTitle = "Remote Server Base URL"
        override val remoteUnmUrlUnconfigured = "Not configured (tap to set URL)"
        override val serverAutoModeTitle = "Server Auto Selection"
        override val serverAutoModeSubtitle = "Let the server automatically probe for the best source"
        override val serverUrlDialogTitle = "Configure Source Server URL"
        override val serverUrlDialogDesc = "Enter the base URL of your UNM Utils server (without a trailing slash):"
        override val serverUrlPlaceholder = "e.g. https://your-unm-server.com"
        override val serverUrlTesting = "Testing..."
        override val serverUrlTestAction = "Test Connection"
        override val serverUrlOk = "✓ Server reachable"
        override val serverUrlFailed = "✕ Connection failed; check the URL"
        override val clearAction = "Clear"

        override val lxImportDialogTitle = "Import LX Plugin Script"
        override val lxImportDialogDesc = "Paste JS script code or a remote script URL (http/https):"
        override val lxImportDialogPlaceholder = "Paste script code or an http(s):// URL..."
        override val lxDownloadingRemote = "Downloading remote script..."
        override val lxValidatingSandbox = "Validating sandbox environment..."
        override val lxLoadingAndValidating = "Loading and validating script..."
        override val lxParseAndImportButton = "Parse & Import"
        override val duplicatePluginTitle = "Duplicate Plugin Found"
        override val duplicateOverwriteButton = "Overwrite"
        override val duplicateKeepCopyButton = "Keep Both"
        override val scriptPickerTitle = "Select Scripts to Import"

        override fun qualityDisplayName(quality: String) = when (quality) {
            "standard" -> qualityStandard
            "higher" -> qualityHigher
            "exhigh" -> qualityExHigh
            "lossless" -> qualityLossless
            "hires" -> qualityHiRes
            "jyeffect" -> qualitySurround
            "sky" -> qualityImmersive
            "dolby" -> qualityDolby
            "jymaster" -> qualityMaster
            else -> quality
        }

        override fun qualityBadgeLabel(badge: QualityBadge) = when (badge) {
            QualityBadge.Standard -> badgeStandard
            QualityBadge.ExHigh -> badgeExHigh
            QualityBadge.Lossless -> badgeLossless
            QualityBadge.HiRes -> badgeHiRes
            QualityBadge.Surround -> badgeSurround
            QualityBadge.Immersive -> badgeImmersive
            QualityBadge.Dolby -> badgeDolby
            QualityBadge.Master -> badgeMaster
        }

        override fun pluginAuthorLabel(author: String) = "Author: $author"
        override fun readFileFailedWithReason(reason: String) = "Read failed: $reason"
        override fun pluginImportSuccessToast(name: String) = "Plugin imported: $name"
        override fun pluginParseFailedToast(reason: String) = "Failed to parse plugin: $reason"
        override fun importExceptionToast(reason: String) = "Import error: $reason"
        override fun lxDownloadFailed(reason: String) = "Failed to download script: $reason"
        override fun duplicatePluginMessage(name: String) = "Plugin \"$name\" already exists. Choose how to import:"
        override fun duplicateExistingVersion(version: String, author: String) = "Installed: v$version (Author: $author)"
        override fun duplicateIncomingVersion(version: String, author: String) = "Incoming: v$version (Author: $author)"
        override fun duplicateOverwrittenToast(name: String) = "Updated plugin: $name"
        override fun duplicateAddedAsCopyToast(name: String) = "Added copy of plugin: $name"
        override fun scriptPickerSubtitle(count: Int) = "Found $count .js scripts in archive:"
        override fun scriptPickerImportButton(count: Int) = "Import Selected ($count)"

        override fun lxBatchSummary(imported: Int, duplicates: Int, failed: Int): String {
            val parts = mutableListOf("Imported $imported")
            if (duplicates > 0) parts += "$duplicates duplicate(s) pending"
            if (failed > 0) parts += "$failed failed"
            return parts.joinToString(", ")
        }
    }

    override val playbackDownload: SettingsPlaybackDownloadStrings = object : SettingsPlaybackDownloadStrings {
        override val autoPlayRecommendTitle = "Auto-Play Recommendations"
        override val autoPlayRecommendSubtitle = "Automatically queue similar tracks after the current queue ends"
        override val playWithOthersTitle = "Play Alongside Other Apps"
        override val playWithOthersSubtitle = "Keep playing when other apps produce audio"
        override val hardwareDecodeTitle = "Hardware Audio Decoding"
        override val hardwareDecodeSubtitle = "Offload decoding to hardware for lower power use; incompatible with crossfade"
        override val usbExclusiveTitle = "USB Exclusive Output"
        override val usbExclusiveSubtitle = "Bypass system mixer for USB DACs; other audio plays through device speakers. Incompatible with crossfade and hardware decoding"
        override val resumeAfterInterruptTitle = "Resume After Interruption"
        override val resumeAfterInterruptSubtitle = "Try resuming playback once external audio or video stops"
        override val autoPlayOnStartupTitle = "Auto-Play on Startup"
        override val autoPlayOnStartupSubtitle = "Resume the last played track with a volume fade-in when launching the app"
        override val previousRestartsTrackTitle = "Previous Restarts Current Track"
        override val previousRestartsTrackSubtitle = "After 3 seconds, tapping Previous restarts the current song; tap twice to skip back"
        override val loudnessNormTitle = "Loudness Normalization (Experimental)"
        override val loudnessNormSubtitle = "Match volume across tracks; online tracks are analyzed on Wi-Fi only"
        override val crossfadeTitle = "Crossfade"
        override val crossfadeSubtitle = "Smoothly blend into the next track near the end (automatic transitions only)"
        override val crossfadeDurationLabel = "Duration"
        override val crossfadeShort = "Short"
        override val crossfadeLong = "Long"
        override val smartCrossfadeTitle = "Smart Crossfade (Experimental)"
        override val smartCrossfadeSubtitle = "Skip leading and trailing silence on Wi-Fi or local tracks"
        override val dynamicCoverTitle = "Dynamic Cover"
        override val dynamicCoverSubtitle = "Show animated video cover inside the player cover frame"
        override val mvBackgroundTitle = "MV Background"
        override val mvBackgroundSubtitle = "Loop the song's music video in full-screen player (portrait phones only)"
        override val mvResolutionTitle = "MV Background Quality"
        override val mvResolutionPickerTitle = "Select MV Background Quality"
        override fun mvResolutionLabel(resolution: Int): String = "${resolution}P"
        override val mvDisplayModeTitle = "MV Display Mode"
        override val mvDisplayModePickerTitle = "Select MV Display Mode"
        override fun mvDisplayModeLabel(mode: String): String = if (mode == "fit") "Fit" else "Fill"

        override val notificationButtonsTitle = "Notification Controls"
        override val notificationButtonsSubtitle = "Long-press and drag to reorder; context-specific buttons hide when unavailable"
        override val onlyFixedNotificationButtons = "Fixed transport controls only"
        override val fixedControlsGroupLabel = "Fixed Controls"
        override val controlPrevious = "Previous"
        override val controlPlayPause = "Play / Pause"
        override val controlNext = "Next"
        override val fixedBadge = "Fixed"
        override val priorityBadge = "Priority"
        override val notificationExpandedOnlyDivider = "Expanded notification only"
        override val tagOnlyPersonalFm = "Personal FM only"
        override val tagHiddenInPersonalFm = "Hidden in Personal FM"
        override val tagOnlyNormalSong = "Songs only"
        override val tagOnlyPodcast = "Podcasts only"

        override val playerButtonsTitle = "Player Screen Buttons"
        override val playerButtonsSubtitle = "Tap the left/right slot or toolbar in the preview, then pick actions below"
        override val leftSlotCandidatesTitle = "Left Slot Options"
        override val rightSlotCandidatesTitle = "Right Slot Options"
        override val actionRowButtonsTitle = "Toolbar Buttons (Tap to Toggle)"
        override val displayOrderHint = "Display order (drag to reorder)"
        override val noActionButtonsHint = "No toolbar buttons shown (tap to edit)"
        override val visibilityShow = "Show"
        override val visibilityHide = "Hide"
        override val playerButtonShuffle = "Shuffle"
        override val playerButtonRepeat = "Repeat"
        override val playerButtonPlayMode = "Play Mode (3-state)"
        override val playerButtonHeartMode = "Heart Mode"
        override val playerButtonLike = "Like"
        override val playerButtonDislike = "Dislike"
        override val playerButtonSeekBack = "Seek Back 15s"
        override val playerButtonSeekForward = "Seek Forward 15s"
        override val playerButtonSleepTimer = "Sleep Timer"
        override val playerButtonDevice = "Connect Device"
        override val playerButtonQuality = "Quality"
        override val playerButtonShare = "Share"
        override val playerButtonQueue = "Queue"
        override val playerButtonMore = "More"
        override val playerButtonComments = "Comments"
        override val playerButtonLyrics = "Full Lyrics"

        override val ffmpegTitle = "FFmpeg Decoder"
        override val ffmpegStatusNotInstalled = "Not installed"
        override val ffmpegDialogBody = "Provides fallback decoding for formats such as ALAC without affecting natively supported audio."
        override val ffmpegDialogStateNotInstalled = "Status: Not installed"
        override val ffmpegCheckingRemote = "Checking remote version…"
        override val ffmpegButtonChecking = "Checking…"
        override val ffmpegButtonCheckUpdate = "Check Updates"
        override val ffmpegButtonUpdate = "Update"
        override val ffmpegUpdatedToast = "FFmpeg decoder updated"
        override val ffmpegInstalledToast = "FFmpeg decoder installed"
        override val ffmpegDeletedToast = "FFmpeg decoder removed"

        override val downloadFolderUpdatedToast = "Download folder updated"
        override val downloadFolderReadFailedToast = "Unable to read this folder"
        override val downloadFolderNoAudioToast = "No audio files found in this folder"
        override val streamCacheTitle = "Save While Streaming"
        override val streamCacheSubtitle = "Automatically save streamed songs at current quality to the cache folder"
        override val downloadFolderTitle = "Download Folder"
        override val customDirectoryLabel = "Custom folder"
        override val scanDownloadedTitle = "Scan Existing Downloads"
        override val scanDownloadedScanning = "Scanning…"
        override val scanDownloadedSubtitle = "Pick a previous download folder so existing tracks are not re-downloaded"
        override val legacyMatchTitle = "Fuzzy Legacy ID Matching"
        override val legacyMatchSubtitle = "Cautiously match legacy downloads by title, artist, and duration (marked with ?)"
        override val embedLyricsTitle = "Embed Lyrics"
        override val embedLyricsSubtitle = "Embed word-by-word lyrics into audio files when downloading"
        override val askDownloadQualityTitle = "Ask Quality Before Downloading"
        override val askDownloadQualitySubtitle = "Prompt for quality when downloading; otherwise use default download quality"
        override val resetDownloadFolderTitle = "Reset Download Folder"
        override val resetDownloadFolderSubtitle = "Reset back to Music/Melodia"
        override val resetDownloadFolderToast = "Reset to default download folder"

        override fun notificationButtonsEnabledSummary(items: String) = "Enabled: $items"
        override fun notificationPriorityDivider(count: Int) = "Shown on compact media card (first $count)"
        override fun playerButtonsSummary(left: String, right: String) = "Left: $left · Right: $right"
        override fun playerButtonsToolsSuffix(actions: String) = " · Tools: $actions"

        override fun playerButtonTitle(button: PlayerButton) = when (button) {
            PlayerButton.SHUFFLE -> playerButtonShuffle
            PlayerButton.REPEAT -> playerButtonRepeat
            PlayerButton.PLAY_MODE -> playerButtonPlayMode
            PlayerButton.HEART_MODE -> playerButtonHeartMode
            PlayerButton.LIKE -> playerButtonLike
            PlayerButton.DISLIKE -> playerButtonDislike
            PlayerButton.SEEK_BACK -> playerButtonSeekBack
            PlayerButton.SEEK_FORWARD -> playerButtonSeekForward
            PlayerButton.SLEEP_TIMER -> playerButtonSleepTimer
            PlayerButton.DEVICE -> playerButtonDevice
            PlayerButton.QUALITY -> playerButtonQuality
            PlayerButton.SHARE -> playerButtonShare
            PlayerButton.QUEUE -> playerButtonQueue
            PlayerButton.MORE -> playerButtonMore
            PlayerButton.COMMENTS -> playerButtonComments
            PlayerButton.LYRICS -> playerButtonLyrics
        }

        override fun ffmpegSubtitle(status: String) = "Fallback decoder for ALAC and more · $status"
        override fun ffmpegStatusNotInstalledSized(size: String) = "Not installed (~$size)"
        override fun ffmpegStatusDownloading(percent: Int) = "Downloading $percent%…"
        override fun ffmpegStatusInstalled(version: String, size: String) = "Installed $version ($size)"
        override fun ffmpegUpdateAvailableSuffix(remoteVersion: String) = " · Update: $remoteVersion"
        override fun ffmpegStatusFailed(reason: String) = "Failed: $reason"
        override fun ffmpegDialogInstalledVersion(version: String, size: String) = "Installed version: $version ($size)"

        override fun ffmpegRemoteVersion(version: String, sizeText: String?): String {
            val sizePart = sizeText?.let { " (~$it)" }.orEmpty()
            return "Latest version: $version$sizePart"
        }

        override fun ffmpegDirectoryCheckFailed(reason: String) = "Folder check failed: $reason"
        override fun downloadScanSuccessToast(count: Int) = "Indexed $count audio files for automatic recognition"
    }

    override val lyrics: SettingsLyricsStrings = object : SettingsLyricsStrings {
        override val alignLeft = "Left"
        override val alignCenter = "Centered"
        override val alignRight = "Right"
        override val alignPickerTitle = "Select Lyric Alignment"
        override val fontSizeTitle = "Lyric Font Size"
        override val alignTitle = "Lyric Alignment"
        override val wordByWordGlowTitle = "Word-by-Word Glow"
        override val wordByWordGlowSubtitle = "Soft gradient highlight along active lyrics"
        override val springLyricsTitle = "Spring Physics Scrolling"
        override val springLyricsSubtitle = "Staggered elastic line follow during lyric transitions"
        override val keepScreenOnTitle = "Keep Screen On in Lyrics"
        override val keepScreenOnSubtitle = "Prevent display sleep while viewing lyrics during playback"

        override val floatingEnableTitle = "Desktop Floating Lyrics"
        override val floatingEnableSubtitle = "Display current lyrics in a floating window over other apps"
        override val floatingLockTitle = "Lock Floating Lyrics"
        override val floatingLockSubtitle = "Prevent dragging and taps; unlock from the media notification"
        override val floatingShadowTitle = "Text Shadow"
        override val floatingShadowSubtitle = "Improve readability over light wallpapers"
        override val floatingBoldTitle = "Bold Text"
        override val floatingBoldSubtitle = "Disable for regular font weight"
        override val floatingSheetSize = "Floating Lyric Size"
        override val floatingSheetPlayedColor = "Played Color"
        override val floatingSheetUnplayedColor = "Unplayed Color"
        override val floatingSheetSecondary = "Second Line"
        override val floatingSheetAlign = "Alignment"
        override val floatingSheetBgOpacity = "Background Opacity"
        override val floatingSheetShadowAlpha = "Shadow Intensity"
        override val floatingSheetShadowBlur = "Shadow Blur"
        override val floatingSheetShadowColor = "Shadow Color"
        override val floatingSecondaryNext = "Next Line"
        override val floatingSecondaryTranslation = "Translation"
        override val floatingSecondaryRoma = "Romaji"
        override val floatingSecondaryNone = "Hidden"
        override val floatingAlignCenterShort = "Center"
        override val floatingBlurSharp = "Sharp"
        override val floatingIdleText = "Melodia Desktop Lyrics"
        override val colorBlack = "Black"
        override val colorDarkGray = "Dark Gray"
        override val colorWhite = "White"
        override val colorNeteaseRed = "NetEase Red"
        override val colorBlue = "Blue"
        override val colorPurple = "Purple"
        override val colorGreen = "Green"
        override val colorAmber = "Amber"
        override val colorPink = "Pink"
        override val colorCyan = "Cyan"
        override val colorTranslucentWhite = "Translucent White"
        override val colorGray = "Gray"

        override val superLyricTitle = "SuperLyric Live Lyrics (Beta)"
        override val superLyricSubtitle = "Broadcast live lyrics via system Binder to status bars and plugins"
        override val lyricInfoTitle = "LyricInfo System Lyrics (Beta)"
        override val lyricInfoSubtitle = "Inject full-track lyric JSON into system media session metadata"
        override val bluetoothLyricTitle = "Car Bluetooth Lyrics (Beta)"
        override val bluetoothLyricSubtitle = "Send active lyric lines as Bluetooth track title; restores title on pause"
        override val lyriconTitle = "Lyricon Overlay Sync (Beta)"
        override val lyriconSubtitle = "Sync playback track and lyric progress with the Lyricon service"
        override val statusBarCapsuleTitle = "Status Bar Live Pill (Beta)"
        override val statusBarCapsuleSubtitle = "Android 16+ live updates for Fluid Cloud, Now Bar, Pixel status bar, and more"
        override val requiresAndroid16Toast = "Requires Android 16 or higher"
        override val meizuStatusBarTitle = "Flyme Status Bar Lyrics (Beta)"
        override val meizuStatusBarSubtitle = "Show active lyric lines in the Flyme status bar during playback"

        override val filterEnableTitle = "Filter Lyric Credits"
        override val filterEnableSubtitle = "Strip songwriter, composer, and copyright lines at the start or end (next track)"
        override val editFilterRulesTitle = "Edit Filter Rules"
        override val filterAmllTitle = "Filter AMLL Lyrics"
        override val filterAmllSubtitle = "AMLL lyrics usually exclude credit lines; normally leave off"
        override val filterLocalTitle = "Filter Local Lyrics"
        override val filterLocalSubtitle = "Apply rules to embedded or sidecar local lyric files"
        override val rulesSheetTitle = "Lyric Filter Rules"
        override val rulesSheetHint = "Applies only to leading/trailing info lines. Keywords match before separators like \"Lyricist:\"; regex deletes matching lines. Tap a rule to remove."
        override val tabKeywords = "Keywords"
        override val tabRegex = "Regex"
        override val invalidRegexError = "Invalid regular expression"
        override val keywordInputPlaceholder = "Add or filter keyword"
        override val regexInputPlaceholder = "Add or filter regex"
        override val addRuleButton = "Add"
        override val rulesEmpty = "No rules"
        override val rulesNoMatch = "No matching rules"
        override val removeRuleDesc = "Remove"
        override val importFailedToast = "Failed to parse rules file"
        override val importedToast = "Imported; save to apply"
        override val exportedToast = "Exported"
        override val exportFailedToast = "Export failed"
        override val importButton = "Import"
        override val exportButton = "Export"
        override val clearAllButton = "Clear"

        override fun fontSizeValue(sp: Int) = "$sp sp"
        override fun floatingPickerTitle(sheetTitle: String) = "Select $sheetTitle"

        override fun floatingSecondaryLabel(secondary: FloatingLyricSecondary) = when (secondary) {
            FloatingLyricSecondary.NEXT -> floatingSecondaryNext
            FloatingLyricSecondary.TRANSLATION -> floatingSecondaryTranslation
            FloatingLyricSecondary.ROMA -> floatingSecondaryRoma
            FloatingLyricSecondary.NONE -> floatingSecondaryNone
        }

        override fun floatingAlignLabel(align: FloatingLyricAlign) = when (align) {
            FloatingLyricAlign.START -> alignLeft
            FloatingLyricAlign.CENTER -> floatingAlignCenterShort
            FloatingLyricAlign.END -> alignRight
        }

        override fun floatingBlurLabel(blurDp: Int) = if (blurDp == 0) floatingBlurSharp else "$blurDp dp"

        override fun floatingColorLabel(hex: String) = when (hex.uppercase()) {
            "#000000" -> colorBlack
            "#4B5563" -> colorDarkGray
            "#FFFFFF" -> colorWhite
            "#E03E3E" -> colorNeteaseRed
            "#3B82F6" -> colorBlue
            "#8B5CF6" -> colorPurple
            "#10B981" -> colorGreen
            "#F59E0B" -> colorAmber
            "#EC4899" -> colorPink
            "#22D3EE" -> colorCyan
            "#99FFFFFF" -> colorTranslucentWhite
            "#9CA3AF" -> colorGray
            else -> hex
        }

        override fun filterRulesSummary(keywordCount: Int, regexCount: Int) =
            "$keywordCount keywords · $regexCount regex"

        override fun tabCountChip(label: String, count: Int) = "$label $count"
        override fun importedWithSkippedToast(skipped: Int) = "Imported ($skipped invalid regex skipped); save to apply"
    }

    override val networkStorage: SettingsNetworkStorageStrings = object : SettingsNetworkStorageStrings {
        override val wifiOnlyTitle = "Stream on Wi-Fi Only"
        override val wifiOnlySubtitle = "Disable online playback over cellular networks"
        override val mobileWarningTitle = "Mobile Data Warning"
        override val mobileWarningSubtitle = "Show a prompt when switching from Wi-Fi to mobile data"
        override val useRealIpTitle = "Use Mainland China IP"
        override val useRealIpSubtitle = "Enable to bypass regional restrictions when outside Mainland China"
        override val realIpTitle = "Mainland IP Address"
        override val realIpSubtitle = "Optional custom IP; leave blank for a random address"
        override val realIpPlaceholder = "IP 127.0.0.1"

        override val lanLinkTitle = "LAN Sync"
        override val lanLinkSubtitle = "Pair with Melodia Desktop on the same LAN to sync external tracks and favorites"
        override val lanKeepaliveTitle = "Keep Alive in Background"
        override val lanKeepaliveSubtitle = "Use a low-power notification to stay connected and enable system media controls"
        override val lanStatusTitle = "Connection Status"
        override val lanReconnectButton = "Reconnect"
        override val discoverDesktopTitle = "Find Desktop Devices"
        override val discoverDesktopSubtitle = "Ensure Desktop is on the same Wi-Fi with LAN Sync enabled"
        override val searchingButton = "Searching"
        override val searchDevicesButton = "Scan Devices"
        override val rePairButton = "Re-pair"
        override val pairButton = "Pair"
        override val pairedDevicesTitle = "Paired Devices"
        override val noPairedDevicesSubtitle = "No paired desktop devices"
        override val pairedIdleStatus = "Paired"
        override val unpairButton = "Unpair"
        override val pairDialogPrompt = "Enter the 6-digit pairing code shown under \"Pair New Device\" on Desktop:"
        override val pairCodePlaceholder = "6-digit code"
        override val pairingButton = "Pairing…"
        override val confirmPairButton = "Pair"
        override val lanDiscoveryEmptyToast = "No desktop devices found on the same Wi-Fi"
        override val lanPairFailedToast = "Pairing failed"
        override val lanPlaybackModeTitle = "Linked Playback Mode"
        override val lanPlaybackModeSubtitle = "Choose how connected devices coordinate playback (syncs to peer)"
        override val lanSingleDeviceTitle = "Single Output Device"
        override val lanSingleDeviceSubtitle = "Sync playback state across devices while playing audio on only one at a time"
        override val lanIndependentTitle = "Independent Playback"
        override val lanIndependentSubtitle = "Play independently on each device; hand off or remote-control only on output switch"

        override val unlimitedSize = "Unlimited"
        override val clearAllTitle = "Clear App Cache"
        override val clearAllSubtitle = "Clear all cached categories below"
        override val clearAllConfirm = "Clear all cached data below?"
        override val audioCacheTitle = "Audio Cache"
        override val audioCacheSubtitle = "Buffered audio streams"
        override val clearAudioCacheTitle = "Clear Audio Cache"
        override val clearAudioCacheConfirm = "Clear all buffered audio cache?"
        override val videoCacheTitle = "Video Cache"
        override val videoCacheSubtitle = "Cached MV background and dynamic cover videos"
        override val clearVideoCacheTitle = "Clear Video Cache"
        override val clearVideoCacheConfirm = "Clear all cached video data?"
        override val imageCacheTitle = "Image Cache"
        override val imageCacheSubtitle = "Memory and disk cache for artwork and avatars"
        override val clearImageCacheTitle = "Clear Image Cache"
        override val clearImageCacheConfirm = "Clear all cached images?"
        override val logFilesTitle = "Log Files"
        override val logFilesSubtitle = "Diagnostic logs (cannot be exported once cleared)"
        override val clearLogFilesTitle = "Clear Log Files"
        override val clearLogFilesConfirm = "Clear all diagnostic log files?"
        override val updateApkTitle = "Update Packages"
        override val updateApkSubtitle = "Downloaded APK installers from app updates"
        override val clearUpdateApkTitle = "Clear Update Packages"
        override val clearUpdateApkConfirm = "Delete downloaded app update APK files?"
        override val otherTempTitle = "Other Temporary Files"
        override val otherTempSubtitle = "Miscellaneous temporary app data"
        override val clearOtherTempTitle = "Clear Temporary Files"
        override val clearOtherTempConfirm = "Clear all other temporary files?"
        override val maxAudioCacheTitle = "Max Audio Cache Size"
        override val maxVideoCacheTitle = "Max Video Cache Size"
        override val modifyButton = "Edit"
        override val clearCacheAction = "Clear"
        override val toastAllTempAndImageCleared = "All temporary files and image caches cleared"
        override val toastAudioCacheCleared = "Audio cache cleared"
        override val toastVideoCacheCleared = "Video cache cleared"
        override val toastImageCacheCleared = "Image cache cleared"
        override val toastLogFilesCleared = "Log files cleared"
        override val toastUpdateApkCleared = "Update packages cleared"
        override val toastOtherTempCleared = "Temporary files cleared"

        override fun pairedConnectedStatus(syncStatus: String) = "Connected · $syncStatus"
        override fun pairDialogTitle(deviceName: String) = "Pair $deviceName"
        override fun currentLimitSubtitle(sizeText: String) = "Limit: $sizeText"
        override fun totalUsedSubtitle(sizeText: String) = "Total used: $sizeText"
        override fun clearTargetAction(title: String) = "Clear $title"
    }

    override val accountAbout: SettingsAccountAboutStrings = object : SettingsAccountAboutStrings {
        override val enableKugouPlatformTitle = "Enable Kugou Music"
        override val enableKugouPlatformSubtitle = "Enable Kugou search and playback; disabling pauses requests without removing your account"
        override val kugouClientModeTitle = "Kugou Client Mode"
        override val kugouModeLiteSubtitle = "Concept Edition (LITE · appid 3116)"
        override val kugouModeStandardSubtitle = "Standard Edition (STANDARD · appid 1005)"
        override val kugouModePickerTitle = "Select Kugou Client Mode"
        override val kugouModeLiteOptionTitle = "Concept Edition (LITE)"
        override val kugouModeLiteOptionDesc = "appid 3116, recommended default for check-in and playback"
        override val kugouModeStandardOptionTitle = "Standard Edition (STANDARD)"
        override val kugouModeStandardOptionDesc = "appid 1005, standard Kugou client protocol"
        override val toastDailySignInAlready = "Already checked in today"
        override val toastAvatarUpdated = "Avatar updated"
        override val toastProfileSaved = "Profile saved"
        override val toastLoggedOutCurrent = "Signed out of current account"
        override val toastLoginSuccess = "Signed in"

        override val appDisplayTitle = "Melodia Player"
        override val betaSuffix = " (Beta)"
        override val checkUpdateTitle = "Check for Updates"
        override val checkUpdateSubtitle = "Open GitHub Releases when a new version is found"
        override val autoCheckUpdateTitle = "Auto-Check for Updates"
        override val autoCheckUpdateSubtitle = "Check once in the background when the app launches"
        override val prereleaseChannelTitle = "Receive Beta Updates"
        override val prereleaseChannelSubtitle = "Include beta/rc pre-release builds (may be unstable)"
        override val aboutIntro = "Melodia is a third-party music player built with Jetpack Compose, supporting NetEase Cloud Music and Kugou Music.\n\nReleased under an open-source license."
        override val projectUrlTitle = "Repository"
        override val qqGroupTitle = "QQ Group"
        override val qqGroupCopiedToast = "Group ID copied"
        override val openSourceLicenseTitle = "Open Source License (MIT LICENSE)"
        override val logLevelTitle = "Log Level"
        override val logLevelVerbose = "Verbose"
        override val logLevelStandard = "Standard"
        override val logLevelCompact = "Compact"
        override val logLevelErrorOnly = "Errors Only"
        override val exportShareLogTitle = "Export & Share Logs"
        override val exportShareLogSubtitle = "Share local runtime logs when troubleshooting issues"
        override val saveLogLocalTitle = "Save Logs Locally"
        override val saveLogLocalSubtitle = "Save directly via the system file picker"
        override val noDiagnosticLogsToast = "No diagnostic logs recorded yet"
        override val logSavedToast = "Logs saved"
        override val logSaveFailedToast = "Failed to save logs or file is empty"
        override val clearLogsTitle = "Clear Log Files"
        override val clearLogsSubtitle = "Delete local diagnostic logs; cleared logs cannot be exported"
        override val logClearedToast = "Logs cleared"
        override val logClearFailedToast = "Failed to clear logs"
        override val shareLogChooserTitle = "Export Logs"
        override val shareLogEmailSubject = "Melodia Diagnostic Logs"
        override val shareLogEmailBody = "Attached Melodia diagnostic logs."
        override val shareLogFailedToast = "Failed to share logs"

        override val updateBannerSubtitle = "Tap to view release notes"
        override val updateEmptyNotes = "No release notes provided"
        override val updateManualGithubToast = "Unable to open browser; please visit GitHub Releases manually"
        override val updateGoDownload = "Download"
        override val updateIgnoreVersion = "Ignore Version"
        override val updateLater = "Later"

        override val creditsIntro = "Built with inspiration and references from these open-source projects:"
        override val creditNeteaseCloudMusicApi = "NetEase Cloud Music API reference"
        override val creditApiEnhanced = "Enhanced endpoints and crypto reference"
        override val creditKuGouMusicApi = "Kugou API, signing, and crypto reference"
        override val creditQqMusicApi = "QQ Music API reference"
        override val creditMei = "QQ Music lyric parsing reference"
        override val creditAmllDb = "TTML word-by-word, duet, and backing lyric source"
        override val creditSPlayer = "Modern streaming player architecture inspiration"
        override val creditSpotify = "Mobile streaming UX and visual inspiration"
        override val creditNodeVibrant = "Color extraction algorithm reference"
        override val creditSuperLyric = "System live lyric protocol and AIDL spec"
        override val creditLyricInfo = "Bluetooth and system lyric metadata protocol"
        override val creditLyricon = "Lyricon broadcast protocol"
        override val creditComposeMultiplatform = "Shared UI and desktop application framework"
        override val creditMedia3 = "Android media playback engine"
        override val creditMpv = "Desktop audio playback engine (libmpv)"
        override val creditMediaKit = "Minimal audio-only libmpv builds"
        override val creditJna = "Desktop bindings for libmpv and Win32 APIs"
        override val creditLibusb = "USB exclusive audio output"
        override val creditTagLib = "Local audio metadata reader/writer"
        override val creditRetrofit = "HTTP API client definitions"
        override val creditOkHttp = "HTTP networking"
        override val creditKoin = "Dependency injection"
        override val creditCoil = "Image loading"
        override val creditHaze = "Blur and glassmorphism effects"

        override fun toastDailySignInSuccess(point: Int) = "Checked in! +$point pts"
        override fun toastSwitchedToAccount(name: String) = "Switched to $name"
        override fun toastLoggedOutAccount(name: String) = "Signed out of $name"
        override fun qqGroupSubtitle(groupId: String) = "$groupId · Tap to copy"
        override fun logLevelSubtitle(levelLabel: String) = "Current: $levelLabel (higher detail helps troubleshooting)"
        override fun updateFoundTitle(version: String, betaSuffix: String) = "Update Available: ${version}$betaSuffix"

        override fun creditDescription(projectName: String) = when (projectName) {
            "NeteaseCloudMusicApi" -> creditNeteaseCloudMusicApi
            "api-enhanced" -> creditApiEnhanced
            "KuGouMusicApi" -> creditKuGouMusicApi
            "qq-music-api" -> creditQqMusicApi
            "Mei" -> creditMei
            "AMLL 歌词库" -> creditAmllDb
            "SPlayer" -> creditSPlayer
            "Spotify" -> creditSpotify
            "node-vibrant" -> creditNodeVibrant
            "SuperLyric" -> creditSuperLyric
            "LyricInfo" -> creditLyricInfo
            "Lyricon" -> creditLyricon
            "Compose Multiplatform" -> creditComposeMultiplatform
            "Media3" -> creditMedia3
            "mpv" -> creditMpv
            "media-kit" -> creditMediaKit
            "JNA" -> creditJna
            "libusb" -> creditLibusb
            "TagLib" -> creditTagLib
            "Retrofit" -> creditRetrofit
            "OkHttp" -> creditOkHttp
            "Koin" -> creditKoin
            "Coil" -> creditCoil
            "Haze" -> creditHaze
            else -> projectName
        }
    }

    override val plugins: SettingsPluginStrings = object : SettingsPluginStrings {
        override val sectionTitle = "Plugins (Experimental)"
        override val sectionSubtitle = "Import plugin packages to extend layouts, pages, audio sources, and lyrics"
        override val emptyInstalled = "No plugins installed"
        override val pluginPagesGroup = "Plugin Pages"
        override val pluginCommandsGroup = "Plugin Commands"
        override val playerLayoutsGroup = "Player Layouts"
        override val catalogTitle = "Plugin Catalog"
        override val cannotImportTitle = "Cannot Import Plugin"
        override val importingButton = "Reading…"
        override val importPluginButton = "Import Plugin"

        override val rollbackTitle = "Roll Back Plugin"
        override val rollbackConfirm = "Roll Back"
        override val deletePluginTitle = "Delete Plugin"
        override val rollbackActionDesc = "Roll back to previous version"
        override val pluginSettingsDesc = "Plugin settings"
        override val exportPluginDesc = "Export plugin"
        override val deletePluginDesc = "Delete plugin"
        override val requiredPermissionsLabel = "Requested Permissions"
        override val noPermissions = "None"
        override val allowedDomainsLabel = "Allowed Domains"
        override val warningNoteLabel = "Notice"
        override val sandboxIsolationHint = "Scripts run in an isolated sandbox and can only access the permissions listed above"
        override val upgradeButton = "Upgrade"
        override val installAndEnableButton = "Install & Enable"

        override val catalogSearchPlaceholder = "Search plugins"
        override val catalogCustomSourceBanner = "Using a custom catalog; listed plugins are not verified"
        override val catalogUrlLabel = "Catalog URL"
        override val catalogLoading = "Loading catalog…"
        override val catalogEmpty = "No plugins in catalog"
        override val catalogNoMatches = "No matching plugins"
        override val collapseUrlButton = "Hide URL"
        override val refreshButton = "Refresh"
        override val pageAllowButton = "Allow"
        override val pageDenyButton = "Deny"

        override val catalogInvalidJson = "Invalid catalog JSON"
        override val catalogUnsupportedPlatform = "Unsupported on this platform"
        override val catalogPackageIdMismatch = "Package ID does not match catalog entry"
        override val catalogPackageVersionMismatch = "Package version does not match catalog entry"
        override val catalogPackageKindMismatch = "Package kind does not match catalog entry"
        override val catalogCustomNativeRiskWarning = "This native plugin comes from a custom catalog and cannot be verified. Install only if you trust the source"
        override val catalogNativeBadge = "Native"
        override val catalogActionUnavailable = "Unavailable"
        override val catalogActionInstalled = "Installed"
        override val catalogActionUpdate = "Update"
        override val catalogActionInstall = "Install"
        override val catalogEmptyResponse = "Empty response"
        override val catalogResponseTooLarge = "Response exceeds size limit"
        override val catalogDownloadExceedsDeclared = "Download exceeds declared catalog size"
        override val catalogInvalidUrl = "Invalid URL"
        override val catalogRedirectNonHttps = "Redirected to a non-HTTPS URL"
        override val catalogInvalidFormat = "Invalid catalog format"
        override val catalogNetworkError = "Network error"
        override val catalogUrlMustBeHttps = "Catalog URL must be a valid https:// address"
        override val catalogSizeMismatch = "Downloaded size does not match catalog"
        override val catalogChecksumFailed = "Checksum verification failed"

        override val ctrlOpenFileFailed = "Unable to open selected file"
        override val ctrlNoReadPermission = "No permission to read selected file"
        override val ctrlNativeNotEnabled = "This is a native plugin; enable \"Allow Native Plugins\" first"
        override val ctrlReadDownloadedFailed = "Unable to read downloaded plugin package"
        override val ctrlRollbackRestartSuffix = "; takes effect after restart"
        override val ctrlRollbackFailed = "Rollback failed"
        override val ctrlInstallFailed = "Failed to install plugin"
        override val ctrlWriteLocationFailed = "Unable to write to selected location"
        override val ctrlNoWritePermission = "No permission to write to selected location"
        override val ctrlExportFailed = "Export failed"
        override val ctrlRiskNative = "Native plugins run arbitrary code; declared permissions are advisory only. Install only trusted plugins"
        override val ctrlRiskNeteaseWrite = "This plugin can modify your NetEase account. Install only trusted plugins"

        override val featEvents = "Playback events"
        override val statusInvalidManifest = "Invalid manifest"
        override val statusMissingPermissions = "Unconfirmed permissions; re-import plugin to enable"
        override val statusDisabledDefault = "Disabled"
        override val statusRestartRequired = "Restart required"
        override val statusEnabled = "Enabled"
        override val statusRunning = "Running"
        override val statusStarting = "Starting"
        override val layoutAutoOption = "Auto (most recently enabled plugin)"
        override val layoutDisabledOption = "None"
        override val layoutBuiltinOption = "Built-in Layout"
        override val activeBuiltinLayout = "Using built-in layout"

        override fun playerLayoutRowTitle(areaLabel: String, optionLabel: String) = "$areaLabel: $optionLabel"

        override fun permissionLabel(permission: PluginPermission) = when (permission) {
            PluginPermission.NETWORK -> "Network access"
            PluginPermission.PLAYBACK_READ -> "Read currently playing track and progress"
            PluginPermission.PLAYBACK_CONTROL -> "Control playback: play, pause, skip, and queue"
            PluginPermission.STORAGE -> "Store plugin data"
            PluginPermission.AUDIO_SOURCE -> "Provide audio playback streams"
            PluginPermission.LYRICS_SOURCE -> "Provide lyrics"
            PluginPermission.UI_NOTIFY -> "Show in-app notifications"
            PluginPermission.UI_OPEN_URL -> "Open web links in browser (asks each time)"
            PluginPermission.LIBRARY_READ -> "Read your playlists and liked songs"
            PluginPermission.CONTENT_SOURCE -> "Provide tracks, playlists, and search results"
            PluginPermission.NETEASE_READ -> "Read NetEase content with your account"
            PluginPermission.NETEASE_WRITE -> "Modify your NetEase account (likes, playlists, follows)"
            PluginPermission.DOWNLOAD_SOURCE -> "Provide fallback download streams"
            PluginPermission.NATIVE -> "Run native code in the main process without sandboxing"
        }

        override fun playerLayoutAreaLabel(area: PlayerLayoutArea) = when (area) {
            PlayerLayoutArea.ANDROID_FULL_PLAYER -> "Android Full Player"
            PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE -> "Android Wide Player"
            PlayerLayoutArea.ANDROID_MINI_PLAYER -> "Android Mini Player"
            PlayerLayoutArea.DESKTOP_PLAYER_BAR -> "Desktop Player Bar"
            PlayerLayoutArea.DESKTOP_NOW_PLAYING -> "Desktop Now Playing Header"
            PlayerLayoutArea.ANDROID_LYRICS -> "Android Full-Screen Lyrics"
            PlayerLayoutArea.DESKTOP_LYRICS_VIEW -> "Desktop Lyrics View"
        }

        override fun rollbackMessage(name: String, previousVersion: String) =
            "Roll back \"$name\" to v$previousVersion? The current version will be replaced while plugin data is kept."
        override fun deletePluginMessage(name: String) = "Delete \"$name\"? Stored plugin data will also be removed."
        override fun updateAvailableRowSubtitle(version: String) = "Update v$version available in Plugin Catalog"
        override fun versionUpgradeLabel(from: String, to: String) = "Version $from → $to"
        override fun versionLabel(version: String) = "Version $version"
        override fun providesLabel(features: String) = "Provides: $features"
        override fun addedPermissionItem(label: String) = "· $label (New)"
        override fun moreItemsSummary(count: Int) = "+$count more"
        override fun pageInvalidDescription(reason: String) = "Invalid page layout: $reason"
        override fun pluginSettingsTitle(name: String) = "$name Settings"
        override fun catalogPermissionCount(count: Int) = if (count == 1) "1 permission" else "$count permissions"
        override fun catalogServerStatus(code: Int) = "Server returned $code"
        override fun catalogReadFailed(reason: String) = "Failed to load catalog: $reason"
        override fun catalogDownloadFailed(reason: String) = "Download failed: $reason"
        override fun ctrlRolledBack(version: String, restartSuffix: String) = "Rolled back to v${version}$restartSuffix"
        override fun ctrlUpgraded(name: String, restartSuffix: String) = "Upgraded \"$name\"$restartSuffix"
        override fun ctrlInstalled(name: String, restartSuffix: String) = "Installed and enabled \"$name\"$restartSuffix"
        override fun ctrlExported(name: String) = "Exported \"$name\""
        override fun featPlayerLayouts(count: Int) = "$count player layout(s)"
        override fun featPages(count: Int) = "$count page(s)"
        override fun featAudioSources(count: Int) = "$count audio source(s)"
        override fun featLyricsSources(count: Int) = "$count lyric source(s)"
        override fun featCommands(count: Int) = "$count command(s)"
        override fun featSettings(count: Int) = "$count setting(s)"
        override fun featContentSources(count: Int) = "$count content source(s)"
        override fun featDownloadSources(count: Int) = "$count download source(s)"
        override fun featBackdrops(count: Int) = "$count dynamic backdrop(s)"
        override fun statusLoadFailed(reason: String) = "Failed to load: $reason"
        override fun statusRunningError(error: String) = "Running; last error: $error"
        override fun activePluginLayout(pluginName: String) = "Active: \"$pluginName\""
    }
}
