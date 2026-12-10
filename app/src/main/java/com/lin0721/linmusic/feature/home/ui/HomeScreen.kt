package com.lin0721.linmusic.feature.home.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.components.LoginBottomSheet
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.components.WebViewLoginScreen
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.ScreenSlideDurationMs
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.home.domain.HomeCardTarget
import com.lin0721.linmusic.feature.music.ui.KugouFollowNewContent
import com.lin0721.linmusic.feature.music.ui.KugouFollowNewViewModel
import com.lin0721.linmusic.feature.music.ui.KugouMusicContent
import com.lin0721.linmusic.feature.music.ui.KugouMusicViewModel
import com.lin0721.linmusic.feature.music.ui.MusicContent
import com.lin0721.linmusic.feature.music.ui.MusicViewModel
import com.lin0721.linmusic.feature.newworks.ui.NewWorksFeedActions
import com.lin0721.linmusic.feature.newworks.ui.NewWorksFeedContent
import com.lin0721.linmusic.feature.newworks.ui.NewWorksViewModel
import com.lin0721.linmusic.feature.playlist.ui.KUGOU_DAILY_RECOMMEND_ID
import com.lin0721.linmusic.feature.podcast.ui.PodcastHomeActions
import com.lin0721.linmusic.feature.podcast.ui.PodcastHomeContent
import com.lin0721.linmusic.feature.podcast.ui.PodcastHomeViewModel
import org.koin.androidx.compose.koinViewModel

internal const val TAB_ALL = 0
internal const val TAB_MUSIC = 1
internal const val TAB_PODCAST = 2

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onOpenLocalMusic: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel(),
    musicViewModel: MusicViewModel = koinViewModel(),
    kugouMusicViewModel: KugouMusicViewModel = koinViewModel(),
    kugouFollowNewViewModel: KugouFollowNewViewModel = koinViewModel(),
    podcastViewModel: PodcastHomeViewModel = koinViewModel(),
    newWorksViewModel: NewWorksViewModel = koinViewModel(),
    selectedTab: Int = TAB_ALL,
    onTabSelected: (Int) -> Unit = {},
    // 音乐 tab「最新」二级药丸的选中态：由 MelodiaNavigationState 持有，
    // 避免从新作 feed 点进详情页再返回时（HomeScreen 被销毁重建）状态丢失回到曲风浏览
    showNewWorksFeed: Boolean = false,
    onShowNewWorksFeedChanged: (Boolean) -> Unit = {},
    onPlaylistClick: (Long, Boolean) -> Unit = { _, _ -> },
    onPlaylistEntityClick: (String, Boolean) -> Unit = { _, _ -> },
    onArtistClick: (Long) -> Unit = {},
    onRadioClick: (Long) -> Unit = {},
    onPodcastSubscribedClick: () -> Unit = {},
    onPodcastToplistClick: () -> Unit = {},
    onPodcastCategoryClick: (id: Long, name: String) -> Unit = { _, _ -> },
    onStyleClick: (id: Long, name: String) -> Unit = { _, _ -> },
    onKugouCategoryClick: (
        categoryId: Int,
        categoryName: String,
        parentCategoryId: Int,
        parentCategoryName: String,
        colorIndex: Int
    ) -> Unit = { _, _, _, _, _ -> },
    onDailyRecommendClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onCloudClick: () -> Unit = {},
    onOpenSidebar: () -> Unit = {},
    onOpenPlayer: () -> Unit = {},
    onLoginScreenVisibilityChanged: (Boolean) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sections by viewModel.sections.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val showRecentPlay by viewModel.showRecentPlay.collectAsStateWithLifecycle()
    val showForYou by viewModel.showForYou.collectAsStateWithLifecycle()
    val showSearchButton by viewModel.showSearchButton.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val browsePlatform by viewModel.browsePlatform.collectAsStateWithLifecycle()
    val isKugouEnabled by viewModel.isKugouEnabled.collectAsStateWithLifecycle()
    val kugouAccount by viewModel.kugouAccount.collectAsStateWithLifecycle()
    val playContext by viewModel.playerManager.playContext.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.playerManager.nowPlaying.collectAsStateWithLifecycle()
    val isPlaying by viewModel.playerManager.isPlaying.collectAsStateWithLifecycle()
    val personalFmMode by viewModel.personalFmMode.collectAsStateWithLifecycle()
    val recentFmTracks by viewModel.recentFmTracks.collectAsStateWithLifecycle()
    val queue by viewModel.playerManager.queue.collectAsStateWithLifecycle()
    val currentIndex by viewModel.playerManager.currentIndex.collectAsStateWithLifecycle()
    val isPersonalFm = playContext == PlaybackController.CONTEXT_PERSONAL_FM
    val isFmPlaying = isPersonalFm && isPlaying
    val fmCoverUrls = remember(isPersonalFm, queue, currentIndex, recentFmTracks) {
        if (isPersonalFm && queue.isNotEmpty()) {
            queue.drop(currentIndex.coerceAtLeast(0))
                .asSequence()
                .distinctBy { it.songId }
                .take(3)
                .map { it.coverUrl }
                .toList()
        } else {
            recentFmTracks.take(3).map { it.coverUrl }
        }
    }
    // 漫游以当前曲目为起点，暂停时也显示它的封面
    val isRoamingPlaying = nowPlaying != null
    val roamingCoverUrl = nowPlaying?.artworkUri.orEmpty()
    val hotTopCoverUrl by viewModel.hotlistTopCoverUrl.collectAsStateWithLifecycle()
    val musicUiState by musicViewModel.uiState.collectAsStateWithLifecycle()
    val kugouMusicUiState by kugouMusicViewModel.uiState.collectAsStateWithLifecycle()
    val kugouFollowNewUiState by kugouFollowNewViewModel.uiState.collectAsStateWithLifecycle()
    val kugouFollowNewStatus by kugouFollowNewViewModel.status.collectAsStateWithLifecycle()
    val kugouFollowNewImportState by kugouFollowNewViewModel.importState.collectAsStateWithLifecycle()
    val podcastState by podcastViewModel.state.collectAsStateWithLifecycle()
    val newWorksUiState by newWorksViewModel.uiState.collectAsStateWithLifecycle()
    val newWorksCollectState by newWorksViewModel.collectState.collectAsStateWithLifecycle()
    val newWorksImportState by newWorksViewModel.importState.collectAsStateWithLifecycle()
    val newWorksStatus by newWorksViewModel.releaseStatus.collectAsStateWithLifecycle()

    var showLoginSheet by remember { mutableStateOf(false) }
    var showWebViewLogin by remember { mutableStateOf(false) }
    var openPlayerOnFmStart by remember { mutableStateOf(false) }

    // 监听网页登录界面可见性变化，并通知上层以隐藏悬浮底栏
    LaunchedEffect(showWebViewLogin) {
        onLoginScreenVisibilityChanged(showWebViewLogin)
    }

    LaunchedEffect(openPlayerOnFmStart, playContext, nowPlaying) {
        if (openPlayerOnFmStart && playContext == PlaybackController.CONTEXT_PERSONAL_FM && nowPlaying != null) {
            openPlayerOnFmStart = false
            onOpenPlayer()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collect { message ->
            openPlayerOnFmStart = false
            ToastManager.showToast(message)
        }
    }

    LaunchedEffect(newWorksViewModel) {
        newWorksViewModel.toastEvent.collect { message ->
            ToastManager.showToast(message)
        }
    }

    LaunchedEffect(kugouFollowNewViewModel) {
        kugouFollowNewViewModel.toastEvent.collect { message ->
            ToastManager.showToast(message)
        }
    }

    // 本地模式只有单页；酷狗模式只有「发现」与「音乐」
    val singleFeed = browsePlatform == MusicPlatform.LOCAL
    val isNetease = browsePlatform == MusicPlatform.NETEASE
    val isKugou = browsePlatform == MusicPlatform.KUGOU

    LaunchedEffect(browsePlatform) {
        if (singleFeed && (selectedTab != TAB_ALL || showNewWorksFeed)) {
            onTabSelected(TAB_ALL)
            onShowNewWorksFeedChanged(false)
        } else if (isKugou && selectedTab == TAB_PODCAST) {
            onTabSelected(TAB_ALL)
        }
    }

    // 各 tab 的数据都等真正切过去才拉，避免拖慢「全部」的首屏
    LaunchedEffect(selectedTab, browsePlatform) {
        when (browsePlatform) {
            MusicPlatform.NETEASE -> when (selectedTab) {
                TAB_MUSIC -> musicViewModel.loadIfNeeded()
                TAB_PODCAST -> podcastViewModel.loadIfNeeded()
            }
            MusicPlatform.KUGOU -> if (selectedTab == TAB_MUSIC) {
                kugouMusicViewModel.loadIfNeeded()
            }
            else -> Unit
        }
    }

    LaunchedEffect(showNewWorksFeed, selectedTab, browsePlatform) {
        when {
            isNetease && showNewWorksFeed -> newWorksViewModel.loadIfNeeded()
            isKugou && selectedTab == TAB_MUSIC && showNewWorksFeed -> kugouFollowNewViewModel.loadIfNeeded()
        }
    }

    // 未登录也打开侧栏，侧栏里提供登录与设置入口
    val onAvatarClick: () -> Unit = onOpenSidebar

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MelodiaColors.PageFill)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶栏跨 tab 只渲染一次，切 tab 时不会被重建，FilterPills 的展开动画状态才能保留
            HomeSharedHeader(
                userProfile = userProfile,
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
                secondarySelected = showNewWorksFeed,
                onSecondarySelected = { onShowNewWorksFeedChanged(true) },
                onAvatarClick = onAvatarClick,
                showSearchButton = showSearchButton && browsePlatform != MusicPlatform.LOCAL,
                onSearchClick = onSearchClick,
                browsePlatform = browsePlatform,
                kugouAvatarUrl = kugouAccount?.avatarUrl,
                isKugouEnabled = isKugouEnabled
            )

            Box(modifier = Modifier.weight(1f)) {
                when {
                    isKugou && selectedTab == TAB_MUSIC -> {
                        val fadeSpec = uiTween<Float>(200)
                        val slideSpec = uiTween<androidx.compose.ui.unit.IntOffset>(220)
                        AnimatedContent(
                            targetState = showNewWorksFeed,
                            transitionSpec = {
                                val enterOffset = { fullWidth: Int -> if (targetState) 24 else -24 }
                                val exitOffset = { fullWidth: Int -> if (targetState) -24 else 24 }
                                (fadeIn(fadeSpec) + slideInHorizontally(slideSpec, enterOffset))
                                    .togetherWith(fadeOut(fadeSpec) + slideOutHorizontally(slideSpec, exitOffset))
                            },
                            label = "kugou_music_subtab"
                        ) { showFollowNew ->
                            if (showFollowNew) {
                                KugouFollowNewContent(
                                    uiState = kugouFollowNewUiState,
                                    status = kugouFollowNewStatus,
                                    importState = kugouFollowNewImportState,
                                    onRetry = kugouFollowNewViewModel::load,
                                    onLoadMore = kugouFollowNewViewModel::loadMore,
                                    onAlbumClick = { album ->
                                        onPlaylistEntityClick(album.id.canonical, true)
                                    },
                                    onTogglePlay = kugouFollowNewViewModel::togglePlayAlbum,
                                    onAddToPlayNext = kugouFollowNewViewModel::addToPlayNext,
                                    onPrepareImportTargets = kugouFollowNewViewModel::prepareImportTargets,
                                    onAddToPlaylist = kugouFollowNewViewModel::addToPlaylist,
                                    onCreatePlaylistAndAdd = kugouFollowNewViewModel::createPlaylistAndAdd
                                )
                            } else {
                                KugouMusicContent(
                                    uiState = kugouMusicUiState,
                                    onSelectCategory = kugouMusicViewModel::selectCategory,
                                    onSubCategoryClick = onKugouCategoryClick,
                                    onRetryCategories = kugouMusicViewModel::loadCategories
                                )
                            }
                        }
                    }

                    isNetease && selectedTab == TAB_MUSIC && showNewWorksFeed -> NewWorksFeedContent(
                        uiState = newWorksUiState,
                        collectState = newWorksCollectState,
                        importState = newWorksImportState,
                        status = newWorksStatus,
                        actions = remember(newWorksViewModel, onPlaylistClick) {
                            NewWorksFeedActions(
                                onAlbumClick = { id -> onPlaylistClick(id, true) },
                                onTogglePlay = newWorksViewModel::togglePlayRelease,
                                onToggleLibrary = newWorksViewModel::toggleInLibrary,
                                onAddToPlayNext = newWorksViewModel::addToPlayNext,
                                onPrepareCollect = newWorksViewModel::prepareCollectDialog,
                                onSaveCollection = { id, items -> newWorksViewModel.savePlaylistCollection(id, items, silent = true) },
                                onSaveNewCollection = newWorksViewModel::createPlaylistAndAddSong,
                                onPrepareImportTargets = newWorksViewModel::prepareImportTargets,
                                onAddToPlaylist = newWorksViewModel::addToPlaylist,
                                onCreatePlaylistAndAdd = newWorksViewModel::createPlaylistAndAdd,
                                onRetry = newWorksViewModel::load,
                                onLoadMore = newWorksViewModel::loadMore
                            )
                        }
                    )

                    isNetease && selectedTab == TAB_MUSIC -> MusicContent(
                        uiState = musicUiState,
                        onStyleClick = onStyleClick,
                        onRequestStyleCover = musicViewModel::requestStyleCover,
                        onRetry = { musicViewModel.loadStyles() }
                    )

                    isNetease && selectedTab == TAB_PODCAST -> PodcastHomeContent(
                        state = podcastState,
                        actions = remember(podcastViewModel, onRadioClick, onPodcastSubscribedClick, onPodcastToplistClick, onPodcastCategoryClick) {
                            PodcastHomeActions(
                                onFilterSelect = podcastViewModel::selectFilter,
                                onResume = podcastViewModel::resume,
                                onPickClick = podcastViewModel::playPicks,
                                onRadioClick = { onRadioClick(it.id) },
                                onOpenSubscribed = onPodcastSubscribedClick,
                                onOpenToplist = onPodcastToplistClick,
                                onOpenCategory = onPodcastCategoryClick,
                                onLoginClick = { showLoginSheet = true },
                                onRetryAll = podcastViewModel::refresh,
                                onRetrySubscribed = podcastViewModel::retrySubscribed,
                                onRetryPicks = podcastViewModel::retryPicks,
                                onRetryCategoryGroups = podcastViewModel::retryCategoryGroups,
                                onRetryToplist = podcastViewModel::retryToplistRadios,
                                onRetryCategoryRadios = podcastViewModel::retryCategoryRadios
                            )
                        }
                    )

                    else -> {
                        val navigateTarget: (HomeCardTarget) -> Unit = { target ->
                            when (target) {
                                is HomeCardTarget.PlaylistEntity -> {
                                    val longId = target.entityId.toLongOrNull()
                                    if (longId != null && browsePlatform == MusicPlatform.NETEASE) {
                                        onPlaylistClick(longId, target.isAlbum)
                                    } else {
                                        onPlaylistEntityClick(target.entityId, target.isAlbum)
                                    }
                                }
                                HomeCardTarget.Toplists -> Unit
                                HomeCardTarget.Cloud -> onCloudClick()
                                HomeCardTarget.None -> Unit
                            }
                        }
                        HomeContent(
                            uiState = uiState,
                            onOpenLocalMusic = onOpenLocalMusic,
                            sections = sections,
                            isRefreshing = isRefreshing,
                            onRefresh = { viewModel.refreshHomeData() },
                            onRetry = { viewModel.loadHomeData() },
                            onLoadMore = { viewModel.loadMoreShelves() },
                            onQuickCardClick = { card ->
                                navigateTarget(viewModel.openTargetOf(card))
                            },
                            onDailyOpen = { platform ->
                                if (platform == MusicPlatform.KUGOU) {
                                    onPlaylistEntityClick(KUGOU_DAILY_RECOMMEND_ID, false)
                                } else {
                                    onDailyRecommendClick()
                                }
                            },
                            onDailyPlay = { viewModel.playDailySong() },
                            onShelfCardClick = { _, card ->
                                navigateTarget(viewModel.openTargetOf(card))
                            },
                            onShelfCardPlay = { shelf, card ->
                                viewModel.playCard(card, shelf.cards, shelf.title)
                            },
                            onShelfCardPlayNext = { card ->
                                viewModel.addCardToPlayNext(card)
                            },
                            onPlaylistClick = onPlaylistClick,
                            onPersonalFmClick = {
                                if (browsePlatform == MusicPlatform.NETEASE && userProfile != null) {
                                    openPlayerOnFmStart = true
                                } else if (browsePlatform == MusicPlatform.KUGOU && kugouAccount != null) {
                                    openPlayerOnFmStart = true
                                }
                                viewModel.startPersonalFm()
                            },
                            onRoamingClick = { viewModel.startRoaming() },
                            personalFmMode = personalFmMode,
                            fmCoverUrls = fmCoverUrls,
                            isPersonalFm = isPersonalFm,
                            isFmPlaying = isFmPlaying,
                            roamingCoverUrl = roamingCoverUrl,
                            hotTopCoverUrl = hotTopCoverUrl,
                            isRoamingPlaying = isRoamingPlaying,
                            showForYou = showForYou
                        )
                    }
                }
            }
        }

        // 登录相关的弹窗保持在最顶层
        if (showLoginSheet) {
            LoginBottomSheet(
                onDismiss = { showLoginSheet = false },
                onWebLogin = {
                    showLoginSheet = false
                    showWebViewLogin = true
                },
                onLoginSuccess = { cookies ->
                    showLoginSheet = false
                    viewModel.handleLoginSuccess(cookies)
                }
            )
        }

        AnimatedVisibility(
            visible = showWebViewLogin,
            enter = slideInVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeIn(uiTween(ScreenSlideDurationMs)),
            exit = slideOutVertically(uiTween(ScreenSlideDurationMs)) { it } + fadeOut(uiTween(ScreenSlideDurationMs))
        ) {
            WebViewLoginScreen(
                onClose = { showWebViewLogin = false },
                onLoginSuccess = { cookies ->
                    showWebViewLogin = false
                    viewModel.handleLoginSuccess(cookies)
                }
            )
        }
    }
}
