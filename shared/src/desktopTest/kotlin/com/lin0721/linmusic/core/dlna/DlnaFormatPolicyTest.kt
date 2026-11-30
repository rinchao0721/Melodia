package com.lin0721.linmusic.core.dlna

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DlnaFormatPolicyTest {

    @Test
    fun isSupportedHandlesEmptyWildcardSameFamilyAndUnsupported() {
        assertNull(DlnaFormatPolicy.isSupported(emptyList(), "audio/flac"))
        assertNull(DlnaFormatPolicy.isSupported(listOf("http-get:*:*:*"), "audio/flac"))

        val sink = listOf(
            "http-get:*:audio/mpeg:*",
            "http-get:*:audio/x-flac:*",
            "http-get:*:audio/mp4:*"
        )
        assertEquals(true, DlnaFormatPolicy.isSupported(sink, "audio/mp3"))
        assertEquals(true, DlnaFormatPolicy.isSupported(sink, "audio/flac"))
        assertEquals(true, DlnaFormatPolicy.isSupported(sink, "audio/x-m4a"))
        assertEquals(true, DlnaFormatPolicy.isSupported(sink, "audio/aac"))
        assertEquals(false, DlnaFormatPolicy.isSupported(sink, "audio/ogg"))

        assertEquals(true, DlnaFormatPolicy.isSupported(listOf("http-get:*:audio/*:*"), "audio/ogg"))
    }

    @Test
    fun isLosslessDistinguishesLosslessAndM4a() {
        assertTrue(DlnaFormatPolicy.isLossless("audio/flac"))
        assertTrue(DlnaFormatPolicy.isLossless("audio/x-flac"))
        assertTrue(DlnaFormatPolicy.isLossless("audio/wav"))
        assertTrue(DlnaFormatPolicy.isLossless("audio/alac"))

        assertFalse(DlnaFormatPolicy.isLossless("audio/mpeg"))
        assertFalse(DlnaFormatPolicy.isLossless("audio/mp4"))
        assertFalse(DlnaFormatPolicy.isLossless("audio/x-m4a"))
        assertFalse(DlnaFormatPolicy.isLossless("audio/aac"))
    }
}