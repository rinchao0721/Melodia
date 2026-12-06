package com.lin0721.linmusic.feature.settings.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.ForYouHotColor
import com.lin0721.linmusic.core.ui.theme.ForYouRadarColor
import com.lin0721.linmusic.core.ui.theme.ForYouRoamingColor
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.feature.cloud.domain.formatFileSize
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Check
import com.lin0721.linmusic.core.ui.icons.Delete

// 5 个分类的图例色，复用首页功能入口卡片已有的策展色，不新造颜色
private val CacheAudioColor: Color @Composable @ReadOnlyComposable get() = MelodiaColors.Accent
private val CacheImageColor = ForYouHotColor
private val CacheLogColor = ForYouRadarColor
private val CacheUpdateColor = ForYouRoamingColor
private val CacheOtherColor: Color @Composable @ReadOnlyComposable get() = MelodiaColors.TextSecondary

// 待确认的清理操作带二次确认
private data class PendingClear(val title: String, val message: String, val action: () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageSettingsView(viewModel: SettingsViewModel, context: Context) {
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val currentMaxSize by viewModel.audioCacheMaxSize.collectAsStateWithLifecycle()
    val audioCacheSize by viewModel.audioCacheSize.collectAsStateWithLifecycle()
    val imageCacheSize by viewModel.imageCacheSize.collectAsStateWithLifecycle()
    val logCacheSize by viewModel.logCacheSize.collectAsStateWithLifecycle()
    val updatePackageSize by viewModel.updatePackageSize.collectAsStateWithLifecycle()
    val otherCacheSize by viewModel.otherCacheSize.collectAsStateWithLifecycle()
    val totalCacheSize by viewModel.totalCacheSize.collectAsStateWithLifecycle()
    var showSheet by remember { mutableStateOf(false) }
    var pendingClear by remember { mutableStateOf<PendingClear?>(null) }
    val ns = S.settingsDetail.networkStorage
    val common = S.common
    val sectionTitles = SettingsSubMenu.DOWNLOAD_STORAGE.localizedSectionTitles()

    LaunchedEffect(Unit) {
        viewModel.loadStorageStats(context)
    }

    val currentSizeStr = when (currentMaxSize) {
        500 * 1024 * 1024L -> "500 MB"
        1024 * 1024 * 1024L -> "1 GB"
        2 * 1024 * 1024 * 1024L -> "2 GB"
        5 * 1024 * 1024 * 1024L -> "5 GB"
        Long.MAX_VALUE -> ns.unlimitedSize
        else -> "${currentMaxSize / (1024 * 1024)} MB"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsPageColumn {
            item {
                SettingsGroupCard(sectionTitles[1]) {
                    CacheUsageBar(
                        totalSize = totalCacheSize,
                        audioCacheSize = audioCacheSize,
                        imageCacheSize = imageCacheSize,
                        logCacheSize = logCacheSize,
                        updatePackageSize = updatePackageSize,
                        otherCacheSize = otherCacheSize
                    )
                    HorizontalDivider(color = MelodiaColors.Divider)

                    // 一键清理全部
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                pendingClear = PendingClear(
                                    title = ns.clearAllTitle,
                                    message = ns.clearAllConfirm
                                ) { viewModel.clearApplicationCache(context) }
                            }
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ns.clearAllTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                            Text(ns.clearAllSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                        Icon(
                            imageVector = MelodiaIcons.Delete,
                            contentDescription = null,
                            tint = MelodiaColors.AccentText
                        )
                    }

                    HorizontalDivider(color = MelodiaColors.Divider)
                    CacheCategoryRow(
                        title = ns.audioCacheTitle,
                        subtitle = ns.audioCacheSubtitle,
                        sizeBytes = audioCacheSize,
                        onClear = {
                            pendingClear = PendingClear(
                                title = ns.clearAudioCacheTitle,
                                message = ns.clearAudioCacheConfirm
                            ) { viewModel.clearAudioCacheOnly(context) }
                        }
                    )

                    HorizontalDivider(color = MelodiaColors.Divider)
                    CacheCategoryRow(
                        title = ns.imageCacheTitle,
                        subtitle = ns.imageCacheSubtitle,
                        sizeBytes = imageCacheSize,
                        onClear = {
                            pendingClear = PendingClear(
                                title = ns.clearImageCacheTitle,
                                message = ns.clearImageCacheConfirm
                            ) { viewModel.clearImageCacheOnly(context) }
                        }
                    )

                    HorizontalDivider(color = MelodiaColors.Divider)
                    CacheCategoryRow(
                        title = ns.logFilesTitle,
                        subtitle = ns.logFilesSubtitle,
                        sizeBytes = logCacheSize,
                        onClear = {
                            pendingClear = PendingClear(
                                title = ns.clearLogFilesTitle,
                                message = ns.clearLogFilesConfirm
                            ) { viewModel.clearLogCacheOnly() }
                        }
                    )

                    HorizontalDivider(color = MelodiaColors.Divider)
                    CacheCategoryRow(
                        title = ns.updateApkTitle,
                        subtitle = ns.updateApkSubtitle,
                        sizeBytes = updatePackageSize,
                        onClear = {
                            pendingClear = PendingClear(
                                title = ns.clearUpdateApkTitle,
                                message = ns.clearUpdateApkConfirm
                            ) { viewModel.clearUpdatePackages(context) }
                        }
                    )

                    HorizontalDivider(color = MelodiaColors.Divider)
                    CacheCategoryRow(
                        title = ns.otherTempTitle,
                        subtitle = ns.otherTempSubtitle,
                        sizeBytes = otherCacheSize,
                        onClear = {
                            pendingClear = PendingClear(
                                title = ns.clearOtherTempTitle,
                                message = ns.clearOtherTempConfirm
                            ) { viewModel.clearOtherTempFiles(context) }
                        }
                    )

                    HorizontalDivider(color = MelodiaColors.Divider)

                    // 缓存大小上限设置行
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSheet = true }
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(ns.maxAudioCacheTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                            Text(ns.currentLimitSubtitle(currentSizeStr), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                        Text(
                            text = ns.modifyButton,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // 缓存上限选择弹层
        if (showSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showSheet = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.background,
                shape = BottomSheetShape,
                dragHandle = { MelodiaDragHandle() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = MelodiaSpacing.lg, end = MelodiaSpacing.lg, bottom = MelodiaSpacing.lg)
                ) {
                    Text(
                        text = ns.maxAudioCacheTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(bottom = MelodiaSpacing.md)
                    )

                    val options = listOf(
                        500 * 1024 * 1024L to "500 MB",
                        1024 * 1024 * 1024L to "1 GB",
                        2 * 1024 * 1024 * 1024L to "2 GB",
                        5 * 1024 * 1024 * 1024L to "5 GB",
                        Long.MAX_VALUE to ns.unlimitedSize
                    )
                    options.forEach { (size, label) ->
                        val isSelected = currentMaxSize == size
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateAudioCacheMaxSize(context, size)
                                    showSheet = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp
                            )
                            if (isSelected) {
                                Icon(MelodiaIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // 清理二次确认
        pendingClear?.let { pending ->
            ClearConfirmDialog(
                title = pending.title,
                message = pending.message,
                onConfirm = {
                    pending.action()
                    pendingClear = null
                },
                onDismiss = { pendingClear = null }
            )
        }

        // 加载指示器
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

// 总占用分段进度条：按各分类占比拉伸色块，下方配图例，数据全为 0 时退化成一条灰底
@Composable
private fun CacheUsageBar(
    totalSize: Long,
    audioCacheSize: Long,
    imageCacheSize: Long,
    logCacheSize: Long,
    updatePackageSize: Long,
    otherCacheSize: Long
) {
    val ns = S.settingsDetail.networkStorage
    val categories = listOf(
        Triple(ns.audioCacheTitle, audioCacheSize, CacheAudioColor),
        Triple(ns.imageCacheTitle, imageCacheSize, CacheImageColor),
        Triple(ns.logFilesTitle, logCacheSize, CacheLogColor),
        Triple(ns.updateApkTitle, updatePackageSize, CacheUpdateColor),
        Triple(ns.otherTempTitle, otherCacheSize, CacheOtherColor)
    )

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(
            text = ns.totalUsedSubtitle(formatFileSize(totalSize)),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(MelodiaSpacing.sm))

        if (totalSize > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
            ) {
                categories.forEach { (_, size, color) ->
                    if (size > 0) {
                        Box(
                            modifier = Modifier
                                .weight(size.toFloat())
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }

        Spacer(modifier = Modifier.height(MelodiaSpacing.sm))

        categories.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.md)
            ) {
                rowItems.forEach { (label, size, color) ->
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$label ${formatFileSize(size)}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

// 分类占用行：展示大小并支持单独清理，清空后大小行会立即归零
@Composable
private fun CacheCategoryRow(
    title: String,
    subtitle: String,
    sizeBytes: Long,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = sizeBytes > 0) { onClear() }
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = MelodiaSpacing.md)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        Text(
            text = formatFileSize(sizeBytes),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
        if (sizeBytes > 0) {
            Spacer(modifier = Modifier.width(MelodiaSpacing.sm))
            Icon(
                imageVector = MelodiaIcons.Delete,
                contentDescription = S.settingsDetail.networkStorage.clearTargetAction(title),
                tint = MelodiaColors.AccentText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// 清理操作二次确认
@Composable
private fun ClearConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val ns = S.settingsDetail.networkStorage
    val common = S.common
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
        text = { Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp) },
        confirmButton = {
            MelodiaTextButton(onClick = onConfirm) {
                Text(ns.clearCacheAction, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            MelodiaTextButton(onClick = onDismiss) {
                Text(common.cancel, color = MaterialTheme.colorScheme.onSurface)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium
    )
}
