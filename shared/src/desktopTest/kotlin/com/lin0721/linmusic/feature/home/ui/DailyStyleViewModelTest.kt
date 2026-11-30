package com.lin0721.linmusic.feature.home.ui

import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.network.AppError
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.home.data.DailySong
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DailyStyleViewModelTest {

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
        private val configs: suspend () -> Result<List<DailySongCategory>> = { Result.success(defaultConfigs()) },
        private val categorySongs: suspend () -> Result<CategoryDailySongs> = { Result.success(defaultCategorySongs()) },
        private val saveTags: suspend (Long, List<Long>) -> Result<Unit> = { _, _ -> Result.success(Unit) }
    ) : HomeRepository {
        override fun getHomeBlockPage(refresh: Boolean, cursor: String) =
            flowOf(Result.success(HomeBlockPage(emptyList(), null, false)))
        override fun getPersonalizedPlaylists() = flowOf(Result.success(PersonalizedData()))
        override fun getToplistDetail() = flowOf(Result.success(emptyList<ToplistInfo>()))
        override fun getDailyRecommendSongs() = flowOf(Result.success(emptyList<DailySong>()))
        override fun dislikeDailySong(songId: Long) = flowOf(Result.success(Unit))
        override fun getHistoryRecommendDates() = flowOf(Result.success(emptyList<String>()))
        override fun getHistoryRecommendDetail(date: String) = flowOf(Result.success(emptyList<DailySong>()))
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

    private suspend fun loggedInPrefs(): UserPreferences = UserPreferences(InMemoryPreferencesStore()).apply {
        upsertAccount(StoredAccount(uid = 1L, cookies = "MUSIC_U=ok", platform = MusicPlatform.NETEASE), activate = true)
    }

    @Test
    fun `页序列构造包含第0页我的风格与全部单标签页及类别起止下标`() = runTest(testDispatcher) {
        val vm = DailyStyleViewModel(
            homeRepository = FakeHomeRepo(),
            userPreferences = loggedInPrefs(),
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider()
        )
        advanceUntilIdle()

        val ready = vm.uiState.value as DailyStyleUiState.Ready
        assertEquals(4, ready.pages.size)
        assertTrue(ready.pages[0].isMyStyle)
        assertEquals(listOf(10L, 11L), ready.pages[0].tagIds)
        assertEquals("流行", ready.pages[1].title)
        assertEquals(1, ready.pages[1].categoryStartIndex)
        assertEquals("摇滚", ready.pages[2].title)
        assertEquals(1, ready.pages[2].categoryStartIndex)
        assertEquals("治愈", ready.pages[3].title)
        assertEquals(3, ready.pages[3].categoryStartIndex)

        assertEquals(2, ready.categories.size)
        assertEquals(1..2, ready.categories[0].startPageIndex..ready.categories[0].endPageIndex)
        assertEquals(3..3, ready.categories[1].startPageIndex..ready.categories[1].endPageIndex)
    }

    @Test
    fun `防抖只触发最后一次切页保存与拉取`() = runTest(testDispatcher) {
        val savedCalls = mutableListOf<Pair<Long, List<Long>>>()
        val vm = DailyStyleViewModel(
            homeRepository = FakeHomeRepo(
                saveTags = { catId, tags ->
                    savedCalls += catId to tags
                    Result.success(Unit)
                }
            ),
            userPreferences = loggedInPrefs(),
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider(),
            debounceMs = 600L
        )
        advanceUntilIdle()

        vm.onPageSettled(1)
        advanceTimeBy(300L)
        vm.onPageSettled(2)
        advanceTimeBy(300L)
        vm.onPageSettled(3)
        advanceTimeBy(599L)
        assertTrue(savedCalls.isEmpty())

        advanceTimeBy(1L)
        advanceUntilIdle()
        assertEquals(listOf(2L to listOf(20L)), savedCalls)
    }

    @Test
    fun `缓存命中但中途切换过页面时回滑第0页需补save但不重拉歌曲`() = runTest(testDispatcher) {
        val savedCalls = mutableListOf<Pair<Long, List<Long>>>()
        var songsFetchCount = 0
        val vm = DailyStyleViewModel(
            homeRepository = FakeHomeRepo(
                categorySongs = {
                    songsFetchCount++
                    Result.success(defaultCategorySongs())
                },
                saveTags = { catId, tags ->
                    savedCalls += catId to tags
                    Result.success(Unit)
                }
            ),
            userPreferences = loggedInPrefs(),
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider(),
            debounceMs = 100L
        )
        advanceUntilIdle()
        assertEquals(1, songsFetchCount)

        // 切到第 1 页：save(1, [10]) + 拉列表
        vm.onPageSettled(1)
        advanceUntilIdle()
        assertEquals(2, songsFetchCount)
        assertEquals(listOf(1L to listOf(10L)), savedCalls)

        // 回滑第 0 页：缓存命中，只补一次 save 原组合 (1, [10, 11])，不重拉列表
        vm.onPageSettled(0)
        advanceUntilIdle()
        assertEquals(2, songsFetchCount)
        assertEquals(listOf(1L to listOf(10L), 1L to listOf(10L, 11L)), savedCalls)
    }

    @Test
    fun `连续切页时慢请求被取消且最终保存的是最后一页`() = runTest(testDispatcher) {
        val savedCalls = mutableListOf<Pair<Long, List<Long>>>()
        val vm = DailyStyleViewModel(
            homeRepository = FakeHomeRepo(
                saveTags = { catId, tags ->
                    delay(500L)
                    savedCalls += catId to tags
                    Result.success(Unit)
                }
            ),
            userPreferences = loggedInPrefs(),
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider(),
            debounceMs = 100L
        )
        advanceUntilIdle()

        vm.onPageSettled(1)
        advanceTimeBy(150L) // 第 1 页进入 save 挂起中
        vm.onPageSettled(3)
        advanceUntilIdle()

        assertEquals(2L to listOf(20L), savedCalls.last())
        val ready = vm.uiState.value as DailyStyleUiState.Ready
        assertTrue(ready.pageStates[3] is DailyStylePageContentState.Success)
    }

    @Test
    fun `未登录不发保存请求且配置失败可重试`() = runTest(testDispatcher) {
        var saveCount = 0
        val unauthVm = DailyStyleViewModel(
            homeRepository = FakeHomeRepo(saveTags = { _, _ -> saveCount++; Result.success(Unit) }),
            userPreferences = UserPreferences(InMemoryPreferencesStore()),
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider()
        )
        advanceUntilIdle()
        assertEquals(DailyStyleUiState.LoginRequired, unauthVm.uiState.value)
        unauthVm.onPageSettled(1)
        advanceUntilIdle()
        assertEquals(0, saveCount)

        var shouldFail = true
        val retryVm = DailyStyleViewModel(
            homeRepository = FakeHomeRepo(
                configs = {
                    if (shouldFail) Result.failure(AppError.BizError(500, "网络异常"))
                    else Result.success(defaultConfigs())
                }
            ),
            userPreferences = loggedInPrefs(),
            playerManager = FakePlaybackController(),
            resourceProvider = ResourceProvider()
        )
        advanceUntilIdle()
        assertTrue(retryVm.uiState.value is DailyStyleUiState.Error)

        shouldFail = false
        retryVm.retry()
        advanceUntilIdle()
        assertTrue(retryVm.uiState.value is DailyStyleUiState.Ready)
    }

    @Test
    fun `播放与加队列使用当前页歌曲与风格来源文案`() = runTest(testDispatcher) {
        val player = FakePlaybackController()
        val vm = DailyStyleViewModel(
            homeRepository = FakeHomeRepo(),
            userPreferences = loggedInPrefs(),
            playerManager = player,
            resourceProvider = ResourceProvider(),
            debounceMs = 0L
        )
        advanceUntilIdle()

        vm.onPageSettled(1)
        advanceUntilIdle()
        vm.playPage(1)
        vm.addPageToQueue(1)
        vm.playNextPage(1)

        assertEquals("风格日推 · 流行", player.lastPlayedContext)
        assertEquals(listOf(101L), player.lastPlayedItems.map { it.songId })
        assertEquals(listOf(101L), player.lastAppended.map { it.songId })
        assertEquals(listOf(101L), player.lastAddedNext.map { it.songId })
    }

    companion object {
        private fun defaultConfigs() = listOf(
            DailySongCategory(
                categoryId = 1L,
                categoryName = "曲风",
                tags = listOf(
                    DailySongTag(1L, 10L, "流行"),
                    DailySongTag(1L, 11L, "摇滚")
                )
            ),
            DailySongCategory(
                categoryId = 2L,
                categoryName = "情绪",
                tags = listOf(
                    DailySongTag(2L, 20L, "治愈")
                )
            )
        )

        private fun defaultCategorySongs() = CategoryDailySongs(
            selectedCategory = DailySongCategory(
                categoryId = 1L,
                categoryName = "曲风",
                tags = listOf(
                    DailySongTag(1L, 10L, "流行"),
                    DailySongTag(1L, 11L, "摇滚")
                )
            ),
            dailySongs = listOf(DailySong(id = 101L, name = "风格曲目")),
            videoUrl = "https://v.example/style.mp4"
        )
    }
}
