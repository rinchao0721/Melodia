package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.ArtistStrings
import com.lin0721.linmusic.core.i18n.strings.ExploreStrings
import com.lin0721.linmusic.core.i18n.strings.MusicExploreStrings
import com.lin0721.linmusic.core.i18n.strings.NewWorksStrings
import com.lin0721.linmusic.core.i18n.strings.PlaylistStrings
import com.lin0721.linmusic.core.i18n.strings.PodcastStrings
import com.lin0721.linmusic.core.i18n.strings.RecentPlayStrings
import com.lin0721.linmusic.feature.music.domain.StyleSort
import com.lin0721.linmusic.feature.playlist.presentation.PlaylistSortKey
import com.lin0721.linmusic.feature.podcast.ui.PodcastSubscribedSort
import com.lin0721.linmusic.feature.podcast.ui.PodcastToplistTab
import com.lin0721.linmusic.feature.recent.ui.RecentTab
import java.text.NumberFormat
import java.util.Locale

private val EnContentMonthsShort = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

private fun formatCompactEn(count: Long): String = when {
    count >= 1_000_000_000 -> String.format(Locale.US, "%.1fB", count / 1_000_000_000.0)
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    else -> count.toString()
}

internal val EnPlaylistStrings: PlaylistStrings = object : PlaylistStrings {
    override val typePlaylist = "Playlist"
    override val typeAlbum = "Album"
    override val loadFailed = "Failed to load"
    override val madeForYouLabel = "Made for You"
    override val recordStatsSubtitle = "Personal listening stats"
    override val expandDescriptionDesc = "Show full description"
    override val subscribeDesc = "Save"
    override val unsubscribeDesc = "Remove from library"
    override val commentsDesc = "Comments"
    override val shareDesc = "Share"
    override val moreDesc = "More"
    override val moreActionsDesc = "More options"
    override val shufflePlay = "Shuffle"
    override val playDesc = "Play"
    override val pauseDesc = "Pause"
    override val locatePlayingDesc = "Scroll to current track"
    override val doneAction = "Done"
    override val reorderSongsTitle = "Reorder Tracks"
    override val searchInPlaylistPlaceholder = "Filter in playlist"
    override val clearDesc = "Clear"

    override val addAction = "Add"
    override val editAction = "Edit"
    override val playlistInfoAction = "Info"
    override val sortSheetTitle = "Sort by"
    override val sortDefault = "Sort"
    override val sortTitle = "Title"
    override val sortArtist = "Artist"
    override val sortDuration = "Duration"
    override val sortKeyCustom = "Custom Order"
    override val sortKeyTitle = "Title"
    override val sortKeyArtist = "Artist"
    override val sortKeyAlbum = "Album"
    override val sortKeyAdded = "Date Added"
    override val sortKeyDuration = "Duration"

    override val historyToday = "Today"
    override val recordRecentWeek = "Past Week"
    override val recordAllTime = "All Time"
    override val dailyRecommendTitle = "Daily Mix"
    override val kugouDailyDescription = "Kugou daily picks for you"
    override val neteaseDailyDescription = "Daily tracks tailored to your taste"
    override val listenRankTitle = "Top Played"
    override val listenRankDescription = "Based on your listening history"
    override val kugouRankDefaultName = "Kugou Chart"

    override val recommendedSongsTitle = "Recommended Songs"
    override val addSongToPlaylistDesc = "Add songs to playlist"
    override val refreshRecommendationsDesc = "Refresh recommendations"
    override val refreshAction = "Refresh"
    override val addMusicTitle = "Add Music to Playlist"
    override val addMusicSearchPlaceholder = "Search songs to add"
    override val addMusicEmptyQueryHint = "Enter keywords to search"
    override val addMusicNoResults = "No matching songs found"
    override val addedDesc = "Added"

    override val editPlaylistInfoTitle = "Edit Playlist"
    override val playlistNameLabel = "Playlist Name"
    override val playlistCoverDesc = "Playlist cover"
    override val changeCoverDesc = "Change cover"
    override val playlistNamePlaceholder = "Enter playlist name"
    override val playlistDescLabel = "Description"
    override val playlistDescPlaceholder = "Edit playlist description"
    override val playlistNameEmptyToast = "Playlist name cannot be empty"
    override val addToPlaylistTitle = "Add to Playlist"
    override val newPlaylistAction = "New Playlist"
    override val noOtherPlaylists = "No other playlists available"

    override val playNext = "Play Next"
    override val addToListenTogetherQueue = "Add to Listen Together"
    override val likeAction = "Like"
    override val unlikeAction = "Unlike"
    override val collectToPlaylist = "Add to Playlist"
    override val shareAction = "Share"
    override val reduceRecommend = "Show Less Like This"
    override val noArtistInfoToast = "Artist info unavailable"
    override val removeFromPlaylist = "Remove from Playlist"
    override val noAlbumInfoToast = "Album info unavailable"
    override val goToArtist = "Go to Artist"
    override val noLinkedArtistToast = "No linked artist found"
    override val addToQueue = "Add to Queue"
    override val deletePlaylistTitle = "Delete Playlist"

    override val batchDownloadHeadline = "Batch Download"
    override val batchRemoveTitle = "Remove from Playlist"
    override val discardReorderTitle = "Discard changes?"
    override val discardReorderMessage = "Your track order changes haven't been saved. Discard them?"
    override val discardAction = "Discard"
    override val continueEditingAction = "Keep Editing"
    override val readCroppedCoverFailedToast = "Failed to read cropped image"

    override val toastNoPlayableTracks = "No playable songs available"
    override val toastAddedToPlayNext = "Added to play next"
    override val toastNoDownloadableAlbumTracks = "No downloadable tracks in this album"
    override val toastNoDownloadablePlaylistTracks = "No downloadable tracks in this playlist"
    override val toastPlaylistSubscribed = "Playlist saved to library"
    override val toastKugouDisabled = "Kugou Music is disabled"
    override val toastLoginKugouFirst = "Please sign in to Kugou first"
    override val toastLoginRequired = "Please sign in first"
    override val toastLoginFirst = "Please sign in"
    override val toastSongNotFound = "Song info not found"
    override val toastCollectionUpdated = "Playlist updated"
    override val toastCreatedAndAdded = "Playlist created and song added"
    override val toastNoPlayableSelected = "None of the selected tracks are playable"
    override val toastPlaylistRouterNotReady = "Playlist service is not ready"
    override val toastExternalDownloadUnsupported = "External platform songs cannot be downloaded"
    override val toastAllAlreadyLiked = "Selected songs are already in Liked Songs"
    override val toastKugouSubscribeAlbumUnsupported = "Kugou does not support saving albums yet"
    override val toastAddedToPlaylist = "Added to playlist"
    override val toastRemovedFromPlaylist = "Removed from playlist"
    override val toastReducedRecommend = "We'll show fewer tracks like this"
    override val toastAddedToLiked = "Added to Liked Songs"
    override val toastRemovedFromLiked = "Removed from Liked Songs"
    override val toastCoverUpdated = "Cover updated"
    override val toastPlaylistInfoUpdated = "Playlist updated"
    override val unknownError = "Unknown error"
    override val toastUpdateFailed = "Update failed"
    override val toastPlaylistDeleted = "Playlist deleted"
    override val toastAddTrackUnsupported = "Cannot add this track"
    override val toastTrackOrderUpdated = "Track order updated"
    override val toastNoDownloadableTracks = "No downloadable tracks"
    override val toastAddedToDownloadQueue = "Added to download queue"
    override val kugouAlbumServiceUnavailable = "Kugou album service is unavailable"
    override val kugouPlaylistServiceUnavailable = "Kugou playlist service is unavailable"
    override val kugouDailyServiceUnavailable = "Kugou daily picks service is unavailable"
    override val kugouRankServiceUnavailable = "Kugou charts service is unavailable"
    override val loadTracksFailed = "Failed to load remaining tracks"
    override val coverUploadTokenFailed = "Failed to obtain cover upload token"
    override val coverUploadHostNotFound = "No available cover upload host found"
    override val coverUploadMissingDocId = "Cover uploaded but missing image ID"

    override fun sortKeyLabel(key: PlaylistSortKey) = when (key) {
        PlaylistSortKey.CUSTOM -> sortKeyCustom
        PlaylistSortKey.TITLE -> sortKeyTitle
        PlaylistSortKey.ARTIST -> sortKeyArtist
        PlaylistSortKey.ALBUM -> sortKeyAlbum
        PlaylistSortKey.ADDED -> sortKeyAdded
        PlaylistSortKey.DURATION -> sortKeyDuration
    }

    override fun totalDurationHoursMinutes(hours: Long, minutes: Long) = "$hours hr $minutes min"
    override fun totalDurationMinutes(minutes: Long) = "$minutes min"
    override fun totalDurationSeconds(seconds: Long) = "$seconds sec"

    override fun addedDate(year: Int, month: Int, day: Int): String {
        val monthName = EnContentMonthsShort.getOrElse(month - 1) { month.toString() }
        return "$monthName $day, $year"
    }

    override fun historyFullDate(year: Int, month: Int, day: Int): String {
        val monthName = EnContentMonthsShort.getOrElse(month - 1) { month.toString() }
        return "$monthName $day, $year"
    }

    override fun formatCompactPlayCount(count: Long): String = formatCompactEn(count)

    override fun trackCountSummary(trackCount: Int, playCountFormatted: String?): String {
        val noun = if (trackCount == 1) "song" else "songs"
        val playPart = playCountFormatted?.let { " • $it plays" }.orEmpty()
        return "$trackCount $noun$playPart"
    }

    override fun playTimesCount(count: Int) = if (count == 1) "1 play" else "$count plays"
    override fun shareTitle(typeLabel: String) = "Share $typeLabel"
    override fun batchCountSupporting(count: Int) = if (count == 1) "1 song" else "$count songs"
    override fun batchRemoveConfirmMessage(count: Int) =
        if (count == 1) "Remove the selected song from this playlist?"
        else "Remove the $count selected songs from this playlist?"

    override fun songCountShort(count: Int) = if (count == 1) "1 song" else "$count songs"

    override fun toggleSubscribeTitle(isSubscribed: Boolean, typeLabel: String) =
        if (isSubscribed) "Remove $typeLabel" else "Save $typeLabel"

    override fun downloadResourceTitle(typeLabel: String) = "Download $typeLabel"
    override fun deletePlaylistConfirmMessage(name: String) =
        "Delete playlist \"$name\"? This action cannot be undone."

    override fun artistWithName(name: String) = "Artist: $name"
    override fun albumWithName(name: String) = "Album: $name"
    override fun unsupportedEntityError(entityId: String) = "Unsupported playlist or album ID: $entityId"

    override fun toastAddedPlayNext(added: Int, skipped: Int): String {
        val noun = if (added == 1) "song" else "songs"
        return if (skipped > 0) "Added $added $noun to play next ($skipped unplayable skipped)"
        else "Added $added $noun to play next"
    }

    override fun toastAddedTracksToPlaylist(count: Int) =
        if (count == 1) "Added 1 song to playlist" else "Added $count songs to playlist"

    override fun toastCreatedPlaylistAndAdded(count: Int) =
        if (count == 1) "Created playlist with 1 song" else "Created playlist with $count songs"

    override fun toastBatchLikeResult(succeeded: Int, failed: Int): String {
        val noun = if (succeeded == 1) "song" else "songs"
        return if (failed == 0) "Liked $succeeded $noun" else "Liked $succeeded $noun, $failed failed"
    }

    override fun toastRemovedTracksFromPlaylist(count: Int) =
        if (count == 1) "Removed 1 song from playlist" else "Removed $count songs from playlist"

    override fun toastAddedToQueue(count: Int) =
        if (count == 1) "Added 1 song to queue" else "Added $count songs to queue"

    override fun toastImportedTracks(count: Int) =
        if (count == 1) "Imported 1 song" else "Imported $count songs"

    override fun toastCreatedAndImportedTracks(count: Int) =
        if (count == 1) "Created playlist and imported 1 song" else "Created playlist and imported $count songs"

    override fun toastSubscribedChanged(subscribed: Boolean, isAlbum: Boolean): String = when {
        subscribed && isAlbum -> "Album saved"
        subscribed && !isAlbum -> "Playlist saved"
        !subscribed && isAlbum -> "Album removed"
        else -> "Playlist removed"
    }

    override fun toastNameUpdatedDescFailed(reason: String) = "Name updated, description failed: $reason"
    override fun toastDescUpdatedNameFailed(reason: String) = "Description updated, name failed: $reason"
}

internal val EnArtistStrings: ArtistStrings = object : ArtistStrings {
    override val tabMusic = "Music"
    override val tabAlbums = "Albums"
    override val tabAbout = "About"
    override val bioTitle = "Biography"
    override val noBioFallback = "No artist biography available"
    override val tapToViewFullBio = "Tap to read full bio"
    override val similarArtistsTitle = "Similar Artists"
    override val followButton = "Follow"
    override val followedButton = "Following"
    override val emptyAlbums = "No albums"
    override val emptySongs = "No songs"
    override val emptySearchResult = "No matching songs"
    override val searchSongsPlaceholder = "Search artist's songs"
    override val searchSongsDesc = "Search songs"
    override val closeSearchDesc = "Close search"
    override val moreActionsDesc = "More options"
    override val detailDesc = "Details"
    override val loadFailed = "Failed to load"

    override val artistOptionsTitle = "Artist Options"
    override val blockDesc = "Block artist"
    override val unblockDesc = "Unblock artist"
    override val blockAllSongs = "Hide all songs by this artist"
    override val unblockAllSongs = "Show all songs by this artist"
    override val blockHint = "Songs by this artist won't appear in recommendations or search"
    override val unblockHint = "Songs by this artist will appear in recommendations and search again"
    override val hotSongsFallbackContext = "Top Songs"

    override val toastArtistBlocked = "All songs by this artist hidden"
    override val toastArtistUnblocked = "All songs by this artist unhidden"
    override val errorKugouDisabled = "Kugou Music is disabled"
    override val errorUnsupportedPlatform = "Artist details are not supported on this platform"
    override val errorRouterNotReady = "Artist service is not ready"
    override val toastLoginKugouFirst = "Please sign in to Kugou first"
    override val toastLoginRequired = "Please sign in first"
    override val toastFollowed = "Followed artist"
    override val toastUnfollowed = "Unfollowed artist"
    override val toastAddedToPlayNext = "Added to play next"
    override val toastAddedToLiked = "Added to Liked Songs"
    override val toastRemovedFromLiked = "Removed from Liked Songs"

    override fun aboutArtistTitle(name: String) = "About $name"
    override fun listenersCount(formattedCount: String) = "$formattedCount listeners"

    override fun formatFansCount(count: Long): String = if (count >= 1_000) {
        formatCompactEn(count)
    } else {
        NumberFormat.getNumberInstance(Locale.US).format(count)
    }

    override fun albumSongCount(count: Int) = if (count == 1) "1 song" else "$count songs"
    override fun errorInvalidArtistId(entityId: String) = "Invalid artist ID: $entityId"
}

internal val EnPodcastStrings: PodcastStrings = object : PodcastStrings {
    override val filterAll = "All"
    override val seeAll = "See All"
    override val continueListeningTitle = "Continue Listening"
    override val todayPicksTitle = "Today's Picks"
    override val hotRadiosTitle = "Popular Shows"
    override val hotRadioChartTitle = "Top Shows"
    override val mySubscriptionsTitle = "Subscriptions"
    override val emptyCategoryRadios = "No shows in this category"
    override val loginToViewSubsHint = "Sign in to view your subscribed shows"
    override val loginToViewSubsTitle = "Sign in to view subscriptions"
    override val goToLogin = "Sign In"
    override val emptySubsTitle = "No subscribed shows yet"
    override val emptySubsSubtitle = "Tap Subscribe on a show page to see updates here"
    override val loadFailed = "Failed to load"

    override val subscribedLabel = "Subscribed"
    override val subscribeLabel = "Subscribe"
    override val newBadge = "NEW"
    override val finishedLabel = "Played"
    override val playDesc = "Play"
    override val podcastFallbackName = "Podcast"

    override val toplistTitle = "Podcast Charts"
    override val tabRadioToplist = "Top Shows"
    override val tabProgramToplist = "Top Episodes"
    override val sortRecentUpdate = "Recently Updated"
    override val sortDefaultOrder = "Default Order"

    override val continuePlaying = "Resume"
    override val playFromBeginning = "Play from Start"
    override val playLatestEpisode = "Play Latest"
    override val allEpisodesTitle = "All Episodes"
    override val sortNewestFirst = "Newest First"
    override val sortOldestFirst = "Oldest First"
    override val multiSelect = "Select"
    override val selectRangeAction = "Range"
    override val playNextAction = "Play Next"
    override val episodeUnit = "ep"
    override val loadingRangeText = "Loading selected episodes…"
    override val batchDownloadTitle = "Download Episodes"
    override val selectedDesc = "Selected"
    override val unselectedDesc = "Unselected"
    override val selectToHere = "Select to here"
    override val downloadedDesc = "Downloaded"
    override val downloadEpisodeDesc = "Download episode"
    override val rangeSelectDialogTitle = "Select Episode Range"
    override val rangeStartPlaceholder = "From #"
    override val rangeEndPlaceholder = "To #"
    override val rangeConfirmAction = "Select"

    override val toastLoginToSubscribe = "Sign in to subscribe to shows"
    override val toastSubscribed = "Subscribed"
    override val toastUnsubscribed = "Unsubscribed"
    override val toastRangeFetchFailed = "Failed to load episodes. Please try again."
    override val toastNoDownloadableAudio = "No downloadable audio for this episode"
    override val toastSelectEpisodesFirst = "Select episodes to download first"

    override fun subscribedSortLabel(sort: PodcastSubscribedSort) = when (sort) {
        PodcastSubscribedSort.RECENT_UPDATE -> sortRecentUpdate
        PodcastSubscribedSort.DEFAULT -> sortDefaultOrder
    }

    override fun toplistTabLabel(tab: PodcastToplistTab) = when (tab) {
        PodcastToplistTab.RADIO -> tabRadioToplist
        PodcastToplistTab.PROGRAM -> tabProgramToplist
    }

    override fun episodeCount(count: Int) = if (count == 1) "1 ep" else "$count eps"
    override fun selectedEpisodesCount(count: Int) = if (count == 1) "1 episode selected" else "$count episodes selected"
    override fun presetFirstEpisodes(count: Int) = "First $count"
    override fun presetLoadedEpisodes(count: Int) = "Loaded ($count)"
    override fun presetAllEpisodes(total: Int) = "All ($total)"
    override fun rangeSelectDialogHint(sortLabel: String, total: Int) =
        "Sorted by $sortLabel ($total total). Unloaded episodes will be fetched automatically."

    override fun toastRangeStartExceedsTotal(maxLimit: Int) = "Start index exceeds total episodes ($maxLimit)"
    override fun toastRangeSelectedPartial(start: Int, end: Int, count: Int) =
        "Network issue: selected #$start–#$end ($count eps)"

    override fun toastRangeSelected(start: Int, end: Int, count: Int) =
        "Selected #$start–#$end ($count eps)"

    override fun toastAddedEpisodesPlayNext(count: Int) =
        if (count == 1) "Added 1 episode to play next" else "Added $count episodes to play next"

    override fun toastDownloadStarted(name: String) = "Downloading: $name"

    override fun formatListenerCount(count: Long): String = when {
        count <= 0 -> ""
        else -> "${formatCompactEn(count)} plays"
    }

    override fun formatSubCount(count: Long): String = when {
        count <= 0 -> ""
        else -> "${formatCompactEn(count)} subs"
    }

    override fun formatRemaining(remainingMs: Long): String {
        if (remainingMs <= 0) return ""
        val totalMinutes = (remainingMs + 59_999) / 60_000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours == 0L -> "${minutes}m left"
            minutes == 0L -> "${hours}h left"
            else -> "${hours}h ${minutes}m left"
        }
    }
}

internal val EnExploreStrings: ExploreStrings = object : ExploreStrings {
    override val music: MusicExploreStrings = object : MusicExploreStrings {
        override val yourPreferences = "Your Preferences"
        override val allStyles = "All Genres"
        override val expandPortraitDesc = "Expand profile"
        override val collapsePortraitDesc = "Collapse profile"
        override val subStyleAll = "All"
        override val styleEyebrow = "Genre"
        override val favouriteInStyle = "Your Top Track in This Genre"
        override val hotPlaylists = "Popular Playlists"
        override val hotAlbums = "Popular Albums"
        override val featuredArtists = "Featured Artists"
        override val songsTitle = "Songs"
        override val playAllDesc = "Play all"
        override val sortDesc = "Sort by"
        override val sortHot = "Popular"
        override val sortLatest = "Latest"

        override fun sortLabel(sort: StyleSort) = when (sort) {
            StyleSort.Hot -> sortHot
            StyleSort.Latest -> sortLatest
        }

        override fun artistSongCount(count: Int) = if (count == 1) "1 song" else "$count songs"

        override fun formatStylePlayCount(count: Long): String = "${formatCompactEn(count)} plays"

        override fun styleSongCount(countText: String) = "$countText songs"
        override fun styleArtistCount(countText: String) = "$countText artists"
    }

    override val newWorks: NewWorksStrings = object : NewWorksStrings {
        override val sourceName = "New Releases"
        override val emptyTitle = "No new releases yet"
        override val emptySubtitle = "Follow more artists to see their latest releases here"
        override val latestReleasesTitle = "Latest Releases"
        override val moreDesc = "More"
        override val addToPlaylistDesc = "Add to playlist"
        override val playDesc = "Play"
        override val pauseDesc = "Pause"
        override val addToLibrary = "Add to Library"
        override val removeFromLibrary = "Remove from Library"
        override val addToQueue = "Add to Queue"
        override val addToPlaylist = "Add to Playlist"
        override val shareAction = "Share"
        override val typeAlbum = "Album"
        override val typeSingle = "Single"
        override val timeJustNow = "Just now"
        override val toastAddedToPlayNext = "Added to play next"
        override val toastAlbumCollected = "Album saved"
        override val toastAlbumUncollected = "Album removed"
        override val toastAddedToLiked = "Added to Liked Songs"
        override val toastRemovedFromLiked = "Removed from Liked Songs"
        override val toastLoginRequired = "Please sign in first"

        override fun shareTitle(typeLabel: String) = "Share $typeLabel"
        override fun timeMinutesAgo(minutes: Long) = if (minutes == 1L) "1 min ago" else "$minutes mins ago"
        override fun timeHoursAgo(hours: Long) = if (hours == 1L) "1 hr ago" else "$hours hrs ago"
        override fun timeDaysAgo(days: Long) = if (days == 1L) "1 day ago" else "$days days ago"
        override fun trackCountPrefix(count: Int) = if (count == 1) "1 song" else "$count songs"
        override fun toastAddedTracksToPlaylist(count: Int) =
            if (count == 1) "Added 1 song to playlist" else "Added $count songs to playlist"

        override fun toastCreatedPlaylistAndAdded(count: Int) =
            if (count == 1) "Created playlist with 1 song" else "Created playlist with $count songs"
    }

    override val recent: RecentPlayStrings = object : RecentPlayStrings {
        override val title = "Recently Played"
        override val tabSong = "Songs"
        override val tabPlaylist = "Playlists"
        override val tabAlbum = "Albums"
        override val loadFailed = "Failed to load"
        override val weekdayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

        override fun tabLabel(tab: RecentTab) = when (tab) {
            RecentTab.SONG -> tabSong
            RecentTab.PLAYLIST -> tabPlaylist
            RecentTab.ALBUM -> tabAlbum
        }

        override fun emptyTitle(tabLabel: String) = "No recent ${tabLabel.lowercase()}"

        override fun formatDayHeader(year: Int?, month: Int, day: Int, weekdayIndex: Int): String {
            val weekday = weekdayNames[weekdayIndex.coerceIn(0, weekdayNames.lastIndex)]
            val monthName = EnContentMonthsShort.getOrElse(month - 1) { month.toString() }
            return if (year == null) "$weekday, $monthName $day" else "$weekday, $monthName $day, $year"
        }
    }
}
