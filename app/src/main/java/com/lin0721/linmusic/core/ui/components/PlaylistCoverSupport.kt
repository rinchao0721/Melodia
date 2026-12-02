package com.lin0721.linmusic.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.lin0721.linmusic.core.ui.icons.FavoriteFilled
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons

// 仅对网易云裸地址追加 ?param= 缩略图参数，防止自带查询串的外部平台地址拼出双问号
fun String?.toSizedCoverUrl(param: String): String? {
    val trimmed = this?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val isHttp = trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    if (!isHttp) return trimmed
    val isNetease = trimmed.contains("126.net", ignoreCase = true) ||
        trimmed.contains("163.com", ignoreCase = true)
    return if (isNetease && '?' !in trimmed && !trimmed.contains("param=", ignoreCase = true)) {
        "$trimmed?param=$param"
    } else {
        trimmed
    }
}

// 「我喜欢的音乐」借用外部曲目封面时叠加轻暗遮罩与居中白心，保障浅色封面可读性
@Composable
fun BoxScope.LikedHeartCoverOverlay(coverSize: Dp) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(Color.Black.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = MelodiaIcons.FavoriteFilled,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(coverSize * 0.44f)
        )
    }
}
