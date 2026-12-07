package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.SourceStrings
import com.lin0721.linmusic.core.source.MusicPlatform

internal object ZhCnSourceStrings : SourceStrings {
    override val scriptContentEmpty = "脚本内容为空"
    override val sandboxClosed = "沙盒已关闭"
    override val scriptExecutionTimeout = "脚本执行超时"

    override val unnamedPlugin = "未命名插件"
    override val unknownAuthor = "未知"
    override val scriptParseFailed = "脚本解析失败，请检查脚本语法"

    override val cannotGetPlaybackUrl = "无法获取播放链接"
    override val fallbackNoAvailableUrl = "换源未能获取到可用播放链接"
    override val cannotGetDirectUrl = "无法获取播放直链"
    override val noFallbackSourceConfigured = "未配置可用的换源，请到 设置 › 音源与换源 中启用社区源插件或远程 UNM 服务"

    override val archiveExceeds50Mb = "文件超过 50 MB，已拒绝读取"
    override val archiveEmptyFile = "文件为空"
    override val archiveInvalid = "不是有效的压缩包"
    override val archiveNoJsScripts = "压缩包内没有找到 .js 脚本"
    override val archiveUnsupportedCompression = "不支持该压缩包的压缩方式"
    override val archiveScriptTooLarge = "脚本文件超过 5 MB，已拒绝读取"
    override val archiveUncompressedTooLarge = "压缩包解压后体积过大，已拒绝读取"
    override val archiveEncryptedUnsupported = "暂不支持加密压缩包"
    override val archiveKind7z = "7z"
    override val archiveKindGeneric = "压缩包"

    override fun scriptFailureEntry(path: String, message: String) = "$path：$message"
    override fun remoteUnmSourceLabel(source: String) = "远程UNM ($source)"
    override fun communitySourceLabel(platformName: String) = "社区源 ($platformName)"
    override fun directPluginUnavailable(trackName: String) =
        "《${trackName}》无法播放，提供它的插件已停用或没有返回地址"

    override fun externalResolveFailed(trackName: String) =
        "《${trackName}》换源失败，可能暂无该音源或插件已失效"

    override fun archiveReadFailed(reason: String) = "读取文件失败：$reason"
    override fun archiveParseFailed(kind: String, reason: String) = "无法解析该 $kind 文件：$reason"
    override fun archiveTooManyEntries(maxEntries: Int) = "压缩包内文件过多（超过 $maxEntries 个）"

    override fun platformDisplayName(platform: MusicPlatform): String =
        ZhCnSearchStrings.platformDisplayName(platform)

    override fun platformShortName(platform: MusicPlatform): String =
        ZhCnSearchStrings.platformShortName(platform)
}
