package com.lin0721.linmusic.feature.profile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.PillRadius
import com.lin0721.linmusic.core.ui.theme.paneBackdrop
import com.lin0721.linmusic.feature.profile.domain.ProfileUserInfo

// 头部资料区（头像/昵称/等级/签名/统计/关注按钮），不含 Tab 栏——
@Composable
fun ProfileHeaderInfo(
    userInfo: ProfileUserInfo,
    isSelf: Boolean,
    onFollowClick: () -> Unit,
    onMessageClick: () -> Unit = {},
    onFollowsClick: () -> Unit,
    onFollowedsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = S.social.profile
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MelodiaColors.PageFill)
            .padding(horizontal = 20.dp, vertical = MelodiaSpacing.md)
    ) {
        // 用户资料行
        ProfileUserIdentityRow(
            avatarUrl = if (userInfo.avatarUrl.isBlank()) "" else "${userInfo.avatarUrl}?param=200y200",
            nickname = userInfo.nickname,
            signature = userInfo.signature,
            badgeText = p.levelBadge(userInfo.level)
        )

        // 统计行
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = MelodiaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.clickable(onClick = onFollowsClick),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "${userInfo.followsCount}",
                    color = MelodiaColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = p.followsLabel,
                    color = MelodiaColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Column(
                modifier = Modifier.clickable(onClick = onFollowedsClick),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "${userInfo.followedsCount}",
                    color = MelodiaColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = p.followersLabel,
                    color = MelodiaColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = "${userInfo.playlistCount}",
                    color = MelodiaColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = p.playlistsLabel,
                    color = MelodiaColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // 关注与发私信按钮（非本人时展示）
        if (!isSelf) {
            Spacer(modifier = Modifier.height(MelodiaSpacing.md))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .pressable(
                            style = MelodiaPress.Action,
                            shape = RoundedCornerShape(PillRadius),
                            onClick = onFollowClick
                        )
                        .border(
                            border = if (userInfo.isFollowedByMe) BorderStroke(1.dp, MelodiaColors.Overlay.copy(alpha = 0.4f))
                            else BorderStroke(0.dp, Color.Transparent),
                            shape = RoundedCornerShape(PillRadius)
                        )
                        .background(if (userInfo.isFollowedByMe) Color.Transparent else MaterialTheme.colorScheme.primary)
                        .padding(horizontal = MelodiaSpacing.md, vertical = 6.dp)
                ) {
                    Text(
                        text = if (userInfo.isFollowedByMe) p.followedAction else p.followAction,
                        color = if (userInfo.isFollowedByMe) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .pressable(
                            style = MelodiaPress.Action,
                            shape = RoundedCornerShape(PillRadius),
                            onClick = onMessageClick
                        )
                        .border(
                            border = BorderStroke(1.dp, MelodiaColors.Outline),
                            shape = RoundedCornerShape(PillRadius)
                        )
                        .background(MelodiaColors.CardSurface)
                        .padding(horizontal = MelodiaSpacing.md, vertical = 6.dp)
                ) {
                    Text(
                        text = p.sendMessageAction,
                        color = MelodiaColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(MelodiaSpacing.md))

        // 分割线
        HorizontalDivider(
            color = MelodiaColors.Divider,
            thickness = 1.dp
        )
    }
}

// 分页 Tab 栏
// 两者都作为外层 LazyColumn 的普通 item，一起随内容滚动
@Composable
fun ProfileTabBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val p = S.social.profile
    val tabs = remember(p) { listOf(p.tabPlaylists, p.tabListenRank) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .paneBackdrop(MelodiaColors.Background)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        tabs.forEachIndexed { index, title ->
            val isSelected = selectedTab == index
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .pressable(MelodiaPress.Tab) { onTabSelected(index) }
                    .padding(vertical = MelodiaSpacing.xs)
            ) {
                Text(
                    text = title,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .height(2.dp)
                        .width(28.dp)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = RoundedCornerShape(1.dp)
                        )
                )
            }
        }
    }
}

@Composable
internal fun ProfileUserIdentityRow(
    avatarUrl: String,
    nickname: String,
    signature: String = "",
    badgeText: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (avatarUrl.isNotBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = nickname,
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(MelodiaColors.Overlay.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MelodiaIcons.Person,
                    contentDescription = nickname,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = nickname,
                    color = MelodiaColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (!badgeText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(PillRadius))
                            .background(MelodiaColors.Vip.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badgeText,
                            color = MelodiaColors.Vip,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (signature.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = signature,
                    color = MelodiaColors.TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
