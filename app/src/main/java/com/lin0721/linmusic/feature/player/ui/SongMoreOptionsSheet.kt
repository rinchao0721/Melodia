package com.lin0721.linmusic.feature.player.ui

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import androidx.compose.material3.ButtonDefaults
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.MelodiaOutlinedButton
import com.lin0721.linmusic.core.ui.components.MelodiaSwitch
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.window.Dialog
import com.lin0721.linmusic.core.model.DOWNLOAD_QUALITY_LEVELS
import com.lin0721.linmusic.core.model.getQualityDisplayName
import com.lin0721.linmusic.core.model.qualityRank
import com.lin0721.linmusic.core.plugin.LocalPluginCommands
import com.lin0721.linmusic.core.plugin.PluginMenuLocation
import com.lin0721.linmusic.core.plugin.pluginSongArgs
import com.lin0721.linmusic.core.plugin.rememberPluginCommands
import com.lin0721.linmusic.core.player.PersonalFmMode
import com.lin0721.linmusic.core.player.PodcastSpeedPolicy
import com.lin0721.linmusic.core.player.formatSleepTimerRemaining
import kotlinx.coroutines.launch
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.AddToQueue
import com.lin0721.linmusic.core.ui.icons.Subtitles
import com.lin0721.linmusic.core.ui.icons.Check
import com.lin0721.linmusic.core.ui.icons.Close
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.core.ui.icons.Album
import com.lin0721.linmusic.core.ui.icons.Clock
import com.lin0721.linmusic.core.ui.icons.Group
import com.lin0721.linmusic.core.ui.icons.Sparkle
import com.lin0721.linmusic.core.ui.icons.Tune

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SongMoreOptionsSheet(
    title: String,
    artist: String,
    coverUrl: String,
    albumName: String,
    isLiked: Boolean,
    sleepTimerRemaining: Long,
    currentQuality: String,
    // 本地歌曲未匹配到云端：没有网易 songId，依赖云端数据的操作全部隐藏
    isLocalOnly: Boolean,
    isExternal: Boolean = false,
    isKugou: Boolean = false,
    // 播客节目：专辑、歌手、收藏到歌单、心动模式、相似歌曲、播放音质、小歌词不适用，保留下载能力
    isPodcast: Boolean = false,
    playbackSpeed: Float = PodcastSpeedPolicy.DEFAULT_SPEED,
    onSpeedClick: (() -> Unit)? = null,
    defaultDownloadQuality: String = "lossless",
    askDownloadQuality: Boolean = true,
    showMiniLyric: Boolean = true,
    onToggleMiniLyric: (Boolean) -> Unit,
    onToggleLike: () -> Unit,
    onAlbumClick: () -> Unit,
    onArtistClick: () -> Unit,
    onShowTimerClick: () -> Unit,
    onQualitySelected: (String) -> Unit,
    isIntelligence: Boolean,
    onToggleIntelligence: (Boolean) -> Unit,
    onStartSimilarRoaming: () -> Unit,
    onInsertSimilarSongs: () -> Unit,
    onCollectClick: () -> Unit,
    onShareClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onDefaultDownloadClick: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onListenTogetherClick: () -> Unit = {},
    songId: Long? = null,
    isPersonalFm: Boolean = false,
    personalFmMode: PersonalFmMode = PersonalFmMode.DEFAULT,
    onPersonalFmModeClick: () -> Unit = {},
    onDisablePersonalFm: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MelodiaColors.Background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() },
        contentWindowInsets = { WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom) }
    ) {
        val nestedScrollConnection = remember(sheetState) {
            object : NestedScrollConnection {
                override suspend fun onPreFling(available: Velocity): Velocity {
                    // 全展开时拦截向上未消费惯性，防止速度回弹传递给底栏引发物理动画死循环
                    return if (available.y < 0 && sheetState.targetValue == SheetValue.Expanded) {
                        available
                    } else {
                        Velocity.Zero
                    }
                }
            }
        }

        val maxSheetContentHeight = (LocalConfiguration.current.screenHeightDp * 0.85f).dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetContentHeight)
                .nestedScroll(nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = MelodiaSpacing.md)
        ) {
            // 头部：封面 + 歌曲名 + 歌手名
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubcomposeAsyncImage(
                    model = coverUrl.ifEmpty { null },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    loading = { CoverPlaceholder() },
                    error = { CoverPlaceholder() },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(RadiusCompact))
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = MelodiaColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = artist,
                        color = MelodiaColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                color = MelodiaColors.Divider,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = MelodiaSpacing.sm)
            )

            if (isLocalOnly && !isExternal) {
                Text(
                    text = "本地歌曲未匹配到云端信息，仅支持部分操作",
                    color = MelodiaColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }

            if (!isLocalOnly) {
                if (!isPodcast) {
                    // 1. 专辑信息项
                    OptionRow(
                        icon = MelodiaIcons.Album,
                        text = "专辑: $albumName",
                        onClick = {
                            scope.launch {
                                sheetState.hide()
                                onDismiss()
                                onAlbumClick()
                            }
                        }
                    )

                    // 2. 歌手信息项
                    OptionRow(
                        icon = MelodiaIcons.Person,
                        text = "歌手: $artist",
                        onClick = {
                            scope.launch {
                                sheetState.hide()
                                onDismiss()
                                onArtistClick()
                            }
                        }
                    )


                }
            }

            // 3. 收藏到歌单（网易云与酷狗/外部曲目均可收藏）
            if ((!isLocalOnly || isExternal) && !isPodcast) {
                OptionRow(
                    icon = MelodiaIcons.PlaylistAdd,
                    text = "收藏到歌单",
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                            onCollectClick()
                        }
                    }
                )
            }

            // 4. 心动模式：开=以当前歌曲为种子开启，关=恢复开启前的队列
            // 酷狗与未匹配本地歌曲无法作为种子开启，网易云已处于心动模式时仍保留关闭入口
            if (!isPodcast && !isKugou && (!isLocalOnly || isIntelligence)) {
                OptionRow(
                    icon = MelodiaIcons.Sparkle,
                    text = if (isIntelligence) "关闭心动模式" else "打开心动模式",
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                            onToggleIntelligence(!isIntelligence)
                        }
                    }
                )
            }

            if (isPersonalFm) {
                OptionRow(
                    icon = MelodiaIcons.Radio,
                    text = "切换FM模式 (${personalFmMode.displayName})",
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                            onPersonalFmModeClick()
                        }
                    }
                )
                OptionRow(
                    icon = MelodiaIcons.Close,
                    text = "退出私人FM",
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                            onDisablePersonalFm()
                        }
                    }
                )
            }

            // 6. 分享（网易云与外部平台歌曲均支持生成分享卡片）
            if (!isLocalOnly || isExternal) {
                OptionRow(
                    icon = MelodiaIcons.Share,
                    text = "分享",
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                            onShareClick()
                        }
                    }
                )
            }

            if (!isLocalOnly) {
                if (!isPodcast && !isKugou) {
                    // 5. 开始相似歌曲漫游
                    OptionRow(
                        icon = MelodiaIcons.Explore,
                        text = "开始相似歌曲漫游",
                        onClick = {
                            scope.launch {
                                sheetState.hide()
                                onDismiss()
                                onStartSimilarRoaming()
                            }
                        }
                    )

                    // 5. 插播相似歌曲
                    OptionRow(
                        icon = MelodiaIcons.AddToQueue,
                        text = "插播相似歌曲",
                        onClick = {
                            scope.launch {
                                sheetState.hide()
                                onDismiss()
                                onInsertSimilarSongs()
                            }
                        }
                    )


                }

                // 仅网易云歌曲：酷狗及外部平台歌曲不支持一起听
                if (!isPodcast && !isKugou && (songId ?: 0L) > 0L) {
                    OptionRow(
                        icon = MelodiaIcons.Group,
                        text = "一起听",
                        onClick = {
                            scope.launch {
                                sheetState.hide()
                                onDismiss()
                                onListenTogetherClick()
                            }
                        }
                    )
                }

                // 下载（普通歌曲与播客均支持：未开启“下载前询问音质”时点击直接按默认下载音质入队，长按或点右侧可手动选音质）
                val directDownload = !askDownloadQuality && onDefaultDownloadClick != null
                OptionRow(
                    icon = MelodiaIcons.Download,
                    text = if (isPodcast) "下载节目" else "下载",
                    subtitle = if (directDownload) "默认音质：${getQualityDisplayName(defaultDownloadQuality)}" else null,
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                            if (directDownload) onDefaultDownloadClick!!.invoke() else onDownloadClick()
                        }
                    },
                    onLongClick = if (directDownload) {
                        {
                            scope.launch {
                                sheetState.hide()
                                onDismiss()
                                onDownloadClick()
                            }
                        }
                    } else null,
                    trailing = if (directDownload) {
                        {
                            MelodiaOutlinedButton(
                                onClick = {
                                    scope.launch {
                                        sheetState.hide()
                                        onDismiss()
                                        onDownloadClick()
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MelodiaColors.TextSecondary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 28.dp)
                            ) {
                                Text("选音质", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    } else null
                )

                if (!isPodcast) {
                    // 7. 音质（带有 VIP Tag）
                    var showQualityDialog by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showQualityDialog = true
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = MelodiaIcons.Tune,
                            contentDescription = null,
                            tint = MelodiaColors.TextPrimary.copy(alpha = 0.7f),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "音质: ${getQualityDisplayName(currentQuality)}",
                            color = MelodiaColors.TextPrimary,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f)
                        )
                        // VIP Tag
                        if (qualityRank(currentQuality) >= qualityRank("lossless")) {
                            Box(
                                modifier = Modifier
                                    .border(1.dp, MelodiaColors.Accent, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "VIP",
                                    color = MelodiaColors.AccentText,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (showQualityDialog) {
                        val qualitySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                        val qualities = DOWNLOAD_QUALITY_LEVELS.map { it to getQualityDisplayName(it) }
                        ModalBottomSheet(
                            onDismissRequest = { showQualityDialog = false },
                            sheetState = qualitySheetState,
                            containerColor = MelodiaColors.Background,
                            shape = BottomSheetShape,
                            dragHandle = { MelodiaDragHandle() }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .navigationBarsPadding()
                                    .padding(start = MelodiaSpacing.lg, end = MelodiaSpacing.lg, bottom = MelodiaSpacing.lg)
                            ) {
                                Text(
                                    text = "选择播放音质",
                                    color = MelodiaColors.TextPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(bottom = MelodiaSpacing.md)
                                )
                                qualities.forEach { pair ->
                                    val key = pair.first
                                    val label = pair.second
                                    val isSelected = currentQuality == key
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onQualitySelected(key)
                                                scope.launch {
                                                    qualitySheetState.hide()
                                                    showQualityDialog = false
                                                }
                                            }
                                            .padding(vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSelected) MelodiaColors.AccentText else MelodiaColors.TextPrimary,
                                            fontSize = 15.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = MelodiaIcons.Check,
                                                contentDescription = null,
                                                tint = MelodiaColors.Accent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

                // 插件命令，播客节目不是歌曲
                if (!isPodcast) {
                    val pluginCommands = LocalPluginCommands.current
                    rememberPluginCommands(PluginMenuLocation.SONG).forEach { item ->
                        OptionRow(
                            icon = MelodiaIcons.Plugin,
                            text = item.title,
                            onClick = {
                                scope.launch {
                                    sheetState.hide()
                                    onDismiss()
                                    pluginCommands?.run(item, pluginSongArgs(songId, title, artist, albumName, coverUrl))
                                }
                            }
                        )
                    }
                }

                // 播客倍速入口
                if (isPodcast && onSpeedClick != null) {
                    OptionRow(
                        icon = MelodiaIcons.Tune,
                        text = "播放倍速: ${PodcastSpeedPolicy.format(playbackSpeed)}",
                        onClick = {
                            scope.launch {
                                sheetState.hide()
                                onDismiss()
                                onSpeedClick()
                            }
                        }
                    )
                }

                // 9. 定时关闭
                val timerText = if (sleepTimerRemaining > 0L) {
                    "定时关闭 (${formatSleepTimerRemaining(sleepTimerRemaining)})"
                } else {
                    "定时关闭"
                }
                OptionRow(
                    icon = MelodiaIcons.Clock,
                    text = timerText,
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                            onShowTimerClick()
                        }
                    }
                )

                // 10. 播放页小歌词开关
                if (!isPodcast) Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleMiniLyric(!showMiniLyric) }
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = MelodiaIcons.Subtitles,
                        contentDescription = null,
                        tint = MelodiaColors.TextPrimary.copy(alpha = 0.7f),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "播放页小歌词",
                        color = MelodiaColors.TextPrimary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    MelodiaSwitch(
                        checked = showMiniLyric,
                        onCheckedChange = onToggleMiniLyric
                    )
                }
        }
    }
}


@Composable
private fun OptionRow(
    icon: ImageVector,
    text: String,
    subtitle: String? = null,
    onLongClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onClick)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickModifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MelodiaColors.TextPrimary.copy(alpha = 0.7f),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                color = MelodiaColors.TextPrimary,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = MelodiaColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}
