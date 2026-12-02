package com.lin0721.linmusic.core.dlna

object DlnaDidl {

    private const val DLNA_FLAGS = "DLNA.ORG_OP=01;DLNA.ORG_FLAGS=01700000000000000000000000000000"

    fun protocolInfoFor(mime: String): String {
        val clean = mime.substringBefore(';').trim().lowercase()
        val normalizedMime = when (clean) {
            "audio/mpeg", "audio/mp3", "mp3" -> "audio/mpeg"
            "audio/flac", "audio/x-flac", "flac" -> "audio/flac"
            "audio/aac", "aac" -> "audio/aac"
            "audio/mp4", "audio/m4a", "audio/x-m4a", "m4a" -> "audio/mp4"
            "audio/ogg", "application/ogg", "ogg" -> "audio/ogg"
            "audio/wav", "audio/x-wav", "audio/wave", "wav" -> "audio/wav"
            else -> {
                val fallbackMime = clean.ifEmpty { "application/octet-stream" }
                return "http-get:*:$fallbackMime:*"
            }
        }
        return "http-get:*:$normalizedMime:$DLNA_FLAGS"
    }

    // 只转义一次，作为 SOAP 参数时由 SOAP 客户端再转义一次
    fun buildAudioMetadata(
        url: String,
        title: String,
        artist: String = "",
        album: String = "",
        albumArtUri: String? = null,
        mimeType: String = "audio/mpeg",
        durationMs: Long? = null,
        itemId: String = "0"
    ): String {
        val safeId = DlnaXml.escape(itemId.ifBlank { "0" })
        val safeTitle = DlnaXml.escape(title)
        val safeArtist = DlnaXml.escape(artist)
        val safeAlbum = DlnaXml.escape(album)
        val safeUrl = DlnaXml.escape(url)
        val safeProtocolInfo = DlnaXml.escape(protocolInfoFor(mimeType))

        val durationAttr = durationMs
            ?.takeIf { it >= 0L }
            ?.let { " duration=\"${DlnaTime.formatDidlDuration(it)}\"" }
            .orEmpty()

        return buildString {
            append("""<DIDL-Lite xmlns="urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/" """)
            append("""xmlns:dc="http://purl.org/dc/elements/1.1/" """)
            append("""xmlns:upnp="urn:schemas-upnp-org:metadata-1-0/upnp/" """)
            append("""xmlns:dlna="urn:schemas-dlna-org:metadata-1-0/">""")
            append("""<item id="$safeId" parentID="-1" restricted="1">""")
            append("""<upnp:class>object.item.audioItem.musicTrack</upnp:class>""")
            append("""<dc:title>$safeTitle</dc:title>""")
            if (safeArtist.isNotEmpty()) {
                append("""<upnp:artist>$safeArtist</upnp:artist>""")
                append("""<dc:creator>$safeArtist</dc:creator>""")
            }
            if (safeAlbum.isNotEmpty()) {
                append("""<upnp:album>$safeAlbum</upnp:album>""")
            }
            if (!albumArtUri.isNullOrBlank()) {
                append("""<upnp:albumArtURI>${DlnaXml.escape(albumArtUri.trim())}</upnp:albumArtURI>""")
            }
            append("""<res protocolInfo="$safeProtocolInfo"$durationAttr>$safeUrl</res>""")
            append("""</item>""")
            append("""</DIDL-Lite>""")
        }
    }
}
