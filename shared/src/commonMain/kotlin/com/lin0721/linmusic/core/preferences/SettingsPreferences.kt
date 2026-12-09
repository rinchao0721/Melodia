package com.lin0721.linmusic.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lin0721.linmusic.core.AppEnvironment
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppLanguage
import com.lin0721.linmusic.core.kugou.KugouClientMode
import com.lin0721.linmusic.core.lanlink.LanLinkPlaybackMode
import com.lin0721.linmusic.core.lanlink.LanLinkPlaybackModeState
import com.lin0721.linmusic.core.lanlink.LanLinkPlaybackModeStore
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.player.CrossfadePolicy
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PodcastSpeedPolicy
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricAlign
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricBounds
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricPalette
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricSecondary
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricShadow
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricStyle
import com.lin0721.linmusic.core.player.domain.LyricFilterConfig
import com.lin0721.linmusic.core.player.domain.LyricFilterRules
import com.lin0721.linmusic.core.ui.font.FONT_ID_FOLLOW
import com.lin0721.linmusic.core.ui.font.FONT_ID_SKIN
import com.lin0721.linmusic.core.ui.font.FontRole
import com.lin0721.linmusic.core.ui.font.FontSettings
import com.lin0721.linmusic.core.ui.skin.BUILTIN_SKIN_ID
import com.lin0721.linmusic.core.ui.theme.ThemeAccents
import com.lin0721.linmusic.core.ui.theme.parseRgbHex
import com.lin0721.linmusic.core.ui.theme.toRgbHex
import com.lin0721.linmusic.feature.playlist.domain.SongCollectDelegate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

private const val TAG = "SettingsPreferences"

// 未设置时的默认值，由各平台决定
class SettingsPreferences(
    private val dataStore: DataStore<Preferences>,
    private val streamCacheDefault: Boolean = false,
    private val userPreferences: UserPreferences? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) : LanLinkPlaybackModeStore {

    companion object {
        // Wi-Fi 播放音质 KEY，默认 "lossless"
        private val KEY_WIFI_QUALITY = stringPreferencesKey("wifi_quality")
        // 移动网络播放音质 KEY，默认 "standard"
        private val KEY_MOBILE_QUALITY = stringPreferencesKey("mobile_quality")
        // 播客专属记忆倍速，默认 1.0x
        private val KEY_PODCAST_SPEED = floatPreferencesKey("podcast_speed")
        // 默认下载音质 KEY，默认 "lossless"
        private val KEY_DOWNLOAD_QUALITY = stringPreferencesKey("download_quality")
        // 下载前是否每次弹出音质选择，默认 true（保持原有询问行为）
        private val KEY_ASK_DOWNLOAD_QUALITY = booleanPreferencesKey("ask_download_quality")
        // 所选下载音质不可用时，是否自动匹配可用最高音质下载，默认 false（保持原有高音质校验/换源行为）
        private val KEY_DOWNLOAD_FALLBACK_HIGHEST_QUALITY = booleanPreferencesKey("download_fallback_highest_quality")
        // 新建歌单是否默认设为隐私模式
        private val KEY_DEFAULT_PLAYLIST_PRIVATE = booleanPreferencesKey("default_playlist_private")
        // 默认搜索源
        private val KEY_DEFAULT_SEARCH_SOURCE = stringPreferencesKey("default_search_source")
        // 缓存开关 KEY，默认 false
        private val KEY_STREAM_CACHE_ENABLED = booleanPreferencesKey("stream_cache_enabled")
        // 音频缓存上限大小 KEY，默认 512MB
        private val KEY_AUDIO_CACHE_MAX_SIZE = longPreferencesKey("audio_cache_max_size")
        // 视频缓存上限大小 KEY，默认 512MB
        private val KEY_VIDEO_CACHE_MAX_SIZE = longPreferencesKey("video_cache_max_size")
        const val VIDEO_CACHE_SIZE_256_MB = 256L * 1024L * 1024L
        const val VIDEO_CACHE_SIZE_512_MB = 512L * 1024L * 1024L
        const val VIDEO_CACHE_SIZE_1_GB = 1024L * 1024L * 1024L
        const val VIDEO_CACHE_SIZE_2_GB = 2L * 1024L * 1024L * 1024L
        val VIDEO_CACHE_SIZE_OPTIONS = listOf(
            VIDEO_CACHE_SIZE_256_MB,
            VIDEO_CACHE_SIZE_512_MB,
            VIDEO_CACHE_SIZE_1_GB,
            VIDEO_CACHE_SIZE_2_GB
        )
        fun normalizeVideoCacheMaxSize(size: Long): Long =
            if (size in VIDEO_CACHE_SIZE_OPTIONS) size else VIDEO_CACHE_SIZE_512_MB
        // 自定义下载目录（SAF tree Uri）
        private val KEY_DOWNLOAD_FOLDER_URI = stringPreferencesKey("download_folder_uri")
        // 下载时是否附带歌词
        private val KEY_DOWNLOAD_LYRICS_ENABLED = booleanPreferencesKey("download_lyrics_enabled")
        private val KEY_DOWNLOAD_FUZZY_LEGACY_ID = booleanPreferencesKey("download_fuzzy_legacy_id")
        // 是否使用真实 IP 伪装，默认 false
        private val KEY_USE_REAL_IP = booleanPreferencesKey("use_real_ip")
        // 自定义真实 IP 值，默认空串 ""
        private val KEY_REAL_IP_VALUE = stringPreferencesKey("real_ip_value")

        // 自动播放推荐新歌，默认 true
        private val KEY_AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        // 与其他应用同时播放，默认 false
        private val KEY_PLAY_WITH_OTHER_APPS = booleanPreferencesKey("play_with_other_apps")
        // 硬件音频解码（音频卸载），默认 false
        private val KEY_AUDIO_OFFLOAD = booleanPreferencesKey("audio_offload")
        // 外部音视频停止后自动恢复，默认 true
        private val KEY_RESUME_AFTER_EXTERNAL_INTERRUPTION = booleanPreferencesKey("resume_after_external_interruption")
        // 启动时自动播放，默认 false
        private val KEY_AUTO_PLAY_ON_STARTUP = booleanPreferencesKey("auto_play_on_startup")
        // 上一首在播放超过 3 秒时先回到本曲开头，默认 true
        private val KEY_PREVIOUS_RESTARTS_TRACK = booleanPreferencesKey("previous_restarts_track")
        // 切歌交叉淡化，默认 false
        private val KEY_CROSSFADE_ENABLED = booleanPreferencesKey("crossfade_enabled")
        // 自动切歌交叉淡化时长 (ms)，默认 3000
        private val KEY_CROSSFADE_DURATION_MS = intPreferencesKey("crossfade_duration_ms")
        // 智能过渡（跳过首尾静音），默认 false
        private val KEY_SMART_CROSSFADE_ENABLED = booleanPreferencesKey("smart_crossfade_enabled")
        // 音量平衡（整曲响度归一化），默认 false
        private val KEY_LOUDNESS_NORMALIZATION_ENABLED = booleanPreferencesKey("loudness_normalization_enabled")
        // 独占输出，默认 false
        private val KEY_EXCLUSIVE_OUTPUT = booleanPreferencesKey("exclusive_output")
        // 默认播放顺序，默认 "loop" (列表循环)
        // 仅 Wi-Fi 网络下联网播放，默认 false
        private val KEY_WIFI_ONLY_PLAY = booleanPreferencesKey("wifi_only_play")
        // 流量播放警告提示，默认 true
        private val KEY_MOBILE_ALERT = booleanPreferencesKey("mobile_alert")
        // 启用桌面悬浮歌词，默认 false
        private val KEY_SHOW_DESKTOP_LRC = booleanPreferencesKey("show_desktop_lrc")
        // 启用系统锁屏显示，默认 true
        private val KEY_SHOW_LOCKSCREEN = booleanPreferencesKey("show_lockscreen")
        // 车载模式蓝牙自动启动，默认 false
        private val KEY_CAR_MODE = booleanPreferencesKey("car_mode")
        // 平板点击播放条时播放页直接全屏展开，默认 false（侧栏展开）
        private val KEY_PANEL_DEFAULT_FULLSCREEN = booleanPreferencesKey("panel_default_fullscreen")
        private val KEY_PLAYER_PAGE_MODE = stringPreferencesKey("player_page_mode")
        private val KEY_SIDE_PLAYER_PINNED = booleanPreferencesKey("side_player_pinned")
        private val KEY_SIDE_PLAYER_POSITION = stringPreferencesKey("side_player_position")
        // 平板全局沉浸，默认 false
        private val KEY_TABLET_IMMERSIVE_MODE = booleanPreferencesKey("tablet_immersive_mode")
        // 平板双卡片延伸至手势条，默认 false
        private val KEY_TABLET_EDGE_TO_EDGE_CARDS = booleanPreferencesKey("tablet_edge_to_edge_cards")
        // 界面缩放百分比，默认 100
        private val KEY_UI_SCALE_PERCENT = intPreferencesKey("ui_scale_percent")
        // 主题模式与深浅两套主色，默认深色网易红
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_THEME_DARK_ACCENT = stringPreferencesKey("theme_dark_accent")
        private val KEY_THEME_LIGHT_ACCENT = stringPreferencesKey("theme_light_accent")
        private val KEY_THEME_DARK_CUSTOM_COLOR = stringPreferencesKey("theme_dark_custom_color")
        private val KEY_THEME_LIGHT_CUSTOM_COLOR = stringPreferencesKey("theme_light_custom_color")
        // 旧版深浅共用的皮肤，首次按模式保存时拆到两个槽位
        private val KEY_THEME_SKIN_LEGACY = stringPreferencesKey("theme_skin")
        private val KEY_THEME_SKIN_DARK = stringPreferencesKey("theme_skin_dark")
        private val KEY_THEME_SKIN_LIGHT = stringPreferencesKey("theme_skin_light")
        // 字体设置：全局与三角色，不区分深浅模式
        private val KEY_FONT_GLOBAL = stringPreferencesKey("font_global")
        private val KEY_FONT_TITLE = stringPreferencesKey("font_title")
        private val KEY_FONT_LYRICS = stringPreferencesKey("font_lyrics")
        private val KEY_FONT_NUMBERS = stringPreferencesKey("font_numbers")
        const val PLAYER_PAGE_MODE_AUTO = "auto"
        const val PLAYER_PAGE_MODE_FULLSCREEN = "fullscreen"
        const val PLAYER_PAGE_MODE_SIDE = "side"
        const val SIDE_PLAYER_POSITION_RIGHT = "right"
        const val SIDE_PLAYER_POSITION_LEFT = "left"
        // 悬浮歌词字体大小，默认 14sp
        private val KEY_LYRIC_TEXT_SIZE = intPreferencesKey("lyric_text_size")
        // 悬浮歌词颜色，默认 "#FFFFFF"
        private val KEY_LYRIC_TEXT_COLOR = stringPreferencesKey("lyric_text_color")
        // 悬浮歌词其余样式；字号与已播色沿用上面两个旧键
        private val KEY_FLOATING_LYRIC_UNPLAYED_COLOR = stringPreferencesKey("floating_lyric_unplayed_color")
        private val KEY_FLOATING_LYRIC_SHADOW = booleanPreferencesKey("floating_lyric_shadow")
        private val KEY_FLOATING_LYRIC_BACKGROUND_ALPHA = intPreferencesKey("floating_lyric_background_alpha")
        private val KEY_FLOATING_LYRIC_ALIGN = stringPreferencesKey("floating_lyric_align")
        private val KEY_FLOATING_LYRIC_SECONDARY = stringPreferencesKey("floating_lyric_secondary")
        private val KEY_FLOATING_LYRIC_BOLD = booleanPreferencesKey("floating_lyric_bold")
        private val KEY_FLOATING_LYRIC_SHADOW_ALPHA = intPreferencesKey("floating_lyric_shadow_alpha")
        private val KEY_FLOATING_LYRIC_SHADOW_BLUR = intPreferencesKey("floating_lyric_shadow_blur")
        private val KEY_FLOATING_LYRIC_SHADOW_COLOR = stringPreferencesKey("floating_lyric_shadow_color")
        private val KEY_FLOATING_LYRIC_LOCKED = booleanPreferencesKey("floating_lyric_locked")
        // 悬浮窗位置与宽度（px），未保存过时为空
        private val KEY_FLOATING_LYRIC_BOUNDS = stringPreferencesKey("floating_lyric_bounds")
        // 日志级别 KEY，默认 debug 包 "DEBUG"、release 包 "WARN"
        private val KEY_LOG_LEVEL = stringPreferencesKey("log_level")
        // 启动时自动检查更新，默认 true
        private val KEY_AUTO_CHECK_UPDATE = booleanPreferencesKey("auto_check_update")
        // 是否接收测试版（beta/rc）更新推送，默认 false 只接收正式版
        private val KEY_ALLOW_PRERELEASE_CHANNEL = booleanPreferencesKey("allow_prerelease_channel")
        // 界面过渡动画开关，默认 true；不影响歌词与音频淡入淡出
        private val KEY_UI_ANIMATIONS_ENABLED = booleanPreferencesKey("ui_animations_enabled")
        // 预见式返回动画开关，默认 false
        private val KEY_PREDICTIVE_BACK_ENABLED = booleanPreferencesKey("predictive_back_enabled")
        // 歌单与推荐歌曲显示序号，默认 false
        private val KEY_PLAYLIST_TRACK_INDEX_ENABLED = booleanPreferencesKey("playlist_track_index_enabled")
        // 用户主动忽略的更新版本 tag，默认空串表示未忽略任何版本
        private val KEY_IGNORED_UPDATE_TAG = stringPreferencesKey("ignored_update_tag")
        // 全屏歌词字体大小，默认 22sp
        private val KEY_FULL_SCREEN_LYRIC_TEXT_SIZE = intPreferencesKey("full_screen_lyric_text_size")
        // 全屏歌词对齐方式，默认 "left"
        private val KEY_FULL_SCREEN_LYRIC_ALIGNMENT = stringPreferencesKey("full_screen_lyric_alignment")
        // 全屏歌词是否显示双语翻译，默认 true
        private val KEY_FULL_SCREEN_LYRIC_SHOW_TRANSLATION = booleanPreferencesKey("full_screen_lyric_show_translation")
        private val KEY_LYRICS_CARD_SHOW_TRANSLATION = booleanPreferencesKey("lyrics_card_show_translation")
        // 全屏歌词副文本展示模式 ("translation", "roma", "none")，默认 "translation"
        private val KEY_FULL_SCREEN_LYRIC_SECONDARY_MODE = stringPreferencesKey("full_screen_lyric_secondary_mode")
        // 逐字歌词流光动效，默认 true
        private val KEY_FULL_SCREEN_KARAOKE_ADVANCED_EFFECT = booleanPreferencesKey("full_screen_karaoke_advanced_effect")
        // 全屏歌词弹簧滚动效果，默认 false
        private val FULL_SCREEN_LYRIC_SPRING_SCROLL = booleanPreferencesKey("full_screen_lyric_spring_scroll")
        private val KEY_AMLL_LYRICS_ENABLED = booleanPreferencesKey("amll_lyrics_enabled")
        private val KEY_QQ_LYRICS_ENABLED = booleanPreferencesKey("qq_lyrics_enabled")
        private val KEY_NETEASE_LYRICS_ENABLED = booleanPreferencesKey("netease_lyrics_enabled")
        private val KEY_LYRIC_FILTER_ENABLED = booleanPreferencesKey("lyric_filter_enabled")
        private val KEY_LYRIC_FILTER_AMLL = booleanPreferencesKey("lyric_filter_amll")
        private val KEY_LYRIC_FILTER_LOCAL = booleanPreferencesKey("lyric_filter_local")
        // 用户规则 JSON，格式见 LyricFilterRules；不存在时使用内置规则
        private val KEY_LYRIC_FILTER_RULES = stringPreferencesKey("lyric_filter_rules")
        private val KEY_SEARCH_DEFAULT_KEYWORD_ENABLED = booleanPreferencesKey("search_default_keyword_enabled")
        private val KEY_HOT_SEARCH_ENABLED = booleanPreferencesKey("hot_search_enabled")
        private val KEY_PLAYLIST_TAGS_ENABLED = booleanPreferencesKey("playlist_tags_enabled")
        private val KEY_SEARCH_SUGGESTION_ENABLED = booleanPreferencesKey("search_suggestion_enabled")
        private val KEY_HOME_RECENT_PLAY_ENABLED = booleanPreferencesKey("home_recent_play_enabled")
        private val KEY_HOME_FOR_YOU_ENABLED = booleanPreferencesKey("home_for_you_enabled")
        private val KEY_HOME_SEARCH_BUTTON_ENABLED = booleanPreferencesKey("home_search_button_enabled")
        private val KEY_SIDEBAR_MESSAGE_ENABLED = booleanPreferencesKey("sidebar_message_enabled")
        // 全屏歌词行与行间距 (dp)，默认 24
        private val KEY_FULL_SCREEN_LYRIC_LINE_SPACING = intPreferencesKey("full_screen_lyric_line_spacing")
        // 全屏歌词原文与翻译/罗马音间距 (dp)，默认 6
        private val KEY_FULL_SCREEN_LYRIC_SECONDARY_SPACING = intPreferencesKey("full_screen_lyric_secondary_spacing")
        // 全屏歌词自动隐藏控制组件，默认 false
        private val KEY_FULL_SCREEN_LYRIC_AUTO_HIDE_CONTROLS = booleanPreferencesKey("full_screen_lyric_auto_hide_controls")
        private val KEY_FULL_SCREEN_LYRIC_CENTER_FIRST_LINE = booleanPreferencesKey("full_screen_lyric_center_first_line")
        // 歌词界面播放时保持屏幕常亮，默认 false
        private val KEY_FULL_SCREEN_LYRIC_KEEP_SCREEN_ON = booleanPreferencesKey("full_screen_lyric_keep_screen_on")
        // 全屏播放页信息卡片顺序与显隐，格式见 FullPlayerCardLayout
        private val KEY_FULL_PLAYER_CARD_LAYOUT = stringPreferencesKey("full_player_card_layout")
        // 底栏项目排序与显隐，格式见 BottomBarLayout
        private val KEY_BOTTOM_BAR_LAYOUT = stringPreferencesKey("bottom_bar_layout")
        // 底栏仅显示图标模式，默认 false
        private val KEY_BOTTOM_BAR_ICON_ONLY = booleanPreferencesKey("bottom_bar_icon_only")
        private val KEY_BOTTOM_BAR_GRADIENT = booleanPreferencesKey("bottom_bar_gradient")
        // 通知栏自定义按钮排序与显隐，格式见 NotificationButtonLayout
        private val KEY_NOTIFICATION_BUTTONS = stringPreferencesKey("notification_buttons")
        // 播放页按钮自定义布局，格式见 PlayerButtonLayout
        private val KEY_PLAYER_BUTTON_LAYOUT = stringPreferencesKey("player_button_layout")
        // 启动默认打开音乐库，默认 false
        private val KEY_START_IN_LIBRARY = booleanPreferencesKey("start_in_library")
        // 启用 SuperLyric 实时歌词，默认 false
        private val KEY_SUPER_LYRIC_ENABLED = booleanPreferencesKey("super_lyric_enabled")
        // 启用 LyricInfo 系统歌词注入，默认 true
        private val KEY_LYRIC_INFO_ENABLED = booleanPreferencesKey("lyric_info_enabled")
        // 启用车载蓝牙歌词 (AVRCP)，默认 false
        private val KEY_BLUETOOTH_LYRIC_ENABLED = booleanPreferencesKey("bluetooth_lyric_enabled")
        // 启用 Lyricon 词幕协议，默认 false
        private val KEY_LYRICON_ENABLED = booleanPreferencesKey("lyricon_enabled")
        // 启用状态栏歌词胶囊 (Android 16 实时更新通知)，默认 false
        private val KEY_FLUID_CLOUD_LYRIC_ENABLED = booleanPreferencesKey("fluid_cloud_lyric_enabled")
        private val KEY_FLYME_STATUS_BAR_LYRIC_ENABLED = booleanPreferencesKey("flyme_status_bar_lyric_enabled")
        // 播放页小歌词显隐，默认 true
        private val KEY_SHOW_MINI_LYRIC = booleanPreferencesKey("show_mini_lyric")
        // 播放页动态封面开关，默认 false
        private val KEY_DYNAMIC_COVER_ENABLED = booleanPreferencesKey("dynamic_cover_enabled")
        // 播放页 MV 背景开关，默认 false
        private val KEY_MV_BACKGROUND_ENABLED = booleanPreferencesKey("mv_background_enabled")
        // 播放页 MV 背景清晰度（480 / 720 / 1080），默认 720
        private val KEY_MV_BACKGROUND_RESOLUTION = intPreferencesKey("mv_background_resolution")
        const val MV_RESOLUTION_480 = 480
        const val MV_RESOLUTION_720 = 720
        const val MV_RESOLUTION_1080 = 1080
        val MV_RESOLUTION_OPTIONS = listOf(MV_RESOLUTION_480, MV_RESOLUTION_720, MV_RESOLUTION_1080)
        fun normalizeMvResolution(resolution: Int): Int =
            if (resolution in MV_RESOLUTION_OPTIONS) resolution else MV_RESOLUTION_720

        // 播放页 MV 显示方式（"fill" 铺满 / "fit" 完整），默认 "fill"
        private val KEY_MV_BACKGROUND_DISPLAY_MODE = stringPreferencesKey("mv_background_display_mode")
        const val MV_DISPLAY_MODE_FILL = "fill"
        const val MV_DISPLAY_MODE_FIT = "fit"
        val MV_DISPLAY_MODE_OPTIONS = listOf(MV_DISPLAY_MODE_FILL, MV_DISPLAY_MODE_FIT)
        fun normalizeMvDisplayMode(mode: String?): String =
            if (mode in MV_DISPLAY_MODE_OPTIONS) mode!! else MV_DISPLAY_MODE_FILL
        // 播放页显示实际音质，默认 false
        private val KEY_SHOW_PLAYBACK_QUALITY = booleanPreferencesKey("show_playback_quality")
        private val KEY_SHOW_PLAYBACK_SOURCE = booleanPreferencesKey("show_playback_source")
        // 歌曲列表显示最高音质徽标，默认 false
        private val KEY_SHOW_SONG_MAX_QUALITY = booleanPreferencesKey("show_song_max_quality")
        // 歌曲列表显示 VIP 徽标，默认 true
        private val KEY_SHOW_SONG_VIP_BADGE = booleanPreferencesKey("show_song_vip_badge")
        // 自动识别剪贴板中的网易云链接，默认 true
        private val KEY_CLIPBOARD_LINK_ENABLED = booleanPreferencesKey("clipboard_link_enabled")
        // 上次已提示或应用内自己复制的剪贴板链接原文，避免反复打扰
        private val KEY_LAST_HANDLED_CLIPBOARD_LINK = stringPreferencesKey("last_handled_clipboard_link")
        // 上次选择的私人FM模式，默认 DEFAULT（未注入 UserPreferences 时使用旧全局键）
        private val KEY_PERSONAL_FM_MODE = stringPreferencesKey("personal_fm_mode")
        // 歌曲列表是否常驻显示已喜欢标记，默认 true
        val KEY_ALWAYS_SHOW_LIKED_BADGE = booleanPreferencesKey("always_show_liked_badge")
        // 局域网联动开关，默认 false
        private val KEY_LAN_LINK_ENABLED = booleanPreferencesKey("lan_link_enabled")
        // 局域网联动后台保持连接开关，默认 true
        private val KEY_LAN_LINK_BACKGROUND_KEEPALIVE = booleanPreferencesKey("lan_link_background_keepalive")
        // 局域网联动播放模式与修改时间戳
        private val KEY_LAN_LINK_PLAYBACK_MODE = stringPreferencesKey("lan_link_playback_mode")
        private val KEY_LAN_LINK_PLAYBACK_MODE_UPDATED_AT_MS = longPreferencesKey("lan_link_playback_mode_updated_at_ms")
        // 酷狗音乐平台启用开关（默认开启）与客户端模式（默认概念版 LITE）
        private val KEY_KUGOU_PLATFORM_ENABLED = booleanPreferencesKey("kugou_platform_enabled")
        private val KEY_KUGOU_CLIENT_MODE = stringPreferencesKey("kugou_client_mode")
        // 分享图片时是否附带歌曲链接，默认 false
        private val KEY_SHARE_IMAGE_WITH_LINK = booleanPreferencesKey("share_image_with_link")
        // 应用语言偏好，默认跟随系统
        private val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")

        private fun personalFmModeKeyFor(uid: Long?) =
            stringPreferencesKey(if (uid != null) "personal_fm_mode_$uid" else "personal_fm_mode_anon")
    }

    // Wi-Fi 音质设置 Flow
    val wifiQuality: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_WIFI_QUALITY] ?: "lossless"
    }

    suspend fun saveWifiQuality(quality: String) {
        dataStore.edit { prefs ->
            prefs[KEY_WIFI_QUALITY] = quality
        }
    }

    // 移动网络音质设置 Flow
    val mobileQuality: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_MOBILE_QUALITY] ?: "standard"
    }

    suspend fun saveMobileQuality(quality: String) {
        dataStore.edit { prefs ->
            prefs[KEY_MOBILE_QUALITY] = quality
        }
    }

    // 播客专属记忆倍速（0.5x ~ 3.0x，步进 0.1）
    val podcastSpeed: Flow<Float> = dataStore.data.map { prefs ->
        PodcastSpeedPolicy.normalize(prefs[KEY_PODCAST_SPEED] ?: PodcastSpeedPolicy.DEFAULT_SPEED)
    }.distinctUntilChanged()

    suspend fun savePodcastSpeed(speed: Float) {
        val normalized = PodcastSpeedPolicy.normalize(speed)
        dataStore.edit { prefs ->
            prefs[KEY_PODCAST_SPEED] = normalized
        }
    }

    // 默认下载音质设置 Flow
    val downloadQuality: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_DOWNLOAD_QUALITY] ?: "lossless"
    }.distinctUntilChanged()

    suspend fun saveDownloadQuality(quality: String) {
        dataStore.edit { prefs ->
            prefs[KEY_DOWNLOAD_QUALITY] = quality
        }
    }

    // 是否每次下载前弹窗询问音质（默认开启，保持原有询问弹窗体验）
    val askDownloadQuality: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_ASK_DOWNLOAD_QUALITY] ?: true
    }.distinctUntilChanged()

    suspend fun saveAskDownloadQuality(ask: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_ASK_DOWNLOAD_QUALITY] = ask
        }
    }

    // 所选下载音质（如无损）在当前媒体不可用时，自动匹配实际可用的最高音质下载（默认关闭，不改变原有换源行为）
    val downloadFallbackHighestQuality: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_DOWNLOAD_FALLBACK_HIGHEST_QUALITY] ?: false
    }.distinctUntilChanged()

    suspend fun saveDownloadFallbackHighestQuality(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_DOWNLOAD_FALLBACK_HIGHEST_QUALITY] = enabled
        }
    }

    // 默认隐私歌单配置 Flow
    val defaultPlaylistPrivate: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_DEFAULT_PLAYLIST_PRIVATE] ?: false
    }

    suspend fun saveDefaultPlaylistPrivate(private: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_PLAYLIST_PRIVATE] = private
        }
    }

    // 默认搜索源 Flow
    val defaultSearchSource: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_DEFAULT_SEARCH_SOURCE] ?: "netease"
    }

    suspend fun saveDefaultSearchSource(source: String) {
        dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_SEARCH_SOURCE] = source
        }
    }

    // 缓存开关设置 Flow
    val streamCacheEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_STREAM_CACHE_ENABLED] ?: streamCacheDefault
    }

    suspend fun saveStreamCacheEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_STREAM_CACHE_ENABLED] = enabled
        }
    }

    // 自定义下载目录 Uri（SAF tree Uri 字符串），未设置时为 null，代表用默认的存储根目录 Melodia/
    val downloadFolderUri: Flow<String?> = dataStore.data.map { prefs ->
        prefs[KEY_DOWNLOAD_FOLDER_URI]
    }

    suspend fun saveDownloadFolderUri(uri: String?) {
        dataStore.edit { prefs ->
            if (uri != null) prefs[KEY_DOWNLOAD_FOLDER_URI] = uri
            else prefs.remove(KEY_DOWNLOAD_FOLDER_URI)
        }
    }

    // 下载歌词配置 Flow
    val downloadLyricsEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_DOWNLOAD_LYRICS_ENABLED] ?: true
    }

    suspend fun saveDownloadLyricsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_DOWNLOAD_LYRICS_ENABLED] = enabled
        }
    }

    // 旧 ID 模糊匹配：带旧歌曲 id 标签的文件也参与识别，默认关
    val downloadFuzzyLegacyId: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_DOWNLOAD_FUZZY_LEGACY_ID] ?: false
    }

    suspend fun saveDownloadFuzzyLegacyId(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_DOWNLOAD_FUZZY_LEGACY_ID] = enabled
        }
    }

    // 音频缓存最大容量设置 Flow
    val audioCacheMaxSize: Flow<Long> = dataStore.data.map { prefs ->
        prefs[KEY_AUDIO_CACHE_MAX_SIZE] ?: (500 * 1024 * 1024L) // 默认 500MB
    }

    suspend fun saveAudioCacheMaxSize(size: Long) {
        dataStore.edit { prefs ->
            prefs[KEY_AUDIO_CACHE_MAX_SIZE] = size
        }
    }

    // 视频缓存最大容量设置 Flow，默认 512MB
    val videoCacheMaxSize: Flow<Long> = dataStore.data.map { prefs ->
        normalizeVideoCacheMaxSize(prefs[KEY_VIDEO_CACHE_MAX_SIZE] ?: VIDEO_CACHE_SIZE_512_MB)
    }.distinctUntilChanged()

    suspend fun saveVideoCacheMaxSize(size: Long) {
        val normalized = normalizeVideoCacheMaxSize(size)
        dataStore.edit { prefs ->
            prefs[KEY_VIDEO_CACHE_MAX_SIZE] = normalized
        }
    }

    // 是否使用真实 IP 伪装 Flow
    val useRealIp: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_USE_REAL_IP] ?: false
    }

    suspend fun saveUseRealIp(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_USE_REAL_IP] = enabled
        }
    }

    // 自定义真实 IP 值 Flow
    val realIpValue: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_REAL_IP_VALUE] ?: ""
    }

    suspend fun saveRealIpValue(ip: String) {
        dataStore.edit { prefs ->
            prefs[KEY_REAL_IP_VALUE] = ip
        }
    }

    // 自动播放推荐新歌 Flow
    val autoPlayNext: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_AUTO_PLAY_NEXT] ?: true
    }

    suspend fun saveAutoPlayNext(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_PLAY_NEXT] = enabled
        }
    }

    // 与其他应用同时播放 Flow
    val playWithOtherApps: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_PLAY_WITH_OTHER_APPS] ?: false
    }

    suspend fun savePlayWithOtherApps(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_PLAY_WITH_OTHER_APPS] = enabled
        }
    }

    // 硬件音频解码 Flow
    val audioOffload: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_AUDIO_OFFLOAD] ?: false
    }

    // 与切歌交叉淡化、独占输出互斥
    suspend fun saveAudioOffload(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUDIO_OFFLOAD] = enabled
            if (enabled) {
                prefs[KEY_CROSSFADE_ENABLED] = false
                prefs[KEY_EXCLUSIVE_OUTPUT] = false
            }
        }
    }

    // 外部音视频停止后自动恢复 Flow
    val resumeAfterExternalInterruption: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_RESUME_AFTER_EXTERNAL_INTERRUPTION] ?: true
    }

    suspend fun saveResumeAfterExternalInterruption(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_RESUME_AFTER_EXTERNAL_INTERRUPTION] = enabled
        }
    }

    // 启动时自动播放 Flow
    val autoPlayOnStartup: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_AUTO_PLAY_ON_STARTUP] ?: false
    }

    suspend fun saveAutoPlayOnStartup(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_PLAY_ON_STARTUP] = enabled
        }
    }

    // 上一首先回到本曲开头 Flow
    val previousRestartsTrack: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_PREVIOUS_RESTARTS_TRACK] ?: true
    }

    suspend fun savePreviousRestartsTrack(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_PREVIOUS_RESTARTS_TRACK] = enabled
        }
    }

    // 切歌交叉淡化开关 Flow
    val crossfadeEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_CROSSFADE_ENABLED] ?: false
    }

    // 与硬件音频解码、独占输出互斥：淡化时两台播放器同时出声，会争用唯一的卸载通道或独占设备
    suspend fun saveCrossfadeEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_CROSSFADE_ENABLED] = enabled
            if (enabled) {
                prefs[KEY_AUDIO_OFFLOAD] = false
                prefs[KEY_EXCLUSIVE_OUTPUT] = false
            }
        }
    }

    // 自动切歌交叉淡化时长 Flow
    val crossfadeDurationMs: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_CROSSFADE_DURATION_MS] ?: CrossfadePolicy.DEFAULT_DURATION_MS
    }

    suspend fun saveCrossfadeDurationMs(durationMs: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_CROSSFADE_DURATION_MS] = CrossfadePolicy.normalizeDurationMs(durationMs)
        }
    }

    // 智能过渡开关 Flow
    val smartCrossfadeEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SMART_CROSSFADE_ENABLED] ?: false
    }

    suspend fun saveSmartCrossfadeEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SMART_CROSSFADE_ENABLED] = enabled
        }
    }

    // 音量平衡开关 Flow
    val loudnessNormalizationEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_LOUDNESS_NORMALIZATION_ENABLED] ?: false
    }

    suspend fun saveLoudnessNormalizationEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_LOUDNESS_NORMALIZATION_ENABLED] = enabled
        }
    }

    // 独占输出开关 Flow
    val exclusiveOutput: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_EXCLUSIVE_OUTPUT] ?: false
    }

    // 与切歌交叉淡化、硬件音频解码互斥
    suspend fun saveExclusiveOutput(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_EXCLUSIVE_OUTPUT] = enabled
            if (enabled) {
                prefs[KEY_CROSSFADE_ENABLED] = false
                prefs[KEY_AUDIO_OFFLOAD] = false
            }
        }
    }

    // 仅 Wi-Fi 网络下联网播放 Flow
    val wifiOnlyPlay: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_WIFI_ONLY_PLAY] ?: false
    }

    suspend fun saveWifiOnlyPlay(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_WIFI_ONLY_PLAY] = enabled
        }
    }

    // 流量播放警告提示 Flow
    val mobileAlert: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_MOBILE_ALERT] ?: true
    }

    suspend fun saveMobileAlert(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_MOBILE_ALERT] = enabled
        }
    }

    // 启用桌面悬浮歌词 Flow
    val showDesktopLrc: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SHOW_DESKTOP_LRC] ?: false
    }

    suspend fun saveShowDesktopLrc(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_DESKTOP_LRC] = enabled
        }
    }

    // 启用系统锁屏显示 Flow
    val showLockscreen: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SHOW_LOCKSCREEN] ?: true
    }

    suspend fun saveShowLockscreen(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_LOCKSCREEN] = enabled
        }
    }

    // 车载模式蓝牙自动启动 Flow
    val carMode: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_CAR_MODE] ?: false
    }

    suspend fun saveCarMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_CAR_MODE] = enabled
        }
    }

    // 底栏项目配置 Flow
    val bottomBarLayout: Flow<List<BottomBarItemSetting>> = dataStore.data.map { prefs ->
        BottomBarLayout.decode(prefs[KEY_BOTTOM_BAR_LAYOUT])
    }

    suspend fun saveBottomBarLayout(layout: List<BottomBarItemSetting>) {
        val normalized = BottomBarLayout.normalize(layout)
        dataStore.edit { prefs ->
            prefs[KEY_BOTTOM_BAR_LAYOUT] = BottomBarLayout.encode(normalized)
        }
    }

    // 底栏仅显示图标 Flow
    val bottomBarIconOnly: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_BOTTOM_BAR_ICON_ONLY] ?: false
    }

    suspend fun saveBottomBarIconOnly(iconOnly: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_BOTTOM_BAR_ICON_ONLY] = iconOnly
        }
    }

    // 底栏渐变透明 Flow
    val bottomBarGradient: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_BOTTOM_BAR_GRADIENT] ?: false
    }

    suspend fun saveBottomBarGradient(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_BOTTOM_BAR_GRADIENT] = enabled
        }
    }

    // 通知栏自定义按钮布局 Flow
    val notificationButtons: Flow<List<NotificationButtonSetting>> = dataStore.data.map { prefs ->
        NotificationButtonLayout.decode(prefs[KEY_NOTIFICATION_BUTTONS])
    }

    suspend fun saveNotificationButtons(layout: List<NotificationButtonSetting>) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_BUTTONS] = NotificationButtonLayout.encode(layout)
        }
    }

    // 播放页自定义按钮布局 Flow
    val playerButtonLayout: Flow<PlayerButtonLayoutConfig> = dataStore.data.map { prefs ->
        PlayerButtonLayout.decode(prefs[KEY_PLAYER_BUTTON_LAYOUT])
    }.distinctUntilChanged()

    suspend fun savePlayerButtonLayout(config: PlayerButtonLayoutConfig) {
        dataStore.edit { prefs ->
            prefs[KEY_PLAYER_BUTTON_LAYOUT] = PlayerButtonLayout.encode(config)
        }
    }

    // 启动默认打开音乐库 Flow
    val startInLibrary: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_START_IN_LIBRARY] ?: false
    }

    suspend fun saveStartInLibrary(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_START_IN_LIBRARY] = enabled
        }
    }

    // 播放页模式：auto 按方向（竖屏全屏式、横屏侧边式）、fullscreen、side；未设置时沿用旧「默认全屏」开关
    val playerPageMode: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_PLAYER_PAGE_MODE]
            ?: if (prefs[KEY_PANEL_DEFAULT_FULLSCREEN] == true) PLAYER_PAGE_MODE_FULLSCREEN else PLAYER_PAGE_MODE_AUTO
    }

    suspend fun savePlayerPageMode(mode: String) {
        dataStore.edit { prefs ->
            prefs[KEY_PLAYER_PAGE_MODE] = mode
        }
    }

    // 侧边播放页是否钉住；关闭后返回键直接收起
    val sidePlayerPinned: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SIDE_PLAYER_PINNED] ?: true
    }

    suspend fun saveSidePlayerPinned(pinned: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SIDE_PLAYER_PINNED] = pinned
        }
    }

    // 平板侧边播放页停靠在哪一侧
    val sidePlayerPosition: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_SIDE_PLAYER_POSITION] ?: SIDE_PLAYER_POSITION_RIGHT
    }

    suspend fun saveSidePlayerPosition(position: String) {
        dataStore.edit { prefs ->
            prefs[KEY_SIDE_PLAYER_POSITION] = position
        }
    }

    // 平板全局沉浸 Flow
    val tabletImmersiveMode: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_TABLET_IMMERSIVE_MODE] ?: false
    }

    suspend fun saveTabletImmersiveMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_TABLET_IMMERSIVE_MODE] = enabled
        }
    }

    // 平板双卡片延伸至手势条 Flow
    val tabletEdgeToEdgeCards: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_TABLET_EDGE_TO_EDGE_CARDS] ?: false
    }

    suspend fun saveTabletEdgeToEdgeCards(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_TABLET_EDGE_TO_EDGE_CARDS] = enabled
        }
    }

    // 界面缩放百分比 Flow
    val uiScalePercent: Flow<Int> = dataStore.data.map { prefs ->
        UiScale.normalizePercent(prefs[KEY_UI_SCALE_PERCENT] ?: UiScale.DEFAULT_PERCENT)
    }

    suspend fun saveUiScalePercent(percent: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_UI_SCALE_PERCENT] = UiScale.normalizePercent(percent)
        }
    }

    val themeSettings: Flow<ThemeSettings> = dataStore.data.map { prefs ->
        ThemeSettings(
            mode = ThemeMode.fromKey(prefs[KEY_THEME_MODE]),
            darkAccentId = prefs[KEY_THEME_DARK_ACCENT] ?: ThemeAccents.DEFAULT_ID,
            lightAccentId = prefs[KEY_THEME_LIGHT_ACCENT] ?: ThemeAccents.DEFAULT_ID,
            darkCustomHex = prefs[KEY_THEME_DARK_CUSTOM_COLOR],
            lightCustomHex = prefs[KEY_THEME_LIGHT_CUSTOM_COLOR],
            darkSkinId = prefs[KEY_THEME_SKIN_DARK] ?: prefs[KEY_THEME_SKIN_LEGACY] ?: BUILTIN_SKIN_ID,
            lightSkinId = prefs[KEY_THEME_SKIN_LIGHT] ?: prefs[KEY_THEME_SKIN_LEGACY] ?: BUILTIN_SKIN_ID
        )
    }.distinctUntilChanged()

    suspend fun saveThemeSkin(isDark: Boolean, skinId: String) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_SKIN_LEGACY]?.let { legacy ->
                if (prefs[KEY_THEME_SKIN_DARK] == null) prefs[KEY_THEME_SKIN_DARK] = legacy
                if (prefs[KEY_THEME_SKIN_LIGHT] == null) prefs[KEY_THEME_SKIN_LIGHT] = legacy
                prefs.remove(KEY_THEME_SKIN_LEGACY)
            }
            prefs[if (isDark) KEY_THEME_SKIN_DARK else KEY_THEME_SKIN_LIGHT] = skinId
        }
    }

    suspend fun saveThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.key
        }
    }

    suspend fun saveThemeAccent(isDark: Boolean, accentId: String) {
        dataStore.edit { prefs ->
            prefs[if (isDark) KEY_THEME_DARK_ACCENT else KEY_THEME_LIGHT_ACCENT] = accentId
        }
    }

    // 保存自定义色并切换到自定义主色；非法色值直接忽略
    suspend fun saveThemeCustomColor(isDark: Boolean, hex: String) {
        val normalized = parseRgbHex(hex)?.toRgbHex() ?: return
        dataStore.edit { prefs ->
            prefs[if (isDark) KEY_THEME_DARK_CUSTOM_COLOR else KEY_THEME_LIGHT_CUSTOM_COLOR] = normalized
            prefs[if (isDark) KEY_THEME_DARK_ACCENT else KEY_THEME_LIGHT_ACCENT] = ThemeAccents.CUSTOM_ID
        }
    }

    // 悬浮歌词完整样式；旧版只有 70% 黑底，背景默认值与之保持一致
    val floatingLyricStyle: Flow<FloatingLyricStyle> = dataStore.data.map { prefs ->
        FloatingLyricStyle(
            fontSizeSp = prefs[KEY_LYRIC_TEXT_SIZE] ?: 14,
            playedColor = prefs[KEY_LYRIC_TEXT_COLOR] ?: FloatingLyricPalette.DEFAULT_PLAYED,
            unplayedColor = prefs[KEY_FLOATING_LYRIC_UNPLAYED_COLOR] ?: FloatingLyricPalette.DEFAULT_UNPLAYED,
            shadow = prefs[KEY_FLOATING_LYRIC_SHADOW] ?: true,
            backgroundAlpha = (prefs[KEY_FLOATING_LYRIC_BACKGROUND_ALPHA] ?: 70).coerceIn(0, 100),
            align = FloatingLyricAlign.fromKey(prefs[KEY_FLOATING_LYRIC_ALIGN]),
            secondary = FloatingLyricSecondary.fromKey(prefs[KEY_FLOATING_LYRIC_SECONDARY]),
            bold = prefs[KEY_FLOATING_LYRIC_BOLD] ?: true,
            shadowAlpha = (prefs[KEY_FLOATING_LYRIC_SHADOW_ALPHA] ?: FloatingLyricShadow.DEFAULT_ALPHA).coerceIn(0, 100),
            shadowBlurDp = (prefs[KEY_FLOATING_LYRIC_SHADOW_BLUR] ?: FloatingLyricShadow.DEFAULT_BLUR_DP).coerceAtLeast(0),
            shadowColor = prefs[KEY_FLOATING_LYRIC_SHADOW_COLOR] ?: FloatingLyricShadow.DEFAULT_COLOR
        )
    }.distinctUntilChanged()

    suspend fun saveFloatingLyricStyle(style: FloatingLyricStyle) {
        dataStore.edit { prefs ->
            prefs[KEY_LYRIC_TEXT_SIZE] = style.fontSizeSp
            prefs[KEY_LYRIC_TEXT_COLOR] = style.playedColor
            prefs[KEY_FLOATING_LYRIC_UNPLAYED_COLOR] = style.unplayedColor
            prefs[KEY_FLOATING_LYRIC_SHADOW] = style.shadow
            prefs[KEY_FLOATING_LYRIC_BACKGROUND_ALPHA] = style.backgroundAlpha.coerceIn(0, 100)
            prefs[KEY_FLOATING_LYRIC_ALIGN] = style.align.key
            prefs[KEY_FLOATING_LYRIC_SECONDARY] = style.secondary.key
            prefs[KEY_FLOATING_LYRIC_BOLD] = style.bold
            prefs[KEY_FLOATING_LYRIC_SHADOW_ALPHA] = style.shadowAlpha.coerceIn(0, 100)
            prefs[KEY_FLOATING_LYRIC_SHADOW_BLUR] = style.shadowBlurDp.coerceAtLeast(0)
            prefs[KEY_FLOATING_LYRIC_SHADOW_COLOR] = style.shadowColor
        }
    }

    val floatingLyricLocked: Flow<Boolean> = dataStore.data.map { it[KEY_FLOATING_LYRIC_LOCKED] ?: false }.distinctUntilChanged()

    suspend fun saveFloatingLyricLocked(locked: Boolean) {
        dataStore.edit { it[KEY_FLOATING_LYRIC_LOCKED] = locked }
    }

    // 格式 "x,y,width,screenWidth,screenHeight"，旧版只有前三段；解析失败视为未保存
    suspend fun loadFloatingLyricBounds(): FloatingLyricBounds? {
        val raw = dataStore.data.first()[KEY_FLOATING_LYRIC_BOUNDS] ?: return null
        val parts = raw.split(',').map { it.trim().toIntOrNull() ?: return null }
        if ((parts.size != 3 && parts.size != 5) || parts[2] <= 0) return null
        return FloatingLyricBounds(parts[0], parts[1], parts[2], parts.getOrElse(3) { 0 }, parts.getOrElse(4) { 0 })
    }

    suspend fun saveFloatingLyricBounds(bounds: FloatingLyricBounds) {
        dataStore.edit {
            it[KEY_FLOATING_LYRIC_BOUNDS] = with(bounds) { "$x,$y,$width,$screenWidth,$screenHeight" }
        }
    }

    // 日志级别 Flow，取值为 AppLogger.LogLevel 的 name（DEBUG/INFO/WARN/ERROR）
    val logLevel: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_LOG_LEVEL] ?: if (AppEnvironment.isDebug) "DEBUG" else "WARN"
    }

    suspend fun saveLogLevel(level: String) {
        dataStore.edit { prefs ->
            prefs[KEY_LOG_LEVEL] = level
        }
    }

    // 启动时自动检查更新 Flow
    val autoCheckUpdateEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_AUTO_CHECK_UPDATE] ?: true
    }

    suspend fun saveAutoCheckUpdateEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_CHECK_UPDATE] = enabled
        }
    }

    // 接收测试版更新通道 Flow
    val allowPrereleaseChannel: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_ALLOW_PRERELEASE_CHANNEL] ?: false
    }

    suspend fun saveAllowPrereleaseChannel(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_ALLOW_PRERELEASE_CHANNEL] = enabled
        }
    }

    // 界面过渡动画开关 Flow
    val uiAnimationsEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_UI_ANIMATIONS_ENABLED] ?: true
    }

    suspend fun saveUiAnimationsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_UI_ANIMATIONS_ENABLED] = enabled
        }
    }

    // 预见式返回动画开关 Flow
    val predictiveBackEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_PREDICTIVE_BACK_ENABLED] ?: false
    }

    suspend fun savePredictiveBackEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_PREDICTIVE_BACK_ENABLED] = enabled
        }
    }

    // 歌单序号开关 Flow
    val playlistTrackIndexEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_PLAYLIST_TRACK_INDEX_ENABLED] ?: false
    }

    suspend fun savePlaylistTrackIndexEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_PLAYLIST_TRACK_INDEX_ENABLED] = enabled
        }
    }

    // 被用户忽略的更新版本 tag Flow
    val ignoredUpdateTag: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_IGNORED_UPDATE_TAG] ?: ""
    }

    suspend fun saveIgnoredUpdateTag(tag: String) {
        dataStore.edit { prefs ->
            prefs[KEY_IGNORED_UPDATE_TAG] = tag
        }
    }

    // 全屏歌词字号设置 Flow
    val fullScreenLyricTextSize: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_FULL_SCREEN_LYRIC_TEXT_SIZE] ?: 22
    }

    suspend fun saveFullScreenLyricTextSize(size: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_SCREEN_LYRIC_TEXT_SIZE] = size
        }
    }

    // 全屏歌词对齐方式 Flow
    val fullScreenLyricAlignment: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_FULL_SCREEN_LYRIC_ALIGNMENT] ?: "left"
    }

    suspend fun saveFullScreenLyricAlignment(alignment: String) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_SCREEN_LYRIC_ALIGNMENT] = alignment
        }
    }

    // 全屏歌词是否显示双语翻译 Flow
    val fullScreenLyricShowTranslation: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_FULL_SCREEN_LYRIC_SHOW_TRANSLATION] ?: true
    }

    suspend fun saveFullScreenLyricShowTranslation(show: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_SCREEN_LYRIC_SHOW_TRANSLATION] = show
        }
    }

    // 歌词小卡片是否显示翻译 Flow
    val lyricsCardShowTranslation: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_LYRICS_CARD_SHOW_TRANSLATION] ?: true
    }

    suspend fun saveLyricsCardShowTranslation(show: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_LYRICS_CARD_SHOW_TRANSLATION] = show
        }
    }

    // 全屏歌词副文本展示模式 Flow（"translation"：翻译，"roma"：罗马音，"none"：仅原词）
    val fullScreenLyricSecondaryMode: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_FULL_SCREEN_LYRIC_SECONDARY_MODE] ?: if (prefs[KEY_FULL_SCREEN_LYRIC_SHOW_TRANSLATION] == false) "none" else "translation"
    }

    suspend fun saveFullScreenLyricSecondaryMode(mode: String) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_SCREEN_LYRIC_SECONDARY_MODE] = mode
            prefs[KEY_FULL_SCREEN_LYRIC_SHOW_TRANSLATION] = mode != "none"
        }
    }

    // 网易歌词源开关，默认启用。
    val neteaseLyricsEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_NETEASE_LYRICS_ENABLED] ?: true
    }

    suspend fun saveNeteaseLyricsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_NETEASE_LYRICS_ENABLED] = enabled }
    }

    // QQ 歌词源开关，默认启用。
    val qqLyricsEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_QQ_LYRICS_ENABLED] ?: true
    }

    suspend fun saveQqLyricsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_QQ_LYRICS_ENABLED] = enabled }
    }

    // AMLL 歌词源开关，默认启用。
    val amllLyricsEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_AMLL_LYRICS_ENABLED] ?: true
    }

    suspend fun saveAmllLyricsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_AMLL_LYRICS_ENABLED] = enabled }
    }

    // 先按原始值去重，其他设置变动时不重复解析规则 JSON
    val lyricFilterConfig: Flow<LyricFilterConfig> = dataStore.data.map { prefs ->
        RawLyricFilter(
            enabled = prefs[KEY_LYRIC_FILTER_ENABLED] ?: true,
            filterAmll = prefs[KEY_LYRIC_FILTER_AMLL] ?: false,
            filterLocal = prefs[KEY_LYRIC_FILTER_LOCAL] ?: false,
            rulesJson = prefs[KEY_LYRIC_FILTER_RULES]
        )
    }.distinctUntilChanged().map { raw ->
        LyricFilterConfig(
            enabled = raw.enabled,
            filterAmll = raw.filterAmll,
            filterLocal = raw.filterLocal,
            rules = raw.rulesJson?.let { json ->
                LyricFilterRules.decodeOrNull(json).also {
                    if (it == null) AppLogger.w(TAG, "歌词过滤规则解析失败，回退内置规则")
                }
            } ?: LyricFilterRules.DEFAULT
        )
    }

    private data class RawLyricFilter(
        val enabled: Boolean,
        val filterAmll: Boolean,
        val filterLocal: Boolean,
        val rulesJson: String?
    )

    suspend fun saveLyricFilterEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_LYRIC_FILTER_ENABLED] = enabled }
    }

    suspend fun saveLyricFilterAmll(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_LYRIC_FILTER_AMLL] = enabled }
    }

    suspend fun saveLyricFilterLocal(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_LYRIC_FILTER_LOCAL] = enabled }
    }

    // 与内置规则相同时不落盘，内置规则日后更新仍能生效
    suspend fun saveLyricFilterRules(rules: LyricFilterRules) {
        val normalized = rules.normalized()
        dataStore.edit { prefs ->
            if (normalized == LyricFilterRules.DEFAULT.normalized()) {
                prefs.remove(KEY_LYRIC_FILTER_RULES)
            } else {
                prefs[KEY_LYRIC_FILTER_RULES] = LyricFilterRules.encode(normalized)
            }
        }
    }

    // 搜索框推荐词开关，默认启用
    val searchDefaultKeywordEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SEARCH_DEFAULT_KEYWORD_ENABLED] ?: true
    }

    suspend fun saveSearchDefaultKeywordEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_SEARCH_DEFAULT_KEYWORD_ENABLED] = enabled }
    }

    // 热搜榜开关，默认启用
    val hotSearchEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_HOT_SEARCH_ENABLED] ?: true
    }

    suspend fun saveHotSearchEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_HOT_SEARCH_ENABLED] = enabled }
    }

    // 搜索发现页歌单分类开关，默认启用
    val playlistTagsEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_PLAYLIST_TAGS_ENABLED] ?: true
    }

    suspend fun savePlaylistTagsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_PLAYLIST_TAGS_ENABLED] = enabled }
    }

    // 输入时联想开关，默认启用
    val searchSuggestionEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SEARCH_SUGGESTION_ENABLED] ?: true
    }

    suspend fun saveSearchSuggestionEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_SEARCH_SUGGESTION_ENABLED] = enabled }
    }

    // 首页最近播放开关，默认启用
    val homeRecentPlayEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_HOME_RECENT_PLAY_ENABLED] ?: true
    }

    suspend fun saveHomeRecentPlayEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_HOME_RECENT_PLAY_ENABLED] = enabled }
    }

    // 首页「为你定制」入口开关，默认启用
    val homeForYouEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_HOME_FOR_YOU_ENABLED] ?: true
    }

    suspend fun saveHomeForYouEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_HOME_FOR_YOU_ENABLED] = enabled }
    }

    // 首页顶栏搜索按钮开关，默认启用
    val homeSearchButtonEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_HOME_SEARCH_BUTTON_ENABLED] ?: true
    }

    suspend fun saveHomeSearchButtonEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_HOME_SEARCH_BUTTON_ENABLED] = enabled }
    }

    // 侧栏消息区开关，默认启用
    val sidebarMessageEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SIDEBAR_MESSAGE_ENABLED] ?: true
    }

    suspend fun saveSidebarMessageEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_SIDEBAR_MESSAGE_ENABLED] = enabled }
    }

    // 逐字歌词流光动效 Flow
    val fullScreenKaraokeAdvancedEffect: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_FULL_SCREEN_KARAOKE_ADVANCED_EFFECT] ?: true
    }

    suspend fun saveFullScreenKaraokeAdvancedEffect(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_SCREEN_KARAOKE_ADVANCED_EFFECT] = enabled
        }
    }

    // 全屏歌词弹簧滚动效果 Flow，默认关闭
    val fullScreenLyricSpringScroll: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[FULL_SCREEN_LYRIC_SPRING_SCROLL] ?: false
    }

    suspend fun saveFullScreenLyricSpringScroll(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[FULL_SCREEN_LYRIC_SPRING_SCROLL] = enabled
        }
    }

    // 全屏歌词行与行间距 Flow
    val fullScreenLyricLineSpacing: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_FULL_SCREEN_LYRIC_LINE_SPACING] ?: 24
    }

    suspend fun saveFullScreenLyricLineSpacing(spacing: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_SCREEN_LYRIC_LINE_SPACING] = spacing
        }
    }

    // 全屏歌词原文与翻译/罗马音间距 Flow
    val fullScreenLyricSecondarySpacing: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_FULL_SCREEN_LYRIC_SECONDARY_SPACING] ?: 6
    }

    suspend fun saveFullScreenLyricSecondarySpacing(spacing: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_SCREEN_LYRIC_SECONDARY_SPACING] = spacing
        }
    }

    // 全屏歌词自动隐藏控制组件 Flow
    val fullScreenLyricAutoHideControls: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_FULL_SCREEN_LYRIC_AUTO_HIDE_CONTROLS] ?: false
    }

    suspend fun saveFullScreenLyricAutoHideControls(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_SCREEN_LYRIC_AUTO_HIDE_CONTROLS] = enabled
        }
    }

    // 全屏歌词首行居中 Flow（默认关闭，沿用原样式）
    val fullScreenLyricCenterFirstLine: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_FULL_SCREEN_LYRIC_CENTER_FIRST_LINE] ?: false
    }

    suspend fun saveFullScreenLyricCenterFirstLine(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_SCREEN_LYRIC_CENTER_FIRST_LINE] = enabled
        }
    }

    // 歌词界面播放时保持屏幕常亮 Flow（默认关闭）
    val fullScreenLyricKeepScreenOn: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_FULL_SCREEN_LYRIC_KEEP_SCREEN_ON] ?: false
    }

    suspend fun saveFullScreenLyricKeepScreenOn(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_SCREEN_LYRIC_KEEP_SCREEN_ON] = enabled
        }
    }

    // 全屏播放页信息卡片顺序与显隐 Flow
    val fullPlayerCardLayout: Flow<List<FullPlayerCardSetting>> = dataStore.data.map { prefs ->
        FullPlayerCardLayout.decode(prefs[KEY_FULL_PLAYER_CARD_LAYOUT])
    }

    suspend fun saveFullPlayerCardLayout(layout: List<FullPlayerCardSetting>) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_PLAYER_CARD_LAYOUT] =
                PlayerCardEntries.withPluginTokens(FullPlayerCardLayout.encode(layout), prefs[KEY_FULL_PLAYER_CARD_LAYOUT])
        }
    }

    // 含插件卡片的原始配置，格式见 PlayerCardEntries
    val fullPlayerCardRaw: Flow<String?> = dataStore.data.map { prefs -> prefs[KEY_FULL_PLAYER_CARD_LAYOUT] }

    suspend fun saveFullPlayerCardEntries(entries: List<PlayerCardEntry>) {
        dataStore.edit { prefs ->
            prefs[KEY_FULL_PLAYER_CARD_LAYOUT] = PlayerCardEntries.encode(entries, prefs[KEY_FULL_PLAYER_CARD_LAYOUT])
        }
    }

    // SuperLyric 实时歌词 Flow
    val superLyricEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SUPER_LYRIC_ENABLED] ?: false
    }

    suspend fun saveSuperLyricEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SUPER_LYRIC_ENABLED] = enabled
        }
    }

    // LyricInfo 系统歌词注入 Flow
    val lyricInfoEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_LYRIC_INFO_ENABLED] ?: true
    }

    suspend fun saveLyricInfoEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_LYRIC_INFO_ENABLED] = enabled
        }
    }

    // 车载蓝牙歌词 (AVRCP) Flow
    val bluetoothLyricEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_BLUETOOTH_LYRIC_ENABLED] ?: false
    }

    suspend fun saveBluetoothLyricEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_BLUETOOTH_LYRIC_ENABLED] = enabled
        }
    }

    // Lyricon 词幕协议 Flow
    val lyriconEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_LYRICON_ENABLED] ?: false
    }

    suspend fun saveLyriconEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_LYRICON_ENABLED] = enabled
        }
    }

    // 状态栏歌词胶囊 Flow
    val fluidCloudLyricEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_FLUID_CLOUD_LYRIC_ENABLED] ?: false
    }

    suspend fun saveFluidCloudLyricEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_FLUID_CLOUD_LYRIC_ENABLED] = enabled
        }
    }

    // 魅族状态栏歌词开关，默认关闭
    val flymeStatusBarLyricEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_FLYME_STATUS_BAR_LYRIC_ENABLED] ?: false
    }

    suspend fun saveFlymeStatusBarLyricEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_FLYME_STATUS_BAR_LYRIC_ENABLED] = enabled }
    }

    // 播放页小歌词显隐 Flow
    val showMiniLyric: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SHOW_MINI_LYRIC] ?: true
    }

    suspend fun saveShowMiniLyric(show: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_MINI_LYRIC] = show
        }
    }

    // 播放页动态封面开关 Flow，默认关闭
    val dynamicCoverEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_DYNAMIC_COVER_ENABLED] ?: false
    }.distinctUntilChanged()

    suspend fun saveDynamicCoverEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_DYNAMIC_COVER_ENABLED] = enabled
        }
    }

    // 播放页 MV 背景开关 Flow，默认关闭
    val mvBackgroundEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_MV_BACKGROUND_ENABLED] ?: false
    }.distinctUntilChanged()

    suspend fun saveMvBackgroundEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_MV_BACKGROUND_ENABLED] = enabled
        }
    }

    // 播放页 MV 背景清晰度 Flow，默认 720
    val mvBackgroundResolution: Flow<Int> = dataStore.data.map { prefs ->
        normalizeMvResolution(prefs[KEY_MV_BACKGROUND_RESOLUTION] ?: MV_RESOLUTION_720)
    }.distinctUntilChanged()

    suspend fun saveMvBackgroundResolution(resolution: Int) {
        val normalized = normalizeMvResolution(resolution)
        dataStore.edit { prefs ->
            prefs[KEY_MV_BACKGROUND_RESOLUTION] = normalized
        }
    }

    // 播放页 MV 显示方式 Flow，默认 "fill"
    val mvBackgroundDisplayMode: Flow<String> = dataStore.data.map { prefs ->
        normalizeMvDisplayMode(prefs[KEY_MV_BACKGROUND_DISPLAY_MODE])
    }.distinctUntilChanged()

    suspend fun saveMvBackgroundDisplayMode(mode: String) {
        val normalized = normalizeMvDisplayMode(mode)
        dataStore.edit { prefs ->
            prefs[KEY_MV_BACKGROUND_DISPLAY_MODE] = normalized
        }
    }

    // 播放页实际音质显隐 Flow
    val showPlaybackQuality: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SHOW_PLAYBACK_QUALITY] ?: false
    }

    suspend fun saveShowPlaybackQuality(show: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_PLAYBACK_QUALITY] = show
        }
    }

    // 播放页播放来源显隐 Flow
    val showPlaybackSource: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SHOW_PLAYBACK_SOURCE] ?: false
    }

    suspend fun saveShowPlaybackSource(show: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_PLAYBACK_SOURCE] = show
        }
    }

    // 歌曲列表最高音质徽标显隐 Flow
    val showSongMaxQuality: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SHOW_SONG_MAX_QUALITY] ?: false
    }

    suspend fun saveShowSongMaxQuality(show: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_SONG_MAX_QUALITY] = show
        }
    }

    // 歌曲列表 VIP 徽标显隐 Flow
    val showSongVipBadge: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SHOW_SONG_VIP_BADGE] ?: true
    }

    suspend fun saveShowSongVipBadge(show: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_SONG_VIP_BADGE] = show
        }
    }

    // 自动识别剪贴板链接开关 Flow，默认开启
    val clipboardLinkEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_CLIPBOARD_LINK_ENABLED] ?: true
    }

    suspend fun setClipboardLinkEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_CLIPBOARD_LINK_ENABLED] = enabled
        }
    }

    // 上次已提示或应用内自己复制的剪贴板链接原文 Flow
    val lastHandledClipboardLink: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_LAST_HANDLED_CLIPBOARD_LINK].orEmpty()
    }

    suspend fun setLastHandledClipboardLink(text: String) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_HANDLED_CLIPBOARD_LINK] = text
        }
    }

    // 歌曲列表是否常驻显示已喜欢标记 Flow，默认开启
    val alwaysShowLikedBadge: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_ALWAYS_SHOW_LIKED_BADGE] ?: true
    }

    suspend fun saveAlwaysShowLikedBadge(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_ALWAYS_SHOW_LIKED_BADGE] = enabled
        }
    }

    // 局域网联动开关，默认关闭
    val lanLinkEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_LAN_LINK_ENABLED] ?: false
    }

    suspend fun saveLanLinkEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_LAN_LINK_ENABLED] = enabled
        }
    }

    // 局域网联动后台保持连接开关，默认开启
    val lanLinkBackgroundKeepalive: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_LAN_LINK_BACKGROUND_KEEPALIVE] ?: true
    }

    suspend fun saveLanLinkBackgroundKeepalive(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_LAN_LINK_BACKGROUND_KEEPALIVE] = enabled
        }
    }

    // 局域网联动播放模式状态流（含时间戳，供跨端 Last-Write-Wins 同步）
    val lanLinkPlaybackModeState: Flow<LanLinkPlaybackModeState> = dataStore.data.map { prefs ->
        LanLinkPlaybackModeState(
            mode = LanLinkPlaybackMode.fromKey(prefs[KEY_LAN_LINK_PLAYBACK_MODE]),
            updatedAtMs = prefs[KEY_LAN_LINK_PLAYBACK_MODE_UPDATED_AT_MS] ?: 0L
        )
    }.distinctUntilChanged()

    // 局域网联动播放模式，默认「单一播放设备」
    val lanLinkPlaybackMode: Flow<LanLinkPlaybackMode> = lanLinkPlaybackModeState
        .map { it.mode }
        .distinctUntilChanged()

    override val state: Flow<LanLinkPlaybackModeState> = lanLinkPlaybackModeState

    suspend fun saveLanLinkPlaybackMode(
        mode: LanLinkPlaybackMode,
        updatedAtMs: Long = clockMs()
    ) {
        dataStore.edit { prefs ->
            val currentTs = prefs[KEY_LAN_LINK_PLAYBACK_MODE_UPDATED_AT_MS] ?: 0L
            val effectiveTs = maxOf(updatedAtMs, currentTs + 1L)
            prefs[KEY_LAN_LINK_PLAYBACK_MODE] = mode.key
            prefs[KEY_LAN_LINK_PLAYBACK_MODE_UPDATED_AT_MS] = effectiveTs
        }
    }

    override suspend fun applySynced(mode: LanLinkPlaybackMode, updatedAtMs: Long) {
        dataStore.edit { prefs ->
            val currentTs = prefs[KEY_LAN_LINK_PLAYBACK_MODE_UPDATED_AT_MS] ?: 0L
            if (updatedAtMs >= currentTs) {
                prefs[KEY_LAN_LINK_PLAYBACK_MODE] = mode.key
                prefs[KEY_LAN_LINK_PLAYBACK_MODE_UPDATED_AT_MS] = updatedAtMs
            }
        }
    }

    // 上次选择的私人FM模式 Flow，默认 DEFAULT；注入 UserPreferences 后按账户 UID 隔离（未登录用独立匿名键）
    @OptIn(ExperimentalCoroutinesApi::class)
    val personalFmMode: Flow<PersonalFmMode> = if (userPreferences == null) {
        dataStore.data.map { prefs -> PersonalFmMode.fromKey(prefs[KEY_PERSONAL_FM_MODE]) }.distinctUntilChanged()
    } else {
        userPreferences.activeUid
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                flow {
                    if (uid != null) migrateLegacyPersonalFmModeIfNeeded(uid)
                    val key = personalFmModeKeyFor(uid)
                    emitAll(dataStore.data.map { prefs -> PersonalFmMode.fromKey(prefs[key]) })
                }
            }
            .distinctUntilChanged()
    }

    suspend fun savePersonalFmMode(mode: PersonalFmMode) {
        val uid = userPreferences?.activeUid?.first()
        dataStore.edit { prefs ->
            val key = activePersonalFmKeyInTransaction(prefs, uid)
            prefs[key] = mode.key
        }
    }

    private suspend fun migrateLegacyPersonalFmModeIfNeeded(uid: Long) {
        val current = dataStore.data.first()
        if (!current.contains(KEY_PERSONAL_FM_MODE)) return
        dataStore.edit { prefs ->
            migrateLegacyPersonalFmInTransaction(prefs, uid)
        }
    }

    private fun activePersonalFmKeyInTransaction(
        prefs: MutablePreferences,
        uid: Long?
    ): Preferences.Key<String> {
        if (userPreferences == null) return KEY_PERSONAL_FM_MODE
        if (uid != null) migrateLegacyPersonalFmInTransaction(prefs, uid)
        return personalFmModeKeyFor(uid)
    }

    private fun migrateLegacyPersonalFmInTransaction(prefs: MutablePreferences, uid: Long) {
        val legacy = prefs[KEY_PERSONAL_FM_MODE] ?: return
        val targetKey = personalFmModeKeyFor(uid)
        if (!prefs.contains(targetKey)) {
            prefs[targetKey] = legacy
        }
        prefs.remove(KEY_PERSONAL_FM_MODE)
    }

    // 酷狗音乐平台总开关，默认开启
    val kugouPlatformEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_KUGOU_PLATFORM_ENABLED] ?: true
    }.distinctUntilChanged()

    suspend fun saveKugouPlatformEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_KUGOU_PLATFORM_ENABLED] = enabled
        }
        if (!enabled) {
            SongCollectDelegate.clearKugouCache()
        }
    }

    // 酷狗客户端模式（概念版 LITE / 标准版 STANDARD），默认 LITE
    val kugouClientMode: Flow<KugouClientMode> = dataStore.data.map { prefs ->
        runCatching {
            val raw = prefs[KEY_KUGOU_CLIENT_MODE] ?: return@runCatching KugouClientMode.LITE
            KugouClientMode.valueOf(raw)
        }.getOrDefault(KugouClientMode.LITE)
    }.distinctUntilChanged()

    suspend fun saveKugouClientMode(mode: KugouClientMode) {
        dataStore.edit { prefs ->
            prefs[KEY_KUGOU_CLIENT_MODE] = mode.name
        }
    }

    val fontSettings: Flow<FontSettings> = dataStore.data.map { prefs ->
        FontSettings(
            globalFontId = prefs[KEY_FONT_GLOBAL]?.takeIf { it.isNotBlank() } ?: FONT_ID_SKIN,
            titleFontId = prefs[KEY_FONT_TITLE]?.takeIf { it.isNotBlank() } ?: FONT_ID_FOLLOW,
            lyricsFontId = prefs[KEY_FONT_LYRICS]?.takeIf { it.isNotBlank() } ?: FONT_ID_FOLLOW,
            numbersFontId = prefs[KEY_FONT_NUMBERS]?.takeIf { it.isNotBlank() } ?: FONT_ID_FOLLOW
        )
    }.distinctUntilChanged()

    suspend fun setFontSettings(settings: FontSettings) {
        dataStore.edit { prefs ->
            prefs[KEY_FONT_GLOBAL] = settings.globalFontId
            prefs[KEY_FONT_TITLE] = settings.titleFontId
            prefs[KEY_FONT_LYRICS] = settings.lyricsFontId
            prefs[KEY_FONT_NUMBERS] = settings.numbersFontId
        }
    }

    suspend fun setRoleFont(role: FontRole, fontId: String) {
        dataStore.edit { prefs ->
            val key = when (role) {
                FontRole.GLOBAL -> KEY_FONT_GLOBAL
                FontRole.TITLE -> KEY_FONT_TITLE
                FontRole.LYRICS -> KEY_FONT_LYRICS
                FontRole.NUMBERS -> KEY_FONT_NUMBERS
            }
            prefs[key] = fontId
        }
    }

    // 分享图片时是否附带歌曲链接 Flow（默认关闭）
    val shareImageWithLink: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SHARE_IMAGE_WITH_LINK] ?: false
    }.distinctUntilChanged()

    suspend fun saveShareImageWithLink(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHARE_IMAGE_WITH_LINK] = enabled
        }
    }

    // 应用语言偏好 Flow，默认跟随系统
    val appLanguage: Flow<AppLanguage> = dataStore.data.map { prefs ->
        AppLanguage.fromStorageKey(prefs[KEY_APP_LANGUAGE])
    }.distinctUntilChanged()

    suspend fun setAppLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[KEY_APP_LANGUAGE] = language.storageKey
        }
    }
}

