package com.lin0721.linmusic.desktop.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsPlatformFilterTest {

    private fun entry(key: String, category: SettingsCategory, group: String? = null) =
        SettingsEntry(key = key, category = category, title = key, group = group) {}

    private val sample = listOf(
        entry("kugouPlatformEnabled", SettingsCategory.Account, "酷狗平台配置"),
        entry("accountNeteaseList", SettingsCategory.Account, "网易云音乐"),
        entry("fallback", SettingsCategory.Source),
        entry("downloadDir", SettingsCategory.Storage, "下载"),
        entry("cacheLimit", SettingsCategory.Storage, "缓存"),
        entry("hotSearch", SettingsCategory.Interface, "界面精简"),
        entry("homeRecentPlay", SettingsCategory.Interface, "界面精简"),
        entry("useRealIp", SettingsCategory.Network, "网络访问"),
        entry("lanLinkEnabled", SettingsCategory.Network, "局域网联动"),
        entry("clipboardLink", SettingsCategory.System),
        entry("hotkeys", SettingsCategory.Hotkeys),
        entry("lyricFilterAmll", SettingsCategory.Interface, "歌词过滤"),
        entry("localMinDuration", SettingsCategory.Storage, "本地音乐")
    )

    @Test
    fun onlineModeKeepsEntriesUntouched() {
        assertSame(sample, SettingsPlatformFilter.apply(sample, localMode = false))
    }

    @Test
    fun localModeHidesOnlineOnlyEntries() {
        val keys = SettingsPlatformFilter.apply(sample, localMode = true).map { it.key }
        listOf("kugouPlatformEnabled", "fallback", "downloadDir", "hotSearch", "useRealIp", "clipboardLink").forEach {
            assertFalse(it, it in keys)
        }
        listOf("accountNeteaseList", "cacheLimit", "homeRecentPlay", "lanLinkEnabled", "hotkeys", "lyricFilterAmll", "localMinDuration").forEach {
            assertTrue(it, it in keys)
        }
    }

    @Test
    fun localModeMovesScanEntriesIntoScanCategory() {
        val scan = SettingsPlatformFilter.apply(sample, localMode = true).single { it.key == "localMinDuration" }
        assertEquals(SettingsCategory.LocalScan, scan.category)
        assertNull(scan.group)
    }
}
