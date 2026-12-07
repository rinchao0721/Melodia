package com.lin0721.linmusic.core.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.strings.AuthUiStrings
import com.lin0721.linmusic.core.log.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "LoginViewModel"
private const val QR_LOGIN_URL_PREFIX = "https://music.163.com/login?codekey="
private const val POLL_INTERVAL_MS = 2500L
private const val QR_SIZE_PX = 480
private const val MAX_CONSECUTIVE_POLL_FAILURES = 5

sealed interface QrLoginState {
    data object Idle : QrLoginState
    data object Loading : QrLoginState
    // 二维码点阵，由界面层按平台转成图片
    data class WaitingScan(val qrMatrix: BitMatrix) : QrLoginState
    data class WaitingConfirm(val qrMatrix: BitMatrix) : QrLoginState
    data object Expired : QrLoginState
    data class Error(val message: String) : QrLoginState
}

// 登录弹窗内的二维码轮询状态机与 Cookie 提交校验，供 LoginBottomSheet 消费
class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _qrState = MutableStateFlow<QrLoginState>(QrLoginState.Idle)
    val qrState: StateFlow<QrLoginState> = _qrState.asStateFlow()

    private var pollJob: Job? = null
    private var i18nJob: Job? = null
    private var qrErrorBuilder: ((AuthUiStrings) -> String)? = null

    private fun ensureI18nObserver() {
        if (i18nJob?.isActive == true) return
        i18nJob = viewModelScope.launch(Dispatchers.Unconfined) {
            AppI18n.stringsFlow.drop(1).collect { strings ->
                val builder = qrErrorBuilder ?: return@collect
                if (_qrState.value is QrLoginState.Error) {
                    _qrState.value = QrLoginState.Error(builder(strings.auth))
                }
            }
        }
    }

    private fun setQrError(builder: (AuthUiStrings) -> String) {
        qrErrorBuilder = builder
        _qrState.value = QrLoginState.Error(builder(AppI18n.current.auth))
    }

    // 开始二维码登录：取 key → 本地生成二维码 → 轮询扫码状态
    fun startQrLogin(onLoginSuccess: (String) -> Unit) {
        ensureI18nObserver()
        stopQrPolling()
        qrErrorBuilder = null
        _qrState.value = QrLoginState.Loading
        viewModelScope.launch {
            val key = authRepository.getQrKey().first().getOrNull()?.unikey
            if (key.isNullOrEmpty()) {
                setQrError { it.qrGenerateFailedRetry }
                return@launch
            }
            val matrix = try {
                withContext(Dispatchers.Default) { generateQrMatrix(QR_LOGIN_URL_PREFIX + key) }
            } catch (e: Exception) {
                AppLogger.e(TAG, "二维码点阵生成失败", e)
                setQrError { it.qrGenerateFailedRetry }
                return@launch
            }
            _qrState.value = QrLoginState.WaitingScan(matrix)
            pollQrStatus(key, matrix, onLoginSuccess)
        }
    }

    private fun pollQrStatus(key: String, matrix: BitMatrix, onLoginSuccess: (String) -> Unit) {
        pollJob = viewModelScope.launch {
            var consecutiveFailures = 0
            while (true) {
                delay(POLL_INTERVAL_MS)
                val response = authRepository.checkQrStatus(key).first().getOrNull()
                if (response == null) {
                    consecutiveFailures++
                    if (consecutiveFailures >= MAX_CONSECUTIVE_POLL_FAILURES) {
                        setQrError { it.networkErrorRetry }
                        return@launch
                    }
                    continue
                }
                consecutiveFailures = 0
                when (response.code) {
                    800 -> {
                        qrErrorBuilder = null
                        _qrState.value = QrLoginState.Expired
                        return@launch
                    }
                    801 -> {
                        qrErrorBuilder = null
                        _qrState.value = QrLoginState.WaitingScan(matrix)
                    }
                    802 -> {
                        qrErrorBuilder = null
                        _qrState.value = QrLoginState.WaitingConfirm(matrix)
                    }
                    803 -> {
                        val cookies = response.cookies
                        if (cookies.isNullOrEmpty()) {
                            AppLogger.e(TAG, "二维码登录返回 803 但未解析到 Set-Cookie")
                            setQrError { it.loginSuccessNoSessionRetry }
                        } else {
                            qrErrorBuilder = null
                            onLoginSuccess(cookies)
                        }
                        return@launch
                    }
                    else -> {
                        val serverMsg = response.message?.takeIf { it.isNotBlank() }
                        val logMsg = serverMsg ?: AppI18n.current.auth.qrScanAbnormal(response.code)
                        AppLogger.w(TAG, "二维码轮询异常响应: code=${response.code}, message=$logMsg")
                        if (serverMsg != null) {
                            qrErrorBuilder = null
                            _qrState.value = QrLoginState.Error(serverMsg)
                        } else {
                            setQrError { it.qrScanAbnormal(response.code) }
                        }
                        return@launch
                    }
                }
            }
        }
    }

    fun stopQrPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    // 弹窗关闭/切换登录方式时重置，避免下次打开残留上一次的二维码画面
    fun resetQrState() {
        stopQrPolling()
        qrErrorBuilder = null
        _qrState.value = QrLoginState.Idle
    }

    // Cookie 登录：支持粘贴完整 Cookie 字符串，也支持只粘贴裸 MUSIC_U 值——
    // 浏览器里 MUSIC_U 是 HttpOnly，Cookie 编辑类工具通常只能单独复制到它的 Value，不含字段名和分号分隔的其他字段
    fun submitCookieLogin(rawCookie: String, onLoginSuccess: (String) -> Unit): Boolean {
        val trimmed = rawCookie.trim()
        val cookieString = when {
            trimmed.isEmpty() -> return false
            trimmed.contains("MUSIC_U=") -> trimmed
            !trimmed.contains("=") && !trimmed.contains(";") && !trimmed.contains(" ") -> "MUSIC_U=$trimmed"
            else -> return false
        }
        onLoginSuccess(cookieString)
        return true
    }

    private fun generateQrMatrix(content: String): BitMatrix =
        MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, QR_SIZE_PX, QR_SIZE_PX)

    override fun onCleared() {
        stopQrPolling()
        i18nJob?.cancel()
        i18nJob = null
        super.onCleared()
    }
}
