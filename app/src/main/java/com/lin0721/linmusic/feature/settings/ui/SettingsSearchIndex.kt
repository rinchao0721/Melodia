package com.lin0721.linmusic.feature.settings.ui

import android.os.Build
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.EnStrings
import com.lin0721.linmusic.core.i18n.ZhCnStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsSearchEntryText
import com.lin0721.linmusic.core.i18n.strings.SettingsStrings
import com.lin0721.linmusic.core.player.external.FlymeStatusBarLyric

// 设置搜索条目；条件显示的条目只索引到所属子页，不定位具体行
data class SettingsSearchEntry(
    val id: String,
    val title: String,
    val subMenu: SettingsSubMenu,
    val sectionIndex: Int,
    val section: String,
    val keywords: String = ""
)

object SettingsSearchIndex {

    // 预构建双语检索文本，保证切换语言后仍可命中中英文关键词
    private val bilingualHaystackById: Map<String, String> by lazy {
        val zhById = ZhCnStrings.settings.searchEntries.associateBy { it.id }
        val enById = EnStrings.settings.searchEntries.associateBy { it.id }
        (zhById.keys + enById.keys).associateWith { id ->
            buildString {
                zhById[id]?.let { appendEntryHaystack(it, ZhCnStrings.settings) }
                append(' ')
                enById[id]?.let { appendEntryHaystack(it, EnStrings.settings) }
            }.lowercase()
        }
    }

    private fun StringBuilder.appendEntryHaystack(
        entry: SettingsSearchEntryText,
        strings: SettingsStrings
    ) {
        val subMenu = runCatching { SettingsSubMenu.valueOf(entry.subMenuKey) }.getOrNull() ?: return
        val menuText = subMenu.text(strings)
        val section = menuText.sectionTitles.getOrNull(entry.sectionIndex).orEmpty()
        append(entry.title)
        append(' ')
        append(entry.keywords)
        append(' ')
        append(menuText.title)
        append(' ')
        append(section)
    }

    private fun isEntrySupported(id: String): Boolean = when (id) {
        "appearance_predictive_back" -> Build.VERSION.SDK_INT >= 34
        "lyrics_flyme_status_bar" -> FlymeStatusBarLyric.isSupported
        else -> true
    }

    // 空白分词后要求每个词都命中当前语言或双语索引的标题、关键词或所属页名
    fun search(
        query: String,
        localMode: Boolean = false,
        strings: SettingsStrings = AppI18n.current.settings
    ): List<SettingsSearchEntry> {
        val terms = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (terms.isEmpty()) return emptyList()
        return strings.searchEntries.mapNotNull { entryText ->
            if (!isEntrySupported(entryText.id)) return@mapNotNull null
            val subMenu = runCatching { SettingsSubMenu.valueOf(entryText.subMenuKey) }.getOrNull() ?: return@mapNotNull null
            val section = subMenu.text(strings).sectionTitles.getOrNull(entryText.sectionIndex) ?: return@mapNotNull null
            val entry = SettingsSearchEntry(
                id = entryText.id,
                title = entryText.title,
                subMenu = subMenu,
                sectionIndex = entryText.sectionIndex,
                section = section,
                keywords = entryText.keywords
            )
            if (!SettingsPlatformFilter.isEntryVisible(entry, localMode)) return@mapNotNull null
            val haystack = buildString {
                append(entry.title)
                append(' ')
                append(entry.keywords)
                append(' ')
                append(subMenu.text(strings).title)
                append(' ')
                append(entry.section)
                append(' ')
                append(bilingualHaystackById[entry.id].orEmpty())
            }.lowercase()
            entry.takeIf { terms.all(haystack::contains) }
        }
    }
}
