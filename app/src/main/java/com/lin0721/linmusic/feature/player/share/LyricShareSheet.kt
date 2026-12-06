package com.lin0721.linmusic.feature.player.share

import android.Manifest
import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Velocity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.lin0721.linmusic.MelodiaToastHost
import com.lin0721.linmusic.R
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.player.domain.LyricLine
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.share.LyricShareSelection
import com.lin0721.linmusic.core.share.ShareCardBackground
import com.lin0721.linmusic.core.share.ShareCardKind
import com.lin0721.linmusic.core.share.ShareCardMessageCodec
import com.lin0721.linmusic.core.share.ShareCardRatio
import com.lin0721.linmusic.core.share.ShareCardStyle
import com.lin0721.linmusic.core.share.SongShareLink
import com.lin0721.linmusic.core.share.ui.ShareCardArt
import com.lin0721.linmusic.core.share.ui.ShareCardExportSurface
import com.lin0721.linmusic.core.share.ui.ShareCardTypography
import com.lin0721.linmusic.core.share.ui.rememberShareCardCapture
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.extractShareColorsFromUrl
import com.lin0721.linmusic.feature.message.domain.MessageUser
import com.lin0721.linmusic.feature.message.ui.ShareToFriendSheet
import com.lin0721.linmusic.feature.message.ui.ShareToFriendViewModel
import com.lin0721.linmusic.rememberGlobalToastMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

private const val TAG = "LyricShareSheet"
private const val SENT_NOTICE_DURATION_MS = 2500L

private enum class ShareStep { SELECT, PREVIEW }

private enum class ExportAction { SAVE, SHARE }

internal data class ShareSentNotice(
    val id: Long,
    val user: MessageUser
)

private object SharePaletteCache {
    private val cache = LruCache<String, List<Color>>(64)
    fun get(url: String): List<Color>? = cache.get(url)
    fun put(url: String, colors: List<Color>) {
        cache.put(url, colors)
    }
}

// 统一加载分享卡片所需封面与取色板，聊天列表滚动复用时避免重复量化取色
@Composable
fun rememberShareCardArt(coverUrl: String?, coverSizePx: Int = 1080): ShareCardArt {
    val context = LocalContext.current
    val canonicalUrl = remember(coverUrl) {
        coverUrl?.takeIf { it.isNotBlank() }?.substringBefore("?param=").orEmpty()
    }
    var cover by remember(canonicalUrl, coverSizePx) { mutableStateOf<Painter?>(null) }
    var palette by remember(canonicalUrl) {
        mutableStateOf(if (canonicalUrl.isNotEmpty()) SharePaletteCache.get(canonicalUrl) ?: emptyList() else emptyList())
    }
    LaunchedEffect(canonicalUrl, coverSizePx) {
        if (canonicalUrl.isEmpty()) {
            cover = null
            palette = emptyList()
            return@LaunchedEffect
        }
        cover = loadCoverPainter(context, canonicalUrl, coverSizePx)
        val cached = SharePaletteCache.get(canonicalUrl)
        if (cached != null) {
            palette = cached
        } else {
            val extracted = withContext(Dispatchers.Default) {
                extractShareColorsFromUrl(context, canonicalUrl)
            }
            SharePaletteCache.put(canonicalUrl, extracted)
            palette = extracted
        }
    }
    val logo = painterResource(R.drawable.ic_share_logo)
    return remember(cover, palette, logo) { ShareCardArt(cover, logo, palette) }
}

@Composable
fun TrackShareCardSheet(
    track: Track,
    isNetease: Boolean = track.id > 0L,
    songLink: String? = null,
    qrUrl: String? = null,
    onDismiss: () -> Unit,
    onNavigateToPrivateChat: (Long) -> Unit = {}
) {
    val shareSongId = track.id.takeIf { isNetease && it > 0L }
    val artistText = track.ar.joinToString(" / ") { it.name }
    val resolvedSongLink = songLink?.takeIf { it.isNotBlank() } ?: shareSongId?.let(SongShareLink::netease)
    val resolvedQrUrl = qrUrl?.takeIf { it.isNotBlank() }
        ?: SongShareLink.qrShareUrlFromLink(resolvedSongLink, track.name, artistText)
    LyricShareSheet(
        lyrics = emptyList(),
        currentIndex = 0,
        title = track.name,
        artist = artistText,
        coverUrl = track.al.picUrl,
        durationMs = track.dt,
        songLink = resolvedSongLink,
        qrUrl = resolvedQrUrl,
        songId = shareSongId,
        initialKind = ShareCardKind.SONG,
        onDismiss = onDismiss,
        onNavigateToPrivateChat = onNavigateToPrivateChat
    )
}

// 歌词分享：先选句，再挑样式导出；没有可选歌词时直接进歌曲卡
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricShareSheet(
    lyrics: List<LyricLine>,
    currentIndex: Int,
    title: String,
    artist: String,
    coverUrl: String,
    durationMs: Long,
    songLink: String? = null,
    qrUrl: String? = null,
    songId: Long? = null,
    initialKind: ShareCardKind = ShareCardKind.LYRIC,
    onDismiss: () -> Unit,
    onNavigateToPrivateChat: (Long) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasLyrics = remember(lyrics) { lyrics.any { LyricShareSelection.isSelectable(it) } }
    val validSongId = songId?.takeIf { it > 0L }
    val validSongLink = songLink?.takeIf { it.isNotBlank() }
    val validQrUrl = remember(qrUrl, validSongLink, title, artist) {
        qrUrl?.takeIf { it.isNotBlank() }
            ?: SongShareLink.qrShareUrlFromLink(validSongLink, title, artist)
    }
    val settingsPreferences: SettingsPreferences = koinInject()
    val persistedShareWithLink by settingsPreferences.shareImageWithLink.collectAsStateWithLifecycle(initialValue = false)
    // 本地乐观状态，避免快速切换开关或立即导出时读到尚未落盘的旧值
    var showQrCode by remember { mutableStateOf(persistedShareWithLink) }
    LaunchedEffect(persistedShareWithLink) {
        showQrCode = persistedShareWithLink
    }
    val activeQrUrl = validQrUrl?.takeIf { showQrCode }
    val shareToFriendViewModel: ShareToFriendViewModel = koinViewModel()
    val friendUiState by shareToFriendViewModel.uiState.collectAsStateWithLifecycle()
    var showFriendSheet by remember { mutableStateOf(false) }
    var sentNotice by remember { mutableStateOf<ShareSentNotice?>(null) }
    var nextSentNoticeId by remember { mutableStateOf(0L) }

    LaunchedEffect(validSongId) {
        if (validSongId != null) {
            shareToFriendViewModel.loadIfNeeded()
        }
    }

    if (validSongId != null) {
        LaunchedEffect(shareToFriendViewModel) {
            shareToFriendViewModel.toastEvent.collect { ToastManager.showToast(it) }
        }
        LaunchedEffect(shareToFriendViewModel) {
            shareToFriendViewModel.shareCompleted.collect { recipient ->
                showFriendSheet = false
                nextSentNoticeId += 1L
                sentNotice = ShareSentNotice(id = nextSentNoticeId, user = recipient)
            }
        }
    }

    // 连续发送同一个好友也需重新计时，靠自增 id 驱动协程重启
    LaunchedEffect(sentNotice?.id) {
        val current = sentNotice ?: return@LaunchedEffect
        delay(SENT_NOTICE_DURATION_MS)
        if (sentNotice?.id == current.id) {
            sentNotice = null
        }
    }

    // 歌曲卡入口直接进预览，切到歌词卡时沿用默认选中的当前句
    val startWithLyric = hasLyrics && initialKind == ShareCardKind.LYRIC
    var step by remember { mutableStateOf(if (startWithLyric) ShareStep.SELECT else ShareStep.PREVIEW) }
    var pick by remember { mutableStateOf(LyricShareSelection.initial(lyrics, currentIndex)) }
    var kind by remember { mutableStateOf(if (startWithLyric) ShareCardKind.LYRIC else ShareCardKind.SONG) }
    val styleByKind = remember { mutableStateOf(mapOf(ShareCardKind.SONG to 0, ShareCardKind.LYRIC to 0)) }
    var background by remember { mutableStateOf<ShareCardBackground>(ShareCardBackground.Auto) }
    var ratio by remember { mutableStateOf(ShareCardRatio.PORTRAIT) }
    var typography by remember { mutableStateOf(ShareCardTypography()) }
    var exporting by remember { mutableStateOf(false) }
    var pendingSave by remember { mutableStateOf(false) }

    val art = rememberShareCardArt(coverUrl)

    val styles = ShareCardStyle.of(kind)
    val style = styles[(styleByKind.value[kind] ?: 0).coerceIn(0, styles.lastIndex)]
    val content = remember(lyrics, pick, title, artist, durationMs) {
        LyricShareSelection.content(title, artist, lyrics, pick, durationMs)
    }
    val capture = rememberShareCardCapture()

    fun buildShareNote(): String {
        val shareContent = if (kind == ShareCardKind.SONG) {
            content.copy(lines = emptyList(), lineBefore = null, lineAfter = null)
        } else {
            content
        }
        return ShareCardMessageCodec.encode(
            style = style,
            background = background,
            ratio = ratio,
            typography = typography,
            content = shareContent
        )
    }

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
                val name = "${title}_${shareStrings.shareCardStyleLabel(style)}"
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
            ShareCardExportSurface(capture, content, style, background, ratio, art, typography, qrUrl = activeQrUrl)
            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "shareStep"
            ) { target ->
                when (target) {
                    ShareStep.SELECT -> LyricSelectPage(
                        lyrics = lyrics,
                        pick = pick,
                        tint = art.palette.firstOrNull(),
                        onToggle = { index, translation ->
                            val next = if (translation) {
                                LyricShareSelection.toggleTranslation(lyrics, pick, index)
                            } else {
                                LyricShareSelection.toggleOriginal(lyrics, pick, index)
                            }
                            if (next == pick && index !in pick.lineIndices) {
                                ToastManager.showToast(AppI18n.current.player.share.maxLinesSelectedToast(LyricShareSelection.MAX_LINES))
                            }
                            pick = next
                        },
                        onClose = onDismiss,
                        onContinue = {
                            kind = ShareCardKind.LYRIC
                            step = ShareStep.PREVIEW
                        }
                    )
                    ShareStep.PREVIEW -> ShareCardPreviewPage(
                        content = content,
                        art = art,
                        kind = kind,
                        hasLyrics = hasLyrics && !pick.isEmpty,
                        styleIndex = styleByKind.value[kind] ?: 0,
                        background = background,
                        ratio = ratio,
                        typography = typography,
                        blurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && art.cover != null,
                        exporting = exporting,
                        songLink = validSongLink,
                        qrUrl = validQrUrl,
                        showQrCode = showQrCode,
                        onShowQrCodeChange = { enabled ->
                            showQrCode = enabled
                            scope.launch { settingsPreferences.saveShareImageWithLink(enabled) }
                        },
                        showFriendBar = validSongId != null,
                        friendUiState = friendUiState,
                        sentNotice = sentNotice,
                        onNavigateToPrivateChat = { uid ->
                            sentNotice = null
                            onDismiss()
                            onNavigateToPrivateChat(uid)
                        },
                        onSendToFriend = { uid ->
                            if (validSongId != null) {
                                shareToFriendViewModel.shareSong(
                                    userId = uid,
                                    songId = validSongId,
                                    songName = title,
                                    note = buildShareNote()
                                )
                            }
                        },
                        onOpenMoreFriends = { showFriendSheet = true },
                        onKindChange = { kind = it },
                        onStyleIndexChange = { styleByKind.value = styleByKind.value + (kind to it) },
                        onBackgroundChange = { background = it },
                        onRatioChange = { ratio = it },
                        onTypographyChange = { typography = it },
                        onEditLyrics = if (hasLyrics) ({ step = ShareStep.SELECT }) else null,
                        onSave = { pendingSave = true },
                        onShare = { export(ExportAction.SHARE) }
                    )
                }
            }
            // 弹窗是独立窗口，会盖住主界面的提示条，这里再挂一份
            MelodiaToastHost(rememberGlobalToastMessage())
        }
    }

    if (showFriendSheet && validSongId != null) {
        ShareToFriendSheet(
            songId = validSongId,
            songName = title,
            note = buildShareNote(),
            handleToasts = false,
            viewModel = shareToFriendViewModel,
            onDismiss = { showFriendSheet = false }
        )
    }
}

private suspend fun loadCoverPainter(context: android.content.Context, url: String, sizePx: Int = 1080): Painter? = try {
    val request = ImageRequest.Builder(context)
        .data(url.substringBefore("?param="))
        .size(sizePx, sizePx)
        .allowHardware(false)
        .build()
    context.imageLoader.execute(request).image?.toBitmap()?.let { BitmapPainter(it.asImageBitmap()) }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    AppLogger.w(TAG, "加载分享封面失败", e)
    null
}
