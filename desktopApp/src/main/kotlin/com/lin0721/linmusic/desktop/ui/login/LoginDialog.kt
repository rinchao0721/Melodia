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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.zxing.common.BitMatrix
import com.lin0721.linmusic.core.auth.LoginViewModel
import com.lin0721.linmusic.core.auth.QrLoginState
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.AuthUiStrings
import com.lin0721.linmusic.desktop.platform.BrowserLocator
import com.lin0721.linmusic.desktop.platform.DesktopWebViewLoginManager
import com.lin0721.linmusic.desktop.ui.artist.TabBar
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.DialogTextField
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import java.awt.image.BufferedImage

private enum class LoginTab {
    SCAN,
    WEB,
    COOKIE;

    fun localizedLabel(auth: AuthUiStrings): String = when (this) {
        SCAN -> auth.qrLoginOption
        WEB -> auth.webLoginOption
        COOKIE -> auth.cookieLoginOption
    }
}

@Composable
fun LoginDialog(
    viewModel: LoginViewModel,
    browserLocator: BrowserLocator,
    onLoginSuccess: (cookies: String) -> Unit,
    onDismiss: () -> Unit,
    addAccount: Boolean = false
) {
    val auth = S.auth
    val common = S.common
    var tab by remember { mutableStateOf(LoginTab.SCAN) }

    // 只有停在扫码标签时才轮询二维码，切走即停止
    LaunchedEffect(tab) {
        if (tab == LoginTab.SCAN) viewModel.startQrLogin(onLoginSuccess) else viewModel.resetQrState()
    }
    DisposableEffect(Unit) {
        onDispose {
            viewModel.resetQrState()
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
                    if (addAccount) auth.addAccountTitle else auth.loginTitle,
                    color = DesktopColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                TabBar(
                    tabs = LoginTab.entries,
                    selected = tab,
                    label = { it.localizedLabel(auth) },
                    onSelect = { tab = it },
                    modifier = Modifier.padding(top = 14.dp, bottom = 18.dp),
                    small = true
                )
                when (tab) {
                    LoginTab.WEB -> WebLogin(browserLocator, onLoginSuccess)
                    LoginTab.SCAN -> ScanLogin(viewModel, onLoginSuccess)
                    LoginTab.COOKIE -> CookieLogin(viewModel, onLoginSuccess)
                }
                Spacer(Modifier.height(8.dp))
                DialogButton(common.cancel, onDismiss)
            }
        }
    }
}

@Composable
private fun WebLogin(browserLocator: BrowserLocator, onLoginSuccess: (String) -> Unit) {
    val d = S.desktop
    val common = S.common
    var loginError by remember { mutableStateOf<String?>(null) }
    var retryTrigger by remember { mutableStateOf(0) }

    DisposableEffect(retryTrigger) {
        val manager = DesktopWebViewLoginManager(
            browserLocator = browserLocator,
            onLoginSuccess = onLoginSuccess,
            onError = { loginError = it }
        )
        manager.start()
        onDispose {
            manager.cancel()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().height(268.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (loginError != null) {
            Text(
                loginError ?: d.webLoginWindowStartFailed,
                color = DesktopColors.AccentText,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            DialogButton(common.retry, {
                loginError = null
                retryTrigger++
            })
        } else {
            CircularProgressIndicator(
                modifier = Modifier.size(36.dp),
                color = DesktopColors.AccentText,
                strokeWidth = 3.dp
            )
            Spacer(Modifier.height(20.dp))
            Text(
                d.webLoginWindowOpened,
                color = DesktopColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                d.webLoginWindowGuide,
                color = DesktopColors.TextGray,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(20.dp))
            DialogButton(d.webLoginReopenButton, {
                loginError = null
                retryTrigger++
            })
        }
    }
}

@Composable
private fun ScanLogin(viewModel: LoginViewModel, onLoginSuccess: (String) -> Unit) {
    val auth = S.auth
    val state by viewModel.qrState.collectAsState()
    Text(
        auth.qrWaitingScanNetease,
        color = DesktopColors.TextGray,
        fontSize = 13.sp,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(16.dp))
    Box(
        Modifier.size(220.dp).clip(RoundedCornerShape(12.dp)).background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        QrContent(state, onRetry = { viewModel.startQrLogin(onLoginSuccess) })
    }
    Spacer(Modifier.height(16.dp))
    Text(statusText(state, auth), color = DesktopColors.TextGray, fontSize = 13.sp)
}

@Composable
private fun CookieLogin(viewModel: LoginViewModel, onLoginSuccess: (String) -> Unit) {
    val auth = S.auth
    var cookie by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    DialogTextField(
        value = cookie,
        onValueChange = {
            cookie = it
            error = null
        },
        placeholder = S.desktop.cookieLoginPlaceholder,
        singleLine = false,
        minLines = 3,
        maxLines = 5
    )
    Text(
        error.orEmpty(),
        color = if (error != null) DesktopColors.AccentText else DesktopColors.TextGray,
        fontSize = 12.sp,
        modifier = Modifier.fillMaxWidth().height(28.dp).padding(top = 8.dp)
    )
    LoginButton(loading = false) {
        if (!viewModel.submitCookieLogin(cookie, onLoginSuccess)) error = auth.cookieFormatError
    }
}

@Composable
private fun LoginButton(loading: Boolean, onClick: () -> Unit) {
    DialogButton(S.auth.loginTitle, onClick, primary = true, enabled = !loading, loading = loading)
}

@Composable
private fun QrContent(state: QrLoginState, onRetry: () -> Unit) {
    when (state) {
        QrLoginState.Idle, QrLoginState.Loading -> CircularProgressIndicator(color = DesktopColors.Accent)
        is QrLoginState.WaitingScan -> QrImage(state.qrMatrix, dimmed = false)
        is QrLoginState.WaitingConfirm -> Box(contentAlignment = Alignment.Center) {
            QrImage(state.qrMatrix, dimmed = true)
            CircularProgressIndicator(color = DesktopColors.Accent)
        }
        QrLoginState.Expired, is QrLoginState.Error -> DialogButton(S.auth.qrTapToRefresh, onRetry)
    }
}

@Composable
private fun QrImage(matrix: BitMatrix, dimmed: Boolean) {
    val image = remember(matrix) { matrix.toImageBitmap() }
    Image(
        bitmap = image,
        contentDescription = S.auth.qrCodeDesc,
        modifier = Modifier.fillMaxSize().padding(12.dp).alpha(if (dimmed) 0.3f else 1f)
    )
}

private fun statusText(state: QrLoginState, auth: AuthUiStrings): String = when (state) {
    QrLoginState.Idle, QrLoginState.Loading -> auth.qrGenerating
    is QrLoginState.WaitingScan -> auth.qrWaitingScanNetease
    is QrLoginState.WaitingConfirm -> auth.qrWaitingConfirm
    QrLoginState.Expired -> auth.qrExpired
    is QrLoginState.Error -> state.message
}

private fun BitMatrix.toImageBitmap(): ImageBitmap {
    val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    for (y in 0 until height) {
        for (x in 0 until width) {
            image.setRGB(x, y, if (get(x, y)) 0x000000 else 0xFFFFFF)
        }
    }
    return image.toComposeImageBitmap()
}
