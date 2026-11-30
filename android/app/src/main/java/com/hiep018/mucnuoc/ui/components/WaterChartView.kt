package com.hiep018.mucnuoc.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.hiep018.mucnuoc.domain.model.Station
import com.hiep018.mucnuoc.ui.theme.WaterTheme

@Composable
fun WaterChartView(
    station: Station,
    startTimeStr: String,
    endTimeStr: String,
    modifier: Modifier = Modifier
) {
    val colors = WaterTheme.colors
    val maxScale = station.effectiveMaxMm
    val h = station.history.takeLast(16)
    val hi = station.hi
    val lo = station.lo

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
    ) {
        val W = size.width
        val Hc = size.height
        val px = 38f * (W / 420f)
        val pb = 22f * (Hc / 170f)
        val pt = 12f * (Hc / 170f)
        val cw = W - px - (8f * (W / 420f))
        val ch = Hc - pb - pt

        fun x(i: Int): Float {
            return px + if (h.size > 1) i * cw / (h.size - 1) else 0f
        }

        fun y(mm: Int): Float {
            return pt + ch - (mm.coerceIn(0, maxScale).toFloat() / maxScale.toFloat()) * ch
        }

        // 1. Lưới ngang theo thang đo thực tế của trạm (chia 4 khoảng)
        val step = maxScale / 4
        val gridLines = listOf(0, step, step * 2, step * 3, maxScale)
        gridLines.forEach { g ->
            val gy = y(g)
            drawLine(
                color = colors.line,
                start = Offset(px, gy),
                end = Offset(W - 8f, gy),
                strokeWidth = 1f
            )
        }

        // 2. Đường ngưỡng cao (hi) và thấp (lo) nét đứt
        val hiY = y(hi)
        drawLine(
            color = colors.alarm,
            start = Offset(px, hiY),
            end = Offset(W - 8f, hiY),
            strokeWidth = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * (W / 420f), 3f * (W / 420f)), 0f)
        )

        val loY = y(lo)
        drawLine(
            color = colors.warn,
            start = Offset(px, loY),
            end = Offset(W - 8f, loY),
            strokeWidth = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * (W / 420f), 3f * (W / 420f)), 0f)
        )

        // 3. Đường đồ thị polyline
        if (h.isNotEmpty()) {
            val path = Path()
            path.moveTo(x(0), y(h[0]))
            for (i in 1 until h.size) {
                path.lineTo(x(i), y(h[i]))
            }

            drawPath(
                path = path,
                color = colors.water,
                style = Stroke(
                    width = 2.5f * (W / 420f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // 4. Các điểm tròn
            h.forEachIndexed { i, m ->
                val bad = m > hi || m < lo
                drawCircle(
                    color = if (bad) colors.alarm else colors.water,
                    radius = 3.5f * (W / 420f),
                    center = Offset(x(i), y(m))
                )
            }
        }

        // 5. Chữ số hiển thị trục Y và thời gian trục X
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas

            val paintMuted = Paint().apply {
                color = colors.muted.toArgb()
                textSize = 10f * (Hc / 170f)
                isAntiAlias = true
            }

            gridLines.forEach { g ->
                native.drawText("$g", 2f, y(g) + 4f, paintMuted)
            }

            // Thời gian bắt đầu và kết thúc
            native.drawText(startTimeStr, px, Hc - 5f, paintMuted)

            val endPaint = Paint().apply {
                color = colors.muted.toArgb()
                textSize = 10f * (Hc / 170f)
                textAlign = Paint.Align.RIGHT
                isAntiAlias = true
            }
            native.drawText(endTimeStr, W - 8f, Hc - 5f, endPaint)
        }
    }
}
