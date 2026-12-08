package com.lin0721.linmusic.feature.artist.ui

import com.lin0721.linmusic.core.model.ArtistDetailInfo
import com.lin0721.linmusic.core.model.Track
import org.junit.Assert.assertEquals
import org.junit.Test

class ArtistUiStateTest {

    private fun track(id: Long) = Track(id = id, name = "歌$id")

    private fun successState(
        topSongs: List<Track> = emptyList(),
        allSongs: List<Track> = emptyList()
    ) = ArtistUiState.Success(
        artist = ArtistDetailInfo(id = 1L, name = "歌手"),
        isFollowed = false,
        fansCount = 0L,
        topSongs = topSongs,
        albums = emptyList(),
        similarArtists = emptyList(),
        allSongs = allSongs
    )

    @Test
    fun displaySongsUsesAllSongsWhenAvailable() {
        val top = listOf(track(1L), track(2L))
        val all = listOf(track(10L), track(20L), track(30L))
        val state = successState(topSongs = top, allSongs = all)

        assertEquals(all, state.displaySongs)
    }

    @Test
    fun displaySongsFallsBackToTopSongsWhenAllSongsEmpty() {
        val top = listOf(track(1L), track(2L))
        val state = successState(topSongs = top, allSongs = emptyList())

        assertEquals(top, state.displaySongs)
    }
}
