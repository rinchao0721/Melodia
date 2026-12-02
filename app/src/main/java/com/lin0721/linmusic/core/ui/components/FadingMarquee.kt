package com.lin0721.linmusic.core.ui.components

import androidx.compose.foundation.basicMarquee
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val MarqueeEdgeFadeWidth = 12.dp

// 跑马灯：放不下时横向滚动并羽化左右边缘，放得下时不羽化
@Composable
fun Modifier.fadingMarquee(edge: Dp = MarqueeEdgeFadeWidth): Modifier {
    var viewportWidth by remember { mutableIntStateOf(0) }
    var contentWidth by remember { mutableIntStateOf(0) }
    val overflow = viewportWidth in 1 until contentWidth
    return this
        .onSizeChanged { viewportWidth = it.width }
        .then(if (overflow) Modifier.horizontalEdgeFade(edge) else Modifier)
        .basicMarquee()
        // basicMarquee 以不限宽测量内容，这里拿到的是文字完整宽度
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            contentWidth = placeable.width
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
}

// 左右边缘渐隐：用 DstIn 把内容按渐变蒙版擦淡
private fun Modifier.horizontalEdgeFade(edge: Dp): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val width = size.width
        if (width <= 0f) return@drawWithContent
        val fraction = (edge.toPx() / width).coerceIn(0f, 0.5f)
        drawRect(
            Brush.horizontalGradient(
                0f to Color.Transparent,
                fraction to Color.Black,
                1f - fraction to Color.Black,
                1f to Color.Transparent
            ),
            blendMode = BlendMode.DstIn
        )
    }
