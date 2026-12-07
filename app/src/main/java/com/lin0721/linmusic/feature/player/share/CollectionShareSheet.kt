package com.lin0721.linmusic.feature.player.share

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.share.ShareCardBackground
import com.lin0721.linmusic.core.share.ShareCardRatio
import com.lin0721.linmusic.core.share.ShareCardStyle
import com.lin0721.linmusic.core.share.ui.ShareCardExportSurface
import com.lin0721.linmusic.core.share.ui.ShareCardTypography
import com.lin0721.linmusic.core.share.ui.rememberShareCardCapture
import com.lin0721.linmusic.feature.message.ui.ShareToFriendUiState

// 歌单、专辑、歌手分享：直接进入预览页，类型固定，不带发给好友与歌词编辑
@Composable
fun CollectionShareSheet(
    request: CollectionShareRequest,
    onDismiss: () -> Unit
) {
    val qrToggle = rememberShareQrToggle()
    val art = rememberShareCardArt(request.coverUrl, extraCoverUrls = request.extraCoverUrls)
    val styles = ShareCardStyle.of(request.cardKind)
    var styleIndex by remember { mutableIntStateOf(0) }
    var background by remember { mutableStateOf<ShareCardBackground>(ShareCardBackground.Auto) }
    var ratio by remember { mutableStateOf(ShareCardRatio.PORTRAIT) }
    var typography by remember { mutableStateOf(ShareCardTypography()) }
    val style = styles[styleIndex.coerceIn(0, styles.lastIndex)]
    val capture = rememberShareCardCapture()
    val exporter = rememberShareImageExporter(capture) {
        "${request.content.title}_${AppI18n.current.player.share.shareCardStyleLabel(style)}"
    }
    val activeQrUrl = request.qrUrl?.takeIf { qrToggle.enabled }

    ShareSheetFrame(onDismiss = onDismiss) {
        ShareCardExportSurface(capture, request.content, style, background, ratio, art, typography, qrUrl = activeQrUrl)
        ShareCardPreviewPage(
            content = request.content,
            art = art,
            kind = request.cardKind,
            hasLyrics = false,
            styleIndex = styleIndex,
            background = background,
            ratio = ratio,
            typography = typography,
            blurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && art.cover != null,
            exporting = exporter.exporting,
            songLink = request.copyLink,
            qrUrl = request.qrUrl,
            showQrCode = qrToggle.enabled,
            onShowQrCodeChange = qrToggle.onChange,
            showFriendBar = false,
            friendUiState = ShareToFriendUiState.Idle,
            sentNotice = null,
            onNavigateToPrivateChat = {},
            onSendToFriend = {},
            onOpenMoreFriends = {},
            onKindChange = {},
            onStyleIndexChange = { styleIndex = it },
            onBackgroundChange = { background = it },
            onRatioChange = { ratio = it },
            onTypographyChange = { typography = it },
            onEditLyrics = null,
            onSave = exporter.save,
            onShare = exporter.share
        )
    }
}
