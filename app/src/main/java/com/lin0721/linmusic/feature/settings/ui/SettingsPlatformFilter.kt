package com.lin0721.linmusic.feature.settings.ui

import com.lin0721.linmusic.feature.settings.ui.SettingsSubMenu.*

// 按当前浏览平台过滤设置：本地模式隐藏在线专属项，仅本地模式显示本地专属分类
object SettingsPlatformFilter {

    private val onlineOnlySubMenus = setOf(QUALITY_SOURCES)
    private val localOnlySubMenus = setOf(LOCAL_SCAN)

    // 按分组标题登记，整组隐藏
    private val onlineOnlySections: Map<SettingsSubMenu, Set<String>> = mapOf(
        ACCOUNT to setOf("酷狗平台设置"),
        DOWNLOAD_STORAGE to setOf("下载"),
        NETWORK to setOf("网络连接", "网络访问")
    )

    // 按条目标题登记，与子页行标题及搜索条目标题一致
    private val onlineOnlyItems: Map<SettingsSubMenu, Set<String>> = mapOf(
        PLAYBACK to setOf("自动播放推荐新歌"),
        APPEARANCE to setOf("首页为你定制", "搜索框推荐词", "热搜榜", "歌单分类", "搜索联想"),
        SYSTEM to setOf("自动识别剪贴板链接")
    )

    fun isSubMenuVisible(subMenu: SettingsSubMenu, localMode: Boolean): Boolean =
        if (localMode) subMenu !in onlineOnlySubMenus else subMenu !in localOnlySubMenus

    fun isSectionVisible(subMenu: SettingsSubMenu, section: String, localMode: Boolean): Boolean =
        isSubMenuVisible(subMenu, localMode) &&
            !(localMode && section in onlineOnlySections[subMenu].orEmpty())

    fun isItemVisible(subMenu: SettingsSubMenu, title: String, localMode: Boolean): Boolean =
        !(localMode && title in onlineOnlyItems[subMenu].orEmpty())

    fun visibleSubMenus(localMode: Boolean): List<SettingsSubMenu> =
        SettingsSubMenu.entries.filter { isSubMenuVisible(it, localMode) }

    // 主菜单副标题取前两个可见分组
    fun subtitle(subMenu: SettingsSubMenu, localMode: Boolean): String =
        subMenu.sectionTitles
            .filter { isSectionVisible(subMenu, it, localMode) }
            .take(2)
            .joinToString("、")

    fun isEntryVisible(entry: SettingsSearchEntry, localMode: Boolean): Boolean =
        isSectionVisible(entry.subMenu, entry.section, localMode) &&
            isItemVisible(entry.subMenu, entry.title, localMode)
}
