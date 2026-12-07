package com.lin0721.linmusic.core.download.data

import com.lin0721.linmusic.core.download.DownloadRecord
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.model.qualityRank
import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.player.data.SongPlaybackInfo
import com.lin0721.linmusic.core.player.data.SongUrlItem
import com.lin0721.linmusic.core.player.data.isTrialAudio
import com.lin0721.linmusic.core.plugin.PluginDownloadLink
import com.lin0721.linmusic.core.plugin.PluginTrackQuery
import com.lin0721.linmusic.core.source.MusicPlatform
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private const val TAG = "DownloadUrlResolver"

private val LOSSLESS_AND_ABOVE = setOf("lossless", "hires", "jyeffect", "sky", "dolby", "jymaster")
private val COMPRESSED_ENCODE_TYPES = setOf("mp3", "aac", "m4a")
private val FILE_TYPES = setOf("mp3", "flac", "m4a", "aac", "ogg", "wav")

// 插件没给音质时按最低档记录，避免之后选高音质被判为已下载
private const val UNKNOWN_PLUGIN_LEVEL = "standard"

// RFC 7230 的 token 字符；OkHttp 遇到非法请求头会直接抛异常
private val HEADER_NAME = Regex("^[!#$%&'*+.^_`|~0-9A-Za-z-]+$")
private const val MAX_HEADERS = 32
// 由宿主或 OkHttp 管理；Accept-Encoding 会关掉自动解压，存下压缩后的字节
private val RESERVED_HEADERS = setOf(
    "range", "accept-encoding", "host", "connection", "content-length", "transfer-encoding", "te", "upgrade"
)
private const val MAX_HEADER_VALUE_LENGTH = 4096

// size 为 0 表示未知，由下载器按 Content-Length 校验
data class ResolvedDownload(
    val url: String,
    val encodeType: String,
    val size: Long,
    val level: String,
    val headers: Map<String, String>,
    val fromPlugin: Boolean
)

val PLUGIN_NOT_BETTER: String
    get() = AppI18n.current.download.errorPluginNotBetter

// 插件来源不高于已有文件时不下载，下载完成后旧文件会被删除
fun ResolvedDownload.notBetterThan(existing: DownloadRecord?): Boolean =
    fromPlugin && existing != null && qualityRank(existing.quality) >= qualityRank(level)

sealed interface DownloadUrlOutcome {
    data class Ready(val download: ResolvedDownload) : DownloadUrlOutcome
    data class Rejected(val reason: String) : DownloadUrlOutcome
}

// 官方下载接口优先；拿不到完整链接且开启换源时询问插件下载源，宿主自身不做换源
class DownloadUrlResolver(
    private val official: suspend (songId: Long, level: String) -> SongDownloadUrlResponse,
    private val fallbackEnabled: suspend () -> Boolean = { false },
    private val plugins: suspend (query: PluginTrackQuery, level: String) -> PluginDownloadLink? = { _, _ -> null },
    private val platformResolver: (suspend (trackId: TrackId, level: String, kugouMeta: KugouTrackMeta?, query: PluginTrackQuery) -> SongPlaybackInfo?)? = null,
    private val isPlatformEnabled: suspend (MusicPlatform) -> Boolean = { true },
    // 部分声音/播客节目的 mainSong 在 download/url/v1 无直链，可回退到 player/url/v1
    private val playerUrlFallback: (suspend (songId: Long, level: String) -> SongUrlItem?)? = null,
    // 所选音质不可用时是否自动向下匹配实际可用的最高音质
    private val downgradeFallbackEnabled: suspend () -> Boolean = { false }
) {

    suspend fun resolve(
        songId: Long,
        level: String,
        query: PluginTrackQuery,
        preferPlayerFallback: Boolean = false
    ): DownloadUrlOutcome {
        val allowDowngrade = downgradeFallbackEnabled()
        val response = official(songId, level)
        val item = response.data
        val url = item?.url
        var officialDowngrade: ResolvedDownload? = null
        val reason = when {
            !response.isSuccess || item == null || url.isNullOrBlank() -> resolveNoUrlReason(response)
            item.isTrialAudio(query.durationMs) -> TRIAL_ONLY
            else -> {
                val encodeType = (item.type ?: item.encodeType)?.lowercase()
                val rawLevel = item.level?.lowercase()?.takeIf { qualityRank(it) >= 0 }
                // 无权限或媒体无无损时服务端会静默降级为压缩格式
                if (level in LOSSLESS_AND_ABOVE && encodeType in COMPRESSED_ENCODE_TYPES) {
                    if (allowDowngrade) {
                        val actualLevel = rawLevel ?: "exhigh"
                        officialDowngrade = ResolvedDownload(
                            url = url,
                            encodeType = encodeType ?: "mp3",
                            size = item.size,
                            level = actualLevel,
                            headers = emptyMap(),
                            fromPlugin = false
                        )
                    }
                    NEED_HIGHER_PLAN
                } else {
                    return DownloadUrlOutcome.Ready(
                        ResolvedDownload(url, encodeType ?: "mp3", item.size, rawLevel ?: level, emptyMap(), fromPlugin = false)
                    )
                }
            }
        }

        // 仅播客做单次 player/url/v1 兜底，普通歌曲无下载直链时不改用播放链接
        val playerFallback = if (officialDowngrade == null && preferPlayerFallback) {
            resolveFromPlayerFallback(
                songId = songId,
                level = level,
                expectedDurationMs = query.durationMs,
                allowCompressedDowngrade = allowDowngrade
            )
        } else {
            null
        }
        val directBest = officialDowngrade ?: playerFallback
        if (directBest != null) {
            if (fallbackEnabled() && qualityRank(directBest.level) < qualityRank(level)) {
                val pluginDownload = resolvePluginCandidate(level, query, logKey = "songId=$songId")
                if (pluginDownload != null && qualityRank(pluginDownload.level) > qualityRank(directBest.level)) {
                    return DownloadUrlOutcome.Ready(pluginDownload)
                }
            }
            return DownloadUrlOutcome.Ready(directBest)
        }

        AppLogger.w(
            TAG,
            "官方下载链接不可用 songId=$songId level=$level code=${response.code} itemCode=${item?.code} fee=${item?.fee} cannotListen=${item?.freeTrialPrivilege?.cannotListenReason} msg=${item?.message}: $reason"
        )
        return resolveFromPlugins(reason, level, query, logKey = "songId=$songId")
    }

    private fun resolveNoUrlReason(response: SongDownloadUrlResponse): String {
        if (!response.isSuccess) return NO_URL
        val item = response.data ?: return NO_URL
        return when {
            item.code == -105 -> NEED_VIP
            item.code == -110 -> NO_COPYRIGHT_OR_RESTRICTED
            (item.fee == 1 || item.fee == 4) && item.payed == 0 -> NEED_VIP
            (item.freeTrialPrivilege?.cannotListenReason ?: 0) != 0 -> NO_COPYRIGHT_OR_RESTRICTED
            else -> NO_URL
        }
    }

    private suspend fun resolveFromPlayerFallback(
        songId: Long,
        level: String,
        expectedDurationMs: Long = 0L,
        allowCompressedDowngrade: Boolean = false
    ): ResolvedDownload? {
        val resolver = playerUrlFallback ?: return null
        val playItem = try {
            resolver(songId, level)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "播放直链兜底查询失败 songId=$songId", e)
            null
        } ?: return null
        val playUrl = playItem.url?.takeIf { it.isNotBlank() && it.toHttpUrlOrNull() != null } ?: return null
        if (playItem.isTrialAudio(expectedDurationMs)) return null
        val rawLevel = playItem.level?.lowercase()?.takeIf { qualityRank(it) >= 0 }
        val encodeType = playItem.type?.lowercase()?.takeIf { it in FILE_TYPES }
            ?: inferEncodeTypeFromUrl(playUrl, rawLevel ?: level)
        if (!allowCompressedDowngrade && level in LOSSLESS_AND_ABOVE && encodeType in COMPRESSED_ENCODE_TYPES) {
            return null
        }
        val resolvedLevel = rawLevel ?: if (encodeType in COMPRESSED_ENCODE_TYPES && level in LOSSLESS_AND_ABOVE) {
            "exhigh"
        } else {
            level
        }
        return ResolvedDownload(
            url = playUrl,
            encodeType = encodeType,
            size = playItem.size,
            level = resolvedLevel,
            headers = emptyMap(),
            fromPlugin = false
        )
    }

    // 跨平台下载直链解析：网易云走官方下载接口；其余平台先查官方播放/下载链路，试听、关闭或失败时按设置走插件换源
    suspend fun resolvePlatform(
        trackId: TrackId,
        level: String,
        query: PluginTrackQuery,
        kugouMeta: KugouTrackMeta? = null
    ): DownloadUrlOutcome {
        if (trackId.platform == MusicPlatform.NETEASE) {
            val neteaseId = trackId.neteaseIdOrNull()
            if (neteaseId != null && neteaseId > 0L) {
                return resolve(neteaseId, level, query)
            }
        }

        if (!isPlatformEnabled(trackId.platform)) {
            AppLogger.i(TAG, "平台总开关已关闭，跳过官方下载解析 trackId=$trackId")
            return resolveFromPlugins(PLATFORM_DISABLED, level, query, logKey = "trackId=$trackId")
        }

        val allowDowngrade = downgradeFallbackEnabled()
        val (best, lastReason) = resolvePlatformDirectCandidate(trackId, level, kugouMeta, query)
        val requestedRank = qualityRank(level)

        if (best != null) {
            // 关闭降级时沿用原逻辑：拿到官方直链即下载，不按格式拒绝
            if (allowDowngrade && fallbackEnabled() && requestedRank > 0 && qualityRank(best.level) < requestedRank) {
                val pluginDownload = resolvePluginCandidate(level, query, logKey = "trackId=$trackId")
                if (pluginDownload != null && qualityRank(pluginDownload.level) > qualityRank(best.level)) {
                    return DownloadUrlOutcome.Ready(pluginDownload)
                }
            }
            return DownloadUrlOutcome.Ready(best)
        }
        AppLogger.w(TAG, "跨平台官方链接不可用 trackId=$trackId level=$level: $lastReason")
        return resolveFromPlugins(lastReason, level, query, logKey = "trackId=$trackId")
    }

    private suspend fun resolvePlatformDirectCandidate(
        trackId: TrackId,
        level: String,
        kugouMeta: KugouTrackMeta?,
        query: PluginTrackQuery
    ): Pair<ResolvedDownload?, String> {
        val officialInfo = try {
            platformResolver?.invoke(trackId, level, kugouMeta, query)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "跨平台官方链接查询失败 trackId=$trackId", e)
            null
        }

        val officialUrl = officialInfo?.url?.takeIf { it.isNotBlank() && it.toHttpUrlOrNull() != null }
        if (officialInfo != null && officialUrl != null && !officialInfo.isFreeTrial) {
            val resolvedLevel = officialInfo.level?.lowercase()?.takeIf { qualityRank(it) >= 0 } ?: level
            val encodeType = inferEncodeTypeFromUrl(officialUrl, resolvedLevel)
            return ResolvedDownload(
                url = officialUrl,
                encodeType = encodeType,
                size = 0L,
                level = resolvedLevel,
                headers = emptyMap(),
                fromPlugin = false
            ) to ""
        }
        val reason = if (officialInfo?.isFreeTrial == true) TRIAL_ONLY else NO_URL
        return null to reason
    }

    private suspend fun resolveFromPlugins(
        reason: String,
        level: String,
        query: PluginTrackQuery,
        logKey: String
    ): DownloadUrlOutcome {
        if (!fallbackEnabled()) return DownloadUrlOutcome.Rejected(reason)
        return resolvePluginCandidate(level, query, logKey)?.let { DownloadUrlOutcome.Ready(it) }
            ?: DownloadUrlOutcome.Rejected(reason)
    }

    private suspend fun resolvePluginCandidate(
        level: String,
        query: PluginTrackQuery,
        logKey: String
    ): ResolvedDownload? {
        val link = try {
            plugins(query, level)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "插件下载源出错 $logKey", e)
            null
        }?.takeIf { it.url.toHttpUrlOrNull() != null } ?: return null
        return ResolvedDownload(
            url = link.url,
            encodeType = fileType(link),
            size = 0,
            level = link.quality?.lowercase()?.takeIf { qualityRank(it) >= 0 } ?: UNKNOWN_PLUGIN_LEVEL,
            headers = sanitizeHeaders(link.headers),
            fromPlugin = true
        )
    }

    private fun inferEncodeTypeFromUrl(url: String, level: String): String {
        val file = url.substringBefore('?').substringBefore('#').substringAfterLast('/')
        file.substringAfterLast('.', "").lowercase().takeIf { it in FILE_TYPES }?.let { return it }
        return if (level in LOSSLESS_AND_ABOVE) "flac" else "mp3"
    }

    // 用作扩展名，只接受已知格式；插件没给时从链接后缀推断
    private fun fileType(link: PluginDownloadLink): String {
        link.type?.trim()?.lowercase()?.takeIf { it in FILE_TYPES }?.let { return it }
        val file = link.url.substringBefore('?').substringBefore('#').substringAfterLast('/')
        return file.substringAfterLast('.', "").lowercase().takeIf { it in FILE_TYPES } ?: "mp3"
    }

    // OkHttp 只接受制表符与可打印 ASCII 的取值
    private fun sanitizeHeaders(headers: Map<String, String>): Map<String, String> = headers
        .filter { (name, value) ->
            HEADER_NAME.matches(name) && name.lowercase() !in RESERVED_HEADERS && !name.startsWith("if-", ignoreCase = true) &&
                value.length <= MAX_HEADER_VALUE_LENGTH && value.all { it == '\t' || it in ' '..'~' }
        }
        .entries.take(MAX_HEADERS)
        .associate { it.key to it.value }

    private companion object {
        val NO_URL: String get() = AppI18n.current.download.errorNoUrl
        val NEED_VIP: String get() = AppI18n.current.download.errorNeedVip
        val NO_COPYRIGHT_OR_RESTRICTED: String get() = AppI18n.current.download.errorNoCopyrightOrRestricted
        val TRIAL_ONLY: String get() = AppI18n.current.download.errorTrialOnly
        val NEED_HIGHER_PLAN: String get() = AppI18n.current.download.errorNeedHigherPlan
        val PLATFORM_DISABLED: String get() = AppI18n.current.download.errorPlatformDisabled
    }
}
