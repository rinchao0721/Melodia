package com.lin0721.linmusic.core.dlna

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DlnaSoapClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: DlnaSoapClient

    @BeforeTest
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = DlnaSoapClient()
    }

    @AfterTest
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun setAvTransportUriEscapesMetadataAndSetsQuotedSoapAction() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/"><s:Body><u:SetAVTransportURIResponse xmlns:u="urn:schemas-upnp-org:service:AVTransport:1"/></s:Body></s:Envelope>""")
        )

        val didl = DlnaDidl.buildAudioMetadata(
            url = "http://192.168.1.2:18900/m/1.mp3?a=1&b=2",
            title = "A & B"
        )
        val result = client.setAVTransportUri(
            controlUrl = server.url("/upnp/control/AVTransport1").toString(),
            uri = "http://192.168.1.2:18900/m/1.mp3?a=1&b=2",
            metadata = didl
        )

        assertIs<DlnaSoapResult.Success<Unit>>(result)

        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals(
            """"urn:schemas-upnp-org:service:AVTransport:1#SetAVTransportURI"""",
            recorded.getHeader("SOAPACTION")
        )
        assertTrue(recorded.getHeader("Content-Type")?.contains("text/xml") == true)

        val body = recorded.body.readUtf8()
        assertTrue(body.contains("<CurrentURI>http://192.168.1.2:18900/m/1.mp3?a=1&amp;b=2</CurrentURI>"))
        // DIDL 内的 &amp; 作为 SOAP 参数应被二次转义为 &amp;amp;
        assertTrue(body.contains("&lt;dc:title&gt;A &amp;amp; B&lt;/dc:title&gt;"))
    }

    @Test
    fun soap500ParsesUpnpError705And714() = runTest {
        val error705Xml = """
            <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/">
              <s:Body>
                <s:Fault>
                  <faultcode>s:Client</faultcode>
                  <faultstring>UPnPError</faultstring>
                  <detail>
                    <UPnPError xmlns="urn:schemas-upnp-org:control-1-0">
                      <errorCode>705</errorCode>
                      <errorDescription>Transport is locked</errorDescription>
                    </UPnPError>
                  </detail>
                </s:Fault>
              </s:Body>
            </s:Envelope>
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(500).setBody(error705Xml))

        val r1 = client.play(server.url("/avt").toString())
        val err1 = assertIs<DlnaSoapResult.Failure.UpnpError>(r1)
        assertEquals(500, err1.httpCode)
        assertEquals(705, err1.errorCode)
        assertEquals("Transport is locked", err1.errorDescription)

        val error714Xml = """
            <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/">
              <s:Body>
                <s:Fault>
                  <detail>
                    <UPnPError xmlns="urn:schemas-upnp-org:control-1-0">
                      <errorCode>714</errorCode>
                      <errorDescription>Illegal MIME-type</errorDescription>
                    </UPnPError>
                  </detail>
                </s:Fault>
              </s:Body>
            </s:Envelope>
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(500).setBody(error714Xml))

        val r2 = client.setAVTransportUri(server.url("/avt").toString(), "http://example.com/a.flac")
        val err2 = assertIs<DlnaSoapResult.Failure.UpnpError>(r2)
        assertEquals(714, err2.errorCode)
        assertEquals("Illegal MIME-type", err2.errorDescription)
    }

    @Test
    fun getPositionInfoAndGetProtocolInfoParseResponses() = runTest {
        val posXml = """
            <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/">
              <s:Body>
                <u:GetPositionInfoResponse xmlns:u="urn:schemas-upnp-org:service:AVTransport:1">
                  <Track>1</Track>
                  <TrackDuration>0:04:10</TrackDuration>
                  <TrackURI>http://192.168.1.2:18900/m/t1.mp3</TrackURI>
                  <RelTime>0:01:23.500</RelTime>
                  <AbsTime>NOT_IMPLEMENTED</AbsTime>
                </u:GetPositionInfoResponse>
              </s:Body>
            </s:Envelope>
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(posXml))

        val posResult = client.getPositionInfo(server.url("/avt").toString())
        val pos = assertIs<DlnaSoapResult.Success<DlnaPositionInfo>>(posResult).value
        assertEquals("0:04:10", pos.trackDuration)
        assertEquals(250_000L, pos.trackDurationMs)
        assertEquals("0:01:23.500", pos.relTime)
        assertEquals(83_500L, pos.relTimeMs)
        assertEquals(null, pos.absTimeMs)
        assertEquals("http://192.168.1.2:18900/m/t1.mp3", pos.trackUri)

        val protoXml = """
            <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/">
              <s:Body>
                <u:GetProtocolInfoResponse xmlns:u="urn:schemas-upnp-org:service:ConnectionManager:1">
                  <Source></Source>
                  <Sink>http-get:*:audio/mpeg:*, http-get:*:audio/flac:* , http-get:*:audio/mp4:*</Sink>
                </u:GetProtocolInfoResponse>
              </s:Body>
            </s:Envelope>
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(protoXml))

        val protoResult = client.getProtocolInfo(server.url("/cm").toString())
        val sinkList = assertIs<DlnaSoapResult.Success<List<String>>>(protoResult).value
        assertEquals(
            listOf(
                "http-get:*:audio/mpeg:*",
                "http-get:*:audio/flac:*",
                "http-get:*:audio/mp4:*"
            ),
            sinkList
        )
    }

    @Test
    fun volumeAndMuteControlParseAndClamp() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/"><s:Body><u:GetVolumeResponse xmlns:u="urn:schemas-upnp-org:service:RenderingControl:1"><CurrentVolume>42</CurrentVolume></u:GetVolumeResponse></s:Body></s:Envelope>"""
            )
        )
        val vol = assertIs<DlnaSoapResult.Success<Int>>(client.getVolume(server.url("/rc").toString())).value
        assertEquals(42, vol)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/"><s:Body><u:SetVolumeResponse xmlns:u="urn:schemas-upnp-org:service:RenderingControl:1"/></s:Body></s:Envelope>"""
            )
        )
        client.setVolume(server.url("/rc").toString(), 150)
        server.takeRequest() // skip GetVolume
        val setVolReq = server.takeRequest()
        assertTrue(setVolReq.body.readUtf8().contains("<DesiredVolume>100</DesiredVolume>"))
    }

    @Test
    fun unitActionsAcceptEmptySuccessBody() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody(""))
        assertIs<DlnaSoapResult.Success<Unit>>(client.play(server.url("/avt").toString()))

        server.enqueue(MockResponse().setResponseCode(200).setBody(""))
        assertIs<DlnaSoapResult.Failure.ParseError>(client.getTransportInfo(server.url("/avt").toString()))
    }
}
