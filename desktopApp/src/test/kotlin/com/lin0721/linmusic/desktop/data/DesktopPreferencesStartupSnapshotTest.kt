package com.lin0721.linmusic.desktop.data

import com.lin0721.linmusic.core.preferences.PreferencesStores
import com.lin0721.linmusic.desktop.app.RenderBackend
import com.lin0721.linmusic.desktop.app.WindowBounds
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DesktopPreferencesStartupSnapshotTest {

    private lateinit var dir: File
    private lateinit var preferences: DesktopPreferences

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("melodia-startup-snapshot-test").toFile()
        preferences = DesktopPreferences(PreferencesStores.get(File(dir, "desktop.preferences_pb")))
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun defaultsAreReturnedWhenEmpty() = runBlocking {
        val snapshot = preferences.loadStartupSnapshot()

        assertNull(snapshot.savedWindow.bounds)
        assertEquals(false, snapshot.savedWindow.maximized)
        assertEquals(RenderBackend.AUTO, snapshot.renderBackend)
        assertEquals(LibraryMode.DEFAULT, snapshot.libraryMode)
        assertEquals(LibraryViewMode.LIST, snapshot.libraryViewMode)
        assertNull(snapshot.libraryWidthDp)
        assertNull(snapshot.nowPlayingWidthDp)
    }

    @Test
    fun savedStartupFieldsAreReadInSingleSnapshot() = runBlocking {
        val bounds = WindowBounds(100, 80, 1400, 900)
        preferences.saveWindow(bounds, maximized = true)
        preferences.saveRenderBackend(RenderBackend.OPENGL)
        preferences.saveLibraryMode(LibraryMode.RAIL)
        preferences.saveLibraryViewMode(LibraryViewMode.LARGE_GRID)
        preferences.saveLibraryWidth(280f)
        preferences.saveNowPlayingWidth(360f)

        val snapshot = preferences.loadStartupSnapshot()

        assertEquals(bounds, snapshot.savedWindow.bounds)
        assertEquals(true, snapshot.savedWindow.maximized)
        assertEquals(RenderBackend.OPENGL, snapshot.renderBackend)
        assertEquals(LibraryMode.RAIL, snapshot.libraryMode)
        assertEquals(LibraryViewMode.LARGE_GRID, snapshot.libraryViewMode)
        assertEquals(280f, snapshot.libraryWidthDp)
        assertEquals(360f, snapshot.nowPlayingWidthDp)
    }
}
