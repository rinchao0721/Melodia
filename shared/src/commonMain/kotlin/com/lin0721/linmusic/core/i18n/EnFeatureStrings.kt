package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.HomeStrings
import com.lin0721.linmusic.core.i18n.strings.LibraryStrings
import com.lin0721.linmusic.core.i18n.strings.SearchStrings
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.search.domain.SearchType
import com.lin0721.linmusic.feature.search.ui.KugouSearchType
import java.util.Locale

private val EnMonthsShort = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

internal val EnHomeStrings: HomeStrings = object : HomeStrings {
    override val userAvatarDesc = "User avatar"
    override val notLoggedInDesc = "Not signed in"
    override val discoverTitle = "Discover"
    override val filterAll = "All"
    override val filterMusic = "Music"
    override val filterPodcast = "Podcasts"
    override val filterLatest = "Latest"
    override val filterFollowNew = "Following"
    override val localModeTitle = "Local Mode"
    override val localModeSubtitle = "Offline mode: showing only local music and downloads"
    override val openLocalMusic = "Open Local Music"
    override val showAll = "See All"
    override val loadErrorMessage = "Failed to load data"
    override val kugouMusicEmptyCategories = "No playlist categories"
    override val kugouMusicEmptyPlaylists = "No playlists in this category"
    override val kugouFollowNewEmpty = "No new releases from followed artists"

    override val kindPlaylist = "Playlist"
    override val kindAlbum = "Album"
    override val kindSong = "Song"
    override val kindVoice = "Podcast"
    override val kindRank = "Chart"
    override val playNow = "Play Now"
    override val playNext = "Play Next"

    override val todayForYouTitle = "Picked for You Today"
    override val forYouSectionTitle = "Made for You"
    override val dailyRecommendTitle = "Daily Mix"
    override val playDailyRecommendDesc = "Play Daily Mix"
    override val personalFmTitle = "Personal FM"
    override val fmModeDefaultName = "Default"
    override val fmModeDefaultDesc = "Matched to your taste"
    override val fmModeFamiliarName = "Familiar"
    override val fmModeFamiliarDesc = "More favorites"
    override val fmModeExploreName = "Explore"
    override val fmModeExploreDesc = "Discover new tracks"
    override val fmModeExerciseName = "Workout"
    override val fmModeExerciseDesc = "High-energy beats"
    override val fmModeFocusName = "Focus"
    override val fmModeFocusDesc = "Calm & steady"
    override val fmModeNightEmoName = "Late Night"
    override val fmModeNightEmoDesc = "Midnight moods"
    override val hotChartTitle = "Hot Charts"
    override val hotChartSubtitle = "Top tracks, updated daily"
    override val privateRadarTitle = "Daily Radar"
    override val privateRadarSubtitle = "Fresh picks you'll love"
    override val musicRoamingTitle = "Music Roaming"
    override val musicRoamingSubtitle = "Endless similar tracks"

    override val shelfRecommendPlaylists = "Recommended Playlists"
    override val shelfDiscoverNewSongs = "Discover New Songs"
    override val shelfNewSongExpress = "New Releases"
    override val shelfStyleRecommend = "Style Picks"
    override val shelfNewAlbums = "New Albums"
    override val shelfKugouToplists = "Kugou Charts"
    override val sourceKugouDiscover = "Kugou Discover"
    override val toastDailyNoSongs = "No daily recommended tracks available"
    override val toastDiscoverNoSongs = "No playable discover tracks available"
    override val toastAddedToPlayNext = "Added to play next"
    override val toastToplistEmpty = "No tracks in this chart"
    override val toastLoggedOut = "Signed out of current account"
    override val toastRoamingStarted = "Started similar track roaming"
    override val toastRoamingNoSimilar = "No similar tracks found"
    override val toastQueueAndDailyEmpty = "Queue is empty and couldn't load today's picks"
    override val toastHeartModeStarted = "Heart Mode enabled"
    override val toastHeartModeFailed = "Failed to load Heart Mode picks"
    override val toastPlaySongFirst = "Play a song first"
    override val toastLoginKugouFirst = "Please sign in to Kugou first"
    override val toastLoginAccountFirst = "Please sign in first"
    override val toastPersonalFmEmpty = "No Personal FM tracks available"

    override val dailyLoginRequired = "Please sign in to NetEase Cloud Music first"
    override val dailyFilterPlaceholder = "Filter songs or artists"
    override val dailyFilterClearDesc = "Clear"
    override val dailyNoMatchingSongs = "No matching songs"
    override val dailyEmptySongs = "No recommended songs"
    override val dailyAddedToLiked = "Added to Liked Songs"
    override val dailyActionFailed = "Action failed"
    override val dailyMoreActionsDesc = "More options"
    override val dailyMoreDesc = "More"
    override val dailyAddToPlaylist = "Add to Queue"
    override val dailyAddAllToPlaylist = "Add All to Queue"
    override val dailyLocatePlayingDesc = "Scroll to current track"
    override val dailyHistoryBadge = "Daily History"
    override val dailyHistoryLoading = "Loading daily history…"
    override val dailyBackToToday = "Back to Today"
    override val dailyPlayButton = "Play"
    override val dailyShufflePlayDesc = "Shuffle"
    override val dailySearchListDesc = "Search list"
    override val dailyActionHistory = "History"
    override val dailyActionStyle = "Style"
    override val dailyMultiSelect = "Multi-select"
    override val dailyNoAvailableActions = "No actions available"
    override val dailySelectStyleTitle = "Choose Recommendation Style"
    override val dailyStyleSearchPlaceholder = "Search style tags"
    override val dailyStyleRecentlyUsed = "Recently Used"
    override val dailyStyleCurrentCombo = "Current mix"
    override val dailyStyleLabel = "Style"
    override val dailyTodayLabel = "Today"
    override val dailyMyStyleLabel = "My Style"
    override val dailyCalendarPrevMonthDesc = "Previous month"
    override val dailyCalendarNextMonthDesc = "Next month"
    override val dailyHistoryEmpty = "No daily history available"
    override val dailyCalendarWeekHeaders = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    override val dailyLoadingToday = "Loading today's picks…"
    override val dailyLoadFailed = "Failed to load"
    override val dailyMyStyleDefaultSummary = "Tailored to your taste"
    override val dailySwitchingStyleLoading = "Generating recommendations…"
    override val dailyToastAddedToQueue = "Added to queue"
    override val dailyToastDislikedSimilar = "Less like this"

    override fun dailyRecommendDateSubtitle(month: Int, day: Int) = "Tailored for you · $month/$day"
    override fun songCountBadge(count: Int) = if (count == 1) "1 track" else "$count tracks"
    override fun personalFmPlayingSubtitle(modeName: String) = "$modeName Mode · Playing"
    override fun personalFmIdleSubtitle(modeName: String, modeDesc: String) = "$modeName Mode · $modeDesc"

    override fun fmModeName(mode: PersonalFmMode) = when (mode) {
        PersonalFmMode.DEFAULT -> fmModeDefaultName
        PersonalFmMode.FAMILIAR -> fmModeFamiliarName
        PersonalFmMode.EXPLORE -> fmModeExploreName
        PersonalFmMode.EXERCISE -> fmModeExerciseName
        PersonalFmMode.FOCUS -> fmModeFocusName
        PersonalFmMode.NIGHT_EMO -> fmModeNightEmoName
    }

    override fun fmModeDesc(mode: PersonalFmMode) = when (mode) {
        PersonalFmMode.DEFAULT -> fmModeDefaultDesc
        PersonalFmMode.FAMILIAR -> fmModeFamiliarDesc
        PersonalFmMode.EXPLORE -> fmModeExploreDesc
        PersonalFmMode.EXERCISE -> fmModeExerciseDesc
        PersonalFmMode.FOCUS -> fmModeFocusDesc
        PersonalFmMode.NIGHT_EMO -> fmModeNightEmoDesc
    }

    override fun shelfStyleRecommendTitled(title: String) = "Style Picks · $title"
    override fun toastWelcomeBack(nickname: String) = "Signed in. Welcome back, $nickname!"
    override fun toastRoamingTrackStarted(songName: String) = "Started roaming from \"$songName\""
    override fun toastHeartModeFromTrack(songName: String) = "Started Heart Mode from \"$songName\""
    override fun dailyAddedManyPlayNext(count: Int) = "Added $count tracks to play next"
    override fun dailyAddedManyToPlaylist(count: Int) = "Added $count tracks to queue"
    override fun dailyHistorySubtitle(songsCount: Int) = "$songsCount tracks · Daily mix for this date"

    override fun dailyCalendarMonthTitle(year: Int, month: Int): String {
        val monthName = EnMonthsShort.getOrElse(month - 1) { month.toString() }
        return "$monthName $year"
    }

    override fun weekdayShort(isoDayOfWeek: Int) = when (isoDayOfWeek) {
        1 -> "Mon"
        2 -> "Tue"
        3 -> "Wed"
        4 -> "Thu"
        5 -> "Fri"
        6 -> "Sat"
        else -> "Sun"
    }

    override fun dailyTodayBadge(month: Int, day: Int, weekdayLabel: String) = "$month/$day · $weekdayLabel"
    override fun dailyStyleCategoryBadge(categoryName: String) = "Style · $categoryName"
    override fun dailyTodayDesc(countPrefix: String) = "${countPrefix}Based on your recent listening"
    override fun dailyRecentStyleDesc(countPrefix: String, styleName: String) = "${countPrefix}Based on \"$styleName\""
    override fun dailySongCountPrefix(count: Int) = "$count tracks · "
    override fun dailyHistoryContext(date: String) = "Daily History · $date"
    override fun dailyStyleContext(styleName: String) = "Style Mix · $styleName"
}

internal val EnLibraryStrings: LibraryStrings = object : LibraryStrings {
    override val libraryTitle = "Library"
    override val searchPlaceholder = "Search your library..."
    override val clearDesc = "Clear"
    override val userAvatarDesc = "User avatar"
    override val createPlaylistDesc = "Create playlist"
    override val loginToCreatePlaylistToast = "Please sign in to create a playlist"
    override val emptySearchResult = "No matching items found"
    override val emptyListPrompt = "Your library is empty"
    override val deletePlaylistTitle = "Delete Playlist"
    override val adjustOrderTitle = "Reorder Playlists"
    override val doneAction = "Done"
    override val switchViewDesc = "Switch view"

    override val newPlaylistTitle = "New Playlist"
    override val newPlaylistPrompt = "Enter a name for the new playlist:"
    override val playlistNameLabel = "Playlist Name"
    override val playlistNameEmptyToast = "Name cannot be empty"
    override val createAction = "Create"
    override val sortOrderTitle = "Sort By"
    override val sortRecentlyPlayed = "Recently Played"
    override val sortName = "Alphabetical"
    override val sortCustom = "Custom"
    override val selectedDesc = "Selected"

    override val pinnedDesc = "Pinned"
    override val pinAction = "Pin"
    override val unpinAction = "Unpin"
    override val reorderAction = "Reorder"
    override val sharePlaylist = "Share Playlist"
    override val downloadPlaylist = "Download Playlist"
    override val uncollectPlaylist = "Remove Saved Playlist"
    override val uncollectAlbum = "Remove Saved Album"
    override val shareAlbum = "Share Album"
    override val downloadAlbum = "Download Album"
    override val unfollowArtist = "Unfollow Artist"
    override val shareArtist = "Share Artist"
    override val typePlaylist = "Playlist"
    override val typeAlbum = "Album"
    override val typeArtist = "Artist"
    override val ownerFilterMine = "By Me"
    override val ownerFilterOthers = "Others"
    override val clearFilterDesc = "Clear filter"
    override val localMusicChip = "Local Music"
    override val dragReorderDesc = "Drag to reorder"

    override val loginCardTitle = "Unlock Your Music Library"
    override val loginCardSubtitle = "Sign in to sync your playlists, followed artists, and saved albums."
    override val loginNowButton = "Sign In"

    override val listenRankTitle = "Listening Chart"
    override val listenRankSubtitle = "Playlist · Listening stats"
    override val recentPlayTitle = "Recently Played"
    override val recentPlaySubtitle = "Listening history"
    override val toastPlaylistCreated = "Playlist created"
    override val toastKugouDisabled = "Kugou Music is disabled"
    override val toastPlatformCreatePlaylistUnsupported = "Creating playlists is not supported on this platform"
    override val toastLoginSyncingLibrary = "Signed in. Syncing library..."
    override val toastPlaylistOrderSaved = "Playlist order saved"
    override val toastPlaylistDeleted = "Playlist deleted"
    override val toastPlaylistUncollected = "Removed from saved playlists"
    override val toastAlbumUncollected = "Removed from saved albums"
    override val toastArtistUnfollowed = "Unfollowed artist"
    override val toastPlatformUncollectAlbumUnsupported = "Removing saved albums is not supported on this platform"
    override val toastIncompleteDownloadInfo = "Incomplete info; cannot download"
    override val toastNoDownloadableAlbumTracks = "No downloadable tracks in this album"
    override val toastNoDownloadablePlaylistTracks = "No downloadable tracks in this playlist"
    override val toastIncompletePlayInfo = "Incomplete data; cannot play"
    override val toastNoPlayableAlbumTracks = "No playable tracks in this album"
    override val toastNoPlayablePlaylistTracks = "No playable tracks in this playlist"
    override val toastArtistNoHotTracks = "No popular tracks found for this artist"
    override val toastAddedToPlayNext = "Added to play next"
    override val toastIncompletePlayNextInfo = "Incomplete data; cannot add to play next"
    override val toastNoRecentPlays = "No recent listening history"
    override val toastPlatformPlayAlbumUnsupported = "Direct album playback is not supported on this platform"
    override val toastCoverUpdated = "Cover updated"
    override val toastUpdateNameAndDescFailed = "Failed to update playlist name and description"
    override val toastUpdateNameFailed = "Failed to update playlist name"
    override val toastUpdateDescFailed = "Failed to update playlist description"
    override val toastPlaylistInfoUpdated = "Playlist info updated"

    override fun shareChooserTitle(typeLabel: String) = "Share $typeLabel"
    override fun totalSongsSupportingText(count: Int) = if (count == 1) "1 track" else "$count tracks"
    override fun deletePlaylistConfirmMessage(title: String) = "Delete playlist \"$title\"? This cannot be undone."
    override fun filterPlaylistLabel(count: Int) = if (count > 0) "Playlists $count" else "Playlists"
    override fun filterAlbumLabel(count: Int) = if (count > 0) "Albums $count" else "Albums"
    override fun filterArtistLabel(count: Int) = if (count > 0) "Artists $count" else "Artists"
    override fun itemSubtitleWithCount(subtitle: String, trackCount: Int) = "$subtitle • $trackCount tracks"
    override fun playlistSubtitleWithCreator(creator: String) = "Playlist · $creator"
    override fun albumSubtitleWithArtists(artists: String) = "Album · $artists"
    override fun kugouCollectedPlaylistSubtitle(owner: String) = "Saved Playlist" + if (owner.isNotBlank()) " · $owner" else ""
    override fun kugouPlaylistSubtitle(owner: String) = "Playlist" + if (owner.isNotBlank()) " · $owner" else ""
    override fun toastPinned(title: String) = "Pinned: $title"
    override fun toastUnpinned(title: String) = "Unpinned: $title"
}

internal val EnSearchStrings: SearchStrings = object : SearchStrings {
    override val openSidebarDesc = "Open menu"
    override val searchTitle = "Search"
    override val defaultSearchHint = "Search songs, artists, or playlists"
    override val audioRecognitionDesc = "Identify song"
    override val clearSearchBoxDesc = "Clear search"
    override val typingEmptyTitle = "Search songs, artists, albums, or playlists"
    override val recentSearchesTitle = "Recent Searches"
    override val clearHistoryAction = "Clear"
    override val suggestionArtist = "Artist"
    override val suggestionAlbum = "Album"
    override val suggestionSong = "Song"
    override val searchInNetease = "Search on NetEase"
    override val loginKugouFirstToast = "Please sign in to Kugou first"

    override val hotSearchHeader = "Trending"
    override val hotTagsHeader = "Curated Playlists"
    override val hotSearchNo1Tag = "Trending #1"
    override val categoryEmptyTitle = "No playlists in this category"

    override val typeComplex = "All"
    override val typeSong = "Songs"
    override val typeAlbum = "Albums"
    override val typeArtist = "Artists"
    override val typePlaylist = "Playlists"
    override val typeRadio = "Podcasts"
    override val typeProgram = "Episodes"
    override val typeLyric = "Lyrics"
    override val tabLoading = "Loading"
    override val tabFailed = "Failed"
    override val moreActionsDesc = "More options"

    override val searchSourceLabel = "Search"
    override val toastLoginSyncing = "Signed in. Syncing data..."
    override val kugouHotLoadFailed = "Failed to load Kugou trending searches"
    override val externalServiceNotFound = "Search service unavailable for this platform"
    override val searchFailed = "Search failed"
    override val noAudioSourcePlugin = "No source plugin available for this platform"
    override val toastAddedToLiked = "Added to Liked Songs"
    override val toastRemovedFromLiked = "Removed from Liked Songs"
    override val toastFollowed = "Followed"
    override val toastUnfollowed = "Unfollowed"
    override val toastSubscribed = "Subscribed"
    override val toastUnsubscribed = "Unsubscribed"
    override val kugouDisabledError = "Kugou Music is disabled"

    override val platformNameNetease = "NetEase Cloud Music"
    override val platformNameKugou = "Kugou Music"
    override val platformNameMigu = "Migu Music"
    override val platformNameKuwo = "Kuwo Music"
    override val platformNameQq = "QQ Music"
    override val platformNameLx = "Custom Plugin"
    override val platformNameLocal = "Local Music"
    override val platformShortNetease = "NetEase"
    override val platformShortKugou = "Kugou"
    override val platformShortMigu = "Migu"
    override val platformShortKuwo = "Kuwo"
    override val platformShortQq = "QQ Music"
    override val platformShortLx = "Plugin"
    override val platformShortLocal = "Local"

    override fun deleteHistoryDesc(keyword: String) = "Remove \"$keyword\""
    override fun searchExactQueryTitle(query: String) = "Search \"$query\""
    override fun fillSuggestionDesc(text: String) = "Fill \"$text\""
    override fun playTrackDesc(trackName: String) = "Play $trackName"

    override fun formatCompactCount(count: Long): String = when {
        count >= 1_000_000_000L -> String.format(Locale.ROOT, "%.1fB", count / 1_000_000_000.0).replace(".0B", "B")
        count >= 1_000_000L -> String.format(Locale.ROOT, "%.1fM", count / 1_000_000.0).replace(".0M", "M")
        count >= 1_000L -> String.format(Locale.ROOT, "%.1fK", count / 1_000.0).replace(".0K", "K")
        else -> count.toString()
    }

    override fun categoryTotalPlaylists(total: Int) = "$total curated playlists"
    override fun externalEmptyTitle(platformName: String) = "No songs found on $platformName"
    override fun externalResultCount(platformName: String, count: Int) = "$count songs found on $platformName"
    override fun resultEmptyTitle(typeLabel: String) = "No matching $typeLabel found"
    override fun resultTotalCount(count: Int, typeLabel: String) = "$count results"
    override fun playlistTrackCount(count: Int) = if (count == 1) "1 track" else "$count tracks"
    override fun radioProgramCount(count: Int) = if (count == 1) "1 ep" else "$count eps"

    override fun searchTypeLabel(type: SearchType) = when (type) {
        SearchType.SONG -> typeSong
        SearchType.ALBUM -> typeAlbum
        SearchType.ARTIST -> typeArtist
        SearchType.PLAYLIST -> typePlaylist
        SearchType.RADIO -> typeRadio
        SearchType.PROGRAM -> typeProgram
        SearchType.LYRIC -> typeLyric
    }

    override fun kugouSearchTypeLabel(type: KugouSearchType) = when (type) {
        KugouSearchType.COMPLEX -> typeComplex
        KugouSearchType.SONG -> typeSong
        KugouSearchType.PLAYLIST -> typePlaylist
        KugouSearchType.ALBUM -> typeAlbum
        KugouSearchType.ARTIST -> typeArtist
        KugouSearchType.LYRIC -> typeLyric
    }

    override fun platformDisplayName(platform: MusicPlatform) = when (platform) {
        MusicPlatform.NETEASE -> platformNameNetease
        MusicPlatform.KUGOU -> platformNameKugou
        MusicPlatform.MIGU -> platformNameMigu
        MusicPlatform.KUWO -> platformNameKuwo
        MusicPlatform.QQ -> platformNameQq
        MusicPlatform.LX -> platformNameLx
        MusicPlatform.LOCAL -> platformNameLocal
    }

    override fun platformShortName(platform: MusicPlatform) = when (platform) {
        MusicPlatform.NETEASE -> platformShortNetease
        MusicPlatform.KUGOU -> platformShortKugou
        MusicPlatform.MIGU -> platformShortMigu
        MusicPlatform.KUWO -> platformShortKuwo
        MusicPlatform.QQ -> platformShortQq
        MusicPlatform.LX -> platformShortLx
        MusicPlatform.LOCAL -> platformShortLocal
    }

    override fun platformBadgeName(platform: MusicPlatform) = if (platform == MusicPlatform.QQ) "QQ" else platformShortName(platform)
}
