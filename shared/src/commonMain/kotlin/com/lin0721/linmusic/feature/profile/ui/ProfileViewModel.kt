package com.lin0721.linmusic.feature.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.MelodiaStrings
import com.lin0721.linmusic.core.songquality.SongQualityCache
import com.lin0721.linmusic.feature.profile.data.ProfileRepository
import com.lin0721.linmusic.feature.profile.domain.ProfileListenRankItem
import com.lin0721.linmusic.feature.profile.domain.ProfilePlaylistInfo
import com.lin0721.linmusic.feature.profile.domain.ProfileUserInfo
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

private const val PLAYLIST_PAGE_SIZE = 20

sealed interface ProfileUiState {
    data object Loading : ProfileUiState

    data class Success(
        val userInfo: ProfileUserInfo,
        val isSelf: Boolean,
        val selectedTab: Int = 0,
        val playlists: List<ProfilePlaylistInfo> = emptyList(),
        val playlistsHasMore: Boolean = false,
        val playlistsLoadingMore: Boolean = false,
        val playlistsLoaded: Boolean = false,
        val rankSubTab: Int = 0,
        val rankItems: List<ProfileListenRankItem> = emptyList(),
        val rankLoading: Boolean = false,
        val rankLoaded: Boolean = false
    ) : ProfileUiState

    data class Error(val message: String) : ProfileUiState
}

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val userPreferences: UserPreferences,
    private val songQualityCache: SongQualityCache? = null
) : ViewModel() {

    // Koin 的 koinViewModel() 按类型缓存实例，同一个 uid 的 ViewModel 会被复用；
    // uid 不放进构造参数，改由外部 LaunchedEffect(uid) 驱动加载，避免切换用户时读到上一个人的缓存数据
    private var uid: Long = 0L

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()
    private var errorResolver: ((MelodiaStrings) -> String)? = null

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private var playlistOffset = 0

    init {
        viewModelScope.launch {
            AppI18n.stringsFlow.collect { strings ->
                errorResolver?.let { resolver ->
                    if (_uiState.value is ProfileUiState.Error) {
                        _uiState.value = ProfileUiState.Error(resolver(strings))
                    }
                }
            }
        }
    }

    // 页面重新进入组合（如从详情页返回）时复用已有数据，仅 uid 变化或加载失败时才请求
    fun loadIfNeeded(uid: Long) {
        val state = _uiState.value
        val inProgressOrLoaded = state is ProfileUiState.Loading || state is ProfileUiState.Success
        if (this.uid == uid && inProgressOrLoaded) return
        load(uid)
    }

    // 由 ProfileScreen 的 LaunchedEffect(uid) 调用，uid 变化时会重新触发
    fun load(uid: Long) {
        this.uid = uid
        loadUserProfile()
    }

    fun loadUserProfile() {
        errorResolver = null
        _uiState.value = ProfileUiState.Loading
        viewModelScope.launch {
            val primaryResult = profileRepository.getUserDetail(uid).first()
            val finalResult = if (primaryResult.isSuccess) {
                primaryResult
            } else {
                // EAPI 请求失败时走 WEAPI 兜底
                profileRepository.getUserDetailFallback(uid).first()
            }

            finalResult.onSuccess { userInfo ->
                val currentUserProfile = userPreferences.userProfile.firstOrNull()
                val isSelf = currentUserProfile?.uid == uid
                errorResolver = null
                _uiState.value = ProfileUiState.Success(
                    userInfo = userInfo,
                    isSelf = isSelf
                )
                loadPlaylistsIfNeeded()
            }.onFailure { error ->
                val rawMsg = error.message
                if (rawMsg != null) {
                    errorResolver = null
                    _uiState.value = ProfileUiState.Error(rawMsg)
                } else {
                    val resolver: (MelodiaStrings) -> String = { it.social.profile.errorFetchProfile }
                    errorResolver = resolver
                    _uiState.value = ProfileUiState.Error(resolver(AppI18n.current))
                }
            }
        }
    }

    fun retry() {
        loadUserProfile()
    }

    fun selectTab(tabIndex: Int) {
        val state = _uiState.value as? ProfileUiState.Success ?: return
        if (state.selectedTab == tabIndex) return
        _uiState.value = state.copy(selectedTab = tabIndex)
        when (tabIndex) {
            0 -> loadPlaylistsIfNeeded()
            1 -> loadListeningRankIfNeeded()
        }
    }

    fun loadPlaylistsIfNeeded() {
        val state = _uiState.value as? ProfileUiState.Success ?: return
        if (state.playlistsLoaded) return
        playlistOffset = 0
        // 首次拉取也要标 loading
        _uiState.value = state.copy(playlistsLoadingMore = true)
        viewModelScope.launch {
            profileRepository.getUserPlaylists(uid, offset = 0, limit = PLAYLIST_PAGE_SIZE)
                .first()
                .onSuccess { page ->
                    playlistOffset = page.playlists.size
                    val latest = _uiState.value as? ProfileUiState.Success ?: return@onSuccess
                    _uiState.value = latest.copy(
                        playlists = page.playlists,
                        playlistsHasMore = page.hasMore,
                        playlistsLoaded = true,
                        playlistsLoadingMore = false
                    )
                }
                .onFailure { error ->
                    _toastEvent.emit(error.message ?: AppI18n.current.social.profile.toastLoadPlaylistsFailed)
                    val latest = _uiState.value as? ProfileUiState.Success ?: return@onFailure
                    _uiState.value = latest.copy(playlistsLoaded = true, playlistsLoadingMore = false)
                }
        }
    }

    fun loadMorePlaylists() {
        val state = _uiState.value as? ProfileUiState.Success ?: return
        if (!state.playlistsHasMore || state.playlistsLoadingMore) return
        _uiState.value = state.copy(playlistsLoadingMore = true)
        viewModelScope.launch {
            profileRepository.getUserPlaylists(uid, offset = playlistOffset, limit = PLAYLIST_PAGE_SIZE)
                .first()
                .onSuccess { page ->
                    playlistOffset += page.playlists.size
                    val latest = _uiState.value as? ProfileUiState.Success ?: return@onSuccess
                    _uiState.value = latest.copy(
                        playlists = latest.playlists + page.playlists,
                        playlistsHasMore = page.hasMore,
                        playlistsLoadingMore = false
                    )
                }
                .onFailure { error ->
                    _toastEvent.emit(error.message ?: AppI18n.current.social.profile.toastLoadMorePlaylistsFailed)
                    val latest = _uiState.value as? ProfileUiState.Success ?: return@onFailure
                    _uiState.value = latest.copy(playlistsLoadingMore = false)
                }
        }
    }

    fun selectRankSubTab(subTab: Int) {
        val state = _uiState.value as? ProfileUiState.Success ?: return
        if (state.rankSubTab == subTab && state.rankLoaded) return
        _uiState.value = state.copy(rankSubTab = subTab)
        loadListeningRank(subTab)
    }

    fun loadListeningRankIfNeeded() {
        val state = _uiState.value as? ProfileUiState.Success ?: return
        if (state.rankLoaded) return
        loadListeningRank(state.rankSubTab)
    }

    private fun loadListeningRank(type: Int) {
        val state = _uiState.value as? ProfileUiState.Success ?: return
        _uiState.value = state.copy(rankLoading = true)
        viewModelScope.launch {
            profileRepository.getUserListeningRank(uid, type = type)
                .first()
                .onSuccess { items ->
                    val missingIds = items.asSequence()
                        .filter { it.maxBrLevel.isNullOrBlank() }
                        .map { it.songId }
                        .toList()
                    if (missingIds.isNotEmpty()) songQualityCache?.prefetchIds(missingIds)
                    val latest = _uiState.value as? ProfileUiState.Success ?: return@onSuccess
                    _uiState.value = latest.copy(
                        rankItems = items,
                        rankLoading = false,
                        rankLoaded = true
                    )
                }
                .onFailure { error ->
                    _toastEvent.emit(error.message ?: AppI18n.current.social.profile.toastLoadListenRankFailed)
                    val latest = _uiState.value as? ProfileUiState.Success ?: return@onFailure
                    _uiState.value = latest.copy(
                        rankLoading = false,
                        rankLoaded = true
                    )
                }
        }
    }

    fun toggleFollow() {
        val state = _uiState.value as? ProfileUiState.Success ?: return
        val currentFollowed = state.userInfo.isFollowedByMe
        val targetFollowed = !currentFollowed
        viewModelScope.launch {
            val request = if (targetFollowed) {
                profileRepository.followUser(uid)
            } else {
                profileRepository.unfollowUser(uid)
            }

            request.first()
                .onSuccess {
                    val latest = _uiState.value as? ProfileUiState.Success ?: return@onSuccess
                    val newFollowedsCount = if (targetFollowed) {
                        latest.userInfo.followedsCount + 1
                    } else {
                        (latest.userInfo.followedsCount - 1).coerceAtLeast(0)
                    }
                    val updatedUserInfo = latest.userInfo.copy(
                        isFollowedByMe = targetFollowed,
                        followedsCount = newFollowedsCount
                    )
                    _uiState.value = latest.copy(userInfo = updatedUserInfo)
                    val s = AppI18n.current.social.profile
                    _toastEvent.emit(if (targetFollowed) s.toastFollowSuccess else s.toastUnfollowSuccess)
                }
                .onFailure { error ->
                    val s = AppI18n.current.social.profile
                    val defaultMsg = if (targetFollowed) s.toastFollowFailed else s.toastUnfollowFailed
                    _toastEvent.emit(error.message ?: defaultMsg)
                }
        }
    }
}
