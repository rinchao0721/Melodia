package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable
import com.lin0721.linmusic.core.source.MusicPlatform

// 音源路由、社区插件脚本运行与压缩包解析文案
@Immutable
interface SourceStrings {
    val scriptContentEmpty: String
    val sandboxClosed: String
    val scriptExecutionTimeout: String

    val unnamedPlugin: String
    val unknownAuthor: String
    val scriptParseFailed: String

    val cannotGetPlaybackUrl: String
    val fallbackNoAvailableUrl: String
    val cannotGetDirectUrl: String
    val noFallbackSourceConfigured: String

    val archiveExceeds50Mb: String
    val archiveEmptyFile: String
    val archiveInvalid: String
    val archiveNoJsScripts: String
    val archiveUnsupportedCompression: String
    val archiveScriptTooLarge: String
    val archiveUncompressedTooLarge: String
    val archiveEncryptedUnsupported: String
    val archiveKind7z: String
    val archiveKindGeneric: String

    fun scriptFailureEntry(path: String, message: String): String
    fun remoteUnmSourceLabel(source: String): String
    fun communitySourceLabel(platformName: String): String
    fun directPluginUnavailable(trackName: String): String
    fun externalResolveFailed(trackName: String): String
    fun archiveReadFailed(reason: String): String
    fun archiveParseFailed(kind: String, reason: String): String
    fun archiveTooManyEntries(maxEntries: Int): String
    fun platformDisplayName(platform: MusicPlatform): String
    fun platformShortName(platform: MusicPlatform): String
}
