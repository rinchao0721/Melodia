package com.lin0721.linmusic.feature.settings.ui

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.EnStrings
import com.lin0721.linmusic.core.i18n.ZhCnStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsStrings
import com.lin0721.linmusic.feature.settings.ui.SettingsSubMenu.*

// 按当前浏览平台过滤设置：本地模式隐藏在线专属项，仅本地模式显示本地专属分类
object SettingsPlatformFilter {

    private val onlineOnlySubMenus = setOf(QUALITY_SOURCES)
    private val localOnlySubMenus = setOf(LOCAL_SCAN)

    // 按分组下标登记，与语言无关
    private val onlineOnlySectionIndices: Map<SettingsSubMenu, Set<Int>> = mapOf(
        ACCOUNT to setOf(1),
        DOWNLOAD_STORAGE to setOf(0),
        NETWORK to setOf(0, 1)
    )

    // 按搜索索引稳定 ID 登记，与语言无关
    private val onlineOnlyEntryIds: Set<String> = setOf(
        "playback_auto_play_next",
        "appearance_home_for_you",
        "appearance_search_default_kw",
        "appearance_hot_search",
        "appearance_playlist_tags",
        "appearance_search_suggestion",
        "system_clipboard_link"
    )

    // 兼容按条目标题过滤的调用方，同时覆盖中英文标题
    private val onlineOnlyItemsBySubMenu: Map<SettingsSubMenu, Set<String>> by lazy {
        mapOf(
            PLAYBACK to titlesFor("playback_auto_play_next"),
            APPEARANCE to titlesFor(
                "appearance_home_for_you",
                "appearance_search_default_kw",
                "appearance_hot_search",
                "appearance_playlist_tags",
                "appearance_search_suggestion"
            ),
            SYSTEM to titlesFor("system_clipboard_link")
        )
    }

    private fun titlesFor(vararg ids: String): Set<String> {
        val idSet = ids.toSet()
        return buildSet {
            ZhCnStrings.settings.searchEntries.filter { it.id in idSet }.forEach { add(it.title) }
            EnStrings.settings.searchEntries.filter { it.id in idSet }.forEach { add(it.title) }
        }
    }

    fun isSubMenuVisible(subMenu: SettingsSubMenu, localMode: Boolean): Boolean =
        if (localMode) subMenu !in onlineOnlySubMenus else subMenu !in localOnlySubMenus

    fun isSectionVisible(subMenu: SettingsSubMenu, sectionIndex: Int, localMode: Boolean): Boolean =
        isSubMenuVisible(subMenu, localMode) &&
            !(localMode && sectionIndex in onlineOnlySectionIndices[subMenu].orEmpty())

    fun isSectionVisible(subMenu: SettingsSubMenu, section: String, localMode: Boolean): Boolean {
        if (!isSubMenuVisible(subMenu, localMode)) return false
        if (!localMode) return true
        val index = subMenu.text(AppI18n.current.settings).sectionTitles.indexOf(section).takeIf { it >= 0 }
            ?: subMenu.text(ZhCnStrings.settings).sectionTitles.indexOf(section).takeIf { it >= 0 }
            ?: subMenu.text(EnStrings.settings).sectionTitles.indexOf(section)
        return index < 0 || index !in onlineOnlySectionIndices[subMenu].orEmpty()
    }

    fun isItemVisible(subMenu: SettingsSubMenu, title: String, localMode: Boolean): Boolean =
        !(localMode && title in onlineOnlyItemsBySubMenu[subMenu].orEmpty())

    fun visibleSubMenus(localMode: Boolean): List<SettingsSubMenu> =
        SettingsSubMenu.entries.filter { isSubMenuVisible(it, localMode) }

    // 主菜单副标题取前两个可见分组
    fun subtitle(
        subMenu: SettingsSubMenu,
        localMode: Boolean,
        strings: SettingsStrings = AppI18n.current.settings
    ): String = subMenu.text(strings).sectionTitles
        .filterIndexed { index, _ -> isSectionVisible(subMenu, index, localMode) }
        .take(2)
        .joinToString(strings.listSeparator)

    fun isEntryVisible(entry: SettingsSearchEntry, localMode: Boolean): Boolean =
        isSectionVisible(entry.subMenu, entry.sectionIndex, localMode) &&
            !(localMode && entry.id in onlineOnlyEntryIds)
}
