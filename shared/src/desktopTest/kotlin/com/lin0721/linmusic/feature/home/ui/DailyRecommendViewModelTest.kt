package com.lin0721.linmusic.feature.home.ui

import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.model.Album
import com.lin0721.linmusic.core.network.AppError
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.home.data.DailySong
import com.lin0721.linmusic.feature.home.data.DailyStyleRecentPreferences
import com.lin0721.linmusic.feature.home.data.HomeRepository
import com.lin0721.linmusic.feature.home.data.PersonalizedData
import com.lin0721.linmusic.feature.home.domain.CategoryDailySongs
import com.lin0721.linmusic.feature.home.domain.DailySongCategory
import com.lin0721.linmusic.feature.home.domain.DailySongTag
import com.lin0721.linmusic.feature.home.domain.HomeBlockPage
import com.lin0721.linmusic.feature.home.domain.ToplistInfo
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DailyRecommendViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeHomeRepo(
        private val todaySongs: suspend () -> Result<List<DailySong>> = { Result.success(defaultTodaySongs()) },
        private val configs: suspend () -> Result<List<DailySongCategory>> = { Result.success(defaultConfigs()) },
        private val categorySongs: suspend () -> Result<CategoryDailySongs> = { Result.success(defaultCategorySongs()) },
        private val saveTags: suspend (Long, List<Long>) -> Result<Unit> = { _, _ -> Result.success(Unit) },
        private val historyDates: suspend () -> Result<List<String>> = { Result.success(listOf("2026-11-30", "2026-11-29")) },
        private val historyDetail: suspend (String) -> Result<List<DailySong>> = { date ->
            Result.success(listOf(DailySong(id = 900L, name = "历史-$date", reason = "历史理由")))
        },
        private val dislike: suspend (Long) -> Result<Unit> = { Result.success(Unit) }
    ) : HomeRepository {
        override fun getHomeBlockPage(refresh: Boolean, cursor: String) =
            flowOf(Result.success(HomeBlockPage(emptyList(), null, false)))
        override fun getPersonalizedPlaylists() = flowOf(Result.success(PersonalizedData()))
        override fun getToplistDetail() = flowOf(Result.success(emptyList<ToplistInfo>()))
        override fun getDailyRecommendSongs(): Flow<Result<List<DailySong>>> = flow { emit(todaySongs()) }
        override fun dislikeDailySong(songId: Long): Flow<Result<Unit>> = flow { emit(dislike(songId)) }
        override fun getHistoryRecommendDates(): Flow<Result<List<String>>> = flow { emit(historyDates()) }
        override fun getHistoryRecommendDetail(date: String): Flow<Result<List<DailySong>>> = flow { emit(historyDetail(date)) }
        override fun getDailySongCategoryConfigs(): Flow<Result<List<DailySongCategory>>> = flow { emit(configs()) }
        override fun getCategoryDailySongs(): Flow<Result<CategoryDailySongs>> = flow { emit(categorySongs()) }
        override fun saveDailySongCategoryTags(categoryId: Long, tagIds: List<Long>): Flow<Result<Unit>> =
            flow { emit(saveTags(categoryId, tagIds)) }
    }

    private class FakePlaybackController : PlaybackController {
        override val isPlaying: StateFlow<Boolean> = MutableStateFlow(false)
        override val playWhenReady: StateFlow<Boolean> = MutableStateFlow(false)
        override val nowPlaying: StateFlow<com.lin0721.linmusic.core.player.NowPlaying?> = MutableStateFlow(null)
        override val currentPosition: StateFlow<Long> = MutableStateFlow(0L)
        override val duration: StateFlow<Long> = MutableStateFlow(0L)
        override val sleepTimerRemaining: StateFlow<Long> = MutableStateFlow(0L)
        override val playContext: StateFlow<String?> = MutableStateFlow(null)
        override val playSource: StateFlow<PlaySource?> = MutableStateFlow(null)
        override val currentIndex: StateFlow<Int> = MutableStateFlow(-1)
        override val playMode: StateFlow<PlayMode> = MutableStateFlow(PlayMode.entries.first())
        override val queue: StateFlow<List<QueueItem>> = MutableStateFlow(emptyList())
        override val currentQueueItem: StateFlow<QueueItem?> = MutableStateFlow(null)
        override val previousQueueItem: StateFlow<QueueItem?> = MutableStateFlow(null)
        override val nextQueueItem: StateFlow<QueueItem?> = MutableStateFlow(null)

        var lastPlayedContext: String? = null
        var lastPlayedItems: List<QueueItem> = emptyList()
        var lastAddedNext: List<QueueItem> = emptyList()
        var lastAppended: List<QueueItem> = emptyList()

        override suspend fun initController() {}
        override fun playQueue(items: List<QueueItem>, startIndex: Int, playContext: String?, source: PlaySource?, startPositionMs: Long) {
            lastPlayedItems = items
            lastPlayedContext = playContext
        }
        override fun playAudio(songId: Long, url: String, title: String, artist: String, coverUrl: String, startPosition: Long, playContext: String?) {}
        override fun addToPlayNext(items: List<QueueItem>) { lastAddedNext = items }
        override fun appendToQueue(items: List<QueueItem>) { lastAppended = items }
        override fun extendQueue(source: PlaySource, items: List<QueueItem>) {}
        override fun playNext() {}
        override fun playPrevious() {}
        override fun skipToPrevious() {}
        override fun playAtIndex(index: Int) {}
        override fun removeFromQueue(index: Int) {}
        override fun moveInQueue(from: Int, to: Int) {}
        override fun clearQueue() {}
        override fun stopAndClearQueue() {}
        override fun toggleShuffle() {}
        override fun toggleRepeat() {}
        override fun rotatePlayMode() {}
        override fun pause() {}
        override fun resume() {}
        override fun togglePlayPause() {}
        override fun seekTo(positionMs: Long) {}
        override fun reloadCurrentTrack() {}
        override fun setSleepTimer(minutes: Int) {}
        override fun setPositionUpdateInterval(intervalMs: Long) {}
        override fun cancelPendingSkip(): Boolean = false
        override fun disableRoaming() {}
        override fun disableIntelligence() {}
        override fun startPersonalFm(items: List<QueueItem>) {}
        override fun disablePersonalFm() {}
        override fun trashCurrentFmSong() {}
        override fun switchPersonalFmMode(mode: PersonalFmMode) {}
    }

    private suspend fun loggedInPrefs(uid: Long = 1L): UserPreferences =
        UserPreferences(InMemoryPreferencesStore()).apply {
            upsertAccount(StoredAccount(uid = uid, cookies = "MUSIC_U=ok$uid", platform = MusicPlatform.NETEASE), activate = true)
        }

    @Test
    fun `来源序列构造在最近用过为空和满3个时正确`() = runTest(testDispatcher) {
        val userPrefs = loggedInPrefs()
        val recentStore = InMemoryPreferencesStore()
        val recentPrefs = DailyStyleRecentPreferences(recentStore, userPrefs)

        val vmEmpty = DailyRecommendViewModel(
            homeRepository = FakeHomeRepo(),
            recentPreferences = recentPrefs,
            userPreferences = userPrefs,
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider()
        )
        advanceUntilIdle()
        val readyEmpty = vmEmpty.uiState.value as DailyRecommendUiState.Ready
        assertEquals(2, readyEmpty.sources.size)
        assertTrue(readyEmpty.sources[0] is DailyRecommendSource.Today)
        assertTrue(readyEmpty.sources[1] is DailyRecommendSource.MyStyle)

        recentPrefs.recordStyle(1L, 10L, "流行")
        recentPrefs.recordStyle(1L, 11L, "摇滚")
        recentPrefs.recordStyle(2L, 20L, "治愈")

        val vmFull = DailyRecommendViewModel(
            homeRepository = FakeHomeRepo(),
            recentPreferences = recentPrefs,
            userPreferences = userPrefs,
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider()
        )
        advanceUntilIdle()
        val readyFull = vmFull.uiState.value as DailyRecommendUiState.Ready
        assertEquals(5, readyFull.sources.size)
        assertEquals(listOf("今日推荐", "我的风格", "治愈", "摇滚", "流行"), readyFull.sources.map { it.label })
    }

    @Test
    fun `pickStyle去重置顶并挤掉最旧且选中该风格`() = runTest(testDispatcher) {
        val userPrefs = loggedInPrefs()
        val recentPrefs = DailyStyleRecentPreferences(InMemoryPreferencesStore(), userPrefs)
        recentPrefs.recordStyle(1L, 10L, "流行")
        recentPrefs.recordStyle(1L, 11L, "摇滚")
        recentPrefs.recordStyle(2L, 20L, "治愈")

        val vm = DailyRecommendViewModel(
            homeRepository = FakeHomeRepo(),
            recentPreferences = recentPrefs,
            userPreferences = userPrefs,
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider(),
            debounceMs = 0L
        )
        advanceUntilIdle()

        // 选择新风格“国风”应挤掉最旧的“流行”
        vm.pickStyle(3L, 30L)
        advanceUntilIdle()
        val ready1 = vm.uiState.value as DailyRecommendUiState.Ready
        assertEquals(2, ready1.selectedSourceIndex)
        assertEquals(listOf("今日推荐", "我的风格", "国风", "治愈", "摇滚"), ready1.sources.map { it.label })

        // 再次选择已存在的“摇滚”应去重并置顶到下标 2
        vm.pickStyle(1L, 11L)
        advanceUntilIdle()
        val ready2 = vm.uiState.value as DailyRecommendUiState.Ready
        assertEquals(2, ready2.selectedSourceIndex)
        assertEquals(listOf("今日推荐", "我的风格", "摇滚", "国风", "治愈"), ready2.sources.map { it.label })
    }

    @Test
    fun `最近用过持久化按网易账号隔离`() = runTest(testDispatcher) {
        val userPrefs = UserPreferences(InMemoryPreferencesStore())
        val recentPrefs = DailyStyleRecentPreferences(InMemoryPreferencesStore(), userPrefs)

        userPrefs.upsertAccount(StoredAccount(uid = 100L, cookies = "u100", platform = MusicPlatform.NETEASE), activate = true)
        recentPrefs.recordStyle(1L, 10L, "流行")
        assertEquals(listOf("流行"), recentPrefs.recentStyles.first().map { it.tagName })

        userPrefs.upsertAccount(StoredAccount(uid = 200L, cookies = "u200", platform = MusicPlatform.NETEASE), activate = true)
        assertTrue(recentPrefs.recentStyles.first().isEmpty())
        recentPrefs.recordStyle(2L, 20L, "治愈")
        assertEquals(listOf("治愈"), recentPrefs.recentStyles.first().map { it.tagName })

        userPrefs.upsertAccount(StoredAccount(uid = 100L, cookies = "u100", platform = MusicPlatform.NETEASE), activate = true)
        assertEquals(listOf("流行"), recentPrefs.recentStyles.first().map { it.tagName })
    }

    @Test
    fun `切换防抖与最终保存且Today与MyStyle缓存命中行为正确`() = runTest(testDispatcher) {
        val userPrefs = loggedInPrefs()
        val recentPrefs = DailyStyleRecentPreferences(InMemoryPreferencesStore(), userPrefs)
        recentPrefs.recordStyle(1L, 10L, "流行")
        recentPrefs.recordStyle(2L, 20L, "治愈")

        var todayFetchCount = 0
        val savedCalls = mutableListOf<Pair<Long, List<Long>>>()
        val vm = DailyRecommendViewModel(
            homeRepository = FakeHomeRepo(
                todaySongs = {
                    todayFetchCount++
                    Result.success(defaultTodaySongs())
                },
                saveTags = { catId, tags ->
                    delay(50L)
                    savedCalls += catId to tags
                    Result.success(Unit)
                }
            ),
            recentPreferences = recentPrefs,
            userPreferences = userPrefs,
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider(),
            debounceMs = 400L
        )
        advanceUntilIdle()
        assertEquals(1, todayFetchCount)

        // 快速连续切换，防抖只触发最后一次（下标 3 -> 流行）
        vm.selectSource(2)
        advanceTimeBy(200L)
        vm.selectSource(3)
        advanceTimeBy(399L)
        assertTrue(savedCalls.isEmpty())

        advanceTimeBy(1L)
        advanceUntilIdle()
        assertEquals(listOf(1L to listOf(10L)), savedCalls)

        // 切回 Today（下标 0）：使用缓存，不重拉也不调用 save
        vm.selectSource(0)
        advanceUntilIdle()
        assertEquals(1, todayFetchCount)
        assertEquals(1, savedCalls.size)

        // 切回 MyStyle（下标 1）：缓存命中但服务端当前是“流行”，需补一次 save 原组合
        vm.selectSource(1)
        advanceUntilIdle()
        assertEquals(listOf(1L to listOf(10L), 1L to listOf(10L, 11L)), savedCalls)
    }

    @Test
    fun `历史模式开关与搜索过滤及理由优先级与dislike移除`() = runTest(testDispatcher) {
        val userPrefs = loggedInPrefs()
        val recentPrefs = DailyStyleRecentPreferences(InMemoryPreferencesStore(), userPrefs)
        val player = FakePlaybackController()

        val vm = DailyRecommendViewModel(
            homeRepository = FakeHomeRepo(),
            recentPreferences = recentPrefs,
            userPreferences = userPrefs,
            playerManager = player,
            resourceProvider = ResourceProvider(),
            debounceMs = 0L
        )
        advanceUntilIdle()

        // 理由映射：Today 有 reason 的显示 reason，无 reason 的为 null；MyStyle 无 reason 的兜底风格名
        val ready = vm.uiState.value as DailyRecommendUiState.Ready
        val todayState = ready.sourceStates["today"] as DailyRecommendSourceState.Success
        assertEquals("今日理由", todayState.items[0].reasonLabel)
        assertFalse(todayState.items[0].isStyleFallback)
        assertNull(todayState.items[1].reasonLabel)
        assertEquals(listOf("https://p/1.jpg", "https://p/2.jpg"), todayState.coverUrls)

        val myStyleState = ready.sourceStates["my_style"] as DailyRecommendSourceState.Success
        assertEquals("流行", myStyleState.items[0].reasonLabel)
        assertTrue(myStyleState.items[0].isStyleFallback)

        // 搜索过滤
        vm.searchStyles("国")
        val searched = vm.uiState.value as DailyRecommendUiState.Ready
        assertEquals(1, searched.filteredStyleCatalog.size)
        assertEquals("国风", searched.filteredStyleCatalog[0].tags[0].tagName)

        // dislike 从今日列表移除
        vm.dislike(1L)
        advanceUntilIdle()
        val afterDislike = (vm.uiState.value as DailyRecommendUiState.Ready)
            .sourceStates["today"] as DailyRecommendSourceState.Success
        assertEquals(listOf(2L), afterDislike.songs.map { it.id })

        // 历史开关与播放文案
        vm.openHistory("2026-11-29")
        advanceUntilIdle()
        val historyActive = vm.uiState.value as DailyRecommendUiState.Ready
        assertTrue(historyActive.historyState.isActive)
        assertEquals("2026-11-29", historyActive.historyState.activeDate)
        vm.play()
        assertEquals("历史日推 · 2026-11-29", player.lastPlayedContext)

        vm.closeHistory()
        val historyClosed = vm.uiState.value as DailyRecommendUiState.Ready
        assertFalse(historyClosed.historyState.isActive)
        vm.play()
        assertEquals("每日推荐", player.lastPlayedContext)
    }

    @Test
    fun `未登录返回LoginRequired且全部失败可retry`() = runTest(testDispatcher) {
        val recentPrefs = DailyStyleRecentPreferences(InMemoryPreferencesStore())
        val unauthVm = DailyRecommendViewModel(
            homeRepository = FakeHomeRepo(),
            recentPreferences = recentPrefs,
            userPreferences = UserPreferences(InMemoryPreferencesStore()),
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider()
        )
        advanceUntilIdle()
        assertEquals(DailyRecommendUiState.LoginRequired, unauthVm.uiState.value)

        var fail = true
        val loggedPrefs = loggedInPrefs()
        val retryVm = DailyRecommendViewModel(
            homeRepository = FakeHomeRepo(
                todaySongs = {
                    if (fail) Result.failure(AppError.BizError(500, "err")) else Result.success(defaultTodaySongs())
                },
                configs = {
                    if (fail) Result.failure(AppError.BizError(500, "err")) else Result.success(defaultConfigs())
                }
            ),
            recentPreferences = recentPrefs,
            userPreferences = loggedPrefs,
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider()
        )
        advanceUntilIdle()
        assertTrue(retryVm.uiState.value is DailyRecommendUiState.Error)

        fail = false
        retryVm.retry()
        advanceUntilIdle()
        assertTrue(retryVm.uiState.value is DailyRecommendUiState.Ready)
    }

    @Test
    fun `推荐理由轻文字按泛统计与个人品味区分色阶`() {
        assertEquals(DailyRecommendReasonTone.MUTED, resolveDailyRecommendReasonTone("超71%人播放"))
        assertEquals(DailyRecommendReasonTone.MUTED, resolveDailyRecommendReasonTone("超45%人收藏"))
        assertEquals(DailyRecommendReasonTone.MUTED, resolveDailyRecommendReasonTone("昨日上万播放"))
        assertEquals(DailyRecommendReasonTone.MUTED, resolveDailyRecommendReasonTone("万人喜欢"))

        assertEquals(DailyRecommendReasonTone.ACCENT, resolveDailyRecommendReasonTone("关注的人新歌"))
        assertEquals(DailyRecommendReasonTone.ACCENT, resolveDailyRecommendReasonTone("常听的二次元曲风"))
        assertEquals(DailyRecommendReasonTone.ACCENT, resolveDailyRecommendReasonTone("根据你喜欢的歌曲推荐"))
        assertEquals(
            DailyRecommendReasonTone.ACCENT,
            resolveDailyRecommendReasonTone("流行", isStyleFallback = true)
        )
    }

    companion object {
        private fun defaultTodaySongs() = listOf(
            DailySong(id = 1L, name = "今日A", al = Album(picUrl = "https://p/1.jpg"), reason = "今日理由"),
            DailySong(id = 2L, name = "今日B", al = Album(picUrl = "https://p/2.jpg"), reason = null)
        )

        private fun defaultConfigs() = listOf(
            DailySongCategory(1L, "曲风", listOf(DailySongTag(1L, 10L, "流行"), DailySongTag(1L, 11L, "摇滚"))),
            DailySongCategory(2L, "情绪", listOf(DailySongTag(2L, 20L, "治愈"))),
            DailySongCategory(3L, "主题", listOf(DailySongTag(3L, 30L, "国风")))
        )

        private fun defaultCategorySongs() = CategoryDailySongs(
            selectedCategory = DailySongCategory(
                categoryId = 1L,
                categoryName = "曲风",
                tags = listOf(DailySongTag(1L, 10L, "流行"), DailySongTag(1L, 11L, "摇滚"))
            ),
            dailySongs = listOf(DailySong(id = 101L, name = "风格曲目", al = Album(picUrl = "https://p/101.jpg")))
        )
    }
}
