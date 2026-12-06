package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 主框架导航、底栏、迷你播控、侧边栏与首次启动引导文案
@Immutable
interface NavStrings {
    val tabHome: String
    val tabSearch: String
    val tabLibrary: String
    val tabLocalMusic: String
    val tabDownloads: String
    val tabCloud: String
    val tabProfile: String

    val localTabLibrary: String
    val localTabPlaylists: String
    val localTabDownloads: String
    val localTabMe: String

    val miniPreviousDesc: String
    val miniPlayPauseDesc: String
    val miniNextDesc: String
    val miniDeviceDesc: String
    val miniSubscribeRadioDesc: String

    val sidebarRecentPlay: String
    val sidebarListenData: String
    val sidebarCloud: String
    val sidebarDownloads: String
    val sidebarSettings: String

    val sidebarNotLoggedIn: String
    val sidebarTapToSwitchAccount: String
    val sidebarViewProfile: String
    val sidebarTapToLogin: String
    val sidebarExpandAccountsDesc: String
    val sidebarCollapseAccountsDesc: String

    val sidebarMessages: String
    val sidebarLoginForMessages: String
    val sidebarMessagesLoadFailed: String
    val sidebarNoMessages: String

    val onboardingWelcome: String
    val onboardingOnline: String
    val onboardingLocal: String
    val onboardingLoginNetease: String
    val onboardingLoginKugou: String
    val onboardingBack: String

    fun playingOnDevice(deviceName: String): String
}
