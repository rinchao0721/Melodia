package com.lin0721.linmusic.feature.music.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.kugou.runCatchingCancellable
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.UnifiedPlaylist
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRepository
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.MusicPlatform
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface KugouCategoryPlaylistsUiState {
    data object Loading : KugouCategoryPlaylistsUiState
    data object Empty : KugouCategoryPlaylistsUiState
    data object Disabled : KugouCategoryPlaylistsUiState
    data class Error(val message: String) : KugouCategoryPlaylistsUiState
    data class Success(
        val playlists: List<UnifiedPlaylist>,
        val page: Int = 1,
        val hasMore: Boolean = false,
        val isLoadingMore: Boolean = false
    ) : KugouCategoryPlaylistsUiState
}

// 酷狗歌单二级分类详情页 ViewModel：负责该分类下的歌单分页加载、账号切换刷新与平台禁用态
class KugouCategoryPlaylistsViewModel(
    private val discoverRepository: PlatformDiscoverRepository,
    private val userPreferences: UserPreferences,
    private val resourceProvider: ResourceProvider,
    private val settingsPreferences: SettingsPreferences? = null,
    private val kugouEnabledFlow: Flow<Boolean>? = settingsPreferences?.kugouPlatformEnabled
) : ViewModel() {

    private val _uiState = MutableStateFlow<KugouCategoryPlaylistsUiState>(KugouCategoryPlaylistsUiState.Loading)
    val uiState: StateFlow<KugouCategoryPlaylistsUiState> = _uiState.asStateFlow()

    private var currentCategoryId: Int? = null
    private var accountInitialized = false
    private var lastAccountId: AccountId? = null
    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        viewModelScope.launch {
            userPreferences.activeAccountOf(MusicPlatform.KUGOU).collect { account ->
                val currentId = account?.accountId
                if (!accountInitialized) {
                    accountInitialized = true
                    lastAccountId = currentId
                } else if (currentId != lastAccountId) {
                    lastAccountId = currentId
                    currentCategoryId?.let(::fetchFirstPage)
                }
            }
        }
        kugouEnabledFlow?.let { flow ->
            viewModelScope.launch {
                flow.collect { enabled ->
                    if (!enabled) {
                        cancelAllJobs()
                        _uiState.value = KugouCategoryPlaylistsUiState.Disabled
                    } else if (_uiState.value is KugouCategoryPlaylistsUiState.Disabled) {
                        currentCategoryId?.let(::fetchFirstPage)
                    }
                }
            }
        }
    }

    fun load(categoryId: Int) {
        if (currentCategoryId == categoryId &&
            (_uiState.value is KugouCategoryPlaylistsUiState.Success ||
                _uiState.value is KugouCategoryPlaylistsUiState.Empty ||
                loadJob?.isActive == true)
        ) {
            return
        }
        currentCategoryId = categoryId
        fetchFirstPage(categoryId)
    }

    fun retry() {
        val categoryId = currentCategoryId ?: return
        fetchFirstPage(categoryId)
    }

    fun loadMore() {
        val current = _uiState.value as? KugouCategoryPlaylistsUiState.Success ?: return
        val categoryId = currentCategoryId ?: return
        if (current.isLoadingMore || !current.hasMore) return
        if (loadMoreJob?.isActive == true) return

        val nextPage = current.page + 1
        _uiState.update { state ->
            if (state is KugouCategoryPlaylistsUiState.Success) state.copy(isLoadingMore = true) else state
        }

        loadMoreJob = viewModelScope.launch {
            if (!isKugouEnabled()) {
                _uiState.value = KugouCategoryPlaylistsUiState.Disabled
                return@launch
            }
            val result = runCatchingCancellable {
                discoverRepository.getRecommendedPlaylists(
                    platform = MusicPlatform.KUGOU,
                    page = nextPage,
                    pageSize = PAGE_SIZE,
                    categoryId = categoryId
                ).first().getOrThrow()
            }
            _uiState.update { state ->
                if (state !is KugouCategoryPlaylistsUiState.Success || currentCategoryId != categoryId) {
                    return@update state
                }
                result.fold(
                    onSuccess = { pageData ->
                        val existingIds = state.playlists.asSequence().map { it.id.canonical }.toHashSet()
                        val appended = pageData.playlists.filter { existingIds.add(it.id.canonical) }
                        state.copy(
                            playlists = state.playlists + appended,
                            page = pageData.page,
                            hasMore = pageData.hasMore,
                            isLoadingMore = false
                        )
                    },
                    onFailure = {
                        // 失败后不自动重试，等待用户再次触底或刷新
                        state.copy(isLoadingMore = false)
                    }
                )
            }
        }
    }

    private fun fetchFirstPage(categoryId: Int) {
        cancelAllJobs()
        _uiState.value = KugouCategoryPlaylistsUiState.Loading

        loadJob = viewModelScope.launch {
            if (!isKugouEnabled()) {
                _uiState.value = KugouCategoryPlaylistsUiState.Disabled
                return@launch
            }
            val result = runCatchingCancellable {
                discoverRepository.getRecommendedPlaylists(
                    platform = MusicPlatform.KUGOU,
                    page = 1,
                    pageSize = PAGE_SIZE,
                    categoryId = categoryId
                ).first().getOrThrow()
            }
            if (currentCategoryId != categoryId) return@launch

            result.fold(
                onSuccess = { pageData ->
                    _uiState.value = if (pageData.playlists.isEmpty()) {
                        KugouCategoryPlaylistsUiState.Empty
                    } else {
                        KugouCategoryPlaylistsUiState.Success(
                            playlists = pageData.playlists,
                            page = pageData.page,
                            hasMore = pageData.hasMore
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.value = KugouCategoryPlaylistsUiState.Error(error.toUserMessage(resourceProvider))
                }
            )
        }
    }

    private suspend fun isKugouEnabled(): Boolean =
        kugouEnabledFlow?.first() ?: true

    private fun cancelAllJobs() {
        loadJob?.cancel()
        loadMoreJob?.cancel()
    }

    private companion object {
        const val PAGE_SIZE = 30
    }
}
