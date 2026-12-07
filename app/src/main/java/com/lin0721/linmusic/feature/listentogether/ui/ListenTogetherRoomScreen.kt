package com.lin0721.linmusic.feature.listentogether.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.listentogether.ListenTogetherState
import com.lin0721.linmusic.core.listentogether.domain.ListenTogetherMember
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.ui.components.AntiFlickerCoverImage
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.ui.components.MelodiaSwitch
import com.lin0721.linmusic.core.ui.components.PlayingEqualizerBars
import com.lin0721.linmusic.core.ui.theme.FallbackBackdropPalette
import com.lin0721.linmusic.core.ui.theme.ImmersiveTheme
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.PaletteMemoryCache
import com.lin0721.linmusic.core.ui.theme.extractBackdropPaletteFromUrl
import com.lin0721.linmusic.core.ui.theme.rememberImmersiveColors
import com.lin0721.linmusic.core.ui.theme.uiEnter
import com.lin0721.linmusic.core.ui.theme.uiExit
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.message.domain.MessageUser
import com.lin0721.linmusic.feature.message.ui.ShareSentCapsule
import com.lin0721.linmusic.feature.message.ui.ShareToFriendMode
import com.lin0721.linmusic.feature.message.ui.ShareToFriendSheet
import com.lin0721.linmusic.feature.message.ui.ShareToFriendViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ChevronDown
import com.lin0721.linmusic.core.ui.icons.Copy
import com.lin0721.linmusic.core.ui.icons.Star
import com.lin0721.linmusic.core.ui.icons.Swap

private val CoverSize = 220.dp
private val AvatarSize = 44.dp
private val QueueCoverSize = 40.dp
private val CardShape = RoundedCornerShape(16.dp)
private const val COLOR_TRANSITION_MS = 800
private const val INVITE_SENT_NOTICE_DURATION_MS = 2500L

private data class InviteSentNotice(
    val id: Long,
    val user: MessageUser
)

// 一起听房间页：封面取色铺底，自上而下为状态栏、封面与当前歌曲、成员、房间队列、邀请与退出
@Composable
fun ListenTogetherRoomScreen(
    viewModel: ListenTogetherViewModel,
    onClose: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val nowPlaying by viewModel.nowPlaying.collectAsState()
    val position by viewModel.position.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val tracks by viewModel.roomTracks.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val motion = LocalUiMotion.current
    val shareToFriendViewModel: ShareToFriendViewModel = koinViewModel()

    val coverUrl = nowPlaying?.artworkUri.orEmpty()
    var paletteBase by remember { mutableStateOf(FallbackBackdropPalette.base) }
    LaunchedEffect(nowPlaying?.mediaId, coverUrl) {
        val mediaId = nowPlaying?.mediaId
        val cached = mediaId?.let { PaletteMemoryCache.get(it) }
        paletteBase = when {
            cached != null -> cached.base
            coverUrl.isNotEmpty() -> extractBackdropPaletteFromUrl(context, coverUrl).also { palette ->
                if (mediaId != null) PaletteMemoryCache.put(mediaId, palette)
            }.base
            else -> FallbackBackdropPalette.base
        }
    }
    val immersive = rememberImmersiveColors(paletteBase)
    val background by animateColorAsState(immersive.fill, uiTween(COLOR_TRANSITION_MS), label = "roomBackground")

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }

    var showPicker by remember { mutableStateOf(false) }
    if (showPicker) {
        RoomSongPickerSheet(onDismiss = { showPicker = false })
    }

    var showInviteSheet by remember { mutableStateOf(false) }
    var sentNotice by remember { mutableStateOf<InviteSentNotice?>(null) }
    var nextSentNoticeId by remember { mutableLongStateOf(0L) }
    var heldSentNotice by remember { mutableStateOf(sentNotice) }
    if (sentNotice != null) {
        heldSentNotice = sentNotice
    }
    var actionBarHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(shareToFriendViewModel) {
        shareToFriendViewModel.toastEvent.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }
    LaunchedEffect(shareToFriendViewModel) {
        shareToFriendViewModel.shareCompleted.collect { recipient ->
            showInviteSheet = false
            nextSentNoticeId += 1L
            sentNotice = InviteSentNotice(id = nextSentNoticeId, user = recipient)
        }
    }
    LaunchedEffect(sentNotice?.id) {
        val current = sentNotice ?: return@LaunchedEffect
        delay(INVITE_SENT_NOTICE_DURATION_MS)
        if (sentNotice?.id == current.id) {
            sentNotice = null
        }
    }

    if (showInviteSheet) {
        ShareToFriendSheet(
            mode = ShareToFriendMode.ListenInvite(
                songName = nowPlaying?.title.orEmpty(),
                inviteTextProvider = { viewModel.currentInviteText() }
            ),
            handleToasts = false,
            viewModel = shareToFriendViewModel,
            onDismiss = { showInviteSheet = false }
        )
    }

    // 会话结束（被结束、断网退出）后自动关闭
    LaunchedEffect(state.active) { if (!state.active) onClose() }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        ImmersiveTheme(paletteBase) {
            val lt = S.social.listenTogether
            val content = MelodiaColors.OnPlayer
            val secondary = MelodiaColors.OnCoverSecondary
            val cardFill = content.copy(alpha = 0.10f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(background)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md)
                ) {
                    item {
                        RoomTopBar(state = state, content = content, secondary = secondary, onClose = onClose)
                    }
                    item {
                        NowPlayingSection(
                            coverUrl = coverUrl,
                            title = nowPlaying?.title.orEmpty(),
                            artist = nowPlaying?.artist.orEmpty(),
                            progress = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                            followText = when {
                                !state.isHost -> lt.controlHintMember
                                state.allowMemberControl -> lt.controlHintHostAllowed
                                else -> lt.controlHintHostOnly
                            },
                            content = content,
                            secondary = secondary
                        )
                    }
                    item {
                        MembersSection(state = state, content = content, secondary = secondary, cardFill = cardFill)
                    }
                    if (state.isHost) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = MelodiaSpacing.lg)
                                    .clip(CardShape)
                                    .background(cardFill)
                                    .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = lt.allowMemberControlTitle, color = content, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text(text = lt.allowMemberControlSubtitle, color = secondary, fontSize = 12.sp)
                                }
                                MelodiaSwitch(checked = state.allowMemberControl, onCheckedChange = viewModel::setAllowMemberControl)
                            }
                        }
                    }
                    item {
                        Text(
                            text = if (state.roomSongIds.isEmpty()) lt.roomQueueTitle else lt.roomQueueTitleWithCount(state.roomSongIds.size),
                            color = content,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = MelodiaSpacing.lg)
                        )
                    }
                    if (tracks.isEmpty()) {
                        item {
                            Text(
                                text = if (state.roomSongIds.isEmpty()) lt.roomQueueEmpty else lt.roomQueueLoading,
                                color = secondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = MelodiaSpacing.lg)
                            )
                        }
                    } else {
                        itemsIndexed(tracks, key = { index, item -> "${item.songId}_$index" }) { index, item ->
                            RoomTrackRow(
                                item = item,
                                active = item.songId == nowPlaying?.songId,
                                clickable = true,
                                content = content,
                                secondary = secondary,
                                onClick = { viewModel.playRoomTrack(index) }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(MelodiaSpacing.sm)) }
                }
                // 底部固定操作栏：队列再长也能直接点到
                RoomActionBar(
                    isHost = state.isHost,
                    content = content,
                    background = background,
                    cardFill = cardFill,
                    onAddSongs = { showPicker = true },
                    onInviteFriends = { showInviteSheet = true },
                    onCopyInvite = {
                        scope.launch {
                            val text = viewModel.currentInviteText()
                            if (text.isNotBlank()) {
                                clipboard.setText(AnnotatedString(text))
                                Toast.makeText(context, AppI18n.current.social.listenTogether.toastInviteCopied, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onLeave = { viewModel.leave() },
                    modifier = Modifier.onSizeChanged { actionBarHeightPx = it.height }
                )
                }

            val bottomClearance = if (actionBarHeightPx > 0) {
                with(density) { actionBarHeightPx.toDp() } + MelodiaSpacing.sm
            } else {
                72.dp
            }
            val slideOffsetPx = with(density) { 12.dp.roundToPx() }
            AnimatedVisibility(
                visible = sentNotice != null,
                enter = uiEnter(
                    fadeIn(uiTween(220)) +
                        slideInVertically(uiTween(220)) { slideOffsetPx }
                ),
                exit = uiExit(fadeOut(uiTween(200))),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = MelodiaSpacing.md)
                    .padding(bottom = bottomClearance)
            ) {
                heldSentNotice?.let { notice ->
                    AnimatedContent(
                        targetState = notice,
                        transitionSpec = {
                            motion.transform(fadeIn(motion.tween(150)) togetherWith fadeOut(motion.tween(120)))
                        },
                        contentKey = { it.id },
                        label = "inviteSentNotice"
                    ) { current ->
                        ShareSentCapsule(
                            prefixText = lt.inviteSentPrefix,
                            highlightText = current.user.nickname.trim().ifEmpty { lt.peerFallbackName },
                            user = current.user
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun RoomTopBar(state: ListenTogetherState, content: Color, secondary: Color, onClose: () -> Unit) {
    val lt = S.social.listenTogether
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MelodiaIconButton(onClick = onClose) {
            Icon(MelodiaIcons.ChevronDown, contentDescription = lt.collapseRoomDesc, tint = content)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = lt.title, color = content, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                val unstable = state.message != null
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (unstable) MelodiaColors.TextTertiary else MelodiaColors.Success)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = (state.message ?: lt.syncingStatus) + if (state.isHost) lt.roleHostSuffix else lt.roleGuestSuffix,
                    color = secondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun NowPlayingSection(
    coverUrl: String,
    title: String,
    artist: String,
    progress: Float,
    followText: String,
    content: Color,
    secondary: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AntiFlickerCoverImage(
            url = coverUrl,
            modifier = Modifier
                .size(CoverSize)
                .clip(RoundedCornerShape(20.dp))
        )
        Spacer(Modifier.height(MelodiaSpacing.lg))
        Text(
            text = title.ifBlank { S.social.listenTogether.notPlaying },
            color = content,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (artist.isNotBlank()) {
            Text(text = artist, color = secondary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(MelodiaSpacing.md))
        LinearProgressIndicator(
            progress = { progress },
            color = content,
            trackColor = content.copy(alpha = 0.2f),
            modifier = Modifier
                .widthIn(max = CoverSize + 80.dp)
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape)
        )
        Spacer(Modifier.height(MelodiaSpacing.sm))
        Text(text = followText, color = secondary, fontSize = 12.sp)
    }
}

@Composable
private fun MembersSection(state: ListenTogetherState, content: Color, secondary: Color, cardFill: Color) {
    val lt = S.social.listenTogether
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MelodiaSpacing.lg)
            .clip(CardShape)
            .background(cardFill)
            .padding(MelodiaSpacing.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = lt.membersTitle, color = content, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(text = lt.memberCount(state.members.size), color = secondary, fontSize = 12.sp)
        }
        Spacer(Modifier.height(MelodiaSpacing.sm))
        if (state.members.isEmpty()) {
            Text(text = lt.waitingForMembers, color = secondary, fontSize = 13.sp)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                items(state.members, key = { it.userId }) { member ->
                    MemberAvatar(member, isHost = member.userId == state.creatorId, content = content, secondary = secondary)
                }
                if (state.members.size == 2) {
                    item {
                        Icon(MelodiaIcons.Swap, contentDescription = null, tint = secondary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberAvatar(member: ListenTogetherMember, isHost: Boolean, content: Color, secondary: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
        Box {
            AsyncImage(
                model = member.avatarUrl.takeIf { it.isNotBlank() },
                contentDescription = member.nickname,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(AvatarSize)
                    .clip(CircleShape)
                    .background(content.copy(alpha = 0.2f))
                    .then(if (isHost) Modifier.border(2.dp, content, CircleShape) else Modifier)
            )
            if (isHost) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(content),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(MelodiaIcons.Star, contentDescription = S.social.listenTogether.hostBadgeDesc, tint = MelodiaColors.Vip, modifier = Modifier.size(12.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = member.nickname.ifBlank { member.userId.toString() },
            color = if (isHost) content else secondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// 队列行在有色铺底上，不复用主题色的 SongRow
@Composable
private fun RoomTrackRow(
    item: QueueItem,
    active: Boolean,
    clickable: Boolean,
    content: Color,
    secondary: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (clickable) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = MelodiaSpacing.lg, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AntiFlickerCoverImage(
            url = item.coverUrl,
            modifier = Modifier
                .size(QueueCoverSize)
                .clip(RoundedCornerShape(8.dp))
        )
        Spacer(Modifier.width(MelodiaSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = content,
                fontSize = 14.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = item.artist, color = secondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (active) {
            Spacer(Modifier.width(MelodiaSpacing.sm))
            PlayingEqualizerBars(color = content, animate = true)
        }
    }
}

@Composable
private fun RoomActionBar(
    isHost: Boolean,
    content: Color,
    background: Color,
    cardFill: Color,
    onAddSongs: () -> Unit,
    onInviteFriends: () -> Unit,
    onCopyInvite: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lt = S.social.listenTogether
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(background)
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MelodiaButton(
            onClick = onAddSongs,
            colors = ButtonDefaults.buttonColors(containerColor = content, contentColor = background),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(MelodiaIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(lt.addSongsAction, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (isHost) {
            MelodiaButton(
                onClick = onInviteFriends,
                colors = ButtonDefaults.buttonColors(containerColor = cardFill, contentColor = content),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(MelodiaIcons.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(lt.inviteFriendsAction, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            MelodiaIconButton(
                onClick = onCopyInvite,
                containerColor = cardFill
            ) {
                Icon(
                    imageVector = MelodiaIcons.Copy,
                    contentDescription = lt.copyInviteDesc,
                    tint = content,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        MelodiaButton(
            onClick = onLeave,
            colors = ButtonDefaults.buttonColors(containerColor = cardFill, contentColor = content),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = if (isHost) lt.endRoomAction else lt.leaveAction,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
