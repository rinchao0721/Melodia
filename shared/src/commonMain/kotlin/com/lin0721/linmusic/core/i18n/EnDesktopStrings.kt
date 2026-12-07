package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.DesktopStrings

internal object EnDesktopStrings : DesktopStrings {
    // 壳层、窗口控制与标题栏
    override val navBackDesc = "Back"
    override val navForwardDesc = "Forward"
    override val windowMinimizeDesc = "Minimize"
    override val windowMaximizeDesc = "Maximize"
    override val windowRestoreDesc = "Restore"
    override val windowCloseDesc = "Close"
    override val browseTooltip = "Browse"
    override val localSearchPlaceholder = "Search local songs, albums, or artists"
    override val addAccountLimitReached = "Add Account (Limit Reached)"
    override val titleBarButtonsMenuHeader = "Title Bar Buttons"
    override val enterEditSortAction = "Customize Order"
    override val exitEditAction = "Done Editing"
    override val titleBarHome = "Home"
    override val titleBarRecognition = "Identify Song"
    override val titleBarMessages = "Messages"
    override val titleBarDownloads = "Downloads"
    override val titleBarPersonalFm = "Personal FM"
    override val titleBarDailyRecommend = "Daily Picks"
    override val titleBarSettings = "Settings"
    override val titleBarLocalMusic = "Local Music"
    override val titleBarRecentPlay = "Recently Played"
    override val slotCenterStart = "Center Left"
    override val slotCenterEnd = "Center Right"
    override val slotTrailing = "Right"
    override val hiddenSectionLabel = "Hidden"
    override val allButtonsShown = "All buttons are shown"
    override val noButtonsInSlot = "No buttons"

    // 侧边栏快捷入口与音乐库桌面交互
    override val shortcutPersonalFm = "Personal FM"
    override val shortcutHeartMode = "Heart Mode"
    override val shortcutSimilarRoaming = "Similar Track Roaming"
    override val shortcutDailyRecommend = "Daily Picks"
    override val shortcutCloud = "Cloud Drive"
    override val shortcutLocalMusic = "Local Music"
    override val shortcutRoamingDisabledHint = "Similar Track Roaming (play an online song first)"
    override val shortcutsMenuHeader = "Shortcuts"
    override val expandLibraryDesc = "Expand Library"
    override val collapseLibraryDesc = "Collapse Library"
    override val restoreLibraryDesc = "Restore Library"
    override val refreshLibraryDesc = "Refresh Library"
    override val sortAndViewTooltip = "Sort & View"
    override val viewModeHeader = "View Mode"
    override val viewModeCompactList = "Compact List"
    override val viewModeList = "List"
    override val viewModeSmallGrid = "Small Grid"
    override val viewModeLargeGrid = "Large Grid"
    override val createLocalPlaylistDesc = "New Local Playlist"
    override val addPlaylistMenu = "Add Playlist"
    override val setPrivatePlaylistTitle = "Set as Private Playlist"
    override val setPrivatePlaylistSubtitle = "Visible only to you"
    override val cloudLoginPrompt = "Sign in to view Cloud Drive"
    override val cloudEmptyToast = "No songs in Cloud Drive yet"
    override val playlistEmptyToast = "No songs in this playlist yet"
    override val noSongsToast = "No songs yet"
    override val removeFromLibraryAction = "Remove from Library"
    override val playAllNextAction = "Play All Next"
    override val uploadAllToCloudAction = "Upload All to Cloud"
    override val addFolderMenuAction = "Add Folder"
    override val addAudioFilesMenuAction = "Add Audio Files"
    override val rescanMenuAction = "Rescan"
    override val removePlaylistMenuAction = "Remove Playlist"
    override val copyPlaylistLink = "Copy Playlist Link"
    override val copyAlbumLink = "Copy Album Link"
    override val copyArtistLink = "Copy Artist Link"
    override val copyRadioLink = "Copy Podcast Link"
    override val copyProgramLink = "Copy Episode Link"
    override val copySongLink = "Copy Song Link"
    override val copySongInfo = "Copy Song Info"
    override val copiedSongInfoToast = "Song info copied"

    // 系统托盘与关闭/启动行为
    override val trayShowMainWindow = "Show Main Window"
    override val trayMiniPlayer = "Mini Player"
    override val trayDesktopLyric = "Desktop Lyrics"
    override val trayLockDesktopLyric = "Lock Desktop Lyrics"
    override val trayExit = "Quit"
    override val closeActionTitle = "When Closing Main Window"
    override val closeActionMinimizeToTray = "Minimize to Tray"
    override val closeActionExit = "Exit Application"
    override val autoStartTitle = "Launch on Startup"
    override val autoStartUnsupported = "Not supported on this OS"
    override val autoStartInstallerOnly = "Available in installed builds only"
    override val autoStartUpdateFailedToast = "Failed to update startup setting"

    // 全局快捷键与媒体键
    override val hotkeysCategory = "Shortcuts"
    override val mediaKeysTitle = "System Media Controls (Media Keys & Overlay)"
    override val mediaKeysFallbackSubtitle = "System media overlay unavailable; using global media keys"
    override val globalHotkeysTitle = "Global Shortcuts"
    override val globalHotkeysSubtitle = "Click a shortcut and press a new key combination to reassign"
    override val hotkeyPlayPause = "Play / Pause"
    override val hotkeyPrevious = "Previous Track"
    override val hotkeyNext = "Next Track"
    override val hotkeyVolumeUp = "Volume Up"
    override val hotkeyVolumeDown = "Volume Down"
    override val hotkeyToggleDesktopLyric = "Toggle Desktop Lyrics"
    override val hotkeyToggleDesktopLyricLock = "Lock / Unlock Desktop Lyrics"
    override val hotkeyOccupiedSubtitle = "In use by another app; inactive"
    override val hotkeyPromptPressKeys = "Press shortcut…"
    override val hotkeyUnset = "Not set"
    override val hotkeyClearDesc = "Clear"
    override val hotkeyUnsupportedKey = "Unsupported key"
    override val hotkeyModifierRequired = "Shortcut must include Ctrl or Alt"

    // 渲染后端、设置分类与桌面端布局配置
    override val settingsCategoryInterfaceLyrics = "Interface & Lyrics"
    override val settingsCategorySystemWindow = "System & Window"
    override val settingsCategoryStorageDownload = "Storage & Downloads"
    override val settingsCategorySource = "Audio Sources"
    override val settingsCategoryNetwork = "Network"
    override val settingsCategoryPlugins = "Plugins"
    override val settingsSearchEmptyHint = "Try a different keyword, or clear search to browse all settings"
    override val renderBackendTitle = "Hardware Acceleration / Renderer"
    override val renderBackendSubtitle = "Try switching if you see black screens or flickering (requires restart)"
    override val renderBackendAuto = "Auto"
    override val renderBackendDirect3d = "DirectX"
    override val renderBackendOpenGl = "OpenGL"
    override val renderBackendSoftware = "Software Rendering"
    override val renderBackendChangedToast = "Renderer updated. Restart to apply"
    override val renderFallbackOptionOpenGl = "Switch to OpenGL"
    override val renderFallbackOptionContinue = "Keep Current"
    override val renderFallbackDialogMessage =
        "Melodia exited unexpectedly during the last run, possibly due to a DirectX rendering issue.\nSwitch to OpenGL rendering? You can change this later in Settings › Interface & Lyrics › Renderer."
    override val uiScaleSubtitleDesktop = "Scale the entire interface; applies on release"
    override val nowPlayingCardsTitle = "Now Playing Info Cards"
    override val nowPlayingCardsSubtitle = "Drag to reorder info cards; toggle switches to show or hide"
    override val titleBarButtonsSubtitle = "Drag to reorder within a group, use dropdowns to move slots, or right-click the title bar"
    override val libraryShortcutsTitle = "Library Shortcuts"
    override val libraryShortcutsSubtitle = "Drag to reorder shortcuts or toggle visibility (right-click the sidebar section for quick toggles)"
    override val dragReorderTooltip = "Drag to reorder"
    override val playlistPrivateTitle = "Private Playlists by Default"
    override val playlistPrivateSubtitle = "Set the initial state of the private toggle when creating playlists"
    override val accountNeteaseSectionTitle = "NetEase Cloud Music Accounts"
    override val accountNeteaseGroup = "NetEase Cloud Music"
    override val accountNeteaseListTitle = "Signed-in NetEase Accounts"
    override val accountNeteaseEmpty = "No NetEase account signed in"
    override val accountNeteaseLoginButton = "Sign in to NetEase"
    override val accountNeteaseAddButton = "Add NetEase Account"
    override val accountKugouSectionTitle = "Kugou Music Accounts"
    override val accountKugouGroup = "Kugou Music"
    override val accountKugouListTitle = "Signed-in Kugou Accounts"
    override val accountKugouEmpty = "No Kugou account signed in. Sign in for Kugou favorites and VIP source matching"
    override val accountKugouLoginButton = "Sign in to Kugou"
    override val accountKugouAddButton = "Add Kugou Account"
    override val accountKugouConfigGroup = "Kugou Platform"
    override val accountActiveBadge = "Active"

    // 迷你播放器与桌面独立歌词窗
    override val miniPlayerWindowTitle = "Melodia Mini Player"
    override val miniPlayerGroup = "Mini Player"
    override val miniPlayerStyleTitle = "Default Style"
    override val miniPlayerStyleSubtitle = "You can also switch styles from the top-right button on hover"
    override val miniPlayerAlwaysOnTopTitle = "Always on Top"
    override val miniPlayerStyleBar = "Bar"
    override val miniPlayerStyleCard = "Card"
    override val miniPlayerStyleLyric = "Lyric Card"
    override val miniLyricSizeSmall = "Small"
    override val miniLyricSizeMedium = "Medium"
    override val miniLyricSizeLarge = "Large"
    override val miniLyricFontSizeTitle = "Lyric Font Size"
    override val miniLyricFontSizeSubtitle = "Base font size for Lyric Card; scales proportionally as window widens"
    override val miniLyricSecondaryTitle = "Secondary Lyric Line"
    override val miniLyricKaraokeTitle = "Word-by-Word Highlight"
    override val miniLyricKaraokeSubtitle = "When off, highlights the entire current line"
    override val miniLyricSideLinesTitle = "Show Surrounding Lines"
    override val miniLyricAlignTitle = "Lyric Alignment"
    override val miniPlayerLyricsLoading = "Loading lyrics"
    override val miniPlayerSwitchStyleDesc = "Switch Style"
    override val miniPlayerRestoreDesc = "Restore Main Window"
    override val miniPlayerCloseDesc = "Close Mini Player"
    override val miniPlayerPlayModeDesc = "Repeat Mode"
    override val desktopLyricWindowTitle = "Melodia Desktop Lyrics"
    override val desktopLyricGroup = "Desktop Lyrics"
    override val desktopLyricShowTitle = "Show Desktop Lyrics"
    override val desktopLyricLockSubtitle = "Click-through when locked; toggle via tray menu or double-click lyrics"
    override val desktopLyricScaleDesc = "Resize Lyrics"
    override val desktopLyricLockActionDesc = "Lock Lyrics"
    override val desktopLyricCloseDesc = "Close Desktop Lyrics"
    override val desktopLyricOpenDesc = "Show Desktop Lyrics"
    override val lyricsViewFullscreenDesc = "Full Screen"
    override val lyricsViewExitFullscreenDesc = "Exit Full Screen"
    override val lyricsViewAutoHideSubtitle = "Hide top bar when idle or pointer leaves; move mouse to show"
    override val lyricsViewCollapseFullscreenDesc = "Collapse Full-Screen Lyrics"

    // 桌面缓存管理、缓存迁移、日志与下载器
    override val cacheGroup = "Cache"
    override val cacheLimitTitle = "Cache Size Limit"
    override val cacheLimitSubtitle = "Total limit for songs, images, lyrics, and offline data; oldest items evicted first"
    override val cacheDirTitle = "Cache Directory"
    override val cacheDirPickerTitle = "Choose Cache Directory"
    override val cacheDirPendingRestart = " (Restart required)"
    override val cacheCancelRelocation = "Cancel"
    override val cacheDirAlreadyActiveToast = "This folder is already the active cache directory"
    override val cacheDirChangedToast = "Cache directory updated. Restart to apply"
    override val cacheRelocationCancelledToast = "Cache migration cancelled"
    override val cacheUsedSpaceTitle = "Used Space"
    override val cacheClearTitle = "Clear Cache"
    override val cacheClearConfirmMessage =
        "Cached songs, images, and lyrics will be cleared while offline metadata is kept. Cached songs won't play offline."
    override val cacheNothingToClearToast = "No cache to clear"
    override val cacheErrorNotExist = "Selected folder does not exist"
    override val cacheErrorNested = "Cannot choose a folder inside or containing the current cache directory"
    override val cacheErrorCreateFailed = "Unable to create cache folder in the selected directory"
    override val cacheErrorNotWritable = "Selected folder is not writable"
    override val cacheErrorDiskFull = "Insufficient disk space on target drive"
    override val logFileTitle = "Log Files"
    override val logOpenDirButton = "Open Folder"
    override val logOpenDirFailedToast = "Unable to open log folder"
    override val downloadPickerTitle = "Choose Download Folder"
    override val downloadScanPickerTitle = "Choose Download Folder to Scan"
    override val downloadScanEmptyToast = "No audio files found in this folder"
    override val downloaderDirUnavailable = "Download folder unavailable; choose another folder in Settings"
    override val downloaderTaskFailedFallback = "Download failed"
    override val downloaderNetworkRetry = "Network error. Check your connection and try again"

    // MPV 音频设备、频谱与播放提示
    override val audioDevicePanelTitle = "Output Devices"
    override val audioDeviceCloseDesc = "Close Device Panel"
    override val audioDeviceNoneDetected = "No output devices detected"
    override val audioDeviceSystemDefault = "System Default"
    override val audioDeviceOpenPanelTooltip = "Open Device Panel"
    override val audioDeviceDisconnectedToast = "Output device disconnected; switched to System Default"
    override val audioDeviceSwitchFailedToast = "Failed to switch output device"
    override val audioDeviceBusyToast = "Output device is busy or unavailable"
    override val exclusiveOutputTitle = "Exclusive Output"
    override val exclusiveOutputSubtitle =
        "Bypass system mixer for direct hardware output (mutes other apps; disables crossfade and system audio recognition)"
    override val exclusiveOutputFallbackToast = "Exclusive mode unavailable; fell back to shared mode"
    override val dlnaDeviceSectionTitle = "DLNA Devices (Beta)"
    override val dlnaScanning = "Scanning…"
    override val dlnaSearchingLan = "Searching for DLNA devices on local network…"
    override val dlnaNoDeviceFound =
        "No DLNA devices found. Ensure the device is on the same LAN with DLNA/casting enabled"
    override val dlnaCastingStatus = "Casting via DLNA"
    override val dlnaFirewallBlockedToast =
        "TV couldn't read audio. Allow Melodia on private networks in Windows Firewall"
    override val playbackComponentUnavailable = "Playback engine failed to load; see logs for details"
    override val playbackTrackUnavailable = "This song is currently unavailable"
    override val playbackNoPluginForPlatform = "No source plugin available for this platform"
    override val playbackStoppedConsecutiveFailures = "Playback stopped after consecutive failures"
    override val spectrumUnsupported = "Audio spectrum is not supported on this OS"
    override val volumeMuteDesc = "Mute"
    override val volumeUnmuteDesc = "Unmute"
    override val qualityYes = "Yes"
    override val qualityNo = "No"
    override val qualityStreamSection = "Audio Stream"
    override val qualityOutputSection = "Output & Source"
    override val qualityOutputFormatLabel = "Output Rate / Format"
    override val qualityResampledLabel = "Resampled"

    // 桌面 WebView 登录、识曲录音与原生插件宿主
    override val webLoginBrowserNotFound = "No supported browser found for web login; please use QR code login instead"
    override val webLoginPortAllocFailed = "Failed to allocate debugging port"
    override val webLoginTempDirFailed = "Failed to create temporary profile folder"
    override val webLoginWindowStartFailed = "Failed to start login window"
    override val webLoginCommTimeout = "Timed out connecting to the login window"
    override val webLoginWindowOpened = "NetEase web login window opened"
    override val webLoginWindowGuide = "Complete sign-in in the pop-up window; it will sync and close automatically"
    override val webLoginReopenButton = "Reopen Login Window"
    override val cookieLoginPlaceholder = "Sign in at music.163.com in your browser, then paste the MUSIC_U cookie value here"
    override val kugouPhoneSyncingProfile = "Signed in, syncing profile…"
    override val kugouLoginSuccessTitle = "Signed In"

    override val recognitionMicUnavailableTitle = "Microphone Unavailable"
    override val recognitionMicPermissionDesktopHint = "Allow microphone access for Melodia in System Privacy Settings"
    override val recognitionStartButton = "Start Listening"
    override val recognitionModePlaybackDesktop = "System Audio"
    override val recognitionPlaybackSubtitleDesktop = "Identify music playing on your computer"
    override val recognitionMicSubtitleDesktop = "Listen to music through your microphone"
    override val recognitionExclusiveBlockedTooltip = "System audio capture is unavailable during Exclusive Output"
    override val recognitionEngineFailedLogHint = "Failed to load recognition engine; check logs for details"
    override val recognitionPlaybackSilentDesktop = "No audio captured; ensure audio is playing on your computer"
    override val recognitionMicSilentDesktop = "No audio captured; check your microphone and system permissions"
    override val recognitionPlaybackRecorderFailedDesktop =
        "Failed to start system audio capture; retry or switch to Microphone"
    override val recognitionMicRecorderFailedDesktop =
        "Microphone unavailable; check connection or close other apps using it"
    override val recognitionHistoryDeleteAction = "Remove from History"
    override val recognitionCaptureUnsupported = "System audio capture is not supported on this OS"
    override val recognitionMicNoPermission = "Microphone permission denied"
    override val recognitionMicBusy = "Microphone is busy"
    override val recognitionMicNoneAvailable = "No microphone available"
    override val recognitionAfpEngineUnavailable = "Fingerprint engine unavailable"
    override val recognitionAfpEngineTimeout = "Fingerprint engine timed out"
    override val recognitionAfpEngineLoadFailed = "Fingerprint engine failed to load"

    override val pluginNativeBadge = "Native"
    override val pluginDynamicBackdropTitle = "Dynamic Backdrop"
    override val pluginDynamicBackdropUnused = "Off"
    override val pluginAllowNativeTitle = "Allow Native Plugins"
    override val pluginAllowNativeSubtitle =
        "Native plugins run in the main process with full privileges. Disabling unloads immediately; enabling requires restart"
    override val pluginAllowNativeDialogTitle = "Allow Native Plugins?"
    override val pluginAllowNativeDialogMessage =
        "Native plugins run in the main process and can read/write files, access the network, and reach your accounts without sandbox limits. Crashes can crash Melodia (offending plugins are auto-disabled on next launch; start with --safe-mode to skip all native plugins)."
    override val pluginNativeReasonSafeMode = "Skipped in safe mode"
    override val pluginNativeReasonNotAllowed = "\"Allow Native Plugins\" is disabled"
    override val pluginNativeCrashReason = "Caused a crash on last launch; disabled"
    override val pluginNativeLoadFailed = "Failed to load"
    override val pluginNativeInvalidDir = "Invalid installation directory"
    override val pluginNativeMissingMain = "Manifest is missing main class"
    override val pluginNativeUnloaded = "Plugin unloaded"

    // 文件对话框、联动弹窗及各页面桌面端补充
    override val pickMusicFolderTitle = "Select Music Folder"
    override val pickAudioFilesTitle = "Select Audio Files"
    override val pickCoverImageTitle = "Select Cover Image"
    override val pickPlaylistCoverTitle = "Select Playlist Cover"
    override val pickFontFilesTitle = "Select Font Files"
    override val pickSkinFileTitle = "Select Skin Package"
    override val exportThemeTitle = "Export Current Theme"
    override val pickPluginFileTitle = "Select Plugin Package"
    override val exportPluginTitle = "Export Plugin"
    override val pickLxScriptTitle = "Select LX Script or Archive"
    override val importLyricFilterTitle = "Import Lyric Filter Rules"
    override val exportLyricFilterTitle = "Export Lyric Filter Rules"
    override val pickExcludedFolderTitle = "Select Folder to Exclude"
    override val saveCoverImageTitle = "Save Cover Image"
    override val saveShareImageTitle = "Save Share Image"
    override val revealInFileManager = "Show in Folder"
    override val fileNotFoundOrCannotOpen = "File does not exist or cannot be opened"
    override val saveAsAction = "Save As…"
    override val copyImageAction = "Copy Image"
    override val imageCopiedToast = "Image copied"
    override val imageLoadInvalidOrTooLarge = "Image file is invalid or exceeds 30 MB"
    override val imageReadUnsupportedFormat = "Unable to read image; please select a JPG or PNG file"
    override val imageProcessFailed = "Unable to process this image"

    override val lanLinkStatusTitle = "Connection & Sync Status"
    override val lanLinkPairNewDeviceButton = "Pair New Device"
    override val lanLinkPairedBadge = "Paired"
    override val lanLinkPairInstructions =
        "On your phone, go to Network Settings → LAN Link, select this computer, and enter the 6-digit code:"
    override val lanLinkRefreshCodeButton = "Refresh Code"
    override val realIpConfigButton = "Configure IP"
    override val realIpDialogTitle = "Custom Mainland China IP"
    override val realIpDialogPrompt = "Enter a Mainland China IPv4 address (leave blank to pick randomly on launch):"
    override val realIpDialogInvalid = "Invalid IP address format"
    override val realIpDialogPlaceholder = "e.g. 116.25.1.1"
    override val unmConfigButton = "Configure URL"
    override val unmDialogTitle = "Configure UNM Server"
    override val unmDialogPrompt = "Enter the base URL for the UNM Utils server (no trailing slash):"
    override val unmDialogPlaceholder = "e.g. https://your-unm-server.com"
    override val unmNotConfigured = "Not configured"

    override val lxPickFileButton = "Choose File (.js/.zip/.7z)"
    override val lxPasteImportButton = "Paste Script or URL"
    override val fontGlobalTitle = "Global Font"
    override val fontGlobalSubtitle = "Default app font unless overridden for a specific role"
    override val fontPerRoleSubtitle = "Customize by role (Title / Lyrics / Numbers)"
    override val fontImportedTitle = "Imported Fonts"
    override val fontImportedSubtitle = "Multi-select .ttf / .otf files; grouped automatically by family"
    override val fontEmptyList = "No imported fonts yet"
    override val fontNoSearchMatch = "No matching fonts"
    override val fontNoneImportedToast = "No fonts were imported"
    override val fontSearchPlaceholder = "Search fonts"
    override val fontDeleteDesc = "Delete font"
    override val themeCustomTooltip = "Custom"
    override val themeCustomEditTooltip = "Custom · Click badge to edit"
    override val themeColorHexLabel = "Hex"
    override val updateViewNewVersionButton = "View Update"
    override val updateReleaseLinkCopiedToast = "Unable to open browser; release URL copied to clipboard"
    override val updateOpenBrowserFallbackToast = "Unable to open browser; please visit the GitHub releases page manually"

    override val nowPlayingTitle = "Now Playing"
    override val showNowPlayingTooltip = "Show Now Playing"
    override val hideNowPlayingTooltip = "Hide Now Playing"
    override val closeNowPlayingDesc = "Close Now Playing"
    override val prevArtistDesc = "Previous Artist"
    override val nextArtistDesc = "Next Artist"
    override val scrollLeftDesc = "Scroll Left"
    override val scrollRightDesc = "Scroll Right"
    override val showMoreLyricsAction = "Show More"
    override val sleepTimerCustomPlaceholder = "Custom minutes"
    override val playerButtonsLeftSlot = "Left Slot"
    override val playerButtonsRightSlot = "Right Slot"

    override val localBindFolderOptional = "Bind Folder (Optional)"
    override val localBindFolderHint = "Automatically includes audio files inside the bound folder"
    override val localEmptyTracksAllHint = "No local songs yet. Create a local playlist to get started"
    override val localEmptyTracksPlaylistHint = "No songs yet. Add a folder or audio files to populate"
    override val localEmptyLibraryDesktopHint = "No local songs yet. Create a playlist on the left and add folders"
    override val localDbFailedHint =
        "Local library database failed to load; showing download records only (duration and covers may be missing)"
    override val localDbFailedCheckLogs = "Local library failed to load; check logs"
    override val localScanAutoOnStartup = "Bound local playlist folders are scanned automatically on startup"
    override val localScanExcludedTitle = "Excluded Folders"
    override val localScanExcludedEmpty = "Skip these subfolders when scanning"
    override val localScanNowButton = "Scan Now"
    override val localMatchTitle = "Match NetEase Track"
    override val localMatchChangeAction = "Change NetEase Match"
    override val localMatchFixAction = "Fix Match"
    override val localMatchDetachAction = "Unmatch"
    override val localMatchStatePending = "Pending auto-match"
    override val localMatchStateAuto = "Auto-matched"
    override val localMatchStateManual = "Manually matched"
    override val localMatchStateNotFound = "No match found"
    override val localMatchStateDetached = "Unmatched"
    override val localMatchSearchFailed = "Search failed. Check your connection and try again"
    override val localMatchNoResults = "No matching songs found. Try another keyword"
    override val localTagYearPlaceholder = "e.g. 2024"
    override val localTagTrackNumPlaceholder = "e.g. 3 or 3/12"
    override val localTagEmbeddedLyricsLabel = "Embedded Lyrics (LRC)"
    override val localTagUnsupportedRead = "Unable to read tags; editing this format is not supported."
    override val localTagSaveFailedReadOnly = "Failed to save; the file may be playing or read-only"

    override val cloudUploadTooltip = "Cloud Uploads"
    override val cloudUploadSongButton = "Upload Songs"
    override val cloudUploadFolderButton = "Upload Folder"
    override val cloudUploadNoAudioFiles = "No uploadable audio files found"
    override val cloudUploadAllAlreadyQueued = "These songs are already in the upload queue"
    override val cloudUploadQueueHeader = "Cloud Uploads"
    override val cloudUploadStatusQueued = "Waiting"
    override val cloudUploadStatusChecking = "Checking file"
    override val cloudUploadStatusPreparing = "Preparing upload"
    override val cloudUploadStatusPublishing = "Publishing to Cloud"
    override val cloudUploadStatusSucceeded = "Uploaded"
    override val cloudUploadStatusFailed = "Upload failed"

    override val downloadsTabAll = "All"
    override val downloadsPanelTitle = "Downloads"
    override val downloadsPanelCloseDesc = "Close Downloads"
    override val downloadsCancelAll = "Cancel All"
    override val downloadsSkippedExisting = "Already exists; skipped"
    override val downloadsTooltipDownloaded = "Downloaded; click to choose another quality"

    override val chatSelectConversationTitle = "Select a conversation to start chatting"
    override val chatSelectConversationSubtitle = "You can also message friends from their profile or share a song"
    override val chatInputPlaceholderDesktop = "Send a message… (Enter to send, Shift+Enter for new line)"
    override val chatLoadAllDone = "All messages loaded"
    override val chatPlayThisSongBadge = "Song · Now Playing"

    override val shareSelectLyricsHint = "Select lyrics on the left to share"
    override val shareSectionType = "Type"
    override val shareSectionStyle = "Style"
    override val shareSectionBackground = "Background"
    override val shareSectionAspectRatio = "Aspect Ratio"
    override val shareSectionQrCode = "QR Code"
    override val shareSectionLyricFont = "Lyric Font"
    override val shareSectionFontSize = "Size"
    override val shareSectionFontWeight = "Weight"
    override val shareSectionAlign = "Align"
    override val shareBgAuto = "Auto"
    override val shareBgBlurCover = "Blurred Cover"

    override val searchEmptyHintDesktop = "Type keywords above and press Enter to search"
    override val searchLocalHintDesktop = "Search local songs, albums, and artists above"
    override val searchLocalEmptyDesktop = "No matching local items found"
    override val listenTogetherEmptyQueueDesktop = "No songs yet. Click \"Add Songs\" to queue tracks together"
    override val listenTogetherInviteCopied = "Invite copied. Share it with friends to join"
    override val playlistHeaderTitle = "Title"
    override val playlistHeaderAlbum = "Album"
    override val playlistHeaderAdded = "Date Added"
    override val playlistHeaderDuration = "Duration"
    override val playlistSortAsc = "Ascending"
    override val playlistSortDesc = "Descending"
    override val playlistSortByHeader = "Sort By"
    override val playlistLocalFallbackTag = "Local Playlist"
    override val playlistLocalDefaultName = "Local Playlist"

    // 参数化文案构建函数
    override fun messagesButtonTooltip(unreadCount: Int) =
        if (unreadCount > 0) "Messages · $unreadCount unread" else "Messages"

    override fun downloadsProgressTooltip(percent: Int) = "Downloading $percent%"

    override fun shortcutExitSuffix(title: String) = "$title · Click to exit"

    override fun shortcutReturnSuffix(title: String) = "$title · Click to return"

    override fun localFolderSubtitle(count: Int) =
        if (count == 1) "Folder · 1 song" else "Folder · $count songs"

    override fun localArtistSubtitle(count: Int) =
        if (count == 1) "Artist · 1 song" else "Artist · $count songs"

    override fun localAlbumSubtitle(artist: String) = "Album · $artist"

    override fun trayTooltipPlaying(trackText: String) = "Melodia - $trackText"

    override fun trayHeaderPlaying(trackText: String) = "Now Playing: $trackText"

    override fun hotkeyConflictReassigned(comboLabel: String, actionLabel: String) =
        "$comboLabel removed from \"$actionLabel\""

    override fun settingsSearchResultCount(count: Int) =
        if (count == 1) "1 setting found" else "$count settings found"

    override fun nowPlayingCardsCollapsed(visible: Int, total: Int) =
        "Showing $visible/$total cards; expand to customize"

    override fun titleBarButtonsCollapsed(visible: Int, total: Int) =
        "Showing $visible/$total items; expand to customize"

    override fun libraryShortcutsCollapsed(visible: Int, total: Int) =
        "Showing $visible/$total items; expand to customize"

    override fun accountNeteaseSwitchedToast(name: String) = "Switched NetEase account to $name"

    override fun accountNeteaseLoggedOutToast(name: String) = "Signed out of NetEase account $name"

    override fun accountKugouSwitchedToast(name: String) = "Switched Kugou account to $name"

    override fun accountKugouLoggedOutToast(name: String) = "Signed out of Kugou account $name"

    override fun crossfadeSeconds(secondsText: String) = "${secondsText}s"

    override fun cacheRelocating(copied: String, total: String) = "Moving cache: $copied / $total"

    override fun cacheDirChangeFailedToast(reason: String) = "Failed to change cache directory: $reason"

    override fun cacheUsageSummary(
        total: String,
        audio: String,
        image: String,
        lyrics: String,
        metadata: String
    ) = "$total (Songs $audio · Images $image · Lyrics $lyrics · Offline $metadata)"

    override fun cacheClearedToast(sizeText: String) = "Cache cleared; freed $sizeText"

    override fun cacheErrorCopyFailed(reason: String) = "Copy failed: $reason"

    override fun downloadScanCompletedToast(count: Int) =
        "Scanned $count audio ${if (count == 1) "file" else "files"}; tracks will be matched automatically"

    override fun downloaderSingleCompleted(songName: String) = "\"$songName\" downloaded"

    override fun downloaderSingleSkipped(songName: String) = "\"$songName\" already downloaded"

    override fun downloaderSingleFailed(songName: String, reason: String) =
        "Failed to download \"$songName\": $reason"

    override fun downloaderBatchCompleted(label: String, failedCount: Int): String {
        val suffix = if (failedCount > 0) " ($failedCount failed)" else ""
        return "\"$label\" downloaded$suffix"
    }

    override fun audioDeviceSystemDefaultWithAo(ao: String) = "System Default ($ao)"

    override fun audioDeviceCurrentLabel(description: String) = "Output: $description"

    override fun dlnaCastFailed(title: String, reason: String) = "Failed to cast \"$title\": $reason"

    override fun playbackTrackNoSource(title: String) = "No playable source for \"$title\""

    override fun playbackTrackCopyrightOrVip(title: String) = "\"$title\" is unavailable or requires VIP"

    override fun webLoginLaunchFailed(reason: String) = "Failed to launch login window: $reason"

    override fun kugouWelcomeUser(name: String) = "Welcome, $name"

    override fun recognitionPlaybackListening(progress: String) = "Listening to system audio · $progress"

    override fun pluginDynamicBackdropActive(pluginName: String, backdropName: String) =
        "Using \"$backdropName\" from $pluginName"

    override fun pluginPageRenderError(reason: String) = "Page error: $reason"

    override fun pluginNativeCrashNotice(pluginName: String) =
        "\"$pluginName\" caused a crash on last launch and was disabled"

    override fun pluginNativeReadFailed(reason: String) = "Failed to read plugin file: $reason"

    override fun pluginNativeApiMismatch(required: String, hostMajor: Int) =
        "Plugin requires API $required, but app provides $hostMajor.x"

    override fun pluginNativeHashMismatch(jarName: String) =
        "$jarName checksum changed since install; please reinstall"

    override fun pluginNativeNotImplementing(className: String) =
        "$className does not implement MelodiaPlugin"

    override fun pluginNativeClassNotFound(className: String) = "Entry class not found: $className"

    override fun pluginNativeMissingNoArgCtor(className: String) =
        "$className must have a public no-arg constructor"

    override fun pluginNativeInstantiateFailed(className: String, reason: String) =
        "Failed to instantiate $className: $reason"

    override fun pluginNativeTimeout(label: String, seconds: Long) =
        "$label timed out after ${seconds}s"

    override fun pluginNativeCallFailed(label: String, reason: String) = "$label failed: $reason"

    override fun pluginNativeCallError(label: String, reason: String) = "$label error: $reason"

    override fun pluginNativeAutoDisabled(maxErrors: Int, reason: String) =
        "Disabled after $maxErrors consecutive errors: $reason"

    override fun pluginNativeBackdropStalled(id: String) =
        "Dynamic backdrop $id stopped responding"

    override fun pluginNativeMissingPermission(permKey: String) = "Missing permission: $permKey"

    override fun savedCoverToFileToast(fileName: String) = "Cover saved to $fileName"

    override fun savedToFileToast(fileName: String) = "Saved to $fileName"

    override fun exportedToFileToast(fileName: String) = "Exported to $fileName"

    override fun lanLinkPairedCountSubtitle(count: Int) =
        if (count == 1) "1 paired device" else "$count paired devices"

    override fun lanLinkPairCountdown(seconds: Int, attempts: Int) =
        "Expires in ${seconds}s · $attempts ${if (attempts == 1) "attempt" else "attempts"} remaining"

    override fun lxExpandRemaining(hiddenCount: Int) = "Show $hiddenCount more"

    override fun fontImportedPartialToast(imported: Int, failed: Int, reason: String) =
        "Imported $imported font(s); $failed failed: $reason"

    override fun appVersionDev(version: String) = "Dev $version"

    override fun appVersionRelease(version: String, prerelease: Boolean) =
        if (prerelease) "Version $version (Beta)" else "Version $version"

    override fun appVersionUpdateAvailable(
        currentLabel: String,
        newVersion: String,
        prerelease: Boolean
    ) = "$currentLabel → Update available: $newVersion${if (prerelease) " (Beta)" else ""}"

    override fun sleepTimerMinutes(minutes: Int) = "$minutes min"

    override fun sleepTimerRangeHint(maxMinutes: Int) = "Enter 1–$maxMinutes"

    override fun playerButtonsConfiguring(slotLabel: String) =
        "Configuring: $slotLabel (click left/right buttons in preview to switch)"

    override fun localPlaylistNameDefaultPlaceholder(folderName: String) =
        "Playlist name (default: $folderName)"

    override fun localRemovePlaylistConfirm(name: String) =
        "Remove local playlist \"$name\"? Audio files on disk will not be deleted."

    override fun localScanExcludedCount(count: Int) =
        if (count == 1) "1 excluded folder" else "$count excluded folders"

    override fun localScanSecondsShort(sec: Int) = "Shorter than ${sec}s"

    override fun localScanProgress(done: Int, total: Int) = "Scanning local music $done/$total"

    override fun localScanShortProgress(done: Int, total: Int) = "Scanning $done/$total"

    override fun cloudUploadProgressTooltip(percent: Int) = "Uploading to Cloud $percent%"

    override fun cloudUploadEnqueuedPartial(enqueued: Int) =
        "Queued $enqueued song(s) for upload; others already queued"

    override fun cloudUploadEnqueuedAll(enqueued: Int) = "Queued $enqueued song(s) for upload"

    override fun cloudUploadSummary(succeeded: Int, total: Int, failed: Int) =
        if (failed > 0) "$succeeded/$total done, $failed failed" else "$succeeded/$total done"

    override fun cloudUploadStatusUploading(percent: Int) = "Uploading $percent%"

    override fun cloudUploadBatchFinished(succeeded: Int, failed: Int) =
        if (failed == 0) {
            "Cloud upload finished ($succeeded uploaded)"
        } else {
            "Cloud upload finished ($succeeded uploaded, $failed failed)"
        }

    override fun downloadsFinishedCount(finished: Int, total: Int) = "$finished / $total completed"

    override fun downloadsEmptyFilter(filterLabel: String) = "No $filterLabel tasks"

    override fun chatLoadedCount(count: Int) = "Loaded $count"

    override fun shareSelectLyricsProgress(selected: Int, max: Int) =
        "Select Lyrics · $selected/$max selected (original & translation selectable independently)"

    override fun shareBgCoverColor(index: Int) = "Cover Color $index"

    override fun playlistMoreOptionsForTrack(title: String) = "More options for $title"

    // 浏览模块补充：艺人页
    override val artistTabAbout = "About"
    override val artistKugouDownloadUnsupportedToast = "Downloading Kugou songs is not supported yet"
    override val artistPlayHotSongsDesc = "Play top songs"
    override fun artistFansCount(countText: String) = "${countText} fans"
    override val artistBlockAction = "Block"
    override val artistSimilarArtistsTitle = "Similar artists"

    // 浏览模块补充：歌单页与歌单弹窗
    override fun deletePlaylistConfirmMessage(name: String) = "Delete the playlist \"${name}\"?"
    override val copyFailedToast = "Copy failed"
    override val playlistNameAndDetailsTitle = "Name & details"
    override val playlistPickedFromSongsHint = "Picked based on songs in this playlist"
    override val refreshBatchAction = "Refresh"
    override val playlistRecommendedForYouLabel = "Recommended for you"
    override val playlistPrivateLabel = "Private playlist"
    override val playlistPublicLabel = "Public playlist"
    override val shuffleOnToast = "Shuffle on"
    override val shuffleOffToast = "Shuffle off"
    override fun resourceCollectAction(label: String) = "Save ${label}"
    override fun resourceUncollectAction(label: String) = "Remove ${label} from library"
    override fun resourceCommentsDesc(label: String) = "${label} comments"
    override fun copyResourceLinkAction(label: String) = "Copy ${label} link"
    override val searchInPlaylistDesc = "Search in playlist"
    override val playlistNewCoverDesc = "New cover"
    override fun playlistNameCounterLabel(length: Int, max: Int) = "Name  ${length}/${max}"
    override val playlistIntroLabel = "Description"
    override val addMusicIdleHint = "Search for songs to add"
    override val noSelfCreatedPlaylistsHint = "You haven't created any playlists yet"
    override val alreadyInPlaylistDesc = "Already in playlist"
    override val noMatchingPlaylistsHint = "No matching playlists"
    override val noPlaylistFoundHint = "No matching playlists found"
    override fun collectJoinedSectionLabel(count: Int) = "Added · ${count}"
    override val collectOtherPlaylistsLabel = "Other playlists"
    override fun collectSaveChangesAction(count: Int) = "Save ${count} changes"
    override val collectJoinedStateDesc = "Added"
    override val collectNotJoinedStateDesc = "Not added"
    override val collectLikedAddedMessage = "Added to \"Liked songs\"."
    override val collectChangeAction = "Change"
    override val addToLikedSongsAction = "Add to \"Liked songs\""
    override val addToMyFavoritesAction = "Add to \"My favorites\""

    // 浏览模块补充：首页与每日推荐
    override fun homePlayTitleDesc(title: String) = "Play ${title}"
    override val collectPlaylistAction = "Save playlist"
    override val homePrevPageDesc = "Previous page"
    override val homeNextPageDesc = "Next page"
    override fun dailyLikedManyToast(count: Int) = "Liked ${count} songs"
    override val dailyFeaturedLabel = "Featured"
    override fun dailyPickedTodayText(count: Int) = "Picked ${count} songs for you today"
    override val dailyPickingSongsText = "Picking songs for you…"
    override val dailyLoadFailedRetryText = "Failed to load, please retry"
    override val dailyPrevSourceDesc = "Previous source"
    override val dailyNextSourceDesc = "Next source"
    override val dailySelectStyleDialogTitle = "Choose a daily mix style"
    override val dailyNoMatchingStyleTags = "No matching style tags"
    override val dailyCalendarPrevMonthDesc = "Previous month"
    override val dailyCalendarNextMonthDesc = "Next month"
    override val dailyLoginRequiredNetease = "Sign in to your NetEase Cloud Music account to view daily recommendations"
    override val dailyHistoryEmptyRecords = "No past daily recommendations available"
    override fun dailyAddedPlayNextToast(count: Int) = "Added ${count} songs to play next"
    override val dailyStyleSearchHint = "Search style tags…"
    override val categoryEmptyPlaylistsHint = "No playlists in this category yet"

    // 浏览模块补充：播客
    override val radioFetchingRangeText = "Fetching episodes in the selected range…"
    override val radioBatchSelectAction = "Batch select"
    override val radioRangeSelectAction = "Select by range"
    override fun radioConfirmSelectedCount(count: Int) = "Confirm selection (${count} episodes)"
    override val radioOldestFirstLabel = "Oldest first"
    override val radioNewestFirstLabel = "Newest first"
    override val radioRangeStartLabel = "Start episode"
    override val radioRangeEndLabel = "End episode"
    override val radioSubsEmptyHint = "You have not subscribed to any radio yet. Tap \"Subscribe\" on a radio page and updates will show up here"
    override val radioMultiSelectEpisodesAction = "Select multiple episodes"

    // 浏览模块补充：音乐库、搜索与曲目菜单
    override val pinPlaylistAction = "Pin playlist"
    override val localAllTracksName = "All local songs"
    override val heartModeNoCloudInfoToast = "This song has no cloud info, so Heart Mode can't be started"
    override val playCloudSongFirstToast = "Play a cloud song first"
    override val searchRecentHeader = "Recent searches"
    override val clearRecentSearchesAction = "Clear recent searches"
    override fun searchSongEntrySubtitle(artists: String) = "Song · ${artists}"
    override val resolvingLinkText = "Resolving link…"
    override fun tapToOpenTypeText(typeLabel: String) = "Tap to open ${typeLabel}"
    override val viewArtistAction = "View artist"
    override val openArtistAction = "Open artist"
    override val unfollowAction = "Unfollow"
    override val openRadioAction = "Open radio"
    override val unsubscribeAction = "Unsubscribe"
    override val viewAlbumAction = "View album"
    override val clearSearchDesc = "Clear search"
    override fun librarySongCountQuota(total: Int, used: String, max: String) = "${total} songs · ${used} / ${max}"
    override val librarySearchPlaceholder = "Search your library"
    override fun noContentForQueryText(query: String) = "No results for \"${query}\""
    override val loginToViewPlaylistsTitle = "Sign in to view your playlists"
    override val loginToViewPlaylistsHint = "Saved playlists, albums and artists will show up here"
    override fun searchAlbumRowText(name: String, artist: String, count: Int) = "${name} · ${artist} (${count} songs)"
    override fun searchArtistRowText(name: String, count: Int) = "${name} (${count} songs)"
    override val searchNoResultsText = "No results found"
    override fun searchNoResultsOnPlatform(platform: String) = "No results found on ${platform}"

    // 浏览模块补充：其他还原项
    override val lyricFilterClearCurrentList = "Clear current list"
    override val accountMenuDesc = "Account"
}
