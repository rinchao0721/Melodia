package com.lin0721.linmusic.core.dlna

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DlnaTimeTest {

    @Test
    fun parseDlnaTimeHandlesAllSupportedFormats() {
        assertEquals(0L, DlnaTime.parseDlnaTime("0:00:00"))
        assertEquals(0L, DlnaTime.parseDlnaTime("00:00:00.000"))
        assertEquals(0L, DlnaTime.parseDlnaTime("0"))
        assertEquals(3_723_000L, DlnaTime.parseDlnaTime("1:02:03"))
        assertEquals(3_723_456L, DlnaTime.parseDlnaTime("01:02:03.456"))
        assertEquals(3_723_500L, DlnaTime.parseDlnaTime("1:02:03.5"))
        assertEquals(225_000L, DlnaTime.parseDlnaTime("03:45"))
        assertEquals(225_250L, DlnaTime.parseDlnaTime("3:45.25"))
        assertEquals(123_000L, DlnaTime.parseDlnaTime("123"))
        assertEquals(123_450L, DlnaTime.parseDlnaTime("123.45"))
        assertEquals(65_000L, DlnaTime.parseDlnaTime(" 0:01:05 "))
    }

    @Test
    fun parseDlnaTimeReturnsNullForEmptyAndNotImplemented() {
        assertNull(DlnaTime.parseDlnaTime(null))
        assertNull(DlnaTime.parseDlnaTime(""))
        assertNull(DlnaTime.parseDlnaTime("   "))
        assertNull(DlnaTime.parseDlnaTime("NOT_IMPLEMENTED"))
        assertNull(DlnaTime.parseDlnaTime("not_implemented"))
        assertNull(DlnaTime.parseDlnaTime("invalid"))
        assertNull(DlnaTime.parseDlnaTime("-10"))
    }

    @Test
    fun formatDlnaTimeFormatsCorrectly() {
        assertEquals("0:00:00", DlnaTime.formatDlnaTime(0L))
        assertEquals("0:00:00", DlnaTime.formatDlnaTime(-500L))
        assertEquals("0:03:45", DlnaTime.formatDlnaTime(225_999L))
        assertEquals("1:02:03", DlnaTime.formatDlnaTime(3_723_000L))
        assertEquals("12:34:56", DlnaTime.formatDlnaTime(45_296_000L))
    }
}
