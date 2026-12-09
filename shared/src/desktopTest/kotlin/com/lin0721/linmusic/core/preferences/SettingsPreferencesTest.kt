package com.lin0721.linmusic.core.preferences

import com.lin0721.linmusic.core.i18n.AppLanguage
import com.lin0721.linmusic.core.lanlink.LanLinkPlaybackMode
import com.lin0721.linmusic.core.lanlink.LanLinkPlaybackModeState
import com.lin0721.linmusic.core.player.PersonalFmMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class SettingsPreferencesTest {

    private lateinit var dir: File
    private lateinit var settings: SettingsPreferences

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("melodia-prefs-test").toFile()
        settings = SettingsPreferences(PreferencesStores.get(File(dir, "settings.preferences_pb")))
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun fullScreenLyricKeepScreenOnDefaultsToFalseAndPersists() = runBlocking {
        assertFalse(settings.fullScreenLyricKeepScreenOn.first())

        settings.saveFullScreenLyricKeepScreenOn(true)
        assertEquals(true, settings.fullScreenLyricKeepScreenOn.first())

        settings.saveFullScreenLyricKeepScreenOn(false)
        assertEquals(false, settings.fullScreenLyricKeepScreenOn.first())
    }

    @Test
    fun bottomBarGradientDefaultsToFalseAndPersists() = runBlocking {
        assertFalse(settings.bottomBarGradient.first())

        settings.saveBottomBarGradient(true)
        assertEquals(true, settings.bottomBarGradient.first())

        settings.saveBottomBarGradient(false)
        assertEquals(false, settings.bottomBarGradient.first())
    }

    @Test
    fun personalFmModeDefaultsToDefaultAndPersists() = runBlocking {
        assertEquals(PersonalFmMode.DEFAULT, settings.personalFmMode.first())

        settings.savePersonalFmMode(PersonalFmMode.NIGHT_EMO)
        assertEquals(PersonalFmMode.NIGHT_EMO, settings.personalFmMode.first())

        settings.savePersonalFmMode(PersonalFmMode.EXPLORE)
        assertEquals(PersonalFmMode.EXPLORE, settings.personalFmMode.first())
    }

    @Test
    fun alwaysShowLikedBadgeDefaultsToTrueAndPersists() = runBlocking {
        assertEquals(true, settings.alwaysShowLikedBadge.first())

        settings.saveAlwaysShowLikedBadge(false)
        assertFalse(settings.alwaysShowLikedBadge.first())

        settings.saveAlwaysShowLikedBadge(true)
        assertEquals(true, settings.alwaysShowLikedBadge.first())
    }

    @Test
    fun homeSearchButtonAndDiscoveryTogglesDefaultToTrueAndPersist() = runBlocking {
        assertEquals(true, settings.homeSearchButtonEnabled.first())
        assertEquals(true, settings.hotSearchEnabled.first())
        assertEquals(true, settings.playlistTagsEnabled.first())

        settings.saveHomeSearchButtonEnabled(false)
        settings.saveHotSearchEnabled(false)
        settings.savePlaylistTagsEnabled(false)

        assertFalse(settings.homeSearchButtonEnabled.first())
        assertFalse(settings.hotSearchEnabled.first())
        assertFalse(settings.playlistTagsEnabled.first())

        settings.saveHomeSearchButtonEnabled(true)
        assertEquals(true, settings.homeSearchButtonEnabled.first())
    }

    @Test
    fun sidebarMessageDefaultsToTrueAndPersists() = runBlocking {
        assertEquals(true, settings.sidebarMessageEnabled.first())

        settings.saveSidebarMessageEnabled(false)
        assertFalse(settings.sidebarMessageEnabled.first())

        settings.saveSidebarMessageEnabled(true)
        assertEquals(true, settings.sidebarMessageEnabled.first())
    }

    @Test
    fun lanLinkPlaybackModeDefaultsToSingleDeviceAndSupportsMonotonicLwwSync() = runBlocking {
        var now = 5_000L
        val clockedSettings = SettingsPreferences(
            dataStore = PreferencesStores.get(File(dir, "clocked-settings.preferences_pb")),
            clockMs = { now }
        )

        assertEquals(LanLinkPlaybackMode.SINGLE_DEVICE, clockedSettings.lanLinkPlaybackMode.first())
        assertEquals(LanLinkPlaybackModeState(LanLinkPlaybackMode.SINGLE_DEVICE, 0L), clockedSettings.lanLinkPlaybackModeState.first())

        // 用户主动保存应持久化并使用当前时间戳
        clockedSettings.saveLanLinkPlaybackMode(LanLinkPlaybackMode.INDEPENDENT)
        assertEquals(LanLinkPlaybackMode.INDEPENDENT, clockedSettings.lanLinkPlaybackMode.first())
        assertEquals(LanLinkPlaybackModeState(LanLinkPlaybackMode.INDEPENDENT, 5_000L), clockedSettings.lanLinkPlaybackModeState.first())

        // 时钟回拨时仍保持单调递增时间戳
        now = 2_000L
        clockedSettings.saveLanLinkPlaybackMode(LanLinkPlaybackMode.SINGLE_DEVICE)
        assertEquals(LanLinkPlaybackModeState(LanLinkPlaybackMode.SINGLE_DEVICE, 5_001L), clockedSettings.lanLinkPlaybackModeState.first())

        // 旧时间戳的远端同步应被忽略，更新或相等时间戳才生效
        clockedSettings.applySynced(LanLinkPlaybackMode.INDEPENDENT, 4_000L)
        assertEquals(LanLinkPlaybackModeState(LanLinkPlaybackMode.SINGLE_DEVICE, 5_001L), clockedSettings.lanLinkPlaybackModeState.first())

        clockedSettings.applySynced(LanLinkPlaybackMode.INDEPENDENT, 6_000L)
        assertEquals(LanLinkPlaybackModeState(LanLinkPlaybackMode.INDEPENDENT, 6_000L), clockedSettings.lanLinkPlaybackModeState.first())
    }

    @Test
    fun lanLinkBackgroundKeepaliveDefaultsToTrueAndPersists() = runBlocking {
        assertEquals(true, settings.lanLinkBackgroundKeepalive.first())

        settings.saveLanLinkBackgroundKeepalive(false)
        assertFalse(settings.lanLinkBackgroundKeepalive.first())

        settings.saveLanLinkBackgroundKeepalive(true)
        assertEquals(true, settings.lanLinkBackgroundKeepalive.first())
    }

    @Test
    fun shareImageWithLinkDefaultsToFalseAndPersists() = runBlocking {
        assertFalse(settings.shareImageWithLink.first())

        settings.saveShareImageWithLink(true)
        assertEquals(true, settings.shareImageWithLink.first())

        settings.saveShareImageWithLink(false)
        assertFalse(settings.shareImageWithLink.first())
    }

    @Test
    fun appLanguageDefaultsToSystemAndPersists() = runBlocking {
        assertEquals(AppLanguage.SYSTEM, settings.appLanguage.first())

        settings.setAppLanguage(AppLanguage.EN)
        assertEquals(AppLanguage.EN, settings.appLanguage.first())

        settings.setAppLanguage(AppLanguage.ZH_CN)
        assertEquals(AppLanguage.ZH_CN, settings.appLanguage.first())

        settings.setAppLanguage(AppLanguage.SYSTEM)
        assertEquals(AppLanguage.SYSTEM, settings.appLanguage.first())
    }

    @Test
    fun dynamicCoverEnabledDefaultsToFalseAndPersists() = runBlocking {
        assertFalse(settings.dynamicCoverEnabled.first())

        settings.saveDynamicCoverEnabled(true)
        assertEquals(true, settings.dynamicCoverEnabled.first())

        settings.saveDynamicCoverEnabled(false)
        assertFalse(settings.dynamicCoverEnabled.first())
    }

    @Test
    fun tabletEdgeToEdgeCardsDefaultsToFalseAndPersists() = runBlocking {
        assertFalse(settings.tabletEdgeToEdgeCards.first())

        settings.saveTabletEdgeToEdgeCards(true)
        assertEquals(true, settings.tabletEdgeToEdgeCards.first())

        settings.saveTabletEdgeToEdgeCards(false)
        assertFalse(settings.tabletEdgeToEdgeCards.first())
    }

    @Test
    fun mvBackgroundEnabledDefaultsToFalseAndPersists() = runBlocking {
        assertFalse(settings.mvBackgroundEnabled.first())

        settings.saveMvBackgroundEnabled(true)
        assertEquals(true, settings.mvBackgroundEnabled.first())

        settings.saveMvBackgroundEnabled(false)
        assertFalse(settings.mvBackgroundEnabled.first())
    }

    @Test
    fun mvBackgroundResolutionDefaultsTo720AndPersists() = runBlocking {
        assertEquals(SettingsPreferences.MV_RESOLUTION_720, settings.mvBackgroundResolution.first())

        settings.saveMvBackgroundResolution(SettingsPreferences.MV_RESOLUTION_1080)
        assertEquals(SettingsPreferences.MV_RESOLUTION_1080, settings.mvBackgroundResolution.first())

        settings.saveMvBackgroundResolution(SettingsPreferences.MV_RESOLUTION_480)
        assertEquals(SettingsPreferences.MV_RESOLUTION_480, settings.mvBackgroundResolution.first())

        settings.saveMvBackgroundResolution(999)
        assertEquals(SettingsPreferences.MV_RESOLUTION_720, settings.mvBackgroundResolution.first())
    }

    @Test
    fun mvBackgroundDisplayModeDefaultsToFillAndPersists() = runBlocking {
        assertEquals(SettingsPreferences.MV_DISPLAY_MODE_FILL, settings.mvBackgroundDisplayMode.first())

        settings.saveMvBackgroundDisplayMode(SettingsPreferences.MV_DISPLAY_MODE_FIT)
        assertEquals(SettingsPreferences.MV_DISPLAY_MODE_FIT, settings.mvBackgroundDisplayMode.first())

        settings.saveMvBackgroundDisplayMode(SettingsPreferences.MV_DISPLAY_MODE_FILL)
        assertEquals(SettingsPreferences.MV_DISPLAY_MODE_FILL, settings.mvBackgroundDisplayMode.first())

        settings.saveMvBackgroundDisplayMode("unknown")
        assertEquals(SettingsPreferences.MV_DISPLAY_MODE_FILL, settings.mvBackgroundDisplayMode.first())
    }

    @Test
    fun videoCacheMaxSizeDefaultsTo512MbAndPersists() = runBlocking {
        assertEquals(SettingsPreferences.VIDEO_CACHE_SIZE_512_MB, settings.videoCacheMaxSize.first())

        settings.saveVideoCacheMaxSize(SettingsPreferences.VIDEO_CACHE_SIZE_256_MB)
        assertEquals(SettingsPreferences.VIDEO_CACHE_SIZE_256_MB, settings.videoCacheMaxSize.first())

        settings.saveVideoCacheMaxSize(SettingsPreferences.VIDEO_CACHE_SIZE_1_GB)
        assertEquals(SettingsPreferences.VIDEO_CACHE_SIZE_1_GB, settings.videoCacheMaxSize.first())

        settings.saveVideoCacheMaxSize(SettingsPreferences.VIDEO_CACHE_SIZE_2_GB)
        assertEquals(SettingsPreferences.VIDEO_CACHE_SIZE_2_GB, settings.videoCacheMaxSize.first())

        settings.saveVideoCacheMaxSize(123456L)
        assertEquals(SettingsPreferences.VIDEO_CACHE_SIZE_512_MB, settings.videoCacheMaxSize.first())
    }
}
