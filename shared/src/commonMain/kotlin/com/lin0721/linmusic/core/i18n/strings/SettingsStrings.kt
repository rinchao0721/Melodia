package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

@Immutable
data class SettingsSubMenuText(
    val title: String,
    val sectionTitles: List<String>
)

@Immutable
data class SettingsSearchEntryText(
    val id: String,
    val subMenuKey: String,
    val sectionIndex: Int,
    val title: String,
    val keywords: String
)

// 设置首页、子菜单标题与分组、外观设置页及搜索索引文案
@Immutable
interface SettingsStrings {
    val settingsTitle: String
    val searchPlaceholder: String
    val searchNoResult: String
    val generalSettingsGroup: String
    val logoutCurrentAccount: String
    val listSeparator: String

    val subMenuAccount: SettingsSubMenuText
    val subMenuLocalScan: SettingsSubMenuText
    val subMenuPlayback: SettingsSubMenuText
    val subMenuQualitySources: SettingsSubMenuText
    val subMenuDownloadStorage: SettingsSubMenuText
    val subMenuNetwork: SettingsSubMenuText
    val subMenuLyrics: SettingsSubMenuText
    val subMenuAppearance: SettingsSubMenuText
    val subMenuSystem: SettingsSubMenuText
    val subMenuAbout: SettingsSubMenuText

    // 语言设置
    val languageTitle: String
    val languagePickerTitle: String
    val languageSystem: String
    val languageZhCn: String
    val languageEn: String

    // 主题设置
    val themeTitle: String
    val themeSubtitle: String
    val themeModeDark: String
    val themeModeLight: String
    val themeModeSystem: String
    val accentLabel: String
    val darkAccentLabel: String
    val lightAccentLabel: String
    val accentCustom: String
    val accentDynamic: String
    val dynamicSelectedDesc: String
    val addCustomAccentDesc: String
    val editCustomAccentDesc: String
    val customDarkAccentTitle: String
    val customLightAccentTitle: String
    val colorHue: String
    val colorSaturation: String
    val colorBrightness: String
    val invalidHexHint: String
    val lowContrastHint: String
    val accentNeteaseRed: String
    val accentCoral: String
    val accentAmber: String
    val accentGreen: String
    val accentSky: String
    val accentViolet: String
    val accentOrange: String
    val accentLightGreen: String
    val accentBlue: String
    val accentLightViolet: String
    val accentRose: String

    // 皮肤设置
    val skinTitle: String
    val skinSubtitle: String
    val skinDefaultName: String
    val skinDefaultSubtitle: String
    val skinPresetSubtitle: String
    val skinUnknownAuthor: String
    val skinImporting: String
    val skinImport: String
    val skinExportCurrent: String
    val skinImportFailedTitle: String
    val skinDeleteTitle: String
    val skinDeleteActiveHint: String
    val skinDeleteDesc: String
    val skinLockAccentHint: String
    val skinSupportsBothModes: String
    val skinDarkOnly: String
    val skinLightOnly: String
    val skinIncludesBackdrop: String
    val skinIncludesLayouts: String
    val skinContrastFixedTitle: String
    val skinWarningsTitle: String
    val skinConflictMessage: String
    val skinSaveAsNew: String
    val skinReplaceAndApply: String
    val skinImportAndApply: String
    val skinCoverHeader: String
    val skinCoverCards: String
    val skinCoverPlayer: String

    // 字体设置
    val fontTitle: String
    val fontManage: String
    val fontPerRole: String
    val fontManageTitle: String
    val fontImport: String
    val fontEmpty: String
    val fontHasChinese: String
    val fontPreviewSample: String
    val fontImportPartialFailedTitle: String
    val fontFollowSkin: String
    val fontFollowGlobal: String
    val fontFigtree: String
    val fontSystemDefault: String
    val fontMonospace: String
    val fontFallbackDefault: String
    val fontRoleGlobal: String
    val fontRoleTitle: String
    val fontRoleLyrics: String
    val fontRoleNumbers: String
    val fontImportCreateTempDirFailed: String
    val fontImportCannotReadFile: String
    val fontImportEmptyFile: String
    val fontImportNoPermission: String

    // 外观：显示、底栏、播放页布局、界面精简
    val uiScaleTitle: String
    val uiScaleSubtitle: String
    val uiAnimationsTitle: String
    val uiAnimationsSubtitle: String
    val predictiveBackTitle: String
    val predictiveBackSubtitle: String
    val playlistTrackIndexTitle: String
    val playlistTrackIndexSubtitle: String
    val alwaysShowLikedBadgeTitle: String
    val alwaysShowLikedBadgeSubtitle: String

    val bottomBarCustomizationTitle: String
    val bottomBarGradientTitle: String
    val bottomBarGradientSubtitle: String
    val startInLibraryTitle: String
    val startInLibrarySubtitle: String
    val bottomBarSheetTitle: String
    val bottomBarIconOnlyTitle: String
    val bottomBarIconOnlySubtitle: String
    val bottomBarDragHint: String

    val playerModeAuto: String
    val playerModeFullscreen: String
    val playerModeSide: String
    val playerModeAutoSubtitle: String
    val playerModeFullscreenSubtitle: String
    val playerModePickerTitle: String
    val sidePositionRight: String
    val sidePositionLeft: String
    val sidePositionPickerTitle: String
    val sidePlayerPinnedTitle: String
    val sidePlayerPinnedSubtitle: String

    val homeRecentPlayTitle: String
    val homeRecentPlaySubtitle: String
    val homeForYouTitle: String
    val homeForYouSubtitle: String
    val homeSearchButtonTitle: String
    val homeSearchButtonSubtitle: String
    val sidebarMessageTitle: String
    val sidebarMessageSubtitle: String
    val searchDefaultKeywordTitle: String
    val searchDefaultKeywordSubtitle: String
    val hotSearchTitle: String
    val hotSearchSubtitle: String
    val playlistTagsTitle: String
    val playlistTagsSubtitle: String
    val searchSuggestionTitle: String
    val searchSuggestionSubtitle: String

    // 系统与集成
    val systemLockscreenTitle: String
    val systemLockscreenSubtitle: String
    val systemCarModeTitle: String
    val systemCarModeSubtitle: String
    val systemClipboardLinkTitle: String
    val systemClipboardLinkSubtitle: String
    val systemImmersiveTitle: String
    val systemImmersiveSubtitle: String
    val systemEdgeToEdgeCardsTitle: String
    val systemEdgeToEdgeCardsSubtitle: String

    val searchEntries: List<SettingsSearchEntryText>

    fun accentSelectedDesc(name: String): String
    fun skinDeleteConfirm(name: String, activeHint: String): String
    fun skinVersion(version: String): String
    fun skinMoreReportItems(count: Int): String
    fun skinCoverFixedColor(group: String): String
    fun skinCoverBackdrop(group: String): String
    fun fontCurrentGlobal(name: String): String
    fun fontFaceCount(count: Int): String
    fun fontImportedToast(count: Int): String
    fun fontDeletedToast(name: String): String
    fun fontImportReadFailed(reason: String): String
    fun bottomBarCustomizationSubtitle(enabledItems: String): String
    fun playerPageModeTitle(modeLabel: String): String
    fun playerModeSideSubtitle(positionLabel: String): String
    fun sidePlayerPositionTitle(positionLabel: String): String
    fun sidePlayerPositionSubtitle(positionLabel: String): String
}
