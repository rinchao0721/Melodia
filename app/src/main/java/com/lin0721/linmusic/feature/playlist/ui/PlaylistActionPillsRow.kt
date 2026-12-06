package com.lin0721.linmusic.feature.playlist.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.uiSpring
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Edit
import com.lin0721.linmusic.core.ui.icons.Filter
import com.lin0721.linmusic.core.ui.icons.Sort

// 歌单详情页自建歌单快捷操作小胶囊行
@Composable
fun PlaylistActionPillsRow(
    isOwnedPlaylist: Boolean,
    isTracksEmpty: Boolean,
    currentSortOption: PlaylistSortOption,
    onAddMusicClick: () -> Unit,
    onEditOrderClick: () -> Unit,
    onSortClick: () -> Unit,
    onEditInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isOwnedPlaylist) return

    val p = S.playlist
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = MelodiaSpacing.md)
            .padding(bottom = MelodiaSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. 添加音乐
        ActionPill(
            icon = MelodiaIcons.Plus,
            label = p.addAction,
            enabled = true,
            onClick = onAddMusicClick
        )

        // 2. 调整顺序
        ActionPill(
            icon = MelodiaIcons.Sort,
            label = p.editAction,
            enabled = !isTracksEmpty,
            onClick = onEditOrderClick
        )

        // 3. 切换排序
        ActionPill(
            icon = MelodiaIcons.Filter,
            label = currentSortOption.label(p),
            enabled = !isTracksEmpty,
            onClick = onSortClick
        )

        // 4. 编辑信息
        ActionPill(
            icon = MelodiaIcons.Edit,
            label = p.playlistInfoAction,
            enabled = true,
            onClick = onEditInfoClick
        )
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        // pressable 必须排在 clip/background 之前，靠它内部的 graphicsLayer 做缩放；
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.4f)
            .pressable(MelodiaPress.Pill, enabled = enabled) { onClick() }
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            // 排序胶囊的 label 会随选中项切换（"排序"/"歌曲名"/"歌手名"…），宽度跟着变；
            .animateContentSize(uiSpring(stiffness = Spring.StiffnessMedium))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
