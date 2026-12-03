package com.lin0721.linmusic.core.download.data

import com.lin0721.linmusic.core.download.DownloadRecord
import com.lin0721.linmusic.core.platform.KugouTrackMeta
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.player.data.FreeTrialInfo
import com.lin0721.linmusic.core.player.data.SongPlaybackInfo
import com.lin0721.linmusic.core.player.data.SongUrlItem
import com.lin0721.linmusic.core.plugin.PluginDownloadLink
import com.lin0721.linmusic.core.plugin.PluginTrackQuery
import com.lin0721.linmusic.core.source.MusicPlatform
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadUrlResolverTest {

    private val query = PluginTrackQuery("1", "歌", "歌手", "专辑", 240_000, MusicPlatform.NETEASE)

    private class Fixture(
        private val response: SongDownloadUrlResponse,
        private val fallback: Boolean = true,
        private val link: PluginDownloadLink? = null,
        private val pluginThrows: Boolean = false,
        private val platformInfo: SongPlaybackInfo? = null
    ) {
        var pluginCalls = 0
            private set
        var pluginLevel: String? = null
            private set

        val resolver = DownloadUrlResolver(
            official = { _, _ -> response },
            fallbackEnabled = { fallback },
            plugins = { _, level ->
                pluginCalls++
                pluginLevel = level
                if (pluginThrows) throw IllegalStateException("插件出错")
                link
            },
            platformResolver = { _, _, _, _ -> platformInfo }
        )
    }

    private fun official(url: String?, encodeType: String? = "mp3", level: String? = "exhigh", time: Long = 0, code: Int = 200) =
        SongDownloadUrlResponse(code, SongDownloadUrlItem(url = url, size = 4096, level = level, encodeType = encodeType, time = time))

    private fun link(url: String = "https://cdn.example.com/a.flac", type: String? = null, quality: String? = null, headers: Map<String, String> = emptyMap()) =
        PluginDownloadLink(url, type, quality, headers)

    private fun ready(outcome: DownloadUrlOutcome): ResolvedDownload = (outcome as DownloadUrlOutcome.Ready).download

    private fun rejected(outcome: DownloadUrlOutcome): String = (outcome as DownloadUrlOutcome.Rejected).reason

    @Test
    fun `官方链接可用时不询问插件`() = runBlocking {
        val fixture = Fixture(official("https://music.126.net/a.mp3"), link = link())
        val download = ready(fixture.resolver.resolve(1, "exhigh", query))
        assertEquals("https://music.126.net/a.mp3", download.url)
        assertEquals("mp3", download.encodeType)
        assertEquals(4096L, download.size)
        assertEquals("exhigh", download.level)
        assertFalse(download.fromPlugin)
        assertEquals(0, fixture.pluginCalls)
    }

    @Test
    fun `换源开关关闭时按官方原因失败且不询问插件`() = runBlocking {
        val fixture = Fixture(SongDownloadUrlResponse(code = -1), fallback = false, link = link())
        assertEquals("获取下载链接失败", rejected(fixture.resolver.resolve(1, "exhigh", query)))
        assertEquals(0, fixture.pluginCalls)
    }

    @Test
    fun `官方失败时使用插件链接并传入请求音质`() = runBlocking {
        val fixture = Fixture(SongDownloadUrlResponse(code = -1), link = link(quality = "lossless"))
        val download = ready(fixture.resolver.resolve(1, "hires", query))
        assertTrue(download.fromPlugin)
        assertEquals("https://cdn.example.com/a.flac", download.url)
        assertEquals("flac", download.encodeType)
        assertEquals(0L, download.size)
        assertEquals("lossless", download.level)
        assertEquals("hires", fixture.pluginLevel)
    }

    @Test
    fun `官方只有试听时询问插件，插件没有结果保留试听原因`() = runBlocking {
        val trial = official("https://music.126.net/trial.mp3", time = 30_000)
        assertTrue(ready(Fixture(trial, link = link()).resolver.resolve(1, "standard", query)).fromPlugin)
        assertEquals("该音质仅支持试听，需要 VIP/购买后才能完整下载", rejected(Fixture(trial).resolver.resolve(1, "standard", query)))
    }

    @Test
    fun `云盘短片段时长与期望吻合时不判试听且不触发换源`() = runBlocking {
        val shortClipQuery = query.copy(durationMs = 30_000L)
        val clipResponse = official("https://music.126.net/cloud_clip.mp3", time = 30_000L)
        val fixture = Fixture(clipResponse, link = link())
        val download = ready(fixture.resolver.resolve(1, "exhigh", shortClipQuery))
        assertEquals("https://music.126.net/cloud_clip.mp3", download.url)
        assertFalse(download.fromPlugin)
        assertEquals(0, fixture.pluginCalls)
    }

    @Test
    fun `短音频期望时长未知或带有 freeTrialInfo 时仍判试听`() = runBlocking {
        val clipResponse = official("https://music.126.net/clip.mp3", time = 30_000L)
        val unknownDurationQuery = query.copy(durationMs = 0L)
        assertEquals(
            "该音质仅支持试听，需要 VIP/购买后才能完整下载",
            rejected(Fixture(clipResponse, fallback = false).resolver.resolve(1, "standard", unknownDurationQuery))
        )

        val trialWithInfo = SongDownloadUrlResponse(
            200,
            SongDownloadUrlItem(
                url = "https://music.126.net/trial.mp3",
                size = 4096,
                level = "standard",
                encodeType = "mp3",
                time = 30_000L,
                freeTrialInfo = FreeTrialInfo(start = 0, end = 30_000)
            )
        )
        assertEquals(
            "该音质仅支持试听，需要 VIP/购买后才能完整下载",
            rejected(Fixture(trialWithInfo, fallback = false).resolver.resolve(1, "standard", query.copy(durationMs = 30_000L)))
        )
    }

    @Test
    fun `无损被静默降级时询问插件，插件没有结果保留会员原因`() = runBlocking {
        val downgraded = official("https://music.126.net/a.mp3", encodeType = "mp3", level = "exhigh")
        val fixture = Fixture(downgraded, link = link())
        assertTrue(ready(fixture.resolver.resolve(1, "lossless", query)).fromPlugin)
        assertEquals(1, fixture.pluginCalls)
        assertEquals("需要更高会员等级才能下载该音质", rejected(Fixture(downgraded).resolver.resolve(1, "lossless", query)))
    }

    @Test
    fun `插件抛异常视为没有结果`() = runBlocking {
        val fixture = Fixture(SongDownloadUrlResponse(code = -1), pluginThrows = true)
        assertEquals("获取下载链接失败", rejected(fixture.resolver.resolve(1, "standard", query)))
    }

    @Test
    fun `格式优先取插件声明，其次链接后缀，最后按 mp3`() = runBlocking {
        suspend fun typeOf(link: PluginDownloadLink) =
            ready(Fixture(SongDownloadUrlResponse(code = -1), link = link).resolver.resolve(1, "standard", query)).encodeType
        assertEquals("m4a", typeOf(link(url = "https://cdn.example.com/a.flac", type = "M4A")))
        assertEquals("flac", typeOf(link(url = "https://cdn.example.com/a.flac?sign=1#x", type = "../exe")))
        assertEquals("mp3", typeOf(link(url = "https://cdn.example.com/stream?id=9")))
    }

    @Test
    fun `插件音质不认识时按 standard 记录`() = runBlocking {
        val download = ready(Fixture(SongDownloadUrlResponse(code = -1), link = link(quality = "ultra")).resolver.resolve(1, "hires", query))
        assertEquals("standard", download.level)
    }

    @Test
    fun `请求头丢弃宿主控制项、非 ASCII 取值与非法项`() = runBlocking {
        val headers = mapOf(
            "Referer" to "https://example.com/",
            "User-Agent" to "Mozilla/5.0\tTest",
            "range" to "bytes=0-",
            "Accept-Encoding" to "gzip, br",
            "Host" to "evil.example.com",
            "If-None-Match" to "abc",
            "X-Title" to "歌曲",
            "Bad Name" to "x",
            "X-Inject" to "a\r\nHost: evil"
        )
        val download = ready(Fixture(SongDownloadUrlResponse(code = -1), link = link(headers = headers)).resolver.resolve(1, "standard", query))
        assertEquals(mapOf("Referer" to "https://example.com/", "User-Agent" to "Mozilla/5.0\tTest"), download.headers)
    }

    @Test
    fun `格式不合法的插件链接视为没有结果`() = runBlocking {
        for (url in listOf("https://", "https://a b.com/x.mp3")) {
            val fixture = Fixture(SongDownloadUrlResponse(code = -1), link = link(url = url))
            assertEquals("获取下载链接失败", rejected(fixture.resolver.resolve(1, "standard", query)))
        }
    }

    @Test
    fun `插件音质不高于已有文件时判定为不更好`() {
        fun record(quality: String) = DownloadRecord(1, "file", quality, 0, 1, "歌", "歌手")
        val fromPlugin = ResolvedDownload("https://cdn.example.com/a.flac", "flac", 0, "standard", emptyMap(), fromPlugin = true)
        assertTrue(fromPlugin.notBetterThan(record("exhigh")))
        assertTrue(fromPlugin.notBetterThan(record("standard")))
        assertFalse(fromPlugin.copy(level = "lossless").notBetterThan(record("exhigh")))
        assertFalse(fromPlugin.notBetterThan(null))
        assertFalse(fromPlugin.copy(fromPlugin = false).notBetterThan(record("exhigh")))
    }

    @Test
    fun `酷狗官方直链可用时不询问插件且推断格式`() = runBlocking {
        val kugouTrack = TrackId.kugou("aabbccdd")
        val kugouQuery = PluginTrackQuery("aabbccdd", "酷狗歌", "歌手", "专辑", 200_000, MusicPlatform.KUGOU)
        val fixture = Fixture(
            response = SongDownloadUrlResponse(code = -1),
            link = link(),
            platformInfo = SongPlaybackInfo(
                url = "https://trackercdn.kugou.com/song.flac?sign=1",
                isFreeTrial = false,
                level = "lossless"
            )
        )
        val download = ready(fixture.resolver.resolvePlatform(kugouTrack, "lossless", kugouQuery, KugouTrackMeta("aabbccdd")))
        assertFalse(download.fromPlugin)
        assertEquals("flac", download.encodeType)
        assertEquals("lossless", download.level)
        assertEquals(0, fixture.pluginCalls)
    }

    @Test
    fun `酷狗官方仅试听或失败时回退插件，关闭换源则保留试听原因`() = runBlocking {
        val kugouTrack = TrackId.kugou("aabbccdd")
        val kugouQuery = PluginTrackQuery("aabbccdd", "酷狗歌", "歌手", "专辑", 200_000, MusicPlatform.KUGOU)
        val trialInfo = SongPlaybackInfo(url = "https://cdn.kugou.com/trial.mp3", isFreeTrial = true, level = "exhigh")

        val fallbackReady = ready(
            Fixture(
                response = SongDownloadUrlResponse(code = -1),
                fallback = true,
                link = link(url = "https://cdn.example.com/full.mp3", quality = "exhigh"),
                platformInfo = trialInfo
            ).resolver.resolvePlatform(kugouTrack, "exhigh", kugouQuery)
        )
        assertTrue(fallbackReady.fromPlugin)
        assertEquals("https://cdn.example.com/full.mp3", fallbackReady.url)

        val rejectedReason = rejected(
            Fixture(
                response = SongDownloadUrlResponse(code = -1),
                fallback = false,
                link = link(),
                platformInfo = trialInfo
            ).resolver.resolvePlatform(kugouTrack, "exhigh", kugouQuery)
        )
        assertEquals("该音质仅支持试听，需要 VIP/购买后才能完整下载", rejectedReason)
    }

    @Test
    fun `平台总开关关闭时跳过官方下载解析并按换源开关回退插件或拒绝`() = runBlocking {
        val kugouTrack = TrackId.kugou("aabbccdd")
        val kugouQuery = PluginTrackQuery("aabbccdd", "酷狗歌", "歌手", "专辑", 200_000, MusicPlatform.KUGOU)
        var platformCalls = 0
        var pluginCalls = 0

        val resolverWithFallback = DownloadUrlResolver(
            official = { _, _ -> SongDownloadUrlResponse(code = -1) },
            fallbackEnabled = { true },
            plugins = { _, _ ->
                pluginCalls++
                link(url = "https://cdn.example.com/plugin.mp3", quality = "exhigh")
            },
            platformResolver = { _, _, _, _ ->
                platformCalls++
                SongPlaybackInfo(url = "https://trackercdn.kugou.com/official.mp3")
            },
            isPlatformEnabled = { it != MusicPlatform.KUGOU }
        )

        val fallbackDownload = ready(resolverWithFallback.resolvePlatform(kugouTrack, "exhigh", kugouQuery))
        assertEquals(0, platformCalls)
        assertEquals(1, pluginCalls)
        assertTrue(fallbackDownload.fromPlugin)

        val resolverNoFallback = DownloadUrlResolver(
            official = { _, _ -> SongDownloadUrlResponse(code = -1) },
            fallbackEnabled = { false },
            platformResolver = { _, _, _, _ ->
                platformCalls++
                SongPlaybackInfo(url = "https://trackercdn.kugou.com/official.mp3")
            },
            isPlatformEnabled = { it != MusicPlatform.KUGOU }
        )
        assertEquals("该平台总开关已关闭", rejected(resolverNoFallback.resolvePlatform(kugouTrack, "exhigh", kugouQuery)))
        assertEquals(0, platformCalls)
    }

    @Test
    fun `官方下载链接缺失时可通过播放器直链兜底且跳过试听片段`() = runBlocking {
        val fallbackResolver = DownloadUrlResolver(
            official = { _, _ -> SongDownloadUrlResponse(code = -1) },
            fallbackEnabled = { false },
            playerUrlFallback = { _, _ ->
                SongUrlItem(
                    id = 1L,
                    url = "https://cdn.example.com/podcast.mp3",
                    size = 8192L,
                    type = "mp3",
                    level = "exhigh",
                    freeTrialInfo = null
                )
            }
        )
        val outcome = ready(fallbackResolver.resolve(1L, "exhigh", query, preferPlayerFallback = true))
        assertEquals("https://cdn.example.com/podcast.mp3", outcome.url)
        assertEquals("mp3", outcome.encodeType)
        assertFalse(outcome.fromPlugin)

        val trialFallback = DownloadUrlResolver(
            official = { _, _ -> SongDownloadUrlResponse(code = -1) },
            fallbackEnabled = { false },
            playerUrlFallback = { _, _ ->
                SongUrlItem(
                    id = 1L,
                    url = "https://cdn.example.com/trial.mp3",
                    freeTrialInfo = FreeTrialInfo(0, 30)
                )
            }
        )
        assertEquals("获取下载链接失败", rejected(trialFallback.resolve(1L, "exhigh", query, preferPlayerFallback = true)))
    }

    @Test
    fun `开启降级开关时从首次响应读取实际可用最高音质且不重复探测`() = runBlocking {
        // 场景1：请求 lossless 时 download/url/v1 无直链，仅对播客触发一次 player/url/v1 兜底并返回 exhigh MP3
        var officialCalls = 0
        var playerCalls = 0
        val podcastResolver = DownloadUrlResolver(
            official = { _, _ ->
                officialCalls++
                SongDownloadUrlResponse(code = -1)
            },
            fallbackEnabled = { false },
            playerUrlFallback = { _, _ ->
                playerCalls++
                SongUrlItem(id = 1L, url = "https://cdn.example.com/320.mp3", size = 5120, type = "mp3", level = "exhigh")
            },
            downgradeFallbackEnabled = { true }
        )
        val picked = ready(podcastResolver.resolve(1L, "lossless", query, preferPlayerFallback = true))
        assertEquals("https://cdn.example.com/320.mp3", picked.url)
        assertEquals("exhigh", picked.level)
        assertEquals("mp3", picked.encodeType)
        assertEquals(1, officialCalls)
        assertEquals(1, playerCalls)

        // 场景2：download/url/v1 首次响应直接返回被降级的 compressed MP3，不再发第二次请求
        var officialDowngradeCalls = 0
        var playerUnusedCalls = 0
        val downgradedResolver = DownloadUrlResolver(
            official = { _, _ ->
                officialDowngradeCalls++
                SongDownloadUrlResponse(200, SongDownloadUrlItem(url = "https://cdn.example.com/downgraded.mp3", size = 2048, level = "standard", encodeType = "mp3"))
            },
            fallbackEnabled = { false },
            playerUrlFallback = { _, _ ->
                playerUnusedCalls++
                null
            },
            downgradeFallbackEnabled = { true }
        )
        val fromFirstResponse = ready(downgradedResolver.resolve(1L, "lossless", query, preferPlayerFallback = true))
        assertEquals("https://cdn.example.com/downgraded.mp3", fromFirstResponse.url)
        assertEquals("standard", fromFirstResponse.level)
        assertEquals(1, officialDowngradeCalls)
        assertEquals(0, playerUnusedCalls)
    }

    @Test
    fun `普通歌曲开启降级开关时直接使用首次响应降级音质且优先于低音质插件`() = runBlocking {
        // 1) 官方 lossless 被降级为 exhigh，插件仅提供 standard -> 保留官方 exhigh，且只请求一次官方接口
        var officialCalls = 0
        val resolver = DownloadUrlResolver(
            official = { _, _ ->
                officialCalls++
                SongDownloadUrlResponse(200, SongDownloadUrlItem(url = "https://music.126.net/320.mp3", size = 4096, level = "exhigh", encodeType = "mp3"))
            },
            fallbackEnabled = { true },
            plugins = { _, _ -> link(url = "https://cdn.example.com/plugin-128.mp3", quality = "standard") },
            downgradeFallbackEnabled = { true }
        )
        val result = ready(resolver.resolve(1L, "lossless", query))
        assertFalse(result.fromPlugin)
        assertEquals("exhigh", result.level)
        assertEquals("https://music.126.net/320.mp3", result.url)
        assertEquals(1, officialCalls)

        // 2) 插件若有真正无损且官方降级到 exhigh -> 仍优先使用插件无损
        val pluginLosslessResolver = DownloadUrlResolver(
            official = { _, _ ->
                SongDownloadUrlResponse(200, SongDownloadUrlItem(url = "https://music.126.net/320.mp3", size = 4096, level = "exhigh", encodeType = "mp3"))
            },
            fallbackEnabled = { true },
            plugins = { _, _ -> link(url = "https://cdn.example.com/plugin.flac", quality = "lossless") },
            downgradeFallbackEnabled = { true }
        )
        val pluginPicked = ready(pluginLosslessResolver.resolve(1L, "lossless", query))
        assertTrue(pluginPicked.fromPlugin)
        assertEquals("lossless", pluginPicked.level)
    }

    @Test
    fun `跨平台曲目开启降级开关时直接使用首次解析返回的实际可用最高音质`() = runBlocking {
        val kugouTrack = TrackId.kugou("aabbccdd")
        val kugouQuery = PluginTrackQuery("aabbccdd", "酷狗歌", "歌手", "专辑", 200_000, MusicPlatform.KUGOU)
        var platformCalls = 0
        val resolver = DownloadUrlResolver(
            official = { _, _ -> SongDownloadUrlResponse(code = -1) },
            fallbackEnabled = { false },
            platformResolver = { _, _, _, _ ->
                platformCalls++
                SongPlaybackInfo(url = "https://trackercdn.kugou.com/320.mp3", level = "exhigh", isFreeTrial = false)
            },
            downgradeFallbackEnabled = { true }
        )
        val picked = ready(resolver.resolvePlatform(kugouTrack, "lossless", kugouQuery))
        assertEquals("https://trackercdn.kugou.com/320.mp3", picked.url)
        assertEquals("exhigh", picked.level)
        assertEquals("mp3", picked.encodeType)
        assertEquals(1, platformCalls)
    }

    @Test
    fun `跨平台曲目关闭降级开关时官方返回压缩格式仍直接下载且不询问插件`() = runBlocking {
        val kugouTrack = TrackId.kugou("aabbccdd")
        val kugouQuery = PluginTrackQuery("aabbccdd", "酷狗歌", "歌手", "专辑", 200_000, MusicPlatform.KUGOU)
        val fixture = Fixture(
            response = SongDownloadUrlResponse(code = -1),
            link = link(quality = "lossless"),
            platformInfo = SongPlaybackInfo(url = "https://trackercdn.kugou.com/320.mp3", level = "exhigh", isFreeTrial = false)
        )
        val download = ready(fixture.resolver.resolvePlatform(kugouTrack, "lossless", kugouQuery))
        assertFalse(download.fromPlugin)
        assertEquals("https://trackercdn.kugou.com/320.mp3", download.url)
        assertEquals(0, fixture.pluginCalls)
    }

    @Test
    fun `普通歌曲官方无下载直链时不改用播放链接`() = runBlocking {
        var playerCalls = 0
        val resolver = DownloadUrlResolver(
            official = { _, _ -> official(null) },
            fallbackEnabled = { false },
            playerUrlFallback = { _, _ ->
                playerCalls++
                SongUrlItem(id = 1L, url = "https://music.126.net/play.mp3", level = "exhigh", type = "mp3")
            }
        )
        assertEquals("获取下载链接失败", rejected(resolver.resolve(1L, "exhigh", query)))
        assertEquals(0, playerCalls)
    }

    @Test
    fun `dolby 属于无损及以上档位，被静默降级为压缩格式时按权限不足处理，未降级则保留 dolby`() = runBlocking {
        val downgraded = official("https://music.126.net/a.mp3", encodeType = "mp3", level = "exhigh")
        assertEquals(
            "需要更高会员等级才能下载该音质",
            rejected(Fixture(downgraded, fallback = false).resolver.resolve(1L, "dolby", query))
        )

        val directDolby = official("https://music.126.net/a.ec3", encodeType = "ec3", level = "dolby")
        val readyDolby = ready(Fixture(directDolby, fallback = false).resolver.resolve(1L, "dolby", query))
        assertEquals("dolby", readyDolby.level)
        assertEquals("ec3", readyDolby.encodeType)
        assertFalse(readyDolby.fromPlugin)
    }

    @Test
    fun `官方返回外层200但无直链时按内层状态码与权限细分拒绝原因`() = runBlocking {
        val needVip = SongDownloadUrlResponse(
            code = 200,
            data = SongDownloadUrlItem(id = 1L, url = null, code = -105, fee = 1, payed = 0)
        )
        assertEquals(
            "需要 VIP 或购买后才能下载该歌曲",
            rejected(Fixture(needVip, fallback = false).resolver.resolve(1L, "exhigh", query))
        )

        val restricted = SongDownloadUrlResponse(
            code = 200,
            data = SongDownloadUrlItem(id = 1L, url = null, code = -110, fee = 0)
        )
        assertEquals(
            "暂无版权或当前网络/地区受限，无法下载",
            rejected(Fixture(restricted, fallback = false).resolver.resolve(1L, "exhigh", query))
        )

        val feeBlocked = SongDownloadUrlResponse(
            code = 200,
            data = SongDownloadUrlItem(
                id = 1L,
                url = null,
                code = 404,
                fee = 1,
                payed = 0,
                freeTrialPrivilege = com.lin0721.linmusic.core.player.data.FreeTrialPrivilege(cannotListenReason = 1)
            )
        )
        assertEquals(
            "需要 VIP 或购买后才能下载该歌曲",
            rejected(Fixture(feeBlocked, fallback = false).resolver.resolve(1L, "exhigh", query))
        )

        val albumFeeBlocked = SongDownloadUrlResponse(
            code = 200,
            data = SongDownloadUrlItem(id = 1L, url = null, code = 404, fee = 4, payed = 0)
        )
        assertEquals(
            "需要 VIP 或购买后才能下载该歌曲",
            rejected(Fixture(albumFeeBlocked, fallback = false).resolver.resolve(1L, "exhigh", query))
        )

        val cannotListenOnly = SongDownloadUrlResponse(
            code = 200,
            data = SongDownloadUrlItem(
                id = 1L,
                url = null,
                code = 404,
                fee = 0,
                freeTrialPrivilege = com.lin0721.linmusic.core.player.data.FreeTrialPrivilege(cannotListenReason = 1)
            )
        )
        assertEquals(
            "暂无版权或当前网络/地区受限，无法下载",
            rejected(Fixture(cannotListenOnly, fallback = false).resolver.resolve(1L, "exhigh", query))
        )

        val paidButNoUrl = SongDownloadUrlResponse(
            code = 200,
            data = SongDownloadUrlItem(id = 1L, url = null, code = 404, fee = 1, payed = 1)
        )
        assertEquals(
            "获取下载链接失败",
            rejected(Fixture(paidButNoUrl, fallback = false).resolver.resolve(1L, "exhigh", query))
        )

        assertEquals(
            "获取下载链接失败",
            rejected(Fixture(SongDownloadUrlResponse(code = 500, data = null), fallback = false).resolver.resolve(1L, "exhigh", query))
        )
    }
}
