package com.lin0721.linmusic.desktop.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.deeplink.LinkPreviewState
import com.lin0721.linmusic.core.deeplink.SongLinkTarget
import com.lin0721.linmusic.core.deeplink.isSongTarget
import com.lin0721.linmusic.core.deeplink.typeLabel
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.ui.theme.floatingOutline
import com.lin0721.linmusic.core.ui.theme.themedShadow
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.HoverReveal
import com.lin0721.linmusic.desktop.ui.components.LocalUiMotion
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.shell.openExternalCollection
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.feature.search.domain.SearchSuggestion
import com.lin0721.linmusic.feature.search.domain.SuggestionHighlightSpan
import com.lin0721.linmusic.feature.search.ui.SearchLinkHit
import com.lin0721.linmusic.feature.search.ui.SearchViewModel
import kotlin.math.roundToInt
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Close
import com.lin0721.linmusic.desktop.ui.track.platformScopedLabel
import com.lin0721.linmusic.core.source.MusicPlatform

private val PanelMaxHeight = 460.dp
private val PanelGap = 6.dp
private const val SELECTED_ALPHA = 0.1f
private const val HOVER_ALPHA = 0.06f

internal sealed interface DropdownEntry {
    data class Recent(val keyword: String) : DropdownEntry
    data class LinkHit(val hit: SearchLinkHit) : DropdownEntry
    data class Literal(val query: String) : DropdownEntry
    data class SongHit(
        val track: Track,
        val tag: String? = null,
        val highlights: List<SuggestionHighlightSpan> = emptyList()
    ) : DropdownEntry
    data class ArtistHit(val id: Long, val name: String, val avatarUrl: String) : DropdownEntry
    data class AlbumHit(val id: Long, val name: String, val artistName: String) : DropdownEntry
    data class Keyword(
        val text: String,
        val tag: String? = null,
        val highlights: List<SuggestionHighlightSpan> = emptyList()
    ) : DropdownEntry
}

// 搜索框下拉浮层的显隐与键盘选中状态，标题栏与浮层各持同一份
@Stable
class SearchDropdownState {
    var focused by mutableStateOf(false)
    // 搜索框与浮层面板在窗口中的范围，用来判断点击是否落在外部
    var anchor by mutableStateOf(Rect.Zero)
    internal var panelBounds by mutableStateOf(Rect.Zero)
    var selected by mutableIntStateOf(NO_SELECTION)
    private var entryCount by mutableIntStateOf(0)
    internal var visible by mutableStateOf(false)
    private var activate: ((Int) -> Unit)? = null
    private var releaseFocus: (() -> Unit)? = null

    internal fun bind(count: Int, onActivate: (Int) -> Unit, onReleaseFocus: () -> Unit) {
        entryCount = count
        activate = onActivate
        releaseFocus = onReleaseFocus
        if (selected >= count) selected = NO_SELECTION
    }

    fun move(delta: Int): Boolean {
        if (!visible || entryCount == 0) return false
        selected = when {
            selected == NO_SELECTION -> if (delta > 0) 0 else entryCount - 1
            else -> (selected + delta).mod(entryCount)
        }
        return true
    }

    // 回车时有选中项就触发它，返回 false 表示交给默认的提交搜索
    fun activateSelected(): Boolean {
        val index = selected
        if (!visible || index == NO_SELECTION || index >= entryCount) return false
        activate?.invoke(index)
        return true
    }

    // 鼠标是否在浮层上；按下浮层条目时输入框会先失焦，此时浮层必须保留到点击完成
    internal var pointerInPanel by mutableStateOf(false)

    // 输入框焦点变化。鼠标在浮层上时的失焦视为点击浮层，不收起
    fun onFocusChange(hasFocus: Boolean) {
        if (!hasFocus && pointerInPanel) return
        focused = hasFocus
        if (!hasFocus) selected = NO_SELECTION
    }

    fun close() {
        pointerInPanel = false
        focused = false
        selected = NO_SELECTION
    }

    fun onWindowPress(position: Offset) {
        if (!focused) return
        if (anchor.contains(position) || (visible && panelBounds.contains(position))) return
        close()
        releaseFocus?.invoke()
    }

    companion object {
        const val NO_SELECTION = -1
    }
}

internal sealed interface DropdownRow {
    data class Header(val text: String) : DropdownRow
    data class Item(val entry: DropdownEntry, val index: Int) : DropdownRow
    data object ClearHistory : DropdownRow
}

// 空输入列最近搜索；有输入时若有链接直达放首位，依次是“搜索xxx”、歌曲/歌手/专辑命中卡片、联想词
internal fun buildRows(
    query: String,
    history: List<String>,
    hits: List<Track>,
    suggestions: List<SearchSuggestion>,
    linkHit: SearchLinkHit? = null
): List<DropdownRow> {
    val rows = mutableListOf<DropdownRow>()
    var index = 0
    fun item(entry: DropdownEntry) = rows.add(DropdownRow.Item(entry, index++))
    if (query.isBlank()) {
        if (history.isEmpty()) return rows
        rows.add(DropdownRow.Header(AppI18n.current.desktop.searchRecentHeader))
        history.forEach { item(DropdownEntry.Recent(it)) }
        rows.add(DropdownRow.ClearHistory)
        return rows
    }
    if (linkHit != null) {
        item(DropdownEntry.LinkHit(linkHit))
    }
    item(DropdownEntry.Literal(query.trim()))
    // 联想直达歌曲置顶于普通歌曲命中之前，按 track.id 去重
    val seenSongIds = HashSet<Long>()
    suggestions.filterIsInstance<SearchSuggestion.SongMatch>().forEach { match ->
        if (seenSongIds.add(match.track.id)) {
            item(DropdownEntry.SongHit(match.track, match.tag, match.highlights))
        }
    }
    hits.forEach { track ->
        if (seenSongIds.add(track.id)) {
            item(DropdownEntry.SongHit(track))
        }
    }
    suggestions.filterIsInstance<SearchSuggestion.ArtistMatch>()
        .forEach { item(DropdownEntry.ArtistHit(it.id, it.text, it.avatarUrl)) }
    suggestions.filterIsInstance<SearchSuggestion.AlbumMatch>()
        .forEach { item(DropdownEntry.AlbumHit(it.id, it.text, it.artistName)) }
    suggestions.filterIsInstance<SearchSuggestion.Keyword>()
        .forEach { item(DropdownEntry.Keyword(it.text, it.tag, it.highlights)) }
    return rows
}

// 窗口根层的覆盖层：不是子窗口，搜索框始终保有焦点，边输入边出联想
@Composable
fun SearchDropdown(
    state: SearchDropdownState,
    viewModel: SearchViewModel,
    onSearch: (String) -> Unit
) {
    val input by viewModel.inputState.collectAsState()
    val history by viewModel.history.collectAsState()
    val navigator = LocalDesktopNavigator.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current

    val rows = remember(input, history) {
        buildRows(input.query, history, input.currentSongHits, input.currentSuggestions, input.currentLinkHit)
    }
    val entries = remember(rows) { rows.filterIsInstance<DropdownRow.Item>().map { it.entry } }
    val visible = state.focused && rows.isNotEmpty()

    val activate: (DropdownEntry) -> Unit = { entry ->
        when (entry) {
            is DropdownEntry.Recent -> onSearch(entry.keyword)
            is DropdownEntry.Literal -> onSearch(entry.query)
            is DropdownEntry.Keyword -> onSearch(entry.text)
            is DropdownEntry.SongHit -> viewModel.playSongHit(entry.track)
            is DropdownEntry.ArtistHit -> {
                val eid = input.suggestionArtistEntityIds[entry.id]
                if (eid != null) navigator.openArtistEntity(eid, entry.name)
                else navigator.openArtist(entry.id, entry.name)
            }
            is DropdownEntry.AlbumHit -> {
                val eid = input.suggestionAlbumEntityIds[entry.id]
                if (eid != null) navigator.openPlaylistEntity(eid, entry.name, true)
                else navigator.openAlbum(entry.id, entry.name)
            }
            is DropdownEntry.LinkHit -> {
                val preview = (entry.hit.previewState as? LinkPreviewState.Ready)?.preview
                when (val target = entry.hit.target) {
                    is SongLinkTarget.Song -> viewModel.playLinkSong(target.id, preview?.track)
                    is SongLinkTarget.ExternalSong -> viewModel.playLinkTarget(target, preview)
                    is SongLinkTarget.Playlist -> {
                        val title = preview?.title.orEmpty()
                        if (target.isAlbum) navigator.openAlbum(target.id, title) else navigator.openPlaylist(target.id, title)
                    }
                    is SongLinkTarget.Artist -> navigator.openArtist(target.id, preview?.title.orEmpty())
                    is SongLinkTarget.ExternalCollection -> navigator.openExternalCollection(target)
                }
            }
        }
        state.close()
        focusManager.clearFocus()
    }
    SideEffect {
        state.visible = visible
        if (!visible) state.pointerInPanel = false
        state.bind(entries.size, { index -> entries.getOrNull(index)?.let(activate) }, { focusManager.clearFocus() })
    }
    if (!visible) return

    val listState = rememberLazyListState()
    val motion = LocalUiMotion.current
    LaunchedEffect(state.selected) {
        val rowIndex = rows.indexOfFirst { it is DropdownRow.Item && it.index == state.selected }
        if (rowIndex >= 0) motion.scrollToItem(listState, rowIndex)
    }

    val anchor = state.anchor
    SearchDropdownPanel(
        rows = rows,
        selected = state.selected,
        listState = listState,
        onActivate = activate,
        onClearHistory = viewModel::clearHistory,
        onRemoveHistory = viewModel::removeHistory,
        onPointerInPanelChange = { state.pointerInPanel = it },
        modifier = Modifier
            .offset { IntOffset(anchor.left.roundToInt(), anchor.bottom.roundToInt() + with(density) { PanelGap.roundToPx() }) }
            .width(with(density) { anchor.width.toDp() })
            .onGloballyPositioned { state.panelBounds = it.boundsInRoot() }
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun SearchDropdownPanel(
    rows: List<DropdownRow>,
    selected: Int,
    listState: LazyListState,
    onActivate: (DropdownEntry) -> Unit,
    onClearHistory: () -> Unit,
    onRemoveHistory: (String) -> Unit,
    onPointerInPanelChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .heightIn(max = PanelMaxHeight)
            // 面板里的可点条目不接收焦点，否则按下瞬间输入框失焦、浮层先消失，点击就丢了
            .focusProperties { canFocus = false }
            .onPointerEvent(PointerEventType.Enter) { onPointerInPanelChange(true) }
            .onPointerEvent(PointerEventType.Exit) { onPointerInPanelChange(false) }
            .themedShadow(12.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(DesktopColors.PopupSurface)
            .floatingOutline(RoundedCornerShape(10.dp))
    ) {
        LazyColumn(state = listState, contentPadding = PaddingValues(8.dp)) {
            itemsIndexed(rows) { _, row ->
                when (row) {
                    is DropdownRow.Header -> Text(
                        row.text,
                        color = DesktopColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
                    )
                    DropdownRow.ClearHistory -> OutlinedButton(
                        onClick = onClearHistory,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, DesktopColors.TextGray),
                        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 4.dp)
                    ) {
                        Text(S.desktop.clearRecentSearchesAction, color = DesktopColors.TextPrimary, fontSize = 13.sp)
                    }
                    is DropdownRow.Item -> EntryRow(
                        entry = row.entry,
                        selected = selected == row.index,
                        onClick = { onActivate(row.entry) },
                        onRemove = (row.entry as? DropdownEntry.Recent)?.let { recent -> { onRemoveHistory(recent.keyword) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryRow(
    entry: DropdownEntry,
    selected: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val background = when {
        selected -> DesktopColors.Overlay.copy(alpha = SELECTED_ALPHA)
        hovered -> DesktopColors.Overlay.copy(alpha = HOVER_ALPHA)
        else -> Color.Transparent
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(background)
            .hoverable(source).clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (entry) {
            is DropdownEntry.LinkHit -> LinkHitRow(entry.hit)
            is DropdownEntry.Recent -> Line(MelodiaIcons.History, entry.keyword)
            is DropdownEntry.Literal -> Line(MelodiaIcons.Search, S.search.searchExactQueryTitle(entry.query))
            is DropdownEntry.Keyword -> Line(MelodiaIcons.Search, entry.text, entry.tag, entry.highlights)
            is DropdownEntry.SongHit -> Card(
                entry.track.al.picUrl, entry.track.name,
                S.desktop.searchSongEntrySubtitle(entry.track.ar.joinToString(" / ") { it.name }), circle = false,
                tag = entry.tag,
                highlights = entry.highlights
            )
            is DropdownEntry.ArtistHit -> Card(entry.avatarUrl, entry.name, S.search.suggestionArtist, circle = true)
            is DropdownEntry.AlbumHit -> Card("", entry.name, listOf(S.search.suggestionAlbum, entry.artistName).filter { it.isNotBlank() }.joinToString(" · "), circle = false)
        }
        if (onRemove != null) {
            HoverReveal(revealed = hovered || selected) {
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(MelodiaIcons.Close, S.common.delete, tint = DesktopColors.TextGray, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun RowScope.LinkHitRow(hit: SearchLinkHit) {
    val preview = (hit.previewState as? LinkPreviewState.Ready)?.preview
    val target = hit.target
    val isSong = target.isSongTarget
    val isCircle = preview?.isCircleCover ?: (target is SongLinkTarget.Artist)
    val externalTarget = target as? SongLinkTarget.ExternalSong
    val titleText = when {
        preview != null -> preview.title
        hit.previewState is LinkPreviewState.Loading ->
            externalTarget?.title?.takeIf { it.isNotBlank() } ?: S.common.clipboardLoadingTitle(target.typeLabel)
        externalTarget != null ->
            externalTarget.title?.takeIf { it.isNotBlank() } ?: platformScopedLabel(externalTarget.platform, target.typeLabel)
        else -> platformScopedLabel(MusicPlatform.NETEASE, target.typeLabel)
    }
    val subtitleText = when {
        preview != null && preview.subtitle.isNotBlank() -> preview.subtitle
        hit.previewState is LinkPreviewState.Loading ->
            externalTarget?.artist?.takeIf { it.isNotBlank() } ?: S.desktop.resolvingLinkText
        externalTarget != null && !externalTarget.artist.isNullOrBlank() -> externalTarget.artist!!
        else -> if (isSong) S.common.clipboardTapToPlay else S.desktop.tapToOpenTypeText(target.typeLabel)
    }
    Cover(preview?.coverUrl.orEmpty(), 40.dp, shape = if (isCircle) CircleShape else RoundedCornerShape(4.dp))
    Column(
        Modifier.weight(1f).padding(start = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(titleText, color = DesktopColors.TextPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitleText, color = DesktopColors.TextGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Text(
        text = if (isSong) S.common.clipboardPlayNow else S.common.open,
        color = DesktopColors.AccentText,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 8.dp, end = 4.dp)
    )
}

@Composable
private fun RowScope.Line(
    icon: ImageVector,
    text: String,
    tag: String? = null,
    highlights: List<SuggestionHighlightSpan> = emptyList()
) {
    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = DesktopColors.TextGray, modifier = Modifier.size(20.dp))
    }
    SuggestionTitleWithTag(
        text = text,
        tag = tag,
        highlights = highlights,
        modifier = Modifier.weight(1f).padding(start = 12.dp)
    )
}

@Composable
private fun RowScope.Card(
    coverUrl: String,
    title: String,
    subtitle: String,
    circle: Boolean,
    tag: String? = null,
    highlights: List<SuggestionHighlightSpan> = emptyList()
) {
    Cover(coverUrl, 40.dp, shape = if (circle) CircleShape else RoundedCornerShape(4.dp))
    Column(Modifier.weight(1f).padding(start = 12.dp)) {
        SuggestionTitleWithTag(text = title, tag = tag, highlights = highlights)
        Text(subtitle, color = DesktopColors.TextGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SuggestionTitleWithTag(
    text: String,
    tag: String?,
    highlights: List<SuggestionHighlightSpan>,
    modifier: Modifier = Modifier
) {
    val accent = DesktopColors.AccentText
    val annotated = remember(text, highlights, accent) {
        buildSuggestionAnnotatedText(text, highlights, accent)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = annotated,
            color = DesktopColors.TextPrimary,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (!tag.isNullOrBlank()) {
            SuggestionTagPill(tag)
        }
    }
}

@Composable
private fun SuggestionTagPill(tag: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(DesktopColors.Accent.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tag,
            color = DesktopColors.AccentText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

internal fun buildSuggestionAnnotatedText(
    text: String,
    highlights: List<SuggestionHighlightSpan>,
    accentColor: Color
): AnnotatedString {
    if (highlights.isEmpty() || highlights.all { it.text.isEmpty() }) return AnnotatedString(text)
    return buildAnnotatedString {
        highlights.forEach { span ->
            if (span.highlighted) {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accentColor)) {
                    append(span.text)
                }
            } else {
                append(span.text)
            }
        }
    }
}
