package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 通用按钮、状态、空态与跨页面提示文案
@Immutable
interface CommonStrings {
    val appName: String
    val confirm: String
    val cancel: String
    val back: String
    val close: String
    val retry: String
    val delete: String
    val save: String
    val resetToDefault: String
    val gotIt: String
    val expand: String
    val collapse: String
    val download: String
    val downloading: String
    val open: String
    val search: String
    val loading: String
    val unknownTitle: String
    val unknownArtist: String
    val unknownSong: String
    val unknownAlbum: String
    val unknownPlaylist: String
    val noData: String

    val cannotOpenBrowser: String
    val unsupportedOrExpiredLink: String
    val songUnavailable: String
    val linkSourceLabel: String
    val linkFallbackKugouTrack: String
    val linkFallbackQqTrack: String
    val linkFallbackNeteaseTrack: String
    val overlayPermissionRequiredForDesktopLyric: String

    val clipboardResolvingSubtitle: String
    val clipboardTapToPlay: String
    val clipboardTapToOpen: String
    val clipboardPlayNext: String
    val clipboardPlayNow: String
    val linkTypeSong: String
    val linkTypeAlbum: String
    val linkTypePlaylist: String
    val linkTypeArtist: String

    val ffmpegDialogTitle: String
    val ffmpegConnecting: String

    val accountExpiredRelogin: String
    val kugouExpiredRelogin: String
    val switchedToNeteaseGuest: String
    val enteredLocalMode: String
    val switchAccountMessage: String
    val switchAction: String
    val addAccount: String
    val neteaseGuest: String
    val localAccount: String
    val localMode: String
    val localMusicSubtitle: String
    val logoutShort: String
    val currentAccountDesc: String
    val onboardingLoginFailed: String

    val platformNetease: String
    val platformKugou: String
    val platformNeteaseFull: String
    val platformKugouFull: String

    val skinCannotOpenFile: String
    val skinNoReadPermission: String
    val skinInstallFailed: String
    val skinCannotWriteFile: String
    val skinNoWritePermission: String
    val skinExported: String
    val skinExportFailed: String
    val skinDefaultExportName: String

    val fontFallbackSystemUnavailable: String
    val fontFallbackMissingOrDeleted: String
    val fontFallbackLoadFailed: String

    fun linkSongCount(count: Int): String
    fun linkArtistSongCount(count: Int): String
    fun linkArtistAlbumCount(count: Int): String
    fun fontFallbackToast(roleLabel: String, fontName: String, reason: String): String
    fun clipboardLoadingTitle(typeLabel: String): String
    fun ffmpegDialogMessage(codecLabel: String, sizeText: String?): String
    fun ffmpegDownloadingProgress(percent: Int, downloaded: String, total: String): String
    fun accountExpiredSwitched(nickname: String): String
    fun kugouExpiredSwitched(name: String): String
    fun kugouLoggedInToast(name: String): String
    fun platformUserFallback(platformLabel: String, uid: String): String
    fun switchedToAccount(name: String): String
    fun switchAccountTitle(targetName: String): String
    fun loginPlatform(platformName: String): String
    fun onboardingAccountLimitReached(maxAccounts: Int): String
    fun batchDownloadResult(enqueuedCount: Int, skippedCount: Int, queuedCount: Int, isPodcast: Boolean): String
}
