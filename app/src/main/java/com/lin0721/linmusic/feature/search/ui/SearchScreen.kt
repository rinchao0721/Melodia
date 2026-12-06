package com.lin0721.linmusic.feature.search.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalGlobalOverlayOpen
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.toDeterministicLegacyId
import com.lin0721.linmusic.core.playlistexternal.toPlaylistTrack
import com.lin0721.linmusic.core.share.SongShareLink
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.components.ArtistPickerEntry
import com.lin0721.linmusic.core.ui.components.ArtistPickerSheet
import com.lin0721.linmusic.core.ui.components.KugouLoginBottomSheet
import com.lin0721.linmusic.core.ui.components.LoginBottomSheet
import com.lin0721.linmusic.core.ui.components.PlaylistCollectSheet
import com.lin0721.linmusic.core.ui.components.CollectPromptEffect
import com.lin0721.linmusic.core.ui.components.rememberShowLikedBadge
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.components.WebViewLoginScreen
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.ScreenSlideDurationMs
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.playlist.ui.OptionRow
import com.lin0721.linmusic.feature.playlist.ui.PlaylistSongOptionsSheet
import com.lin0721.linmusic.feature.search.domain.SearchType
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons

private const val ANIM_DURATION = 250
private const val ANIM_EXIT_DURATION = 150

@Composable
fun SearchScreen(
    viewModel: SearchViewModel = koinViewModel(),
    autoFocus: Boolean = false,
    onOpenSidebar: () -> Unit = {},
    onPlaylistClick: (id: Long, isAlbum: Boolean) -> Unit = { _, _ -> },
    onArtistClick: (id: Long) -> Unit = {},
    onRadioClick: (id: Long) -> Unit = {},
    onPlaylistCategoryClick: (category: String) -> Unit = {},
    onOpenRecognition: () -> Unit = {},
    onNavigateToPrivateChat: (Long) -> Unit = {},
    onPlaylistEntityClick: (entityId: String, isAlbum: Boolean) -> Unit = { _, _ -> },
    onArtistEntityClick: (entityId: String) -> Unit = {}
) {
    val motion = LocalUiMotion.current
    val discoveryState by viewModel.discoveryState.collectAsStateWithLifecycle()
    val kugouDiscoveryState by viewModel.kugouDiscoveryState.collectAsStateWithLifecycle()
    val isKugouEnabled by viewModel.isKugouEnabled.collectAsStateWithLifecycle()
    val kugouAccount by viewModel.kugouAccount.collectAsStateWithLifecycle()
    val featuredTrack by viewModel.featuredTrack.collectAsStateWithLifecycle()
    val inputState by viewModel.inputState.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val searchPlatforms by viewModel.searchPlatforms.collectAsStateWithLifecycle()
    val selectedPlatform by viewModel.selectedPlatform.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedType.collectAsStateWithLifecycle()
    val kugouSelectedType by viewModel.kugouSelectedType.collectAsStateWithLifecycle()
    val unifiedTracks by viewModel.unifiedTracks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val currentTrack by viewModel.playerManager.nowPlaying.collectAsStateWithLifecycle()
    val isPlaying by viewModel.playerManager.playWhenReady.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val likedSongIds by viewModel.likedSongIds.collectAsStateWithLifecycle()
    val collectState by viewModel.collectState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    val activeKugou = kugouAccount?.takeIf { isKugouEnabled }
    val hasCloudAccount = userProfile != null || activeKugou != null

    // 每个 Tab 各自持有滚动位置，切换 Tab 时不丢失浏览进度
    val resultListStates = remember { SearchType.entries.associateWith { LazyListState() } }
    val kugouResultListStates = remember { KugouSearchType.entries.associateWith { LazyListState() } }

    var optionsTrack by remember { mutableStateOf<Track?>(null) }
    var externalOptionsTrack by remember { mutableStateOf<ExternalTrack?>(null) }
    var artistPickerEntries by remember { mutableStateOf<List<ArtistPickerEntry>>(emptyList()) }
    var collectSongId by remember { mutableStateOf<Long?>(null) }
    CollectPromptEffect(viewModel.collectPromptEvent) { songId ->
        collectSongId = songId
        viewModel.prepareCollectDialog(songId)
    }
    val showLikedBadge = rememberShowLikedBadge()
    var showLoginSheet by remember { mutableStateOf(false) }
    var showKugouLoginSheet by remember { mutableStateOf(false) }
    var showWebViewLogin by remember { mutableStateOf(false) }
    val userPreferences: UserPreferences = koinInject()
    val currentPlatform by userPreferences.currentPlatform.collectAsStateWithLifecycle(initialValue = MusicPlatform.NETEASE)

    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collect { ToastManager.showToast(it) }
    }

    LaunchedEffect(autoFocus) {
        if (autoFocus) viewModel.activateSearch()
    }

    LaunchedEffect(mode) {
        when (mode) {
            SearchMode.Typing -> focusRequester.requestFocus()
            SearchMode.Results, SearchMode.Discovery -> focusManager.clearFocus()
        }
    }

    // 搜索态是页面内部状态，不在导航栈里；返回手势先回发现页，而不是被外层全局 BackHandler 接住退回首页。
    // 全屏播放器/侧边栏/创建菜单开着时要让位，否则会抢先吞掉本该用来关浮层的返回事件
    BackHandler(enabled = mode != SearchMode.Discovery && !LocalGlobalOverlayOpen.current) {
        viewModel.cancelSearch()
    }

    // 发现页只展示当前登录平台，不再提供平台切换胶囊
    val activeDiscoveryPlatform = if (selectedPlatform == MusicPlatform.KUGOU && isKugouEnabled) {
        MusicPlatform.KUGOU
    } else {
        MusicPlatform.NETEASE
    }
    val discoveryPlatforms = listOf(activeDiscoveryPlatform)
    val activeDiscoveryState = if (activeDiscoveryPlatform == MusicPlatform.KUGOU) {
        kugouDiscoveryState
    } else {
        discoveryState
    }

    // 返回的真实推荐词，仅用于兜底触发搜索；未加载或已关闭推荐词时为 null，不能拿占位文案当关键词去搜
    val remoteDefaultKeyword = (activeDiscoveryState as? DiscoveryUiState.Success)?.defaultKeyword?.takeIf { it.isNotBlank() }
        ?: (discoveryState as? DiscoveryUiState.Success)?.defaultKeyword?.takeIf { it.isNotBlank() }
    val placeholder = remoteDefaultKeyword ?: "搜索你想听的"

    val effectiveBrowsePlatform = if (currentPlatform == MusicPlatform.KUGOU && isKugouEnabled) {
        MusicPlatform.KUGOU
    } else {
        MusicPlatform.NETEASE
    }
    val kugouAvatarUrl = kugouAccount?.avatarUrl?.takeIf { isKugouEnabled && it.isNotBlank() }
    val neteaseAvatarUrl = userProfile?.avatarUrl?.takeIf { it.isNotBlank() }?.let { "$it?param=200y200" }
    val topBarAvatarUrl = when (effectiveBrowsePlatform) {
        MusicPlatform.KUGOU -> kugouAvatarUrl ?: neteaseAvatarUrl
        else -> neteaseAvatarUrl ?: kugouAvatarUrl
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MelodiaColors.PageFill)
            .statusBarsPadding()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        focusManager.clearFocus()
                    }
                }
            }
    ) {
        SearchTopBar(
            mode = mode,
            query = inputState.query,
            placeholder = placeholder,
            avatarUrl = topBarAvatarUrl,
            focusRequester = focusRequester,
            onQueryChange = viewModel::updateQuery,
            onSubmit = {
                // 回车/键盘搜索键只提交输入框里的原文，不能替用户挑联想词；输入框为空时退到占位显示的推荐词
                val keyword = inputState.query.takeIf { it.isNotBlank() } ?: remoteDefaultKeyword
                if (!keyword.isNullOrBlank()) viewModel.searchWithKeyword(keyword)
            },
            onActivate = viewModel::activateSearch,
            onFieldFocused = viewModel::editQuery,
            onCancel = viewModel::cancelSearch,
            onOpenSidebar = onOpenSidebar,
            onOpenRecognition = onOpenRecognition
        )

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    fadeIn(motion.tween(ANIM_DURATION, easing = FastOutSlowInEasing))
                        .togetherWith(fadeOut(motion.tween(ANIM_EXIT_DURATION)))
                },
                label = "search_mode_switch"
            ) { targetMode ->
                when (targetMode) {
                    SearchMode.Discovery -> SearchDiscoveryContent(
                        state = activeDiscoveryState,
                        featuredTrack = if (activeDiscoveryPlatform == MusicPlatform.KUGOU) null else featuredTrack,
                        onHotSearchClick = viewModel::searchWithKeyword,
                        onPlayFeatured = viewModel::playFeaturedTrack,
                        onPlaylistTagClick = onPlaylistCategoryClick,
                        onRetry = viewModel::retryDiscovery,
                        discoveryPlatforms = discoveryPlatforms,
                        selectedDiscoveryPlatform = activeDiscoveryPlatform,
                        onSelectDiscoveryPlatform = viewModel::selectPlatform
                    )
                    SearchMode.Typing -> SearchTypingPanel(
                        query = inputState.query,
                        linkHit = inputState.currentLinkHit,
                        suggestions = inputState.currentSuggestions,
                        history = history,
                        onSubmitKeyword = viewModel::searchWithKeyword,
                        onFillQuery = viewModel::updateQuery,
                        onPlaySongHit = { track ->
                            focusManager.clearFocus()
                            viewModel.playSongHit(track)
                        },
                        onOpenLinkTarget = { target, cachedPreview ->
                            focusManager.clearFocus()
                            when (target) {
                                is com.lin0721.linmusic.core.deeplink.SongLinkTarget.Song,
                                is com.lin0721.linmusic.core.deeplink.SongLinkTarget.ExternalSong ->
                                    viewModel.playLinkTarget(target, cachedPreview)
                                is com.lin0721.linmusic.core.deeplink.SongLinkTarget.Playlist ->
                                    onPlaylistClick(target.id, target.isAlbum)
                                is com.lin0721.linmusic.core.deeplink.SongLinkTarget.Artist ->
                                    onArtistClick(target.id)
                            }
                        },
                        onEnqueueLinkNext = { target, cachedPreview ->
                            focusManager.clearFocus()
                            viewModel.enqueueLinkTargetNext(target, cachedPreview)
                        },
                        onArtistClick = onArtistClick,
                        onAlbumClick = { id -> onPlaylistClick(id, true) },
                        onRemoveHistory = viewModel::removeHistory,
                        onClearHistory = viewModel::clearHistory,
                        suggestionArtistEntityIds = inputState.suggestionArtistEntityIds,
                        suggestionAlbumEntityIds = inputState.suggestionAlbumEntityIds,
                        onArtistEntityClick = onArtistEntityClick,
                        onAlbumEntityClick = { eid -> onPlaylistEntityClick(eid, true) }
                    )
                    SearchMode.Results -> SearchResultsContent(
                        searchPlatforms = searchPlatforms,
                        selectedPlatform = selectedPlatform,
                        selectedType = selectedType,
                        resultsByType = viewModel.resultsByType,
                        externalResults = viewModel.externalResults,
                        listStates = resultListStates,
                        currentTrackId = currentTrack?.mediaId,
                        isPlaying = isPlaying,
                        likedSongIds = likedSongIds,
                        isLoggedIn = hasCloudAccount,
                        onSelectPlatform = viewModel::selectPlatform,
                        onSelectType = viewModel::selectType,
                        onSongClick = viewModel::playSong,
                        onSongArtistClick = { track ->
                            // 跨平台歌手用 entityId，网易歌手直接用自带 id；无可跳转歌手时回退为播放
                            val entityIds = unifiedTracks[track.id]?.artists?.mapNotNull { artist ->
                                artist.id?.let { aid -> aid.toDeterministicLegacyId() to aid.canonical }
                            }?.toMap().orEmpty()
                            val linked = track.ar.filter { it.id > 0L || it.id in entityIds }.distinctBy { it.id }
                            when (linked.size) {
                                0 -> viewModel.playSong(track)
                                1 -> {
                                    val first = linked.first()
                                    val eid = entityIds[first.id]
                                    if (eid != null) onArtistEntityClick(eid) else onArtistClick(first.id)
                                }
                                else -> artistPickerEntries = linked.map { artist ->
                                    ArtistPickerEntry(
                                        id = artist.id,
                                        name = artist.name,
                                        avatarUrl = artist.picUrl.ifBlank { artist.img1v1Url }.takeIf { it.isNotBlank() },
                                        entityId = entityIds[artist.id]
                                    )
                                }
                            }
                        },
                        onAlbumClick = { id -> onPlaylistClick(id, true) },
                        onArtistClick = onArtistClick,
                        onPlaylistClick = { id -> onPlaylistClick(id, false) },
                        onRadioClick = onRadioClick,
                        onProgramClick = viewModel::playProgram,
                        onExternalSongClick = viewModel::playExternalTrack,
                        onOpenExternalOptions = { externalOptionsTrack = it },
                        onLoadMore = viewModel::loadMore,
                        onLoadMoreExternal = viewModel::loadMoreExternal,
                        onRetry = viewModel::retrySearch,
                        onRetryExternal = { platform -> viewModel.searchExternal(inputState.query, platform, false) },
                        onLikeClick = { songId ->
                            collectSongId = songId
                            viewModel.prepareCollectDialog(songId)
                        },
                        onQuickLike = viewModel::quickLike,
                        showLikedBadge = showLikedBadge,
                        onOpenMoreOptions = { track -> optionsTrack = track },
                        isKugouEnabled = isKugouEnabled,
                        kugouSelectedType = kugouSelectedType,
                        kugouResultsByType = viewModel.kugouResultsByType,
                        kugouListStates = kugouResultListStates,
                        onSelectKugouType = viewModel::selectKugouType,
                        onLoadMoreKugou = viewModel::loadMoreKugou,
                        onPlaylistEntityClick = onPlaylistEntityClick,
                        onArtistEntityClick = onArtistEntityClick
                    )
                }
            }
        }

        if (artistPickerEntries.isNotEmpty()) {
            ArtistPickerSheet(
                artists = artistPickerEntries,
                onArtistClick = onArtistClick,
                onDismiss = { artistPickerEntries = emptyList() },
                onArtistEntityClick = onArtistEntityClick
            )
        }

        var shareTarget by remember { mutableStateOf<Triple<Track, Boolean, String?>?>(null) }

        optionsTrack?.let { track ->
            val unified = unifiedTracks[track.id]
            val isKugouTrack = unified?.platform == MusicPlatform.KUGOU
            val artistEntityIds = remember(unified) {
                unified?.artists?.mapNotNull { artist ->
                    artist.id?.let { aid -> aid.toDeterministicLegacyId() to aid.canonical }
                }?.toMap().orEmpty()
            }
            val albumEntityIds = remember(unified) {
                unified?.album?.id?.let { aid ->
                    mapOf(aid.toDeterministicLegacyId() to aid.canonical)
                }.orEmpty()
            }
            PlaylistSongOptionsSheet(
                track = track,
                isLiked = track.id in likedSongIds,
                isLoggedIn = hasCloudAccount,
                onDismiss = { optionsTrack = null },
                onAddToPlayNext = { viewModel.addTrackToPlayNext(it) },
                onToggleLike = { songId, like -> viewModel.toggleLikeSong(songId, like) },
                onCollectClick = { songId ->
                    collectSongId = songId
                    viewModel.prepareCollectDialog(songId)
                },
                onArtistClick = onArtistClick,
                onAlbumClick = { id -> onPlaylistClick(id, true) },
                onRequireLogin = {
                    if (isKugouTrack) showKugouLoginSheet = true else showLoginSheet = true
                },
                showArtistOption = if (unified != null) artistEntityIds.isNotEmpty() else track.ar.any { it.id > 0L },
                showAlbumOption = if (unified != null) albumEntityIds.isNotEmpty() else track.al.id > 0L,
                onShareClick = { clicked ->
                    val isNetease = clicked.id > 0L && (unified == null || unified.platform == MusicPlatform.NETEASE)
                    val link = unified?.let(SongShareLink::from)
                        ?: clicked.id.takeIf { isNetease }?.let(SongShareLink::netease)
                    shareTarget = Triple(clicked, isNetease, link)
                },
                artistEntityIds = artistEntityIds,
                albumEntityIds = albumEntityIds,
                onArtistEntityClick = onArtistEntityClick,
                onAlbumEntityClick = { eid -> onPlaylistEntityClick(eid, true) }
            )
        }

        externalOptionsTrack?.let { external ->
            PlaylistSongOptionsSheet(
                track = external.toPlaylistTrack(),
                isLiked = false,
                isLoggedIn = hasCloudAccount,
                onDismiss = { externalOptionsTrack = null },
                onAddToPlayNext = { viewModel.addExternalToPlayNext(external) },
                onToggleLike = { _, _ -> },
                onCollectClick = { songId ->
                    collectSongId = songId
                    viewModel.prepareCollectDialog(songId)
                },
                onArtistClick = {},
                onAlbumClick = {},
                onRequireLogin = { showLoginSheet = true },
                showLikeOption = false,
                showArtistOption = false,
                showAlbumOption = false,
                onShareClick = { clicked ->
                    shareTarget = Triple(clicked, false, SongShareLink.from(external))
                },
                extraOptions = {
                    OptionRow(
                        icon = MelodiaIcons.Search,
                        text = "在网易云中搜索",
                        onClick = {
                            externalOptionsTrack = null
                            viewModel.searchOnNetease(external)
                        }
                    )
                }
            )
        }

        shareTarget?.let { (track, isNetease, songLink) ->
            com.lin0721.linmusic.feature.player.share.TrackShareCardSheet(
                track = track,
                isNetease = isNetease,
                songLink = songLink,
                onDismiss = { shareTarget = null },
                onNavigateToPrivateChat = onNavigateToPrivateChat
            )
        }

        collectSongId?.let { songId ->
            PlaylistCollectSheet(
                songId = songId,
                collectState = collectState,
                onDismiss = { collectSongId = null },
                onSaveCollection = { id, items -> viewModel.savePlaylistCollection(id, items, silent = true) },
                onSaveNewCollection = { name, id -> viewModel.createPlaylistAndAddSong(name, id) }
            )
        }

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

        if (showKugouLoginSheet) {
            KugouLoginBottomSheet(
                onDismiss = { showKugouLoginSheet = false },
                onLoginSuccess = { account ->
                    showKugouLoginSheet = false
                    ToastManager.showToast("已登录酷狗：${account.nickname.ifBlank { account.effectivePlatformUid }}")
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
