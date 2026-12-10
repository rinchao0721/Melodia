package com.lin0721.linmusic.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserProfile
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.badge.DraggableUnreadBadge
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.ContentSwitchDurationMs
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.uiTween
import com.lin0721.linmusic.feature.message.domain.PrivateConversation
import com.lin0721.linmusic.feature.message.ui.ConversationPreviewState
import com.lin0721.linmusic.feature.message.ui.PrivateConversationRow
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.ChevronDown
import com.lin0721.linmusic.core.ui.icons.ChevronRight
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.ui.icons.Insights

private val SidebarHorizontalPadding = 20.dp
private val AccountCardShape = RoundedCornerShape(20.dp)

 // 侧边栏
@Composable
fun ProfileSidebar(
    userProfile: UserProfile?,
    allAccounts: List<StoredAccount>,
    currentAccountId: AccountId?,
    showGuestEntry: Boolean,
    showMessageSection: Boolean = true,
    showListenDataEntry: Boolean = true,
    canOpenRecentPlay: Boolean = userProfile != null,
    canOpenCloud: Boolean = userProfile != null,
    isLocalMode: Boolean = false,
    onSelectLocal: () -> Unit = {},
    privateUnreadCount: Int = 0,
    conversationPreview: ConversationPreviewState = ConversationPreviewState(),
    onDismissUnread: () -> Unit = {},
    onDismissConversationUnread: (PrivateConversation) -> Unit = {},
    onLogin: () -> Unit,
    onAddAccount: () -> Unit,
    onSelectAccount: (StoredAccount) -> Unit,
    onSelectGuest: () -> Unit,
    onDismiss: () -> Unit,
    onNavigateToProfile: (uid: Long) -> Unit,
    canOpenKugouProfile: Boolean = false,
    onNavigateToKugouProfile: () -> Unit = {},
    onNavigateToRecentPlay: () -> Unit,
    onNavigateToListenData: () -> Unit,
    onNavigateToCloud: () -> Unit,
    onNavigateToDownloads: () -> Unit,
    onNavigateToMessage: () -> Unit,
    onOpenPrivateChat: (uid: Long) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    // 需要账号的入口，未登录时改为弹登录
    val withLogin: (() -> Unit) -> () -> Unit = { navigate ->
        {
            if (userProfile != null) {
                navigate()
            } else {
                onDismiss()
                onLogin()
            }
        }
    }
    val withAccess: (Boolean, () -> Unit) -> () -> Unit = { allowed, navigate ->
        {
            if (allowed) {
                navigate()
            } else {
                onDismiss()
                onLogin()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(310.dp)
            .background(MelodiaColors.ShellFill)
            .statusBarsPadding() // 避开状态栏
            .verticalScroll(rememberScrollState())
            .padding(bottom = MelodiaSpacing.lg)
    ) {
        AccountCard(
            allAccounts = allAccounts,
            currentAccountId = currentAccountId,
            showGuestEntry = showGuestEntry,
            isLocalMode = isLocalMode,
            onSelectLocal = onSelectLocal,
            onLogin = {
                onDismiss()
                onLogin()
            },
            onAddAccount = {
                onDismiss()
                onAddAccount()
            },
            onSelectAccount = onSelectAccount,
            onSelectGuest = onSelectGuest,
            onNavigateToProfile = onNavigateToProfile,
            canOpenKugouProfile = canOpenKugouProfile,
            onNavigateToKugouProfile = onNavigateToKugouProfile
        )

        Spacer(modifier = Modifier.height(MelodiaSpacing.sm))

        val navStrings = S.nav
        // 菜单区。每项跳二级页，收起抽屉由调用方负责
        SidebarMenuItem(
            icon = MelodiaIcons.History,
            title = navStrings.sidebarRecentPlay,
            onClick = withAccess(canOpenRecentPlay, onNavigateToRecentPlay)
        )
        if (showListenDataEntry) {
            SidebarMenuItem(
                icon = MelodiaIcons.Insights,
                title = navStrings.sidebarListenData,
                onClick = withLogin(onNavigateToListenData)
            )
        }
        SidebarMenuItem(
            icon = MelodiaIcons.Cloud,
            title = navStrings.sidebarCloud,
            onClick = withAccess(canOpenCloud, onNavigateToCloud)
        )
        if (!isLocalMode) {
            SidebarMenuItem(
                icon = MelodiaIcons.Download,
                title = navStrings.sidebarDownloads,
                onClick = withLogin(onNavigateToDownloads)
            )
        }
        SidebarMenuItem(
            icon = MelodiaIcons.Settings,
            title = navStrings.sidebarSettings,
            onClick = onNavigateToSettings
        )

        if (showMessageSection) {
            HorizontalDivider(
                color = MelodiaColors.Overlay.copy(alpha = 0.1f),
                thickness = 1.dp,
                modifier = Modifier.padding(horizontal = SidebarHorizontalPadding, vertical = MelodiaSpacing.sm)
            )

            MessageSection(
                isLoggedIn = userProfile != null,
                unreadCount = privateUnreadCount,
                preview = conversationPreview,
                onDismissUnread = onDismissUnread,
                onDismissConversationUnread = onDismissConversationUnread,
                onOpenMessages = withLogin(onNavigateToMessage),
                onOpenPrivateChat = onOpenPrivateChat
            )
        }
    }
}

// 头部账户卡片：默认折叠，展开后为跨平台统一账号列表
@Composable
private fun AccountCard(
    allAccounts: List<StoredAccount>,
    currentAccountId: AccountId?,
    showGuestEntry: Boolean,
    isLocalMode: Boolean = false,
    onSelectLocal: () -> Unit,
    onLogin: () -> Unit,
    onAddAccount: () -> Unit,
    onSelectAccount: (StoredAccount) -> Unit,
    onSelectGuest: () -> Unit,
    onNavigateToProfile: (uid: Long) -> Unit,
    canOpenKugouProfile: Boolean = false,
    onNavigateToKugouProfile: () -> Unit = {}
) {
    var expanded by rememberSaveable(currentAccountId?.canonical, isLocalMode) { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = uiTween(ContentSwitchDurationMs, easing = FastOutSlowInEasing),
        label = "AccountCardArrow"
    )
    val commonStrings = S.common
    val navStrings = S.nav
    val current = remember(allAccounts, currentAccountId, isLocalMode) {
        if (isLocalMode) null else allAccounts.firstOrNull { it.accountId == currentAccountId }
    }
    val hasAccounts = allAccounts.isNotEmpty()
    val title = when {
        isLocalMode -> commonStrings.localAccount
        current != null -> current.displayName(commonStrings)
        hasAccounts -> commonStrings.neteaseGuest
        else -> navStrings.sidebarNotLoggedIn
    }
    val subtitle = when {
        isLocalMode -> navStrings.sidebarTapToSwitchAccount
        current?.platform == MusicPlatform.NETEASE -> navStrings.sidebarViewProfile
        current?.platform == MusicPlatform.KUGOU && canOpenKugouProfile -> navStrings.sidebarViewProfile
        current != null -> PlatformBrand.fullName(current.platform, commonStrings)
        hasAccounts -> navStrings.sidebarTapToSwitchAccount
        else -> navStrings.sidebarTapToLogin
    }

    Column(
        modifier = Modifier
            .padding(horizontal = MelodiaSpacing.md, vertical = MelodiaSpacing.sm)
            .fillMaxWidth()
            .clip(AccountCardShape)
            .background(MelodiaColors.CardSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressable(MelodiaPress.Row) {
                    when {
                        current?.platform == MusicPlatform.NETEASE -> onNavigateToProfile(current.uid)
                        current?.platform == MusicPlatform.KUGOU && canOpenKugouProfile -> onNavigateToKugouProfile()
                        hasAccounts || isLocalMode -> expanded = !expanded
                        else -> onLogin()
                    }
                }
                .padding(start = MelodiaSpacing.md, end = MelodiaSpacing.xs, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLocalMode) {
                AccountIconAvatar(MelodiaIcons.LocalMusic, 52.dp)
            } else {
                PlatformAccountAvatar(
                    account = current,
                    size = 52.dp,
                    platform = current?.platform ?: MusicPlatform.NETEASE.takeIf { hasAccounts }
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MelodiaColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = MelodiaColors.TextSecondary
                )
            }
            MelodiaIconButton(onClick = { expanded = !expanded }) {
                Icon(
                    imageVector = MelodiaIcons.ChevronDown,
                    contentDescription = if (expanded) navStrings.sidebarCollapseAccountsDesc else navStrings.sidebarExpandAccountsDesc,
                    tint = MelodiaColors.TextSecondary,
                    modifier = Modifier.rotate(arrowRotation)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(uiTween(ContentSwitchDurationMs, easing = FastOutSlowInEasing)) +
                expandVertically(uiTween(ContentSwitchDurationMs, easing = FastOutSlowInEasing)),
            exit = fadeOut(uiTween(ContentSwitchDurationMs, easing = FastOutSlowInEasing)) +
                shrinkVertically(uiTween(ContentSwitchDurationMs, easing = FastOutSlowInEasing))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    color = MelodiaColors.Overlay.copy(alpha = 0.08f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = MelodiaSpacing.md)
                )
                UnifiedAccountList(
                    accounts = allAccounts,
                    currentAccountId = currentAccountId,
                    showGuestEntry = showGuestEntry,
                    onSelectAccount = onSelectAccount,
                    onSelectGuest = onSelectGuest,
                    onAddAccount = onAddAccount,
                    showLocalEntry = true,
                    isLocalCurrent = isLocalMode,
                    onSelectLocal = onSelectLocal
                )
                Spacer(modifier = Modifier.height(MelodiaSpacing.xs))
            }
        }
    }
}

// 消息区：标题进消息页，下面最近几条私信直达聊天页
@Composable
private fun MessageSection(
    isLoggedIn: Boolean,
    unreadCount: Int,
    preview: ConversationPreviewState,
    onDismissUnread: () -> Unit,
    onDismissConversationUnread: (PrivateConversation) -> Unit,
    onOpenMessages: () -> Unit,
    onOpenPrivateChat: (uid: Long) -> Unit
) {
    val navStrings = S.nav
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .pressable(MelodiaPress.Row, onClick = onOpenMessages)
            .padding(horizontal = SidebarHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = navStrings.sidebarMessages,
            color = MelodiaColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Icon(
            imageVector = MelodiaIcons.ChevronRight,
            contentDescription = null,
            tint = MelodiaColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.weight(1f))
        if (isLoggedIn && unreadCount > 0) {
            DraggableUnreadBadge(
                count = unreadCount,
                onDismiss = onDismissUnread,
                containerColor = MelodiaColors.Accent,
                contentColor = MelodiaColors.OnAccent
            )
        }
    }

    val hint = when {
        !isLoggedIn -> navStrings.sidebarLoginForMessages
        preview.items.isNotEmpty() -> null
        preview.failed -> navStrings.sidebarMessagesLoadFailed
        preview.loaded -> navStrings.sidebarNoMessages
        else -> null
    }
    if (hint != null) {
        Text(
            text = hint,
            color = MelodiaColors.HintText,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = SidebarHorizontalPadding, vertical = MelodiaSpacing.sm)
        )
    } else if (isLoggedIn) {
        preview.items.forEach { conversation ->
            PrivateConversationRow(
                item = conversation,
                onClick = { onOpenPrivateChat(conversation.user.uid) },
                onDismissUnread = { onDismissConversationUnread(conversation) }
            )
        }
    }
}

// 菜单项组件 (SidebarMenuItem)
@Composable
private fun SidebarMenuItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .pressable(MelodiaPress.Row, onClick = onClick)
            .padding(horizontal = SidebarHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MelodiaColors.TextPrimary,
            modifier = Modifier.size(26.dp) // 微调图标尺寸
        )
        Spacer(modifier = Modifier.width(20.dp))
        Text(
            text = title,
            color = MelodiaColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.5.sp, // 稍微拉开字间距
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = MelodiaIcons.ChevronRight,
            contentDescription = null,
            tint = MelodiaColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
