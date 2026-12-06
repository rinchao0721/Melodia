package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.model.QualityBadge
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricAlign
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricSecondary
import com.lin0721.linmusic.core.preferences.FullPlayerCard
import com.lin0721.linmusic.core.preferences.PlayerButton
import com.lin0721.linmusic.core.share.ShareCardKind
import com.lin0721.linmusic.core.share.ShareCardStyle
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.search.domain.SearchType
import com.lin0721.linmusic.feature.search.ui.KugouSearchType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.lang.reflect.Method

class AppI18nTest {

    @Before
    fun setUp() {
        AppI18n.update(AppLanguage.ZH_CN)
    }

    @After
    fun tearDown() {
        AppI18n.update(AppLanguage.ZH_CN)
    }

    @Test
    fun fromStorageKeyParsesKnownAndFallsBackToSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorageKey("system"))
        assertEquals(AppLanguage.ZH_CN, AppLanguage.fromStorageKey("zh-CN"))
        assertEquals(AppLanguage.EN, AppLanguage.fromStorageKey("en"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorageKey("zh-TW"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorageKey("unknown"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorageKey(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorageKey("  "))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorageKey(null))
    }

    @Test
    fun resolveMapsExplicitAndSystemLanguageTagsCorrectly() {
        // 显式选择应覆盖系统语言标签
        assertEquals(ResolvedLanguage.ZH_CN, AppLanguage.ZH_CN.resolve("en-US"))
        assertEquals(ResolvedLanguage.EN, AppLanguage.EN.resolve("zh-CN"))

        // SYSTEM 模式下英文标签命中 EN，其余回退 ZH_CN
        assertEquals(ResolvedLanguage.EN, AppLanguage.SYSTEM.resolve("en"))
        assertEquals(ResolvedLanguage.EN, AppLanguage.SYSTEM.resolve("en-US"))
        assertEquals(ResolvedLanguage.EN, AppLanguage.SYSTEM.resolve("en_GB"))
        assertEquals(ResolvedLanguage.EN, AppLanguage.SYSTEM.resolve("  EN-au  "))
        assertEquals(ResolvedLanguage.ZH_CN, AppLanguage.SYSTEM.resolve("zh-CN"))
        assertEquals(ResolvedLanguage.ZH_CN, AppLanguage.SYSTEM.resolve("zh-TW"))
        assertEquals(ResolvedLanguage.ZH_CN, AppLanguage.SYSTEM.resolve("ja-JP"))
        assertEquals(ResolvedLanguage.ZH_CN, AppLanguage.SYSTEM.resolve("fr-FR"))
        assertEquals(ResolvedLanguage.ZH_CN, AppLanguage.SYSTEM.resolve(""))
        assertEquals(ResolvedLanguage.ZH_CN, AppLanguage.SYSTEM.resolve("   "))
        assertEquals(ResolvedLanguage.ZH_CN, AppLanguage.SYSTEM.resolve(null))
    }

    @Test
    fun updateSynchronizesCurrentPropertiesAndStateFlows() = runBlocking {
        assertEquals(ResolvedLanguage.ZH_CN, AppI18n.currentLanguage)
        assertSame(ZhCnStrings, AppI18n.current)
        assertEquals(ResolvedLanguage.ZH_CN, AppI18n.languageFlow.first())
        assertSame(ZhCnStrings, AppI18n.stringsFlow.first())

        val resolvedEn = AppI18n.update(AppLanguage.SYSTEM, "en-US")
        assertEquals(ResolvedLanguage.EN, resolvedEn)
        assertEquals(ResolvedLanguage.EN, AppI18n.currentLanguage)
        assertSame(EnStrings, AppI18n.current)
        assertEquals(ResolvedLanguage.EN, AppI18n.languageFlow.value)
        assertSame(EnStrings, AppI18n.stringsFlow.value)
        assertSame(EnStrings, AppI18n.stringsFor(ResolvedLanguage.EN))

        val resolvedZh = AppI18n.update(AppLanguage.ZH_CN, "en-US")
        assertEquals(ResolvedLanguage.ZH_CN, resolvedZh)
        assertEquals(ResolvedLanguage.ZH_CN, AppI18n.currentLanguage)
        assertSame(ZhCnStrings, AppI18n.current)
        assertEquals(ResolvedLanguage.ZH_CN, AppI18n.languageFlow.value)
        assertSame(ZhCnStrings, AppI18n.stringsFlow.value)
        assertSame(ZhCnStrings, AppI18n.stringsFor(ResolvedLanguage.ZH_CN))
    }

    @Test
    fun zhCnAndEnStringsAreCompleteAndValid() {
        listOf(ZhCnStrings, EnStrings).forEach { bundle ->
            assertAllStringGettersNonBlank("common", bundle.common)
            assertAllStringGettersNonBlank("error", bundle.error)
            assertAllStringGettersNonBlank("nav", bundle.nav)
            assertAllStringGettersNonBlank("settings", bundle.settings)
            assertAllStringGettersNonBlank("settingsDetail.qualitySources", bundle.settingsDetail.qualitySources)
            assertAllStringGettersNonBlank("settingsDetail.playbackDownload", bundle.settingsDetail.playbackDownload)
            assertAllStringGettersNonBlank("settingsDetail.lyrics", bundle.settingsDetail.lyrics)
            assertAllStringGettersNonBlank("settingsDetail.networkStorage", bundle.settingsDetail.networkStorage)
            assertAllStringGettersNonBlank("settingsDetail.accountAbout", bundle.settingsDetail.accountAbout)
            assertAllStringGettersNonBlank("settingsDetail.plugins", bundle.settingsDetail.plugins)
            assertAllStringGettersNonBlank("home", bundle.home)
            assertAllStringGettersNonBlank("library", bundle.library)
            assertAllStringGettersNonBlank("search", bundle.search)
            assertAllStringGettersNonBlank("player.core", bundle.player.core)
            assertAllStringGettersNonBlank("player.lyrics", bundle.player.lyrics)
            assertAllStringGettersNonBlank("player.queue", bundle.player.queue)
            assertAllStringGettersNonBlank("player.audio", bundle.player.audio)
            assertAllStringGettersNonBlank("player.share", bundle.player.share)
            assertAllStringGettersNonBlank("system", bundle.system)

            // 两种语言下均保留母语名称
            assertEquals("简体中文", bundle.settings.languageZhCn)
            assertEquals("English", bundle.settings.languageEn)
            assertEquals(7, bundle.home.dailyCalendarWeekHeaders.size)
            assertTrue(bundle.home.dailyCalendarWeekHeaders.all { it.isNotBlank() })
        }

        // 英文表除简体中文母语选项外不应混入中文字符
        assertNoUnexpectedCjk("common", EnStrings.common)
        assertNoUnexpectedCjk("error", EnStrings.error)
        assertNoUnexpectedCjk("nav", EnStrings.nav)
        assertNoUnexpectedCjk("settings", EnStrings.settings, excludedMethods = setOf("getLanguageZhCn"))
        assertNoUnexpectedCjk("settingsDetail.qualitySources", EnStrings.settingsDetail.qualitySources)
        assertNoUnexpectedCjk("settingsDetail.playbackDownload", EnStrings.settingsDetail.playbackDownload)
        assertNoUnexpectedCjk("settingsDetail.lyrics", EnStrings.settingsDetail.lyrics)
        assertNoUnexpectedCjk("settingsDetail.networkStorage", EnStrings.settingsDetail.networkStorage)
        assertNoUnexpectedCjk("settingsDetail.accountAbout", EnStrings.settingsDetail.accountAbout)
        assertNoUnexpectedCjk("settingsDetail.plugins", EnStrings.settingsDetail.plugins)
        assertNoUnexpectedCjk("home", EnStrings.home)
        assertNoUnexpectedCjk("library", EnStrings.library)
        assertNoUnexpectedCjk("search", EnStrings.search)
        assertNoUnexpectedCjk("player.core", EnStrings.player.core)
        assertNoUnexpectedCjk("player.lyrics", EnStrings.player.lyrics)
        assertNoUnexpectedCjk("player.queue", EnStrings.player.queue)
        assertNoUnexpectedCjk("player.audio", EnStrings.player.audio)
        assertNoUnexpectedCjk("player.share", EnStrings.player.share)
        assertNoUnexpectedCjk("system", EnStrings.system)
        assertTrue(EnStrings.home.dailyCalendarWeekHeaders.none { containsCjk(it) })

        // 基本英文文案校验
        assertEquals("Settings", EnStrings.settings.settingsTitle)
        assertEquals("Language", EnStrings.settings.languageTitle)
        assertEquals("Follow System", EnStrings.settings.languageSystem)
        assertEquals("Now Playing", EnStrings.system.playbackChannelName)
        assertEquals("Identify", EnStrings.system.recognitionTileLabel)
        assertTrue(EnStrings.error.network.contains("Network", ignoreCase = true))
    }

    @Test
    fun settingsSubMenusAndSearchEntriesStayAlignedBetweenLanguages() {
        val zhSections = listOf(
            ZhCnStrings.settings.subMenuAccount,
            ZhCnStrings.settings.subMenuLocalScan,
            ZhCnStrings.settings.subMenuPlayback,
            ZhCnStrings.settings.subMenuQualitySources,
            ZhCnStrings.settings.subMenuDownloadStorage,
            ZhCnStrings.settings.subMenuNetwork,
            ZhCnStrings.settings.subMenuLyrics,
            ZhCnStrings.settings.subMenuAppearance,
            ZhCnStrings.settings.subMenuSystem,
            ZhCnStrings.settings.subMenuAbout
        )
        val enSections = listOf(
            EnStrings.settings.subMenuAccount,
            EnStrings.settings.subMenuLocalScan,
            EnStrings.settings.subMenuPlayback,
            EnStrings.settings.subMenuQualitySources,
            EnStrings.settings.subMenuDownloadStorage,
            EnStrings.settings.subMenuNetwork,
            EnStrings.settings.subMenuLyrics,
            EnStrings.settings.subMenuAppearance,
            EnStrings.settings.subMenuSystem,
            EnStrings.settings.subMenuAbout
        )

        zhSections.zip(enSections).forEach { (zh, en) ->
            assertTrue(zh.title.isNotBlank())
            assertTrue(en.title.isNotBlank())
            assertEquals(zh.sectionTitles.size, en.sectionTitles.size)
            assertTrue(zh.sectionTitles.all { it.isNotBlank() })
            assertTrue(en.sectionTitles.all { it.isNotBlank() })
        }

        val zhEntries = ZhCnStrings.settings.searchEntries
        val enEntries = EnStrings.settings.searchEntries
        assertEquals(zhEntries.map { it.id }, enEntries.map { it.id })
        assertEquals(zhEntries.map { it.subMenuKey }, enEntries.map { it.subMenuKey })
        assertEquals(zhEntries.map { it.sectionIndex }, enEntries.map { it.sectionIndex })
        assertTrue(enEntries.any { it.id == "appearance_language" && it.title == "Language" })
        enEntries.forEach { entry ->
            assertTrue("Blank title for ${entry.id}", entry.title.isNotBlank())
            assertTrue("Blank keywords for ${entry.id}", entry.keywords.isNotBlank())
            assertFalse("Unexpected CJK in English search entry ${entry.id}", containsCjk(entry.title))
            assertFalse("Unexpected CJK in English search keywords ${entry.id}", containsCjk(entry.keywords))
        }
    }

    @Test
    fun parameterizedStringBuildersProduceNonBlankOutput() {
        listOf(ZhCnStrings, EnStrings).forEach { s ->
            assertTrue(s.common.fontFallbackToast("Global", "DemoFont", "missing").contains("DemoFont"))
            assertTrue(s.common.clipboardLoadingTitle("Song").isNotBlank())
            assertTrue(s.common.ffmpegDialogMessage("ALAC", "12 MB").contains("ALAC"))
            assertTrue(s.common.ffmpegDialogMessage("ALAC", null).contains("ALAC"))
            assertTrue(s.common.ffmpegDownloadingProgress(50, "6 MB", "12 MB").contains("50%"))
            assertTrue(s.common.accountExpiredSwitched("UserA").contains("UserA"))
            assertTrue(s.common.kugouExpiredSwitched("UserB").contains("UserB"))
            assertTrue(s.common.kugouLoggedInToast("UserC").contains("UserC"))
            assertTrue(s.common.platformUserFallback("Kugou", "123").contains("123"))
            assertTrue(s.common.switchedToAccount("UserD").contains("UserD"))
            assertTrue(s.common.switchAccountTitle("UserE").contains("UserE"))
            assertTrue(s.common.loginPlatform("NetEase").contains("NetEase"))

            assertTrue(s.nav.playingOnDevice("MacBook").contains("MacBook"))

            assertTrue(s.settings.accentSelectedDesc("Red").contains("Red"))
            assertTrue(s.settings.skinDeleteConfirm("Dark", "").contains("Dark"))
            assertTrue(s.settings.skinVersion("1.0").contains("1.0"))
            assertTrue(s.settings.skinMoreReportItems(10).contains("10"))
            assertTrue(s.settings.skinCoverFixedColor("Header").contains("Header"))
            assertTrue(s.settings.skinCoverBackdrop("Player").contains("Player"))
            assertTrue(s.settings.fontCurrentGlobal("Figtree").contains("Figtree"))
            assertTrue(s.settings.fontFaceCount(4).contains("4"))
            assertTrue(s.settings.fontImportedToast(2).contains("2"))
            assertTrue(s.settings.fontDeletedToast("Mono").contains("Mono"))
            assertTrue(s.settings.bottomBarCustomizationSubtitle("Home, Search").contains("Home, Search"))
            assertTrue(s.settings.playerPageModeTitle("Auto").contains("Auto"))
            assertTrue(s.settings.playerModeSideSubtitle("Right").contains("right", ignoreCase = true))
            assertTrue(s.settings.sidePlayerPositionTitle("Left").contains("Left"))
            assertTrue(s.settings.sidePlayerPositionSubtitle("Left").contains("left", ignoreCase = true))

            assertTrue(s.system.recognitionRecordedSeconds(5).contains("5"))
            assertTrue(s.system.recognitionMatchingAttempt(5, 2).contains("2"))
            assertTrue(s.system.recognitionRoundPrefix(2, "detail").contains("2"))
            assertTrue(s.system.recognitionFoundTitle("Song").contains("Song"))
            assertTrue(s.system.recognitionFoundText("Artist", "01:12").contains("01:12"))
            assertTrue(s.system.recognitionPlayFrom("01:12").contains("01:12"))
            assertTrue(s.system.recognitionNotFoundMultiRound(3).contains("3"))
            assertTrue(s.system.lanLinkConnectedText("Desktop").contains("Desktop"))

            assertTrue(s.settingsDetail.qualitySources.qualityDisplayName("lossless").isNotBlank())
            QualityBadge.entries.forEach { badge ->
                assertTrue(s.settingsDetail.qualitySources.qualityBadgeLabel(badge).isNotBlank())
            }
            assertTrue(s.settingsDetail.qualitySources.lxBatchSummary(1, 1, 1).isNotBlank())
            PlayerButton.entries.forEach { btn ->
                assertTrue(s.settingsDetail.playbackDownload.playerButtonTitle(btn).isNotBlank())
            }
            assertTrue(s.settingsDetail.playbackDownload.ffmpegRemoteVersion("1.0", "10 MB").contains("1.0"))
            FloatingLyricSecondary.entries.forEach { sec ->
                assertTrue(s.settingsDetail.lyrics.floatingSecondaryLabel(sec).isNotBlank())
            }
            FloatingLyricAlign.entries.forEach { align ->
                assertTrue(s.settingsDetail.lyrics.floatingAlignLabel(align).isNotBlank())
            }
            assertTrue(s.settingsDetail.lyrics.floatingBlurLabel(0).isNotBlank())
            assertTrue(s.settingsDetail.lyrics.floatingColorLabel("#E03E3E").isNotBlank())
            assertTrue(s.settingsDetail.networkStorage.pairDialogTitle("Mac").contains("Mac"))
            assertTrue(s.settingsDetail.accountAbout.updateFoundTitle("2.0", "").contains("2.0"))
            assertTrue(s.settingsDetail.accountAbout.creditDescription("Media3").isNotBlank())
            assertTrue(s.settingsDetail.plugins.rollbackMessage("Demo", "1.0").contains("Demo"))

            PersonalFmMode.entries.forEach { mode ->
                assertTrue(s.home.fmModeName(mode).isNotBlank())
                assertTrue(s.home.fmModeDesc(mode).isNotBlank())
            }
            assertTrue(s.home.dailyRecommendDateSubtitle(5, 12).contains("5"))
            assertTrue(s.home.dailyCalendarMonthTitle(2026, 12).contains("2026"))
            (1..7).forEach { day -> assertTrue(s.home.weekdayShort(day).isNotBlank()) }

            assertTrue(s.library.deletePlaylistConfirmMessage("Fav").contains("Fav"))
            assertTrue(s.library.filterPlaylistLabel(3).contains("3"))

            SearchType.entries.forEach { type ->
                assertTrue(s.search.searchTypeLabel(type).isNotBlank())
            }
            KugouSearchType.entries.forEach { type ->
                assertTrue(s.search.kugouSearchTypeLabel(type).isNotBlank())
            }
            MusicPlatform.entries.forEach { platform ->
                assertTrue(s.search.platformDisplayName(platform).isNotBlank())
                assertTrue(s.search.platformShortName(platform).isNotBlank())
                assertTrue(s.search.platformBadgeName(platform).isNotBlank())
            }
            assertTrue(s.search.formatCompactCount(120_000L).isNotBlank())

            PlayMode.entries.forEach { mode ->
                assertTrue(s.player.core.playModeLabel(mode).isNotBlank())
            }
            FullPlayerCard.entries.forEach { card ->
                assertTrue(s.player.core.fullPlayerCardTitle(card).isNotBlank())
            }
            assertTrue(s.player.core.artistFansCount(25_000L).isNotBlank())
            assertTrue(s.player.core.toastAddedToDownloadQueue("Lossless").contains("Lossless"))
            assertTrue(s.player.lyrics.unavailableSuffix("Translation").contains("Translation"))
            assertTrue(s.player.queue.queueTotalCount(12).contains("12"))
            assertTrue(s.player.queue.startCustomTimer(1, 30).contains("30"))
            assertTrue(s.player.audio.channelCount(2).isNotBlank())
            assertTrue(s.player.audio.speedPresetDescription(15).isNotBlank())
            assertTrue(s.player.audio.dlnaDowngradedToast("ExHigh").contains("ExHigh"))
            ShareCardKind.entries.forEach { kind ->
                assertTrue(s.player.share.shareCardKindLabel(kind).isNotBlank())
            }
            ShareCardStyle.entries.forEach { style ->
                assertTrue(s.player.share.shareCardStyleLabel(style).isNotBlank())
            }
            assertTrue(s.player.share.selectedLyricLinesCount(3).contains("3"))
        }

        // 英文参数化文案同样不应包含意外中文字符
        val enOutputs = buildList {
            QualityBadge.entries.forEach { add(EnStrings.settingsDetail.qualitySources.qualityBadgeLabel(it)) }
            add(EnStrings.settingsDetail.qualitySources.qualityDisplayName("lossless"))
            add(EnStrings.settingsDetail.qualitySources.lxBatchSummary(2, 1, 1))
            PlayerButton.entries.forEach { add(EnStrings.settingsDetail.playbackDownload.playerButtonTitle(it)) }
            FloatingLyricSecondary.entries.forEach { add(EnStrings.settingsDetail.lyrics.floatingSecondaryLabel(it)) }
            FloatingLyricAlign.entries.forEach { add(EnStrings.settingsDetail.lyrics.floatingAlignLabel(it)) }
            add(EnStrings.settingsDetail.lyrics.floatingBlurLabel(0))
            add(EnStrings.settingsDetail.lyrics.floatingColorLabel("#E03E3E"))
            add(EnStrings.settingsDetail.accountAbout.creditDescription("AMLL 歌词库"))
            PersonalFmMode.entries.forEach {
                add(EnStrings.home.fmModeName(it))
                add(EnStrings.home.fmModeDesc(it))
            }
            (1..7).forEach { add(EnStrings.home.weekdayShort(it)) }
            add(EnStrings.home.dailyCalendarMonthTitle(2026, 12))
            add(EnStrings.library.deletePlaylistConfirmMessage("Mix"))
            SearchType.entries.forEach { add(EnStrings.search.searchTypeLabel(it)) }
            KugouSearchType.entries.forEach { add(EnStrings.search.kugouSearchTypeLabel(it)) }
            MusicPlatform.entries.forEach {
                add(EnStrings.search.platformDisplayName(it))
                add(EnStrings.search.platformShortName(it))
                add(EnStrings.search.platformBadgeName(it))
            }
            add(EnStrings.search.formatCompactCount(120_000L))
            PlayMode.entries.forEach { add(EnStrings.player.core.playModeLabel(it)) }
            FullPlayerCard.entries.forEach { add(EnStrings.player.core.fullPlayerCardTitle(it)) }
            add(EnStrings.player.core.artistFansCount(25_000L))
            add(EnStrings.player.core.toastAddedToDownloadQueue("Lossless"))
            add(EnStrings.player.lyrics.unavailableSuffix("Romaji"))
            add(EnStrings.player.queue.queueTotalCount(5))
            add(EnStrings.player.queue.startCustomTimer(1, 30))
            add(EnStrings.player.audio.channelCount(2))
            add(EnStrings.player.audio.speedPresetDescription(15))
            add(EnStrings.player.audio.dlnaDowngradedToast("ExHigh"))
            ShareCardKind.entries.forEach { add(EnStrings.player.share.shareCardKindLabel(it)) }
            ShareCardStyle.entries.forEach { add(EnStrings.player.share.shareCardStyleLabel(it)) }
            add(EnStrings.player.share.selectedLyricLinesCount(3))
        }
        enOutputs.forEach { output ->
            assertFalse("Unexpected CJK in parameterized English output: $output", containsCjk(output))
        }
    }

    private fun assertAllStringGettersNonBlank(sectionName: String, instance: Any) {
        stringGetters(instance).forEach { method ->
            val value = method.invoke(instance) as String
            assertTrue("$sectionName.${method.name} must not be blank", value.isNotBlank())
        }
    }

    private fun assertNoUnexpectedCjk(
        sectionName: String,
        instance: Any,
        excludedMethods: Set<String> = emptySet()
    ) {
        stringGetters(instance)
            .filterNot { it.name in excludedMethods }
            .forEach { method ->
                val value = method.invoke(instance) as String
                assertFalse(
                    "$sectionName.${method.name} in EnStrings contains unexpected CJK: $value",
                    containsCjk(value)
                )
            }
    }

    private fun stringGetters(instance: Any): List<Method> =
        instance.javaClass.methods.filter {
            it.parameterCount == 0 &&
                it.returnType == String::class.java &&
                it.name.startsWith("get")
        }

    private fun containsCjk(text: String): Boolean = text.any { ch ->
        Character.UnicodeBlock.of(ch) == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
    }
}
