package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable
import com.lin0721.linmusic.feature.music.domain.StyleSort
import com.lin0721.linmusic.feature.recent.ui.RecentTab

// 发现子域（曲风音乐、关注新作、最近播放）文案聚合
@Immutable
interface ExploreStrings {
    val music: MusicExploreStrings
    val newWorks: NewWorksStrings
    val recent: RecentPlayStrings
}

// 曲风浏览与曲风详情页文案
@Immutable
interface MusicExploreStrings {
    val yourPreferences: String
    val allStyles: String
    val expandPortraitDesc: String
    val collapsePortraitDesc: String
    val subStyleAll: String
    val styleEyebrow: String
    val favouriteInStyle: String
    val hotPlaylists: String
    val hotAlbums: String
    val featuredArtists: String
    val songsTitle: String
    val playAllDesc: String
    val sortDesc: String
    val sortHot: String
    val sortLatest: String

    fun sortLabel(sort: StyleSort): String
    fun artistSongCount(count: Int): String
    fun formatStylePlayCount(count: Long): String
    fun styleSongCount(countText: String): String
    fun styleArtistCount(countText: String): String
}

// 音乐新作（关注歌手最新发布）页文案
@Immutable
interface NewWorksStrings {
    val sourceName: String
    val emptyTitle: String
    val emptySubtitle: String
    val latestReleasesTitle: String
    val moreDesc: String
    val addToPlaylistDesc: String
    val playDesc: String
    val pauseDesc: String
    val addToLibrary: String
    val removeFromLibrary: String
    val addToQueue: String
    val addToPlaylist: String
    val shareAction: String
    val typeAlbum: String
    val typeSingle: String
    val timeJustNow: String
    val toastAddedToPlayNext: String
    val toastAlbumCollected: String
    val toastAlbumUncollected: String
    val toastAddedToLiked: String
    val toastRemovedFromLiked: String
    val toastLoginRequired: String

    fun shareTitle(typeLabel: String): String
    fun timeMinutesAgo(minutes: Long): String
    fun timeHoursAgo(hours: Long): String
    fun timeDaysAgo(days: Long): String
    fun trackCountPrefix(count: Int): String
    fun toastAddedTracksToPlaylist(count: Int): String
    fun toastCreatedPlaylistAndAdded(count: Int): String
}

// 最近播放页与日期分组文案
@Immutable
interface RecentPlayStrings {
    val title: String
    val tabSong: String
    val tabPlaylist: String
    val tabAlbum: String
    val loadFailed: String
    val weekdayNames: List<String>

    fun tabLabel(tab: RecentTab): String
    fun emptyTitle(tabLabel: String): String
    fun formatDayHeader(year: Int?, month: Int, day: Int, weekdayIndex: Int): String
}
