package com.lin0721.linmusic.core.dislike

import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.contentfilter.ContentFilter
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.model.EmptyBody
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.network.NetworkStateProvider
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlaybackPreferences
import com.lin0721.linmusic.core.player.data.FmTrashRequest
import com.lin0721.linmusic.core.player.data.FmTrashResponse
import com.lin0721.linmusic.core.player.data.IntelligenceItem
import com.lin0721.linmusic.core.player.data.IntelligenceSongsRequest
import com.lin0721.linmusic.core.player.data.IntelligenceSongsResponse
import com.lin0721.linmusic.core.player.data.LyricRequest
import com.lin0721.linmusic.core.player.data.LyricResponse
import com.lin0721.linmusic.core.player.data.PersonalFmRequest
import com.lin0721.linmusic.core.player.data.PersonalFmResponse
import com.lin0721.linmusic.core.player.data.PlaybackApi
import com.lin0721.linmusic.core.player.data.PlaybackRepositoryImpl
import com.lin0721.linmusic.core.player.data.SimiSongRequest
import com.lin0721.linmusic.core.player.data.SimiSongResponse
import com.lin0721.linmusic.core.player.data.SongDetailRequest
import com.lin0721.linmusic.core.player.data.SongDetailResponse
import com.lin0721.linmusic.core.player.data.SongUrlRequest
import com.lin0721.linmusic.core.player.data.SongUrlResponse
import com.lin0721.linmusic.core.player.data.WeblogRequest
import com.lin0721.linmusic.core.player.data.WeblogResponse
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.userplaylist.UserPlaylist
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepository
import com.lin0721.linmusic.feature.home.data.CategoryDailySongsResponse
import com.lin0721.linmusic.feature.home.data.DailyRecommendSongsResponse
import com.lin0721.linmusic.feature.home.data.DailySongCategoryConfigResponse
import com.lin0721.linmusic.feature.home.data.DailySongTagSaveRequest
import com.lin0721.linmusic.feature.home.data.DailySongTagSaveResponse
import com.lin0721.linmusic.feature.home.data.DislikeDailySongRequest
import com.lin0721.linmusic.feature.home.data.DislikeDailySongResponse
import com.lin0721.linmusic.feature.home.data.DislikeListResponse
import com.lin0721.linmusic.feature.home.data.HistoryDatesResponse
import com.lin0721.linmusic.feature.home.data.HistoryDetailRequest
import com.lin0721.linmusic.feature.home.data.HistoryDetailResponse
import com.lin0721.linmusic.feature.home.data.HomeApi
import com.lin0721.linmusic.feature.home.data.HomeBlockPageRequest
import com.lin0721.linmusic.feature.home.data.HomeBlockPageResponse
import com.lin0721.linmusic.feature.home.data.PersonalizedRequest
import com.lin0721.linmusic.feature.home.data.PersonalizedResponse
import com.lin0721.linmusic.feature.home.data.ToplistDetailResponse
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DislikeCacheTest {

    private class FakeDislikeHomeApi(
        private val handler: () -> DislikeListResponse
    ) : HomeApi {
        override suspend fun getHomeBlockPage(body: HomeBlockPageRequest): HomeBlockPageResponse = error("unused")
        override suspend fun getPersonalizedPlaylists(body: PersonalizedRequest): PersonalizedResponse = error("unused")
        override suspend fun getDailyRecommendSongs(body: EmptyBody): DailyRecommendSongsResponse = error("unused")
        override suspend fun dislikeDailySong(body: DislikeDailySongRequest): DislikeDailySongResponse = error("unused")
        override suspend fun getHistoryRecommendDates(body: EmptyBody): HistoryDatesResponse = error("unused")
        override suspend fun getHistoryRecommendDetail(body: HistoryDetailRequest): HistoryDetailResponse = error("unused")
        override suspend fun getToplistDetail(body: EmptyBody): ToplistDetailResponse = error("unused")
        override suspend fun getDailySongCategoryConfig(body: EmptyBody): DailySongCategoryConfigResponse = error("unused")
        override suspend fun getCategoryDailySongs(body: EmptyBody): CategoryDailySongsResponse = error("unused")
        override suspend fun saveDailySongTags(body: DailySongTagSaveRequest): DailySongTagSaveResponse = error("unused")
        override suspend fun getDislikeList(body: EmptyBody): DislikeListResponse = handler()
    }

    private class FakePlaybackApi(
        private val intelligence: () -> IntelligenceSongsResponse = { IntelligenceSongsResponse() },
        private val fm: () -> PersonalFmResponse = { PersonalFmResponse() }
    ) : PlaybackApi {
        var fmCallCount = 0
        override suspend fun getSongUrl(body: SongUrlRequest): SongUrlResponse = error("unused")
        override suspend fun getSongDetail(body: SongDetailRequest): SongDetailResponse = error("unused")
        override suspend fun getSimiSongs(body: SimiSongRequest): SimiSongResponse = error("unused")
        override suspend fun getLyrics(body: LyricRequest): LyricResponse = error("unused")
        override suspend fun getIntelligenceSongs(body: IntelligenceSongsRequest): IntelligenceSongsResponse = intelligence()
        override suspend fun getPersonalFmSongs(body: PersonalFmRequest): PersonalFmResponse {
            fmCallCount++
            return fm()
        }
        override suspend fun trashFmSong(body: FmTrashRequest): FmTrashResponse = error("unused")
        override suspend fun reportWeblog(body: WeblogRequest): WeblogResponse = error("unused")
    }

    private class StubUserPlaylistRepo : UserPlaylistRepository {
        override fun getUserPlaylists(uid: Long, limit: Int): Flow<Result<List<UserPlaylist>>> = flowOf(Result.success(emptyList()))
        override fun updatePlaylistOrder(playlistIds: List<Long>): Flow<Result<Unit>> = flowOf(Result.success(Unit))
        override fun setPlaylistTop(playlistId: Long, top: Boolean): Flow<Result<Unit>> = flowOf(Result.success(Unit))
    }

    @Test
    fun `FlexibleLongListSerializer兼容数字与字符串数字并忽略非法项`() {
        val json = Json { ignoreUnknownKeys = true }
        val raw = """
            {"code":200,"data":{
                "songIdList":[101,"202",null,"bad"],
                "artistIdList":["303",404],
                "podcastIds":[],
                "checkPoint":999
            }}
        """.trimIndent()

        val resp = json.decodeFromString(DislikeListResponse.serializer(), raw)
        assertEquals(listOf(101L, 202L), resp.data?.songIdList)
        assertEquals(listOf(303L, 404L), resp.data?.artistIdList)
        assertEquals(999L, resp.data?.checkPoint)
    }

    @Test
    fun `过滤规则命中歌曲或歌手且空缓存不过滤`() = runBlocking {
        val json = Json { ignoreUnknownKeys = true }
        val prefs = UserPreferences(InMemoryPreferencesStore())
        prefs.upsertAccount(StoredAccount(uid = 1L, cookies = "MUSIC_U=abc", platform = MusicPlatform.NETEASE), activate = true)

        val api = FakeDislikeHomeApi {
            json.decodeFromString(
                DislikeListResponse.serializer(),
                """{"code":200,"data":{"songIdList":[10],"artistIdList":[200]}}"""
            )
        }
        val cache = DislikeCache(api, prefs, scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined), autoStart = false)

        val tracks = listOf(
            Track(id = 10L, name = "点踩歌", ar = listOf(Artist(1L, "A"))),
            Track(id = 11L, name = "点踩歌手", ar = listOf(Artist(200L, "B"))),
            Track(id = 12L, name = "正常歌", ar = listOf(Artist(2L, "C")))
        )

        // 空缓存不过滤
        assertEquals(3, cache.filterDisliked(tracks, { it.id }, { t -> t.ar.map { it.id } }).size)

        cache.refreshNow()
        val filtered = cache.filterDisliked(tracks, { it.id }, { t -> t.ar.map { it.id } })
        assertEquals(listOf(12L), filtered.map { it.id })
    }

    @Test
    fun `账号切换与退出时清空缓存`() = runBlocking {
        val prefs = UserPreferences(InMemoryPreferencesStore())
        var currentSongIds = listOf(10L)
        val api = FakeDislikeHomeApi {
            DislikeListResponse(
                code = 200,
                data = com.lin0721.linmusic.feature.home.data.DislikeListData(songIdList = currentSongIds)
            )
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val cache = DislikeCache(api, prefs, scope = scope, refreshIntervalMs = 0L, autoStart = true)

        prefs.upsertAccount(StoredAccount(uid = 1L, cookies = "MUSIC_U=u1", platform = MusicPlatform.NETEASE), activate = true)
        kotlinx.coroutines.yield()
        assertEquals(setOf(10L), cache.songIds)

        currentSongIds = listOf(20L)
        prefs.upsertAccount(StoredAccount(uid = 2L, cookies = "MUSIC_U=u2", platform = MusicPlatform.NETEASE), activate = true)
        kotlinx.coroutines.yield()
        assertEquals(setOf(20L), cache.songIds)

        prefs.removeAccount(2L)
        prefs.removeAccount(1L)
        kotlinx.coroutines.yield()
        assertTrue(cache.songIds.isEmpty())
        scope.cancel()
    }

    @Test
    fun `心动模式与私人FM过滤不感兴趣且FM空批有限次重试`() = runBlocking {
        val prefs = UserPreferences(InMemoryPreferencesStore())
        prefs.upsertAccount(StoredAccount(uid = 1L, cookies = "MUSIC_U=u1", platform = MusicPlatform.NETEASE), activate = true)
        val homeApi = FakeDislikeHomeApi {
            DislikeListResponse(
                code = 200,
                data = com.lin0721.linmusic.feature.home.data.DislikeListData(songIdList = listOf(1L), artistIdList = listOf(50L))
            )
        }
        val cache = DislikeCache(homeApi, prefs, scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined), autoStart = false)
        cache.refreshNow()

        val playbackApi = FakePlaybackApi(
            intelligence = {
                IntelligenceSongsResponse(
                    code = 200,
                    data = listOf(
                        IntelligenceItem(songInfo = Track(id = 1L, name = "X", ar = listOf(Artist(2L, "A")))),
                        IntelligenceItem(songInfo = Track(id = 2L, name = "Y", ar = listOf(Artist(50L, "B")))),
                        IntelligenceItem(songInfo = Track(id = 3L, name = "Z", ar = listOf(Artist(3L, "C"))))
                    )
                )
            },
            fm = {
                // 一直返回被过滤的歌曲，验证最多重试有限次后返回空列表
                PersonalFmResponse(
                    code = 200,
                    data = listOf(Track(id = 1L, name = "X", ar = listOf(Artist(2L, "A"))))
                )
            }
        )
        val repo = PlaybackRepositoryImpl(
            apiService = playbackApi,
            settingsPreferences = SettingsPreferences(InMemoryPreferencesStore()),
            userPreferences = prefs,
            userPlaylistRepository = StubUserPlaylistRepo(),
            playbackPreferences = PlaybackPreferences(InMemoryPreferencesStore()),
            contentFilter = ContentFilter(prefs),
            networkStateProvider = NetworkStateProvider { true },
            json = Json { ignoreUnknownKeys = true },
            dislikeCache = cache
        )

        val intel = repo.getIntelligenceSongs(99L, 88L).first().getOrThrow()
        assertEquals(listOf(3L), intel.map { it.id })

        val fm = repo.getPersonalFmSongs(PersonalFmMode.DEFAULT).first().getOrThrow()
        assertTrue(fm.isEmpty())
        assertEquals(4, playbackApi.fmCallCount)
    }
}
