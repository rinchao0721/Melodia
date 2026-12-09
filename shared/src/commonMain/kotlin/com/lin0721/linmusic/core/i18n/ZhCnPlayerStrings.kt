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

internal val ZhCnPlayerStrings: PlayerStrings = object : PlayerStrings {

    override val core: PlayerCoreStrings = object : PlayerCoreStrings {
        override val playModeListLoop = "列表循环"
        override val playModeSingleLoop = "单曲循环"
        override val playModeShuffle = "随机播放"
        override val shuffleDesc = "随机播放"
        override val repeatDesc = "循环模式"
        override val heartModeDesc = "心动模式"
        override val likeActionDesc = "喜欢"
        override val unlikeActionDesc = "取消喜欢"
        override val dislikeActionDesc = "不喜欢"
        override val seekBack15Desc = "快退 15 秒"
        override val seekForward15Desc = "快进 15 秒"
        override val sleepTimerDesc = "定时关闭"
        override val previousDesc = "上一首"
        override val nextDesc = "下一首"
        override val expandFullscreenDesc = "展开全屏"
        override val collapseSidebarDesc = "收回侧栏"
        override val fullscreenLyricsDesc = "全屏歌词"
        override val moreDesc = "更多"
        override val queueDesc = "播放队列"
        override val shareDesc = "分享"
        override val commentsDesc = "评论"
        override val connectDeviceDesc = "连接设备"
        override val switchFmModeDesc = "切换FM模式"
        override val subscribeRadioDesc = "订阅电台"
        override val unsubscribeRadioDesc = "取消订阅电台"

        override val fmOnlyDislikeToast = "仅私人 FM 支持不喜欢"
        override val artistNotFoundToast = "未找到歌手信息"
        override val albumNotFoundToast = "未找到专辑信息"
        override val usbExclusiveSpeedUnsupportedToast = "USB 独占输出开启时暂不支持倍速播放"
        override val toastIncompleteDownloadSongInfo = "歌曲信息不完整，无法下载"
        override val toastNoSimilarToInsert = "暂无相似歌曲可插播"
        override val toastUnavailableInLocalMode = "本地模式下不可用"

        override val noResumableTrackError = "没有可恢复的歌曲"
        override val pausedDueToWifiOnlyToast = "已为暂停播放（开启了“仅Wi-Fi联网播放”）"
        override val switchedToMobileDataToast = "已切换至移动网络播放"
        override val blockedOnMobileWifiOnlyToast = "当前处于移动网络，已开启“仅Wi-Fi下联网播放”"
        override val heartModeFallbackToast = "心动推荐获取失败，已按原队列播放"
        override val fallbackFailedTrialOnlyToast = "换源失败，当前仅可试听"
        override val noPlayableSourceForPlatform = "当前平台暂无可用播放源"
        override val offlineNoCachedSongsToast = "离线状态下没有可播放的已缓存歌曲"
        override val cannotGetSongUrlError = "无法获取该歌曲的播放链接"
        override val loginNeteaseFirstToast = "请先登录网易云账号"
        override val heartModeNeteaseOnlyToast = "仅网易云歌曲支持心动模式"
        override val heartModeEnabledToast = "已开启心动模式"
        override val heartModeFetchFailedToast = "获取心动推荐失败"
        override val heartModeLikedOnlyToast = "播放「我喜欢的音乐」时生效"
        override val trackUnplayableAutoSkippedToast = "当前歌曲无法播放，已自动跳过"
        override val playerErrorFormatUnsupported = "设备不支持该音频格式"
        override val playerErrorDecoderLowerQualityHint = "设备无法解码当前音质，可尝试调低播放音质"
        override val playerErrorConsecutiveFailures = "连续多首歌曲无法播放"
        override val ffmpegCreateDirFailed = "无法创建组件目录"
        override val ffmpegChecksumFailed = "组件 SHA-256 校验失败"
        override val ffmpegInstalledFallback = "已安装"
        override val ffmpegNetworkError = "网络错误"
        override val ffmpegWriteFileFailed = "写入文件失败"

        override val editCardsButton = "编辑卡片"
        override val editCardsTitle = "编辑卡片"
        override val editCardsDragHint = "长按拖动调整顺序"
        override val cardLyrics = "歌词"
        override val cardCommentsPreview = "评论"
        override val cardSongDetail = "歌曲百科"
        override val cardMusicMemory = "回忆坐标"
        override val cardAboutArtist = "关于艺人"
        override val cardArtistAlbums = "艺人专辑"
        override val cardSimilarArtists = "相似艺人"

        override val playingFromNowPlaying = "NOW PLAYING"
        override val playingFromPrefix = "播放自"
        override val playingFromPodcastPrefix = "播放自播客"
        override val playingFromPlaylistPrefix = "播放自歌单"
        override val sourceSearch = "搜索"
        override val sourceDailyRecommend = "每日推荐"
        override val sourceDailyHistory = "历史日推"
        override val sourceHeartMode = "心动模式"
        override val sourcePersonalFm = "私人FM"
        override val sourceStyleMix = "风格日推"
        override val sourcePodcastFallback = "播客"
        override val containerPodcast = "播客"
        override val containerAlbum = "专辑"
        override val containerPlaylist = "歌单"
        override val containerRank = "排行榜"

        override val localTrackLimitedHint = "本地歌曲未匹配到云端信息，仅支持部分操作"
        override val unknownAlbum = "未知专辑"
        override val collectToPlaylist = "收藏到歌单"
        override val enableHeartMode = "打开心动模式"
        override val disableHeartMode = "关闭心动模式"
        override val startSimilarRoaming = "开始相似歌曲漫游"
        override val insertSimilarTrack = "插播相似歌曲"
        override val listenTogether = "一起听"
        override val downloadEpisode = "下载节目"
        override val miniPlayerLyricsToggle = "播放页小歌词"
        override val dynamicCoverToggle = "动态封面"
        override val mvBackgroundToggle = "MV 背景"

        override val songDetailTitle = "歌曲详情"
        override val detailGenre = "曲风"
        override val detailAlbum = "专辑"
        override val detailLanguage = "语种"
        override val detailPublishTime = "发行时间"
        override val detailEntertainment = "影综"
        override val detailAwards = "获奖成就"
        override val detailCredits = "制作"
        override val musicMemoryTitle = "回忆坐标"
        override val musicMemoryMomentJoiner = "的"
        override val musicMemoryMomentPrefix = "，一个"
        override val musicMemoryFirstHeardSuffix = "，你第一次听到这首歌。"
        override val musicMemorySinceThenPrefix = "至今播放 "
        override val musicMemoryPlayedTotalPrefix = "这首歌你已播放 "
        override val creditsSheetTitle = "制作信息"
        override val similarArtistsTitle = "探索类似艺人"
        override val aboutArtistTitle = "关于艺人"
        override val artistFansFallback = "--粉丝"
        override val followButton = "关注"
        override val followedButton = "已关注"
        override val viewMoreAction = "查看更多"
        override val collapseAction = "收起"
        override val moreAlbumsDefaultTitle = "更多专辑"

        override fun playModeLabel(mode: PlayMode) = when (mode) {
            PlayMode.LIST_LOOP -> playModeListLoop
            PlayMode.SINGLE_LOOP -> playModeSingleLoop
            PlayMode.SHUFFLE -> playModeShuffle
        }

        override fun fmModeChipLabel(modeName: String) = "${modeName}模式"

        override fun fullPlayerCardTitle(card: FullPlayerCard) = when (card) {
            FullPlayerCard.LYRICS -> cardLyrics
            FullPlayerCard.COMMENTS_PREVIEW -> cardCommentsPreview
            FullPlayerCard.SONG_DETAIL -> cardSongDetail
            FullPlayerCard.MUSIC_MEMORY -> cardMusicMemory
            FullPlayerCard.ABOUT_ARTIST -> cardAboutArtist
            FullPlayerCard.ARTIST_ALBUMS -> cardArtistAlbums
            FullPlayerCard.SIMILAR_ARTISTS -> cardSimilarArtists
        }

        override fun toastAddedToDownloadQueue(qualityName: String) = "已加入下载队列（$qualityName）"
        override fun toastInsertedSimilarSong(songName: String) = "已成功插播相似歌曲《$songName》到下一首"
        override fun albumInfoRow(albumName: String) = "专辑: $albumName"
        override fun artistInfoRow(artist: String) = "歌手: $artist"
        override fun switchFmModeItem(modeName: String) = "切换FM模式 ($modeName)"
        override fun defaultQualitySubtitle(qualityName: String) = "默认音质：$qualityName"
        override fun detailAwardTotal(total: Int) = "共 $total 项"
        override fun musicMemoryPlayCountUnit(count: Int) = "$count 次"
        override fun musicMemorySentenceEnd(analogy: String) = if (analogy.isNotEmpty()) "，$analogy。" else "。"

        override fun artistFansCount(count: Long): String {
            val formatted = if (count >= 10_000L) {
                val raw = String.format(Locale.US, "%.1f", count / 10_000.0)
                if (raw.endsWith(".0")) raw.substring(0, raw.length - 2) + "万" else raw + "万"
            } else {
                count.toString()
            }
            return "${formatted}粉丝"
        }

        override fun artistMoreAlbumsTitle(artistName: String) = "${artistName}的更多专辑"
        override fun sourceUnreachableMessage(host: String) = "音源服务器无响应（$host）"
        override fun sourceUnreachableAutoSkippedToast(unreachableMessage: String) =
            "$unreachableMessage，已自动跳过"

        override fun ffmpegSizeMismatch(expectedBytes: Long, actualBytes: Long) =
            "组件大小校验失败（期望 $expectedBytes 字节，实际 $actualBytes 字节）"

        override fun ffmpegDownloadFailed(reason: String) = "下载组件失败：$reason"
        override fun ffmpegInstallFailed(reason: String) = "安装组件失败：$reason"
    }

    override val lyrics: PlayerLyricStrings = object : PlayerLyricStrings {
        override val pureMusicShort = "纯音乐"
        override val pureMusicEnjoy = "纯音乐，请欣赏"
        override val noLyrics = "暂无歌词"
        override val backToLyrics = "回到歌词"
        override val lyricsPreviewTitle = "歌词预览"
        override val showLyricsButton = "显示歌词"
        override val exitFullscreenDesc = "退出全屏"
        override val collapseLyricsDesc = "折叠歌词"
        override val seekHereDesc = "跳转到此处播放"
        override val shareLyricsDesc = "分享歌词"
        override val lyricSettingsDesc = "歌词设置"
        override val moreOptionsDesc = "更多选项"
        override val songCopyLabel = "歌名"
        override val artistCopyLabel = "歌手"

        override val fullscreenSettingsTitle = "全屏歌词设置"
        override val tabLayout = "排版"
        override val tabEffects = "效果"
        override val tabInterface = "界面"
        override val fontSizeLabel = "字号"
        override val lineSpacingLabel = "行间距"
        override val translationSpacingLabel = "翻译间距"
        override val spacingNarrow = "窄"
        override val spacingWide = "宽"
        override val alignLabel = "对齐方式"
        override val alignLeft = "左对齐"
        override val alignCenter = "居中对齐"
        override val alignRight = "右对齐"
        override val secondaryTextLabel = "副文本"
        override val secondaryTranslation = "翻译"
        override val secondaryRoma = "罗马音"
        override val secondaryOriginalOnly = "仅原词"

        override val sourceNeteaseTitle = "启用网易云歌词源"
        override val sourceNeteaseSubtitle = "提供歌词、翻译与逐字歌词"
        override val sourceQqTitle = "启用QQ音乐歌词源"
        override val sourceQqSubtitle = "提供更多逐字歌词"
        override val sourceAmllTitle = "启用 AMLL 歌词源"
        override val sourceAmllSubtitle = "支持对唱分边与背景和声"
        override val wordGlowTitle = "逐字歌词流光动效"
        override val wordGlowSubtitle = "开启柔和渐变推进边缘"
        override val springLyricsTitle = "弹簧歌词"
        override val springLyricsSubtitle = "歌词滚动时逐行错峰弹性跟随"
        override val autoHideTitle = "自动隐藏控制组件"
        override val autoHideSubtitle = "无操作 5 秒后自动隐藏顶栏与播放控制，轻触屏幕重新呼出"
        override val firstLineCenterTitle = "歌词首行居中"
        override val firstLineCenterSubtitle = "首行下沉到屏幕中央，不再吸顶"
        override val keepScreenOnTitle = "保持屏幕常亮"
        override val keepScreenOnSubtitle = "停留在歌词界面且正在播放时防止自动息屏"

        override val badgeRomaPrimary = "音"
        override val badgeTranslationPrimary = "文"
        override val badgeSecondaryChar = "A"

        override val statusBarLyricChannelName = "状态栏歌词"
        override val statusBarLyricChannelDesc = "在状态栏胶囊中显示当前歌词"
        override val floatingResizeDesc = "缩放歌词"
        override val floatingPlayDesc = "播放"
        override val floatingPauseDesc = "暂停"
        override val floatingLockDesc = "锁定歌词"
        override val floatingSettingsDesc = "歌词设置"
        override val floatingCloseDesc = "关闭悬浮歌词"

        override fun unavailableSuffix(label: String) = "$label(无)"
    }

    override val queue: PlayerQueueStrings = object : PlayerQueueStrings {
        override val queueTitle = "队列"
        override val reverseOrderDesc = "正/倒序切换"
        override val clearQueueDesc = "清空队列"
        override val clearQueueDialogTitle = "清空播放队列"
        override val clearQueueDialogMessage = "确定要清空播放队列吗？"
        override val clearQueueConfirmYes = "是的"
        override val sectionPlayed = "已播放"
        override val sectionNowPlaying = "正在播放"
        override val sectionUpNext = "接下来播放"
        override val queueModeRoaming = "相似歌曲漫游"
        override val queueModeHeart = "心动模式"
        override val exitPersonalFm = "退出私人FM"
        override val exitRoaming = "关闭漫游"
        override val exitHeartMode = "关闭心动模式"
        override val timerShortcut = "定时器"
        override val jumpToSourceDesc = "跳转到来源"

        override val fmSheetTitle = "私人FM 模式"
        override val fmSheetSubtitle = "切换后从下一首开始生效"
        override val fmGroupRecommend = "推荐方式"
        override val fmGroupScene = "场景"
        override val fmSelectedDesc = "已选择"

        override val sleepTimerTitle = "定时关闭"
        override val timerOff = "关闭"
        override val timer10Min = "10 分钟"
        override val timer15Min = "15 分钟"
        override val timer30Min = "30 分钟"
        override val timer45Min = "45 分钟"
        override val timer1Hour = "1 小时"
        override val customTimeOption = "自定义时间..."
        override val customTimerTitle = "自定义定时关闭"
        override val unitHour = "时"
        override val unitMinute = "分"
        override val deltaMinus15Min = "-15分"
        override val deltaPlus15Min = "+15分"
        override val deltaPlus30Min = "+30分"
        override val deltaMinus1Hour = "-1时"
        override val deltaPlus1Hour = "+1时"
        override val resetButton = "重置"
        override val selectTimePrompt = "请选择时间"

        override fun queueTotalCount(count: Int) = "共 $count 首"
        override fun shuffleSourceHeader(playContext: String?) = "× 随机播放来源：${playContext ?: ""}"
        override fun queueModePersonalFm(modeName: String) = "私人FM · $modeName"
        override fun fmModeName(mode: PersonalFmMode) = mode.displayName
        override fun fmModeDescription(mode: PersonalFmMode) = mode.description
        override fun fromSourceLabel(sourceLabel: String) = "来自：$sourceLabel"
        override fun sleepTimerActiveTitle(remaining: String) = "定时关闭 ($remaining)"
        override fun startCustomTimer(hours: Int, minutes: Int) = "开启定时关闭 (${hours}时${minutes}分)"
    }

    override val audio: PlayerAudioStrings = object : PlayerAudioStrings {
        override val qualityDetailTitle = "音质详情"
        override val channelMono = "单声道"
        override val channelStereo = "立体声"
        override val labelSource = "来源"
        override val labelDetectedTier = "判定档位"
        override val labelApiTier = "接口声明档位"
        override val labelCodec = "编码"
        override val labelSampleRate = "采样率"
        override val labelBitDepth = "位深"
        override val labelBitrate = "码率"
        override val labelChannels = "声道"
        override val labelOutputDevice = "输出设备"

        override val sourceNeteaseShort = "网易"
        override val sourceKugouShort = "酷狗"
        override val sourceQqShort = "QQ"
        override val sourceOfficialFallback = "官方"
        override val sourceCommunityFallback = "社区"
        override val sourceLocal = "本地"
        override val sourceCache = "缓存"

        override val selectPlaybackQualityTitle = "选择播放音质"
        override val pickQualityButton = "选音质"
        override val podcastSpeedTitle = "播客倍速"
        override val podcastSpeedSubtitle = "仅对播客生效 · 自动记忆当前倍速"
        override val podcastSpeedReset = "恢复 1.0x"
        override val speedSlow = "慢速细听"
        override val speedNormal = "原速播放"
        override val speedSlightlyFast = "轻度加速"
        override val speedEfficient = "常用高效"
        override val speedFast = "快速收听"
        override val speedUltra = "极速浏览"

        override val deviceTypeSpeaker = "手机扬声器"
        override val deviceTypeBluetooth = "蓝牙音频"
        override val deviceTypeWired = "有线耳机"
        override val deviceTypeUsb = "USB 音频"
        override val deviceTypeGeneric = "音频设备"
        override val connectDeviceTitle = "连接设备"
        override val currentOutputDeviceGroup = "当前播放设备"
        override val statusPlaying = "正在播放"
        override val deviceVolumeTitle = "设备音量"
        override val thisDeviceTitle = "本机"
        override val statusOutputting = "正在输出"
        override val otherDevicesGroup = "其他设备"
        override val lanLinkedDeviceSubtitle = "局域网联动设备"
        override val switchToThisDeviceSubtitle = "切换到本机播放"
        override val connectingEllipsis = "正在尝试连接…"
        override val notOnCurrentNetwork = "不在当前网络"
        override val sameWifiLanRequiredToast = "需与该设备连接同一 Wi‑Fi 并开启局域网联动"
        override val addNewDeviceTitle = "添加新设备"
        override val dlnaSectionTitle = "DLNA 设备（测试版）"
        override val refreshDlnaDesc = "刷新 DLNA 设备"
        override val dlnaSameWifiHint = "请确认电视与手机连接同一 Wi-Fi，并在电视上开启投屏/DLNA 服务"
        override val dlnaConnectingStatus = "正在连接…"
        override val dlnaDeviceFallback = "DLNA 投屏设备"
        override val peerVolumeTitle = "对端音量"
        override val dlnaSkipFormatToast = "设备不支持该格式，已跳过"
        override val remoteLocalSongUnsupportedToast = "本地歌曲无法在远程设备播放"
        override val remoteHeartModeUnsupportedToast = "远程播放暂不支持开启心动模式"

        override val outputDeviceUnknown = "未知设备"
        override val outputDeviceThisPhone = "此手机"
        override val outputDeviceBluetooth = "蓝牙设备"
        override val outputDeviceWired = "有线耳机"
        override val outputDeviceUsbHeadset = "USB 耳机"
        override val outputDeviceUsbAudio = "USB 音频"
        override val usbFallbackNoPermission = "未获得 USB 授权，使用系统输出"
        override val usbFallbackNotSupported = "该 USB 设备不支持独占输出，使用系统输出"
        override val usbFallbackOpenFailed = "无法接管 USB 设备，使用系统输出"

        override fun channelCount(count: Int) = when (count) {
            1 -> channelMono
            2 -> channelStereo
            else -> "$count 声道"
        }

        override fun sourceCommunityWithName(name: String) = "社区 · $name"
        override fun currentQualityLabel(qualityName: String) = "音质: $qualityName"
        override fun playbackSpeedLabel(speedText: String) = "播放倍速: $speedText"

        override fun speedPresetDescription(tenth: Int) = when {
            tenth < 10 -> speedSlow
            tenth == 10 -> speedNormal
            tenth <= 13 -> speedSlightlyFast
            tenth <= 18 -> speedEfficient
            tenth <= 23 -> speedFast
            else -> speedUltra
        }

        override fun dlnaPlayingOnDevice(deviceName: String) = "正在 $deviceName 上播放"
        override fun deviceTypeOutputting(deviceType: String) = "$deviceType · 正在输出"
        override fun dlnaDowngradedToast(qualityName: String) = "设备不支持该格式，已切换为 $qualityName 音质"
        override fun dlnaCannotConnect(deviceName: String) = "无法连接到 $deviceName"
        override fun dlnaTakenOver(deviceName: String) = "$deviceName 已被其他应用占用，已切回本机"
        override fun dlnaDisconnected(deviceName: String) = "与 $deviceName 的连接已断开，已切回本机"
        override fun usbFallbackUnsupportedFormat(rateText: String) =
            "USB 设备不支持 $rateText，这首歌使用系统输出"
    }

    override val share: PlayerShareStrings = object : PlayerShareStrings {
        override val lyricSelectTitle = "选择歌词"
        override val continueButton = "继续"
        override val savedToGalleryToast = "已保存到相册"
        override val saveFailedToast = "保存失败"
        override val generateImageFailedToast = "生成图片失败"
        override val noStoragePermissionToast = "没有存储权限，无法保存"
        override val shareImageChooserTitle = "分享图片"

        override val copyLinkChip = "复制链接"
        override val linkCopiedToast = "已复制链接"
        override val qrCodeChip = "二维码"
        override val lyricFontChip = "歌词字体"
        override val editLyricsChip = "编辑歌词"
        override val saveImageButton = "保存图片"
        override val sentToPrefix = "已发送给 "
        override val sentRecipientFallback = "对方"
        override val goToChatAction = "去聊天 ›"
        override val autoBackgroundDesc = "自动"
        override val blurCoverDesc = "模糊封面"
        override val sendToFriendsHeader = "发给好友"
        override val friendFallback = "用户"
        override val moreFriendsDesc = "更多好友"
        override val moreFriendsButton = "更多"

        override val fontSheetTitle = "歌词字体"
        override val fontOptionFamily = "字体"
        override val fontOptionSize = "字号"
        override val fontOptionWeight = "字重"
        override val fontOptionAlign = "对齐"
        override val fontDefault = "默认"
        override val fontSansSerif = "黑体"
        override val fontSerif = "衬线"
        override val fontMonospace = "等宽"
        override val fontCursive = "手写"
        override val weightRegular = "常规"
        override val weightMedium = "中等"
        override val weightBold = "加粗"
        override val weightBlack = "特粗"

        override val kindSong = "歌曲"
        override val kindLyric = "歌词"
        override val kindPlaylist = "歌单"
        override val kindAlbum = "专辑"
        override val kindArtist = "歌手"
        override val styleCover = "封面"
        override val styleVinyl = "黑胶"
        override val styleClassic = "经典"
        override val styleAurora = "流光"
        override val stylePoster = "巨字海报"
        override val styleSnapshot = "播放快照"
        override val styleScroll = "竖排书笺"
        override val styleList = "清单"
        override val styleStack = "叠放"
        override val styleArtistPoster = "海报"
        override val colorBlack = "黑色"
        override val colorNeteaseRed = "网易红"
        override val colorNavyBlue = "深蓝"
        override val colorCream = "米白"
        override val vinylNowPlayingHeader = "正在播放"
        override val shareMessageHumanLabel = "来自 Melodia 的分享卡片"

        override fun selectedLyricLinesCount(count: Int) = "已选择 $count 行歌词"
        override fun maxLinesSelectedToast(maxLines: Int) = "最多选择 $maxLines 句"
        override fun lyricCardSubtitle(artist: String) = "歌曲 · $artist"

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
