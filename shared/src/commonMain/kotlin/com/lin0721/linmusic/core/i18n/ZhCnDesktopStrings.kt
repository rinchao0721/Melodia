package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.DesktopStrings

internal object ZhCnDesktopStrings : DesktopStrings {
    // 壳层、窗口控制与标题栏
    override val navBackDesc = "后退"
    override val navForwardDesc = "前进"
    override val windowMinimizeDesc = "最小化"
    override val windowMaximizeDesc = "最大化"
    override val windowRestoreDesc = "还原"
    override val windowCloseDesc = "关闭"
    override val browseTooltip = "浏览"
    override val localSearchPlaceholder = "搜索本地歌曲、专辑、歌手"
    override val addAccountLimitReached = "添加账号（已达上限）"
    override val titleBarButtonsMenuHeader = "标题栏按钮"
    override val enterEditSortAction = "编辑排序"
    override val exitEditAction = "退出编辑"
    override val titleBarHome = "首页"
    override val titleBarRecognition = "听歌识曲"
    override val titleBarMessages = "消息"
    override val titleBarDownloads = "下载"
    override val titleBarPersonalFm = "私人FM"
    override val titleBarDailyRecommend = "每日推荐"
    override val titleBarSettings = "设置"
    override val titleBarLocalMusic = "本地音乐"
    override val titleBarRecentPlay = "最近播放"
    override val slotCenterStart = "中间左侧"
    override val slotCenterEnd = "中间右侧"
    override val slotTrailing = "右侧"
    override val hiddenSectionLabel = "已隐藏"
    override val allButtonsShown = "全部按钮均已显示"
    override val noButtonsInSlot = "暂无按钮"

    // 侧边栏快捷入口与音乐库桌面交互
    override val shortcutPersonalFm = "私人FM"
    override val shortcutHeartMode = "心动模式"
    override val shortcutSimilarRoaming = "相似歌曲漫游"
    override val shortcutDailyRecommend = "每日推荐"
    override val shortcutCloud = "云盘"
    override val shortcutLocalMusic = "本地音乐"
    override val shortcutRoamingDisabledHint = "相似歌曲漫游（请先播放一首云端歌曲）"
    override val shortcutsMenuHeader = "快捷入口"
    override val expandLibraryDesc = "展开音乐库"
    override val collapseLibraryDesc = "收起音乐库"
    override val restoreLibraryDesc = "收回音乐库"
    override val refreshLibraryDesc = "刷新音乐库"
    override val sortAndViewTooltip = "排序与视图"
    override val viewModeHeader = "视图模式"
    override val viewModeCompactList = "紧凑列表"
    override val viewModeList = "列表"
    override val viewModeSmallGrid = "小网格"
    override val viewModeLargeGrid = "大网格"
    override val createLocalPlaylistDesc = "新建本地歌单"
    override val addPlaylistMenu = "添加歌单"
    override val setPrivatePlaylistTitle = "设为隐私歌单"
    override val setPrivatePlaylistSubtitle = "仅自己可见"
    override val cloudLoginPrompt = "登录后即可查看云盘"
    override val cloudEmptyToast = "云盘里还没有歌曲"
    override val playlistEmptyToast = "歌单里还没有歌曲"
    override val noSongsToast = "还没有歌曲"
    override val removeFromLibraryAction = "从音乐库移除"
    override val playAllNextAction = "全部加入下一首播放"
    override val uploadAllToCloudAction = "全部上传到云盘"
    override val addFolderMenuAction = "添加文件夹"
    override val addAudioFilesMenuAction = "添加歌曲文件"
    override val rescanMenuAction = "重新扫描"
    override val removePlaylistMenuAction = "移除歌单"
    override val copyPlaylistLink = "复制歌单链接"
    override val copyAlbumLink = "复制专辑链接"
    override val copyArtistLink = "复制歌手链接"
    override val copyRadioLink = "复制电台链接"
    override val copyProgramLink = "复制节目链接"
    override val copySongLink = "复制歌曲链接"
    override val copySongInfo = "复制歌曲信息"
    override val copiedSongInfoToast = "已复制歌曲信息"

    // 系统托盘与关闭/启动行为
    override val trayShowMainWindow = "显示主窗口"
    override val trayMiniPlayer = "迷你播放器"
    override val trayDesktopLyric = "桌面歌词"
    override val trayLockDesktopLyric = "锁定桌面歌词"
    override val trayExit = "退出"
    override val closeActionTitle = "关闭主窗口时"
    override val closeActionMinimizeToTray = "最小化到托盘"
    override val closeActionExit = "直接退出"
    override val autoStartTitle = "开机自动启动"
    override val autoStartUnsupported = "当前系统暂不支持"
    override val autoStartInstallerOnly = "仅安装版可用"
    override val autoStartUpdateFailedToast = "修改开机启动失败"

    // 全局快捷键与媒体键
    override val hotkeysCategory = "快捷键"
    override val mediaKeysTitle = "系统媒体控制（媒体键与系统播放卡片）"
    override val mediaKeysFallbackSubtitle = "系统卡片不可用，已改用全局媒体键"
    override val globalHotkeysTitle = "全局热键"
    override val globalHotkeysSubtitle = "点击组合键后按下新的快捷键即可修改"
    override val hotkeyPlayPause = "播放/暂停"
    override val hotkeyPrevious = "上一首"
    override val hotkeyNext = "下一首"
    override val hotkeyVolumeUp = "音量加"
    override val hotkeyVolumeDown = "音量减"
    override val hotkeyToggleDesktopLyric = "桌面歌词开关"
    override val hotkeyToggleDesktopLyricLock = "锁定/解锁桌面歌词"
    override val hotkeyOccupiedSubtitle = "已被其他程序占用，未生效"
    override val hotkeyPromptPressKeys = "请按下组合键…"
    override val hotkeyUnset = "未设置"
    override val hotkeyClearDesc = "清除"
    override val hotkeyUnsupportedKey = "不支持该按键"
    override val hotkeyModifierRequired = "快捷键需要包含 Ctrl 或 Alt"

    // 渲染后端、设置分类与桌面端布局配置
    override val settingsCategoryInterfaceLyrics = "界面与歌词"
    override val settingsCategorySystemWindow = "系统与窗口"
    override val settingsCategoryStorageDownload = "存储与下载"
    override val settingsCategorySource = "音源与换源"
    override val settingsCategoryNetwork = "网络"
    override val settingsCategoryPlugins = "插件"
    override val settingsSearchEmptyHint = "换个关键词试试，或清除搜索查看全部设置"
    override val renderBackendTitle = "渲染方式"
    override val renderBackendSubtitle = "出现黑屏、闪烁或花屏时可尝试切换，重启后生效"
    override val renderBackendAuto = "自动"
    override val renderBackendDirect3d = "DirectX"
    override val renderBackendOpenGl = "OpenGL"
    override val renderBackendSoftware = "软件渲染"
    override val renderBackendChangedToast = "渲染方式已更改，重启后生效"
    override val renderFallbackOptionOpenGl = "改用 OpenGL"
    override val renderFallbackOptionContinue = "继续使用当前方式"
    override val renderFallbackDialogMessage =
        "Melodia 上次运行时意外退出，可能是 DirectX 渲染出现问题。\n是否改用 OpenGL 渲染？之后可在 设置 › 界面与歌词 › 渲染方式 中修改。"
    override val uiScaleSubtitleDesktop = "整体放大界面，松手后生效"
    override val nowPlayingCardsTitle = "正在播放面板信息卡片"
    override val nowPlayingCardsSubtitle = "拖动调整信息卡片的顺序，关闭开关可隐藏对应卡片"
    override val titleBarButtonsSubtitle = "拖动调整同区域顺序，下拉切换位置，开关控制显隐（也可在标题栏右键自定义）"
    override val libraryShortcutsTitle = "音乐库快捷入口"
    override val libraryShortcutsSubtitle = "拖动调整快捷入口顺序，开关控制侧栏显示（也可右键侧栏快捷入口区快速勾选）"
    override val dragReorderTooltip = "拖动排序"
    override val playlistPrivateTitle = "新建歌单默认设为隐私"
    override val playlistPrivateSubtitle = "创建歌单对话框中的隐私开关以此为初始值"
    override val accountNeteaseSectionTitle = "网易云音乐账号"
    override val accountNeteaseGroup = "网易云音乐"
    override val accountNeteaseListTitle = "已登录网易云账号"
    override val accountNeteaseEmpty = "尚未登录网易云音乐账号"
    override val accountNeteaseLoginButton = "登录网易云"
    override val accountNeteaseAddButton = "添加网易云帐号"
    override val accountKugouSectionTitle = "酷狗音乐账号"
    override val accountKugouGroup = "酷狗音乐"
    override val accountKugouListTitle = "已登录酷狗账号"
    override val accountKugouEmpty = "尚未登录酷狗音乐账号，登录后可使用酷狗收藏与 VIP 音源解析"
    override val accountKugouLoginButton = "登录酷狗音乐"
    override val accountKugouAddButton = "添加酷狗帐号"
    override val accountKugouConfigGroup = "酷狗平台配置"
    override val accountActiveBadge = "当前活跃"

    // 迷你播放器与桌面独立歌词窗
    override val miniPlayerWindowTitle = "Melodia 迷你播放器"
    override val miniPlayerGroup = "迷你播放器"
    override val miniPlayerStyleTitle = "默认样式"
    override val miniPlayerStyleSubtitle = "悬停迷你播放器时也可点右上角按钮切换"
    override val miniPlayerAlwaysOnTopTitle = "始终置顶"
    override val miniPlayerStyleBar = "横条"
    override val miniPlayerStyleCard = "方卡"
    override val miniPlayerStyleLyric = "歌词卡"
    override val miniLyricSizeSmall = "小"
    override val miniLyricSizeMedium = "中"
    override val miniLyricSizeLarge = "大"
    override val miniLyricFontSizeTitle = "歌词字号"
    override val miniLyricFontSizeSubtitle = "歌词卡的基准字号，窗口拉宽后按比例放大"
    override val miniLyricSecondaryTitle = "歌词第二行"
    override val miniLyricKaraokeTitle = "逐字高亮"
    override val miniLyricKaraokeSubtitle = "关闭后当前行整行高亮"
    override val miniLyricSideLinesTitle = "显示上下行"
    override val miniLyricAlignTitle = "歌词对齐"
    override val miniPlayerLyricsLoading = "歌词加载中"
    override val miniPlayerSwitchStyleDesc = "切换样式"
    override val miniPlayerRestoreDesc = "还原主窗口"
    override val miniPlayerCloseDesc = "关闭迷你播放器"
    override val miniPlayerPlayModeDesc = "循环模式"
    override val desktopLyricWindowTitle = "Melodia 桌面歌词"
    override val desktopLyricGroup = "桌面歌词"
    override val desktopLyricShowTitle = "显示桌面歌词"
    override val desktopLyricLockSubtitle = "锁定后鼠标穿透歌词窗口；也可在托盘菜单或双击歌词切换"
    override val desktopLyricScaleDesc = "缩放歌词"
    override val desktopLyricLockActionDesc = "锁定歌词"
    override val desktopLyricCloseDesc = "关闭桌面歌词"
    override val desktopLyricOpenDesc = "开启桌面歌词"
    override val lyricsViewFullscreenDesc = "全屏"
    override val lyricsViewExitFullscreenDesc = "退出全屏"
    override val lyricsViewAutoHideSubtitle = "鼠标无操作或移出窗口后隐藏，移动鼠标重新呼出"
    override val lyricsViewCollapseFullscreenDesc = "收起全屏歌词"

    // 桌面缓存管理、缓存迁移、日志与下载器
    override val cacheGroup = "缓存"
    override val cacheLimitTitle = "缓存容量上限"
    override val cacheLimitSubtitle = "歌曲、图片、歌词与离线数据合计，超出后淘汰最久未使用的缓存"
    override val cacheDirTitle = "缓存目录"
    override val cacheDirPickerTitle = "选择缓存目录"
    override val cacheDirPendingRestart = "（重启后生效）"
    override val cacheCancelRelocation = "取消迁移"
    override val cacheDirAlreadyActiveToast = "缓存目录已是当前使用的位置"
    override val cacheDirChangedToast = "缓存目录已更改，重启后生效"
    override val cacheRelocationCancelledToast = "已取消迁移"
    override val cacheUsedSpaceTitle = "已用空间"
    override val cacheClearTitle = "清除缓存"
    override val cacheClearConfirmMessage = "将清除已缓存的歌曲、图片和歌词，离线数据会保留。已缓存的歌曲在离线时将无法播放。"
    override val cacheNothingToClearToast = "没有可清除的缓存"
    override val cacheErrorNotExist = "所选目录不存在"
    override val cacheErrorNested = "不能选择缓存目录内部或包含缓存目录的位置"
    override val cacheErrorCreateFailed = "无法在所选目录创建缓存文件夹"
    override val cacheErrorNotWritable = "所选目录不可写"
    override val cacheErrorDiskFull = "目标磁盘空间不足"
    override val logFileTitle = "日志文件"
    override val logOpenDirButton = "打开目录"
    override val logOpenDirFailedToast = "无法打开日志目录"
    override val downloadPickerTitle = "选择下载目录"
    override val downloadScanPickerTitle = "选择要扫描的下载目录"
    override val downloadScanEmptyToast = "该目录下没有找到音频文件"
    override val downloaderDirUnavailable = "下载目录不可用，请到设置里重新选择"
    override val downloaderTaskFailedFallback = "下载异常"
    override val downloaderNetworkRetry = "网络异常，请检查网络后重试"

    // MPV 音频设备、频谱与播放提示
    override val audioDevicePanelTitle = "输出设备"
    override val audioDeviceCloseDesc = "关闭设备面板"
    override val audioDeviceNoneDetected = "未检测到输出设备"
    override val audioDeviceSystemDefault = "系统默认"
    override val audioDeviceOpenPanelTooltip = "打开设备面板"
    override val audioDeviceDisconnectedToast = "输出设备已断开，已切回系统默认"
    override val audioDeviceSwitchFailedToast = "切换输出设备失败"
    override val audioDeviceBusyToast = "输出设备被占用或不可用"
    override val exclusiveOutputTitle = "独占输出"
    override val exclusiveOutputSubtitle = "绕过系统混音直接输出到设备，播放期间其他应用没有声音；开启后会关闭歌曲淡入淡出，也无法识别系统声音"
    override val exclusiveOutputFallbackToast = "独占输出不可用，本次已改用共享模式"
    override val dlnaDeviceSectionTitle = "DLNA 设备（测试版）"
    override val dlnaScanning = "扫描中…"
    override val dlnaSearchingLan = "正在搜索局域网内的 DLNA 设备…"
    override val dlnaNoDeviceFound = "未发现 DLNA 设备，请确认设备与电脑在同一局域网且已开启投屏或 DLNA 功能"
    override val dlnaCastingStatus = "DLNA 投放中"
    override val dlnaFirewallBlockedToast = "电视未能读取音频，请在 Windows 防火墙中允许 Melodia 访问专用网络"
    override val playbackComponentUnavailable = "播放组件加载失败，当前无法播放，详见日志"
    override val playbackTrackUnavailable = "这首歌暂时无法播放"
    override val playbackNoPluginForPlatform = "当前平台暂无可用换源插件"
    override val playbackStoppedConsecutiveFailures = "连续多首无法播放，已停止"
    override val spectrumUnsupported = "当前系统不支持频谱"
    override val volumeMuteDesc = "静音"
    override val volumeUnmuteDesc = "取消静音"
    override val qualityYes = "是"
    override val qualityNo = "否"
    override val qualityStreamSection = "音频流"
    override val qualityOutputSection = "输出与来源"
    override val qualityOutputFormatLabel = "输出采样率/格式"
    override val qualityResampledLabel = "是否重采样"

    // 桌面 WebView 登录、识曲录音与原生插件宿主
    override val webLoginBrowserNotFound = "未找到可用于网页登录的浏览器，请改用扫码登录"
    override val webLoginPortAllocFailed = "分配调试通信端口失败"
    override val webLoginTempDirFailed = "创建临时用户数据目录失败"
    override val webLoginWindowStartFailed = "登录窗口启动失败"
    override val webLoginCommTimeout = "与登录窗口建立通信超时"
    override val webLoginWindowOpened = "已调起网易云官方网页登录窗口"
    override val webLoginWindowGuide = "请在弹出的官方页面中完成登录，完成后将自动同步并关闭窗口"
    override val webLoginReopenButton = "重新打开登录窗口"
    override val cookieLoginPlaceholder = "在浏览器登录 music.163.com 后，复制 Cookie 中 MUSIC_U 的值粘贴到这里"
    override val kugouPhoneSyncingProfile = "登录成功，正在同步资料…"
    override val kugouLoginSuccessTitle = "登录成功"

    override val recognitionMicUnavailableTitle = "无法使用麦克风"
    override val recognitionMicPermissionDesktopHint = "请在系统设置的隐私设置中允许应用访问麦克风"
    override val recognitionStartButton = "开始识别"
    override val recognitionModePlaybackDesktop = "系统声音"
    override val recognitionPlaybackSubtitleDesktop = "识别电脑正在播放的声音"
    override val recognitionMicSubtitleDesktop = "让麦克风听一段正在播放的音乐"
    override val recognitionExclusiveBlockedTooltip = "独占输出开启时无法录制系统声音"
    override val recognitionEngineFailedLogHint = "识别组件加载失败，详见日志"
    override val recognitionPlaybackSilentDesktop = "没有录到声音，请确认电脑正在播放"
    override val recognitionMicSilentDesktop = "没有采集到声音，请检查麦克风及系统的麦克风权限"
    override val recognitionPlaybackRecorderFailedDesktop = "系统内录启动失败，请重试或改用麦克风"
    override val recognitionMicRecorderFailedDesktop = "麦克风不可用，可能未连接或正被其他应用占用"
    override val recognitionHistoryDeleteAction = "从识别历史删除"
    override val recognitionCaptureUnsupported = "当前系统不支持内录"
    override val recognitionMicNoPermission = "无权访问麦克风"
    override val recognitionMicBusy = "麦克风被占用"
    override val recognitionMicNoneAvailable = "没有可用的麦克风"
    override val recognitionAfpEngineUnavailable = "指纹引擎不可用"
    override val recognitionAfpEngineTimeout = "指纹引擎加载超时"
    override val recognitionAfpEngineLoadFailed = "指纹引擎加载失败"

    override val pluginNativeBadge = "原生"
    override val pluginDynamicBackdropTitle = "动态背景"
    override val pluginDynamicBackdropUnused = "未使用"
    override val pluginAllowNativeTitle = "允许原生插件"
    override val pluginAllowNativeSubtitle = "原生插件在主进程运行，等同于运行任意程序。关闭后立即卸载，开启后重启生效"
    override val pluginAllowNativeDialogTitle = "允许原生插件？"
    override val pluginAllowNativeDialogMessage =
        "原生插件在主进程运行，可以读写你的文件、访问网络和账号，权限声明无法限制它。崩溃也可能带崩应用，下次启动会自动停用导致崩溃的插件；用 --safe-mode 启动可跳过所有原生插件。"
    override val pluginNativeReasonSafeMode = "安全模式下未加载"
    override val pluginNativeReasonNotAllowed = "「允许原生插件」未开启"
    override val pluginNativeCrashReason = "上次启动时导致应用退出，已自动停用"
    override val pluginNativeLoadFailed = "加载失败"
    override val pluginNativeInvalidDir = "安装目录无效"
    override val pluginNativeMissingMain = "清单缺少入口类"
    override val pluginNativeUnloaded = "插件已卸载"

    // 文件对话框、联动弹窗及各页面桌面端补充
    override val pickMusicFolderTitle = "选择音乐文件夹"
    override val pickAudioFilesTitle = "选择歌曲文件"
    override val pickCoverImageTitle = "选择封面"
    override val pickPlaylistCoverTitle = "选择歌单封面"
    override val pickFontFilesTitle = "选择字体文件"
    override val pickSkinFileTitle = "选择皮肤包"
    override val exportThemeTitle = "导出当前主题"
    override val pickPluginFileTitle = "选择插件包"
    override val exportPluginTitle = "导出插件"
    override val pickLxScriptTitle = "选择 LX 插件脚本或压缩包"
    override val importLyricFilterTitle = "导入歌词过滤规则"
    override val exportLyricFilterTitle = "导出歌词过滤规则"
    override val pickExcludedFolderTitle = "选择要排除的文件夹"
    override val saveCoverImageTitle = "保存封面图片"
    override val saveShareImageTitle = "保存分享图片"
    override val revealInFileManager = "在文件夹中显示"
    override val fileNotFoundOrCannotOpen = "文件不存在或无法打开"
    override val saveAsAction = "另存为…"
    override val copyImageAction = "复制图片"
    override val imageCopiedToast = "已复制图片"
    override val imageLoadInvalidOrTooLarge = "图片文件无效或超过 30MB"
    override val imageReadUnsupportedFormat = "无法读取该图片，请选择 JPG 或 PNG"
    override val imageProcessFailed = "无法处理该图片"

    override val lanLinkStatusTitle = "连接与同步状态"
    override val lanLinkPairNewDeviceButton = "配对新设备"
    override val lanLinkPairedBadge = "已配对"
    override val lanLinkPairInstructions = "请在手机端「网络设置 → 局域网联动」中搜索并选择本机，输入以下 6 位配对码："
    override val lanLinkRefreshCodeButton = "刷新配对码"
    override val realIpConfigButton = "配置 IP"
    override val realIpDialogTitle = "自定义国内 IP"
    override val realIpDialogPrompt = "填写一个国内 IPv4 地址，留空则每次启动随机选取："
    override val realIpDialogInvalid = "IP 地址格式不正确"
    override val realIpDialogPlaceholder = "例如 116.25.1.1"
    override val unmConfigButton = "配置接口"
    override val unmDialogTitle = "配置换源服务接口"
    override val unmDialogPrompt = "填写 UNM Utils 服务的基础访问 URL（末尾无需斜杠）："
    override val unmDialogPlaceholder = "例如 https://your-unm-server.com"
    override val unmNotConfigured = "未配置"

    override val lxPickFileButton = "选取文件 (.js/.zip/.7z)"
    override val lxPasteImportButton = "粘贴脚本或链接导入"
    override val fontGlobalTitle = "全局字体"
    override val fontGlobalSubtitle = "应用内默认字体，未单独指定用途时生效"
    override val fontPerRoleSubtitle = "按用途单独指定（标题 / 歌词 / 数字）"
    override val fontImportedTitle = "已导入字体"
    override val fontImportedSubtitle = "支持多选 .ttf / .otf，按家族名自动归组"
    override val fontEmptyList = "暂无已导入字体"
    override val fontNoSearchMatch = "没有匹配的字体"
    override val fontNoneImportedToast = "未导入任何字体"
    override val fontSearchPlaceholder = "搜索字体"
    override val fontDeleteDesc = "删除字体"
    override val themeCustomTooltip = "自定义"
    override val themeCustomEditTooltip = "自定义 · 点角标修改"
    override val themeColorHexLabel = "十六进制"
    override val updateViewNewVersionButton = "查看新版本"
    override val updateReleaseLinkCopiedToast = "无法打开浏览器，已复制发布页链接"
    override val updateOpenBrowserFallbackToast = "无法打开浏览器，请手动访问 GitHub 发布页"

    override val nowPlayingTitle = "正在播放"
    override val showNowPlayingTooltip = "显示“正在播放”"
    override val hideNowPlayingTooltip = "隐藏“正在播放”"
    override val closeNowPlayingDesc = "关闭正在播放"
    override val prevArtistDesc = "上一位歌手"
    override val nextArtistDesc = "下一位歌手"
    override val scrollLeftDesc = "向左"
    override val scrollRightDesc = "向右"
    override val showMoreLyricsAction = "显示更多"
    override val sleepTimerCustomPlaceholder = "自定义分钟数"
    override val playerButtonsLeftSlot = "左侧槽位"
    override val playerButtonsRightSlot = "右侧槽位"

    override val localBindFolderOptional = "绑定文件夹（可选）"
    override val localBindFolderHint = "绑定后会自动收录文件夹内的歌曲"
    override val localEmptyTracksAllHint = "还没有本地歌曲，先添加一个本地歌单吧"
    override val localEmptyTracksPlaylistHint = "还没有歌曲，添加文件夹或歌曲文件即可收录"
    override val localEmptyLibraryDesktopHint = "暂无本地歌曲，可在左侧新建歌单并添加文件夹"
    override val localDbFailedHint = "本地曲库加载失败，仅显示下载记录，时长与封面可能缺失"
    override val localDbFailedCheckLogs = "本地曲库加载失败，请查看日志"
    override val localScanAutoOnStartup = "启动时会自动扫描本地歌单绑定的文件夹"
    override val localScanExcludedTitle = "排除文件夹"
    override val localScanExcludedEmpty = "扫描文件夹时跳过这些子文件夹"
    override val localScanNowButton = "立即扫描"
    override val localMatchTitle = "匹配网易云歌曲"
    override val localMatchChangeAction = "更改网易云匹配"
    override val localMatchFixAction = "纠正匹配"
    override val localMatchDetachAction = "解除匹配"
    override val localMatchStatePending = "等待自动匹配"
    override val localMatchStateAuto = "已自动匹配"
    override val localMatchStateManual = "已手动匹配"
    override val localMatchStateNotFound = "未找到匹配的歌曲"
    override val localMatchStateDetached = "已解除匹配"
    override val localMatchSearchFailed = "搜索失败，请检查网络后重试"
    override val localMatchNoResults = "没有找到相关歌曲，换个关键词试试"
    override val localTagYearPlaceholder = "如 2024"
    override val localTagTrackNumPlaceholder = "如 3 或 3/12"
    override val localTagEmbeddedLyricsLabel = "内嵌歌词（LRC 格式）"
    override val localTagUnsupportedRead = "无法读取该文件的标签，暂不支持编辑这种格式。"
    override val localTagSaveFailedReadOnly = "保存失败，文件可能正在播放或为只读"

    override val cloudUploadTooltip = "云盘上传"
    override val cloudUploadSongButton = "上传歌曲"
    override val cloudUploadFolderButton = "上传文件夹"
    override val cloudUploadNoAudioFiles = "没有可上传的音频文件"
    override val cloudUploadAllAlreadyQueued = "这些歌曲已在上传队列中"
    override val cloudUploadQueueHeader = "云盘上传"
    override val cloudUploadStatusQueued = "等待上传"
    override val cloudUploadStatusChecking = "正在校验文件"
    override val cloudUploadStatusPreparing = "正在准备上传"
    override val cloudUploadStatusPublishing = "正在发布到云盘"
    override val cloudUploadStatusSucceeded = "已上传"
    override val cloudUploadStatusFailed = "上传失败"

    override val downloadsTabAll = "全部"
    override val downloadsPanelTitle = "下载管理"
    override val downloadsPanelCloseDesc = "关闭下载管理"
    override val downloadsCancelAll = "全部取消"
    override val downloadsSkippedExisting = "已存在，已跳过"
    override val downloadsTooltipDownloaded = "已下载，点击重新选择音质"

    override val chatSelectConversationTitle = "选择一个会话开始聊天"
    override val chatSelectConversationSubtitle = "也可从好友主页发私信，或在歌曲菜单中选择「分享」"
    override val chatInputPlaceholderDesktop = "发送私信...（Enter 发送，Shift+Enter 换行）"
    override val chatLoadAllDone = "已显示全部消息"
    override val chatPlayThisSongBadge = "单曲 · 正在播放"

    override val shareSelectLyricsHint = "在左侧选择要分享的歌词"
    override val shareSectionType = "类型"
    override val shareSectionStyle = "样式"
    override val shareSectionBackground = "背景"
    override val shareSectionAspectRatio = "比例"
    override val shareSectionQrCode = "二维码"
    override val shareSectionLyricFont = "歌词字体"
    override val shareSectionFontSize = "字号"
    override val shareSectionFontWeight = "字重"
    override val shareSectionAlign = "对齐"
    override val shareBgAuto = "自动"
    override val shareBgBlurCover = "模糊封面"

    override val searchEmptyHintDesktop = "在上方搜索框输入关键词后按回车搜索"
    override val searchLocalHintDesktop = "在上方搜索框输入关键词搜索本地歌曲、专辑、歌手"
    override val searchLocalEmptyDesktop = "未找到匹配的本地内容"
    override val listenTogetherEmptyQueueDesktop = "还没有歌曲，点「添加歌曲」一起点歌"
    override val listenTogetherInviteCopied = "邀请文案已复制，发给好友粘贴加入"
    override val playlistHeaderTitle = "标题"
    override val playlistHeaderAlbum = "专辑"
    override val playlistHeaderAdded = "添加日期"
    override val playlistHeaderDuration = "时长"
    override val playlistSortAsc = "升序"
    override val playlistSortDesc = "降序"
    override val playlistSortByHeader = "排序依据"
    override val playlistLocalFallbackTag = "本地歌单"
    override val playlistLocalDefaultName = "本地歌单"

    // 参数化文案构建函数
    override fun messagesButtonTooltip(unreadCount: Int) =
        if (unreadCount > 0) "消息 · $unreadCount 条未读" else "消息"

    override fun downloadsProgressTooltip(percent: Int) = "下载中 $percent%"

    override fun shortcutExitSuffix(title: String) = "$title · 点击退出"

    override fun shortcutReturnSuffix(title: String) = "$title · 点击返回"

    override fun localFolderSubtitle(count: Int) = "文件夹 · $count 首"

    override fun localArtistSubtitle(count: Int) = "歌手 · $count 首"

    override fun localAlbumSubtitle(artist: String) = "专辑 · $artist"

    override fun trayTooltipPlaying(trackText: String) = "Melodia - $trackText"

    override fun trayHeaderPlaying(trackText: String) = "正在播放：$trackText"

    override fun hotkeyConflictReassigned(comboLabel: String, actionLabel: String) =
        "$comboLabel 已从「$actionLabel」移除"

    override fun settingsSearchResultCount(count: Int) = "找到 $count 项设置"

    override fun nowPlayingCardsCollapsed(visible: Int, total: Int) =
        "已显示 $visible/$total 张，展开可调整顺序与显隐"

    override fun titleBarButtonsCollapsed(visible: Int, total: Int) =
        "已显示 $visible/$total 项，展开可调整位置与显隐"

    override fun libraryShortcutsCollapsed(visible: Int, total: Int) =
        "已显示 $visible/$total 项，展开可调整顺序与显隐"

    override fun accountNeteaseSwitchedToast(name: String) = "已切换网易云账号至 $name"

    override fun accountNeteaseLoggedOutToast(name: String) = "已退出网易云账号 $name"

    override fun accountKugouSwitchedToast(name: String) = "已切换酷狗账号至 $name"

    override fun accountKugouLoggedOutToast(name: String) = "已退出酷狗账号 $name"

    override fun crossfadeSeconds(secondsText: String) = "$secondsText 秒"

    override fun cacheRelocating(copied: String, total: String) = "正在迁移缓存：$copied / $total"

    override fun cacheDirChangeFailedToast(reason: String) = "更改缓存目录失败：$reason"

    override fun cacheUsageSummary(
        total: String,
        audio: String,
        image: String,
        lyrics: String,
        metadata: String
    ) = "$total（歌曲 $audio · 图片 $image · 歌词 $lyrics · 离线数据 $metadata）"

    override fun cacheClearedToast(sizeText: String) = "已清除缓存，释放 $sizeText"

    override fun cacheErrorCopyFailed(reason: String) = "复制失败：$reason"

    override fun downloadScanCompletedToast(count: Int) =
        "已扫描 $count 个音频文件，打开歌单或下载时会自动识别"

    override fun downloaderSingleCompleted(songName: String) = "《$songName》下载完成"

    override fun downloaderSingleSkipped(songName: String) = "《$songName》已下载过"

    override fun downloaderSingleFailed(songName: String, reason: String) =
        "《$songName》下载失败：$reason"

    override fun downloaderBatchCompleted(label: String, failedCount: Int): String {
        val suffix = if (failedCount > 0) "，$failedCount 首失败" else ""
        return "「$label」下载完成$suffix"
    }

    override fun audioDeviceSystemDefaultWithAo(ao: String) = "系统默认 ($ao)"

    override fun audioDeviceCurrentLabel(description: String) = "输出设备：$description"

    override fun dlnaCastFailed(title: String, reason: String) = "《$title》投放失败：$reason"

    override fun playbackTrackNoSource(title: String) = "《$title》暂无可用播放源"

    override fun playbackTrackCopyrightOrVip(title: String) = "《$title》暂无版权或需要会员"

    override fun webLoginLaunchFailed(reason: String) = "启动官方登录窗口失败: $reason"

    override fun kugouWelcomeUser(name: String) = "欢迎，$name"

    override fun recognitionPlaybackListening(progress: String) =
        "识别电脑正在播放的声音 · $progress"

    override fun pluginDynamicBackdropActive(pluginName: String, backdropName: String) =
        "正在使用「$pluginName」的$backdropName"

    override fun pluginPageRenderError(reason: String) = "页面出错：$reason"

    override fun pluginNativeCrashNotice(pluginName: String) =
        "「$pluginName」上次启动时导致应用退出，已自动停用"

    override fun pluginNativeReadFailed(reason: String) = "读取插件文件失败：$reason"

    override fun pluginNativeApiMismatch(required: String, hostMajor: Int) =
        "插件需要 API $required，当前应用提供 $hostMajor.x"

    override fun pluginNativeHashMismatch(jarName: String) =
        "$jarName 与安装时不一致，请重新导入"

    override fun pluginNativeNotImplementing(className: String) =
        "$className 没有实现 MelodiaPlugin"

    override fun pluginNativeClassNotFound(className: String) = "找不到入口类 $className"

    override fun pluginNativeMissingNoArgCtor(className: String) =
        "$className 需要公开的无参构造函数"

    override fun pluginNativeInstantiateFailed(className: String, reason: String) =
        "无法创建 $className：$reason"

    override fun pluginNativeTimeout(label: String, seconds: Long) =
        "$label 超过 $seconds 秒没有返回"

    override fun pluginNativeCallFailed(label: String, reason: String) = "$label 失败：$reason"

    override fun pluginNativeCallError(label: String, reason: String) = "$label 出错：$reason"

    override fun pluginNativeAutoDisabled(maxErrors: Int, reason: String) =
        "连续出错 $maxErrors 次，已自动停用：$reason"

    override fun pluginNativeBackdropStalled(id: String) = "动态背景 $id 长时间没有返回"

    override fun pluginNativeMissingPermission(permKey: String) = "缺少权限 $permKey"

    override fun savedCoverToFileToast(fileName: String) = "已保存封面到 $fileName"

    override fun savedToFileToast(fileName: String) = "已保存到 $fileName"

    override fun exportedToFileToast(fileName: String) = "已导出到 $fileName"

    override fun lanLinkPairedCountSubtitle(count: Int) = "已配对 $count 台设备"

    override fun lanLinkPairCountdown(seconds: Int, attempts: Int) =
        "有效期剩余 $seconds 秒 · 最多还可错误尝试 $attempts 次"

    override fun lxExpandRemaining(hiddenCount: Int) = "展开其余 $hiddenCount 个插件"

    override fun fontImportedPartialToast(imported: Int, failed: Int, reason: String) =
        "已导入 $imported 个字体，失败 $failed 个：$reason"

    override fun appVersionDev(version: String) = "开发版本 $version"

    override fun appVersionRelease(version: String, prerelease: Boolean) =
        if (prerelease) "Version $version（测试版）" else "Version $version"

    override fun appVersionUpdateAvailable(
        currentLabel: String,
        newVersion: String,
        prerelease: Boolean
    ) = "$currentLabel → 发现新版本 $newVersion${if (prerelease) "（测试版）" else ""}"

    override fun sleepTimerMinutes(minutes: Int) = "$minutes 分钟"

    override fun sleepTimerRangeHint(maxMinutes: Int) = "请输入 1-$maxMinutes"

    override fun playerButtonsConfiguring(slotLabel: String) =
        "正在配置：$slotLabel（点击预览中的左右按钮切换）"

    override fun localPlaylistNameDefaultPlaceholder(folderName: String) =
        "歌单名称（默认：$folderName）"

    override fun localRemovePlaylistConfirm(name: String) =
        "确定要移除歌单「$name」吗？磁盘上的音乐文件不会被删除。"

    override fun localScanExcludedCount(count: Int) = "已排除 $count 个文件夹"

    override fun localScanSecondsShort(sec: Int) = "短于 $sec 秒"

    override fun localScanProgress(done: Int, total: Int) = "正在扫描本地音乐 $done/$total"

    override fun localScanShortProgress(done: Int, total: Int) = "正在扫描 $done/$total"

    override fun cloudUploadProgressTooltip(percent: Int) = "云盘上传中 $percent%"

    override fun cloudUploadEnqueuedPartial(enqueued: Int) =
        "已加入上传队列 $enqueued 首，其余已在队列中"

    override fun cloudUploadEnqueuedAll(enqueued: Int) = "已加入上传队列 $enqueued 首"

    override fun cloudUploadSummary(succeeded: Int, total: Int, failed: Int) =
        if (failed > 0) "$succeeded/$total 首完成，$failed 首失败" else "$succeeded/$total 首完成"

    override fun cloudUploadStatusUploading(percent: Int) = "上传中 $percent%"

    override fun cloudUploadBatchFinished(succeeded: Int, failed: Int) =
        if (failed == 0) "云盘上传完成，共 $succeeded 首" else "云盘上传结束，$succeeded 首成功，$failed 首失败"

    override fun downloadsFinishedCount(finished: Int, total: Int) = "$finished / $total 首已完成"

    override fun downloadsEmptyFilter(filterLabel: String) = "没有${filterLabel}的任务"

    override fun chatLoadedCount(count: Int) = "已加载 $count 条"

    override fun shareSelectLyricsProgress(selected: Int, max: Int) =
        "选择歌词 · 已选 $selected/$max，原文与翻译可分别点选"

    override fun shareBgCoverColor(index: Int) = "封面取色 $index"

    override fun playlistMoreOptionsForTrack(title: String) = "更多有关《$title》的选项"

    // 浏览模块补充：艺人页
    override val artistTabAbout = "简介"
    override val artistKugouDownloadUnsupportedToast = "酷狗歌曲暂不支持下载"
    override val artistPlayHotSongsDesc = "播放热门歌曲"
    override fun artistFansCount(countText: String) = "${countText} 粉丝"
    override val artistBlockAction = "屏蔽"
    override val artistSimilarArtistsTitle = "相似歌手"

    // 浏览模块补充：歌单页与歌单弹窗
    override fun deletePlaylistConfirmMessage(name: String) = "确定要删除歌单「${name}」吗？"
    override val copyFailedToast = "复制失败"
    override val playlistNameAndDetailsTitle = "名称和详情"
    override val playlistPickedFromSongsHint = "根据歌单里的歌挑选"
    override val refreshBatchAction = "换一批"
    override val playlistRecommendedForYouLabel = "为你推荐"
    override val playlistPrivateLabel = "隐私歌单"
    override val playlistPublicLabel = "公开歌单"
    override val shuffleOnToast = "随机播放已开启"
    override val shuffleOffToast = "随机播放已关闭"
    override fun resourceCollectAction(label: String) = "收藏${label}"
    override fun resourceUncollectAction(label: String) = "取消收藏${label}"
    override fun resourceCommentsDesc(label: String) = "${label}评论"
    override fun copyResourceLinkAction(label: String) = "复制${label}链接"
    override val searchInPlaylistDesc = "在歌单内搜索"
    override val playlistNewCoverDesc = "新封面"
    override fun playlistNameCounterLabel(length: Int, max: Int) = "名称  ${length}/${max}"
    override val playlistIntroLabel = "简介"
    override val addMusicIdleHint = "输入关键词搜索要添加的歌曲"
    override val noSelfCreatedPlaylistsHint = "还没有自建歌单"
    override val alreadyInPlaylistDesc = "已在歌单中"
    override val noMatchingPlaylistsHint = "没有匹配的歌单"
    override val noPlaylistFoundHint = "未找到匹配的歌单"
    override fun collectJoinedSectionLabel(count: Int) = "已加入 · ${count}"
    override val collectOtherPlaylistsLabel = "其他歌单"
    override fun collectSaveChangesAction(count: Int) = "保存 ${count} 项更改"
    override val collectJoinedStateDesc = "已加入"
    override val collectNotJoinedStateDesc = "未加入"
    override val collectLikedAddedMessage = "已添加到“已点赞的歌曲”。"
    override val collectChangeAction = "更改"
    override val addToLikedSongsAction = "添加到“已点赞的歌曲”"
    override val addToMyFavoritesAction = "添加到“我喜欢的音乐”"

    // 浏览模块补充：首页与每日推荐
    override fun homePlayTitleDesc(title: String) = "播放${title}"
    override val collectPlaylistAction = "收藏歌单"
    override val homePrevPageDesc = "上一页"
    override val homeNextPageDesc = "下一页"
    override fun dailyLikedManyToast(count: Int) = "已喜欢 ${count} 首歌曲"
    override val dailyFeaturedLabel = "精选"
    override fun dailyPickedTodayText(count: Int) = "今天为你挑了 ${count} 首"
    override val dailyPickingSongsText = "正在为你挑选歌曲…"
    override val dailyLoadFailedRetryText = "加载失败，请重试"
    override val dailyPrevSourceDesc = "上一个来源"
    override val dailyNextSourceDesc = "下一个来源"
    override val dailySelectStyleDialogTitle = "选择日推风格"
    override val dailyNoMatchingStyleTags = "没有匹配的风格标签"
    override val dailyCalendarPrevMonthDesc = "上一月"
    override val dailyCalendarNextMonthDesc = "下一月"
    override val dailyLoginRequiredNetease = "请先登录网易云账号后查看每日推荐"
    override val dailyHistoryEmptyRecords = "暂无可用的历史日推记录"
    override fun dailyAddedPlayNextToast(count: Int) = "已将 ${count} 首加入下一首播放"
    override val dailyStyleSearchHint = "搜索风格标签…"
    override val categoryEmptyPlaylistsHint = "这个分类下暂时没有歌单"

    // 浏览模块补充：播客
    override val radioFetchingRangeText = "正在拉取指定区间节目…"
    override val radioBatchSelectAction = "批量选择"
    override val radioRangeSelectAction = "按区间选"
    override fun radioConfirmSelectedCount(count: Int) = "确认选中（${count} 期）"
    override val radioOldestFirstLabel = "最早优先"
    override val radioNewestFirstLabel = "最新优先"
    override val radioRangeStartLabel = "起始期数"
    override val radioRangeEndLabel = "结束期数"
    override val radioSubsEmptyHint = "还没有订阅的电台，在电台详情页点「订阅」，更新会出现在这里"
    override val radioMultiSelectEpisodesAction = "多选节目"

    // 浏览模块补充：音乐库、搜索与曲目菜单
    override val pinPlaylistAction = "置顶歌单"
    override val localAllTracksName = "全部本地歌曲"
    override val heartModeNoCloudInfoToast = "当前歌曲暂无云端信息，无法开启心动模式"
    override val playCloudSongFirstToast = "请先播放一首云端歌曲"
    override val searchRecentHeader = "最近的搜索记录"
    override val clearRecentSearchesAction = "清空最近的搜索记录"
    override fun searchSongEntrySubtitle(artists: String) = "歌曲 · ${artists}"
    override val resolvingLinkText = "解析链接中…"
    override fun tapToOpenTypeText(typeLabel: String) = "点击打开${typeLabel}"
    override val viewArtistAction = "查看歌手"
    override val openArtistAction = "打开歌手"
    override val unfollowAction = "取消关注"
    override val openRadioAction = "打开电台"
    override val unsubscribeAction = "取消订阅"
    override val viewAlbumAction = "查看专辑"
    override val clearSearchDesc = "清除搜索"
    override fun librarySongCountQuota(total: Int, used: String, max: String) = "${total} 首 · ${used} / ${max}"
    override val librarySearchPlaceholder = "在音乐库中搜索"
    override fun noContentForQueryText(query: String) = "未找到与“${query}”相关的内容"
    override val loginToViewPlaylistsTitle = "登录后查看你的歌单"
    override val loginToViewPlaylistsHint = "收藏的歌单、专辑和艺人会显示在这里"
    override fun searchAlbumRowText(name: String, artist: String, count: Int) = "${name} · ${artist} (${count} 首)"
    override fun searchArtistRowText(name: String, count: Int) = "${name} (${count} 首)"
    override val searchNoResultsText = "没有找到相关结果"
    override fun searchNoResultsOnPlatform(platform: String) = "在 ${platform} 没有找到相关结果"

    // 浏览模块补充：其他还原项
    override val lyricFilterClearCurrentList = "清空当前列表"
    override val accountMenuDesc = "账户"
}
