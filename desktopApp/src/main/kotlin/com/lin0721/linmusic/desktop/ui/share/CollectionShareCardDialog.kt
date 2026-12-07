package com.lin0721.linmusic.desktop.ui.share

import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.AppI18n
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.deeplink.SongLinkRequests
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.share.CollectionShareLink
import com.lin0721.linmusic.core.share.ShareCardBackground
import com.lin0721.linmusic.core.share.ShareCardContent
import com.lin0721.linmusic.core.share.ShareCardKind
import com.lin0721.linmusic.core.share.ShareCardRatio
import com.lin0721.linmusic.core.share.ShareCardStyle
import com.lin0721.linmusic.core.share.ShareCollectionKind
import com.lin0721.linmusic.core.share.ShareTrackEntry
import com.lin0721.linmusic.core.share.ui.ShareCard
import com.lin0721.linmusic.core.share.ui.ShareCardExportSurface
import com.lin0721.linmusic.core.share.ui.ShareCardTypography
import com.lin0721.linmusic.core.share.ui.rememberShareCardCapture
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.copyTextToClipboard
import com.lin0721.linmusic.desktop.ui.home.OutlineChip
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val COVER_SIZE = 1080

// 歌单、专辑、歌手分享卡片所需的展示数据与链接参数，打开弹窗时一次性取好
data class CollectionShareInfo(
    val kind: ShareCollectionKind,
    val platform: MusicPlatform,
    val id: String,
    val title: String,
    // 卡片副标题，如「by xxx」「歌手 · 2024」
    val subtitle: String,
    // 链接中携带的创建者或歌手名
    val linkArtist: String?,
    val stats: String?,
    val coverUrl: String?,
    val extraCoverUrls: List<String> = emptyList(),
    val tracks: List<ShareTrackEntry> = emptyList()
)

private val ShareCollectionKind.cardKind: ShareCardKind
    get() = when (this) {
        ShareCollectionKind.PLAYLIST -> ShareCardKind.PLAYLIST
        ShareCollectionKind.ALBUM -> ShareCardKind.ALBUM
        ShareCollectionKind.ARTIST -> ShareCardKind.ARTIST
    }

// 合集分享卡片：中间预览，右侧样式、背景、比例；导出为另存 PNG 或复制到剪贴板
@Composable
fun CollectionShareCardDialog(
    info: CollectionShareInfo,
    settingsPreferences: SettingsPreferences,
    songLinkRequests: SongLinkRequests? = null,
    onDismiss: () -> Unit
) {
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(NOTICE_MS)
            notice = null
        }
    }
    val scope = rememberCoroutineScope()
    val styles = remember(info.kind) { ShareCardStyle.of(info.kind.cardKind) }
    var style by remember(info) { mutableStateOf(styles.first()) }
    var background by remember { mutableStateOf<ShareCardBackground>(ShareCardBackground.Auto) }
    var ratio by remember { mutableStateOf(ShareCardRatio.PORTRAIT) }
    var exporting by remember { mutableStateOf<Export?>(null) }

    val art = rememberShareCardArt(info.coverUrl, COVER_SIZE, info.extraCoverUrls)
    val content = remember(info) {
        ShareCardContent(
            title = info.title,
            artist = info.subtitle,
            subtitle = info.subtitle,
            stats = info.stats,
            tracks = info.tracks
        )
    }
    val qrUrl = remember(info) {
        CollectionShareLink.qrShareUrl(info.kind, info.platform, info.id, info.title, info.linkArtist)
    }
    // 酷狗没有可用的原平台网页，复制中转页链接
    val copyLink = remember(info) {
        CollectionShareLink.webUrl(info.kind, info.platform, info.id) ?: qrUrl
    }
    val persistedQrEnabled by settingsPreferences.shareImageWithLink.collectAsState(initial = false)
    var qrEnabled by remember { mutableStateOf(persistedQrEnabled) }
    LaunchedEffect(persistedQrEnabled) { qrEnabled = persistedQrEnabled }
    val activeQrUrl = qrUrl?.takeIf { qrEnabled }
    val capture = rememberShareCardCapture()

    fun export(action: Export) {
        if (exporting != null) return
        exporting = action
        scope.launch {
            try {
                runShareExport(capture, action, "${info.title} - ${AppI18n.current.player.share.shareCardStyleLabel(style)}")?.let { notice = it }
            } finally {
                exporting = null
            }
        }
    }

    DesktopDialog(
        title = S.playlist.shareTitle(S.player.share.shareCardKindLabel(info.kind.cardKind)),
        onDismiss = onDismiss,
        width = 680.dp,
        actions = {
            notice?.let {
                Text(it, color = DesktopColors.TextGray, fontSize = 13.sp, modifier = Modifier.weight(1f))
            }
            copyLink?.let { link ->
                DialogButton(S.player.share.copyLinkChip, {
                    val ok = copyTextToClipboard(link)
                    if (ok) {
                        songLinkRequests?.markSelfHandled(link)
                        scope.launch { settingsPreferences.setLastHandledClipboardLink(link) }
                    }
                    notice = if (ok) AppI18n.current.player.share.linkCopiedToast else AppI18n.current.desktop.copyFailedToast
                })
            }
            DialogButton(S.common.cancel, onDismiss)
            DialogButton(S.desktop.saveAsAction, { export(Export.SAVE) }, loading = exporting == Export.SAVE)
            DialogButton(S.desktop.copyImageAction, { export(Export.COPY) }, primary = true, loading = exporting == Export.COPY)
        }
    ) {
        Box {
            ShareCardExportSurface(capture, content, style, background, ratio, art, ShareCardTypography(), qrUrl = activeQrUrl)
            Row(Modifier.fillMaxWidth().height(540.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Box(Modifier.width(300.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    ShareCard(
                        content = content,
                        style = style,
                        background = background,
                        ratio = ratio,
                        art = art,
                        modifier = Modifier.aspectRatio(ratio.aspect).clip(PreviewShape),
                        qrUrl = activeQrUrl
                    )
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Section(S.desktop.shareSectionStyle) {
                        styles.forEach { option -> OutlineChip(S.player.share.shareCardStyleLabel(option), option == style) { style = option } }
                    }
                    Section(S.desktop.shareSectionBackground) {
                        BackgroundSwatches(art, background) { background = it }
                    }
                    Section(S.desktop.shareSectionAspectRatio) {
                        ShareCardRatio.entries.forEach { option ->
                            OutlineChip(option.label, option == ratio) { ratio = option }
                        }
                    }
                    if (qrUrl != null) {
                        Section(S.desktop.shareSectionQrCode) {
                            OutlineChip(S.desktop.shareSectionQrCode, qrEnabled) {
                                val next = !qrEnabled
                                qrEnabled = next
                                scope.launch { settingsPreferences.saveShareImageWithLink(next) }
                            }
                        }
                    }
                }
            }
        }
    }
}
