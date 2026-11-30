package com.hiep018.mucnuoc.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.hiep018.mucnuoc.domain.model.Station
import com.hiep018.mucnuoc.ui.theme.WaterTheme

@Composable
fun WaterTankView(
    station: Station,
    modifier: Modifier = Modifier
) {
    val colors = WaterTheme.colors
    val maxScale = station.effectiveMaxMm
    val v = station.currentMm.coerceIn(0, maxScale)
    val hi = station.hi.coerceIn(0, maxScale)
    val lo = station.lo.coerceIn(0, maxScale)
    val f = station.info

    val waterCol = when (f.kind) {
        "alarm" -> colors.alarm
        "warn" -> colors.warn
        else -> colors.water
    }

    Canvas(
        modifier = modifier
            .width(130.dp)
            .height(250.dp)
    ) {
        val scaleX = size.width / 130f
        val scaleY = size.height / 250f

        val H = 210f * scaleY
        val top = 20f * scaleY

        fun y(mm: Int): Float {
            return top + H - (mm.toFloat() / maxScale.toFloat()) * H
        }

        // 1. Khung bể: rect x=36, y=top, width=60, height=H, rx=6
        drawRoundRect(
            color = colors.bg,
            topLeft = Offset(36f * scaleX, top),
            size = Size(60f * scaleX, H),
            cornerRadius = CornerRadius(6f * scaleX, 6f * scaleY)
        )

        // 2. Nước: rect x=37, y=y(v), width=58, height=(top+H-y(v)-1)
        val waterY = y(v)
        val waterH = (top + H - waterY - 1f * scaleY).coerceAtLeast(0f)
        drawRoundRect(
            color = waterCol.copy(alpha = 0.85f),
            topLeft = Offset(37f * scaleX, waterY),
            size = Size(58f * scaleX, waterH),
            cornerRadius = CornerRadius(4f * scaleX, 4f * scaleY)
        )

        // Viền khung bể: stroke 2px
        drawRoundRect(
            color = colors.line,
            topLeft = Offset(36f * scaleX, top),
            size = Size(60f * scaleX, H),
            cornerRadius = CornerRadius(6f * scaleX, 6f * scaleY),
            style = Stroke(width = 2f * scaleX)
        )

        // 3. Đường vạch ngưỡng cao (hi): nét đứt đỏ
        val hiY = y(hi)
        drawLine(
            color = colors.alarm,
            start = Offset(28f * scaleX, hiY),
            end = Offset(104f * scaleX, hiY),
            strokeWidth = 2f * scaleX,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * scaleX, 3f * scaleX), 0f)
        )

        // 4. Đường vạch ngưỡng thấp (lo): nét đứt vàng/cam
        val loY = y(lo)
        drawLine(
            color = colors.warn,
            start = Offset(28f * scaleX, loY),
            end = Offset(104f * scaleX, loY),
            strokeWidth = 2f * scaleX,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * scaleX, 3f * scaleX), 0f)
        )

        // 5. Chữ số ngưỡng và thang đo bằng Native Canvas
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas

            val paintAlarm = Paint().apply {
                color = colors.alarm.toArgb()
                textSize = 11f * scaleY
                isAntiAlias = true
            }
            native.drawText("$hi", 106f * scaleX, hiY + 4f * scaleY, paintAlarm)

            val paintWarn = Paint().apply {
                color = colors.warn.toArgb()
                textSize = 11f * scaleY
                isAntiAlias = true
            }
            native.drawText("$lo", 106f * scaleX, loY + 4f * scaleY, paintWarn)

            val paintMuted = Paint().apply {
                color = colors.muted.toArgb()
                textSize = 10f * scaleY
                isAntiAlias = true
            }
            native.drawText("$maxScale", 2f * scaleX, top + 8f * scaleY, paintMuted)
            native.drawText("0", 2f * scaleX, top + H, paintMuted)
        }
    }
}
