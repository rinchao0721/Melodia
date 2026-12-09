package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.preferences.FullPlayerCard
import com.lin0721.linmusic.core.share.ShareCardKind
import com.lin0721.linmusic.core.share.ShareCardStyle

// 播放器全链路文案聚合，按子域拆分为控制核心、歌词、队列与定时、音频与设备、分享五部分
@Immutable
interface PlayerStrings {
    val core: PlayerCoreStrings
    val lyrics: PlayerLyricStrings
    val queue: PlayerQueueStrings
    val audio: PlayerAudioStrings
    val share: PlayerShareStrings
}

// 播控按钮、播放来源展示、歌曲百科/艺人卡、更多操作与播放器提示文案
@Immutable
interface PlayerCoreStrings {
    val playModeListLoop: String
    val playModeSingleLoop: String
    val playModeShuffle: String
    val shuffleDesc: String
    val repeatDesc: String
    val heartModeDesc: String
    val likeActionDesc: String
    val unlikeActionDesc: String
    val dislikeActionDesc: String
    val seekBack15Desc: String
    val seekForward15Desc: String
    val sleepTimerDesc: String
    val previousDesc: String
    val nextDesc: String
    val expandFullscreenDesc: String
    val collapseSidebarDesc: String
    val fullscreenLyricsDesc: String
    val moreDesc: String
    val queueDesc: String
    val shareDesc: String
    val commentsDesc: String
    val connectDeviceDesc: String
    val switchFmModeDesc: String
    val subscribeRadioDesc: String
    val unsubscribeRadioDesc: String

    val fmOnlyDislikeToast: String
    val artistNotFoundToast: String
    val albumNotFoundToast: String
    val usbExclusiveSpeedUnsupportedToast: String
    val toastIncompleteDownloadSongInfo: String
    val toastNoSimilarToInsert: String
    val toastUnavailableInLocalMode: String

    // 播放引擎错误、网络守卫与解码组件提示
    val noResumableTrackError: String
    val pausedDueToWifiOnlyToast: String
    val switchedToMobileDataToast: String
    val blockedOnMobileWifiOnlyToast: String
    val heartModeFallbackToast: String
    val fallbackFailedTrialOnlyToast: String
    val noPlayableSourceForPlatform: String
    val offlineNoCachedSongsToast: String
    val cannotGetSongUrlError: String
    val loginNeteaseFirstToast: String
    val heartModeNeteaseOnlyToast: String
    val heartModeEnabledToast: String
    val heartModeFetchFailedToast: String
    val heartModeLikedOnlyToast: String
    val trackUnplayableAutoSkippedToast: String
    val playerErrorFormatUnsupported: String
    val playerErrorDecoderLowerQualityHint: String
    val playerErrorConsecutiveFailures: String
    val ffmpegCreateDirFailed: String
    val ffmpegChecksumFailed: String
    val ffmpegInstalledFallback: String
    val ffmpegNetworkError: String
    val ffmpegWriteFileFailed: String

    // 信息卡片编辑与卡片标题
    val editCardsButton: String
    val editCardsTitle: String
    val editCardsDragHint: String
    val cardLyrics: String
    val cardCommentsPreview: String
    val cardSongDetail: String
    val cardMusicMemory: String
    val cardAboutArtist: String
    val cardArtistAlbums: String
    val cardSimilarArtists: String

    // 播放来源展示与容器回退名
    val playingFromNowPlaying: String
    val playingFromPrefix: String
    val playingFromPodcastPrefix: String
    val playingFromPlaylistPrefix: String
    val sourceSearch: String
    val sourceDailyRecommend: String
    val sourceDailyHistory: String
    val sourceHeartMode: String
    val sourcePersonalFm: String
    val sourceStyleMix: String
    val sourcePodcastFallback: String
    val containerPodcast: String
    val containerAlbum: String
    val containerPlaylist: String
    val containerRank: String

    // 歌曲更多操作弹窗
    val localTrackLimitedHint: String
    val unknownAlbum: String
    val collectToPlaylist: String
    val enableHeartMode: String
    val disableHeartMode: String
    val startSimilarRoaming: String
    val insertSimilarTrack: String
    val listenTogether: String
    val downloadEpisode: String
    val miniPlayerLyricsToggle: String
    val dynamicCoverToggle: String
    val mvBackgroundToggle: String

    // 歌曲百科、回忆坐标与关于艺人
    val songDetailTitle: String
    val detailGenre: String
    val detailAlbum: String
    val detailLanguage: String
    val detailPublishTime: String
    val detailEntertainment: String
    val detailAwards: String
    val detailCredits: String
    val musicMemoryTitle: String
    val musicMemoryMomentJoiner: String
    val musicMemoryMomentPrefix: String
    val musicMemoryFirstHeardSuffix: String
    val musicMemorySinceThenPrefix: String
    val musicMemoryPlayedTotalPrefix: String
    val creditsSheetTitle: String
    val similarArtistsTitle: String
    val aboutArtistTitle: String
    val artistFansFallback: String
    val followButton: String
    val followedButton: String
    val viewMoreAction: String
    val collapseAction: String
    val moreAlbumsDefaultTitle: String

    fun playModeLabel(mode: PlayMode): String
    fun fmModeChipLabel(modeName: String): String
    fun fullPlayerCardTitle(card: FullPlayerCard): String
    fun toastAddedToDownloadQueue(qualityName: String): String
    fun toastInsertedSimilarSong(songName: String): String
    fun albumInfoRow(albumName: String): String
    fun artistInfoRow(artist: String): String
    fun switchFmModeItem(modeName: String): String
    fun defaultQualitySubtitle(qualityName: String): String
    fun detailAwardTotal(total: Int): String
    fun musicMemoryPlayCountUnit(count: Int): String
    fun musicMemorySentenceEnd(analogy: String): String
    fun artistFansCount(count: Long): String
    fun artistMoreAlbumsTitle(artistName: String): String
    fun sourceUnreachableMessage(host: String): String
    fun sourceUnreachableAutoSkippedToast(unreachableMessage: String): String
    fun ffmpegSizeMismatch(expectedBytes: Long, actualBytes: Long): String
    fun ffmpegDownloadFailed(reason: String): String
    fun ffmpegInstallFailed(reason: String): String
}

// 播放器歌词界面与全屏歌词设置弹层文案
@Immutable
interface PlayerLyricStrings {
    val pureMusicShort: String
    val pureMusicEnjoy: String
    val noLyrics: String
    val backToLyrics: String
    val lyricsPreviewTitle: String
    val showLyricsButton: String
    val exitFullscreenDesc: String
    val collapseLyricsDesc: String
    val seekHereDesc: String
    val shareLyricsDesc: String
    val lyricSettingsDesc: String
    val moreOptionsDesc: String
    val songCopyLabel: String
    val artistCopyLabel: String

    val fullscreenSettingsTitle: String
    val tabLayout: String
    val tabEffects: String
    val tabInterface: String
    val fontSizeLabel: String
    val lineSpacingLabel: String
    val translationSpacingLabel: String
    val spacingNarrow: String
    val spacingWide: String
    val alignLabel: String
    val alignLeft: String
    val alignCenter: String
    val alignRight: String
    val secondaryTextLabel: String
    val secondaryTranslation: String
    val secondaryRoma: String
    val secondaryOriginalOnly: String

    val sourceNeteaseTitle: String
    val sourceNeteaseSubtitle: String
    val sourceQqTitle: String
    val sourceQqSubtitle: String
    val sourceAmllTitle: String
    val sourceAmllSubtitle: String
    val wordGlowTitle: String
    val wordGlowSubtitle: String
    val springLyricsTitle: String
    val springLyricsSubtitle: String
    val autoHideTitle: String
    val autoHideSubtitle: String
    val firstLineCenterTitle: String
    val firstLineCenterSubtitle: String
    val keepScreenOnTitle: String
    val keepScreenOnSubtitle: String

    val badgeRomaPrimary: String
    val badgeTranslationPrimary: String
    val badgeSecondaryChar: String

    val statusBarLyricChannelName: String
    val statusBarLyricChannelDesc: String
    val floatingResizeDesc: String
    val floatingPlayDesc: String
    val floatingPauseDesc: String
    val floatingLockDesc: String
    val floatingSettingsDesc: String
    val floatingCloseDesc: String

    fun unavailableSuffix(label: String): String
}

// 播放队列、私人FM模式选择与睡眠定时器文案
@Immutable
interface PlayerQueueStrings {
    val queueTitle: String
    val reverseOrderDesc: String
    val clearQueueDesc: String
    val clearQueueDialogTitle: String
    val clearQueueDialogMessage: String
    val clearQueueConfirmYes: String
    val sectionPlayed: String
    val sectionNowPlaying: String
    val sectionUpNext: String
    val queueModeRoaming: String
    val queueModeHeart: String
    val exitPersonalFm: String
    val exitRoaming: String
    val exitHeartMode: String
    val timerShortcut: String
    val jumpToSourceDesc: String

    // 私人FM模式弹层
    val fmSheetTitle: String
    val fmSheetSubtitle: String
    val fmGroupRecommend: String
    val fmGroupScene: String
    val fmSelectedDesc: String

    // 睡眠定时器
    val sleepTimerTitle: String
    val timerOff: String
    val timer10Min: String
    val timer15Min: String
    val timer30Min: String
    val timer45Min: String
    val timer1Hour: String
    val customTimeOption: String
    val customTimerTitle: String
    val unitHour: String
    val unitMinute: String
    val deltaMinus15Min: String
    val deltaPlus15Min: String
    val deltaPlus30Min: String
    val deltaMinus1Hour: String
    val deltaPlus1Hour: String
    val resetButton: String
    val selectTimePrompt: String

    fun queueTotalCount(count: Int): String
    fun shuffleSourceHeader(playContext: String?): String
    fun queueModePersonalFm(modeName: String): String
    fun fmModeName(mode: PersonalFmMode): String
    fun fmModeDescription(mode: PersonalFmMode): String
    fun fromSourceLabel(sourceLabel: String): String
    fun sleepTimerActiveTitle(remaining: String): String
    fun startCustomTimer(hours: Int, minutes: Int): String
}

// 音质详情、播放来源标签、播客倍速与输出设备/投屏文案
@Immutable
interface PlayerAudioStrings {
    val qualityDetailTitle: String
    val channelMono: String
    val channelStereo: String
    val labelSource: String
    val labelDetectedTier: String
    val labelApiTier: String
    val labelCodec: String
    val labelSampleRate: String
    val labelBitDepth: String
    val labelBitrate: String
    val labelChannels: String
    val labelOutputDevice: String

    val sourceNeteaseShort: String
    val sourceKugouShort: String
    val sourceQqShort: String
    val sourceOfficialFallback: String
    val sourceCommunityFallback: String
    val sourceLocal: String
    val sourceCache: String

    val selectPlaybackQualityTitle: String
    val pickQualityButton: String
    val podcastSpeedTitle: String
    val podcastSpeedSubtitle: String
    val podcastSpeedReset: String
    val speedSlow: String
    val speedNormal: String
    val speedSlightlyFast: String
    val speedEfficient: String
    val speedFast: String
    val speedUltra: String

    // 输出设备与投屏/远程控播
    val deviceTypeSpeaker: String
    val deviceTypeBluetooth: String
    val deviceTypeWired: String
    val deviceTypeUsb: String
    val deviceTypeGeneric: String
    val connectDeviceTitle: String
    val currentOutputDeviceGroup: String
    val statusPlaying: String
    val deviceVolumeTitle: String
    val thisDeviceTitle: String
    val statusOutputting: String
    val otherDevicesGroup: String
    val lanLinkedDeviceSubtitle: String
    val switchToThisDeviceSubtitle: String
    val connectingEllipsis: String
    val notOnCurrentNetwork: String
    val sameWifiLanRequiredToast: String
    val addNewDeviceTitle: String
    val dlnaSectionTitle: String
    val refreshDlnaDesc: String
    val dlnaSameWifiHint: String
    val dlnaConnectingStatus: String
    val dlnaDeviceFallback: String
    val peerVolumeTitle: String
    val dlnaSkipFormatToast: String
    val remoteLocalSongUnsupportedToast: String
    val remoteHeartModeUnsupportedToast: String

    val outputDeviceUnknown: String
    val outputDeviceThisPhone: String
    val outputDeviceBluetooth: String
    val outputDeviceWired: String
    val outputDeviceUsbHeadset: String
    val outputDeviceUsbAudio: String
    val usbFallbackNoPermission: String
    val usbFallbackNotSupported: String
    val usbFallbackOpenFailed: String

    fun channelCount(count: Int): String
    fun sourceCommunityWithName(name: String): String
    fun currentQualityLabel(qualityName: String): String
    fun playbackSpeedLabel(speedText: String): String
    fun speedPresetDescription(tenth: Int): String
    fun dlnaPlayingOnDevice(deviceName: String): String
    fun deviceTypeOutputting(deviceType: String): String
    fun dlnaDowngradedToast(qualityName: String): String
    fun dlnaCannotConnect(deviceName: String): String
    fun dlnaTakenOver(deviceName: String): String
    fun dlnaDisconnected(deviceName: String): String
    fun usbFallbackUnsupportedFormat(rateText: String): String
}

// 歌词与歌曲分享卡片选择、编辑与导出文案
@Immutable
interface PlayerShareStrings {
    val lyricSelectTitle: String
    val continueButton: String
    val savedToGalleryToast: String
    val saveFailedToast: String
    val generateImageFailedToast: String
    val noStoragePermissionToast: String
    val shareImageChooserTitle: String

    val copyLinkChip: String
    val linkCopiedToast: String
    val qrCodeChip: String
    val lyricFontChip: String
    val editLyricsChip: String
    val saveImageButton: String
    val sentToPrefix: String
    val sentRecipientFallback: String
    val goToChatAction: String
    val autoBackgroundDesc: String
    val blurCoverDesc: String
    val sendToFriendsHeader: String
    val friendFallback: String
    val moreFriendsDesc: String
    val moreFriendsButton: String

    val fontSheetTitle: String
    val fontOptionFamily: String
    val fontOptionSize: String
    val fontOptionWeight: String
    val fontOptionAlign: String
    val fontDefault: String
    val fontSansSerif: String
    val fontSerif: String
    val fontMonospace: String
    val fontCursive: String
    val weightRegular: String
    val weightMedium: String
    val weightBold: String
    val weightBlack: String

    val kindSong: String
    val kindLyric: String
    val kindPlaylist: String
    val kindAlbum: String
    val kindArtist: String
    val styleCover: String
    val styleVinyl: String
    val styleClassic: String
    val styleAurora: String
    val stylePoster: String
    val styleSnapshot: String
    val styleScroll: String
    val styleList: String
    val styleStack: String
    val styleArtistPoster: String
    val colorBlack: String
    val colorNeteaseRed: String
    val colorNavyBlue: String
    val colorCream: String
    val vinylNowPlayingHeader: String
    val shareMessageHumanLabel: String

    fun selectedLyricLinesCount(count: Int): String
    fun maxLinesSelectedToast(maxLines: Int): String
    fun lyricCardSubtitle(artist: String): String
    fun shareCardKindLabel(kind: ShareCardKind): String
    fun shareCardStyleLabel(style: ShareCardStyle): String
}
