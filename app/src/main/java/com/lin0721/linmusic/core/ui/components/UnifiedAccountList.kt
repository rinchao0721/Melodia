package com.lin0721.linmusic.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.lin0721.linmusic.core.auth.AccountSwitcher
import com.lin0721.linmusic.core.auth.StoredAccount
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.CommonStrings
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.icons.Check
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

// 平台品牌色与短名，账号徽标和首次启动页共用
internal object PlatformBrand {
    val NeteaseRed = Color(0xFFE60026)
    val KugouBlue = Color(0xFF2979FF)

    fun color(platform: MusicPlatform): Color = when (platform) {
        MusicPlatform.KUGOU -> KugouBlue
        else -> NeteaseRed
    }

    fun label(platform: MusicPlatform, common: CommonStrings = AppI18n.current.common): String = when (platform) {
        MusicPlatform.KUGOU -> common.platformKugou
        else -> common.platformNetease
    }

    fun fullName(platform: MusicPlatform, common: CommonStrings = AppI18n.current.common): String = when (platform) {
        MusicPlatform.KUGOU -> common.platformKugouFull
        MusicPlatform.NETEASE -> common.platformNeteaseFull
        else -> platform.displayName
    }
}

// 跨平台切换会清空播放队列，需先确认
internal fun requiresQueueClearConfirm(currentPlatform: MusicPlatform, targetPlatform: MusicPlatform): Boolean =
    currentPlatform != targetPlatform

internal fun StoredAccount.displayName(common: CommonStrings = AppI18n.current.common): String =
    nickname.ifBlank { common.platformUserFallback(PlatformBrand.label(platform, common), effectivePlatformUid) }

// 网易图片走缩略参数，其他平台原样
internal fun accountAvatarModel(account: StoredAccount?): String? {
    val url = account?.avatarUrl?.takeIf { it.isNotBlank() } ?: return null
    return if (account.platform == MusicPlatform.NETEASE && !url.contains('?')) "$url?param=200y200" else url
}

sealed interface PendingAccountSwitch {
    val targetPlatform: MusicPlatform

    data class ToAccount(val account: StoredAccount) : PendingAccountSwitch {
        override val targetPlatform: MusicPlatform get() = account.platform
    }

    data object ToGuest : PendingAccountSwitch {
        override val targetPlatform: MusicPlatform get() = MusicPlatform.NETEASE
    }

    data object ToLocal : PendingAccountSwitch {
        override val targetPlatform: MusicPlatform get() = MusicPlatform.LOCAL
    }
}

// 账号菜单的切换动作：跨平台先弹确认，同平台直接切
@Stable
class AccountSwitchController internal constructor(
    private val scope: CoroutineScope,
    private val accountSwitcher: AccountSwitcher,
    private val currentPlatform: State<MusicPlatform>
) {
    var pending by mutableStateOf<PendingAccountSwitch?>(null)
        private set

    fun requestAccount(account: StoredAccount) = request(PendingAccountSwitch.ToAccount(account))

    fun requestGuest() = request(PendingAccountSwitch.ToGuest)

    fun requestLocal() = request(PendingAccountSwitch.ToLocal)

    fun confirm() {
        val target = pending ?: return
        pending = null
        execute(target)
    }

    fun cancel() {
        pending = null
    }

    private fun request(target: PendingAccountSwitch) {
        if (requiresQueueClearConfirm(currentPlatform.value, target.targetPlatform)) {
            pending = target
        } else {
            execute(target)
        }
    }

    private fun execute(target: PendingAccountSwitch) {
        scope.launch {
            val common = AppI18n.current.common
            when (target) {
                is PendingAccountSwitch.ToAccount -> {
                    if (accountSwitcher.switchToAccount(target.account.accountId)) {
                        ToastManager.showToast(common.switchedToAccount(target.account.displayName(common)))
                    }
                }
                PendingAccountSwitch.ToGuest -> {
                    if (accountSwitcher.browseAsGuest()) {
                        ToastManager.showToast(common.switchedToNeteaseGuest)
                    }
                }
                PendingAccountSwitch.ToLocal -> {
                    if (accountSwitcher.enterLocalMode()) {
                        ToastManager.showToast(common.enteredLocalMode)
                    }
                }
            }
        }
    }
}

@Composable
fun rememberAccountSwitchController(): AccountSwitchController {
    val accountSwitcher: AccountSwitcher = koinInject()
    val userPreferences: UserPreferences = koinInject()
    val scope = rememberCoroutineScope()
    val currentPlatform = userPreferences.currentPlatform.collectAsStateWithLifecycle(initialValue = MusicPlatform.NETEASE)
    val latestPlatform = rememberUpdatedState(currentPlatform.value)
    return remember(accountSwitcher, scope) { AccountSwitchController(scope, accountSwitcher, latestPlatform) }
}

// 跨平台切换确认弹窗
@Composable
fun AccountSwitchConfirmDialog(controller: AccountSwitchController) {
    val target = controller.pending ?: return
    val common = S.common
    val targetName = when (target) {
        is PendingAccountSwitch.ToAccount ->
            "${PlatformBrand.label(target.account.platform, common)} · ${target.account.displayName(common)}"
        PendingAccountSwitch.ToGuest -> common.neteaseGuest
        PendingAccountSwitch.ToLocal -> common.localMode
    }
    AlertDialog(
        onDismissRequest = controller::cancel,
        title = { Text(common.switchAccountTitle(targetName), color = MelodiaColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = { Text(common.switchAccountMessage, color = MelodiaColors.TextSecondary, fontSize = 14.sp) },
        confirmButton = {
            MelodiaTextButton(
                onClick = controller::confirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MelodiaColors.Accent)
            ) {
                Text(common.switchAction, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            MelodiaTextButton(onClick = controller::cancel) {
                Text(common.cancel, color = MelodiaColors.TextPrimary)
            }
        },
        containerColor = MelodiaColors.Surface,
        shape = RoundedCornerShape(10.dp)
    )
}

// 添加账号第一步：选平台
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAccountPlatformSheet(
    showKugou: Boolean,
    onDismiss: () -> Unit,
    onPick: (MusicPlatform) -> Unit
) {
    val common = S.common
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = MelodiaSpacing.lg)
        ) {
            Text(
                text = common.addAccount,
                color = MelodiaColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = MelodiaSpacing.lg, vertical = MelodiaSpacing.sm)
            )
            val platforms = if (showKugou) listOf(MusicPlatform.NETEASE, MusicPlatform.KUGOU) else listOf(MusicPlatform.NETEASE)
            platforms.forEach { platform ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .pressable(MelodiaPress.Row) { onPick(platform) }
                        .padding(horizontal = MelodiaSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(PlatformBrand.color(platform))
                    )
                    Spacer(modifier = Modifier.width(MelodiaSpacing.md))
                    Text(
                        text = common.loginPlatform(PlatformBrand.fullName(platform, common)),
                        color = MelodiaColors.TextPrimary,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

// 带平台徽标的圆形头像
@Composable
fun PlatformAccountAvatar(
    account: StoredAccount?,
    size: Dp,
    platform: MusicPlatform? = account?.platform
) {
    Box(modifier = Modifier.size(size)) {
        val model = accountAvatarModel(account)
        if (model == null) {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(MelodiaColors.Overlay.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MelodiaIcons.Person,
                    contentDescription = null,
                    tint = MelodiaColors.TextSecondary,
                    modifier = Modifier.size(size * 0.55f)
                )
            }
        } else {
            AsyncImage(
                model = model,
                contentDescription = null,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(MelodiaColors.Fill),
                contentScale = ContentScale.Crop
            )
        }
        if (platform != null) {
            val badge = (size * 0.32f).coerceAtLeast(10.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(badge)
                    .clip(CircleShape)
                    .background(PlatformBrand.color(platform))
                    .border(1.5.dp, MelodiaColors.CardSurface, CircleShape)
            )
        }
    }
}

// 跨平台统一账号列表：游客项（可选）、全部账号、本地账户（可选）、添加账号
@Composable
fun UnifiedAccountList(
    accounts: List<StoredAccount>,
    currentAccountId: AccountId?,
    showGuestEntry: Boolean,
    onSelectAccount: (StoredAccount) -> Unit,
    onSelectGuest: () -> Unit,
    onAddAccount: () -> Unit,
    modifier: Modifier = Modifier,
    showLocalEntry: Boolean = false,
    isLocalCurrent: Boolean = false,
    onSelectLocal: () -> Unit = {},
    avatarSize: Dp = 32.dp,
    rowPadding: PaddingValues = PaddingValues(horizontal = MelodiaSpacing.md),
    onLogout: ((StoredAccount) -> Unit)? = null
) {
    val common = S.common
    Column(modifier = modifier.fillMaxWidth()) {
        if (showGuestEntry) {
            UnifiedAccountRow(
                avatar = { PlatformAccountAvatar(account = null, size = avatarSize, platform = MusicPlatform.NETEASE) },
                title = common.neteaseGuest,
                subtitle = null,
                // 本地模式下 currentAccountId 同样为 null
                isCurrent = currentAccountId == null && !isLocalCurrent,
                rowPadding = rowPadding,
                onClick = onSelectGuest
            )
        }
        accounts.forEach { account ->
            val isCurrent = !isLocalCurrent && account.accountId == currentAccountId
            UnifiedAccountRow(
                avatar = { PlatformAccountAvatar(account = account, size = avatarSize) },
                title = account.displayName(common),
                subtitle = PlatformBrand.label(account.platform, common),
                isCurrent = isCurrent,
                rowPadding = rowPadding,
                onClick = { if (!isCurrent) onSelectAccount(account) },
                trailing = onLogout?.let { logout ->
                    {
                        MelodiaTextButton(
                            onClick = { logout(account) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(common.logoutShort, fontSize = 12.sp, color = MelodiaColors.AccentText)
                        }
                    }
                }
            )
        }
        if (showLocalEntry) {
            UnifiedAccountRow(
                avatar = { AccountIconAvatar(MelodiaIcons.LocalMusic, avatarSize) },
                title = common.localAccount,
                subtitle = common.localMusicSubtitle,
                isCurrent = isLocalCurrent,
                rowPadding = rowPadding,
                onClick = { if (!isLocalCurrent) onSelectLocal() }
            )
        }
        UnifiedAccountRow(
            avatar = { AccountIconAvatar(MelodiaIcons.Plus, avatarSize) },
            title = common.addAccount,
            subtitle = null,
            isCurrent = false,
            rowPadding = rowPadding,
            onClick = onAddAccount
        )
    }
}

// 非账号项（本地账户、添加账号）的圆形图标头像
@Composable
fun AccountIconAvatar(icon: ImageVector, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MelodiaColors.Fill),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MelodiaColors.TextPrimary,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
private fun UnifiedAccountRow(
    avatar: @Composable () -> Unit,
    title: String,
    subtitle: String?,
    isCurrent: Boolean,
    rowPadding: PaddingValues,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (subtitle != null) 56.dp else 52.dp)
            .pressable(MelodiaPress.Row, onClick = onClick)
            .padding(rowPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        avatar()
        Spacer(modifier = Modifier.width(MelodiaSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                color = MelodiaColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MelodiaColors.TextSecondary,
                    maxLines = 1
                )
            }
        }
        if (isCurrent) {
            Icon(
                imageVector = MelodiaIcons.Check,
                contentDescription = S.common.currentAccountDesc,
                tint = MelodiaColors.AccentText,
                modifier = Modifier.size(20.dp)
            )
        }
        trailing?.invoke()
    }
}
