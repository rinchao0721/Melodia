package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 桌面端专属壳层、托盘、快捷键、渲染设置、迷你窗、独立歌词窗及桌面端扩展文案
@Immutable
interface DesktopStrings {
    // 壳层、窗口控制与标题栏
    val navBackDesc: String
    val navForwardDesc: String
    val windowMinimizeDesc: String
    val windowMaximizeDesc: String
    val windowRestoreDesc: String
    val windowCloseDesc: String
    val browseTooltip: String
    val localSearchPlaceholder: String
    val addAccountLimitReached: String
    val titleBarButtonsMenuHeader: String
    val enterEditSortAction: String
    val exitEditAction: String
    val titleBarHome: String
    val titleBarRecognition: String
    val titleBarMessages: String
    val titleBarDownloads: String
    val titleBarPersonalFm: String
    val titleBarDailyRecommend: String
    val titleBarSettings: String
    val titleBarLocalMusic: String
    val titleBarRecentPlay: String
    val slotCenterStart: String
    val slotCenterEnd: String
    val slotTrailing: String
    val hiddenSectionLabel: String
    val allButtonsShown: String
    val noButtonsInSlot: String

    // 侧边栏快捷入口与音乐库桌面交互
    val shortcutPersonalFm: String
    val shortcutHeartMode: String
    val shortcutSimilarRoaming: String
    val shortcutDailyRecommend: String
    val shortcutCloud: String
    val shortcutLocalMusic: String
    val shortcutRoamingDisabledHint: String
    val shortcutsMenuHeader: String
    val expandLibraryDesc: String
    val collapseLibraryDesc: String
    val restoreLibraryDesc: String
    val refreshLibraryDesc: String
    val sortAndViewTooltip: String
    val viewModeHeader: String
    val viewModeCompactList: String
    val viewModeList: String
    val viewModeSmallGrid: String
    val viewModeLargeGrid: String
    val createLocalPlaylistDesc: String
    val addPlaylistMenu: String
    val setPrivatePlaylistTitle: String
    val setPrivatePlaylistSubtitle: String
    val cloudLoginPrompt: String
    val cloudEmptyToast: String
    val playlistEmptyToast: String
    val noSongsToast: String
    val removeFromLibraryAction: String
    val playAllNextAction: String
    val uploadAllToCloudAction: String
    val addFolderMenuAction: String
    val addAudioFilesMenuAction: String
    val rescanMenuAction: String
    val removePlaylistMenuAction: String
    val copyPlaylistLink: String
    val copyAlbumLink: String
    val copyArtistLink: String
    val copyRadioLink: String
    val copyProgramLink: String
    val copySongLink: String
    val copySongInfo: String
    val copiedSongInfoToast: String

    // 系统托盘与关闭/启动行为
    val trayShowMainWindow: String
    val trayMiniPlayer: String
    val trayDesktopLyric: String
    val trayLockDesktopLyric: String
    val trayExit: String
    val closeActionTitle: String
    val closeActionMinimizeToTray: String
    val closeActionExit: String
    val autoStartTitle: String
    val autoStartUnsupported: String
    val autoStartInstallerOnly: String
    val autoStartUpdateFailedToast: String

    // 全局快捷键与媒体键
    val hotkeysCategory: String
    val mediaKeysTitle: String
    val mediaKeysFallbackSubtitle: String
    val globalHotkeysTitle: String
    val globalHotkeysSubtitle: String
    val hotkeyPlayPause: String
    val hotkeyPrevious: String
    val hotkeyNext: String
    val hotkeyVolumeUp: String
    val hotkeyVolumeDown: String
    val hotkeyToggleDesktopLyric: String
    val hotkeyToggleDesktopLyricLock: String
    val hotkeyOccupiedSubtitle: String
    val hotkeyPromptPressKeys: String
    val hotkeyUnset: String
    val hotkeyClearDesc: String
    val hotkeyUnsupportedKey: String
    val hotkeyModifierRequired: String

    // 渲染后端、设置分类与桌面端布局配置
    val settingsCategoryInterfaceLyrics: String
    val settingsCategorySystemWindow: String
    val settingsCategoryStorageDownload: String
    val settingsCategorySource: String
    val settingsCategoryNetwork: String
    val settingsCategoryPlugins: String
    val settingsSearchEmptyHint: String
    val renderBackendTitle: String
    val renderBackendSubtitle: String
    val renderBackendAuto: String
    val renderBackendDirect3d: String
    val renderBackendOpenGl: String
    val renderBackendSoftware: String
    val renderBackendChangedToast: String
    val renderFallbackOptionOpenGl: String
    val renderFallbackOptionContinue: String
    val renderFallbackDialogMessage: String
    val uiScaleSubtitleDesktop: String
    val nowPlayingCardsTitle: String
    val nowPlayingCardsSubtitle: String
    val titleBarButtonsSubtitle: String
    val libraryShortcutsTitle: String
    val libraryShortcutsSubtitle: String
    val dragReorderTooltip: String
    val playlistPrivateTitle: String
    val playlistPrivateSubtitle: String
    val accountNeteaseSectionTitle: String
    val accountNeteaseGroup: String
    val accountNeteaseListTitle: String
    val accountNeteaseEmpty: String
    val accountNeteaseLoginButton: String
    val accountNeteaseAddButton: String
    val accountKugouSectionTitle: String
    val accountKugouGroup: String
    val accountKugouListTitle: String
    val accountKugouEmpty: String
    val accountKugouLoginButton: String
    val accountKugouAddButton: String
    val accountKugouConfigGroup: String
    val accountActiveBadge: String

    // 迷你播放器与桌面独立歌词窗
    val miniPlayerWindowTitle: String
    val miniPlayerGroup: String
    val miniPlayerStyleTitle: String
    val miniPlayerStyleSubtitle: String
    val miniPlayerAlwaysOnTopTitle: String
    val miniPlayerStyleBar: String
    val miniPlayerStyleCard: String
    val miniPlayerStyleLyric: String
    val miniLyricSizeSmall: String
    val miniLyricSizeMedium: String
    val miniLyricSizeLarge: String
    val miniLyricFontSizeTitle: String
    val miniLyricFontSizeSubtitle: String
    val miniLyricSecondaryTitle: String
    val miniLyricKaraokeTitle: String
    val miniLyricKaraokeSubtitle: String
    val miniLyricSideLinesTitle: String
    val miniLyricAlignTitle: String
    val miniPlayerLyricsLoading: String
    val miniPlayerSwitchStyleDesc: String
    val miniPlayerRestoreDesc: String
    val miniPlayerCloseDesc: String
    val miniPlayerPlayModeDesc: String
    val desktopLyricWindowTitle: String
    val desktopLyricGroup: String
    val desktopLyricShowTitle: String
    val desktopLyricLockSubtitle: String
    val desktopLyricScaleDesc: String
    val desktopLyricLockActionDesc: String
    val desktopLyricCloseDesc: String
    val desktopLyricOpenDesc: String
    val lyricsViewFullscreenDesc: String
    val lyricsViewExitFullscreenDesc: String
    val lyricsViewAutoHideSubtitle: String
    val lyricsViewCollapseFullscreenDesc: String

    // 桌面缓存管理、缓存迁移、日志与下载器
    val cacheGroup: String
    val cacheLimitTitle: String
    val cacheLimitSubtitle: String
    val cacheDirTitle: String
    val cacheDirPickerTitle: String
    val cacheDirPendingRestart: String
    val cacheCancelRelocation: String
    val cacheDirAlreadyActiveToast: String
    val cacheDirChangedToast: String
    val cacheRelocationCancelledToast: String
    val cacheUsedSpaceTitle: String
    val cacheClearTitle: String
    val cacheClearConfirmMessage: String
    val cacheNothingToClearToast: String
    val cacheErrorNotExist: String
    val cacheErrorNested: String
    val cacheErrorCreateFailed: String
    val cacheErrorNotWritable: String
    val cacheErrorDiskFull: String
    val logFileTitle: String
    val logOpenDirButton: String
    val logOpenDirFailedToast: String
    val downloadPickerTitle: String
    val downloadScanPickerTitle: String
    val downloadScanEmptyToast: String
    val downloaderDirUnavailable: String
    val downloaderTaskFailedFallback: String
    val downloaderNetworkRetry: String

    // MPV 音频设备、频谱与播放提示
    val audioDevicePanelTitle: String
    val audioDeviceCloseDesc: String
    val audioDeviceNoneDetected: String
    val audioDeviceSystemDefault: String
    val audioDeviceOpenPanelTooltip: String
    val audioDeviceDisconnectedToast: String
    val audioDeviceSwitchFailedToast: String
    val audioDeviceBusyToast: String
    val exclusiveOutputTitle: String
    val exclusiveOutputSubtitle: String
    val exclusiveOutputFallbackToast: String
    val dlnaDeviceSectionTitle: String
    val dlnaScanning: String
    val dlnaSearchingLan: String
    val dlnaNoDeviceFound: String
    val dlnaCastingStatus: String
    val dlnaFirewallBlockedToast: String
    val playbackComponentUnavailable: String
    val playbackTrackUnavailable: String
    val playbackNoPluginForPlatform: String
    val playbackStoppedConsecutiveFailures: String
    val spectrumUnsupported: String
    val volumeMuteDesc: String
    val volumeUnmuteDesc: String
    val qualityYes: String
    val qualityNo: String
    val qualityStreamSection: String
    val qualityOutputSection: String
    val qualityOutputFormatLabel: String
    val qualityResampledLabel: String

    // 桌面 WebView 登录、识曲录音与原生插件宿主
    val webLoginBrowserNotFound: String
    val webLoginPortAllocFailed: String
    val webLoginTempDirFailed: String
    val webLoginWindowStartFailed: String
    val webLoginCommTimeout: String
    val webLoginWindowOpened: String
    val webLoginWindowGuide: String
    val webLoginReopenButton: String
    val cookieLoginPlaceholder: String
    val kugouPhoneSyncingProfile: String
    val kugouLoginSuccessTitle: String

    val recognitionMicUnavailableTitle: String
    val recognitionMicPermissionDesktopHint: String
    val recognitionStartButton: String
    val recognitionModePlaybackDesktop: String
    val recognitionPlaybackSubtitleDesktop: String
    val recognitionMicSubtitleDesktop: String
    val recognitionExclusiveBlockedTooltip: String
    val recognitionEngineFailedLogHint: String
    val recognitionPlaybackSilentDesktop: String
    val recognitionMicSilentDesktop: String
    val recognitionPlaybackRecorderFailedDesktop: String
    val recognitionMicRecorderFailedDesktop: String
    val recognitionHistoryDeleteAction: String
    val recognitionCaptureUnsupported: String
    val recognitionMicNoPermission: String
    val recognitionMicBusy: String
    val recognitionMicNoneAvailable: String
    val recognitionAfpEngineUnavailable: String
    val recognitionAfpEngineTimeout: String
    val recognitionAfpEngineLoadFailed: String

    val pluginNativeBadge: String
    val pluginDynamicBackdropTitle: String
    val pluginDynamicBackdropUnused: String
    val pluginAllowNativeTitle: String
    val pluginAllowNativeSubtitle: String
    val pluginAllowNativeDialogTitle: String
    val pluginAllowNativeDialogMessage: String
    val pluginNativeReasonSafeMode: String
    val pluginNativeReasonNotAllowed: String
    val pluginNativeCrashReason: String
    val pluginNativeLoadFailed: String
    val pluginNativeInvalidDir: String
    val pluginNativeMissingMain: String
    val pluginNativeUnloaded: String

    // 文件对话框、联动弹窗及各页面桌面端补充
    val pickMusicFolderTitle: String
    val pickAudioFilesTitle: String
    val pickCoverImageTitle: String
    val pickPlaylistCoverTitle: String
    val pickFontFilesTitle: String
    val pickSkinFileTitle: String
    val exportThemeTitle: String
    val pickPluginFileTitle: String
    val exportPluginTitle: String
    val pickLxScriptTitle: String
    val importLyricFilterTitle: String
    val exportLyricFilterTitle: String
    val pickExcludedFolderTitle: String
    val saveCoverImageTitle: String
    val saveShareImageTitle: String
    val revealInFileManager: String
    val fileNotFoundOrCannotOpen: String
    val saveAsAction: String
    val copyImageAction: String
    val imageCopiedToast: String
    val imageLoadInvalidOrTooLarge: String
    val imageReadUnsupportedFormat: String
    val imageProcessFailed: String

    val lanLinkStatusTitle: String
    val lanLinkPairNewDeviceButton: String
    val lanLinkPairedBadge: String
    val lanLinkPairInstructions: String
    val lanLinkRefreshCodeButton: String
    val realIpConfigButton: String
    val realIpDialogTitle: String
    val realIpDialogPrompt: String
    val realIpDialogInvalid: String
    val realIpDialogPlaceholder: String
    val unmConfigButton: String
    val unmDialogTitle: String
    val unmDialogPrompt: String
    val unmDialogPlaceholder: String
    val unmNotConfigured: String

    val lxPickFileButton: String
    val lxPasteImportButton: String
    val fontGlobalTitle: String
    val fontGlobalSubtitle: String
    val fontPerRoleSubtitle: String
    val fontImportedTitle: String
    val fontImportedSubtitle: String
    val fontEmptyList: String
    val fontNoSearchMatch: String
    val fontNoneImportedToast: String
    val fontSearchPlaceholder: String
    val fontDeleteDesc: String
    val themeCustomTooltip: String
    val themeCustomEditTooltip: String
    val themeColorHexLabel: String
    val updateViewNewVersionButton: String
    val updateReleaseLinkCopiedToast: String
    val updateOpenBrowserFallbackToast: String

    val nowPlayingTitle: String
    val showNowPlayingTooltip: String
    val hideNowPlayingTooltip: String
    val closeNowPlayingDesc: String
    val prevArtistDesc: String
    val nextArtistDesc: String
    val scrollLeftDesc: String
    val scrollRightDesc: String
    val showMoreLyricsAction: String
    val sleepTimerCustomPlaceholder: String
    val playerButtonsLeftSlot: String
    val playerButtonsRightSlot: String

    val localBindFolderOptional: String
    val localBindFolderHint: String
    val localEmptyTracksAllHint: String
    val localEmptyTracksPlaylistHint: String
    val localEmptyLibraryDesktopHint: String
    val localDbFailedHint: String
    val localDbFailedCheckLogs: String
    val localScanAutoOnStartup: String
    val localScanExcludedTitle: String
    val localScanExcludedEmpty: String
    val localScanNowButton: String
    val localMatchTitle: String
    val localMatchChangeAction: String
    val localMatchFixAction: String
    val localMatchDetachAction: String
    val localMatchStatePending: String
    val localMatchStateAuto: String
    val localMatchStateManual: String
    val localMatchStateNotFound: String
    val localMatchStateDetached: String
    val localMatchSearchFailed: String
    val localMatchNoResults: String
    val localTagYearPlaceholder: String
    val localTagTrackNumPlaceholder: String
    val localTagEmbeddedLyricsLabel: String
    val localTagUnsupportedRead: String
    val localTagSaveFailedReadOnly: String

    val cloudUploadTooltip: String
    val cloudUploadSongButton: String
    val cloudUploadFolderButton: String
    val cloudUploadNoAudioFiles: String
    val cloudUploadAllAlreadyQueued: String
    val cloudUploadQueueHeader: String
    val cloudUploadStatusQueued: String
    val cloudUploadStatusChecking: String
    val cloudUploadStatusPreparing: String
    val cloudUploadStatusPublishing: String
    val cloudUploadStatusSucceeded: String
    val cloudUploadStatusFailed: String

    val downloadsTabAll: String
    val downloadsPanelTitle: String
    val downloadsPanelCloseDesc: String
    val downloadsCancelAll: String
    val downloadsSkippedExisting: String
    val downloadsTooltipDownloaded: String

    val chatSelectConversationTitle: String
    val chatSelectConversationSubtitle: String
    val chatInputPlaceholderDesktop: String
    val chatLoadAllDone: String
    val chatPlayThisSongBadge: String

    val shareSelectLyricsHint: String
    val shareSectionType: String
    val shareSectionStyle: String
    val shareSectionBackground: String
    val shareSectionAspectRatio: String
    val shareSectionQrCode: String
    val shareSectionLyricFont: String
    val shareSectionFontSize: String
    val shareSectionFontWeight: String
    val shareSectionAlign: String
    val shareBgAuto: String
    val shareBgBlurCover: String

    val searchEmptyHintDesktop: String
    val searchLocalHintDesktop: String
    val searchLocalEmptyDesktop: String
    val listenTogetherEmptyQueueDesktop: String
    val listenTogetherInviteCopied: String
    val playlistHeaderTitle: String
    val playlistHeaderAlbum: String
    val playlistHeaderAdded: String
    val playlistHeaderDuration: String
    val playlistSortAsc: String
    val playlistSortDesc: String
    val playlistSortByHeader: String
    val playlistLocalFallbackTag: String
    val playlistLocalDefaultName: String

    // 参数化文案构建函数
    fun messagesButtonTooltip(unreadCount: Int): String
    fun downloadsProgressTooltip(percent: Int): String
    fun shortcutExitSuffix(title: String): String
    fun shortcutReturnSuffix(title: String): String
    fun localFolderSubtitle(count: Int): String
    fun localArtistSubtitle(count: Int): String
    fun localAlbumSubtitle(artist: String): String
    fun trayTooltipPlaying(trackText: String): String
    fun trayHeaderPlaying(trackText: String): String
    fun hotkeyConflictReassigned(comboLabel: String, actionLabel: String): String
    fun settingsSearchResultCount(count: Int): String
    fun nowPlayingCardsCollapsed(visible: Int, total: Int): String
    fun titleBarButtonsCollapsed(visible: Int, total: Int): String
    fun libraryShortcutsCollapsed(visible: Int, total: Int): String
    fun accountNeteaseSwitchedToast(name: String): String
    fun accountNeteaseLoggedOutToast(name: String): String
    fun accountKugouSwitchedToast(name: String): String
    fun accountKugouLoggedOutToast(name: String): String
    fun crossfadeSeconds(secondsText: String): String
    fun cacheRelocating(copied: String, total: String): String
    fun cacheDirChangeFailedToast(reason: String): String
    fun cacheUsageSummary(total: String, audio: String, image: String, lyrics: String, metadata: String): String
    fun cacheClearedToast(sizeText: String): String
    fun cacheErrorCopyFailed(reason: String): String
    fun downloadScanCompletedToast(count: Int): String
    fun downloaderSingleCompleted(songName: String): String
    fun downloaderSingleSkipped(songName: String): String
    fun downloaderSingleFailed(songName: String, reason: String): String
    fun downloaderBatchCompleted(label: String, failedCount: Int): String
    fun audioDeviceSystemDefaultWithAo(ao: String): String
    fun audioDeviceCurrentLabel(description: String): String
    fun dlnaCastFailed(title: String, reason: String): String
    fun playbackTrackNoSource(title: String): String
    fun playbackTrackCopyrightOrVip(title: String): String
    fun webLoginLaunchFailed(reason: String): String
    fun kugouWelcomeUser(name: String): String
    fun recognitionPlaybackListening(progress: String): String
    fun pluginDynamicBackdropActive(pluginName: String, backdropName: String): String
    fun pluginPageRenderError(reason: String): String
    fun pluginNativeCrashNotice(pluginName: String): String
    fun pluginNativeReadFailed(reason: String): String
    fun pluginNativeApiMismatch(required: String, hostMajor: Int): String
    fun pluginNativeHashMismatch(jarName: String): String
    fun pluginNativeNotImplementing(className: String): String
    fun pluginNativeClassNotFound(className: String): String
    fun pluginNativeMissingNoArgCtor(className: String): String
    fun pluginNativeInstantiateFailed(className: String, reason: String): String
    fun pluginNativeTimeout(label: String, seconds: Long): String
    fun pluginNativeCallFailed(label: String, reason: String): String
    fun pluginNativeCallError(label: String, reason: String): String
    fun pluginNativeAutoDisabled(maxErrors: Int, reason: String): String
    fun pluginNativeBackdropStalled(id: String): String
    fun pluginNativeMissingPermission(permKey: String): String
    fun savedCoverToFileToast(fileName: String): String
    fun savedToFileToast(fileName: String): String
    fun exportedToFileToast(fileName: String): String
    fun lanLinkPairedCountSubtitle(count: Int): String
    fun lanLinkPairCountdown(seconds: Int, attempts: Int): String
    fun lxExpandRemaining(hiddenCount: Int): String
    fun fontImportedPartialToast(imported: Int, failed: Int, reason: String): String
    fun appVersionDev(version: String): String
    fun appVersionRelease(version: String, prerelease: Boolean): String
    fun appVersionUpdateAvailable(currentLabel: String, newVersion: String, prerelease: Boolean): String
    fun sleepTimerMinutes(minutes: Int): String
    fun sleepTimerRangeHint(maxMinutes: Int): String
    fun playerButtonsConfiguring(slotLabel: String): String
    fun localPlaylistNameDefaultPlaceholder(folderName: String): String
    fun localRemovePlaylistConfirm(name: String): String
    fun localScanExcludedCount(count: Int): String
    fun localScanSecondsShort(sec: Int): String
    fun localScanProgress(done: Int, total: Int): String
    fun localScanShortProgress(done: Int, total: Int): String
    fun cloudUploadProgressTooltip(percent: Int): String
    fun cloudUploadEnqueuedPartial(enqueued: Int): String
    fun cloudUploadEnqueuedAll(enqueued: Int): String
    fun cloudUploadSummary(succeeded: Int, total: Int, failed: Int): String
    fun cloudUploadStatusUploading(percent: Int): String
    fun cloudUploadBatchFinished(succeeded: Int, failed: Int): String
    fun downloadsFinishedCount(finished: Int, total: Int): String
    fun downloadsEmptyFilter(filterLabel: String): String
    fun chatLoadedCount(count: Int): String
    fun shareSelectLyricsProgress(selected: Int, max: Int): String
    fun shareBgCoverColor(index: Int): String
    fun playlistMoreOptionsForTrack(title: String): String

    // 浏览模块补充：艺人页
    val artistTabAbout: String
    val artistKugouDownloadUnsupportedToast: String
    val artistPlayHotSongsDesc: String
    fun artistFansCount(countText: String): String
    val artistBlockAction: String
    val artistSimilarArtistsTitle: String

    // 浏览模块补充：歌单页与歌单弹窗
    fun deletePlaylistConfirmMessage(name: String): String
    val copyFailedToast: String
    val playlistNameAndDetailsTitle: String
    val playlistPickedFromSongsHint: String
    val refreshBatchAction: String
    val playlistRecommendedForYouLabel: String
    val playlistPrivateLabel: String
    val playlistPublicLabel: String
    val shuffleOnToast: String
    val shuffleOffToast: String
    fun resourceCollectAction(label: String): String
    fun resourceUncollectAction(label: String): String
    fun resourceCommentsDesc(label: String): String
    fun copyResourceLinkAction(label: String): String
    val searchInPlaylistDesc: String
    val playlistNewCoverDesc: String
    fun playlistNameCounterLabel(length: Int, max: Int): String
    val playlistIntroLabel: String
    val addMusicIdleHint: String
    val noSelfCreatedPlaylistsHint: String
    val alreadyInPlaylistDesc: String
    val noMatchingPlaylistsHint: String
    val noPlaylistFoundHint: String
    fun collectJoinedSectionLabel(count: Int): String
    val collectOtherPlaylistsLabel: String
    fun collectSaveChangesAction(count: Int): String
    val collectJoinedStateDesc: String
    val collectNotJoinedStateDesc: String
    val collectLikedAddedMessage: String
    val collectChangeAction: String
    val addToLikedSongsAction: String
    val addToMyFavoritesAction: String

    // 浏览模块补充：首页与每日推荐
    fun homePlayTitleDesc(title: String): String
    val collectPlaylistAction: String
    val homePrevPageDesc: String
    val homeNextPageDesc: String
    fun dailyLikedManyToast(count: Int): String
    val dailyFeaturedLabel: String
    fun dailyPickedTodayText(count: Int): String
    val dailyPickingSongsText: String
    val dailyLoadFailedRetryText: String
    val dailyPrevSourceDesc: String
    val dailyNextSourceDesc: String
    val dailySelectStyleDialogTitle: String
    val dailyNoMatchingStyleTags: String
    val dailyCalendarPrevMonthDesc: String
    val dailyCalendarNextMonthDesc: String
    val dailyLoginRequiredNetease: String
    val dailyHistoryEmptyRecords: String
    fun dailyAddedPlayNextToast(count: Int): String
    val dailyStyleSearchHint: String
    val categoryEmptyPlaylistsHint: String

    // 浏览模块补充：播客
    val radioFetchingRangeText: String
    val radioBatchSelectAction: String
    val radioRangeSelectAction: String
    fun radioConfirmSelectedCount(count: Int): String
    val radioOldestFirstLabel: String
    val radioNewestFirstLabel: String
    val radioRangeStartLabel: String
    val radioRangeEndLabel: String
    val radioSubsEmptyHint: String
    val radioMultiSelectEpisodesAction: String

    // 浏览模块补充：音乐库、搜索与曲目菜单
    val pinPlaylistAction: String
    val localAllTracksName: String
    val heartModeNoCloudInfoToast: String
    val playCloudSongFirstToast: String
    val searchRecentHeader: String
    val clearRecentSearchesAction: String
    fun searchSongEntrySubtitle(artists: String): String
    val resolvingLinkText: String
    fun tapToOpenTypeText(typeLabel: String): String
    val viewArtistAction: String
    val openArtistAction: String
    val unfollowAction: String
    val openRadioAction: String
    val unsubscribeAction: String
    val viewAlbumAction: String
    val clearSearchDesc: String
    fun librarySongCountQuota(total: Int, used: String, max: String): String
    val librarySearchPlaceholder: String
    fun noContentForQueryText(query: String): String
    val loginToViewPlaylistsTitle: String
    val loginToViewPlaylistsHint: String
    fun searchAlbumRowText(name: String, artist: String, count: Int): String
    fun searchArtistRowText(name: String, count: Int): String
    val searchNoResultsText: String
    fun searchNoResultsOnPlatform(platform: String): String

    // 浏览模块补充：其他还原项
    val lyricFilterClearCurrentList: String
    val accountMenuDesc: String
}
