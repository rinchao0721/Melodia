package com.lin0721.linmusic.core.librarystore

import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.cache.FakeOnlineState
import com.lin0721.linmusic.core.cache.MetadataCache
import com.lin0721.linmusic.core.cache.testMetadataCache
import com.lin0721.linmusic.core.network.AppError
import com.lin0721.linmusic.core.preferences.PreferencesStores
import com.lin0721.linmusic.core.source.MusicPlatform
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger

class KeyedStoreTest {

    private lateinit var dir: File
    private lateinit var storeScope: CoroutineScope
    private var uid = 1L
    private var currentTimeMs = 1_000_000L

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("melodia-keyed-store-test").toFile()
        storeScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun tearDown() {
        storeScope.cancel()
        dir.deleteRecursively()
    }

    private fun newCache(): MetadataCache = testMetadataCache(dir) { uid }

    private fun createStore(
        cache: MetadataCache? = newCache(),
        onlineState: FakeOnlineState = FakeOnlineState(true),
        ttlMs: Long = LibraryStoreDefaults.PLAYLIST_CONTENT_TTL_MS,
        maxMemoryEntries: Int = LibraryStoreDefaults.DEFAULT_PLAYLIST_LRU_CAPACITY,
        diskWriteDebounceMs: Long = 0L,
        coordinator: LibraryStoreCoordinator? = null,
        fetcher: suspend (String) -> Result<List<String>>
    ): KeyedStore<String, List<String>> = KeyedStore(
        serializer = ListSerializer(String.serializer()),
        diskKey = { "list_$it" },
        fetcher = fetcher,
        metadataCache = cache,
        onlineState = onlineState,
        ttlMs = ttlMs,
        maxMemoryEntries = maxMemoryEntries,
        diskWriteDebounceMs = diskWriteDebounceMs,
        nowMs = { currentTimeMs },
        scope = storeScope,
        coordinator = coordinator
    )

    private suspend fun <T> waitUntil(timeoutMs: Long = 3_000L, condition: () -> T?): T =
        withTimeout(timeoutMs) {
            while (true) {
                condition()?.let { return@withTimeout it }
                delay(10)
            }
            @Suppress("UNREACHABLE_CODE")
            error("unreachable")
        }

    @Test
    fun `内存命中不发请求`() = runBlocking {
        val fetchCount = AtomicInteger(0)
        val store = createStore { key ->
            fetchCount.incrementAndGet()
            Result.success(listOf("v1_$key"))
        }

        val flow1 = store.observe("p1")
        waitUntil { flow1.value.data }
        assertEquals(1, fetchCount.get())

        currentTimeMs += 60_000L
        val flow2 = store.observe("p1")
        assertEquals(listOf("v1_p1"), flow2.value.data)
        delay(50)
        assertEquals(1, fetchCount.get())
    }

    @Test
    fun `TTL 未过不刷新，TTL 过期后触发后台刷新`() = runBlocking {
        val fetchCount = AtomicInteger(0)
        val store = createStore(ttlMs = 120_000L) {
            val n = fetchCount.incrementAndGet()
            Result.success(listOf("round_$n"))
        }

        val flow = store.observe("p1")
        waitUntil { flow.value.data?.takeIf { it == listOf("round_1") } }

        currentTimeMs += 119_999L
        store.observe("p1")
        delay(50)
        assertEquals(1, fetchCount.get())

        currentTimeMs += 1L
        store.observe("p1")
        waitUntil { flow.value.data?.takeIf { it == listOf("round_2") } }
        assertEquals(2, fetchCount.get())
    }

    @Test
    fun `磁盘命中先出数据再后台刷新`() = runBlocking {
        val cache = newCache()
        val gate = CompletableDeferred<Unit>()
        val firstStore = createStore(cache = cache, ttlMs = 10_000L) {
            Result.success(listOf("disk_old"))
        }
        val firstFlow = firstStore.observe("p1")
        waitUntil { firstFlow.value.data }
        waitUntil {
            dir.walkTopDown().firstOrNull { it.isFile && it.name.endsWith(".json") }
        }

        currentTimeMs += 20_000L
        val secondStore = createStore(cache = cache, ttlMs = 10_000L) {
            gate.await()
            Result.success(listOf("remote_new"))
        }

        val secondFlow = secondStore.observe("p1")
        waitUntil { secondFlow.value.data?.takeIf { it == listOf("disk_old") } }
        assertEquals(listOf("disk_old"), secondFlow.value.data)

        gate.complete(Unit)
        waitUntil { secondFlow.value.data?.takeIf { it == listOf("remote_new") } }
        assertEquals(listOf("remote_new"), secondFlow.value.data)
        assertFalse(secondFlow.value.isRefreshing)
    }

    @Test
    fun `markDirty 正在观察时立即后台刷新，未观察时下次观察才刷新`() = runBlocking {
        val fetchCount = AtomicInteger(0)
        val store = createStore {
            val n = fetchCount.incrementAndGet()
            Result.success(listOf("v$n"))
        }

        // 未被观察的 key 标脏时不立即请求
        store.refresh("cold")
        assertEquals(1, fetchCount.get())
        store.markDirty("cold")
        delay(50)
        assertEquals(1, fetchCount.get())

        // 下次观察时触发刷新
        val coldFlow = store.observe("cold")
        waitUntil { coldFlow.value.data?.takeIf { it == listOf("v2") } }
        assertEquals(2, fetchCount.get())

        // 正在被观察时 markDirty 立即后台刷新
        val job = launch { coldFlow.collect { } }
        delay(30)
        store.markDirty("cold")
        waitUntil { coldFlow.value.data?.takeIf { it == listOf("v3") } }
        assertEquals(3, fetchCount.get())
        job.cancel()
    }

    @Test
    fun `同一 key 并发刷新只请求一次`() = runBlocking {
        val fetchCount = AtomicInteger(0)
        val gate = CompletableDeferred<Unit>()
        val store = createStore {
            fetchCount.incrementAndGet()
            gate.await()
            Result.success(listOf("shared"))
        }

        val jobs = (1..5).map {
            async { store.refresh("same", force = true) }
        }
        delay(50)
        assertEquals(1, fetchCount.get())
        gate.complete(Unit)

        val results = jobs.awaitAll()
        assertEquals(1, fetchCount.get())
        results.forEach { assertEquals(listOf("shared"), it.getOrNull()) }
    }

    @Test
    fun `乐观更新成功写磁盘，失败回滚到改动前`(): Unit = runBlocking {
        val cache = newCache()
        val store = createStore(cache = cache) { Result.success(listOf("a", "b")) }
        val flow = store.observe("p1")
        waitUntil { flow.value.data }

        // 失败回滚
        val failGate = CompletableDeferred<Unit>()
        val failDeferred = async {
            store.mutate(
                key = "p1",
                transform = { it + "c" },
                remoteCall = {
                    failGate.await()
                    Result.failure(IllegalStateException("server error"))
                }
            )
        }
        waitUntil { flow.value.data?.takeIf { it == listOf("a", "b", "c") } }
        failGate.complete(Unit)
        val failResult = failDeferred.await()
        assertTrue(failResult.isFailure)
        assertEquals(listOf("a", "b"), flow.value.data)

        // 成功并写磁盘
        val okResult = store.mutate(
            key = "p1",
            transform = { it + "d" },
            remoteCall = { Result.success(Unit) }
        )
        assertTrue(okResult.isSuccess)
        assertEquals(listOf("a", "b", "d"), flow.value.data)
        // 等待防抖异步写盘完成
        delay(100)

        val reloadStore = createStore(cache = cache, onlineState = FakeOnlineState(false)) {
            error("离线不应请求")
        }
        val reloadFlow = reloadStore.observe("p1")
        waitUntil { reloadFlow.value.data?.takeIf { it == listOf("a", "b", "d") } }
        assertEquals(listOf("a", "b", "d"), reloadFlow.value.data)
    }

    @Test
    fun `乐观更新期间后台刷新结果不覆盖进行中的修改`() = runBlocking {
        val refreshGate = CompletableDeferred<Unit>()
        val mutateGate = CompletableDeferred<Unit>()
        var round = 0
        val store = createStore {
            round++
            if (round == 1) {
                Result.success(listOf("a", "b"))
            } else {
                refreshGate.await()
                Result.success(listOf("a", "b", "server_added"))
            }
        }

        val flow = store.observe("p1")
        waitUntil { flow.value.data }

        val refreshJob = async { store.refresh("p1", force = true) }
        delay(30)

        val mutateJob = async {
            store.mutate(
                key = "p1",
                transform = { it + "optimistic" },
                remoteCall = {
                    mutateGate.await()
                    Result.success(Unit)
                }
            )
        }
        waitUntil { flow.value.data?.takeIf { it.contains("optimistic") } }

        // 后台刷新先返回，不能覆盖乐观更新
        refreshGate.complete(Unit)
        refreshJob.await()
        assertEquals(listOf("a", "b", "server_added", "optimistic"), flow.value.data)

        // 乐观更新确认后保持一致
        mutateGate.complete(Unit)
        mutateJob.await()
        assertEquals(listOf("a", "b", "server_added", "optimistic"), flow.value.data)
    }

    @Test
    fun `LRU 超出容量后淘汰最久未使用的 key`() = runBlocking {
        val fetchCount = AtomicInteger(0)
        val store = createStore(cache = null, maxMemoryEntries = 2) { key ->
            fetchCount.incrementAndGet()
            Result.success(listOf(key))
        }

        store.refresh("k1")
        store.refresh("k2")
        // 访问 k1 使 k2 成为最久未使用
        store.observe("k1")
        store.refresh("k3")
        assertEquals(3, fetchCount.get())

        // k1 仍在内存，不触发请求
        store.observe("k1")
        delay(50)
        assertEquals(3, fetchCount.get())

        // k2 已被淘汰，再次观察会重新加载
        val k2Flow = store.observe("k2")
        waitUntil { k2Flow.value.data }
        assertEquals(4, fetchCount.get())
    }

    @Test
    fun `仍被订阅的 key 不被 LRU 淘汰`() = runBlocking {
        val fetchCount = AtomicInteger(0)
        val store = createStore(cache = null, maxMemoryEntries = 1) { key ->
            fetchCount.incrementAndGet()
            Result.success(listOf(key))
        }

        val k1Flow = store.observe("k1")
        val collector = launch(start = CoroutineStart.UNDISPATCHED) { k1Flow.collect { } }
        waitUntil { k1Flow.value.data }
        store.refresh("k2")

        assertTrue(store.observe("k1") === k1Flow)
        delay(50)
        assertEquals(2, fetchCount.get())
        collector.cancel()
    }

    @Test
    fun `清空内存后仍被订阅的流收到新数据`() = runBlocking {
        var version = 1
        val store = createStore(cache = null) { key -> Result.success(listOf("$key-v$version")) }

        val flow = store.observe("k")
        val collector = launch(start = CoroutineStart.UNDISPATCHED) { flow.collect { } }
        waitUntil { flow.value.data }
        version = 2
        store.clearMemory()

        waitUntil { flow.value.data?.takeIf { it == listOf("k-v2") } }
        assertTrue(store.observe("k") === flow)
        collector.cancel()
    }

    @Test
    fun `拿到流但尚未订阅时清空内存，开始订阅后仍能加载新数据`() = runBlocking {
        var version = 1
        val store = createStore(cache = null) { key -> Result.success(listOf("$key-v$version")) }

        val flow = store.observe("k")
        waitUntil { flow.value.data }
        version = 2
        store.clearMemory()
        assertNull(flow.value.data)

        val collector = launch(start = CoroutineStart.UNDISPATCHED) { flow.collect { } }
        waitUntil { flow.value.data?.takeIf { it == listOf("k-v2") } }
        collector.cancel()
    }

    @Test
    fun `账号或主平台切换清空内存层并取消进行中的刷新`() = runBlocking {
        val prefs = UserPreferences(PreferencesStores.get(File(dir, "user.preferences_pb")))
        prefs.upsertPlatformAccount(
            StoredAccount(uid = 100L, nickname = "A", platform = MusicPlatform.NETEASE),
            activate = true
        )
        val coordinator = LibraryStoreCoordinator(prefs, storeScope)
        delay(100)
        val gate = CompletableDeferred<Unit>()
        var cancelled = false
        val store = createStore(coordinator = coordinator) { key ->
            if (key == "slow") {
                try {
                    gate.await()
                } catch (e: kotlinx.coroutines.CancellationException) {
                    cancelled = true
                    throw e
                }
            }
            Result.success(listOf(key))
        }

        val fastFlow = store.observe("fast")
        waitUntil { fastFlow.value.data }
        val slowFlow = store.observe("slow")
        waitUntil { if (slowFlow.value.isRefreshing) true else null }

        // 切换到另一个账号触发清空
        prefs.upsertPlatformAccount(
            StoredAccount(uid = 200L, nickname = "B", platform = MusicPlatform.NETEASE),
            activate = true
        )

        waitUntil { if (fastFlow.value.data == null && cancelled) true else null }
        assertNull(fastFlow.value.data)
        assertFalse(slowFlow.value.isRefreshing)
        coordinator.close()
    }

    @Test
    fun `离线时只读磁盘层，无缓存返回网络错误`() = runBlocking {
        val cache = newCache()
        val online = FakeOnlineState(true)
        val store = createStore(cache = cache, onlineState = online) { key ->
            Result.success(listOf("live_$key"))
        }

        val hitFlow = store.observe("cached")
        waitUntil { hitFlow.value.data }
        waitUntil {
            dir.walkTopDown().firstOrNull { it.isFile && it.name.endsWith(".json") }
        }

        online.set(false)
        val offlineStore = createStore(cache = cache, onlineState = online) {
            error("离线不应调用 fetcher")
        }

        val offlineHit = offlineStore.observe("cached")
        waitUntil { offlineHit.value.data }
        assertEquals(listOf("live_cached"), offlineHit.value.data)
        assertNull(offlineHit.value.error)

        val offlineMiss = offlineStore.observe("missing")
        waitUntil { offlineMiss.value.error }
        assertTrue(offlineMiss.value.error is AppError.NetworkError)
    }

    @Test
    fun `自定义 merge 在后台刷新时保留旧数据与合并结果`() = runBlocking {
        val round = AtomicInteger(0)
        val store = KeyedStore<String, List<String>>(
            serializer = ListSerializer(String.serializer()),
            diskKey = { "merge_$it" },
            fetcher = {
                val n = round.incrementAndGet()
                Result.success(if (n == 1) listOf("a", "b") else listOf("b", "c"))
            },
            merge = { old, new -> (old + new).distinct() },
            metadataCache = newCache(),
            onlineState = FakeOnlineState(true),
            ttlMs = 1_000L,
            diskWriteDebounceMs = 0L,
            nowMs = { currentTimeMs },
            scope = storeScope
        )
        val flow = store.observe("k1")
        waitUntil { flow.value.data?.takeIf { it == listOf("a", "b") } }

        currentTimeMs += 2_000L
        store.observe("k1")
        waitUntil { flow.value.data?.takeIf { it == listOf("a", "b", "c") } }
        assertEquals(listOf("a", "b", "c"), flow.value.data)
    }

    @Test
    fun `mutateOrMarkDirty 无缓存时直接调接口并标脏，有缓存时走乐观更新`() = runBlocking {
        val fetchCount = AtomicInteger(0)
        val store = createStore(ttlMs = 60_000L) {
            val n = fetchCount.incrementAndGet()
            Result.success(listOf("remote_$n"))
        }

        // 无缓存时直接执行远端调用并标脏
        var remoteExecuted = false
        val noCacheRes = store.mutateOrMarkDirty(
            key = "uncached",
            transform = { it + "local" },
            remoteCall = {
                remoteExecuted = true
                Result.success(Unit)
            }
        )
        assertTrue(noCacheRes.isSuccess)
        assertTrue(remoteExecuted)

        // 随后 observe 会拉取最新远端数据
        val flow = store.observe("uncached")
        waitUntil { flow.value.data }
        assertEquals(listOf("remote_1"), flow.value.data)

        // 有缓存时走乐观更新
        val cachedRes = store.mutateOrMarkDirty(
            key = "uncached",
            transform = { if ("local_added" in it) it else it + "local_added" },
            remoteCall = { Result.success(Unit) }
        )
        assertTrue(cachedRes.isSuccess)
        assertEquals(listOf("remote_1", "local_added"), flow.value.data)
        assertEquals(1, fetchCount.get())
    }

    @Test
    fun `updateIfPresent 原地更新内存缓存且 findCachedKeys 可检索命中项`() = runBlocking {
        val store = createStore { key -> Result.success(listOf("base_$key")) }
        val f1 = store.observe("p1")
        val f2 = store.observe("p2")
        waitUntil { if (f1.value.data != null && f2.value.data != null) true else null }

        val matched = store.findCachedKeys { k, _ -> k == "p2" }
        assertEquals(listOf("p2"), matched)

        store.updateIfPresent("p2") { it + "appended" }
        assertEquals(listOf("base_p2", "appended"), f2.value.data)
    }
}
