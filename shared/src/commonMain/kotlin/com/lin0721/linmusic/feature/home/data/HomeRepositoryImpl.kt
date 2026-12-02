package com.lin0721.linmusic.feature.home.data

import com.lin0721.linmusic.core.cache.OfflineFallback
import com.lin0721.linmusic.core.contentfilter.ContentFilter
import com.lin0721.linmusic.core.dislike.DislikeCache
import com.lin0721.linmusic.core.network.apiFlow
import com.lin0721.linmusic.feature.home.domain.CategoryDailySongs
import com.lin0721.linmusic.feature.home.domain.DailySongCategory
import com.lin0721.linmusic.feature.home.domain.DailySongTag
import com.lin0721.linmusic.feature.home.domain.HomeBlockPage
import com.lin0721.linmusic.feature.home.domain.ToplistInfo
import com.lin0721.linmusic.feature.home.domain.toHomeBlockPage
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val DefaultHomeJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

class HomeRepositoryImpl(
    private val apiService: HomeApi,
    private val contentFilter: ContentFilter,
    private val offline: OfflineFallback,
    private val dislikeCache: DislikeCache? = null,
    private val json: Json = DefaultHomeJson
) : HomeRepository {

    override fun getHomeBlockPage(refresh: Boolean, cursor: String): Flow<Result<HomeBlockPage>> {
        val remote = {
            apiFlow(
                request = { apiService.getHomeBlockPage(HomeBlockPageRequest(refresh = refresh, cursor = cursor)) },
                isSuccess = { it.isSuccess && it.data != null },
                code = { it.code },
                transform = { it.data!!.toHomeBlockPage() }
            )
        }
        // 只缓存第一页，翻页游标依赖服务端会话，离线时无意义
        return if (cursor.isEmpty()) offline.cached("home_block_page", remote) else remote()
    }

    override fun getPersonalizedPlaylists(): Flow<Result<PersonalizedData>> =
        offline.cached("personalized_playlists") {
            apiFlow(
                request = { apiService.getPersonalizedPlaylists() },
                isSuccess = { it.isSuccess },
                code = { it.code },
                transform = { PersonalizedData(playlists = it.result) }
            )
        }

    override fun getToplistDetail(): Flow<Result<List<ToplistInfo>>> =
        offline.cached("toplist_detail") {
            apiFlow(
                request = { apiService.getToplistDetail() },
                isSuccess = { it.code == 200 },
                code = { it.code },
                transform = { response ->
                    response.list
                        // 过滤封面图为空的无效榜单条目
                        .filter { it.coverImgUrl.isNotBlank() && it.name.isNotBlank() }
                        .map { dto ->
                            ToplistInfo(
                                id = dto.id,
                                name = dto.name,
                                coverUrl = "${dto.coverImgUrl}?param=300y300",
                                updateDesc = dto.updateFrequency,
                                topSongs = dto.tracks?.map { "${it.first} - ${it.second}" } ?: emptyList()
                            )
                        }
                }
            )
        }

    override fun getDailyRecommendSongs(): Flow<Result<List<DailySong>>> =
        offline.cached("daily_recommend_songs") {
            apiFlow(
                request = { apiService.getDailyRecommendSongs() },
                isSuccess = { it.isSuccess && it.data != null },
                code = { it.code },
                transform = { response ->
                    val data = response.data!!
                    val reasonMap = data.recommendReasons
                        .asSequence()
                        .filter { it.songId > 0L && it.reason.isNotBlank() }
                        .associate { it.songId to it.reason }
                    val merged = data.dailySongs.map { song ->
                        val resolved = reasonMap[song.id]?.takeIf { it.isNotBlank() }
                            ?: song.reason?.takeIf { it.isNotBlank() }
                        if (resolved != song.reason) song.copy(reason = resolved) else song
                    }
                    filterDailySongs(merged)
                }
            )
        }

    override fun dislikeDailySong(songId: Long): Flow<Result<Unit>> = apiFlow(
        request = { apiService.dislikeDailySong(DislikeDailySongRequest(resId = songId)) },
        isSuccess = { it.isSuccess },
        code = { it.code },
        transform = { dislikeCache?.addDislikedSong(songId) }
    )

    override fun getHistoryRecommendDates(): Flow<Result<List<String>>> = apiFlow(
        request = { apiService.getHistoryRecommendDates() },
        isSuccess = { it.code == 200 && it.data != null },
        code = { it.code },
        transform = { it.data!!.list }
    )

    override fun getHistoryRecommendDetail(date: String): Flow<Result<List<DailySong>>> = apiFlow(
        request = { apiService.getHistoryRecommendDetail(HistoryDetailRequest(date = date)) },
        isSuccess = { it.code == 200 && it.data != null },
        code = { it.code },
        transform = { filterDailySongs(it.data!!.dailySongs) }
    )

    override fun getDailySongCategoryConfigs(): Flow<Result<List<DailySongCategory>>> = apiFlow(
        request = { apiService.getDailySongCategoryConfig() },
        isSuccess = { it.isSuccess && it.data != null },
        code = { it.code },
        transform = { response -> response.data!!.categorys.map { it.toDomain() } }
    )

    override fun getCategoryDailySongs(): Flow<Result<CategoryDailySongs>> = apiFlow(
        request = { apiService.getCategoryDailySongs() },
        isSuccess = { it.isSuccess && it.data != null },
        code = { it.code },
        transform = { response ->
            val data = response.data!!
            CategoryDailySongs(
                selectedCategory = data.tags?.toDomain(),
                dailySongs = filterDailySongs(data.dailySongs),
                videoUrl = data.videoUrl,
                alg = data.alg,
                demote = data.demote
            )
        }
    )

    override fun saveDailySongCategoryTags(categoryId: Long, tagIds: List<Long>): Flow<Result<Unit>> = apiFlow(
        request = {
            val payload = json.encodeToString(DailySongTagSelectionPayload(tagIds = tagIds, categoryId = categoryId))
            apiService.saveDailySongTags(DailySongTagSaveRequest(tags = payload))
        },
        isSuccess = { it.isSuccess },
        code = { it.code },
        transform = { Unit }
    )

    private suspend fun filterDailySongs(songs: List<DailySong>): List<DailySong> {
        val blockedFiltered = contentFilter.filterBlockedArtists(songs) { song -> song.ar.map { a -> a.id } }
        return dislikeCache?.filterDisliked(
            blockedFiltered,
            songId = { it.id },
            artistIds = { song -> song.ar.map { it.id } }
        ) ?: blockedFiltered
    }

    private fun DailySongCategoryDto.toDomain() = DailySongCategory(
        categoryId = categoryId,
        categoryName = categoryName,
        tags = tagVOList.map { DailySongTag(categoryId = it.categoryId, tagId = it.tagId, tagName = it.tagName) }
    )
}
