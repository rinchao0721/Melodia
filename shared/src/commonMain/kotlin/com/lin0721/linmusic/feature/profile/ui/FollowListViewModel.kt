package com.lin0721.linmusic.feature.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.MelodiaStrings
import com.lin0721.linmusic.feature.profile.data.ProfileRepository
import com.lin0721.linmusic.feature.profile.domain.ProfileFollowUserItem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

private const val PAGE_SIZE = 30

@Serializable
enum class FollowListMode {
    FOLLOWS,
    FOLLOWEDS
}

sealed interface FollowListUiState {
    data object Loading : FollowListUiState

    data class Success(
        val users: List<ProfileFollowUserItem>,
        val hasMore: Boolean,
        val isLoadingMore: Boolean = false
    ) : FollowListUiState

    data class Error(val message: String) : FollowListUiState
}

class FollowListViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    // 同 ProfileViewModel：uid/mode 不放进构造参数，避免 koinViewModel() 缓存实例导致
    private var uid: Long = 0L
    private var mode: FollowListMode = FollowListMode.FOLLOWS

    private val _uiState = MutableStateFlow<FollowListUiState>(FollowListUiState.Loading)
    val uiState: StateFlow<FollowListUiState> = _uiState.asStateFlow()
    private var errorResolver: ((MelodiaStrings) -> String)? = null

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private var offset = 0

    init {
        viewModelScope.launch {
            AppI18n.stringsFlow.collect { strings ->
                errorResolver?.let { resolver ->
                    if (_uiState.value is FollowListUiState.Error) {
                        _uiState.value = FollowListUiState.Error(resolver(strings))
                    }
                }
            }
        }
    }

    // 页面重新进入组合（如从用户主页返回）时复用已有数据，仅参数变化或加载失败时才请求
    fun loadIfNeeded(uid: Long, mode: FollowListMode) {
        val state = _uiState.value
        val inProgressOrLoaded = state is FollowListUiState.Loading || state is FollowListUiState.Success
        if (this.uid == uid && this.mode == mode && inProgressOrLoaded) return
        load(uid, mode)
    }

    // 由 FollowListScreen 的 LaunchedEffect(uid, mode) 调用
    fun load(uid: Long, mode: FollowListMode) {
        this.uid = uid
        this.mode = mode
        load()
    }

    fun load() {
        errorResolver = null
        _uiState.value = FollowListUiState.Loading
        offset = 0
        viewModelScope.launch {
            val flow = if (mode == FollowListMode.FOLLOWS) {
                profileRepository.getUserFollows(uid, offset = 0, limit = PAGE_SIZE)
            } else {
                profileRepository.getUserFolloweds(uid, offset = 0, limit = PAGE_SIZE)
            }

            flow.first()
                .onSuccess { page ->
                    offset = page.users.size
                    errorResolver = null
                    _uiState.value = FollowListUiState.Success(
                        users = page.users,
                        hasMore = page.hasMore,
                        isLoadingMore = false
                    )
                }
                .onFailure { error ->
                    val rawMsg = error.message
                    if (rawMsg != null) {
                        errorResolver = null
                        _uiState.value = FollowListUiState.Error(rawMsg)
                    } else {
                        val resolver: (MelodiaStrings) -> String = { strings ->
                            if (mode == FollowListMode.FOLLOWS) strings.social.profile.errorFetchFollows
                            else strings.social.profile.errorFetchFollowers
                        }
                        errorResolver = resolver
                        _uiState.value = FollowListUiState.Error(resolver(AppI18n.current))
                    }
                }
        }
    }

    fun retry() {
        load()
    }

    fun toggleFollow(targetUid: Long) {
        val state = _uiState.value as? FollowListUiState.Success ?: return
        val user = state.users.firstOrNull { it.uid == targetUid } ?: return
        val targetFollowed = !user.isFollowedByMe
        viewModelScope.launch {
            val request = if (targetFollowed) {
                profileRepository.followUser(targetUid)
            } else {
                profileRepository.unfollowUser(targetUid)
            }
            request.first()
                .onSuccess {
                    val latest = _uiState.value as? FollowListUiState.Success ?: return@onSuccess
                    _uiState.value = latest.copy(
                        users = latest.users.map { if (it.uid == targetUid) it.copy(isFollowedByMe = targetFollowed) else it }
                    )
                    val s = AppI18n.current.social.profile
                    _toastEvent.emit(if (targetFollowed) s.toastFollowSuccess else s.toastUnfollowSuccess)
                }
                .onFailure { error ->
                    val s = AppI18n.current.social.profile
                    _toastEvent.emit(error.message ?: if (targetFollowed) s.toastFollowFailed else s.toastUnfollowFailed)
                }
        }
    }

    fun loadMore() {
        val state = _uiState.value as? FollowListUiState.Success ?: return
        if (!state.hasMore || state.isLoadingMore) return
        _uiState.value = state.copy(isLoadingMore = true)
        viewModelScope.launch {
            val flow = if (mode == FollowListMode.FOLLOWS) {
                profileRepository.getUserFollows(uid, offset = offset, limit = PAGE_SIZE)
            } else {
                profileRepository.getUserFolloweds(uid, offset = offset, limit = PAGE_SIZE)
            }

            flow.first()
                .onSuccess { page ->
                    offset += page.users.size
                    val latest = _uiState.value as? FollowListUiState.Success ?: return@onSuccess
                    _uiState.value = latest.copy(
                        users = latest.users + page.users,
                        hasMore = page.hasMore,
                        isLoadingMore = false
                    )
                }
                .onFailure { error ->
                    _toastEvent.emit(error.message ?: AppI18n.current.social.profile.toastLoadMoreFailed)
                    val latest = _uiState.value as? FollowListUiState.Success ?: return@onFailure
                    _uiState.value = latest.copy(isLoadingMore = false)
                }
        }
    }
}
