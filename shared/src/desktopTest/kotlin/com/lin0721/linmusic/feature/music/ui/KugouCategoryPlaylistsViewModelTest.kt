package com.lin0721.linmusic.feature.music.ui

import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.UnifiedPlaylist
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRepository
import com.lin0721.linmusic.core.platform.repository.UnifiedDailySong
import com.lin0721.linmusic.core.platform.repository.UnifiedDiscoverFeed
import com.lin0721.linmusic.core.platform.repository.UnifiedDiscoverPlaylistPage
import com.lin0721.linmusic.core.platform.repository.UnifiedRank
import com.lin0721.linmusic.core.platform.repository.UnifiedRankTracksPage
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import com.lin0721.linmusic.feature.podcast.ui.testResourceProvider
import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KugouCategoryPlaylistsViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun samplePlaylist(id: String) = UnifiedPlaylist(
        id = PlaylistId.kugou(id),
        name = "歌单$id",
        coverUrl = "https://img/$id.jpg"
    )

    private class FakeDiscoverRepository : PlatformDiscoverRepository {
        val requests = mutableListOf<Pair<Int, Int>>() // categoryId to page
        var loader: suspend (categoryId: Int, page: Int) -> Result<UnifiedDiscoverPlaylistPage> =
            { _, page -> Result.success(UnifiedDiscoverPlaylistPage(emptyList(), page, false)) }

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
        ): Flow<Result<UnifiedDiscoverPlaylistPage>> = flow {
            requests += categoryId to page
            emit(loader(categoryId, page))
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
    ) = KugouCategoryPlaylistsViewModel(
        discoverRepository = repo,
        userPreferences = userPreferences,
        resourceProvider = testResourceProvider,
        kugouEnabledFlow = enabledFlow
    )

    @Test
    fun `加载分类歌单支持分页去重与失败后不自动重试`() = runTest {
        var failPage2 = true
        val repo = FakeDiscoverRepository().apply {
            loader = { _, page ->
                if (page == 1) {
                    Result.success(
                        UnifiedDiscoverPlaylistPage(
                            playlists = listOf(samplePlaylist("a"), samplePlaylist("b")),
                            page = 1,
                            hasMore = true
                        )
                    )
                } else if (failPage2) {
                    Result.failure(IllegalStateException("分页失败"))
                } else {
                    Result.success(
                        UnifiedDiscoverPlaylistPage(
                            playlists = listOf(samplePlaylist("b"), samplePlaylist("c")),
                            page = 2,
                            hasMore = false
                        )
                    )
                }
            }
        }
        val vm = createViewModel(repo)

        vm.load(587)
        // 同分类重复调用 load 不重复请求
        vm.load(587)
        assertEquals(listOf(587 to 1), repo.requests)

        val page1 = vm.uiState.value as KugouCategoryPlaylistsUiState.Success
        assertEquals(listOf("a", "b"), page1.playlists.map { it.id.rawId })
        assertTrue(page1.hasMore)

        // 第 2 页失败：保持已有列表、isLoadingMore 复位，且不自动重试
        vm.loadMore()
        val afterFail = vm.uiState.value as KugouCategoryPlaylistsUiState.Success
        assertEquals(listOf("a", "b"), afterFail.playlists.map { it.id.rawId })
        assertFalse(afterFail.isLoadingMore)
        assertEquals(listOf(587 to 1, 587 to 2), repo.requests)

        // 恢复后再次触底加载成功并去重
        failPage2 = false
        vm.loadMore()
        val page2 = vm.uiState.value as KugouCategoryPlaylistsUiState.Success
        assertEquals(listOf("a", "b", "c"), page2.playlists.map { it.id.rawId })
        assertEquals(2, page2.page)
        assertFalse(page2.hasMore)
    }

    @Test
    fun `切换分类取消过期请求并支持空态错误重试与平台开关`() = runTest {
        val store = InMemoryPreferencesStore()
        val userPrefs = UserPreferences(store)
        userPrefs.upsertPlatformAccount(
            StoredAccount(uid = 101L, nickname = "账号1", platform = MusicPlatform.KUGOU, platformUid = "101"),
            activate = true
        )
        val enabledFlow = MutableStateFlow(true)
        val staleDeferred = CompletableDeferred<Result<UnifiedDiscoverPlaylistPage>>()
        var fail660 = true
        var empty660 = false

        val repo = FakeDiscoverRepository().apply {
            loader = { categoryId, page ->
                when (categoryId) {
                    587 -> staleDeferred.await()
                    660 -> when {
                        fail660 -> Result.failure(IllegalStateException("请求失败"))
                        empty660 -> Result.success(UnifiedDiscoverPlaylistPage(emptyList(), page, false))
                        else -> Result.success(UnifiedDiscoverPlaylistPage(listOf(samplePlaylist("p660")), page, false))
                    }
                    else -> Result.success(UnifiedDiscoverPlaylistPage(listOf(samplePlaylist("other")), page, false))
                }
            }
        }
        val vm = createViewModel(repo, userPrefs, enabledFlow)

        vm.load(587)
        assertEquals(KugouCategoryPlaylistsUiState.Loading, vm.uiState.value)

        // 切换到 660，旧请求即便完成也不能覆盖状态
        vm.load(660)
        staleDeferred.complete(Result.success(UnifiedDiscoverPlaylistPage(listOf(samplePlaylist("stale")), 1, false)))
        assertTrue(vm.uiState.value is KugouCategoryPlaylistsUiState.Error)

        // 重试得到空态
        fail660 = false
        empty660 = true
        vm.retry()
        assertEquals(KugouCategoryPlaylistsUiState.Empty, vm.uiState.value)

        // 再重试得到正常列表
        empty660 = false
        vm.retry()
        val success = vm.uiState.value as KugouCategoryPlaylistsUiState.Success
        assertEquals(listOf("p660"), success.playlists.map { it.id.rawId })

        // 酷狗账号切换触发刷新
        userPrefs.upsertPlatformAccount(
            StoredAccount(uid = 202L, nickname = "账号2", platform = MusicPlatform.KUGOU, platformUid = "202"),
            activate = true
        )
        assertEquals(4, repo.requests.count { it.first == 660 })

        // 酷狗平台关闭 -> Disabled；重新开启 -> 自动刷新
        enabledFlow.value = false
        assertEquals(KugouCategoryPlaylistsUiState.Disabled, vm.uiState.value)

        enabledFlow.value = true
        assertTrue(vm.uiState.value is KugouCategoryPlaylistsUiState.Success)
        assertEquals(5, repo.requests.count { it.first == 660 })
    }
}
