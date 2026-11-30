package com.lin0721.linmusic.feature.search.data

import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.cache.testOfflineFallback
import com.lin0721.linmusic.core.contentfilter.ContentFilter
import com.lin0721.linmusic.core.model.EmptyBody
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import com.lin0721.linmusic.feature.search.data.dto.CloudSearchRequest
import com.lin0721.linmusic.feature.search.data.dto.CloudSearchResponse
import com.lin0721.linmusic.feature.search.data.dto.HighQualityPlaylistRequest
import com.lin0721.linmusic.feature.search.data.dto.HighQualityPlaylistResponse
import com.lin0721.linmusic.feature.search.data.dto.HighQualityTagsResponse
import com.lin0721.linmusic.feature.search.data.dto.HotSearchDetailResponse
import com.lin0721.linmusic.feature.search.data.dto.LyricSearchRequest
import com.lin0721.linmusic.feature.search.data.dto.LyricSearchResponse
import com.lin0721.linmusic.feature.search.data.dto.SearchDefaultResponse
import com.lin0721.linmusic.feature.search.data.dto.SearchSuggestMobileRequest
import com.lin0721.linmusic.feature.search.data.dto.SearchSuggestMobileResponse
import com.lin0721.linmusic.feature.search.data.dto.SearchSuggestRequest
import com.lin0721.linmusic.feature.search.data.dto.SearchSuggestResponse
import com.lin0721.linmusic.feature.search.data.dto.SearchSuggestWebResponse
import com.lin0721.linmusic.feature.search.data.dto.VoiceSearchRequest
import com.lin0721.linmusic.feature.search.data.dto.VoiceSearchResponse
import com.lin0721.linmusic.feature.search.domain.SearchResultItem
import com.lin0721.linmusic.feature.search.domain.SearchSuggestion
import com.lin0721.linmusic.feature.search.domain.SearchType
import com.lin0721.linmusic.feature.search.domain.SuggestionHighlightSpan
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchNewApiTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private class FakeApi(
        private val mobile: () -> SearchSuggestMobileResponse = { error("unused") },
        private val suggestKeyword: () -> SearchSuggestResponse = { SearchSuggestResponse(200, null) },
        private val suggestWeb: () -> SearchSuggestWebResponse = { SearchSuggestWebResponse(200, null) },
        private val lyric: (LyricSearchRequest) -> LyricSearchResponse = { error("unused") }
    ) : SearchApi {
        override suspend fun getSearchDefaultKeyword(body: EmptyBody): SearchDefaultResponse = error("unused")
        override suspend fun getHotSearchDetail(body: EmptyBody): HotSearchDetailResponse = error("unused")
        override suspend fun cloudSearch(body: CloudSearchRequest): CloudSearchResponse = error("unused")
        override suspend fun searchVoices(body: VoiceSearchRequest): VoiceSearchResponse = error("unused")
        override suspend fun getHighQualityTags(body: EmptyBody): HighQualityTagsResponse = error("unused")
        override suspend fun getHighQualityPlaylists(body: HighQualityPlaylistRequest): HighQualityPlaylistResponse = error("unused")
        override suspend fun getSearchSuggest(body: SearchSuggestRequest): SearchSuggestResponse = suggestKeyword()
        override suspend fun getSearchSuggestWeb(body: SearchSuggestRequest): SearchSuggestWebResponse = suggestWeb()
        override suspend fun getSearchSuggestMobile(body: SearchSuggestMobileRequest): SearchSuggestMobileResponse = mobile()
        override suspend fun searchLyrics(body: LyricSearchRequest): LyricSearchResponse = lyric(body)
    }

    private fun repo(api: SearchApi, blockedArtists: Set<Long> = emptySet()): SearchRepositoryImpl {
        val prefs = UserPreferences(InMemoryPreferencesStore())
        runBlocking {
            blockedArtists.forEach { prefs.toggleBlockArtist(it) }
        }
        return SearchRepositoryImpl(api, ContentFilter(prefs), testOfflineFallback())
    }

    @Test
    fun `新版联想解析直达歌曲卡与标签高亮且容错非法highLightInfo`() = runBlocking {
        val raw = """
            {"code":200,"data":{"suggests":[
                {
                    "keyword":"晴天",
                    "tag":"原唱",
                    "highLightInfo":"[{\"text\":\"晴天\",\"highLighted\":true}]",
                    "resourceType":"entity_card",
                    "relatedResource":{
                        "resourceType":"song",
                        "baseInfo":{"simpleSongData":{"id":186016,"name":"晴天","ar":[{"id":6452,"name":"周杰伦"}]}}
                    }
                },
                {
                    "keyword":"晴天 吉他谱",
                    "tag":"影视",
                    "highLightInfo":"not-valid-json",
                    "resourceType":"keyword"
                }
            ]}}
        """.trimIndent()
        val api = FakeApi(mobile = { json.decodeFromString(SearchSuggestMobileResponse.serializer(), raw) })

        val list = repo(api).getSuggestions("晴天").first().getOrThrow()

        assertEquals(2, list.size)
        val songMatch = list[0] as SearchSuggestion.SongMatch
        assertEquals(186016L, songMatch.track.id)
        assertEquals("原唱", songMatch.tag)
        assertEquals(listOf(SuggestionHighlightSpan("晴天", true)), songMatch.highlights)

        val keyword = list[1] as SearchSuggestion.Keyword
        assertEquals("晴天 吉他谱", keyword.text)
        assertEquals("影视", keyword.tag)
        assertTrue(keyword.highlights.isEmpty())
    }

    @Test
    fun `新版联想失败或返回空suggests时回退旧两路合并`() = runBlocking {
        val fallbackJson = """{"code":200,"result":{"allMatch":[{"keyword":"七里香 周杰伦"}]}}"""
        val emptyMobileApi = FakeApi(
            mobile = { SearchSuggestMobileResponse(code = 200, data = json.decodeFromString("""{"suggests":[]}""")) },
            suggestKeyword = { json.decodeFromString(SearchSuggestResponse.serializer(), fallbackJson) }
        )
        val failedMobileApi = FakeApi(
            mobile = { throw RuntimeException("timeout") },
            suggestKeyword = { json.decodeFromString(SearchSuggestResponse.serializer(), fallbackJson) }
        )

        val res1 = repo(emptyMobileApi).getSuggestions("七里香").first().getOrThrow()
        val res2 = repo(failedMobileApi).getSuggestions("七里香").first().getOrThrow()

        assertEquals(listOf(SearchSuggestion.Keyword("七里香 周杰伦")), res1)
        assertEquals(listOf(SearchSuggestion.Keyword("七里香 周杰伦")), res2)
    }

    @Test
    fun `歌词搜歌解析命中片段与空resources并过滤屏蔽歌手`() = runBlocking {
        val raw = """
            {"code":200,"data":{
                "resources":[
                    {"song":{"id":1,"name":"歌A","ar":[{"id":10,"name":"歌手A"}]},"matchedLyric":"第一行\n第二行","highlightText":"晴天"},
                    {"song":{"id":2,"name":"歌B","ar":[{"id":99,"name":"屏蔽歌手"}]},"matchedLyric":"屏蔽词","highlightText":"晴天"}
                ],
                "totalCount":20,
                "more":true
            }}
        """.trimIndent()
        val api = FakeApi(lyric = { json.decodeFromString(LyricSearchResponse.serializer(), raw) })

        val page = repo(api, blockedArtists = setOf(99L)).search("晴天", SearchType.LYRIC, offset = 0, limit = 30).first().getOrThrow()

        assertEquals(20, page.totalCount)
        assertEquals(2, page.rawFetchedCount)
        assertTrue(page.hasMore)
        val item = page.items.single() as SearchResultItem.LyricItem
        assertEquals(1L, item.track.id)
        assertEquals(listOf("第一行", "第二行"), item.matchedLines)
        assertEquals("晴天", item.highlightText)

        val nullApi = FakeApi(lyric = { json.decodeFromString(LyricSearchResponse.serializer(), """{"code":200,"data":{"resources":null,"totalCount":0,"more":false}}""") })
        val emptyPage = repo(nullApi).search("不存在", SearchType.LYRIC).first().getOrThrow()
        assertTrue(emptyPage.items.isEmpty())
        assertFalse(emptyPage.hasMore)
        assertEquals(1006, SearchType.LYRIC.apiValue)
        assertEquals(SearchType.entries.size, SearchType.entries.map { it.apiValue }.toSet().size)
    }
}
