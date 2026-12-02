package com.lin0721.linmusic.core.player.data

import com.lin0721.linmusic.core.auth.AuthEvents
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.contentfilter.ContentFilter
import com.lin0721.linmusic.core.dislike.DislikeCache
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.network.NetworkStateProvider
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.model.mergePrivilege
import com.lin0721.linmusic.core.librarystore.RecentStore
import com.lin0721.linmusic.core.network.AppError
import com.lin0721.linmusic.core.network.apiFlow
import com.lin0721.linmusic.core.network.mapToAppError
import com.lin0721.linmusic.core.player.LocalRecentPlaylist
import com.lin0721.linmusic.core.player.LoudnessPolicy
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.player.PlaybackPreferences
import com.lin0721.linmusic.core.player.domain.LyricLine
import com.lin0721.linmusic.core.player.domain.LyricParser
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepository
import com.lin0721.linmusic.feature.recent.domain.RecentPlaylist
import com.lin0721.linmusic.feature.recent.domain.formatClockTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val TAG = "PlaybackRepositoryImpl"
private const val MAX_FM_FILTER_RETRIES = 3

class PlaybackRepositoryImpl(
    private val apiService: PlaybackApi,
    private val settingsPreferences: SettingsPreferences,
    private val userPreferences: UserPreferences,
    private val userPlaylistRepository: UserPlaylistRepository,
    private val playbackPreferences: PlaybackPreferences,
    private val contentFilter: ContentFilter,
    private val networkStateProvider: NetworkStateProvider,
    private val json: Json,
    private val dislikeCache: DislikeCache? = null,
    private val recentStoreProvider: () -> RecentStore? = { null }
) : PlaybackRepository {

    override fun getSongPlaybackInfo(songId: Long): Flow<Result<SongPlaybackInfo>> =
        getSongPlaybackInfo(songId, qualityOverride = null, expectedDurationMs = 0L)

    override fun getSongPlaybackInfo(
        songId: Long,
        qualityOverride: String?,
        expectedDurationMs: Long
    ): Flow<Result<SongPlaybackInfo>> = apiFlow(
        request = {
            val quality = qualityOverride?.takeIf { it.isNotBlank() } ?: if (networkStateProvider.isWifiConnected()) {
                settingsPreferences.wifiQuality.first()
            } else {
                settingsPreferences.mobileQuality.first()
            }
            apiService.getSongUrl(body = SongUrlRequest(ids = "[$songId]", level = quality))
        },
        // 该歌曲可能需要开启 VIP 或版权受限：code=200 但 url 为空，也算失败
        isSuccess = { it.isSuccess && !it.data.firstOrNull()?.url.isNullOrBlank() },
        code = { it.code },
        transform = { response ->
            val item = response.data.first()
            AppLogger.d(TAG, "播放链接响度字段 songId=$songId level=${item.level} gain=${item.gain} peak=${item.peak}")
            val loudness = LoudnessPolicy.fromNetease(item.gain, item.peak)
            SongPlaybackInfo(
                url = item.url.orEmpty(),
                isFreeTrial = item.isTrialAudio(expectedDurationMs),
                level = item.level?.takeIf { it.isNotBlank() },
                loudness = loudness
            )
        }
    )

    override fun getSongUrl(songId: Long): Flow<Result<String>> =
        getSongPlaybackInfo(songId).map { result -> result.map { it.url } }

    override fun getLyrics(songId: Long): Flow<Result<List<LyricLine>>> = apiFlow(
        request = {
            apiService.getLyrics(
                LyricRequest(id = songId, tv = -1, lv = -1, rv = -1, kv = -1, ytv = -1, yrv = -1)
            )
        },
        isSuccess = { it.isSuccess },
        code = { it.code },
        transform = { response ->
            when {
                // 纯音乐返回带标识的单行；未收录返回空列表以隐藏卡片
                response.nolyric -> listOf(LyricLine(timeMs = 0, text = "纯音乐"))
                response.uncollected -> emptyList()
                else -> {
                    val yrcText = response.yrc?.lyric
                    val lrcText = response.lrc?.lyric
                    // 只识别独立的纯音乐标识，制作人员信息中的 Instrumental 不能覆盖正文。
                    val isInstrumental = isInstrumentalLyrics(yrcText) || isInstrumentalLyrics(lrcText)
                    if (isInstrumental) {
                        listOf(LyricLine(timeMs = 0, text = "纯音乐"))
                    } else {
                        val lines = if (!yrcText.isNullOrBlank()) {
                            val parsedYrc = LyricParser.parseYrc(yrcText)
                            if (parsedYrc.isNotEmpty()) parsedYrc else LyricParser.parseLrc(lrcText ?: "")
                        } else {
                            LyricParser.parseLrc(lrcText ?: "")
                        }
                        if (lines.isEmpty()) {
                            emptyList()
                        } else {
                            // 解析翻译歌词列表（优先使用 ytlrc，其次使用 tlyric）
                            val translationLines = LyricParser.parseLrc(response.ytlrc?.lyric ?: response.tlyric?.lyric ?: "")
                            // 解析罗马音歌词列表
                            val romaLines = LyricParser.parseLrc(response.romalrc?.lyric ?: "")
                            lines.map { line ->
                                // 寻找在 150ms 内与原词时间戳最接近的翻译行
                                val matchedTranslation = translationLines
                                    .filter { kotlin.math.abs(it.timeMs - line.timeMs) < 150 }
                                    .minByOrNull { kotlin.math.abs(it.timeMs - line.timeMs) }
                                    ?.text
                                // 寻找在 150ms 内与原词时间戳最接近的罗马音行
                                val matchedRoma = romaLines
                                    .filter { kotlin.math.abs(it.timeMs - line.timeMs) < 150 }
                                    .minByOrNull { kotlin.math.abs(it.timeMs - line.timeMs) }
                                    ?.text
                                line.copy(translation = matchedTranslation, roma = matchedRoma)
                            }
                        }
                    }
                }
            }
        }
    )

    override fun getRawLyrics(songId: Long): Flow<Result<String>> = apiFlow(
        request = {
            apiService.getLyrics(
                LyricRequest(id = songId, tv = -1, lv = -1, rv = -1, kv = -1, ytv = -1, yrv = -1)
            )
        },
        isSuccess = { it.isSuccess },
        code = { it.code },
        transform = { response ->
            when {
                response.nolyric -> "纯音乐"
                response.uncollected -> ""
                else -> {
                    val yrc = response.yrc?.lyric?.trim()?.takeIf { it.isNotEmpty() }
                    val lrc = response.lrc?.lyric?.trim()?.takeIf { it.isNotEmpty() }
                    val isInstrumental = isInstrumentalLyrics(yrc) || isInstrumentalLyrics(lrc)
                    if (isInstrumental) {
                        "纯音乐"
                    } else {
                        yrc ?: lrc ?: ""
                    }
                }
            }
        }
    )

    override fun getSongDetail(songId: Long): Flow<Result<Track>> = apiFlow(
        request = { apiService.getSongDetail(SongDetailRequest(c = """[{"id":$songId}]""")) },
        isSuccess = { it.isSuccess && it.songs.isNotEmpty() },
        code = { it.code },
        transform = { it.songs[0].mergePrivilege(it.privileges) }
    )

    override fun getSimilarSongs(songId: Long): Flow<Result<List<Track>>> = apiFlow(
        request = { apiService.getSimiSongs(SimiSongRequest(songid = songId.toString())) },
        isSuccess = { it.isSuccess },
        code = { it.code },
        transform = { contentFilter.filterBlockedArtists(it.songs) { song -> song.ar.map { a -> a.id } } }
    )

    private val likedPlaylistMutex = kotlinx.coroutines.sync.Mutex()
    private var cachedLikedUid: Long? = null
    private var cachedLikedPlaylistId: Long? = null

    // 获取当前登录用户的红心歌单 ID（按 uid 缓存）
    override suspend fun getLikedPlaylistId(): Result<Long> {
        val uid = userPreferences.userProfile.first()?.uid
            ?: return Result.failure(AppError.BizError(-1, null))
        likedPlaylistMutex.lock()
        try {
            if (cachedLikedUid == uid && cachedLikedPlaylistId != null) {
                return Result.success(cachedLikedPlaylistId!!)
            }
        } finally {
            likedPlaylistMutex.unlock()
        }
        val playlistsResult = userPlaylistRepository.getUserPlaylists(uid).first()
        val playlists = playlistsResult.getOrElse { return Result.failure(it) }
        val likedId = playlists.firstOrNull { it.isLikedPlaylist && it.userId == uid }?.id
            ?: run {
                AppLogger.w(TAG, "心动模式未找到红心歌单 uid=$uid playlists=${playlists.size}")
                return Result.failure(AppError.BizError(-1, null))
            }
        likedPlaylistMutex.lock()
        try {
            cachedLikedUid = uid
            cachedLikedPlaylistId = likedId
        } finally {
            likedPlaylistMutex.unlock()
        }
        return Result.success(likedId)
    }

    // 未指定歌单上下文时（如首页心动模式入口），取用户的红心歌单；歌单顺序可被用户调整，不能取首位
    override fun getIntelligenceSongs(songId: Long, playlistId: Long): Flow<Result<List<Track>>> = apiFlow(
        request = {
            val finalPlaylistId = if (playlistId != 0L) {
                playlistId
            } else {
                getLikedPlaylistId().getOrThrow()
            }
            apiService.getIntelligenceSongs(
                IntelligenceSongsRequest(
                    songId = songId.toString(),
                    playlistId = finalPlaylistId.toString(),
                    startMusicId = songId.toString(),
                    count = 20
                )
            )
        },
        isSuccess = { response -> response.isSuccess && response.data.any { it.songInfo != null } },
        code = { it.code },
        transform = { response ->
            val blockedFiltered = contentFilter.filterBlockedArtists(response.data.mapNotNull { it.songInfo }) { it.ar.map { a -> a.id } }
            dislikeCache?.filterDisliked(
                blockedFiltered,
                songId = { it.id },
                artistIds = { it.ar.map { a -> a.id } }
            ) ?: blockedFiltered
        }
    )

    override fun getPersonalFmSongs(mode: PersonalFmMode): Flow<Result<List<Track>>> = flow {
        val request = PersonalFmRequest(mode = mode.mode, subMode = mode.subMode)
        var attempt = 0
        while (true) {
            try {
                val response = apiService.getPersonalFmSongs(request)
                if (!response.isSuccess) {
                    if (response.code == 301) {
                        AuthEvents.notifyUnauthorized()
                        emit(Result.failure(AppError.Unauthorized))
                    } else {
                        emit(Result.failure(AppError.BizError(response.code, null)))
                    }
                    return@flow
                }
                val raw = response.data
                val blockedFiltered = contentFilter.filterBlockedArtists(raw) { song -> song.ar.map { it.id } }
                val filtered = dislikeCache?.filterDisliked(
                    blockedFiltered,
                    songId = { it.id },
                    artistIds = { song -> song.ar.map { it.id } }
                ) ?: blockedFiltered
                // 若接口有返回但全被过滤，最多重试有限次拉取下一批，避免死循环
                if (filtered.isNotEmpty() || raw.isEmpty() || attempt >= MAX_FM_FILTER_RETRIES) {
                    emit(Result.success(filtered))
                    return@flow
                }
                attempt++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.e(TAG, "getPersonalFmSongs 请求异常", e)
                emit(Result.failure(mapToAppError(e)))
                return@flow
            }
        }
    }

    override fun trashFmSong(songId: Long, playedSeconds: Long): Flow<Result<Unit>> = apiFlow(
        request = {
            apiService.trashFmSong(
                FmTrashRequest(songId = songId, time = playedSeconds.coerceAtLeast(0L))
            )
        },
        isSuccess = { it.isSuccess },
        code = { it.code },
        transform = {}
    )

    private val _playlistRecorded = MutableSharedFlow<Long>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val playlistRecorded: SharedFlow<Long> = _playlistRecorded.asSharedFlow()

    // 上一次已记录的歌单，同一歌单连续切歌不重复记录
    private var lastRecordedPlaylistId: Long = 0L

    // 歌单来源用歌单 id 作容器，专辑与无来源仍用 songId
    private fun containerIdOf(songId: Long, source: PlaySource?): Long =
        source?.takeIf { it.kind == PlaySource.Kind.PLAYLIST }?.id ?: songId

    // 服务端不记录本客户端的歌单播放，改在本地记录，记录完成后通知首页刷新
    private suspend fun recordPlaylistPlay(source: PlaySource) {
        if (source.platform != MusicPlatform.NETEASE) return
        runCatching {
            val now = System.currentTimeMillis()
            val accountKey = userPreferences.activeAccountOf(MusicPlatform.NETEASE)
                .first()?.accountId?.canonical
            playbackPreferences.recordRecentPlaylist(
                LocalRecentPlaylist(
                    id = source.id,
                    name = source.name,
                    coverUrl = source.coverUrl,
                    playTime = now,
                    platform = MusicPlatform.NETEASE,
                    rawId = source.effectiveRawId,
                    accountKey = accountKey,
                    kind = source.kind
                )
            )
            recentStoreProvider()?.prependLocalPlaylist(
                platform = MusicPlatform.NETEASE,
                accountKey = accountKey,
                playlist = RecentPlaylist(
                    id = source.id,
                    name = source.name,
                    coverUrl = source.coverUrl,
                    creatorName = "",
                    playTime = now,
                    playedAtText = formatClockTime(now)
                )
            )
        }.onSuccess { _playlistRecorded.tryEmit(source.id) }
            .onFailure { AppLogger.w(TAG, "记录本地最近播放歌单失败 playlistId=${source.id}", it) }
    }

    // 歌曲开始播放时立即上报，进「最近播放」
    override fun reportStartPlay(songId: Long, source: PlaySource?): Flow<Result<Unit>> = flow {
        val containerId = containerIdOf(songId, source)
        val startplayLogs = json.encodeToString(
            listOf(StartPlayLogEntry(json = StartPlayLogJson(id = songId, content = "id=$containerId")))
        )
        if (source?.kind == PlaySource.Kind.PLAYLIST && source.id != lastRecordedPlaylistId) {
            lastRecordedPlaylistId = source.id
            recordPlaylistPlay(source)
        }
        val startRes = apiService.reportWeblog(WeblogRequest(logs = startplayLogs))
        AppLogger.i(TAG, "打卡上报 startplay 返回: songId=$songId container=$containerId code=${startRes.code} data=${startRes.data}")

        if (startRes.isSuccess) {
            recentStoreProvider()?.markPlatformDirty(MusicPlatform.NETEASE)
            emit(Result.success(Unit))
        } else {
            emit(Result.failure(AppError.BizError(startRes.code, startRes.data)))
        }
    }.catch { e ->
        AppLogger.e(TAG, "打卡上报 startplay 请求异常", e)
        emit(Result.failure(mapToAppError(e)))
    }

    // 离开歌曲（切歌/退出播放器）时上报实际播放时长，涨「听歌排行」计数
    override fun reportPlayEnd(songId: Long, playedSeconds: Long, source: PlaySource?): Flow<Result<Unit>> = flow {
        val containerId = containerIdOf(songId, source)
        val playLogs = json.encodeToString(
            listOf(
                PlayLogEntry(
                    json = PlayLogJson(
                        id = songId,
                        sourceId = containerId,
                        time = playedSeconds,
                        content = "id=$containerId"
                    )
                )
            )
        )
        val playRes = apiService.reportWeblog(WeblogRequest(logs = playLogs))
        AppLogger.i(TAG, "打卡上报 play 返回: songId=$songId time=$playedSeconds code=${playRes.code} data=${playRes.data}")

        if (playRes.isSuccess) {
            emit(Result.success(Unit))
        } else {
            emit(Result.failure(AppError.BizError(playRes.code, playRes.data)))
        }
    }.catch { e ->
        AppLogger.e(TAG, "打卡上报 play 请求异常", e)
        emit(Result.failure(mapToAppError(e)))
    }
}

internal fun isInstrumentalLyrics(text: String?): Boolean {
    if (text.isNullOrBlank()) return false
    val lines = LyricParser.parseYrc(text).ifEmpty { LyricParser.parseLrc(text) }
        .map { it.text.trim() }.filter { it.isNotEmpty() }
    return lines.isNotEmpty() && lines.all {
        it.equals("Instrumental", ignoreCase = true) ||
            it == "纯音乐" || it == "纯音乐，请欣赏" || it == "纯音乐,请欣赏"
    }
}
