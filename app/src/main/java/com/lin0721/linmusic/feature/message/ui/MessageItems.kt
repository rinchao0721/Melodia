package com.lin0721.linmusic.feature.message.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.MessageStrings
import com.lin0721.linmusic.core.ui.badge.DraggableUnreadBadge
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.feature.cloud.domain.formatUploadedAt
import com.lin0721.linmusic.feature.message.domain.CommentMessage
import com.lin0721.linmusic.feature.message.domain.ForwardMessage
import com.lin0721.linmusic.feature.message.domain.MessageUser
import com.lin0721.linmusic.feature.message.domain.NoticeItem
import com.lin0721.linmusic.feature.message.domain.PrivateCardKind
import com.lin0721.linmusic.feature.message.domain.PrivateConversation
import com.lin0721.linmusic.core.ui.components.platformScopedLabel
import com.lin0721.linmusic.core.source.MusicPlatform

// 三个 Tab 共用的条目骨架：头像 + 昵称 + 副标题（动作与时间），正文由调用方填充
@Composable
private fun MessageRowFrame(
    user: MessageUser?,
    action: String,
    time: Long,
    onUserClick: (Long) -> Unit,
    body: @Composable ColumnScope.() -> Unit = {}
) {
    val userClick = user?.let { { onUserClick(it.uid) } }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.md, vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        AsyncImage(
            model = user?.avatarUrl?.takeIf { it.isNotBlank() }?.let { "$it?param=120y120" },
            contentDescription = user?.nickname,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MelodiaColors.Fill)
                .then(if (userClick != null) Modifier.clickable(onClick = userClick) else Modifier),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            val m = S.social.message
            Text(
                text = user?.nickname?.takeIf { it.isNotBlank() } ?: platformScopedLabel(MusicPlatform.NETEASE, m.userFallbackLabel),
                color = MelodiaColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = listOf(action, formatUploadedAt(time)).filter { it.isNotBlank() }.joinToString(" · "),
                color = MelodiaColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            body()
        }
    }
}

@Composable
private fun MessageContentText(text: String) {
    if (text.isBlank()) return
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = text.trim(),
        color = MelodiaColors.TextPrimary,
        fontSize = 14.sp,
        maxLines = 5,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun MessageSubText(text: String) {
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = text,
        color = MelodiaColors.TextSecondary,
        fontSize = 12.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun MessageQuote(text: String) {
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = text,
        color = MelodiaColors.TextSecondary,
        fontSize = 12.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(MelodiaColors.Overlay.copy(alpha = 0.06f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
fun CommentMessageRow(
    item: CommentMessage,
    onUserClick: (Long) -> Unit
) {
    val m = S.social.message
    MessageRowFrame(
        user = item.user,
        action = m.actionRepliedComment,
        time = item.time,
        onUserClick = onUserClick
    ) {
        MessageContentText(item.content)
        item.repliedContent?.let { MessageQuote(it) }
        item.resourceName?.let { name ->
            MessageSubText(
                listOfNotNull("《$name》", item.resourceCreator).joinToString(" - ")
            )
        }
    }
}

@Composable
fun ForwardMessageRow(
    item: ForwardMessage,
    onUserClick: (Long) -> Unit
) {
    val m = S.social.message
    MessageRowFrame(
        user = item.user,
        action = m.actionMentionedYou,
        time = item.time,
        onUserClick = onUserClick
    ) {
        MessageContentText(item.content)
    }
}

@Composable
fun NoticeRow(
    item: NoticeItem,
    songNames: Map<Long, String>,
    onUserClick: (Long) -> Unit
) {
    val m = S.social.message
    when (item) {
        is NoticeItem.CommentLike -> MessageRowFrame(
            user = item.user,
            action = m.actionLikedComment,
            time = item.time,
            onUserClick = onUserClick
        ) {
            if (item.commentContent.isNotBlank()) MessageQuote(item.commentContent.trim())
            item.songId?.let { songNames[it] }?.let { MessageSubText("《$it》") }
        }

        is NoticeItem.EventLike -> MessageRowFrame(
            user = item.user,
            action = m.actionLikedEvent,
            time = item.time,
            onUserClick = onUserClick
        ) {
            if (item.eventText.isNotBlank()) MessageQuote(item.eventText.trim())
        }

        is NoticeItem.PlaylistCollected -> MessageRowFrame(
            user = item.user,
            action = m.actionCollectedPlaylist,
            time = item.time,
            onUserClick = onUserClick
        ) {
            val summary = listOfNotNull(
                item.playlistName.takeIf { it.isNotBlank() }?.let { "《$it》" },
                item.trackCount.takeIf { it > 0 }?.let { m.playlistTrackCount(it) }
            ).joinToString(" · ")
            if (summary.isNotBlank()) MessageContentText(summary)
        }

        is NoticeItem.Unsupported -> UnsupportedNoticeRow(item.time)
    }
}

@Composable
private fun UnsupportedNoticeRow(time: Long) {
    val m = S.social.message
    Text(
        text = listOf(m.unsupportedNoticeType, formatUploadedAt(time)).filter { it.isNotBlank() }.joinToString(" · "),
        color = MelodiaColors.TextSecondary,
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.md, vertical = 14.dp)
    )
}

@Composable
fun PrivateConversationRow(
    item: PrivateConversation,
    onClick: () -> Unit,
    onDismissUnread: () -> Unit = {}
) {
    val m = S.social.message
    val summary = remember(item.lastMessage, m) { formatPrivateSummary(item.lastMessage, m) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(MelodiaPress.Row, onClick = onClick)
            .padding(horizontal = MelodiaSpacing.md, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = item.user.avatarUrl.takeIf { it.isNotBlank() }?.let { "$it?param=120y120" },
            contentDescription = item.user.nickname,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MelodiaColors.Fill),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.user.nickname.takeIf { it.isNotBlank() } ?: platformScopedLabel(MusicPlatform.NETEASE, m.userFallbackLabel),
                    color = MelodiaColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val timeText = formatUploadedAt(item.lastTime)
                if (timeText.isNotBlank()) {
                    Text(
                        text = timeText,
                        color = MelodiaColors.TextTertiary,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val secondaryColor = MelodiaColors.TextSecondary
                val noteTintColor = MelodiaColors.AccentText
                Text(
                    text = buildAnnotatedString {
                        if (summary.isShare) {
                            withStyle(SpanStyle(color = noteTintColor)) {
                                append("♪ ")
                            }
                        }
                        withStyle(SpanStyle(color = secondaryColor)) {
                            append(summary.text)
                        }
                    },
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (item.unreadCount > 0) {
                    DraggableUnreadBadge(
                        count = item.unreadCount,
                        onDismiss = onDismissUnread,
                        containerColor = MelodiaColors.Accent,
                        contentColor = MelodiaColors.OnAccent
                    )
                }
            }
        }
    }
}

private data class PrivateSummary(val isShare: Boolean, val text: String)

private val shareSummaryRules = listOf(
    "分享单曲" to PrivateCardKind.Song,
    "Shared song" to PrivateCardKind.Song,
    "Shared Song" to PrivateCardKind.Song,
    "分享歌单" to PrivateCardKind.Playlist,
    "Shared Playlist" to PrivateCardKind.Playlist,
    "分享专辑" to PrivateCardKind.Album,
    "Shared Album" to PrivateCardKind.Album,
    "分享MV" to PrivateCardKind.Mv,
    "Shared MV" to PrivateCardKind.Mv,
    "分享分享" to PrivateCardKind.General,
    "Shared Share" to PrivateCardKind.General
)

private fun formatPrivateSummary(raw: String?, strings: MessageStrings): PrivateSummary {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return PrivateSummary(isShare = false, text = strings.noMessagesSummary)
    for ((prefix, kind) in shareSummaryRules) {
        val label = strings.cardKindLabel(kind)
        if (trimmed == prefix) {
            return PrivateSummary(isShare = true, text = "[$label]")
        }
        val withFullColon = "$prefix："
        val withHalfColon = "$prefix:"
        when {
            trimmed.startsWith(withFullColon) -> {
                val title = trimmed.removePrefix(withFullColon).trim()
                return PrivateSummary(isShare = true, text = if (title.isEmpty()) "[$label]" else "[$label] $title")
            }
            trimmed.startsWith(withHalfColon) -> {
                val title = trimmed.removePrefix(withHalfColon).trim()
                return PrivateSummary(isShare = true, text = if (title.isEmpty()) "[$label]" else "[$label] $title")
            }
        }
    }
    return PrivateSummary(isShare = false, text = trimmed)
}
