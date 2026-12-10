package com.lin0721.linmusic.feature.profile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.AdaptiveContentWidth
import com.lin0721.linmusic.core.ui.components.ErrorState
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import org.koin.androidx.compose.koinViewModel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ArrowBack
import com.lin0721.linmusic.core.ui.icons.MoreVert

@Composable
fun ProfileScreen(
    uid: Long,
    viewModel: ProfileViewModel = koinViewModel(),
    onBack: () -> Unit,
    onNavigateToFollowList: (uid: Long, mode: FollowListMode) -> Unit,
    onPlaylistClick: (id: Long) -> Unit,
    onMessageClick: (uid: Long) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // uid 变化（比如从一个人的主页跳到另一个人的主页）时重新加载，避免复用上一个人的数据
    LaunchedEffect(uid) {
        viewModel.loadIfNeeded(uid)
    }

    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collect { ToastManager.showToast(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MelodiaColors.PageFill)
    ) {
        when (val state = uiState) {
            ProfileUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    TopNavigationBar(
                        isSelf = true,
                        onBack = onBack,
                        onMoreClick = {}
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            is ProfileUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    TopNavigationBar(
                        isSelf = true,
                        onBack = onBack,
                        onMoreClick = {}
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        ErrorState(
                            message = state.message,
                            onRetry = { viewModel.retry() }
                        )
                    }
                }
            }

            is ProfileUiState.Success -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    TopNavigationBar(
                        isSelf = state.isSelf,
                        onBack = onBack,
                        onMoreClick = {}
                    )

                    // 头部资料区跟 Tab 内容放进同一个 LazyColumn，一起滚动
                    val listState = rememberLazyListState()
                    // 切 Tab 时滚回顶部
                    LaunchedEffect(state.selectedTab) {
                        listState.scrollToItem(0)
                    }
                    val shouldLoadMore by remember(state.selectedTab) {
                        derivedStateOf {
                            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                            val totalItems = listState.layoutInfo.totalItemsCount
                            totalItems > 0 && lastVisible >= totalItems - 3
                        }
                    }
                    LaunchedEffect(shouldLoadMore, state.selectedTab) {
                        if (!shouldLoadMore) return@LaunchedEffect
                        when (state.selectedTab) {
                            0 -> if (state.playlistsHasMore && !state.playlistsLoadingMore) viewModel.loadMorePlaylists()
                        }
                    }

                    AdaptiveContentWidth(modifier = Modifier.weight(1f)) {
                        val p = S.social.profile
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = LocalBottomOverlayInset.current + 16.dp)
                        ) {
                            item(key = "header_info") {
                                ProfileHeaderInfo(
                                    userInfo = state.userInfo,
                                    isSelf = state.isSelf,
                                    onFollowClick = { viewModel.toggleFollow() },
                                    onMessageClick = { onMessageClick(uid) },
                                    onFollowsClick = { onNavigateToFollowList(uid, FollowListMode.FOLLOWS) },
                                    onFollowedsClick = { onNavigateToFollowList(uid, FollowListMode.FOLLOWEDS) }
                                )
                            }
                            item(key = "tab_bar") {
                                ProfileTabBar(
                                    selectedTab = state.selectedTab,
                                    onTabSelected = { viewModel.selectTab(it) }
                                )
                            }
                            when (state.selectedTab) {
                                0 -> profilePlaylistItems(
                                    playlists = state.playlists,
                                    isLoading = state.playlistsLoadingMore,
                                    strings = p,
                                    onPlaylistClick = onPlaylistClick
                                )
                                1 -> profileRecordItems(
                                    items = state.rankItems,
                                    isLoading = state.rankLoading,
                                    subTab = state.rankSubTab,
                                    onSubTabSelected = { viewModel.selectRankSubTab(it) },
                                    showPlayCount = state.isSelf,
                                    strings = p
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TopNavigationBar(
    isSelf: Boolean,
    onBack: () -> Unit,
    onMoreClick: () -> Unit
) {
    val p = S.social.profile
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.xs, vertical = MelodiaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MelodiaIconButton(onClick = onBack) {
            Icon(
                imageVector = MelodiaIcons.ArrowBack,
                contentDescription = p.backDesc,
                tint = MelodiaColors.TextPrimary
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        if (!isSelf) {
            MelodiaIconButton(onClick = onMoreClick) {
                Icon(
                    imageVector = MelodiaIcons.MoreVert,
                    contentDescription = p.moreDesc,
                    tint = MelodiaColors.TextPrimary
                )
            }
        }
    }
}
