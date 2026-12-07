package com.lin0721.linmusic.desktop.ui.update

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.update.domain.UpdateInfo
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.HoverScrollbarBox
import com.lin0721.linmusic.desktop.ui.components.copyTextToClipboard
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import java.awt.Desktop
import java.net.URI

private const val TAG = "UpdateDialog"

// 发现新版本弹窗：展示更新日志，"前往下载"打开该版本的 GitHub 发布页
@Composable
internal fun UpdateDialog(
    info: UpdateInfo,
    onDismiss: () -> Unit,
    onHide: () -> Unit,
    onIgnore: () -> Unit,
    onMessage: (String) -> Unit
) {
    val about = S.settingsDetail.accountAbout
    val d = S.desktop
    val channelSuffix = if (info.isPrerelease) about.betaSuffix else ""
    DesktopDialog(
        title = about.updateFoundTitle(info.versionName, channelSuffix),
        onDismiss = onHide,
        width = 440.dp,
        actions = {
            DialogButton(about.updateIgnoreVersion, onIgnore)
            Spacer(Modifier.weight(1f))
            DialogButton(about.updateLater, onDismiss)
            DialogButton(about.updateGoDownload, primary = true, onClick = {
                when {
                    openInBrowser(info.releasePageUrl) -> onHide()
                    copyTextToClipboard(info.releasePageUrl) -> onMessage(d.updateReleaseLinkCopiedToast)
                    else -> onMessage(d.updateOpenBrowserFallbackToast)
                }
            })
        }
    ) {
        val scrollState = rememberScrollState()
        HoverScrollbarBox(scrollState, Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
            Text(
                text = info.changelog.ifBlank { about.updateEmptyNotes },
                color = DesktopColors.TextGray,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                modifier = Modifier.fillMaxWidth().verticalScroll(scrollState)
            )
        }
    }
}

internal fun openInBrowser(url: String): Boolean = try {
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
        Desktop.getDesktop().browse(URI(url))
        true
    } else {
        false
    }
} catch (e: Exception) {
    AppLogger.w(TAG, "打开链接失败：$url", e)
    false
}
