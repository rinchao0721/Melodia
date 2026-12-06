package com.lin0721.linmusic.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.AccountSwitcher
import com.lin0721.linmusic.core.auth.LoginSyncResult
import com.lin0721.linmusic.core.auth.SyncProfileAfterLoginUseCase
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.AppLanguage
import com.lin0721.linmusic.core.onboarding.OnboardingCoverSource
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OnboardingViewModel(
    private val userPreferences: UserPreferences,
    private val accountSwitcher: AccountSwitcher,
    private val coverSource: OnboardingCoverSource,
    private val syncProfileAfterLoginUseCase: SyncProfileAfterLoginUseCase,
    private val settingsPreferences: SettingsPreferences
) : ViewModel() {

    val appLanguage: StateFlow<AppLanguage> = settingsPreferences.appLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppLanguage.SYSTEM
    )

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsPreferences.setAppLanguage(language) }
    }

    // 为空时界面退回渐变色块
    private val _covers = MutableStateFlow<List<String>>(emptyList())
    val covers: StateFlow<List<String>> = _covers.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    init {
        viewModelScope.launch { loadCovers() }
    }

    private suspend fun loadCovers() {
        val covers = coverSource.load()
        if (covers.isNotEmpty()) _covers.value = covers
    }

    fun enterLocalMode() {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                accountSwitcher.enterLocalMode()
                userPreferences.setOnboardingCompleted()
            } finally {
                _busy.value = false
            }
        }
    }

    fun onNeteaseLoginCookies(cookies: String) {
        _busy.value = true
        viewModelScope.launch {
            try {
                when (syncProfileAfterLoginUseCase.syncAccount(cookies)) {
                    is LoginSyncResult.Success -> userPreferences.setOnboardingCompleted()
                    LoginSyncResult.LimitReached -> _toastEvent.emit(
                        AppI18n.current.common.onboardingAccountLimitReached(UserPreferences.MAX_ACCOUNTS)
                    )
                    LoginSyncResult.Failed -> _toastEvent.emit(AppI18n.current.common.onboardingLoginFailed)
                }
            } finally {
                _busy.value = false
            }
        }
    }

    // 酷狗登录弹层内部已完成写库与平台切换
    fun onKugouLoggedIn() {
        viewModelScope.launch { userPreferences.setOnboardingCompleted() }
    }
}
