package com.lin0721.linmusic.desktop.ui.track

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackColumnStateTest {

    @Test
    fun `编解码保留有效列宽并跳过缺省项`() {
        val widths = TrackColumnWidths(title = 320.dp, album = null, added = 140.dp)
        val encoded = TrackColumnWidthsCodec.encode(widths)
        assertEquals("title=320;added=140", encoded)
        assertEquals(widths, TrackColumnWidthsCodec.decode(encoded))
        assertEquals("", TrackColumnWidthsCodec.encode(TrackColumnWidths()))
    }

    @Test
    fun `解码安全忽略脏数据并按最小宽度和上限截断`() {
        assertEquals(TrackColumnWidths(), TrackColumnWidthsCodec.decode(null))
        assertEquals(TrackColumnWidths(), TrackColumnWidthsCodec.decode("  "))
        assertEquals(
            TrackColumnWidths(title = 160.dp, album = null, added = 4000.dp),
            TrackColumnWidthsCodec.decode("title=50;album=abc;added=9999;unknown=200")
        )
        assertEquals(
            TrackColumnWidths(title = null, album = null, added = null),
            TrackColumnWidthsCodec.decode("title=-10;album=NaN;added=Infinity")
        )
        assertEquals(
            TrackColumnWidths(title = null, album = 100.dp, added = 80.dp),
            TrackColumnWidthsCodec.decode("title=;album=0;added=10")
        )
    }

    @Test
    fun `全自适应按比例分配剩余空间且总宽等于视口`() {
        val layoutNoAdded = resolveTrackColumnLayout(
            viewportWidth = 888.dp,
            widths = TrackColumnWidths(),
            showAdded = false
        )
        // 888 - 88 = 800, 800 * 0.45 / 0.80 = 450, 800 - 450 = 350
        assertEquals(450.dp, layoutNoAdded.titleWidth)
        assertEquals(350.dp, layoutNoAdded.albumWidth)
        assertEquals(0.dp, layoutNoAdded.addedWidth)
        assertEquals(888.dp, layoutNoAdded.contentWidth)

        val layoutWithAdded = resolveTrackColumnLayout(
            viewportWidth = 1008.dp,
            widths = TrackColumnWidths(),
            showAdded = true
        )
        // 1008 - 88 - 120 = 800
        assertEquals(450.dp, layoutWithAdded.titleWidth)
        assertEquals(350.dp, layoutWithAdded.albumWidth)
        assertEquals(120.dp, layoutWithAdded.addedWidth)
        assertEquals(1008.dp, layoutWithAdded.contentWidth)
    }

    @Test
    fun `固定宽度小于视口时不拉伸，超出视口时溢出`() {
        val narrowFixed = resolveTrackColumnLayout(
            viewportWidth = 900.dp,
            widths = TrackColumnWidths(title = 200.dp, album = 150.dp),
            showAdded = false
        )
        assertEquals(200.dp, narrowFixed.titleWidth)
        assertEquals(150.dp, narrowFixed.albumWidth)
        assertEquals(438.dp, narrowFixed.contentWidth)
        assertTrue(narrowFixed.contentWidth < 900.dp)

        val overflowSingle = resolveTrackColumnLayout(
            viewportWidth = 600.dp,
            widths = TrackColumnWidths(title = 500.dp),
            showAdded = false
        )
        // 600 - 88 - 500 = 12 < 100，专辑保持最小宽度 100dp，总宽溢出
        assertEquals(500.dp, overflowSingle.titleWidth)
        assertEquals(100.dp, overflowSingle.albumWidth)
        assertEquals(688.dp, overflowSingle.contentWidth)
    }

    @Test
    fun `拖动中只更新内存且不设上限，松手与双击重置时才持久化`() {
        var persistCount = 0
        var lastPersisted: TrackColumnWidths? = null
        val state = TrackColumnState(
            page = TrackListPage.PLAYLIST,
            showAdded = true,
            scrollState = ScrollState(0),
            onPersist = {
                persistCount++
                lastPersisted = it
            }
        )
        state.updateViewportWidth(1008.dp, fromHeader = true)

        val start = state.startResize(TrackResizableColumn.TITLE)
        assertEquals(450.dp, start)
        assertTrue(state.isDragging)

        // 拖动期间超过 4000dp 也不截断上限，且不写偏好
        state.resizeBy(TrackResizableColumn.TITLE, start, 4000.dp)
        assertEquals(4450.dp, state.widths.title)
        assertEquals(0, persistCount)

        // 拖动期间外部偏好同步被忽略
        state.applyPersistedWidths(TrackColumnWidths(title = 200.dp))
        assertEquals(4450.dp, state.widths.title)

        // 最小宽度截断
        state.resizeBy(TrackResizableColumn.TITLE, start, (-500).dp)
        assertEquals(160.dp, state.widths.title)
        assertEquals(0, persistCount)

        state.endResize()
        assertFalse(state.isDragging)
        assertEquals(1, persistCount)
        assertEquals(TrackColumnWidths(title = 160.dp), lastPersisted)

        state.resetColumn(TrackResizableColumn.TITLE)
        assertNull(state.widths.title)
        assertEquals(2, persistCount)
        assertEquals(TrackColumnWidths(), lastPersisted)
    }
}
