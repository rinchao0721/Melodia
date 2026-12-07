package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 网易云与酷狗登录弹窗及认证状态机文案
@Immutable
interface AuthUiStrings {
    val loginTitle: String
    val addAccountTitle: String
    val loginSubtitle: String
    val addAccountSubtitle: String
    val webLoginOption: String
    val qrLoginOption: String
    val cookieLoginOption: String
    val qrLoginTitle: String
    val qrCodeDesc: String
    val qrGenerating: String
    val qrWaitingScanNetease: String
    val qrWaitingConfirm: String
    val qrExpired: String
    val qrTapToRefresh: String
    val cookieLoginTitle: String
    val cookiePasteLabel: String
    val cookieFormatError: String
    val confirmLoginButton: String
    val webViewLoginTitle: String
    val qrGenerateFailedRetry: String
    val networkErrorRetry: String
    val loginSuccessNoSessionRetry: String

    val kugouTabQr: String
    val kugouTabPhone: String
    val kugouLoginTitle: String
    val kugouAddAccountTitle: String
    val kugouSessionIsolationHint: String
    val kugouQrCodeDesc: String
    val kugouTapRefreshQr: String
    val kugouQrGenerating: String
    val kugouQrWaitingScan: String
    val kugouQrConfirmingFallback: String
    val kugouQrExpiredRefresh: String
    val kugouRetryGetQr: String
    val kugouPhonePlaceholder: String
    val kugouSmsCodePlaceholder: String
    val kugouSendingCaptcha: String
    val kugouGetCaptcha: String
    val kugouCaptchaSentHint: String
    val kugouSwitchToQrButton: String
    val kugouLoginButton: String
    val kugouQrRiskRetry: String
    val kugouQrEmptyRetry: String
    val kugouRiskUseQr: String
    val kugouQrLoginFailedRetry: String
    val kugouInvalidMobileError: String
    val kugouSendCaptchaFailedRetry: String
    val kugouInvalidMobileOrCodeError: String
    val kugouPhoneLoginFailedRetry: String
    val networkCheckAndRetry: String

    fun qrScanAbnormal(code: Int): String
    fun kugouQrConfirmingWithName(name: String): String
    fun kugouQrSuccess(name: String): String
}
