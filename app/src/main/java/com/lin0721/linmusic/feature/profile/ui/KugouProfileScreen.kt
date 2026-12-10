package com.lin0721.linmusic.feature.profile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.AdaptiveContentWidth
import com.lin0721.linmusic.core.ui.components.EmptyState
import com.lin0721.linmusic.core.ui.components.ErrorState
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun KugouProfileScreen(
    viewModel: KugouProfileViewModel = koinViewModel(),
    onBack: () -> Unit,
    onPlaylistEntityClick: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val p = S.social.profile

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MelodiaColors.PageFill)
    ) {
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

            when (val state = uiState) {
                KugouProfileUiState.Loading -> {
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

                KugouProfileUiState.NoAccount -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            icon = MelodiaIcons.Person,
                            title = p.kugouNoAccountTitle
                        )
                    }
                }

                is KugouProfileUiState.Error -> {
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

                is KugouProfileUiState.Success -> {
                    AdaptiveContentWidth(modifier = Modifier.weight(1f)) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = LocalBottomOverlayInset.current + 16.dp)
                        ) {
                            item(key = "header_info") {
                                ProfileUserIdentityRow(
                                    avatarUrl = state.userInfo.avatarUrl,
                                    nickname = state.userInfo.nickname,
                                    signature = state.userInfo.signature,
                                    badgeText = state.userInfo.vipLabel.takeIf { it.isNotBlank() },
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = MelodiaSpacing.md)
                                )
                            }

                            if (state.playlists.isEmpty()) {
                                item(key = "playlist_empty") {
                                    EmptyState(
                                        icon = MelodiaIcons.Library,
                                        title = p.emptyPlaylistsTitle
                                    )
                                }
                            } else {
                                items(state.playlists, key = { it.id.canonical }) { playlist ->
                                    val subtitle = if (playlist.trackCount > 0) {
                                        p.playlistTrackCount(playlist.trackCount)
                                    } else {
                                        playlist.creator?.nickname.orEmpty()
                                    }
                                    ProfilePlaylistRow(
                                        name = playlist.name,
                                        coverImgUrl = playlist.coverUrl,
                                        subtitle = subtitle,
                                        onClick = { onPlaylistEntityClick(playlist.id.canonical) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
