package com.lin0721.linmusic.core.dlna

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DlnaDidlTest {

    @Test
    fun protocolInfoMapsCommonFormatsAndUnknownMime() {
        val flags = "DLNA.ORG_OP=01;DLNA.ORG_FLAGS=01700000000000000000000000000000"
        assertEquals("http-get:*:audio/mpeg:$flags", DlnaDidl.protocolInfoFor("audio/mpeg"))
        assertEquals("http-get:*:audio/mpeg:$flags", DlnaDidl.protocolInfoFor("MP3"))
        assertEquals("http-get:*:audio/flac:$flags", DlnaDidl.protocolInfoFor("audio/x-flac; charset=utf-8"))
        assertEquals("http-get:*:audio/aac:$flags", DlnaDidl.protocolInfoFor("audio/aac"))
        assertEquals("http-get:*:audio/mp4:$flags", DlnaDidl.protocolInfoFor("audio/m4a"))
        assertEquals("http-get:*:audio/ogg:$flags", DlnaDidl.protocolInfoFor("application/ogg"))
        assertEquals("http-get:*:audio/wav:$flags", DlnaDidl.protocolInfoFor("audio/x-wav"))
        assertEquals("http-get:*:audio/opus:*", DlnaDidl.protocolInfoFor("audio/opus"))
    }

    @Test
    fun buildAudioMetadataIncludesNamespacesAndEscapesSpecialChars() {
        val didl = DlnaDidl.buildAudioMetadata(
            url = "http://192.168.1.10:18900/m/abc.mp3?a=1&b=2",
            title = "Rock & Roll <Live> \"1\"",
            artist = "A's & B's",
            album = "Album <Test>",
            albumArtUri = "http://192.168.1.10:18900/cover.jpg?x=1&y=2",
            mimeType = "audio/mpeg",
            durationMs = 225_500L
        )

        assertTrue(didl.contains("""xmlns="urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/""""))
        assertTrue(didl.contains("""xmlns:dc="http://purl.org/dc/elements/1.1/""""))
        assertTrue(didl.contains("""xmlns:upnp="urn:schemas-upnp-org:metadata-1-0/upnp/""""))
        assertTrue(didl.contains("""xmlns:dlna="urn:schemas-dlna-org:metadata-1-0/""""))
        assertTrue(didl.contains("<upnp:class>object.item.audioItem.musicTrack</upnp:class>"))
        assertTrue(didl.contains("<dc:title>Rock &amp; Roll &lt;Live&gt; &quot;1&quot;</dc:title>"))
        assertTrue(didl.contains("<upnp:artist>A&apos;s &amp; B&apos;s</upnp:artist>"))
        assertTrue(didl.contains("<dc:creator>A&apos;s &amp; B&apos;s</dc:creator>"))
        assertTrue(didl.contains("<upnp:album>Album &lt;Test&gt;</upnp:album>"))
        assertTrue(didl.contains("<upnp:albumArtURI>http://192.168.1.10:18900/cover.jpg?x=1&amp;y=2</upnp:albumArtURI>"))
        assertTrue(didl.contains("""duration="0:03:45.500""""))
        assertTrue(didl.contains(">http://192.168.1.10:18900/m/abc.mp3?a=1&amp;b=2</res>"))
    }

    @Test
    fun buildAudioMetadataOmitsOptionalFieldsWhenBlankOrNull() {
        val didl = DlnaDidl.buildAudioMetadata(
            url = "http://192.168.1.10:18900/m/1.flac",
            title = "Song",
            albumArtUri = null,
            mimeType = "audio/flac",
            durationMs = null
        )

        assertFalse(didl.contains("<upnp:albumArtURI>"))
        assertFalse(didl.contains("<upnp:artist>"))
        assertFalse(didl.contains("<upnp:album>"))
        assertFalse(didl.contains("duration="))
    }
}
