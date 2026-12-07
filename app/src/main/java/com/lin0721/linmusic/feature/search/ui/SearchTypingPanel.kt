package com.lin0721.linmusic.feature.search.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.deeplink.LinkPreview
import com.lin0721.linmusic.core.deeplink.LinkPreviewState
import com.lin0721.linmusic.core.deeplink.SongLinkTarget
import com.lin0721.linmusic.core.share.ShareCollectionKind
import com.lin0721.linmusic.core.deeplink.isSongTarget
import com.lin0721.linmusic.core.deeplink.localizedTypeLabel
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.ui.components.EmptyState
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.MelodiaTextButton
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.InfoCardRadius
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import com.lin0721.linmusic.feature.search.domain.SearchSuggestion
import com.lin0721.linmusic.feature.search.domain.SuggestionHighlightSpan
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Close
import com.lin0721.linmusic.core.ui.icons.PlaylistAdd
import com.lin0721.linmusic.core.ui.icons.Album
import com.lin0721.linmusic.core.ui.icons.ArrowUpLeft
import com.lin0721.linmusic.core.ui.icons.MusicNote
import com.lin0721.linmusic.core.ui.components.platformScopedLabel
import com.lin0721.linmusic.core.source.MusicPlatform

private val LeadingSize = 40.dp

@Composable
internal fun SearchTypingPanel(
    query: String,
    linkHit: SearchLinkHit?,
    suggestions: List<SearchSuggestion>,
    history: List<String>,
    onSubmitKeyword: (String) -> Unit,
    onFillQuery: (String) -> Unit,
    onPlaySongHit: (Track) -> Unit,
    onOpenLinkTarget: (SongLinkTarget, LinkPreview?) -> Unit,
    onEnqueueLinkNext: (SongLinkTarget, LinkPreview?) -> Unit,
    onArtistClick: (Long) -> Unit,
    onAlbumClick: (Long) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    suggestionArtistEntityIds: Map<Long, String> = emptyMap(),
    suggestionAlbumEntityIds: Map<Long, String> = emptyMap(),
    onArtistEntityClick: ((String) -> Unit)? = null,
    onAlbumEntityClick: ((String) -> Unit)? = null
) {
    val contentPadding = PaddingValues(bottom = LocalBottomOverlayInset.current + MelodiaSpacing.md)
    val searchStrings = S.search

    if (query.isBlank()) {
        if (history.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(top = 96.dp), contentAlignment = Alignment.TopCenter) {
                EmptyState(icon = MelodiaIcons.Search, title = searchStrings.typingEmptyTitle)
            }
            return
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
            item(key = "history_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = MelodiaSpacing.md, end = MelodiaSpacing.xs, top = MelodiaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = searchStrings.recentSearchesTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    MelodiaTextButton(onClick = onClearHistory) {
                        Text(searchStrings.clearHistoryAction, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
            }
            items(history, key = { "history_$it" }) { keyword ->
                PanelRow(
                    onClick = { onSubmitKeyword(keyword) },
                    leading = { LeadingIcon(MelodiaIcons.History) },
                    title = AnnotatedString(keyword),
                    trailing = {
                        MelodiaIconButton(onClick = { onRemoveHistory(keyword) }) {
                            Icon(
                                MelodiaIcons.Close,
                                contentDescription = searchStrings.deleteHistoryDesc(keyword),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
            }
        }
        return
    }

    val highlight = MaterialTheme.colorScheme.primary
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
        if (linkHit != null) {
            item(key = "link_hit_${linkHit.query}") {
                val cachedPreview = (linkHit.previewState as? LinkPreviewState.Ready)?.preview
                SearchLinkHitCard(
                    hit = linkHit,
                    onPrimaryAction = { onOpenLinkTarget(linkHit.target, cachedPreview) },
                    onEnqueueNext = { onEnqueueLinkNext(linkHit.target, cachedPreview) }
                )
            }
        }
        item(key = "submit_query") {
            PanelRow(
                onClick = { onSubmitKeyword(query) },
                leading = { LeadingIcon(MelodiaIcons.Search, tint = MaterialTheme.colorScheme.onSurface) },
                title = AnnotatedString(searchStrings.searchExactQueryTitle(query)),
                titleWeight = FontWeight.Bold
            )
        }
        items(suggestions, key = { it.stableKey }) { suggestion ->
            val highlights = when (suggestion) {
                is SearchSuggestion.Keyword -> suggestion.highlights
                is SearchSuggestion.SongMatch -> suggestion.highlights
                else -> emptyList()
            }
            val title = remember(suggestion.text, highlights, query, highlight) {
                highlightSuggestion(suggestion.text, highlights, query, SpanStyle(color = highlight))
            }
            val fillButton: @Composable () -> Unit = {
                MelodiaIconButton(onClick = { onFillQuery(suggestion.text) }) {
                    Icon(
                        MelodiaIcons.ArrowUpLeft,
                        contentDescription = searchStrings.fillSuggestionDesc(suggestion.text),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            when (suggestion) {
                is SearchSuggestion.ArtistMatch -> PanelRow(
                    onClick = {
                        val entityId = suggestionArtistEntityIds[suggestion.id]
                        if (entityId != null && onArtistEntityClick != null) {
                            onArtistEntityClick(entityId)
                        } else {
                            onArtistClick(suggestion.id)
                        }
                    },
                    leading = { SuggestionCover(suggestion.avatarUrl, MelodiaIcons.Person, circle = true) },
                    title = title,
                    subtitle = searchStrings.suggestionArtist,
                    trailing = fillButton
                )
                is SearchSuggestion.AlbumMatch -> PanelRow(
                    onClick = {
                        val entityId = suggestionAlbumEntityIds[suggestion.id]
                        if (entityId != null && onAlbumEntityClick != null) {
                            onAlbumEntityClick(entityId)
                        } else {
                            onAlbumClick(suggestion.id)
                        }
                    },
                    leading = { SuggestionCover(null, MelodiaIcons.Album, circle = false) },
                    title = title,
                    subtitle = listOf(searchStrings.suggestionAlbum, suggestion.artistName).filter { it.isNotBlank() }.joinToString(" · "),
                    trailing = fillButton
                )
                is SearchSuggestion.Keyword -> PanelRow(
                    onClick = { onSubmitKeyword(suggestion.text) },
                    leading = { LeadingIcon(MelodiaIcons.Search) },
                    title = title,
                    tag = suggestion.tag,
                    trailing = fillButton
                )
                is SearchSuggestion.SongMatch -> PanelRow(
                    onClick = { onPlaySongHit(suggestion.track) },
                    leading = { SuggestionCover(suggestion.track.al.picUrl, MelodiaIcons.MusicNote, circle = false) },
                    title = title,
                    tag = suggestion.tag,
                    subtitle = listOf(searchStrings.suggestionSong, suggestion.track.ar.joinToString(" / ") { it.name })
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    trailing = fillButton
                )
            }
        }
    }
}

@Composable
private fun SearchLinkHitCard(
    hit: SearchLinkHit,
    onPrimaryAction: () -> Unit,
    onEnqueueNext: () -> Unit
) {
    val preview = (hit.previewState as? LinkPreviewState.Ready)?.preview
    val target = hit.target
    val isSong = target.isSongTarget
    val isCircle = preview?.isCircleCover ?: (target is SongLinkTarget.Artist)
    val fallbackIcon = when (target) {
        is SongLinkTarget.Song,
        is SongLinkTarget.ExternalSong -> MelodiaIcons.MusicNote
        is SongLinkTarget.Playlist -> if (target.isAlbum) MelodiaIcons.Album else MelodiaIcons.Queue
        is SongLinkTarget.Artist -> MelodiaIcons.Person
        is SongLinkTarget.ExternalCollection -> when (target.kind) {
            ShareCollectionKind.PLAYLIST -> MelodiaIcons.Queue
            ShareCollectionKind.ALBUM -> MelodiaIcons.Album
            ShareCollectionKind.ARTIST -> MelodiaIcons.Person
        }
    }
    val common = S.common
    val typeLabel = target.localizedTypeLabel(common)
    val externalTarget = target as? SongLinkTarget.ExternalSong
    val titleText = when {
        preview != null -> preview.title
        hit.previewState is LinkPreviewState.Loading ->
            externalTarget?.title?.takeIf { it.isNotBlank() } ?: common.clipboardLoadingTitle(typeLabel)
        externalTarget != null ->
            externalTarget.title?.takeIf { it.isNotBlank() } ?: platformScopedLabel(externalTarget.platform, typeLabel)
        else -> platformScopedLabel(MusicPlatform.NETEASE, typeLabel)
    }
    val subtitleText = when {
        preview != null && preview.subtitle.isNotBlank() -> preview.subtitle
        hit.previewState is LinkPreviewState.Loading ->
            externalTarget?.artist?.takeIf { it.isNotBlank() } ?: common.clipboardResolvingSubtitle
        externalTarget != null && !externalTarget.artist.isNullOrBlank() -> externalTarget.artist!!
        else -> if (isSong) common.clipboardTapToPlay else common.clipboardTapToOpen
    }
    val cardShape = RoundedCornerShape(InfoCardRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.xs)
            .clip(cardShape)
            .background(MelodiaColors.CardSurface)
            .border(0.5.dp, MelodiaColors.Divider, cardShape)
            .pressable(MelodiaPress.Row, onClick = onPrimaryAction)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SuggestionCover(preview?.coverUrl, fallbackIcon, circle = isCircle)
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = titleText,
                color = MelodiaColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitleText,
                color = MelodiaColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSong) {
            MelodiaIconButton(onClick = onEnqueueNext) {
                Icon(
                    imageVector = MelodiaIcons.PlaylistAdd,
                    contentDescription = common.clipboardPlayNext,
                    tint = MelodiaColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        MelodiaIconButton(onClick = onPrimaryAction) {
            Icon(
                imageVector = MelodiaIcons.Play,
                contentDescription = if (isSong) common.clipboardPlayNow else common.open,
                tint = MelodiaColors.AccentText,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private val SearchSuggestion.stableKey: String
    get() = when (this) {
        is SearchSuggestion.ArtistMatch -> "artist_$id"
        is SearchSuggestion.AlbumMatch -> "album_$id"
        is SearchSuggestion.Keyword -> "keyword_$text"
        is SearchSuggestion.SongMatch -> "song_${track.id}"
    }

@Composable
private fun PanelRow(
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    title: AnnotatedString,
    subtitle: String? = null,
    tag: String? = null,
    titleWeight: FontWeight = FontWeight.Normal,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(MelodiaPress.Row, onClick = onClick)
            .padding(start = MelodiaSpacing.md, end = MelodiaSpacing.xs, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = titleWeight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!tag.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(MelodiaSpacing.sm))
                    SuggestionTagChip(tag)
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Spacer(modifier = Modifier.width(MelodiaSpacing.md - MelodiaSpacing.xs))
        }
    }
}

@Composable
private fun SuggestionTagChip(tag: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MelodiaColors.AccentText.copy(alpha = 0.12f)
    ) {
        Text(
            text = tag,
            color = MelodiaColors.AccentText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = MelodiaSpacing.sm, vertical = 2.dp)
        )
    }
}

@Composable
private fun LeadingIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Box(modifier = Modifier.size(LeadingSize), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

// 联想接口的专辑不带封面地址，统一用图标占位
@Composable
private fun SuggestionCover(url: String?, fallbackIcon: ImageVector, circle: Boolean) {
    val shape = if (circle) CircleShape else RoundedCornerShape(RadiusCompact)
    val placeholder = @Composable {
        Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(fallbackIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
    Box(modifier = Modifier.size(LeadingSize).clip(shape)) {
        if (url.isNullOrBlank()) {
            placeholder()
        } else {
            val coverModel = if ('?' !in url && "param=" !in url && ("126.net" in url || "163.com" in url)) {
                "$url?param=120y120"
            } else {
                url
            }
            SubcomposeAsyncImage(
                model = coverModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                loading = { placeholder() },
                error = { placeholder() },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun highlightSuggestion(
    text: String,
    highlights: List<SuggestionHighlightSpan>,
    query: String,
    style: SpanStyle
): AnnotatedString {
    if (highlights.isEmpty()) return highlightMatch(text, query, style)
    return buildAnnotatedString {
        highlights.forEach { span ->
            if (span.highlighted) {
                withStyle(style) { append(span.text) }
            } else {
                append(span.text)
            }
        }
    }
}

internal fun highlightMatch(text: String, query: String, style: SpanStyle): AnnotatedString {
    val needle = query.trim()
    if (needle.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var start = 0
        while (start < text.length) {
            val index = text.indexOf(needle, startIndex = start, ignoreCase = true)
            if (index < 0) break
            append(text.substring(start, index))
            withStyle(style) { append(text.substring(index, index + needle.length)) }
            start = index + needle.length
        }
        if (start < text.length) append(text.substring(start))
    }
}
