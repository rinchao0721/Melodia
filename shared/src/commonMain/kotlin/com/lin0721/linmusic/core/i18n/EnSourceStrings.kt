package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.SourceStrings
import com.lin0721.linmusic.core.source.MusicPlatform

internal object EnSourceStrings : SourceStrings {
    override val scriptContentEmpty = "Script content is empty"
    override val sandboxClosed = "Sandbox is closed"
    override val scriptExecutionTimeout = "Script execution timed out"

    override val unnamedPlugin = "Unnamed Plugin"
    override val unknownAuthor = "Unknown"
    override val scriptParseFailed = "Failed to parse script. Please check script syntax"

    override val cannotGetPlaybackUrl = "Unable to get playback URL"
    override val fallbackNoAvailableUrl = "No playable URL found from fallback sources"
    override val cannotGetDirectUrl = "Unable to get direct playback URL"
    override val noFallbackSourceConfigured =
        "No fallback source configured. Enable community plugins or remote UNM in Settings › Audio Sources"

    override val archiveExceeds50Mb = "File exceeds 50 MB and was rejected"
    override val archiveEmptyFile = "File is empty"
    override val archiveInvalid = "Not a valid archive"
    override val archiveNoJsScripts = "No .js scripts found in the archive"
    override val archiveUnsupportedCompression = "Unsupported archive compression method"
    override val archiveScriptTooLarge = "Script file exceeds 5 MB and was rejected"
    override val archiveUncompressedTooLarge = "Uncompressed archive size is too large and was rejected"
    override val archiveEncryptedUnsupported = "Encrypted archives are not supported"
    override val archiveKind7z = "7z"
    override val archiveKindGeneric = "archive"

    override fun scriptFailureEntry(path: String, message: String) = "$path: $message"
    override fun remoteUnmSourceLabel(source: String) = "Remote UNM ($source)"
    override fun communitySourceLabel(platformName: String) = "Community ($platformName)"
    override fun directPluginUnavailable(trackName: String) =
        "Cannot play \"$trackName\": its provider plugin is disabled or returned no URL"

    override fun externalResolveFailed(trackName: String) =
        "Failed to resolve \"$trackName\": no matching source or plugin may be invalid"

    override fun archiveReadFailed(reason: String) = "Failed to read file: $reason"
    override fun archiveParseFailed(kind: String, reason: String) = "Unable to parse $kind file: $reason"
    override fun archiveTooManyEntries(maxEntries: Int) = "Too many files in archive (exceeds $maxEntries)"

    override fun platformDisplayName(platform: MusicPlatform): String =
        EnSearchStrings.platformDisplayName(platform)

    override fun platformShortName(platform: MusicPlatform): String =
        EnSearchStrings.platformShortName(platform)
}
