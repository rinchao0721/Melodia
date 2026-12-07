package com.lin0721.linmusic.feature.recognition.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.ui.back.MelodiaBackHandler
import com.lin0721.linmusic.core.ui.back.backDismissPreview
import com.lin0721.linmusic.core.ui.back.rememberBackDismissState
import com.lin0721.linmusic.core.ui.components.AdaptiveContentWidth
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.theme.ContentSwitchDurationMs
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.uiEnter
import com.lin0721.linmusic.core.ui.theme.uiExit
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.recognition.domain.RecognitionMode
import org.koin.androidx.compose.koinViewModel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ChevronDown

private const val TAG = "RecognitionScreen"

private val MiniPlayerMaxWidth = 680.dp

// 听歌识曲全屏覆盖层：先选麦克风 / 内录再开始；离开时释放 WebView 并按需恢复播放，后台内录不受影响
@Composable
fun RecognitionScreen(
    onClose: () -> Unit,
    // 由宿主传入迷你播放条，识别模块不直接依赖播放器界面
    miniPlayer: @Composable (Modifier) -> Unit,
    // 全屏播放页盖在识别页之上时，返回键交给外层先收起播放页
    backHandlerEnabled: Boolean = true,
    viewModel: RecognitionViewModel = koinViewModel()
) {
    val motion = LocalUiMotion.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.nowPlaying.collectAsStateWithLifecycle()
    // 只把 State 往下传，进度每次刷新只重组结果卡片
    val positionState = viewModel.playbackPosition.collectAsStateWithLifecycle()
    var showHistory by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()
    val pendingOpenResult by viewModel.pendingOpenResult.collectAsStateWithLifecycle()
    // 授权弹窗返回后要继续的识别方式
    var pendingMode by rememberSaveable { mutableStateOf<RecognitionMode?>(null) }

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    val projectionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            viewModel.startPlayback(result.resultCode, data)
        } else {
            viewModel.onPlaybackConsentDenied()
        }
    }

    fun requestProjection() {
        val manager = context.getSystemService(MediaProjectionManager::class.java)
        runCatching { projectionLauncher.launch(manager.createScreenCaptureIntent()) }
            .onFailure {
                AppLogger.e(TAG, "无法打开录屏授权", it)
                viewModel.onPlaybackConsentDenied()
            }
    }

    // 两种方式都需要录音权限，内录还要再过一道录屏授权
    fun proceed(mode: RecognitionMode) {
        when (mode) {
            RecognitionMode.MICROPHONE -> viewModel.startMicrophone()
            RecognitionMode.PLAYBACK -> requestProjection()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            proceed(pendingMode ?: RecognitionMode.MICROPHONE)
        } else {
            // 拒绝后仍不需要展示理由，说明用户勾了"不再询问"，只能去系统设置开启
            val activity = context as? Activity
            val permanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
            viewModel.onPermissionDenied(permanentlyDenied)
        }
    }

    fun begin(mode: RecognitionMode) {
        pendingMode = mode
        if (hasMicPermission()) proceed(mode) else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(Unit) {
        viewModel.onOpened()
    }

    LaunchedEffect(pendingOpenResult) {
        if (pendingOpenResult) viewModel.onOpenResultRequested()
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.onClosed() }
    }

    // 从系统设置授权回来后自动开始；普通授权弹窗关闭也会触发 ON_RESUME，那条路径已由权限回调负责，不能重复启动
    val currentState by rememberUpdatedState(uiState)
    val currentPendingMode by rememberUpdatedState(pendingMode)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val state = currentState
            if (event == Lifecycle.Event.ON_RESUME &&
                state is RecognitionUiState.PermissionRequired &&
                state.permanentlyDenied &&
                hasMicPermission()
            ) {
                proceed(currentPendingMode ?: RecognitionMode.MICROPHONE)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Android 10 以下没有内录，跳过选择直接用麦克风
    val choosing = uiState as? RecognitionUiState.ChoosingMode
    if (choosing != null) {
        if (viewModel.playbackSupported) {
            RecognitionModeChooserSheet(
                lastMode = choosing.lastMode,
                onChoose = { begin(it) },
                onDismiss = onClose
            )
        } else {
            LaunchedEffect(Unit) { begin(RecognitionMode.MICROPHONE) }
        }
    }

    val screenDismissState = rememberBackDismissState()
    val historyDismissState = rememberBackDismissState()
    val latestShowHistory by rememberUpdatedState(showHistory)
    val latestOnClose by rememberUpdatedState(onClose)
    // 在同帧应用阶段同步复位，避免识别页或历史页再次打开时闪出上次残留收缩态
    val wasBackEnabled = remember { booleanArrayOf(false) }
    val wasHistoryVisible = remember { booleanArrayOf(false) }
    SideEffect {
        if (backHandlerEnabled && !wasBackEnabled[0]) {
            screenDismissState.reset()
        }
        wasBackEnabled[0] = backHandlerEnabled
        if (showHistory && !wasHistoryVisible[0]) {
            historyDismissState.reset()
        }
        wasHistoryVisible[0] = showHistory
    }
    val gestureSession = remember { object { var targetIsHistory: Boolean? = null } }

    MelodiaBackHandler(
        enabled = backHandlerEnabled,
        onProgress = { progress ->
            val targetIsHistory = gestureSession.targetIsHistory ?: latestShowHistory.also {
                gestureSession.targetIsHistory = it
            }
            if (targetIsHistory) {
                historyDismissState.onProgress(progress.progress)
            } else {
                screenDismissState.onProgress(progress.progress)
            }
        },
        onCancel = {
            val targetIsHistory = gestureSession.targetIsHistory
            gestureSession.targetIsHistory = null
            when (targetIsHistory) {
                true -> historyDismissState.onCancel()
                false -> screenDismissState.onCancel()
                null -> Unit
            }
        },
        onBack = {
            val targetIsHistory = gestureSession.targetIsHistory
            gestureSession.targetIsHistory = null
            when (targetIsHistory) {
                true -> historyDismissState.onCommit()
                false -> screenDismissState.onCommit()
                null -> Unit
            }
            if (latestShowHistory) showHistory = false else latestOnClose()
        }
    )

    // 聆听中播放已暂停，且迷你条会挡住取消按钮
    val showMiniPlayer = nowPlaying != null && uiState !is RecognitionUiState.Listening

    // Surface 吃掉触摸，避免点击穿透到下层页面
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .backDismissPreview(screenDismissState, TransformOrigin(0.5f, 1f)),
        color = MelodiaColors.PageFill
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 底部导航栏留白由最外层统一处理，内部（含历史页 Scaffold）不再重复计算
            Box(
                modifier = Modifier
                    .weight(1f)
                    .consumeWindowInsets(WindowInsets.navigationBars)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    RecognitionTopBar(
                        title = if (uiState is RecognitionUiState.Found) S.recognition.resultTitle else S.recognition.title,
                        onClose = onClose,
                        onOpenHistory = { showHistory = true }
                    )
                    AdaptiveContentWidth(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = uiState,
                            contentKey = { it::class },
                            transitionSpec = {
                                fadeIn(motion.tween(ContentSwitchDurationMs)) togetherWith fadeOut(motion.tween(ContentSwitchDurationMs))
                            },
                            label = "recognition_state"
                        ) { state ->
                            when (state) {
                                RecognitionUiState.Idle, is RecognitionUiState.ChoosingMode -> Box(Modifier.fillMaxSize())
                                is RecognitionUiState.PermissionRequired -> RecognitionPermissionContent(
                                    permanentlyDenied = state.permanentlyDenied,
                                    onRequestPermission = { begin(pendingMode ?: RecognitionMode.MICROPHONE) },
                                    onOpenSettings = {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        runCatching { context.startActivity(intent) }
                                            .onFailure { AppLogger.e(TAG, "打开应用设置失败", it) }
                                    }
                                )
                                is RecognitionUiState.Listening -> RecognitionListeningContent(
                                    progress = state.progress,
                                    mode = activeMode,
                                    showModeSwitch = viewModel.playbackSupported,
                                    onSwitchMode = { begin(it) },
                                    onCancel = {
                                        viewModel.cancelCurrent()
                                        onClose()
                                    }
                                )
                                is RecognitionUiState.Found -> RecognitionFoundContent(
                                    state = state,
                                    nowPlaying = nowPlaying,
                                    positionProvider = { positionState.value },
                                    onOpen = viewModel::openCandidate,
                                    onRetry = { begin(activeMode ?: RecognitionMode.MICROPHONE) }
                                )
                                is RecognitionUiState.Failed -> RecognitionFailedContent(
                                    reason = state.reason,
                                    progress = state.progress,
                                    mode = activeMode,
                                    onRetry = { begin(activeMode ?: RecognitionMode.MICROPHONE) },
                                    onOpenHistory = { showHistory = true }
                                )
                            }
                        }
                    }
                }

                // 外层 Column 的作用域会劫持重载解析，这里显式调用非作用域版本
                androidx.compose.animation.AnimatedVisibility(
                    visible = showHistory,
                    enter = slideInHorizontally(uiTween(ContentSwitchDurationMs)) { it } + fadeIn(uiTween(ContentSwitchDurationMs)),
                    exit = slideOutHorizontally(uiTween(ContentSwitchDurationMs)) { it } + fadeOut(uiTween(ContentSwitchDurationMs))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .backDismissPreview(historyDismissState, TransformOrigin(1f, 0.5f))
                    ) {
                        RecognitionHistoryPage(
                            history = history,
                            nowPlaying = nowPlaying,
                            onBack = { showHistory = false },
                            onPlay = viewModel::openHistory,
                            onRemove = viewModel::removeHistory,
                            onClear = viewModel::clearHistory
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showMiniPlayer,
                enter = uiEnter(slideInVertically(initialOffsetY = { it }) + fadeIn()),
                exit = uiExit(slideOutVertically(targetOffsetY = { it }) + fadeOut())
            ) {
                // 平板上与内容列同宽居中，手机上 680dp 上限不生效
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    miniPlayer(
                        Modifier
                            .widthIn(max = MiniPlayerMaxWidth)
                            .fillMaxWidth()
                            .padding(horizontal = MelodiaSpacing.sm, vertical = MelodiaSpacing.sm)
                    )
                }
            }
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun RecognitionTopBar(
    title: String,
    onClose: () -> Unit,
    onOpenHistory: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 4.dp)
    ) {
        MelodiaIconButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterStart).size(48.dp)) {
            Icon(MelodiaIcons.ChevronDown, contentDescription = S.recognition.collapseDesc, tint = MelodiaColors.TextPrimary, modifier = Modifier.size(28.dp))
        }
        Text(
            text = title,
            color = MelodiaColors.TextSecondary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.Center)
        )
        MelodiaIconButton(onClick = onOpenHistory, modifier = Modifier.align(Alignment.CenterEnd).size(48.dp)) {
            Icon(MelodiaIcons.History, contentDescription = S.recognition.historyTitle, tint = MelodiaColors.TextPrimary)
        }
    }
}
