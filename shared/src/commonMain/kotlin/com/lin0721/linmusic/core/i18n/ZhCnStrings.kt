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

object ZhCnStrings : MelodiaStrings {

    override val settingsDetail: SettingsDetailStrings = ZhCnSettingsDetailStrings
    override val home: HomeStrings = ZhCnHomeStrings
    override val library: LibraryStrings = ZhCnLibraryStrings
    override val search: SearchStrings = ZhCnSearchStrings
    override val playlist: PlaylistStrings = ZhCnPlaylistStrings
    override val artist: ArtistStrings = ZhCnArtistStrings
    override val podcast: PodcastStrings = ZhCnPodcastStrings
    override val explore: ExploreStrings = ZhCnExploreStrings
    override val player: PlayerStrings = ZhCnPlayerStrings
    override val social: SocialStrings = ZhCnSocialStrings
    override val localMusic: LocalMusicStrings = ZhCnLocalMusicStrings
    override val download: DownloadStrings = ZhCnDownloadStrings
    override val cloud: CloudStrings = ZhCnCloudStrings
    override val recognition: RecognitionStrings = ZhCnRecognitionStrings
    override val source: SourceStrings = ZhCnSourceStrings
    override val connectivity: ConnectivityStrings = ZhCnConnectivityStrings
    override val auth: AuthUiStrings = ZhCnAuthUiStrings
    override val coreUi: CoreUiStrings = ZhCnCoreUiStrings
    override val desktop: DesktopStrings = ZhCnDesktopStrings

    override val common: CommonStrings = object : CommonStrings {
        override val appName = "Melodia"
        override val confirm = "确定"
        override val cancel = "取消"
        override val back = "返回"
        override val close = "关闭"
        override val retry = "重试"
        override val delete = "删除"
        override val save = "保存"
        override val resetToDefault = "恢复默认"
        override val gotIt = "知道了"
        override val expand = "展开"
        override val collapse = "收起"
        override val download = "下载"
        override val downloading = "下载中…"
        override val open = "打开"
        override val search = "搜索"
        override val loading = "加载中…"
        override val unknownTitle = "未知歌名"
        override val unknownArtist = "未知歌手"
        override val unknownSong = "未知歌曲"
        override val unknownAlbum = "未知专辑"
        override val unknownPlaylist = "未知歌单"
        override val noData = "暂无数据"

        override val cannotOpenBrowser = "无法打开浏览器"
        override val unsupportedOrExpiredLink = "暂不支持该链接或链接已失效"
        override val songUnavailable = "这首歌打不开，可能已下架"
        override val linkSourceLabel = "链接"
        override val linkFallbackKugouTrack = "酷狗单曲"
        override val linkFallbackQqTrack = "QQ 音乐单曲"
        override val linkFallbackNeteaseTrack = "网易云单曲"
        override val overlayPermissionRequiredForDesktopLyric = "请开启悬浮窗权限以显示桌面歌词"

        override val clipboardResolvingSubtitle = "正在解析…"
        override val clipboardTapToPlay = "点击插播"
        override val clipboardTapToOpen = "点击打开"
        override val clipboardPlayNext = "下一首播放"
        override val clipboardPlayNow = "插播"
        override val linkTypeSong = "单曲"
        override val linkTypeAlbum = "专辑"
        override val linkTypePlaylist = "歌单"
        override val linkTypeArtist = "歌手"

        override val ffmpegDialogTitle = "需要下载解码组件"
        override val ffmpegConnecting = "正在连接下载服务器…"

        override val accountExpiredRelogin = "登录已过期，请重新登录"
        override val kugouExpiredRelogin = "酷狗账号登录已过期，请重新登录"
        override val switchedToNeteaseGuest = "已切换为网易云游客"
        override val enteredLocalMode = "已进入本地模式"
        override val switchAccountMessage = "切换后将清空当前播放队列"
        override val switchAction = "切换"
        override val addAccount = "添加账号"
        override val neteaseGuest = "网易云 · 游客"
        override val localAccount = "本地账户"
        override val localMode = "本地模式"
        override val localMusicSubtitle = "本机音乐"
        override val logoutShort = "退出"
        override val currentAccountDesc = "当前账号"
        override val onboardingLoginFailed = "登录失败，会话无效或网络异常，请重试"

        override val platformNetease = "网易云"
        override val platformKugou = "酷狗"
        override val platformNeteaseFull = "网易云音乐"
        override val platformKugouFull = "酷狗音乐"

        override val skinCannotOpenFile = "无法打开所选文件"
        override val skinNoReadPermission = "没有读取所选文件的权限"
        override val skinInstallFailed = "安装皮肤失败"
        override val skinCannotWriteFile = "无法写入所选位置"
        override val skinNoWritePermission = "没有写入所选位置的权限"
        override val skinExported = "已导出当前主题"
        override val skinExportFailed = "导出失败"
        override val skinDefaultExportName = "我的主题"

        override val fontFallbackSystemUnavailable = "系统字体不可用或已被卸载"
        override val fontFallbackMissingOrDeleted = "字体不存在或已被删除"
        override val fontFallbackLoadFailed = "字体文件丢失或加载失败"

        override fun linkSongCount(count: Int) = "$count 首"
        override fun linkArtistSongCount(count: Int) = "$count 首单曲"
        override fun linkArtistAlbumCount(count: Int) = "$count 张专辑"

        override fun fontFallbackToast(roleLabel: String, fontName: String, reason: String) =
            "${roleLabel}字体「${fontName}」${reason}，已回退"

        override fun clipboardLoadingTitle(typeLabel: String) = "正在读取${typeLabel}信息…"

        override fun ffmpegDialogMessage(codecLabel: String, sizeText: String?): String {
            val sizeSuffix = sizeText?.let { "（约 $it）" }.orEmpty()
            return "这首歌是 ${codecLabel} 编码，需要下载 ffmpeg 解码组件${sizeSuffix}才能播放"
        }

        override fun ffmpegDownloadingProgress(percent: Int, downloaded: String, total: String) =
            "正在下载… ${percent}%（$downloaded / $total）"

        override fun accountExpiredSwitched(nickname: String) =
            "当前账户登录已过期，已切换至 $nickname"

        override fun kugouExpiredSwitched(name: String) =
            "酷狗账号登录已过期，已切换至 $name"

        override fun kugouLoggedInToast(name: String) = "已登录酷狗：$name"

        override fun platformUserFallback(platformLabel: String, uid: String) =
            "${platformLabel}用户 $uid"

        override fun switchedToAccount(name: String) = "已切换至 $name"

        override fun switchAccountTitle(targetName: String) = "切换到 $targetName"

        override fun loginPlatform(platformName: String) = "登录$platformName"

        override fun onboardingAccountLimitReached(maxAccounts: Int) = "最多只能登录 $maxAccounts 个账户"

        override fun batchDownloadResult(
            enqueuedCount: Int,
            skippedCount: Int,
            queuedCount: Int,
            isPodcast: Boolean
        ): String {
            val unit = if (isPodcast) "期" else "首"
            val noun = if (isPodcast) "节目" else "歌曲"
            val notes = buildList {
                if (skippedCount > 0) add("跳过 $skippedCount ${unit}已下载")
                if (queuedCount > 0) add("$queuedCount ${unit}已在队列中")
            }.joinToString("，")
            return when {
                enqueuedCount == 0 && notes.isNotEmpty() -> "没有需要下载的$noun：$notes"
                notes.isNotEmpty() -> "已将 $enqueuedCount $unit${noun}加入下载队列，$notes"
                else -> "已将 $enqueuedCount $unit${noun}加入下载队列"
            }
        }
    }

    override val error: ErrorStrings = object : ErrorStrings {
        override val network = "网络连接失败，请检查网络后重试"
        override val riskControl = "网络繁忙，请稍后重试"
        override val unauthorized = "请先登录"
        override val parse = "数据解析失败"
        override val bizDefault = "操作失败，请重试"
    }

    override val nav: NavStrings = object : NavStrings {
        override val tabHome = "主页"
        override val tabSearch = "搜索"
        override val tabLibrary = "音乐库"
        override val tabLocalMusic = "本地音乐"
        override val tabDownloads = "下载管理"
        override val tabCloud = "我的云盘"
        override val tabProfile = "个人主页"

        override val localTabLibrary = "曲库"
        override val localTabPlaylists = "歌单"
        override val localTabDownloads = "下载"
        override val localTabMe = "我的"

        override val miniPreviousDesc = "上一首"
        override val miniPlayPauseDesc = "播放/暂停"
        override val miniNextDesc = "下一首"
        override val miniDeviceDesc = "设备"
        override val miniSubscribeRadioDesc = "订阅电台"

        override val sidebarRecentPlay = "最近播放"
        override val sidebarListenData = "听歌数据"
        override val sidebarCloud = "我的云盘"
        override val sidebarDownloads = "下载管理"
        override val sidebarSettings = "设置和隐私"

        override val sidebarNotLoggedIn = "未登录"
        override val sidebarTapToSwitchAccount = "点击切换账号"
        override val sidebarViewProfile = "查看个人资料"
        override val sidebarTapToLogin = "点击登录"
        override val sidebarExpandAccountsDesc = "展开账户列表"
        override val sidebarCollapseAccountsDesc = "收起账户列表"

        override val sidebarMessages = "消息"
        override val sidebarLoginForMessages = "登录后查看私信"
        override val sidebarMessagesLoadFailed = "私信加载失败，稍后再试"
        override val sidebarNoMessages = "暂无私信"

        override val onboardingWelcome = "欢迎来到\nMelodia 的世界"
        override val onboardingOnline = "在线"
        override val onboardingLocal = "本地"
        override val onboardingLoginNetease = "登录网易云音乐"
        override val onboardingLoginKugou = "登录酷狗音乐"
        override val onboardingBack = "返回"

        override fun playingOnDevice(deviceName: String) = "在 $deviceName 上播放"
    }

    override val settings: SettingsStrings = object : SettingsStrings {
        override val settingsTitle = "设置"
        override val searchPlaceholder = "搜索设置"
        override val searchNoResult = "没有找到相关设置"
        override val generalSettingsGroup = "常规设置"
        override val logoutCurrentAccount = "退出当前账户"
        override val listSeparator = "、"

        override val subMenuAccount = SettingsSubMenuText("多平台账号", listOf("账号", "酷狗平台设置"))
        override val subMenuLocalScan = SettingsSubMenuText("扫描设置", listOf("过滤", "扫描目录", "授权文件夹"))
        override val subMenuPlayback = SettingsSubMenuText("播放", listOf("播放参数"))
        override val subMenuQualitySources = SettingsSubMenuText(
            "音质与音源",
            listOf("默认音质", "播放页显示", "换源基础设置", "社区扩展源", "远程 UNM 服务")
        )
        override val subMenuDownloadStorage = SettingsSubMenuText("下载与存储", listOf("下载", "存储管理"))
        override val subMenuNetwork = SettingsSubMenuText("网络设置", listOf("网络连接", "网络访问", "局域网联动"))
        override val subMenuLyrics = SettingsSubMenuText("歌词设置", listOf("全屏歌词", "悬浮歌词", "外部与系统歌词", "歌词过滤"))
        override val subMenuAppearance = SettingsSubMenuText("外观", listOf("显示", "底部导航栏", "播放页布局", "界面精简"))
        override val subMenuSystem = SettingsSubMenuText("系统与集成", listOf("悬浮与桌面", "设备与集成", "沉浸", "插件"))
        override val subMenuAbout = SettingsSubMenuText("关于", listOf("版本更新", "应用说明与协议", "诊断与日志", "特别感谢"))

        override val languageTitle = "语言"
        override val languagePickerTitle = "选择语言"
        override val languageSystem = "跟随系统"
        override val languageZhCn = "简体中文"
        override val languageEn = "English"

        override val themeTitle = "主题（实验性）"
        override val themeSubtitle = "切换深浅模式与主色，立即生效"
        override val themeModeDark = "深色"
        override val themeModeLight = "浅色"
        override val themeModeSystem = "跟随系统"
        override val accentLabel = "主色"
        override val darkAccentLabel = "深色主色"
        override val lightAccentLabel = "浅色主色"
        override val accentCustom = "自定义"
        override val accentDynamic = "系统动态色"
        override val dynamicSelectedDesc = "系统动态色，已选中"
        override val addCustomAccentDesc = "添加自定义主色"
        override val editCustomAccentDesc = "修改自定义主色"
        override val customDarkAccentTitle = "自定义深色主色"
        override val customLightAccentTitle = "自定义浅色主色"
        override val colorHue = "色相"
        override val colorSaturation = "饱和度"
        override val colorBrightness = "明度"
        override val invalidHexHint = "请输入 #RRGGBB 格式的颜色"
        override val lowContrastHint = "该颜色与背景对比度较低，按钮和图标可能不易看清"
        override val accentNeteaseRed = "网易红"
        override val accentCoral = "珊瑚橙"
        override val accentAmber = "琥珀"
        override val accentGreen = "翠绿"
        override val accentSky = "天蓝"
        override val accentViolet = "紫罗兰"
        override val accentOrange = "橙"
        override val accentLightGreen = "绿"
        override val accentBlue = "蓝"
        override val accentLightViolet = "紫"
        override val accentRose = "玫红"

        override val skinTitle = "皮肤（实验性）"
        override val skinSubtitle = "导入皮肤包，更换配色、背景图与样式"
        override val skinDefaultName = "默认"
        override val skinDefaultSubtitle = "内置主题"
        override val skinPresetSubtitle = "预设"
        override val skinUnknownAuthor = "未署名"
        override val skinImporting = "正在读取…"
        override val skinImport = "导入皮肤"
        override val skinExportCurrent = "导出当前主题"
        override val skinImportFailedTitle = "无法导入皮肤"
        override val skinDeleteTitle = "删除皮肤"
        override val skinDeleteActiveHint = "，删除后恢复默认主题"
        override val skinDeleteDesc = "删除皮肤"
        override val skinLockAccentHint = "当前皮肤指定了主色，选择自定义颜色可覆盖"
        override val skinSupportsBothModes = "支持深色与浅色"
        override val skinDarkOnly = "仅深色，只在深色模式下可选"
        override val skinLightOnly = "仅浅色，只在浅色模式下可选"
        override val skinIncludesBackdrop = "包含背景图"
        override val skinIncludesLayouts = "包含播放器布局（后续版本生效）"
        override val skinContrastFixedTitle = "已自动修正对比度"
        override val skinWarningsTitle = "提示"
        override val skinConflictMessage = "已安装同一皮肤，可覆盖原有版本或另存为新皮肤"
        override val skinSaveAsNew = "另存为新皮肤"
        override val skinReplaceAndApply = "覆盖并应用"
        override val skinImportAndApply = "导入并应用"
        override val skinCoverHeader = "页面头部"
        override val skinCoverCards = "封面色卡片"
        override val skinCoverPlayer = "播放区"

        override val fontTitle = "字体"
        override val fontManage = "管理字体"
        override val fontPerRole = "按用途单独设置"
        override val fontManageTitle = "字体管理"
        override val fontImport = "导入字体"
        override val fontEmpty = "暂无已导入字体，支持多选 .ttf / .otf 文件并按家族名自动归组。"
        override val fontHasChinese = "含中文"
        override val fontPreviewSample = "Aa 永和九年 0123"
        override val fontImportPartialFailedTitle = "部分字体导入失败"
        override val fontFollowSkin = "跟随皮肤"
        override val fontFollowGlobal = "跟随全局"
        override val fontFigtree = "Figtree"
        override val fontSystemDefault = "系统默认"
        override val fontMonospace = "等宽"
        override val fontFallbackDefault = "默认"
        override val fontRoleGlobal = "全局"
        override val fontRoleTitle = "标题"
        override val fontRoleLyrics = "歌词"
        override val fontRoleNumbers = "数字"
        override val fontImportCreateTempDirFailed = "无法创建临时目录"
        override val fontImportCannotReadFile = "无法读取文件"
        override val fontImportEmptyFile = "文件为空"
        override val fontImportNoPermission = "没有读取权限"

        override val uiScaleTitle = "界面缩放"
        override val uiScaleSubtitle = "整体缩放界面，松手后生效，界面会重新加载一次"
        override val uiAnimationsTitle = "界面过渡动画"
        override val uiAnimationsSubtitle = "关闭后切页、面板展开收起等直接切换，不影响歌词滚动"
        override val predictiveBackTitle = "预见式返回动画（测试）"
        override val predictiveBackSubtitle = "返回手势跟手预览上一级"
        override val playlistTrackIndexTitle = "歌单显示序号"
        override val playlistTrackIndexSubtitle = "在歌单和推荐歌曲的每首歌前显示序号"
        override val alwaysShowLikedBadgeTitle = "常驻显示已喜欢标记"
        override val alwaysShowLikedBadgeSubtitle = "关闭后歌曲列表不再显示收藏按钮，播放页与迷你播放条不受影响"

        override val bottomBarCustomizationTitle = "底栏自定义"
        override val bottomBarGradientTitle = "底栏渐变透明"
        override val bottomBarGradientSubtitle = "底栏背景由透明向下渐变到主题背景色（仅手机布局）"
        override val startInLibraryTitle = "启动默认打开音乐库"
        override val startInLibrarySubtitle = "冷启动时直接进入音乐库页面"
        override val bottomBarSheetTitle = "底栏自定义"
        override val bottomBarIconOnlyTitle = "仅显示图标"
        override val bottomBarIconOnlySubtitle = "隐藏底栏各个选项的文字标签"
        override val bottomBarDragHint = "长按拖动调整顺序，可配置 2~5 个底栏项目"

        override val playerModeAuto = "自动"
        override val playerModeFullscreen = "全屏式"
        override val playerModeSide = "侧边小窗式"
        override val playerModeAutoSubtitle = "自动：竖屏全屏式，横屏侧边小窗式"
        override val playerModeFullscreenSubtitle = "全屏式：点击展开，返回直接收起"
        override val playerModePickerTitle = "选择播放页模式"
        override val sidePositionRight = "右侧"
        override val sidePositionLeft = "左侧"
        override val sidePositionPickerTitle = "选择侧边播放页位置"
        override val sidePlayerPinnedTitle = "侧边播放页钉住"
        override val sidePlayerPinnedSubtitle = "关闭后按返回键直接收起侧边播放页"

        override val homeRecentPlayTitle = "首页最近播放"
        override val homeRecentPlaySubtitle = "在首页顶部显示最近播放的歌单与专辑"
        override val homeForYouTitle = "首页为你定制"
        override val homeForYouSubtitle = "热歌榜、私人FM、私人雷达、音乐漫游入口"
        override val homeSearchButtonTitle = "首页显示搜索按钮"
        override val homeSearchButtonSubtitle = "在首页顶栏右上角显示快捷搜索入口"
        override val sidebarMessageTitle = "侧栏显示消息"
        override val sidebarMessageSubtitle = "在侧边栏底部显示消息入口与最近私信"
        override val searchDefaultKeywordTitle = "搜索框推荐词"
        override val searchDefaultKeywordSubtitle = "搜索框为空时显示网易云推荐的关键词，关闭后显示固定提示"
        override val hotSearchTitle = "热搜榜"
        override val hotSearchSubtitle = "在搜索页显示网易云热搜榜"
        override val playlistTagsTitle = "歌单分类"
        override val playlistTagsSubtitle = "在搜索页显示精品歌单分类"
        override val searchSuggestionTitle = "搜索联想"
        override val searchSuggestionSubtitle = "输入时显示联想词与匹配的歌手、专辑，不影响搜索历史"

        override val systemLockscreenTitle = "启用系统锁屏显示"
        override val systemLockscreenSubtitle = "在锁屏界面展示播放控制器与歌词面板"
        override val systemCarModeTitle = "车载模式蓝牙自动启动"
        override val systemCarModeSubtitle = "连接车载蓝牙设备时自动恢复媒体播放"
        override val systemClipboardLinkTitle = "自动识别剪贴板链接"
        override val systemClipboardLinkSubtitle = "切回应用时识别剪贴板中的网易云歌曲、歌单、专辑或歌手链接"
        override val systemImmersiveTitle = "全局沉浸"
        override val systemImmersiveSubtitle = "隐藏系统状态栏与导航栏，边缘滑动呼出"
        override val systemEdgeToEdgeCardsTitle = "卡片延伸至手势条"
        override val systemEdgeToEdgeCardsSubtitle = "播放面板展开时，内容延伸到底部小白条下方"

        override val searchEntries: List<SettingsSearchEntryText> = listOf(
            SettingsSearchEntryText("account_accounts", "ACCOUNT", 0, "账号", "网易云 酷狗 kugou 多平台 账号 切换 添加 退出登录 游客"),
            SettingsSearchEntryText("account_kugou_enabled", "ACCOUNT", 1, "启用酷狗音乐平台", "kugou 酷狗 总开关"),
            SettingsSearchEntryText("account_kugou_mode", "ACCOUNT", 1, "酷狗客户端模式", "概念版 lite 标准版 standard appid"),

            SettingsSearchEntryText("local_scan_duration", "LOCAL_SCAN", 0, "忽略短于此时长的音频", "本地 过滤 铃声 录音 短音频 时长"),
            SettingsSearchEntryText("local_scan_folders", "LOCAL_SCAN", 1, "扫描目录", "本地 文件夹 排除 扫描"),
            SettingsSearchEntryText("local_scan_saf", "LOCAL_SCAN", 2, "授权文件夹", "本地 添加文件夹 移除 导入 lrc 歌词"),

            SettingsSearchEntryText("playback_auto_play_next", "PLAYBACK", 0, "自动播放推荐新歌", "相似推荐 连续播放"),
            SettingsSearchEntryText("playback_with_others", "PLAYBACK", 0, "与其他应用同时播放", "音频焦点 打断 混音"),
            SettingsSearchEntryText("playback_offload", "PLAYBACK", 0, "硬件音频解码", "offload 省电 后台"),
            SettingsSearchEntryText("playback_exclusive_usb", "PLAYBACK", 0, "USB 独占输出", "usb dac 解码器 独占 外接声卡"),
            SettingsSearchEntryText("playback_resume_interrupt", "PLAYBACK", 0, "外部音视频停止后自动恢复", "打断 暂停 继续"),
            SettingsSearchEntryText("playback_loudness", "PLAYBACK", 0, "音量平衡", "响度 均衡 replaygain"),
            SettingsSearchEntryText("playback_crossfade", "PLAYBACK", 0, "切歌淡入淡出", "crossfade 交叠 过渡时长 智能过渡 静音"),
            SettingsSearchEntryText("playback_notification_buttons", "PLAYBACK", 0, "通知栏按钮", "媒体通知 控件 自定义 排序 喜欢 不喜欢 播放模式 悬浮歌词 定时关闭 关闭 快进 快退"),
            SettingsSearchEntryText("playback_ffmpeg", "PLAYBACK", 0, "ffmpeg 解码组件", "alac flac ac3 dts 解码 音频格式 组件"),

            SettingsSearchEntryText("quality_wifi", "QUALITY_SOURCES", 0, "Wi-Fi 环境播放音质", "wifi 无线 码率"),
            SettingsSearchEntryText("quality_mobile", "QUALITY_SOURCES", 0, "移动网络环境播放音质", "流量 蜂窝 码率"),
            SettingsSearchEntryText("quality_download", "QUALITY_SOURCES", 0, "默认下载音质", "下载 音质 播客 无损 极高"),
            SettingsSearchEntryText("quality_download_fallback", "QUALITY_SOURCES", 0, "无目标音质时自动下载最高可用音质", "下载 音质 无损 降级 自动 最高音质 回退 播客"),
            SettingsSearchEntryText("quality_show_actual", "QUALITY_SOURCES", 1, "显示实际音质", "播放页 全屏"),
            SettingsSearchEntryText("quality_show_max", "QUALITY_SOURCES", 1, "显示歌曲最高音质", "徽标 列表 无损 Hi-Res 母带"),
            SettingsSearchEntryText("source_search_aggregation", "QUALITY_SOURCES", 2, "多平台聚合搜索", "酷狗 酷我 QQ 音乐"),
            SettingsSearchEntryText("source_fallback", "QUALITY_SOURCES", 2, "无版权/VIP 自动换源", "试听 灰色 解灰 换源"),
            SettingsSearchEntryText("source_community_priority", "QUALITY_SOURCES", 2, "社区源优先", "LX unm"),
            SettingsSearchEntryText("source_plugin_before_official", "QUALITY_SOURCES", 2, "插件优先于官方音源", "优先 官方"),
            SettingsSearchEntryText("source_community_plugins", "QUALITY_SOURCES", 3, "启用社区源插件", "LX 脚本 导入 洛雪"),
            SettingsSearchEntryText("source_remote_unm", "QUALITY_SOURCES", 4, "远程 UNM 服务", "UnblockNeteaseMusic 服务器 base url 自动选择"),

            SettingsSearchEntryText("download_stream_cache", "DOWNLOAD_STORAGE", 0, "边听边存", "缓存 在线播放 保存"),
            SettingsSearchEntryText("download_folder", "DOWNLOAD_STORAGE", 0, "下载目录", "保存位置 文件夹 恢复默认"),
            SettingsSearchEntryText("download_scan_existing", "DOWNLOAD_STORAGE", 0, "识别已下载歌曲", "扫描 本地 重装 已有文件 重复下载"),
            SettingsSearchEntryText("download_fuzzy_legacy_id", "DOWNLOAD_STORAGE", 0, "旧 ID 模糊匹配", "识别 已下载 旧版本 歌曲 ID 标签 模糊"),
            SettingsSearchEntryText("download_embed_lyrics", "DOWNLOAD_STORAGE", 0, "内嵌歌词", "歌词 写入 音频文件"),
            SettingsSearchEntryText("download_ask_quality", "DOWNLOAD_STORAGE", 0, "下载前询问音质", "下载 音质 询问 弹窗 默认"),
            SettingsSearchEntryText("storage_clear_cache", "DOWNLOAD_STORAGE", 1, "清理缓存", "存储 空间 音频缓存 图片缓存 日志 临时文件 更新安装包 最大缓存"),

            SettingsSearchEntryText("network_wifi_only", "NETWORK", 0, "仅 Wi-Fi 网络下联网播放", "流量 移动网络"),
            SettingsSearchEntryText("network_mobile_alert", "NETWORK", 0, "流量播放警告提示", "移动数据 提醒"),
            SettingsSearchEntryText("network_real_ip", "NETWORK", 1, "使用国内 IP 地址", "海外 ip 限制"),
            SettingsSearchEntryText("network_lan_link", "NETWORK", 2, "局域网联动", "局域网 同步 配对 桌面端 电脑 歌单 红心"),
            SettingsSearchEntryText("network_lan_keepalive", "NETWORK", 2, "后台保持连接", "局域网 联动 保活 通知 后台 保持连接 桌面端"),
            SettingsSearchEntryText("network_lan_mode", "NETWORK", 2, "联动播放模式", "单一播放设备 各自独立播放 局域网 联动 播放模式 同步"),

            SettingsSearchEntryText("lyrics_font_size", "LYRICS", 0, "歌词字号大小", "全屏歌词 字体"),
            SettingsSearchEntryText("lyrics_alignment", "LYRICS", 0, "歌词对齐方式", "居中 左对齐"),
            SettingsSearchEntryText("lyrics_karaoke_effect", "LYRICS", 0, "逐字歌词流光动效", "卡拉ok 渐变"),
            SettingsSearchEntryText("lyrics_keep_screen_on", "LYRICS", 0, "歌词界面保持屏幕常亮", "常亮 息屏 熄屏 屏幕 休眠 锁定"),
            SettingsSearchEntryText("lyrics_desktop", "LYRICS", 1, "启用桌面悬浮歌词", "悬浮窗 桌面 锁定 阴影 粗体"),
            SettingsSearchEntryText("lyrics_super_lyric", "LYRICS", 2, "SuperLyric 实时歌词", "状态栏 binder"),
            SettingsSearchEntryText("lyrics_lyric_info", "LYRICS", 2, "LyricInfo 系统歌词", "锁屏岛 元数据"),
            SettingsSearchEntryText("lyrics_bluetooth", "LYRICS", 2, "车载蓝牙歌词", "蓝牙 标题栏"),
            SettingsSearchEntryText("lyrics_lyricon", "LYRICS", 2, "Lyricon 词幕投屏", "词幕"),
            SettingsSearchEntryText("lyrics_fluid_cloud", "LYRICS", 2, "状态栏歌词胶囊", "流体云 now bar 实时更新通知"),
            SettingsSearchEntryText("lyrics_flyme_status_bar", "LYRICS", 2, "魅族状态栏歌词", "flyme meizu 状态栏"),
            SettingsSearchEntryText("lyrics_filter_enabled", "LYRICS", 3, "启用歌词过滤", "屏蔽 作词 作曲 版权 正则 关键词"),
            SettingsSearchEntryText("lyrics_filter_rules", "LYRICS", 3, "编辑过滤规则", "导入 导出 恢复默认"),
            SettingsSearchEntryText("lyrics_filter_amll", "LYRICS", 3, "过滤 AMLL 歌词", "ttml"),
            SettingsSearchEntryText("lyrics_filter_local", "LYRICS", 3, "过滤本地歌词", "本地"),

            SettingsSearchEntryText("appearance_language", "APPEARANCE", 0, "语言", "语言 中文 英文 跟随系统 language english"),
            SettingsSearchEntryText("appearance_theme", "APPEARANCE", 0, "主题与深浅色", "深色 浅色 跟随系统 主色 动态色 莫奈"),
            SettingsSearchEntryText("appearance_skin", "APPEARANCE", 0, "皮肤", "主题包 换肤"),
            SettingsSearchEntryText("appearance_font", "APPEARANCE", 0, "字体", "字体 导入 全局 标题 歌词 数字"),
            SettingsSearchEntryText("appearance_ui_scale", "APPEARANCE", 0, "界面缩放", "字体大小 显示大小"),
            SettingsSearchEntryText("appearance_ui_animations", "APPEARANCE", 0, "界面过渡动画", "动画 切页"),
            SettingsSearchEntryText("appearance_predictive_back", "APPEARANCE", 0, "预见式返回动画（测试）", "返回 手势 预览 动画 测试"),
            SettingsSearchEntryText("appearance_track_index", "APPEARANCE", 0, "歌单显示序号", "编号 列表"),
            SettingsSearchEntryText("appearance_liked_badge", "APPEARANCE", 0, "常驻显示已喜欢标记", "喜欢 红心 收藏 列表"),
            SettingsSearchEntryText("appearance_bottom_bar", "APPEARANCE", 1, "底栏自定义", "底部导航栏 标签 图标"),
            SettingsSearchEntryText("appearance_start_in_library", "APPEARANCE", 1, "启动默认打开音乐库", "冷启动 首页"),
            SettingsSearchEntryText("appearance_player_mode", "APPEARANCE", 2, "播放页模式", "全屏式 侧边小窗 平板 横屏"),
            SettingsSearchEntryText("appearance_side_position", "APPEARANCE", 2, "侧边播放页位置", "左侧 右侧"),
            SettingsSearchEntryText("appearance_side_pinned", "APPEARANCE", 2, "侧边播放页钉住", "返回键"),
            SettingsSearchEntryText("appearance_home_recent_play", "APPEARANCE", 3, "首页最近播放", "主页 精简 隐藏"),
            SettingsSearchEntryText("appearance_home_for_you", "APPEARANCE", 3, "首页为你定制", "主页 精简 隐藏 热歌榜 私人FM 私人雷达 音乐漫游"),
            SettingsSearchEntryText("appearance_home_search_btn", "APPEARANCE", 3, "首页显示搜索按钮", "主页 顶栏 搜索 入口 精简"),
            SettingsSearchEntryText("appearance_search_default_kw", "APPEARANCE", 3, "搜索框推荐词", "搜索 推荐 关键词 默认 精简"),
            SettingsSearchEntryText("appearance_hot_search", "APPEARANCE", 3, "热搜榜", "搜索 热搜 排行 精简"),
            SettingsSearchEntryText("appearance_playlist_tags", "APPEARANCE", 3, "歌单分类", "搜索 精品歌单 分类 标签 精简"),
            SettingsSearchEntryText("appearance_search_suggestion", "APPEARANCE", 3, "搜索联想", "搜索 建议 联想 补全 精简"),

            SettingsSearchEntryText("system_lockscreen", "SYSTEM", 0, "启用系统锁屏显示", "锁屏 控制器"),
            SettingsSearchEntryText("system_car_mode", "SYSTEM", 1, "车载模式蓝牙自动启动", "蓝牙 车机 自动播放"),
            SettingsSearchEntryText("system_clipboard_link", "SYSTEM", 1, "自动识别剪贴板链接", "剪贴板 链接 外链 网易云 歌曲 歌单 专辑 歌手"),
            SettingsSearchEntryText("system_immersive", "SYSTEM", 2, "全局沉浸", "状态栏 导航栏 全屏 平板"),
            SettingsSearchEntryText("system_edge_to_edge_cards", "SYSTEM", 2, "卡片延伸至手势条", "小白条 手势条 导航栏 底部 延伸 平板"),
            SettingsSearchEntryText("system_plugins", "SYSTEM", 3, "插件", "扩展 命令 插件页面 目录"),

            SettingsSearchEntryText("about_check_update", "ABOUT", 0, "检查更新", "版本 github 测试版 beta 自动检查"),
            SettingsSearchEntryText("about_repo", "ABOUT", 1, "项目地址", "github 仓库 源码"),
            SettingsSearchEntryText("about_qq_group", "ABOUT", 1, "QQ 交流群", "qq 群号 反馈 加群"),
            SettingsSearchEntryText("about_licenses", "ABOUT", 1, "开源协议", "license gpl gplv3 libusb"),
            SettingsSearchEntryText("about_log_level", "ABOUT", 2, "日志级别", "诊断 调试"),
            SettingsSearchEntryText("about_export_logs", "ABOUT", 2, "导出并分享日志", "反馈 故障"),
            SettingsSearchEntryText("about_credits", "ABOUT", 3, "特别感谢", "致谢 开源项目")
        )

        override fun accentSelectedDesc(name: String) = "$name，已选中"

        override fun skinDeleteConfirm(name: String, activeHint: String) = "确定删除「$name」吗$activeHint？"

        override fun skinVersion(version: String) = "版本 $version"

        override fun skinMoreReportItems(count: Int) = "等共 $count 项"

        override fun skinCoverFixedColor(group: String) = "${group}使用指定颜色"

        override fun skinCoverBackdrop(group: String) = "${group}透出背景图"

        override fun fontCurrentGlobal(name: String) = "当前全局：$name"

        override fun fontFaceCount(count: Int) = "$count 个字面"

        override fun fontImportedToast(count: Int) = "已导入 $count 个字体"

        override fun fontDeletedToast(name: String) = "已删除「$name」"

        override fun fontImportReadFailed(reason: String) = "读取失败：$reason"

        override fun bottomBarCustomizationSubtitle(enabledItems: String) = "当前启用：$enabledItems"

        override fun playerPageModeTitle(modeLabel: String) = "播放页模式：$modeLabel"

        override fun playerModeSideSubtitle(positionLabel: String) =
            "侧边小窗式：播放页固定在${positionLabel}，与内容并排"

        override fun sidePlayerPositionTitle(positionLabel: String) = "侧边播放页位置：$positionLabel"

        override fun sidePlayerPositionSubtitle(positionLabel: String) =
            "侧边播放页与迷你播放条停靠在屏幕$positionLabel"
    }

    override val system: SystemStrings = object : SystemStrings {
        override val widgetPlaybackLabel = "播放控制"
        override val widgetPlaybackDescription = "在桌面控制播放"
        override val widgetLyricLabel = "歌词"
        override val widgetLyricDescription = "在桌面显示当前歌词"
        override val widgetDailyLabel = "每日推荐"
        override val widgetDailyDescription = "网易云每日推荐与心动模式"
        override val widgetDailyPlay = "播放日推"
        override val widgetDailyHeart = "心动模式"
        override val widgetNotPlaying = "未在播放"
        override val widgetTapToOpen = "点击打开 Melodia"
        override val widgetTapButtonsToPlay = "点击下方按钮开始播放"
        override val widgetLikeDesc = "喜欢"
        override val widgetUnlikeDesc = "取消喜欢"
        override val widgetPlayDesc = "播放"
        override val widgetPauseDesc = "暂停"
        override val widgetPreviousDesc = "上一首"
        override val widgetNextDesc = "下一首"
        override val widgetDailyDatePattern = "M月d日"
        override val widgetPreviewSongTitle = "推荐歌曲"
        override val widgetPreviewSongArtist = "歌手"
        override val widgetPreviewTrackTitle = "歌曲名称"
        override val widgetPreviewCurrentLyric = "当前歌词"
        override val widgetPreviewNextLyric = "下一句歌词"
        override val widgetNoLyrics = "暂无歌词"
        override val widgetNoPlayableTrack = "没有可播放的歌曲"
        override val widgetLoginNeteaseFirst = "请先登录网易云账号"
        override val widgetDailyEmpty = "每日推荐暂无歌曲"
        override val widgetActionTimeout = "操作超时，请稍后重试"
        override val widgetHeartModeFailed = "获取心动推荐失败"

        override val recognitionTileLabel = "识曲"
        override val recognitionProgressChannelName = "识曲进度"
        override val recognitionProgressChannelDesc = "后台内录识曲进行中"
        override val recognitionResultChannelName = "识曲结果"
        override val recognitionResultChannelDesc = "后台内录识曲的结果"
        override val recognitionOngoingTitle = "正在识别手机正在播放的声音"
        override val recognitionNotFoundTitle = "未识别到"
        override val recognitionFailedTitle = "识别失败"
        override val recognitionNotFoundSingleRound = "换一段副歌再试试"
        override val recognitionFailedSilent = "没有录到声音，可能是对方 App 禁止了内录，可改用麦克风重试"
        override val recognitionFailedNetwork = "网络异常，请检查网络后重试"
        override val recognitionFailedEngine = "识别组件加载失败，请确认系统 WebView 可用"
        override val recognitionFailedRecorder = "内录启动失败，请重试"
        override val recognitionFailedUnknown = "出现未知错误，请重试"

        override val playbackChannelName = "正在播放"
        override val playbackChannelDesc = "控制正在播放的音乐"
        override val lanLinkChannelName = "局域网联动保持连接"
        override val lanLinkChannelDesc = "保持局域网联动后台连接"
        override val lanLinkDefaultPeerName = "桌面端"

        override val notificationPlay = "播放"
        override val notificationPause = "暂停"
        override val notificationPrevious = "上一首"
        override val notificationNext = "下一首"
        override val notificationLike = "喜欢"
        override val notificationUnlike = "取消喜欢"
        override val notificationDislike = "不喜欢"
        override val notificationPlayMode = "播放模式"
        override val notificationModeListLoop = "列表循环"
        override val notificationModeSingleLoop = "单曲循环"
        override val notificationModeShuffle = "随机播放"
        override val notificationDesktopLrc = "悬浮歌词开关"
        override val notificationDesktopLrcOpen = "开启悬浮歌词"
        override val notificationDesktopLrcClose = "关闭悬浮歌词"
        override val notificationDesktopLrcUnlock = "解锁歌词"
        override val notificationSleepTimer = "定时关闭"
        override val notificationCloseApp = "关闭"
        override val notificationSeekBack = "快退 15 秒"
        override val notificationSeekForward = "快进 15 秒"
        override val notificationHeartMode = "心动模式"
        override val notificationHeartModeClose = "关闭心动模式"

        override fun recognitionRecordedSeconds(seconds: Long) = "已录 $seconds 秒"

        override fun recognitionMatchingAttempt(seconds: Long, attempt: Int) =
            "已录 $seconds 秒 · 正在匹配第 $attempt 个片段"

        override fun recognitionRoundPrefix(round: Int, detail: String) = "第 $round 轮 · $detail"

        override fun recognitionFoundTitle(title: String) = "识别到：$title"

        override fun recognitionFoundText(artists: String, position: String) = "$artists · 命中 $position"

        override fun recognitionPlayFrom(position: String) = "从 $position 播放"

        override fun recognitionNotFoundMultiRound(rounds: Int) =
            "录了 $rounds 轮都没有匹配结果，换一段副歌再试试"

        override fun lanLinkConnectedText(peerName: String) = "已连接 $peerName"

        override fun widgetHeartModeStarted(songName: String) = "已从《$songName》开启心动模式"
    }
}
