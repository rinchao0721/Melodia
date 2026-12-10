package com.lin0721.linmusic.feature.home.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.lin0721.linmusic.core.auth.UserProfile
import com.lin0721.linmusic.core.auth.resolveCurrentPlatformAvatarUrl
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.platform.PlatformCapabilities
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.PressStyle
import com.lin0721.linmusic.core.ui.theme.PillRadius
import com.lin0721.linmusic.core.ui.theme.paneBackdrop
import com.lin0721.linmusic.core.ui.theme.uiSpring
import com.lin0721.linmusic.core.ui.theme.uiTween
import java.util.Calendar
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.semantics.Role
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons

// 首页/音乐/播客三个 tab 共用的单排固定吸顶栏（头像、胶囊与右侧搜索按钮同排）
@Composable
fun HomeSharedHeader(
    userProfile: UserProfile?,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    secondarySelected: Boolean,
    onSecondarySelected: () -> Unit,
    onAvatarClick: () -> Unit,
    showSearchButton: Boolean = true,
    onSearchClick: () -> Unit = {},
    browsePlatform: MusicPlatform = MusicPlatform.NETEASE,
    kugouAvatarUrl: String? = null,
    isKugouEnabled: Boolean = true
) {
    val capabilities = PlatformCapabilities.of(browsePlatform)
    val h = S.home
    val avatarModel = resolveCurrentPlatformAvatarUrl(
        currentPlatform = browsePlatform,
        neteaseAvatarUrl = userProfile?.avatarUrl,
        kugouAvatarUrl = kugouAvatarUrl,
        isKugouEnabled = isKugouEnabled,
        neteaseSizeParam = "200y200"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(2f)
            .paneBackdrop(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = MelodiaSpacing.sm, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.padding(start = 20.dp, end = 12.dp)) {
                if (avatarModel != null) {
                    AsyncImage(
                        model = avatarModel,
                        contentDescription = h.userAvatarDesc,
                        modifier = Modifier
                            .size(36.dp)
                            .pressable(MelodiaPress.Icon) { onAvatarClick() }
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MelodiaColors.Overlay.copy(alpha = 0.15f))
                            .clickable { onAvatarClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            MelodiaIcons.Person,
                            contentDescription = h.notLoggedInDesc,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (browsePlatform == MusicPlatform.KUGOU) {
                FilterPills(
                    selectedIndex = selectedTab,
                    onSelected = onTabSelected,
                    secondarySelected = secondarySelected,
                    onSecondarySelected = onSecondarySelected,
                    showPodcastTab = false,
                    discoverLabel = h.discoverTitle,
                    secondaryLabel = h.filterFollowNew,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(end = 8.dp),
                    trailing = null
                )
            } else if (browsePlatform == MusicPlatform.LOCAL) {
                Spacer(modifier = Modifier.weight(1f))
            } else {
                FilterPills(
                    selectedIndex = selectedTab,
                    onSelected = onTabSelected,
                    secondarySelected = secondarySelected,
                    onSecondarySelected = onSecondarySelected,
                    showPodcastTab = capabilities.supportsPodcast,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(end = 20.dp),
                    // 搜索与胶囊同处一行滚动，二级胶囊展开时把它挤出屏幕而不是截断胶囊
                    trailing = if (showSearchButton) {
                        { HomeSearchButton(onSearchClick) }
                    } else {
                        null
                    }
                )
            }

            if (showSearchButton && (browsePlatform == MusicPlatform.KUGOU || browsePlatform == MusicPlatform.LOCAL)) {
                Box(modifier = Modifier.padding(end = 20.dp)) {
                    HomeSearchButton(onSearchClick)
                }
            }
        }
    }
}

@Composable
private fun HomeSearchButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .pressable(MelodiaPress.Icon, shape = CircleShape, role = Role.Button, onClick = onClick)
            .background(MelodiaColors.FilterPillInactive),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = MelodiaIcons.Search,
            contentDescription = S.common.search,
            tint = MelodiaColors.PillContent,
            modifier = Modifier.size(20.dp)
        )
    }
}

// 二级药丸展开/折叠动画时长，需与下方 delay 保持一致
private const val SecondaryPillAnimDurationMs = 280

// 触发「最新」二级药丸展开的主分类下标（音乐 tab）
private const val SecondaryPillTriggerIndex = 1

private val PillShapeFull = RoundedCornerShape(PillRadius)

// 音乐保留完整圆角、压在上层，贴合处天然向内收出弧线；最新贴合边不带圆角、
// 用 overlapStart 往左垫出一个圆角半径，这是真实参与 LazyRow 布局测量的宽度，
// 后面的胶囊每帧跟着这个宽度变化被动重新布局，不需要额外的位移动画。
private val PillShapeJoinEnd = RoundedCornerShape(topEnd = PillRadius, bottomEnd = PillRadius)

// 深色系数，二级药丸激活态用来跟主药丸的强调色区分开
private const val SecondaryActiveDarkenFactor = 0.7f

private fun Color.darken(factor: Float): Color =
    copy(red = red * factor, green = green * factor, blue = blue * factor)

// Modifier.padding 不接受负值，往左伸出用自定义 layout 实现：
// 内容整体左移 amount，同时对外少上报 amount 宽度，父布局据此感知
private fun Modifier.overlapStart(amount: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val overlapPx = amount.roundToPx()
    // 展开动画刚开始的头几帧测量宽度还小于圆角半径，减完会变负数，Compose 不允许负尺寸
    val reportedWidth = (placeable.width - overlapPx).coerceAtLeast(0)
    layout(reportedWidth, placeable.height) {
        placeable.place(-overlapPx, 0)
    }
}

private fun Modifier.clipStart(amount: Dp): Modifier = drawWithContent {
    clipRect(left = amount.toPx()) { this@drawWithContent.drawContent() }
}

// 内容类型筛选胶囊；选中"音乐"时右侧联动展开二级药丸，"最新"的选中态由外部（HomeScreen）持有——
// 它决定音乐 tab 内容区展示曲风浏览还是新作 feed，不是纯粹的本地视觉状态
@Composable
fun FilterPills(
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    secondarySelected: Boolean,
    onSecondarySelected: () -> Unit,
    showPodcastTab: Boolean = true,
    discoverLabel: String = S.home.filterAll,
    secondaryLabel: String = S.home.filterLatest,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
    trailing: (@Composable () -> Unit)? = null
) {
    val h = S.home
    val labels = remember(showPodcastTab, discoverLabel, h) {
        if (showPodcastTab) listOf(discoverLabel, h.filterMusic, h.filterPodcast) else listOf(discoverLabel, h.filterMusic)
    }
    val secondaryTarget = selectedIndex == SecondaryPillTriggerIndex
    var secondaryMounted by remember { mutableStateOf(secondaryTarget) }
    var secondaryVisible by remember { mutableStateOf(secondaryTarget) }

    LaunchedEffect(secondaryTarget) {
        if (secondaryTarget) {
            // 挂载与置可见必须隔一帧：同帧内完成会让 AnimatedVisibility 首次组合时
            // 初始态与目标态都已是 true，跳过展开动画直接以完成态渲染
            secondaryMounted = true
            withFrameNanos {}
            secondaryVisible = true
        } else {
            secondaryVisible = false
            delay(SecondaryPillAnimDurationMs.toLong())
            secondaryMounted = false
        }
    }

    LazyRow(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { index, label ->
            // 二级药丸展开时，触发它的主药丸与二级药丸中间不留间距，拼成一个整体
            val joinsSecondary = index == SecondaryPillTriggerIndex && secondaryMounted
            item(key = label) {
                FilterPillChip(
                    text = label,
                    selected = index == selectedIndex,
                    // 拼接态下缩放会把接缝撑开，这颗不做按压动效；
                    // 选中色的渐变要保留——取消选中是别的药丸点出来的，关掉会变成红到灰的跳变
                    pressStyle = if (joinsSecondary) MelodiaPress.None else MelodiaPress.Pill,
                    onClick = { onSelected(index) },
                    modifier = Modifier
                        .padding(start = if (index == 0) 0.dp else 12.dp)
                        // 压在二级药丸上层，贴合处的圆角弧线才盖在最新的直边前面
                        .then(if (joinsSecondary) Modifier.zIndex(1f) else Modifier)
                )
            }
            if (joinsSecondary) {
                item(key = "secondary_latest_pill") {
                    // 平移与裁剪宽度同步，药丸保持完整尺寸从主药丸背后推出
                    AnimatedVisibility(
                        visible = secondaryVisible,
                        enter = slideInHorizontally(uiTween(SecondaryPillAnimDurationMs)) { -it } +
                            expandHorizontally(uiTween(SecondaryPillAnimDurationMs), expandFrom = Alignment.Start),
                        exit = slideOutHorizontally(uiTween(SecondaryPillAnimDurationMs)) { -it } +
                            shrinkHorizontally(uiTween(SecondaryPillAnimDurationMs), shrinkTowards = Alignment.Start),
                        modifier = Modifier
                            .overlapStart(PillRadius)
                            // 主药丸取消选中后变半透明，收起期间切掉被它压住的一截，否则两层半透明叠加会发亮
                            .then(if (secondaryTarget) Modifier else Modifier.clipStart(PillRadius))
                    ) {
                        // 未点击是标准未激活灰底，点击后颜色比主药丸的强调色更深，两者区分开
                        FilterPillChip(
                            text = secondaryLabel,
                            selected = secondarySelected,
                            shape = PillShapeJoinEnd,
                            pressStyle = MelodiaPress.None,
                            animateColors = false,
                            activeColor = MaterialTheme.colorScheme.primary.darken(SecondaryActiveDarkenFactor),
                            // 左侧被主药丸压住一个圆角半径，补回可见留白
                            labelStartInset = PillRadius,
                            onClick = onSecondarySelected
                        )
                    }
                }
            }
        }
        if (trailing != null) {
            item(key = "trailing") {
                Box(modifier = Modifier.padding(start = 12.dp)) { trailing() }
            }
        }
    }
}

// 单个筛选药丸，选中态背景色/文字色带过渡动画
@Composable
private fun FilterPillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    shape: Shape = PillShapeFull,
    pressStyle: PressStyle = MelodiaPress.Pill,
    animateColors: Boolean = true,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MelodiaColors.FilterPillInactive,
    labelStartInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val targetBackground = if (selected) activeColor else inactiveColor
    val targetContent = if (selected) MaterialTheme.colorScheme.onPrimary else MelodiaColors.PillContent
    // 动画值无条件求值，避免 animateColors 变化时组合槽位对不上
    val animatedBackground by animateColorAsState(targetValue = targetBackground, animationSpec = uiSpring(), label = "pillBackground")
    val animatedContent by animateColorAsState(targetValue = targetContent, animationSpec = uiSpring(), label = "pillContent")
    val backgroundColor = if (animateColors) animatedBackground else targetBackground
    val contentColor = if (animateColors) animatedContent else targetContent
    Box(
        modifier = modifier
            .height(36.dp)
            .pressable(pressStyle, onClick = onClick)
            .clip(shape)
            .background(backgroundColor)
            .padding(start = 18.dp + labelStartInset, end = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = contentColor, fontSize = 14.sp)
    }
}
