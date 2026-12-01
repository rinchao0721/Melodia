package com.lin0721.linmusic.core.dlna

import com.lin0721.linmusic.core.platform.UnifiedAudioQuality

// 设备拒收格式时的降级阶梯与提示文案
object DlnaQualityLadder {

    const val SKIP_TOAST_MESSAGE = "设备不支持该格式，已跳过"

    fun nextQuality(current: UnifiedAudioQuality?, mimeType: String?): UnifiedAudioQuality? = when {
        current != null -> when {
            current.rank >= UnifiedAudioQuality.LOSSLESS.rank -> UnifiedAudioQuality.EXHIGH
            current == UnifiedAudioQuality.EXHIGH -> UnifiedAudioQuality.HIGHER
            else -> null
        }
        mimeType != null && DlnaFormatPolicy.isLossless(mimeType) -> UnifiedAudioQuality.EXHIGH
        else -> UnifiedAudioQuality.HIGHER
    }

    fun downgradeMessage(qualityName: String): String =
        "设备不支持该格式，已切换为 $qualityName 音质"
}
