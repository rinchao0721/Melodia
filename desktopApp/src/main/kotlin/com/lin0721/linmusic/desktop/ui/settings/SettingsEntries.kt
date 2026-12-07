package com.lin0721.linmusic.desktop.ui.settings

import kotlinx.coroutines.flow.flowOf
import com.lin0721.linmusic.core.preferences.PlayerButton
import com.lin0721.linmusic.core.preferences.PlayerButtonLayout
import com.lin0721.linmusic.core.preferences.PlayerButtonLayoutConfig
import com.lin0721.linmusic.core.preferences.PlayerCardEntry
import com.lin0721.linmusic.desktop.ui.player.PlayerBarControlsPreview
import com.lin0721.linmusic.desktop.ui.player.PlayerButtonSlotTarget
import com.lin0721.linmusic.desktop.ui.player.playerSlotIcon
import com.lin0721.linmusic.desktop.ui.player.replacePlayerButtonSlot
import com.lin0721.linmusic.core.plugin.LocalPluginCards
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.AppLanguage
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.model.DOWNLOAD_QUALITY_LEVELS
import com.lin0721.linmusic.core.model.getQualityDisplayName
import com.lin0721.linmusic.core.player.CrossfadePolicy
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricAlign
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricColorOption
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricPalette
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricSecondary
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricShadow
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricStyle
import com.lin0721.linmusic.core.preferences.UiScale
import com.lin0721.linmusic.core.about.OpenSourceCredits
import com.lin0721.linmusic.core.update.UpdateChecker
import com.lin0721.linmusic.core.update.data.UpdateRepository
import com.lin0721.linmusic.desktop.app.AppInfo
import com.lin0721.linmusic.desktop.app.RenderBackend
import com.lin0721.linmusic.desktop.data.CacheLimits
import com.lin0721.linmusic.desktop.data.CloseAction
import com.lin0721.linmusic.desktop.data.LibraryShortcut
import com.lin0721.linmusic.desktop.data.LibraryShortcutSetting
import com.lin0721.linmusic.desktop.data.TitleBarButton
import com.lin0721.linmusic.desktop.data.TitleBarLayout
import com.lin0721.linmusic.desktop.data.MiniLyricFontSize
import com.lin0721.linmusic.desktop.data.MiniLyricSettings
import com.lin0721.linmusic.desktop.data.MiniPlayerStyle
import com.lin0721.linmusic.desktop.data.download.DesktopDownloadFolderScanner
import com.lin0721.linmusic.desktop.data.local.LocalLibraryRepository
import com.lin0721.linmusic.desktop.data.local.LocalScanFilter
import com.lin0721.linmusic.desktop.data.local.LocalScanState
import com.lin0721.linmusic.desktop.platform.HotkeyAction
import com.lin0721.linmusic.desktop.platform.chooseDirectory
import com.lin0721.linmusic.desktop.ui.local.musicHome
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.DialogTextField
import com.lin0721.linmusic.desktop.ui.components.uiTween
import com.lin0721.linmusic.desktop.ui.nowplaying.SupportedInfoCards
import com.lin0721.linmusic.desktop.ui.player.PlayerSlider
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.desktop.ui.update.openInBrowser
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.lin0721.linmusic.feature.cloud.domain.formatFileSize
import com.lin0721.linmusic.feature.settings.ui.CommonSettingsViewModel
import com.lin0721.linmusic.feature.settings.ui.LxPluginSettingsViewModel
import com.lin0721.linmusic.core.plugin.PluginRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.awt.Desktop
import java.io.File
import kotlin.math.roundToInt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import com.lin0721.linmusic.core.auth.AccountSwitcher
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.kugou.KugouClientMode
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.lanlink.LanLinkDesktopHost
import com.lin0721.linmusic.core.network.RealIpProvider
import com.lin0721.linmusic.core.lanlink.LanLinkPlaybackMode
import com.lin0721.linmusic.core.lanlink.LanLinkSyncState
import com.lin0721.linmusic.core.lanlink.PairedLanDevice
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ChevronDown
import com.lin0721.linmusic.core.ui.icons.ChevronUp
import com.lin0721.linmusic.core.ui.icons.Phone
import com.lin0721.linmusic.core.ui.icons.Repeat
import com.lin0721.linmusic.core.ui.icons.RepeatOne
import com.lin0721.linmusic.core.ui.icons.Shuffle
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.HoverReveal
import androidx.compose.ui.text.style.TextOverflow

internal enum class SettingsCategory(val label: String) {
    Account("多平台账号"),
    LocalScan("扫描设置"),
    Playback("播放"),
    Source("音源与换源"),
    Storage("存储与下载"),
    Network("网络"),
    Interface("界面与歌词"),
    System("系统与窗口"),
    Hotkeys("快捷键"),
    Plugins("插件"),
    About("关于")
}

// 一个设置项：分类、搜索用的文本与实际渲染内容；group 非空时在分区内按连续的同名组分段
internal class SettingsEntry(
    val key: String,
    val category: SettingsCategory,
    val title: String,
    val subtitle: String? = null,
    val keywords: List<String> = emptyList(),
    val group: String? = null,
    val content: @Composable () -> Unit
) {
    val searchText: List<String> get() = listOfNotNull(title, subtitle, group) + keywords
}

private fun rowEntry(
    key: String,
    category: SettingsCategory,
    title: String,
    subtitle: String? = null,
    keywords: List<String> = emptyList(),
    group: String? = null,
    trailing: @Composable () -> Unit
) = SettingsEntry(key, category, title, subtitle, keywords, group) {
    SettingRow(title, subtitle, trailing = trailing)
}

private val CrossfadeDurationOptionsMs = listOf(1_000, 2_000, 3_000, 4_000, 6_000, 8_000, 10_000, 12_000)

private val ActionSpacing = Arrangement.spacedBy(8.dp)
private const val CARD_LAYOUT_EXPAND_MS = 200

private const val DESKTOP_LYRIC_GROUP = "桌面歌词"
private const val LYRIC_FILTER_GROUP = "歌词过滤"
private const val MINI_PLAYER_GROUP = "迷你播放器"
private const val SIMPLIFY_GROUP = "界面精简"
private const val LAN_LINK_GROUP = "局域网联动"
private const val NETWORK_ACCESS_GROUP = "网络访问"
private val DesktopLyricFontSizes = listOf(20, 24, 28, 32, 36, 40, 48)
private val DesktopLyricBackgroundAlphas = listOf(0, 20, 40, 60, 80)

private fun miniLyricEntries(settings: MiniLyricSettings, desktop: DesktopSettingsViewModel): List<SettingsEntry> {
    val update = desktop::updateMiniLyricSettings
    return listOf(
        rowEntry(
            "miniLyricFontSize", SettingsCategory.Interface, "歌词字号",
            subtitle = "歌词卡的基准字号，窗口拉宽后按比例放大",
            keywords = listOf("迷你", "小窗", "歌词", "字号", "大小"),
            group = MINI_PLAYER_GROUP
        ) {
            SettingsDropdown(
                options = MiniLyricFontSize.entries,
                current = settings.fontSize,
                label = { it.label },
                onSelect = { size -> update { it.copy(fontSize = size) } }
            )
        },
        rowEntry(
            "miniLyricSecondary", SettingsCategory.Interface, "歌词第二行",
            keywords = listOf("迷你", "小窗", "歌词", "翻译", "罗马音"),
            group = MINI_PLAYER_GROUP
        ) {
            SettingsDropdown(
                options = MiniLyricSettings.SecondaryOptions,
                current = settings.secondary,
                label = { it.label },
                onSelect = { mode -> update { it.copy(secondary = mode) } }
            )
        },
        rowEntry(
            "miniLyricKaraoke", SettingsCategory.Interface, "逐字高亮",
            subtitle = "关闭后当前行整行高亮",
            keywords = listOf("迷你", "小窗", "歌词", "逐字", "卡拉OK"),
            group = MINI_PLAYER_GROUP
        ) {
            SettingSwitch(settings.karaoke, onChange = { enabled -> update { it.copy(karaoke = enabled) } })
        },
        rowEntry(
            "miniLyricSideLines", SettingsCategory.Interface, "显示上下行",
            keywords = listOf("迷你", "小窗", "歌词", "上一行", "下一行"),
            group = MINI_PLAYER_GROUP
        ) {
            SettingSwitch(settings.showSideLines, onChange = { enabled -> update { it.copy(showSideLines = enabled) } })
        },
        rowEntry(
            "miniLyricAlign", SettingsCategory.Interface, "歌词对齐",
            keywords = listOf("迷你", "小窗", "歌词", "对齐", "居中", "左对齐"),
            group = MINI_PLAYER_GROUP
        ) {
            SettingsDropdown(
                options = FloatingLyricAlign.entries,
                current = settings.align,
                label = { it.label },
                onSelect = { align -> update { it.copy(align = align) } }
            )
        }
    )
}

private fun desktopLyricEntries(
    style: FloatingLyricStyle,
    locked: Boolean,
    desktop: DesktopSettingsViewModel
): List<SettingsEntry> {
    val update = desktop::updateDesktopLyricStyle
    return listOf(
        rowEntry(
            "desktopLyricLocked", SettingsCategory.Interface, "锁定桌面歌词",
            subtitle = "锁定后鼠标穿透歌词窗口；也可在托盘菜单或双击歌词切换",
            keywords = listOf("歌词", "锁定", "穿透", "解锁"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            SettingSwitch(locked, onChange = desktop::updateDesktopLyricLocked)
        },
        rowEntry(
            "desktopLyricFontSize", SettingsCategory.Interface, "字号",
            keywords = listOf("歌词", "字号", "大小"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            SettingsDropdown(
                options = DesktopLyricFontSizes,
                current = style.fontSizeSp,
                label = { "$it sp" },
                onSelect = { size -> update { it.copy(fontSizeSp = size) } }
            )
        },
        rowEntry(
            "desktopLyricPlayedColor", SettingsCategory.Interface, "已播颜色",
            subtitle = "逐字歌词唱过的部分与普通歌词的当前行",
            keywords = listOf("歌词", "颜色", "高亮"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            LyricColorDropdown(FloatingLyricPalette.played, style.playedColor) { hex -> update { it.copy(playedColor = hex) } }
        },
        rowEntry(
            "desktopLyricUnplayedColor", SettingsCategory.Interface, "未播颜色",
            keywords = listOf("歌词", "颜色"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            LyricColorDropdown(FloatingLyricPalette.unplayed, style.unplayedColor) { hex -> update { it.copy(unplayedColor = hex) } }
        },
        rowEntry(
            "desktopLyricSecondary", SettingsCategory.Interface, "第二行",
            keywords = listOf("歌词", "翻译", "罗马音", "下一句", "双行"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            SettingsDropdown(
                options = FloatingLyricSecondary.entries,
                current = style.secondary,
                label = { it.label },
                onSelect = { mode -> update { it.copy(secondary = mode) } }
            )
        },
        rowEntry(
            "desktopLyricAlign", SettingsCategory.Interface, "对齐方式",
            keywords = listOf("歌词", "对齐", "居中"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            SettingsDropdown(
                options = FloatingLyricAlign.entries,
                current = style.align,
                label = { it.label },
                onSelect = { align -> update { it.copy(align = align) } }
            )
        },
        rowEntry(
            "desktopLyricBackground", SettingsCategory.Interface, "背景不透明度",
            subtitle = "0% 时只显示文字",
            keywords = listOf("歌词", "背景", "透明"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            SettingsDropdown(
                options = DesktopLyricBackgroundAlphas,
                current = style.backgroundAlpha,
                label = { "$it%" },
                onSelect = { alpha -> update { it.copy(backgroundAlpha = alpha) } }
            )
        },
        rowEntry(
            "desktopLyricShadow", SettingsCategory.Interface, "文字阴影",
            subtitle = "浅色背景上也能看清歌词",
            keywords = listOf("歌词", "阴影", "描边"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            SettingSwitch(style.shadow, onChange = { on -> update { it.copy(shadow = on) } })
        },
        *shadowEntries(style, update).toTypedArray(),
        rowEntry(
            "desktopLyricBold", SettingsCategory.Interface, "粗体",
            keywords = listOf("歌词", "粗体", "字重"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            SettingSwitch(style.bold, onChange = { on -> update { it.copy(bold = on) } })
        }
    )
}

// 阴影开启时才出现的细项
private fun shadowEntries(style: FloatingLyricStyle, update: ((FloatingLyricStyle) -> FloatingLyricStyle) -> Unit): List<SettingsEntry> {
    if (!style.shadow) return emptyList()
    return listOf(
        rowEntry(
            "desktopLyricShadowAlpha", SettingsCategory.Interface, "阴影强度",
            keywords = listOf("歌词", "阴影", "不透明度"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            SettingsDropdown(
                options = FloatingLyricShadow.alphas,
                current = style.shadowAlpha,
                label = { "$it%" },
                onSelect = { alpha -> update { it.copy(shadowAlpha = alpha) } }
            )
        },
        rowEntry(
            "desktopLyricShadowBlur", SettingsCategory.Interface, "阴影模糊",
            keywords = listOf("歌词", "阴影", "模糊", "发散"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            SettingsDropdown(
                options = FloatingLyricShadow.blursDp,
                current = style.shadowBlurDp,
                label = FloatingLyricShadow::blurLabel,
                onSelect = { blur -> update { it.copy(shadowBlurDp = blur) } }
            )
        },
        rowEntry(
            "desktopLyricShadowColor", SettingsCategory.Interface, "阴影颜色",
            subtitle = "白色阴影在深色背景上呈发光效果",
            keywords = listOf("歌词", "阴影", "颜色", "发光"),
            group = DESKTOP_LYRIC_GROUP
        ) {
            LyricColorDropdown(FloatingLyricShadow.colors, style.shadowColor) { hex -> update { it.copy(shadowColor = hex) } }
        }
    )
}

@Composable
private fun LyricColorDropdown(options: List<FloatingLyricColorOption>, current: String, onSelect: (String) -> Unit) {
    SettingsDropdown(
        options = options.map { it.hex },
        current = current,
        label = { FloatingLyricPalette.labelOf(it, options) },
        onSelect = onSelect,
        leading = { hex -> ColorSwatch(hex) }
    )
}

// 纯黑或纯白色块与菜单底色相近时看不清，统一描一圈边
@Composable
private fun ColorSwatch(hex: String) {
    Box(
        Modifier.size(14.dp).clip(CircleShape)
            .border(1.dp, DesktopColors.Overlay.copy(alpha = 0.3f), CircleShape)
            .background(Color((FloatingLyricPalette.parseArgb(hex) ?: 0xFFFFFFFFL).toInt()))
    )
}

@Composable
internal fun settingsEntries(
    common: CommonSettingsViewModel,
    desktop: DesktopSettingsViewModel,
    lxPlugins: LxPluginSettingsViewModel,
    plugins: PluginRepository,
    updateChecker: UpdateChecker,
    localLibrary: LocalLibraryRepository,
    downloadScanner: DesktopDownloadFolderScanner,
    lanLink: LanLinkDesktopHost,
    userPreferences: UserPreferences? = null,
    accountSwitcher: AccountSwitcher? = null,
    onOpenNeteaseLogin: (addAccount: Boolean) -> Unit = {},
    onOpenKugouLogin: (addAccount: Boolean) -> Unit = {}
): List<SettingsEntry> {
    val navigator = LocalDesktopNavigator.current
    val scope = rememberCoroutineScope()

    val neteaseAccounts by (userPreferences?.accountsOf(MusicPlatform.NETEASE) ?: flowOf(emptyList()))
        .collectAsState(initial = emptyList())
    val activeNetease by (userPreferences?.activeAccountOf(MusicPlatform.NETEASE) ?: flowOf(null))
        .collectAsState(initial = null)
    val kugouAccounts by (userPreferences?.accountsOf(MusicPlatform.KUGOU) ?: flowOf(emptyList()))
        .collectAsState(initial = emptyList())
    val activeKugou by (userPreferences?.activeAccountOf(MusicPlatform.KUGOU) ?: flowOf(null))
        .collectAsState(initial = null)
    val kugouPlatformEnabled by common.kugouPlatformEnabled.collectAsState()
    val kugouClientMode by common.kugouClientMode.collectAsState()

    val quality by common.wifiQuality.collectAsState()
    val downloadFallbackHighestQuality by common.downloadFallbackHighestQuality.collectAsState()
    val autoPlayOnStartup by common.autoPlayOnStartup.collectAsState()
    val previousRestartsTrack by common.previousRestartsTrack.collectAsState()
    val searchAggregationEnabled by common.searchAggregationEnabled.collectAsState()
    val searchDefaultKeywordEnabled by common.searchDefaultKeywordEnabled.collectAsState()
    val hotSearchEnabled by common.hotSearchEnabled.collectAsState()
    val playlistTagsEnabled by common.playlistTagsEnabled.collectAsState()
    val searchSuggestionEnabled by common.searchSuggestionEnabled.collectAsState()
    val homeRecentPlayEnabled by common.homeRecentPlayEnabled.collectAsState()
    val showPlaybackQuality by common.showPlaybackQuality.collectAsState()
    val showSongMaxQuality by common.showSongMaxQuality.collectAsState()
    val alwaysShowLikedBadge by common.alwaysShowLikedBadge.collectAsState()
    val lyricFilter by common.lyricFilterConfig.collectAsState()
    val fallbackEnabled by common.fallbackEnabled.collectAsState()
    val communityPriority by common.communityPriority.collectAsState()
    val pluginBeforeOfficial by common.pluginBeforeOfficial.collectAsState()
    val unmServerUrl by common.unmServerUrl.collectAsState()
    val unmRemoteFallbackEnabled by common.unmRemoteFallbackEnabled.collectAsState()
    val unmAutoMatch by common.unmAutoMatch.collectAsState()
    val showDesktopLyric by common.showDesktopLrc.collectAsState()
    val clipboardLinkEnabled by common.clipboardLinkEnabled.collectAsState()
    val useRealIp by common.useRealIp.collectAsState()
    val realIpValue by common.realIpValue.collectAsState()
    val lanLinkEnabled by common.lanLinkEnabled.collectAsState()
    val lanLinkPlaybackMode by common.lanLinkPlaybackMode.collectAsState()
    val lanLinkConnectedDevice by lanLink.connectedDevice.collectAsState()
    val lanLinkSyncState by lanLink.syncState.collectAsState()
    val lanLinkSyncMessage by lanLink.syncStatusMessage.collectAsState()
    val lanLinkPairedDevices by lanLink.pairedDevices.collectAsState()
    val lanLinkPairingDisplay by lanLink.pairingDisplay.collectAsState()
    val logLevelName by common.logLevel.collectAsState()
    val logBytes by desktop.logBytes.collectAsState()
    val cacheMaxSize by common.audioCacheMaxSize.collectAsState()
    val cacheUsage by desktop.cacheUsage.collectAsState()
    val cacheDir by desktop.cacheDir.collectAsState()
    val relocation by desktop.relocation.collectAsState()
    var confirmClearCache by remember { mutableStateOf(false) }
    val crossfadeEnabled by common.crossfadeEnabled.collectAsState()
    val crossfadeDurationMs by common.crossfadeDurationMs.collectAsState()
    val smartCrossfadeEnabled by common.smartCrossfadeEnabled.collectAsState()
    val loudnessNormalizationEnabled by common.loudnessNormalizationEnabled.collectAsState()
    val exclusiveOutput by common.exclusiveOutput.collectAsState()
    val uiScalePercent by common.uiScalePercent.collectAsState()
    val uiAnimationsEnabled by common.uiAnimationsEnabled.collectAsState()
    val themeSettings by common.themeSettings.collectAsState()
    val appLanguage by common.appLanguage.collectAsState()
    val downloadFolder by common.downloadFolderUri.collectAsState()
    val downloadLyrics by common.downloadLyricsEnabled.collectAsState()
    val downloadScanning by downloadScanner.scanning.collectAsState()
    val localData by localLibrary.data.collectAsState()
    val localScan by localLibrary.scanState.collectAsState()
    val localLoadFailed by localLibrary.loadFailed.collectAsState()
    val defaultPlaylistPrivate by common.defaultPlaylistPrivate.collectAsState()
    val cardLayout by common.fullPlayerCardLayout.collectAsState()
    val playerButtonLayout by common.playerButtonLayout.collectAsState()
    val closeAction by desktop.closeAction.collectAsState()
    val renderBackend by desktop.renderBackend.collectAsState()
    val lyricStyle by desktop.desktopLyricStyle.collectAsState()
    val lyricLocked by desktop.desktopLyricLocked.collectAsState()
    val miniPlayerStyle by desktop.miniPlayerStyle.collectAsState()
    val miniPlayerOnTop by desktop.miniPlayerAlwaysOnTop.collectAsState()
    val miniLyric by desktop.miniLyricSettings.collectAsState()
    val libraryShortcuts by desktop.libraryShortcuts.collectAsState()
    val titleBarLayout by desktop.titleBarLayout.collectAsState()
    val mediaKeysEnabled by desktop.mediaKeysEnabled.collectAsState()
    val hotkeyMap by desktop.hotkeyMap.collectAsState()
    val failedHotkeys by desktop.failedHotkeys.collectAsState()
    val mediaSessionAvailable by desktop.mediaSessionAvailable.collectAsState()
    val autoCheckUpdate by common.autoCheckUpdateEnabled.collectAsState()
    val allowPrerelease by common.allowPrereleaseChannel.collectAsState()
    val availableUpdate by updateChecker.availableUpdate.collectAsState()

    val customDownloadFolder = downloadFolder?.takeIf { it.isNotBlank() }
    val cacheDirSubtitle = relocation?.let { "正在迁移缓存：${formatFileSize(it.copiedBytes)} / ${formatFileSize(it.totalBytes)}" }
        ?: (cacheDir.root.absolutePath + if (cacheDir.pendingRestart) "（重启后生效）" else "")
    val cacheUsageSubtitle = "${formatFileSize(cacheUsage.total)}（歌曲 ${formatFileSize(cacheUsage.audio)} · 图片 ${formatFileSize(cacheUsage.image)} · " +
        "歌词 ${formatFileSize(cacheUsage.lyrics)} · 离线数据 ${formatFileSize(cacheUsage.metadata)}）"
    val unmServerSubtitle = unmServerUrl.ifBlank { "未配置" }
    val cardLayoutSubtitle = "拖动调整信息卡片的顺序，关闭开关可隐藏对应卡片"
    val titleBarButtonsSubtitle = "拖动调整同区域顺序，下拉切换位置，开关控制显隐（也可在标题栏右键自定义）"
    val libraryShortcutsSubtitle = "拖动调整快捷入口顺序，开关控制侧栏显示（也可右键侧栏快捷入口区快速勾选）"

    return buildList {
        if (userPreferences != null) {
            add(
                SettingsEntry(
                    key = "accountNeteaseList",
                    category = SettingsCategory.Account,
                    title = "网易云音乐账号",
                    keywords = listOf("账号", "网易云", "切换", "退出", "登录"),
                    group = "网易云音乐"
                ) {
                    MultiPlatformAccountListSection(
                        title = "已登录网易云账号",
                        emptyText = "尚未登录网易云音乐账号",
                        accounts = neteaseAccounts,
                        activeAccountId = activeNetease?.accountId,
                        addButtonText = if (neteaseAccounts.isEmpty()) "登录网易云" else "添加网易云帐号",
                        canAddAccount = neteaseAccounts.size < UserPreferences.MAX_ACCOUNTS,
                        onAddAccount = { onOpenNeteaseLogin(neteaseAccounts.isNotEmpty()) },
                        onSwitch = { account ->
                            val switcher = accountSwitcher ?: return@MultiPlatformAccountListSection
                            scope.launch {
                                val name = account.nickname.ifBlank { account.effectivePlatformUid }
                                if (switcher.switchToAccount(account.accountId)) {
                                    navigator.showMessage("已切换网易云账号至 $name")
                                }
                            }
                        },
                        onLogout = { account ->
                            val switcher = accountSwitcher ?: return@MultiPlatformAccountListSection
                            scope.launch {
                                val name = account.nickname.ifBlank { account.effectivePlatformUid }
                                switcher.logout(account.accountId)
                                navigator.showMessage("已退出网易云账号 $name")
                            }
                        }
                    )
                }
            )
            add(
                SettingsEntry(
                    key = "accountKugouList",
                    category = SettingsCategory.Account,
                    title = "酷狗音乐账号",
                    keywords = listOf("账号", "酷狗", "kugou", "vip", "切换", "退出", "登录"),
                    group = "酷狗音乐"
                ) {
                    MultiPlatformAccountListSection(
                        title = "已登录酷狗账号",
                        emptyText = "尚未登录酷狗音乐账号，登录后可使用酷狗收藏与 VIP 音源解析",
                        accounts = kugouAccounts,
                        activeAccountId = activeKugou?.accountId,
                        addButtonText = if (kugouAccounts.isEmpty()) "登录酷狗音乐" else "添加酷狗帐号",
                        canAddAccount = kugouAccounts.size < UserPreferences.MAX_ACCOUNTS,
                        onAddAccount = { onOpenKugouLogin(kugouAccounts.isNotEmpty()) },
                        onSwitch = { account ->
                            val switcher = accountSwitcher ?: return@MultiPlatformAccountListSection
                            scope.launch {
                                val name = account.nickname.ifBlank { account.effectivePlatformUid }
                                if (switcher.switchToAccount(account.accountId)) {
                                    navigator.showMessage("已切换酷狗账号至 $name")
                                }
                            }
                        },
                        onLogout = { account ->
                            val switcher = accountSwitcher ?: return@MultiPlatformAccountListSection
                            scope.launch {
                                val name = account.nickname.ifBlank { account.effectivePlatformUid }
                                switcher.logout(account.accountId)
                                navigator.showMessage("已退出酷狗账号 $name")
                            }
                        }
                    )
                }
            )
        }
        add(
            rowEntry(
                key = "kugouPlatformEnabled",
                category = SettingsCategory.Account,
                title = "启用酷狗音乐平台",
                subtitle = "关闭后搜索与播放降级将跳过酷狗音乐源，已保存账号保留在本地",
                keywords = listOf("酷狗", "kugou", "启用", "开关", "平台"),
                group = "酷狗平台配置"
            ) {
                SettingSwitch(kugouPlatformEnabled, onChange = common::updateKugouPlatformEnabled)
            }
        )
        add(
            rowEntry(
                key = "kugouClientMode",
                category = SettingsCategory.Account,
                title = "酷狗客户端模式",
                subtitle = "切换酷狗概念版（LITE）或正式版（STANDARD）协议身份",
                keywords = listOf("酷狗", "kugou", "概念版", "正式版", "lite", "standard", "客户端"),
                group = "酷狗平台配置"
            ) {
                SettingsDropdown(
                    options = KugouClientMode.entries,
                    current = kugouClientMode,
                    label = ::kugouClientModeLabel,
                    onSelect = common::updateKugouClientMode,
                    menuWidth = 200.dp
                )
            }
        )
        add(
            rowEntry(
                "autoPlayOnStartup", SettingsCategory.Playback, "启动时自动播放",
                subtitle = "打开应用时自动恢复上次播放的歌曲并淡入音量",
                keywords = listOf("启动", "自动播放", "恢复", "淡入")
            ) {
                SettingSwitch(autoPlayOnStartup, onChange = common::updateAutoPlayOnStartup)
            }
        )
        add(
            rowEntry(
                "previousRestartsTrack", SettingsCategory.Playback, "上一首先回到本曲开头",
                subtitle = "播放超过 3 秒时，点上一首先从头播放本曲，再点一次才切到上一首",
                keywords = listOf("上一首", "从头", "重播", "开头")
            ) {
                SettingSwitch(previousRestartsTrack, onChange = common::updatePreviousRestartsTrack)
            }
        )
        add(
            rowEntry(
                "quality", SettingsCategory.Playback, "在线播放音质",
                keywords = listOf("音质", "码率", "无损", "flac", "hi-res", "母带")
            ) {
                SettingsDropdown(
                    options = DOWNLOAD_QUALITY_LEVELS,
                    current = quality,
                    label = ::getQualityDisplayName,
                    onSelect = common::updateWifiQuality
                )
            }
        )
        add(
            rowEntry(
                "playbackQuality", SettingsCategory.Playback, "显示实际音质",
                subtitle = "在播放栏显示当前曲目的实际采样率/码率，悬停或点击查看详情",
                keywords = listOf("音质", "采样率", "码率", "位深", "播放栏", "标签")
            ) {
                SettingSwitch(showPlaybackQuality, onChange = common::updateShowPlaybackQuality)
            }
        )
        add(
            rowEntry(
                "songMaxQuality", SettingsCategory.Playback, "显示歌曲最高音质",
                subtitle = "在歌曲列表的歌手名前标出该歌曲可用的最高音质",
                keywords = listOf("音质", "徽标", "无损", "hi-res", "母带")
            ) {
                SettingSwitch(showSongMaxQuality, onChange = common::updateShowSongMaxQuality)
            }
        )
        add(
            rowEntry(
                "loudnessNormalization", SettingsCategory.Playback, "音量平衡（实验性）",
                subtitle = "按每首歌的响度统一音量",
                keywords = listOf("音量", "响度", "均衡", "replaygain")
            ) {
                SettingSwitch(loudnessNormalizationEnabled, onChange = common::updateLoudnessNormalizationEnabled)
            }
        )
        add(
            rowEntry(
                "crossfade", SettingsCategory.Playback, "歌曲淡入淡出",
                subtitle = "自动切歌时前后两首交叉淡化，手动切歌不受影响",
                keywords = listOf("交叉淡化", "切歌", "过渡")
            ) {
                SettingSwitch(crossfadeEnabled, onChange = common::updateCrossfadeEnabled)
            }
        )
        if (crossfadeEnabled) {
            add(
                rowEntry("crossfadeDuration", SettingsCategory.Playback, "淡化时长", keywords = listOf("淡入淡出", "秒")) {
                    SettingsDropdown(
                        options = CrossfadeDurationOptionsMs,
                        current = CrossfadePolicy.normalizeDurationMs(crossfadeDurationMs),
                        label = ::formatSeconds,
                        onSelect = common::updateCrossfadeDurationMs
                    )
                }
            )
            add(
                rowEntry(
                    "smartCrossfade", SettingsCategory.Playback, "智能过渡（实验性）",
                    subtitle = "跳过歌曲首尾的静音段",
                    keywords = listOf("淡入淡出", "静音")
                ) {
                    SettingSwitch(smartCrossfadeEnabled, onChange = common::updateSmartCrossfadeEnabled)
                }
            )
        }
        add(
            rowEntry(
                "exclusiveOutput", SettingsCategory.Playback, "独占输出",
                subtitle = "绕过系统混音直接输出到设备，播放期间其他应用没有声音；开启后会关闭歌曲淡入淡出，也无法识别系统声音",
                keywords = listOf("独占", "wasapi", "usb", "dac", "bit-perfect", "位完美", "采样率")
            ) {
                SettingSwitch(exclusiveOutput, onChange = common::updateExclusiveOutput)
            }
        )
        add(
            rowEntry(
                "playerButtons", SettingsCategory.Playback, "播放页按钮",
                subtitle = "左侧：${playerButtonLayout.leftSlot.title} · 右侧：${playerButtonLayout.rightSlot.title}",
                keywords = listOf("播放栏", "播控", "按钮", "槽位", "心动", "自定义")
            ) {
                var editing by remember { mutableStateOf(false) }
                SettingsActionButton("自定义", onClick = { editing = true })
                if (editing) {
                    PlayerButtonsDialog(
                        current = playerButtonLayout,
                        onSave = common::updatePlayerButtonLayout,
                        onDismiss = { editing = false }
                    )
                }
            }
        )

        add(
            rowEntry(
                "searchAggregation", SettingsCategory.Source, "多平台聚合搜索",
                subtitle = "在搜索结果页提供酷狗、酷我、QQ 音乐的平台标签，切换后才会发起搜索；播放通过换源插件解析",
                keywords = listOf("搜索", "酷狗", "酷我", "qq", "平台")
            ) {
                SettingSwitch(searchAggregationEnabled, onChange = common::updateSearchAggregationEnabled)
            }
        )
        add(
            rowEntry(
                "fallback", SettingsCategory.Source, "无版权/VIP 自动换源",
                subtitle = "官方网易云音源不可用或仅为试听时，自动从可用音源解析完整播放直链",
                keywords = listOf("换源", "版权", "vip", "试听", "音源")
            ) {
                SettingSwitch(fallbackEnabled, onChange = common::updateFallbackEnabled)
            }
        )
        if (fallbackEnabled) {
            add(
                rowEntry(
                    "communityPriority", SettingsCategory.Source, "社区源优先",
                    subtitle = "开启后优先尝试通过 LX 插件脚本解析，失败后 fallback 到远程 UNM 服务；关闭则先尝试远程 UNM",
                    keywords = listOf("lx", "unm", "插件", "换源")
                ) {
                    SettingSwitch(communityPriority, onChange = common::updateCommunityPriority)
                }
            )
            add(
                rowEntry(
                    "pluginBeforeOfficial", SettingsCategory.Source, "插件优先于官方音源",
                    subtitle = "开启后每首歌先由社区源插件解析，未命中再用官方链接。插件音质可能低于官方，没有响度均衡，可能匹配到其他版本，起播也会变慢",
                    keywords = listOf("lx", "插件", "官方", "优先", "换源", "vip")
                ) {
                    SettingSwitch(pluginBeforeOfficial, onChange = common::updatePluginBeforeOfficial)
                }
            )
        }
        add(
            SettingsEntry(
                key = "lxPlugins",
                category = SettingsCategory.Source,
                title = "社区源（LX）插件",
                subtitle = "启用开关、插件列表与脚本导入",
                keywords = listOf("lx", "洛雪", "插件", "脚本", "导入", "社区源", "js")
            ) {
                Column(Modifier.fillMaxWidth()) {
                    LxPluginSection(lxPlugins)
                }
            }
        )
        add(
            rowEntry(
                "unmRemote", SettingsCategory.Source, "启用远程 UNM 服务",
                subtitle = "向远程自建或第三方的 UNM（UnblockNeteaseMusic）服务器请求音频直链",
                keywords = listOf("unm", "远程", "换源", "服务器")
            ) {
                SettingSwitch(unmRemoteFallbackEnabled, onChange = common::updateUnmRemoteFallbackEnabled)
            }
        )
        if (unmRemoteFallbackEnabled) {
            add(
                rowEntry(
                    "unmServer", SettingsCategory.Source, "远程服务接口 (Base URL)",
                    subtitle = unmServerSubtitle,
                    keywords = listOf("unm", "地址", "url", "接口")
                ) {
                    DesktopServerUrlInput(
                        currentUrl = unmServerUrl,
                        onSave = common::updateUnmServerUrl,
                        onReset = common::resetUnmServerUrl
                    )
                }
            )
            add(
                rowEntry(
                    "unmAutoMatch", SettingsCategory.Source, "服务端自动选择模式",
                    subtitle = "由服务端自动轮询最优源匹配",
                    keywords = listOf("unm", "自动", "匹配")
                ) {
                    SettingSwitch(unmAutoMatch, onChange = common::updateUnmAutoMatch)
                }
            )
        }

        add(
            rowEntry(
                "cacheLimit", SettingsCategory.Storage, "缓存容量上限",
                subtitle = "歌曲、图片、歌词与离线数据合计，超出后淘汰最久未使用的缓存",
                keywords = listOf("缓存", "空间", "容量", "淘汰"),
                group = "缓存"
            ) {
                SettingsDropdown(
                    options = CacheLimits.options,
                    current = CacheLimits.normalize(cacheMaxSize),
                    label = ::cacheLimitLabel,
                    onSelect = { size ->
                        common.updateAudioCacheMaxSize(size)
                        desktop.enforceCacheLimit(size)
                    }
                )
            }
        )
        add(
            SettingsEntry(
                key = "cacheDir",
                category = SettingsCategory.Storage,
                title = "缓存目录",
                subtitle = cacheDirSubtitle,
                keywords = listOf("缓存", "位置", "路径", "迁移", "文件夹"),
                group = "缓存"
            ) {
                Column {
                    SettingRow("缓存目录", cacheDirSubtitle) {
                        Row(horizontalArrangement = ActionSpacing, verticalAlignment = Alignment.CenterVertically) {
                            if (relocation != null) {
                                SettingsActionButton("取消迁移", onClick = desktop::cancelRelocation)
                            } else {
                                if (cacheDir.isCustom) {
                                    SettingsActionButton("恢复默认", onClick = { desktop.changeCacheDir(null) })
                                }
                                SettingsActionButton("更改", onClick = {
                                    scope.launch {
                                        val initial = cacheDir.root.parentFile ?: cacheDir.root
                                        chooseDirectory(initial, "选择缓存目录")?.let(desktop::changeCacheDir)
                                    }
                                })
                            }
                        }
                    }
                    relocation?.let { progress ->
                        LinearProgressIndicator(
                            progress = { progress.fraction },
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = DesktopColors.AccentText,
                            trackColor = DesktopColors.SurfaceLight
                        )
                    }
                }
            }
        )
        add(
            SettingsEntry(
                key = "cacheUsage",
                category = SettingsCategory.Storage,
                title = "已用空间",
                subtitle = cacheUsageSubtitle,
                keywords = listOf("缓存", "清除", "清理", "歌曲", "图片", "歌词", "离线数据"),
                group = "缓存"
            ) {
                Column {
                    SettingRow("已用空间", cacheUsageSubtitle) {
                        SettingsActionButton("清除缓存", onClick = { confirmClearCache = true }, danger = true)
                    }
                    if (confirmClearCache) {
                        ClearCacheDialog(
                            onConfirm = {
                                confirmClearCache = false
                                desktop.clearCaches()
                            },
                            onDismiss = { confirmClearCache = false }
                        )
                    }
                }
            }
        )
        add(
            rowEntry(
                "downloadDir", SettingsCategory.Storage, "下载目录",
                subtitle = customDownloadFolder ?: desktop.defaultDownloadDir.absolutePath,
                keywords = listOf("下载", "位置", "路径", "文件夹"),
                group = "下载"
            ) {
                Row(horizontalArrangement = ActionSpacing, verticalAlignment = Alignment.CenterVertically) {
                    if (customDownloadFolder != null) {
                        SettingsActionButton("恢复默认", onClick = { common.updateDownloadFolderUri(null) })
                    }
                    SettingsActionButton("更改", onClick = {
                        scope.launch {
                            val initial = File(customDownloadFolder ?: desktop.defaultDownloadDir.absolutePath)
                            chooseDirectory(initial, "选择下载目录")?.let { common.updateDownloadFolderUri(it.absolutePath) }
                        }
                    })
                }
            }
        )
        add(
            rowEntry(
                "recognizeDownloads", SettingsCategory.Storage, "识别已下载歌曲",
                subtitle = if (downloadScanning) "正在扫描…" else "扫描之前的下载目录，已有歌曲不再重复下载",
                keywords = listOf("下载", "扫描", "本地", "重装", "已有文件", "重复下载"),
                group = "下载"
            ) {
                SettingsActionButton("选择目录", enabled = !downloadScanning, onClick = {
                    scope.launch {
                        val initial = File(customDownloadFolder ?: desktop.defaultDownloadDir.absolutePath)
                        val folder = chooseDirectory(initial, "选择要扫描的下载目录") ?: return@launch
                        downloadScanner.launchScan(folder) { count ->
                            val message = when {
                                count == null -> "无法读取该目录"
                                count == 0 -> "该目录下没有找到音频文件"
                                else -> "已扫描 $count 个音频文件，打开歌单或下载时会自动识别"
                            }
                            // 回调在 IO 线程，提示切回界面线程
                            scope.launch { navigator.showMessage(message) }
                        }
                    }
                })
            }
        )
        add(
            rowEntry(
                "downloadLyrics", SettingsCategory.Storage, "内嵌歌词",
                subtitle = "下载时把歌词写入音频文件的标签",
                keywords = listOf("下载", "歌词", "标签", "tag"),
                group = "下载"
            ) {
                SettingSwitch(downloadLyrics, onChange = common::updateDownloadLyricsEnabled)
            }
        )
        add(
            rowEntry(
                "downloadFallbackHighestQuality", SettingsCategory.Storage, "无目标音质时自动下载最高可用音质",
                subtitle = "开启后，若媒体没有所选音质（如无损），自动下载接口实际可用的最高音质",
                keywords = listOf("下载", "音质", "无损", "降级", "自动"),
                group = "下载"
            ) {
                SettingSwitch(downloadFallbackHighestQuality, onChange = common::updateDownloadFallbackHighestQuality)
            }
        )
        add(
            rowEntry(
                "playlistPrivate", SettingsCategory.Storage, "新建歌单默认设为隐私",
                subtitle = "创建歌单对话框中的隐私开关以此为初始值",
                keywords = listOf("歌单", "隐私", "新建"),
                group = "歌单"
            ) {
                SettingSwitch(defaultPlaylistPrivate, onChange = common::updateDefaultPlaylistPrivate)
            }
        )
        addAll(localMusicEntries(localLibrary, localData.filter, localScan, localLoadFailed, scope))

        add(
            rowEntry(
                "language", SettingsCategory.Interface, S.settings.languageTitle,
                keywords = listOf("语言", "language", "English", "中文", "多语言")
            ) {
                val languageSystem = S.settings.languageSystem
                val languageZhCn = S.settings.languageZhCn
                val languageEn = S.settings.languageEn
                SettingsDropdown(
                    options = AppLanguage.entries,
                    current = appLanguage,
                    label = { language ->
                        when (language) {
                            AppLanguage.SYSTEM -> languageSystem
                            AppLanguage.ZH_CN -> languageZhCn
                            AppLanguage.EN -> languageEn
                        }
                    },
                    onSelect = common::setAppLanguage
                )
            }
        )
        add(
            SettingsEntry(
                key = "theme",
                category = SettingsCategory.Interface,
                title = "主题（实验性）",
                subtitle = "切换深浅模式与主色，立即生效",
                keywords = listOf("主题", "外观", "深色", "浅色", "暗色", "亮色", "夜间", "跟随系统", "颜色", "主色", "强调色", "配色")
            ) {
                ThemeSetting(
                    settings = themeSettings,
                    onModeChange = common::updateThemeMode,
                    onAccentChange = common::updateThemeAccent,
                    onCustomColorChange = common::updateThemeCustomColor,
                )
            }
        )
        add(
            SettingsEntry(
                key = "skin",
                category = SettingsCategory.Interface,
                title = "皮肤（实验性）",
                subtitle = "导入皮肤包，更换配色、背景图与样式",
                keywords = listOf("皮肤", "主题", "外观", "背景", "背景图", "壁纸", "导入", "导出", "配色")
            ) {
                SkinSetting(settings = themeSettings, repository = common.skins)
            }
        )
        add(
            SettingsEntry(
                key = "font",
                category = SettingsCategory.Interface,
                title = "字体",
                subtitle = "设置全局、标题、歌词与数字字体，支持导入 .ttf / .otf",
                keywords = listOf("字体", "外观", "字号", "歌词字体", "数字", "等宽", "导入")
            ) {
                val koin = remember { org.koin.mp.KoinPlatform.getKoin() }
                FontSetting(
                    fontStore = remember { koin.get() },
                    fontRepository = remember { koin.get() },
                    settingsPreferences = remember { koin.get() }
                )
            }
        )
        add(
            rowEntry(
                "homeRecentPlay", SettingsCategory.Interface, "首页最近播放",
                subtitle = "在首页顶部显示最近播放的歌单与专辑",
                keywords = listOf("首页", "主页", "最近播放", "精简", "隐藏"),
                group = SIMPLIFY_GROUP
            ) {
                SettingSwitch(homeRecentPlayEnabled, onChange = common::updateHomeRecentPlayEnabled)
            }
        )
        add(
            rowEntry(
                "searchDefaultKeyword", SettingsCategory.Interface, "搜索框推荐词",
                subtitle = "搜索框为空时显示网易云推荐的关键词，关闭后显示固定提示",
                keywords = listOf("搜索", "推荐", "关键词", "默认", "占位", "精简"),
                group = SIMPLIFY_GROUP
            ) {
                SettingSwitch(searchDefaultKeywordEnabled, onChange = common::updateSearchDefaultKeywordEnabled)
            }
        )
        add(
            rowEntry(
                "hotSearch", SettingsCategory.Interface, "热搜榜",
                subtitle = "在浏览页显示网易云热搜榜",
                keywords = listOf("搜索", "热搜", "排行", "推荐", "精简"),
                group = SIMPLIFY_GROUP
            ) {
                SettingSwitch(hotSearchEnabled, onChange = common::updateHotSearchEnabled)
            }
        )
        add(
            rowEntry(
                "playlistTags", SettingsCategory.Interface, "歌单分类",
                subtitle = "在浏览页显示歌单分类",
                keywords = listOf("搜索", "浏览", "歌单", "分类", "标签", "精简"),
                group = SIMPLIFY_GROUP
            ) {
                SettingSwitch(playlistTagsEnabled, onChange = common::updatePlaylistTagsEnabled)
            }
        )
        add(
            rowEntry(
                "searchSuggestion", SettingsCategory.Interface, "搜索联想",
                subtitle = "输入时显示联想词与匹配的歌曲、歌手、专辑，不影响搜索历史",
                keywords = listOf("搜索", "联想", "建议", "补全", "下拉", "精简"),
                group = SIMPLIFY_GROUP
            ) {
                SettingSwitch(searchSuggestionEnabled, onChange = common::updateSearchSuggestionEnabled)
            }
        )
        add(
            SettingsEntry(
                key = "plugins",
                category = SettingsCategory.Plugins,
                title = "插件（实验性）",
                subtitle = "导入插件包，扩展播放器布局、页面、音源与歌词源",
                keywords = listOf("插件", "扩展", "脚本", "导入", "导出", "布局", "音源", "歌词源")
            ) {
                PluginSetting(plugins)
            }
        )
        add(
            rowEntry(
                "lyricFilter", SettingsCategory.Interface, "歌词过滤",
                subtitle = "去掉歌词开头和结尾的作词、作曲、版权声明等信息行，修改后从下一首歌生效",
                keywords = listOf("歌词", "过滤", "屏蔽", "作词", "作曲", "版权", "正则", "关键词"),
                group = LYRIC_FILTER_GROUP
            ) {
                var editing by remember { mutableStateOf(false) }
                Row(horizontalArrangement = ActionSpacing, verticalAlignment = Alignment.CenterVertically) {
                    SettingsActionButton("编辑规则", onClick = { editing = true })
                    SettingSwitch(lyricFilter.enabled, onChange = common::updateLyricFilterEnabled)
                }
                if (editing) {
                    LyricFilterDialog(
                        rules = lyricFilter.rules,
                        onSave = common::updateLyricFilterRules,
                        onDismiss = { editing = false }
                    )
                }
            }
        )
        if (lyricFilter.enabled) {
            add(
                rowEntry(
                    "lyricFilterAmll", SettingsCategory.Interface, "过滤 AMLL 歌词",
                    subtitle = "AMLL 歌词库要求不含作词、作曲等内容，一般无需开启",
                    keywords = listOf("歌词", "过滤", "amll", "ttml"),
                    group = LYRIC_FILTER_GROUP
                ) {
                    SettingSwitch(lyricFilter.filterAmll, onChange = common::updateLyricFilterAmll)
                }
            )
            add(
                rowEntry(
                    "lyricFilterLocal", SettingsCategory.Interface, "过滤本地歌词",
                    subtitle = "本地歌曲内嵌或同名文件中的歌词",
                    keywords = listOf("歌词", "过滤", "本地"),
                    group = LYRIC_FILTER_GROUP
                ) {
                    SettingSwitch(lyricFilter.filterLocal, onChange = common::updateLyricFilterLocal)
                }
            )
        }
        add(
            rowEntry(
                "desktopLyric", SettingsCategory.Interface, "显示桌面歌词",
                keywords = listOf("歌词", "桌面", "悬浮"),
                group = DESKTOP_LYRIC_GROUP
            ) {
                SettingSwitch(showDesktopLyric, onChange = common::updateShowDesktopLrc)
            }
        )
        if (showDesktopLyric) addAll(desktopLyricEntries(lyricStyle, lyricLocked, desktop))
        add(
            rowEntry(
                "miniPlayerStyle", SettingsCategory.Interface, "默认样式",
                subtitle = "悬停迷你播放器时也可点右上角按钮切换",
                keywords = listOf("迷你", "小窗", "样式", "横条", "方卡", "歌词卡"),
                group = MINI_PLAYER_GROUP
            ) {
                SettingsDropdown(
                    options = MiniPlayerStyle.entries,
                    current = miniPlayerStyle,
                    label = { it.label },
                    onSelect = desktop::updateMiniPlayerStyle
                )
            }
        )
        add(
            rowEntry(
                "miniPlayerAlwaysOnTop", SettingsCategory.Interface, "始终置顶",
                keywords = listOf("迷你", "小窗", "置顶"),
                group = MINI_PLAYER_GROUP
            ) {
                SettingSwitch(miniPlayerOnTop, onChange = desktop::updateMiniPlayerAlwaysOnTop)
            }
        )
        addAll(miniLyricEntries(miniLyric, desktop))
        add(
            SettingsEntry(
                key = "titleBarButtons",
                category = SettingsCategory.Interface,
                title = "标题栏按钮",
                subtitle = titleBarButtonsSubtitle,
                keywords = TitleBarButton.entries.map { it.title } + listOf("标题栏", "顶部", "按钮", "排序", "显示", "隐藏", "编辑")
            ) {
                TitleBarButtonsSettingRow(titleBarLayout, titleBarButtonsSubtitle, desktop::updateTitleBarLayout)
            }
        )
        add(
            SettingsEntry(
                key = "libraryShortcuts",
                category = SettingsCategory.Interface,
                title = "音乐库快捷入口",
                subtitle = libraryShortcutsSubtitle,
                keywords = LibraryShortcut.entries.map { it.title } + listOf("音乐库", "快捷", "入口", "侧栏", "排序", "显示", "隐藏")
            ) {
                LibraryShortcutSettingRow(libraryShortcuts, libraryShortcutsSubtitle, desktop::updateLibraryShortcuts)
            }
        )
        add(
            SettingsEntry(
                key = "cardLayout",
                category = SettingsCategory.Interface,
                title = "正在播放面板信息卡片",
                subtitle = cardLayoutSubtitle,
                keywords = SupportedInfoCards.map { it.title } + listOf("面板", "排序", "显示", "隐藏", "卡片")
            ) {
                val cardSource = LocalPluginCards.current?.source
                val entries by (cardSource?.entries ?: remember { flowOf(emptyList()) }).collectAsState(emptyList())
                CardLayoutSetting(entries, cardLayoutSubtitle) { updated -> scope.launch { cardSource?.save(updated) } }
            }
        )
        add(
            SettingsEntry(
                key = "uiScale",
                category = SettingsCategory.Interface,
                title = "界面缩放",
                subtitle = "整体放大界面，松手后生效",
                keywords = listOf("缩放", "放大", "大小", "dpi", "字体")
            ) {
                UiScaleSetting(uiScalePercent, common::updateUiScalePercent)
            }
        )
        add(
            rowEntry(
                "uiAnimations", SettingsCategory.Interface, "界面过渡动画",
                subtitle = "关闭后切页、面板展开收起等直接切换，不影响歌词滚动",
                keywords = listOf("动画", "过渡", "减少动态", "流畅")
            ) {
                SettingSwitch(uiAnimationsEnabled, onChange = common::updateUiAnimationsEnabled)
            }
        )
        add(
            rowEntry(
                "renderBackend", SettingsCategory.Interface, "渲染方式",
                subtitle = "出现黑屏、闪烁或花屏时可尝试切换，重启后生效",
                keywords = listOf("渲染", "gpu", "显卡", "硬件加速", "黑屏", "闪烁", "directx", "opengl")
            ) {
                SettingsDropdown(
                    options = RenderBackend.entries,
                    current = renderBackend,
                    label = ::renderBackendLabel,
                    onSelect = desktop::updateRenderBackend
                )
            }
        )

        add(
            rowEntry(
                "closeAction", SettingsCategory.System, "关闭主窗口时",
                keywords = listOf("关闭", "托盘", "退出", "最小化")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CloseOption("最小化到托盘", closeAction == CloseAction.TRAY) {
                        desktop.updateCloseAction(CloseAction.TRAY)
                    }
                    CloseOption("直接退出", closeAction == CloseAction.EXIT) {
                        desktop.updateCloseAction(CloseAction.EXIT)
                    }
                }
            }
        )
        add(
            SettingsEntry(
                key = "autoStart",
                category = SettingsCategory.System,
                title = "开机自动启动",
                subtitle = desktop.autoStartUnavailableReason,
                keywords = listOf("开机", "自启", "启动", "登录")
            ) {
                AutoStartRow(desktop)
            }
        )
        add(
            rowEntry(
                "clipboardLink", SettingsCategory.System, "自动识别剪贴板链接",
                subtitle = "切回应用时识别剪贴板中的网易云歌曲、歌单、专辑或歌手链接",
                keywords = listOf("剪贴板", "链接", "分享", "网易云", "识别")
            ) {
                SettingSwitch(clipboardLinkEnabled, onChange = common::updateClipboardLinkEnabled)
            }
        )
        add(
            rowEntry(
                "logLevel", SettingsCategory.System, "日志级别",
                subtitle = "越详细越利于排查问题，立即生效",
                keywords = listOf("日志", "调试", "debug")
            ) {
                SettingsDropdown(
                    options = AppLogger.LogLevel.entries,
                    current = runCatching { AppLogger.LogLevel.valueOf(logLevelName) }.getOrDefault(AppLogger.LogLevel.WARN),
                    label = ::logLevelLabel,
                    onSelect = common::updateLogLevel
                )
            }
        )
        add(
            rowEntry(
                "logFile", SettingsCategory.System, "日志文件",
                subtitle = "${formatFileSize(logBytes)} · ${desktop.logDir.absolutePath}",
                keywords = listOf("日志", "目录", "清除", "清理")
            ) {
                Row(horizontalArrangement = ActionSpacing, verticalAlignment = Alignment.CenterVertically) {
                    SettingsActionButton("打开目录", onClick = {
                        if (!openDirectory(desktop.logDir)) navigator.showMessage("无法打开日志目录")
                    })
                    SettingsActionButton("清除", onClick = desktop::clearLogs, danger = true)
                }
            }
        )
        add(
            rowEntry(
                "useRealIp", SettingsCategory.Network, "使用国内 IP 地址",
                subtitle = "在海外网络下请求可能受限，开启后伪装国内 IP 访问接口",
                keywords = listOf("国内", "ip", "海外", "伪装", "realip", "限制"),
                group = NETWORK_ACCESS_GROUP
            ) {
                SettingSwitch(useRealIp, onChange = common::updateUseRealIp)
            }
        )
        if (useRealIp) {
            add(
                rowEntry(
                    "realIpValue", SettingsCategory.Network, "自定义 IP",
                    subtitle = realIpValue.ifBlank { "未填写，使用随机国内 IP" },
                    keywords = listOf("国内", "ip", "自定义", "伪装"),
                    group = NETWORK_ACCESS_GROUP
                ) {
                    DesktopRealIpInput(currentIp = realIpValue, onSave = common::updateRealIpValue)
                }
            )
        }
        add(
            rowEntry(
                "lanLinkEnabled", SettingsCategory.Network, "局域网联动",
                subtitle = "与同一局域网内的手机端配对，双向同步歌单外部歌曲与外部红心，并可互相遥控播放",
                keywords = listOf("局域网", "联动", "同步", "配对", "手机", "歌单", "红心"),
                group = LAN_LINK_GROUP
            ) {
                SettingSwitch(lanLinkEnabled, onChange = common::updateLanLinkEnabled)
            }
        )
        if (lanLinkEnabled) {
            add(
                SettingsEntry(
                    key = "lanLinkPlaybackMode",
                    category = SettingsCategory.System,
                    title = "联动播放模式",
                    subtitle = "选择多端连接时的播放协作方式，修改后会自动同步到对端",
                    keywords = listOf("局域网", "联动", "播放模式", "单一播放设备", "各自独立播放", "接力", "同步"),
                    group = LAN_LINK_GROUP
                ) {
                    LanLinkPlaybackModeSection(
                        current = lanLinkPlaybackMode,
                        onSelect = common::updateLanLinkPlaybackMode
                    )
                }
            )
            add(
                SettingsEntry(
                    key = "lanLinkStatus",
                    category = SettingsCategory.Network,
                    title = "连接与同步状态",
                    subtitle = lanLinkConnectedDevice?.let { "${it.deviceName} · $lanLinkSyncMessage" } ?: lanLinkSyncMessage,
                    keywords = listOf("局域网", "联动", "配对码", "配对新设备", "同步", "状态"),
                    group = LAN_LINK_GROUP
                ) {
                    val statusSubtitle = lanLinkConnectedDevice?.let { "${it.deviceName} · $lanLinkSyncMessage" } ?: lanLinkSyncMessage
                    val mismatch = lanLinkSyncState == LanLinkSyncState.ACCOUNT_MISMATCH
                    Column {
                        SettingRow(
                            title = "连接与同步状态",
                            subtitle = statusSubtitle,
                            subtitleColor = if (mismatch) DesktopColors.Accent else DesktopColors.TextGray
                        ) {
                            SettingsActionButton("配对新设备", onClick = lanLink::generatePairingCode)
                        }
                        lanLinkPairingDisplay?.let { pairing ->
                            LanLinkPairingDialog(
                                code = pairing.code,
                                remainingSeconds = pairing.remainingSeconds,
                                remainingAttempts = pairing.remainingAttempts,
                                onRefresh = lanLink::generatePairingCode,
                                onDismiss = lanLink::cancelPairingCode
                            )
                        }
                    }
                }
            )
        }
        if (lanLinkEnabled || lanLinkPairedDevices.isNotEmpty()) {
            add(
                SettingsEntry(
                    key = "lanLinkPairedDevices",
                    category = SettingsCategory.Network,
                    title = "已配对设备",
                    subtitle = if (lanLinkPairedDevices.isEmpty()) "暂无已配对手机端设备" else "已配对 ${lanLinkPairedDevices.size} 台设备",
                    keywords = listOf("局域网", "联动", "已配对", "设备", "取消配对"),
                    group = LAN_LINK_GROUP
                ) {
                    LanLinkPairedDevicesSection(
                        devices = lanLinkPairedDevices,
                        connectedDeviceId = lanLinkConnectedDevice?.deviceId,
                        syncMessage = lanLinkSyncMessage,
                        onUnpair = lanLink::unpairDevice
                    )
                }
            )
        }

        if (desktop.hotkeysSupported) {
            add(
                rowEntry(
                    "mediaKeys", SettingsCategory.Hotkeys, "系统媒体控制（媒体键与系统播放卡片）",
                    subtitle = if (mediaSessionAvailable) null else "系统卡片不可用，已改用全局媒体键",
                    keywords = listOf("媒体键", "系统播放", "smtc", "快捷键")
                ) {
                    SettingSwitch(mediaKeysEnabled, onChange = desktop::updateMediaKeysEnabled)
                }
            )
            add(
                SettingsEntry(
                    key = "hotkeys",
                    category = SettingsCategory.Hotkeys,
                    title = "全局热键",
                    subtitle = "点击组合键后按下新的快捷键即可修改",
                    keywords = HotkeyActionLabels + hotkeyMap.values.mapNotNull { it?.label } + listOf("快捷键", "热键", "录制")
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        HotkeyEditor(
                            hotkeyMap = hotkeyMap,
                            failed = failedHotkeys,
                            onPause = desktop::pauseHotkeys,
                            onResume = desktop::resumeHotkeys,
                            onSave = desktop::updateHotkeys
                        )
                    }
                }
            )
        }

        add(
            SettingsEntry(
                key = "appVersion",
                category = SettingsCategory.About,
                title = "当前版本",
                keywords = listOf("版本", "更新", "升级", "version")
            ) {
                val update = availableUpdate
                SettingRow(
                    title = "当前版本",
                    subtitle = update?.let { "${appVersionLabel()} → 发现新版本 ${it.versionName}${if (it.isPrerelease) "（测试版）" else ""}" }
                        ?: appVersionLabel(),
                    subtitleColor = if (update != null) DesktopColors.Accent else DesktopColors.TextGray
                ) {
                    Row(horizontalArrangement = ActionSpacing, verticalAlignment = Alignment.CenterVertically) {
                        if (update != null) SettingsActionButton("查看新版本", onClick = updateChecker::showDialog)
                        SettingsActionButton("检查更新", onClick = { updateChecker.checkForUpdate(manual = true) })
                    }
                }
            }
        )
        add(
            rowEntry(
                "autoCheckUpdate", SettingsCategory.About, "自动检查更新",
                subtitle = "启动应用时后台检查一次更新",
                keywords = listOf("更新", "升级", "自动")
            ) {
                SettingSwitch(autoCheckUpdate, onChange = common::updateAutoCheckUpdateEnabled)
            }
        )
        add(
            rowEntry(
                "allowPrerelease", SettingsCategory.About, "接收测试版更新",
                subtitle = "包含 beta/rc 预览版本，可能不稳定",
                keywords = listOf("更新", "测试版", "预发布", "beta", "rc")
            ) {
                SettingSwitch(allowPrerelease, onChange = common::updateAllowPrereleaseChannel)
            }
        )
        add(
            rowEntry(
                "projectHome", SettingsCategory.About, "项目主页",
                subtitle = UpdateRepository.REPOSITORY_URL,
                keywords = listOf("github", "主页", "反馈", "源码")
            ) {
                SettingsActionButton("打开", onClick = {
                    if (!openInBrowser(UpdateRepository.REPOSITORY_URL)) navigator.showMessage("无法打开浏览器")
                })
            }
        )
        add(
            rowEntry(
                "qqGroup", SettingsCategory.About, "QQ 交流群",
                subtitle = QQ_GROUP,
                keywords = listOf("qq", "群号", "反馈", "加群")
            ) {
                val clipboard = LocalClipboardManager.current
                SettingsActionButton("复制", onClick = {
                    clipboard.setText(AnnotatedString(QQ_GROUP))
                    navigator.showMessage("已复制群号")
                })
            }
        )
        add(
            SettingsEntry(
                key = "openSourceCredits",
                category = SettingsCategory.About,
                title = "特别感谢",
                subtitle = OpenSourceCredits.INTRO,
                keywords = listOf("致谢", "感谢", "开源", "项目") + OpenSourceCredits.all.map { it.name },
                group = "特别感谢"
            ) {
                Text(OpenSourceCredits.INTRO, color = DesktopColors.TextGray, fontSize = 12.sp)
                OpenSourceCredits.all.forEach { credit ->
                    SettingRow(credit.name, credit.description) {
                        SettingsActionButton("打开", onClick = {
                            if (!openInBrowser(credit.url)) navigator.showMessage("无法打开浏览器")
                        })
                    }
                }
            }
        )
    }
}

private const val QQ_GROUP = "331832966"
private const val LOCAL_MUSIC_GROUP = "本地音乐"
private val LocalMinDurationOptions = listOf(0, 30, 60, 90, 120)

private fun localMusicEntries(
    repository: LocalLibraryRepository,
    filter: LocalScanFilter,
    scan: LocalScanState,
    loadFailed: Boolean,
    scope: CoroutineScope
): List<SettingsEntry> {
    val scanSubtitle = when {
        loadFailed -> "本地曲库加载失败，请查看日志"
        scan is LocalScanState.Scanning -> "正在扫描 ${scan.done}/${scan.total}"
        else -> "启动时会自动扫描本地歌单绑定的文件夹"
    }
    val excludedSubtitle = if (filter.excludedFolders.isEmpty()) "扫描文件夹时跳过这些子文件夹" else "已排除 ${filter.excludedFolders.size} 个文件夹"
    return listOf(
        rowEntry(
            "localMinDuration", SettingsCategory.Storage, "忽略短音频",
            subtitle = "扫描文件夹时跳过时长不足的音频，如铃声、提示音",
            keywords = listOf("本地", "扫描", "时长", "过滤"),
            group = LOCAL_MUSIC_GROUP
        ) {
            SettingsDropdown(
                options = LocalMinDurationOptions,
                current = filter.minDurationSec,
                label = { if (it == 0) "不过滤" else "短于 $it 秒" },
                onSelect = { repository.updateFilter(filter.copy(minDurationSec = it)) }
            )
        },
        SettingsEntry(
            key = "localExcludedFolders",
            category = SettingsCategory.Storage,
            title = "排除文件夹",
            subtitle = excludedSubtitle,
            keywords = listOf("本地", "扫描", "排除", "文件夹", "过滤"),
            group = LOCAL_MUSIC_GROUP
        ) {
            Column {
                SettingRow("排除文件夹", excludedSubtitle) {
                    SettingsActionButton("添加", onClick = {
                        scope.launch {
                            chooseDirectory(musicHome, "选择要排除的文件夹")?.let { folder ->
                                repository.updateFilter(filter.copy(excludedFolders = filter.excludedFolders + folder.absolutePath))
                            }
                        }
                    })
                }
                filter.excludedFolders.forEach { folder ->
                    SettingRow(folder, null) {
                        SettingsActionButton("移除", onClick = {
                            repository.updateFilter(filter.copy(excludedFolders = filter.excludedFolders - folder))
                        })
                    }
                }
            }
        },
        rowEntry(
            "localRescan", SettingsCategory.Storage, "重新扫描本地音乐",
            subtitle = scanSubtitle,
            keywords = listOf("本地", "扫描", "刷新"),
            group = LOCAL_MUSIC_GROUP
        ) {
            SettingsActionButton("立即扫描", onClick = repository::rescan, enabled = scan is LocalScanState.Idle)
        }
    )
}

private fun appVersionLabel(): String = when {
    !AppInfo.isRelease -> "开发版本 ${AppInfo.version}"
    AppInfo.isPrerelease -> "Version ${AppInfo.version}（测试版）"
    else -> "Version ${AppInfo.version}"
}

private val HotkeyActionLabels = HotkeyAction.entries.map { it.label }

// 松手后才应用，避免拖动中界面缩放导致滑块在指针下移位
@Composable
private fun UiScaleSetting(percent: Int, onCommit: (Int) -> Unit) {
    var pending by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(percent) { pending = null }
    val shown = pending ?: percent
    val span = UiScale.MAX_PERCENT - UiScale.MIN_PERCENT
    Column(Modifier.padding(vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("界面缩放", color = DesktopColors.TextPrimary, fontSize = 14.sp)
                Text("整体放大界面，松手后生效", color = DesktopColors.TextGray, fontSize = 12.sp)
            }
            Text("$shown%", color = DesktopColors.TextGray, fontSize = 12.sp)
        }
        PlayerSlider(
            value = (shown - UiScale.MIN_PERCENT).toFloat() / span,
            onValueChange = { fraction ->
                pending = UiScale.normalizePercent((UiScale.MIN_PERCENT + fraction * span).roundToInt())
            },
            onValueChangeFinished = { pending?.let(onCommit) },
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

// 卡片列表较长，默认收起只留标题行
@Composable
private fun CardLayoutSetting(
    layout: List<PlayerCardEntry>,
    expandedSubtitle: String,
    onChange: (List<PlayerCardEntry>) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val supported = layout.filter(::isEditableCard)
    val subtitle = if (expanded) {
        expandedSubtitle
    } else {
        "已显示 ${supported.count { it.visible }}/${supported.size} 张，展开可调整顺序与显隐"
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("正在播放面板信息卡片", color = DesktopColors.TextPrimary, fontSize = 14.sp)
                Text(subtitle, color = DesktopColors.TextGray, fontSize = 12.sp)
            }
            Icon(
                if (expanded) MelodiaIcons.ChevronUp else MelodiaIcons.ChevronDown,
                contentDescription = if (expanded) "收起" else "展开",
                tint = DesktopColors.TextGray,
                modifier = Modifier.size(20.dp)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(uiTween(CARD_LAYOUT_EXPAND_MS)) + expandVertically(uiTween(CARD_LAYOUT_EXPAND_MS)),
            exit = fadeOut(uiTween(CARD_LAYOUT_EXPAND_MS)) + shrinkVertically(uiTween(CARD_LAYOUT_EXPAND_MS))
        ) {
            Column {
                Spacer(Modifier.height(8.dp))
                CardLayoutEditor(layout, onChange)
            }
        }
    }
}

// 音乐库快捷入口列表：默认收起，展开可调整顺序与显隐
@Composable
private fun LibraryShortcutSettingRow(
    layout: List<LibraryShortcutSetting>,
    expandedSubtitle: String,
    onChange: (List<LibraryShortcutSetting>) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val subtitle = if (expanded) {
        expandedSubtitle
    } else {
        "已显示 ${layout.count { it.visible }}/${layout.size} 项，展开可调整顺序与显隐"
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("音乐库快捷入口", color = DesktopColors.TextPrimary, fontSize = 14.sp)
                Text(subtitle, color = DesktopColors.TextGray, fontSize = 12.sp)
            }
            Icon(
                if (expanded) MelodiaIcons.ChevronUp else MelodiaIcons.ChevronDown,
                contentDescription = if (expanded) "收起" else "展开",
                tint = DesktopColors.TextGray,
                modifier = Modifier.size(20.dp)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(uiTween(CARD_LAYOUT_EXPAND_MS)) + expandVertically(uiTween(CARD_LAYOUT_EXPAND_MS)),
            exit = fadeOut(uiTween(CARD_LAYOUT_EXPAND_MS)) + shrinkVertically(uiTween(CARD_LAYOUT_EXPAND_MS))
        ) {
            Column {
                Spacer(Modifier.height(8.dp))
                LibraryShortcutEditor(layout, onChange)
            }
        }
    }
}

// 标题栏按钮列表：默认收起，展开可调整顺序、位置与显隐
@Composable
private fun TitleBarButtonsSettingRow(
    layout: TitleBarLayout,
    expandedSubtitle: String,
    onChange: (TitleBarLayout) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val visibleCount = TitleBarButton.entries.count { layout.isVisible(it) }
    val subtitle = if (expanded) {
        expandedSubtitle
    } else {
        "已显示 $visibleCount/${TitleBarButton.entries.size} 项，展开可调整位置与显隐"
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("标题栏按钮", color = DesktopColors.TextPrimary, fontSize = 14.sp)
                Text(subtitle, color = DesktopColors.TextGray, fontSize = 12.sp)
            }
            Icon(
                if (expanded) MelodiaIcons.ChevronUp else MelodiaIcons.ChevronDown,
                contentDescription = if (expanded) "收起" else "展开",
                tint = DesktopColors.TextGray,
                modifier = Modifier.size(20.dp)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(uiTween(CARD_LAYOUT_EXPAND_MS)) + expandVertically(uiTween(CARD_LAYOUT_EXPAND_MS)),
            exit = fadeOut(uiTween(CARD_LAYOUT_EXPAND_MS)) + shrinkVertically(uiTween(CARD_LAYOUT_EXPAND_MS))
        ) {
            Column {
                Spacer(Modifier.height(8.dp))
                TitleBarButtonEditor(layout, onChange)
            }
        }
    }
}

private fun renderBackendLabel(backend: RenderBackend): String = when (backend) {
    RenderBackend.AUTO -> "自动"
    RenderBackend.DIRECT3D -> "DirectX"
    RenderBackend.OPENGL -> "OpenGL"
    RenderBackend.SOFTWARE -> "软件渲染"
}

private fun logLevelLabel(level: AppLogger.LogLevel): String = when (level) {
    AppLogger.LogLevel.DEBUG -> "详细"
    AppLogger.LogLevel.INFO -> "标准"
    AppLogger.LogLevel.WARN -> "精简"
    AppLogger.LogLevel.ERROR -> "仅错误"
}

private fun openDirectory(dir: File): Boolean = try {
    dir.mkdirs()
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
        Desktop.getDesktop().open(dir)
        true
    } else {
        false
    }
} catch (_: Exception) {
    false
}

@Composable
private fun PlayerButtonsDialog(
    current: PlayerButtonLayoutConfig,
    onSave: (PlayerButtonLayoutConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(current) { mutableStateOf(current) }
    var selectedSlot by remember { mutableStateOf(PlayerButtonSlotTarget.LEFT) }
    val playbackController = remember { org.koin.mp.KoinPlatform.getKoin().get<PlaybackController>() }
    val playMode by playbackController.playMode.collectAsState()
    val activeButton = if (selectedSlot == PlayerButtonSlotTarget.LEFT) draft.leftSlot else draft.rightSlot
    val slotLabel = if (selectedSlot == PlayerButtonSlotTarget.LEFT) "左侧槽位" else "右侧槽位"

    DesktopDialog(
        title = "播放页按钮",
        onDismiss = onDismiss,
        width = 440.dp,
        actions = {
            DialogButton("恢复默认", {
                draft = draft.copy(leftSlot = PlayerButton.SHUFFLE, rightSlot = PlayerButton.REPEAT)
            })
            DialogButton("取消", onDismiss)
            DialogButton("保存", {
                onSave(draft)
                onDismiss()
            }, primary = true)
        }
    ) {
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(DesktopColors.Surface)
                .border(1.dp, DesktopColors.Overlay.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                .padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayerBarControlsPreview(
                leftSlot = draft.leftSlot,
                rightSlot = draft.rightSlot,
                selectedSlot = selectedSlot,
                onSelectSlot = { selectedSlot = it },
                playMode = playMode
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "正在配置：$slotLabel（点击预览中的左右按钮切换）",
                color = DesktopColors.TextGray,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(14.dp))
        SlotCandidateGrid(
            selected = activeButton,
            onSelect = { candidate ->
                draft = replacePlayerButtonSlot(draft, selectedSlot, candidate)
            }
        )
    }
}

@Composable
private fun SlotCandidateGrid(
    selected: PlayerButton,
    onSelect: (PlayerButton) -> Unit
) {
    val rows = remember { PlayerButton.SLOT_CANDIDATES.chunked(3) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { candidate ->
                    SlotCandidateCell(
                        candidate = candidate,
                        selected = candidate == selected,
                        onClick = { onSelect(candidate) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private const val CANDIDATE_CELL_ANIM_MS = 180
private const val CANDIDATE_PRESS_ANIM_MS = 150

@Composable
private fun SlotCandidateCell(
    candidate: PlayerButton,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = uiTween(CANDIDATE_PRESS_ANIM_MS),
        label = "candidatePressScale"
    )
    val bgColor by animateColorAsState(
        when {
            selected -> DesktopColors.Accent.copy(alpha = 0.16f)
            hovered -> DesktopColors.SurfaceLight.copy(alpha = 0.6f)
            else -> DesktopColors.Surface
        },
        uiTween(CANDIDATE_CELL_ANIM_MS),
        label = "candidateBg"
    )
    val borderColor by animateColorAsState(
        if (selected) DesktopColors.Accent else DesktopColors.Overlay.copy(alpha = 0.08f),
        uiTween(CANDIDATE_CELL_ANIM_MS),
        label = "candidateBorder"
    )
    val iconTint by animateColorAsState(
        when {
            selected -> DesktopColors.Accent
            hovered -> DesktopColors.TextPrimary
            else -> DesktopColors.TextGray
        },
        uiTween(CANDIDATE_CELL_ANIM_MS),
        label = "candidateIcon"
    )
    Column(
        modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(8.dp))
            .hoverable(interaction)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (candidate == PlayerButton.PLAY_MODE) {
            Box(Modifier.height(20.dp), contentAlignment = Alignment.Center) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(MelodiaIcons.Repeat, null, tint = iconTint, modifier = Modifier.size(16.dp))
                    Icon(MelodiaIcons.RepeatOne, null, tint = iconTint, modifier = Modifier.size(16.dp))
                    Icon(MelodiaIcons.Shuffle, candidate.title, tint = iconTint, modifier = Modifier.size(16.dp))
                }
            }
        } else {
            Icon(
                playerSlotIcon(candidate),
                contentDescription = candidate.title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            candidate.title,
            color = DesktopColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ClearCacheDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    DesktopDialog(
        title = "清除缓存",
        onDismiss = onDismiss,
        width = 340.dp,
        actions = {
            DialogButton("取消", onDismiss)
            DialogButton("清除", onConfirm, danger = true)
        }
    ) {
        Text(
            "将清除已缓存的歌曲、图片和歌词，离线数据会保留。已缓存的歌曲在离线时将无法播放。",
            color = DesktopColors.TextGray,
            fontSize = 13.sp
        )
    }
}

private fun cacheLimitLabel(bytes: Long): String =
    if (bytes == CacheLimits.UNLIMITED) "无限制" else formatFileSize(bytes)

private fun formatSeconds(ms: Int): String = if (ms % 1000 == 0) "${ms / 1000} 秒" else "${ms / 1000.0} 秒"

@Composable
private fun CloseOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onClick).padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = DesktopColors.Accent, unselectedColor = DesktopColors.TextGray)
        )
        Text(label, color = DesktopColors.TextPrimary, fontSize = 14.sp)
    }
}

@Composable
private fun AutoStartRow(desktop: DesktopSettingsViewModel) {
    val enabled by desktop.autoStartEnabled.collectAsState()
    val unavailableReason = desktop.autoStartUnavailableReason
    SettingRow(
        title = "开机自动启动",
        subtitle = unavailableReason
    ) {
        SettingSwitch(
            checked = enabled == true,
            enabled = unavailableReason == null && enabled != null,
            onChange = desktop::updateAutoStart
        )
    }
}

@Composable
private fun DesktopServerUrlInput(
    currentUrl: String,
    onSave: (String) -> Unit,
    onReset: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var text by remember(currentUrl, showDialog) { mutableStateOf(currentUrl) }

    SettingsActionButton("配置接口", onClick = { showDialog = true })

    if (showDialog) {
        DesktopDialog(
            title = "配置换源服务接口",
            onDismiss = { showDialog = false },
            width = 440.dp,
            actions = {
                DialogButton("清空", {
                    text = ""
                    onReset()
                    showDialog = false
                }, danger = true)
                DialogButton("取消", { showDialog = false })
                DialogButton("保存", {
                    onSave(text.trim())
                    showDialog = false
                }, primary = true)
            }
        ) {
            Text(
                text = "填写 UNM Utils 服务的基础访问 URL（末尾无需斜杠）：",
                color = DesktopColors.TextGray,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            // 复制来的地址常带换行，单行输入框只显示首行会像是空的
            DialogTextField(value = text, onValueChange = { text = it.filterNot(Char::isWhitespace) }, placeholder = "例如 https://your-unm-server.com")
        }
    }
}

@Composable
private fun DesktopRealIpInput(
    currentIp: String,
    onSave: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var text by remember(currentIp, showDialog) { mutableStateOf(currentIp) }
    val trimmed = text.trim()
    val valid = trimmed.isEmpty() || RealIpProvider.isValidIpv4(trimmed)

    SettingsActionButton("配置 IP", onClick = { showDialog = true })

    if (showDialog) {
        DesktopDialog(
            title = "自定义国内 IP",
            onDismiss = { showDialog = false },
            width = 400.dp,
            actions = {
                DialogButton("清空", {
                    onSave("")
                    showDialog = false
                }, danger = true)
                DialogButton("取消", { showDialog = false })
                DialogButton("保存", {
                    onSave(trimmed)
                    showDialog = false
                }, primary = true, enabled = valid)
            }
        ) {
            Text(
                text = if (valid) "填写一个国内 IPv4 地址，留空则每次启动随机选取：" else "IP 地址格式不正确",
                color = if (valid) DesktopColors.TextGray else DesktopColors.Accent,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            DialogTextField(value = text, onValueChange = { text = it.filterNot(Char::isWhitespace) }, placeholder = "例如 116.25.1.1")
        }
    }
}

@Composable
private fun LanLinkPairingDialog(
    code: String,
    remainingSeconds: Int,
    remainingAttempts: Int,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    DesktopDialog(
        title = "配对新设备",
        onDismiss = onDismiss,
        width = 380.dp,
        actions = {
            DialogButton("刷新配对码", onRefresh)
            DialogButton("关闭", onDismiss, primary = true)
        }
    ) {
        Text(
            text = "请在手机端「网络设置 → 局域网联动」中搜索并选择本机，输入以下 6 位配对码：",
            color = DesktopColors.TextGray,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(DesktopColors.Surface)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = code.chunked(3).joinToString(" "),
                color = DesktopColors.TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "有效期剩余 ${remainingSeconds} 秒 · 最多还可错误尝试 ${remainingAttempts} 次",
            color = DesktopColors.TextGray,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun LanLinkPairedDevicesSection(
    devices: List<PairedLanDevice>,
    connectedDeviceId: String?,
    syncMessage: String,
    onUnpair: (String) -> Unit
) {
    if (devices.isEmpty()) {
        SettingRow("已配对设备", "暂无已配对手机端设备") {}
        return
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text("已配对设备", color = DesktopColors.TextPrimary, fontSize = 14.sp)
        Spacer(Modifier.height(6.dp))
        devices.forEach { device ->
            val hoverSource = remember { MutableInteractionSource() }
            val hovered by hoverSource.collectIsHoveredAsState()
            val isConnected = device.deviceId == connectedDeviceId
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .hoverable(hoverSource)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    MelodiaIcons.Phone,
                    contentDescription = null,
                    tint = if (isConnected) DesktopColors.Accent else DesktopColors.TextGray,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(device.deviceName, color = DesktopColors.TextPrimary, fontSize = 13.sp)
                    Text(
                        text = if (isConnected) "当前已连接 · $syncMessage" else "已配对",
                        color = if (isConnected) DesktopColors.AccentText else DesktopColors.TextGray,
                        fontSize = 11.sp
                    )
                }
                HoverReveal(revealed = hovered) {
                    SettingsActionButton("取消配对", onClick = { onUnpair(device.deviceId) }, danger = true)
                }
            }
        }
    }
}

@Composable
private fun LanLinkPlaybackModeSection(
    current: LanLinkPlaybackMode,
    onSelect: (LanLinkPlaybackMode) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("联动播放模式", color = DesktopColors.TextPrimary, fontSize = 14.sp)
        Text(
            "选择多端连接时的播放协作方式，修改后会自动同步到对端",
            color = DesktopColors.TextGray,
            fontSize = 12.sp
        )
        LanLinkPlaybackModeOptionRow(
            title = "单一播放设备",
            description = "两端同步播放状态，同时仅在一台设备上发声并可跨端接力",
            selected = current == LanLinkPlaybackMode.SINGLE_DEVICE,
            onClick = { onSelect(LanLinkPlaybackMode.SINGLE_DEVICE) }
        )
        LanLinkPlaybackModeOptionRow(
            title = "各自独立播放",
            description = "两端互不打断各自独立播放，仅手动切换输出设备时进行遥控或接力",
            selected = current == LanLinkPlaybackMode.INDEPENDENT,
            onClick = { onSelect(LanLinkPlaybackMode.INDEPENDENT) }
        )
    }
}

@Composable
private fun LanLinkPlaybackModeOptionRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = DesktopColors.CardSurface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) DesktopColors.Accent else DesktopColors.Overlay.copy(alpha = 0.1f)
        ),
        modifier = Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = DesktopColors.Accent,
                    unselectedColor = DesktopColors.TextGray
                )
            )
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text(title, color = DesktopColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text(description, color = DesktopColors.TextGray, fontSize = 11.sp)
            }
        }
    }
}

private fun kugouClientModeLabel(mode: KugouClientMode): String = when (mode) {
    KugouClientMode.LITE -> "概念版 (LITE)"
    KugouClientMode.STANDARD -> "正式版 (STANDARD)"
}

@Composable
private fun MultiPlatformAccountListSection(
    title: String,
    emptyText: String,
    accounts: List<StoredAccount>,
    activeAccountId: AccountId?,
    addButtonText: String,
    canAddAccount: Boolean,
    onAddAccount: () -> Unit,
    onSwitch: (StoredAccount) -> Unit,
    onLogout: (StoredAccount) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = DesktopColors.TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
            SettingsActionButton(
                text = addButtonText,
                onClick = onAddAccount,
                enabled = canAddAccount
            )
        }
        if (accounts.isEmpty()) {
            Text(emptyText, color = DesktopColors.TextGray, fontSize = 12.sp)
        } else {
            accounts.forEach { account ->
                val hoverSource = remember { MutableInteractionSource() }
                val hovered by hoverSource.collectIsHoveredAsState()
                val isActive = account.accountId == activeAccountId
                val displayName = account.nickname.ifBlank { "用户 ${account.effectivePlatformUid}" }
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (hovered) DesktopColors.Surface else Color.Transparent)
                        .hoverable(hoverSource)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (account.avatarUrl.isNotBlank()) {
                        Cover(account.avatarUrl, 34.dp, shape = CircleShape)
                    } else {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(DesktopColors.SurfaceLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(MelodiaIcons.Person, null, tint = DesktopColors.TextGray, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = displayName,
                                color = DesktopColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isActive) {
                                Box(
                                    Modifier.clip(RoundedCornerShape(4.dp))
                                        .background(DesktopColors.Accent.copy(alpha = 0.16f))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text("当前活跃", color = DesktopColors.AccentText, fontSize = 10.sp)
                                }
                            }
                            if (account.vipLabel.isNotBlank()) {
                                Box(
                                    Modifier.clip(RoundedCornerShape(4.dp))
                                        .background(DesktopColors.SurfaceLight)
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(account.vipLabel, color = DesktopColors.TextGray, fontSize = 10.sp)
                                }
                            }
                        }
                        Text(
                            text = "ID: ${account.effectivePlatformUid}",
                            color = DesktopColors.TextGray,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HoverReveal(revealed = hovered, reserveSpace = false) {
                        Row(horizontalArrangement = ActionSpacing) {
                            if (!isActive) {
                                SettingsActionButton("切换", onClick = { onSwitch(account) })
                            }
                            SettingsActionButton("退出", onClick = { onLogout(account) }, danger = true)
                        }
                    }
                }
            }
        }
    }
}
