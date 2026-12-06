package com.lin0721.linmusic.feature.settings.ui

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.AppLanguage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SettingsPlatformFilterTest {

    @Before
    fun setUp() {
        AppI18n.update(AppLanguage.ZH_CN)
    }

    @After
    fun tearDown() {
        AppI18n.update(AppLanguage.ZH_CN)
    }

    @Test
    fun localModeHidesOnlineOnlySubMenusAndShowsScanSettings() {
        val local = SettingsPlatformFilter.visibleSubMenus(localMode = true)
        val online = SettingsPlatformFilter.visibleSubMenus(localMode = false)

        assertFalse(SettingsSubMenu.QUALITY_SOURCES in local)
        assertTrue(SettingsSubMenu.LOCAL_SCAN in local)
        assertTrue(SettingsSubMenu.NETWORK in local)
        assertTrue(SettingsSubMenu.QUALITY_SOURCES in online)
        assertFalse(SettingsSubMenu.LOCAL_SCAN in online)
    }

    @Test
    fun subtitleOnlyListsVisibleSections() {
        assertEquals("局域网联动", SettingsPlatformFilter.subtitle(SettingsSubMenu.NETWORK, localMode = true))
        assertEquals("网络连接、网络访问", SettingsPlatformFilter.subtitle(SettingsSubMenu.NETWORK, localMode = false))
        assertEquals("存储管理", SettingsPlatformFilter.subtitle(SettingsSubMenu.DOWNLOAD_STORAGE, localMode = true))
        assertEquals("账号", SettingsPlatformFilter.subtitle(SettingsSubMenu.ACCOUNT, localMode = true))
    }

    @Test
    fun searchFiltersOnlineOnlyEntriesInLocalMode() {
        val hiddenInLocal = listOf("热搜榜", "自动播放推荐新歌", "下载目录", "使用国内 IP 地址", "远程 UNM 服务", "启用酷狗音乐平台", "自动识别剪贴板链接")
        hiddenInLocal.forEach { title ->
            assertTrue(title, SettingsSearchIndex.search(title, localMode = false).any { it.title == title })
            assertFalse(title, SettingsSearchIndex.search(title, localMode = true).any { it.title == title })
        }

        val keptInLocal = listOf("局域网联动", "清理缓存", "首页最近播放", "过滤 AMLL 歌词", "插件")
        keptInLocal.forEach { title ->
            assertTrue(title, SettingsSearchIndex.search(title, localMode = true).any { it.title == title })
        }
    }

    @Test
    fun scanSettingsSearchableOnlyInLocalMode() {
        assertTrue(SettingsSearchIndex.search("授权文件夹", localMode = true).any { it.subMenu == SettingsSubMenu.LOCAL_SCAN })
        assertFalse(SettingsSearchIndex.search("授权文件夹", localMode = false).any { it.subMenu == SettingsSubMenu.LOCAL_SCAN })
    }

    @Test
    fun bilingualLanguageSearchAndEnglishFilteringWork() {
        listOf("语言", "language", "English").forEach { query ->
            val zhResults = SettingsSearchIndex.search(query, localMode = false)
            assertTrue("Missing language entry in zh-CN for $query", zhResults.any {
                it.id == "appearance_language" && it.subMenu == SettingsSubMenu.APPEARANCE
            })
        }

        AppI18n.update(AppLanguage.EN)
        assertEquals("LAN Link", SettingsPlatformFilter.subtitle(SettingsSubMenu.NETWORK, localMode = true))
        assertEquals("Connection, Network Access", SettingsPlatformFilter.subtitle(SettingsSubMenu.NETWORK, localMode = false))
        assertFalse(SettingsSearchIndex.search("Trending Searches", localMode = true).any { it.id == "appearance_hot_search" })
        assertTrue(SettingsSearchIndex.search("Trending Searches", localMode = false).any { it.id == "appearance_hot_search" })

        listOf("语言", "language", "English").forEach { query ->
            val enResults = SettingsSearchIndex.search(query, localMode = false)
            assertTrue("Missing language entry in en for $query", enResults.any {
                it.id == "appearance_language" && it.subMenu == SettingsSubMenu.APPEARANCE && it.title == "Language"
            })
        }
    }
}
