package com.lin0721.linmusic.core.librarystore

// 统一的数据快照：页面据此区分首次加载、后台刷新与错误回退
data class Snapshot<T>(
    val data: T? = null,
    val isRefreshing: Boolean = false,
    val error: Throwable? = null,
    val fetchedAt: Long = 0L
)

// 集中定义各业务域缓存 TTL 与默认容量常量
object LibraryStoreDefaults {
    const val PLAYLIST_CONTENT_TTL_MS: Long = 5 * 60 * 1000L
    const val LIBRARY_LIST_TTL_MS: Long = 2 * 60 * 1000L
    const val DEFAULT_PLAYLIST_LRU_CAPACITY: Int = 20
    const val DEFAULT_DISK_WRITE_DEBOUNCE_MS: Long = 300L
}

// 支持账号或平台切换时统一清空内存层的 Store 抽象
interface ClearableStore {
    fun clearMemory()
}
