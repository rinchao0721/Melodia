package com.lin0721.linmusic.desktop.ui.listentogether

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.listentogether.ListenTogetherState
import com.lin0721.linmusic.core.listentogether.domain.ListenTogetherMember
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.desktop.ui.components.Cover
import com.lin0721.linmusic.desktop.ui.components.DesktopTooltip
import com.lin0721.linmusic.desktop.ui.components.SuccessActionCapsule
import com.lin0721.linmusic.desktop.ui.components.TooltipSide
import com.lin0721.linmusic.desktop.ui.components.buildSuccessBannerMessage
import com.lin0721.linmusic.desktop.ui.components.copyTextToClipboard
import com.lin0721.linmusic.desktop.ui.components.uiTween
import com.lin0721.linmusic.desktop.ui.message.ShareToFriendDialog
import com.lin0721.linmusic.desktop.ui.message.ShareToFriendMode
import com.lin0721.linmusic.desktop.ui.nowplaying.rememberCoverBase
import com.lin0721.linmusic.desktop.ui.palette.rememberImmersiveColors
import com.lin0721.linmusic.desktop.ui.settings.SettingSwitch
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.desktop.ui.shell.PageViewModelFactory
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import com.lin0721.linmusic.feature.listentogether.ui.ListenTogetherViewModel
import com.lin0721.linmusic.feature.listentogether.ui.RoomSongPickerViewModel
import com.lin0721.linmusic.feature.message.domain.MessageUser
import kotlinx.coroutines.launch
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Copy
import com.lin0721.linmusic.core.ui.icons.Star

private val CoverSize = 280.dp
private val AvatarSize = 44.dp
private val CardShape = RoundedCornerShape(12.dp)
private const val COLOR_TRANSITION_MS = 800

private data class InviteSentBanner(val id: Long, val user: MessageUser)

// 一起听房间页：封面取色铺底，左栏为当前歌曲、成员与操作，右栏为房间队列
@Composable
fun ListenTogetherPage(
    viewModel: ListenTogetherViewModel,
    songPicker: RoomSongPickerViewModel,
    pageViewModels: PageViewModelFactory,
    modifier: Modifier = Modifier
) {
    val navigator = LocalDesktopNavigator.current
    val state by viewModel.state.collectAsState()
    val nowPlaying by viewModel.nowPlaying.collectAsState()
    val position by viewModel.position.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val tracks by viewModel.roomTracks.collectAsState()
    val scope = rememberCoroutineScope()
    var showPicker by remember { mutableStateOf(false) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var sentBanner by remember { mutableStateOf<InviteSentBanner?>(null) }
    var sentBannerVisible by remember { mutableStateOf(false) }
    var nextBannerId by remember { mutableLongStateOf(0L) }
    if (showPicker) RoomSongPickerDialog(songPicker, onDismiss = { showPicker = false })
    if (showInviteDialog) {
        ShareToFriendDialog(
            mode = ShareToFriendMode.ListenInvite(
                songName = nowPlaying?.title?.takeIf { it.isNotBlank() },
                buildInviteText = viewModel::currentInviteText
            ),
            factory = pageViewModels,
            onSent = { user ->
                nextBannerId += 1
                sentBanner = InviteSentBanner(nextBannerId, user)
                sentBannerVisible = true
            },
            onDismiss = { showInviteDialog = false }
        )
    }
    LaunchedEffect(viewModel) { viewModel.messages.collect { navigator.showMessage(it) } }

    val immersive = rememberImmersiveColors(rememberCoverBase(nowPlaying?.artworkUri))
    val background by animateColorAsState(immersive.fill, uiTween(COLOR_TRANSITION_MS), label = "roomBackground")
    val content = immersive.content
    val secondary = immersive.inactive
    val cardFill = content.copy(alpha = 0.10f)

    Box(modifier.fillMaxSize().background(background)) {
        if (!state.active) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(state.message ?: S.social.listenTogether.errorNotInRoom, color = content, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                PillButton(S.common.back, content, cardFill) { navigator.goBack() }
            }
            return@Box
        }
        Row(Modifier.fillMaxSize().padding(32.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            // 窗口较矮时左栏可滚动，开关与操作按钮不会被截断
            Column(
                Modifier.width(CoverSize + 40.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                RoomHeader(state, content, secondary)
                Cover(nowPlaying?.artworkUri, CoverSize, shape = RoundedCornerShape(16.dp))
                Column {
                    Text(
                        nowPlaying?.title?.ifBlank { null } ?: S.social.listenTogether.notPlaying,
                        color = content,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(nowPlaying?.artist.orEmpty(), color = secondary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f },
                        color = content,
                        trackColor = content.copy(alpha = 0.2f),
                        modifier = Modifier.width(CoverSize).height(3.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            !state.isHost -> S.social.listenTogether.controlHintMember
                            state.allowMemberControl -> S.social.listenTogether.controlHintHostAllowed
                            else -> S.social.listenTogether.controlHintHostOnly
                        },
                        color = secondary,
                        fontSize = 12.sp
                    )
                }
                MembersCard(state, content, secondary, cardFill)
                if (state.isHost) {
                    Row(
                        Modifier.fillMaxWidth().clip(CardShape).background(cardFill).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(S.social.listenTogether.allowMemberControlTitle, color = content, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(S.desktop.whenOffMembersActionsAreReverted, color = secondary, fontSize = 12.sp)
                        }
                        SettingSwitch(state.allowMemberControl, onChange = viewModel::setAllowMemberControl)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.isHost) {
                        PillButton(S.social.listenTogether.inviteFriendsAction, background, content, icon = { Icon(MelodiaIcons.PersonAdd, null, tint = background, modifier = Modifier.size(16.dp)) }) {
                            showInviteDialog = true
                        }
                        DesktopTooltip(S.social.listenTogether.copyInviteDesc, side = TooltipSide.Top) {
                            Box(
                                Modifier.size(34.dp)
                                    .clip(CircleShape)
                                    .background(cardFill)
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable {
                                        scope.launch {
                                            val text = viewModel.currentInviteText()
                                            if (text.isNotBlank()) {
                                                navigator.showMessage(if (copyTextToClipboard(text)) AppI18n.current.desktop.listenTogetherInviteCopied else AppI18n.current.desktop.copyFailedToast)
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(MelodiaIcons.Copy, S.social.listenTogether.copyInviteDesc, tint = content, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    PillButton(if (state.isHost) S.social.listenTogether.endRoomAction else S.social.listenTogether.leaveRoomAction, content, cardFill) { viewModel.leave() }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (state.roomSongIds.isEmpty()) S.social.listenTogether.roomQueueTitle else S.social.listenTogether.roomQueueTitleWithCount(state.roomSongIds.size),
                        color = content,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    PillButton(S.social.listenTogether.addSongsAction, background, content, icon = { Icon(MelodiaIcons.Plus, null, tint = background, modifier = Modifier.size(16.dp)) }) {
                        showPicker = true
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (tracks.isEmpty()) {
                    Text(
                        if (state.roomSongIds.isEmpty()) S.desktop.listenTogetherEmptyQueueDesktop else S.social.listenTogether.roomQueueLoading,
                        color = secondary,
                        fontSize = 13.sp
                    )
                } else {
                    LazyColumn(Modifier.fillMaxSize().clip(CardShape).background(cardFill)) {
                        itemsIndexed(tracks, key = { index, item -> "${item.songId}_$index" }) { index, item ->
                            RoomTrackRow(
                                index = index,
                                item = item,
                                active = item.songId == nowPlaying?.songId,
                                clickable = true,
                                content = content,
                                secondary = secondary,
                                onClick = { viewModel.playRoomTrack(index) }
                            )
                        }
                    }
                }
            }
        }
        val currentBanner = sentBanner
        SuccessActionCapsule(
            bannerKey = currentBanner?.id,
            visible = sentBannerVisible && currentBanner != null,
            message = currentBanner?.let { buildSuccessBannerMessage(S.player.share.sentToPrefix, it.user.nickname) } ?: AnnotatedString(""),
            actionLabel = S.player.share.goToChatAction,
            onAction = {
                val target = currentBanner?.user ?: return@SuccessActionCapsule
                sentBannerVisible = false
                navigator.openMessages(target.uid, target.nickname, target.avatarUrl)
            },
            onHide = { sentBannerVisible = false },
            avatarUrl = currentBanner?.user?.avatarUrl,
            showAvatar = currentBanner != null,
            modifier = Modifier.padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun RoomHeader(state: ListenTogetherState, content: Color, secondary: Color) {
    Column {
        Text(S.player.core.listenTogether, color = content, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(6.dp).clip(CircleShape)
                    .background(if (state.message != null) DesktopColors.TextTertiary else DesktopColors.Success)
            )
            Spacer(Modifier.width(6.dp))
            Text((state.message ?: S.social.listenTogether.syncingStatus) + if (state.isHost) S.social.listenTogether.roleHostSuffix else S.social.listenTogether.roleGuestSuffix, color = secondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun MembersCard(state: ListenTogetherState, content: Color, secondary: Color, cardFill: Color) {
    Column(Modifier.fillMaxWidth().clip(CardShape).background(cardFill).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(S.social.listenTogether.membersTitle, color = content, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(S.social.listenTogether.memberCount(state.members.size), color = secondary, fontSize = 12.sp)
        }
        Spacer(Modifier.height(8.dp))
        if (state.members.isEmpty()) {
            Text(S.social.listenTogether.waitingForMembers, color = secondary, fontSize = 12.sp)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                state.members.forEach { member ->
                    MemberAvatar(member, member.userId == state.creatorId, content, secondary)
                }
            }
        }
    }
}

@Composable
private fun MemberAvatar(member: ListenTogetherMember, isHost: Boolean, content: Color, secondary: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp)) {
        Box {
            Cover(
                member.avatarUrl.ifBlank { null },
                AvatarSize,
                shape = CircleShape,
                modifier = if (isHost) Modifier.border(2.dp, content, CircleShape) else Modifier
            )
            if (isHost) {
                Box(
                    Modifier.align(Alignment.BottomEnd).size(16.dp).clip(CircleShape).background(content),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(MelodiaIcons.Star, S.social.listenTogether.hostBadgeDesc, tint = DesktopColors.Vip, modifier = Modifier.size(12.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            member.nickname.ifBlank { member.userId.toString() },
            color = if (isHost) content else secondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RoomTrackRow(
    index: Int,
    item: QueueItem,
    active: Boolean,
    clickable: Boolean,
    content: Color,
    secondary: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier.fillMaxWidth()
            .hoverable(interaction)
            .background(if (hovered && clickable) content.copy(alpha = 0.08f) else Color.Transparent)
            .then(if (clickable) Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
            if (active) {
                Icon(MelodiaIcons.Recognition, S.desktop.nowPlayingTitle, tint = content, modifier = Modifier.size(16.dp))
            } else {
                Text("${index + 1}", color = secondary, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.width(8.dp))
        Cover(item.coverUrl, 40.dp, shape = RoundedCornerShape(6.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                color = content,
                fontSize = 14.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(item.artist, color = secondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PillButton(
    text: String,
    textColor: Color,
    fill: Color,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier.clip(CircleShape).background(fill)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = textColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
