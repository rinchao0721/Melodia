package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.comment.data.CommentSortType
import com.lin0721.linmusic.core.download.BatchEnqueueResult
import com.lin0721.linmusic.core.download.data.PLUGIN_NOT_BETTER
import com.lin0721.linmusic.core.download.toToastMessage
import com.lin0721.linmusic.core.localmusic.domain.UNKNOWN_ALBUM_NAME
import com.lin0721.linmusic.core.localmusic.domain.UNKNOWN_ARTIST_NAME
import com.lin0721.linmusic.core.localmusic.ui.LocalFolderTree
import com.lin0721.linmusic.core.localmusic.ui.LocalLibraryTab
import com.lin0721.linmusic.core.localmusic.ui.LocalTrackSortOrder
import com.lin0721.linmusic.core.localmusic.ui.resolveResumePlayback
import com.lin0721.linmusic.core.model.DOWNLOAD_QUALITY_LEVELS
import com.lin0721.linmusic.core.model.QualityBadge
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.QueueState
import com.lin0721.linmusic.core.player.playSourceText
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricAlign
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricSecondary
import com.lin0721.linmusic.core.preferences.FullPlayerCard
import com.lin0721.linmusic.core.preferences.PlayerButton
import com.lin0721.linmusic.core.share.ShareCardKind
import com.lin0721.linmusic.core.share.ShareCardStyle
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.listendata.domain.cleanBeyondPercentText
import com.lin0721.linmusic.feature.listendata.domain.fullMonthDayLabel
import com.lin0721.linmusic.feature.listendata.domain.fullWeekdayLabel
import com.lin0721.linmusic.feature.listendata.domain.periodLabel
import com.lin0721.linmusic.feature.listendata.domain.sortedPeriodKeys
import com.lin0721.linmusic.feature.listendata.domain.weekdayLabel
import com.lin0721.linmusic.feature.message.domain.PrivateCardKind
import com.lin0721.linmusic.feature.message.ui.MessageTab
import com.lin0721.linmusic.feature.music.domain.StyleSort
import com.lin0721.linmusic.feature.playlist.presentation.PlaylistSortKey
import com.lin0721.linmusic.feature.podcast.ui.PodcastSubscribedSort
import com.lin0721.linmusic.feature.podcast.ui.PodcastToplistTab
import com.lin0721.linmusic.feature.profile.ui.FollowListMode
import com.lin0721.linmusic.feature.recent.ui.RecentTab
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
            assertAllStringGettersNonBlank("playlist", bundle.playlist)
            assertAllStringGettersNonBlank("artist", bundle.artist)
            assertAllStringGettersNonBlank("podcast", bundle.podcast)
            assertAllStringGettersNonBlank("explore.music", bundle.explore.music)
            assertAllStringGettersNonBlank("explore.newWorks", bundle.explore.newWorks)
            assertAllStringGettersNonBlank("explore.recent", bundle.explore.recent)
            assertAllStringGettersNonBlank("player.core", bundle.player.core)
            assertAllStringGettersNonBlank("player.lyrics", bundle.player.lyrics)
            assertAllStringGettersNonBlank("player.queue", bundle.player.queue)
            assertAllStringGettersNonBlank("player.audio", bundle.player.audio)
            assertAllStringGettersNonBlank("player.share", bundle.player.share)
            assertAllStringGettersNonBlank("social.profile", bundle.social.profile)
            assertAllStringGettersNonBlank("social.listenData", bundle.social.listenData)
            assertAllStringGettersNonBlank("social.message", bundle.social.message)
            assertAllStringGettersNonBlank("social.listenTogether", bundle.social.listenTogether)
            assertAllStringGettersNonBlank("social.comment", bundle.social.comment)
            assertAllStringGettersNonBlank("localMusic", bundle.localMusic)
            assertAllStringGettersNonBlank("download", bundle.download)
            assertAllStringGettersNonBlank("system", bundle.system)
            assertAllStringGettersNonBlank("desktop", bundle.desktop)

            // 两种语言下均保留母语名称
            assertEquals("简体中文", bundle.settings.languageZhCn)
            assertEquals("English", bundle.settings.languageEn)
            assertEquals(7, bundle.home.dailyCalendarWeekHeaders.size)
            assertTrue(bundle.home.dailyCalendarWeekHeaders.all { it.isNotBlank() })
            assertEquals(7, bundle.explore.recent.weekdayNames.size)
            assertTrue(bundle.explore.recent.weekdayNames.all { it.isNotBlank() })
            assertEquals(7, bundle.social.listenData.weekdayShortNames.size)
            assertTrue(bundle.social.listenData.weekdayShortNames.all { it.isNotBlank() })
            assertEquals(7, bundle.social.listenData.weekdayFullNames.size)
            assertTrue(bundle.social.listenData.weekdayFullNames.all { it.isNotBlank() })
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
        assertNoUnexpectedCjk("playlist", EnStrings.playlist)
        assertNoUnexpectedCjk("artist", EnStrings.artist)
        assertNoUnexpectedCjk("podcast", EnStrings.podcast)
        assertNoUnexpectedCjk("explore.music", EnStrings.explore.music)
        assertNoUnexpectedCjk("explore.newWorks", EnStrings.explore.newWorks)
        assertNoUnexpectedCjk("explore.recent", EnStrings.explore.recent)
        assertNoUnexpectedCjk("player.core", EnStrings.player.core)
        assertNoUnexpectedCjk("player.lyrics", EnStrings.player.lyrics)
        assertNoUnexpectedCjk("player.queue", EnStrings.player.queue)
        assertNoUnexpectedCjk("player.audio", EnStrings.player.audio)
        assertNoUnexpectedCjk("player.share", EnStrings.player.share)
        assertNoUnexpectedCjk("social.profile", EnStrings.social.profile)
        assertNoUnexpectedCjk("social.listenData", EnStrings.social.listenData)
        assertNoUnexpectedCjk("social.message", EnStrings.social.message)
        assertNoUnexpectedCjk("social.listenTogether", EnStrings.social.listenTogether)
        assertNoUnexpectedCjk("social.comment", EnStrings.social.comment)
        assertNoUnexpectedCjk("localMusic", EnStrings.localMusic)
        assertNoUnexpectedCjk("download", EnStrings.download)
        assertNoUnexpectedCjk("system", EnStrings.system)
        assertNoUnexpectedCjk("desktop", EnStrings.desktop)
        assertTrue(EnStrings.home.dailyCalendarWeekHeaders.none { containsCjk(it) })
        assertTrue(EnStrings.explore.recent.weekdayNames.none { containsCjk(it) })
        assertTrue(EnStrings.social.listenData.weekdayShortNames.none { containsCjk(it) })
        assertTrue(EnStrings.social.listenData.weekdayFullNames.none { containsCjk(it) })

        // 基本英文文案校验
        assertEquals("Settings", EnStrings.settings.settingsTitle)
        assertEquals("Language", EnStrings.settings.languageTitle)
        assertEquals("Follow System", EnStrings.settings.languageSystem)
        assertEquals("Now Playing", EnStrings.system.playbackChannelName)
        assertEquals("Identify", EnStrings.system.recognitionTileLabel)
        assertEquals("Mini Player", EnStrings.desktop.trayMiniPlayer)
        assertEquals("Minimize to Tray", EnStrings.desktop.closeActionMinimizeToTray)
        assertEquals("Global Shortcuts", EnStrings.desktop.globalHotkeysTitle)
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

            assertTrue(s.common.batchDownloadResult(2, 1, 1, isPodcast = false).contains("2"))
            assertTrue(s.common.batchDownloadResult(0, 2, 0, isPodcast = true).contains("2"))

            PlaylistSortKey.entries.forEach { key ->
                assertTrue(s.playlist.sortKeyLabel(key).isNotBlank())
            }
            assertTrue(s.playlist.totalDurationHoursMinutes(1, 20).contains("20"))
            assertTrue(s.playlist.totalDurationMinutes(12).contains("12"))
            assertTrue(s.playlist.totalDurationSeconds(30).contains("30"))
            assertTrue(s.playlist.addedDate(2026, 12, 7).contains("2026"))
            assertTrue(s.playlist.historyFullDate(2026, 12, 7).contains("2026"))
            assertTrue(s.playlist.formatCompactPlayCount(120_000L).isNotBlank())
            assertTrue(s.playlist.trackCountSummary(10, "12K").contains("10"))
            assertTrue(s.playlist.playTimesCount(5).contains("5"))
            assertTrue(s.playlist.shareTitle("Playlist").contains("Playlist"))
            assertTrue(s.playlist.batchCountSupporting(4).contains("4"))
            assertTrue(s.playlist.batchRemoveConfirmMessage(4).contains("4"))
            assertTrue(s.playlist.songCountShort(4).contains("4"))
            assertTrue(s.playlist.toggleSubscribeTitle(true, "Album").contains("Album"))
            assertTrue(s.playlist.downloadResourceTitle("Album").contains("Album"))
            assertTrue(s.playlist.deletePlaylistConfirmMessage("Mix").contains("Mix"))
            assertTrue(s.playlist.artistWithName("ArtistA").contains("ArtistA"))
            assertTrue(s.playlist.albumWithName("AlbumA").contains("AlbumA"))
            assertTrue(s.playlist.unsupportedEntityError("bad:1").contains("bad:1"))
            assertTrue(s.playlist.toastAddedPlayNext(3, 1).contains("3"))
            assertTrue(s.playlist.toastAddedTracksToPlaylist(3).contains("3"))
            assertTrue(s.playlist.toastCreatedPlaylistAndAdded(3).contains("3"))
            assertTrue(s.playlist.toastBatchLikeResult(2, 1).contains("2"))
            assertTrue(s.playlist.toastRemovedTracksFromPlaylist(2).contains("2"))
            assertTrue(s.playlist.toastAddedToQueue(5).contains("5"))
            assertTrue(s.playlist.toastImportedTracks(5).contains("5"))
            assertTrue(s.playlist.toastCreatedAndImportedTracks(5).contains("5"))
            assertTrue(s.playlist.toastSubscribedChanged(true, isAlbum = true).isNotBlank())
            assertTrue(s.playlist.toastNameUpdatedDescFailed("err").contains("err"))
            assertTrue(s.playlist.toastDescUpdatedNameFailed("err").contains("err"))

            assertTrue(s.artist.aboutArtistTitle("Singer").contains("Singer"))
            assertTrue(s.artist.listenersCount("12K").contains("12K"))
            assertTrue(s.artist.formatFansCount(25_000L).isNotBlank())
            assertTrue(s.artist.albumSongCount(8).contains("8"))
            assertTrue(s.artist.errorInvalidArtistId("bad:2").contains("bad:2"))

            PodcastSubscribedSort.entries.forEach { sort ->
                assertTrue(s.podcast.subscribedSortLabel(sort).isNotBlank())
            }
            PodcastToplistTab.entries.forEach { tab ->
                assertTrue(s.podcast.toplistTabLabel(tab).isNotBlank())
            }
            assertTrue(s.podcast.episodeCount(9).contains("9"))
            assertTrue(s.podcast.selectedEpisodesCount(3).contains("3"))
            assertTrue(s.podcast.presetFirstEpisodes(10).contains("10"))
            assertTrue(s.podcast.presetLoadedEpisodes(20).contains("20"))
            assertTrue(s.podcast.presetAllEpisodes(50).contains("50"))
            assertTrue(s.podcast.rangeSelectDialogHint("Newest", 50).contains("50"))
            assertTrue(s.podcast.toastRangeStartExceedsTotal(50).contains("50"))
            assertTrue(s.podcast.toastRangeSelectedPartial(1, 10, 10).contains("10"))
            assertTrue(s.podcast.toastRangeSelected(1, 10, 10).contains("10"))
            assertTrue(s.podcast.toastAddedEpisodesPlayNext(4).contains("4"))
            assertTrue(s.podcast.toastDownloadStarted("Ep1").contains("Ep1"))
            assertTrue(s.podcast.formatListenerCount(12_345L).isNotBlank())
            assertTrue(s.podcast.formatSubCount(12_345L).isNotBlank())
            assertTrue(s.podcast.formatRemaining(90 * 60_000L).isNotBlank())

            StyleSort.entries.forEach { sort ->
                assertTrue(s.explore.music.sortLabel(sort).isNotBlank())
            }
            assertTrue(s.explore.music.artistSongCount(6).contains("6"))
            assertTrue(s.explore.music.formatStylePlayCount(120_000L).isNotBlank())
            assertTrue(s.explore.music.styleSongCount("100").contains("100"))
            assertTrue(s.explore.music.styleArtistCount("20").contains("20"))

            assertTrue(s.explore.newWorks.shareTitle("Album").contains("Album"))
            assertTrue(s.explore.newWorks.timeMinutesAgo(5).contains("5"))
            assertTrue(s.explore.newWorks.timeHoursAgo(2).contains("2"))
            assertTrue(s.explore.newWorks.timeDaysAgo(3).contains("3"))
            assertTrue(s.explore.newWorks.trackCountPrefix(4).contains("4"))
            assertTrue(s.explore.newWorks.toastAddedTracksToPlaylist(4).contains("4"))
            assertTrue(s.explore.newWorks.toastCreatedPlaylistAndAdded(4).contains("4"))

            RecentTab.entries.forEach { tab ->
                assertTrue(s.explore.recent.tabLabel(tab).isNotBlank())
            }
            assertTrue(s.explore.recent.emptyTitle("Songs").isNotBlank())
            assertTrue(s.explore.recent.formatDayHeader(2026, 12, 7, 1).contains("7"))

            FollowListMode.entries.forEach { mode ->
                assertTrue(s.social.profile.followListTitle(mode).isNotBlank())
            }
            assertTrue(s.social.profile.levelBadge(7).contains("7"))
            assertTrue(s.social.profile.playlistTrackCount(12).contains("12"))
            assertTrue(s.social.profile.playCountText(5).contains("5"))

            assertTrue(s.social.listenData.songCount(3).contains("3"))
            assertTrue(s.social.listenData.totalSongCount(20).contains("20"))
            assertTrue(s.social.listenData.playCountText(6).contains("6"))
            assertTrue(s.social.listenData.expandAllSongs(15).contains("15"))
            assertTrue(s.social.listenData.periodListeningTitle("Week").contains("Week"))
            assertTrue(s.social.listenData.heardSongsSuffix(9).contains("9"))
            assertTrue(s.social.listenData.periodHighlightsTitle("Week").contains("Week"))
            assertTrue(s.social.listenData.dailyDetailTrailing("Mon", 25).contains("25"))
            assertTrue(s.social.listenData.shortMinutes(15).contains("15"))
            assertTrue(s.social.listenData.periodShareTrailing("Morning", 40).contains("40"))
            assertTrue(s.social.listenData.podcastEpisodesCount(4).contains("4"))
            assertTrue(s.social.listenData.friendSongPlayCount("SongA", 3).contains("SongA"))
            assertTrue(s.social.listenData.yearStatSummary(50, "12.5").contains("12.5"))
            sortedPeriodKeys().forEach { key -> assertTrue(s.social.listenData.periodLabel(key).isNotBlank()) }
            assertTrue(s.social.listenData.beyondPercentText("88").contains("88"))
            assertTrue(s.social.listenData.monthDayDate(12, 7).contains("12"))

            MessageTab.entries.forEach { tab ->
                assertTrue(s.social.message.tabLabel(tab).isNotBlank())
            }
            PrivateCardKind.entries.forEach { kind ->
                assertTrue(s.social.message.cardKindLabel(kind).isNotBlank())
            }
            assertTrue(s.social.message.playlistTrackCount(8).contains("8"))
            assertTrue(s.social.message.joinConfirmWithSong("SongB").contains("SongB"))
            assertTrue(s.social.message.joinConfirmTitle("Alice").contains("Alice"))
            assertTrue(s.social.message.leaveAndJoinMessage("Alice").contains("Alice"))
            assertTrue(s.social.message.cardPlayingSubtitle("Song").contains("Song"))
            assertTrue(s.social.message.shareNowPlayingDesc("SongC").contains("SongC"))
            assertTrue(s.social.message.listeningSongSubtitle("SongD").contains("SongD"))
            assertTrue(s.social.message.sharedSongQuoted("SongE").contains("SongE"))
            assertTrue(s.social.message.shareCardSummary("SongF").contains("SongF"))
            assertTrue(s.social.message.shareKindSummary("Song", "SongG").contains("SongG"))
            assertTrue(s.social.message.shareSongMessage("SongH").contains("SongH"))

            assertTrue(s.social.listenTogether.roomQueueTitleWithCount(5).contains("5"))
            assertTrue(s.social.listenTogether.memberCount(2).contains("2"))
            assertTrue(s.social.listenTogether.membersLine("A, B").contains("A, B"))
            assertTrue(s.social.listenTogether.hostMemberCount(2).contains("2"))
            assertTrue(s.social.listenTogether.toastSongAdded("SongX").contains("SongX"))
            assertTrue(s.social.listenTogether.toastSongAlreadyInQueue("SongX").contains("SongX"))

            CommentSortType.entries.forEach { sort ->
                assertTrue(s.social.comment.sortLabel(sort).isNotBlank())
            }
            assertTrue(s.social.comment.commentsTitle(10).contains("10"))
            assertTrue(s.social.comment.commentsTitle(0).isNotBlank())
            assertTrue(s.social.comment.allRepliesHeader(4).contains("4"))
            assertTrue(s.social.comment.replyToPlaceholder("Bob").contains("Bob"))
            assertTrue(s.social.comment.replyTargetLabel("Bob").contains("Bob"))
            assertTrue(s.social.comment.loadFailedMessage("err").contains("err"))
            assertTrue(s.social.comment.previewLoadFailedMessage("err").contains("err"))
            assertTrue(s.social.comment.viewAllComments(25).contains("25"))
            assertTrue(s.social.comment.expandReplies(3).contains("3"))
            assertTrue(s.social.comment.quotedReply("Bob", "Hi").contains("Hi"))
            assertTrue(s.social.comment.formatLikedCount(12_000).isNotBlank())
            assertTrue(s.social.comment.formatQqDate(null, 12, 7).contains("7"))
            assertTrue(s.social.comment.formatQqDate(2025, 12, 7).contains("2025"))

            LocalLibraryTab.entries.forEach { tab ->
                assertTrue(s.localMusic.libraryTabLabel(tab).isNotBlank())
            }
            LocalTrackSortOrder.entries.forEach { order ->
                assertTrue(s.localMusic.sortOrderLabel(order).isNotBlank())
            }
            assertEquals(s.localMusic.unknownArtist, s.localMusic.displayArtist(UNKNOWN_ARTIST_NAME))
            assertEquals(s.localMusic.variousArtists, s.localMusic.displayArtist("多位歌手"))
            assertEquals("ArtistA", s.localMusic.displayArtist("ArtistA"))
            assertEquals(s.localMusic.unknownAlbum, s.localMusic.displayAlbum(UNKNOWN_ALBUM_NAME))
            assertEquals(s.localMusic.unknownAlbum, s.localMusic.displayAlbum(null))
            assertEquals("AlbumA", s.localMusic.displayAlbum("AlbumA"))
            assertEquals(s.localMusic.likedPlaylistName, s.localMusic.displayPlaylistName(true, "我喜欢的音乐"))
            assertEquals("My Mix", s.localMusic.displayPlaylistName(false, "My Mix"))
            assertTrue(s.localMusic.songCount(1).contains("1"))
            assertTrue(s.localMusic.songCount(5).contains("5"))
            assertTrue(s.localMusic.totalSongCount(4).contains("4"))
            assertTrue(s.localMusic.totalSongsCount(4).contains("4"))
            assertTrue(s.localMusic.totalAlbumsCount(2).contains("2"))
            assertTrue(s.localMusic.totalArtistsCount(3).contains("3"))
            assertTrue(s.localMusic.artistSummary(5, 2).contains("5"))
            assertTrue(s.localMusic.artistLibrarySummary(5, 2).contains("2"))
            assertTrue(s.localMusic.albumSummary("ArtistA", 4).contains("ArtistA"))
            assertTrue(s.localMusic.trackSubtitle("ArtistA", null).contains(s.localMusic.unknownAlbum))
            assertTrue(s.localMusic.durationMinutes(6).contains("6"))
            assertTrue(s.localMusic.resumePlaybackTitle("SongA").contains("SongA"))
            assertTrue(s.localMusic.resumePlaybackSubtitle("ArtistA", 3).contains("3"))
            assertTrue(s.localMusic.searchSectionSongs(3).contains("3"))
            assertTrue(s.localMusic.searchSectionAlbums(2).contains("2"))
            assertTrue(s.localMusic.searchSectionArtists(1).contains("1"))
            assertTrue(s.localMusic.shareTrackChooserTitle("SongA").contains("SongA"))
            assertTrue(s.localMusic.removeTrackDialogMessage("SongA").contains("SongA"))
            assertTrue(s.localMusic.deleteFileDialogMessage("SongA").contains("SongA"))
            assertTrue(s.localMusic.batchProcessDialogMessage(4).contains("4"))
            assertTrue(s.localMusic.addToLocalPlaylistTitle("SongA", 1).contains("SongA"))
            assertTrue(s.localMusic.addToLocalPlaylistTitle(null, 3).contains("3"))
            assertTrue(s.localMusic.playlistItemSubtitle(4, true).contains("4"))
            assertTrue(s.localMusic.playlistListSubtitle(4, 2).contains("2"))
            assertTrue(s.localMusic.deletePlaylistMessage("Mix", 2).contains("Mix"))
            assertTrue(s.localMusic.deletePlaylistMessage("Mix", 0).contains("Mix"))
            assertTrue(s.localMusic.removeFolderSourceMessage("Mix", "Music", 2).contains("Music"))
            assertTrue(s.localMusic.removeFolderSourceMessage("Mix", "Music", 0).contains("Music"))
            assertTrue(s.localMusic.removeTrackFromPlaylistDesc("SongA").contains("SongA"))
            assertTrue(s.localMusic.hiddenTracksSubtitle(3).contains("3"))
            assertTrue(s.localMusic.secondsLabel(30).contains("30"))
            assertTrue(s.localMusic.folderTrackCountPath(7, "/Music").contains("/Music"))
            assertTrue(s.localMusic.removeAuthorizedFolderMessage(2).contains("2"))
            assertTrue(s.localMusic.removeAuthorizedFolderMessage(0).isNotBlank())
            assertTrue(s.localMusic.importedTrackCount(3).contains("3"))
            assertTrue(s.localMusic.removeFolderDesc("Music").contains("Music"))
            assertTrue(s.localMusic.toastImportSummary(3, 1).contains("3"))
            assertTrue(s.localMusic.toastImportSummary(3, 0).contains("3"))
            assertTrue(s.localMusic.toastImportFailed("err").contains("err"))
            assertTrue(s.localMusic.toastImportFailed(null).contains(s.localMusic.unknownError))
            assertTrue(s.localMusic.toastBatchProcessed(5).contains("5"))
            assertTrue(s.localMusic.toastPlaylistCreated("Mix", false).contains("Mix"))
            assertTrue(s.localMusic.toastPlaylistCreated("Mix", true).contains("Mix"))
            assertTrue(s.localMusic.toastImportedToExistingPlaylist(2, "Mix").contains("2"))
            assertTrue(s.localMusic.toastImportedToExistingPlaylist(0, "Mix").contains("Mix"))
            assertTrue(s.localMusic.toastCreatedPlaylistFromFolder(2, "Mix").contains("2"))
            assertTrue(s.localMusic.toastCreatedPlaylistFromFolder(0, "Mix").contains("Mix"))
            assertTrue(s.localMusic.toastAuthorizedFolderImportedToExisting(2, "Mix").contains("2"))
            assertTrue(s.localMusic.toastAuthorizedFolderImportedToExisting(0, "Mix").contains("Mix"))
            assertTrue(s.localMusic.toastAuthorizedFolderCreatedPlaylist(2, "Mix").contains("2"))
            assertTrue(s.localMusic.toastAuthorizedFolderCreatedPlaylist(0, "Mix").contains("Mix"))
            assertTrue(s.localMusic.toastPlaylistTrackToggled("Mix", true).contains("Mix"))
            assertTrue(s.localMusic.toastAddedTracksToPlaylist(3, "Mix").contains("3"))
            assertTrue(s.localMusic.toastAddedTracksToPlaylist(0, "Mix").isNotBlank())
            assertTrue(s.localMusic.toastPlaylistDeleted("Mix").contains("Mix"))
            assertTrue(s.localMusic.toastRemovedFolder("Music").contains("Music"))

            assertTrue(s.download.songCount(1).contains("1"))
            assertTrue(s.download.songCount(4).contains("4"))
            assertTrue(s.download.unknownSongWithId(99L).contains("99"))
            assertTrue(s.download.deleteDownloadDialogMessage("SongA").contains("SongA"))
            assertTrue(s.download.toastDeleted("SongA").contains("SongA"))
            assertTrue(s.download.taskSummaryActive(2).contains("2"))
            assertTrue(s.download.taskSummaryPaused(1).contains("1"))
            assertTrue(s.download.taskSummaryFailed(1).contains("1"))
            assertTrue(s.download.taskSummarySucceeded(3).contains("3"))
            assertTrue(s.download.tabLabelWithCount(s.download.tabActive, 2).contains("2"))
            assertTrue(s.download.emptyTabTasks(s.download.tabFailed).isNotBlank())
            assertTrue(s.download.selectedCountTitle(3).contains("3"))
            assertTrue(s.download.summaryTotalSuffix(10).contains("10"))
            assertTrue(s.download.legendSucceeded(4).contains("4"))
            assertTrue(s.download.legendRunning(1).contains("1"))
            assertTrue(s.download.legendWaiting(2, 1).contains("2"))
            assertTrue(s.download.legendFailed(1).contains("1"))
            assertTrue(s.download.retryFailedWithCount(2).contains("2"))
            assertTrue(s.download.clearFailedDialogMessage(2).contains("2"))
            assertTrue(s.download.clearFailedDialogMessage(0).isNotBlank())
            assertTrue(s.download.statusQueuePosition(3).contains("3"))
            assertTrue(s.download.statusSkippedExisting("ArtistA").contains("ArtistA"))
            DOWNLOAD_QUALITY_LEVELS.forEach { level ->
                assertTrue(s.download.qualityDescription(level).isNotBlank())
            }
            assertTrue(s.download.qualityStatusBatchSummary(3, 2).contains("3"))
            assertTrue(s.download.toastAlreadyDownloadedQuality("FLAC").contains("FLAC"))
            assertTrue(s.download.bannerPausedSubtitle(2, 1).contains("2"))
            assertTrue(s.download.bannerFinishedWithFailuresSubtitle(3, 1).contains("3"))
            assertTrue(s.download.bannerSavedBatchSubtitle(5).contains("5"))
            assertTrue(s.download.bannerWaitingSingleTitle("SongA").contains("SongA"))
            assertTrue(s.download.bannerDownloadingSingleTitle("SongA").contains("SongA"))
            assertTrue(s.download.bannerMultiTaskSubtitle("Playlist", 2, 1).contains("Playlist"))
            assertTrue(s.download.bannerMultiTaskSubtitle(null, 2, 1).contains("2"))
            assertTrue(s.download.bannerWaitingMultiTitle(4).contains("4"))
            assertTrue(s.download.notificationDownloadingTitle("SongA").contains("SongA"))
            assertTrue(s.download.notificationProgressText(45).contains("45"))
            assertTrue(s.download.notificationBatchProgressText(2, 5).contains("2/5"))
            assertTrue(s.download.notificationSuccessTitle("SongA").contains("SongA"))
            assertTrue(s.download.notificationAlreadyDownloadedTitle("SongA").contains("SongA"))
            assertTrue(s.download.notificationFailedTitle("SongA").contains("SongA"))
            assertTrue(s.download.notificationBatchSummaryText(5, "Mix").contains("Mix"))
        }

        // 英文参数化文案同样不应包含意外中文字符
        val enOutputs = buildList {
            add(EnStrings.common.batchDownloadResult(2, 1, 1, isPodcast = false))
            add(EnStrings.common.batchDownloadResult(0, 2, 0, isPodcast = true))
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

            PlaylistSortKey.entries.forEach { add(EnStrings.playlist.sortKeyLabel(it)) }
            add(EnStrings.playlist.totalDurationHoursMinutes(1, 20))
            add(EnStrings.playlist.totalDurationMinutes(12))
            add(EnStrings.playlist.totalDurationSeconds(30))
            add(EnStrings.playlist.addedDate(2026, 12, 7))
            add(EnStrings.playlist.historyFullDate(2026, 12, 7))
            add(EnStrings.playlist.formatCompactPlayCount(120_000L))
            add(EnStrings.playlist.trackCountSummary(10, "12K"))
            add(EnStrings.playlist.playTimesCount(5))
            add(EnStrings.playlist.shareTitle("Playlist"))
            add(EnStrings.playlist.batchCountSupporting(4))
            add(EnStrings.playlist.batchRemoveConfirmMessage(4))
            add(EnStrings.playlist.songCountShort(4))
            add(EnStrings.playlist.toggleSubscribeTitle(true, "Album"))
            add(EnStrings.playlist.downloadResourceTitle("Album"))
            add(EnStrings.playlist.deletePlaylistConfirmMessage("Mix"))
            add(EnStrings.playlist.artistWithName("ArtistA"))
            add(EnStrings.playlist.albumWithName("AlbumA"))
            add(EnStrings.playlist.unsupportedEntityError("bad:1"))
            add(EnStrings.playlist.toastAddedPlayNext(3, 1))
            add(EnStrings.playlist.toastAddedTracksToPlaylist(3))
            add(EnStrings.playlist.toastCreatedPlaylistAndAdded(3))
            add(EnStrings.playlist.toastBatchLikeResult(2, 1))
            add(EnStrings.playlist.toastRemovedTracksFromPlaylist(2))
            add(EnStrings.playlist.toastAddedToQueue(5))
            add(EnStrings.playlist.toastImportedTracks(5))
            add(EnStrings.playlist.toastCreatedAndImportedTracks(5))
            add(EnStrings.playlist.toastSubscribedChanged(true, isAlbum = true))
            add(EnStrings.playlist.toastNameUpdatedDescFailed("err"))
            add(EnStrings.playlist.toastDescUpdatedNameFailed("err"))

            add(EnStrings.artist.aboutArtistTitle("Singer"))
            add(EnStrings.artist.listenersCount("12K"))
            add(EnStrings.artist.formatFansCount(25_000L))
            add(EnStrings.artist.albumSongCount(8))
            add(EnStrings.artist.errorInvalidArtistId("bad:2"))

            PodcastSubscribedSort.entries.forEach { add(EnStrings.podcast.subscribedSortLabel(it)) }
            PodcastToplistTab.entries.forEach { add(EnStrings.podcast.toplistTabLabel(it)) }
            add(EnStrings.podcast.episodeCount(9))
            add(EnStrings.podcast.selectedEpisodesCount(3))
            add(EnStrings.podcast.presetFirstEpisodes(10))
            add(EnStrings.podcast.presetLoadedEpisodes(20))
            add(EnStrings.podcast.presetAllEpisodes(50))
            add(EnStrings.podcast.rangeSelectDialogHint("Newest", 50))
            add(EnStrings.podcast.toastRangeStartExceedsTotal(50))
            add(EnStrings.podcast.toastRangeSelectedPartial(1, 10, 10))
            add(EnStrings.podcast.toastRangeSelected(1, 10, 10))
            add(EnStrings.podcast.toastAddedEpisodesPlayNext(4))
            add(EnStrings.podcast.toastDownloadStarted("Ep1"))
            add(EnStrings.podcast.formatListenerCount(12_345L))
            add(EnStrings.podcast.formatSubCount(12_345L))
            add(EnStrings.podcast.formatRemaining(90 * 60_000L))

            StyleSort.entries.forEach { add(EnStrings.explore.music.sortLabel(it)) }
            add(EnStrings.explore.music.artistSongCount(6))
            add(EnStrings.explore.music.formatStylePlayCount(120_000L))
            add(EnStrings.explore.music.styleSongCount("100"))
            add(EnStrings.explore.music.styleArtistCount("20"))

            add(EnStrings.explore.newWorks.shareTitle("Album"))
            add(EnStrings.explore.newWorks.timeMinutesAgo(5))
            add(EnStrings.explore.newWorks.timeHoursAgo(2))
            add(EnStrings.explore.newWorks.timeDaysAgo(3))
            add(EnStrings.explore.newWorks.trackCountPrefix(4))
            add(EnStrings.explore.newWorks.toastAddedTracksToPlaylist(4))
            add(EnStrings.explore.newWorks.toastCreatedPlaylistAndAdded(4))

            RecentTab.entries.forEach { add(EnStrings.explore.recent.tabLabel(it)) }
            add(EnStrings.explore.recent.emptyTitle("Songs"))
            add(EnStrings.explore.recent.formatDayHeader(2026, 12, 7, 1))
            add(EnStrings.explore.recent.formatDayHeader(null, 3, 2, 0))

            FollowListMode.entries.forEach { add(EnStrings.social.profile.followListTitle(it)) }
            add(EnStrings.social.profile.levelBadge(7))
            add(EnStrings.social.profile.playlistTrackCount(1))
            add(EnStrings.social.profile.playlistTrackCount(12))
            add(EnStrings.social.profile.playCountText(1))
            add(EnStrings.social.profile.playCountText(5))

            add(EnStrings.social.listenData.songCount(1))
            add(EnStrings.social.listenData.songCount(3))
            add(EnStrings.social.listenData.totalSongCount(20))
            add(EnStrings.social.listenData.playCountText(1))
            add(EnStrings.social.listenData.playCountText(6))
            add(EnStrings.social.listenData.expandAllSongs(15))
            add(EnStrings.social.listenData.periodListeningTitle("Week"))
            add(EnStrings.social.listenData.heardSongsSuffix(1))
            add(EnStrings.social.listenData.heardSongsSuffix(9))
            add(EnStrings.social.listenData.periodHighlightsTitle("Week"))
            add(EnStrings.social.listenData.dailyDetailTrailing("Mon", 25))
            add(EnStrings.social.listenData.shortMinutes(15))
            add(EnStrings.social.listenData.periodShareTrailing("Morning", 40))
            add(EnStrings.social.listenData.podcastEpisodesCount(1))
            add(EnStrings.social.listenData.podcastEpisodesCount(4))
            add(EnStrings.social.listenData.friendSongPlayCount("SongA", 1))
            add(EnStrings.social.listenData.friendSongPlayCount("SongA", 3))
            add(EnStrings.social.listenData.yearStatSummary(1, "1.0"))
            add(EnStrings.social.listenData.yearStatSummary(50, "12.5"))
            sortedPeriodKeys().forEach { add(EnStrings.social.listenData.periodLabel(it)) }
            add(EnStrings.social.listenData.beyondPercentText("88"))
            add(EnStrings.social.listenData.monthDayDate(12, 7))

            MessageTab.entries.forEach { add(EnStrings.social.message.tabLabel(it)) }
            PrivateCardKind.entries.forEach { add(EnStrings.social.message.cardKindLabel(it)) }
            add(EnStrings.social.message.playlistTrackCount(1))
            add(EnStrings.social.message.playlistTrackCount(8))
            add(EnStrings.social.message.joinConfirmWithSong("SongB"))
            add(EnStrings.social.message.joinConfirmTitle("Alice"))
            add(EnStrings.social.message.leaveAndJoinMessage("Alice"))
            add(EnStrings.social.message.cardPlayingSubtitle("Song"))
            add(EnStrings.social.message.shareNowPlayingDesc("SongC"))
            add(EnStrings.social.message.listeningSongSubtitle("SongD"))
            add(EnStrings.social.message.sharedSongQuoted("SongE"))
            add(EnStrings.social.message.shareCardSummary("SongF"))
            add(EnStrings.social.message.shareKindSummary("Song", "SongG"))
            add(EnStrings.social.message.shareSongMessage("SongH"))

            add(EnStrings.social.listenTogether.roomQueueTitleWithCount(5))
            add(EnStrings.social.listenTogether.memberCount(1))
            add(EnStrings.social.listenTogether.memberCount(2))
            add(EnStrings.social.listenTogether.membersLine("A, B"))
            add(EnStrings.social.listenTogether.hostMemberCount(2))
            add(EnStrings.social.listenTogether.toastSongAdded("SongX"))
            add(EnStrings.social.listenTogether.toastSongAlreadyInQueue("SongX"))

            CommentSortType.entries.forEach { add(EnStrings.social.comment.sortLabel(it)) }
            add(EnStrings.social.comment.commentsTitle(10))
            add(EnStrings.social.comment.commentsTitle(0))
            add(EnStrings.social.comment.allRepliesHeader(4))
            add(EnStrings.social.comment.replyToPlaceholder("Bob"))
            add(EnStrings.social.comment.replyTargetLabel("Bob"))
            add(EnStrings.social.comment.loadFailedMessage("err"))
            add(EnStrings.social.comment.previewLoadFailedMessage("err"))
            add(EnStrings.social.comment.viewAllComments(1))
            add(EnStrings.social.comment.viewAllComments(25))
            add(EnStrings.social.comment.expandReplies(1))
            add(EnStrings.social.comment.expandReplies(3))
            add(EnStrings.social.comment.quotedReply("Bob", "Hi"))
            add(EnStrings.social.comment.quotedReply("", "Hi"))
            add(EnStrings.social.comment.formatLikedCount(12_000))
            add(EnStrings.social.comment.formatLikedCount(1_500_000))
            add(EnStrings.social.comment.formatQqDate(null, 12, 7))
            add(EnStrings.social.comment.formatQqDate(2025, 12, 7))

            LocalLibraryTab.entries.forEach { add(EnStrings.localMusic.libraryTabLabel(it)) }
            LocalTrackSortOrder.entries.forEach { add(EnStrings.localMusic.sortOrderLabel(it)) }
            add(EnStrings.localMusic.displayArtist(UNKNOWN_ARTIST_NAME))
            add(EnStrings.localMusic.displayArtist("多位歌手"))
            add(EnStrings.localMusic.displayAlbum(UNKNOWN_ALBUM_NAME))
            add(EnStrings.localMusic.displayAlbum(null))
            add(EnStrings.localMusic.displayPlaylistName(true, "我喜欢的音乐"))
            listOf(1, 3).forEach { count ->
                add(EnStrings.localMusic.songCount(count))
                add(EnStrings.localMusic.totalSongCount(count))
                add(EnStrings.localMusic.totalSongsCount(count))
                add(EnStrings.localMusic.totalAlbumsCount(count))
                add(EnStrings.localMusic.totalArtistsCount(count))
                add(EnStrings.localMusic.artistSummary(count, count))
                add(EnStrings.localMusic.artistLibrarySummary(count, count))
                add(EnStrings.localMusic.albumSummary("ArtistA", count))
                add(EnStrings.localMusic.playlistItemSubtitle(count, true))
                add(EnStrings.localMusic.playlistListSubtitle(count, count))
                add(EnStrings.localMusic.deletePlaylistMessage("Mix", count))
                add(EnStrings.localMusic.removeFolderSourceMessage("Mix", "Music", count))
                add(EnStrings.localMusic.removeAuthorizedFolderMessage(count))
                add(EnStrings.localMusic.importedTrackCount(count))
                add(EnStrings.localMusic.toastImportSummary(count, count))
            }
            add(EnStrings.localMusic.trackSubtitle("ArtistA", null))
            add(EnStrings.localMusic.durationMinutes(5))
            add(EnStrings.localMusic.resumePlaybackTitle("SongA"))
            add(EnStrings.localMusic.resumePlaybackSubtitle("ArtistA", 3))
            add(EnStrings.localMusic.searchSectionSongs(3))
            add(EnStrings.localMusic.searchSectionAlbums(2))
            add(EnStrings.localMusic.searchSectionArtists(1))
            add(EnStrings.localMusic.shareTrackChooserTitle("SongA"))
            add(EnStrings.localMusic.removeTrackDialogMessage("SongA"))
            add(EnStrings.localMusic.deleteFileDialogMessage("SongA"))
            add(EnStrings.localMusic.batchProcessDialogMessage(4))
            add(EnStrings.localMusic.addToLocalPlaylistTitle("SongA", 1))
            add(EnStrings.localMusic.addToLocalPlaylistTitle(null, 3))
            add(EnStrings.localMusic.removeTrackFromPlaylistDesc("SongA"))
            add(EnStrings.localMusic.hiddenTracksSubtitle(3))
            add(EnStrings.localMusic.secondsLabel(30))
            add(EnStrings.localMusic.folderTrackCountPath(7, "/Music"))
            add(EnStrings.localMusic.removeFolderDesc("Music"))
            add(EnStrings.localMusic.toastImportFailed(null))
            add(EnStrings.localMusic.toastBatchProcessed(5))
            add(EnStrings.localMusic.toastPlaylistCreated("Mix", false))
            add(EnStrings.localMusic.toastPlaylistCreated("Mix", true))
            add(EnStrings.localMusic.toastImportedToExistingPlaylist(2, "Mix"))
            add(EnStrings.localMusic.toastImportedToExistingPlaylist(0, "Mix"))
            add(EnStrings.localMusic.toastCreatedPlaylistFromFolder(2, "Mix"))
            add(EnStrings.localMusic.toastCreatedPlaylistFromFolder(0, "Mix"))
            add(EnStrings.localMusic.toastAuthorizedFolderImportedToExisting(2, "Mix"))
            add(EnStrings.localMusic.toastAuthorizedFolderImportedToExisting(0, "Mix"))
            add(EnStrings.localMusic.toastAuthorizedFolderCreatedPlaylist(2, "Mix"))
            add(EnStrings.localMusic.toastAuthorizedFolderCreatedPlaylist(0, "Mix"))
            add(EnStrings.localMusic.toastPlaylistTrackToggled("Mix", true))
            add(EnStrings.localMusic.toastAddedTracksToPlaylist(3, "Mix"))
            add(EnStrings.localMusic.toastAddedTracksToPlaylist(0, "Mix"))
            add(EnStrings.localMusic.toastPlaylistDeleted("Mix"))
            add(EnStrings.localMusic.toastRemovedFolder("Music"))

            listOf(1, 3).forEach { count ->
                add(EnStrings.download.songCount(count))
                add(EnStrings.download.summaryTotalSuffix(count))
                add(EnStrings.download.clearFailedDialogMessage(count))
                add(EnStrings.download.bannerSavedBatchSubtitle(count))
                add(EnStrings.download.bannerMultiTaskSubtitle(null, count, count))
                add(EnStrings.download.bannerWaitingMultiTitle(count))
                add(EnStrings.download.notificationBatchSummaryText(count, "Mix"))
            }
            add(EnStrings.download.unknownSongWithId(42L))
            add(EnStrings.download.deleteDownloadDialogMessage("SongA"))
            add(EnStrings.download.toastDeleted("SongA"))
            add(EnStrings.download.taskSummaryActive(2))
            add(EnStrings.download.taskSummaryPaused(1))
            add(EnStrings.download.taskSummaryFailed(1))
            add(EnStrings.download.taskSummarySucceeded(3))
            add(EnStrings.download.tabLabelWithCount(EnStrings.download.tabActive, 2))
            add(EnStrings.download.emptyTabTasks(EnStrings.download.tabFailed))
            add(EnStrings.download.selectedCountTitle(3))
            add(EnStrings.download.legendSucceeded(4))
            add(EnStrings.download.legendRunning(1))
            add(EnStrings.download.legendWaiting(2, 1))
            add(EnStrings.download.legendFailed(1))
            add(EnStrings.download.retryFailedWithCount(2))
            add(EnStrings.download.statusQueuePosition(3))
            add(EnStrings.download.statusSkippedExisting("ArtistA"))
            DOWNLOAD_QUALITY_LEVELS.forEach { add(EnStrings.download.qualityDescription(it)) }
            add(EnStrings.download.qualityStatusBatchSummary(3, 2))
            add(EnStrings.download.toastAlreadyDownloadedQuality("FLAC"))
            add(EnStrings.download.bannerPausedSubtitle(2, 1))
            add(EnStrings.download.bannerFinishedWithFailuresSubtitle(3, 1))
            add(EnStrings.download.bannerWaitingSingleTitle("SongA"))
            add(EnStrings.download.bannerDownloadingSingleTitle("SongA"))
            add(EnStrings.download.notificationDownloadingTitle("SongA"))
            add(EnStrings.download.notificationProgressText(45))
            add(EnStrings.download.notificationBatchProgressText(2, 5))
            add(EnStrings.download.notificationSuccessTitle("SongA"))
            add(EnStrings.download.notificationAlreadyDownloadedTitle("SongA"))
            add(EnStrings.download.notificationFailedTitle("SongA"))

            add(EnStrings.common.linkSongCount(12))
            add(EnStrings.common.linkArtistSongCount(25))
            add(EnStrings.common.linkArtistAlbumCount(4))
            add(EnStrings.common.fontFallbackToast("Global", "Inter", EnStrings.common.fontFallbackSystemUnavailable))

            add(EnStrings.cloud.gbUsedOfTotal(100))
            listOf(1, 5).forEach { count -> add(EnStrings.cloud.totalSongCount(count)) }
            add(EnStrings.cloud.kugouQuotaSummary(12, "1.2 GB"))
            add(EnStrings.cloud.batchDownloadSupporting(3))
            add(EnStrings.cloud.deleteBatchMessage(3))
            add(EnStrings.cloud.deleteSingleMessage("SongA"))
            add(EnStrings.cloud.matchSheetTitle("SongA"))
            add(EnStrings.cloud.matchConfirmMessage("FileA", "SongA"))
            add(EnStrings.cloud.uploadProgressCount(1, 3))
            add(EnStrings.cloud.uploadNotificationTitle(1, 3))
            add(EnStrings.cloud.uploadNotificationFailedSummary(1))
            add(EnStrings.cloud.uploadNotificationSucceededText(3, 3))
            add(EnStrings.cloud.uploadErrorCheckFailed(500))
            add(EnStrings.cloud.uploadErrorRegisterFailed(500))
            add(EnStrings.cloud.uploadErrorPublishFailed(500))
            add(EnStrings.cloud.uploadErrorNosHttp(403))
            add(EnStrings.cloud.toastAddedPlayNext(3))
            add(EnStrings.cloud.toastRemovedTracks(2))
            add(EnStrings.cloud.toastRemovedTracksPartial(2, 1))
            add(EnStrings.cloud.minutesAgo(5L))
            add(EnStrings.cloud.hoursAgo(2L))
            add(EnStrings.cloud.daysAgo(3L))

            add(EnStrings.recognition.recordedSeconds(4))
            add(EnStrings.recognition.recordedWaitWindow(2, 5))
            add(EnStrings.recognition.recordedMatchingAttempt(5, 1))
            add(EnStrings.recognition.roundProgress(1, "Matching..."))
            add(EnStrings.recognition.playbackListeningSubtitle("Round 1"))
            add(EnStrings.recognition.attemptRangeSeconds(0, 5))
            add(EnStrings.recognition.attemptMatching("0-5s"))
            add(EnStrings.recognition.attemptMissed("0-5s"))
            add(EnStrings.recognition.attemptSilent("0-5s"))
            add(EnStrings.recognition.attemptHit("5-10s"))
            add(EnStrings.recognition.hitAtSecond(7, 5))
            add(EnStrings.recognition.candidateSubtitle("ArtistA", "0:42"))
            add(EnStrings.recognition.playCandidateFromDesc("0:42", "SongA"))
            add(EnStrings.recognition.coverContentDesc("SongA"))
            add(EnStrings.recognition.matchedPosition("0:42"))
            add(EnStrings.recognition.playFromPosition("0:42"))
            add(EnStrings.recognition.notFoundMultiRound(2, 15))
            add(EnStrings.recognition.notFoundSingleRound(15, 3))
            add(EnStrings.recognition.clearHistoryDialogMessage(10))
            add(EnStrings.recognition.historyFooterNote(100))
            add(EnStrings.recognition.formatHistoryDate(null, 9, 20))
            add(EnStrings.recognition.formatHistoryDate(2025, 12, 31))
            add(EnStrings.recognition.errorRecorderReadFailed(-3))
            add(EnStrings.recognition.errorMatchServerCode(502))

            add(EnStrings.source.scriptFailureEntry("a.js", "err"))
            add(EnStrings.source.remoteUnmSourceLabel("auto"))
            add(EnStrings.source.communitySourceLabel("NetEase"))
            add(EnStrings.source.directPluginUnavailable("SongA"))
            add(EnStrings.source.externalResolveFailed("SongA"))
            add(EnStrings.source.archiveReadFailed("EOF"))
            add(EnStrings.source.archiveParseFailed(EnStrings.source.archiveKind7z, "bad"))
            add(EnStrings.source.archiveParseFailed(EnStrings.source.archiveKindGeneric, "bad"))
            add(EnStrings.source.archiveTooManyEntries(1000))
            MusicPlatform.entries.forEach {
                add(EnStrings.source.platformDisplayName(it))
                add(EnStrings.source.platformShortName(it))
            }

            add(EnStrings.connectivity.lanLinkPairingWith("Desktop"))
            add(EnStrings.connectivity.lanLinkPairedWith("Desktop"))
            add(EnStrings.connectivity.lanLinkHostPairedWith("Phone"))
            add(EnStrings.connectivity.lanLinkConnectingTo("Desktop"))
            add(EnStrings.connectivity.lanLinkPeerUnpaired("Desktop"))
            add(EnStrings.connectivity.lanLinkPeerExited("Desktop"))
            add(EnStrings.connectivity.lanLinkPeerDisconnected("Desktop"))
            add(EnStrings.connectivity.lanLinkDiscoveryPortBusy(18920))
            add(EnStrings.connectivity.lanLinkWrongCodeRemaining(2))
            add(EnStrings.connectivity.dlnaPlayingOnDevice("Living Room TV"))
            add(EnStrings.connectivity.dlnaInvalidVolume("abc"))
            add(EnStrings.connectivity.dlnaUpnpError(705, "Locked"))
            add(EnStrings.connectivity.dlnaUpnpError(null, null))

            add(EnStrings.auth.qrScanAbnormal(404))
            add(EnStrings.auth.kugouQrConfirmingWithName("Alice"))
            add(EnStrings.auth.kugouQrSuccess("Alice"))

            add(EnStrings.coreUi.playlistSongCount("12"))
            add(EnStrings.coreUi.selectedCount(3, EnStrings.coreUi.trackUnit))
            add(EnStrings.coreUi.selectedSongCount(3))
            add(EnStrings.coreUi.copiedLabelToast(EnStrings.coreUi.copyLabelTitle))

            add(EnStrings.desktop.messagesButtonTooltip(0))
            add(EnStrings.desktop.messagesButtonTooltip(3))
            add(EnStrings.desktop.downloadsProgressTooltip(45))
            add(EnStrings.desktop.shortcutExitSuffix("Roaming"))
            add(EnStrings.desktop.shortcutReturnSuffix("Local Music"))
            add(EnStrings.desktop.localFolderSubtitle(1))
            add(EnStrings.desktop.localFolderSubtitle(4))
            add(EnStrings.desktop.localArtistSubtitle(1))
            add(EnStrings.desktop.localArtistSubtitle(4))
            add(EnStrings.desktop.localAlbumSubtitle("ArtistA"))
            add(EnStrings.desktop.trayTooltipPlaying("SongA - ArtistA"))
            add(EnStrings.desktop.trayHeaderPlaying("SongA - ArtistA"))
            add(EnStrings.desktop.hotkeyConflictReassigned("Ctrl+Alt+P", "Play / Pause"))
            add(EnStrings.desktop.settingsSearchResultCount(1))
            add(EnStrings.desktop.settingsSearchResultCount(5))
            add(EnStrings.desktop.nowPlayingCardsCollapsed(3, 6))
            add(EnStrings.desktop.titleBarButtonsCollapsed(4, 9))
            add(EnStrings.desktop.libraryShortcutsCollapsed(2, 6))
            add(EnStrings.desktop.accountNeteaseSwitchedToast("Alice"))
            add(EnStrings.desktop.accountNeteaseLoggedOutToast("Alice"))
            add(EnStrings.desktop.accountKugouSwitchedToast("Bob"))
            add(EnStrings.desktop.accountKugouLoggedOutToast("Bob"))
            add(EnStrings.desktop.crossfadeSeconds("3"))
            add(EnStrings.desktop.cacheRelocating("10 MB", "50 MB"))
            add(EnStrings.desktop.cacheDirChangeFailedToast("Permission denied"))
            add(EnStrings.desktop.cacheUsageSummary("100 MB", "60 MB", "20 MB", "5 MB", "15 MB"))
            add(EnStrings.desktop.cacheClearedToast("80 MB"))
            add(EnStrings.desktop.cacheErrorCopyFailed("Disk full"))
            add(EnStrings.desktop.downloadScanCompletedToast(1))
            add(EnStrings.desktop.downloadScanCompletedToast(12))
            add(EnStrings.desktop.downloaderSingleCompleted("SongA"))
            add(EnStrings.desktop.downloaderSingleSkipped("SongA"))
            add(EnStrings.desktop.downloaderSingleFailed("SongA", "403"))
            add(EnStrings.desktop.downloaderBatchCompleted("Mix", 0))
            add(EnStrings.desktop.downloaderBatchCompleted("Mix", 2))
            add(EnStrings.desktop.audioDeviceSystemDefaultWithAo("wasapi"))
            add(EnStrings.desktop.audioDeviceCurrentLabel("Speakers"))
            add(EnStrings.desktop.dlnaCastFailed("SongA", "Timeout"))
            add(EnStrings.desktop.playbackTrackNoSource("SongA"))
            add(EnStrings.desktop.playbackTrackCopyrightOrVip("SongA"))
            add(EnStrings.desktop.webLoginLaunchFailed("Not found"))
            add(EnStrings.desktop.kugouWelcomeUser("Alice"))
            add(EnStrings.desktop.recognitionPlaybackListening("Recorded 5s"))
            add(EnStrings.desktop.pluginDynamicBackdropActive("DemoPlugin", "Aurora"))
            add(EnStrings.desktop.pluginPageRenderError("NullPointerException"))
            add(EnStrings.desktop.pluginNativeCrashNotice("DemoPlugin"))
            add(EnStrings.desktop.pluginNativeReadFailed("EOF"))
            add(EnStrings.desktop.pluginNativeApiMismatch("2.0", 1))
            add(EnStrings.desktop.pluginNativeHashMismatch("plugin.jar"))
            add(EnStrings.desktop.pluginNativeNotImplementing("Main"))
            add(EnStrings.desktop.pluginNativeClassNotFound("com.example.Main"))
            add(EnStrings.desktop.pluginNativeMissingNoArgCtor("com.example.Main"))
            add(EnStrings.desktop.pluginNativeInstantiateFailed("com.example.Main", "Error"))
            add(EnStrings.desktop.pluginNativeTimeout("onLoad", 10L))
            add(EnStrings.desktop.pluginNativeCallFailed("onLoad", "Error"))
            add(EnStrings.desktop.pluginNativeCallError("resolve", "Error"))
            add(EnStrings.desktop.pluginNativeAutoDisabled(5, "Timeout"))
            add(EnStrings.desktop.pluginNativeBackdropStalled("aurora"))
            add(EnStrings.desktop.pluginNativeMissingPermission("playback.read"))
            add(EnStrings.desktop.savedCoverToFileToast("cover.png"))
            add(EnStrings.desktop.savedToFileToast("share.png"))
            add(EnStrings.desktop.exportedToFileToast("rules.json"))
            add(EnStrings.desktop.lanLinkPairedCountSubtitle(1))
            add(EnStrings.desktop.lanLinkPairedCountSubtitle(2))
            add(EnStrings.desktop.lanLinkPairCountdown(30, 1))
            add(EnStrings.desktop.lanLinkPairCountdown(30, 3))
            add(EnStrings.desktop.lxExpandRemaining(4))
            add(EnStrings.desktop.fontImportedPartialToast(2, 1, "Invalid font"))
            add(EnStrings.desktop.appVersionDev("1.0.0-dev"))
            add(EnStrings.desktop.appVersionRelease("1.0.0", prerelease = false))
            add(EnStrings.desktop.appVersionRelease("1.0.0-beta.1", prerelease = true))
            add(EnStrings.desktop.appVersionUpdateAvailable("Version 1.0.0", "1.1.0", prerelease = true))
            add(EnStrings.desktop.sleepTimerMinutes(30))
            add(EnStrings.desktop.sleepTimerRangeHint(120))
            add(EnStrings.desktop.playerButtonsConfiguring("Left Slot"))
            add(EnStrings.desktop.localPlaylistNameDefaultPlaceholder("Favorites"))
            add(EnStrings.desktop.localRemovePlaylistConfirm("Favorites"))
            add(EnStrings.desktop.localScanExcludedCount(1))
            add(EnStrings.desktop.localScanExcludedCount(3))
            add(EnStrings.desktop.localScanSecondsShort(30))
            add(EnStrings.desktop.localScanProgress(3, 10))
            add(EnStrings.desktop.localScanShortProgress(3, 10))
            add(EnStrings.desktop.cloudUploadProgressTooltip(50))
            add(EnStrings.desktop.cloudUploadEnqueuedPartial(2))
            add(EnStrings.desktop.cloudUploadEnqueuedAll(5))
            add(EnStrings.desktop.cloudUploadSummary(3, 5, 0))
            add(EnStrings.desktop.cloudUploadSummary(3, 5, 1))
            add(EnStrings.desktop.cloudUploadStatusUploading(75))
            add(EnStrings.desktop.cloudUploadBatchFinished(4, 0))
            add(EnStrings.desktop.cloudUploadBatchFinished(3, 1))
            add(EnStrings.desktop.downloadsFinishedCount(2, 5))
            add(EnStrings.desktop.downloadsEmptyFilter("Active"))
            add(EnStrings.desktop.chatLoadedCount(20))
            add(EnStrings.desktop.shareSelectLyricsProgress(2, 6))
            add(EnStrings.desktop.shareBgCoverColor(1))
            add(EnStrings.desktop.playlistMoreOptionsForTrack("SongA"))
        }
        enOutputs.forEach { output ->
            assertFalse("Unexpected CJK in parameterized English output: $output", containsCjk(output))
        }

        // 播放来源键在英文下应映射到英文文案，不泄露中文键名
        AppI18n.update(AppLanguage.EN)
        listOf("音乐新作", "最近播放", "听歌排行", "听歌数据", "私信", "我的云盘", "酷狗云盘", "链接", "style_favourite", "style_曲风").forEach { key ->
            val (prefix, name) = playSourceText(key, "")
            assertFalse("Unexpected CJK prefix for $key: $prefix", containsCjk(prefix))
            assertFalse("Unexpected CJK name for $key: $name", name != null && containsCjk(name))
        }
        assertFalse(containsCjk(BatchEnqueueResult(2, 1, 1).toToastMessage()))
        assertFalse(containsCjk(BatchEnqueueResult(2, 1, 1).toToastMessage(isPodcast = true)))
        assertFalse(containsCjk(cleanBeyondPercentText("超过了88%的用户")))
        assertFalse(containsCjk(weekdayLabel("2026-12-07")))
        assertFalse(containsCjk(fullWeekdayLabel("2026-12-07")))
        assertFalse(containsCjk(fullMonthDayLabel("2026-12-07")))
        sortedPeriodKeys().forEach { key -> assertFalse(containsCjk(periodLabel(key))) }
        MessageTab.entries.forEach { tab -> assertFalse(containsCjk(tab.title)) }
        PrivateCardKind.entries.forEach { kind -> assertFalse(containsCjk(kind.label)) }
        LocalLibraryTab.entries.forEach { tab -> assertFalse(containsCjk(tab.localizedLabel())) }
        LocalTrackSortOrder.entries.forEach { order -> assertFalse(containsCjk(order.localizedLabel())) }
        assertFalse(containsCjk(LocalFolderTree.buildTree(emptyList()).name))
        assertFalse(containsCjk(PLUGIN_NOT_BETTER))
        val resumeFallback = resolveResumePlayback(
            QueueState(
                queue = listOf(QueueItem(songId = 1L, title = "", artist = "ArtistA", coverUrl = "")),
                currentIndex = 0,
                playContext = "",
                playSource = null
            )
        )!!
        assertFalse(containsCjk(resumeFallback.trackTitle))
    }

    @Test
    fun `batch 4b string tables are non-blank and english omits unexpected cjk`() {
        listOf(ZhCnStrings, EnStrings).forEach { bundle ->
            assertAllStringGettersNonBlank("common", bundle.common)
            assertAllStringGettersNonBlank("player.core", bundle.player.core)
            assertAllStringGettersNonBlank("player.lyrics", bundle.player.lyrics)
            assertAllStringGettersNonBlank("player.audio", bundle.player.audio)
            assertAllStringGettersNonBlank("cloud", bundle.cloud)
            assertAllStringGettersNonBlank("recognition", bundle.recognition)
            assertAllStringGettersNonBlank("source", bundle.source)
            assertAllStringGettersNonBlank("connectivity", bundle.connectivity)
            assertAllStringGettersNonBlank("auth", bundle.auth)
            assertAllStringGettersNonBlank("coreUi", bundle.coreUi)
        }
        assertNoUnexpectedCjk("common", EnStrings.common)
        assertNoUnexpectedCjk("player.core", EnStrings.player.core)
        assertNoUnexpectedCjk("player.lyrics", EnStrings.player.lyrics)
        assertNoUnexpectedCjk("player.audio", EnStrings.player.audio)
        assertNoUnexpectedCjk("cloud", EnStrings.cloud)
        assertNoUnexpectedCjk("recognition", EnStrings.recognition)
        assertNoUnexpectedCjk("source", EnStrings.source)
        assertNoUnexpectedCjk("connectivity", EnStrings.connectivity)
        assertNoUnexpectedCjk("auth", EnStrings.auth)
        assertNoUnexpectedCjk("coreUi", EnStrings.coreUi)

        try {
            AppI18n.update(AppLanguage.EN)
            FloatingLyricSecondary.entries.forEach {
                assertFalse(containsCjk(it.localizedLabel()))
            }
            FloatingLyricAlign.entries.forEach {
                assertFalse(containsCjk(it.localizedLabel()))
            }
            assertFalse(
                containsCjk(
                    com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricFrames.idleText()
                )
            )
        } finally {
            AppI18n.update(AppLanguage.ZH_CN)
        }
    }

    @Test
    fun `desktop string table and parameterized builders are complete across languages`() {
        listOf(ZhCnStrings, EnStrings).forEach { s ->
            assertAllStringGettersNonBlank("desktop", s.desktop)
            assertTrue(s.desktop.messagesButtonTooltip(0).isNotBlank())
            assertTrue(s.desktop.messagesButtonTooltip(3).contains("3"))
            assertTrue(s.desktop.downloadsProgressTooltip(45).contains("45%"))
            assertTrue(s.desktop.shortcutExitSuffix("FM").contains("FM"))
            assertTrue(s.desktop.shortcutReturnSuffix("Local").contains("Local"))
            assertTrue(s.desktop.localFolderSubtitle(2).contains("2"))
            assertTrue(s.desktop.localArtistSubtitle(2).contains("2"))
            assertTrue(s.desktop.localAlbumSubtitle("ArtistA").contains("ArtistA"))
            assertTrue(s.desktop.trayTooltipPlaying("SongA").contains("SongA"))
            assertTrue(s.desktop.trayHeaderPlaying("SongA").contains("SongA"))
            assertTrue(s.desktop.hotkeyConflictReassigned("Ctrl+Alt+P", "Play").contains("Ctrl+Alt+P"))
            assertTrue(s.desktop.settingsSearchResultCount(4).contains("4"))
            assertTrue(s.desktop.nowPlayingCardsCollapsed(3, 6).contains("3/6"))
            assertTrue(s.desktop.titleBarButtonsCollapsed(4, 9).contains("4/9"))
            assertTrue(s.desktop.libraryShortcutsCollapsed(2, 6).contains("2/6"))
            assertTrue(s.desktop.accountNeteaseSwitchedToast("Alice").contains("Alice"))
            assertTrue(s.desktop.accountNeteaseLoggedOutToast("Alice").contains("Alice"))
            assertTrue(s.desktop.accountKugouSwitchedToast("Bob").contains("Bob"))
            assertTrue(s.desktop.accountKugouLoggedOutToast("Bob").contains("Bob"))
            assertTrue(s.desktop.crossfadeSeconds("3").contains("3"))
            assertTrue(s.desktop.cacheRelocating("10 MB", "50 MB").contains("50 MB"))
            assertTrue(s.desktop.cacheDirChangeFailedToast("err").contains("err"))
            assertTrue(s.desktop.cacheUsageSummary("100 MB", "60 MB", "20 MB", "5 MB", "15 MB").contains("100 MB"))
            assertTrue(s.desktop.cacheClearedToast("80 MB").contains("80 MB"))
            assertTrue(s.desktop.cacheErrorCopyFailed("err").contains("err"))
            assertTrue(s.desktop.downloadScanCompletedToast(12).contains("12"))
            assertTrue(s.desktop.downloaderSingleCompleted("SongA").contains("SongA"))
            assertTrue(s.desktop.downloaderSingleSkipped("SongA").contains("SongA"))
            assertTrue(s.desktop.downloaderSingleFailed("SongA", "403").contains("403"))
            assertTrue(s.desktop.downloaderBatchCompleted("Mix", 0).contains("Mix"))
            assertTrue(s.desktop.downloaderBatchCompleted("Mix", 2).contains("2"))
            assertTrue(s.desktop.audioDeviceSystemDefaultWithAo("wasapi").contains("wasapi"))
            assertTrue(s.desktop.audioDeviceCurrentLabel("Speakers").contains("Speakers"))
            assertTrue(s.desktop.dlnaCastFailed("SongA", "Timeout").contains("Timeout"))
            assertTrue(s.desktop.playbackTrackNoSource("SongA").contains("SongA"))
            assertTrue(s.desktop.playbackTrackCopyrightOrVip("SongA").contains("SongA"))
            assertTrue(s.desktop.webLoginLaunchFailed("err").contains("err"))
            assertTrue(s.desktop.kugouWelcomeUser("Alice").contains("Alice"))
            assertTrue(s.desktop.recognitionPlaybackListening("5s").contains("5s"))
            assertTrue(s.desktop.pluginDynamicBackdropActive("Demo", "Aurora").contains("Aurora"))
            assertTrue(s.desktop.pluginPageRenderError("err").contains("err"))
            assertTrue(s.desktop.pluginNativeCrashNotice("Demo").contains("Demo"))
            assertTrue(s.desktop.pluginNativeReadFailed("err").contains("err"))
            assertTrue(s.desktop.pluginNativeApiMismatch("2.0", 1).contains("2.0"))
            assertTrue(s.desktop.pluginNativeHashMismatch("a.jar").contains("a.jar"))
            assertTrue(s.desktop.pluginNativeNotImplementing("Main").contains("Main"))
            assertTrue(s.desktop.pluginNativeClassNotFound("Main").contains("Main"))
            assertTrue(s.desktop.pluginNativeMissingNoArgCtor("Main").contains("Main"))
            assertTrue(s.desktop.pluginNativeInstantiateFailed("Main", "err").contains("Main"))
            assertTrue(s.desktop.pluginNativeTimeout("onLoad", 10L).contains("10"))
            assertTrue(s.desktop.pluginNativeCallFailed("onLoad", "err").contains("onLoad"))
            assertTrue(s.desktop.pluginNativeCallError("resolve", "err").contains("resolve"))
            assertTrue(s.desktop.pluginNativeAutoDisabled(5, "err").contains("5"))
            assertTrue(s.desktop.pluginNativeBackdropStalled("aurora").contains("aurora"))
            assertTrue(s.desktop.pluginNativeMissingPermission("playback.read").contains("playback.read"))
            assertTrue(s.desktop.savedCoverToFileToast("cover.png").contains("cover.png"))
            assertTrue(s.desktop.savedToFileToast("share.png").contains("share.png"))
            assertTrue(s.desktop.exportedToFileToast("rules.json").contains("rules.json"))
            assertTrue(s.desktop.lanLinkPairedCountSubtitle(2).contains("2"))
            assertTrue(s.desktop.lanLinkPairCountdown(30, 3).contains("30"))
            assertTrue(s.desktop.lxExpandRemaining(4).contains("4"))
            assertTrue(s.desktop.fontImportedPartialToast(2, 1, "bad").contains("bad"))
            assertTrue(s.desktop.appVersionDev("1.0").contains("1.0"))
            assertTrue(s.desktop.appVersionRelease("1.0", prerelease = false).contains("1.0"))
            assertTrue(s.desktop.appVersionRelease("1.0", prerelease = true).contains("1.0"))
            assertTrue(s.desktop.appVersionUpdateAvailable("1.0", "1.1", prerelease = true).contains("1.1"))
            assertTrue(s.desktop.sleepTimerMinutes(30).contains("30"))
            assertTrue(s.desktop.sleepTimerRangeHint(120).contains("120"))
            assertTrue(s.desktop.playerButtonsConfiguring("Left").contains("Left"))
            assertTrue(s.desktop.localPlaylistNameDefaultPlaceholder("Fav").contains("Fav"))
            assertTrue(s.desktop.localRemovePlaylistConfirm("Fav").contains("Fav"))
            assertTrue(s.desktop.localScanExcludedCount(3).contains("3"))
            assertTrue(s.desktop.localScanSecondsShort(30).contains("30"))
            assertTrue(s.desktop.localScanProgress(3, 10).contains("3/10"))
            assertTrue(s.desktop.localScanShortProgress(3, 10).contains("3/10"))
            assertTrue(s.desktop.cloudUploadProgressTooltip(50).contains("50%"))
            assertTrue(s.desktop.cloudUploadEnqueuedPartial(2).contains("2"))
            assertTrue(s.desktop.cloudUploadEnqueuedAll(5).contains("5"))
            assertTrue(s.desktop.cloudUploadSummary(3, 5, 1).contains("3/5"))
            assertTrue(s.desktop.cloudUploadStatusUploading(75).contains("75%"))
            assertTrue(s.desktop.cloudUploadBatchFinished(3, 1).contains("3"))
            assertTrue(s.desktop.downloadsFinishedCount(2, 5).contains("2 / 5"))
            assertTrue(s.desktop.downloadsEmptyFilter("Active").contains("Active"))
            assertTrue(s.desktop.chatLoadedCount(20).contains("20"))
            assertTrue(s.desktop.shareSelectLyricsProgress(2, 6).contains("2/6"))
            assertTrue(s.desktop.shareBgCoverColor(1).contains("1"))
            assertTrue(s.desktop.playlistMoreOptionsForTrack("SongA").contains("SongA"))
        }
        assertNoUnexpectedCjk("desktop", EnStrings.desktop)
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
