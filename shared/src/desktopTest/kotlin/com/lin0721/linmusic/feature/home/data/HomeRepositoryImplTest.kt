package com.lin0721.linmusic.feature.home.data

import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.cache.testOfflineFallback
import com.lin0721.linmusic.core.contentfilter.ContentFilter
import com.lin0721.linmusic.core.dislike.DislikeCache
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.model.EmptyBody
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeHomeApi(
    private val dislike: (DislikeDailySongRequest) -> DislikeDailySongResponse = { DislikeDailySongResponse(200) },
    private val config: () -> DailySongCategoryConfigResponse = { error("not used") },
    private val categorySongs: () -> CategoryDailySongsResponse = { error("not used") },
    private val saveTags: (DailySongTagSaveRequest) -> DailySongTagSaveResponse = { error("not used") },
    private val dailyRecommend: () -> DailyRecommendSongsResponse = { error("not used") },
    private val dislikeList: () -> DislikeListResponse = { DislikeListResponse(200, DislikeListData()) }
) : HomeApi {
    override suspend fun getHomeBlockPage(body: HomeBlockPageRequest): HomeBlockPageResponse = error("not used")
    override suspend fun getPersonalizedPlaylists(body: PersonalizedRequest): PersonalizedResponse = error("not used")
    override suspend fun getDailyRecommendSongs(body: EmptyBody): DailyRecommendSongsResponse = dailyRecommend()
    override suspend fun dislikeDailySong(body: DislikeDailySongRequest): DislikeDailySongResponse = dislike(body)
    override suspend fun getHistoryRecommendDates(body: EmptyBody): HistoryDatesResponse = error("not used")
    override suspend fun getHistoryRecommendDetail(body: HistoryDetailRequest): HistoryDetailResponse = error("not used")
    override suspend fun getToplistDetail(body: EmptyBody): ToplistDetailResponse = error("not used")
    override suspend fun getDailySongCategoryConfig(body: EmptyBody): DailySongCategoryConfigResponse = config()
    override suspend fun getCategoryDailySongs(body: EmptyBody): CategoryDailySongsResponse = categorySongs()
    override suspend fun saveDailySongTags(body: DailySongTagSaveRequest): DailySongTagSaveResponse = saveTags(body)
    override suspend fun getDislikeList(body: EmptyBody): DislikeListResponse = dislikeList()
}

class HomeRepositoryImplTest {

    private fun repository(api: HomeApi) = HomeRepositoryImpl(
        api,
        ContentFilter(UserPreferences(InMemoryPreferencesStore())),
        testOfflineFallback()
    )

    @Test
    fun `减少推荐请求携带歌曲id并固定资源类型与场景`() = runBlocking {
        val requests = mutableListOf<DislikeDailySongRequest>()
        val api = FakeHomeApi(dislike = { req ->
            requests += req
            DislikeDailySongResponse(code = 200)
        })

        val result = repository(api).dislikeDailySong(1234L).first()

        assertTrue(result.isSuccess)
        assertEquals(listOf(DislikeDailySongRequest(resId = 1234L, resType = 4, sceneType = 1)), requests)
    }

    @Test
    fun `减少推荐请求体包含参考实现要求的三个字段`() {
        val json = Json { encodeDefaults = true }

        val body = json.encodeToString(DislikeDailySongRequest.serializer(), DislikeDailySongRequest(resId = 7L))

        assertEquals("""{"resId":7,"resType":4,"sceneType":1}""", body)
    }

    @Test
    fun `业务码非200时减少推荐返回失败`() = runBlocking {
        val api = FakeHomeApi(dislike = { DislikeDailySongResponse(code = 301) })

        val result = repository(api).dislikeDailySong(1L).first()

        assertTrue(result.isFailure)
    }

    @Test
    fun `接口异常时减少推荐返回失败`() = runBlocking {
        val api = FakeHomeApi(dislike = { throw RuntimeException("网络异常") })

        val result = repository(api).dislikeDailySong(1L).first()

        assertTrue(result.isFailure)
    }

    @Test
    fun `日推风格配置与风格歌曲DTO正确解析并过滤`() = runBlocking {
        val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
        val configJson = """
            {"code":200,"data":{"categorys":[
                {"categoryId":1,"categoryName":"曲风","tagVOList":[{"categoryId":1,"tagId":10,"tagName":"流行"}]}
            ]}}
        """.trimIndent()
        val songsJson = """
            {"code":200,"data":{
                "videoUrl":"https://v.example/1.mp4",
                "tags":{"categoryId":1,"categoryName":"曲风","tagVOList":[{"categoryId":1,"tagId":10,"tagName":"流行"}]},
                "dailySongs":[{"id":101,"name":"风格歌","ar":[{"id":201,"name":"歌手A"}]}],
                "alg":"alg1",
                "demote":false
            }}
        """.trimIndent()

        val api = FakeHomeApi(
            config = { json.decodeFromString(DailySongCategoryConfigResponse.serializer(), configJson) },
            categorySongs = { json.decodeFromString(CategoryDailySongsResponse.serializer(), songsJson) }
        )
        val repo = repository(api)

        val configs = repo.getDailySongCategoryConfigs().first().getOrThrow()
        assertEquals(1, configs.size)
        assertEquals("曲风", configs[0].categoryName)
        assertEquals(listOf(10L), configs[0].tags.map { it.tagId })

        val list = repo.getCategoryDailySongs().first().getOrThrow()
        assertEquals("https://v.example/1.mp4", list.videoUrl)
        assertEquals(1L, list.selectedCategory?.categoryId)
        assertEquals(listOf(101L), list.dailySongs.map { it.id })
    }

    @Test
    fun `日推风格保存构造标准tags字符串且未登录301返回失败`() = runBlocking {
        var captured: DailySongTagSaveRequest? = null
        val api = FakeHomeApi(
            saveTags = { req ->
                captured = req
                DailySongTagSaveResponse(code = 200)
            },
            config = { DailySongCategoryConfigResponse(code = 301) }
        )
        val repo = repository(api)

        assertTrue(repo.saveDailySongCategoryTags(categoryId = 2L, tagIds = listOf(10L, 20L)).first().isSuccess)
        assertEquals("""{"tagIds":[10,20],"categoryId":2}""", captured?.tags)
        assertTrue(repo.getDailySongCategoryConfigs().first().isFailure)
    }

    @Test
    fun `点不感兴趣同步写入缓存并在日推过滤`() = runBlocking {
        val prefs = UserPreferences(InMemoryPreferencesStore())
        val api = FakeHomeApi(
            dislike = { DislikeDailySongResponse(code = 200) },
            dailyRecommend = {
                DailyRecommendSongsResponse(
                    code = 200,
                    data = DailyRecommendData(
                        dailySongs = listOf(
                            DailySong(id = 1L, name = "保留", ar = listOf(Artist(10L, "A"))),
                            DailySong(id = 2L, name = "点踩歌曲", ar = listOf(Artist(11L, "B")))
                        )
                    )
                )
            }
        )
        val cache = DislikeCache(api, prefs, scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined), autoStart = false)
        val repo = HomeRepositoryImpl(api, ContentFilter(prefs), testOfflineFallback(), dislikeCache = cache)

        assertTrue(repo.dislikeDailySong(2L).first().isSuccess)
        assertTrue(2L in cache.songIds)

        val daily = repo.getDailyRecommendSongs().first().getOrThrow()
        assertEquals(listOf(1L), daily.map { it.id })
    }

    @Test
    fun `推荐理由映射优先取recommendReasons其次取DailySong的reason`() = runBlocking {
        val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
        val raw = """
            {"code":200,"data":{
                "dailySongs":[
                    {"id":1,"name":"A","reason":"单曲自带"},
                    {"id":2,"name":"B","reason":"单曲自带"},
                    {"id":3,"name":"C"}
                ],
                "recommendReasons":[
                    {"songId":1,"reason":"接口推荐理由"}
                ]
            }}
        """.trimIndent()
        val api = FakeHomeApi(dailyRecommend = { json.decodeFromString(DailyRecommendSongsResponse.serializer(), raw) })

        val songs = repository(api).getDailyRecommendSongs().first().getOrThrow()

        assertEquals("接口推荐理由", songs[0].reason)
        assertEquals("单曲自带", songs[1].reason)
        assertEquals(null, songs[2].reason)
    }
}
