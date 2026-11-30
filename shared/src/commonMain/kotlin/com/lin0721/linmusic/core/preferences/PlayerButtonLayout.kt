package com.lin0721.linmusic.core.preferences

import com.lin0721.linmusic.core.plugin.CONTROL_PLAY_MODE
import com.lin0721.linmusic.core.plugin.LYRICS_SETTINGS

// 播放页可自定义按钮项
enum class PlayerButton(
    val key: String,
    val title: String,
    val allowInSlot: Boolean,
    val allowInActionRow: Boolean,
    val defaultActionVisible: Boolean = false
) {
    SHUFFLE("shuffle", "随机开关", allowInSlot = true, allowInActionRow = false),
    REPEAT("repeat", "循环模式", allowInSlot = true, allowInActionRow = false),
    PLAY_MODE("playMode", "播放模式（三态）", allowInSlot = true, allowInActionRow = false),
    HEART_MODE("heartMode", "心动模式", allowInSlot = true, allowInActionRow = false),
    LIKE("like", "喜欢", allowInSlot = true, allowInActionRow = false),
    DISLIKE("dislike", "不喜欢", allowInSlot = true, allowInActionRow = false),
    SEEK_BACK("seekBack", "快退 15 秒", allowInSlot = true, allowInActionRow = false),
    SEEK_FORWARD("seekForward", "快进 15 秒", allowInSlot = true, allowInActionRow = false),
    SLEEP_TIMER("sleepTimer", "定时关闭", allowInSlot = true, allowInActionRow = true, defaultActionVisible = false),
    DEVICE("device", "连接设备", allowInSlot = false, allowInActionRow = true, defaultActionVisible = true),
    QUALITY("quality", "音质", allowInSlot = false, allowInActionRow = true, defaultActionVisible = true),
    SHARE("share", "分享", allowInSlot = false, allowInActionRow = true, defaultActionVisible = true),
    QUEUE("queue", "播放队列", allowInSlot = false, allowInActionRow = true, defaultActionVisible = true),
    MORE("more", "更多", allowInSlot = false, allowInActionRow = true, defaultActionVisible = false),
    COMMENTS("comments", "评论", allowInSlot = false, allowInActionRow = true, defaultActionVisible = false),
    LYRICS("lyrics", "全屏歌词", allowInSlot = false, allowInActionRow = true, defaultActionVisible = false);

    companion object {
        val SLOT_CANDIDATES: List<PlayerButton> = entries.filter { it.allowInSlot }
        val ACTION_CANDIDATES: List<PlayerButton> = entries.filter { it.allowInActionRow }

        fun fromKey(key: String): PlayerButton? = entries.firstOrNull { it.key == key }
    }
}

data class PlayerActionButtonSetting(
    val item: PlayerButton,
    val visible: Boolean
)

data class PlayerButtonLayoutConfig(
    val leftSlot: PlayerButton = PlayerButton.SHUFFLE,
    val rightSlot: PlayerButton = PlayerButton.REPEAT,
    val actionButtons: List<PlayerActionButtonSetting> = PlayerButtonLayout.DEFAULT_ACTIONS
)

// 播放页按钮可视化编辑当前选中的区域
enum class PlayerLayoutEditTarget {
    LEFT_SLOT,
    RIGHT_SLOT,
    ACTION_ROW
}

// 播放页按钮布局持久化、归一化与按键名层替换逻辑：`left=shuffle;right=repeat;actions=device:1,quality:1,...`
object PlayerButtonLayout {
    private val MODE_ONLY_SLOT_KEYS = setOf(
        PlayerButton.SHUFFLE.key,
        PlayerButton.REPEAT.key,
        CONTROL_PLAY_MODE,
        PlayerButton.HEART_MODE.key
    )

    val DEFAULT_ACTIONS: List<PlayerActionButtonSetting> = PlayerButton.ACTION_CANDIDATES.map {
        PlayerActionButtonSetting(it, visible = it.defaultActionVisible)
    }

    val DEFAULT: PlayerButtonLayoutConfig = PlayerButtonLayoutConfig(
        leftSlot = PlayerButton.SHUFFLE,
        rightSlot = PlayerButton.REPEAT,
        actionButtons = DEFAULT_ACTIONS
    )

    fun encode(config: PlayerButtonLayoutConfig): String {
        val normalized = normalize(config)
        val actions = normalized.actionButtons.joinToString(",") {
            "${it.item.key}:${if (it.visible) 1 else 0}"
        }
        return "left=${normalized.leftSlot.key};right=${normalized.rightSlot.key};actions=$actions"
    }

    fun decode(raw: String?): PlayerButtonLayoutConfig {
        if (raw.isNullOrBlank()) return DEFAULT
        var left = PlayerButton.SHUFFLE
        var right = PlayerButton.REPEAT
        var actions: List<PlayerActionButtonSetting> = emptyList()

        raw.split(";").forEach { segment ->
            val parts = segment.trim().split("=", limit = 2)
            if (parts.size != 2) return@forEach
            val name = parts[0].trim()
            val value = parts[1].trim()
            when (name) {
                "left" -> {
                    PlayerButton.fromKey(value)?.takeIf { it.allowInSlot }?.let { left = it }
                }
                "right" -> {
                    PlayerButton.fromKey(value)?.takeIf { it.allowInSlot }?.let { right = it }
                }
                "actions" -> {
                    actions = value.split(",").mapNotNull { token ->
                        val itemParts = token.trim().split(":", limit = 2)
                        val item = PlayerButton.fromKey(itemParts[0].trim())
                            ?.takeIf { it.allowInActionRow }
                            ?: return@mapNotNull null
                        PlayerActionButtonSetting(item, visible = itemParts.getOrNull(1)?.trim() == "1")
                    }
                }
            }
        }
        return normalize(PlayerButtonLayoutConfig(left, right, actions))
    }

    // 校验槽位合法性，并对工具行去重与补齐缺失项
    fun normalize(config: PlayerButtonLayoutConfig): PlayerButtonLayoutConfig {
        val left = config.leftSlot.takeIf { it.allowInSlot } ?: PlayerButton.SHUFFLE
        val right = config.rightSlot.takeIf { it.allowInSlot } ?: PlayerButton.REPEAT
        val distinct = config.actionButtons
            .filter { it.item.allowInActionRow }
            .distinctBy { it.item }
        val missing = PlayerButton.ACTION_CANDIDATES
            .filter { candidate -> distinct.none { it.item == candidate } }
            .map { PlayerActionButtonSetting(it, visible = it.defaultActionVisible) }
        return PlayerButtonLayoutConfig(
            leftSlot = left,
            rightSlot = right,
            actionButtons = distinct + missing
        )
    }

    // 按键名层替换播控行：shuffle 槽→左槽位，repeat 槽→右槽位；私人 FM 与播客沿用特殊规则
    fun resolveControlButtons(
        buttons: List<String>,
        config: PlayerButtonLayoutConfig,
        isPersonalFm: Boolean,
        isPodcast: Boolean
    ): List<String> {
        val normalized = normalize(config)
        return buttons.mapNotNull { key ->
            when (key) {
                PlayerButton.SHUFFLE.key -> when {
                    isPersonalFm -> PlayerButton.DISLIKE.key
                    isPodcast && normalized.leftSlot.key in MODE_ONLY_SLOT_KEYS -> null
                    else -> normalized.leftSlot.key
                }
                PlayerButton.REPEAT.key -> when {
                    isPersonalFm -> null
                    isPodcast && normalized.rightSlot.key in MODE_ONLY_SLOT_KEYS -> null
                    else -> normalized.rightSlot.key
                }
                CONTROL_PLAY_MODE -> when {
                    isPersonalFm -> PlayerButton.DISLIKE.key
                    isPodcast -> null
                    else -> key
                }
                else -> key
            }
        }
    }

    // 按键名层替换工具行：以用户勾选顺序为准，保留原有的歌词页专属按钮
    fun resolveActionButtons(
        baseButtons: List<String>,
        config: PlayerButtonLayoutConfig
    ): List<String> {
        val normalized = normalize(config)
        // 未自定义时保留插件自带的工具行，避免改变已发布插件的样子
        if (baseButtons.isNotEmpty() && normalized.actionButtons == DEFAULT_ACTIONS) return baseButtons
        val userButtons = normalized.actionButtons
            .filter { it.visible && it.item.allowInActionRow }
            .map { it.item.key }
        return if (LYRICS_SETTINGS in baseButtons && LYRICS_SETTINGS !in userButtons) {
            userButtons + LYRICS_SETTINGS
        } else {
            userButtons
        }
    }

    // 替换左/右槽位按钮
    fun replaceSlot(
        config: PlayerButtonLayoutConfig,
        target: PlayerLayoutEditTarget,
        button: PlayerButton
    ): PlayerButtonLayoutConfig {
        if (!button.allowInSlot) return normalize(config)
        val normalized = normalize(config)
        return when (target) {
            PlayerLayoutEditTarget.LEFT_SLOT -> normalized.copy(leftSlot = button)
            PlayerLayoutEditTarget.RIGHT_SLOT -> normalized.copy(rightSlot = button)
            PlayerLayoutEditTarget.ACTION_ROW -> normalized
        }
    }

    // 切换工具行候选按钮的显示状态
    fun toggleActionButton(
        config: PlayerButtonLayoutConfig,
        button: PlayerButton
    ): PlayerButtonLayoutConfig {
        if (!button.allowInActionRow) return normalize(config)
        val normalized = normalize(config)
        val updated = normalized.actionButtons.map { setting ->
            if (setting.item == button) setting.copy(visible = !setting.visible) else setting
        }
        return normalized.copy(actionButtons = updated)
    }

    // 调整工具行按钮顺序
    fun moveActionButton(
        config: PlayerButtonLayoutConfig,
        fromIndex: Int,
        toIndex: Int
    ): PlayerButtonLayoutConfig {
        val normalized = normalize(config)
        val list = normalized.actionButtons.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
            return normalized
        }
        list.add(toIndex, list.removeAt(fromIndex))
        return normalized.copy(actionButtons = list)
    }
}
