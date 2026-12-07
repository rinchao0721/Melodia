package com.lin0721.linmusic.feature.localmusic.ui

import com.lin0721.linmusic.core.i18n.strings.LocalMusicStrings
import com.lin0721.linmusic.feature.localmusic.domain.LocalTrack

enum class LocalMusicSortOrder {
    DATE_DESC, NAME_ASC, SIZE_DESC;

    fun localizedLabel(strings: LocalMusicStrings): String = when (this) {
        DATE_DESC -> strings.sortDateDesc
        NAME_ASC -> strings.sortNameAsc
        SIZE_DESC -> strings.sortSizeDesc
    }
}

fun sortTracks(tracks: List<LocalTrack>, order: LocalMusicSortOrder): List<LocalTrack> = when (order) {
    LocalMusicSortOrder.DATE_DESC -> tracks.sortedByDescending { it.dateAddedMs }
    LocalMusicSortOrder.NAME_ASC -> tracks.sortedBy { it.title }
    LocalMusicSortOrder.SIZE_DESC -> tracks.sortedByDescending { it.sizeBytes }
}
