package com.lin0721.linmusic.desktop.ui.settings

// 本地模式隐藏在线专属项，本地扫描项归入「扫描设置」分区
internal object SettingsPlatformFilter {

    private val onlineOnlyCategories = setOf(SettingsCategory.Source)

    private val onlineOnlyKeys = setOf(
        "kugouPlatformEnabled", "kugouClientMode",
        "quality", "playbackQuality", "songMaxQuality",
        "downloadDir", "recognizeDownloads", "downloadLyrics", "downloadFallbackHighestQuality",
        "playlistPrivate",
        "searchDefaultKeyword", "hotSearch", "playlistTags", "searchSuggestion",
        "clipboardLink",
        "useRealIp", "realIpValue"
    )

    private val localScanKeys = setOf("localMinDuration", "localExcludedFolders", "localRescan")

    fun apply(entries: List<SettingsEntry>, localMode: Boolean): List<SettingsEntry> {
        if (!localMode) return entries
        return entries
            .filter { it.category !in onlineOnlyCategories && it.key !in onlineOnlyKeys }
            .map { entry ->
                if (entry.key !in localScanKeys) entry
                // 独立分区后不再需要「本地音乐」组标题
                else SettingsEntry(entry.key, SettingsCategory.LocalScan, entry.title, entry.subtitle, entry.keywords, null, entry.content)
            }
    }
}
