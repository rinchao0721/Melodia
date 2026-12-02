package com.lin0721.linmusic.core.librarystore

import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.cache.FakeOnlineState
import com.lin0721.linmusic.core.cache.testMetadataCache
import com.lin0721.linmusic.core.model.Album
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.model.PlaylistCreator
import com.lin0721.linmusic.core.model.PlaylistDetail
import com.lin0721.linmusic.core.model.PlaylistTrackId
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.preferences.PreferencesStores
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger

class PlaylistContentStoreTest {

    private lateinit var dir: File
    private lateinit var storeScope: CoroutineScope
    private var uid = 100L
    private var nowMs = 1_000_000L

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("melodia-playlist-store-test").toFile()
        storeScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun tearDown() {
        storeScope.cancel()
        dir.deleteRecursively()
    }

    private fun track(id: Long, name: String = "Track $id") = Track(
        id = id,
        name = name,
        ar = listOf(Artist(id = 1L, name = "Artist")),
        al = Album(id = 1L, name = "Album", picUrl = "https://example.com/$id.jpg")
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

    private open class StubRepo : PlaylistRepository {
        override fun getPlaylistDetail(id: Long): Flow<Result<PlaylistDetail>> =
            flowOf(Result.failure(UnsupportedOperationException()))
        override fun loadMoreTracks(trackIds: List<Long>): Flow<Result<List<Track>>> =
            flowOf(Result.success(emptyList()))
        override fun loadAllTracks(detail: PlaylistDetail): Flow<Result<List<Track>>> =
            flowOf(Result.success(detail.tracks))
        override fun getAlbumDetail(id: Long): Flow<Result<PlaylistDetail>> =
            flowOf(Result.failure(UnsupportedOperationException()))
        override fun subscribePlaylist(playlistId: Long, subscribe: Boolean): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))
        override fun subscribeAlbum(albumId: Long, subscribe: Boolean): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))
        override fun manipulatePlaylistTracks(op: String, playlistId: Long, trackIds: List<Long>): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))
        override fun renamePlaylist(playlistId: Long, name: String): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))
        override fun updateDescription(playlistId: Long, desc: String): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))
        override fun deletePlaylist(playlistId: Long): Flow<Result<Unit>> =
            flowOf(Result.success(Unit))
        override fun updatePlaylistCover(playlistId: Long, coverImgId: Long): Flow<Result<String>> =
            flowOf(Result.success(""))
    }

    @Test
    fun `增量合并保留未变曲目对象引用与已分页加载曲目`() = runBlocking {
        val t1Round1 = track(1L, "One")
        val t2Round1 = track(2L, "Two")
        val t3Paged = track(3L, "Three-Paged")
        val round = AtomicInteger(0)

        val repo = object : StubRepo() {
            override fun getPlaylistDetail(id: Long): Flow<Result<PlaylistDetail>> = flow {
                val n = round.incrementAndGet()
                if (n == 1) {
                    emit(
                        Result.success(
                            PlaylistDetail(
                                id = id,
                                name = "Test",
                                tracks = listOf(t1Round1, t2Round1),
                                trackIds = listOf(PlaylistTrackId(1L), PlaylistTrackId(2L), PlaylistTrackId(3L)),
                                trackCount = 3
                            )
                        )
                    )
                } else {
                    // 第二次远端返回：t1/t2 是新对象实例，新增 t4，未包含分页 t3
                    emit(
                        Result.success(
                            PlaylistDetail(
                                id = id,
                                name = "Test",
                                tracks = listOf(track(1L, "One-New"), track(2L, "Two-New"), track(4L, "Four")),
                                trackIds = listOf(
                                    PlaylistTrackId(1L),
                                    PlaylistTrackId(2L),
                                    PlaylistTrackId(3L),
                                    PlaylistTrackId(4L)
                                ),
                                trackCount = 4
                            )
                        )
                    )
                }
            }
        }

        val store = PlaylistContentStore(
            playlistRepository = repo,
            metadataCache = testMetadataCache(dir) { uid },
            onlineState = FakeOnlineState(true),
            ttlMs = 1_000L,
            diskWriteDebounceMs = 0L,
            nowMs = { nowMs },
            scope = storeScope
        )

        val key = PlaylistContentKey.Playlist(PlaylistId.netease(10L))
        val flow = store.observe(key)
        waitUntil { flow.value.data }

        // 分页追加第 3 首
        store.appendLoadedNeteaseTracks(10L, listOf(3L), listOf(t3Paged))
        assertEquals(listOf(1L, 2L, 3L), flow.value.data!!.detail.tracks.map { it.id })

        // TTL 过期后后台刷新
        nowMs += 2_000L
        store.observe(key)
        waitUntil { flow.value.data?.detail?.tracks?.takeIf { it.size == 4 } }

        val merged = flow.value.data!!.detail.tracks
        assertEquals(listOf(1L, 2L, 3L, 4L), merged.map { it.id })
        assertSame(t1Round1, merged[0])
        assertSame(t2Round1, merged[1])
        assertSame(t3Paged, merged[2])
    }

    @Test
    fun `乐观加歌失败回滚且无缓存时直接调接口并标脏`() = runBlocking {
        val fetchCount = AtomicInteger(0)
        val repo = object : StubRepo() {
            override fun getPlaylistDetail(id: Long): Flow<Result<PlaylistDetail>> = flow {
                fetchCount.incrementAndGet()
                emit(
                    Result.success(
                        PlaylistDetail(
                            id = id,
                            name = "P",
                            tracks = listOf(track(1L)),
                            trackIds = listOf(PlaylistTrackId(1L)),
                            trackCount = 1
                        )
                    )
                )
            }
        }
        val store = PlaylistContentStore(
            playlistRepository = repo,
            metadataCache = testMetadataCache(dir) { uid },
            onlineState = FakeOnlineState(true),
            diskWriteDebounceMs = 0L,
            nowMs = { nowMs },
            scope = storeScope
        )

        // 1. 无缓存时直接调远端并标脏
        var remoteCalled = false
        val uncachedRes = store.addNeteaseTracks(20L, listOf(track(2L))) {
            remoteCalled = true
            Result.success(Unit)
        }
        assertTrue(uncachedRes.isSuccess)
        assertTrue(remoteCalled)

        // 2. 有缓存时，失败回滚
        val key = PlaylistContentKey.Playlist(PlaylistId.netease(20L))
        val flow = store.observe(key)
        waitUntil { flow.value.data }

        val gate = CompletableDeferred<Result<Unit>>()
        val failJob = run {
            val res = store.addNeteaseTracks(20L, listOf(track(99L))) {
                assertEquals(listOf(1L, 99L), flow.value.data!!.detail.tracks.map { it.id })
                Result.failure(IllegalStateException("fail"))
            }
            res
        }
        assertTrue(failJob.isFailure)
        assertEquals(listOf(1L), flow.value.data!!.detail.tracks.map { it.id })
        gate.cancel()
    }

    @Test
    fun `取消红心后立即从已缓存的我喜欢的音乐移除，账号切换清空内存`() = runBlocking {
        val prefs = UserPreferences(PreferencesStores.get(File(dir, "user.preferences_pb")))
        prefs.upsertPlatformAccount(
            StoredAccount(uid = 100L, nickname = "UserA", platform = MusicPlatform.NETEASE),
            activate = true
        )
        val coordinator = LibraryStoreCoordinator(prefs, storeScope)
        val repo = object : StubRepo() {
            override fun getPlaylistDetail(id: Long): Flow<Result<PlaylistDetail>> = flowOf(
                Result.success(
                    PlaylistDetail(
                        id = id,
                        name = "UserA喜欢的音乐",
                        creator = PlaylistCreator(userId = 100L, nickname = "UserA"),
                        tracks = listOf(track(1L), track(2L)),
                        trackIds = listOf(PlaylistTrackId(1L), PlaylistTrackId(2L)),
                        trackCount = 2
                    )
                )
            )
            override fun getAlbumDetail(id: Long): Flow<Result<PlaylistDetail>> = flowOf(
                Result.success(PlaylistDetail(id = id, name = "Album $id", tracks = listOf(track(10L))))
            )
        }
        val store = PlaylistContentStore(
            playlistRepository = repo,
            userPreferences = prefs,
            metadataCache = testMetadataCache(dir) { uid },
            onlineState = FakeOnlineState(true),
            diskWriteDebounceMs = 0L,
            nowMs = { nowMs },
            scope = storeScope,
            coordinator = coordinator
        )

        val likedKey = PlaylistContentKey.Playlist(PlaylistId.netease(888L))
        val flow = store.observe(likedKey)
        waitUntil { flow.value.data }

        store.onNeteaseSongLikeChanged(songId = 1L, like = false)
        assertEquals(listOf(2L), flow.value.data!!.detail.tracks.map { it.id })

        // 专辑也可入 Store
        val albumFlow = store.observe(PlaylistContentKey.Album(AlbumId.netease(50L)))
        waitUntil { albumFlow.value.data }
        assertTrue(albumFlow.value.data!!.isAlbum)
        assertFalse(flow.value.data!!.isAlbum)

        // 切号清空内存
        prefs.upsertPlatformAccount(
            StoredAccount(uid = 200L, nickname = "UserB", platform = MusicPlatform.NETEASE),
            activate = true
        )
        waitUntil { if (flow.value.data == null) true else null }
        assertNull(flow.value.data)
        coordinator.close()
    }
}
