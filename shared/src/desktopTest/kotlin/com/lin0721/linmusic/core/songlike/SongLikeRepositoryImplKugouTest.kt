package com.lin0721.linmusic.core.songlike

import com.lin0721.linmusic.core.auth.AccountEvents
import com.lin0721.linmusic.core.auth.AccountSwitchReason
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.kugou.KugouConfig
import com.lin0721.linmusic.core.kugou.KugouDeviceStore
import com.lin0721.linmusic.core.kugou.KugouGatewayClient
import com.lin0721.linmusic.core.kugou.KugouLikeService
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.toDeterministicLegacyId
import com.lin0721.linmusic.core.platform.toUnified
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.playlistexternal.ExternalSongLikes
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalTrackStore
import com.lin0721.linmusic.core.playlistexternal.likedExternalKey
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SongLikeRepositoryImplKugouTest {

    private lateinit var store: InMemoryPreferencesStore
    private lateinit var userPreferences: UserPreferences
    private lateinit var scope: CoroutineScope

    private class FakeSongLikeApi : SongLikeApi {
        var likedIds = listOf(101L)
        var likeCalls = 0
        var likeGateById: MutableMap<Long, CompletableDeferred<LikeSongResponse>> = mutableMapOf()
        override suspend fun likeSong(body: LikeSongRequest): LikeSongResponse {
            likeCalls++
            likeGateById[body.trackId]?.let { return it.await() }
            return LikeSongResponse(code = 200)
        }
        override suspend fun getLikedSongIds(body: LikeSongListRequest) = LikeSongListResponse(code = 200, ids = likedIds)
    }

    private class FakeKugouLikeService(
        userPreferences: UserPreferences
    ) : KugouLikeService(
        gatewayClient = KugouGatewayClient(
            config = KugouConfig(),
            deviceStore = KugouDeviceStore(InMemoryPreferencesStore()),
            userPreferences = userPreferences
        ),
        userPreferences = userPreferences
    ) {
        var likeListIdValue = 10001L
        var likedMap: MutableMap<String, Long> = linkedMapOf("hash_synced" to 11L)
        var shouldFailLike = false
        var shouldFailSync = false
        var fetchCalls = 0
        var likeCalls = 0
        var clearCacheCount = 0
        var likeGateByHash: MutableMap<String, CompletableDeferred<Result<Unit>>> = mutableMapOf()

        override fun clearCache() {
            clearCacheCount++
        }

        override suspend fun likeListId(): Result<Long> {
            if (shouldFailSync) return Result.failure(IllegalStateException("获取我喜欢歌单失败"))
            return Result.success(likeListIdValue)
        }

        override suspend fun fetchLikedTrackMap(): Result<Map<String, Long>> {
            fetchCalls++
            if (shouldFailSync) return Result.failure(IllegalStateException("同步失败"))
            return Result.success(likedMap.toMap())
        }

        override suspend fun likeTrack(
            trackName: String,
            hash: String,
            albumId: String?,
            mixSongId: Long?
        ): Result<Unit> {
            likeCalls++
            val key = hash.lowercase()
            likeGateByHash[key]?.let { return it.await() }
            if (shouldFailLike) return Result.failure(IllegalStateException("云端收藏失败"))
            likedMap[key] = 99L
            return Result.success(Unit)
        }

        override suspend fun unlikeTrack(hash: String): Result<Unit> {
            if (shouldFailLike) return Result.failure(IllegalStateException("云端取消失败"))
            likedMap.remove(hash.lowercase())
            return Result.success(Unit)
        }
    }

    @Before
    fun setUp() {
        store = InMemoryPreferencesStore()
        userPreferences = UserPreferences(store)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    private suspend fun loginNetease(uid: Long = 1001L, setCurrent: Boolean = false) {
        userPreferences.upsertPlatformAccount(
            StoredAccount(
                uid = uid,
                nickname = "网易测试",
                platform = MusicPlatform.NETEASE,
                platformUid = uid.toString()
            ),
            activate = true
        )
        if (setCurrent) {
            userPreferences.setCurrentPlatform(MusicPlatform.NETEASE)
        }
    }

    private suspend fun loginKugou(uid: Long = 889900L, setCurrent: Boolean = true) {
        userPreferences.upsertPlatformAccount(
            StoredAccount(
                uid = uid,
                nickname = "酷狗测试",
                platform = MusicPlatform.KUGOU,
                platformUid = uid.toString(),
                credentials = mapOf("userid" to uid.toString(), "token" to "token_$uid")
            ),
            activate = true
        )
        if (setCurrent) {
            userPreferences.setCurrentPlatform(MusicPlatform.KUGOU)
        }
    }

    @Test
    fun `酷狗为主平台时仅展示酷狗红心，切到网易才看到网易红心，失败时回滚`() = runBlocking {
        loginNetease(1L)
        loginKugou()
        val kugouService = FakeKugouLikeService(userPreferences)
        val repo = SongLikeRepositoryImpl(
            apiService = FakeSongLikeApi(),
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences
        )

        repo.getLikedSongIds(1L).first()
        val synced = repo.syncKugouLikedTracks().first().getOrThrow()
        assertEquals(setOf(TrackId.kugou("hash_synced")), synced)
        assertEquals(setOf(TrackId.kugou("hash_synced")), repo.likedTrackIds.value)
        assertFalse(101L in repo.likedSongIds.value)

        // 乐观收藏成功
        val newTrack = TrackId.kugou("HASH_NEW")
        val legacyId = -501L
        val addRes = repo.likeTrack(
            trackId = newTrack,
            like = true,
            title = "新歌",
            kugouMeta = KugouTrackMeta(hash = "hash_new", albumId = "12", mixSongId = 34L),
            legacyExternalId = legacyId
        ).first()
        assertTrue(addRes.isSuccess)
        assertTrue(newTrack in repo.likedTrackIds.value)
        assertTrue(legacyId in repo.likedSongIds.value)

        // 取消收藏失败时自动回滚
        kugouService.shouldFailLike = true
        val failRes = repo.likeTrack(newTrack, like = false, legacyExternalId = legacyId).first()
        assertTrue(failRes.isFailure)
        assertTrue(newTrack in repo.likedTrackIds.value)
        assertTrue(legacyId in repo.likedSongIds.value)

        // 切回网易后仅展示网易红心
        userPreferences.setCurrentPlatform(MusicPlatform.NETEASE)
        delay(50)
        assertEquals(setOf(TrackId.netease(101L)), repo.likedTrackIds.value)
        assertTrue(101L in repo.likedSongIds.value)
        assertFalse(legacyId in repo.likedSongIds.value)
    }

    @Test
    fun `酷狗退出账号时清空云端红心缓存与状态`() = runBlocking {
        loginKugou()
        val kugouService = FakeKugouLikeService(userPreferences)
        val repo = SongLikeRepositoryImpl(
            apiService = FakeSongLikeApi(),
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences
        )
        repo.syncKugouLikedTracks().first()
        assertTrue(TrackId.kugou("hash_synced") in repo.likedTrackIds.value)

        userPreferences.removePlatformAccount(AccountId.kugou("889900"))
        AccountEvents.notifyPlatformSwitched(
            platform = MusicPlatform.KUGOU,
            previousAccountId = AccountId.kugou("889900"),
            currentAccountId = null,
            reason = AccountSwitchReason.LOGGED_OUT
        )
        delay(50)

        assertTrue(kugouService.clearCacheCount >= 1)
        assertFalse(TrackId.kugou("hash_synced") in repo.likedTrackIds.value)
    }

    @Test
    fun `切换酷狗账号即使新号同步失败也先清空旧号红心不串号`() = runBlocking {
        loginKugou(889900L)
        val kugouService = FakeKugouLikeService(userPreferences)
        val repo = SongLikeRepositoryImpl(
            apiService = FakeSongLikeApi(),
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences
        )
        repo.syncKugouLikedTracks().first()
        val trackA = TrackId.kugou("hash_a")
        repo.likeTrack(trackA, like = true, legacyExternalId = -701L).first()
        assertTrue(TrackId.kugou("hash_synced") in repo.likedTrackIds.value)
        assertTrue(trackA in repo.likedTrackIds.value)
        assertTrue(-701L in repo.likedSongIds.value)

        // 切到账号 B，同时模拟首次同步网络失败
        loginKugou(990011L)
        kugouService.shouldFailSync = true
        AccountEvents.notifyPlatformSwitched(
            platform = MusicPlatform.KUGOU,
            previousAccountId = AccountId.kugou("889900"),
            currentAccountId = AccountId.kugou("990011"),
            reason = AccountSwitchReason.SWITCHED
        )
        delay(50)

        assertFalse(TrackId.kugou("hash_synced") in repo.likedTrackIds.value)
        assertFalse(trackA in repo.likedTrackIds.value)
        assertFalse(-701L in repo.likedSongIds.value)
    }

    @Test
    fun `酷狗与网易红心并发修改时失败回滚仅还原目标单曲不覆盖在途变更`() = runBlocking {
        loginNetease(1L)
        loginKugou()
        val api = FakeSongLikeApi()
        val kugouService = FakeKugouLikeService(userPreferences)
        val repo = SongLikeRepositoryImpl(
            apiService = api,
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences
        )

        // 1. 酷狗并发：hash_1 在途挂起，hash_2 先成功，随后 hash_1 失败回滚，hash_2 应保留
        val kgGate = CompletableDeferred<Result<Unit>>()
        kugouService.likeGateByHash["hash_1"] = kgGate
        val kgTrack1 = TrackId.kugou("hash_1")
        val kgTrack2 = TrackId.kugou("hash_2")
        val pendingKg1 = async { repo.likeTrack(kgTrack1, like = true, legacyExternalId = -801L).first() }
        val resKg2 = repo.likeTrack(kgTrack2, like = true, legacyExternalId = -802L).first()
        assertTrue(resKg2.isSuccess)
        kgGate.complete(Result.failure(IllegalStateException("失败")))
        assertTrue(pendingKg1.await().isFailure)

        assertFalse(kgTrack1 in repo.likedTrackIds.value)
        assertFalse(-801L in repo.likedSongIds.value)
        assertTrue(kgTrack2 in repo.likedTrackIds.value)
        assertTrue(-802L in repo.likedSongIds.value)

        userPreferences.setCurrentPlatform(MusicPlatform.NETEASE)
        delay(50)

        // 2. 网易并发：201 在途挂起，202 先成功，随后 201 失败回滚，202 应保留
        val neGate = CompletableDeferred<LikeSongResponse>()
        api.likeGateById[201L] = neGate
        val pendingNe1 = async { repo.likeSong(201L, like = true).first() }
        val resNe2 = repo.likeSong(202L, like = true).first()
        assertTrue(resNe2.isSuccess)
        neGate.complete(LikeSongResponse(code = 500))
        assertTrue(pendingNe1.await().isFailure)

        assertFalse(201L in repo.likedSongIds.value)
        assertFalse(TrackId.netease(201L) in repo.likedTrackIds.value)
        assertTrue(202L in repo.likedSongIds.value)
        assertTrue(TrackId.netease(202L) in repo.likedTrackIds.value)
    }

    @Test
    fun `kugouPlatformEnabled 关闭时跳过酷狗同步与红心请求`() = runBlocking {
        loginKugou()
        var enabled = false
        val kugouService = FakeKugouLikeService(userPreferences)
        val repo = SongLikeRepositoryImpl(
            apiService = FakeSongLikeApi(),
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences,
            isKugouEnabled = { enabled }
        )

        val synced = repo.syncKugouLikedTracks().first().getOrThrow()
        assertTrue(synced.isEmpty())
        assertEquals(0, kugouService.fetchCalls)

        val likeRes = repo.likeTrack(TrackId.kugou("hash_disabled"), like = true).first()
        assertTrue(likeRes.isFailure)
        assertEquals(0, kugouService.likeCalls)
    }

    @Test
    fun `网易为主平台时收藏酷狗与QQ歌曲写入网易本机外部红心，不调酷狗接口且切换主平台互不干扰`() = runBlocking {
        loginKugou(setCurrent = false)
        loginNetease(1000L, setCurrent = true)
        val kugouTrack = ExternalTrack(
            id = "HASH_UPPER",
            name = "酷狗歌",
            artists = "歌手A",
            albumName = "专辑",
            durationMs = 180_000L,
            platform = MusicPlatform.KUGOU,
            hash = "HASH_UPPER"
        )
        val qqTrack = ExternalTrack(
            id = "qq_mid_1",
            name = "QQ歌",
            artists = "歌手B",
            platform = MusicPlatform.QQ
        )
        val externalStore = PlaylistExternalTrackStore(InMemoryPreferencesStore())
        val externalLikes = ExternalSongLikes(
            store = externalStore,
            userPreferences = userPreferences,
            queueSnapshot = { emptyList() }
        )
        val kugouService = FakeKugouLikeService(userPreferences)
        val repo = SongLikeRepositoryImpl(
            apiService = FakeSongLikeApi(),
            externalLikes = externalLikes,
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences
        )

        val kugouUnified = kugouTrack.toUnified()
        val qqUnified = qqTrack.toUnified()
        assertTrue(
            repo.likeTrack(
                trackId = kugouUnified.id,
                like = true,
                title = kugouUnified.name,
                kugouMeta = kugouUnified.kugouMeta,
                legacyExternalId = kugouTrack.queueSongId,
                track = kugouUnified
            ).first().isSuccess
        )
        assertTrue(
            repo.likeTrack(
                trackId = qqUnified.id,
                like = true,
                title = qqUnified.name,
                legacyExternalId = qqTrack.queueSongId,
                track = qqUnified
            ).first().isSuccess
        )
        delay(50)

        assertEquals(0, kugouService.likeCalls)
        assertTrue(kugouTrack.queueSongId in repo.likedSongIds.value)
        assertTrue(kugouUnified.id.toDeterministicLegacyId() in repo.likedSongIds.value)
        assertTrue(kugouUnified.id in repo.likedTrackIds.value)
        assertTrue(qqTrack.queueSongId in repo.likedSongIds.value)
        assertTrue(qqUnified.id in repo.likedTrackIds.value)
        assertEquals(
            setOf(kugouUnified.id, qqUnified.id),
            externalStore.entriesOf(likedExternalKey(1000L)).first().mapTo(HashSet()) { it.track.toUnified().id }
        )

        // 切到酷狗主平台后，网易账号下的跨平台红心不可见
        userPreferences.setCurrentPlatform(MusicPlatform.KUGOU)
        delay(50)
        assertFalse(kugouUnified.id in repo.likedTrackIds.value)
        assertFalse(qqUnified.id in repo.likedTrackIds.value)
        assertTrue(TrackId.kugou("hash_synced") in repo.likedTrackIds.value)

        // 模拟外部存储已有大写 HASH_UPPER 旧条目，重新创建仓储切回网易主平台可恢复并可按小写 TrackId 取消
        externalStore.add(likedExternalKey(1000L), listOf(kugouTrack))
        userPreferences.setCurrentPlatform(MusicPlatform.NETEASE)
        val restoredRepo = SongLikeRepositoryImpl(
            apiService = FakeSongLikeApi(),
            externalLikes = ExternalSongLikes(externalStore, userPreferences) { emptyList() },
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences
        )
        delay(50)
        assertTrue(kugouTrack.queueSongId in restoredRepo.likedSongIds.value)
        assertTrue(kugouUnified.id.toDeterministicLegacyId() in restoredRepo.likedSongIds.value)
        assertTrue(kugouUnified.id in restoredRepo.likedTrackIds.value)
        assertTrue(qqUnified.id in restoredRepo.likedTrackIds.value)

        // 通过小写 TrackId + deterministic id 取消收藏应能精准移除大写与小写两种形态的条目
        assertTrue(
            restoredRepo.likeTrack(
                trackId = TrackId.kugou("hash_upper"),
                like = false,
                legacyExternalId = kugouUnified.id.toDeterministicLegacyId()
            ).first().isSuccess
        )
        delay(50)
        assertFalse(kugouTrack.queueSongId in restoredRepo.likedSongIds.value)
        assertFalse(kugouUnified.id in restoredRepo.likedTrackIds.value)
        assertEquals(
            setOf(qqTrack.resolveKey),
            externalStore.entriesOf(likedExternalKey(1000L)).first().mapTo(HashSet()) { it.track.resolveKey }
        )
    }

    @Test
    fun `酷狗为主平台时收藏网易与QQ歌曲写入酷狗我喜欢混排存储，不调网易接口且切换主平台互不干扰`() = runBlocking {
        loginNetease(1000L, setCurrent = false)
        loginKugou(889900L, setCurrent = true)
        val api = FakeSongLikeApi()
        val externalStore = PlaylistExternalTrackStore(InMemoryPreferencesStore())
        val externalLikes = ExternalSongLikes(externalStore, userPreferences) { emptyList() }
        val kugouService = FakeKugouLikeService(userPreferences).apply { likeListIdValue = 10001L }
        val repo = SongLikeRepositoryImpl(
            apiService = api,
            externalLikes = externalLikes,
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences
        )
        repo.getLikedSongIds(1000L).first()

        val neteaseTrack = UnifiedTrack(id = TrackId.netease(555L), name = "晴天")
        val qqTrack = UnifiedTrack(id = TrackId.qq("qq_2"), name = "七里香")
        assertTrue(
            repo.likeTrack(
                trackId = neteaseTrack.id,
                like = true,
                title = neteaseTrack.name,
                legacyExternalId = 555L,
                track = neteaseTrack
            ).first().isSuccess
        )
        assertTrue(
            repo.likeTrack(
                trackId = qqTrack.id,
                like = true,
                title = qqTrack.name,
                legacyExternalId = qqTrack.id.toDeterministicLegacyId(),
                track = qqTrack
            ).first().isSuccess
        )
        delay(50)

        assertEquals(0, api.likeCalls)
        assertTrue(neteaseTrack.id in repo.likedTrackIds.value)
        assertTrue(555L in repo.likedSongIds.value)
        assertTrue(qqTrack.id in repo.likedTrackIds.value)
        assertTrue(qqTrack.id.toDeterministicLegacyId() in repo.likedSongIds.value)
        assertEquals(
            setOf(neteaseTrack.id, qqTrack.id),
            externalStore.entriesOf(PlaylistId.kugou("10001")).first().mapTo(HashSet()) { it.track.id }
        )

        // 切到网易主平台：555L（未在网易红心）和 qq_2 不可见，只有网易云端红心 101L 可见
        userPreferences.setCurrentPlatform(MusicPlatform.NETEASE)
        delay(50)
        assertFalse(neteaseTrack.id in repo.likedTrackIds.value)
        assertFalse(555L in repo.likedSongIds.value)
        assertFalse(qqTrack.id in repo.likedTrackIds.value)
        assertTrue(101L in repo.likedSongIds.value)

        // 切回酷狗（含重新构造实例恢复）：555L 与 qq_2 恢复显示
        userPreferences.setCurrentPlatform(MusicPlatform.KUGOU)
        val restoredRepo = SongLikeRepositoryImpl(
            apiService = api,
            externalLikes = ExternalSongLikes(externalStore, userPreferences) { emptyList() },
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences
        )
        delay(50)
        assertTrue(neteaseTrack.id in restoredRepo.likedTrackIds.value)
        assertTrue(555L in restoredRepo.likedSongIds.value)
        assertTrue(qqTrack.id in restoredRepo.likedTrackIds.value)

        // 酷狗主平台取消收藏 555L，应从混排存储移除且不调网易接口
        assertTrue(restoredRepo.likeSong(555L, like = false).first().isSuccess)
        delay(50)
        assertEquals(0, api.likeCalls)
        assertFalse(neteaseTrack.id in restoredRepo.likedTrackIds.value)
        assertFalse(555L in restoredRepo.likedSongIds.value)
        assertEquals(
            setOf(qqTrack.id),
            externalStore.entriesOf(PlaylistId.kugou("10001")).first().mapTo(HashSet()) { it.track.id }
        )
    }

    @Test
    fun `已有酷狗云端红心在网易为主平台时不显示，切到酷狗后原样保留`() = runBlocking {
        loginKugou(setCurrent = false)
        loginNetease(1000L, setCurrent = true)
        val kugouService = FakeKugouLikeService(userPreferences).apply {
            likedMap["hash_forever"] = 77L
        }
        val repo = SongLikeRepositoryImpl(
            apiService = FakeSongLikeApi(),
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences
        )
        repo.syncKugouLikedTracks().first()
        delay(50)

        assertFalse(TrackId.kugou("hash_forever") in repo.likedTrackIds.value)
        assertTrue("hash_forever" in kugouService.likedMap)

        userPreferences.setCurrentPlatform(MusicPlatform.KUGOU)
        delay(50)
        assertTrue(TrackId.kugou("hash_forever") in repo.likedTrackIds.value)
    }

    @Test
    fun `主平台未登录时点喜欢失败且不写入`() = runBlocking {
        val externalStore = PlaylistExternalTrackStore(InMemoryPreferencesStore())
        val externalLikes = ExternalSongLikes(externalStore, userPreferences) { emptyList() }
        val api = FakeSongLikeApi()
        val kugouService = FakeKugouLikeService(userPreferences)
        val repo = SongLikeRepositoryImpl(
            apiService = api,
            externalLikes = externalLikes,
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences
        )

        // 1. 网易为主平台但仅登录酷狗 -> 拦截
        loginKugou(setCurrent = false)
        userPreferences.setCurrentPlatform(MusicPlatform.NETEASE)
        delay(50)
        assertTrue(repo.likeSong(123L, true).first().isFailure)
        assertTrue(
            repo.likeTrack(
                trackId = TrackId.kugou("hash_x"),
                like = true,
                title = "歌",
                track = UnifiedTrack(id = TrackId.kugou("hash_x"), name = "歌")
            ).first().isFailure
        )
        assertEquals(0, api.likeCalls)
        assertEquals(0, kugouService.likeCalls)
        assertTrue(externalStore.all.first().isEmpty())

        // 2. 退出酷狗并登录网易，切到酷狗为主平台 -> 拦截
        userPreferences.removePlatformAccount(AccountId.kugou("889900"))
        loginNetease(1000L, setCurrent = false)
        userPreferences.setCurrentPlatform(MusicPlatform.KUGOU)
        delay(50)
        assertTrue(
            repo.likeTrack(
                trackId = TrackId.netease(123L),
                like = true,
                title = "晴天",
                track = UnifiedTrack(id = TrackId.netease(123L), name = "晴天")
            ).first().isFailure
        )
        assertTrue(repo.likeTrack(TrackId.kugou("hash_x"), like = true, title = "歌").first().isFailure)
        assertEquals(0, api.likeCalls)
        assertEquals(0, kugouService.likeCalls)
        assertTrue(externalStore.allUnified.first().isEmpty())
    }

    @Test
    fun `回写网易红心时剔除外部与酷狗派生 id，酷狗为主时不接受回写`() = runBlocking {
        loginNetease(1000L, setCurrent = true)
        val externalStore = PlaylistExternalTrackStore(InMemoryPreferencesStore())
        val externalLikes = ExternalSongLikes(externalStore, userPreferences) { emptyList() }
        val kugouService = FakeKugouLikeService(userPreferences)
        val repo = SongLikeRepositoryImpl(
            apiService = FakeSongLikeApi(),
            externalLikes = externalLikes,
            scope = scope,
            kugouLikeService = kugouService,
            userPreferences = userPreferences
        )
        val track = ExternalTrack(id = "hash_sync_guard", name = "测试歌", artists = "歌手", platform = MusicPlatform.KUGOU, hash = "hash_sync_guard")
        val unified = track.toUnified()
        assertTrue(
            repo.likeTrack(
                trackId = unified.id,
                like = true,
                title = track.name,
                legacyExternalId = track.queueSongId,
                track = unified
            ).first().isSuccess
        )

        repo.syncLikedSongIds(repo.likedSongIds.value + 303L)
        assertTrue(303L in repo.likedSongIds.value)

        assertTrue(repo.likeTrack(unified.id, like = false, legacyExternalId = track.queueSongId).first().isSuccess)
        delay(50)
        assertFalse(unified.id in repo.likedTrackIds.value)
        assertFalse(track.queueSongId in repo.likedSongIds.value)

        // 切到酷狗为主平台后，syncLikedSongIds 应直接忽略
        loginKugou(setCurrent = true)
        delay(50)
        repo.syncLikedSongIds(setOf(999L))
        userPreferences.setCurrentPlatform(MusicPlatform.NETEASE)
        delay(50)
        assertFalse(999L in repo.likedSongIds.value)
        assertTrue(303L in repo.likedSongIds.value)
    }
}
