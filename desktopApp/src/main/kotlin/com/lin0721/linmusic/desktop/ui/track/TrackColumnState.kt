package com.lin0721.linmusic.desktop.ui.track

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lin0721.linmusic.desktop.data.DesktopPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// 仅由桌面端根组件提供，单测或无偏好上下文时回落为 null
val LocalDesktopPreferences = staticCompositionLocalOf<DesktopPreferences?> { null }

// 列表页类型，决定列宽持久化键
enum class TrackListPage {
    PLAYLIST,
    ALBUM,
    LOCAL_LIBRARY,
    LOCAL_PLAYLIST,
    DAILY_RECOMMEND,
    CLOUD_KUGOU,
    CLOUD_NETEASE,
    STYLE_DETAIL
}

enum class TrackResizableColumn {
    TITLE,
    ALBUM,
    ADDED
}

@Immutable
data class TrackColumnWidths(
    val title: Dp? = null,
    val album: Dp? = null,
    val added: Dp? = null
) {
    fun withColumn(column: TrackResizableColumn, width: Dp?): TrackColumnWidths = when (column) {
        TrackResizableColumn.TITLE -> copy(title = width?.coerceAtLeast(MIN_TITLE_WIDTH))
        TrackResizableColumn.ALBUM -> copy(album = width?.coerceAtLeast(MIN_ALBUM_WIDTH))
        TrackResizableColumn.ADDED -> copy(added = width?.coerceAtLeast(MIN_ADDED_WIDTH))
    }

    companion object {
        val MIN_TITLE_WIDTH = 160.dp
        val MIN_ALBUM_WIDTH = 100.dp
        val MIN_ADDED_WIDTH = 80.dp
        val DEFAULT_ADDED_WIDTH = 120.dp
        val MAX_STORED_WIDTH = 4000.dp
    }
}

object TrackColumnWidthsCodec {
    fun encode(widths: TrackColumnWidths): String = buildList {
        widths.title?.let { add("title=${it.coerceAtLeast(TrackColumnWidths.MIN_TITLE_WIDTH).value.roundToInt()}") }
        widths.album?.let { add("album=${it.coerceAtLeast(TrackColumnWidths.MIN_ALBUM_WIDTH).value.roundToInt()}") }
        widths.added?.let { add("added=${it.coerceAtLeast(TrackColumnWidths.MIN_ADDED_WIDTH).value.roundToInt()}") }
    }.joinToString(";")

    fun decode(raw: String?): TrackColumnWidths {
        if (raw.isNullOrBlank()) return TrackColumnWidths()
        var title: Dp? = null
        var album: Dp? = null
        var added: Dp? = null
        raw.split(';').forEach { entry ->
            val parts = entry.split('=', limit = 2)
            if (parts.size != 2) return@forEach
            val key = parts[0].trim()
            val parsed = parts[1].trim().toFloatOrNull()?.takeIf { it.isFinite() && it >= 0f } ?: return@forEach
            when (key) {
                "title" -> title = parsed.dp.coerceIn(TrackColumnWidths.MIN_TITLE_WIDTH, TrackColumnWidths.MAX_STORED_WIDTH)
                "album" -> album = parsed.dp.coerceIn(TrackColumnWidths.MIN_ALBUM_WIDTH, TrackColumnWidths.MAX_STORED_WIDTH)
                "added" -> added = parsed.dp.coerceIn(TrackColumnWidths.MIN_ADDED_WIDTH, TrackColumnWidths.MAX_STORED_WIDTH)
            }
        }
        return TrackColumnWidths(title = title, album = album, added = added)
    }
}

@Immutable
data class TrackColumnLayout(
    val titleWidth: Dp,
    val albumWidth: Dp,
    val addedWidth: Dp,
    val contentWidth: Dp
) {
    fun widthOf(column: TrackResizableColumn): Dp = when (column) {
        TrackResizableColumn.TITLE -> titleWidth
        TrackResizableColumn.ALBUM -> albumWidth
        TrackResizableColumn.ADDED -> addedWidth
    }
}

private const val LEADING_FIXED_DP = 88f // 序号 32dp + 封面槽 56dp
private const val TITLE_WEIGHT_RATIO = 0.45f / (0.45f + 0.35f)

fun resolveTrackColumnLayout(
    viewportWidth: Dp,
    widths: TrackColumnWidths,
    showAdded: Boolean
): TrackColumnLayout {
    val safeViewport = viewportWidth.coerceAtLeast(0.dp)
    val addedWidth = if (showAdded) {
        (widths.added ?: TrackColumnWidths.DEFAULT_ADDED_WIDTH).coerceAtLeast(TrackColumnWidths.MIN_ADDED_WIDTH)
    } else {
        0.dp
    }
    val fixedTitle = widths.title?.coerceAtLeast(TrackColumnWidths.MIN_TITLE_WIDTH)
    val fixedAlbum = widths.album?.coerceAtLeast(TrackColumnWidths.MIN_ALBUM_WIDTH)
    val fixedTaken = LEADING_FIXED_DP.dp + addedWidth + (fixedTitle ?: 0.dp) + (fixedAlbum ?: 0.dp)
    val remaining = (safeViewport - fixedTaken).coerceAtLeast(0.dp)

    val resolvedTitle: Dp
    val resolvedAlbum: Dp
    when {
        fixedTitle != null && fixedAlbum != null -> {
            resolvedTitle = fixedTitle
            resolvedAlbum = fixedAlbum
        }
        fixedTitle != null -> {
            resolvedTitle = fixedTitle
            resolvedAlbum = remaining.coerceAtLeast(TrackColumnWidths.MIN_ALBUM_WIDTH)
        }
        fixedAlbum != null -> {
            resolvedTitle = remaining.coerceAtLeast(TrackColumnWidths.MIN_TITLE_WIDTH)
            resolvedAlbum = fixedAlbum
        }
        else -> {
            val flexTitle = remaining * TITLE_WEIGHT_RATIO
            val flexAlbum = remaining - flexTitle
            resolvedTitle = flexTitle.coerceAtLeast(TrackColumnWidths.MIN_TITLE_WIDTH)
            resolvedAlbum = flexAlbum.coerceAtLeast(TrackColumnWidths.MIN_ALBUM_WIDTH)
        }
    }
    val contentWidth = LEADING_FIXED_DP.dp + resolvedTitle + resolvedAlbum + addedWidth
    return TrackColumnLayout(
        titleWidth = resolvedTitle,
        albumWidth = resolvedAlbum,
        addedWidth = addedWidth,
        contentWidth = contentWidth
    )
}

@Stable
class TrackColumnState(
    val page: TrackListPage,
    val showAdded: Boolean,
    val scrollState: ScrollState,
    private val onPersist: (TrackColumnWidths) -> Unit = {},
    // 由调用方持有，状态因页面类型或列数变化重建时视口宽度不丢失
    private val viewport: MutableState<Dp> = mutableStateOf(0.dp)
) {
    var widths by mutableStateOf(TrackColumnWidths())
        private set

    val viewportWidth: Dp get() = viewport.value

    var isDragging by mutableStateOf(false)
        private set

    // 表头在屏时由表头单点测量视口宽度，避免与不同外边距的列表行互相覆盖
    private var attachedHeaders by mutableIntStateOf(0)

    val layout: TrackColumnLayout
        get() = resolveTrackColumnLayout(viewportWidth, widths, showAdded)

    fun attachHeader() {
        attachedHeaders++
    }

    fun detachHeader() {
        if (attachedHeaders > 0) attachedHeaders--
    }

    fun updateViewportWidth(width: Dp, fromHeader: Boolean) {
        if (!fromHeader && attachedHeaders > 0) return
        if (width > 0.dp && width != viewport.value) {
            viewport.value = width
        }
    }

    fun applyPersistedWidths(persisted: TrackColumnWidths) {
        if (!isDragging) {
            widths = persisted
        }
    }

    fun startResize(column: TrackResizableColumn): Dp {
        isDragging = true
        return layout.widthOf(column)
    }

    fun resizeBy(column: TrackResizableColumn, startWidth: Dp, delta: Dp) {
        widths = widths.withColumn(column, startWidth + delta)
    }

    fun endResize() {
        if (!isDragging) return
        isDragging = false
        onPersist(widths)
    }

    fun resetColumn(column: TrackResizableColumn) {
        isDragging = false
        val updated = widths.withColumn(column, null)
        if (updated != widths) {
            widths = updated
            onPersist(updated)
        }
    }
}

@Composable
fun rememberTrackColumnState(page: TrackListPage, showAdded: Boolean = false): TrackColumnState {
    val prefs = LocalDesktopPreferences.current
    val scope: CoroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val viewport = remember { mutableStateOf(0.dp) }
    val state = remember(page, showAdded, prefs) {
        TrackColumnState(
            page = page,
            showAdded = showAdded,
            scrollState = scrollState,
            onPersist = { widths ->
                if (prefs != null) {
                    scope.launch { prefs.saveTrackColumnWidths(page, widths) }
                }
            },
            viewport = viewport
        )
    }
    if (prefs != null) {
        LaunchedEffect(prefs, page, state) {
            prefs.trackColumnWidths(page).collect { persisted ->
                state.applyPersistedWidths(persisted)
            }
        }
    }
    return state
}
