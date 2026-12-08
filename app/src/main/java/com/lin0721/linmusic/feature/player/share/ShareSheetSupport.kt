package com.lin0721.linmusic.feature.player.share

import android.Manifest
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Velocity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.MelodiaToastHost
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.share.ui.ShareCardCapture
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.rememberGlobalToastMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private const val TAG = "ShareSheetSupport"

private enum class ExportAction { SAVE, SHARE }

internal class ShareImageExporter(
    val exporting: Boolean,
    val save: () -> Unit,
    val share: () -> Unit
)

// 导出分享图：截取卡片后保存到相册或调起系统分享，低版本先申请存储权限
@Composable
internal fun rememberShareImageExporter(
    capture: ShareCardCapture,
    fileName: () -> String
): ShareImageExporter {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentFileName by rememberUpdatedState(fileName)
    var exporting by remember { mutableStateOf(false) }
    var pendingSave by remember { mutableStateOf(false) }

    fun export(action: ExportAction) {
        if (exporting) return
        exporting = true
        scope.launch {
            val shareStrings = AppI18n.current.player.share
            try {
                val bitmap = capture.capture().asAndroidBitmap().let {
                    // 硬件位图不能直接编码
                    if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it
                }
                val name = currentFileName()
                when (action) {
                    ExportAction.SAVE -> ToastManager.showToast(
                        if (ShareCardImages.saveToGallery(context, bitmap, name)) shareStrings.savedToGalleryToast else shareStrings.saveFailedToast
                    )
                    ExportAction.SHARE -> {
                        val uri = ShareCardImages.writeShareFile(context, bitmap, name)
                        if (uri != null) {
                            ShareCardImages.launchShare(context, uri)
                        } else {
                            ToastManager.showToast(shareStrings.generateImageFailedToast)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.e(TAG, "导出分享卡片失败", e)
                ToastManager.showToast(shareStrings.generateImageFailedToast)
            } finally {
                exporting = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) export(ExportAction.SAVE) else ToastManager.showToast(AppI18n.current.player.share.noStoragePermissionToast)
    }

    LaunchedEffect(pendingSave) {
        if (!pendingSave) return@LaunchedEffect
        pendingSave = false
        if (ShareCardImages.needsLegacyPermission(context)) {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            export(ExportAction.SAVE)
        }
    }

    return ShareImageExporter(
        exporting = exporting,
        save = { pendingSave = true },
        share = { export(ExportAction.SHARE) }
    )
}

internal class ShareQrToggle(val enabled: Boolean, val onChange: (Boolean) -> Unit)

// 「附带二维码」开关：本地乐观状态，避免快速切换或立即导出时读到尚未落盘的旧值
@Composable
internal fun rememberShareQrToggle(): ShareQrToggle {
    val settingsPreferences: SettingsPreferences = koinInject()
    val scope = rememberCoroutineScope()
    val persisted by settingsPreferences.shareImageWithLink.collectAsStateWithLifecycle(initialValue = false)
    var enabled by remember { mutableStateOf(persisted) }
    LaunchedEffect(persisted) {
        enabled = persisted
    }
    return ShareQrToggle(enabled) { value ->
        enabled = value
        scope.launch { settingsPreferences.saveShareImageWithLink(value) }
    }
}

// 分享底栏外壳：全展开时拦截向上的拖拽与滚动余量，防止底栏回弹抽动
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareSheetFrame(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        val nestedScrollConnection = remember(sheetState) {
            object : NestedScrollConnection {
                // 全展开时拦截子列表滚到底后剩余的向上位移与惯性，防止传给底栏引发回弹抽动
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    return if (available.y < 0f && sheetState.targetValue == SheetValue.Expanded) {
                        available
                    } else {
                        Offset.Zero
                    }
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    return if (available.y < 0f && sheetState.targetValue == SheetValue.Expanded) {
                        available
                    } else {
                        Velocity.Zero
                    }
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    return if (available.y < 0f && sheetState.targetValue == SheetValue.Expanded) {
                        available
                    } else {
                        Velocity.Zero
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .nestedScroll(nestedScrollConnection)
                // 预览页无垂直滚动容器，全展开时消费初始向上的垂直拖拽，保留下滑关闭能力
                .pointerInput(sheetState) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var interceptUpward = false
                        val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                            if (over < 0f && sheetState.targetValue == SheetValue.Expanded) {
                                interceptUpward = true
                                change.consume()
                            }
                        }
                        if (drag != null && interceptUpward) {
                            verticalDrag(drag.id) { it.consume() }
                        }
                    }
                }
        ) {
            content()
            // 弹窗是独立窗口，会盖住主界面的提示条，这里再挂一份
            MelodiaToastHost(rememberGlobalToastMessage())
        }
    }
}
