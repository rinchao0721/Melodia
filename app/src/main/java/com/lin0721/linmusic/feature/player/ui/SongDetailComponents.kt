package com.lin0721.linmusic.feature.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.PlayerCoreStrings
import com.lin0721.linmusic.core.ui.components.CoverPlaceholder
import com.lin0721.linmusic.core.ui.components.MelodiaOutlinedButton
import com.lin0721.linmusic.core.model.ArtistAlbum
import com.lin0721.linmusic.core.model.ArtistDetailInfo
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.model.ArtistInfo
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.feature.player.domain.SongMusicMemory
import com.lin0721.linmusic.feature.player.domain.SongWikiCreatorRole
import com.lin0721.linmusic.feature.player.domain.SongWikiData
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.PillRadius
import com.lin0721.linmusic.core.ui.theme.InfoCardRadius
import com.lin0721.linmusic.core.ui.theme.RadiusCompact
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ChevronRight

@Composable
fun SongDetailCard(
    songWiki: SongWikiData?,
    songDetail: Track?,
    cardColor: Color,
    onAlbumClick: (Long) -> Unit = {}
) {
    var showCreatorsSheet by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm),
        shape = RoundedCornerShape(InfoCardRadius),
        color = cardColor
    ) {
        val coreStrings = S.player.core
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = coreStrings.songDetailTitle,
                color = MelodiaColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (songWiki == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MelodiaColors.AccentText,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (songWiki.style.isNotEmpty()) {
                        SongDetailRow(label = coreStrings.detailGenre, value = songWiki.style)
                    }

                    val albumName = songWiki.album.ifEmpty { songDetail?.al?.name.orEmpty() }
                    if (albumName.isNotEmpty()) {
                        val albumId = songDetail?.al?.id ?: 0L
                        SongDetailRow(
                            label = coreStrings.detailAlbum,
                            value = albumName,
                            onClick = if (albumId > 0L) {
                                { onAlbumClick(albumId) }
                            } else null
                        )
                    }

                    if (songWiki.language.isNotEmpty()) {
                        SongDetailRow(label = coreStrings.detailLanguage, value = songWiki.language)
                    }

                    val publishDate = songWiki.publishTime.ifEmpty {
                        val time = songDetail?.publishTime ?: 0L
                        if (time > 0L) {
                            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                            sdf.format(java.util.Date(time))
                        } else ""
                    }
                    if (publishDate.isNotEmpty()) {
                        SongDetailRow(label = coreStrings.detailPublishTime, value = publishDate)
                    }

                    if (songWiki.bpm.isNotEmpty()) {
                        SongDetailRow(label = "BPM", value = songWiki.bpm)
                    }

                    if (songWiki.entertainment.isNotEmpty()) {
                        SongDetailRow(label = coreStrings.detailEntertainment, value = songWiki.entertainment)
                    }

                    if (songWiki.awards.isNotEmpty()) {
                        SongDetailRow(
                            label = coreStrings.detailAwards,
                            value = songWiki.awards.joinToString(" / "),
                            maxLines = 15,
                            supportingText = if (songWiki.awardTotal > songWiki.awards.size) {
                                coreStrings.detailAwardTotal(songWiki.awardTotal)
                            } else null
                        )
                    }

                    if (songWiki.creators.isNotEmpty()) {
                        SongDetailRow(
                            label = coreStrings.detailCredits,
                            value = songWiki.creators,
                            showChevron = songWiki.creatorRoles.isNotEmpty(),
                            maxLines = 15,
                            onClick = if (songWiki.creatorRoles.isNotEmpty()) {
                                { showCreatorsSheet = true }
                            } else null
                        )
                    }
                }
            }

            if (showCreatorsSheet) {
                SongCreatorsSheet(
                    creatorRoles = songWiki?.creatorRoles.orEmpty(),
                    onDismiss = { showCreatorsSheet = false }
                )
            }
        }
    }
}

@Composable
fun MusicMemoryCard(
    memory: SongMusicMemory,
    cardColor: Color
) {
    val coreStrings = S.player.core
    val emphasis = SpanStyle(color = MelodiaColors.TextPrimary, fontWeight = FontWeight.Medium)
    val text = remember(memory, coreStrings) { buildMusicMemoryText(memory, emphasis, coreStrings) }
    if (text.isEmpty()) return

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm),
        shape = RoundedCornerShape(InfoCardRadius),
        color = cardColor
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = coreStrings.musicMemoryTitle,
                color = MelodiaColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = text,
                color = MelodiaColors.TextPrimary.copy(alpha = 0.8f),
                fontSize = 14.sp,
                lineHeight = 24.sp
            )
        }
    }
}

// 日期只取「2026.08.06 22:39」的日期部分，时刻由 period 表达
internal fun buildMusicMemoryText(memory: SongMusicMemory, emphasis: SpanStyle): AnnotatedString =
    buildMusicMemoryText(memory, emphasis, AppI18n.current.player.core)

internal fun buildMusicMemoryText(
    memory: SongMusicMemory,
    emphasis: SpanStyle,
    coreStrings: PlayerCoreStrings
): AnnotatedString =
    buildAnnotatedString {
        val date = memory.firstListenDate.substringBefore(' ').trim()
        if (date.isNotEmpty()) {
            append(date)
            val moment = listOf(memory.season, memory.period)
                .filter { it.isNotEmpty() }
                .joinToString(coreStrings.musicMemoryMomentJoiner)
            if (moment.isNotEmpty()) {
                append(coreStrings.musicMemoryMomentPrefix)
                withStyle(emphasis) { append(moment) }
            }
            append(coreStrings.musicMemoryFirstHeardSuffix)
        }
        if (memory.playCount > 0) {
            append(if (date.isNotEmpty()) coreStrings.musicMemorySinceThenPrefix else coreStrings.musicMemoryPlayedTotalPrefix)
            withStyle(emphasis) { append(coreStrings.musicMemoryPlayCountUnit(memory.playCount)) }
            val analogy = memory.playCountText.trimEnd('。', '，', '！', '.', ',', '!')
            append(coreStrings.musicMemorySentenceEnd(analogy))
        }
    }

// "制作"详情面板：按角色分组展示词曲编曲等制作人员
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongCreatorsSheet(
    creatorRoles: List<SongWikiCreatorRole>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MelodiaColors.Background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = MelodiaSpacing.md)
        ) {
            Text(
                text = S.player.core.creditsSheetTitle,
                color = MelodiaColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = MelodiaSpacing.md)
            )
            creatorRoles.forEach { role ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = MelodiaSpacing.xs),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = role.roleName,
                        color = MelodiaColors.TextTertiary,
                        fontSize = 14.sp,
                        modifier = Modifier.width(70.dp)
                    )
                    Text(
                        text = role.artistNames.joinToString(" / "),
                        color = MelodiaColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun SongDetailRow(
    label: String,
    value: String,
    showChevron: Boolean = false,
    maxLines: Int = 3,
    supportingText: String? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(vertical = MelodiaSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = MelodiaColors.TextTertiary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.width(70.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = value,
                color = MelodiaColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
            if (supportingText != null) {
                Text(
                    text = supportingText,
                    color = MelodiaColors.TextTertiary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        if (showChevron) {
            Icon(
                imageVector = MelodiaIcons.ChevronRight,
                contentDescription = null,
                tint = MelodiaColors.TextSecondary.copy(alpha = 0.5f),
                modifier = Modifier
                    .size(20.dp)
                    .padding(start = MelodiaSpacing.xs)
            )
        }
    }
}

@Composable
fun SimilarArtistsCard(
    artists: List<ArtistInfo>,
    isLoading: Boolean,
    cardColor: Color,
    onArtistClick: (Long) -> Unit
) {
    if (artists.isEmpty() && !isLoading) return

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm),
        shape = RoundedCornerShape(InfoCardRadius),
        color = cardColor
    ) {
        Column(modifier = Modifier.padding(vertical = 20.dp)) {
            Text(
                S.player.core.similarArtistsTitle,
                color = MelodiaColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MelodiaColors.AccentText,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(artists, key = { it.id }) { artist ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clickable { onArtistClick(artist.id) }
                        ) {
                            AsyncImage(
                                model = "${artist.avatarUrl}?param=150y150",
                                contentDescription = artist.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = artist.name,
                                color = MelodiaColors.TextPrimary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutArtistCard(
    artistDetail: ArtistDetailInfo?,
    fansCount: Long?,
    isFollowed: Boolean,
    onFollowClick: () -> Unit,
    cardColor: Color,
    onClick: () -> Unit
) {
    if (artistDetail == null) return

    val coverUrl = artistDetail.cover.ifEmpty { artistDetail.avatar }
    if (coverUrl.isBlank()) return

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(InfoCardRadius),
        color = cardColor
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                SubcomposeAsyncImage(
                    model = coverUrl,
                    contentDescription = artistDetail.name,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    loading = { CoverPlaceholder() },
                    error = { CoverPlaceholder() },
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent)
                            )
                        )
                )
                val coreStrings = S.player.core
                Text(
                    text = coreStrings.aboutArtistTitle,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(MelodiaSpacing.md)
                )
            }

            val coreStrings = S.player.core
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = MelodiaSpacing.md)) {
                        Text(
                            text = artistDetail.name,
                            color = MelodiaColors.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (fansCount != null) {
                                coreStrings.artistFansCount(fansCount)
                            } else {
                                coreStrings.artistFansFallback
                            },
                            color = MelodiaColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    MelodiaOutlinedButton(
                        onClick = onFollowClick,
                        shape = RoundedCornerShape(PillRadius),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MelodiaColors.TextPrimary,
                            containerColor = Color.Transparent
                        ),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            width = 1.dp
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = if (isFollowed) coreStrings.followedButton else coreStrings.followButton,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (artistDetail.briefDesc.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    var isExpanded by remember { mutableStateOf(false) }
                    val cleanDesc = artistDetail.briefDesc.trim()
                    val annotatedText = buildAnnotatedString {
                        val maxLen = 95
                        if (cleanDesc.length > maxLen && !isExpanded) {
                            val truncated = cleanDesc.take(maxLen)
                            append(truncated)
                            append("... ")
                            withStyle(
                                style = SpanStyle(
                                    color = MelodiaColors.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append(coreStrings.viewMoreAction)
                            }
                        } else if (isExpanded) {
                            append(cleanDesc)
                            append(" ")
                            withStyle(
                                style = SpanStyle(
                                    color = MelodiaColors.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append(coreStrings.collapseAction)
                            }
                        } else {
                            append(cleanDesc)
                        }
                    }

                    Text(
                        text = annotatedText,
                        color = MelodiaColors.TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (cleanDesc.length > 95) {
                                    isExpanded = !isExpanded
                                }
                            }
                    )
                }
            }
        }
    }
}

// 多艺人关于卡片轮播组件：单艺人时直接展示，多艺人时支持横向手势滑动与分页指示点
@Composable
fun AboutArtistPagerCard(
    artists: List<ArtistCardItem>,
    selectedIndex: Int,
    onSelectArtist: (Int) -> Unit,
    onFollowArtistClick: (Long) -> Unit,
    cardColor: Color = MaterialTheme.colorScheme.surface,
    onArtistClick: (Long) -> Unit = {}
) {
    val validArtists = remember(artists) {
        artists.filter { item ->
            val detail = item.artistDetail
            detail != null && (detail.cover.isNotBlank() || detail.avatar.isNotBlank())
        }
    }
    if (validArtists.isEmpty()) return

    if (validArtists.size == 1) {
        val single = validArtists.first()
        AboutArtistCard(
            artistDetail = single.artistDetail!!,
            fansCount = single.fansCount,
            isFollowed = single.isFollowed,
            onFollowClick = { onFollowArtistClick(single.artistId) },
            cardColor = cardColor,
            onClick = { onArtistClick(single.artistId) }
        )
    } else {
        val initialPage = remember(validArtists) {
            val curId = artists.getOrNull(selectedIndex)?.artistId
            val foundIdx = validArtists.indexOfFirst { it.artistId == curId }
            if (foundIdx >= 0) foundIdx else 0
        }
        val pagerState = rememberPagerState(
            initialPage = initialPage,
            pageCount = { validArtists.size }
        )

        LaunchedEffect(pagerState.currentPage) {
            val targetItem = validArtists.getOrNull(pagerState.currentPage)
            if (targetItem != null) {
                val originalIndex = artists.indexOfFirst { it.artistId == targetItem.artistId }
                if (originalIndex >= 0) {
                    onSelectArtist(originalIndex)
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val item = validArtists[page]
                AboutArtistCard(
                    artistDetail = item.artistDetail!!,
                    fansCount = item.fansCount,
                    isFollowed = item.isFollowed,
                    onFollowClick = { onFollowArtistClick(item.artistId) },
                    cardColor = cardColor,
                    onClick = { onArtistClick(item.artistId) }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 卡片底部居中分页指示圆点
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = MelodiaSpacing.xs)
            ) {
                repeat(validArtists.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 6.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) Color.White else Color.White.copy(alpha = 0.25f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistAlbumsCard(
    albums: List<ArtistAlbum>,
    artistName: String?,
    cardColor: Color,
    onAlbumClick: (Long) -> Unit = {}
) {
    if (albums.isEmpty()) return

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm),
        shape = RoundedCornerShape(InfoCardRadius),
        color = cardColor
    ) {
        Column(modifier = Modifier.padding(vertical = 20.dp)) {
            val coreStrings = S.player.core
            Text(
                text = if (artistName != null) coreStrings.artistMoreAlbumsTitle(artistName) else coreStrings.moreAlbumsDefaultTitle,
                color = MelodiaColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            ImperativeLazyRow(albums = albums, onAlbumClick = onAlbumClick)
        }
    }
}

@Composable
private fun ImperativeLazyRow(
    albums: List<ArtistAlbum>,
    onAlbumClick: (Long) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(albums, key = { it.id }) { album ->
            Column(
                modifier = Modifier
                    .width(120.dp)
                    .clip(RoundedCornerShape(RadiusCompact))
                    .clickable { onAlbumClick(album.id) }
            ) {
                SubcomposeAsyncImage(
                    model = "${album.picUrl}?param=250y250",
                    contentDescription = album.name,
                    contentScale = ContentScale.Crop,
                    loading = { CoverPlaceholder() },
                    error = { CoverPlaceholder() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(RadiusCompact))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = album.name,
                    color = MelodiaColors.TextPrimary,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
