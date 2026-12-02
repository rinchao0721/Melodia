package com.lin0721.linmusic.core.librarystore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Test

class OrderedDiffTest {

    private class TrackItem(val id: Long, val title: String)

    @Test
    fun `远端新增按位置插入、删除移除、未变项保留旧对象引用`() {
        val t1 = TrackItem(1L, "old_1")
        val t2 = TrackItem(2L, "old_2")
        val t3 = TrackItem(3L, "old_3")
        val oldList = listOf(t1, t2, t3)

        val t1Remote = TrackItem(1L, "new_1")
        val t4New = TrackItem(4L, "added_4")
        val t3Remote = TrackItem(3L, "new_3")
        // 远端删除了 2，在 1 和 3 之间新增了 4
        val newList = listOf(t1Remote, t4New, t3Remote)

        val merged = mergeOrderedByKey(oldList, newList) { it.id }

        assertEquals(listOf(1L, 4L, 3L), merged.map { it.id })
        assertSame(t1, merged[0])
        assertSame(t4New, merged[1])
        assertSame(t3, merged[2])
        assertFalse(merged.any { it.id == 2L })
    }

    @Test
    fun `分页变体保留已加载详情引用并以远端 ID 顺序为准`() {
        val d1 = TrackItem(1L, "detail_1")
        val d2 = TrackItem(2L, "detail_2")
        val d3 = TrackItem(3L, "detail_3")
        val oldLoaded = mapOf(1L to d1, 2L to d2, 3L to d3)

        val d4New = TrackItem(4L, "detail_4")
        // 远端顺序变为 [3, 4, 1, 5]，2 被删除，5 尚未加载详情
        val merged = mergePagedByRemoteIds(
            remoteIds = listOf(3L, 4L, 1L, 5L),
            oldLoadedItems = oldLoaded,
            newLoadedItems = mapOf(1L to TrackItem(1L, "should_keep_old"), 4L to d4New)
        )

        assertEquals(listOf(3L, 4L, 1L, 5L), merged.orderedIds)
        assertEquals(listOf(5L), merged.unloadedIds)
        assertSame(d3, merged.loadedItems[3L])
        assertSame(d4New, merged.loadedItems[4L])
        assertSame(d1, merged.loadedItems[1L])
        assertFalse(2L in merged.loadedItems)
    }
}
