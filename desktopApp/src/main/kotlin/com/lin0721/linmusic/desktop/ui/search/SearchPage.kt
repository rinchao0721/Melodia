package com.lin0721.linmusic.desktop.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.lin0721.linmusic.core.localmusic.data.LocalSearch
import com.lin0721.linmusic.core.localmusic.domain.LocalAlbum
import com.lin0721.linmusic.core.localmusic.domain.LocalArtist
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.desktop.ui.local.LocalLibraryDesktopViewModel
import com.lin0721.linmusic.desktop.ui.local.LocalLibraryNav
import com.lin0721.linmusic.desktop.ui.navigation.DesktopRoute
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import org.koin.java.KoinJavaComponent.getKoin
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.format.formatDuration
import com.lin0721.linmusic.core.platform.ArtistId
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.toDeterministicLegacyId
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.playlistexternal.toPlaylistTrack
import com.lin0721.linmusic.core.source.ExternalTrack
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.podcast.PodcastProgramRow
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.desktop.ui.track.TrackActions
import com.lin0721.linmusic.desktop.ui.track.TrackLikeButton
import com.lin0721.linmusic.desktop.ui.track.TrackRow
import com.lin0721.linmusic.desktop.ui.track.rememberTrackActions
import com.lin0721.linmusic.feature.search.domain.SearchResultItem
import com.lin0721.linmusic.feature.search.domain.SearchType
import com.lin0721.linmusic.feature.search.ui.ExternalSearchUiState
import com.lin0721.linmusic.feature.search.ui.KugouSearchType
import com.lin0721.linmusic.feature.search.ui.SearchMode
import com.lin0721.linmusic.feature.search.ui.SearchResultsUiState
import com.lin0721.linmusic.feature.search.ui.SearchViewModel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Play

private const val RESULT_LOAD_MORE_THRESHOLD = 5

// 网易云搜索分类顺序：将“歌词”紧跟在“单曲”之后
internal val NeteaseSearchTypes = listOf(
    SearchType.SONG,
    SearchType.LYRIC,
    SearchType.ALBUM,
    SearchType.ARTIST,
    SearchType.PLAYLIST,
    SearchType.RADIO,
    SearchType.PROGRAM
)

// 最近搜索与联想在标题栏的下拉浮层里，这里只承载搜索结果
@Composable
fun SearchPage(
    viewModel: SearchViewModel,
    controller: PlaybackController,
    onOpenPlaylist: (id: Long, title: String, isAlbum: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val userPrefs = remember { getKoin().get<UserPreferences>() }
    val currentPlatform by userPrefs.currentPlatform.collectAsState(initial = MusicPlatform.NETEASE)
    if (currentPlatform == MusicPlatform.LOCAL) {
        val localVm = remember { getKoin().get<LocalLibraryDesktopViewModel>() }
        val navigator = LocalDesktopNavigator.current
        val input by viewModel.inputState.collectAsState()
        LocalSearchResultsContent(
            query = input.query,
            viewModel = localVm,
            onOpenAlbum = { album ->
                localVm.selectNav(LocalLibraryNav.ALBUMS)
                localVm.selectAlbum(album)
                navigator.goBack()
            },
            onOpenArtist = { artist ->
                localVm.selectNav(LocalLibraryNav.ARTISTS)
                localVm.selectArtist(artist)
                navigator.goBack()
            },
            modifier = modifier
        )
        return
    }
    val mode by viewModel.mode.collectAsState()
    Box(modifier.fillMaxSize()) {
        if (mode == SearchMode.Results) {
            ResultsContent(viewModel, controller, onOpenPlaylist)
        } else {
            Centered { Text("在上方搜索框输入关键词后按回车搜索", color = DesktopColors.TextGray) }
        }
    }
}

@Composable
private fun LocalSearchResultsContent(
    query: String,
    viewModel: LocalLibraryDesktopViewModel,
    onOpenAlbum: (LocalAlbum) -> Unit,
    onOpenArtist: (LocalArtist) -> Unit,
    modifier: Modifier = Modifier
) {
    val index by viewModel.index.collectAsState()
    val result = remember(query, index) { LocalSearch.search(query, index) }
    if (query.isBlank()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("在上方搜索框输入关键词搜索本地歌曲、专辑、歌手", color = DesktopColors.TextGray)
        }
        return
    }
    if (result.isEmpty) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("未找到匹配的本地内容", color = DesktopColors.TextGray)
        }
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (result.songs.isNotEmpty()) {
            item {
                Text("歌曲 (${result.songs.size})", color = DesktopColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            items(result.songs.size, key = { result.songs[it].location }) { idx ->
                val track = result.songs[idx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { viewModel.playTracks(result.songs, idx) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(track.title, color = DesktopColors.TextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(track.artist, track.album?.takeIf { it.isNotBlank() }).joinToString(" · "), color = DesktopColors.TextGray, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (result.albums.isNotEmpty()) {
            item {
                Text("专辑 (${result.albums.size})", color = DesktopColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            }
            items(result.albums.size, key = { "${result.albums[it].name}|${result.albums[it].artist}" }) { idx ->
                val album = result.albums[idx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenAlbum(album) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${album.name} · ${album.artist} (${album.tracks.size} 首)", color = DesktopColors.TextPrimary, fontSize = 13.sp)
                }
            }
        }
        if (result.artists.isNotEmpty()) {
            item {
                Text("歌手 (${result.artists.size})", color = DesktopColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            }
            items(result.artists.size, key = { result.artists[it].name }) { idx ->
                val artist = result.artists[idx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenArtist(artist) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${artist.name} (${artist.tracks.size} 首)", color = DesktopColors.TextPrimary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun ResultsContent(
    viewModel: SearchViewModel,
    controller: PlaybackController,
    onOpenPlaylist: (Long, String, Boolean) -> Unit
) {
    val selectedPlatform by viewModel.selectedPlatform.collectAsState()
    val searchPlatforms by viewModel.searchPlatforms.collectAsState()
    val isKugouEnabled by viewModel.isKugouEnabled.collectAsState()
    val selectedType by viewModel.selectedType.collectAsState()
    val results by viewModel.resultsByType.getValue(selectedType).collectAsState()
    val kugouSelectedType by viewModel.kugouSelectedType.collectAsState()
    val kugouResults by viewModel.kugouResultsByType.getValue(kugouSelectedType).collectAsState()
    val unifiedTracks by viewModel.unifiedTracks.collectAsState()
    val nowPlaying by controller.nowPlaying.collectAsState()
    val navigator = LocalDesktopNavigator.current
    val likedSongIds by viewModel.likedSongIds.collectAsState()
    val collectState by viewModel.collectState.collectAsState()
    val actions = rememberTrackActions(
        likedSongIds = likedSongIds,
        collectState = collectState,
        onQuickLike = viewModel::quickLike,
        onToggleLike = viewModel::toggleLikeSong,
        onPlayNext = viewModel::addTrackToPlayNext,
        onPrepareCollect = viewModel::prepareCollectDialog,
        onSaveCollect = viewModel::savePlaylistCollection,
        onCreateAndAdd = viewModel::createPlaylistAndAddSong,
        onDownloadAt = { track, level ->
            val unified = unifiedTracks[track.id]
            if (unified != null) navigator.downloadUnifiedTrackAt(unified, level)
            else navigator.downloadTrackAt(track, level)
        }
    )

    Column(Modifier.fillMaxSize()) {
        if (searchPlatforms.size > 1) {
            PlatformTabs(
                platforms = searchPlatforms,
                selected = selectedPlatform,
                externalResults = viewModel.externalResults,
                onSelect = viewModel::selectPlatform,
                modifier = Modifier.padding(bottom = 4.dp),
                kugouResults = viewModel.kugouResultsByType.getValue(kugouSelectedType).takeIf { isKugouEnabled }
            )
        }

        when {
            selectedPlatform == MusicPlatform.NETEASE -> {
                Row(Modifier.padding(horizontal = 24.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeteaseSearchTypes.forEach { type ->
                        SearchTypeFilterChip(
                            selected = selectedType == type,
                            label = type.label,
                            onClick = { viewModel.selectType(type) }
                        )
                    }
                }
                UnifiedResultsList(
                    state = results,
                    currentSongId = nowPlaying?.songId,
                    viewModel = viewModel,
                    actions = actions,
                    unifiedTracks = unifiedTracks,
                    onLoadMore = viewModel::loadMore,
                    onRetry = viewModel::retrySearch,
                    onOpenPlaylist = onOpenPlaylist
                )
            }
            selectedPlatform == MusicPlatform.KUGOU && isKugouEnabled -> {
                Row(Modifier.padding(horizontal = 24.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KugouSearchType.entries.forEach { type ->
                        SearchTypeFilterChip(
                            selected = kugouSelectedType == type,
                            label = type.label,
                            onClick = { viewModel.selectKugouType(type) }
                        )
                    }
                }
                UnifiedResultsList(
                    state = kugouResults,
                    currentSongId = nowPlaying?.songId,
                    viewModel = viewModel,
                    actions = actions,
                    unifiedTracks = unifiedTracks,
                    onLoadMore = viewModel::loadMoreKugou,
                    onRetry = viewModel::retrySearch,
                    onOpenPlaylist = onOpenPlaylist
                )
            }
            else -> {
                ExternalResultsContent(viewModel, selectedPlatform, nowPlaying?.songId, actions)
            }
        }
    }
}

@Composable
private fun SearchTypeFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(16.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = DesktopColors.Surface,
            labelColor = DesktopColors.TextPrimary,
            selectedContainerColor = DesktopColors.TextPrimary,
            selectedLabelColor = DesktopColors.Pane
        ),
        border = null
    )
}

@Composable
private fun UnifiedResultsList(
    state: SearchResultsUiState,
    currentSongId: Long?,
    viewModel: SearchViewModel,
    actions: TrackActions,
    unifiedTracks: Map<Long, UnifiedTrack>,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenPlaylist: (Long, String, Boolean) -> Unit
) {
    when (state) {
        SearchResultsUiState.Idle, SearchResultsUiState.Loading ->
            Centered { CircularProgressIndicator(color = DesktopColors.Accent) }
        SearchResultsUiState.Empty -> Centered { Text("没有找到相关结果", color = DesktopColors.TextGray) }
        is SearchResultsUiState.Error -> Centered {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(state.message, color = DesktopColors.TextGray)
                TextButton(onClick = onRetry) { Text("重试", color = DesktopColors.TextPrimary) }
            }
        }
        is SearchResultsUiState.Success -> {
            val listState = rememberLazyListState()
            val shouldLoadMore by remember(state) {
                derivedStateOf {
                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    state.hasMore && !state.isLoadingMore &&
                        lastVisible >= listState.layoutInfo.totalItemsCount - RESULT_LOAD_MORE_THRESHOLD
                }
            }
            LaunchedEffect(shouldLoadMore) {
                if (shouldLoadMore) onLoadMore()
            }
            HoverScrollbarBox(listState) {
                LazyColumn(state = listState, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    itemsIndexed(state.items, key = { _, item -> item.stableKey }) { index, item ->
                        ResultEntry(
                            index = index,
                            item = item,
                            currentSongId = currentSongId,
                            viewModel = viewModel,
                            actions = actions,
                            entityIds = state.entityIds,
                            unifiedTracks = unifiedTracks,
                            trackIdByLegacyId = state.trackIdByLegacyId,
                            onOpenPlaylist = onOpenPlaylist
                        )
                    }
                    if (state.isLoadingMore) {
                        item { Centered { CircularProgressIndicator(color = DesktopColors.Accent) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalResultsContent(
    viewModel: SearchViewModel,
    platform: MusicPlatform,
    currentSongId: Long?,
    actions: TrackActions
) {
    val resultsState = viewModel.externalResults[platform]?.collectAsState()?.value ?: ExternalSearchUiState.Idle
    val resolvingKey by viewModel.resolvingTrackKey.collectAsState()
    when (resultsState) {
        ExternalSearchUiState.Idle, ExternalSearchUiState.Loading ->
            Centered { CircularProgressIndicator(color = DesktopColors.Accent) }
        ExternalSearchUiState.Empty -> Centered { Text("在 ${platform.displayName} 没有找到相关结果", color = DesktopColors.TextGray) }
        is ExternalSearchUiState.Error -> Centered {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(resultsState.message, color = DesktopColors.TextGray)
                TextButton(onClick = { viewModel.searchExternal(viewModel.committedQuery.value, platform, false) }) {
                    Text("重试", color = DesktopColors.TextPrimary)
                }
            }
        }
        is ExternalSearchUiState.Success -> {
            val listState = rememberLazyListState()
            val shouldLoadMore by remember(resultsState) {
                derivedStateOf {
                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    resultsState.hasMore && !resultsState.isLoadingMore &&
                        lastVisible >= listState.layoutInfo.totalItemsCount - RESULT_LOAD_MORE_THRESHOLD
                }
            }
            LaunchedEffect(shouldLoadMore) {
                if (shouldLoadMore) viewModel.loadMoreExternal(platform)
            }
            HoverScrollbarBox(listState) {
                LazyColumn(state = listState, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    itemsIndexed(resultsState.tracks, key = { _, track -> track.resolveKey }) { index, track ->
                        ExternalResultEntry(
                            index = index,
                            track = track,
                            isCurrent = currentSongId == track.queueSongId,
                            resolving = resolvingKey == track.resolveKey,
                            viewModel = viewModel,
                            actions = actions
                        )
                    }
                    if (resultsState.isLoadingMore) {
                        item { Centered { CircularProgressIndicator(color = DesktopColors.Accent) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalResultEntry(
    index: Int,
    track: ExternalTrack,
    isCurrent: Boolean,
    resolving: Boolean,
    viewModel: SearchViewModel,
    actions: TrackActions
) {
    val onPlay = { viewModel.playExternalTrack(track) }
    val asTrack = remember(track) { track.toPlaylistTrack() }
    SearchResultRow(
        coverUrl = track.coverUrl,
        title = track.name,
        subtitle = if (track.albumName.isNotBlank()) "${track.artists} · ${track.albumName}" else track.artists,
        highlighted = isCurrent || resolving,
        leading = { hovered ->
            when {
                resolving -> CircularProgressIndicator(
                    color = DesktopColors.AccentText,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                hovered -> Icon(
                    MelodiaIcons.Play,
                    "播放${track.name}",
                    tint = DesktopColors.TextPrimary,
                    modifier = Modifier.size(22.dp).clickable(onClick = onPlay)
                )
                else -> Text(
                    "${index + 1}",
                    color = if (isCurrent) DesktopColors.AccentText else DesktopColors.TextGray,
                    fontSize = 14.sp,
                    textAlign = TextAlign.End
                )
            }
        },
        trailingAction = { hovered -> TrackLikeButton(asTrack, actions, hovered) },
        trailingText = if (track.durationMs > 0) formatDuration(track.durationMs) else null,
        onDoubleClick = onPlay,
        menu = { dismiss -> ExternalTrackMenuItems(track, viewModel, actions, onPlay, dismiss) }
    )
}

@Composable
private fun ResultEntry(
    index: Int,
    item: SearchResultItem,
    currentSongId: Long?,
    viewModel: SearchViewModel,
    actions: TrackActions,
    entityIds: Map<String, String> = emptyMap(),
    unifiedTracks: Map<Long, UnifiedTrack> = emptyMap(),
    trackIdByLegacyId: Map<Long, TrackId> = emptyMap(),
    onOpenPlaylist: (Long, String, Boolean) -> Unit
) {
    val navigator = LocalDesktopNavigator.current
    when (item) {
        is SearchResultItem.SongItem -> {
            val unified = unifiedTracks[item.track.id]
            val trackId = trackIdByLegacyId[item.track.id] ?: unified?.id
            val isKugou = (trackId?.platform ?: unified?.platform) == MusicPlatform.KUGOU
            val artistEntityIds = remember(unified, item.track) {
                // 无统一曲目时回退网易自带歌手 id，与统一曲目走同一条实体跳转
                unified?.artists?.mapNotNull { artist ->
                    artist.id?.let { aid -> aid.toDeterministicLegacyId() to aid.canonical }
                }?.toMap()
                    ?: item.track.ar.filter { it.id > 0L }
                        .associate { it.id to ArtistId.of(MusicPlatform.NETEASE, it.id.toString()).canonical }
            }
            val albumEntityIds = remember(unified) {
                unified?.album?.id?.let { aid ->
                    mapOf(aid.toDeterministicLegacyId() to aid.canonical)
                }.orEmpty()
            }
            TrackRow(
                index = index,
                track = item.track,
                sourcePlatform = unified?.platform?.takeIf { it == MusicPlatform.KUGOU },
                qualitySongId = item.track.id.takeIf { !isKugou && it > 0L },
                isCurrent = currentSongId == item.track.id,
                onPlay = { viewModel.playSong(item.track) },
                actions = actions,
                artistEntityIds = artistEntityIds,
                albumEntityIds = albumEntityIds,
                trackId = trackId,
                unifiedTrack = unified
            )
        }
        is SearchResultItem.PlaylistItem -> {
            val eid = entityIds[item.stableKey]
            SearchResultRow(
                coverUrl = item.playlist.coverImgUrl,
                coverSize = 56.dp,
                title = item.playlist.name,
                subtitle = "${item.playlist.trackCount} 首 · ${item.playlist.creator?.nickname.orEmpty()}",
                onClick = {
                    if (eid != null) navigator.openPlaylistEntity(eid, item.playlist.name, false)
                    else onOpenPlaylist(item.playlist.id, item.playlist.name, false)
                },
                menu = { dismiss ->
                    CollectionMenuItems(
                        id = item.playlist.id,
                        isAlbum = false,
                        albumArtists = emptyList(),
                        viewModel = viewModel,
                        dismiss = dismiss,
                        entityId = eid,
                        entityIds = entityIds
                    )
                }
            )
        }
        is SearchResultItem.AlbumItem -> {
            val eid = entityIds[item.stableKey]
            SearchResultRow(
                coverUrl = item.album.picUrl,
                coverSize = 56.dp,
                title = item.album.name,
                subtitle = listOf("专辑", item.album.artists.joinToString(" / ") { it.name }).filter { it.isNotBlank() }
                    .joinToString(" · "),
                onClick = {
                    if (eid != null) navigator.openPlaylistEntity(eid, item.album.name, true)
                    else onOpenPlaylist(item.album.id, item.album.name, true)
                },
                menu = { dismiss ->
                    CollectionMenuItems(
                        id = item.album.id,
                        isAlbum = true,
                        albumArtists = item.album.artists,
                        viewModel = viewModel,
                        dismiss = dismiss,
                        entityId = eid,
                        entityIds = entityIds
                    )
                }
            )
        }
        is SearchResultItem.ArtistItem -> {
            val eid = entityIds[item.stableKey]
            SearchResultRow(
                coverUrl = item.artist.picUrl,
                coverSize = 56.dp,
                circleCover = true,
                title = item.artist.name,
                subtitle = "歌手",
                onClick = {
                    if (eid != null) navigator.openArtistEntity(eid, item.artist.name)
                    else navigator.openArtist(item.artist.id, item.artist.name)
                },
                menu = { dismiss -> ArtistMenuItems(item.artist, viewModel, dismiss, entityId = eid) }
            )
        }
        is SearchResultItem.RadioItem -> SearchResultRow(
            coverUrl = item.radio.picUrl,
            coverSize = 56.dp,
            title = item.radio.name,
            subtitle = listOfNotNull(
                item.radio.djName.takeIf { it.isNotBlank() },
                item.radio.programCount.takeIf { it > 0 }?.let { "$it 期" }
            ).joinToString(" · ").ifBlank { "电台" },
            onClick = { navigator.openRadio(item.radio.id) },
            menu = { dismiss -> RadioMenuItems(item.radio.id, viewModel, dismiss) }
        )
        is SearchResultItem.ProgramItem -> {
            val onPlay = { viewModel.playProgram(item.program) }
            RowContextMenu(menu = { dismiss -> ProgramMenuItems(item.program, viewModel, onPlay, dismiss) }) {
                PodcastProgramRow(program = item.program, progress = null, onPlay = onPlay, index = null)
            }
        }
        is SearchResultItem.LyricItem -> {
            val unified = unifiedTracks[item.track.id]
            val trackId = trackIdByLegacyId[item.track.id] ?: unified?.id
            val isKugou = (trackId?.platform ?: unified?.platform) == MusicPlatform.KUGOU
            val artistEntityIds = remember(unified, item.track) {
                unified?.artists?.mapNotNull { artist ->
                    artist.id?.let { aid -> aid.toDeterministicLegacyId() to aid.canonical }
                }?.toMap()
                    ?: item.track.ar.filter { it.id > 0L }
                        .associate { it.id to ArtistId.of(MusicPlatform.NETEASE, it.id.toString()).canonical }
            }
            val albumEntityIds = remember(unified) {
                unified?.album?.id?.let { aid ->
                    mapOf(aid.toDeterministicLegacyId() to aid.canonical)
                }.orEmpty()
            }
            val matchedLines = remember(item.matchedLyric) { item.matchedLines.take(2) }
            TrackRow(
                index = index,
                track = item.track,
                sourcePlatform = unified?.platform?.takeIf { it == MusicPlatform.KUGOU },
                qualitySongId = item.track.id.takeIf { !isKugou && it > 0L },
                isCurrent = currentSongId == item.track.id,
                onPlay = { viewModel.playSong(item.track) },
                actions = actions,
                artistEntityIds = artistEntityIds,
                albumEntityIds = albumEntityIds,
                trackId = trackId,
                unifiedTrack = unified,
                extraSubtitle = if (matchedLines.isEmpty()) null else {
                    {
                        LyricMatchLines(
                            lines = matchedLines,
                            highlightText = item.highlightText
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun LyricMatchLines(
    lines: List<String>,
    highlightText: String
) {
    val accent = DesktopColors.AccentText
    Column(
        modifier = Modifier.padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        lines.forEach { line ->
            val annotated = remember(line, highlightText, accent) {
                buildLyricHighlightText(line, highlightText, accent)
            }
            Text(
                text = annotated,
                color = DesktopColors.TextGray,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal fun buildLyricHighlightText(
    line: String,
    highlightText: String,
    accentColor: Color
): AnnotatedString {
    val query = highlightText.trim()
    if (query.isEmpty()) return AnnotatedString(line)
    return buildAnnotatedString {
        var cursor = 0
        while (cursor < line.length) {
            val idx = line.indexOf(query, cursor, ignoreCase = true)
            if (idx < 0) {
                append(line.substring(cursor))
                break
            }
            if (idx > cursor) append(line.substring(cursor, idx))
            withStyle(SpanStyle(color = accentColor)) {
                append(line.substring(idx, idx + query.length))
            }
            cursor = idx + query.length
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) { content() }
}
