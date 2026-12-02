package com.lin0721.linmusic.core.dlna

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private class FakeDlnaSoapApi : DlnaSoapApi {
    val calls = mutableListOf<String>()
    var transportResponses = ArrayDeque<DlnaSoapResult<DlnaTransportInfo>>()
    var positionResponses = ArrayDeque<DlnaSoapResult<DlnaPositionInfo>>()
    var setUriResponses = ArrayDeque<DlnaSoapResult<Unit>>()
    var protocolInfoResponse: DlnaSoapResult<List<String>> = DlnaSoapResult.Success(emptyList())
    var volumeResponse: DlnaSoapResult<Int> = DlnaSoapResult.Success(50)
    var getPositionHook: (suspend () -> Unit)? = null

    var lastRegisteredUri: String = ""

    override suspend fun setAVTransportUri(
        controlUrl: String,
        uri: String,
        metadata: String,
        instanceId: Int
    ): DlnaSoapResult<Unit> {
        calls += "SetAVTransportURI"
        lastRegisteredUri = uri
        return if (setUriResponses.isNotEmpty()) setUriResponses.removeFirst() else DlnaSoapResult.Success(Unit)
    }

    override suspend fun play(controlUrl: String, speed: String, instanceId: Int): DlnaSoapResult<Unit> {
        calls += "Play"
        return DlnaSoapResult.Success(Unit)
    }

    override suspend fun pause(controlUrl: String, instanceId: Int): DlnaSoapResult<Unit> {
        calls += "Pause"
        return DlnaSoapResult.Success(Unit)
    }

    override suspend fun stop(controlUrl: String, instanceId: Int): DlnaSoapResult<Unit> {
        calls += "Stop"
        return DlnaSoapResult.Success(Unit)
    }

    override suspend fun seek(
        controlUrl: String,
        target: String,
        unit: String,
        instanceId: Int
    ): DlnaSoapResult<Unit> {
        calls += "Seek:$target"
        return DlnaSoapResult.Success(Unit)
    }

    override suspend fun getTransportInfo(controlUrl: String, instanceId: Int): DlnaSoapResult<DlnaTransportInfo> {
        calls += "GetTransportInfo"
        return if (transportResponses.isNotEmpty()) {
            transportResponses.removeFirst()
        } else {
            DlnaSoapResult.Success(DlnaTransportInfo("STOPPED", "OK", "1"))
        }
    }

    override suspend fun getPositionInfo(controlUrl: String, instanceId: Int): DlnaSoapResult<DlnaPositionInfo> {
        getPositionHook?.invoke()
        return if (positionResponses.isNotEmpty()) {
            positionResponses.removeFirst()
        } else {
            DlnaSoapResult.Success(
                DlnaPositionInfo("0:03:00", "0:00:10", "NOT_IMPLEMENTED", lastRegisteredUri, 180_000L, 10_000L, null)
            )
        }
    }

    override suspend fun getVolume(controlUrl: String, channel: String, instanceId: Int): DlnaSoapResult<Int> =
        volumeResponse

    override suspend fun setVolume(
        controlUrl: String,
        volume: Int,
        channel: String,
        instanceId: Int
    ): DlnaSoapResult<Unit> {
        calls += "SetVolume:$volume"
        return DlnaSoapResult.Success(Unit)
    }

    override suspend fun getMute(controlUrl: String, channel: String, instanceId: Int): DlnaSoapResult<Boolean> =
        DlnaSoapResult.Success(false)

    override suspend fun setMute(
        controlUrl: String,
        mute: Boolean,
        channel: String,
        instanceId: Int
    ): DlnaSoapResult<Unit> = DlnaSoapResult.Success(Unit)

    override suspend fun getProtocolInfo(controlUrl: String): DlnaSoapResult<List<String>> = protocolInfoResponse
}

@OptIn(ExperimentalCoroutinesApi::class)
class DlnaCastSessionTest {

    private fun testDevice() = DlnaDevice(
        udn = "uuid:test-tv",
        friendlyName = "Test TV",
        location = "http://192.168.1.50:49152/desc.xml",
        avTransportControlUrl = "http://192.168.1.50:49152/avt",
        renderingControlUrl = "http://192.168.1.50:49152/rc",
        connectionManagerUrl = "http://192.168.1.50:49152/cm"
    )

    private fun testTrack(id: String = "t1") = DlnaCastTrack(
        id = id,
        source = DlnaMediaSource.Remote("http://example.com/$id.mp3"),
        mimeType = "audio/mpeg",
        title = "Song $id",
        artist = "Artist",
        album = "Album",
        coverUrl = null,
        durationMs = 180_000L
    )

    private fun TestScope.createSession(fakeSoap: FakeDlnaSoapApi): DlnaCastSession {
        return DlnaCastSession(
            device = testDevice(),
            scope = backgroundScope,
            soapClient = fakeSoap,
            mediaServer = DlnaMediaServer(portRange = 18940..18950),
            clockMs = { testScheduler.currentTime },
            delayFn = { ms -> delay(ms) },
            localIpSelector = { "127.0.0.1" }
        )
    }

    @Test
    fun loadSequenceWithInitialSeekAnd714And705Retry() = runTest {
        val fakeSoap = FakeDlnaSoapApi()
        val session = createSession(fakeSoap)

        // connect 时一次 GetTransportInfo
        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("STOPPED", "OK", "1")))
        assertTrue(session.connect())
        fakeSoap.calls.clear()

        // 起播进度超过 3 秒时等进入 PLAYING 再 Seek
        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("TRANSITIONING", "OK", "1")))
        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("PLAYING", "OK", "1")))
        val res1 = session.load(testTrack("1"), startPositionMs = 15_000L, playWhenReady = true)
        assertIs<DlnaLoadResult.Success>(res1)
        assertEquals(
            listOf("Stop", "SetAVTransportURI", "Play", "GetTransportInfo", "GetTransportInfo", "Seek:0:00:15"),
            fakeSoap.calls
        )

        // 设备返回 714 视为格式不支持
        fakeSoap.calls.clear()
        fakeSoap.setUriResponses.addLast(DlnaSoapResult.Failure.UpnpError(500, 714, "Illegal MIME-type"))
        val res714 = session.load(testTrack("2"))
        val unsupported = assertIs<DlnaLoadResult.UnsupportedFormat>(res714)
        assertEquals("audio/mpeg", unsupported.mimeType)

        // 705 先 Stop 再重试一次
        fakeSoap.calls.clear()
        fakeSoap.setUriResponses.addLast(DlnaSoapResult.Failure.UpnpError(500, 705, "Transport is locked"))
        fakeSoap.setUriResponses.addLast(DlnaSoapResult.Success(Unit))
        val res705 = session.load(testTrack("3"), startPositionMs = 0L)
        assertIs<DlnaLoadResult.Success>(res705)
        assertEquals(listOf("Stop", "SetAVTransportURI", "Stop", "SetAVTransportURI", "Play"), fakeSoap.calls)

        session.stopAndRelease()
    }

    @Test
    fun trackEndedRequiresTwoConsecutiveStoppedAndNotTriggeredOnUserPause() = runTest {
        val fakeSoap = FakeDlnaSoapApi()
        val session = createSession(fakeSoap)
        val events = mutableListOf<DlnaCastEvent>()
        val collectJob = backgroundScope.launch { session.events.collect { events += it } }

        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("STOPPED", "OK", "1")))
        assertTrue(session.connect())
        assertIs<DlnaLoadResult.Success>(session.load(testTrack("1"), playWhenReady = true))

        // 轮询 1：PLAYING
        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("PLAYING", "OK", "1")))
        session.pollOnce()
        // 轮询 2：第一次 STOPPED -> 不发 TrackEnded
        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("STOPPED", "OK", "1")))
        session.pollOnce()
        assertEquals(0, events.size)

        // 轮询 3：第二次 STOPPED -> 发 TrackEnded
        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("STOPPED", "OK", "1")))
        session.pollOnce()
        runCurrent()
        assertEquals(listOf<DlnaCastEvent>(DlnaCastEvent.TrackEnded), events)

        // 用户主动 pause 后即使两次 STOPPED 也不应误判 TrackEnded
        assertIs<DlnaLoadResult.Success>(session.load(testTrack("2"), playWhenReady = true))
        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("PLAYING", "OK", "1")))
        session.pollOnce()
        session.pause()
        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("STOPPED", "OK", "1")))
        session.pollOnce()
        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("STOPPED", "OK", "1")))
        session.pollOnce()
        runCurrent()
        assertEquals(1, events.size)

        collectJob.cancel()
        session.stopAndRelease()
    }

    @Test
    fun threeNetworkErrorsEmitDisconnectedFalse() = runTest {
        val fakeSoap = FakeDlnaSoapApi()
        val session = createSession(fakeSoap)
        val events = mutableListOf<DlnaCastEvent>()
        val collectJob = backgroundScope.launch { session.events.collect { events += it } }

        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("STOPPED", "OK", "1")))
        assertTrue(session.connect())
        assertIs<DlnaLoadResult.Success>(session.load(testTrack("1"), startPositionMs = 42_000L))

        repeat(3) {
            fakeSoap.transportResponses.addLast(DlnaSoapResult.Failure.NetworkError("timeout"))
            session.pollOnce()
        }
        runCurrent()
        assertEquals(listOf<DlnaCastEvent>(DlnaCastEvent.Disconnected(42_000L, takenOver = false)), events)

        collectJob.cancel()
        session.stopAndRelease()
    }

    @Test
    fun trackUriReplacedTwiceEmitsDisconnectedTakenOverTrue() = runTest {
        val fakeSoap = FakeDlnaSoapApi()
        val session = createSession(fakeSoap)
        val events = mutableListOf<DlnaCastEvent>()
        val collectJob = backgroundScope.launch { session.events.collect { events += it } }

        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("STOPPED", "OK", "1")))
        assertTrue(session.connect())
        assertIs<DlnaLoadResult.Success>(session.load(testTrack("1")))

        repeat(2) {
            fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("PLAYING", "OK", "1")))
            fakeSoap.positionResponses.addLast(
                DlnaSoapResult.Success(
                    DlnaPositionInfo(
                        trackDuration = "0:03:00",
                        relTime = "0:00:25",
                        absTime = "NOT_IMPLEMENTED",
                        trackUri = "http://192.168.1.99:9000/other_app.mp3",
                        trackDurationMs = 180_000L,
                        relTimeMs = 25_000L,
                        absTimeMs = null
                    )
                )
            )
            session.pollOnce()
        }
        runCurrent()
        assertEquals(1, events.size)
        val disc = assertIs<DlnaCastEvent.Disconnected>(events.first())
        assertTrue(disc.takenOver)

        collectJob.cancel()
        session.stopAndRelease()
    }

    @Test
    fun newLoadDiscardsStalePollResultsFromOldGeneration() = runTest {
        val fakeSoap = FakeDlnaSoapApi()
        val session = createSession(fakeSoap)

        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("STOPPED", "OK", "1")))
        assertTrue(session.connect())
        assertIs<DlnaLoadResult.Success>(session.load(testTrack("1")))

        val gate = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("PLAYING", "OK", "1")))
        fakeSoap.positionResponses.addLast(
            DlnaSoapResult.Success(
                DlnaPositionInfo("0:05:00", "0:01:30", "NOT_IMPLEMENTED", fakeSoap.lastRegisteredUri, 300_000L, 90_000L, null)
            )
        )
        fakeSoap.getPositionHook = {
            started.complete(Unit)
            gate.await()
        }

        val stalePoll = async { session.pollOnce() }
        started.await()

        // 在旧轮询未返回前发起新 load
        fakeSoap.getPositionHook = null
        assertIs<DlnaLoadResult.Success>(session.load(testTrack("2"), startPositionMs = 5_000L))
        assertEquals(5_000L, session.positionMs.value)

        // 放行旧轮询，不应覆盖新曲目的 positionMs / durationMs
        gate.complete(Unit)
        stalePoll.await()
        assertEquals(5_000L, session.positionMs.value)
        assertEquals(180_000L, session.durationMs.value)

        session.stopAndRelease()
    }

    @Test
    fun currentTrackRequestCountReflectsMediaServerFetches() = runTest {
        val fakeSoap = FakeDlnaSoapApi()
        val session = createSession(fakeSoap)

        assertEquals(0, session.currentTrackRequestCount)
        fakeSoap.transportResponses.addLast(DlnaSoapResult.Success(DlnaTransportInfo("STOPPED", "OK", "1")))
        assertTrue(session.connect())

        val tempFile = java.nio.file.Files.createTempFile("dlna_session_", ".mp3").toFile().apply {
            writeBytes("0123456789".toByteArray(Charsets.US_ASCII))
        }
        try {
            val localTrack = testTrack("local").copy(source = DlnaMediaSource.LocalFile(tempFile.absolutePath))
            assertIs<DlnaLoadResult.Success>(session.load(localTrack, playWhenReady = false))
            assertEquals(0, session.currentTrackRequestCount)

            okhttp3.OkHttpClient().newCall(
                okhttp3.Request.Builder().url(fakeSoap.lastRegisteredUri).head().build()
            ).execute().use { resp ->
                assertEquals(200, resp.code)
            }
            assertEquals(1, session.currentTrackRequestCount)
        } finally {
            tempFile.delete()
            session.stopAndRelease()
        }
    }
}