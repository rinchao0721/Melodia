package com.lin0721.linmusic.desktop.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.zxing.common.BitMatrix
import com.lin0721.linmusic.core.auth.KugouLoginViewModel
import com.lin0721.linmusic.core.auth.KugouPhoneLoginState
import com.lin0721.linmusic.core.auth.KugouQrState
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.AuthUiStrings
import com.lin0721.linmusic.core.i18n.strings.DesktopStrings
import com.lin0721.linmusic.core.ui.icons.CheckCircle
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Warning
import com.lin0721.linmusic.desktop.ui.artist.TabBar
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.DialogTextField
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import java.awt.image.BufferedImage

private enum class KugouLoginTab {
    SCAN,
    PHONE;

    fun localizedLabel(auth: AuthUiStrings): String = when (this) {
        SCAN -> auth.kugouTabQr
        PHONE -> auth.kugouTabPhone
    }
}

// 桌面端酷狗登录弹窗：支持二维码扫码与手机验证码登录，关闭或切出扫码标签自动清理轮询协程
@Composable
fun KugouLoginDialog(
    viewModel: KugouLoginViewModel,
    onLoginSuccess: (StoredAccount) -> Unit,
    onDismiss: () -> Unit,
    addAccount: Boolean = false
) {
    val auth = S.auth
    val common = S.common
    var tab by remember { mutableStateOf(KugouLoginTab.SCAN) }

    // 停留在扫码标签时启动二维码轮询，切走立即停止，防止后台空转
    LaunchedEffect(tab) {
        if (tab == KugouLoginTab.SCAN) {
            viewModel.startQrLogin(onLoginSuccess)
        } else {
            viewModel.stopQrPolling()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            viewModel.reset()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = DesktopColors.PopupSurface
        ) {
            Column(
                Modifier.width(380.dp).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (addAccount) auth.kugouAddAccountTitle else auth.kugouLoginTitle,
                    color = DesktopColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                TabBar(
                    tabs = KugouLoginTab.entries,
                    selected = tab,
                    label = { it.localizedLabel(auth) },
                    onSelect = { tab = it },
                    modifier = Modifier.padding(top = 14.dp, bottom = 18.dp),
                    small = true
                )
                when (tab) {
                    KugouLoginTab.SCAN -> KugouScanLogin(viewModel, onLoginSuccess)
                    KugouLoginTab.PHONE -> KugouPhoneLogin(
                        viewModel = viewModel,
                        onLoginSuccess = onLoginSuccess,
                        onSwitchToQr = { tab = KugouLoginTab.SCAN }
                    )
                }
                Spacer(Modifier.height(8.dp))
                DialogButton(common.cancel, onDismiss)
            }
        }
    }
}

@Composable
private fun KugouScanLogin(
    viewModel: KugouLoginViewModel,
    onLoginSuccess: (StoredAccount) -> Unit
) {
    val auth = S.auth
    val state by viewModel.qrState.collectAsState()
    Text(
        auth.kugouQrWaitingScan,
        color = DesktopColors.TextGray,
        fontSize = 13.sp,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(16.dp))
    Box(
        Modifier.size(220.dp).clip(RoundedCornerShape(12.dp)).background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        KugouQrContent(state, onRetry = { viewModel.startQrLogin(onLoginSuccess) })
    }
    Spacer(Modifier.height(16.dp))
    Text(
        text = kugouQrStatusText(state, auth, S.desktop),
        color = if (state is KugouQrState.Error) DesktopColors.AccentText else DesktopColors.TextGray,
        fontSize = 13.sp,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun KugouPhoneLogin(
    viewModel: KugouLoginViewModel,
    onLoginSuccess: (StoredAccount) -> Unit,
    onSwitchToQr: () -> Unit
) {
    val auth = S.auth
    val common = S.common
    val desktop = S.desktop
    val phoneState by viewModel.phoneState.collectAsState()
    val countdownSec by viewModel.captchaCountdownSec.collectAsState()
    var mobile by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    val isBusy = phoneState is KugouPhoneLoginState.SendingCaptcha || phoneState is KugouPhoneLoginState.Submitting

    DialogTextField(
        value = mobile,
        onValueChange = { input ->
            mobile = input.filter { it.isDigit() }
            if (phoneState is KugouPhoneLoginState.Error) viewModel.resetPhoneState()
        },
        placeholder = auth.kugouPhonePlaceholder
    )
    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DialogTextField(
            value = code,
            onValueChange = { input ->
                code = input.filter { it.isDigit() }
                if (phoneState is KugouPhoneLoginState.Error) viewModel.resetPhoneState()
            },
            placeholder = auth.kugouSmsCodePlaceholder,
            modifier = Modifier.weight(1f)
        )
        DialogButton(
            text = if (countdownSec > 0) "${countdownSec}s" else auth.kugouGetCaptcha,
            onClick = { viewModel.sendPhoneCaptcha(mobile) },
            enabled = !isBusy && countdownSec == 0 && mobile.isNotBlank(),
            loading = phoneState is KugouPhoneLoginState.SendingCaptcha
        )
    }

    Spacer(Modifier.height(10.dp))
    val hintText = when (val s = phoneState) {
        KugouPhoneLoginState.Idle -> ""
        KugouPhoneLoginState.SendingCaptcha -> auth.kugouSendingCaptcha
        KugouPhoneLoginState.CaptchaSent -> auth.kugouCaptchaSentHint
        KugouPhoneLoginState.Submitting -> common.loading
        is KugouPhoneLoginState.Success -> desktop.kugouPhoneSyncingProfile
        is KugouPhoneLoginState.Error -> s.message
    }
    Text(
        text = hintText,
        color = if (phoneState is KugouPhoneLoginState.Error) DesktopColors.AccentText else DesktopColors.TextGray,
        fontSize = 12.sp,
        modifier = Modifier.fillMaxWidth()
    )

    val riskError = (phoneState as? KugouPhoneLoginState.Error)?.takeIf { it.suggestQrFallback }
    if (riskError != null) {
        Spacer(Modifier.height(8.dp))
        DialogButton(auth.kugouSwitchToQrButton, onSwitchToQr)
    }

    Spacer(Modifier.height(14.dp))
    DialogButton(
        text = auth.loginTitle,
        onClick = { viewModel.loginByPhone(mobile, code, onLoginSuccess) },
        primary = true,
        enabled = !isBusy && mobile.isNotBlank() && code.isNotBlank(),
        loading = phoneState is KugouPhoneLoginState.Submitting
    )
}

@Composable
private fun KugouQrContent(state: KugouQrState, onRetry: () -> Unit) {
    val auth = S.auth
    val common = S.common
    val desktop = S.desktop
    when (state) {
        KugouQrState.Idle, KugouQrState.Loading -> CircularProgressIndicator(color = DesktopColors.Accent)
        is KugouQrState.WaitingScan -> KugouQrImage(state.qrMatrix, dimmed = false)
        is KugouQrState.Confirming -> Box(contentAlignment = Alignment.Center) {
            KugouQrImage(state.qrMatrix, dimmed = true)
            CircularProgressIndicator(color = DesktopColors.Accent)
        }
        KugouQrState.Expired -> DialogButton(auth.kugouTapRefreshQr, onRetry)
        is KugouQrState.Error -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                MelodiaIcons.Warning,
                contentDescription = null,
                tint = DesktopColors.AccentText,
                modifier = Modifier.size(32.dp)
            )
            DialogButton(common.retry, onRetry)
        }
        is KugouQrState.Success -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                MelodiaIcons.CheckCircle,
                contentDescription = null,
                tint = DesktopColors.Accent,
                modifier = Modifier.size(40.dp)
            )
            Text(desktop.kugouLoginSuccessTitle, color = DesktopColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun KugouQrImage(matrix: BitMatrix, dimmed: Boolean) {
    val image = remember(matrix) { matrix.toComposeImageBitmap() }
    Image(
        bitmap = image,
        contentDescription = S.auth.kugouQrCodeDesc,
        modifier = Modifier.fillMaxSize().padding(12.dp).alpha(if (dimmed) 0.3f else 1f)
    )
}

private fun kugouQrStatusText(state: KugouQrState, auth: AuthUiStrings, desktop: DesktopStrings): String = when (state) {
    KugouQrState.Idle, KugouQrState.Loading -> auth.kugouQrGenerating
    is KugouQrState.WaitingScan -> auth.kugouQrWaitingScan
    is KugouQrState.Confirming -> {
        val nick = state.nickname?.takeIf { it.isNotBlank() }
        if (nick != null) auth.kugouQrConfirmingWithName(nick) else auth.kugouQrConfirmingFallback
    }
    KugouQrState.Expired -> auth.kugouQrExpiredRefresh
    is KugouQrState.Success -> desktop.kugouWelcomeUser(state.account.nickname.ifBlank { state.account.effectivePlatformUid })
    is KugouQrState.Error -> state.message
}

private fun BitMatrix.toComposeImageBitmap(): ImageBitmap {
    val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    for (y in 0 until height) {
        for (x in 0 until width) {
            image.setRGB(x, y, if (get(x, y)) 0x000000 else 0xFFFFFF)
        }
    }
    return image.toComposeImageBitmap()
}
