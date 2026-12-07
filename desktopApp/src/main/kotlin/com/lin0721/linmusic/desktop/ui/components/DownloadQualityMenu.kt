package com.lin0721.linmusic.desktop.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.model.DOWNLOAD_QUALITY_LEVELS
import com.lin0721.linmusic.core.model.getQualityDisplayName
import com.lin0721.linmusic.core.model.qualityRank
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons

// 右键/更多菜单内的下载音质二级菜单
@Composable
fun MenuScope.DownloadQualitySubMenu(
    label: String = S.common.download,
    maxDownloadRank: Int? = null,
    onDismissParent: () -> Unit,
    onSelectQuality: (String) -> Unit
) {
    SubMenuItem(label, icon = MelodiaIcons.Download) {
        DownloadQualityMenuItems(
            maxDownloadRank = maxDownloadRank,
            onDismiss = onDismissParent,
            onSelectQuality = onSelectQuality
        )
    }
}

// 独立下载按钮点击弹出的音质选择下拉菜单
@Composable
fun DownloadQualityDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSelectQuality: (String) -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    width: Dp = DefaultMenuWidth,
    maxDownloadRank: Int? = null
) {
    DesktopMenu(
        expanded = expanded,
        onDismiss = onDismiss,
        modifier = modifier,
        offset = offset,
        width = width
    ) {
        DownloadQualityMenuItems(
            maxDownloadRank = maxDownloadRank,
            onDismiss = onDismiss,
            onSelectQuality = onSelectQuality
        )
    }
}

@Composable
private fun DownloadQualityMenuItems(
    maxDownloadRank: Int?,
    onDismiss: () -> Unit,
    onSelectQuality: (String) -> Unit
) {
    DOWNLOAD_QUALITY_LEVELS.forEach { level ->
        SimpleMenuItem(
            text = getQualityDisplayName(level),
            enabled = maxDownloadRank == null || qualityRank(level) <= maxDownloadRank,
            onClick = {
                onDismiss()
                onSelectQuality(level)
            }
        )
    }
}
