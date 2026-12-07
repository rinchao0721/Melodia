package com.lin0721.linmusic.core.source

import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.model.PlaybackSourceKind
import com.lin0721.linmusic.core.network.AppError
import com.lin0721.linmusic.core.network.NetworkStateProvider
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.player.data.SongPlaybackInfo
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "AudioSourceRouter"

// 插件优先时每首歌起播都要等这一步，LX 按脚本和平台轮询，本身没有总上限
private const val PLUGIN_FIRST_BUDGET_MS = 10_000L

// PlaybackRepository 装饰器，在官方接口失败或仅为试听片段时自动通过 UNM 服务换源
class AudioSourceRouter(
    private val delegate: PlaybackRepository,
    private val unmApiClient: UnmApiClient,
    private val sourcePreferences: SourcePreferences,
    private val settingsPreferences: SettingsPreferences,
    private val networkStateProvider: NetworkStateProvider,
    private val providers: List<AudioSourceProvider> = emptyList()
) : PlaybackRepository {

    override fun getSongPlaybackInfo(songId: Long): Flow<Result<SongPlaybackInfo>> =
        getSongPlaybackInfo(songId, qualityOverride = null, expectedDurationMs = 0L)

    override fun getSongPlaybackInfo(
        songId: Long,
        qualityOverride: String?,
        expectedDurationMs: Long
    ): Flow<Result<SongPlaybackInfo>> = flow {
        val fallbackEnabled = sourcePreferences.fallbackEnabled.first()

        // 插件优先：命中后不再请求官方接口，所以没有音质档位和网易增益
        val pluginFirst = fallbackEnabled && sourcePreferences.pluginBeforeOfficial.first()
        if (pluginFirst) {
            val preferred = withTimeoutOrNull(PLUGIN_FIRST_BUDGET_MS) { resolveCommunity(songId) }
            if (preferred != null) {
                AppLogger.i(TAG, "插件优先命中: songId=$songId 来源=${preferred.second}")
                emit(Result.success(SongPlaybackInfo(url = preferred.first, source = PlaybackSourceKind.COMMUNITY, sourceName = preferred.third)))
                return@flow
            }
        }

        // 1. 先尝试官方接口获取直链
        val officialInfoResult = delegate.getSongPlaybackInfo(songId, qualityOverride, expectedDurationMs).first()
        val officialInfo = officialInfoResult.getOrNull()?.copy(source = PlaybackSourceKind.OFFICIAL)

        // 官方返回完整音频且非试听时，直接使用官方链接
        if (officialInfo != null && !officialInfo.isFreeTrial && officialInfo.url.isNotBlank()) {
            emit(Result.success(officialInfo))
            return@flow
        }

        // 官方失败或仅为试听，检查是否启用换源
        if (!fallbackEnabled) {
            if (officialInfo != null && officialInfo.url.isNotBlank()) {
                AppLogger.d(TAG, "换源未启用，返回官方试听链接 songId=$songId")
                emit(Result.success(officialInfo))
            } else {
                AppLogger.d(TAG, "换源未启用，返回官方失败结果 songId=$songId")
                emit(Result.failure(officialInfoResult.exceptionOrNull() ?: AppError.BizError(-1, com.lin0721.linmusic.core.i18n.AppI18n.current.source.cannotGetPlaybackUrl)))
            }
            return@flow
        }

        // 2. 需换源且总开关开启
        AppLogger.i(TAG, "开始换源流程: songId=$songId (官方为试听: ${officialInfo?.isFreeTrial})")

        val communityPriority = sourcePreferences.communityPriority.first()
        var matchedUrl: String? = null
        var matchedSource: String? = null
        var matchedName: String? = null

        // 辅助函数：解析社区扩展源插件，插件优先时已经问过，不再重复等待
        suspend fun tryResolveCommunity(): Triple<String, String, String>? = if (pluginFirst) null else resolveCommunity(songId)

        // 辅助函数：解析远程 UNM 兜底服务
        suspend fun tryResolveRemoteUnm(): Triple<String, String, String>? {
            val remoteFallbackEnabled = sourcePreferences.unmRemoteFallbackEnabled.first()
            val serverUrl = sourcePreferences.unmServerUrl.first().trim()
            if (!remoteFallbackEnabled || serverUrl.isBlank()) return null
            AppLogger.d(TAG, "尝试远程 UNM 服务: $serverUrl songId=$songId")
            val remoteResult = unmApiClient.matchSong(serverUrl, songId, null)
            if (remoteResult != null && remoteResult.url.isNotBlank() && !isTrialPlayUrl(remoteResult.url)) {
                AppLogger.i(TAG, "远程 UNM 服务解析成功: songId=$songId 来源=${remoteResult.source}")
                return Triple(remoteResult.url, com.lin0721.linmusic.core.i18n.AppI18n.current.source.remoteUnmSourceLabel(remoteResult.source ?: "auto"), "UNM")
            }
            return null
        }

        if (communityPriority) {
            // 社区源优先：先尝试社区扩展插件，未命中再走远程 UNM
            val communityRes = tryResolveCommunity()
            if (communityRes != null) {
                matchedUrl = communityRes.first
                matchedSource = communityRes.second
                matchedName = communityRes.third
            } else {
                val unmRes = tryResolveRemoteUnm()
                if (unmRes != null) {
                    matchedUrl = unmRes.first
                    matchedSource = unmRes.second
                    matchedName = unmRes.third
                }
            }
        } else {
            // 远程 UNM 优先：先尝试远程 UNM，未命中再走社区扩展插件
            val unmRes = tryResolveRemoteUnm()
            if (unmRes != null) {
                matchedUrl = unmRes.first
                matchedSource = unmRes.second
                    matchedName = unmRes.third
            } else {
                val communityRes = tryResolveCommunity()
                if (communityRes != null) {
                    matchedUrl = communityRes.first
                    matchedSource = communityRes.second
                matchedName = communityRes.third
                }
            }
        }

        // 3. 结果判定
        if (matchedUrl != null && matchedUrl.isNotBlank()) {
            AppLogger.i(TAG, "换源成功: songId=$songId 最终来源=$matchedSource")
            emit(Result.success(SongPlaybackInfo(url = matchedUrl, isFreeTrial = false, source = PlaybackSourceKind.COMMUNITY, sourceName = matchedName)))
        } else {
            AppLogger.w(TAG, "所有换源均未命中: songId=$songId")
            if (officialInfo != null && officialInfo.url.isNotBlank()) {
                AppLogger.i(TAG, "兜底返回官方试听链接: songId=$songId")
                emit(Result.success(officialInfo.copy(trialFallback = officialInfo.isFreeTrial)))
            } else {
                emit(Result.failure(officialInfoResult.exceptionOrNull() ?: AppError.BizError(-1, com.lin0721.linmusic.core.i18n.AppI18n.current.source.fallbackNoAvailableUrl)))
            }
        }
    }.catch { e ->
        AppLogger.e(TAG, "换源流程异常 songId=$songId", e)
        emit(Result.failure(e))
    }

    // 返回 直链、日志来源描述、音源名
    private suspend fun resolveCommunity(songId: Long): Triple<String, String, String>? {
        if (providers.isEmpty()) return null
        val track = delegate.getSongDetail(songId).first().getOrNull() ?: return null
        val quality = if (networkStateProvider.isWifiConnected()) {
            settingsPreferences.wifiQuality.first()
        } else {
            settingsPreferences.mobileQuality.first()
        }
        for (p in providers) {
            try {
                val r = p.resolveUrl(
                    songId = songId.toString(),
                    songName = track.name,
                    artists = track.ar.joinToString("/") { it.name },
                    albumName = track.al.name,
                    durationMs = track.dt,
                    quality = quality
                )
                if (r != null && r.url.isNotBlank() && !r.isTrial && !isTrialPlayUrl(r.url)) {
                    val platformName = com.lin0721.linmusic.core.i18n.AppI18n.current.source.platformDisplayName(p.platform)
            return Triple(r.url, com.lin0721.linmusic.core.i18n.AppI18n.current.source.communitySourceLabel(platformName), r.sourceName ?: platformName)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "${p.platform.displayName} 解析失败: ${e.message}")
            }
        }
        return null
    }

    override fun getSongUrl(songId: Long): Flow<Result<String>> =
        getSongPlaybackInfo(songId).map { result -> result.map { it.url } }

    // 委托其余方法
    override fun getLyrics(songId: Long) = delegate.getLyrics(songId)
    override fun getRawLyrics(songId: Long) = delegate.getRawLyrics(songId)
    override fun getSongDetail(songId: Long) = delegate.getSongDetail(songId)
    override fun getSimilarSongs(songId: Long) = delegate.getSimilarSongs(songId)
    override fun getIntelligenceSongs(songId: Long, playlistId: Long) = delegate.getIntelligenceSongs(songId, playlistId)
    override fun getPersonalFmSongs(mode: PersonalFmMode) = delegate.getPersonalFmSongs(mode)
    override fun trashFmSong(songId: Long, playedSeconds: Long) = delegate.trashFmSong(songId, playedSeconds)
    override fun reportStartPlay(songId: Long, source: PlaySource?) = delegate.reportStartPlay(songId, source)
    override fun reportPlayEnd(songId: Long, playedSeconds: Long, source: PlaySource?) = delegate.reportPlayEnd(songId, playedSeconds, source)
    override val playlistRecorded: SharedFlow<Long> get() = delegate.playlistRecorded
}
