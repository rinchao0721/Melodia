package com.lin0721.linmusic.core.deeplink

import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedAlbum
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.player.NowPlaying
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.artist.data.ArtistRepository
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.lang.reflect.Proxy

class LinkPreviewAndPlaybackTest {

    private inline fun <reified T> unsupportedProxy(): T =
        Proxy.newProxyInstance(
            T::class.java.classLoader,
            arrayOf(T::class.java)
        ) { _, method, _ ->
            throw UnsupportedOperationException("Unexpected call: ${method.name}")
        } as T

    private fun createResolver(
        qqFetcher: suspend (String) -> UnifiedTrack? = { null }
    ): LinkPreviewResolver = LinkPreviewResolver(
        playbackRepository = unsupportedProxy<PlaybackRepository>(),
        playlistRepository = unsupportedProxy<PlaylistRepository>(),
        artistRepository = unsupportedProxy<ArtistRepository>(),
        kugouPlaybackService = null,
        qqSongDetailFetcher = qqFetcher
    )

    @Test
    fun `resolves qq external song with fetched detail and falls back to title and artist when offline`() = runBlocking {
        val onlineResolver = createResolver { mid ->
            UnifiedTrack(
                id = TrackId.qq(mid),
                name = "晴天",
                artists = listOf(UnifiedArtist(name = "周杰伦")),
                artistNames = "周杰伦",
                album = UnifiedAlbum(name = "叶惠美"),
                durationMs = 269_000L,
                coverUrl = "https://y.gtimg.cn/music/photo_new/T002R300x300M000000MkMni19ClKG.jpg",
                qqSongId = 97773L
            )
        }
        val ready = onlineResolver.resolve(SongLinkTarget.ExternalSong(MusicPlatform.QQ, "0039MnYb0qxYhV"))!!
        assertEquals("晴天", ready.title)
        assertEquals("周杰伦 · 叶惠美", ready.subtitle)
        assertEquals(TrackId.qq("0039MnYb0qxYhV"), ready.queueItem?.effectiveTrackId)
        assertEquals(97773L, ready.queueItem?.external?.qqSongId)

        // 网络失败时保留携带的标题和歌手，仍可构造可播放 QueueItem
        val offlineResolver = createResolver { throw RuntimeException("network down") }
        val fallbackPreview = offlineResolver.resolve(
            SongLinkTarget.ExternalSong(
                platform = MusicPlatform.QQ,
                id = "0039MnYb0qxYhV",
                title = "晴天",
                artist = "周杰伦"
            )
        )!!
        assertEquals("晴天", fallbackPreview.title)
        assertEquals("周杰伦", fallbackPreview.subtitle)
        assertEquals(TrackId.qq("0039MnYb0qxYhV"), fallbackPreview.queueItem?.effectiveTrackId)

        // 既无网络又无标题歌手时返回 null，但 toFallbackQueueItem 仍可构造播放项
        assertNull(offlineResolver.resolve(SongLinkTarget.ExternalSong(MusicPlatform.QQ, "0039MnYb0qxYhV")))
    }

    @Test
    fun `constructs fallback queue items for kugou and qq external targets`() {
        val kugouItem = SongLinkTarget.ExternalSong(
            platform = MusicPlatform.KUGOU,
            id = "B5E3CA48FC0D01F01DB0B6BBA570480F",
            albumId = "215644565",
            title = "以我",
            artist = "张赫煊"
        ).toFallbackQueueItem()!!
        assertEquals(TrackId.kugou("b5e3ca48fc0d01f01db0b6bba570480f"), kugouItem.effectiveTrackId)
        assertEquals("215644565", kugouItem.kugouMeta?.albumId)
        assertEquals("以我", kugouItem.title)
        assertEquals("张赫煊", kugouItem.artist)

        val qqItem = SongLinkTarget.ExternalSong(
            platform = MusicPlatform.QQ,
            id = "0039MnYb0qxYhV",
            title = null,
            artist = null
        ).toFallbackQueueItem()
        assertNotNull(qqItem)
        assertEquals(TrackId.qq("0039MnYb0qxYhV"), qqItem?.effectiveTrackId)
        assertEquals("QQ 音乐单曲", qqItem?.title)
    }

    @Test
    fun `playLinkQueueItem and enqueueLinkQueueItemNext handle empty, existing, and new items`() {
        val controller = RecordingLinkController()
        val kugouItem = SongLinkTarget.ExternalSong(
            platform = MusicPlatform.KUGOU,
            id = "abc123",
            albumId = "456",
            title = "Song1",
            artist = "Artist1"
        ).toFallbackQueueItem()!!

        // 空队列直接建单曲队列
        controller.playLinkQueueItem(kugouItem, "链接")
        assertEquals(listOf(kugouItem), controller.queue.value)
        assertEquals("链接", controller.lastPlayContext)

        // 已在队列且当前暂停 -> 恢复播放而不重建队列
        controller.playWhenReady.value = false
        controller.playLinkQueueItem(kugouItem.copy(title = "Song1"), "链接")
        assertEquals(1, controller.toggleCalls)

        // 新曲目 -> 非破坏性插播下一首
        val qqItem = SongLinkTarget.ExternalSong(
            platform = MusicPlatform.QQ,
            id = "0039MnYb0qxYhV",
            title = "Song2",
            artist = "Artist2"
        ).toFallbackQueueItem()!!
        controller.playLinkQueueItem(qqItem, "链接")
        assertEquals(listOf(qqItem), controller.playedNextNow)

        // 下一首播放
        controller.enqueueLinkQueueItemNext(qqItem)
        assertEquals(listOf(qqItem), controller.addedNext)
    }

    private class RecordingLinkController : PlaybackController {
        override val isPlaying: StateFlow<Boolean> = MutableStateFlow(false)
        override val playWhenReady = MutableStateFlow(false)
        override val nowPlaying: StateFlow<NowPlaying?> = MutableStateFlow(null)
        override val currentPosition: StateFlow<Long> = MutableStateFlow(0L)
        override val duration: StateFlow<Long> = MutableStateFlow(0L)
        override val sleepTimerRemaining: StateFlow<Long> = MutableStateFlow(0L)
        override val playContext: StateFlow<String?> = MutableStateFlow(null)
        override val playSource: StateFlow<PlaySource?> = MutableStateFlow(null)
        override val currentIndex = MutableStateFlow(-1)
        override val playMode: StateFlow<PlayMode> = MutableStateFlow(PlayMode.LIST_LOOP)
        override val queue = MutableStateFlow<List<QueueItem>>(emptyList())
        override val currentQueueItem: StateFlow<QueueItem?> = MutableStateFlow(null)
        override val previousQueueItem: StateFlow<QueueItem?> = MutableStateFlow(null)
        override val nextQueueItem: StateFlow<QueueItem?> = MutableStateFlow(null)

        var lastPlayContext: String? = null
        var toggleCalls = 0
        val playedNextNow = mutableListOf<QueueItem>()
        val addedNext = mutableListOf<QueueItem>()

        override suspend fun initController() = Unit
        override fun playQueue(items: List<QueueItem>, startIndex: Int, playContext: String?, source: PlaySource?, startPositionMs: Long) {
            queue.value = items
            currentIndex.value = startIndex
            lastPlayContext = playContext
            playWhenReady.value = true
        }
        override fun playAudio(songId: Long, url: String, title: String, artist: String, coverUrl: String, startPosition: Long, playContext: String?) = Unit
        override fun addToPlayNext(items: List<QueueItem>) { addedNext += items }
        override fun playNextNow(item: QueueItem, startPositionMs: Long) { playedNextNow += item }
        override fun appendToQueue(items: List<QueueItem>) = Unit
        override fun extendQueue(source: PlaySource, items: List<QueueItem>) = Unit
        override fun playNext() = Unit
        override fun playPrevious() = Unit
        override fun skipToPrevious() = Unit
        override fun playAtIndex(index: Int) { currentIndex.value = index }
        override fun removeFromQueue(index: Int) = Unit
        override fun moveInQueue(from: Int, to: Int) = Unit
        override fun clearQueue() = Unit
        override fun stopAndClearQueue() = Unit
        override fun toggleShuffle() = Unit
        override fun toggleRepeat() = Unit
        override fun rotatePlayMode() = Unit
        override fun pause() = Unit
        override fun resume() = Unit
        override fun togglePlayPause() { toggleCalls++ }
        override fun seekTo(positionMs: Long) = Unit
        override fun reloadCurrentTrack() = Unit
        override fun setSleepTimer(minutes: Int) = Unit
        override fun setPositionUpdateInterval(intervalMs: Long) = Unit
        override fun cancelPendingSkip(): Boolean = false
        override fun disableRoaming() = Unit
        override fun disableIntelligence() = Unit
        override fun startPersonalFm(items: List<QueueItem>) = Unit
        override fun disablePersonalFm() = Unit
        override fun trashCurrentFmSong() = Unit
        override fun switchPersonalFmMode(mode: PersonalFmMode) = Unit
    }
}
