package com.lin0721.linmusic.core.auth

import com.lin0721.linmusic.core.source.MusicPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlatformAvatarUrlTest {

    @Test
    fun neteaseReturnsNeteaseAvatarWithParam() {
        val url = resolveCurrentPlatformAvatarUrl(
            currentPlatform = MusicPlatform.NETEASE,
            neteaseAvatarUrl = "https://p1.music.126.net/avatar.jpg",
            kugouAvatarUrl = "https://imge.kugou.com/avatar.jpg",
            isKugouEnabled = true,
            neteaseSizeParam = "200y200"
        )
        assertEquals("https://p1.music.126.net/avatar.jpg?param=200y200", url)
    }

    @Test
    fun kugouReturnsKugouAvatarWithoutNeteaseParam() {
        val url = resolveCurrentPlatformAvatarUrl(
            currentPlatform = MusicPlatform.KUGOU,
            neteaseAvatarUrl = "https://p1.music.126.net/avatar.jpg",
            kugouAvatarUrl = "https://imge.kugou.com/avatar.jpg",
            isKugouEnabled = true,
            neteaseSizeParam = "200y200"
        )
        assertEquals("https://imge.kugou.com/avatar.jpg", url)
    }

    @Test
    fun localModeReturnsNull() {
        val url = resolveCurrentPlatformAvatarUrl(
            currentPlatform = MusicPlatform.LOCAL,
            neteaseAvatarUrl = "https://p1.music.126.net/avatar.jpg",
            kugouAvatarUrl = "https://imge.kugou.com/avatar.jpg",
            isKugouEnabled = true,
            neteaseSizeParam = "200y200"
        )
        assertNull(url)
    }

    @Test
    fun emptyAvatarDoesNotFallbackToOtherPlatform() {
        val kugouEmpty = resolveCurrentPlatformAvatarUrl(
            currentPlatform = MusicPlatform.KUGOU,
            neteaseAvatarUrl = "https://p1.music.126.net/avatar.jpg",
            kugouAvatarUrl = "   ",
            isKugouEnabled = true,
            neteaseSizeParam = "200y200"
        )
        assertNull(kugouEmpty)

        val neteaseEmpty = resolveCurrentPlatformAvatarUrl(
            currentPlatform = MusicPlatform.NETEASE,
            neteaseAvatarUrl = null,
            kugouAvatarUrl = "https://imge.kugou.com/avatar.jpg",
            isKugouEnabled = true,
            neteaseSizeParam = "200y200"
        )
        assertNull(neteaseEmpty)
    }

    @Test
    fun kugouDisabledReturnsNull() {
        val url = resolveCurrentPlatformAvatarUrl(
            currentPlatform = MusicPlatform.KUGOU,
            neteaseAvatarUrl = "https://p1.music.126.net/avatar.jpg",
            kugouAvatarUrl = "https://imge.kugou.com/avatar.jpg",
            isKugouEnabled = false,
            neteaseSizeParam = "200y200"
        )
        assertNull(url)
    }
}
