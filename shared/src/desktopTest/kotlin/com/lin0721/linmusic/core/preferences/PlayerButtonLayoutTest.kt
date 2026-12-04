package com.lin0721.linmusic.core.preferences

import com.lin0721.linmusic.core.plugin.CONTROL_BUTTONS
import com.lin0721.linmusic.core.plugin.CONTROL_PLAY_MODE
import com.lin0721.linmusic.core.plugin.LYRICS_SETTINGS
import com.lin0721.linmusic.feature.podcast.ui.InMemoryPreferencesStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerButtonLayoutTest {

    @Test
    fun `空值解码返回默认配置且左右槽位与工具行与现状一致`() {
        assertEquals(PlayerButtonLayout.DEFAULT, PlayerButtonLayout.decode(null))
        assertEquals(PlayerButtonLayout.DEFAULT, PlayerButtonLayout.decode("   "))
        assertEquals(PlayerButton.SHUFFLE, PlayerButtonLayout.DEFAULT.leftSlot)
        assertEquals(PlayerButton.REPEAT, PlayerButtonLayout.DEFAULT.rightSlot)

        val visibleActions = PlayerButtonLayout.DEFAULT.actionButtons
            .filter { it.visible }
            .map { it.item.key }
        assertEquals(listOf("device", "quality", "share", "queue"), visibleActions)
    }

    @Test
    fun `编解码往返保留槽位与工具行顺序及开关`() {
        val customActions = PlayerButton.ACTION_CANDIDATES.reversed().map { item ->
            PlayerActionButtonSetting(item, visible = item == PlayerButton.MORE || item == PlayerButton.SLEEP_TIMER)
        }
        val config = PlayerButtonLayoutConfig(
            leftSlot = PlayerButton.HEART_MODE,
            rightSlot = PlayerButton.LIKE,
            actionButtons = customActions
        )

        val encoded = PlayerButtonLayout.encode(config)
        val decoded = PlayerButtonLayout.decode(encoded)

        assertEquals(config, decoded)
    }

    @Test
    fun `解码与归一化处理非法槽位与重复缺失工具项`() {
        val raw = "left=device;right=unknown;actions=more:1,invalid:1,more:0,share:0"
        val decoded = PlayerButtonLayout.decode(raw)

        assertEquals(PlayerButton.SHUFFLE, decoded.leftSlot)
        assertEquals(PlayerButton.REPEAT, decoded.rightSlot)
        assertEquals(PlayerButton.ACTION_CANDIDATES.size, decoded.actionButtons.size)
        assertEquals(PlayerButton.MORE, decoded.actionButtons[0].item)
        assertTrue(decoded.actionButtons[0].visible)
        assertEquals(PlayerButton.SHARE, decoded.actionButtons[1].item)
        assertFalse(decoded.actionButtons[1].visible)
        assertEquals(1, decoded.actionButtons.count { it.item == PlayerButton.MORE })
    }

    @Test
    fun `按键替换覆盖内置与插件控制行并兼容私人FM和播客`() {
        val config = PlayerButtonLayout.DEFAULT.copy(
            leftSlot = PlayerButton.HEART_MODE,
            rightSlot = PlayerButton.SEEK_FORWARD
        )

        val normal = PlayerButtonLayout.resolveControlButtons(
            buttons = CONTROL_BUTTONS,
            config = config,
            isPersonalFm = false,
            isPodcast = false
        )
        assertEquals(listOf("heartMode", "previous", "playPause", "next", "seekForward"), normal)

        val fm = PlayerButtonLayout.resolveControlButtons(
            buttons = CONTROL_BUTTONS,
            config = config,
            isPersonalFm = true,
            isPodcast = false
        )
        assertEquals(listOf("dislike", "previous", "playPause", "next"), fm)

        // 播客固定为对称的快退 15 秒 / 快进 15 秒，不受歌曲模式自定义槽位影响
        val podcast = PlayerButtonLayout.resolveControlButtons(
            buttons = CONTROL_BUTTONS,
            config = config,
            isPersonalFm = false,
            isPodcast = true
        )
        assertEquals(listOf("seekBack", "previous", "playPause", "next", "seekForward"), podcast)

        // 插件自定义包含 playMode 的布局
        val pluginButtons = listOf("shuffle", "previous", "playPause", "next", CONTROL_PLAY_MODE)
        val pluginResolved = PlayerButtonLayout.resolveControlButtons(
            buttons = pluginButtons,
            config = config,
            isPersonalFm = false,
            isPodcast = false
        )
        assertEquals(listOf("heartMode", "previous", "playPause", "next", CONTROL_PLAY_MODE), pluginResolved)

        val pluginPodcastResolved = PlayerButtonLayout.resolveControlButtons(
            buttons = pluginButtons,
            config = config,
            isPersonalFm = false,
            isPodcast = true
        )
        assertEquals(listOf("seekBack", "previous", "playPause", "next", "seekForward"), pluginPodcastResolved)
    }

    @Test
    fun `工具行替换按用户配置输出并保留歌词页设置入口`() {
        val config = PlayerButtonLayout.DEFAULT.copy(
            actionButtons = listOf(
                PlayerActionButtonSetting(PlayerButton.COMMENTS, true),
                PlayerActionButtonSetting(PlayerButton.QUEUE, true),
                PlayerActionButtonSetting(PlayerButton.DEVICE, false),
                PlayerActionButtonSetting(PlayerButton.QUALITY, false),
                PlayerActionButtonSetting(PlayerButton.SHARE, false)
            )
        )

        val normal = PlayerButtonLayout.resolveActionButtons(listOf("device", "queue", "share"), config)
        assertEquals(listOf("comments", "queue"), normal)

        val lyricsPage = PlayerButtonLayout.resolveActionButtons(
            listOf("device", "queue", LYRICS_SETTINGS),
            config
        )
        assertEquals(listOf("comments", "queue", LYRICS_SETTINGS), lyricsPage)
    }

    @Test
    fun `未自定义时插件工具行保持原样内置布局走默认列表`() {
        val pluginButtons = listOf("device", "queue", "share", "quality", "more")
        assertEquals(pluginButtons, PlayerButtonLayout.resolveActionButtons(pluginButtons, PlayerButtonLayout.DEFAULT))
        assertEquals(
            listOf("device", "quality", "share", "queue"),
            PlayerButtonLayout.resolveActionButtons(emptyList(), PlayerButtonLayout.DEFAULT)
        )
    }

    @Test
    fun `SettingsPreferences 持久化读写播放页按钮配置`() = runTest {
        val prefs = SettingsPreferences(InMemoryPreferencesStore())
        assertEquals(PlayerButtonLayout.DEFAULT, prefs.playerButtonLayout.first())

        val updated = PlayerButtonLayout.normalize(
            PlayerButtonLayoutConfig(
                leftSlot = PlayerButton.HEART_MODE,
                rightSlot = PlayerButton.SLEEP_TIMER,
                actionButtons = listOf(PlayerActionButtonSetting(PlayerButton.MORE, true))
            )
        )
        prefs.savePlayerButtonLayout(updated)

        assertEquals(updated, prefs.playerButtonLayout.first())
    }

    @Test
    fun `可视化编辑纯逻辑支持槽位替换工具行显隐切换与排序`() {
        val base = PlayerButtonLayout.DEFAULT

        val leftReplaced = PlayerButtonLayout.replaceSlot(base, PlayerLayoutEditTarget.LEFT_SLOT, PlayerButton.HEART_MODE)
        assertEquals(PlayerButton.HEART_MODE, leftReplaced.leftSlot)
        assertEquals(PlayerButton.REPEAT, leftReplaced.rightSlot)

        // 工具行专用按钮不能放进槽位
        val invalidSlot = PlayerButtonLayout.replaceSlot(leftReplaced, PlayerLayoutEditTarget.RIGHT_SLOT, PlayerButton.QUEUE)
        assertEquals(PlayerButton.REPEAT, invalidSlot.rightSlot)

        // 切换工具行显隐
        val toggledMore = PlayerButtonLayout.toggleActionButton(invalidSlot, PlayerButton.MORE)
        assertTrue(toggledMore.actionButtons.first { it.item == PlayerButton.MORE }.visible)
        val toggledMoreOff = PlayerButtonLayout.toggleActionButton(toggledMore, PlayerButton.MORE)
        assertFalse(toggledMoreOff.actionButtons.first { it.item == PlayerButton.MORE }.visible)

        // 工具行排序（ACTION_CANDIDATES 前三项默认为 SLEEP_TIMER, DEVICE, QUALITY）
        val moved = PlayerButtonLayout.moveActionButton(toggledMoreOff, 0, 2)
        assertEquals(PlayerButton.DEVICE, moved.actionButtons[0].item)
        assertEquals(PlayerButton.QUALITY, moved.actionButtons[1].item)
        assertEquals(PlayerButton.SLEEP_TIMER, moved.actionButtons[2].item)
    }
}
