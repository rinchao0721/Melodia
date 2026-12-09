package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.ArtistStrings
import com.lin0721.linmusic.core.i18n.strings.AuthUiStrings
import com.lin0721.linmusic.core.i18n.strings.CloudStrings
import com.lin0721.linmusic.core.i18n.strings.CommonStrings
import com.lin0721.linmusic.core.i18n.strings.ConnectivityStrings
import com.lin0721.linmusic.core.i18n.strings.CoreUiStrings
import com.lin0721.linmusic.core.i18n.strings.DesktopStrings
import com.lin0721.linmusic.core.i18n.strings.DownloadStrings
import com.lin0721.linmusic.core.i18n.strings.ErrorStrings
import com.lin0721.linmusic.core.i18n.strings.ExploreStrings
import com.lin0721.linmusic.core.i18n.strings.HomeStrings
import com.lin0721.linmusic.core.i18n.strings.LibraryStrings
import com.lin0721.linmusic.core.i18n.strings.LocalMusicStrings
import com.lin0721.linmusic.core.i18n.strings.NavStrings
import com.lin0721.linmusic.core.i18n.strings.PlayerStrings
import com.lin0721.linmusic.core.i18n.strings.PlaylistStrings
import com.lin0721.linmusic.core.i18n.strings.PodcastStrings
import com.lin0721.linmusic.core.i18n.strings.RecognitionStrings
import com.lin0721.linmusic.core.i18n.strings.SearchStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsDetailStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsSearchEntryText
import com.lin0721.linmusic.core.i18n.strings.SettingsStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsSubMenuText
import com.lin0721.linmusic.core.i18n.strings.SocialStrings
import com.lin0721.linmusic.core.i18n.strings.SourceStrings
import com.lin0721.linmusic.core.i18n.strings.SystemStrings

object EnStrings : MelodiaStrings {

    override val settingsDetail: SettingsDetailStrings = EnSettingsDetailStrings
    override val home: HomeStrings = EnHomeStrings
    override val library: LibraryStrings = EnLibraryStrings
    override val search: SearchStrings = EnSearchStrings
    override val playlist: PlaylistStrings = EnPlaylistStrings
    override val artist: ArtistStrings = EnArtistStrings
    override val podcast: PodcastStrings = EnPodcastStrings
    override val explore: ExploreStrings = EnExploreStrings
    override val player: PlayerStrings = EnPlayerStrings
    override val social: SocialStrings = EnSocialStrings
    override val localMusic: LocalMusicStrings = EnLocalMusicStrings
    override val download: DownloadStrings = EnDownloadStrings
    override val cloud: CloudStrings = EnCloudStrings
    override val recognition: RecognitionStrings = EnRecognitionStrings
    override val source: SourceStrings = EnSourceStrings
    override val connectivity: ConnectivityStrings = EnConnectivityStrings
    override val auth: AuthUiStrings = EnAuthUiStrings
    override val coreUi: CoreUiStrings = EnCoreUiStrings
    override val desktop: DesktopStrings = EnDesktopStrings

    override val common: CommonStrings = object : CommonStrings {
        override val appName = "Melodia"
        override val confirm = "Confirm"
        override val cancel = "Cancel"
        override val back = "Back"
        override val close = "Close"
        override val retry = "Retry"
        override val delete = "Delete"
        override val save = "Save"
        override val resetToDefault = "Reset to Default"
        override val gotIt = "Got It"
        override val expand = "Expand"
        override val collapse = "Collapse"
        override val download = "Download"
        override val downloading = "Downloading…"
        override val open = "Open"
        override val search = "Search"
        override val loading = "Loading…"
        override val unknownTitle = "Unknown Title"
        override val unknownArtist = "Unknown Artist"
        override val unknownSong = "Unknown Song"
        override val unknownAlbum = "Unknown Album"
        override val unknownPlaylist = "Unknown Playlist"
        override val noData = "No data"

        override val cannotOpenBrowser = "Unable to open browser"
        override val unsupportedOrExpiredLink = "Unsupported or expired link"
        override val songUnavailable = "Unable to play this song; it may be unavailable"
        override val linkSourceLabel = "Link"
        override val linkFallbackKugouTrack = "Kugou Song"
        override val linkFallbackQqTrack = "QQ Music Song"
        override val linkFallbackNeteaseTrack = "NetEase Song"
        override val overlayPermissionRequiredForDesktopLyric = "Please grant overlay permission to display desktop lyrics"

        override val clipboardResolvingSubtitle = "Resolving…"
        override val clipboardTapToPlay = "Tap to play next"
        override val clipboardTapToOpen = "Tap to open"
        override val clipboardPlayNext = "Play next"
        override val clipboardPlayNow = "Play"
        override val linkTypeSong = "Song"
        override val linkTypeAlbum = "Album"
        override val linkTypePlaylist = "Playlist"
        override val linkTypeArtist = "Artist"

        override val ffmpegDialogTitle = "Decoder Required"
        override val ffmpegConnecting = "Connecting to download server…"

        override val accountExpiredRelogin = "Session expired. Please sign in again"
        override val kugouExpiredRelogin = "Kugou session expired. Please sign in again"
        override val switchedToNeteaseGuest = "Switched to NetEase Guest"
        override val enteredLocalMode = "Switched to Local Mode"
        override val switchAccountMessage = "Switching will clear your current playback queue."
        override val switchAction = "Switch"
        override val addAccount = "Add Account"
        override val neteaseGuest = "NetEase · Guest"
        override val localAccount = "Local Account"
        override val localMode = "Local Mode"
        override val localMusicSubtitle = "On-device music"
        override val logoutShort = "Sign Out"
        override val currentAccountDesc = "Current account"
        override val onboardingLoginFailed = "Sign in failed. Invalid session or network error."

        override val platformNetease = "NetEase"
        override val platformKugou = "Kugou"
        override val platformNeteaseFull = "NetEase Cloud Music"
        override val platformKugouFull = "Kugou Music"

        override val skinCannotOpenFile = "Unable to open the selected file"
        override val skinNoReadPermission = "No permission to read the selected file"
        override val skinInstallFailed = "Failed to install skin"
        override val skinCannotWriteFile = "Unable to write to the selected location"
        override val skinNoWritePermission = "No permission to write to the selected location"
        override val skinExported = "Current theme exported"
        override val skinExportFailed = "Export failed"
        override val skinDefaultExportName = "My Theme"

        override val fontFallbackSystemUnavailable = "System font is unavailable or uninstalled"
        override val fontFallbackMissingOrDeleted = "Font does not exist or was deleted"
        override val fontFallbackLoadFailed = "Font file missing or failed to load"

        override fun linkSongCount(count: Int) = if (count == 1) "1 song" else "$count songs"
        override fun linkArtistSongCount(count: Int) = if (count == 1) "1 track" else "$count tracks"
        override fun linkArtistAlbumCount(count: Int) = if (count == 1) "1 album" else "$count albums"

        override fun fontFallbackToast(roleLabel: String, fontName: String, reason: String) =
            "$roleLabel font \"$fontName\" fell back ($reason)"

        override fun clipboardLoadingTitle(typeLabel: String) = "Loading $typeLabel info…"

        override fun ffmpegDialogMessage(codecLabel: String, sizeText: String?): String {
            val sizeSuffix = sizeText?.let { " (~$it)" }.orEmpty()
            return "This song uses $codecLabel encoding. Download the ffmpeg decoder$sizeSuffix to play."
        }

        override fun ffmpegDownloadingProgress(percent: Int, downloaded: String, total: String) =
            "Downloading… $percent% ($downloaded / $total)"

        override fun accountExpiredSwitched(nickname: String) =
            "Session expired. Switched to $nickname"

        override fun kugouExpiredSwitched(name: String) =
            "Kugou session expired. Switched to $name"

        override fun kugouLoggedInToast(name: String) = "Signed in to Kugou: $name"

        override fun platformUserFallback(platformLabel: String, uid: String) =
            "$platformLabel User $uid"

        override fun switchedToAccount(name: String) = "Switched to $name"

        override fun switchAccountTitle(targetName: String) = "Switch to $targetName"

        override fun loginPlatform(platformName: String) = "Sign in to $platformName"

        override fun onboardingAccountLimitReached(maxAccounts: Int) =
            "You can sign in to at most $maxAccounts accounts"

        override fun batchDownloadResult(
            enqueuedCount: Int,
            skippedCount: Int,
            queuedCount: Int,
            isPodcast: Boolean
        ): String {
            fun nounFor(count: Int) = when {
                isPodcast && count == 1 -> "episode"
                isPodcast -> "episodes"
                count == 1 -> "song"
                else -> "songs"
            }
            val pluralNoun = if (isPodcast) "episodes" else "songs"
            val notes = buildList {
                if (skippedCount > 0) add("$skippedCount already downloaded")
                if (queuedCount > 0) add("$queuedCount already queued")
            }.joinToString(", ")
            return when {
                enqueuedCount == 0 && notes.isNotEmpty() -> "No $pluralNoun to download: $notes"
                notes.isNotEmpty() -> "Queued $enqueuedCount ${nounFor(enqueuedCount)} for download ($notes)"
                else -> "Queued $enqueuedCount ${nounFor(enqueuedCount)} for download"
            }
        }
    }

    override val error: ErrorStrings = object : ErrorStrings {
        override val network = "Network connection failed. Check your connection and try again."
        override val riskControl = "Network is busy. Please try again later."
        override val unauthorized = "Please sign in first."
        override val parse = "Failed to parse data."
        override val bizDefault = "Operation failed. Please try again."
    }

    override val nav: NavStrings = object : NavStrings {
        override val tabHome = "Home"
        override val tabSearch = "Search"
        override val tabLibrary = "Library"
        override val tabLocalMusic = "Local"
        override val tabDownloads = "Downloads"
        override val tabCloud = "Cloud"
        override val tabProfile = "Profile"

        override val localTabLibrary = "Library"
        override val localTabPlaylists = "Playlists"
        override val localTabDownloads = "Downloads"
        override val localTabMe = "Me"

        override val miniPreviousDesc = "Previous"
        override val miniPlayPauseDesc = "Play/Pause"
        override val miniNextDesc = "Next"
        override val miniDeviceDesc = "Device"
        override val miniSubscribeRadioDesc = "Subscribe"

        override val sidebarRecentPlay = "Recently Played"
        override val sidebarListenData = "Listening Stats"
        override val sidebarCloud = "Cloud Drive"
        override val sidebarDownloads = "Downloads"
        override val sidebarSettings = "Settings & Privacy"

        override val sidebarNotLoggedIn = "Not Signed In"
        override val sidebarTapToSwitchAccount = "Tap to switch account"
        override val sidebarViewProfile = "View profile"
        override val sidebarTapToLogin = "Tap to sign in"
        override val sidebarExpandAccountsDesc = "Expand account list"
        override val sidebarCollapseAccountsDesc = "Collapse account list"

        override val sidebarMessages = "Messages"
        override val sidebarLoginForMessages = "Sign in to view messages"
        override val sidebarMessagesLoadFailed = "Failed to load messages. Try again later."
        override val sidebarNoMessages = "No messages"

        override val onboardingWelcome = "Welcome to\nMelodia"
        override val onboardingOnline = "Online"
        override val onboardingLocal = "Local"
        override val onboardingLoginNetease = "Sign in with NetEase"
        override val onboardingLoginKugou = "Sign in with Kugou"
        override val onboardingBack = "Back"

        override fun playingOnDevice(deviceName: String) = "Playing on $deviceName"
    }

    override val settings: SettingsStrings = object : SettingsStrings {
        override val settingsTitle = "Settings"
        override val searchPlaceholder = "Search settings"
        override val searchNoResult = "No matching settings found"
        override val generalSettingsGroup = "General"
        override val logoutCurrentAccount = "Sign Out"
        override val listSeparator = ", "

        override val subMenuAccount = SettingsSubMenuText("Accounts", listOf("Accounts", "Kugou Platform"))
        override val subMenuLocalScan = SettingsSubMenuText("Local Scan", listOf("Filters", "Scan Folders", "Authorized Folders"))
        override val subMenuPlayback = SettingsSubMenuText("Playback", listOf("Playback Options"))
        override val subMenuQualitySources = SettingsSubMenuText(
            "Audio Quality & Sources",
            listOf("Default Quality", "Player Display", "Source Matching", "Community Plugins", "Remote UNM Server")
        )
        override val subMenuDownloadStorage = SettingsSubMenuText("Downloads & Storage", listOf("Downloads", "Storage"))
        override val subMenuNetwork = SettingsSubMenuText("Network", listOf("Connection", "Network Access", "LAN Link"))
        override val subMenuLyrics = SettingsSubMenuText("Lyrics", listOf("Full-Screen Lyrics", "Floating Lyrics", "External & System Lyrics", "Lyric Filters"))
        override val subMenuAppearance = SettingsSubMenuText("Appearance", listOf("Display", "Bottom Bar", "Player Layout", "Declutter"))
        override val subMenuSystem = SettingsSubMenuText("System & Integration", listOf("Lock Screen & Desktop", "Devices & Integration", "Immersive", "Plugins"))
        override val subMenuAbout = SettingsSubMenuText("About", listOf("Updates", "About & Licenses", "Diagnostics & Logs", "Acknowledgements"))

        override val languageTitle = "Language"
        override val languagePickerTitle = "Select Language"
        override val languageSystem = "Follow System"
        // 语言选项名在任何界面语言下均保持母语显示
        override val languageZhCn = "简体中文"
        override val languageEn = "English"

        override val themeTitle = "Theme (Experimental)"
        override val themeSubtitle = "Switch color mode and accent immediately"
        override val themeModeDark = "Dark"
        override val themeModeLight = "Light"
        override val themeModeSystem = "Follow System"
        override val accentLabel = "Accent"
        override val darkAccentLabel = "Dark Accent"
        override val lightAccentLabel = "Light Accent"
        override val accentCustom = "Custom"
        override val accentDynamic = "Dynamic Color"
        override val dynamicSelectedDesc = "Dynamic color, selected"
        override val addCustomAccentDesc = "Add custom accent"
        override val editCustomAccentDesc = "Edit custom accent"
        override val customDarkAccentTitle = "Custom Dark Accent"
        override val customLightAccentTitle = "Custom Light Accent"
        override val colorHue = "Hue"
        override val colorSaturation = "Saturation"
        override val colorBrightness = "Brightness"
        override val invalidHexHint = "Enter a valid color in #RRGGBB format"
        override val lowContrastHint = "Low contrast with background; buttons and icons may be hard to read"
        override val accentNeteaseRed = "NetEase Red"
        override val accentCoral = "Coral"
        override val accentAmber = "Amber"
        override val accentGreen = "Emerald"
        override val accentSky = "Sky Blue"
        override val accentViolet = "Violet"
        override val accentOrange = "Orange"
        override val accentLightGreen = "Green"
        override val accentBlue = "Blue"
        override val accentLightViolet = "Purple"
        override val accentRose = "Rose"

        override val skinTitle = "Skins (Experimental)"
        override val skinSubtitle = "Import skin packages for custom colors, backdrops, and styles"
        override val skinDefaultName = "Default"
        override val skinDefaultSubtitle = "Built-in"
        override val skinPresetSubtitle = "Preset"
        override val skinUnknownAuthor = "Unknown"
        override val skinImporting = "Importing…"
        override val skinImport = "Import Skin"
        override val skinExportCurrent = "Export Theme"
        override val skinImportFailedTitle = "Unable to Import Skin"
        override val skinDeleteTitle = "Delete Skin"
        override val skinDeleteActiveHint = ". The default theme will be restored"
        override val skinDeleteDesc = "Delete skin"
        override val skinLockAccentHint = "This skin defines an accent color; pick a custom color to override"
        override val skinSupportsBothModes = "Supports dark & light modes"
        override val skinDarkOnly = "Dark mode only"
        override val skinLightOnly = "Light mode only"
        override val skinIncludesBackdrop = "Includes backdrop image"
        override val skinIncludesLayouts = "Includes player layouts (coming soon)"
        override val skinContrastFixedTitle = "Contrast Adjusted"
        override val skinWarningsTitle = "Notices"
        override val skinConflictMessage = "A skin with the same ID is already installed. Replace it or save as a new skin."
        override val skinSaveAsNew = "Save as New"
        override val skinReplaceAndApply = "Replace & Apply"
        override val skinImportAndApply = "Import & Apply"
        override val skinCoverHeader = "Header"
        override val skinCoverCards = "Cover cards"
        override val skinCoverPlayer = "Player"

        override val fontTitle = "Fonts"
        override val fontManage = "Manage"
        override val fontPerRole = "Customize by Role"
        override val fontManageTitle = "Font Manager"
        override val fontImport = "Import Fonts"
        override val fontEmpty = "No imported fonts yet. Select .ttf / .otf files to group by family."
        override val fontHasChinese = "CJK"
        override val fontPreviewSample = "Aa Melodia 0123"
        override val fontImportPartialFailedTitle = "Some Fonts Failed to Import"
        override val fontFollowSkin = "Follow Skin"
        override val fontFollowGlobal = "Follow Global"
        override val fontFigtree = "Figtree"
        override val fontSystemDefault = "System Default"
        override val fontMonospace = "Monospace"
        override val fontFallbackDefault = "Default"
        override val fontRoleGlobal = "Global"
        override val fontRoleTitle = "Title"
        override val fontRoleLyrics = "Lyrics"
        override val fontRoleNumbers = "Numbers"
        override val fontImportCreateTempDirFailed = "Failed to create temporary folder"
        override val fontImportCannotReadFile = "Unable to read file"
        override val fontImportEmptyFile = "File is empty"
        override val fontImportNoPermission = "No read permission"

        override val uiScaleTitle = "UI Scale"
        override val uiScaleSubtitle = "Scale the interface globally. Applies on release and reloads the UI."
        override val uiAnimationsTitle = "UI Animations"
        override val uiAnimationsSubtitle = "Disable page and panel transitions; lyric scrolling stays smooth"
        override val predictiveBackTitle = "Predictive Back (Experimental)"
        override val predictiveBackSubtitle = "Preview the previous screen while swiping back"
        override val playlistTrackIndexTitle = "Show Track Numbers"
        override val playlistTrackIndexSubtitle = "Display track numbers in playlists and recommendations"
        override val alwaysShowLikedBadgeTitle = "Always Show Liked Badge"
        override val alwaysShowLikedBadgeSubtitle = "Hide the like button in song lists; player and mini-player stay unchanged"

        override val bottomBarCustomizationTitle = "Customize Bottom Bar"
        override val bottomBarGradientTitle = "Gradient Bottom Bar"
        override val bottomBarGradientSubtitle = "Fade the bottom bar into the theme background (phone layout only)"
        override val startInLibraryTitle = "Open Library on Launch"
        override val startInLibrarySubtitle = "Start directly on the Library tab on cold launch"
        override val bottomBarSheetTitle = "Customize Bottom Bar"
        override val bottomBarIconOnlyTitle = "Icons Only"
        override val bottomBarIconOnlySubtitle = "Hide text labels on bottom navigation items"
        override val bottomBarDragHint = "Long press and drag to reorder. Choose 2 to 5 items."

        override val playerModeAuto = "Auto"
        override val playerModeFullscreen = "Full Screen"
        override val playerModeSide = "Side Panel"
        override val playerModeAutoSubtitle = "Auto: Full screen in portrait, side panel in landscape"
        override val playerModeFullscreenSubtitle = "Full Screen: Tap to expand, Back to collapse"
        override val playerModePickerTitle = "Player Page Mode"
        override val sidePositionRight = "Right"
        override val sidePositionLeft = "Left"
        override val sidePositionPickerTitle = "Side Panel Position"
        override val sidePlayerPinnedTitle = "Pin Side Player"
        override val sidePlayerPinnedSubtitle = "When off, pressing Back collapses the side player"

        override val homeRecentPlayTitle = "Home Recently Played"
        override val homeRecentPlaySubtitle = "Show recently played playlists and albums at the top of Home"
        override val homeForYouTitle = "Home For You"
        override val homeForYouSubtitle = "Shortcuts for Top Charts, Personal FM, Private Radar, and Roam"
        override val homeSearchButtonTitle = "Home Search Button"
        override val homeSearchButtonSubtitle = "Show a quick search button in the top-right corner of Home"
        override val sidebarMessageTitle = "Sidebar Messages"
        override val sidebarMessageSubtitle = "Show the Messages entry and recent chats in the sidebar"
        override val searchDefaultKeywordTitle = "Search Bar Suggestions"
        override val searchDefaultKeywordSubtitle = "Show NetEase recommended keywords when empty; otherwise show a fixed hint"
        override val hotSearchTitle = "Trending Searches"
        override val hotSearchSubtitle = "Show NetEase trending searches on the Search page"
        override val playlistTagsTitle = "Playlist Categories"
        override val playlistTagsSubtitle = "Show curated playlist categories on the Search page"
        override val searchSuggestionTitle = "Search Autocomplete"
        override val searchSuggestionSubtitle = "Show query suggestions and matching artists/albums while typing"

        override val systemLockscreenTitle = "Lock Screen Controls"
        override val systemLockscreenSubtitle = "Show playback controls and lyrics on the lock screen"
        override val systemCarModeTitle = "Car Mode Auto-Play"
        override val systemCarModeSubtitle = "Automatically resume playback when connected to car Bluetooth"
        override val systemClipboardLinkTitle = "Detect Clipboard Links"
        override val systemClipboardLinkSubtitle = "Detect NetEase song, playlist, album, or artist links from the clipboard on resume"
        override val systemImmersiveTitle = "Immersive Mode"
        override val systemImmersiveSubtitle = "Hide system status and navigation bars; swipe from edges to reveal"
        override val systemEdgeToEdgeCardsTitle = "Extend Cards to Gesture Bar"
        override val systemEdgeToEdgeCardsSubtitle = "Extend cards behind the bottom gesture bar when the player panel is expanded"

        override val searchEntries: List<SettingsSearchEntryText> = listOf(
            SettingsSearchEntryText("account_accounts", "ACCOUNT", 0, "Accounts", "netease kugou account switch add sign out guest"),
            SettingsSearchEntryText("account_kugou_enabled", "ACCOUNT", 1, "Enable Kugou Music", "kugou platform toggle"),
            SettingsSearchEntryText("account_kugou_mode", "ACCOUNT", 1, "Kugou Client Mode", "lite standard appid"),

            SettingsSearchEntryText("local_scan_duration", "LOCAL_SCAN", 0, "Ignore Short Audio", "local filter ringtone voice memo duration"),
            SettingsSearchEntryText("local_scan_folders", "LOCAL_SCAN", 1, "Scan Folders", "local directory exclude scan"),
            SettingsSearchEntryText("local_scan_saf", "LOCAL_SCAN", 2, "Authorized Folders", "local add folder remove import lrc lyrics"),

            SettingsSearchEntryText("playback_auto_play_next", "PLAYBACK", 0, "Auto-Play Recommended Tracks", "similar continuous playback"),
            SettingsSearchEntryText("playback_with_others", "PLAYBACK", 0, "Play Simultaneously with Other Apps", "audio focus duck mix"),
            SettingsSearchEntryText("playback_offload", "PLAYBACK", 0, "Hardware Audio Offload", "offload battery background"),
            SettingsSearchEntryText("playback_exclusive_usb", "PLAYBACK", 0, "USB Exclusive Output", "usb dac exclusive external audio"),
            SettingsSearchEntryText("playback_resume_interrupt", "PLAYBACK", 0, "Resume After External Audio", "interruption pause resume"),
            SettingsSearchEntryText("playback_loudness", "PLAYBACK", 0, "Loudness Normalization", "volume balance replaygain"),
            SettingsSearchEntryText("playback_crossfade", "PLAYBACK", 0, "Crossfade", "crossfade transition smart silence"),
            SettingsSearchEntryText("playback_notification_buttons", "PLAYBACK", 0, "Notification Controls", "media notification custom order like dislike play mode lyrics sleep timer close seek"),
            SettingsSearchEntryText("playback_ffmpeg", "PLAYBACK", 0, "ffmpeg Decoder", "alac flac ac3 dts codec component"),

            SettingsSearchEntryText("quality_wifi", "QUALITY_SOURCES", 0, "Wi-Fi Streaming Quality", "wifi bitrate lossless"),
            SettingsSearchEntryText("quality_mobile", "QUALITY_SOURCES", 0, "Cellular Streaming Quality", "mobile data cellular bitrate"),
            SettingsSearchEntryText("quality_download", "QUALITY_SOURCES", 0, "Default Download Quality", "download quality podcast lossless"),
            SettingsSearchEntryText("quality_download_fallback", "QUALITY_SOURCES", 0, "Fallback to Highest Available Quality", "download quality lossless downgrade fallback"),
            SettingsSearchEntryText("quality_show_actual", "QUALITY_SOURCES", 1, "Show Actual Quality", "player fullscreen"),
            SettingsSearchEntryText("quality_show_max", "QUALITY_SOURCES", 1, "Show Max Track Quality", "badge list lossless hi-res master"),
            SettingsSearchEntryText("source_search_aggregation", "QUALITY_SOURCES", 2, "Multi-Platform Search", "kugou kuwo qq music"),
            SettingsSearchEntryText("source_fallback", "QUALITY_SOURCES", 2, "Auto Source Fallback", "unavailable vip match unlock"),
            SettingsSearchEntryText("source_community_priority", "QUALITY_SOURCES", 2, "Prefer Community Sources", "lx unm priority"),
            SettingsSearchEntryText("source_plugin_before_official", "QUALITY_SOURCES", 2, "Prefer Plugins Over Official", "priority official"),
            SettingsSearchEntryText("source_community_plugins", "QUALITY_SOURCES", 3, "Community Source Plugins", "lx script import"),
            SettingsSearchEntryText("source_remote_unm", "QUALITY_SOURCES", 4, "Remote UNM Server", "unblockneteasemusic server base url auto"),

            SettingsSearchEntryText("download_stream_cache", "DOWNLOAD_STORAGE", 0, "Cache While Streaming", "cache stream save"),
            SettingsSearchEntryText("download_folder", "DOWNLOAD_STORAGE", 0, "Download Folder", "save location directory reset"),
            SettingsSearchEntryText("download_scan_existing", "DOWNLOAD_STORAGE", 0, "Detect Downloaded Tracks", "scan local reinstall duplicate"),
            SettingsSearchEntryText("download_fuzzy_legacy_id", "DOWNLOAD_STORAGE", 0, "Fuzzy Legacy ID Matching", "detect downloaded legacy song id tag"),
            SettingsSearchEntryText("download_embed_lyrics", "DOWNLOAD_STORAGE", 0, "Embed Lyrics", "lyrics write audio file"),
            SettingsSearchEntryText("download_ask_quality", "DOWNLOAD_STORAGE", 0, "Ask Quality Before Download", "download quality prompt dialog"),
            SettingsSearchEntryText("storage_clear_cache", "DOWNLOAD_STORAGE", 1, "Clear Cache", "storage space audio image log temp installer max cache"),

            SettingsSearchEntryText("network_wifi_only", "NETWORK", 0, "Stream on Wi-Fi Only", "cellular mobile data"),
            SettingsSearchEntryText("network_mobile_alert", "NETWORK", 0, "Cellular Playback Warning", "mobile data alert"),
            SettingsSearchEntryText("network_real_ip", "NETWORK", 1, "Use Mainland China IP", "overseas ip region"),
            SettingsSearchEntryText("network_lan_link", "NETWORK", 2, "LAN Link", "lan sync pair desktop pc playlist"),
            SettingsSearchEntryText("network_lan_keepalive", "NETWORK", 2, "Keep Alive in Background", "lan link notification background desktop"),
            SettingsSearchEntryText("network_lan_mode", "NETWORK", 2, "Linked Playback Mode", "single device independent lan link sync"),

            SettingsSearchEntryText("lyrics_font_size", "LYRICS", 0, "Lyric Font Size", "fullscreen lyrics font"),
            SettingsSearchEntryText("lyrics_alignment", "LYRICS", 0, "Lyric Alignment", "center left align"),
            SettingsSearchEntryText("lyrics_karaoke_effect", "LYRICS", 0, "Word-by-Word Glow", "karaoke gradient animation"),
            SettingsSearchEntryText("lyrics_keep_screen_on", "LYRICS", 0, "Keep Screen On in Lyrics", "screen wake lock"),
            SettingsSearchEntryText("lyrics_desktop", "LYRICS", 1, "Floating Desktop Lyrics", "overlay lock shadow bold"),
            SettingsSearchEntryText("lyrics_super_lyric", "LYRICS", 2, "SuperLyric Live Lyrics", "status bar binder"),
            SettingsSearchEntryText("lyrics_lyric_info", "LYRICS", 2, "LyricInfo System Lyrics", "lockscreen metadata"),
            SettingsSearchEntryText("lyrics_bluetooth", "LYRICS", 2, "Car Bluetooth Lyrics", "avrcp bluetooth"),
            SettingsSearchEntryText("lyrics_lyricon", "LYRICS", 2, "Lyricon Cast", "lyricon"),
            SettingsSearchEntryText("lyrics_fluid_cloud", "LYRICS", 2, "Status Bar Lyric Capsule", "fluid cloud now bar live update"),
            SettingsSearchEntryText("lyrics_flyme_status_bar", "LYRICS", 2, "Flyme Status Bar Lyrics", "flyme meizu status bar"),
            SettingsSearchEntryText("lyrics_filter_enabled", "LYRICS", 3, "Enable Lyric Filters", "hide credits copyright regex keyword"),
            SettingsSearchEntryText("lyrics_filter_rules", "LYRICS", 3, "Edit Filter Rules", "import export reset"),
            SettingsSearchEntryText("lyrics_filter_amll", "LYRICS", 3, "Filter AMLL Lyrics", "ttml"),
            SettingsSearchEntryText("lyrics_filter_local", "LYRICS", 3, "Filter Local Lyrics", "local"),

            SettingsSearchEntryText("appearance_language", "APPEARANCE", 0, "Language", "language locale english chinese follow system"),
            SettingsSearchEntryText("appearance_theme", "APPEARANCE", 0, "Theme & Color Mode", "dark light system accent dynamic monet"),
            SettingsSearchEntryText("appearance_skin", "APPEARANCE", 0, "Skins", "theme package skin"),
            SettingsSearchEntryText("appearance_font", "APPEARANCE", 0, "Fonts", "font import global title lyrics numbers"),
            SettingsSearchEntryText("appearance_ui_scale", "APPEARANCE", 0, "UI Scale", "display size zoom"),
            SettingsSearchEntryText("appearance_ui_animations", "APPEARANCE", 0, "UI Animations", "motion transition"),
            SettingsSearchEntryText("appearance_predictive_back", "APPEARANCE", 0, "Predictive Back (Experimental)", "back gesture preview animation"),
            SettingsSearchEntryText("appearance_track_index", "APPEARANCE", 0, "Show Track Numbers", "index number list"),
            SettingsSearchEntryText("appearance_liked_badge", "APPEARANCE", 0, "Always Show Liked Badge", "heart favorite song list"),
            SettingsSearchEntryText("appearance_bottom_bar", "APPEARANCE", 1, "Customize Bottom Bar", "navigation bar tabs icons"),
            SettingsSearchEntryText("appearance_start_in_library", "APPEARANCE", 1, "Open Library on Launch", "cold start home"),
            SettingsSearchEntryText("appearance_player_mode", "APPEARANCE", 2, "Player Page Mode", "fullscreen side panel tablet landscape"),
            SettingsSearchEntryText("appearance_side_position", "APPEARANCE", 2, "Side Panel Position", "left right"),
            SettingsSearchEntryText("appearance_side_pinned", "APPEARANCE", 2, "Pin Side Player", "back button"),
            SettingsSearchEntryText("appearance_home_recent_play", "APPEARANCE", 3, "Home Recently Played", "home declutter hide"),
            SettingsSearchEntryText("appearance_home_for_you", "APPEARANCE", 3, "Home For You", "home declutter charts personal fm radar roam"),
            SettingsSearchEntryText("appearance_home_search_btn", "APPEARANCE", 3, "Home Search Button", "home top bar search declutter"),
            SettingsSearchEntryText("appearance_search_default_kw", "APPEARANCE", 3, "Search Bar Suggestions", "search recommended keyword placeholder"),
            SettingsSearchEntryText("appearance_hot_search", "APPEARANCE", 3, "Trending Searches", "search hot ranking declutter"),
            SettingsSearchEntryText("appearance_playlist_tags", "APPEARANCE", 3, "Playlist Categories", "search playlist tags declutter"),
            SettingsSearchEntryText("appearance_search_suggestion", "APPEARANCE", 3, "Search Autocomplete", "search suggestions autocomplete declutter"),

            SettingsSearchEntryText("system_lockscreen", "SYSTEM", 0, "Lock Screen Controls", "lockscreen controls"),
            SettingsSearchEntryText("system_car_mode", "SYSTEM", 1, "Car Mode Auto-Play", "bluetooth car auto play"),
            SettingsSearchEntryText("system_clipboard_link", "SYSTEM", 1, "Detect Clipboard Links", "clipboard link url netease song playlist album artist"),
            SettingsSearchEntryText("system_immersive", "SYSTEM", 2, "Immersive Mode", "status bar navigation bar fullscreen tablet"),
            SettingsSearchEntryText("system_edge_to_edge_cards", "SYSTEM", 2, "Extend Cards to Gesture Bar", "gesture bar navigation bar bottom edge to edge tablet"),
            SettingsSearchEntryText("system_plugins", "SYSTEM", 3, "Plugins", "extensions commands plugin directory"),

            SettingsSearchEntryText("about_check_update", "ABOUT", 0, "Check for Updates", "version github beta prerelease auto"),
            SettingsSearchEntryText("about_repo", "ABOUT", 1, "Repository", "github source code"),
            SettingsSearchEntryText("about_qq_group", "ABOUT", 1, "QQ Community", "qq group feedback"),
            SettingsSearchEntryText("about_licenses", "ABOUT", 1, "Open Source Licenses", "license gpl gplv3 libusb"),
            SettingsSearchEntryText("about_log_level", "ABOUT", 2, "Log Level", "diagnostics debug"),
            SettingsSearchEntryText("about_export_logs", "ABOUT", 2, "Export & Share Logs", "feedback bug report"),
            SettingsSearchEntryText("about_credits", "ABOUT", 3, "Acknowledgements", "credits open source")
        )

        override fun accentSelectedDesc(name: String) = "$name, selected"

        override fun skinDeleteConfirm(name: String, activeHint: String) = "Delete \"$name\"$activeHint?"

        override fun skinVersion(version: String) = "v$version"

        override fun skinMoreReportItems(count: Int) = "and $count total items"

        override fun skinCoverFixedColor(group: String) = "$group uses custom color"

        override fun skinCoverBackdrop(group: String) = "$group uses backdrop"

        override fun fontCurrentGlobal(name: String) = "Global: $name"

        override fun fontFaceCount(count: Int) = "$count faces"

        override fun fontImportedToast(count: Int) = "Imported $count font(s)"

        override fun fontDeletedToast(name: String) = "Deleted \"$name\""

        override fun fontImportReadFailed(reason: String) = "Read failed: $reason"

        override fun bottomBarCustomizationSubtitle(enabledItems: String) = "Enabled: $enabledItems"

        override fun playerPageModeTitle(modeLabel: String) = "Player Mode: $modeLabel"

        override fun playerModeSideSubtitle(positionLabel: String) =
            "Side Panel: Docked on the ${positionLabel.lowercase()}, beside content"

        override fun sidePlayerPositionTitle(positionLabel: String) = "Side Panel Position: $positionLabel"

        override fun sidePlayerPositionSubtitle(positionLabel: String) =
            "Dock the side player and mini-player on the ${positionLabel.lowercase()}"
    }

    override val system: SystemStrings = object : SystemStrings {
        override val widgetPlaybackLabel = "Playback Controls"
        override val widgetPlaybackDescription = "Control playback from your home screen"
        override val widgetLyricLabel = "Lyrics"
        override val widgetLyricDescription = "Display current lyrics on your home screen"
        override val widgetDailyLabel = "Daily Picks"
        override val widgetDailyDescription = "NetEase Daily Picks and Heartbeat Mode"
        override val widgetDailyPlay = "Play Daily"
        override val widgetDailyHeart = "Heartbeat"
        override val widgetNotPlaying = "Not playing"
        override val widgetTapToOpen = "Tap to open Melodia"
        override val widgetTapButtonsToPlay = "Tap a button below to play"
        override val widgetLikeDesc = "Like"
        override val widgetUnlikeDesc = "Unlike"
        override val widgetPlayDesc = "Play"
        override val widgetPauseDesc = "Pause"
        override val widgetPreviousDesc = "Previous"
        override val widgetNextDesc = "Next"
        override val widgetDailyDatePattern = "MMM d"
        override val widgetPreviewSongTitle = "Recommended Song"
        override val widgetPreviewSongArtist = "Artist"
        override val widgetPreviewTrackTitle = "Song Title"
        override val widgetPreviewCurrentLyric = "Current lyric"
        override val widgetPreviewNextLyric = "Next lyric"
        override val widgetNoLyrics = "No lyrics"
        override val widgetNoPlayableTrack = "No playable track"
        override val widgetLoginNeteaseFirst = "Please sign in with NetEase first"
        override val widgetDailyEmpty = "No Daily Picks available"
        override val widgetActionTimeout = "Request timed out. Please try again."
        override val widgetHeartModeFailed = "Failed to start Heartbeat Mode"

        override val recognitionTileLabel = "Identify"
        override val recognitionProgressChannelName = "Song Recognition Progress"
        override val recognitionProgressChannelDesc = "Internal audio recognition in progress"
        override val recognitionResultChannelName = "Song Recognition Result"
        override val recognitionResultChannelDesc = "Results of background song recognition"
        override val recognitionOngoingTitle = "Listening to device audio"
        override val recognitionNotFoundTitle = "No Match Found"
        override val recognitionFailedTitle = "Recognition Failed"
        override val recognitionNotFoundSingleRound = "Try again during a chorus"
        override val recognitionFailedSilent = "No audio captured. The app may block internal capture; try microphone mode."
        override val recognitionFailedNetwork = "Network error. Check your connection and try again."
        override val recognitionFailedEngine = "Recognition engine failed to load. Ensure system WebView is available."
        override val recognitionFailedRecorder = "Failed to start internal audio capture. Please try again."
        override val recognitionFailedUnknown = "An unknown error occurred. Please try again."

        override val playbackChannelName = "Now Playing"
        override val playbackChannelDesc = "Controls for currently playing music"
        override val lanLinkChannelName = "LAN Link Keep-Alive"
        override val lanLinkChannelDesc = "Keeps LAN Link connected in the background"
        override val lanLinkDefaultPeerName = "Desktop"

        override val notificationPlay = "Play"
        override val notificationPause = "Pause"
        override val notificationPrevious = "Previous"
        override val notificationNext = "Next"
        override val notificationLike = "Like"
        override val notificationUnlike = "Unlike"
        override val notificationDislike = "Dislike"
        override val notificationPlayMode = "Play Mode"
        override val notificationModeListLoop = "Repeat All"
        override val notificationModeSingleLoop = "Repeat One"
        override val notificationModeShuffle = "Shuffle"
        override val notificationDesktopLrc = "Floating Lyrics"
        override val notificationDesktopLrcOpen = "Show Floating Lyrics"
        override val notificationDesktopLrcClose = "Hide Floating Lyrics"
        override val notificationDesktopLrcUnlock = "Unlock Lyrics"
        override val notificationSleepTimer = "Sleep Timer"
        override val notificationCloseApp = "Close"
        override val notificationSeekBack = "Rewind 15s"
        override val notificationSeekForward = "Forward 15s"
        override val notificationHeartMode = "Heartbeat Mode"
        override val notificationHeartModeClose = "Exit Heartbeat Mode"

        override fun recognitionRecordedSeconds(seconds: Long) = "Recorded ${seconds}s"

        override fun recognitionMatchingAttempt(seconds: Long, attempt: Int) =
            "Recorded ${seconds}s · Matching clip #$attempt"

        override fun recognitionRoundPrefix(round: Int, detail: String) = "Round $round · $detail"

        override fun recognitionFoundTitle(title: String) = "Found: $title"

        override fun recognitionFoundText(artists: String, position: String) = "$artists · Matched at $position"

        override fun recognitionPlayFrom(position: String) = "Play from $position"

        override fun recognitionNotFoundMultiRound(rounds: Int) =
            "No match after $rounds rounds. Try again during a chorus."

        override fun lanLinkConnectedText(peerName: String) = "Connected to $peerName"

        override fun widgetHeartModeStarted(songName: String) = "Heartbeat Mode started from \"$songName\""
    }
}
