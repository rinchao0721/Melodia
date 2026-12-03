package com.lin0721.linmusic.core.librarystore

import com.lin0721.linmusic.core.cache.MetadataCache
import com.lin0721.linmusic.core.network.AppError
import com.lin0721.linmusic.core.network.OnlineStateProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable

@Serializable
private data class DiskEnvelope<V>(
    val data: V,
    val fetchedAt: Long
)

// 通用键值 Store：内存 LRU + MetadataCache 磁盘层 + TTL/标脏后台刷新 + 并发请求合并 + 乐观更新
class KeyedStore<K : Any, V : Any>(
    private val serializer: KSerializer<V>,
    private val diskKey: (K) -> String,
    private val fetcher: suspend (K) -> Result<V>,
    private val merge: (old: V, new: V) -> V = { _, new -> new },
    private val metadataCache: MetadataCache? = null,
    private val onlineState: OnlineStateProvider? = null,
    private val ttlMs: Long = LibraryStoreDefaults.PLAYLIST_CONTENT_TTL_MS,
    private val maxMemoryEntries: Int = LibraryStoreDefaults.DEFAULT_PLAYLIST_LRU_CAPACITY,
    private val diskWriteDebounceMs: Long = LibraryStoreDefaults.DEFAULT_DISK_WRITE_DEBOUNCE_MS,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    coordinator: LibraryStoreCoordinator? = null
) : ClearableStore {

    private class PendingMutation<V>(
        val id: Long,
        val transform: (V) -> V
    )

    private class Entry<V>(
        val state: MutableStateFlow<Snapshot<V>> = MutableStateFlow(Snapshot())
    ) {
        val readOnly: StateFlow<Snapshot<V>> = state.asStateFlow()
        var baseData: V? = null
        var fetchedAt: Long = 0L
        var diskChecked: Boolean = false
        var isRefreshing: Boolean = false
        var error: Throwable? = null
        val pendingMutations = ArrayList<PendingMutation<V>>()
        val mutateMutex = Mutex()
    }

    private val envelopeSerializer = DiskEnvelope.serializer(serializer)
    private val stateLock = Any()
    private val entries = LinkedHashMap<K, Entry<V>>()
    private val dirtyKeys = HashMap<K, Long>()
    private val inFlightRefreshes = HashMap<K, Deferred<Result<V>>>()
    private val diskWriteJobs = HashMap<K, Job>()
    private val reloadOnSubscribeJobs = ArrayList<Job>()
    private var nextMutationId = 0L
    private var epoch = 0L

    init {
        require(maxMemoryEntries > 0) { "maxMemoryEntries 必须大于 0" }
        coordinator?.register(this)
    }

    fun observe(key: K): StateFlow<Snapshot<V>> {
        val (entry, currentEpoch, needsDiskRead, shouldRefresh) = synchronized(stateLock) {
            val item = touchOrCreateEntryLocked(key)
            val needDisk = !item.diskChecked && item.baseData == null
            val dirty = key in dirtyKeys
            val expired = item.baseData == null || isTtlExpired(item.fetchedAt)
            val alreadyRefreshing = inFlightRefreshes[key]?.isActive == true
            ObserveDecision(
                entry = item,
                epoch = epoch,
                needsDiskRead = needDisk,
                shouldRefresh = !alreadyRefreshing && (dirty || expired)
            )
        }

        if (needsDiskRead) {
            scope.launch {
                val diskHit = readDiskIfAvailable(key)
                val triggerRefresh = synchronized(stateLock) {
                    if (epoch != currentEpoch) return@synchronized false
                    entry.diskChecked = true
                    if (diskHit != null && entry.baseData == null) {
                        entry.baseData = diskHit.data
                        entry.fetchedAt = diskHit.fetchedAt
                        entry.error = null
                        publishLocked(entry)
                    }
                    if (!isOnline()) {
                        if (entry.baseData == null) {
                            entry.error = AppError.NetworkError
                            publishLocked(entry)
                        }
                        return@synchronized false
                    }
                    val dirty = key in dirtyKeys
                    val expired = entry.baseData == null || isTtlExpired(entry.fetchedAt)
                    val alreadyRefreshing = inFlightRefreshes[key]?.isActive == true
                    !alreadyRefreshing && (dirty || expired)
                }
                if (triggerRefresh) {
                    refresh(key, force = false)
                }
            }
        } else if (!isOnline()) {
            synchronized(stateLock) {
                if (epoch == currentEpoch && entry.baseData == null && entry.error == null) {
                    entry.error = AppError.NetworkError
                    publishLocked(entry)
                }
            }
        } else if (shouldRefresh) {
            scope.launch {
                refresh(key, force = false)
            }
        }

        return entry.readOnly
    }

    suspend fun refresh(key: K, force: Boolean = false): Result<V> {
        if (!isOnline()) {
            val (entry, currentEpoch, needDisk) = synchronized(stateLock) {
                val item = touchOrCreateEntryLocked(key)
                Triple(item, epoch, !item.diskChecked && item.baseData == null)
            }
            val diskHit = if (needDisk) readDiskIfAvailable(key) else null
            return synchronized(stateLock) {
                if (epoch != currentEpoch) return@synchronized Result.failure(AppError.NetworkError)
                entry.diskChecked = true
                if (diskHit != null && entry.baseData == null) {
                    entry.baseData = diskHit.data
                    entry.fetchedAt = diskHit.fetchedAt
                }
                entry.isRefreshing = false
                val effective = effectiveDataLocked(entry)
                if (effective != null) {
                    entry.error = null
                    publishLocked(entry)
                    Result.success(effective)
                } else {
                    entry.error = AppError.NetworkError
                    publishLocked(entry)
                    Result.failure(AppError.NetworkError)
                }
            }
        }

        val launchState = synchronized(stateLock) {
            val existing = inFlightRefreshes[key]
            if (existing != null && existing.isActive) {
                return@synchronized RefreshPlan.Join(existing)
            }
            val entry = touchOrCreateEntryLocked(key)
            val dirtyVer = dirtyKeys[key]
            val isDirty = dirtyVer != null
            val expired = entry.baseData == null || isTtlExpired(entry.fetchedAt)
            if (!force && !isDirty && !expired) {
                val data = effectiveDataLocked(entry)
                if (data != null) {
                    return@synchronized RefreshPlan.CacheHit(data)
                }
            }
            val currentEpoch = epoch
            entry.isRefreshing = true
            entry.error = null
            publishLocked(entry)
            val deferred = scope.async(start = CoroutineStart.LAZY) {
                executeRefresh(key, entry, currentEpoch, dirtyVer)
            }
            inFlightRefreshes[key] = deferred
            RefreshPlan.Run(deferred)
        }

        return when (launchState) {
            is RefreshPlan.CacheHit -> Result.success(launchState.data)
            is RefreshPlan.Join -> launchState.deferred.await()
            is RefreshPlan.Run -> {
                launchState.deferred.start()
                launchState.deferred.await()
            }
        }
    }

    private suspend fun executeRefresh(
        key: K,
        entry: Entry<V>,
        startEpoch: Long,
        startedDirtyVersion: Long?
    ): Result<V> {
        var settled = false
        try {
            val result = try {
                fetcher(key)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Result.failure(t)
            }

            val fetchedTime = nowMs()
            val shouldReRunDirty = synchronized(stateLock) {
                settled = true
                if (epoch != startEpoch) return@synchronized false
                entry.isRefreshing = false
                result.fold(
                    onSuccess = { remoteData ->
                        val mergedData = entry.baseData?.let { old -> merge(old, remoteData) } ?: remoteData
                        entry.baseData = mergedData
                        entry.fetchedAt = fetchedTime
                        entry.diskChecked = true
                        entry.error = null
                        val dirtyChanged = dirtyKeys[key] != startedDirtyVersion
                        if (!dirtyChanged) {
                            dirtyKeys.remove(key)
                        }
                        // 刷新结果回来时将进行中的乐观修改重放其上，避免被旧或新远端数据覆盖
                        publishLocked(entry)
                        if (entry.pendingMutations.isEmpty()) {
                            scheduleDiskWriteLocked(key, mergedData, fetchedTime, startEpoch)
                        }
                        dirtyChanged && entry.state.subscriptionCount.value > 0
                    },
                    onFailure = { err ->
                        entry.error = err
                        publishLocked(entry)
                        false
                    }
                )
            }

            if (shouldReRunDirty && isOnline()) {
                scope.launch { refresh(key, force = true) }
            }
            return result
        } finally {
            synchronized(stateLock) {
                inFlightRefreshes.remove(key)
                if (!settled && epoch == startEpoch && entry.isRefreshing) {
                    entry.isRefreshing = false
                    publishLocked(entry)
                }
            }
        }
    }

    // 只标记过期、不立即请求，下次 observe 或 refresh 时才拉取；用于高频触发的场景
    fun markStale(key: K) {
        synchronized(stateLock) {
            dirtyKeys[key] = (dirtyKeys[key] ?: 0L) + 1L
        }
    }

    fun markDirty(key: K) {
        val shouldRefreshNow = synchronized(stateLock) {
            dirtyKeys[key] = (dirtyKeys[key] ?: 0L) + 1L
            val entry = entries[key]
            val observed = entry != null && entry.state.subscriptionCount.value > 0
            val alreadyRefreshing = inFlightRefreshes[key]?.isActive == true
            observed && !alreadyRefreshing && isOnline()
        }
        if (shouldRefreshNow) {
            scope.launch { refresh(key, force = true) }
        }
    }

    // 仅在尚未标脏且无进行中刷新时标脏，供事件总线兜底通知避免与 Store 自身标脏叠加触发二次刷新
    fun markDirtyIfClean(key: K) {
        val shouldRefreshNow = synchronized(stateLock) {
            if (key in dirtyKeys || inFlightRefreshes[key]?.isActive == true) return
            dirtyKeys[key] = 1L
            val entry = entries[key]
            val observed = entry != null && entry.state.subscriptionCount.value > 0
            observed && isOnline()
        }
        if (shouldRefreshNow) {
            scope.launch { refresh(key, force = true) }
        }
    }

    suspend fun mutate(
        key: K,
        transform: (V) -> V,
        remoteCall: suspend () -> Result<Unit>
    ): Result<V> {
        if (!isOnline()) {
            return Result.failure(AppError.NetworkError)
        }

        val (entry, needDisk) = synchronized(stateLock) {
            val item = touchOrCreateEntryLocked(key)
            item to (!item.diskChecked && item.baseData == null)
        }
        if (needDisk) {
            val diskHit = readDiskIfAvailable(key)
            synchronized(stateLock) {
                entry.diskChecked = true
                if (diskHit != null && entry.baseData == null) {
                    entry.baseData = diskHit.data
                    entry.fetchedAt = diskHit.fetchedAt
                    publishLocked(entry)
                }
            }
        }

        return entry.mutateMutex.withLock {
            val applied = synchronized(stateLock) {
                if (entry.baseData == null) return@synchronized null
                val mutation = PendingMutation(++nextMutationId, transform)
                entry.pendingMutations.add(mutation)
                publishLocked(entry)
                AppliedMutation(mutation, epoch, effectiveDataLocked(entry)!!)
            } ?: return@withLock Result.failure(IllegalStateException("没有可用于乐观更新的缓存数据 key=$key"))

            val remoteResult = try {
                remoteCall()
            } catch (e: CancellationException) {
                rollbackMutation(entry, applied.mutation, applied.epoch)
                throw e
            } catch (t: Throwable) {
                Result.failure(t)
            }

            if (remoteResult.isSuccess) {
                synchronized(stateLock) {
                    if (epoch != applied.epoch) {
                        return@synchronized Result.success(applied.optimisticData)
                    }
                    entry.pendingMutations.remove(applied.mutation)
                    val base = entry.baseData
                    if (base != null) {
                        val confirmed = applied.mutation.transform(base)
                        entry.baseData = confirmed
                        val timestamp = if (entry.fetchedAt > 0L) entry.fetchedAt else nowMs()
                        entry.fetchedAt = timestamp
                        publishLocked(entry)
                        if (entry.pendingMutations.isEmpty()) {
                            scheduleDiskWriteLocked(key, confirmed, timestamp, applied.epoch)
                        }
                        Result.success(effectiveDataLocked(entry) ?: confirmed)
                    } else {
                        Result.success(applied.optimisticData)
                    }
                }
            } else {
                val err = remoteResult.exceptionOrNull() ?: IllegalStateException("远端更新失败")
                rollbackMutation(entry, applied.mutation, applied.epoch)
                Result.failure(err)
            }
        }
    }

    // 有缓存时走乐观更新与失败回滚；无缓存时直接调远端接口，成功后标脏
    suspend fun mutateOrMarkDirty(
        key: K,
        transform: (V) -> V,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        if (!isOnline()) {
            return Result.failure(AppError.NetworkError)
        }
        val (entry, needDisk) = synchronized(stateLock) {
            val item = touchOrCreateEntryLocked(key)
            item to (!item.diskChecked && item.baseData == null)
        }
        if (needDisk) {
            val diskHit = readDiskIfAvailable(key)
            synchronized(stateLock) {
                entry.diskChecked = true
                if (diskHit != null && entry.baseData == null) {
                    entry.baseData = diskHit.data
                    entry.fetchedAt = diskHit.fetchedAt
                    publishLocked(entry)
                }
            }
        }
        val hasBase = synchronized(stateLock) { entry.baseData != null }
        if (hasBase) {
            return mutate(key, transform, remoteCall).map { Unit }
        }
        val result = try {
            remoteCall()
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t)
        }
        if (result.isSuccess) {
            markDirty(key)
        }
        return result
    }

    // 仅在已有内存缓存时原地更新（用于分页追加、本地元数据同步），不触发网络请求
    fun updateIfPresent(key: K, transform: (V) -> V) {
        synchronized(stateLock) {
            val entry = entries[key] ?: return
            val base = entry.baseData ?: return
            val updated = transform(base)
            entry.baseData = updated
            val timestamp = if (entry.fetchedAt > 0L) entry.fetchedAt else nowMs()
            entry.fetchedAt = timestamp
            publishLocked(entry)
            if (entry.pendingMutations.isEmpty()) {
                scheduleDiskWriteLocked(key, updated, timestamp, epoch)
            }
        }
    }

    // 查询当前内存缓存中满足条件的 key，供跨入口联动（如红心变更同步「我喜欢的音乐」）
    fun findCachedKeys(predicate: (K, V) -> Boolean): List<K> = synchronized(stateLock) {
        entries.entries.mapNotNull { (k, entry) ->
            val base = entry.baseData ?: return@mapNotNull null
            if (predicate(k, base)) k else null
        }
    }

    // 读取当前内存中的有效缓存值（含未确认的乐观修改），不触发磁盘读取或刷新
    fun getCached(key: K): V? = synchronized(stateLock) {
        entries[key]?.let(::effectiveDataLocked)
    }

    override fun clearMemory() {
        val observedKeys = synchronized(stateLock) {
            epoch++
            inFlightRefreshes.values.forEach { it.cancel() }
            inFlightRefreshes.clear()
            diskWriteJobs.values.forEach { it.cancel() }
            diskWriteJobs.clear()
            dirtyKeys.clear()
            entries.values.forEach { entry ->
                entry.baseData = null
                entry.fetchedAt = 0L
                entry.diskChecked = false
                entry.isRefreshing = false
                entry.error = null
                entry.pendingMutations.clear()
                entry.state.value = Snapshot()
            }
            reloadOnSubscribeJobs.forEach { it.cancel() }
            reloadOnSubscribeJobs.clear()
            // 条目一律保留同一个 StateFlow：页面可能已拿到流但尚未开始收集，移除条目会让它永远收不到新账号数据
            val (observed, idle) = entries.entries.partition { it.value.state.subscriptionCount.value > 0 }
            val clearEpoch = epoch
            idle.forEach { (key, entry) ->
                reloadOnSubscribeJobs += scope.launch {
                    entry.state.subscriptionCount.first { it > 0 }
                    if (synchronized(stateLock) { epoch == clearEpoch }) observe(key)
                }
            }
            observed.map { it.key }
        }
        observedKeys.forEach { observe(it) }
    }

    private fun rollbackMutation(entry: Entry<V>, mutation: PendingMutation<V>, mutationEpoch: Long) {
        synchronized(stateLock) {
            if (epoch != mutationEpoch) return
            entry.pendingMutations.remove(mutation)
            publishLocked(entry)
        }
    }

    private fun touchOrCreateEntryLocked(key: K): Entry<V> {
        val existing = entries.remove(key)
        if (existing != null) {
            entries[key] = existing
            return existing
        }
        val created = Entry<V>()
        entries[key] = created
        // 仍被订阅的条目不淘汰，避免页面持有的流与后续写入脱节；全被订阅时允许暂时超出容量
        val iterator = entries.entries.iterator()
        while (entries.size > maxMemoryEntries && iterator.hasNext()) {
            val (oldestKey, oldest) = iterator.next()
            if (oldest === created || oldest.state.subscriptionCount.value > 0) continue
            iterator.remove()
            inFlightRefreshes.remove(oldestKey)?.cancel()
        }
        return created
    }

    private fun effectiveDataLocked(entry: Entry<V>): V? {
        var result = entry.baseData ?: return null
        for (mutation in entry.pendingMutations) {
            result = mutation.transform(result)
        }
        return result
    }

    private fun publishLocked(entry: Entry<V>) {
        entry.state.value = Snapshot(
            data = effectiveDataLocked(entry),
            isRefreshing = entry.isRefreshing,
            error = entry.error,
            fetchedAt = entry.fetchedAt
        )
    }

    private fun scheduleDiskWriteLocked(key: K, data: V, fetchedAt: Long, writeEpoch: Long) {
        val cache = metadataCache ?: return
        diskWriteJobs.remove(key)?.cancel()
        var job: Job? = null
        job = scope.launch(ioDispatcher) {
            try {
                if (diskWriteDebounceMs > 0L) delay(diskWriteDebounceMs)
                val stillValid = synchronized(stateLock) { epoch == writeEpoch }
                if (!stillValid) return@launch
                cache.write(diskKey(key), envelopeSerializer, DiskEnvelope(data, fetchedAt))
            } finally {
                synchronized(stateLock) {
                    if (diskWriteJobs[key] === job) {
                        diskWriteJobs.remove(key)
                    }
                }
            }
        }
        diskWriteJobs[key] = job
    }

    private suspend fun readDiskIfAvailable(key: K): DiskEnvelope<V>? {
        val cache = metadataCache ?: return null
        return withContext(ioDispatcher) {
            cache.read(diskKey(key), envelopeSerializer)
        }
    }

    private fun isTtlExpired(fetchedAt: Long): Boolean {
        if (ttlMs < 0L) return false
        return nowMs() - fetchedAt >= ttlMs
    }

    private fun isOnline(): Boolean = onlineState?.isOnline() ?: true

    private data class ObserveDecision<V>(
        val entry: Entry<V>,
        val epoch: Long,
        val needsDiskRead: Boolean,
        val shouldRefresh: Boolean
    )

    private sealed interface RefreshPlan<V> {
        data class CacheHit<V>(val data: V) : RefreshPlan<V>
        data class Join<V>(val deferred: Deferred<Result<V>>) : RefreshPlan<V>
        data class Run<V>(val deferred: Deferred<Result<V>>) : RefreshPlan<V>
    }

    private class AppliedMutation<V>(
        val mutation: PendingMutation<V>,
        val epoch: Long,
        val optimisticData: V
    )
}
