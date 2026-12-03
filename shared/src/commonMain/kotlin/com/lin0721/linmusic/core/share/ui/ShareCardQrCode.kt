package com.lin0721.linmusic.core.share.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

private fun encodeQrMatrix(content: String): BitMatrix? {
    val clean = content.trim()
    if (clean.isEmpty()) return null
    return runCatching {
        val ecLevel = if (clean.length > 220) ErrorCorrectionLevel.L else ErrorCorrectionLevel.M
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ecLevel,
            EncodeHintType.MARGIN to 0
        )
        QRCodeWriter().encode(clean, BarcodeFormat.QR_CODE, 0, 0, hints)
    }.getOrNull()
}

private fun isInFinderPattern(x: Int, y: Int, cols: Int, rows: Int): Boolean =
    (x < 7 && y < 7) || (x >= cols - 7 && y < 7) || (x < 7 && y >= rows - 7)

private fun DrawScope.drawFinderEye(
    originX: Float,
    originY: Float,
    cellW: Float,
    cellH: Float,
    color: Color
) {
    val unit = minOf(cellW, cellH)
    drawRoundRect(
        color = color,
        topLeft = Offset(originX + cellW * 0.5f, originY + cellH * 0.5f),
        size = Size(cellW * 6f, cellH * 6f),
        cornerRadius = CornerRadius(unit * 1.6f, unit * 1.6f),
        style = Stroke(width = unit)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(originX + cellW * 2f, originY + cellH * 2f),
        size = Size(cellW * 3f, cellH * 3f),
        cornerRadius = CornerRadius(unit * 0.9f, unit * 0.9f)
    )
}

// 矢量无底圆点二维码
@Composable
internal fun ShareCardQrCode(
    url: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val matrix = remember(url) { encodeQrMatrix(url) } ?: return
    val dotColor = color.copy(alpha = 0.88f)
    Box(modifier.padding(2.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val cols = matrix.width
            val rows = matrix.height
            if (cols <= 0 || rows <= 0) return@Canvas
            val cellW = size.width / cols
            val cellH = size.height / rows
            val radius = minOf(cellW, cellH) * 0.43f

            if (cols >= 21 && rows >= 21) {
                drawFinderEye(0f, 0f, cellW, cellH, dotColor)
                drawFinderEye((cols - 7) * cellW, 0f, cellW, cellH, dotColor)
                drawFinderEye(0f, (rows - 7) * cellH, cellW, cellH, dotColor)
            }

            for (y in 0 until rows) {
                for (x in 0 until cols) {
                    if (cols >= 21 && rows >= 21 && isInFinderPattern(x, y, cols, rows)) continue
                    if (matrix.get(x, y)) {
                        drawCircle(
                            color = dotColor,
                            radius = radius,
                            center = Offset((x + 0.5f) * cellW, (y + 0.5f) * cellH)
                        )
                    }
                }
            }
        }
    }
}
