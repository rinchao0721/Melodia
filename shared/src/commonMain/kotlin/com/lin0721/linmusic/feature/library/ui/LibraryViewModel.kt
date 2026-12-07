package com.lin0721.linmusic.feature.library.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.AccountEvents
import com.lin0721.linmusic.core.auth.LoginSyncResult
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.SyncProfileAfterLoginUseCase
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.auth.UserProfile
import com.lin0721.linmusic.core.download.SongDownloader
import com.lin0721.linmusic.core.download.toDownloadTrackInfo
import com.lin0721.linmusic.core.download.toToastMessage
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.kugou.runCatchingCancellable
import com.lin0721.linmusic.core.librarystore.LibraryListStore
import com.lin0721.linmusic.core.librarystore.Snapshot
import com.lin0721.linmusic.core.librarystore.mergeOrderedIfEqual
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.network.OnlineStateProvider
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.AlbumId
import com.lin0721.linmusic.core.platform.ArtistId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.UnifiedArtist
import com.lin0721.linmusic.core.platform.toDeterministicLegacyId
import com.lin0721.linmusic.core.platform.repository.PlatformAlbumRouter
import com.lin0721.linmusic.core.platform.repository.PlatformArtistRouter
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRouter
import com.lin0721.linmusic.core.platform.repository.PlatformPlaylistRouter
import com.lin0721.linmusic.core.platform.repository.UnifiedCollectedAlbum
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.platform.repository.UnifiedUserSubcount
import com.lin0721.linmusic.core.player.PlaySource
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.PlaybackPreferences
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.playlistexternal.PlaylistCoverMeta
import com.lin0721.linmusic.core.playlistexternal.PlaylistCoverResolver
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalEntry
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalTrackStore
import com.lin0721.linmusic.core.playlistexternal.PlaylistUnifiedEntry
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationBus
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationEvent
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.userartist.UserArtistRepository
import com.lin0721.linmusic.core.userplaylist.UserPlaylist
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepository
import com.lin0721.linmusic.feature.artist.data.ArtistRepository
import com.lin0721.linmusic.feature.create.data.CreateRepository
import com.lin0721.linmusic.feature.create.data.playlistPrivacyOf
import com.lin0721.linmusic.feature.library.data.AlbumSubItem
import com.lin0721.linmusic.feature.library.data.LibraryPreferences
import com.lin0721.linmusic.feature.library.data.LibraryRepository
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import com.lin0721.linmusic.feature.playlist.domain.UpdatePlaylistCoverUseCase
import com.lin0721.linmusic.feature.recent.data.RecentRepository
import com.lin0721.linmusic.feature.recent.domain.RecentPlaylist
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale

private const val TAG = "LibraryViewModel"
const val KUGOU_RECENT_PLAYLIST_ID = "kugou_recent"

// 中文排序用 Collator 而非裸字符串比较，Android 上 Locale.CHINA 的默认强度即按拼音排序
private val zhCollator: Collator = Collator.getInstance(Locale.CHINA)

enum class LibraryItemType {
    PLAYLIST, ARTIST, ALBUM
}

data class LibraryItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val type: LibraryItemType,
    val isPinned: Boolean = false,
    val updateTime: Long = 0,
    val trackCount: Int = 0,
    val playCount: Long = 0,
    val isLikedSongs: Boolean = false,
    val isOwnedByMe: Boolean = false,
    val lastPlayTime: Long = 0,
    val platform: MusicPlatform = MusicPlatform.NETEASE,
    val entityId: String = id,
    val overlayLikedHeart: Boolean = false
)

enum class LibraryFilter {
    PLAYLIST, ALBUM, ARTIST
}

// 歌单二级筛选：仅在 LibraryFilter.PLAYLIST 生效，区分自建歌单与收藏他人歌单
enum class LibraryPlaylistOwnerFilter {
    MINE, OTHERS
}

enum class LibrarySortOrder {
    RECENTLY_PLAYED, NAME, CUSTOM
}

class LibraryViewModel(
    private val syncProfileAfterLoginUseCase: SyncProfileAfterLoginUseCase,
    private val createRepository: CreateRepository,
    private val libraryRepository: LibraryRepository,
    private val playlistRepository: PlaylistRepository,
    private val artistRepository: ArtistRepository,
    private val userPlaylistRepository: UserPlaylistRepository,
    private val userArtistRepository: UserArtistRepository,
    private val userPreferences: UserPreferences,
    val playerManager: PlaybackController,
    private val libraryPreferences: LibraryPreferences,
    private val resourceProvider: ResourceProvider,
    private val playlistMutationBus: PlaylistMutationBus,
    private val songDownloadManager: SongDownloader,
    private val recentRepository: RecentRepository,
    private val playbackRepository: PlaybackRepository,
    private val onlineState: OnlineStateProvider,
    private val updatePlaylistCoverUseCase: UpdatePlaylistCoverUseCase,
    private val externalStore: PlaylistExternalTrackStore,
    private val platformLibraryRouter: PlatformLibraryRouter? = null,
    private val platformPlaylistRouter: PlatformPlaylistRouter? = null,
    private val settingsPreferences: SettingsPreferences? = null,
    private val platformArtistRouter: PlatformArtistRouter? = null,
    private val libraryListStore: LibraryListStore? = null,
    private val platformAlbumRouter: PlatformAlbumRouter? = null,
    private val playbackPreferences: PlaybackPreferences? = null
) : ViewModel() {

    private val listStore: LibraryListStore by lazy {
        libraryListStore ?: LibraryListStore(
            userPlaylistRepository = userPlaylistRepository,
            userArtistRepository = userArtistRepository,
            libraryRepository = libraryRepository,
            platformLibraryRouter = platformLibraryRouter,
            userPreferences = userPreferences,
            onlineState = onlineState,
            scope = viewModelScope
        )
    }

    // 置顶与自定义顺序按账户存，切换账户时重新读取
    private var prefsUid: Long? = null
    private val _pinnedIds = MutableStateFlow<Set<String>>(emptySet())

    private val _uiState = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    val userProfile: StateFlow<UserProfile?> = userPreferences.userProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val kugouAccount: StateFlow<StoredAccount?> = userPreferences.activeAccountOf(MusicPlatform.KUGOU).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val isKugouEnabled: StateFlow<Boolean> = (settingsPreferences?.kugouPlatformEnabled ?: flowOf(true)).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val currentPlatform: StateFlow<MusicPlatform> = userPreferences.currentPlatform.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MusicPlatform.NETEASE
    )

    val browsePlatform: StateFlow<MusicPlatform> = combine(
        userPreferences.currentPlatform,
        settingsPreferences?.kugouPlatformEnabled ?: flowOf(true)
    ) { platform, kugouEnabled ->
        if (platform == MusicPlatform.KUGOU && !kugouEnabled) MusicPlatform.NETEASE else platform
    }.distinctUntilChanged().stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = MusicPlatform.NETEASE
    )

    // null 表示未筛选（默认展示全部），仅在用户点击某个分类胶囊后才收窄为对应类型
    private val _selectedFilter = MutableStateFlow<LibraryFilter?>(null)
    val selectedFilter: StateFlow<LibraryFilter?> = _selectedFilter.asStateFlow()

    // 歌单二级筛选状态，切换/清除主筛选时一并重置
    private val _selectedPlaylistOwnerFilter = MutableStateFlow<LibraryPlaylistOwnerFilter?>(null)
    val selectedPlaylistOwnerFilter: StateFlow<LibraryPlaylistOwnerFilter?> = _selectedPlaylistOwnerFilter.asStateFlow()

    private val _sortOrder = MutableStateFlow(getSortOrderFromPrefs())
    val sortOrder: StateFlow<LibrarySortOrder> = _sortOrder.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isGridView = MutableStateFlow(getGridViewFromPrefs())
    val isGridView: StateFlow<Boolean> = _isGridView.asStateFlow()

    private var libraryLoadJob: Job? = null
    private var observedAccountKey: String? = null
    private var lastLoadedPlatform: MusicPlatform? = null
    private var lastLoadedUid: Long? = null
    private var lastLoadedKugouKey: String? = null
    private var lastToastedArtistsError: Throwable? = null
    private var rawNeteaseMeta: Map<String, RawNeteaseListMeta> = emptyMap()
    private var rawKugouMeta: Map<String, RawKugouListMeta> = emptyMap()
    private var latestLegacyEntries: Map<Long, List<PlaylistExternalEntry>> = emptyMap()
    private var latestUnifiedEntries: Map<PlaylistId, List<PlaylistUnifiedEntry>> = emptyMap()
    private var latestCoverMeta: Map<PlaylistId, PlaylistCoverMeta> = emptyMap()
    private val recentPlayTimesFlow = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val kugouRecentCoverFlow = MutableStateFlow("")

    init {
        viewModelScope.launch {
            combine(
                userPreferences.currentPlatform,
                userPreferences.userProfile,
                userPreferences.activeAccountOf(MusicPlatform.KUGOU),
                settingsPreferences?.kugouPlatformEnabled ?: flowOf(true)
            ) { currentPlatform, neteaseProfile, kugouAcc, kugouEnabled ->
                val effectiveKugou = if (kugouEnabled) kugouAcc else null
                Triple(currentPlatform, neteaseProfile, effectiveKugou)
            }.distinctUntilChanged().collect { (currentPlatform, profile, effectiveKugouAcc) ->
                val activeProfile = if (currentPlatform == MusicPlatform.NETEASE) profile else null
                val activeKugou = if (currentPlatform == MusicPlatform.KUGOU) effectiveKugouAcc else null
                if (activeProfile != null || activeKugou != null) {
                    val newPrefsUid = activeProfile?.uid ?: activeKugou?.uid
                    if (newPrefsUid != null && prefsUid != newPrefsUid) {
                        prefsUid = newPrefsUid
                        _pinnedIds.value = getPinnedIdsFromPrefs()
                    }
                    startObservingLibrary(profile = activeProfile, kugouAccount = activeKugou)
                } else {
                    libraryLoadJob?.cancel()
                    observedAccountKey = null
                    prefsUid = null
                    _pinnedIds.value = emptySet()
                    lastLoadedPlatform = null
                    lastLoadedUid = null
                    lastLoadedKugouKey = null
                    _uiState.value = LibraryUiState.Loading
                }
            }
        }

        viewModelScope.launch {
            playlistMutationBus.events.collect { event ->
                when (event) {
                    is PlaylistMutationEvent.Deleted -> {
                        listStore.onPlaylistMarkedDirty(event.resolvedPlaylistId)
                    }
                    is PlaylistMutationEvent.Renamed -> {
                        listStore.updatePlaylistMetadataIfPresent(event.resolvedPlaylistId, name = event.newName)
                    }
                    is PlaylistMutationEvent.DescriptionUpdated -> Unit
                    is PlaylistMutationEvent.CoverUpdated -> {
                        listStore.updatePlaylistMetadataIfPresent(
                            event.resolvedPlaylistId,
                            coverUrl = event.newCoverUrl,
                            hasCustomCover = if (event.resolvedPlaylistId.platform == MusicPlatform.KUGOU) true else null
                        )
                    }
                    is PlaylistMutationEvent.Created -> {
                        val accId = activeAccountId()
                        val targetId = event.resolvedPlaylistId
                        if (accId != null && targetId.platform == accId.platform &&
                            !listStore.containsCachedPlaylist(accId, targetId)
                        ) {
                            listStore.markPlaylistsDirtyIfClean(accId)
                            listStore.markSubcountDirtyIfClean(accId)
                        }
                    }
                    is PlaylistMutationEvent.Subscribed -> {
                        val accId = activeAccountId()
                        val targetId = event.resolvedPlaylistId
                        if (accId != null && targetId.platform == accId.platform) {
                            val present = listStore.containsCachedPlaylist(accId, targetId)
                            val needsRefresh = if (event.isSubscribed) !present else present
                            if (needsRefresh) {
                                listStore.markPlaylistsDirtyIfClean(accId)
                                listStore.markSubcountDirtyIfClean(accId)
                            }
                        }
                    }
                }
            }
        }

        // 离线转在线后重新拉取，替换离线时展示的缓存
        viewModelScope.launch {
            var wasOnline = onlineState.isOnline()
            onlineState.online.collect { online ->
                if (online && !wasOnline) loadLibraryData(force = true)
                wasOnline = online
            }
        }

        viewModelScope.launch {
            playbackRepository.playlistRecorded.collect {
                refreshRecentPlaylists()
            }
        }

        viewModelScope.launch {
            combine(
                externalStore.all,
                externalStore.allUnified,
                externalStore.allCoverMeta
            ) { legacy, unified, coverMeta ->
                Triple(legacy, unified, coverMeta)
            }.distinctUntilChanged().collect { (legacy, unified, coverMeta) ->
                latestLegacyEntries = legacy
                latestUnifiedEntries = unified
                latestCoverMeta = coverMeta
                applyFilterAndSort()
            }
        }
    }

    private fun getPinnedIdsFromPrefs(): Set<String> =
        prefsUid?.let { libraryPreferences.pinnedIds(it) } ?: emptySet()

    private fun savePinnedIdsToPrefs(ids: Set<String>) {
        prefsUid?.let { libraryPreferences.setPinnedIds(it, ids) }
    }

    private fun getCustomPlaylistOrderFromPrefs(): List<String> =
        prefsUid?.let { libraryPreferences.customPlaylistOrder(it) } ?: emptyList()

    private fun saveCustomPlaylistOrderToPrefs(order: List<String>) {
        prefsUid?.let { libraryPreferences.setCustomPlaylistOrder(it, order) }
    }

    private fun getSortOrderFromPrefs(): LibrarySortOrder {
        val raw = libraryPreferences.sortOrderName()
        return raw?.let { runCatching { LibrarySortOrder.valueOf(it) }.getOrNull() } ?: LibrarySortOrder.CUSTOM
    }

    private fun saveSortOrderToPrefs(order: LibrarySortOrder) {
        libraryPreferences.setSortOrderName(order.name)
    }

    private fun getGridViewFromPrefs(): Boolean = libraryPreferences.isGridView()

    fun updateGridView(isGrid: Boolean) {
        _isGridView.value = isGrid
        libraryPreferences.setGridView(isGrid)
    }

    private data class RawNeteaseListMeta(
        val coverUrl: String,
        val trackCount: Int,
        val trackUpdateTime: Long,
        val updateTime: Long,
        val isLikedPlaylist: Boolean,
        val uid: Long?
    )

    private data class RawKugouListMeta(
        val coverUrl: String,
        val hasCustomCover: Boolean,
        val trackCount: Int,
        val remoteTopTrackAt: Long
    )

    private fun activeAccountId(): AccountId? {
        val uid = lastLoadedUid
        if (lastLoadedPlatform == MusicPlatform.NETEASE && uid != null) {
            return AccountId.netease(uid)
        }
        val kugouKey = lastLoadedKugouKey
        if (lastLoadedPlatform == MusicPlatform.KUGOU && kugouKey != null) {
            return AccountId.parseOrNull(kugouKey)
        }
        return null
    }

    private fun startObservingLibrary(
        profile: UserProfile?,
        kugouAccount: StoredAccount?
    ) {
        val accountKey = when {
            profile != null -> "netease:${profile.uid}"
            kugouAccount != null -> "kugou:${kugouAccount.accountId.canonical}"
            else -> return
        }
        if (observedAccountKey == accountKey && libraryLoadJob?.isActive == true) {
            return
        }
        observedAccountKey = accountKey
        lastLoadedPlatform = if (profile != null) MusicPlatform.NETEASE else MusicPlatform.KUGOU
        lastLoadedUid = profile?.uid
        lastLoadedKugouKey = kugouAccount?.accountId?.canonical
        lastToastedArtistsError = null
        recentPlayTimesFlow.value = emptyMap()
        kugouRecentCoverFlow.value = ""

        libraryLoadJob?.cancel()
        libraryLoadJob = viewModelScope.launch {
            if (profile != null) {
                val accountId = AccountId.netease(profile.uid)
                launch {
                    val recent = runCatchingCancellable { recentRepository.getRecentPlaylists().first() }
                        .getOrNull()?.getOrNull().orEmpty()
                    recentPlayTimesFlow.value = recent.associate { it.id.toString() to it.playTime }
                }
                combine(
                    listStore.observeUserPlaylists(accountId),
                    listStore.observeFavoriteArtists(accountId),
                    listStore.observeCollectedAlbums(accountId),
                    listStore.observeUserSubcount(accountId),
                    combine(recentPlayTimesFlow, AppI18n.stringsFlow) { recentPlayTimes, _ -> recentPlayTimes }
                ) { playlistsSnap, artistsSnap, albumsSnap, subcountSnap, recentPlayTimes ->
                    NeteaseLibrarySnapshotBundle(playlistsSnap, artistsSnap, albumsSnap, subcountSnap, recentPlayTimes)
                }.collect { bundle ->
                    applyNeteaseSnapshots(profile, bundle)
                }
            } else if (kugouAccount != null) {
                val accountId = kugouAccount.accountId
                if (platformLibraryRouter != null) {
                    launch {
                        val cover = runCatchingCancellable {
                            platformLibraryRouter.getUserRecord(accountId, 0).first().getOrNull()
                                ?.firstOrNull()?.track?.let { it.coverUrl.ifBlank { it.album?.coverUrl.orEmpty() } }
                        }.getOrNull().orEmpty()
                        kugouRecentCoverFlow.value = cover
                    }
                }
                val kugouPlayTimesFlow = if (playbackPreferences != null) {
                    playbackPreferences.recentPlaylists.map { list ->
                        extractKugouPlayTimes(list, accountId.canonical)
                    }
                } else {
                    flowOf(emptyMap())
                }
                combine(
                    listStore.observeUserPlaylists(accountId),
                    listStore.observeFavoriteArtists(accountId),
                    kugouRecentCoverFlow,
                    kugouPlayTimesFlow,
                    AppI18n.stringsFlow
                ) { playlistsSnap, artistsSnap, recentCover, recentPlayTimes, _ ->
                    KugouLibrarySnapshotBundle(playlistsSnap, artistsSnap, recentCover, recentPlayTimes)
                }.collect { bundle ->
                    applyKugouSnapshots(kugouAccount, bundle)
                }
            }
        }
    }

    private fun extractKugouPlayTimes(
        list: List<com.lin0721.linmusic.core.player.LocalRecentPlaylist>,
        accountKey: String
    ): Map<String, Long> = list
        .asSequence()
        .filter { it.platform == MusicPlatform.KUGOU && (it.accountKey == null || it.accountKey == accountKey) }
        .filter { it.kind == PlaySource.Kind.PLAYLIST }
        .associate { PlaylistId.of(MusicPlatform.KUGOU, it.effectiveRawId).canonical to it.playTime }

    private data class NeteaseLibrarySnapshotBundle(
        val playlists: Snapshot<List<UnifiedUserPlaylist>>,
        val artists: Snapshot<List<UnifiedArtist>>,
        val albums: Snapshot<List<UnifiedCollectedAlbum>>,
        val subcount: Snapshot<UnifiedUserSubcount>,
        val recentPlayTimes: Map<String, Long>
    )

    private data class KugouLibrarySnapshotBundle(
        val playlists: Snapshot<List<UnifiedUserPlaylist>>,
        val artists: Snapshot<List<UnifiedArtist>>,
        val recentCover: String,
        val recentPlayTimes: Map<String, Long> = emptyMap()
    )

    private suspend fun applyNeteaseSnapshots(
        profile: UserProfile,
        bundle: NeteaseLibrarySnapshotBundle
    ) {
        val playlists = bundle.playlists.data
        val artists = bundle.artists.data
        val albums = bundle.albums.data
        val subcount = bundle.subcount.data
        val isRefreshing = bundle.playlists.isRefreshing ||
            bundle.artists.isRefreshing ||
            bundle.albums.isRefreshing ||
            bundle.subcount.isRefreshing

        val hasAnyData = playlists != null || artists != null || albums != null
        if (!hasAnyData) {
            val firstError = bundle.playlists.error ?: bundle.albums.error ?: bundle.artists.error
            if (firstError != null && !isRefreshing) {
                _uiState.value = LibraryUiState.Error(firstError.toUserMessage(resourceProvider))
            } else {
                _uiState.value = LibraryUiState.Loading
            }
            return
        }

        val artistsError = bundle.artists.error
        if (artistsError != null && artistsError !== lastToastedArtistsError) {
            lastToastedArtistsError = artistsError
            _toastEvent.emit(artistsError.toUserMessage(resourceProvider))
        }

        val playlistList = playlists.orEmpty()
        if (playlistList.isNotEmpty()) {
            saveCustomPlaylistOrderToPrefs(playlistList.map { it.id.rawId })
            val cloudPinnedIds = playlistList.filter { it.isTop }.map { it.id.rawId }.toSet()
            val ownedPlaylistIds = playlistList
                .filter { !it.isCollected }
                .map { it.id.rawId }
                .toSet()
            val currentLocalPinned = getPinnedIdsFromPrefs()
            val updatedPinned = (currentLocalPinned - ownedPlaylistIds) + cloudPinnedIds
            if (_pinnedIds.value != updatedPinned) {
                _pinnedIds.value = updatedPinned
                savePinnedIdsToPrefs(updatedPinned)
            }
        }

        val nextNeteaseMeta = LinkedHashMap<String, RawNeteaseListMeta>(playlistList.size)
        val mappedPlaylists = playlistList.mapIndexed { index, playlist ->
            val playlistIdStr = playlist.id.rawId
            val isOwnedByMe = !playlist.isCollected
            val isLiked = isOwnedByMe && (playlist.isLikedPlaylist || index == 0)
            nextNeteaseMeta[playlistIdStr] = RawNeteaseListMeta(
                coverUrl = playlist.coverUrl,
                trackCount = playlist.trackCount,
                trackUpdateTime = playlist.trackUpdateTimeMs,
                updateTime = playlist.updateTimeMs,
                isLikedPlaylist = isLiked,
                uid = profile.uid
            )
            val libStrings = AppI18n.current.library
            LibraryItem(
                id = playlistIdStr,
                title = playlist.name,
                subtitle = libStrings.playlistSubtitleWithCreator(playlist.creator?.nickname ?: ""),
                coverUrl = playlist.coverUrl,
                type = LibraryItemType.PLAYLIST,
                updateTime = playlist.updateTimeMs,
                trackCount = playlist.trackCount,
                playCount = playlist.playCount,
                isLikedSongs = isLiked,
                isOwnedByMe = isOwnedByMe,
                lastPlayTime = bundle.recentPlayTimes[playlistIdStr] ?: 0L,
                platform = MusicPlatform.NETEASE,
                entityId = playlistIdStr
            )
        }.toMutableList()

        val libStrings = AppI18n.current.library
        val recordPlaylist = LibraryItem(
            id = "-2",
            title = libStrings.listenRankTitle,
            subtitle = libStrings.listenRankSubtitle,
            coverUrl = "",
            type = LibraryItemType.PLAYLIST,
            updateTime = 0L,
            trackCount = 0,
            playCount = 0,
            isLikedSongs = false,
            isOwnedByMe = true,
            lastPlayTime = bundle.recentPlayTimes["-2"] ?: 0L,
            platform = MusicPlatform.NETEASE,
            entityId = "-2"
        )
        if (mappedPlaylists.isNotEmpty()) {
            mappedPlaylists.add(1, recordPlaylist)
        } else {
            mappedPlaylists.add(recordPlaylist)
        }

        val prevSuccess = _uiState.value as? LibraryUiState.Success
        val mappedArtists = if (artists != null) {
            artists.mapNotNull { artist ->
                val rawId = artist.id?.rawId ?: return@mapNotNull null
                LibraryItem(
                    id = rawId,
                    title = artist.name,
                    subtitle = libStrings.typeArtist,
                    coverUrl = artist.avatarUrl.ifBlank { artist.picUrl },
                    type = LibraryItemType.ARTIST,
                    updateTime = 0,
                    platform = MusicPlatform.NETEASE,
                    entityId = rawId
                )
            }
        } else {
            prevSuccess?.allItems
                ?.filter { it.type == LibraryItemType.ARTIST && it.platform == MusicPlatform.NETEASE }
                .orEmpty()
        }

        val albumList = albums.orEmpty()
        val mappedAlbums = albumList.map { album ->
            val rawId = album.id.rawId
            LibraryItem(
                id = rawId,
                title = album.name,
                subtitle = libStrings.albumSubtitleWithArtists(album.artists.joinToString(" • ") { it.name }),
                coverUrl = album.coverUrl,
                type = LibraryItemType.ALBUM,
                updateTime = album.subTimeMs,
                platform = MusicPlatform.NETEASE,
                entityId = rawId
            )
        }

        rawNeteaseMeta = nextNeteaseMeta
        rawKugouMeta = emptyMap()
        latestLegacyEntries = externalStore.all.first()
        latestUnifiedEntries = externalStore.allUnified.first()
        latestCoverMeta = externalStore.allCoverMeta.first()

        val combinedItems = mergeOrderedIfEqual(
            prevSuccess?.allItems.orEmpty(),
            mappedPlaylists + mappedArtists + mappedAlbums
        ) { it.id }

        _uiState.update { state ->
            LibraryUiState.Success(
                allItems = combinedItems,
                filteredItems = (state as? LibraryUiState.Success)?.filteredItems ?: emptyList(),
                artistCount = subcount?.artistCount ?: mappedArtists.size,
                playlistCount = subcount?.playlistCount ?: playlistList.size,
                albumCount = albumList.size,
                kugouPlaylistCount = 0,
                kugouArtistCount = 0
            )
        }
        applyFilterAndSort()
    }

    private suspend fun applyKugouSnapshots(
        kugouAccount: StoredAccount,
        bundle: KugouLibrarySnapshotBundle
    ) {
        val playlists = bundle.playlists.data
        val artists = bundle.artists.data
        val isRefreshing = bundle.playlists.isRefreshing || bundle.artists.isRefreshing

        if (playlists == null && artists == null) {
            val firstError = bundle.playlists.error ?: bundle.artists.error
            if (firstError != null && !isRefreshing) {
                _uiState.value = LibraryUiState.Error(firstError.toUserMessage(resourceProvider))
            } else {
                _uiState.value = LibraryUiState.Loading
            }
            return
        }

        val playlistList = playlists.orEmpty()
        val nextKugouMeta = LinkedHashMap<String, RawKugouListMeta>(playlistList.size)
        val mappedKugouPlaylists = playlistList.mapIndexed { index, playlist ->
            nextKugouMeta[playlist.id.canonical] = RawKugouListMeta(
                coverUrl = playlist.coverUrl,
                hasCustomCover = playlist.hasCustomCover,
                trackCount = playlist.trackCount,
                remoteTopTrackAt = playlist.remoteTopTrackAt
            )
            val ownerName = playlist.creator?.nickname?.takeIf { it.isNotBlank() }
                ?: kugouAccount.nickname
            val libStrings = AppI18n.current.library
            val subtitle = if (playlist.isCollected) {
                libStrings.kugouCollectedPlaylistSubtitle(ownerName)
            } else {
                libStrings.kugouPlaylistSubtitle(ownerName)
            }
            LibraryItem(
                id = playlist.id.canonical,
                title = playlist.name,
                subtitle = subtitle,
                coverUrl = playlist.coverUrl,
                type = LibraryItemType.PLAYLIST,
                updateTime = playlist.updateTimeMs,
                trackCount = playlist.trackCount,
                playCount = playlist.playCount,
                isLikedSongs = playlist.isLikedPlaylist || (index == 0 && !playlist.isCollected),
                isOwnedByMe = !playlist.isCollected,
                lastPlayTime = bundle.recentPlayTimes[playlist.id.canonical] ?: 0L,
                platform = MusicPlatform.KUGOU,
                entityId = playlist.id.canonical
            )
        }.toMutableList()

        val libStrings = AppI18n.current.library
        val kugouRecentItem = LibraryItem(
            id = KUGOU_RECENT_PLAYLIST_ID,
            title = libStrings.recentPlayTitle,
            subtitle = libStrings.recentPlaySubtitle,
            coverUrl = bundle.recentCover,
            type = LibraryItemType.PLAYLIST,
            updateTime = 0L,
            trackCount = 0,
            playCount = 0L,
            isLikedSongs = false,
            isOwnedByMe = true,
            platform = MusicPlatform.KUGOU,
            entityId = KUGOU_RECENT_PLAYLIST_ID
        )
        if (mappedKugouPlaylists.isNotEmpty()) {
            mappedKugouPlaylists.add(1, kugouRecentItem)
        } else {
            mappedKugouPlaylists.add(kugouRecentItem)
        }

        val mappedKugouArtists = artists.orEmpty().mapNotNull { artist ->
            val canonicalId = artist.id?.canonical ?: return@mapNotNull null
            LibraryItem(
                id = canonicalId,
                title = artist.name,
                subtitle = libStrings.typeArtist,
                coverUrl = artist.avatarUrl.ifBlank { artist.picUrl },
                type = LibraryItemType.ARTIST,
                updateTime = 0L,
                platform = MusicPlatform.KUGOU,
                entityId = canonicalId
            )
        }

        rawNeteaseMeta = emptyMap()
        rawKugouMeta = nextKugouMeta
        latestLegacyEntries = externalStore.all.first()
        latestUnifiedEntries = externalStore.allUnified.first()
        latestCoverMeta = externalStore.allCoverMeta.first()

        val prevSuccess = _uiState.value as? LibraryUiState.Success
        val combinedItems = mergeOrderedIfEqual(
            prevSuccess?.allItems.orEmpty(),
            mappedKugouPlaylists + mappedKugouArtists
        ) { it.id }

        _uiState.update { state ->
            LibraryUiState.Success(
                allItems = combinedItems,
                filteredItems = (state as? LibraryUiState.Success)?.filteredItems ?: emptyList(),
                artistCount = mappedKugouArtists.size,
                playlistCount = playlistList.size,
                albumCount = 0,
                kugouPlaylistCount = playlistList.size,
                kugouArtistCount = mappedKugouArtists.size
            )
        }
        applyFilterAndSort()
    }

    fun loadLibraryData(
        profileOverride: UserProfile? = null,
        kugouAccountOverride: StoredAccount? = null,
        force: Boolean = false
    ) {
        viewModelScope.launch {
            val targetPlatform = userPreferences.currentPlatform.first()
            val neteaseProfile = if (targetPlatform == MusicPlatform.NETEASE) {
                profileOverride ?: userProfile.value ?: userPreferences.userProfile.first()
            } else {
                null
            }
            val kugouEnabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
            val effectiveKugouAcc = if (targetPlatform == MusicPlatform.KUGOU && kugouEnabled) {
                kugouAccountOverride ?: kugouAccount.value ?: userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
            } else {
                null
            }
            if (neteaseProfile == null && effectiveKugouAcc == null) {
                lastLoadedPlatform = targetPlatform
                _uiState.value = LibraryUiState.Loading
                return@launch
            }
            val shouldForce = force || _uiState.value is LibraryUiState.Error
            startObservingLibrary(neteaseProfile, effectiveKugouAcc)
            val accountId = neteaseProfile?.let { AccountId.netease(it.uid) }
                ?: effectiveKugouAcc?.accountId
                ?: return@launch
            listStore.refreshAll(accountId, force = shouldForce)
        }
    }

    private fun applyFilterAndSort() {
        val state = _uiState.value as? LibraryUiState.Success ?: return
        val pinned = _pinnedIds.value
        val filter = _selectedFilter.value
        val ownerFilter = _selectedPlaylistOwnerFilter.value
        val sort = _sortOrder.value
        val query = _searchQuery.value

        var list = state.allItems.map { item ->
            val pinnedItem = item.copy(isPinned = pinned.contains(item.id))
            if (pinnedItem.type == LibraryItemType.PLAYLIST) resolvePlaylistItemCover(pinnedItem) else pinnedItem
        }

        if (query.isNotBlank()) {
            list = list.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true)
            }
        }

        list = when (filter) {
            null -> list
            LibraryFilter.PLAYLIST -> list.filter { it.type == LibraryItemType.PLAYLIST }
            LibraryFilter.ALBUM -> list.filter { it.type == LibraryItemType.ALBUM }
            LibraryFilter.ARTIST -> list.filter { it.type == LibraryItemType.ARTIST }
        }

        // 歌单二级筛选：我创建的 / 他人创建的（"我喜欢的音乐"与"听歌排行"视为我的）
        if (filter == LibraryFilter.PLAYLIST && ownerFilter != null) {
            list = list.filter { item ->
                val ownedByMe = item.isOwnedByMe || item.isLikedSongs || item.id == "-2"
                if (ownerFilter == LibraryPlaylistOwnerFilter.MINE) ownedByMe else !ownedByMe
            }
        }

        val pinnedItems = list.filter { it.isPinned }
        val unpinnedItems = list.filter { !it.isPinned }

        val customPlaylistOrder = getCustomPlaylistOrderFromPrefs()
        val customOrderMap = customPlaylistOrder.mapIndexed { index, id -> id to index }.toMap()

        val sortedUnpinned = when (sort) {
            LibrarySortOrder.RECENTLY_PLAYED -> {
                unpinnedItems.sortedWith(
                    compareByDescending<LibraryItem> { it.lastPlayTime }
                        .thenByDescending { it.updateTime }
                )
            }
            LibrarySortOrder.NAME -> {
                unpinnedItems.sortedWith(compareBy(zhCollator) { it.title })
            }
            LibrarySortOrder.CUSTOM -> {
                // 未进入过自定义顺序的条目（新歌单、首次纳入排序的特殊条目）排在最前面，而非末尾
                unpinnedItems.sortedWith(compareBy<LibraryItem> { item ->
                    if (item.type == LibraryItemType.PLAYLIST) {
                        customOrderMap[item.id] ?: -1
                    } else {
                        Int.MAX_VALUE
                    }
                }.thenByDescending { it.updateTime })
            }
        }

        val finalList = pinnedItems + sortedUnpinned

        _uiState.update { current ->
            if (current is LibraryUiState.Success) {
                current.copy(filteredItems = mergeOrderedIfEqual(current.filteredItems, finalList) { it.id })
            } else {
                current
            }
        }
    }

    private fun resolvePlaylistItemCover(item: LibraryItem): LibraryItem {
        return when (item.platform) {
            MusicPlatform.NETEASE -> {
                val meta = rawNeteaseMeta[item.id] ?: return item
                val numericId = item.id.toLongOrNull() ?: return item
                val pid = PlaylistId.netease(numericId)
                val candidates = PlaylistCoverResolver.collectNeteaseExternalCovers(
                    playlistId = numericId,
                    uid = meta.uid,
                    isLikedPlaylist = meta.isLikedPlaylist,
                    legacyEntries = latestLegacyEntries,
                    unifiedEntries = latestUnifiedEntries
                )
                val resolved = PlaylistCoverResolver.resolveNeteaseListCover(
                    remoteCoverUrl = meta.coverUrl,
                    remoteTrackCount = meta.trackCount,
                    trackUpdateTime = meta.trackUpdateTime,
                    updateTime = meta.updateTime,
                    isLikedPlaylist = meta.isLikedPlaylist,
                    externalEntries = candidates,
                    cachedMeta = latestCoverMeta[pid]
                )
                item.copy(coverUrl = resolved.coverUrl, overlayLikedHeart = resolved.overlayLikedHeart)
            }
            MusicPlatform.KUGOU -> {
                val meta = rawKugouMeta[item.entityId] ?: return item
                val pid = PlaylistId.parseOrNull(item.entityId) ?: return item
                val resolved = PlaylistCoverResolver.resolveKugouListCover(
                    remoteCoverUrl = meta.coverUrl,
                    hasCustomCover = meta.hasCustomCover,
                    remoteTrackCount = meta.trackCount,
                    remoteTopTrackAt = meta.remoteTopTrackAt,
                    unifiedEntries = latestUnifiedEntries[pid].orEmpty(),
                    cachedMeta = latestCoverMeta[pid]
                )
                item.copy(coverUrl = resolved.coverUrl, overlayLikedHeart = resolved.overlayLikedHeart)
            }
            else -> item
        }
    }

    // 监听歌单播放事件后刷新最近播放时间，并触发列表重排
    private suspend fun refreshRecentPlaylists() {
        val current = _uiState.value as? LibraryUiState.Success ?: return
        if (lastLoadedPlatform == MusicPlatform.KUGOU) {
            val kugouKey = lastLoadedKugouKey
            val kugouAcc = kugouKey?.let(AccountId::parseOrNull)
                ?: kugouAccount.value?.accountId
                ?: userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()?.accountId
            val recentPlayTimes = if (playbackPreferences != null && kugouAcc != null) {
                runCatchingCancellable {
                    extractKugouPlayTimes(playbackPreferences.recentPlaylists.first(), kugouAcc.canonical)
                }.getOrDefault(emptyMap())
            } else {
                emptyMap()
            }
            val recentCover = if (platformLibraryRouter != null && kugouAcc != null) {
                runCatchingCancellable {
                    platformLibraryRouter.getUserRecord(kugouAcc, 0).first().getOrNull()
                        ?.firstOrNull()?.track?.let { it.coverUrl.ifBlank { it.album?.coverUrl.orEmpty() } }
                }.getOrNull().orEmpty()
            } else {
                ""
            }
            if (recentCover.isNotBlank()) kugouRecentCoverFlow.value = recentCover
            var changed = false
            val updatedAll = current.allItems.map { item ->
                if (item.entityId == KUGOU_RECENT_PLAYLIST_ID && recentCover.isNotBlank() && recentCover != item.coverUrl) {
                    changed = true
                    item.copy(coverUrl = recentCover)
                } else {
                    val playTime = recentPlayTimes[item.entityId] ?: recentPlayTimes[item.id]
                    if (playTime != null && playTime != item.lastPlayTime) {
                        changed = true
                        item.copy(lastPlayTime = playTime)
                    } else {
                        item
                    }
                }
            }
            if (changed) {
                _uiState.value = current.copy(allItems = updatedAll)
                applyFilterAndSort()
            }
            return
        }
        val latestRecent = runCatching { recentRepository.getRecentPlaylists().first() }
            .getOrNull()?.getOrNull() ?: return

        val recentPlayTimes = latestRecent.associate { it.id.toString() to it.playTime }
        val updatedAll = current.allItems.map { item ->
            val playTime = recentPlayTimes[item.id]
            if (playTime != null && playTime != item.lastPlayTime) {
                item.copy(lastPlayTime = playTime)
            } else {
                item
            }
        }
        _uiState.value = current.copy(allItems = updatedAll)
        applyFilterAndSort()
    }

    fun togglePin(itemId: String) {
        val currentPinned = _pinnedIds.value.toMutableSet()
        val willPin = !currentPinned.contains(itemId)
        if (willPin) {
            currentPinned.add(itemId)
        } else {
            currentPinned.remove(itemId)
        }
        _pinnedIds.value = currentPinned
        savePinnedIdsToPrefs(currentPinned)
        applyFilterAndSort()

        val item = (_uiState.value as? LibraryUiState.Success)?.allItems?.firstOrNull { it.id == itemId }
        val title = item?.title
        if (title != null) {
            viewModelScope.launch {
                val libStrings = AppI18n.current.library
                _toastEvent.emit(if (willPin) libStrings.toastPinned(title) else libStrings.toastUnpinned(title))
            }
        }

        val playlistId = itemId.toLongOrNull()
        if (playlistId != null && playlistId > 0 && item?.type == LibraryItemType.PLAYLIST) {
            if (item.isOwnedByMe) {
                val uid = lastLoadedUid ?: userProfile.value?.uid
                viewModelScope.launch {
                    val result = if (uid != null) {
                        listStore.setPlaylistTop(
                            AccountId.netease(uid),
                            PlaylistId.netease(playlistId),
                            willPin
                        ) { userPlaylistRepository.setPlaylistTop(playlistId, willPin).first() }
                    } else {
                        userPlaylistRepository.setPlaylistTop(playlistId, willPin).first()
                    }
                    result.onSuccess {
                        syncPlaylistOrderToCloud()
                    }.onFailure { e ->
                        AppLogger.w(TAG, "云端歌单置顶状态同步失败", e)
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                    }
                }
            } else {
                syncPlaylistOrderToCloud()
            }
        } else if (item?.platform == MusicPlatform.KUGOU &&
            item.type == LibraryItemType.PLAYLIST &&
            item.isOwnedByMe &&
            item.entityId != KUGOU_RECENT_PLAYLIST_ID
        ) {
            val kugouPid = PlaylistId.parseOrNull(item.entityId)
            val kugouAcc = kugouAccount.value
            if (kugouPid != null && kugouPid.rawId.toLongOrNull() != null && platformLibraryRouter != null) {
                viewModelScope.launch {
                    val result = if (kugouAcc != null) {
                        listStore.setPlaylistTop(kugouAcc.accountId, kugouPid, willPin) {
                            platformLibraryRouter.setPlaylistTop(kugouPid, willPin).first()
                        }
                    } else {
                        platformLibraryRouter.setPlaylistTop(kugouPid, willPin).first()
                    }
                    result.onFailure { e ->
                        AppLogger.w(TAG, "酷狗云端歌单置顶同步失败", e)
                    }
                }
            }
        }
    }

    private fun syncPlaylistOrderToCloud() {
        val state = _uiState.value as? LibraryUiState.Success ?: return
        val currentPinned = _pinnedIds.value
        val allPlaylists = state.allItems.filter { it.type == LibraryItemType.PLAYLIST }
        val customOrderMap = getCustomPlaylistOrderFromPrefs().mapIndexed { index, id -> id to index }.toMap()

        val pinnedPlaylists = allPlaylists.filter { currentPinned.contains(it.id) }
        val unpinnedPlaylists = allPlaylists.filter { !currentPinned.contains(it.id) }
            .sortedWith(compareBy<LibraryItem> { customOrderMap[it.id] ?: -1 }.thenByDescending { it.updateTime })

        val orderedPlaylists = pinnedPlaylists + unpinnedPlaylists
        val validIds = orderedPlaylists.mapNotNull { it.id.toLongOrNull() }.filter { it > 0 }
        if (validIds.isEmpty()) return

        saveCustomPlaylistOrderToPrefs(orderedPlaylists.map { it.id })

        viewModelScope.launch {
            userPlaylistRepository.updatePlaylistOrder(validIds).collect { result ->
                result.onFailure { e ->
                    AppLogger.w(TAG, "同步歌单顺序至云端失败", e)
                }
            }
        }
    }

    // onCreated 在创建成功后回调新歌单的 id 与名称，供调用方跳转
    fun createPlaylist(name: String, isPrivate: Boolean = false, onCreated: ((id: Long, name: String) -> Unit)? = null) {
        viewModelScope.launch {
            createRepository.createPlaylist(name, playlistPrivacyOf(isPrivate)).collect { result ->
                result.onSuccess { playlist ->
                    val uid = lastLoadedUid ?: userProfile.value?.uid ?: userPreferences.userProfile.first()?.uid
                    if (uid != null) {
                        listStore.onPlaylistCreated(
                            AccountId.netease(uid),
                            UnifiedUserPlaylist(
                                id = PlaylistId.netease(playlist.id),
                                name = playlist.name,
                                coverUrl = playlist.coverImgUrl,
                                playCount = playlist.playCount,
                                trackCount = playlist.trackCount,
                                ownerId = AccountId.netease(uid),
                                isPrivate = isPrivate
                            )
                        )
                    }
                    playlistMutationBus.emit(PlaylistMutationEvent.Created(playlist.id))
                    _toastEvent.emit(AppI18n.current.library.toastPlaylistCreated)
                    onCreated?.invoke(playlist.id, playlist.name)
                }.onFailure { e ->
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                }
            }
        }
    }

    // 按指定平台新建歌单；酷狗平台受 kugouPlatformEnabled 总开关门控
    fun createPlaylistForPlatform(
        platform: MusicPlatform,
        name: String,
        isPrivate: Boolean = false,
        onCreated: ((entityId: String, name: String) -> Unit)? = null
    ) {
        if (platform == MusicPlatform.NETEASE) {
            createPlaylist(name, isPrivate) { id, createdName ->
                onCreated?.invoke(id.toString(), createdName)
            }
            return
        }
        viewModelScope.launch {
            if (platform == MusicPlatform.KUGOU) {
                val enabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
                if (!enabled || platformPlaylistRouter == null) {
                    _toastEvent.emit(AppI18n.current.library.toastKugouDisabled)
                    return@launch
                }
            }
            val router = platformPlaylistRouter ?: run {
                _toastEvent.emit(AppI18n.current.library.toastPlatformCreatePlaylistUnsupported)
                return@launch
            }
            router.createPlaylist(platform, name, isPrivate).first().onSuccess { playlist ->
                val kugouAcc = kugouAccount.value ?: userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
                if (kugouAcc != null) {
                    listStore.onPlaylistCreated(
                        kugouAcc.accountId,
                        UnifiedUserPlaylist(
                            id = playlist.id,
                            name = playlist.name,
                            coverUrl = playlist.coverUrl,
                            playCount = playlist.playCount,
                            trackCount = playlist.trackCount,
                            ownerId = kugouAcc.accountId,
                            isPrivate = isPrivate
                        )
                    )
                }
                playlistMutationBus.emit(PlaylistMutationEvent.Created(playlist.id.neteaseIdOrNull() ?: 0L, entityId = playlist.id))
                _toastEvent.emit(AppI18n.current.library.toastPlaylistCreated)
                onCreated?.invoke(playlist.id.canonical, playlist.name)
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
            }
        }
    }

    // 点击胶囊：再次点击已选中的胶囊会取消筛选，回到展示全部；切换主筛选时重置歌单二级筛选
    fun toggleFilter(filter: LibraryFilter) {
        _selectedFilter.value = if (_selectedFilter.value == filter) null else filter
        _selectedPlaylistOwnerFilter.value = null
        applyFilterAndSort()
    }

    // 直接设定主筛选，供桌面端前进/后退还原；同样重置歌单二级筛选
    fun selectFilter(filter: LibraryFilter?) {
        if (_selectedFilter.value == filter) return
        _selectedFilter.value = filter
        _selectedPlaylistOwnerFilter.value = null
        applyFilterAndSort()
    }

    fun clearFilter() {
        _selectedFilter.value = null
        _selectedPlaylistOwnerFilter.value = null
        applyFilterAndSort()
    }

    // 歌单二级筛选：再次点击已选中的胶囊会取消，恢复展示全部歌单
    fun togglePlaylistOwnerFilter(filter: LibraryPlaylistOwnerFilter) {
        _selectedPlaylistOwnerFilter.value = if (_selectedPlaylistOwnerFilter.value == filter) null else filter
        applyFilterAndSort()
    }

    fun updateSortOrder(order: LibrarySortOrder) {
        _sortOrder.value = order
        saveSortOrderToPrefs(order)
        applyFilterAndSort()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        applyFilterAndSort()
    }

    fun handleLoginSuccess(cookies: String) {
        viewModelScope.launch {
            when (val result = syncProfileAfterLoginUseCase.syncAccount(cookies)) {
                is LoginSyncResult.Success -> {
                    _toastEvent.emit(AppI18n.current.library.toastLoginSyncingLibrary)
                    loadLibraryData(result.profile)
                }
                LoginSyncResult.LimitReached -> _toastEvent.emit(AppI18n.current.common.onboardingAccountLimitReached(5))
                LoginSyncResult.Failed -> _toastEvent.emit(AppI18n.current.common.onboardingLoginFailed)
            }
        }
    }

    fun savePlaylistOrder(orderedItems: List<LibraryItem>) {
        val playlistIds = orderedItems.filter { it.type == LibraryItemType.PLAYLIST }.map { it.id }
        saveCustomPlaylistOrderToPrefs(playlistIds)
        _sortOrder.value = LibrarySortOrder.CUSTOM
        saveSortOrderToPrefs(LibrarySortOrder.CUSTOM)
        applyFilterAndSort()

        val validPlaylistIds = playlistIds.mapNotNull { it.toLongOrNull() }.filter { it > 0 }
        if (validPlaylistIds.isEmpty()) return

        viewModelScope.launch {
            val uid = lastLoadedUid ?: userProfile.value?.uid
            val result = if (uid != null) {
                listStore.updatePlaylistOrder(
                    AccountId.netease(uid),
                    validPlaylistIds.map { PlaylistId.netease(it) }
                ) { userPlaylistRepository.updatePlaylistOrder(validPlaylistIds).first() }
            } else {
                userPlaylistRepository.updatePlaylistOrder(validPlaylistIds).first()
            }
            result.onSuccess {
                _toastEvent.emit(AppI18n.current.library.toastPlaylistOrderSaved)
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
            }
        }
    }

    // 拖拽调整排序页的初始顺序：沿用已保存的自定义顺序，未纳入过的条目排在最前面
    fun getPlaylistsForReorder(): List<LibraryItem> {
        val state = _uiState.value as? LibraryUiState.Success ?: return emptyList()
        val playlists = state.allItems.filter { it.type == LibraryItemType.PLAYLIST }
        val customOrderMap = getCustomPlaylistOrderFromPrefs().mapIndexed { index, id -> id to index }.toMap()
        return playlists.sortedWith(
            compareBy<LibraryItem> { customOrderMap[it.id] ?: -1 }.thenByDescending { it.updateTime }
        )
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            val uid = lastLoadedUid ?: userProfile.value?.uid ?: userPreferences.userProfile.first()?.uid
            val result = if (uid != null) {
                listStore.deletePlaylist(AccountId.netease(uid), PlaylistId.netease(playlistId)) {
                    playlistRepository.deletePlaylist(playlistId).first()
                }
            } else {
                playlistRepository.deletePlaylist(playlistId).first()
            }
            result.onSuccess {
                externalStore.clearPlaylist(playlistId)
                _toastEvent.emit(AppI18n.current.library.toastPlaylistDeleted)
                playlistMutationBus.emit(PlaylistMutationEvent.Deleted(playlistId))
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
            }
        }
    }

    fun deleteLibraryPlaylist(item: LibraryItem) {
        if (item.platform == MusicPlatform.NETEASE) {
            item.entityId.toLongOrNull()?.let { deletePlaylist(it) }
            return
        }
        val pid = PlaylistId.parseOrNull(item.entityId) ?: return
        if (item.entityId == KUGOU_RECENT_PLAYLIST_ID || platformPlaylistRouter == null) return
        viewModelScope.launch {
            val kugouAcc = kugouAccount.value ?: userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
            val result = if (kugouAcc != null) {
                listStore.deletePlaylist(kugouAcc.accountId, pid) {
                    platformPlaylistRouter.deletePlaylist(pid).first()
                }
            } else {
                platformPlaylistRouter.deletePlaylist(pid).first()
            }
            result.onSuccess {
                externalStore.clearPlaylist(pid)
                _toastEvent.emit(AppI18n.current.library.toastPlaylistDeleted)
                playlistMutationBus.emit(PlaylistMutationEvent.Deleted(0L, entityId = pid))
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
            }
        }
    }

    fun unsubscribePlaylist(playlistId: Long) {
        viewModelScope.launch {
            val uid = lastLoadedUid ?: userProfile.value?.uid ?: userPreferences.userProfile.first()?.uid
            val result = if (uid != null) {
                listStore.setPlaylistSubscribed(AccountId.netease(uid), PlaylistId.netease(playlistId), false) {
                    playlistRepository.subscribePlaylist(playlistId, subscribe = false).first()
                }
            } else {
                playlistRepository.subscribePlaylist(playlistId, subscribe = false).first()
            }
            result.onSuccess {
                _toastEvent.emit(AppI18n.current.library.toastPlaylistUncollected)
                playlistMutationBus.emit(PlaylistMutationEvent.Subscribed(playlistId, false))
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
            }
        }
    }

    fun unsubscribeAlbum(albumId: Long) {
        viewModelScope.launch {
            val uid = lastLoadedUid ?: userProfile.value?.uid ?: userPreferences.userProfile.first()?.uid
            val result = if (uid != null) {
                listStore.setAlbumSubscribed(AccountId.netease(uid), AlbumId.netease(albumId), false) {
                    playlistRepository.subscribeAlbum(albumId, subscribe = false).first()
                }
            } else {
                playlistRepository.subscribeAlbum(albumId, subscribe = false).first()
            }
            result.onSuccess {
                _toastEvent.emit(AppI18n.current.library.toastAlbumUncollected)
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
            }
        }
    }

    fun unsubscribeArtist(artistId: Long) {
        viewModelScope.launch {
            val uid = lastLoadedUid ?: userProfile.value?.uid ?: userPreferences.userProfile.first()?.uid
            val result = if (uid != null) {
                listStore.setArtistFollowed(AccountId.netease(uid), ArtistId.netease(artistId), false) {
                    artistRepository.subscribeArtist(artistId, subscribe = false).first()
                }
            } else {
                artistRepository.subscribeArtist(artistId, subscribe = false).first()
            }
            result.onSuccess {
                _toastEvent.emit(AppI18n.current.library.toastArtistUnfollowed)
            }.onFailure { e ->
                _toastEvent.emit(e.toUserMessage(resourceProvider))
            }
        }
    }

    fun unsubscribeLibraryItem(item: LibraryItem) {
        if (item.platform == MusicPlatform.NETEASE) {
            val id = item.entityId.toLongOrNull() ?: return
            when (item.type) {
                LibraryItemType.PLAYLIST -> unsubscribePlaylist(id)
                LibraryItemType.ALBUM -> unsubscribeAlbum(id)
                LibraryItemType.ARTIST -> unsubscribeArtist(id)
            }
            return
        }
        viewModelScope.launch {
            val kugouAcc = kugouAccount.value ?: userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
            when (item.type) {
                LibraryItemType.PLAYLIST -> {
                    val pid = PlaylistId.parseOrNull(item.entityId) ?: return@launch
                    val router = platformPlaylistRouter ?: return@launch
                    val result = if (kugouAcc != null) {
                        listStore.setPlaylistSubscribed(kugouAcc.accountId, pid, false) {
                            router.subscribePlaylist(pid, false).first()
                        }
                    } else {
                        router.subscribePlaylist(pid, false).first()
                    }
                    result.onSuccess {
                        _toastEvent.emit(AppI18n.current.library.toastPlaylistUncollected)
                        playlistMutationBus.emit(PlaylistMutationEvent.Subscribed(0L, false, entityId = pid))
                    }.onFailure { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                    }
                }
                LibraryItemType.ARTIST -> {
                    val aid = ArtistId.parseOrNull(item.entityId) ?: return@launch
                    val router = platformArtistRouter ?: return@launch
                    val result = if (kugouAcc != null) {
                        listStore.setArtistFollowed(kugouAcc.accountId, aid, false) {
                            router.subscribeArtist(aid, false).first()
                        }
                    } else {
                        router.subscribeArtist(aid, false).first()
                    }
                    result.onSuccess {
                        _toastEvent.emit(AppI18n.current.library.toastArtistUnfollowed)
                    }.onFailure { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                    }
                }
                LibraryItemType.ALBUM -> {
                    _toastEvent.emit(AppI18n.current.library.toastPlatformUncollectAlbumUnsupported)
                }
            }
        }
    }

    // 批量下载歌单或专辑（支持网易与酷狗 entityId）
    fun downloadEntity(
        entityId: String,
        isAlbum: Boolean,
        level: String,
        batchTag: String = "library_${if (isAlbum) "ALBUM" else "PLAYLIST"}_$entityId"
    ) {
        if (entityId == KUGOU_RECENT_PLAYLIST_ID) {
            viewModelScope.launch {
                val enabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
                if (!enabled) {
                    _toastEvent.emit("酷狗音乐平台已关闭")
                    return@launch
                }
                val router = platformLibraryRouter ?: return@launch
                val account = kugouAccount.value ?: userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
                if (account == null) {
                    _toastEvent.emit("请先登录酷狗账号")
                    return@launch
                }
                val records = router.getUserRecord(account.accountId, 0).first().getOrElse { e ->
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                    return@launch
                }
                if (records.isEmpty()) {
                    _toastEvent.emit("暂无可下载的歌曲")
                    return@launch
                }
                val tracks = records.map { it.track.toDownloadTrackInfo() }
                val enqueueResult = songDownloadManager.enqueueBatch(
                    tracks, level, batchTag = batchTag, batchLabel = "最近播放"
                )
                _toastEvent.emit(enqueueResult.toToastMessage())
            }
            return
        }
        val neteaseId = entityId.toLongOrNull()?.takeIf { it > 0L }
            ?: (if (isAlbum) AlbumId.parseOrNull(entityId)?.neteaseIdOrNull() else PlaylistId.parseOrNull(entityId)?.neteaseIdOrNull())
        if (neteaseId != null) {
            downloadNeteaseCollection(neteaseId, isAlbum, level, batchTag, batchLabel = "")
            return
        }
        viewModelScope.launch {
            val enabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
            if (!enabled) {
                _toastEvent.emit("酷狗音乐平台已关闭")
                return@launch
            }
            if (isAlbum) {
                val albumId = AlbumId.parseOrNull(entityId)
                val router = platformAlbumRouter
                if (albumId == null || router == null) {
                    _toastEvent.emit("暂不支持下载该专辑")
                    return@launch
                }
                val detail = router.getAlbumDetail(albumId).first().getOrElse { e ->
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                    return@launch
                }
                if (detail.tracks.isEmpty()) {
                    _toastEvent.emit("该专辑没有可下载的歌曲")
                    return@launch
                }
                val tracks = detail.tracks.map { it.toDownloadTrackInfo() }
                val enqueueResult = songDownloadManager.enqueueBatch(
                    tracks, level, batchTag = batchTag, batchLabel = detail.name
                )
                _toastEvent.emit(enqueueResult.toToastMessage())
            } else {
                val pid = PlaylistId.parseOrNull(entityId)
                val router = platformPlaylistRouter
                if (pid == null || router == null) {
                    _toastEvent.emit("暂不支持下载该歌单")
                    return@launch
                }
                val detail = router.getPlaylistDetail(pid).first().getOrElse { e ->
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                    return@launch
                }
                val allTracks = if (detail.tracks.size < detail.trackCount || detail.trackIds.size > detail.tracks.size) {
                    router.loadAllTracks(detail).first().getOrElse { detail.tracks }
                } else {
                    detail.tracks
                }
                if (allTracks.isEmpty()) {
                    _toastEvent.emit("该歌单没有可下载的歌曲")
                    return@launch
                }
                val tracks = allTracks.map { it.toDownloadTrackInfo() }
                val enqueueResult = songDownloadManager.enqueueBatch(
                    tracks, level, batchTag = batchTag, batchLabel = detail.name
                )
                _toastEvent.emit(enqueueResult.toToastMessage())
            }
        }
    }

    // 批量下载歌单或专辑
    fun downloadLibraryItem(item: LibraryItem, level: String) {
        if (item.platform == MusicPlatform.KUGOU || item.entityId == KUGOU_RECENT_PLAYLIST_ID) {
            if (item.type == LibraryItemType.ARTIST) {
                viewModelScope.launch { _toastEvent.emit("暂不支持下载歌手") }
                return
            }
            downloadEntity(
                entityId = item.entityId,
                isAlbum = item.type == LibraryItemType.ALBUM,
                level = level,
                batchTag = "library_${item.type}_${item.entityId}"
            )
            return
        }
        val id = item.id.toLongOrNull()
        if (id == null) {
            viewModelScope.launch { _toastEvent.emit(AppI18n.current.library.toastIncompleteDownloadInfo) }
            return
        }
        downloadNeteaseCollection(
            id = id,
            isAlbum = item.type == LibraryItemType.ALBUM,
            level = level,
            batchTag = "library_${item.type}_$id",
            batchLabel = item.title
        )
    }

    private fun downloadNeteaseCollection(
        id: Long,
        isAlbum: Boolean,
        level: String,
        batchTag: String,
        batchLabel: String
    ) {
        val detailFlow = if (isAlbum) playlistRepository.getAlbumDetail(id) else playlistRepository.getPlaylistDetail(id)
        viewModelScope.launch {
            detailFlow.collect { result ->
                result.onSuccess { detail ->
                    // 超过1000首的歌单详情接口只下发前一部分曲目，需按 trackIds 补全后再入队
                    val tracksResult = if (!isAlbum && detail.trackIds.size > detail.tracks.size) {
                        playlistRepository.loadAllTracks(detail).first()
                    } else {
                        Result.success(detail.tracks)
                    }
                    tracksResult.onSuccess { allTracks ->
                        if (allTracks.isEmpty()) {
                            val libStrings = AppI18n.current.library
                            _toastEvent.emit(
                                if (isAlbum) libStrings.toastNoDownloadableAlbumTracks
                                else libStrings.toastNoDownloadablePlaylistTracks
                            )
                        } else {
                            val tracks = allTracks.map { it.toDownloadTrackInfo() }
                            val enqueueResult = songDownloadManager.enqueueBatch(
                                tracks, level, batchTag = batchTag, batchLabel = batchLabel.ifBlank { detail.name }
                            )
                            _toastEvent.emit(enqueueResult.toToastMessage())
                        }
                    }.onFailure { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                    }
                }.onFailure { e ->
                    _toastEvent.emit(e.toUserMessage(resourceProvider))
                }
            }
        }
    }

    // 播放媒体库条目（歌单、专辑或艺人热门曲）
    fun playLibraryItem(item: LibraryItem) {
        if (item.platform == MusicPlatform.KUGOU || item.entityId == KUGOU_RECENT_PLAYLIST_ID) {
            viewModelScope.launch {
                val (queueItems, source) = resolveKugouLibraryItemQueue(item) ?: return@launch
                playerManager.playQueue(queueItems, 0, item.title, source)
            }
            return
        }
        val id = item.id.toLongOrNull()
        if (id == null) {
            viewModelScope.launch { _toastEvent.emit(AppI18n.current.library.toastIncompletePlayInfo) }
            return
        }
        viewModelScope.launch {
            when (item.type) {
                LibraryItemType.PLAYLIST, LibraryItemType.ALBUM -> {
                    val isAlbum = item.type == LibraryItemType.ALBUM
                    val detailFlow = if (isAlbum) playlistRepository.getAlbumDetail(id) else playlistRepository.getPlaylistDetail(id)
                    val detail = detailFlow.first().getOrElse {
                        _toastEvent.emit(it.toUserMessage(resourceProvider))
                        return@launch
                    }
                    val tracks = if (!isAlbum && detail.trackIds.size > detail.tracks.size) {
                        playlistRepository.loadAllTracks(detail).first().getOrElse { detail.tracks }
                    } else {
                        detail.tracks
                    }
                    if (tracks.isEmpty()) {
                        val libStrings = AppI18n.current.library
                        _toastEvent.emit(
                            if (isAlbum) libStrings.toastNoPlayableAlbumTracks
                            else libStrings.toastNoPlayablePlaylistTracks
                        )
                        return@launch
                    }
                    val queueItems = tracks.map { QueueItem(it.id, it.name, it.ar.joinToString("/") { ar -> ar.name }, it.al.picUrl) }
                    val kind = if (isAlbum) PlaySource.Kind.ALBUM else PlaySource.Kind.PLAYLIST
                    playerManager.playQueue(queueItems, 0, detail.name, PlaySource(kind, detail.id, detail.name, detail.coverImgUrl))
                }
                LibraryItemType.ARTIST -> {
                    artistRepository.getArtistTopSongs(id).first().onSuccess { songs ->
                        if (songs.isEmpty()) {
                            _toastEvent.emit(AppI18n.current.library.toastArtistNoHotTracks)
                            return@launch
                        }
                        val queueItems = songs.map { QueueItem(it.id, it.name, it.ar.joinToString("/") { ar -> ar.name }, it.al.picUrl) }
                        playerManager.playQueue(queueItems, 0, item.title)
                    }.onFailure { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                    }
                }
            }
        }
    }

    // 全部加入下一首播放
    fun addLibraryItemToPlayNext(item: LibraryItem) {
        if (item.platform == MusicPlatform.KUGOU || item.entityId == KUGOU_RECENT_PLAYLIST_ID) {
            viewModelScope.launch {
                val (queueItems, _) = resolveKugouLibraryItemQueue(item) ?: return@launch
                playerManager.addToPlayNext(queueItems)
                _toastEvent.emit(AppI18n.current.library.toastAddedToPlayNext)
            }
            return
        }
        val id = item.id.toLongOrNull()
        if (id == null) {
            viewModelScope.launch { _toastEvent.emit(AppI18n.current.library.toastIncompletePlayNextInfo) }
            return
        }
        viewModelScope.launch {
            when (item.type) {
                LibraryItemType.PLAYLIST, LibraryItemType.ALBUM -> {
                    val isAlbum = item.type == LibraryItemType.ALBUM
                    val detailFlow = if (isAlbum) playlistRepository.getAlbumDetail(id) else playlistRepository.getPlaylistDetail(id)
                    val detail = detailFlow.first().getOrElse {
                        _toastEvent.emit(it.toUserMessage(resourceProvider))
                        return@launch
                    }
                    val tracks = if (!isAlbum && detail.trackIds.size > detail.tracks.size) {
                        playlistRepository.loadAllTracks(detail).first().getOrElse { detail.tracks }
                    } else {
                        detail.tracks
                    }
                    if (tracks.isEmpty()) {
                        val libStrings = AppI18n.current.library
                        _toastEvent.emit(
                            if (isAlbum) libStrings.toastNoPlayableAlbumTracks
                            else libStrings.toastNoPlayablePlaylistTracks
                        )
                        return@launch
                    }
                    val queueItems = tracks.map { QueueItem(it.id, it.name, it.ar.joinToString("/") { ar -> ar.name }, it.al.picUrl) }
                    playerManager.addToPlayNext(queueItems)
                    _toastEvent.emit(AppI18n.current.library.toastAddedToPlayNext)
                }
                LibraryItemType.ARTIST -> {
                    artistRepository.getArtistTopSongs(id).first().onSuccess { songs ->
                        if (songs.isEmpty()) {
                            _toastEvent.emit(AppI18n.current.library.toastArtistNoHotTracks)
                            return@launch
                        }
                        val queueItems = songs.map { QueueItem(it.id, it.name, it.ar.joinToString("/") { ar -> ar.name }, it.al.picUrl) }
                        playerManager.addToPlayNext(queueItems)
                        _toastEvent.emit(AppI18n.current.library.toastAddedToPlayNext)
                    }.onFailure { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                    }
                }
            }
        }
    }

    private suspend fun resolveKugouLibraryItemQueue(item: LibraryItem): Pair<List<QueueItem>, PlaySource?>? {
        val enabled = settingsPreferences?.kugouPlatformEnabled?.first() ?: true
        if (!enabled) {
            _toastEvent.emit(AppI18n.current.search.kugouDisabledError)
            return null
        }
        if (item.entityId == KUGOU_RECENT_PLAYLIST_ID) {
            val router = platformLibraryRouter ?: return null
            val account = kugouAccount.value ?: userPreferences.activeAccountOf(MusicPlatform.KUGOU).first()
            if (account == null) {
                _toastEvent.emit(AppI18n.current.home.toastLoginKugouFirst)
                return null
            }
            val records = router.getUserRecord(account.accountId, 0).first().getOrElse {
                _toastEvent.emit(it.toUserMessage(resourceProvider))
                return null
            }
            if (records.isEmpty()) {
                _toastEvent.emit(AppI18n.current.library.toastNoRecentPlays)
                return null
            }
            val queueItems = records.map { QueueItem.fromUnified(it.track) }
            return queueItems to null
        }
        when (item.type) {
            LibraryItemType.PLAYLIST -> {
                val pid = PlaylistId.parseOrNull(item.entityId) ?: return null
                val router = platformPlaylistRouter ?: return null
                val detail = router.getPlaylistDetail(pid).first().getOrElse {
                    _toastEvent.emit(it.toUserMessage(resourceProvider))
                    return null
                }
                val tracks = if (detail.trackIds.size > detail.tracks.size) {
                    router.loadAllTracks(detail).first().getOrElse { detail.tracks }
                } else {
                    detail.tracks
                }
                if (tracks.isEmpty()) {
                    _toastEvent.emit(AppI18n.current.library.toastNoPlayablePlaylistTracks)
                    return null
                }
                val queueItems = tracks.map { QueueItem.fromUnified(it) }
                val source = PlaySource(
                    PlaySource.Kind.PLAYLIST,
                    pid.toDeterministicLegacyId(),
                    detail.name,
                    detail.coverUrl,
                    platform = pid.platform,
                    rawId = pid.rawId
                )
                return queueItems to source
            }
            LibraryItemType.ARTIST -> {
                val aid = ArtistId.parseOrNull(item.entityId) ?: return null
                val router = platformArtistRouter ?: return null
                val songs = router.getArtistTopSongs(aid).first().getOrElse {
                    _toastEvent.emit(it.toUserMessage(resourceProvider))
                    return null
                }
                if (songs.isEmpty()) {
                    _toastEvent.emit(AppI18n.current.library.toastArtistNoHotTracks)
                    return null
                }
                return songs.map { QueueItem.fromUnified(it) } to null
            }
            LibraryItemType.ALBUM -> {
                _toastEvent.emit(AppI18n.current.library.toastPlatformPlayAlbumUnsupported)
                return null
            }
        }
    }

    // 更新自建歌单信息
    fun updatePlaylistInfo(
        id: Long,
        originalName: String,
        newName: String,
        originalDesc: String?,
        newDesc: String,
        coverBytes: ByteArray?,
        onComplete: (Boolean) -> Unit
    ) {
        val nameChanged = newName.isNotBlank() && newName != originalName
        val descChanged = newDesc != (originalDesc ?: "")

        if (!nameChanged && !descChanged && coverBytes == null) {
            onComplete(true)
            return
        }

        viewModelScope.launch {
            try {
                if (coverBytes != null) {
                    val newCoverUrl = updatePlaylistCoverUseCase(id, coverBytes).getOrElse { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                        onComplete(false)
                        return@launch
                    }
                    externalStore.markCustomCover(PlaylistId.netease(id), newCoverUrl)
                    rawNeteaseMeta[id.toString()]?.let { existing ->
                        rawNeteaseMeta = rawNeteaseMeta + (id.toString() to existing.copy(coverUrl = newCoverUrl))
                    }
                    applyFilterAndSort()
                    playlistMutationBus.emit(PlaylistMutationEvent.CoverUpdated(id, newCoverUrl))
                    if (!nameChanged && !descChanged) {
                        _toastEvent.emit(AppI18n.current.library.toastCoverUpdated)
                        onComplete(true)
                        return@launch
                    }
                }

                val nameDeferred = if (nameChanged) {
                    async { playlistRepository.renamePlaylist(id, newName).first() }
                } else null

                val descDeferred = if (descChanged) {
                    async { playlistRepository.updateDescription(id, newDesc).first() }
                } else null

                val nameResult = nameDeferred?.await()
                val descResult = descDeferred?.await()

                val nameFailed = nameResult?.isFailure == true
                val descFailed = descResult?.isFailure == true

                val libStrings = AppI18n.current.library
                when {
                    nameFailed && descFailed -> {
                        _toastEvent.emit(libStrings.toastUpdateNameAndDescFailed)
                        onComplete(false)
                    }
                    nameFailed -> {
                        descResult?.getOrNull()?.let { playlistMutationBus.emit(PlaylistMutationEvent.DescriptionUpdated(id, newDesc)) }
                        _toastEvent.emit(libStrings.toastUpdateNameFailed)
                        onComplete(false)
                    }
                    descFailed -> {
                        nameResult?.getOrNull()?.let { playlistMutationBus.emit(PlaylistMutationEvent.Renamed(id, newName)) }
                        _toastEvent.emit(libStrings.toastUpdateDescFailed)
                        onComplete(false)
                    }
                    else -> {
                        if (nameChanged) playlistMutationBus.emit(PlaylistMutationEvent.Renamed(id, newName))
                        if (descChanged) playlistMutationBus.emit(PlaylistMutationEvent.DescriptionUpdated(id, newDesc))
                        _toastEvent.emit(libStrings.toastPlaylistInfoUpdated)
                        onComplete(true)
                    }
                }
            } catch (e: Exception) {
                _toastEvent.emit(e.toUserMessage(resourceProvider))
                onComplete(false)
            }
        }
    }

    fun updatePlaylistInfoByEntity(
        entityId: String,
        originalName: String,
        newName: String,
        originalDesc: String?,
        newDesc: String,
        coverBytes: ByteArray?,
        onComplete: (Boolean) -> Unit
    ) {
        val legacyId = entityId.toLongOrNull()
        if (legacyId != null) {
            updatePlaylistInfo(legacyId, originalName, newName, originalDesc, newDesc, coverBytes, onComplete)
            return
        }
        val pid = PlaylistId.parseOrNull(entityId)
        val router = platformPlaylistRouter
        if (pid == null || router == null) {
            onComplete(false)
            return
        }
        val nameChanged = newName.isNotBlank() && newName != originalName
        val descChanged = newDesc != (originalDesc ?: "")
        if (!nameChanged && !descChanged && coverBytes == null) {
            onComplete(true)
            return
        }
        viewModelScope.launch {
            try {
                if (coverBytes != null) {
                    val newCoverUrl = router.updatePlaylistCover(pid, coverBytes).first().getOrElse { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                        onComplete(false)
                        return@launch
                    }
                    externalStore.markCustomCover(pid, newCoverUrl)
                    listStore.updatePlaylistMetadataIfPresent(pid, coverUrl = newCoverUrl, hasCustomCover = true)
                    playlistMutationBus.emit(PlaylistMutationEvent.CoverUpdated(0L, newCoverUrl, entityId = pid))
                }
                if (nameChanged) {
                    router.renamePlaylist(pid, newName).first().getOrElse { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                        onComplete(false)
                        return@launch
                    }
                    listStore.updatePlaylistMetadataIfPresent(pid, name = newName)
                    playlistMutationBus.emit(PlaylistMutationEvent.Renamed(0L, newName, entityId = pid))
                }
                if (descChanged) {
                    router.updateDescription(pid, newDesc).first().getOrElse { e ->
                        _toastEvent.emit(e.toUserMessage(resourceProvider))
                        onComplete(false)
                        return@launch
                    }
                    playlistMutationBus.emit(PlaylistMutationEvent.DescriptionUpdated(0L, newDesc, entityId = pid))
                }
                _toastEvent.emit(AppI18n.current.library.toastPlaylistInfoUpdated)
                onComplete(true)
            } catch (e: Exception) {
                _toastEvent.emit(e.toUserMessage(resourceProvider))
                onComplete(false)
            }
        }
    }
}
