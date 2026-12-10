package com.lin0721.linmusic

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.back.PredictiveBackTransitionContainer
import com.lin0721.linmusic.core.ui.back.predictiveContentTransform
import com.lin0721.linmusic.core.ui.back.rememberPredictiveBackTransition
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.feature.home.ui.HomeScreen
import com.lin0721.linmusic.feature.home.ui.HomeViewModel
import com.lin0721.linmusic.feature.localmusic.ui.LocalMusicNavigation
import com.lin0721.linmusic.feature.localmusic.ui.collection.LocalAlbumScreen
import com.lin0721.linmusic.feature.localmusic.ui.collection.LocalAlbumsScreen
import com.lin0721.linmusic.feature.localmusic.ui.collection.LocalArtistScreen
import com.lin0721.linmusic.feature.localmusic.ui.collection.LocalArtistsScreen
import com.lin0721.linmusic.feature.localmusic.ui.library.LocalDownloadsScreen
import com.lin0721.linmusic.feature.localmusic.ui.library.LocalLibraryScreen
import com.lin0721.linmusic.feature.localmusic.ui.playlist.LocalPlaylistScreen
import com.lin0721.linmusic.feature.localmusic.ui.playlist.LocalPlaylistsScreen
import com.lin0721.linmusic.feature.localmusic.ui.songs.LocalSongsScreen
import com.lin0721.linmusic.feature.localmusic.ui.tageditor.LocalTagEditorScreen
import com.lin0721.linmusic.feature.profile.ui.FollowListMode

// ────────────────────────────────────────────────────────────────────────────
// 六个主屏幕之间的切换动画与路由分发
// ────────────────────────────────────────────────────────────────────────────
@Composable
fun MelodiaNavHost(
    currentEntry: NavEntry,
    liveEntryIds: Set<Long>,
    backGestureState: PageBackGestureState,
    homeViewModel: HomeViewModel,
    homeTab: Int,
    showMusicNewWorks: Boolean,
    searchAutoFocus: Boolean,
    onOpenSidebar: () -> Unit,
    onLoginScreenVisibilityChanged: (Boolean) -> Unit,
    onNavigateToPlaylist: (id: Long, isAlbum: Boolean) -> Unit,
    onNavigateToArtist: (Long) -> Unit,
    onNavigateToPlaylistEntity: (entityId: String, isAlbum: Boolean) -> Unit = { _, _ -> },
    onNavigateToArtistEntity: (entityId: String) -> Unit = {},
    onNavigateToRadio: (Long) -> Unit,
    onNavigateToPlaylistCategory: (String) -> Unit,
    onNavigateToKugouCategory: (Int, String, Int, String, Int) -> Unit = { _, _, _, _, _ -> },
    onNavigateToProfile: (Long) -> Unit,
    onNavigateToFollowList: (Long, FollowListMode) -> Unit,
    onNavigateToPrivateChat: (Long) -> Unit,
    onHomeTabSelected: (Int) -> Unit,
    onShowMusicNewWorksChanged: (Boolean) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToLocalMusic: () -> Unit,
    onNavigateToScreen: (Screen) -> Unit,
    onOpenRecognition: () -> Unit,
    onOpenPlayer: () -> Unit,
    onBack: () -> Unit,
    isLocalPlaylistsRootTab: Boolean = false
) {
    val motion = LocalUiMotion.current
    val localMusicNavigation = remember(onBack, onNavigateToScreen, onNavigateToArtist, onNavigateToPlaylist, onLoginScreenVisibilityChanged, onNavigateToPrivateChat) {
        LocalMusicNavigation(
            onBack = onBack,
            openSongs = { onNavigateToScreen(Screen.LocalSongs) },
            openArtists = { onNavigateToScreen(Screen.LocalArtists) },
            openAlbums = { onNavigateToScreen(Screen.LocalAlbums) },
            openArtist = { onNavigateToScreen(Screen.LocalArtist(it)) },
            openAlbum = { onNavigateToScreen(Screen.LocalAlbum(it)) },
            openPlaylists = { onNavigateToScreen(Screen.LocalPlaylists) },
            openPlaylist = { onNavigateToScreen(Screen.LocalPlaylist(it)) },
            openSettings = { onNavigateToScreen(Screen.LocalMusicSettings) },
            openOnlineArtist = onNavigateToArtist,
            openOnlineAlbum = { onNavigateToPlaylist(it, true) },
            openTagEditor = { onNavigateToScreen(Screen.LocalTagEditor(it)) },
            onLoginScreenVisibilityChanged = onLoginScreenVisibilityChanged,
            openPrivateChat = onNavigateToPrivateChat
        )
    }
    val userProfile by homeViewModel.userProfile.collectAsStateWithLifecycle()
    val browsePlatform by homeViewModel.browsePlatform.collectAsStateWithLifecycle()
    val isKugouEnabled by homeViewModel.isKugouEnabled.collectAsStateWithLifecycle()
    val saveableStateHolder = rememberSaveableStateHolder()
    val frameStores = viewModel<NavFrameStores>()
    val scope = rememberCoroutineScope()
    val latestLiveEntryIds by rememberUpdatedState(liveEntryIds)
    val frameRegistry = remember(saveableStateHolder, frameStores) {
        NavFrameRegistry(saveableStateHolder, frameStores, { latestLiveEntryIds }, scope)
    }
    LaunchedEffect(liveEntryIds) { frameRegistry.reconcile() }

    val screenTransition = rememberPredictiveBackTransition(
        currentState = currentEntry,
        gestureState = backGestureState,
        label = "screen_transition"
    )

    screenTransition.AnimatedContent(
        transitionSpec = {
            predictiveContentTransform(backGestureState) {
                val forward = targetState.screen != Screen.Home
                val offsetY = 40
                if (forward) {
                    (fadeIn(motion.tween(420, delayMillis = 100, easing = FastOutSlowInEasing))
                            + slideInVertically(motion.tween(420, delayMillis = 100, easing = FastOutSlowInEasing)) { offsetY })
                        .togetherWith(
                            fadeOut(motion.tween(300, easing = FastOutSlowInEasing))
                                    + slideOutVertically(motion.tween(300, easing = FastOutSlowInEasing)) { -offsetY }
                        )
                } else {
                    (fadeIn(motion.tween(420, delayMillis = 100, easing = FastOutSlowInEasing))
                            + slideInVertically(motion.tween(420, delayMillis = 100, easing = FastOutSlowInEasing)) { -offsetY })
                        .togetherWith(
                            fadeOut(motion.tween(300, easing = FastOutSlowInEasing))
                                    + slideOutVertically(motion.tween(300, easing = FastOutSlowInEasing)) { offsetY }
                        )
                }.using(SizeTransform(clip = false))
            }
        },
        contentKey = { it.id }
    ) { entry ->
        PredictiveBackTransitionContainer(
            parentTransition = screenTransition,
            itemState = entry,
            gestureState = backGestureState
        ) {
            frameRegistry.Provide(entry) {
                val screen = entry.screen
            when (screen) {
                is Screen.Home -> {
                    val browsePlatform by homeViewModel.browsePlatform.collectAsStateWithLifecycle()
                    if (browsePlatform == MusicPlatform.LOCAL) {
                        LocalLibraryScreen(
                            navigation = localMusicNavigation,
                            isRootTab = true,
                            onOpenSidebar = onOpenSidebar
                        )
                    } else {
                        HomeScreen(
                            viewModel = homeViewModel,
                            selectedTab = homeTab,
                            onTabSelected = onHomeTabSelected,
                            showNewWorksFeed = showMusicNewWorks,
                            onShowNewWorksFeedChanged = onShowMusicNewWorksChanged,
                            onPlaylistClick = onNavigateToPlaylist,
                            onPlaylistEntityClick = onNavigateToPlaylistEntity,
                            onArtistClick = onNavigateToArtist,
                            onRadioClick = onNavigateToRadio,
                            onPodcastSubscribedClick = { onNavigateToScreen(Screen.PodcastSubscribed) },
                            onPodcastToplistClick = { onNavigateToScreen(Screen.PodcastToplist) },
                            onPodcastCategoryClick = { id, name -> onNavigateToScreen(Screen.PodcastCategory(id, name)) },
                            onStyleClick = { id, name -> onNavigateToScreen(Screen.Style(id, name)) },
                            onKugouCategoryClick = onNavigateToKugouCategory,
                            onDailyRecommendClick = { onNavigateToScreen(Screen.DailyRecommend) },
                            onSearchClick = onNavigateToSearch,
                            onCloudClick = { onNavigateToScreen(Screen.Cloud) },
                            onOpenSidebar = onOpenSidebar,
                            onOpenPlayer = onOpenPlayer,
                            onOpenLocalMusic = onNavigateToLocalMusic,
                            onLoginScreenVisibilityChanged = onLoginScreenVisibilityChanged
                        )
                    }
                }
                is Screen.Playlist -> {
                    com.lin0721.linmusic.feature.playlist.ui.PlaylistScreen(
                        playlistId = screen.id,
                        isAlbum = screen.isAlbum,
                        entityId = screen.entityId,
                        onBack = onBack,
                        onArtistClick = onNavigateToArtist,
                        onAlbumClick = { albumId -> onNavigateToPlaylist(albumId, true) },
                        onArtistEntityClick = onNavigateToArtistEntity,
                        onAlbumEntityClick = { eid -> onNavigateToPlaylistEntity(eid, true) },
                        onNavigateToProfile = onNavigateToProfile,
                        onNavigateToPrivateChat = onNavigateToPrivateChat
                    )
                }
                is Screen.Search -> {
                    com.lin0721.linmusic.feature.search.ui.SearchScreen(
                        autoFocus = searchAutoFocus,
                        onOpenSidebar = onOpenSidebar,
                        onPlaylistClick = onNavigateToPlaylist,
                        onArtistClick = onNavigateToArtist,
                        onRadioClick = onNavigateToRadio,
                        onPlaylistCategoryClick = onNavigateToPlaylistCategory,
                        onOpenRecognition = onOpenRecognition,
                        onNavigateToPrivateChat = onNavigateToPrivateChat,
                        onPlaylistEntityClick = onNavigateToPlaylistEntity,
                        onArtistEntityClick = onNavigateToArtistEntity
                    )
                }
                is Screen.Library -> {
                    com.lin0721.linmusic.feature.library.ui.LibraryScreen(
                        onPlaylistClick = { id -> onNavigateToPlaylist(id, false) },
                        onArtistClick = onNavigateToArtist,
                        onAlbumClick = { id -> onNavigateToPlaylist(id, true) },
                        onBack = onBack,
                        onOpenSidebar = onOpenSidebar,
                        onLoginScreenVisibilityChanged = onLoginScreenVisibilityChanged,
                        onNavigateToLocalMusic = onNavigateToLocalMusic,
                        onPlaylistEntityClick = { entityId -> onNavigateToPlaylistEntity(entityId, false) },
                        onArtistEntityClick = onNavigateToArtistEntity,
                        onAlbumEntityClick = { entityId -> onNavigateToPlaylistEntity(entityId, true) }
                    )
                }
                is Screen.LocalMusic -> LocalLibraryScreen(navigation = localMusicNavigation)
                is Screen.LocalSongs -> LocalSongsScreen(navigation = localMusicNavigation)
                is Screen.LocalArtists -> LocalArtistsScreen(navigation = localMusicNavigation)
                is Screen.LocalAlbums -> LocalAlbumsScreen(navigation = localMusicNavigation)
                is Screen.LocalArtist -> LocalArtistScreen(name = screen.name, navigation = localMusicNavigation)
                is Screen.LocalAlbum -> LocalAlbumScreen(albumKey = screen.key, navigation = localMusicNavigation)
                is Screen.LocalPlaylists -> LocalPlaylistsScreen(navigation = localMusicNavigation, isRootTab = isLocalPlaylistsRootTab)
                is Screen.LocalPlaylist -> LocalPlaylistScreen(playlistId = screen.id, navigation = localMusicNavigation)
                is Screen.LocalMusicSettings -> {
                    com.lin0721.linmusic.feature.localmusic.ui.settings.LocalMusicSettingsScreen(onBack = onBack)
                }
                is Screen.LocalTagEditor -> LocalTagEditorScreen(trackUri = screen.uri, navigation = localMusicNavigation)
                is Screen.Settings -> {
                    com.lin0721.linmusic.feature.settings.ui.SettingsScreen(
                        onBack = onBack
                    )
                }
                is Screen.Radio -> {
                    com.lin0721.linmusic.feature.podcast.ui.RadioDetailScreen(
                        radioId = screen.id,
                        onBack = onBack
                    )
                }
                is Screen.PodcastSubscribed -> {
                    com.lin0721.linmusic.feature.podcast.ui.PodcastSubscribedScreen(
                        onBack = onBack,
                        onRadioClick = onNavigateToRadio
                    )
                }
                is Screen.PodcastToplist -> {
                    com.lin0721.linmusic.feature.podcast.ui.PodcastToplistScreen(
                        onBack = onBack,
                        onRadioClick = onNavigateToRadio
                    )
                }
                is Screen.PodcastCategory -> {
                    com.lin0721.linmusic.feature.podcast.ui.PodcastCategoryScreen(
                        categoryId = screen.id,
                        name = screen.name,
                        onBack = onBack,
                        onRadioClick = onNavigateToRadio
                    )
                }
                is Screen.Style -> {
                    com.lin0721.linmusic.feature.music.ui.StyleDetailScreen(
                        tagId = screen.id,
                        name = screen.name,
                        onBack = onBack,
                        onPlaylistClick = { playlistId -> onNavigateToPlaylist(playlistId, false) },
                        onAlbumClick = { albumId -> onNavigateToPlaylist(albumId, true) },
                        onArtistClick = onNavigateToArtist
                    )
                }
                is Screen.DailyRecommend -> {
                    com.lin0721.linmusic.feature.home.ui.DailyRecommendScreen(
                        onBack = onBack,
                        onArtistClick = onNavigateToArtist,
                        onAlbumClick = { albumId -> onNavigateToPlaylist(albumId, true) },
                        onNavigateToPrivateChat = onNavigateToPrivateChat
                    )
                }
                is Screen.Artist -> {
                    com.lin0721.linmusic.feature.artist.ui.ArtistScreen(
                        artistId = screen.id,
                        entityId = screen.entityId,
                        onBack = onBack,
                        onArtistClick = onNavigateToArtist,
                        onPlaylistClick = { playlistId -> onNavigateToPlaylist(playlistId, false) },
                        onAlbumClick = { albumId -> onNavigateToPlaylist(albumId, true) },
                        onArtistEntityClick = onNavigateToArtistEntity,
                        onPlaylistEntityClick = { eid -> onNavigateToPlaylistEntity(eid, false) },
                        onAlbumEntityClick = { eid -> onNavigateToPlaylistEntity(eid, true) },
                        onNavigateToPrivateChat = onNavigateToPrivateChat
                    )
                }
                is Screen.RecentPlay -> {
                    com.lin0721.linmusic.feature.recent.ui.RecentPlayScreen(
                        onBack = onBack,
                        onPlaylistClick = { id -> onNavigateToPlaylist(id, false) },
                        onAlbumClick = { id -> onNavigateToPlaylist(id, true) },
                        onEntityClick = onNavigateToPlaylistEntity
                    )
                }
                is Screen.ListenData -> {
                    com.lin0721.linmusic.feature.listendata.ui.ListenDataScreen(
                        onBack = onBack,
                        onArtistClick = onNavigateToArtist
                    )
                }
                is Screen.Cloud -> {
                    com.lin0721.linmusic.feature.cloud.ui.CloudScreen(onBack = onBack)
                }
                is Screen.Downloads -> {
                    val browsePlatform by homeViewModel.browsePlatform.collectAsStateWithLifecycle()
                    if (browsePlatform == MusicPlatform.LOCAL) {
                        LocalDownloadsScreen(
                            navigation = localMusicNavigation,
                            onOpenSidebar = onOpenSidebar
                        )
                    } else {
                        com.lin0721.linmusic.feature.downloads.ui.DownloadsScreen(onBack = onBack)
                    }
                }
                is Screen.Message -> {
                    com.lin0721.linmusic.feature.message.ui.MessageScreen(
                        onBack = onBack,
                        onUserClick = onNavigateToProfile,
                        onConversationClick = onNavigateToPrivateChat
                    )
                }
                is Screen.PrivateChat -> {
                    com.lin0721.linmusic.feature.message.ui.PrivateChatScreen(
                        userId = screen.uid,
                        onBack = onBack,
                        onUserClick = onNavigateToProfile,
                        onPlaylistClick = onNavigateToPlaylist
                    )
                }
                is Screen.MyProfile -> {
                    if (browsePlatform == com.lin0721.linmusic.core.source.MusicPlatform.KUGOU && isKugouEnabled) {
                        com.lin0721.linmusic.feature.profile.ui.KugouProfileScreen(
                            onBack = onBack,
                            onPlaylistEntityClick = { entityId -> onNavigateToPlaylistEntity(entityId, false) }
                        )
                    } else {
                        val profile = userProfile
                        if (profile != null) {
                            com.lin0721.linmusic.feature.profile.ui.ProfileScreen(
                                uid = profile.uid,
                                onBack = onBack,
                                onNavigateToFollowList = onNavigateToFollowList,
                                onPlaylistClick = { playlistId -> onNavigateToPlaylist(playlistId, false) }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MelodiaColors.PageFill)
                            )
                        }
                    }
                }
                is Screen.KugouProfile -> {
                    com.lin0721.linmusic.feature.profile.ui.KugouProfileScreen(
                        onBack = onBack,
                        onPlaylistEntityClick = { entityId -> onNavigateToPlaylistEntity(entityId, false) }
                    )
                }
                is Screen.PlaylistCategory -> {
                    com.lin0721.linmusic.feature.search.ui.PlaylistCategoryScreen(
                        category = screen.category,
                        onBack = onBack,
                        onPlaylistClick = { id -> onNavigateToPlaylist(id, false) }
                    )
                }
                is Screen.KugouCategory -> {
                    com.lin0721.linmusic.feature.music.ui.KugouCategoryScreen(
                        parentCategoryId = screen.parentCategoryId,
                        parentCategoryName = screen.parentCategoryName,
                        initialCategoryId = screen.categoryId,
                        initialCategoryName = screen.categoryName,
                        initialColorIndex = screen.colorIndex,
                        onBack = onBack,
                        onPlaylistClick = { playlist -> onNavigateToPlaylistEntity(playlist.id.canonical, false) }
                    )
                }
                is Screen.Profile -> {
                    com.lin0721.linmusic.feature.profile.ui.ProfileScreen(
                        uid = screen.uid,
                        onBack = onBack,
                        onNavigateToFollowList = onNavigateToFollowList,
                        onPlaylistClick = { playlistId -> onNavigateToPlaylist(playlistId, false) },
                        onMessageClick = onNavigateToPrivateChat
                    )
                }
                is Screen.FollowList -> {
                    com.lin0721.linmusic.feature.profile.ui.FollowListScreen(
                        uid = screen.uid,
                        mode = screen.mode,
                        onBack = onBack,
                        onUserClick = onNavigateToProfile
                    )
                }
            }
        }
        }
    }
}
