package com.lin0721.linmusic.core.share.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.share.ui.CardRoot
import com.lin0721.linmusic.core.share.ui.CardScope
import com.lin0721.linmusic.core.share.ui.CardText
import com.lin0721.linmusic.core.share.ui.CoverArt
import com.lin0721.linmusic.core.share.ui.NeteaseRed
import com.lin0721.linmusic.core.share.ui.ShareCardQrCode
import com.lin0721.linmusic.core.share.ui.Watermark

private val TRACK_ROW_HEIGHT = 32.dp

private val CardScope.subtitleText: String
    get() = content.subtitle?.takeIf { it.isNotBlank() } ?: content.artist

private fun shapeOf(circle: Boolean): Shape = if (circle) CircleShape else RoundedCornerShape(18.dp)

// 标题、副标题、统计行与水印二维码，封面类卡片共用的底部信息区
@Composable
private fun CollectionFooter(
    s: CardScope,
    on: Color,
    titleSize: TextUnit,
    showTitle: Boolean = true,
    titleLines: Int = 2
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            if (showTitle) {
                CardText(s.content.title, on, titleSize, weight = FontWeight.ExtraBold, maxLines = titleLines)
                Spacer(Modifier.height(4.dp))
            }
            if (s.subtitleText.isNotBlank()) {
                CardText(s.subtitleText, on.copy(alpha = 0.7f), 16.sp)
            }
            s.content.stats?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(4.dp))
                CardText(it, on.copy(alpha = 0.55f), 13.sp)
            }
            Spacer(Modifier.height(20.dp))
            Watermark(s.art, on.copy(alpha = 0.9f))
        }
        s.qrUrl?.let { url ->
            Spacer(Modifier.width(14.dp))
            ShareCardQrCode(url, on, Modifier.size(56.dp))
        }
    }
}

// 大封面（歌手为圆形头像）+ 名称、副标题、统计
@Composable
internal fun CollectionCoverCard(s: CardScope, circle: Boolean) {
    val fill = s.fill(s.coverBase)
    val on = fill.onColor
    CardRoot(fill, s.art, shade = true) {
        Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = s.verticalPadding)) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CoverArt(s.art, Modifier.aspectRatio(1f), shapeOf(circle))
            }
            Spacer(Modifier.height(20.dp))
            CollectionFooter(s, on, 26.sp)
        }
    }
}

// 顶部小封面 + 标题，下方按可用高度列出曲目
@Composable
internal fun CollectionListCard(s: CardScope, circle: Boolean) {
    val fill = s.fill(s.coverBase)
    val on = fill.onColor
    val coverShape = if (circle) CircleShape else RoundedCornerShape(10.dp)
    CardRoot(fill, s.art, shade = true) {
        Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = s.verticalPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CoverArt(s.art, Modifier.size(if (s.isStory) 84.dp else 68.dp), coverShape)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    CardText(s.content.title, on, 22.sp, weight = FontWeight.ExtraBold, maxLines = 2)
                    if (s.subtitleText.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        CardText(s.subtitleText, on.copy(alpha = 0.7f), 14.sp)
                    }
                    s.content.stats?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(2.dp))
                        CardText(it, on.copy(alpha = 0.55f), 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val rows = (maxHeight / TRACK_ROW_HEIGHT).toInt().coerceIn(0, s.content.tracks.size)
                Column {
                    s.content.tracks.take(rows).forEachIndexed { index, track ->
                        TrackRow(index + 1, track.title, track.artist, on)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Watermark(s.art, on.copy(alpha = 0.9f), Modifier.weight(1f))
                s.qrUrl?.let { url -> ShareCardQrCode(url, on, Modifier.size(48.dp)) }
            }
        }
    }
}

@Composable
private fun TrackRow(number: Int, title: String, artist: String?, on: Color) {
    Row(Modifier.fillMaxWidth().height(TRACK_ROW_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
        CardText(number.toString().padStart(2, '0'), on.copy(alpha = 0.45f), 12.sp, Modifier.width(26.dp))
        CardText(title, on, 14.sp, Modifier.weight(1f), weight = FontWeight.Medium)
        artist?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.width(8.dp))
            CardText(it, on.copy(alpha = 0.55f), 12.sp, Modifier.widthIn(max = 110.dp))
        }
    }
}

// 歌单：三张封面斜向叠放
@Composable
internal fun PlaylistStackCard(s: CardScope) {
    val fill = s.fill(s.coverBase)
    val on = fill.onColor
    CardRoot(fill, s.art, shade = true) {
        Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = s.verticalPadding)) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val area = minOf(maxWidth, maxHeight)
                val cover = area * 0.78f
                Box(Modifier.align(Alignment.Center).size(area), contentAlignment = Alignment.Center) {
                    StackLayer(s, 1, cover, area * 0.12f, area * 0.02f, 8f)
                    StackLayer(s, 0, cover, -area * 0.12f, area * 0.04f, -8f)
                    CoverArt(s.art, Modifier.size(cover), RoundedCornerShape(14.dp))
                }
            }
            Spacer(Modifier.height(20.dp))
            CollectionFooter(s, on, 26.sp)
        }
    }
}

// 底层封面缺图时依次回退主封面、调色板色块
@Composable
private fun StackLayer(s: CardScope, extraIndex: Int, size: Dp, dx: Dp, dy: Dp, rotation: Float) {
    val painter: Painter? = s.art.extraCovers.getOrNull(extraIndex) ?: s.art.cover
    val shape = RoundedCornerShape(14.dp)
    val modifier = Modifier.offset(dx, dy).size(size).graphicsLayer { rotationZ = rotation }
    if (painter != null) {
        CoverArt(s.art.withCover(painter), modifier, shape)
    } else {
        Box(modifier.clip(shape).background(s.paletteColor(extraIndex + 1)))
    }
}

// 专辑：封套抽出黑胶
@Composable
internal fun AlbumVinylCard(s: CardScope) {
    val fill = s.fill(Color(0xFF111111))
    val on = fill.onColor
    CardRoot(fill, s.art) {
        Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = s.verticalPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(NeteaseRed))
                Spacer(Modifier.width(8.dp))
                CardText("ALBUM", on.copy(alpha = 0.7f), 12.sp, letterSpacing = 0.3.em)
            }
            Spacer(Modifier.height(18.dp))
            VinylSleeve(s, fill, Modifier.weight(1f).fillMaxWidth())
            Spacer(Modifier.height(22.dp))
            CollectionFooter(s, on, 30.sp)
        }
    }
}

// 歌手：大字名称配圆形头像
@Composable
internal fun ArtistPosterCard(s: CardScope) {
    val fill = s.fill(s.coverBase)
    val on = fill.onColor
    val nameSize = if (s.isStory) 48.sp else 40.sp
    val nameLines = if (s.isStory) 3 else 2
    CardRoot(fill, s.art, shade = true) {
        Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = s.verticalPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(NeteaseRed))
                Spacer(Modifier.width(8.dp))
                CardText("ARTIST", on.copy(alpha = 0.7f), 12.sp, letterSpacing = 0.3.em)
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 14.dp)) {
                val nameHeight = (nameSize.value * 1.25f * nameLines).dp
                val avatar = minOf(maxWidth * 0.62f, (maxHeight - nameHeight - 8.dp).coerceAtLeast(56.dp))
                CoverArt(s.art, Modifier.align(Alignment.TopEnd).size(avatar), CircleShape)
                CardText(
                    s.content.title,
                    on,
                    nameSize,
                    Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                    weight = FontWeight.Black,
                    maxLines = nameLines,
                    letterSpacing = (-0.02).em
                )
            }
            CollectionFooter(s, on, nameSize, showTitle = false)
        }
    }
}
