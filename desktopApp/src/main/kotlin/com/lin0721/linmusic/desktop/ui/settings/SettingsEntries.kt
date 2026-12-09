package com.lin0721.linmusic.desktop.ui.settings

import kotlinx.coroutines.flow.flowOf
import com.lin0721.linmusic.core.i18n.AppI18n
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

internal enum class SettingsCategory(private val labelProvider: () -> String) {
    Account({ AppI18n.current.desktop.multiPlatformAccounts }),
    LocalScan({ AppI18n.current.localMusic.scanSettingsTitle }),
    Playback({ AppI18n.current.playlist.playDesc }),
    Source({ AppI18n.current.desktop.settingsCategorySource }),
    Storage({ AppI18n.current.desktop.settingsCategoryStorageDownload }),
    Network({ AppI18n.current.desktop.settingsCategoryNetwork }),
    Interface({ AppI18n.current.desktop.settingsCategoryInterfaceLyrics }),
    System({ AppI18n.current.desktop.settingsCategorySystemWindow }),
    Hotkeys({ AppI18n.current.desktop.hotkeysCategory }),
    Plugins({ AppI18n.current.desktop.settingsCategoryPlugins }),
    About({ AppI18n.current.desktop.aboutLabel });

    val label: String get() = labelProvider()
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

private val DESKTOP_LYRIC_GROUP: String get() = AppI18n.current.desktop.trayDesktopLyric
private val LYRIC_FILTER_GROUP: String get() = AppI18n.current.desktop.lyricFilter
private val MINI_PLAYER_GROUP: String get() = AppI18n.current.desktop.trayMiniPlayer
private val SIMPLIFY_GROUP: String get() = AppI18n.current.desktop.simplifyInterface
private val LAN_LINK_GROUP: String get() = AppI18n.current.settingsDetail.networkStorage.lanLinkTitle
private val NETWORK_ACCESS_GROUP: String get() = AppI18n.current.desktop.networkAccess
private val DesktopLyricFontSizes = listOf(20, 24, 28, 32, 36, 40, 48)
private val DesktopLyricBackgroundAlphas = listOf(0, 20, 40, 60, 80)

private fun miniLyricEntries(settings: MiniLyricSettings, desktop: DesktopSettingsViewModel): List<SettingsEntry> {
    val update = desktop::updateMiniLyricSettings
    return listOf(
        rowEntry(
            "miniLyricFontSize", SettingsCategory.Interface, AppI18n.current.desktop.miniLyricFontSizeTitle,
            subtitle = AppI18n.current.desktop.miniLyricFontSizeSubtitle,
            keywords = listOf(AppI18n.current.desktop.kwMiniLabel, AppI18n.current.desktop.kwSmallWindow, AppI18n.current.search.typeLyric, AppI18n.current.desktop.shareSectionFontSize, AppI18n.current.localMusic.detailSizeLabel),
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
            "miniLyricSecondary", SettingsCategory.Interface, AppI18n.current.desktop.miniLyricSecondaryTitle,
            keywords = listOf(AppI18n.current.desktop.kwMiniLabel, AppI18n.current.desktop.kwSmallWindow, AppI18n.current.search.typeLyric, AppI18n.current.player.lyrics.secondaryTranslation, AppI18n.current.player.lyrics.secondaryRoma),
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
            "miniLyricKaraoke", SettingsCategory.Interface, AppI18n.current.desktop.miniLyricKaraokeTitle,
            subtitle = AppI18n.current.desktop.miniLyricKaraokeSubtitle,
            keywords = listOf(AppI18n.current.desktop.kwMiniLabel, AppI18n.current.desktop.kwSmallWindow, AppI18n.current.search.typeLyric, AppI18n.current.desktop.kwWordByWord, AppI18n.current.desktop.kwKaraokeLabel),
            group = MINI_PLAYER_GROUP
        ) {
            SettingSwitch(settings.karaoke, onChange = { enabled -> update { it.copy(karaoke = enabled) } })
        },
        rowEntry(
            "miniLyricSideLines", SettingsCategory.Interface, AppI18n.current.desktop.miniLyricSideLinesTitle,
            keywords = listOf(AppI18n.current.desktop.kwMiniLabel, AppI18n.current.desktop.kwSmallWindow, AppI18n.current.search.typeLyric, AppI18n.current.desktop.kwPreviousLine, AppI18n.current.desktop.kwNextLine),
            group = MINI_PLAYER_GROUP
        ) {
            SettingSwitch(settings.showSideLines, onChange = { enabled -> update { it.copy(showSideLines = enabled) } })
        },
        rowEntry(
            "miniLyricAlign", SettingsCategory.Interface, AppI18n.current.desktop.miniLyricAlignTitle,
            keywords = listOf(AppI18n.current.desktop.kwMiniLabel, AppI18n.current.desktop.kwSmallWindow, AppI18n.current.search.typeLyric, AppI18n.current.desktop.shareSectionAlign, AppI18n.current.settingsDetail.lyrics.floatingAlignCenterShort, AppI18n.current.player.lyrics.alignLeft),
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
            "desktopLyricLocked", SettingsCategory.Interface, AppI18n.current.desktop.trayLockDesktopLyric,
            subtitle = AppI18n.current.desktop.desktopLyricLockSubtitle,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.desktop.kwLockLabel, AppI18n.current.desktop.kwClickThrough, AppI18n.current.desktop.kwUnlockLabel),
            group = DESKTOP_LYRIC_GROUP
        ) {
            SettingSwitch(locked, onChange = desktop::updateDesktopLyricLocked)
        },
        rowEntry(
            "desktopLyricFontSize", SettingsCategory.Interface, AppI18n.current.desktop.shareSectionFontSize,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.desktop.shareSectionFontSize, AppI18n.current.localMusic.detailSizeLabel),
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
            "desktopLyricPlayedColor", SettingsCategory.Interface, AppI18n.current.settingsDetail.lyrics.floatingSheetPlayedColor,
            subtitle = AppI18n.current.desktop.theSungPartOfWordBy,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.desktop.kwColorLabel, AppI18n.current.desktop.kwHighlightLabel),
            group = DESKTOP_LYRIC_GROUP
        ) {
            LyricColorDropdown(FloatingLyricPalette.played, style.playedColor) { hex -> update { it.copy(playedColor = hex) } }
        },
        rowEntry(
            "desktopLyricUnplayedColor", SettingsCategory.Interface, AppI18n.current.settingsDetail.lyrics.floatingSheetUnplayedColor,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.desktop.kwColorLabel),
            group = DESKTOP_LYRIC_GROUP
        ) {
            LyricColorDropdown(FloatingLyricPalette.unplayed, style.unplayedColor) { hex -> update { it.copy(unplayedColor = hex) } }
        },
        rowEntry(
            "desktopLyricSecondary", SettingsCategory.Interface, AppI18n.current.settingsDetail.lyrics.floatingSheetSecondary,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.player.lyrics.secondaryTranslation, AppI18n.current.player.lyrics.secondaryRoma, AppI18n.current.settingsDetail.lyrics.floatingSecondaryNext, AppI18n.current.desktop.kwTwoLines),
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
            "desktopLyricAlign", SettingsCategory.Interface, AppI18n.current.player.lyrics.alignLabel,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.desktop.shareSectionAlign, AppI18n.current.settingsDetail.lyrics.floatingAlignCenterShort),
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
            "desktopLyricBackground", SettingsCategory.Interface, AppI18n.current.settingsDetail.lyrics.floatingSheetBgOpacity,
            subtitle = AppI18n.current.desktop.textOnlyAt0,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.desktop.shareSectionBackground, AppI18n.current.desktop.kwTransparentLabel),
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
            "desktopLyricShadow", SettingsCategory.Interface, AppI18n.current.settingsDetail.lyrics.floatingShadowTitle,
            subtitle = AppI18n.current.desktop.keepLyricsLegibleOnLightBackgrounds,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.desktop.kwShadowLabel, AppI18n.current.desktop.kwOutlineLabel),
            group = DESKTOP_LYRIC_GROUP
        ) {
            SettingSwitch(style.shadow, onChange = { on -> update { it.copy(shadow = on) } })
        },
        *shadowEntries(style, update).toTypedArray(),
        rowEntry(
            "desktopLyricBold", SettingsCategory.Interface, AppI18n.current.settingsDetail.lyrics.floatingBoldTitle,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.settingsDetail.lyrics.floatingBoldTitle, AppI18n.current.desktop.shareSectionFontWeight),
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
            "desktopLyricShadowAlpha", SettingsCategory.Interface, AppI18n.current.settingsDetail.lyrics.floatingSheetShadowAlpha,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.desktop.kwShadowLabel, AppI18n.current.desktop.kwOpacityLabel),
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
            "desktopLyricShadowBlur", SettingsCategory.Interface, AppI18n.current.settingsDetail.lyrics.floatingSheetShadowBlur,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.desktop.kwShadowLabel, AppI18n.current.desktop.kwBlurLabel, AppI18n.current.desktop.kwSpreadLabel),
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
            "desktopLyricShadowColor", SettingsCategory.Interface, AppI18n.current.settingsDetail.lyrics.floatingSheetShadowColor,
            subtitle = AppI18n.current.desktop.aWhiteShadowGlowsOnDark,
            keywords = listOf(AppI18n.current.search.typeLyric, AppI18n.current.desktop.kwShadowLabel, AppI18n.current.desktop.kwColorLabel, AppI18n.current.desktop.kwGlowLabel),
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
    val showSongVipBadge by common.showSongVipBadge.collectAsState()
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
    val cacheDirSubtitle = relocation?.let { S.desktop.cacheRelocating(formatFileSize(it.copiedBytes), formatFileSize(it.totalBytes)) }
        ?: (cacheDir.root.absolutePath + if (cacheDir.pendingRestart) S.desktop.cacheDirPendingRestart else "")
    val cacheUsageSubtitle = S.desktop.cacheUsageSubtitle(
        formatFileSize(cacheUsage.total), formatFileSize(cacheUsage.audio), formatFileSize(cacheUsage.image),
        formatFileSize(cacheUsage.lyrics), formatFileSize(cacheUsage.metadata)
    )
    val unmServerSubtitle = unmServerUrl.ifBlank { S.desktop.unmNotConfigured }
    val cardLayoutSubtitle = S.desktop.nowPlayingCardsSubtitle
    val titleBarButtonsSubtitle = S.desktop.titleBarButtonsSubtitle
    val libraryShortcutsSubtitle = S.desktop.libraryShortcutsSubtitle

    return buildList {
        if (userPreferences != null) {
            add(
                SettingsEntry(
                    key = "accountNeteaseList",
                    category = SettingsCategory.Account,
                    title = S.desktop.accountNeteaseSectionTitle,
                    keywords = listOf(S.desktop.kwAccountLabel, S.common.platformNetease, S.common.switchAction, S.common.logoutShort, S.auth.loginTitle),
                    group = S.common.platformNeteaseFull
                ) {
                    MultiPlatformAccountListSection(
                        title = S.desktop.accountNeteaseListTitle,
                        emptyText = S.desktop.accountNeteaseEmpty,
                        accounts = neteaseAccounts,
                        activeAccountId = activeNetease?.accountId,
                        addButtonText = if (neteaseAccounts.isEmpty()) S.desktop.accountNeteaseLoginButton else S.desktop.accountNeteaseAddButton,
                        canAddAccount = neteaseAccounts.size < UserPreferences.MAX_ACCOUNTS,
                        onAddAccount = { onOpenNeteaseLogin(neteaseAccounts.isNotEmpty()) },
                        onSwitch = { account ->
                            val switcher = accountSwitcher ?: return@MultiPlatformAccountListSection
                            scope.launch {
                                val name = account.nickname.ifBlank { account.effectivePlatformUid }
                                if (switcher.switchToAccount(account.accountId)) {
                                    navigator.showMessage(AppI18n.current.desktop.accountNeteaseSwitchedToast(name))
                                }
                            }
                        },
                        onLogout = { account ->
                            val switcher = accountSwitcher ?: return@MultiPlatformAccountListSection
                            scope.launch {
                                val name = account.nickname.ifBlank { account.effectivePlatformUid }
                                switcher.logout(account.accountId)
                                navigator.showMessage(AppI18n.current.desktop.accountNeteaseLoggedOutToast(name))
                            }
                        }
                    )
                }
            )
            add(
                SettingsEntry(
                    key = "accountKugouList",
                    category = SettingsCategory.Account,
                    title = S.desktop.accountKugouSectionTitle,
                    keywords = listOf(S.desktop.kwAccountLabel, S.common.platformKugou, "kugou", "vip", S.common.switchAction, S.common.logoutShort, S.auth.loginTitle),
                    group = S.common.platformKugouFull
                ) {
                    MultiPlatformAccountListSection(
                        title = S.desktop.accountKugouListTitle,
                        emptyText = S.desktop.accountKugouEmpty,
                        accounts = kugouAccounts,
                        activeAccountId = activeKugou?.accountId,
                        addButtonText = if (kugouAccounts.isEmpty()) S.desktop.accountKugouLoginButton else S.desktop.accountKugouAddButton,
                        canAddAccount = kugouAccounts.size < UserPreferences.MAX_ACCOUNTS,
                        onAddAccount = { onOpenKugouLogin(kugouAccounts.isNotEmpty()) },
                        onSwitch = { account ->
                            val switcher = accountSwitcher ?: return@MultiPlatformAccountListSection
                            scope.launch {
                                val name = account.nickname.ifBlank { account.effectivePlatformUid }
                                if (switcher.switchToAccount(account.accountId)) {
                                    navigator.showMessage(AppI18n.current.desktop.accountKugouSwitchedToast(name))
                                }
                            }
                        },
                        onLogout = { account ->
                            val switcher = accountSwitcher ?: return@MultiPlatformAccountListSection
                            scope.launch {
                                val name = account.nickname.ifBlank { account.effectivePlatformUid }
                                switcher.logout(account.accountId)
                                navigator.showMessage(AppI18n.current.desktop.accountKugouLoggedOutToast(name))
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
                title = S.settingsDetail.accountAbout.enableKugouPlatformTitle,
                subtitle = S.desktop.whenOffSearchAndPlaybackFallback,
                keywords = listOf(S.common.platformKugou, "kugou", S.desktop.kwEnableLabel, S.desktop.kwToggleLabel, S.desktop.kwPlatformLabel),
                group = S.desktop.accountKugouConfigGroup
            ) {
                SettingSwitch(kugouPlatformEnabled, onChange = common::updateKugouPlatformEnabled)
            }
        )
        add(
            rowEntry(
                key = "kugouClientMode",
                category = SettingsCategory.Account,
                title = S.settingsDetail.accountAbout.kugouClientModeTitle,
                subtitle = S.desktop.switchTheKugouProtocolIdentityBetween,
                keywords = listOf(S.common.platformKugou, "kugou", S.desktop.kwLiteEdition, S.desktop.kwStandardEdition, "lite", "standard", S.desktop.kwClientLabel),
                group = S.desktop.accountKugouConfigGroup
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
                "autoPlayOnStartup", SettingsCategory.Playback, S.settingsDetail.playbackDownload.autoPlayOnStartupTitle,
                subtitle = S.settingsDetail.playbackDownload.autoPlayOnStartupSubtitle,
                keywords = listOf(S.desktop.kwStartupLabel, S.desktop.kwAutoplayLabel, S.desktop.kwResumeLabel, S.desktop.kwFadeIn)
            ) {
                SettingSwitch(autoPlayOnStartup, onChange = common::updateAutoPlayOnStartup)
            }
        )
        add(
            rowEntry(
                "previousRestartsTrack", SettingsCategory.Playback, S.settingsDetail.playbackDownload.previousRestartsTrackTitle,
                subtitle = S.settingsDetail.playbackDownload.previousRestartsTrackSubtitle,
                keywords = listOf(S.desktop.hotkeyPrevious, S.desktop.kwFromStart, S.desktop.kwReplayLabel, S.desktop.kwBeginningLabel)
            ) {
                SettingSwitch(previousRestartsTrack, onChange = common::updatePreviousRestartsTrack)
            }
        )
        add(
            rowEntry(
                "quality", SettingsCategory.Playback, S.desktop.onlinePlaybackQuality,
                keywords = listOf(S.settingsDetail.playbackDownload.playerButtonQuality, S.player.audio.labelBitrate, S.settingsDetail.qualitySources.badgeLossless, "flac", "hi-res", S.desktop.kwMasteringLabel)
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
                "playbackQuality", SettingsCategory.Playback, S.settingsDetail.qualitySources.showActualQualityTitle,
                subtitle = S.desktop.showTheActualSampleRateBitrate,
                keywords = listOf(S.settingsDetail.playbackDownload.playerButtonQuality, S.player.audio.labelSampleRate, S.player.audio.labelBitrate, S.player.audio.labelBitDepth, S.desktop.kwPlayerBar, S.desktop.kwTagLabel)
            ) {
                SettingSwitch(showPlaybackQuality, onChange = common::updateShowPlaybackQuality)
            }
        )
        add(
            rowEntry(
                "songMaxQuality", SettingsCategory.Playback, S.settingsDetail.qualitySources.showSongMaxQualityTitle,
                subtitle = S.settingsDetail.qualitySources.showSongMaxQualitySubtitle,
                keywords = listOf(S.settingsDetail.playbackDownload.playerButtonQuality, S.desktop.kwBadgeLabel, S.settingsDetail.qualitySources.badgeLossless, "hi-res", S.desktop.kwMasteringLabel)
            ) {
                SettingSwitch(showSongMaxQuality, onChange = common::updateShowSongMaxQuality)
            }
        )
        add(
            rowEntry(
                "songVipBadge", SettingsCategory.Playback, S.settingsDetail.qualitySources.showSongVipBadgeTitle,
                subtitle = S.settingsDetail.qualitySources.showSongVipBadgeSubtitle,
                keywords = listOf(S.desktop.kwBadgeLabel, "VIP")
            ) {
                SettingSwitch(showSongVipBadge, onChange = common::updateShowSongVipBadge)
            }
        )
        add(
            rowEntry(
                "loudnessNormalization", SettingsCategory.Playback, S.settingsDetail.playbackDownload.loudnessNormTitle,
                subtitle = S.desktop.evenOutVolumeBasedOnEach,
                keywords = listOf(S.desktop.kwVolumeLabel, S.desktop.kwLoudnessLabel, S.desktop.kwNormalizeLabel, "replaygain")
            ) {
                SettingSwitch(loudnessNormalizationEnabled, onChange = common::updateLoudnessNormalizationEnabled)
            }
        )
        add(
            rowEntry(
                "crossfade", SettingsCategory.Playback, S.desktop.songFadeInOut,
                subtitle = S.desktop.crossfadeBetweenSongsOnAutomaticTransitions,
                keywords = listOf(S.desktop.kwCrossfadeLabel, S.desktop.kwSkipSong, S.desktop.kwTransitionLabel)
            ) {
                SettingSwitch(crossfadeEnabled, onChange = common::updateCrossfadeEnabled)
            }
        )
        if (crossfadeEnabled) {
            add(
                rowEntry("crossfadeDuration", SettingsCategory.Playback, S.desktop.fadeDuration, keywords = listOf(S.desktop.kwFadeLabel, S.desktop.kwSecondsLabel)) {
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
                    "smartCrossfade", SettingsCategory.Playback, S.settingsDetail.playbackDownload.smartCrossfadeTitle,
                    subtitle = S.desktop.skipSilenceAtTheStartAnd,
                    keywords = listOf(S.desktop.kwFadeLabel, S.desktop.volumeMuteDesc)
                ) {
                    SettingSwitch(smartCrossfadeEnabled, onChange = common::updateSmartCrossfadeEnabled)
                }
            )
        }
        add(
            rowEntry(
                "exclusiveOutput", SettingsCategory.Playback, S.desktop.exclusiveOutputTitle,
                subtitle = S.desktop.exclusiveOutputSubtitle,
                keywords = listOf(S.desktop.kwExclusiveLabel, "wasapi", "usb", "dac", "bit-perfect", S.desktop.kwBitPerfect, S.player.audio.labelSampleRate)
            ) {
                SettingSwitch(exclusiveOutput, onChange = common::updateExclusiveOutput)
            }
        )
        add(
            rowEntry(
                "playerButtons", SettingsCategory.Playback, S.settingsDetail.playbackDownload.playerButtonsTitle,
                subtitle = S.desktop.leftRight(playerButtonLayout.leftSlot.title, playerButtonLayout.rightSlot.title),
                keywords = listOf(S.desktop.kwPlayerBar, S.desktop.kwPlaybackControls, S.desktop.kwButtonsLabel, S.desktop.kwSlotsLabel, S.desktop.kwHeartMode, S.desktop.themeCustomTooltip)
            ) {
                var editing by remember { mutableStateOf(false) }
                SettingsActionButton(S.desktop.themeCustomTooltip, onClick = { editing = true })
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
                "searchAggregation", SettingsCategory.Source, S.settingsDetail.qualitySources.multiPlatformSearchTitle,
                subtitle = S.settingsDetail.qualitySources.multiPlatformSearchSubtitle,
                keywords = listOf(S.common.search, S.common.platformKugou, S.search.platformShortKuwo, "qq", S.desktop.kwPlatformLabel)
            ) {
                SettingSwitch(searchAggregationEnabled, onChange = common::updateSearchAggregationEnabled)
            }
        )
        add(
            rowEntry(
                "fallback", SettingsCategory.Source, S.settingsDetail.qualitySources.autoFallbackTitle,
                subtitle = S.settingsDetail.qualitySources.autoFallbackSubtitle,
                keywords = listOf(S.desktop.kwSwitchSource, S.desktop.kwCopyrightLabel, "vip", S.desktop.kwPreviewLabel, S.desktop.kwAudioSource)
            ) {
                SettingSwitch(fallbackEnabled, onChange = common::updateFallbackEnabled)
            }
        )
        if (fallbackEnabled) {
            add(
                rowEntry(
                    "communityPriority", SettingsCategory.Source, S.settingsDetail.qualitySources.communityPriorityTitle,
                    subtitle = S.settingsDetail.qualitySources.communityPrioritySubtitle,
                    keywords = listOf("lx", "unm", S.desktop.settingsCategoryPlugins, S.desktop.kwSwitchSource)
                ) {
                    SettingSwitch(communityPriority, onChange = common::updateCommunityPriority)
                }
            )
            add(
                rowEntry(
                    "pluginBeforeOfficial", SettingsCategory.Source, S.settingsDetail.qualitySources.pluginBeforeOfficialTitle,
                    subtitle = S.settingsDetail.qualitySources.pluginBeforeOfficialSubtitle,
                    keywords = listOf("lx", S.desktop.settingsCategoryPlugins, S.player.audio.sourceOfficialFallback, S.settingsDetail.playbackDownload.priorityBadge, S.desktop.kwSwitchSource, "vip")
                ) {
                    SettingSwitch(pluginBeforeOfficial, onChange = common::updatePluginBeforeOfficial)
                }
            )
        }
        add(
            SettingsEntry(
                key = "lxPlugins",
                category = SettingsCategory.Source,
                title = S.desktop.communitySourceLxPlugins,
                subtitle = S.desktop.togglePluginListAndScriptImport,
                keywords = listOf("lx", S.desktop.kwLxMusic, S.desktop.settingsCategoryPlugins, S.desktop.kwScriptLabel, S.settingsDetail.lyrics.importButton, S.desktop.kwCommunitySource, "js")
            ) {
                Column(Modifier.fillMaxWidth()) {
                    LxPluginSection(lxPlugins)
                }
            }
        )
        add(
            rowEntry(
                "unmRemote", SettingsCategory.Source, S.settingsDetail.qualitySources.enableRemoteUnmTitle,
                subtitle = S.settingsDetail.qualitySources.enableRemoteUnmSubtitle,
                keywords = listOf("unm", S.desktop.kwRemoteLabel, S.desktop.kwSwitchSource, S.desktop.kwServerLabel)
            ) {
                SettingSwitch(unmRemoteFallbackEnabled, onChange = common::updateUnmRemoteFallbackEnabled)
            }
        )
        if (unmRemoteFallbackEnabled) {
            add(
                rowEntry(
                    "unmServer", SettingsCategory.Source, S.settingsDetail.qualitySources.remoteUnmUrlTitle,
                    subtitle = unmServerSubtitle,
                    keywords = listOf("unm", S.desktop.kwAddressLabel, "url", S.desktop.kwApiLabel)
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
                    "unmAutoMatch", SettingsCategory.Source, S.settingsDetail.qualitySources.serverAutoModeTitle,
                    subtitle = S.settingsDetail.qualitySources.serverAutoModeSubtitle,
                    keywords = listOf("unm", S.desktop.renderBackendAuto, S.desktop.kwMatchLabel)
                ) {
                    SettingSwitch(unmAutoMatch, onChange = common::updateUnmAutoMatch)
                }
            )
        }

        add(
            rowEntry(
                "cacheLimit", SettingsCategory.Storage, S.desktop.cacheLimitTitle,
                subtitle = S.desktop.cacheLimitSubtitle,
                keywords = listOf(S.desktop.cacheGroup, S.desktop.kwSpaceLabel, S.desktop.kwCapacityLabel, S.desktop.kwEvictionLabel),
                group = S.desktop.cacheGroup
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
                title = S.desktop.cacheDirTitle,
                subtitle = cacheDirSubtitle,
                keywords = listOf(S.desktop.cacheGroup, S.desktop.kwLocationLabel, S.localMusic.detailPathLabel, S.desktop.kwMigrateLabel, S.localMusic.tabFolders),
                group = S.desktop.cacheGroup
            ) {
                Column {
                    SettingRow(S.desktop.cacheDirTitle, cacheDirSubtitle) {
                        Row(horizontalArrangement = ActionSpacing, verticalAlignment = Alignment.CenterVertically) {
                            if (relocation != null) {
                                SettingsActionButton(S.desktop.cacheCancelRelocation, onClick = desktop::cancelRelocation)
                            } else {
                                if (cacheDir.isCustom) {
                                    SettingsActionButton(S.common.resetToDefault, onClick = { desktop.changeCacheDir(null) })
                                }
                                SettingsActionButton(S.desktop.collectChangeAction, onClick = {
                                    scope.launch {
                                        val initial = cacheDir.root.parentFile ?: cacheDir.root
                                        chooseDirectory(initial, AppI18n.current.desktop.cacheDirPickerTitle)?.let(desktop::changeCacheDir)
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
                title = S.desktop.cacheUsedSpaceTitle,
                subtitle = cacheUsageSubtitle,
                keywords = listOf(S.desktop.cacheGroup, S.desktop.hotkeyClearDesc, S.desktop.kwCleanUp, S.explore.music.songsTitle, S.desktop.kwImagesLabel, S.search.typeLyric, S.desktop.kwOfflineData),
                group = S.desktop.cacheGroup
            ) {
                Column {
                    SettingRow(S.desktop.cacheUsedSpaceTitle, cacheUsageSubtitle) {
                        SettingsActionButton(S.desktop.cacheClearTitle, onClick = { confirmClearCache = true }, danger = true)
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
                "downloadDir", SettingsCategory.Storage, S.settingsDetail.playbackDownload.downloadFolderTitle,
                subtitle = customDownloadFolder ?: desktop.defaultDownloadDir.absolutePath,
                keywords = listOf(S.common.download, S.desktop.kwLocationLabel, S.localMusic.detailPathLabel, S.localMusic.tabFolders),
                group = S.common.download
            ) {
                Row(horizontalArrangement = ActionSpacing, verticalAlignment = Alignment.CenterVertically) {
                    if (customDownloadFolder != null) {
                        SettingsActionButton(S.common.resetToDefault, onClick = { common.updateDownloadFolderUri(null) })
                    }
                    SettingsActionButton(S.desktop.collectChangeAction, onClick = {
                        scope.launch {
                            val initial = File(customDownloadFolder ?: desktop.defaultDownloadDir.absolutePath)
                            chooseDirectory(initial, AppI18n.current.desktop.downloadPickerTitle)?.let { common.updateDownloadFolderUri(it.absolutePath) }
                        }
                    })
                }
            }
        )
        add(
            rowEntry(
                "recognizeDownloads", SettingsCategory.Storage, S.settingsDetail.playbackDownload.scanDownloadedTitle,
                subtitle = if (downloadScanning) S.settingsDetail.playbackDownload.scanDownloadedScanning else S.desktop.scanAPreviousDownloadFolderSo,
                keywords = listOf(S.common.download, S.desktop.kwScanLabel, S.nav.onboardingLocal, S.desktop.kwReinstallLabel, S.desktop.kwExistingFiles, S.desktop.kwDuplicateDownloads),
                group = S.common.download
            ) {
                SettingsActionButton(S.desktop.chooseFolder, enabled = !downloadScanning, onClick = {
                    scope.launch {
                        val initial = File(customDownloadFolder ?: desktop.defaultDownloadDir.absolutePath)
                        val folder = chooseDirectory(initial, AppI18n.current.desktop.downloadScanPickerTitle) ?: return@launch
                        downloadScanner.launchScan(folder) { count ->
                            val message = when {
                                count == null -> AppI18n.current.settingsDetail.playbackDownload.downloadFolderReadFailedToast
                                count == 0 -> AppI18n.current.desktop.downloadScanEmptyToast
                                else -> AppI18n.current.desktop.downloadScanCompletedToast(count)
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
                "downloadLyrics", SettingsCategory.Storage, S.settingsDetail.playbackDownload.embedLyricsTitle,
                subtitle = S.desktop.writeLyricsIntoTheAudioFiles,
                keywords = listOf(S.common.download, S.search.typeLyric, S.desktop.kwTagLabel, "tag"),
                group = S.common.download
            ) {
                SettingSwitch(downloadLyrics, onChange = common::updateDownloadLyricsEnabled)
            }
        )
        add(
            rowEntry(
                "downloadFallbackHighestQuality", SettingsCategory.Storage, S.settingsDetail.qualitySources.downloadFallbackTitle,
                subtitle = S.desktop.whenOnIfTheMediaLacks,
                keywords = listOf(S.common.download, S.settingsDetail.playbackDownload.playerButtonQuality, S.settingsDetail.qualitySources.badgeLossless, S.desktop.kwFallbackLabel, S.desktop.renderBackendAuto),
                group = S.common.download
            ) {
                SettingSwitch(downloadFallbackHighestQuality, onChange = common::updateDownloadFallbackHighestQuality)
            }
        )
        add(
            rowEntry(
                "playlistPrivate", SettingsCategory.Storage, S.desktop.playlistPrivateTitle,
                subtitle = S.desktop.playlistPrivateSubtitle,
                keywords = listOf(S.common.linkTypePlaylist, S.desktop.kwPrivateLabel, S.desktop.kwNewLabel),
                group = S.common.linkTypePlaylist
            ) {
                SettingSwitch(defaultPlaylistPrivate, onChange = common::updateDefaultPlaylistPrivate)
            }
        )
        addAll(localMusicEntries(localLibrary, localData.filter, localScan, localLoadFailed, scope))

        add(
            rowEntry(
                "language", SettingsCategory.Interface, S.settings.languageTitle,
                keywords = listOf(S.settings.languageTitle, "language", "English", "中文", S.desktop.kwChineseLabel, S.desktop.kwMultilingualLabel)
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
                title = S.settings.themeTitle,
                subtitle = S.settings.themeSubtitle,
                keywords = listOf(S.desktop.kwThemeLabel, S.desktop.kwAppearanceLabel, S.settings.themeModeDark, S.settings.themeModeLight, S.desktop.kwDarkLabel, S.desktop.kwLightLabel, S.desktop.kwNightLabel, S.settings.languageSystem, S.desktop.kwColorLabel, S.settings.accentLabel, S.desktop.kwAccentColor, S.desktop.kwColorScheme)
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
                title = S.settings.skinTitle,
                subtitle = S.settings.skinSubtitle,
                keywords = listOf(S.desktop.kwSkinLabel, S.desktop.kwThemeLabel, S.desktop.kwAppearanceLabel, S.desktop.shareSectionBackground, S.desktop.kwBackgroundImage, S.desktop.kwWallpaperLabel, S.settingsDetail.lyrics.importButton, S.settingsDetail.lyrics.exportButton, S.desktop.kwColorScheme)
            ) {
                SkinSetting(settings = themeSettings, repository = common.skins)
            }
        )
        add(
            SettingsEntry(
                key = "font",
                category = SettingsCategory.Interface,
                title = S.player.share.fontOptionFamily,
                subtitle = S.desktop.setGlobalTitleLyricAndNumber,
                keywords = listOf(S.player.share.fontOptionFamily, S.desktop.kwAppearanceLabel, S.desktop.shareSectionFontSize, S.desktop.shareSectionLyricFont, S.settings.fontRoleNumbers, S.player.share.fontMonospace, S.settingsDetail.lyrics.importButton)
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
                "homeRecentPlay", SettingsCategory.Interface, S.settings.homeRecentPlayTitle,
                subtitle = S.settings.homeRecentPlaySubtitle,
                keywords = listOf(S.desktop.titleBarHome, S.nav.tabHome, S.desktop.titleBarRecentPlay, S.settingsDetail.accountAbout.logLevelCompact, S.settingsDetail.playbackDownload.visibilityHide),
                group = SIMPLIFY_GROUP
            ) {
                SettingSwitch(homeRecentPlayEnabled, onChange = common::updateHomeRecentPlayEnabled)
            }
        )
        add(
            rowEntry(
                "searchDefaultKeyword", SettingsCategory.Interface, S.settings.searchDefaultKeywordTitle,
                subtitle = S.settings.searchDefaultKeywordSubtitle,
                keywords = listOf(S.common.search, S.social.comment.sortRecommend, S.settingsDetail.lyrics.tabKeywords, S.home.fmModeDefaultName, S.desktop.kwPlaceholderLabel, S.settingsDetail.accountAbout.logLevelCompact),
                group = SIMPLIFY_GROUP
            ) {
                SettingSwitch(searchDefaultKeywordEnabled, onChange = common::updateSearchDefaultKeywordEnabled)
            }
        )
        add(
            rowEntry(
                "hotSearch", SettingsCategory.Interface, S.search.hotSearchHeader,
                subtitle = S.desktop.showTheNeteaseTrendingChartOn,
                keywords = listOf(S.common.search, S.desktop.kwTrendingLabel, S.desktop.kwChartsLabel, S.social.comment.sortRecommend, S.settingsDetail.accountAbout.logLevelCompact),
                group = SIMPLIFY_GROUP
            ) {
                SettingSwitch(hotSearchEnabled, onChange = common::updateHotSearchEnabled)
            }
        )
        add(
            rowEntry(
                "playlistTags", SettingsCategory.Interface, S.settings.playlistTagsTitle,
                subtitle = S.desktop.showPlaylistCategoriesOnTheBrowse,
                keywords = listOf(S.common.search, S.desktop.browseTooltip, S.common.linkTypePlaylist, S.desktop.kwCategoriesLabel, S.desktop.kwTagLabel, S.settingsDetail.accountAbout.logLevelCompact),
                group = SIMPLIFY_GROUP
            ) {
                SettingSwitch(playlistTagsEnabled, onChange = common::updatePlaylistTagsEnabled)
            }
        )
        add(
            rowEntry(
                "searchSuggestion", SettingsCategory.Interface, S.settings.searchSuggestionTitle,
                subtitle = S.desktop.showSuggestionsAndMatchingSongsArtists,
                keywords = listOf(S.common.search, S.desktop.kwSuggestionsLabel, S.desktop.kwSuggestLabel, S.desktop.kwAutocompleteLabel, S.desktop.kwDropdownLabel, S.settingsDetail.accountAbout.logLevelCompact),
                group = SIMPLIFY_GROUP
            ) {
                SettingSwitch(searchSuggestionEnabled, onChange = common::updateSearchSuggestionEnabled)
            }
        )
        add(
            SettingsEntry(
                key = "plugins",
                category = SettingsCategory.Plugins,
                title = S.settingsDetail.plugins.sectionTitle,
                subtitle = S.settingsDetail.plugins.sectionSubtitle,
                keywords = listOf(S.desktop.settingsCategoryPlugins, S.desktop.kwExtensionsLabel, S.desktop.kwScriptLabel, S.settingsDetail.lyrics.importButton, S.settingsDetail.lyrics.exportButton, S.desktop.kwLayoutLabel, S.desktop.kwAudioSource, S.desktop.kwLyricsSource)
            ) {
                PluginSetting(plugins)
            }
        )
        add(
            rowEntry(
                "lyricFilter", SettingsCategory.Interface, S.desktop.lyricFilter,
                subtitle = S.settingsDetail.lyrics.filterEnableSubtitle,
                keywords = listOf(S.search.typeLyric, S.localMusic.filterGroupTitle, S.desktop.artistBlockAction, S.desktop.kwLyricistLabel, S.desktop.kwComposerLabel, S.desktop.kwCopyrightLabel, S.desktop.kwRegexLabel, S.settingsDetail.lyrics.tabKeywords),
                group = LYRIC_FILTER_GROUP
            ) {
                var editing by remember { mutableStateOf(false) }
                Row(horizontalArrangement = ActionSpacing, verticalAlignment = Alignment.CenterVertically) {
                    SettingsActionButton(S.desktop.editRules, onClick = { editing = true })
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
                    "lyricFilterAmll", SettingsCategory.Interface, S.settingsDetail.lyrics.filterAmllTitle,
                    subtitle = S.settingsDetail.lyrics.filterAmllSubtitle,
                    keywords = listOf(S.search.typeLyric, S.localMusic.filterGroupTitle, "amll", "ttml"),
                    group = LYRIC_FILTER_GROUP
                ) {
                    SettingSwitch(lyricFilter.filterAmll, onChange = common::updateLyricFilterAmll)
                }
            )
            add(
                rowEntry(
                    "lyricFilterLocal", SettingsCategory.Interface, S.settingsDetail.lyrics.filterLocalTitle,
                    subtitle = S.settingsDetail.lyrics.filterLocalSubtitle,
                    keywords = listOf(S.search.typeLyric, S.localMusic.filterGroupTitle, S.nav.onboardingLocal),
                    group = LYRIC_FILTER_GROUP
                ) {
                    SettingSwitch(lyricFilter.filterLocal, onChange = common::updateLyricFilterLocal)
                }
            )
        }
        add(
            rowEntry(
                "desktopLyric", SettingsCategory.Interface, S.desktop.desktopLyricShowTitle,
                keywords = listOf(S.search.typeLyric, S.desktop.kwDesktopLabel, S.desktop.kwFloatingLabel),
                group = DESKTOP_LYRIC_GROUP
            ) {
                SettingSwitch(showDesktopLyric, onChange = common::updateShowDesktopLrc)
            }
        )
        if (showDesktopLyric) addAll(desktopLyricEntries(lyricStyle, lyricLocked, desktop))
        add(
            rowEntry(
                "miniPlayerStyle", SettingsCategory.Interface, S.desktop.miniPlayerStyleTitle,
                subtitle = S.desktop.miniPlayerStyleSubtitle,
                keywords = listOf(S.desktop.kwMiniLabel, S.desktop.kwSmallWindow, S.desktop.shareSectionStyle, S.desktop.miniPlayerStyleBar, S.desktop.miniPlayerStyleCard, S.desktop.miniPlayerStyleLyric),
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
                "miniPlayerAlwaysOnTop", SettingsCategory.Interface, S.desktop.miniPlayerAlwaysOnTopTitle,
                keywords = listOf(S.desktop.kwMiniLabel, S.desktop.kwSmallWindow, S.library.pinAction),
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
                title = S.desktop.titleBarButtonsMenuHeader,
                subtitle = titleBarButtonsSubtitle,
                keywords = TitleBarButton.entries.map { it.title } + listOf(S.desktop.kwTitleBar, S.desktop.kwTopLabel, S.desktop.kwButtonsLabel, S.playlist.sortDefault, S.settingsDetail.playbackDownload.visibilityShow, S.settingsDetail.playbackDownload.visibilityHide, S.playlist.editAction)
            ) {
                TitleBarButtonsSettingRow(titleBarLayout, titleBarButtonsSubtitle, desktop::updateTitleBarLayout)
            }
        )
        add(
            SettingsEntry(
                key = "libraryShortcuts",
                category = SettingsCategory.Interface,
                title = S.desktop.libraryShortcutsTitle,
                subtitle = libraryShortcutsSubtitle,
                keywords = LibraryShortcut.entries.map { it.title } + listOf(S.nav.tabLibrary, S.desktop.kwShortcutsLabel, S.desktop.kwEntryLabel, S.desktop.kwSidebarLabel, S.playlist.sortDefault, S.settingsDetail.playbackDownload.visibilityShow, S.settingsDetail.playbackDownload.visibilityHide)
            ) {
                LibraryShortcutSettingRow(libraryShortcuts, libraryShortcutsSubtitle, desktop::updateLibraryShortcuts)
            }
        )
        add(
            SettingsEntry(
                key = "cardLayout",
                category = SettingsCategory.Interface,
                title = S.desktop.nowPlayingCardsTitle,
                subtitle = cardLayoutSubtitle,
                keywords = SupportedInfoCards.map { it.title } + listOf(S.desktop.kwPanelLabel, S.playlist.sortDefault, S.settingsDetail.playbackDownload.visibilityShow, S.settingsDetail.playbackDownload.visibilityHide, S.desktop.kwCardLabel)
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
                title = S.settings.uiScaleTitle,
                subtitle = S.desktop.uiScaleSubtitleDesktop,
                keywords = listOf(S.desktop.kwZoomLabel, S.desktop.kwMagnifyLabel, S.localMusic.detailSizeLabel, "dpi", S.player.share.fontOptionFamily)
            ) {
                UiScaleSetting(uiScalePercent, common::updateUiScalePercent)
            }
        )
        add(
            rowEntry(
                "uiAnimations", SettingsCategory.Interface, S.settings.uiAnimationsTitle,
                subtitle = S.settings.uiAnimationsSubtitle,
                keywords = listOf(S.desktop.kwAnimationLabel, S.desktop.kwTransitionLabel, S.desktop.kwReduceMotion, S.desktop.kwSmoothLabel)
            ) {
                SettingSwitch(uiAnimationsEnabled, onChange = common::updateUiAnimationsEnabled)
            }
        )
        add(
            rowEntry(
                "renderBackend", SettingsCategory.Interface, S.desktop.renderBackendTitle,
                subtitle = S.desktop.renderBackendSubtitle,
                keywords = listOf(S.desktop.kwRenderLabel, "gpu", S.desktop.kwGpuLabel, S.desktop.kwHardwareAcceleration, S.desktop.kwBlackScreen, S.desktop.kwFlickerLabel, "directx", "opengl")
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
                "closeAction", SettingsCategory.System, S.desktop.closeActionTitle,
                keywords = listOf(S.common.close, S.desktop.kwTrayLabel, S.common.logoutShort, S.desktop.windowMinimizeDesc)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CloseOption(S.desktop.closeActionMinimizeToTray, closeAction == CloseAction.TRAY) {
                        desktop.updateCloseAction(CloseAction.TRAY)
                    }
                    CloseOption(S.desktop.closeActionExit, closeAction == CloseAction.EXIT) {
                        desktop.updateCloseAction(CloseAction.EXIT)
                    }
                }
            }
        )
        add(
            SettingsEntry(
                key = "autoStart",
                category = SettingsCategory.System,
                title = S.desktop.autoStartTitle,
                subtitle = desktop.autoStartUnavailableReason,
                keywords = listOf(S.desktop.kwBootLabel, S.desktop.kwAutoStart, S.desktop.kwStartupLabel, S.auth.loginTitle)
            ) {
                AutoStartRow(desktop)
            }
        )
        add(
            rowEntry(
                "clipboardLink", SettingsCategory.System, S.settings.systemClipboardLinkTitle,
                subtitle = S.settings.systemClipboardLinkSubtitle,
                keywords = listOf(S.desktop.kwClipboardLabel, S.common.linkSourceLabel, S.playlist.shareDesc, S.common.platformNetease, S.desktop.kwRecognizeLabel)
            ) {
                SettingSwitch(clipboardLinkEnabled, onChange = common::updateClipboardLinkEnabled)
            }
        )
        add(
            rowEntry(
                "logLevel", SettingsCategory.System, S.settingsDetail.accountAbout.logLevelTitle,
                subtitle = S.desktop.moreDetailHelpsTroubleshootingTakesEffect,
                keywords = listOf(S.desktop.kwLogLabel, S.desktop.kwDebugLabel, "debug")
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
                "logFile", SettingsCategory.System, S.desktop.logFileTitle,
                subtitle = "${formatFileSize(logBytes)} · ${desktop.logDir.absolutePath}",
                keywords = listOf(S.desktop.kwLogLabel, S.desktop.kwFolderLabel, S.desktop.hotkeyClearDesc, S.desktop.kwCleanUp)
            ) {
                Row(horizontalArrangement = ActionSpacing, verticalAlignment = Alignment.CenterVertically) {
                    SettingsActionButton(S.desktop.logOpenDirButton, onClick = {
                        if (!openDirectory(desktop.logDir)) navigator.showMessage(AppI18n.current.desktop.logOpenDirFailedToast)
                    })
                    SettingsActionButton(S.desktop.hotkeyClearDesc, onClick = desktop::clearLogs, danger = true)
                }
            }
        )
        add(
            rowEntry(
                "useRealIp", SettingsCategory.Network, S.settingsDetail.networkStorage.useRealIpTitle,
                subtitle = S.desktop.requestsMayBeRestrictedOnOverseas,
                keywords = listOf(S.desktop.kwMainlandChina, "ip", S.desktop.kwOverseasLabel, S.desktop.kwSpoofLabel, "realip", S.desktop.kwRestrictionLabel),
                group = NETWORK_ACCESS_GROUP
            ) {
                SettingSwitch(useRealIp, onChange = common::updateUseRealIp)
            }
        )
        if (useRealIp) {
            add(
                rowEntry(
                    "realIpValue", SettingsCategory.Network, S.desktop.customIp,
                    subtitle = realIpValue.ifBlank { S.desktop.notSetUsingARandomMainland },
                    keywords = listOf(S.desktop.kwMainlandChina, "ip", S.desktop.themeCustomTooltip, S.desktop.kwSpoofLabel),
                    group = NETWORK_ACCESS_GROUP
                ) {
                    DesktopRealIpInput(currentIp = realIpValue, onSave = common::updateRealIpValue)
                }
            )
        }
        add(
            rowEntry(
                "lanLinkEnabled", SettingsCategory.Network, S.settingsDetail.networkStorage.lanLinkTitle,
                subtitle = S.desktop.pairWithTheMobileAppOn,
                keywords = listOf(S.desktop.kwLanLabel, S.desktop.kwLinkLabel, S.desktop.kwSyncLabel, S.settingsDetail.networkStorage.pairButton, S.desktop.kwPhoneLabel, S.common.linkTypePlaylist, S.desktop.kwLikedLabel),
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
                    title = S.settingsDetail.networkStorage.lanPlaybackModeTitle,
                    subtitle = S.settingsDetail.networkStorage.lanPlaybackModeSubtitle,
                    keywords = listOf(S.desktop.kwLanLabel, S.desktop.kwLinkLabel, S.system.notificationPlayMode, S.settingsDetail.networkStorage.lanSingleDeviceTitle, S.settingsDetail.networkStorage.lanIndependentTitle, S.desktop.kwHandoffLabel, S.desktop.kwSyncLabel),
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
                    title = S.desktop.lanLinkStatusTitle,
                    subtitle = lanLinkConnectedDevice?.let { "${it.deviceName} · $lanLinkSyncMessage" } ?: lanLinkSyncMessage,
                    keywords = listOf(S.desktop.kwLanLabel, S.desktop.kwLinkLabel, S.desktop.kwPairingCode, S.desktop.lanLinkPairNewDeviceButton, S.desktop.kwSyncLabel, S.desktop.kwStatusLabel),
                    group = LAN_LINK_GROUP
                ) {
                    val statusSubtitle = lanLinkConnectedDevice?.let { "${it.deviceName} · $lanLinkSyncMessage" } ?: lanLinkSyncMessage
                    val mismatch = lanLinkSyncState == LanLinkSyncState.ACCOUNT_MISMATCH
                    Column {
                        SettingRow(
                            title = S.desktop.lanLinkStatusTitle,
                            subtitle = statusSubtitle,
                            subtitleColor = if (mismatch) DesktopColors.Accent else DesktopColors.TextGray
                        ) {
                            SettingsActionButton(S.desktop.lanLinkPairNewDeviceButton, onClick = lanLink::generatePairingCode)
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
                    title = S.settingsDetail.networkStorage.pairedDevicesTitle,
                    subtitle = if (lanLinkPairedDevices.isEmpty()) S.desktop.noPairedMobileDevices else S.desktop.lanLinkPairedCountSubtitle(lanLinkPairedDevices.size),
                    keywords = listOf(S.desktop.kwLanLabel, S.desktop.kwLinkLabel, S.desktop.lanLinkPairedBadge, S.nav.miniDeviceDesc, S.settingsDetail.networkStorage.unpairButton),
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
                    "mediaKeys", SettingsCategory.Hotkeys, S.desktop.mediaKeysTitle,
                    subtitle = if (mediaSessionAvailable) null else S.desktop.mediaKeysFallbackSubtitle,
                    keywords = listOf(S.desktop.kwMediaKeys, S.desktop.kwSystemPlayback, "smtc", S.desktop.hotkeysCategory)
                ) {
                    SettingSwitch(mediaKeysEnabled, onChange = desktop::updateMediaKeysEnabled)
                }
            )
            add(
                SettingsEntry(
                    key = "hotkeys",
                    category = SettingsCategory.Hotkeys,
                    title = S.desktop.globalHotkeysTitle,
                    subtitle = S.desktop.globalHotkeysSubtitle,
                    keywords = HotkeyActionLabels + hotkeyMap.values.mapNotNull { it?.label } + listOf(S.desktop.hotkeysCategory, S.desktop.kwHotkeysLabel, S.desktop.kwRecordLabel)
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
                title = S.desktop.currentVersion,
                keywords = listOf(S.desktop.kwVersionLabel, S.settingsDetail.playbackDownload.ffmpegButtonUpdate, S.settingsDetail.plugins.upgradeButton, "version")
            ) {
                val update = availableUpdate
                SettingRow(
                    title = S.desktop.currentVersion,
                    subtitle = update?.let { S.desktop.updateAvailableSubtitle(appVersionLabel(), it.versionName, it.isPrerelease) }
                        ?: appVersionLabel(),
                    subtitleColor = if (update != null) DesktopColors.Accent else DesktopColors.TextGray
                ) {
                    Row(horizontalArrangement = ActionSpacing, verticalAlignment = Alignment.CenterVertically) {
                        if (update != null) SettingsActionButton(S.desktop.updateViewNewVersionButton, onClick = updateChecker::showDialog)
                        SettingsActionButton(S.settingsDetail.playbackDownload.ffmpegButtonCheckUpdate, onClick = { updateChecker.checkForUpdate(manual = true) })
                    }
                }
            }
        )
        add(
            rowEntry(
                "autoCheckUpdate", SettingsCategory.About, S.settingsDetail.accountAbout.autoCheckUpdateTitle,
                subtitle = S.settingsDetail.accountAbout.autoCheckUpdateSubtitle,
                keywords = listOf(S.settingsDetail.playbackDownload.ffmpegButtonUpdate, S.settingsDetail.plugins.upgradeButton, S.desktop.renderBackendAuto)
            ) {
                SettingSwitch(autoCheckUpdate, onChange = common::updateAutoCheckUpdateEnabled)
            }
        )
        add(
            rowEntry(
                "allowPrerelease", SettingsCategory.About, S.settingsDetail.accountAbout.prereleaseChannelTitle,
                subtitle = S.settingsDetail.accountAbout.prereleaseChannelSubtitle,
                keywords = listOf(S.settingsDetail.playbackDownload.ffmpegButtonUpdate, S.desktop.kwBetaLabel, S.desktop.kwPreRelease, "beta", "rc")
            ) {
                SettingSwitch(allowPrerelease, onChange = common::updateAllowPrereleaseChannel)
            }
        )
        add(
            rowEntry(
                "projectHome", SettingsCategory.About, S.desktop.projectHome,
                subtitle = UpdateRepository.REPOSITORY_URL,
                keywords = listOf("github", S.nav.tabHome, S.desktop.kwFeedbackLabel, S.desktop.kwSourceCode)
            ) {
                SettingsActionButton(S.common.open, onClick = {
                    if (!openInBrowser(UpdateRepository.REPOSITORY_URL)) navigator.showMessage(AppI18n.current.common.cannotOpenBrowser)
                })
            }
        )
        add(
            rowEntry(
                "qqGroup", SettingsCategory.About, S.settingsDetail.accountAbout.qqGroupTitle,
                subtitle = QQ_GROUP,
                keywords = listOf("qq", S.desktop.kwGroupNumber, S.desktop.kwFeedbackLabel, S.desktop.kwJoinGroup)
            ) {
                val clipboard = LocalClipboardManager.current
                SettingsActionButton(S.social.comment.actionCopy, onClick = {
                    clipboard.setText(AnnotatedString(QQ_GROUP))
                    navigator.showMessage(AppI18n.current.settingsDetail.accountAbout.qqGroupCopiedToast)
                })
            }
        )
        add(
            SettingsEntry(
                key = "openSourceCredits",
                category = SettingsCategory.About,
                title = S.desktop.specialThanks,
                subtitle = OpenSourceCredits.INTRO,
                keywords = listOf(S.desktop.kwCreditsLabel, S.desktop.kwThanksLabel, S.desktop.kwOpenSource, S.desktop.kwProjectLabel) + OpenSourceCredits.all.map { it.name },
                group = S.desktop.specialThanks
            ) {
                Text(OpenSourceCredits.INTRO, color = DesktopColors.TextGray, fontSize = 12.sp)
                OpenSourceCredits.all.forEach { credit ->
                    SettingRow(credit.name, credit.description) {
                        SettingsActionButton(S.common.open, onClick = {
                            if (!openInBrowser(credit.url)) navigator.showMessage(AppI18n.current.common.cannotOpenBrowser)
                        })
                    }
                }
            }
        )
    }
}

private const val QQ_GROUP = "331832966"
private val LOCAL_MUSIC_GROUP: String get() = AppI18n.current.desktop.titleBarLocalMusic
private val LocalMinDurationOptions = listOf(0, 30, 60, 90, 120)

private fun localMusicEntries(
    repository: LocalLibraryRepository,
    filter: LocalScanFilter,
    scan: LocalScanState,
    loadFailed: Boolean,
    scope: CoroutineScope
): List<SettingsEntry> {
    val scanSubtitle = when {
        loadFailed -> AppI18n.current.desktop.localDbFailedCheckLogs
        scan is LocalScanState.Scanning -> AppI18n.current.desktop.localScanShortProgress(scan.done, scan.total)
        else -> AppI18n.current.desktop.localScanAutoOnStartup
    }
    val excludedSubtitle = if (filter.excludedFolders.isEmpty()) AppI18n.current.desktop.localScanExcludedEmpty else AppI18n.current.desktop.localScanExcludedCount(filter.excludedFolders.size)
    return listOf(
        rowEntry(
            "localMinDuration", SettingsCategory.Storage, AppI18n.current.desktop.ignoreShortAudio,
            subtitle = AppI18n.current.desktop.skipAudioThatsTooShortWhen,
            keywords = listOf(AppI18n.current.nav.onboardingLocal, AppI18n.current.desktop.kwScanLabel, AppI18n.current.desktop.playlistHeaderDuration, AppI18n.current.localMusic.filterGroupTitle),
            group = LOCAL_MUSIC_GROUP
        ) {
            SettingsDropdown(
                options = LocalMinDurationOptions,
                current = filter.minDurationSec,
                label = { if (it == 0) AppI18n.current.localMusic.noFilterLabel else AppI18n.current.desktop.localScanSecondsShort(it) },
                onSelect = { repository.updateFilter(filter.copy(minDurationSec = it)) }
            )
        },
        SettingsEntry(
            key = "localExcludedFolders",
            category = SettingsCategory.Storage,
            title = AppI18n.current.desktop.localScanExcludedTitle,
            subtitle = excludedSubtitle,
            keywords = listOf(AppI18n.current.nav.onboardingLocal, AppI18n.current.desktop.kwScanLabel, AppI18n.current.desktop.kwExcludeLabel, AppI18n.current.localMusic.tabFolders, AppI18n.current.localMusic.filterGroupTitle),
            group = LOCAL_MUSIC_GROUP
        ) {
            Column {
                SettingRow(S.desktop.localScanExcludedTitle, excludedSubtitle) {
                    SettingsActionButton(S.playlist.addAction, onClick = {
                        scope.launch {
                            chooseDirectory(musicHome, AppI18n.current.desktop.pickExcludedFolderTitle)?.let { folder ->
                                repository.updateFilter(filter.copy(excludedFolders = filter.excludedFolders + folder.absolutePath))
                            }
                        }
                    })
                }
                filter.excludedFolders.forEach { folder ->
                    SettingRow(folder, null) {
                        SettingsActionButton(S.localMusic.removeAction, onClick = {
                            repository.updateFilter(filter.copy(excludedFolders = filter.excludedFolders - folder))
                        })
                    }
                }
            }
        },
        rowEntry(
            "localRescan", SettingsCategory.Storage, AppI18n.current.desktop.rescanLocalMusic,
            subtitle = scanSubtitle,
            keywords = listOf(AppI18n.current.nav.onboardingLocal, AppI18n.current.desktop.kwScanLabel, AppI18n.current.playlist.refreshAction),
            group = LOCAL_MUSIC_GROUP
        ) {
            SettingsActionButton(S.desktop.localScanNowButton, onClick = repository::rescan, enabled = scan is LocalScanState.Idle)
        }
    )
}

private fun appVersionLabel(): String = when {
    !AppInfo.isRelease -> AppI18n.current.desktop.appVersionDev(AppInfo.version)
    AppInfo.isPrerelease -> AppI18n.current.desktop.versionBeta(AppInfo.version)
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
                Text(S.settings.uiScaleTitle, color = DesktopColors.TextPrimary, fontSize = 14.sp)
                Text(S.desktop.uiScaleSubtitleDesktop, color = DesktopColors.TextGray, fontSize = 12.sp)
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
        S.desktop.showingCardsExpandToReorderAnd(supported.count { it.visible }, supported.size)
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
                Text(S.desktop.nowPlayingCardsTitle, color = DesktopColors.TextPrimary, fontSize = 14.sp)
                Text(subtitle, color = DesktopColors.TextGray, fontSize = 12.sp)
            }
            Icon(
                if (expanded) MelodiaIcons.ChevronUp else MelodiaIcons.ChevronDown,
                contentDescription = if (expanded) S.common.collapse else S.common.expand,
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
        S.desktop.showingItemsExpandToReorderAnd(layout.count { it.visible }, layout.size)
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
                Text(S.desktop.libraryShortcutsTitle, color = DesktopColors.TextPrimary, fontSize = 14.sp)
                Text(subtitle, color = DesktopColors.TextGray, fontSize = 12.sp)
            }
            Icon(
                if (expanded) MelodiaIcons.ChevronUp else MelodiaIcons.ChevronDown,
                contentDescription = if (expanded) S.common.collapse else S.common.expand,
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
        S.desktop.titleBarButtonsCollapsed(visibleCount, TitleBarButton.entries.size)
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
                Text(S.desktop.titleBarButtonsMenuHeader, color = DesktopColors.TextPrimary, fontSize = 14.sp)
                Text(subtitle, color = DesktopColors.TextGray, fontSize = 12.sp)
            }
            Icon(
                if (expanded) MelodiaIcons.ChevronUp else MelodiaIcons.ChevronDown,
                contentDescription = if (expanded) S.common.collapse else S.common.expand,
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
    RenderBackend.AUTO -> AppI18n.current.desktop.renderBackendAuto
    RenderBackend.DIRECT3D -> "DirectX"
    RenderBackend.OPENGL -> "OpenGL"
    RenderBackend.SOFTWARE -> AppI18n.current.desktop.renderBackendSoftware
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
    val slotLabel = if (selectedSlot == PlayerButtonSlotTarget.LEFT) S.desktop.playerButtonsLeftSlot else S.desktop.playerButtonsRightSlot

    DesktopDialog(
        title = S.settingsDetail.playbackDownload.playerButtonsTitle,
        onDismiss = onDismiss,
        width = 440.dp,
        actions = {
            DialogButton(S.common.resetToDefault, {
                draft = draft.copy(leftSlot = PlayerButton.SHUFFLE, rightSlot = PlayerButton.REPEAT)
            })
            DialogButton(S.common.cancel, onDismiss)
            DialogButton(S.common.save, {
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
                S.desktop.playerButtonsConfiguring(slotLabel),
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
        title = S.desktop.cacheClearTitle,
        onDismiss = onDismiss,
        width = 340.dp,
        actions = {
            DialogButton(S.common.cancel, onDismiss)
            DialogButton(S.desktop.hotkeyClearDesc, onConfirm, danger = true)
        }
    ) {
        Text(
            S.desktop.cacheClearConfirmMessage,
            color = DesktopColors.TextGray,
            fontSize = 13.sp
        )
    }
}

private fun cacheLimitLabel(bytes: Long): String =
    if (bytes == CacheLimits.UNLIMITED) AppI18n.current.settingsDetail.networkStorage.unlimitedSize else formatFileSize(bytes)

private fun formatSeconds(ms: Int): String = if (ms % 1000 == 0) AppI18n.current.desktop.crossfadeSeconds("${ms / 1000}") else AppI18n.current.desktop.crossfadeSeconds("${ms / 1000.0}")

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
        title = S.desktop.autoStartTitle,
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

    SettingsActionButton(S.desktop.unmConfigButton, onClick = { showDialog = true })

    if (showDialog) {
        DesktopDialog(
            title = S.desktop.unmDialogTitle,
            onDismiss = { showDialog = false },
            width = 440.dp,
            actions = {
                DialogButton(S.playlist.clearDesc, {
                    text = ""
                    onReset()
                    showDialog = false
                }, danger = true)
                DialogButton(S.common.cancel, { showDialog = false })
                DialogButton(S.common.save, {
                    onSave(text.trim())
                    showDialog = false
                }, primary = true)
            }
        ) {
            Text(
                text = S.desktop.unmDialogPrompt,
                color = DesktopColors.TextGray,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            // 复制来的地址常带换行，单行输入框只显示首行会像是空的
            DialogTextField(value = text, onValueChange = { text = it.filterNot(Char::isWhitespace) }, placeholder = S.desktop.unmDialogPlaceholder)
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

    SettingsActionButton(S.desktop.realIpConfigButton, onClick = { showDialog = true })

    if (showDialog) {
        DesktopDialog(
            title = S.desktop.realIpDialogTitle,
            onDismiss = { showDialog = false },
            width = 400.dp,
            actions = {
                DialogButton(S.playlist.clearDesc, {
                    onSave("")
                    showDialog = false
                }, danger = true)
                DialogButton(S.common.cancel, { showDialog = false })
                DialogButton(S.common.save, {
                    onSave(trimmed)
                    showDialog = false
                }, primary = true, enabled = valid)
            }
        ) {
            Text(
                text = if (valid) S.desktop.realIpDialogPrompt else S.desktop.realIpDialogInvalid,
                color = if (valid) DesktopColors.TextGray else DesktopColors.Accent,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            DialogTextField(value = text, onValueChange = { text = it.filterNot(Char::isWhitespace) }, placeholder = S.desktop.realIpDialogPlaceholder)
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
        title = S.desktop.lanLinkPairNewDeviceButton,
        onDismiss = onDismiss,
        width = 380.dp,
        actions = {
            DialogButton(S.desktop.lanLinkRefreshCodeButton, onRefresh)
            DialogButton(S.common.close, onDismiss, primary = true)
        }
    ) {
        Text(
            text = S.desktop.lanLinkPairInstructions,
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
            text = S.desktop.lanLinkPairCountdown(remainingSeconds, remainingAttempts),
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
        SettingRow(S.settingsDetail.networkStorage.pairedDevicesTitle, S.desktop.noPairedMobileDevices) {}
        return
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(S.settingsDetail.networkStorage.pairedDevicesTitle, color = DesktopColors.TextPrimary, fontSize = 14.sp)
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
                        text = if (isConnected) S.settingsDetail.networkStorage.pairedConnectedStatus(syncMessage) else S.desktop.lanLinkPairedBadge,
                        color = if (isConnected) DesktopColors.AccentText else DesktopColors.TextGray,
                        fontSize = 11.sp
                    )
                }
                HoverReveal(revealed = hovered) {
                    SettingsActionButton(S.settingsDetail.networkStorage.unpairButton, onClick = { onUnpair(device.deviceId) }, danger = true)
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
        Text(S.settingsDetail.networkStorage.lanPlaybackModeTitle, color = DesktopColors.TextPrimary, fontSize = 14.sp)
        Text(
            S.settingsDetail.networkStorage.lanPlaybackModeSubtitle,
            color = DesktopColors.TextGray,
            fontSize = 12.sp
        )
        LanLinkPlaybackModeOptionRow(
            title = S.settingsDetail.networkStorage.lanSingleDeviceTitle,
            description = S.settingsDetail.networkStorage.lanSingleDeviceSubtitle,
            selected = current == LanLinkPlaybackMode.SINGLE_DEVICE,
            onClick = { onSelect(LanLinkPlaybackMode.SINGLE_DEVICE) }
        )
        LanLinkPlaybackModeOptionRow(
            title = S.settingsDetail.networkStorage.lanIndependentTitle,
            description = S.settingsDetail.networkStorage.lanIndependentSubtitle,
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
    KugouClientMode.LITE -> AppI18n.current.settingsDetail.accountAbout.kugouModeLiteOptionTitle
    KugouClientMode.STANDARD -> AppI18n.current.desktop.standardStandard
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
                val displayName = account.nickname.ifBlank { S.desktop.userLabel(account.effectivePlatformUid) }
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
                                    Text(S.desktop.accountActiveBadge, color = DesktopColors.AccentText, fontSize = 10.sp)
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
                                SettingsActionButton(S.common.switchAction, onClick = { onSwitch(account) })
                            }
                            SettingsActionButton(S.common.logoutShort, onClick = { onLogout(account) }, danger = true)
                        }
                    }
                }
            }
        }
    }
}
