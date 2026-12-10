package com.lin0721.linmusic.feature.music.ui

import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRepository
import com.lin0721.linmusic.core.platform.repository.UnifiedDailySong
import com.lin0721.linmusic.core.platform.repository.UnifiedDiscoverFeed
import com.lin0721.linmusic.core.platform.repository.UnifiedDiscoverPlaylistPage
import com.lin0721.linmusic.core.platform.repository.UnifiedPlaylistTag
import com.lin0721.linmusic.core.platform.repository.UnifiedRank
import com.lin0721.linmusic.core.platform.repository.UnifiedRankTracksPage
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import com.lin0721.linmusic.feature.podcast.ui.testResourceProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KugouMusicViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun sampleTags(): List<UnifiedPlaylistTag> = listOf(
        UnifiedPlaylistTag(
            id = 5,
            name = "场景",
            children = listOf(
                UnifiedPlaylistTag(id = 587, name = "学习"),
                UnifiedPlaylistTag(id = 660, name = "工作")
            )
        ),
        UnifiedPlaylistTag(
            id = 1,
            name = "主题",
            children = listOf(
                UnifiedPlaylistTag(id = 1084, name = "精选"),
                UnifiedPlaylistTag(id = 12, name = "经典")
            )
        )
    )

    private class FakeDiscoverRepository : PlatformDiscoverRepository {
        var tagsCallCount = 0
        var tagsLoader: suspend () -> Result<List<UnifiedPlaylistTag>> = { Result.success(emptyList()) }

        override fun getDailyRecommendSongs(platform: MusicPlatform): Flow<Result<List<UnifiedDailySong>>> =
            flowOf(Result.success(emptyList()))

        override fun getPersonalFmSongs(platform: MusicPlatform, mode: PersonalFmMode): Flow<Result<List<UnifiedTrack>>> =
            flowOf(Result.success(emptyList()))

        override fun trashFmSong(platform: MusicPlatform, track: UnifiedTrack, playedSeconds: Long): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))

        override fun getRecommendedPlaylists(
            platform: MusicPlatform,
            page: Int,
            pageSize: Int,
            categoryId: Int,
            sort: Int
        ): Flow<Result<UnifiedDiscoverPlaylistPage>> =
            flowOf(Result.success(UnifiedDiscoverPlaylistPage(emptyList())))

        override fun getPlaylistTags(platform: MusicPlatform): Flow<Result<List<UnifiedPlaylistTag>>> = flow {
            tagsCallCount += 1
            emit(tagsLoader())
        }

        override fun getRankList(platform: MusicPlatform): Flow<Result<List<UnifiedRank>>> =
            flowOf(Result.success(emptyList()))

        override fun getRankTracks(rank: UnifiedRank, page: Int, pageSize: Int): Flow<Result<UnifiedRankTracksPage>> =
            flowOf(Result.failure(UnsupportedOperationException()))

        override fun getDiscoverFeed(platform: MusicPlatform, refresh: Boolean): Flow<Result<UnifiedDiscoverFeed>> =
            flowOf(Result.failure(UnsupportedOperationException()))
    }

    private fun createViewModel(
        repo: FakeDiscoverRepository,
        userPreferences: UserPreferences = UserPreferences(InMemoryPreferencesStore()),
        enabledFlow: Flow<Boolean>? = null
    ) = KugouMusicViewModel(
        discoverRepository = repo,
        userPreferences = userPreferences,
        resourceProvider = testResourceProvider,
        kugouEnabledFlow = enabledFlow
    )

    @Test
    fun `切到音乐标签才加载并支持一级分类切换`() = runTest {
        val repo = FakeDiscoverRepository().apply {
            tagsLoader = { Result.success(sampleTags()) }
        }
        val vm = createViewModel(repo)

        assertEquals(0, repo.tagsCallCount)

        vm.loadIfNeeded()
        vm.loadIfNeeded()

        assertEquals(1, repo.tagsCallCount)
        val initial = vm.uiState.value as KugouMusicUiState.Success
        assertEquals(5, initial.selectedCategoryId)

        vm.selectCategory(1)
        val switched = vm.uiState.value as KugouMusicUiState.Success
        assertEquals(1, switched.selectedCategoryId)

        // 不存在的分类 id 不应改变选中态
        vm.selectCategory(9999)
        assertEquals(1, (vm.uiState.value as KugouMusicUiState.Success).selectedCategoryId)
    }

    @Test
    fun `分类为空和分类接口失败可正确切换状态与重试`() = runTest {
        var failTags = true
        var returnEmpty = false
        val repo = FakeDiscoverRepository().apply {
            tagsLoader = {
                when {
                    failTags -> Result.failure(IllegalStateException("分类拉取失败"))
                    returnEmpty -> Result.success(emptyList())
                    else -> Result.success(sampleTags())
                }
            }
        }
        val vm = createViewModel(repo)
        vm.loadIfNeeded()

        assertTrue(vm.uiState.value is KugouMusicUiState.Error)

        failTags = false
        returnEmpty = true
        vm.loadCategories()
        assertEquals(KugouMusicUiState.Empty, vm.uiState.value)

        returnEmpty = false
        vm.loadCategories()
        assertTrue(vm.uiState.value is KugouMusicUiState.Success)
    }

    @Test
    fun `酷狗账号切换仅在激活后刷新且平台关闭时进入禁用态`() = runTest {
        val store = InMemoryPreferencesStore()
        val userPrefs = UserPreferences(store)
        userPrefs.upsertPlatformAccount(
            StoredAccount(uid = 101L, nickname = "账号1", platform = MusicPlatform.KUGOU, platformUid = "101"),
            activate = true
        )
        val enabledFlow = MutableStateFlow(true)
        val repo = FakeDiscoverRepository().apply {
            tagsLoader = { Result.success(sampleTags()) }
        }
        val vm = createViewModel(repo, userPrefs, enabledFlow)

        // 未激活前切换账号不触发加载
        userPrefs.upsertPlatformAccount(
            StoredAccount(uid = 202L, nickname = "账号2", platform = MusicPlatform.KUGOU, platformUid = "202"),
            activate = true
        )
        assertEquals(0, repo.tagsCallCount)

        // 激活后切换账号自动刷新
        vm.loadIfNeeded()
        assertEquals(1, repo.tagsCallCount)

        userPrefs.upsertPlatformAccount(
            StoredAccount(uid = 303L, nickname = "账号3", platform = MusicPlatform.KUGOU, platformUid = "303"),
            activate = true
        )
        assertEquals(2, repo.tagsCallCount)

        // 酷狗平台关闭 -> Disabled，重新开启 -> 自动刷新
        enabledFlow.value = false
        assertEquals(KugouMusicUiState.Disabled, vm.uiState.value)

        enabledFlow.value = true
        assertEquals(3, repo.tagsCallCount)
        assertTrue(vm.uiState.value is KugouMusicUiState.Success)
    }
}
