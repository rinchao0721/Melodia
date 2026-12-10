package com.lin0721.linmusic.desktop.di

import androidx.lifecycle.ViewModel
import com.lin0721.linmusic.core.onboarding.OnboardingCoverSource
import com.lin0721.linmusic.desktop.app.DesktopPaths
import com.lin0721.linmusic.desktop.data.download.DesktopDownloadPreferences
import com.lin0721.linmusic.desktop.ui.shell.DesktopAppDependencies
import com.lin0721.linmusic.desktop.ui.shell.PageViewModelFactory
import com.lin0721.linmusic.desktop.ui.shell.SongActionSources
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import org.koin.core.Koin
import java.io.File
import kotlin.reflect.KClass

// 界面层只从这里拿依赖；页面专属 ViewModel 也经由这里的工厂按需创建
fun Koin.desktopAppDependencies(): DesktopAppDependencies {
    val koin = this
    return DesktopAppDependencies(
        homeViewModel = get(),
        musicViewModelLazy = lazy { get() },
        kugouMusicViewModelLazy = lazy { get() },
        kugouFollowNewViewModelLazy = lazy { get() },
        podcastViewModelLazy = lazy { get() },
        newWorksViewModelLazy = lazy { get() },
        libraryViewModel = get(),
        loginViewModelLazy = lazy { get() },
        kugouLoginViewModelLazy = lazy { get() },
        kugouConfig = get(),
        playerViewModel = get(),
        searchViewModelLazy = lazy { get() },
        commonSettingsViewModelLazy = lazy { get() },
        desktopSettingsViewModelLazy = lazy { get() },
        lxPluginSettingsViewModelLazy = lazy { get() },
        plugins = get(),
        pluginPages = get(),
        pluginCommands = get(),
        playerCards = get(),
        playbackController = get(),
        lyricsResolverLazy = lazy { get() },
        downloaderLazy = lazy { get() },
        downloadScannerLazy = lazy { get() },
        downloadedQualitiesLazy = lazy {
            get<DesktopDownloadPreferences>().downloadedQualities
                .stateIn(CoroutineScope(SupervisorJob() + Dispatchers.Default), SharingStarted.Eagerly, emptyMap())
        },
        desktopPreferences = get(),
        settingsPreferences = get(),
        sessionMonitor = get(),
        browserLocatorLazy = lazy { get() },
        updateCheckerLazy = lazy { get() },
        songActions = SongActionSources(likes = get(), collect = get()),
        localMusicLazy = lazy { get() },
        cloudMusicLazy = lazy { get() },
        recognitionLazy = lazy { get() },
        songQuality = get(),
        playbackRepository = get(),
        songLinkRequestsLazy = lazy { get() },
        linkPreviewResolverLazy = lazy { get() },
        listenTogetherLazy = lazy { get() },
        privateUnreadMonitorLazy = lazy { get() },
        coverColorMemory = get(),
        userPreferences = get(),
        accountSwitcher = get(),
        onboardingCoversLazy = lazy {
            OnboardingCoverSource.fromRepository(get(), File(DesktopPaths.localCacheDir, "onboarding_covers.json"))
        },
        lanLink = get(),
        remoteCoordinator = get(),
        dlnaCastManagerLazy = lazy { get() },
        pageViewModels = object : PageViewModelFactory {
            override fun <T : ViewModel> create(modelClass: KClass<T>): T = koin.get(modelClass)
        }
    )
}
