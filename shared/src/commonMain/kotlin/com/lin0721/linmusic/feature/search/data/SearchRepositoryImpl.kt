package com.lin0721.linmusic.feature.search.data

import com.lin0721.linmusic.core.cache.OfflineFallback
import com.lin0721.linmusic.core.contentfilter.ContentFilter
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.model.PlaylistDetail
import com.lin0721.linmusic.core.network.AppError
import com.lin0721.linmusic.core.network.apiFlow
import com.lin0721.linmusic.core.network.mapToAppError
import com.lin0721.linmusic.feature.search.data.dto.CloudSearchRequest
import com.lin0721.linmusic.feature.podcast.domain.toPodcastPrograms
import com.lin0721.linmusic.feature.podcast.domain.toPodcastRadios
import com.lin0721.linmusic.feature.search.data.dto.HighQualityPlaylistRequest
import com.lin0721.linmusic.feature.search.data.dto.LyricSearchRequest
import com.lin0721.linmusic.feature.search.data.dto.SearchSuggestHighlightDto
import com.lin0721.linmusic.feature.search.data.dto.SearchSuggestMobileRequest
import com.lin0721.linmusic.feature.search.data.dto.SearchSuggestRequest
import com.lin0721.linmusic.feature.search.data.dto.VoiceSearchRequest
import com.lin0721.linmusic.feature.search.domain.HotSearch
import com.lin0721.linmusic.feature.search.domain.PlaylistCategoryPage
import com.lin0721.linmusic.feature.search.domain.PlaylistTag
import com.lin0721.linmusic.feature.search.domain.SearchPageResult
import com.lin0721.linmusic.feature.search.domain.SearchResultItem
import com.lin0721.linmusic.feature.search.domain.SearchSuggestion
import com.lin0721.linmusic.feature.search.domain.SearchType
import com.lin0721.linmusic.feature.search.domain.SuggestionHighlightSpan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json

private const val TAG = "SearchRepositoryImpl"
private const val MAX_ARTIST_SUGGESTIONS = 2
private const val MAX_ALBUM_SUGGESTIONS = 2
private val DefaultSearchJson = Json { ignoreUnknownKeys = true; isLenient = true }

class SearchRepositoryImpl(
    private val apiService: SearchApi,
    private val contentFilter: ContentFilter,
    private val offline: OfflineFallback,
    private val json: Json = DefaultSearchJson
) : SearchRepository {

    override fun getDefaultSearchKeyword(): Flow<Result<String>> =
        offline.cached("search_default_keyword") {
            apiFlow(
                request = { apiService.getSearchDefaultKeyword() },
                isSuccess = { it.isSuccess && it.data != null },
                code = { it.code },
                transform = { it.data!!.showKeyword }
            )
        }

    override fun search(keyword: String, type: SearchType, offset: Int, limit: Int): Flow<Result<SearchPageResult>> =
        when (type) {
            SearchType.PROGRAM -> searchPrograms(keyword, offset, limit)
            SearchType.LYRIC -> searchLyrics(keyword, offset, limit)
            else -> cloudSearch(keyword, type, offset, limit)
        }

    // 歌词搜索：独立接口，resources 为 null 视为空列表
    private fun searchLyrics(keyword: String, offset: Int, limit: Int): Flow<Result<SearchPageResult>> = apiFlow(
        request = { apiService.searchLyrics(LyricSearchRequest(keyword = keyword, limit = limit, offset = offset)) },
        isSuccess = { it.isSuccess && it.data != null },
        code = { it.code },
        transform = { response ->
            val data = response.data!!
            val resources = data.resources.orEmpty()
            val valid = resources.filter { it.song != null && it.song.id > 0L }
            val filtered = contentFilter.filterBlockedArtists(valid) { it.song!!.ar.map { a -> a.id } }
            val hasMore = if (filtered.isEmpty() || resources.isEmpty()) false else data.more
            SearchPageResult(
                items = filtered.map { res ->
                    SearchResultItem.LyricItem(
                        track = res.song!!,
                        matchedLyric = res.matchedLyric,
                        highlightText = res.highlightText
                    )
                },
                totalCount = data.totalCount,
                hasMore = hasMore,
                rawFetchedCount = resources.size
            )
        }
    )

    // 节目搜索：独立接口，没有可播放主曲目的节目在映射时丢弃
    private fun searchPrograms(keyword: String, offset: Int, limit: Int): Flow<Result<SearchPageResult>> = apiFlow(
        request = { apiService.searchVoices(VoiceSearchRequest(keyword = keyword, offset = offset, limit = limit)) },
        isSuccess = { it.isSuccess && it.data != null },
        code = { it.code },
        transform = { response ->
            val data = response.data!!
            val raw = data.resources.mapNotNull { it.baseInfo }
            SearchPageResult(
                items = raw.toPodcastPrograms().map { SearchResultItem.ProgramItem(it) },
                totalCount = data.totalCount,
                hasMore = data.hasMore && data.resources.isNotEmpty(),
                rawFetchedCount = data.resources.size
            )
        }
    )

    private fun cloudSearch(keyword: String, type: SearchType, offset: Int, limit: Int): Flow<Result<SearchPageResult>> = apiFlow(
        request = {
            apiService.cloudSearch(CloudSearchRequest(s = keyword, type = type.apiValue, offset = offset, limit = limit))
        },
        isSuccess = { it.isSuccess && it.result != null },
        code = { it.code },
        transform = { response ->
            val result = response.result!!
            when (type) {
                SearchType.SONG -> {
                    val songs = result.songs ?: emptyList()
                    val filtered = contentFilter.filterBlockedArtists(songs) { it.ar.map { a -> a.id } }
                    // 屏蔽过滤后本页为空时强制 hasMore=false，避免翻页死循环
                    val hasMore = if (filtered.isEmpty() || songs.isEmpty()) false else (offset + songs.size < result.songCount)
                    SearchPageResult(
                        filtered.map { SearchResultItem.SongItem(it) },
                        result.songCount,
                        hasMore,
                        rawFetchedCount = songs.size
                    )
                }
                SearchType.ALBUM -> {
                    val albums = result.albums ?: emptyList()
                    val hasMore = albums.isNotEmpty() && (offset + albums.size < result.albumCount)
                    SearchPageResult(
                        albums.map { SearchResultItem.AlbumItem(it) },
                        result.albumCount,
                        hasMore,
                        rawFetchedCount = albums.size
                    )
                }
                SearchType.ARTIST -> {
                    val artists = result.artists ?: emptyList()
                    val hasMore = artists.isNotEmpty() && (offset + artists.size < result.artistCount)
                    SearchPageResult(
                        artists.map { SearchResultItem.ArtistItem(it) },
                        result.artistCount,
                        hasMore,
                        rawFetchedCount = artists.size
                    )
                }
                SearchType.PLAYLIST -> {
                    val playlists = result.playlists ?: emptyList()
                    val hasMore = playlists.isNotEmpty() && (offset + playlists.size < result.playlistCount)
                    SearchPageResult(
                        playlists.map { SearchResultItem.PlaylistItem(it) },
                        result.playlistCount,
                        hasMore,
                        rawFetchedCount = playlists.size
                    )
                }
                SearchType.RADIO -> {
                    val radios = result.djRadios ?: emptyList()
                    val hasMore = radios.isNotEmpty() && (offset + radios.size < result.djRadiosCount)
                    SearchPageResult(
                        radios.toPodcastRadios().map { SearchResultItem.RadioItem(it) },
                        result.djRadiosCount,
                        hasMore,
                        rawFetchedCount = radios.size
                    )
                }
                // 节目与歌词由独立接口处理，不会走到云搜索
                SearchType.PROGRAM, SearchType.LYRIC -> SearchPageResult(emptyList(), 0, false, rawFetchedCount = 0)
            }
        }
    )

    // 优先使用新版移动端联想（含直达歌曲与高亮标签），失败或 suggests 为空时回退旧版两路合并
    override fun getSuggestions(keyword: String): Flow<Result<List<SearchSuggestion>>> = flow {
        val mobileResult = suggestCatching {
            apiService.getSearchSuggestMobile(SearchSuggestMobileRequest(keyword = keyword))
        }
        val mobileData = mobileResult.getOrNull()?.takeIf { it.isSuccess }?.data
        val rawSuggests = mobileData?.suggests.orEmpty()
        if (rawSuggests.isNotEmpty()) {
            val songMatches = mutableListOf<SearchSuggestion.SongMatch>()
            val keywords = mutableListOf<SearchSuggestion.Keyword>()
            for (item in rawSuggests) {
                val highlights = parseHighlightInfo(item.highLightInfo)
                val tag = item.tag?.takeIf { it.isNotBlank() }
                val simpleSong = item.relatedResource
                    ?.takeIf { item.resourceType == "entity_card" && it.resourceType == "song" }
                    ?.baseInfo
                    ?.simpleSongData
                if (simpleSong != null && simpleSong.id > 0L) {
                    val allowed = contentFilter.filterBlockedArtists(listOf(simpleSong)) { it.ar.map { a -> a.id } }
                    if (allowed.isNotEmpty()) {
                        songMatches.add(
                            SearchSuggestion.SongMatch(
                                track = simpleSong,
                                text = item.keyword.ifBlank { simpleSong.name },
                                tag = tag,
                                highlights = highlights
                            )
                        )
                    }
                } else if (item.keyword.isNotBlank()) {
                    keywords.add(
                        SearchSuggestion.Keyword(
                            text = item.keyword,
                            tag = tag,
                            tagUrl = item.tagUrl?.takeIf { it.isNotBlank() },
                            highlights = highlights
                        )
                    )
                }
            }
            val merged = songMatches + keywords.distinctBy { it.text }
            if (merged.isNotEmpty()) {
                emit(Result.success(merged))
                return@flow
            }
        }

        emit(fetchLegacySuggestions(keyword))
    }.catch { e ->
        AppLogger.e(TAG, "getSuggestions 请求异常", e)
        emit(Result.failure(mapToAppError(e)))
    }

    private fun parseHighlightInfo(raw: String?): List<SuggestionHighlightSpan> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<List<SearchSuggestHighlightDto>>(raw)
                .filter { it.text.isNotEmpty() }
                .map { SuggestionHighlightSpan(text = it.text, highlighted = it.highLighted) }
        } catch (e: Exception) {
            AppLogger.w(TAG, "解析 highLightInfo 失败，降级无高亮", e)
            emptyList()
        }
    }

    // 两路联想并发，任一成功即出结果
    private suspend fun fetchLegacySuggestions(keyword: String): Result<List<SearchSuggestion>> {
        val request = SearchSuggestRequest(s = keyword)
        val (entityResult, keywordResult) = coroutineScope {
            val entity = async { suggestCatching { apiService.getSearchSuggestWeb(request) } }
            val keywords = async { suggestCatching { apiService.getSearchSuggest(request) } }
            entity.await() to keywords.await()
        }

        val entityData = entityResult.getOrNull()?.takeIf { it.isSuccess }?.result
        val keywordData = keywordResult.getOrNull()?.takeIf { it.isSuccess }
        if (entityData == null && keywordData == null) {
            val error = keywordResult.exceptionOrNull() ?: entityResult.exceptionOrNull()
            AppLogger.w(TAG, "getSuggestions 两路联想均失败", error)
            return Result.failure(error?.let(::mapToAppError) ?: AppError.BizError(keywordResult.getOrNull()?.code ?: 0, null))
        }

        val artists = contentFilter.filterBlockedArtists(entityData?.artists.orEmpty()) { listOf(it.id) }
            .filter { it.name.isNotBlank() }
            .distinctBy { it.id }
            .take(MAX_ARTIST_SUGGESTIONS)
            .map { artist ->
                SearchSuggestion.ArtistMatch(
                    id = artist.id,
                    text = artist.name,
                    avatarUrl = artist.picUrl?.takeIf { it.isNotBlank() } ?: artist.img1v1Url.orEmpty()
                )
            }
        val albums = contentFilter.filterBlockedArtists(entityData?.albums.orEmpty()) { listOfNotNull(it.artist?.id) }
            .filter { it.name.isNotBlank() }
            .distinctBy { it.id }
            .take(MAX_ALBUM_SUGGESTIONS)
            .map { album ->
                SearchSuggestion.AlbumMatch(id = album.id, text = album.name, artistName = album.artist?.name.orEmpty())
            }
        val keywords = keywordData?.result?.allMatch.orEmpty()
            .map { it.keyword }
            .filter { it.isNotBlank() }
            .distinct()
            .map { SearchSuggestion.Keyword(it) }

        return Result.success(artists + albums + keywords)
    }

    // 联想随输入频繁取消，不能像 runCatching 那样吞掉取消异常
    private suspend fun <T> suggestCatching(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun getHotSearches(): Flow<Result<List<HotSearch>>> =
        offline.cached("hot_searches") {
            apiFlow(
                request = { apiService.getHotSearchDetail() },
                isSuccess = { it.isSuccess },
                code = { it.code },
                transform = { response ->
                    // 热搜榜偶尔混入 searchWord 为空的运营占位条目，过滤掉避免渲染出空白格子
                    response.data
                        .filter { it.searchWord.isNotBlank() }
                        .map { item ->
                            HotSearch(
                                keyword = item.searchWord,
                                score = item.score,
                                description = item.content,
                                iconUrl = item.iconUrl
                            )
                        }
                }
            )
        }

    override fun getPlaylistTags(): Flow<Result<List<PlaylistTag>>> =
        offline.cached("playlist_tags") { remotePlaylistTags() }

    private fun remotePlaylistTags(): Flow<Result<List<PlaylistTag>>> = flow {
        val (tags, playlists) = coroutineScope {
            val tagsDeferred = async { apiService.getHighQualityTags() }
            val playlistsDeferred = async {
                apiService.getHighQualityPlaylists(HighQualityPlaylistRequest(limit = 50))
            }
            tagsDeferred.await() to playlistsDeferred.await()
        }

        if (!tags.isSuccess) {
            AppLogger.e(TAG, "getPlaylistTags 标签接口业务失败 code=${tags.code}")
            emit(Result.failure(AppError.BizError(tags.code, null)))
            return@flow
        }

        val coverMap = mutableMapOf<String, String>()
        if (playlists.isSuccess) {
            for (playlist in playlists.playlists) {
                for (tag in playlist.tags) {
                    if (tag !in coverMap && playlist.coverImgUrl.isNotBlank()) {
                        coverMap[tag] = "${playlist.coverImgUrl}?param=400y400"
                    }
                }
            }
        } else {
            AppLogger.w(TAG, "getPlaylistTags 精品歌单接口失败 code=${playlists.code}，封面图将缺失")
        }

        val result = tags.tags
            .filter { it.name != "全部" }
            .map { tag ->
                PlaylistTag(
                    name = tag.name,
                    coverUrl = coverMap[tag.name] ?: ""
                )
            }

        emit(Result.success(result))
    }.catch { e ->
        AppLogger.e(TAG, "getPlaylistTags 请求异常", e)
        emit(Result.failure(mapToAppError(e)))
    }

    override fun getPlaylistsByCategory(category: String, cursor: Long, limit: Int): Flow<Result<PlaylistCategoryPage>> = apiFlow(
        request = {
            apiService.getHighQualityPlaylists(
                HighQualityPlaylistRequest(cat = category, lasttime = cursor, limit = limit)
            )
        },
        isSuccess = { it.isSuccess },
        code = { it.code },
        transform = { response ->
            PlaylistCategoryPage(
                playlists = response.playlists.map { item ->
                    PlaylistDetail(
                        id = item.id,
                        name = item.name,
                        coverImgUrl = item.coverImgUrl,
                        playCount = item.playCount
                    )
                },
                hasMore = response.more,
                nextCursor = response.lasttime,
                total = response.total
            )
        }
    )
}
