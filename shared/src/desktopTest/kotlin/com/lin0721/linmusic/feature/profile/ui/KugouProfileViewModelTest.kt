package com.lin0721.linmusic.feature.profile.ui

import com.lin0721.linmusic.core.auth.PlatformAuthProvider
import com.lin0721.linmusic.core.auth.PlatformAuthResult
import com.lin0721.linmusic.core.auth.PlatformQrKey
import com.lin0721.linmusic.core.auth.PlatformQrPollResult
import com.lin0721.linmusic.core.auth.PlatformUserDetail
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRepository
import com.lin0721.linmusic.core.platform.repository.UnifiedCollectedAlbum
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.platform.repository.UnifiedUserRecordTrack
import com.lin0721.linmusic.core.platform.repository.UnifiedUserSubcount
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KugouProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun kugouAccount(uid: String, nickname: String = "酷狗用户$uid"): StoredAccount = StoredAccount(
        uid = uid.toLongOrNull() ?: 0L,
        nickname = nickname,
        avatarUrl = "https://imge.kugou.com/$uid.jpg",
        platform = MusicPlatform.KUGOU,
        platformUid = uid,
        vipLabel = "酷狗 VIP"
    )

    private fun samplePlaylist(id: String, name: String): UnifiedUserPlaylist = UnifiedUserPlaylist(
        id = PlaylistId.kugou(id),
        name = name,
        coverUrl = "https://imge.kugou.com/pl_$id.jpg",
        trackCount = 12
    )

    @Test
    fun loadSuccessPopulatesDetailAndPlaylists() = runTest {
        val prefs = UserPreferences(InMemoryPreferencesStore())
        val account = kugouAccount("1001", "旧昵称")
        prefs.upsertPlatformAccount(account, activate = true)

        val authProvider = FakeKugouProfileAuthProvider {
            Result.success(
                PlatformUserDetail(
                    accountId = account.accountId,
                    nickname = "新昵称",
                    avatarUrl = "https://imge.kugou.com/new.jpg",
                    vipLabel = "酷狗 VIP",
                    isVip = true,
                    extra = mapOf("signature" to "你好酷狗")
                )
            )
        }
        val libraryRepo = FakeKugouProfileLibraryRepository {
            flowOf(Result.success(listOf(samplePlaylist("p1", "我喜欢"))))
        }

        val vm = KugouProfileViewModel(prefs, authProvider, libraryRepo)
        advanceUntilIdle()

        val state = vm.uiState.value as KugouProfileUiState.Success
        assertEquals("新昵称", state.userInfo.nickname)
        assertEquals("https://imge.kugou.com/new.jpg", state.userInfo.avatarUrl)
        assertEquals("酷狗 VIP", state.userInfo.vipLabel)
        assertEquals("你好酷狗", state.userInfo.signature)
        assertEquals(1, state.playlists.size)
        assertEquals("kugou:p1", state.playlists.first().id.canonical)
    }

    @Test
    fun playlistsFailureEntersErrorAndRetryRecovers() = runTest {
        val prefs = UserPreferences(InMemoryPreferencesStore())
        val account = kugouAccount("1002")
        prefs.upsertPlatformAccount(account, activate = true)

        var shouldFail = true
        val authProvider = FakeKugouProfileAuthProvider {
            Result.success(PlatformUserDetail(accountId = account.accountId, nickname = "酷狗用户1002"))
        }
        val libraryRepo = FakeKugouProfileLibraryRepository {
            if (shouldFail) {
                flowOf(Result.failure(IllegalStateException("歌单拉取失败")))
            } else {
                flowOf(Result.success(listOf(samplePlaylist("p2", "收藏歌单"))))
            }
        }

        val vm = KugouProfileViewModel(prefs, authProvider, libraryRepo)
        advanceUntilIdle()

        val errorState = vm.uiState.value as KugouProfileUiState.Error
        assertEquals("歌单拉取失败", errorState.message)

        shouldFail = false
        vm.retry()
        advanceUntilIdle()

        val successState = vm.uiState.value as KugouProfileUiState.Success
        assertEquals(1, successState.playlists.size)
        assertEquals("收藏歌单", successState.playlists.first().name)
    }

    @Test
    fun detailFailureStillDisplaysPlaylists() = runTest {
        val prefs = UserPreferences(InMemoryPreferencesStore())
        val account = kugouAccount("1003", "本地昵称")
        prefs.upsertPlatformAccount(account, activate = true)

        val authProvider = FakeKugouProfileAuthProvider {
            Result.failure(IllegalStateException("签名获取失败"))
        }
        val libraryRepo = FakeKugouProfileLibraryRepository {
            flowOf(Result.success(listOf(samplePlaylist("p3", "自建歌单"))))
        }

        val vm = KugouProfileViewModel(prefs, authProvider, libraryRepo)
        advanceUntilIdle()

        val state = vm.uiState.value as KugouProfileUiState.Success
        assertEquals("本地昵称", state.userInfo.nickname)
        assertEquals("https://imge.kugou.com/1003.jpg", state.userInfo.avatarUrl)
        assertEquals("", state.userInfo.signature)
        assertEquals(1, state.playlists.size)
    }

    @Test
    fun noAccountEmitsNoAccountState() = runTest {
        val prefs = UserPreferences(InMemoryPreferencesStore())
        val authProvider = FakeKugouProfileAuthProvider { Result.failure(AssertionError("should not be called")) }
        val libraryRepo = FakeKugouProfileLibraryRepository { flowOf(Result.success(emptyList())) }

        val vm = KugouProfileViewModel(prefs, authProvider, libraryRepo)
        advanceUntilIdle()

        assertTrue(vm.uiState.value is KugouProfileUiState.NoAccount)
    }

    @Test
    fun switchingAccountDiscardsStaleDataAndLoadsNewAccount() = runTest {
        val prefs = UserPreferences(InMemoryPreferencesStore())
        val accountA = kugouAccount("2001", "账号A")
        val accountB = kugouAccount("2002", "账号B")
        prefs.upsertPlatformAccount(accountA, activate = true)
        prefs.upsertPlatformAccount(accountB, activate = false)

        val accountAGate = CompletableDeferred<Unit>()
        val authProvider = FakeKugouProfileAuthProvider { account ->
            if (account.effectivePlatformUid == "2001") {
                accountAGate.await()
            }
            Result.success(
                PlatformUserDetail(
                    accountId = account.accountId,
                    nickname = account.nickname,
                    avatarUrl = account.avatarUrl,
                    extra = mapOf("signature" to "签名-${account.effectivePlatformUid}")
                )
            )
        }
        val libraryRepo = FakeKugouProfileLibraryRepository { accountId ->
            flow {
                if (accountId.rawId == "2001") {
                    accountAGate.await()
                    emit(Result.success(listOf(samplePlaylist("old", "旧账号歌单"))))
                } else {
                    emit(Result.success(listOf(samplePlaylist("new", "新账号歌单"))))
                }
            }
        }

        val vm = KugouProfileViewModel(prefs, authProvider, libraryRepo)
        runCurrent()
        assertTrue(vm.uiState.value is KugouProfileUiState.Loading)

        prefs.switchPlatformAccount(accountB.accountId)
        advanceUntilIdle()
        accountAGate.complete(Unit)
        advanceUntilIdle()

        val state = vm.uiState.value as KugouProfileUiState.Success
        assertEquals(accountB.accountId, state.userInfo.accountId)
        assertEquals("账号B", state.userInfo.nickname)
        assertEquals("签名-2002", state.userInfo.signature)
        assertEquals(listOf("kugou:new"), state.playlists.map { it.id.canonical })
    }

    private class FakeKugouProfileAuthProvider(
        private val onFetchDetail: suspend (StoredAccount) -> Result<PlatformUserDetail>
    ) : PlatformAuthProvider {
        override val platform: MusicPlatform = MusicPlatform.KUGOU
        override suspend fun createQrLogin(): Result<PlatformQrKey> = error("unused")
        override suspend fun pollQrLogin(key: String): Result<PlatformQrPollResult> = error("unused")
        override suspend fun sendPhoneCaptcha(mobile: String): Result<Unit> = error("unused")
        override suspend fun loginByPhone(mobile: String, code: String, userid: String?): Result<PlatformAuthResult> = error("unused")
        override suspend fun refreshSession(account: StoredAccount): Result<PlatformAuthResult> = error("unused")
        override suspend fun fetchUserDetail(account: StoredAccount): Result<PlatformUserDetail> = onFetchDetail(account)
    }

    private class FakeKugouProfileLibraryRepository(
        private val onGetUserPlaylists: (AccountId) -> Flow<Result<List<UnifiedUserPlaylist>>>
    ) : PlatformLibraryRepository {
        override fun getUserPlaylists(accountId: AccountId, limit: Int): Flow<Result<List<UnifiedUserPlaylist>>> =
            onGetUserPlaylists(accountId)

        override fun getFavoriteArtists(platform: MusicPlatform): Flow<Result<List<UnifiedArtist>>> = error("unused")
        override fun getCollectedAlbums(platform: MusicPlatform, limit: Int): Flow<Result<List<UnifiedCollectedAlbum>>> = error("unused")
        override fun getUserRecord(accountId: AccountId, type: Int): Flow<Result<List<UnifiedUserRecordTrack>>> = error("unused")
        override fun getUserSubcount(platform: MusicPlatform): Flow<Result<UnifiedUserSubcount>> = error("unused")
        override fun updatePlaylistOrder(platform: MusicPlatform, playlistIds: List<PlaylistId>): Flow<Result<Unit>> = error("unused")
        override fun setPlaylistTop(playlistId: PlaylistId, top: Boolean): Flow<Result<Unit>> = error("unused")
    }
}
