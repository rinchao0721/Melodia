package com.lin0721.linmusic.desktop.ui.shell

import com.lin0721.linmusic.desktop.ui.plugin.PluginPageScreen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.ViewModel
import com.lin0721.linmusic.desktop.ui.artist.ArtistPage
import com.lin0721.linmusic.desktop.ui.cloud.CloudPage
import com.lin0721.linmusic.desktop.ui.home.DailyRecommendPage
import com.lin0721.linmusic.desktop.ui.home.HomePage
import com.lin0721.linmusic.desktop.ui.home.KugouCategoryPage
import com.lin0721.linmusic.desktop.ui.home.StyleDetailPage
import com.lin0721.linmusic.desktop.ui.local.LocalPlaylistPage
import com.lin0721.linmusic.desktop.ui.navigation.DesktopEntry
import com.lin0721.linmusic.desktop.ui.navigation.DesktopFrameHost
import com.lin0721.linmusic.desktop.ui.navigation.DesktopRoute
import com.lin0721.linmusic.desktop.ui.playlist.PlaylistPage
import com.lin0721.linmusic.desktop.ui.podcast.PodcastCategoryPage
import com.lin0721.linmusic.desktop.ui.podcast.PodcastSubscribedPage
import com.lin0721.linmusic.desktop.ui.podcast.PodcastToplistPage
import com.lin0721.linmusic.desktop.ui.podcast.RadioDetailPage
import com.lin0721.linmusic.desktop.ui.profile.FollowListPage
import com.lin0721.linmusic.desktop.ui.profile.KugouProfilePage
import com.lin0721.linmusic.desktop.ui.profile.ProfilePage
import com.lin0721.linmusic.desktop.ui.profile.RecentPlayPage
import com.lin0721.linmusic.desktop.ui.search.BrowsePage
import com.lin0721.linmusic.desktop.ui.search.PlaylistCategoryPage
import com.lin0721.linmusic.desktop.ui.search.SearchPage
import com.lin0721.linmusic.desktop.ui.listentogether.ListenTogetherPage
import com.lin0721.linmusic.desktop.ui.message.MessagesPage
import com.lin0721.linmusic.core.ui.components.CollectPromptEvent
import com.lin0721.linmusic.desktop.ui.settings.SettingsPage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

// 取该栈帧专属的页面 ViewModel；toasts 与 collectPrompts 为需要转发到全局提示的事件流
private inline fun <reified T : ViewModel> DesktopFrameHost.pageViewModel(
    entry: DesktopEntry,
    factory: PageViewModelFactory,
    noinline toasts: (T) -> Flow<String> = { emptyFlow() },
    noinline collectPrompts: (T) -> Flow<CollectPromptEvent> = { emptyFlow() }
): T = viewModelFor(entry.id, T::class, toasts, collectPrompts) { factory.create(T::class) }

// 路由到页面的映射；对密封的 DesktopRoute 穷尽匹配，新增路由漏写时编译报错
@Composable
internal fun RouteContent(
    entry: DesktopEntry,
    frameHost: DesktopFrameHost,
    deps: DesktopAppDependencies,
    state: DesktopAppState
) {
    val factory = deps.pageViewModels
    val controller = deps.playbackController
    when (val route = entry.route) {
        DesktopRoute.Home -> {
            if (state.showNewWorks) {
                LaunchedEffect(deps.newWorksViewModel) {
                    deps.newWorksViewModel.collectPromptEvent.collect(state::showCollectPrompt)
                }
            }
            HomePage(
                viewModel = deps.homeViewModel,
                musicViewModel = deps.musicViewModel,
                kugouMusicViewModel = deps.kugouMusicViewModel,
                kugouFollowNewViewModel = deps.kugouFollowNewViewModel,
                podcastViewModel = deps.podcastViewModel,
                newWorksViewModel = deps.newWorksViewModel,
                selectedTab = state.homeTab,
                onTabSelected = state::selectHomeTab,
                newWorksSelected = state.showNewWorks,
                onNewWorksSelectedChange = state::selectNewWorks,
                onPlaylistClick = { id, title -> state.navigate(DesktopRoute.Playlist(id, title)) },
                onStyleClick = { id, name -> state.navigate(DesktopRoute.Style(id, name)) },
                onKugouCategoryClick = { id, name, parentId, parentName, colorIndex ->
                    state.navigate(DesktopRoute.KugouCategory(id, name, parentId, parentName, colorIndex))
                }
            )
        }
        is DesktopRoute.Style -> StyleDetailPage(
            tagId = route.id,
            name = route.name,
            viewModel = frameHost.pageViewModel(entry, factory, toasts = { it.toastEvent }),
            controller = controller
        )
        DesktopRoute.DailyRecommend -> DailyRecommendPage(
            viewModel = frameHost.pageViewModel(entry, factory, toasts = { it.toastEvent }),
            controller = controller,
            songActions = deps.songActions
        )
        is DesktopRoute.Playlist -> PlaylistPage(
            playlistId = route.id,
            isAlbum = route.isAlbum,
            entityId = route.entityId,
            viewModel = frameHost.pageViewModel(entry, factory, toasts = { it.toastEvent }, collectPrompts = { it.collectPromptEvent }),
            controller = controller
        )
        is DesktopRoute.LocalPlaylist -> LocalPlaylistPage(
            playlistId = route.id,
            actions = deps.localMusic,
            cloud = deps.cloudMusic,
            controller = controller,
            songActions = deps.songActions
        )
        DesktopRoute.Cloud -> CloudPage(
            actions = deps.cloudMusic,
            controller = controller,
            songActions = deps.songActions
        )
        DesktopRoute.Browse -> BrowsePage(
            viewModel = deps.searchViewModel,
            onHotSearchClick = { keyword ->
                state.navigate(DesktopRoute.Search)
                deps.searchViewModel.searchWithKeyword(keyword)
            },
            onCategoryClick = { state.navigate(DesktopRoute.PlaylistCategory(it)) }
        )
        is DesktopRoute.PlaylistCategory -> PlaylistCategoryPage(
            category = route.name,
            viewModel = frameHost.pageViewModel(entry, factory, toasts = { it.toastEvent }),
            onPlaylistClick = { id, title -> state.navigate(DesktopRoute.Playlist(id, title)) }
        )
        is DesktopRoute.KugouCategory -> KugouCategoryPage(
            parentCategoryId = route.parentCategoryId,
            parentCategoryName = route.parentCategoryName,
            initialCategoryId = route.categoryId,
            initialCategoryName = route.name,
            initialColorIndex = route.colorIndex,
            musicViewModel = deps.kugouMusicViewModel,
            viewModel = frameHost.pageViewModel(entry, factory),
            onPlaylistClick = { playlist -> state.openPlaylistEntity(playlist.id.canonical, playlist.name, false) }
        )
        is DesktopRoute.Artist -> ArtistPage(
            artistId = route.id,
            entityId = route.entityId,
            viewModel = frameHost.pageViewModel(entry, factory, toasts = { it.toastEvent }, collectPrompts = { it.collectPromptEvent }),
            controller = controller
        )
        is DesktopRoute.Radio -> RadioDetailPage(
            radioId = route.id,
            viewModel = frameHost.pageViewModel(entry, factory, toasts = { it.toastEvent })
        )
        DesktopRoute.PodcastSubscribed -> PodcastSubscribedPage(viewModel = frameHost.pageViewModel(entry, factory))
        DesktopRoute.PodcastToplist -> PodcastToplistPage(viewModel = frameHost.pageViewModel(entry, factory))
        is DesktopRoute.PodcastCategory -> PodcastCategoryPage(
            categoryId = route.id,
            name = route.name,
            viewModel = frameHost.pageViewModel(entry, factory)
        )
        DesktopRoute.RecentPlay -> RecentPlayPage(
            viewModel = frameHost.pageViewModel(entry, factory),
            controller = controller
        )
        is DesktopRoute.Profile -> ProfilePage(
            uid = route.uid,
            viewModel = frameHost.pageViewModel(entry, factory, toasts = { it.toastEvent }),
            controller = controller
        )
        DesktopRoute.KugouProfile -> KugouProfilePage(
            viewModel = frameHost.pageViewModel(entry, factory)
        )
        is DesktopRoute.FollowList -> FollowListPage(
            uid = route.uid,
            mode = route.mode,
            viewModel = frameHost.pageViewModel(entry, factory, toasts = { it.toastEvent })
        )
        DesktopRoute.ListenTogether -> ListenTogetherPage(
            viewModel = deps.listenTogether,
            songPicker = frameHost.pageViewModel(entry, factory),
            pageViewModels = factory
        )
        is DesktopRoute.Messages -> MessagesPage(
            initialPeerUid = route.peerUid,
            initialPeerName = route.peerName,
            initialPeerAvatar = route.peerAvatar,
            messageViewModel = frameHost.pageViewModel(entry, factory, toasts = { it.toastEvent }),
            chatViewModel = frameHost.pageViewModel(entry, factory, toasts = { it.toastEvent }),
            unreadMonitor = deps.privateUnreadMonitor
        )
        is DesktopRoute.PluginPage -> PluginPageScreen(route.pluginId, route.pageId, deps.plugins, deps.pluginPages)
        DesktopRoute.Settings -> SettingsPage(
            common = deps.commonSettingsViewModel,
            desktop = deps.desktopSettingsViewModel,
            lxPlugins = deps.lxPluginSettingsViewModel,
            plugins = deps.plugins,
            updateChecker = deps.updateChecker,
            localLibrary = deps.localMusic.repository,
            downloadScanner = deps.downloadScanner,
            lanLink = deps.lanLink,
            userPreferences = deps.userPreferences,
            accountSwitcher = deps.accountSwitcher,
            onOpenNeteaseLogin = { addAccount ->
                state.loginAddAccount = addAccount
                state.showLogin = true
            },
            onOpenKugouLogin = { addAccount ->
                state.kugouLoginAddAccount = addAccount
                state.showKugouLogin = true
            },
            focusCategory = state.settingsFocus,
            onFocusConsumed = { state.settingsFocus = null }
        )
        DesktopRoute.Search -> {
            LaunchedEffect(deps.searchViewModel) {
                deps.searchViewModel.collectPromptEvent.collect(state::showCollectPrompt)
            }
            SearchPage(
                viewModel = deps.searchViewModel,
                controller = controller,
                onOpenPlaylist = { id, title, isAlbum -> state.navigate(DesktopRoute.Playlist(id, title, isAlbum)) }
            )
        }
    }
}
