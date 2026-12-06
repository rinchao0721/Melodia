package com.lin0721.linmusic.desktop.ui.player

import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.plugin.CONTROL_BUTTONS
import com.lin0721.linmusic.core.plugin.CONTROL_PLAY_MODE
import com.lin0721.linmusic.core.preferences.PlayerActionButtonSetting
import com.lin0721.linmusic.core.preferences.PlayerButton
import com.lin0721.linmusic.core.preferences.PlayerButtonLayout
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Repeat
import com.lin0721.linmusic.core.ui.icons.RepeatOne
import com.lin0721.linmusic.core.ui.icons.Shuffle
import com.lin0721.linmusic.core.ui.icons.Sparkle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class PlayerBarControlButtonsTest {

    @Test
    fun `默认配置返回随机与循环槽位`() {
        val resolved = resolveDesktopControlButtons(
            buttons = CONTROL_BUTTONS,
            config = PlayerButtonLayout.DEFAULT,
            isPersonalFm = false,
            isPodcast = false
        )
        assertEquals(listOf("shuffle", "previous", "playPause", "next", "repeat"), resolved)
    }

    @Test
    fun `自定义配置替换左右槽位并兼容播放模式三态`() {
        val config = PlayerButtonLayout.DEFAULT.copy(
            leftSlot = PlayerButton.HEART_MODE,
            rightSlot = PlayerButton.SLEEP_TIMER
        )
        val resolved = resolveDesktopControlButtons(
            buttons = CONTROL_BUTTONS,
            config = config,
            isPersonalFm = false,
            isPodcast = false
        )
        assertEquals(listOf("heartMode", "previous", "playPause", "next", "sleepTimer"), resolved)

        val playModeConfig = PlayerButtonLayout.DEFAULT.copy(
            leftSlot = PlayerButton.LIKE,
            rightSlot = PlayerButton.PLAY_MODE
        )
        val resolvedPlayMode = resolveDesktopControlButtons(
            buttons = CONTROL_BUTTONS,
            config = playModeConfig,
            isPersonalFm = false,
            isPodcast = false
        )
        assertEquals(listOf("like", "previous", "playPause", "next", CONTROL_PLAY_MODE), resolvedPlayMode)
    }

    @Test
    fun `私人FM保持左FM模式右不喜欢不受自定义槽位影响`() {
        val custom = PlayerButtonLayout.DEFAULT.copy(
            leftSlot = PlayerButton.HEART_MODE,
            rightSlot = PlayerButton.SEEK_FORWARD
        )
        val fromDefault = resolveDesktopControlButtons(
            buttons = CONTROL_BUTTONS,
            config = custom,
            isPersonalFm = true,
            isPodcast = false
        )
        assertEquals(
            listOf(DESKTOP_CONTROL_FM_MODE, "previous", "playPause", "next", DESKTOP_CONTROL_FM_DISLIKE),
            fromDefault
        )

        val pluginButtons = listOf("shuffle", "previous", "playPause", "next", CONTROL_PLAY_MODE)
        val fromPlugin = resolveDesktopControlButtons(
            buttons = pluginButtons,
            config = custom,
            isPersonalFm = true,
            isPodcast = false
        )
        assertEquals(
            listOf(DESKTOP_CONTROL_FM_MODE, "previous", "playPause", "next", DESKTOP_CONTROL_FM_DISLIKE),
            fromPlugin
        )

        val kugouFm = resolveDesktopControlButtons(
            buttons = CONTROL_BUTTONS,
            config = custom,
            isPersonalFm = true,
            isPodcast = false,
            isKugouPersonalFm = true
        )
        assertEquals(
            listOf("previous", "playPause", "next", DESKTOP_CONTROL_FM_DISLIKE),
            kugouFm
        )
    }

    @Test
    fun `播客控制行固定为对称快退快进 15 秒`() {
        val defaultPodcast = resolveDesktopControlButtons(
            buttons = CONTROL_BUTTONS,
            config = PlayerButtonLayout.DEFAULT,
            isPersonalFm = false,
            isPodcast = true
        )
        assertEquals(listOf("seekBack", "previous", "playPause", "next", "seekForward"), defaultPodcast)

        val mixedPodcast = resolveDesktopControlButtons(
            buttons = CONTROL_BUTTONS,
            config = PlayerButtonLayout.DEFAULT.copy(
                leftSlot = PlayerButton.HEART_MODE,
                rightSlot = PlayerButton.SLEEP_TIMER
            ),
            isPersonalFm = false,
            isPodcast = true
        )
        assertEquals(listOf("seekBack", "previous", "playPause", "next", "seekForward"), mixedPodcast)
    }

    @Test
    fun `槽位替换逻辑更新指定侧并保留另一侧与工具行配置`() {
        val customActions = listOf(PlayerActionButtonSetting(PlayerButton.MORE, true))
        val base = PlayerButtonLayout.normalize(
            PlayerButtonLayout.DEFAULT.copy(
                leftSlot = PlayerButton.SHUFFLE,
                rightSlot = PlayerButton.REPEAT,
                actionButtons = customActions
            )
        )

        val leftUpdated = replacePlayerButtonSlot(base, PlayerButtonSlotTarget.LEFT, PlayerButton.HEART_MODE)
        assertEquals(PlayerButton.HEART_MODE, leftUpdated.leftSlot)
        assertEquals(PlayerButton.REPEAT, leftUpdated.rightSlot)
        assertEquals(base.actionButtons, leftUpdated.actionButtons)

        val rightUpdated = replacePlayerButtonSlot(leftUpdated, PlayerButtonSlotTarget.RIGHT, PlayerButton.SLEEP_TIMER)
        assertEquals(PlayerButton.HEART_MODE, rightUpdated.leftSlot)
        assertEquals(PlayerButton.SLEEP_TIMER, rightUpdated.rightSlot)
        assertEquals(base.actionButtons, rightUpdated.actionButtons)

        val invalidIgnored = replacePlayerButtonSlot(rightUpdated, PlayerButtonSlotTarget.LEFT, PlayerButton.DEVICE)
        assertEquals(rightUpdated, invalidIgnored)
    }

    @Test
    fun `所有槽位候选按钮均有对应桌面预览图标`() {
        PlayerButton.SLOT_CANDIDATES.forEach { candidate ->
            assertNotNull(playerSlotIcon(candidate))
        }
        assertEquals(MelodiaIcons.Sparkle, playerSlotIcon(PlayerButton.HEART_MODE))
        assertEquals(MelodiaIcons.Repeat, playerSlotIcon(PlayerButton.PLAY_MODE, PlayMode.LIST_LOOP))
        assertEquals(MelodiaIcons.RepeatOne, playerSlotIcon(PlayerButton.PLAY_MODE, PlayMode.SINGLE_LOOP))
        assertEquals(MelodiaIcons.Shuffle, playerSlotIcon(PlayerButton.PLAY_MODE, PlayMode.SHUFFLE))
    }
}
