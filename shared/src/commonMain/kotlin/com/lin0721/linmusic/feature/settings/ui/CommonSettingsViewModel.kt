package com.lin0721.linmusic.feature.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.i18n.AppLanguage
import com.lin0721.linmusic.core.kugou.KugouClientMode
import com.lin0721.linmusic.core.kugou.KugouConfig
import com.lin0721.linmusic.core.lanlink.LanLinkPlaybackMode
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.player.CrossfadePolicy
import com.lin0721.linmusic.core.player.domain.LyricFilterConfig
import com.lin0721.linmusic.core.player.domain.LyricFilterRules
import com.lin0721.linmusic.core.preferences.FullPlayerCardLayout
import com.lin0721.linmusic.core.preferences.FullPlayerCardSetting
import com.lin0721.linmusic.core.preferences.PlayerButtonLayout
import com.lin0721.linmusic.core.preferences.PlayerButtonLayoutConfig
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.preferences.ThemeMode
import com.lin0721.linmusic.core.preferences.ThemeSettings
import com.lin0721.linmusic.core.preferences.UiScale
import com.lin0721.linmusic.core.source.SourcePreferences
import com.lin0721.linmusic.core.ui.skin.SkinRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// 各端共有的本地设置项；平台专属的设置由各端自己的 ViewModel 负责
class CommonSettingsViewModel(
    private val settingsPreferences: SettingsPreferences,
    private val sourcePreferences: SourcePreferences,
    val skins: SkinRepository,
    private val kugouConfig: KugouConfig? = null
) : ViewModel() {

    private fun <T> Flow<T>.asState(initial: T): StateFlow<T> = stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = initial
    )

    private fun launchSave(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    val wifiQuality = settingsPreferences.wifiQuality.asState("lossless")
    val downloadQuality = settingsPreferences.downloadQuality.asState("lossless")
    val askDownloadQuality = settingsPreferences.askDownloadQuality.asState(true)
    val downloadFallbackHighestQuality = settingsPreferences.downloadFallbackHighestQuality.asState(false)
    val autoPlayOnStartup = settingsPreferences.autoPlayOnStartup.asState(false)
    val previousRestartsTrack = settingsPreferences.previousRestartsTrack.asState(true)
    val crossfadeEnabled = settingsPreferences.crossfadeEnabled.asState(false)
    val crossfadeDurationMs = settingsPreferences.crossfadeDurationMs.asState(CrossfadePolicy.DEFAULT_DURATION_MS)
    val smartCrossfadeEnabled = settingsPreferences.smartCrossfadeEnabled.asState(false)
    val loudnessNormalizationEnabled = settingsPreferences.loudnessNormalizationEnabled.asState(false)
    val exclusiveOutput = settingsPreferences.exclusiveOutput.asState(false)
    val uiScalePercent = settingsPreferences.uiScalePercent.asState(UiScale.DEFAULT_PERCENT)
    val uiAnimationsEnabled = settingsPreferences.uiAnimationsEnabled.asState(true)
    val themeSettings = settingsPreferences.themeSettings.asState(ThemeSettings())
    val appLanguage: StateFlow<AppLanguage> = settingsPreferences.appLanguage.asState(AppLanguage.SYSTEM)

    val searchAggregationEnabled = sourcePreferences.searchAggregationEnabled.asState(false)
    val searchDefaultKeywordEnabled = settingsPreferences.searchDefaultKeywordEnabled.asState(true)
    val hotSearchEnabled = settingsPreferences.hotSearchEnabled.asState(true)
    val playlistTagsEnabled = settingsPreferences.playlistTagsEnabled.asState(true)
    val searchSuggestionEnabled = settingsPreferences.searchSuggestionEnabled.asState(true)
    val homeRecentPlayEnabled = settingsPreferences.homeRecentPlayEnabled.asState(true)
    val showPlaybackQuality = settingsPreferences.showPlaybackQuality.asState(false)
    val showSongMaxQuality = settingsPreferences.showSongMaxQuality.asState(false)
    val showSongVipBadge = settingsPreferences.showSongVipBadge.asState(true)
    val alwaysShowLikedBadge = settingsPreferences.alwaysShowLikedBadge.asState(true)
    val lyricFilterConfig = settingsPreferences.lyricFilterConfig.asState(LyricFilterConfig())
    val fallbackEnabled = sourcePreferences.fallbackEnabled.asState(false)
    val communityPriority = sourcePreferences.communityPriority.asState(false)
    val pluginBeforeOfficial = sourcePreferences.pluginBeforeOfficial.asState(false)
    val unmRemoteFallbackEnabled = sourcePreferences.unmRemoteFallbackEnabled.asState(false)
    val unmServerUrl = sourcePreferences.unmServerUrl.asState("")
    val unmAutoMatch = sourcePreferences.unmAutoMatch.asState(true)

    val streamCacheEnabled = settingsPreferences.streamCacheEnabled.asState(false)
    val audioCacheMaxSize = settingsPreferences.audioCacheMaxSize.asState(500 * 1024 * 1024L)

    val downloadFolderUri = settingsPreferences.downloadFolderUri.asState(null)
    val downloadLyricsEnabled = settingsPreferences.downloadLyricsEnabled.asState(true)

    val defaultPlaylistPrivate = settingsPreferences.defaultPlaylistPrivate.asState(false)
    val showDesktopLrc = settingsPreferences.showDesktopLrc.asState(false)
    val fullPlayerCardLayout: StateFlow<List<FullPlayerCardSetting>> =
        settingsPreferences.fullPlayerCardLayout.asState(FullPlayerCardLayout.DEFAULT)
    val playerButtonLayout: StateFlow<PlayerButtonLayoutConfig> =
        settingsPreferences.playerButtonLayout.asState(PlayerButtonLayout.DEFAULT)

    val logLevel = settingsPreferences.logLevel.asState(AppLogger.LogLevel.WARN.name)
    val autoCheckUpdateEnabled = settingsPreferences.autoCheckUpdateEnabled.asState(true)
    val allowPrereleaseChannel = settingsPreferences.allowPrereleaseChannel.asState(false)
    val clipboardLinkEnabled = settingsPreferences.clipboardLinkEnabled.asState(true)
    val lanLinkEnabled = settingsPreferences.lanLinkEnabled.asState(false)
    val useRealIp = settingsPreferences.useRealIp.asState(false)
    val realIpValue = settingsPreferences.realIpValue.asState("")
    val lanLinkPlaybackMode = settingsPreferences.lanLinkPlaybackMode.asState(LanLinkPlaybackMode.SINGLE_DEVICE)
    val kugouPlatformEnabled = settingsPreferences.kugouPlatformEnabled.asState(true)
    val kugouClientMode = settingsPreferences.kugouClientMode.asState(KugouClientMode.LITE)

    fun updateWifiQuality(quality: String) = launchSave { settingsPreferences.saveWifiQuality(quality) }

    fun updateDownloadQuality(quality: String) = launchSave { settingsPreferences.saveDownloadQuality(quality) }

    fun updateAskDownloadQuality(ask: Boolean) = launchSave { settingsPreferences.saveAskDownloadQuality(ask) }

    fun updateDownloadFallbackHighestQuality(enabled: Boolean) =
        launchSave { settingsPreferences.saveDownloadFallbackHighestQuality(enabled) }

    fun updateAutoPlayOnStartup(enabled: Boolean) = launchSave { settingsPreferences.saveAutoPlayOnStartup(enabled) }

    fun updatePreviousRestartsTrack(enabled: Boolean) = launchSave { settingsPreferences.savePreviousRestartsTrack(enabled) }

    fun updateCrossfadeEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveCrossfadeEnabled(enabled) }

    fun updateCrossfadeDurationMs(durationMs: Int) = launchSave { settingsPreferences.saveCrossfadeDurationMs(durationMs) }

    fun updateSmartCrossfadeEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveSmartCrossfadeEnabled(enabled) }

    fun updateLoudnessNormalizationEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveLoudnessNormalizationEnabled(enabled) }

    fun updateExclusiveOutput(enabled: Boolean) = launchSave { settingsPreferences.saveExclusiveOutput(enabled) }

    fun updateUiScalePercent(percent: Int) = launchSave { settingsPreferences.saveUiScalePercent(percent) }

    fun updateUiAnimationsEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveUiAnimationsEnabled(enabled) }

    fun updateThemeMode(mode: ThemeMode) = launchSave { settingsPreferences.saveThemeMode(mode) }

    fun updateThemeAccent(isDark: Boolean, accentId: String) = launchSave { settingsPreferences.saveThemeAccent(isDark, accentId) }

    fun updateThemeCustomColor(isDark: Boolean, hex: String) = launchSave { settingsPreferences.saveThemeCustomColor(isDark, hex) }

    fun setAppLanguage(language: AppLanguage) = launchSave { settingsPreferences.setAppLanguage(language) }

    fun updateSearchAggregationEnabled(enabled: Boolean) = launchSave { sourcePreferences.saveSearchAggregationEnabled(enabled) }

    fun updateSearchDefaultKeywordEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveSearchDefaultKeywordEnabled(enabled) }

    fun updateHotSearchEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveHotSearchEnabled(enabled) }

    fun updatePlaylistTagsEnabled(enabled: Boolean) = launchSave { settingsPreferences.savePlaylistTagsEnabled(enabled) }

    fun updateSearchSuggestionEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveSearchSuggestionEnabled(enabled) }

    fun updateHomeRecentPlayEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveHomeRecentPlayEnabled(enabled) }

    fun updateShowPlaybackQuality(show: Boolean) = launchSave { settingsPreferences.saveShowPlaybackQuality(show) }

    fun updateShowSongMaxQuality(show: Boolean) = launchSave { settingsPreferences.saveShowSongMaxQuality(show) }

    fun updateShowSongVipBadge(show: Boolean) = launchSave { settingsPreferences.saveShowSongVipBadge(show) }

    fun updateAlwaysShowLikedBadge(enabled: Boolean) = launchSave { settingsPreferences.saveAlwaysShowLikedBadge(enabled) }

    fun updateLyricFilterEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveLyricFilterEnabled(enabled) }

    fun updateLyricFilterAmll(enabled: Boolean) = launchSave { settingsPreferences.saveLyricFilterAmll(enabled) }

    fun updateLyricFilterLocal(enabled: Boolean) = launchSave { settingsPreferences.saveLyricFilterLocal(enabled) }

    fun updateLyricFilterRules(rules: LyricFilterRules) = launchSave { settingsPreferences.saveLyricFilterRules(rules) }


    fun updateFallbackEnabled(enabled: Boolean) = launchSave { sourcePreferences.saveFallbackEnabled(enabled) }

    fun updateCommunityPriority(enabled: Boolean) = launchSave { sourcePreferences.saveCommunityPriority(enabled) }
    fun updatePluginBeforeOfficial(enabled: Boolean) = launchSave { sourcePreferences.savePluginBeforeOfficial(enabled) }

    fun updateUnmRemoteFallbackEnabled(enabled: Boolean) = launchSave { sourcePreferences.saveUnmRemoteFallbackEnabled(enabled) }

    fun updateUnmServerUrl(url: String) = launchSave { sourcePreferences.saveUnmServerUrl(url) }

    fun resetUnmServerUrl() = launchSave { sourcePreferences.resetUnmServerUrl() }

    fun updateUnmAutoMatch(enabled: Boolean) = launchSave { sourcePreferences.saveUnmAutoMatch(enabled) }

    fun updateStreamCacheEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveStreamCacheEnabled(enabled) }

    fun updateAudioCacheMaxSize(size: Long) = launchSave { settingsPreferences.saveAudioCacheMaxSize(size) }

    // null 表示恢复默认目录
    fun updateDownloadFolderUri(uri: String?) = launchSave { settingsPreferences.saveDownloadFolderUri(uri) }

    fun updateDownloadLyricsEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveDownloadLyricsEnabled(enabled) }

    fun updateDefaultPlaylistPrivate(private: Boolean) = launchSave { settingsPreferences.saveDefaultPlaylistPrivate(private) }

    fun updateShowDesktopLrc(enabled: Boolean) = launchSave { settingsPreferences.saveShowDesktopLrc(enabled) }

    fun updateFullPlayerCardLayout(layout: List<FullPlayerCardSetting>) = launchSave {
        settingsPreferences.saveFullPlayerCardLayout(layout)
    }

    fun updatePlayerButtonLayout(config: PlayerButtonLayoutConfig) = launchSave {
        settingsPreferences.savePlayerButtonLayout(config)
    }

    // 立即生效，同时持久化供下次启动读取
    fun updateAutoCheckUpdateEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveAutoCheckUpdateEnabled(enabled) }

    fun updateAllowPrereleaseChannel(enabled: Boolean) = launchSave { settingsPreferences.saveAllowPrereleaseChannel(enabled) }

    fun updateLogLevel(level: AppLogger.LogLevel) {
        AppLogger.setLevel(level)
        launchSave { settingsPreferences.saveLogLevel(level.name) }
    }

    fun updateClipboardLinkEnabled(enabled: Boolean) = launchSave { settingsPreferences.setClipboardLinkEnabled(enabled) }

    fun updateLanLinkEnabled(enabled: Boolean) = launchSave { settingsPreferences.saveLanLinkEnabled(enabled) }

    fun updateUseRealIp(enabled: Boolean) = launchSave { settingsPreferences.saveUseRealIp(enabled) }

    fun updateRealIpValue(ip: String) = launchSave { settingsPreferences.saveRealIpValue(ip) }

    fun updateLanLinkPlaybackMode(mode: LanLinkPlaybackMode) = launchSave {
        settingsPreferences.saveLanLinkPlaybackMode(mode)
    }

    fun updateKugouPlatformEnabled(enabled: Boolean) = launchSave {
        settingsPreferences.saveKugouPlatformEnabled(enabled)
    }

    fun updateKugouClientMode(mode: KugouClientMode) {
        kugouConfig?.updateMode(mode)
        launchSave { settingsPreferences.saveKugouClientMode(mode) }
    }
}
