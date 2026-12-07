package com.lin0721.linmusic.desktop.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Download
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.desktop.data.TitleBarButton
import com.lin0721.linmusic.desktop.data.TitleBarLayout
import com.lin0721.linmusic.desktop.data.TitleBarLayoutCodec
import com.lin0721.linmusic.desktop.data.TitleBarSlot
import com.lin0721.linmusic.desktop.ui.player.rememberQueueReorderState
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors

internal fun TitleBarButton.icon(): ImageVector = when (this) {
    TitleBarButton.HOME -> MelodiaIcons.Home
    TitleBarButton.RECOGNITION -> MelodiaIcons.Recognition
    TitleBarButton.MESSAGES -> MelodiaIcons.Messages
    TitleBarButton.DOWNLOADS -> MelodiaIcons.Download
    TitleBarButton.PERSONAL_FM -> MelodiaIcons.Radio
    TitleBarButton.DAILY_RECOMMEND -> MelodiaIcons.Calendar
    TitleBarButton.SETTINGS -> MelodiaIcons.Settings
    TitleBarButton.LOCAL_MUSIC -> MelodiaIcons.LocalMusic
    TitleBarButton.RECENT_PLAY -> MelodiaIcons.History
}

// 激活态图标：主页与听歌识曲切实心，其余沿用线性
internal fun TitleBarButton.icon(active: Boolean): ImageVector = when {
    !active -> icon()
    this == TitleBarButton.HOME -> MelodiaIcons.HomeFilled
    this == TitleBarButton.RECOGNITION -> MelodiaIcons.RecognitionFilled
    else -> icon()
}

// 标题栏按钮编辑器：按中左/中右/右侧分组拖动排序，用下拉切换所在槽，开关控制显隐
@Composable
internal fun TitleBarButtonEditor(
    layout: TitleBarLayout,
    onChange: (TitleBarLayout) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        TitleBarSlot.entries.forEach { slot ->
            TitleBarSlotSection(
                slot = slot,
                buttons = layout.buttonsIn(slot),
                layout = layout,
                onChange = onChange
            )
        }
        val d = S.desktop
        val hidden = layout.hiddenButtons
        Text(
            d.hiddenSectionLabel,
            color = DesktopColors.TextGray,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
        )
        if (hidden.isEmpty()) {
            Text(
                d.allButtonsShown,
                color = DesktopColors.TextGray.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
            )
        } else {
            hidden.forEach { button ->
                Row(
                    Modifier.fillMaxWidth().height(ReorderableSettingRowHeight).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.size(24.dp))
                    Icon(
                        button.icon(),
                        null,
                        tint = DesktopColors.TextGray,
                        modifier = Modifier.padding(start = 10.dp).size(18.dp)
                    )
                    Text(
                        button.localizedTitle(d),
                        color = DesktopColors.TextPrimary,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f).padding(start = 10.dp)
                    )
                    SettingSwitch(false) { visible ->
                        onChange(TitleBarLayoutCodec.setVisible(layout, button, visible))
                    }
                }
            }
        }
    }
}

@Composable
private fun TitleBarSlotSection(
    slot: TitleBarSlot,
    buttons: List<TitleBarButton>,
    layout: TitleBarLayout,
    onChange: (TitleBarLayout) -> Unit
) {
    val d = S.desktop
    Text(
        slot.localizedLabel(d),
        color = DesktopColors.TextGray,
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
    )
    if (buttons.isEmpty()) {
        Text(
            d.noButtonsInSlot,
            color = DesktopColors.TextGray.copy(alpha = 0.7f),
            fontSize = 12.sp,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        )
        return
    }
    var working by remember(buttons) { mutableStateOf(buttons) }
    val listState = rememberLazyListState()
    val currentLayout by rememberUpdatedState(layout)
    val currentOnChange by rememberUpdatedState(onChange)
    val reorder = rememberQueueReorderState(
        listState = listState,
        upcomingStart = 0,
        queueSize = working.size,
        upcomingFirstLazyIndex = 0,
        onMove = { from, to -> working = working.toMutableList().apply { add(to, removeAt(from)) } }
    )

    LazyColumn(
        state = listState,
        userScrollEnabled = false,
        modifier = Modifier.fillMaxWidth().height(ReorderableSettingRowHeight * working.size)
    ) {
        itemsIndexed(working, key = { _, button -> button.key }) { index, button ->
            ReorderableSettingRow(
                reorder = reorder,
                index = index,
                title = button.localizedTitle(d),
                leadingIcon = button.icon(),
                onDragEnd = {
                    val updated = replaceSlot(currentLayout, slot, working)
                    if (updated != currentLayout) currentOnChange(updated)
                }
            ) {
                SettingsDropdown(
                    options = TitleBarSlot.entries,
                    current = slot,
                    label = { it.localizedLabel(d) },
                    menuWidth = 132.dp,
                    onSelect = { target ->
                        if (target != slot) {
                            reorder.cancel()
                            currentOnChange(TitleBarLayoutCodec.move(currentLayout, button, target))
                        }
                    }
                )
                Spacer(Modifier.width(8.dp))
                SettingSwitch(true) { visible ->
                    reorder.cancel()
                    currentOnChange(TitleBarLayoutCodec.setVisible(currentLayout, button, visible))
                }
            }
        }
    }
}

private fun replaceSlot(
    layout: TitleBarLayout,
    slot: TitleBarSlot,
    buttons: List<TitleBarButton>
): TitleBarLayout = TitleBarLayoutCodec.normalize(
    when (slot) {
        TitleBarSlot.CENTER_START -> layout.copy(centerStart = buttons)
        TitleBarSlot.CENTER_END -> layout.copy(centerEnd = buttons)
        TitleBarSlot.TRAILING -> layout.copy(trailing = buttons)
    }
)
