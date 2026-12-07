package com.lin0721.linmusic.core.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalGraphicsContext
import com.lin0721.linmusic.core.log.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot
import kotlin.math.max

private const val TAG = "ThemeReveal"
private const val REVEAL_DURATION_MS = 300
// 等待下一帧录制截图的超时上限，防止窗口不可见或未重绘时阻塞切换
private const val CAPTURE_TIMEOUT_MS = 300L
// 写入设置后主题迟迟没有变化时撤掉截图，避免画面卡在旧主题
private const val REVEAL_TIMEOUT_MS = 1000L

// 以 origin 为圆心覆盖整个区域所需的半径，即到最远角的距离
fun revealRadius(origin: Offset, size: Size): Float {
    val dx = max(origin.x, size.width - origin.x)
    val dy = max(origin.y, size.height - origin.y)
    return hypot(dx, dy)
}

internal class RevealSnapshot(val image: ImageBitmap, val origin: Offset, val themeKey: Any?)

internal class CaptureRequest(
    val layer: GraphicsLayer,
    val recorded: CompletableDeferred<Boolean> = CompletableDeferred()
)

// 主题切换的圆形扩散：按需录制一帧旧主题画面再写设置，新主题生效后在截图上挖圆洞向外扩散
@Stable
class ThemeRevealController internal constructor(private val graphicsContext: GraphicsContext) {
    internal var snapshot by mutableStateOf<RevealSnapshot?>(null)
    internal var captureRequest by mutableStateOf<CaptureRequest?>(null)
    internal var enabled = true
    internal var themeKey: Any? = null
    internal var hostOffset = Offset.Zero
    private var switchSeq = 0L

    // windowOrigin 为窗口坐标；截图失败或动画关闭时直接应用
    suspend fun switch(windowOrigin: Offset, apply: () -> Unit) {
        val seq = ++switchSeq
        if (!enabled || windowOrigin == Offset.Unspecified) {
            captureRequest?.recorded?.complete(false)
            apply()
            return
        }
        captureRequest?.recorded?.complete(false)
        val request = CaptureRequest(graphicsContext.createGraphicsLayer())
        captureRequest = request
        val image = try {
            val recorded = withTimeoutOrNull(CAPTURE_TIMEOUT_MS) { request.recorded.await() } == true
            if (recorded) request.layer.toImageBitmap() else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "截取主题切换画面失败", e)
            null
        } finally {
            if (captureRequest === request) captureRequest = null
            graphicsContext.releaseGraphicsLayer(request.layer)
        }
        // 已被更新的切换请求取代时跳过旧请求的提交，避免竞态覆盖
        if (seq != switchSeq) return
        if (image != null) snapshot = RevealSnapshot(image, windowOrigin - hostOffset, themeKey)
        apply()
    }

    internal fun cancelPendingCapture() {
        captureRequest?.recorded?.complete(false)
        captureRequest = null
    }

    internal fun clear(target: RevealSnapshot) {
        if (snapshot === target) snapshot = null
    }
}

val LocalThemeReveal = staticCompositionLocalOf<ThemeRevealController?> { null }

// 模式卡片、皮肤卡片的点击入口：主题会变时走圆形扩散，否则直接应用（不变时等不到新主题会卡住截图）
class ThemeSwitcher internal constructor(
    private val scope: CoroutineScope,
    private val controller: ThemeRevealController?
) {
    fun switch(windowOrigin: Offset, changesTheme: Boolean, apply: () -> Unit) {
        if (controller == null || !changesTheme) {
            apply()
            return
        }
        scope.launch { controller.switch(windowOrigin, apply) }
    }
}

@Composable
fun rememberThemeSwitcher(): ThemeSwitcher {
    val scope = rememberCoroutineScope()
    val controller = LocalThemeReveal.current
    return remember(scope, controller) { ThemeSwitcher(scope, controller) }
}

// themeKey 为当前生效主题的完整取值（如色板），变化即视为新主题已生效
@Composable
fun ThemeRevealHost(themeKey: Any, enabled: Boolean, content: @Composable () -> Unit) {
    val graphicsContext = LocalGraphicsContext.current
    val controller = remember(graphicsContext) { ThemeRevealController(graphicsContext) }
    SideEffect {
        controller.enabled = enabled
        controller.themeKey = themeKey
    }
    DisposableEffect(controller) {
        onDispose { controller.cancelPendingCapture() }
    }
    val progress = remember { Animatable(0f) }
    val snapshot = controller.snapshot
    LaunchedEffect(snapshot, themeKey) {
        val current = snapshot ?: return@LaunchedEffect
        progress.snapTo(0f)
        if (themeKey == current.themeKey) {
            delay(REVEAL_TIMEOUT_MS)
        } else {
            progress.animateTo(1f, tween(REVEAL_DURATION_MS, easing = FastOutSlowInEasing))
        }
        controller.clear(current)
    }
    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { controller.hostOffset = it.positionInWindow() }
            .drawWithContent {
                val capture = controller.captureRequest
                if (capture != null && !capture.recorded.isCompleted) {
                    capture.layer.record { this@drawWithContent.drawContent() }
                    drawLayer(capture.layer)
                    capture.recorded.complete(true)
                } else {
                    drawContent()
                }
                val shot = controller.snapshot ?: return@drawWithContent
                val radius = revealRadius(shot.origin, size) * progress.value
                val hole = Path().apply { addOval(Rect(shot.origin, radius)) }
                clipPath(hole, ClipOp.Difference) { drawImage(shot.image) }
            }
    ) {
        CompositionLocalProvider(LocalThemeReveal provides controller, content = content)
    }
}
