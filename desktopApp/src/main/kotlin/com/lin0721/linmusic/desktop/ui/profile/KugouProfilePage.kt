package com.lin0721.linmusic.desktop.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.feature.profile.ui.KugouProfileUiState
import com.lin0721.linmusic.feature.profile.ui.KugouProfileViewModel

@Composable
fun KugouProfilePage(
    viewModel: KugouProfileViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    when (val state = uiState) {
        KugouProfileUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = DesktopColors.Accent)
        }
        KugouProfileUiState.NoAccount -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(S.social.profile.kugouNoAccountTitle, color = DesktopColors.TextGray, fontSize = 14.sp)
        }
        is KugouProfileUiState.Error -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(state.message, color = DesktopColors.TextGray, fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))
                DialogButton(S.common.retry, onClick = viewModel::retry, primary = true)
            }
        }
        is KugouProfileUiState.Success -> KugouProfileContent(state, modifier)
    }
}

@Composable
private fun KugouProfileContent(
    state: KugouProfileUiState.Success,
    modifier: Modifier = Modifier
) {
    val navigator = LocalDesktopNavigator.current
    val info = state.userInfo
    val listState = rememberLazyListState()
    val profileStrings = S.social.profile
    val heroColor by rememberHeroColor(info.accountId.canonical, info.avatarUrl)

    BoxWithConstraints(modifier.fillMaxSize()) {
        val columns = playlistColumns(maxWidth)
        HoverScrollbarBox(listState) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item(key = "header") {
                    Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(heroColor, DesktopColors.PageFill)))) {
                        ProfileHero(
                            avatarUrl = info.avatarUrl,
                            nickname = info.nickname,
                            signature = info.signature,
                            overline = {
                                if (info.vipLabel.isNotBlank()) VipBadge(info.vipLabel)
                            }
                        ) {
                            StatText(state.playlists.size.toLong(), S.common.linkTypePlaylist, null)
                        }
                        Box(Modifier.height(20.dp))
                    }
                }

                if (state.playlists.isEmpty()) {
                    item(key = "playlists_empty") {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(profileStrings.emptyPlaylistsTitle, color = DesktopColors.TextGray, fontSize = 14.sp)
                        }
                    }
                } else {
                    val rows = state.playlists.chunked(columns)
                    items(rows.size, key = { "kugou_playlist_row_$it" }) { rowIndex ->
                        PlaylistCardRow {
                            rows[rowIndex].forEach { playlist ->
                                val subtitle = if (playlist.trackCount > 0) {
                                    profileStrings.playlistTrackCount(playlist.trackCount)
                                } else {
                                    playlist.creator?.nickname.orEmpty()
                                }
                                PlaylistCard(
                                    name = playlist.name,
                                    coverUrl = playlist.coverUrl,
                                    subtitle = subtitle,
                                    onClick = { navigator.openPlaylistEntity(playlist.id.canonical, playlist.name, false) }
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
private fun VipBadge(label: String) {
    Box(
        modifier = Modifier
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(DesktopColors.Vip.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(label, color = DesktopColors.Vip, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
