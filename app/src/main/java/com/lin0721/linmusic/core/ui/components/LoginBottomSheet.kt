package com.lin0721.linmusic.core.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.zxing.common.BitMatrix
import com.lin0721.linmusic.core.auth.LoginViewModel
import com.lin0721.linmusic.core.auth.QrLoginState
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.ContentSwitchDurationMs
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.uiTween
import org.koin.androidx.compose.koinViewModel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ArrowBack
import com.lin0721.linmusic.core.ui.icons.Globe
import com.lin0721.linmusic.core.ui.icons.Paste
import com.lin0721.linmusic.core.ui.icons.QrCode

private enum class LoginMode { CHOICE, QR, COOKIE }

// CHOICE 为根，QR/COOKIE 为其子内容，用于 AnimatedContent 判定滑动方向
private fun LoginMode.depth(): Int = if (this == LoginMode.CHOICE) 0 else 1

/**
 * 登录方式选择底部弹窗
 * 网页登录跳全屏 WebView，二维码/Cookie 登录直接在弹窗内内联完成
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginBottomSheet(
    onDismiss: () -> Unit,
    onWebLogin: () -> Unit,
    onLoginSuccess: (String) -> Unit,
    addAccount: Boolean = false
) {
    val motion = LocalUiMotion.current
    val viewModel: LoginViewModel = koinViewModel()
    var mode by remember { mutableStateOf(LoginMode.CHOICE) }

    // 弹窗整体离开组合时兜底停止轮询，覆盖点击遮罩/手势关闭等未经返回按钮的路径
    DisposableEffect(Unit) {
        onDispose { viewModel.resetQrState() }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = {
            viewModel.resetQrState()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MelodiaColors.Surface,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MelodiaSpacing.lg)
                .padding(bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = mode != LoginMode.CHOICE,
                // 只淡入淡出会导致这一行的高度在退场时一直占位，到组件真正移除才瞬间塌陷；
                // 叠加 expand/shrink 让高度也跟着动画走，避免收尾那一下顿挫
                enter = fadeIn(uiTween(ContentSwitchDurationMs, easing = FastOutSlowInEasing)) +
                    expandVertically(uiTween(ContentSwitchDurationMs, easing = FastOutSlowInEasing)),
                exit = fadeOut(uiTween(ContentSwitchDurationMs, easing = FastOutSlowInEasing)) +
                    shrinkVertically(uiTween(ContentSwitchDurationMs, easing = FastOutSlowInEasing))
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    MelodiaIconButton(onClick = {
                        viewModel.resetQrState()
                        mode = LoginMode.CHOICE
                    }) {
                        Icon(MelodiaIcons.ArrowBack, contentDescription = S.common.back, tint = MelodiaColors.TextPrimary)
                    }
                }
            }

            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    val offsetSpec = motion.tween<androidx.compose.ui.unit.IntOffset>(ContentSwitchDurationMs, easing = FastOutSlowInEasing)
                    val alphaSpec = motion.tween<Float>(ContentSwitchDurationMs, easing = FastOutSlowInEasing)
                    val transform = if (targetState.depth() > initialState.depth()) {
                        // 前进：新内容从右滑入，旧内容向左滑出
                        (slideInHorizontally(offsetSpec) { it } + fadeIn(alphaSpec)) togetherWith
                            (slideOutHorizontally(offsetSpec) { -it } + fadeOut(alphaSpec))
                    } else {
                        // 返回：方向相反
                        (slideInHorizontally(offsetSpec) { -it } + fadeIn(alphaSpec)) togetherWith
                            (slideOutHorizontally(offsetSpec) { it } + fadeOut(alphaSpec))
                    }
                    // 裁剪到动画中的实际尺寸，否则收缩方向（QR/COOKIE → CHOICE）旧内容按原尺寸绘制，
                    // 跟弹窗实际高度对不上，切换完成瞬间会有一次纠正造成的顿挫
                    transform.using(SizeTransform(clip = true))
                },
                label = "LoginModeContent"
            ) { targetMode ->
                // AnimatedContent 的内容槽本身是 Box，各态内容需要各自的 Column 才能纵向排列
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (targetMode) {
                        LoginMode.CHOICE -> LoginChoiceContent(
                            addAccount = addAccount,
                            onWebLogin = onWebLogin,
                            onQrLogin = {
                                mode = LoginMode.QR
                                viewModel.startQrLogin(onLoginSuccess)
                            },
                            onCookieLogin = { mode = LoginMode.COOKIE }
                        )
                        LoginMode.QR -> QrLoginContent(viewModel = viewModel, onLoginSuccess = onLoginSuccess)
                        LoginMode.COOKIE -> CookieLoginContent(
                            onSubmit = { raw -> viewModel.submitCookieLogin(raw, onLoginSuccess) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 方式选择态：网页登录 / 二维码登录 / Cookie 登录
 */
@Composable
private fun LoginChoiceContent(
    addAccount: Boolean,
    onWebLogin: () -> Unit,
    onQrLogin: () -> Unit,
    onCookieLogin: () -> Unit
) {
    val auth = S.auth
    // 大标题
    Text(
        text = if (addAccount) auth.addAccountTitle else auth.loginTitle,
        fontSize = 28.sp,
        fontWeight = FontWeight.ExtraBold,
        color = MelodiaColors.TextPrimary,
        modifier = Modifier.padding(bottom = MelodiaSpacing.sm)
    )
    Text(
        text = if (addAccount) auth.addAccountSubtitle else auth.loginSubtitle,
        fontSize = 13.sp,
        color = MelodiaColors.HintText,
        modifier = Modifier.padding(bottom = MelodiaSpacing.xl)
    )

    LoginOptionButton(text = auth.webLoginOption, icon = MelodiaIcons.Globe, isPrimary = true, onClick = onWebLogin)
    Spacer(modifier = Modifier.height(MelodiaSpacing.sm))
    LoginOptionButton(text = auth.qrLoginOption, icon = MelodiaIcons.QrCode, isPrimary = false, onClick = onQrLogin)
    Spacer(modifier = Modifier.height(MelodiaSpacing.sm))
    LoginOptionButton(text = auth.cookieLoginOption, icon = MelodiaIcons.Paste, isPrimary = false, onClick = onCookieLogin)
}

/**
 * 二维码登录内联态：展示二维码图片 + 轮询状态文案
 */
@Composable
private fun QrLoginContent(
    viewModel: LoginViewModel,
    onLoginSuccess: (String) -> Unit
) {
    val auth = S.auth
    val state by viewModel.qrState.collectAsStateWithLifecycle()

    Text(
        text = auth.qrLoginTitle,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = MelodiaColors.TextPrimary,
        modifier = Modifier.padding(bottom = MelodiaSpacing.lg)
    )

    Box(
        modifier = Modifier
            .size(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        when (val s = state) {
            is QrLoginState.WaitingScan -> {
                val qrImage = remember(s.qrMatrix) { s.qrMatrix.toImageBitmap() }
                Image(
                    bitmap = qrImage,
                    contentDescription = auth.qrCodeDesc,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                )
            }
            is QrLoginState.WaitingConfirm -> {
                val qrImage = remember(s.qrMatrix) { s.qrMatrix.toImageBitmap() }
                Image(
                    bitmap = qrImage,
                    contentDescription = auth.qrCodeDesc,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .alpha(0.3f)
                )
                CircularProgressIndicator(color = MelodiaColors.Accent)
            }
            else -> CircularProgressIndicator(color = MelodiaColors.Accent)
        }
    }

    Spacer(modifier = Modifier.height(MelodiaSpacing.lg))

    val statusText = when (val s = state) {
        QrLoginState.Idle, QrLoginState.Loading -> auth.qrGenerating
        is QrLoginState.WaitingScan -> auth.qrWaitingScanNetease
        is QrLoginState.WaitingConfirm -> auth.qrWaitingConfirm
        QrLoginState.Expired -> auth.qrExpired
        is QrLoginState.Error -> s.message
    }
    Text(text = statusText, fontSize = 14.sp, color = MelodiaColors.PillContent)

    if (state is QrLoginState.Expired || state is QrLoginState.Error) {
        Spacer(modifier = Modifier.height(MelodiaSpacing.md))
        MelodiaTextButton(onClick = { viewModel.startQrLogin(onLoginSuccess) }) {
            Text(auth.qrTapToRefresh, color = MelodiaColors.AccentText, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Cookie 登录内联态
 */
@Composable
private fun CookieLoginContent(onSubmit: (String) -> Boolean) {
    val auth = S.auth
    var cookieInput by remember { mutableStateOf("") }
    // 校验失败提示放在弹窗内联展示：ModalBottomSheet 是独立 Window，全局 ToastManager 的提示会被它挡住看不见
    var errorText by remember { mutableStateOf<String?>(null) }

    Text(
        text = auth.cookieLoginTitle,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = MelodiaColors.TextPrimary,
        modifier = Modifier.padding(bottom = MelodiaSpacing.sm)
    )
    Text(
        text = auth.cookiePasteLabel,
        fontSize = 13.sp,
        color = MelodiaColors.HintText,
        modifier = Modifier.padding(bottom = MelodiaSpacing.md)
    )
    PlaceholderTextField(
        value = cookieInput,
        onValueChange = {
            cookieInput = it
            errorText = null
        },
        placeholder = "MUSIC_U=xxxxxx",
        singleLine = false,
        minLines = 3
    )
    if (errorText != null) {
        Spacer(modifier = Modifier.height(MelodiaSpacing.xs))
        Text(
            text = errorText.orEmpty(),
            fontSize = 12.sp,
            color = MelodiaColors.AccentText,
            modifier = Modifier.fillMaxWidth()
        )
    }
    Spacer(modifier = Modifier.height(MelodiaSpacing.lg))
    MelodiaButton(
        onClick = {
            if (!onSubmit(cookieInput)) {
                errorText = auth.cookieFormatError
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MelodiaColors.Accent),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 2.dp)
    ) {
        Text(auth.confirmLoginButton, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MelodiaColors.OnAccent)
    }
}

/**
 * 登录选项按钮
 */
@Composable
private fun LoginOptionButton(
    text: String,
    icon: ImageVector,
    isPrimary: Boolean,
    onClick: () -> Unit
) {
    if (isPrimary) {
        MelodiaButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MelodiaColors.Accent
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 4.dp,
                pressedElevation = 2.dp
            )
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MelodiaColors.OnAccent
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MelodiaColors.OnAccent
            )
        }
    } else {
        MelodiaOutlinedButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            border = ButtonDefaults.outlinedButtonBorder(true).copy(
                brush = androidx.compose.ui.graphics.SolidColor(MelodiaColors.SurfaceLight)
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.Transparent,
                contentColor = MelodiaColors.TextPrimary
            )
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MelodiaColors.PillContent
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = MelodiaColors.TextPrimary
            )
        }
    }
}

// 一次性 setPixels 批量写入
private fun BitMatrix.toImageBitmap(): ImageBitmap {
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        val rowOffset = y * width
        for (x in 0 until width) {
            pixels[rowOffset + x] = if (get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
    }
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    return bitmap.asImageBitmap()
}
