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

internal val ZhCnSettingsDetailStrings: SettingsDetailStrings = object : SettingsDetailStrings {

    override val qualitySources: SettingsQualitySourcesStrings = object : SettingsQualitySourcesStrings {
        override val wifiQualityTitle = "Wi-Fi 环境播放音质"
        override val mobileQualityTitle = "移动网络环境播放音质"
        override val downloadQualityTitle = "默认下载音质"
        override val downloadFallbackTitle = "无目标音质时自动下载最高可用音质"
        override val downloadFallbackSubtitle = "开启后，若媒体没有所选音质（如无损），自动向下匹配实际可用的最高音质"
        override val showActualQualityTitle = "显示实际音质"
        override val showActualQualitySubtitle = "在全屏播放页底部显示当前歌曲接口实际下发的音质"
        override val showPlaybackSourceTitle = "显示播放来源"
        override val showPlaybackSourceSubtitle = "在全屏播放页底部显示当前歌曲的播放来源，如官方平台或社区音源插件"
        override val showSongMaxQualityTitle = "显示歌曲最高音质"
        override val showSongMaxQualitySubtitle = "在歌曲列表的歌手名前标出该歌曲可用的最高音质"
        override val showSongVipBadgeTitle = "显示 VIP 标识"
        override val showSongVipBadgeSubtitle = "在歌曲列表的歌名后标出需要会员的歌曲"
        override val wifiQualityPickerTitle = "选择 Wi-Fi 播放音质"
        override val downloadQualityPickerTitle = "选择默认下载音质"
        override val mobileQualityPickerTitle = "选择移动网络播放音质"

        override val qualityStandard = "标准"
        override val qualityHigher = "较高"
        override val qualityExHigh = "极高"
        override val qualityLossless = "无损 (FLAC)"
        override val qualityHiRes = "Hi-Res"
        override val qualitySurround = "高清环绕声"
        override val qualityImmersive = "沉浸环绕声"
        override val qualityDolby = "杜比全景声"
        override val qualityMaster = "超清母带"

        override val badgeStandard = "标准"
        override val badgeExHigh = "极高"
        override val badgeLossless = "无损"
        override val badgeHiRes = "Hi-Res"
        override val badgeSurround = "环绕声"
        override val badgeImmersive = "沉浸声"
        override val badgeDolby = "杜比"
        override val badgeMaster = "超清母带"

        override val multiPlatformSearchTitle = "多平台聚合搜索"
        override val multiPlatformSearchSubtitle = "在搜索结果页提供酷狗、酷我、QQ 音乐的平台标签，切换后才会发起搜索；播放通过换源插件解析"
        override val autoFallbackTitle = "无版权/VIP 自动换源"
        override val autoFallbackSubtitle = "官方网易云音源不可用或仅为试听时，自动从可用音源解析完整播放直链"
        override val communityPriorityTitle = "社区源优先"
        override val communityPrioritySubtitle = "开启后优先尝试通过 LX 插件脚本解析，失败后 fallback 到远程 UNM 服务；关闭则先尝试远程 UNM"
        override val pluginBeforeOfficialTitle = "插件优先于官方音源"
        override val pluginBeforeOfficialSubtitle = "开启后每首歌先由社区源插件解析，未命中再用官方链接。插件音质可能低于官方，没有响度均衡，可能匹配到其他版本，起播也会变慢"
        override val enableCommunityPluginsTitle = "启用社区源插件"
        override val enableCommunityPluginsSubtitle = "开启后参与音源换源解析"
        override val noScriptsImportedHint = "尚未导入脚本，请先导入 .js 脚本"
        override val moveUpDesc = "上移"
        override val moveDownDesc = "下移"
        override val uninstallDesc = "卸载"
        override val supportedPlatformsLabel = "支持平台:"
        override val platformBadgeKuwo = "酷我"
        override val platformBadgeKugou = "酷狗"
        override val platformBadgeQq = "QQ"
        override val platformBadgeMigu = "咪咕"
        override val platformBadgeNetease = "网易云"
        override val platformUnknown = "未知"
        override val pickScriptFileButton = "选取文件 (.js/.zip/.7z)"
        override val pasteScriptImportButton = "粘贴脚本导入"
        override val readFileFailedToast = "读取文件失败"
        override val importScriptFirstToast = "请先导入源脚本"

        override val enableRemoteUnmTitle = "启用远程 UNM 服务"
        override val enableRemoteUnmSubtitle = "向远程自建或第三方的 UNM（UnblockNeteaseMusic）服务器请求音频直链"
        override val remoteUnmUrlTitle = "远程服务接口 (Base URL)"
        override val remoteUnmUrlUnconfigured = "未配置（点击设置服务器地址）"
        override val serverAutoModeTitle = "服务端自动选择模式"
        override val serverAutoModeSubtitle = "由服务端自动轮询最优源匹配"
        override val serverUrlDialogTitle = "配置换源服务器接口"
        override val serverUrlDialogDesc = "填写 UNM Utils 服务的基础访问 URL（末尾无需带斜杠）："
        override val serverUrlPlaceholder = "例如 https://your-unm-server.com"
        override val serverUrlTesting = "检测中..."
        override val serverUrlTestAction = "测试连接"
        override val serverUrlOk = "✓ 服务正常可用"
        override val serverUrlFailed = "✕ 连接失败，请检查地址"
        override val clearAction = "清空"

        override val lxImportDialogTitle = "导入 LX 插件脚本"
        override val lxImportDialogDesc = "支持粘贴 JS 脚本内容，或粘贴远程脚本 URL (http/https)："
        override val lxImportDialogPlaceholder = "粘贴脚本文本或以 http(s):// 开头的下载链接..."
        override val lxDownloadingRemote = "正在从远端下载脚本..."
        override val lxValidatingSandbox = "正在校验沙盒环境..."
        override val lxLoadingAndValidating = "正在加载并校验脚本..."
        override val lxParseAndImportButton = "解析并导入"
        override val duplicatePluginTitle = "检测到同名插件"
        override val duplicateOverwriteButton = "覆盖更新"
        override val duplicateKeepCopyButton = "保留为副本"
        override val scriptPickerTitle = "选择要导入的脚本"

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

        override fun pluginAuthorLabel(author: String) = "作者: $author"
        override fun readFileFailedWithReason(reason: String) = "读取失败: $reason"
        override fun pluginImportSuccessToast(name: String) = "插件导入成功: $name"
        override fun pluginParseFailedToast(reason: String) = "插件解析失败: $reason"
        override fun importExceptionToast(reason: String) = "导入异常: $reason"
        override fun lxDownloadFailed(reason: String) = "下载远程脚本失败: $reason"
        override fun duplicatePluginMessage(name: String) = "插件【$name】已存在，请选择导入方式："
        override fun duplicateExistingVersion(version: String, author: String) = "现有版本: v$version (作者: $author)"
        override fun duplicateIncomingVersion(version: String, author: String) = "导入版本: v$version (作者: $author)"
        override fun duplicateOverwrittenToast(name: String) = "已覆盖更新插件: $name"
        override fun duplicateAddedAsCopyToast(name: String) = "已作为新插件添加: $name"
        override fun scriptPickerSubtitle(count: Int) = "压缩包内找到 $count 个 .js 脚本："
        override fun scriptPickerImportButton(count: Int) = "导入所选（$count）"

        override fun lxBatchSummary(imported: Int, duplicates: Int, failed: Int): String {
            val parts = mutableListOf("导入 $imported 个")
            if (duplicates > 0) parts += "重名 $duplicates 个待确认"
            if (failed > 0) parts += "失败 $failed 个"
            return parts.joinToString("，")
        }
    }

    override val playbackDownload: SettingsPlaybackDownloadStrings = object : SettingsPlaybackDownloadStrings {
        override val autoPlayRecommendTitle = "自动播放推荐新歌"
        override val autoPlayRecommendSubtitle = "当前曲目播放完毕后自动接入相似推荐"
        override val playWithOthersTitle = "与其他应用同时播放"
        override val playWithOthersSubtitle = "开启后不被其他应用打断播放"
        override val hardwareDecodeTitle = "硬件音频解码"
        override val hardwareDecodeSubtitle = "交给音频芯片解码，后台播放更省电；与切歌淡入淡出不能同时开启"
        override val usbExclusiveTitle = "USB 独占输出"
        override val usbExclusiveSubtitle = "接 USB 解码器时绕过系统混音直接输出；期间系统和其他应用的声音改从手机扬声器播放，与切歌淡入淡出、硬件音频解码不能同时开启"
        override val resumeAfterInterruptTitle = "外部音视频停止后自动恢复"
        override val resumeAfterInterruptSubtitle = "被其他音视频打断暂停后，在对方停止播放时尝试自动继续"
        override val autoPlayOnStartupTitle = "启动时自动播放"
        override val autoPlayOnStartupSubtitle = "打开应用时自动恢复上次播放的歌曲并淡入音量"
        override val previousRestartsTrackTitle = "上一首先回到本曲开头"
        override val previousRestartsTrackSubtitle = "播放超过 3 秒时，点上一首先从头播放本曲，再点一次才切到上一首"
        override val loudnessNormTitle = "音量平衡（实验性）"
        override val loudnessNormSubtitle = "按每首歌的响度统一音量；在线歌曲仅 Wi-Fi 下分析"
        override val crossfadeTitle = "切歌淡入淡出"
        override val crossfadeSubtitle = "歌曲临近结束时与下一首交叠过渡，手动切歌不触发"
        override val crossfadeDurationLabel = "过渡时长"
        override val crossfadeShort = "短"
        override val crossfadeLong = "长"
        override val smartCrossfadeTitle = "智能过渡（实验性）"
        override val smartCrossfadeSubtitle = "跳过歌曲首尾的静音段；仅 Wi-Fi 或本地歌曲生效"
        override val dynamicCoverTitle = "动态封面"
        override val dynamicCoverSubtitle = "在播放页封面框内显示动态视频封面"
        override val mvBackgroundTitle = "MV 背景"
        override val mvBackgroundSubtitle = "在播放页全屏循环播放歌曲 MV（仅手机竖屏生效）"
        override val mvResolutionTitle = "MV 背景清晰度"
        override val mvResolutionPickerTitle = "选择 MV 背景清晰度"
        override fun mvResolutionLabel(resolution: Int): String = "${resolution}P"
        override val mvDisplayModeTitle = "MV 显示方式"
        override val mvDisplayModePickerTitle = "选择 MV 显示方式"
        override fun mvDisplayModeLabel(mode: String): String = if (mode == "fit") "完整" else "铺满"

        override val notificationButtonsTitle = "通知栏按钮"
        override val notificationButtonsSubtitle = "长按拖动调整顺序；仅特定场景可用的按钮在其他模式下自动隐藏"
        override val onlyFixedNotificationButtons = "仅显示固定播控按钮"
        override val fixedControlsGroupLabel = "固定控制按钮"
        override val controlPrevious = "上一首"
        override val controlPlayPause = "播放 / 暂停"
        override val controlNext = "下一首"
        override val fixedBadge = "固定"
        override val priorityBadge = "优先"
        override val notificationExpandedOnlyDivider = "以下按钮仅展开通知时显示"
        override val tagOnlyPersonalFm = "仅私人 FM 显示"
        override val tagHiddenInPersonalFm = "私人 FM 自动隐藏"
        override val tagOnlyNormalSong = "仅普通歌曲显示"
        override val tagOnlyPodcast = "仅播客模式显示"

        override val playerButtonsTitle = "播放页按钮"
        override val playerButtonsSubtitle = "点击预览区中的左右槽位或底部工具行，再在下方选择功能；上一首、播放、下一首固定"
        override val leftSlotCandidatesTitle = "左槽位候选功能"
        override val rightSlotCandidatesTitle = "右槽位候选功能"
        override val actionRowButtonsTitle = "工具行按钮（点击切换显示）"
        override val displayOrderHint = "显示顺序（长按拖动调整）"
        override val noActionButtonsHint = "未显示任何工具行按钮（点击编辑）"
        override val visibilityShow = "显示"
        override val visibilityHide = "隐藏"
        override val playerButtonShuffle = "随机开关"
        override val playerButtonRepeat = "循环模式"
        override val playerButtonPlayMode = "播放模式（三态）"
        override val playerButtonHeartMode = "心动模式"
        override val playerButtonLike = "喜欢"
        override val playerButtonDislike = "不喜欢"
        override val playerButtonSeekBack = "快退 15 秒"
        override val playerButtonSeekForward = "快进 15 秒"
        override val playerButtonSleepTimer = "定时关闭"
        override val playerButtonDevice = "连接设备"
        override val playerButtonQuality = "音质"
        override val playerButtonShare = "分享"
        override val playerButtonQueue = "播放队列"
        override val playerButtonMore = "更多"
        override val playerButtonComments = "评论"
        override val playerButtonLyrics = "全屏歌词"

        override val ffmpegTitle = "ffmpeg 解码组件"
        override val ffmpegStatusNotInstalled = "未安装"
        override val ffmpegDialogBody = "用于在系统解码器不支持时兜底播放 ALAC 等音频格式，不影响系统原本可解码的音频。"
        override val ffmpegDialogStateNotInstalled = "当前状态：未安装"
        override val ffmpegCheckingRemote = "正在检查远端组件版本…"
        override val ffmpegButtonChecking = "检查中…"
        override val ffmpegButtonCheckUpdate = "检查更新"
        override val ffmpegButtonUpdate = "更新"
        override val ffmpegUpdatedToast = "ffmpeg 解码组件已更新"
        override val ffmpegInstalledToast = "ffmpeg 解码组件已安装"
        override val ffmpegDeletedToast = "已删除 ffmpeg 解码组件"

        override val downloadFolderUpdatedToast = "下载目录已更新"
        override val downloadFolderReadFailedToast = "无法读取该目录"
        override val downloadFolderNoAudioToast = "该目录下没有找到音频文件"
        override val streamCacheTitle = "边听边存"
        override val streamCacheSubtitle = "在线播放时自动以当前音质保存歌曲到「边听边存」目录"
        override val downloadFolderTitle = "下载目录"
        override val customDirectoryLabel = "自定义目录"
        override val scanDownloadedTitle = "识别已下载歌曲"
        override val scanDownloadedScanning = "正在扫描…"
        override val scanDownloadedSubtitle = "选择之前的下载目录，已有歌曲不再重复下载"
        override val legacyMatchTitle = "旧 ID 模糊匹配"
        override val legacyMatchSubtitle = "带旧歌曲 ID 的已下载文件，按歌名、歌手与时长谨慎匹配，命中的歌曲标记为问号"
        override val embedLyricsTitle = "内嵌歌词"
        override val embedLyricsSubtitle = "下载歌曲与边听边存时将逐字歌词内嵌写入音频文件"
        override val askDownloadQualityTitle = "下载前询问音质"
        override val askDownloadQualitySubtitle = "开启后点击下载时弹出音质选择；关闭则直接使用默认下载音质"
        override val resetDownloadFolderTitle = "恢复默认下载目录"
        override val resetDownloadFolderSubtitle = "改回 Music/Melodia"
        override val resetDownloadFolderToast = "已恢复默认下载目录"

        override fun notificationButtonsEnabledSummary(items: String) = "当前启用：$items"
        override fun notificationPriorityDivider(count: Int) = "系统媒体卡片优先显示（前 $count 个）"
        override fun playerButtonsSummary(left: String, right: String) = "左：$left · 右：$right"
        override fun playerButtonsToolsSuffix(actions: String) = " · 工具行：$actions"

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

        override fun ffmpegSubtitle(status: String) = "用于播放 ALAC 等系统不支持的音频格式 · $status"
        override fun ffmpegStatusNotInstalledSized(size: String) = "未安装（约 $size）"
        override fun ffmpegStatusDownloading(percent: Int) = "正在下载${percent}…"
        override fun ffmpegStatusInstalled(version: String, size: String) = "已安装 ${version}（$size）"
        override fun ffmpegUpdateAvailableSuffix(remoteVersion: String) = " · 可更新至 $remoteVersion"
        override fun ffmpegStatusFailed(reason: String) = "失败：$reason"
        override fun ffmpegDialogInstalledVersion(version: String, size: String) = "已安装版本：${version}（$size）"

        override fun ffmpegRemoteVersion(version: String, sizeText: String?): String {
            val sizePart = sizeText?.let { "（约 $it）" }.orEmpty()
            return "远端版本：${version}$sizePart"
        }

        override fun ffmpegDirectoryCheckFailed(reason: String) = "目录检查失败：$reason"
        override fun downloadScanSuccessToast(count: Int) = "已扫描 $count 个音频文件，打开歌单或下载时会自动识别"
    }

    override val lyrics: SettingsLyricsStrings = object : SettingsLyricsStrings {
        override val alignLeft = "左对齐"
        override val alignCenter = "居中对齐"
        override val alignRight = "右对齐"
        override val alignPickerTitle = "选择歌词对齐方式"
        override val fontSizeTitle = "歌词字号大小"
        override val alignTitle = "歌词对齐方式"
        override val wordByWordGlowTitle = "逐字歌词流光动效"
        override val wordByWordGlowSubtitle = "开启柔和渐变推进边缘"
        override val springLyricsTitle = "弹簧歌词"
        override val springLyricsSubtitle = "歌词滚动时逐行错峰弹性跟随"
        override val keepScreenOnTitle = "歌词界面保持屏幕常亮"
        override val keepScreenOnSubtitle = "停留在歌词界面且正在播放时保持屏幕常亮"

        override val floatingEnableTitle = "启用桌面悬浮歌词"
        override val floatingEnableSubtitle = "返回桌面时以悬浮窗形态展示当前播放词句"
        override val floatingLockTitle = "锁定悬浮歌词"
        override val floatingLockSubtitle = "锁定后不可拖动与点击，可在播放通知中解锁"
        override val floatingShadowTitle = "文字阴影"
        override val floatingShadowSubtitle = "浅色壁纸上也能看清歌词"
        override val floatingBoldTitle = "粗体"
        override val floatingBoldSubtitle = "关闭后使用常规字重"
        override val floatingSheetSize = "悬浮歌词字号"
        override val floatingSheetPlayedColor = "已播颜色"
        override val floatingSheetUnplayedColor = "未播颜色"
        override val floatingSheetSecondary = "第二行"
        override val floatingSheetAlign = "对齐方式"
        override val floatingSheetBgOpacity = "背景不透明度"
        override val floatingSheetShadowAlpha = "阴影强度"
        override val floatingSheetShadowBlur = "阴影模糊"
        override val floatingSheetShadowColor = "阴影颜色"
        override val floatingSecondaryNext = "下一句"
        override val floatingSecondaryTranslation = "翻译"
        override val floatingSecondaryRoma = "罗马音"
        override val floatingSecondaryNone = "不显示"
        override val floatingAlignCenterShort = "居中"
        override val floatingBlurSharp = "锐利"
        override val floatingIdleText = "Melodia 桌面歌词"
        override val colorBlack = "黑色"
        override val colorDarkGray = "深灰"
        override val colorWhite = "白色"
        override val colorNeteaseRed = "网易红"
        override val colorBlue = "蓝色"
        override val colorPurple = "紫色"
        override val colorGreen = "绿色"
        override val colorAmber = "琥珀"
        override val colorPink = "粉色"
        override val colorCyan = "青色"
        override val colorTranslucentWhite = "半透明白"
        override val colorGray = "灰色"

        override val superLyricTitle = "SuperLyric 实时歌词（测试）"
        override val superLyricSubtitle = "通过系统 Binder 服务向状态栏或歌词插件广播实时歌词"
        override val lyricInfoTitle = "LyricInfo 系统歌词（测试）"
        override val lyricInfoSubtitle = "向系统媒体会话元数据注入整轨歌词 JSON，供锁屏岛等插件读取"
        override val bluetoothLyricTitle = "车载蓝牙歌词（测试）"
        override val bluetoothLyricSubtitle = "播放时将当前行歌词实时同步至蓝牙设备标题栏，暂停时恢复原曲名"
        override val lyriconTitle = "Lyricon 词幕投屏（测试）"
        override val lyriconSubtitle = "向 Lyricon 独立词幕服务同步当前播放曲目与歌词进度"
        override val statusBarCapsuleTitle = "状态栏歌词胶囊（测试）"
        override val statusBarCapsuleSubtitle = "Android 16+ 实时更新通知，支持 ColorOS 流体云、三星 Now Bar、Pixel 状态栏等"
        override val requiresAndroid16Toast = "需要 Android 16 及以上系统"
        override val meizuStatusBarTitle = "魅族状态栏歌词（测试）"
        override val meizuStatusBarSubtitle = "播放时在 Flyme 状态栏显示当前行歌词，暂停时收起"

        override val filterEnableTitle = "启用歌词过滤"
        override val filterEnableSubtitle = "去掉歌词开头和结尾的作词、作曲、版权声明等信息行，修改后从下一首歌生效"
        override val editFilterRulesTitle = "编辑过滤规则"
        override val filterAmllTitle = "过滤 AMLL 歌词"
        override val filterAmllSubtitle = "AMLL 歌词库要求不含作词、作曲等内容，一般无需开启"
        override val filterLocalTitle = "过滤本地歌词"
        override val filterLocalSubtitle = "本地歌曲内嵌或同名文件中的歌词"
        override val rulesSheetTitle = "歌词过滤规则"
        override val rulesSheetHint = "只处理歌词开头和结尾的信息行。关键词需紧跟冒号、括号等符号才算命中，如“作词：”；正则命中整行即删除。点按规则可删除"
        override val tabKeywords = "关键词"
        override val tabRegex = "正则表达式"
        override val invalidRegexError = "正则表达式格式不正确"
        override val keywordInputPlaceholder = "添加或筛选关键词"
        override val regexInputPlaceholder = "添加或筛选正则"
        override val addRuleButton = "添加"
        override val rulesEmpty = "暂无规则"
        override val rulesNoMatch = "没有匹配的规则"
        override val removeRuleDesc = "删除"
        override val importFailedToast = "规则文件解析失败"
        override val importedToast = "已导入，保存后生效"
        override val exportedToast = "已导出"
        override val exportFailedToast = "导出失败"
        override val importButton = "导入"
        override val exportButton = "导出"
        override val clearAllButton = "清空"

        override fun fontSizeValue(sp: Int) = "$sp sp"
        override fun floatingPickerTitle(sheetTitle: String) = "选择$sheetTitle"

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
            "关键词 $keywordCount 条 · 正则 $regexCount 条"

        override fun tabCountChip(label: String, count: Int) = "$label $count"
        override fun importedWithSkippedToast(skipped: Int) = "已导入，跳过 $skipped 条无效正则，保存后生效"
    }

    override val networkStorage: SettingsNetworkStorageStrings = object : SettingsNetworkStorageStrings {
        override val wifiOnlyTitle = "仅 Wi-Fi 网络下联网播放"
        override val wifiOnlySubtitle = "开启后，在移动网络环境将无法播放在线曲目"
        override val mobileWarningTitle = "流量播放警告提示"
        override val mobileWarningSubtitle = "从 Wi-Fi 切换为移动数据时弹出提醒"
        override val useRealIpTitle = "使用国内 IP 地址"
        override val useRealIpSubtitle = "在海外IP可能会受到限制，可开启此处尝试解决"
        override val realIpTitle = "国内 IP 地址"
        override val realIpSubtitle = "可在此处输入国内 IP，不填写则为随机"
        override val realIpPlaceholder = "IP 127.0.0.1"

        override val lanLinkTitle = "局域网联动"
        override val lanLinkSubtitle = "开启后可与同一局域网内的桌面端配对，双向同步歌单外部歌曲与外部红心"
        override val lanKeepaliveTitle = "后台保持连接"
        override val lanKeepaliveSubtitle = "开启后使用低功耗通知保持连接并在系统媒体面板控播；关闭后切至后台可能会断开联动"
        override val lanStatusTitle = "联动状态"
        override val lanReconnectButton = "立即重连"
        override val discoverDesktopTitle = "搜索桌面端设备"
        override val discoverDesktopSubtitle = "请确保桌面端处于同一 Wi-Fi 并已开启局域网联动"
        override val searchingButton = "搜索中"
        override val searchDevicesButton = "搜索设备"
        override val rePairButton = "重新配对"
        override val pairButton = "配对"
        override val pairedDevicesTitle = "已配对设备"
        override val noPairedDevicesSubtitle = "暂无已配对桌面端设备"
        override val pairedIdleStatus = "已配对"
        override val unpairButton = "取消配对"
        override val pairDialogPrompt = "请输入桌面端设置页「配对新设备」显示的 6 位数字配对码："
        override val pairCodePlaceholder = "6 位配对码"
        override val pairingButton = "配对中…"
        override val confirmPairButton = "确认配对"
        override val lanDiscoveryEmptyToast = "未发现桌面端设备，请确认处于同一局域网并已开启联动"
        override val lanPairFailedToast = "配对失败"
        override val lanPlaybackModeTitle = "联动播放模式"
        override val lanPlaybackModeSubtitle = "选择多端连接时的播放协作方式，修改后会自动同步到对端"
        override val lanSingleDeviceTitle = "单一播放设备"
        override val lanSingleDeviceSubtitle = "两端同步播放状态，同时仅在一台设备上发声并可跨端接力"
        override val lanIndependentTitle = "各自独立播放"
        override val lanIndependentSubtitle = "两端互不打断各自独立播放，仅手动切换输出设备时进行遥控或接力"

        override val unlimitedSize = "无限制"
        override val clearAllTitle = "清理应用缓存"
        override val clearAllSubtitle = "一键清空以下所有缓存"
        override val clearAllConfirm = "确定要清空以下全部缓存吗？"
        override val audioCacheTitle = "音频缓存"
        override val audioCacheSubtitle = "播放器已缓冲的歌曲音频数据"
        override val clearAudioCacheTitle = "清理音频缓存"
        override val clearAudioCacheConfirm = "确定要清空音频缓存吗？"
        override val videoCacheTitle = "视频缓存"
        override val videoCacheSubtitle = "MV 背景与动态封面已缓冲的视频数据"
        override val clearVideoCacheTitle = "清理视频缓存"
        override val clearVideoCacheConfirm = "确定要清空视频缓存吗？"
        override val imageCacheTitle = "图片缓存"
        override val imageCacheSubtitle = "封面、头像等图片的内存与磁盘缓存"
        override val clearImageCacheTitle = "清理图片缓存"
        override val clearImageCacheConfirm = "确定要清空图片缓存吗？"
        override val logFilesTitle = "日志文件"
        override val logFilesSubtitle = "诊断日志，清空后将无法再导出"
        override val clearLogFilesTitle = "清理日志文件"
        override val clearLogFilesConfirm = "确定要清空日志文件吗？"
        override val updateApkTitle = "更新安装包"
        override val updateApkSubtitle = "App 更新时下载的旧安装包"
        override val clearUpdateApkTitle = "清理更新安装包"
        override val clearUpdateApkConfirm = "确定要清空 App 更新时下载的旧安装包吗？"
        override val otherTempTitle = "其他临时文件"
        override val otherTempSubtitle = "其余无法归类的应用临时数据"
        override val clearOtherTempTitle = "清理其他临时文件"
        override val clearOtherTempConfirm = "确定要清空其他临时文件吗？"
        override val maxAudioCacheTitle = "最大音频缓存上限"
        override val maxVideoCacheTitle = "视频缓存上限"
        override val modifyButton = "修改"
        override val clearCacheAction = "清空"
        override val toastAllTempAndImageCleared = "应用临时数据与图片缓存已清理完成"
        override val toastAudioCacheCleared = "音频缓存已清理"
        override val toastVideoCacheCleared = "视频缓存已清理"
        override val toastImageCacheCleared = "图片缓存已清理"
        override val toastLogFilesCleared = "日志文件已清理"
        override val toastUpdateApkCleared = "更新安装包已清理"
        override val toastOtherTempCleared = "其他临时文件已清理"

        override fun pairedConnectedStatus(syncStatus: String) = "当前已连接 · $syncStatus"
        override fun pairDialogTitle(deviceName: String) = "配对 $deviceName"
        override fun currentLimitSubtitle(sizeText: String) = "当前上限: $sizeText"
        override fun totalUsedSubtitle(sizeText: String) = "当前共占用 $sizeText"
        override fun clearTargetAction(title: String) = "清理$title"
    }

    override val accountAbout: SettingsAccountAboutStrings = object : SettingsAccountAboutStrings {
        override val enableKugouPlatformTitle = "启用酷狗音乐平台"
        override val enableKugouPlatformSubtitle = "开启多平台搜索与酷狗播放解析能力；关闭仅暂停调用，不清除已登录账号"
        override val kugouClientModeTitle = "酷狗客户端模式"
        override val kugouModeLiteSubtitle = "概念版 (LITE · appid 3116)"
        override val kugouModeStandardSubtitle = "标准版 (STANDARD · appid 1005)"
        override val kugouModePickerTitle = "选择酷狗客户端模式"
        override val kugouModeLiteOptionTitle = "概念版 (LITE)"
        override val kugouModeLiteOptionDesc = "appid 3116，默认模式，日常签到与播放兼容最佳"
        override val kugouModeStandardOptionTitle = "标准版 (STANDARD)"
        override val kugouModeStandardOptionDesc = "appid 1005，标准酷狗客户端协议"
        override val toastDailySignInAlready = "今天已经签到过了"
        override val toastAvatarUpdated = "头像更新成功"
        override val toastProfileSaved = "资料保存成功"
        override val toastLoggedOutCurrent = "已退出当前账户"
        override val toastLoginSuccess = "登录成功"

        override val appDisplayTitle = "Melodia Player"
        override val betaSuffix = "（测试版）"
        override val checkUpdateTitle = "检查更新"
        override val checkUpdateSubtitle = "发现新版本后前往 GitHub 发布页下载"
        override val autoCheckUpdateTitle = "自动检查更新"
        override val autoCheckUpdateSubtitle = "启动应用时后台检查一次更新"
        override val prereleaseChannelTitle = "接收测试版更新"
        override val prereleaseChannelSubtitle = "包含 beta/rc 预览版本，可能不稳定"
        override val aboutIntro = "Melodia 是一款基于 Jetpack Compose 构建的第三方音乐播放器，支持网易云音乐与酷狗音乐。\n\n本项目基于开源协议发布。"
        override val projectUrlTitle = "项目地址"
        override val qqGroupTitle = "QQ 交流群"
        override val qqGroupCopiedToast = "已复制群号"
        override val openSourceLicenseTitle = "开源协议 (MIT LICENSE)"
        override val logLevelTitle = "日志级别"
        override val logLevelVerbose = "详细"
        override val logLevelStandard = "标准"
        override val logLevelCompact = "精简"
        override val logLevelErrorOnly = "仅错误"
        override val exportShareLogTitle = "导出并分享日志"
        override val exportShareLogSubtitle = "当应用发生故障时，可将本地运行日志导出"
        override val saveLogLocalTitle = "保存日志到本地"
        override val saveLogLocalSubtitle = "通过系统文件选择器直接保存，避免部分系统分享保存为空"
        override val noDiagnosticLogsToast = "暂未产生诊断日志哦！"
        override val logSavedToast = "日志已保存到本地"
        override val logSaveFailedToast = "保存日志失败或日志为空"
        override val clearLogsTitle = "清空日志文件"
        override val clearLogsSubtitle = "清除本地保存的运行日志，清空后将无法再导出"
        override val logClearedToast = "日志已清空"
        override val logClearFailedToast = "清空日志失败"
        override val shareLogChooserTitle = "导出并提交日志"
        override val shareLogEmailSubject = "Melodia 诊断日志反馈"
        override val shareLogEmailBody = "这是来自用户的 Melodia 诊断日志文件。"
        override val shareLogFailedToast = "日志导出分享失败了..."

        override val updateBannerSubtitle = "点击查看更新内容"
        override val updateEmptyNotes = "暂无更新说明"
        override val updateManualGithubToast = "无法打开浏览器，请手动访问 GitHub 发布页"
        override val updateGoDownload = "前往下载"
        override val updateIgnoreVersion = "忽略此版本"
        override val updateLater = "稍后"

        override val creditsIntro = "本项目的开发离不开以下项目的参考与支持："
        override val creditNeteaseCloudMusicApi = "网易云音乐 API 分析与实现参考"
        override val creditApiEnhanced = "增强接口与加密逻辑参考"
        override val creditKuGouMusicApi = "酷狗音乐接口、签名与加密参考"
        override val creditQqMusicApi = "QQ 音乐接口参考"
        override val creditMei = "QQ 音乐歌词解析参考"
        override val creditAmllDb = "TTML 逐字歌词、对唱与背景和声歌词来源"
        override val creditSPlayer = "现代流媒体架构设计启发"
        override val creditSpotify = "移动端流媒体交互范式与 UI/UX 体验灵感"
        override val creditNodeVibrant = "取色算法参考"
        override val creditSuperLyric = "系统级实时歌词协议与 AIDL 规范"
        override val creditLyricInfo = "蓝牙/系统歌词协议规范"
        override val creditLyricon = "词幕协议广播规范"
        override val creditComposeMultiplatform = "跨平台共享层与桌面端界面框架"
        override val creditMedia3 = "Android 端播放内核"
        override val creditMpv = "桌面端音频播放内核 libmpv"
        override val creditMediaKit = "精简的纯音频 libmpv 构建"
        override val creditJna = "桌面端调用 libmpv 与 Win32 接口"
        override val creditLibusb = "USB 音频独占输出"
        override val creditTagLib = "本地音乐标签读写"
        override val creditRetrofit = "网络接口定义"
        override val creditOkHttp = "网络请求"
        override val creditKoin = "依赖注入"
        override val creditCoil = "图片加载"
        override val creditHaze = "毛玻璃模糊效果"

        override fun toastDailySignInSuccess(point: Int) = "签到成功！积分+$point"
        override fun toastSwitchedToAccount(name: String) = "已切换至 $name"
        override fun toastLoggedOutAccount(name: String) = "已退出 $name"
        override fun qqGroupSubtitle(groupId: String) = "$groupId · 点击复制群号"
        override fun logLevelSubtitle(levelLabel: String) = "当前: $levelLabel，越详细越利于排查问题"
        override fun updateFoundTitle(version: String, betaSuffix: String) = "发现新版本 ${version}$betaSuffix"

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
        override val sectionTitle = "插件（实验性）"
        override val sectionSubtitle = "导入插件包，扩展播放器布局、页面、音源与歌词源"
        override val emptyInstalled = "还没有安装插件"
        override val pluginPagesGroup = "插件页面"
        override val pluginCommandsGroup = "插件命令"
        override val playerLayoutsGroup = "播放器布局"
        override val catalogTitle = "插件目录"
        override val cannotImportTitle = "无法导入插件"
        override val importingButton = "正在读取…"
        override val importPluginButton = "导入插件"

        override val rollbackTitle = "回退插件"
        override val rollbackConfirm = "回退"
        override val deletePluginTitle = "删除插件"
        override val rollbackActionDesc = "回退到上一版本"
        override val pluginSettingsDesc = "插件设置"
        override val exportPluginDesc = "导出插件"
        override val deletePluginDesc = "删除插件"
        override val requiredPermissionsLabel = "需要的权限"
        override val noPermissions = "无"
        override val allowedDomainsLabel = "允许访问的域名"
        override val warningNoteLabel = "提示"
        override val sandboxIsolationHint = "插件脚本在隔离环境中运行，只能使用上面列出的权限"
        override val upgradeButton = "升级"
        override val installAndEnableButton = "安装并启用"

        override val catalogSearchPlaceholder = "搜索插件"
        override val catalogCustomSourceBanner = "正在使用自定义目录，其中的插件没有经过官方审核"
        override val catalogUrlLabel = "目录地址"
        override val catalogLoading = "正在读取目录…"
        override val catalogEmpty = "目录里还没有插件"
        override val catalogNoMatches = "没有找到匹配的插件"
        override val collapseUrlButton = "收起地址"
        override val refreshButton = "刷新"
        override val pageAllowButton = "允许"
        override val pageDenyButton = "拒绝"

        override val catalogInvalidJson = "目录不是有效的 JSON"
        override val catalogUnsupportedPlatform = "不支持当前平台"
        override val catalogPackageIdMismatch = "插件包的 id 与目录不一致"
        override val catalogPackageVersionMismatch = "插件包的版本与目录不一致"
        override val catalogPackageKindMismatch = "插件包的类型与目录不一致"
        override val catalogCustomNativeRiskWarning = "这个原生插件来自自定义目录，没有经过官方目录审核，无法确认内容未被改动。只在完全信任目录来源时安装"
        override val catalogNativeBadge = "原生"
        override val catalogActionUnavailable = "不可安装"
        override val catalogActionInstalled = "已安装"
        override val catalogActionUpdate = "更新"
        override val catalogActionInstall = "安装"
        override val catalogEmptyResponse = "响应为空"
        override val catalogResponseTooLarge = "响应超过大小限制"
        override val catalogDownloadExceedsDeclared = "下载内容超过目录声明的大小"
        override val catalogInvalidUrl = "地址无效"
        override val catalogRedirectNonHttps = "地址被重定向到了非 https"
        override val catalogInvalidFormat = "目录格式无效"
        override val catalogNetworkError = "网络错误"
        override val catalogUrlMustBeHttps = "目录地址需要是 https 开头的完整网址"
        override val catalogSizeMismatch = "下载内容的大小与目录不一致"
        override val catalogChecksumFailed = "下载内容没有通过校验"

        override val ctrlOpenFileFailed = "无法打开所选文件"
        override val ctrlNoReadPermission = "没有读取所选文件的权限"
        override val ctrlNativeNotEnabled = "这是原生插件，请先开启「允许原生插件」"
        override val ctrlReadDownloadedFailed = "无法读取下载的插件包"
        override val ctrlRollbackRestartSuffix = "，重启后生效"
        override val ctrlRollbackFailed = "回退失败"
        override val ctrlInstallFailed = "安装插件失败"
        override val ctrlWriteLocationFailed = "无法写入所选位置"
        override val ctrlNoWritePermission = "没有写入所选位置的权限"
        override val ctrlExportFailed = "导出失败"
        override val ctrlRiskNative = "这是原生插件，等同于运行任意程序：上面的权限只是声明，无法真正限制它。只安装你信任的插件"
        override val ctrlRiskNeteaseWrite = "这个插件可以修改你的网易云账号，只安装你信任的插件"

        override val featEvents = "播放事件"
        override val statusInvalidManifest = "清单无效"
        override val statusMissingPermissions = "有未确认的权限，重新导入插件后才能启用"
        override val statusDisabledDefault = "已停用"
        override val statusRestartRequired = "重启后生效"
        override val statusEnabled = "已启用"
        override val statusRunning = "运行中"
        override val statusStarting = "正在启动"
        override val layoutAutoOption = "自动（最近启用的插件）"
        override val layoutDisabledOption = "不使用"
        override val layoutBuiltinOption = "内置布局"
        override val activeBuiltinLayout = "正在使用内置布局"

        override fun playerLayoutRowTitle(areaLabel: String, optionLabel: String) = "$areaLabel：$optionLabel"
        override fun permissionLabel(permission: PluginPermission) = permission.label
        override fun playerLayoutAreaLabel(area: PlayerLayoutArea) = area.label
        override fun rollbackMessage(name: String, previousVersion: String) =
            "把「${name}」回退到 v${previousVersion}？当前版本不会保留，插件数据不变。"
        override fun deletePluginMessage(name: String) = "确定删除「${name}」吗？插件保存的数据也会一并删除。"
        override fun updateAvailableRowSubtitle(version: String) = "可更新到 v$version，到插件目录里更新"
        override fun versionUpgradeLabel(from: String, to: String) = "版本 $from → $to"
        override fun versionLabel(version: String) = "版本 $version"
        override fun providesLabel(features: String) = "提供：$features"
        override fun addedPermissionItem(label: String) = "· $label（新增）"
        override fun moreItemsSummary(count: Int) = "等共 $count 项"
        override fun pageInvalidDescription(reason: String) = "页面描述无效：$reason"
        override fun pluginSettingsTitle(name: String) = "$name 设置"
        override fun catalogPermissionCount(count: Int) = "$count 项权限"
        override fun catalogServerStatus(code: Int) = "服务器返回 $code"
        override fun catalogReadFailed(reason: String) = "读取目录失败：$reason"
        override fun catalogDownloadFailed(reason: String) = "下载失败：$reason"
        override fun ctrlRolledBack(version: String, restartSuffix: String) = "已回退到 v${version}$restartSuffix"
        override fun ctrlUpgraded(name: String, restartSuffix: String) = "已升级「${name}」$restartSuffix"
        override fun ctrlInstalled(name: String, restartSuffix: String) = "已安装并启用「${name}」$restartSuffix"
        override fun ctrlExported(name: String) = "已导出「${name}」"
        override fun featPlayerLayouts(count: Int) = "播放器布局 $count 处"
        override fun featPages(count: Int) = "页面 $count 个"
        override fun featAudioSources(count: Int) = "音源 $count 个"
        override fun featLyricsSources(count: Int) = "歌词源 $count 个"
        override fun featCommands(count: Int) = "命令 $count 个"
        override fun featSettings(count: Int) = "设置 $count 项"
        override fun featContentSources(count: Int) = "内容源 $count 个"
        override fun featDownloadSources(count: Int) = "下载源 $count 个"
        override fun featBackdrops(count: Int) = "动态背景 $count 个"
        override fun statusLoadFailed(reason: String) = "无法加载：$reason"
        override fun statusRunningError(error: String) = "运行中，最近一次出错：$error"
        override fun activePluginLayout(pluginName: String) = "正在使用「${pluginName}」的布局"
    }
}
