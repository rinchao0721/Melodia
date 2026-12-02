package com.lin0721.linmusic.core.librarystore

import com.lin0721.linmusic.core.auth.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// 监听账号或主平台切换，统一清空所有已注册 Store 的内存层并取消进行中的刷新
class LibraryStoreCoordinator(
    userPreferences: UserPreferences? = null,
    scope: CoroutineScope? = null
) {
    private val lock = Any()
    private val stores = LinkedHashSet<ClearableStore>()
    private var observeJob: Job? = null

    init {
        if (userPreferences != null && scope != null) {
            val activeAccountKeys = userPreferences.activeAccountsByPlatform
                .map { map -> map.mapValues { it.value.accountId.canonical } }
            observeJob = scope.launch {
                combine(
                    userPreferences.currentPlatform,
                    activeAccountKeys
                ) { platform, accounts ->
                    platform to accounts
                }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect {
                        clearAll()
                    }
            }
        }
    }

    fun register(store: ClearableStore) {
        synchronized(lock) {
            stores.add(store)
        }
    }

    fun unregister(store: ClearableStore) {
        synchronized(lock) {
            stores.remove(store)
        }
    }

    fun clearAll() {
        val snapshot = synchronized(lock) { stores.toList() }
        for (store in snapshot) {
            store.clearMemory()
        }
    }

    fun close() {
        observeJob?.cancel()
        observeJob = null
    }
}
