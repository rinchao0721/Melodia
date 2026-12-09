package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable
import com.lin0721.linmusic.core.model.QualityBadge
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricAlign
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricSecondary
import com.lin0721.linmusic.core.plugin.PlayerLayoutArea
import com.lin0721.linmusic.core.plugin.PluginPermission
import com.lin0721.linmusic.core.preferences.PlayerButton

// 设置详情子页、弹层与插件管理文案聚合
@Immutable
interface SettingsDetailStrings {
    val qualitySources: SettingsQualitySourcesStrings
    val playbackDownload: SettingsPlaybackDownloadStrings
    val lyrics: SettingsLyricsStrings
    val networkStorage: SettingsNetworkStorageStrings
    val accountAbout: SettingsAccountAboutStrings
    val plugins: SettingsPluginStrings
}

// 音质与音源设置页、社区插件脚本导入文案
@Immutable
interface SettingsQualitySourcesStrings {
    // 音质设置页
    val wifiQualityTitle: String
    val mobileQualityTitle: String
    val downloadQualityTitle: String
    val downloadFallbackTitle: String
    val downloadFallbackSubtitle: String
    val showActualQualityTitle: String
    val showActualQualitySubtitle: String
    val showPlaybackSourceTitle: String
    val showPlaybackSourceSubtitle: String
    val showSongMaxQualityTitle: String
    val showSongMaxQualitySubtitle: String
    val showSongVipBadgeTitle: String
    val showSongVipBadgeSubtitle: String
    val wifiQualityPickerTitle: String
    val downloadQualityPickerTitle: String
    val mobileQualityPickerTitle: String

    // 音质名称与列表徽标
    val qualityStandard: String
    val qualityHigher: String
    val qualityExHigh: String
    val qualityLossless: String
    val qualityHiRes: String
    val qualitySurround: String
    val qualityImmersive: String
    val qualityDolby: String
    val qualityMaster: String
    val badgeStandard: String
    val badgeExHigh: String
    val badgeLossless: String
    val badgeHiRes: String
    val badgeSurround: String
    val badgeImmersive: String
    val badgeDolby: String
    val badgeMaster: String

    // 音源与社区插件（LX）设置页
    val multiPlatformSearchTitle: String
    val multiPlatformSearchSubtitle: String
    val autoFallbackTitle: String
    val autoFallbackSubtitle: String
    val communityPriorityTitle: String
    val communityPrioritySubtitle: String
    val pluginBeforeOfficialTitle: String
    val pluginBeforeOfficialSubtitle: String
    val enableCommunityPluginsTitle: String
    val enableCommunityPluginsSubtitle: String
    val noScriptsImportedHint: String
    val moveUpDesc: String
    val moveDownDesc: String
    val uninstallDesc: String
    val supportedPlatformsLabel: String
    val platformBadgeKuwo: String
    val platformBadgeKugou: String
    val platformBadgeQq: String
    val platformBadgeMigu: String
    val platformBadgeNetease: String
    val platformUnknown: String
    val pickScriptFileButton: String
    val pasteScriptImportButton: String
    val readFileFailedToast: String
    val importScriptFirstToast: String

    // 远程 UNM 服务与弹窗
    val enableRemoteUnmTitle: String
    val enableRemoteUnmSubtitle: String
    val remoteUnmUrlTitle: String
    val remoteUnmUrlUnconfigured: String
    val serverAutoModeTitle: String
    val serverAutoModeSubtitle: String
    val serverUrlDialogTitle: String
    val serverUrlDialogDesc: String
    val serverUrlPlaceholder: String
    val serverUrlTesting: String
    val serverUrlTestAction: String
    val serverUrlOk: String
    val serverUrlFailed: String
    val clearAction: String

    // LX 脚本导入、重名确认与多选弹窗
    val lxImportDialogTitle: String
    val lxImportDialogDesc: String
    val lxImportDialogPlaceholder: String
    val lxDownloadingRemote: String
    val lxValidatingSandbox: String
    val lxLoadingAndValidating: String
    val lxParseAndImportButton: String
    val duplicatePluginTitle: String
    val duplicateOverwriteButton: String
    val duplicateKeepCopyButton: String
    val scriptPickerTitle: String

    fun qualityDisplayName(quality: String): String
    fun qualityBadgeLabel(badge: QualityBadge): String
    fun pluginAuthorLabel(author: String): String
    fun readFileFailedWithReason(reason: String): String
    fun pluginImportSuccessToast(name: String): String
    fun pluginParseFailedToast(reason: String): String
    fun importExceptionToast(reason: String): String
    fun lxDownloadFailed(reason: String): String
    fun duplicatePluginMessage(name: String): String
    fun duplicateExistingVersion(version: String, author: String): String
    fun duplicateIncomingVersion(version: String, author: String): String
    fun duplicateOverwrittenToast(name: String): String
    fun duplicateAddedAsCopyToast(name: String): String
    fun scriptPickerSubtitle(count: Int): String
    fun scriptPickerImportButton(count: Int): String
    fun lxBatchSummary(imported: Int, duplicates: Int, failed: Int): String
}

// 播放、通知/播放页按钮布局、下载与 FFmpeg 设置文案
@Immutable
interface SettingsPlaybackDownloadStrings {
    // 播放设置
    val autoPlayRecommendTitle: String
    val autoPlayRecommendSubtitle: String
    val playWithOthersTitle: String
    val playWithOthersSubtitle: String
    val hardwareDecodeTitle: String
    val hardwareDecodeSubtitle: String
    val usbExclusiveTitle: String
    val usbExclusiveSubtitle: String
    val resumeAfterInterruptTitle: String
    val resumeAfterInterruptSubtitle: String
    val autoPlayOnStartupTitle: String
    val autoPlayOnStartupSubtitle: String
    val previousRestartsTrackTitle: String
    val previousRestartsTrackSubtitle: String
    val loudnessNormTitle: String
    val loudnessNormSubtitle: String
    val crossfadeTitle: String
    val crossfadeSubtitle: String
    val crossfadeDurationLabel: String
    val crossfadeShort: String
    val crossfadeLong: String
    val smartCrossfadeTitle: String
    val smartCrossfadeSubtitle: String
    val dynamicCoverTitle: String
    val dynamicCoverSubtitle: String
    val mvBackgroundTitle: String
    val mvBackgroundSubtitle: String
    val mvResolutionTitle: String
    val mvResolutionPickerTitle: String
    fun mvResolutionLabel(resolution: Int): String
    val mvDisplayModeTitle: String
    val mvDisplayModePickerTitle: String
    fun mvDisplayModeLabel(mode: String): String

    // 通知栏按钮与播放页按钮设置
    val notificationButtonsTitle: String
    val notificationButtonsSubtitle: String
    val onlyFixedNotificationButtons: String
    val fixedControlsGroupLabel: String
    val controlPrevious: String
    val controlPlayPause: String
    val controlNext: String
    val fixedBadge: String
    val priorityBadge: String
    val notificationExpandedOnlyDivider: String
    val tagOnlyPersonalFm: String
    val tagHiddenInPersonalFm: String
    val tagOnlyNormalSong: String
    val tagOnlyPodcast: String

    val playerButtonsTitle: String
    val playerButtonsSubtitle: String
    val leftSlotCandidatesTitle: String
    val rightSlotCandidatesTitle: String
    val actionRowButtonsTitle: String
    val displayOrderHint: String
    val noActionButtonsHint: String
    val visibilityShow: String
    val visibilityHide: String
    val playerButtonShuffle: String
    val playerButtonRepeat: String
    val playerButtonPlayMode: String
    val playerButtonHeartMode: String
    val playerButtonLike: String
    val playerButtonDislike: String
    val playerButtonSeekBack: String
    val playerButtonSeekForward: String
    val playerButtonSleepTimer: String
    val playerButtonDevice: String
    val playerButtonQuality: String
    val playerButtonShare: String
    val playerButtonQueue: String
    val playerButtonMore: String
    val playerButtonComments: String
    val playerButtonLyrics: String

    // FFmpeg 解码组件与下载设置
    val ffmpegTitle: String
    val ffmpegStatusNotInstalled: String
    val ffmpegDialogBody: String
    val ffmpegDialogStateNotInstalled: String
    val ffmpegCheckingRemote: String
    val ffmpegButtonChecking: String
    val ffmpegButtonCheckUpdate: String
    val ffmpegButtonUpdate: String
    val ffmpegUpdatedToast: String
    val ffmpegInstalledToast: String
    val ffmpegDeletedToast: String

    val downloadFolderUpdatedToast: String
    val downloadFolderReadFailedToast: String
    val downloadFolderNoAudioToast: String
    val streamCacheTitle: String
    val streamCacheSubtitle: String
    val downloadFolderTitle: String
    val customDirectoryLabel: String
    val scanDownloadedTitle: String
    val scanDownloadedScanning: String
    val scanDownloadedSubtitle: String
    val legacyMatchTitle: String
    val legacyMatchSubtitle: String
    val embedLyricsTitle: String
    val embedLyricsSubtitle: String
    val askDownloadQualityTitle: String
    val askDownloadQualitySubtitle: String
    val resetDownloadFolderTitle: String
    val resetDownloadFolderSubtitle: String
    val resetDownloadFolderToast: String

    fun notificationButtonsEnabledSummary(items: String): String
    fun notificationPriorityDivider(count: Int): String
    fun playerButtonsSummary(left: String, right: String): String
    fun playerButtonsToolsSuffix(actions: String): String
    fun playerButtonTitle(button: PlayerButton): String
    fun ffmpegSubtitle(status: String): String
    fun ffmpegStatusNotInstalledSized(size: String): String
    fun ffmpegStatusDownloading(percent: Int): String
    fun ffmpegStatusInstalled(version: String, size: String): String
    fun ffmpegUpdateAvailableSuffix(remoteVersion: String): String
    fun ffmpegStatusFailed(reason: String): String
    fun ffmpegDialogInstalledVersion(version: String, size: String): String
    fun ffmpegRemoteVersion(version: String, sizeText: String?): String
    fun ffmpegDirectoryCheckFailed(reason: String): String
    fun downloadScanSuccessToast(count: Int): String
}

// 歌词显示、悬浮歌词、外部歌词广播与歌词过滤文案
@Immutable
interface SettingsLyricsStrings {
    val alignLeft: String
    val alignCenter: String
    val alignRight: String
    val alignPickerTitle: String
    val fontSizeTitle: String
    val alignTitle: String
    val wordByWordGlowTitle: String
    val wordByWordGlowSubtitle: String
    val springLyricsTitle: String
    val springLyricsSubtitle: String
    val keepScreenOnTitle: String
    val keepScreenOnSubtitle: String

    // 桌面悬浮歌词
    val floatingEnableTitle: String
    val floatingEnableSubtitle: String
    val floatingLockTitle: String
    val floatingLockSubtitle: String
    val floatingShadowTitle: String
    val floatingShadowSubtitle: String
    val floatingBoldTitle: String
    val floatingBoldSubtitle: String
    val floatingSheetSize: String
    val floatingSheetPlayedColor: String
    val floatingSheetUnplayedColor: String
    val floatingSheetSecondary: String
    val floatingSheetAlign: String
    val floatingSheetBgOpacity: String
    val floatingSheetShadowAlpha: String
    val floatingSheetShadowBlur: String
    val floatingSheetShadowColor: String
    val floatingSecondaryNext: String
    val floatingSecondaryTranslation: String
    val floatingSecondaryRoma: String
    val floatingSecondaryNone: String
    val floatingAlignCenterShort: String
    val floatingBlurSharp: String
    val floatingIdleText: String
    val colorBlack: String
    val colorDarkGray: String
    val colorWhite: String
    val colorNeteaseRed: String
    val colorBlue: String
    val colorPurple: String
    val colorGreen: String
    val colorAmber: String
    val colorPink: String
    val colorCyan: String
    val colorTranslucentWhite: String
    val colorGray: String

    // 外部系统歌词协议
    val superLyricTitle: String
    val superLyricSubtitle: String
    val lyricInfoTitle: String
    val lyricInfoSubtitle: String
    val bluetoothLyricTitle: String
    val bluetoothLyricSubtitle: String
    val lyriconTitle: String
    val lyriconSubtitle: String
    val statusBarCapsuleTitle: String
    val statusBarCapsuleSubtitle: String
    val requiresAndroid16Toast: String
    val meizuStatusBarTitle: String
    val meizuStatusBarSubtitle: String

    // 歌词过滤与规则编辑弹层
    val filterEnableTitle: String
    val filterEnableSubtitle: String
    val editFilterRulesTitle: String
    val filterAmllTitle: String
    val filterAmllSubtitle: String
    val filterLocalTitle: String
    val filterLocalSubtitle: String
    val rulesSheetTitle: String
    val rulesSheetHint: String
    val tabKeywords: String
    val tabRegex: String
    val invalidRegexError: String
    val keywordInputPlaceholder: String
    val regexInputPlaceholder: String
    val addRuleButton: String
    val rulesEmpty: String
    val rulesNoMatch: String
    val removeRuleDesc: String
    val importFailedToast: String
    val importedToast: String
    val exportedToast: String
    val exportFailedToast: String
    val importButton: String
    val exportButton: String
    val clearAllButton: String

    fun fontSizeValue(sp: Int): String
    fun floatingPickerTitle(sheetTitle: String): String
    fun floatingSecondaryLabel(secondary: FloatingLyricSecondary): String
    fun floatingAlignLabel(align: FloatingLyricAlign): String
    fun floatingBlurLabel(blurDp: Int): String
    fun floatingColorLabel(hex: String): String
    fun filterRulesSummary(keywordCount: Int, regexCount: Int): String
    fun tabCountChip(label: String, count: Int): String
    fun importedWithSkippedToast(skipped: Int): String
}

// 网络、局域网联动与存储缓存清理文案
@Immutable
interface SettingsNetworkStorageStrings {
    // 网络与国内 IP
    val wifiOnlyTitle: String
    val wifiOnlySubtitle: String
    val mobileWarningTitle: String
    val mobileWarningSubtitle: String
    val useRealIpTitle: String
    val useRealIpSubtitle: String
    val realIpTitle: String
    val realIpSubtitle: String
    val realIpPlaceholder: String

    // 局域网联动
    val lanLinkTitle: String
    val lanLinkSubtitle: String
    val lanKeepaliveTitle: String
    val lanKeepaliveSubtitle: String
    val lanStatusTitle: String
    val lanReconnectButton: String
    val discoverDesktopTitle: String
    val discoverDesktopSubtitle: String
    val searchingButton: String
    val searchDevicesButton: String
    val rePairButton: String
    val pairButton: String
    val pairedDevicesTitle: String
    val noPairedDevicesSubtitle: String
    val pairedIdleStatus: String
    val unpairButton: String
    val pairDialogPrompt: String
    val pairCodePlaceholder: String
    val pairingButton: String
    val confirmPairButton: String
    val lanDiscoveryEmptyToast: String
    val lanPairFailedToast: String
    val lanPlaybackModeTitle: String
    val lanPlaybackModeSubtitle: String
    val lanSingleDeviceTitle: String
    val lanSingleDeviceSubtitle: String
    val lanIndependentTitle: String
    val lanIndependentSubtitle: String

    // 存储与缓存管理
    val unlimitedSize: String
    val clearAllTitle: String
    val clearAllSubtitle: String
    val clearAllConfirm: String
    val audioCacheTitle: String
    val audioCacheSubtitle: String
    val clearAudioCacheTitle: String
    val clearAudioCacheConfirm: String
    val videoCacheTitle: String
    val videoCacheSubtitle: String
    val clearVideoCacheTitle: String
    val clearVideoCacheConfirm: String
    val imageCacheTitle: String
    val imageCacheSubtitle: String
    val clearImageCacheTitle: String
    val clearImageCacheConfirm: String
    val logFilesTitle: String
    val logFilesSubtitle: String
    val clearLogFilesTitle: String
    val clearLogFilesConfirm: String
    val updateApkTitle: String
    val updateApkSubtitle: String
    val clearUpdateApkTitle: String
    val clearUpdateApkConfirm: String
    val otherTempTitle: String
    val otherTempSubtitle: String
    val clearOtherTempTitle: String
    val clearOtherTempConfirm: String
    val maxAudioCacheTitle: String
    val maxVideoCacheTitle: String
    val modifyButton: String
    val clearCacheAction: String
    val toastAllTempAndImageCleared: String
    val toastAudioCacheCleared: String
    val toastVideoCacheCleared: String
    val toastImageCacheCleared: String
    val toastLogFilesCleared: String
    val toastUpdateApkCleared: String
    val toastOtherTempCleared: String

    fun pairedConnectedStatus(syncStatus: String): String
    fun pairDialogTitle(deviceName: String): String
    fun currentLimitSubtitle(sizeText: String): String
    fun totalUsedSubtitle(sizeText: String): String
    fun clearTargetAction(title: String): String
}

// 多平台账号、关于、检查更新、日志诊断与开源致谢文案
@Immutable
interface SettingsAccountAboutStrings {
    // 酷狗平台与账号管理提示
    val enableKugouPlatformTitle: String
    val enableKugouPlatformSubtitle: String
    val kugouClientModeTitle: String
    val kugouModeLiteSubtitle: String
    val kugouModeStandardSubtitle: String
    val kugouModePickerTitle: String
    val kugouModeLiteOptionTitle: String
    val kugouModeLiteOptionDesc: String
    val kugouModeStandardOptionTitle: String
    val kugouModeStandardOptionDesc: String
    val toastDailySignInAlready: String
    val toastAvatarUpdated: String
    val toastProfileSaved: String
    val toastLoggedOutCurrent: String
    val toastLoginSuccess: String

    // 关于页、更新与诊断日志
    val appDisplayTitle: String
    val betaSuffix: String
    val checkUpdateTitle: String
    val checkUpdateSubtitle: String
    val autoCheckUpdateTitle: String
    val autoCheckUpdateSubtitle: String
    val prereleaseChannelTitle: String
    val prereleaseChannelSubtitle: String
    val aboutIntro: String
    val projectUrlTitle: String
    val qqGroupTitle: String
    val qqGroupCopiedToast: String
    val openSourceLicenseTitle: String
    val logLevelTitle: String
    val logLevelVerbose: String
    val logLevelStandard: String
    val logLevelCompact: String
    val logLevelErrorOnly: String
    val exportShareLogTitle: String
    val exportShareLogSubtitle: String
    val saveLogLocalTitle: String
    val saveLogLocalSubtitle: String
    val noDiagnosticLogsToast: String
    val logSavedToast: String
    val logSaveFailedToast: String
    val clearLogsTitle: String
    val clearLogsSubtitle: String
    val logClearedToast: String
    val logClearFailedToast: String
    val shareLogChooserTitle: String
    val shareLogEmailSubject: String
    val shareLogEmailBody: String
    val shareLogFailedToast: String

    // 更新横幅与弹窗
    val updateBannerSubtitle: String
    val updateEmptyNotes: String
    val updateManualGithubToast: String
    val updateGoDownload: String
    val updateIgnoreVersion: String
    val updateLater: String

    // 开源致谢
    val creditsIntro: String
    val creditNeteaseCloudMusicApi: String
    val creditApiEnhanced: String
    val creditKuGouMusicApi: String
    val creditQqMusicApi: String
    val creditMei: String
    val creditAmllDb: String
    val creditSPlayer: String
    val creditSpotify: String
    val creditNodeVibrant: String
    val creditSuperLyric: String
    val creditLyricInfo: String
    val creditLyricon: String
    val creditComposeMultiplatform: String
    val creditMedia3: String
    val creditMpv: String
    val creditMediaKit: String
    val creditJna: String
    val creditLibusb: String
    val creditTagLib: String
    val creditRetrofit: String
    val creditOkHttp: String
    val creditKoin: String
    val creditCoil: String
    val creditHaze: String

    fun toastDailySignInSuccess(point: Int): String
    fun toastSwitchedToAccount(name: String): String
    fun toastLoggedOutAccount(name: String): String
    fun qqGroupSubtitle(groupId: String): String
    fun logLevelSubtitle(levelLabel: String): String
    fun updateFoundTitle(version: String, betaSuffix: String): String
    fun creditDescription(projectName: String): String
}

// 插件管理区块、插件目录与插件页面文案
@Immutable
interface SettingsPluginStrings {
    val sectionTitle: String
    val sectionSubtitle: String
    val emptyInstalled: String
    val pluginPagesGroup: String
    val pluginCommandsGroup: String
    val playerLayoutsGroup: String
    val catalogTitle: String
    val cannotImportTitle: String
    val importingButton: String
    val importPluginButton: String

    // 插件回退、删除、权限预览与操作描述
    val rollbackTitle: String
    val rollbackConfirm: String
    val deletePluginTitle: String
    val rollbackActionDesc: String
    val pluginSettingsDesc: String
    val exportPluginDesc: String
    val deletePluginDesc: String
    val requiredPermissionsLabel: String
    val noPermissions: String
    val allowedDomainsLabel: String
    val warningNoteLabel: String
    val sandboxIsolationHint: String
    val upgradeButton: String
    val installAndEnableButton: String

    // 插件目录弹窗与插件页
    val catalogSearchPlaceholder: String
    val catalogCustomSourceBanner: String
    val catalogUrlLabel: String
    val catalogLoading: String
    val catalogEmpty: String
    val catalogNoMatches: String
    val collapseUrlButton: String
    val refreshButton: String
    val pageAllowButton: String
    val pageDenyButton: String

    // 插件目录校验与控制器消息
    val catalogInvalidJson: String
    val catalogUnsupportedPlatform: String
    val catalogPackageIdMismatch: String
    val catalogPackageVersionMismatch: String
    val catalogPackageKindMismatch: String
    val catalogCustomNativeRiskWarning: String
    val catalogNativeBadge: String
    val catalogActionUnavailable: String
    val catalogActionInstalled: String
    val catalogActionUpdate: String
    val catalogActionInstall: String
    val catalogEmptyResponse: String
    val catalogResponseTooLarge: String
    val catalogDownloadExceedsDeclared: String
    val catalogInvalidUrl: String
    val catalogRedirectNonHttps: String
    val catalogInvalidFormat: String
    val catalogNetworkError: String
    val catalogUrlMustBeHttps: String
    val catalogSizeMismatch: String
    val catalogChecksumFailed: String

    val ctrlOpenFileFailed: String
    val ctrlNoReadPermission: String
    val ctrlNativeNotEnabled: String
    val ctrlReadDownloadedFailed: String
    val ctrlRollbackRestartSuffix: String
    val ctrlRollbackFailed: String
    val ctrlInstallFailed: String
    val ctrlWriteLocationFailed: String
    val ctrlNoWritePermission: String
    val ctrlExportFailed: String
    val ctrlRiskNative: String
    val ctrlRiskNeteaseWrite: String

    val featEvents: String
    val statusInvalidManifest: String
    val statusMissingPermissions: String
    val statusDisabledDefault: String
    val statusRestartRequired: String
    val statusEnabled: String
    val statusRunning: String
    val statusStarting: String
    val layoutAutoOption: String
    val layoutDisabledOption: String
    val layoutBuiltinOption: String
    val activeBuiltinLayout: String

    fun playerLayoutRowTitle(areaLabel: String, optionLabel: String): String
    fun permissionLabel(permission: PluginPermission): String
    fun playerLayoutAreaLabel(area: PlayerLayoutArea): String
    fun rollbackMessage(name: String, previousVersion: String): String
    fun deletePluginMessage(name: String): String
    fun updateAvailableRowSubtitle(version: String): String
    fun versionUpgradeLabel(from: String, to: String): String
    fun versionLabel(version: String): String
    fun providesLabel(features: String): String
    fun addedPermissionItem(label: String): String
    fun moreItemsSummary(count: Int): String
    fun pageInvalidDescription(reason: String): String
    fun pluginSettingsTitle(name: String): String
    fun catalogPermissionCount(count: Int): String
    fun catalogServerStatus(code: Int): String
    fun catalogReadFailed(reason: String): String
    fun catalogDownloadFailed(reason: String): String
    fun ctrlRolledBack(version: String, restartSuffix: String): String
    fun ctrlUpgraded(name: String, restartSuffix: String): String
    fun ctrlInstalled(name: String, restartSuffix: String): String
    fun ctrlExported(name: String): String
    fun featPlayerLayouts(count: Int): String
    fun featPages(count: Int): String
    fun featAudioSources(count: Int): String
    fun featLyricsSources(count: Int): String
    fun featCommands(count: Int): String
    fun featSettings(count: Int): String
    fun featContentSources(count: Int): String
    fun featDownloadSources(count: Int): String
    fun featBackdrops(count: Int): String
    fun statusLoadFailed(reason: String): String
    fun statusRunningError(error: String): String
    fun activePluginLayout(pluginName: String): String
}
