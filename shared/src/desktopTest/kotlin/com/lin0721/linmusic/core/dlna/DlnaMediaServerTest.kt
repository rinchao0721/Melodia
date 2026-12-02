package com.lin0721.linmusic.core.dlna

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DlnaMediaServerTest {

    private lateinit var mediaServer: DlnaMediaServer
    private lateinit var client: OkHttpClient
    private lateinit var tempFile: File
    private lateinit var mockUpstream: MockWebServer

    @BeforeTest
    fun setUp() {
        mediaServer = DlnaMediaServer(portRange = 18920..18930)
        mediaServer.start("127.0.0.1")
        client = OkHttpClient()
        tempFile = Files.createTempFile("dlna_test_", ".mp3").toFile().apply {
            writeBytes("0123456789ABCDEFGHIJ".toByteArray(Charsets.US_ASCII))
        }
        mockUpstream = MockWebServer()
        mockUpstream.start()
    }

    @AfterTest
    fun tearDown() {
        mediaServer.stop()
        mockUpstream.shutdown()
        tempFile.delete()
    }

    @Test
    fun localFileSupportsFullGetRangeHeadAndUnknownToken404() {
        val url = mediaServer.register(DlnaMediaSource.LocalFile(tempFile.absolutePath), "audio/mpeg", "mp3")

        client.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
            assertEquals(200, resp.code)
            assertEquals("20", resp.header("Content-Length"))
            assertEquals("bytes", resp.header("Accept-Ranges"))
            assertEquals("Streaming", resp.header("transferMode.dlna.org"))
            assertTrue(resp.header("contentFeatures.dlna.org")?.contains("DLNA.ORG_OP=01") == true)
            assertEquals("0123456789ABCDEFGHIJ", resp.body?.string())
        }

        val rangeReq = Request.Builder().url(url).header("Range", "bytes=5-14").get().build()
        client.newCall(rangeReq).execute().use { resp ->
            assertEquals(206, resp.code)
            assertEquals("bytes 5-14/20", resp.header("Content-Range"))
            assertEquals("10", resp.header("Content-Length"))
            assertEquals("56789ABCDE", resp.body?.string())
        }

        client.newCall(Request.Builder().url(url).head().build()).execute().use { resp ->
            assertEquals(200, resp.code)
            assertEquals("20", resp.header("Content-Length"))
            assertEquals("", resp.body?.string().orEmpty())
        }

        val badUrl = "http://127.0.0.1:${mediaServer.port}/m/nonexistenttoken0000.mp3"
        client.newCall(Request.Builder().url(badUrl).get().build()).execute().use { resp ->
            assertEquals(404, resp.code)
        }
    }

    @Test
    fun registerKeepsOnlyLatestFourEntries() {
        val urls = (1..5).map {
            mediaServer.register(DlnaMediaSource.LocalFile(tempFile.absolutePath), "audio/mpeg", "mp3")
        }

        // 第 1 个应已失效，后 4 个均有效
        client.newCall(Request.Builder().url(urls[0]).head().build()).execute().use { resp ->
            assertEquals(404, resp.code)
        }
        for (i in 1..4) {
            client.newCall(Request.Builder().url(urls[i]).head().build()).execute().use { resp ->
                assertEquals(200, resp.code)
            }
        }
    }

    @Test
    fun remoteFollows302AndPassesRangeAndProbesLengthWhenMissing() = runTest {
        val payload = "ABCDEFGHIJKLMNOPQRSTUVWXYZ".toByteArray(Charsets.US_ASCII)
        mockUpstream.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/redirect" -> MockResponse()
                        .setResponseCode(302)
                        .setHeader("Location", "/audio")
                    "/audio" -> {
                        val range = request.getHeader("Range")
                        if (range == "bytes=2-5") {
                            MockResponse()
                                .setResponseCode(206)
                                .setHeader("Content-Type", "audio/flac")
                                .setHeader("Content-Range", "bytes 2-5/${payload.size}")
                                .setHeader("Content-Length", "4")
                                .setBody(Buffer().write(payload, 2, 4))
                        } else {
                            MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "audio/flac")
                                .setHeader("Content-Length", payload.size.toString())
                                .setBody(Buffer().write(payload))
                        }
                    }
                    "/chunked" -> {
                        val range = request.getHeader("Range")
                        if (range == "bytes=0-0") {
                            MockResponse()
                                .setResponseCode(206)
                                .setHeader("Content-Type", "audio/mpeg")
                                .setHeader("Content-Range", "bytes 0-0/${payload.size}")
                                .setHeader("Content-Length", "1")
                                .setBody(Buffer().write(payload, 0, 1))
                        } else if (range == "bytes=0-${payload.size - 1}") {
                            MockResponse()
                                .setResponseCode(206)
                                .setHeader("Content-Type", "audio/mpeg")
                                .setHeader("Content-Range", "bytes 0-${payload.size - 1}/${payload.size}")
                                .setHeader("Content-Length", payload.size.toString())
                                .setBody(Buffer().write(payload))
                        } else {
                            // 模拟无 Content-Length 的 chunked 响应
                            MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "audio/mpeg")
                                .setChunkedBody(Buffer().write(payload), 8)
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val redirectUrl = mediaServer.register(
            DlnaMediaSource.Remote(mockUpstream.url("/redirect").toString(), mapOf("X-Test" to "1")),
            null,
            "flac"
        )
        val rangeReq = Request.Builder().url(redirectUrl).header("Range", "bytes=2-5").get().build()
        client.newCall(rangeReq).execute().use { resp ->
            assertEquals(206, resp.code)
            assertEquals("CDEF", resp.body?.string())
        }

        val chunkedUrl = mediaServer.register(
            DlnaMediaSource.Remote(mockUpstream.url("/chunked").toString()),
            null,
            "mp3"
        )
        client.newCall(Request.Builder().url(chunkedUrl).get().build()).execute().use { resp ->
            assertEquals(200, resp.code)
            assertEquals(payload.size.toString(), resp.header("Content-Length"))
            assertEquals("ABCDEFGHIJKLMNOPQRSTUVWXYZ", resp.body?.string())
        }
    }

    @Test
    fun requestCountTracksGetAndHeadPerRegisteredEntry() {
        val urlA = mediaServer.register(DlnaMediaSource.LocalFile(tempFile.absolutePath), "audio/mpeg", "mp3")
        val urlB = mediaServer.register(DlnaMediaSource.LocalFile(tempFile.absolutePath), "audio/mpeg", "mp3")
        val tokenA = urlA.substringAfterLast("/m/").substringBefore('.')
        val tokenB = urlB.substringAfterLast("/m/").substringBefore('.')

        assertEquals(0, mediaServer.requestCount(tokenA))
        assertEquals(0, mediaServer.requestCount(tokenB))
        assertEquals(0, mediaServer.requestCount("unknown"))

        client.newCall(Request.Builder().url(urlA).head().build()).execute().use { resp ->
            assertEquals(200, resp.code)
        }
        assertEquals(1, mediaServer.requestCount(tokenA))
        assertEquals(0, mediaServer.requestCount(tokenB))

        client.newCall(Request.Builder().url(urlA).get().build()).execute().use { resp ->
            assertEquals(200, resp.code)
            resp.body?.string()
        }
        assertEquals(2, mediaServer.requestCount(tokenA))
        assertEquals(0, mediaServer.requestCount(tokenB))
    }
}