package com.lin0721.linmusic.feature.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.PlatformAuthProvider
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.MelodiaStrings
import com.lin0721.linmusic.core.kugou.runCatchingCancellable
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.repository.PlatformLibraryRepository
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.source.MusicPlatform
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class KugouProfileUserInfo(
    val accountId: AccountId,
    val nickname: String,
    val avatarUrl: String,
    val vipLabel: String = "",
    val signature: String = ""
)

sealed interface KugouProfileUiState {
    data object Loading : KugouProfileUiState
    data object NoAccount : KugouProfileUiState
    data class Success(
        val userInfo: KugouProfileUserInfo,
        val playlists: List<UnifiedUserPlaylist>
    ) : KugouProfileUiState

    data class Error(val message: String) : KugouProfileUiState
}

class KugouProfileViewModel(
    private val userPreferences: UserPreferences,
    private val kugouAuthProvider: PlatformAuthProvider,
    private val platformLibraryRepository: PlatformLibraryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<KugouProfileUiState>(KugouProfileUiState.Loading)
    val uiState: StateFlow<KugouProfileUiState> = _uiState.asStateFlow()

    private var activeAccount: StoredAccount? = null
    private var loadJob: Job? = null
    private var errorResolver: ((MelodiaStrings) -> String)? = null

    init {
        viewModelScope.launch {
            AppI18n.stringsFlow.collect { strings ->
                errorResolver?.let { resolver ->
                    if (_uiState.value is KugouProfileUiState.Error) {
                        _uiState.value = KugouProfileUiState.Error(resolver(strings))
                    }
                }
            }
        }
        viewModelScope.launch {
            userPreferences.activeAccountOf(MusicPlatform.KUGOU).collect { account ->
                val previousId = activeAccount?.accountId
                activeAccount = account
                if (account == null) {
                    loadJob?.cancel()
                    loadJob = null
                    errorResolver = null
                    _uiState.value = KugouProfileUiState.NoAccount
                } else if (previousId != account.accountId || _uiState.value is KugouProfileUiState.NoAccount) {
                    loadForAccount(account)
                }
            }
        }
    }

    fun retry() {
        val account = activeAccount ?: return
        loadForAccount(account)
    }

    private fun loadForAccount(account: StoredAccount) {
        loadJob?.cancel()
        errorResolver = null
        _uiState.value = KugouProfileUiState.Loading
        val targetId = account.accountId
        loadJob = viewModelScope.launch {
            val (detailResult, playlistsResult) = coroutineScope {
                val detailDeferred = async {
                    runCatchingCancellable { kugouAuthProvider.fetchUserDetail(account) }
                        .getOrElse { Result.failure(it) }
                }
                val playlistsDeferred = async {
                    runCatchingCancellable {
                        platformLibraryRepository.getUserPlaylists(targetId).first()
                    }.getOrElse { Result.failure(it) }
                }
                detailDeferred.await() to playlistsDeferred.await()
            }

            currentCoroutineContext().ensureActive()
            // 切号后丢弃已过期的旧账号响应
            if (activeAccount?.accountId != targetId) return@launch

            playlistsResult.onSuccess { playlists ->
                val detail = detailResult.getOrNull()
                val userInfo = KugouProfileUserInfo(
                    accountId = detail?.accountId ?: targetId,
                    nickname = detail?.nickname?.takeIf { it.isNotBlank() }
                        ?: account.nickname.ifBlank { account.effectivePlatformUid },
                    avatarUrl = detail?.avatarUrl?.takeIf { it.isNotBlank() } ?: account.avatarUrl,
                    vipLabel = detail?.vipLabel?.takeIf { it.isNotBlank() } ?: account.vipLabel,
                    signature = detail?.extra?.get("signature").orEmpty()
                )
                errorResolver = null
                _uiState.value = KugouProfileUiState.Success(
                    userInfo = userInfo,
                    playlists = playlists
                )
            }.onFailure { error ->
                val rawMsg = error.message?.takeIf { it.isNotBlank() }
                if (rawMsg != null) {
                    errorResolver = null
                    _uiState.value = KugouProfileUiState.Error(rawMsg)
                } else {
                    val resolver: (MelodiaStrings) -> String = { it.social.profile.errorFetchProfile }
                    errorResolver = resolver
                    _uiState.value = KugouProfileUiState.Error(resolver(AppI18n.current))
                }
            }
        }
    }
}
