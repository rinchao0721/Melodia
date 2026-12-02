package com.lin0721.linmusic.core.playlistexternal

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistExternalCoverMetaStoreTest {

    private class CountingDataStore(
        private val delegate: DataStore<Preferences>
    ) : DataStore<Preferences> {
        var writeCount = 0
            private set

        override val data: Flow<Preferences> = delegate.data

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            writeCount++
            return delegate.updateData(transform)
        }
    }

    @Test
    fun `saveCoverMeta 与 markCustomCover 往返持久化且语义相同跳过写盘`() = runBlocking {
        val countingStore = CountingDataStore(InMemoryPreferencesStore())
        val store = PlaylistExternalTrackStore(countingStore, nowMs = { 1000L })
        val pid = PlaylistId.netease(1001L)
        val meta = PlaylistCoverMeta(
            isAutoCover = true,
            observedRemoteCover = "12345.jpg",
            remoteTopTrackAt = 8888L,
            isLikedPlaylist = false
        )

        store.saveCoverMeta(pid, meta)
        assertEquals(1, countingStore.writeCount)
        assertEquals(meta, store.allCoverMeta.first()[pid])

        // 语义完全一致时应跳过写盘
        store.saveCoverMeta(pid, meta.copy())
        assertEquals(1, countingStore.writeCount)

        // markCustomCover 锁定为自定义封面并保留原 remoteTopTrackAt，同样去重重复写入
        store.markCustomCover(pid, "https://p2.music.126.net/dir/99999.jpg?param=300y300")
        assertEquals(2, countingStore.writeCount)
        val marked = store.allCoverMeta.first()[pid]!!
        assertFalse(marked.isAutoCover)
        assertEquals("99999.jpg", marked.observedRemoteCover)
        assertEquals(8888L, marked.remoteTopTrackAt)

        store.markCustomCover(pid, "http://p1.music.126.net/other/99999.jpg")
        assertEquals(2, countingStore.writeCount)
    }

    @Test
    fun `clearPlaylist 同步清理封面元数据并安全处理负数键`() = runBlocking {
        val store = PlaylistExternalTrackStore(InMemoryPreferencesStore(), nowMs = { 2000L })
        val neteasePid = PlaylistId.netease(2001L)
        val kugouPid = PlaylistId.kugou("list:3001")

        store.saveCoverMeta(neteasePid, PlaylistCoverMeta(isAutoCover = false, observedRemoteCover = "a.jpg"))
        store.saveCoverMeta(kugouPid, PlaylistCoverMeta(isAutoCover = true, observedRemoteCover = "kg/b.jpg"))

        // 负数键（如 likedExternalKey）清理不应抛异常，也不误删正数歌单元数据
        store.clearPlaylist(likedExternalKey(999L))
        assertEquals(2, store.allCoverMeta.first().size)

        // 即使没有外部曲目条目，clearPlaylist 也应清掉对应封面元数据
        store.clearPlaylist(2001L)
        assertNull(store.allCoverMeta.first()[neteasePid])
        assertTrue(store.allCoverMeta.first().containsKey(kugouPid))

        store.clearPlaylist(kugouPid)
        assertTrue(store.allCoverMeta.first().isEmpty())
    }

    @Test
    fun `封面元数据不污染 LanLink snapshot 与幂等判断`() = runBlocking {
        val store = PlaylistExternalTrackStore(InMemoryPreferencesStore(), nowMs = { 5000L })
        val pid = PlaylistId.netease(3001L)
        val track = ExternalTrack(id = "q1", name = "Song", artists = "Artist", platform = MusicPlatform.QQ)

        store.add(3001L, listOf(track), now = 5000L)
        val snapshotBefore = store.snapshot()

        store.saveCoverMeta(pid, PlaylistCoverMeta(isAutoCover = false, observedRemoteCover = "custom.jpg", remoteTopTrackAt = 4000L))
        store.markCustomCover(PlaylistId.kugou("list:4001"), "https://imge.kugou.com/c.jpg")

        val snapshotAfter = store.snapshot()
        assertEquals(snapshotBefore, snapshotAfter)
        assertFalse(store.applyMergedRemoteSnapshot(snapshotBefore, now = 5000L))
    }
}
