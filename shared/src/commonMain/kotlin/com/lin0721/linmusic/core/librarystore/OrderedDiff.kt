package com.lin0721.linmusic.core.librarystore

// 按远端 ID 顺序合并分页详情后返回的结果
data class MergedPagedItems<K, V>(
    val orderedIds: List<K>,
    val loadedItems: Map<K, V>,
    val unloadedIds: List<K>
)

// 有序 diff 合并：远端新增按远端位置插入，远端删除移除，未变项保留旧对象引用
fun <T, K> mergeOrderedByKey(
    oldList: List<T>,
    newList: List<T>,
    keySelector: (T) -> K
): List<T> {
    if (oldList.isEmpty()) return newList
    if (newList.isEmpty()) return emptyList()
    val oldByKey = HashMap<K, T>(oldList.size)
    for (item in oldList) {
        oldByKey.putIfAbsent(keySelector(item), item)
    }
    return newList.map { newItem ->
        oldByKey[keySelector(newItem)] ?: newItem
    }
}

// 有序 diff 合并：内容未变时保留旧对象引用，内容变化时采用远端新对象
fun <T, K> mergeOrderedIfEqual(
    oldList: List<T>,
    newList: List<T>,
    keySelector: (T) -> K
): List<T> {
    if (oldList.isEmpty()) return newList
    if (newList.isEmpty()) return emptyList()
    val oldByKey = HashMap<K, T>(oldList.size)
    for (item in oldList) {
        oldByKey.putIfAbsent(keySelector(item), item)
    }
    return newList.map { newItem ->
        val existing = oldByKey[keySelector(newItem)]
        if (existing != null && existing == newItem) existing else newItem
    }
}

// 分页场景有序合并：保留已加载详情的旧对象引用，未加载 ID 列表以远端顺序为准
fun <K, V> mergePagedByRemoteIds(
    remoteIds: List<K>,
    oldLoadedItems: Map<K, V>,
    newLoadedItems: Map<K, V> = emptyMap()
): MergedPagedItems<K, V> {
    if (remoteIds.isEmpty()) {
        return MergedPagedItems(
            orderedIds = emptyList(),
            loadedItems = emptyMap(),
            unloadedIds = emptyList()
        )
    }
    val mergedLoaded = LinkedHashMap<K, V>(remoteIds.size)
    val unloaded = ArrayList<K>()
    for (id in remoteIds) {
        val existing = oldLoadedItems[id] ?: newLoadedItems[id]
        if (existing != null) {
            mergedLoaded[id] = existing
        } else {
            unloaded.add(id)
        }
    }
    return MergedPagedItems(
        orderedIds = remoteIds,
        loadedItems = mergedLoaded,
        unloadedIds = unloaded
    )
}
