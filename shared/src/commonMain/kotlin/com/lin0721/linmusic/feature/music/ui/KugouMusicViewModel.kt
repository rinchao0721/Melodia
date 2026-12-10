package com.lin0721.linmusic.feature.music.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.kugou.runCatchingCancellable
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRepository
import com.lin0721.linmusic.core.platform.repository.UnifiedPlaylistTag
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.MusicPlatform
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface KugouMusicUiState {
    data object Loading : KugouMusicUiState
    data object Empty : KugouMusicUiState
    data object Disabled : KugouMusicUiState
    data class Error(val message: String) : KugouMusicUiState
    data class Success(
        val categories: List<UnifiedPlaylistTag>,
        val selectedCategoryId: Int
    ) : KugouMusicUiState
}

// 酷狗首页「音乐」标签页 ViewModel：仅负责一级/二级歌单分类与当前选中一级分类
class KugouMusicViewModel(
    private val discoverRepository: PlatformDiscoverRepository,
    private val userPreferences: UserPreferences,
    private val resourceProvider: ResourceProvider,
    private val settingsPreferences: SettingsPreferences? = null,
    private val kugouEnabledFlow: Flow<Boolean>? = settingsPreferences?.kugouPlatformEnabled
) : ViewModel() {

    private val _uiState = MutableStateFlow<KugouMusicUiState>(KugouMusicUiState.Loading)
    val uiState: StateFlow<KugouMusicUiState> = _uiState.asStateFlow()

    private var hasActivated = false
    private var accountInitialized = false
    private var lastAccountId: AccountId? = null
    private var categoriesJob: Job? = null

    init {
        viewModelScope.launch {
            userPreferences.activeAccountOf(MusicPlatform.KUGOU).collect { account ->
                val currentId = account?.accountId
                if (!accountInitialized) {
                    accountInitialized = true
                    lastAccountId = currentId
                } else if (currentId != lastAccountId) {
                    lastAccountId = currentId
                    if (hasActivated) {
                        loadCategories()
                    }
                }
            }
        }
        kugouEnabledFlow?.let { flow ->
            viewModelScope.launch {
                flow.collect { enabled ->
                    if (!enabled) {
                        categoriesJob?.cancel()
                        _uiState.value = KugouMusicUiState.Disabled
                    } else if (_uiState.value is KugouMusicUiState.Disabled && hasActivated) {
                        loadCategories()
                    }
                }
            }
        }
    }

    // 切到酷狗「音乐」标签时才触发首屏加载，已加载成功或加载中直接复用
    fun loadIfNeeded() {
        hasActivated = true
        if (_uiState.value is KugouMusicUiState.Success || categoriesJob?.isActive == true) return
        loadCategories()
    }

    fun loadCategories() {
        hasActivated = true
        categoriesJob?.cancel()
        _uiState.value = KugouMusicUiState.Loading

        categoriesJob = viewModelScope.launch {
            if (!isKugouEnabled()) {
                _uiState.value = KugouMusicUiState.Disabled
                return@launch
            }
            val result = runCatchingCancellable {
                discoverRepository.getPlaylistTags(MusicPlatform.KUGOU).first().getOrThrow()
            }
            result.fold(
                onSuccess = { categories ->
                    if (categories.isEmpty()) {
                        _uiState.value = KugouMusicUiState.Empty
                        return@fold
                    }
                    _uiState.value = KugouMusicUiState.Success(
                        categories = categories,
                        selectedCategoryId = categories.first().id
                    )
                },
                onFailure = { error ->
                    _uiState.value = KugouMusicUiState.Error(error.toUserMessage(resourceProvider))
                }
            )
        }
    }

    fun selectCategory(categoryId: Int) {
        val current = _uiState.value as? KugouMusicUiState.Success ?: return
        if (current.selectedCategoryId == categoryId) return
        if (current.categories.none { it.id == categoryId }) return
        _uiState.value = current.copy(selectedCategoryId = categoryId)
    }

    private suspend fun isKugouEnabled(): Boolean =
        kugouEnabledFlow?.first() ?: true
}
