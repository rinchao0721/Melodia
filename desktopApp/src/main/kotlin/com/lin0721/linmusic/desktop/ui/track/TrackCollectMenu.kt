package com.lin0721.linmusic.desktop.ui.track

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.userplaylist.UserPlaylist
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.LocalSubMenuMaxHeight
import com.lin0721.linmusic.desktop.ui.components.MenuDivider
import com.lin0721.linmusic.desktop.ui.components.SimpleMenuItem
import com.lin0721.linmusic.desktop.ui.library.LibrarySearchInput
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.feature.playlist.ui.PlaylistImportState
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Check

private val ListMaxHeight = 272.dp
private val ListMinHeight = 102.dp
// 列表以外的固定高度
private val ChromeHeight = 104.dp
private val SearchHeight = 36.dp

// “收藏到歌单”二级菜单内容：查找框、新建歌单、歌单列表（已包含的打勾，点选即加入或移出）
@Composable
internal fun CollectSubmenuContent(track: Track, actions: TrackActions, onDismissMenu: () -> Unit) {
    var query by remember { mutableStateOf("") }
    // 点选后的勾选态先在本地翻转，服务端结果以失败提示为准
    val overrides = remember { mutableStateMapOf<Long, Boolean>() }
    val state = actions.collectState
    val items = if (state.songId == track.id) state.collectItems else emptyList()
    val visible = items.filter { query.isBlank() || it.playlistName.contains(query.trim(), ignoreCase = true) }

    Column(Modifier.padding(vertical = 2.dp)) {
        SubmenuSearchBox(query) { query = it }
        SimpleMenuItem(S.playlist.newPlaylistAction, icon = MelodiaIcons.Plus, onClick = {
            onDismissMenu()
            actions.onCreateCollect(track)
        })
        MenuDivider()
        when {
            state.isLoading && items.isEmpty() -> Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(18.dp), color = DesktopColors.TextGray, strokeWidth = 2.dp)
            }
            visible.isEmpty() -> Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                Text(if (items.isEmpty()) S.desktop.noSelfCreatedPlaylistsHint else S.desktop.noMatchingPlaylistsHint, color = DesktopColors.TextGray, fontSize = 12.sp)
            }
            else -> SubmenuList {
                visible.forEach { item ->
                    val contains = overrides[item.playlistId] ?: item.isContains
                    val isKugou = item.platform == MusicPlatform.KUGOU
                    SimpleMenuItem(
                        text = item.playlistName,
                        onClick = {
                            overrides[item.playlistId] = !contains
                            actions.onToggleCollect(track, item.copy(isInitiallyContains = contains, isContains = !contains))
                        },
                        trailing = if (isKugou || contains) {
                            {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isKugou) PlatformBadge(MusicPlatform.KUGOU)
                                    if (contains) {
                                        Icon(MelodiaIcons.Check, S.desktop.alreadyInPlaylistDesc, tint = DesktopColors.Accent, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }
}

// “添加到歌单”二级菜单内容：查找框、新建歌单、自建歌单列表，点选即整张导入
@Composable
internal fun ImportSubmenuContent(
    state: PlaylistImportState,
    onImportTo: (UserPlaylist) -> Unit,
    onCreate: () -> Unit,
    onImportUnifiedTo: ((UnifiedUserPlaylist) -> Unit)? = null
) {
    var query by remember { mutableStateOf("") }
    val useUnified = state.unifiedItems.isNotEmpty() && onImportUnifiedTo != null
    val trimmed = query.trim()
    val visibleUnified = if (useUnified) {
        state.unifiedItems.filter { trimmed.isBlank() || it.name.contains(trimmed, ignoreCase = true) }
    } else {
        emptyList()
    }
    val visible = if (useUnified) emptyList() else state.items.filter { trimmed.isBlank() || it.name.contains(trimmed, ignoreCase = true) }
    val totalEmpty = if (useUnified) state.unifiedItems.isEmpty() else state.items.isEmpty()
    val visibleEmpty = if (useUnified) visibleUnified.isEmpty() else visible.isEmpty()
    Column(Modifier.padding(vertical = 2.dp)) {
        SubmenuSearchBox(query) { query = it }
        SimpleMenuItem(S.playlist.newPlaylistAction, icon = MelodiaIcons.Plus, onClick = onCreate)
        MenuDivider()
        when {
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(18.dp), color = DesktopColors.TextGray, strokeWidth = 2.dp)
            }
            visibleEmpty -> Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                Text(if (totalEmpty) S.desktop.noSelfCreatedPlaylistsHint else S.desktop.noMatchingPlaylistsHint, color = DesktopColors.TextGray, fontSize = 12.sp)
            }
            useUnified -> SubmenuList {
                visibleUnified.forEach { playlist ->
                    SimpleMenuItem(
                        text = playlist.name,
                        onClick = { onImportUnifiedTo(playlist) },
                        trailing = if (playlist.id.platform == MusicPlatform.KUGOU) {
                            { PlatformBadge(MusicPlatform.KUGOU) }
                        } else {
                            null
                        }
                    )
                }
            }
            else -> SubmenuList {
                visible.forEach { playlist -> SimpleMenuItem(playlist.name, onClick = { onImportTo(playlist) }) }
            }
        }
    }
}

@Composable
private fun SubmenuSearchBox(query: String, onQueryChange: (String) -> Unit) {
    Box(
        Modifier.fillMaxWidth().padding(bottom = 4.dp).height(SearchHeight).clip(RoundedCornerShape(6.dp))
            .background(DesktopColors.SurfaceLight.copy(alpha = 0.6f))
    ) {
        LibrarySearchInput(
            query = query,
            startPadding = 10.dp,
            showClear = query.isNotEmpty(),
            onQueryChange = onQueryChange,
            onClear = { onQueryChange("") },
            placeholder = S.coreUi.findPlaylistPlaceholder
        )
    }
}

@Composable
private fun SubmenuList(content: @Composable () -> Unit) {
    val scrollState = rememberScrollState()
    val maxHeight = (LocalSubMenuMaxHeight.current - ChromeHeight).coerceIn(ListMinHeight, ListMaxHeight)
    HoverScrollbarBox(scrollState, Modifier.heightIn(max = maxHeight)) {
        Column(Modifier.verticalScroll(scrollState)) { content() }
    }
}
