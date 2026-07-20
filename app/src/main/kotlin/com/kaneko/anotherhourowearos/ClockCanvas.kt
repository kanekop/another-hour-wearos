package com.kaneko.anotherhourowearos

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.cos
import kotlin.math.sin

/**
 * Another Hour Analog Clock Canvas
 *
 * WFF 文字盤(watchface/generate_watchface.py)の完全ミラー。
 * デモ(どや)モードで watch face と同じ顔を見せるための実装なので、
 * ジオメトリは全て WFF と同じ 450 座標空間で定義し、描画時にスケールする。
 *
 * 針の角度は TimeCalculator.calculateAngles() の結果をそのまま使う
 * (Designed Period: 正回転・加速 / Another Hour: 逆回転)。
 */

private const val DIAL = 450f  // WFF abstract coordinate space
private const val C = DIAL / 2

@Composable
fun AnotherHourClockCanvas(
    clockAngles: ClockAngles,
    modifier: Modifier = Modifier
) {
    val theme = LocalAnotherHourTheme.current

    Canvas(modifier = modifier) {
        val s = size.minDimension / DIAL
        val center = Offset(C * s, C * s)

        // 背景
        drawRect(color = theme.bgColor, size = size)

        // 60 目盛り: 時目盛り 6x24 ink / 分目盛り 2x12 faint (WFF と同一)
        for (i in 0 until 60) {
            val isHour = i % 5 == 0
            val w = if (isHour) 6f else 2f
            val h = if (isHour) 24f else 12f
            val color = if (isHour) theme.inkColor else theme.inkFaintColor
            rotate(degrees = i * 6f, pivot = center) {
                drawRect(
                    color = color,
                    topLeft = Offset((C - w / 2) * s, 7f * s),
                    size = Size(w * s, h * s)
                )
            }
        }

        // 数字 1-12: r=160, size 46, medium, ink (WFF と同一)
        val numeralPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 46f * s
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            color = theme.inkColor.toArgb()
        }
        for (hNum in 1..12) {
            val theta = Math.toRadians(hNum * 30.0)
            val x = (C + 160f * sin(theta).toFloat()) * s
            val y = (C - 160f * cos(theta).toFloat()) * s
            drawContext.canvas.nativeCanvas.drawText(
                hNum.toString(),
                x,
                y - (numeralPaint.ascent() + numeralPaint.descent()) / 2,
                numeralPaint
            )
        }

        // ブランドテキスト: center (225, 141), size 19, soft (WFF と同一)
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 19f * s
            typeface = Typeface.SANS_SERIF
            color = theme.inkSoftColor.toArgb()
        }
        drawContext.canvas.nativeCanvas.drawText(
            "Another Hour",
            C * s,
            141f * s - (brandPaint.ascent() + brandPaint.descent()) / 2,
            brandPaint
        )

        // 針: 時 12x134 / 分 8x186 / 秒 4x244 (WFF と同一ジオメトリ)
        drawHand(clockAngles.hourAngle, 219f, 107f, 12f, 134f, 6f, theme.inkColor, s, center)
        drawHand(clockAngles.minuteAngle, 221f, 53f, 8f, 186f, 4f, theme.inkColor, s, center)
        drawHand(clockAngles.secondAngle, 223f, 17f, 4f, 244f, 2f, theme.accentColor, s, center)

        // 中央キャップ: accent r9 + 中心に bg r3 (WFF と同一)
        drawCircle(color = theme.accentColor, radius = 9f * s, center = center)
        drawCircle(color = theme.bgColor, radius = 3f * s, center = center)
    }
}

private fun DrawScope.drawHand(
    angleDegrees: Double,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    corner: Float,
    color: androidx.compose.ui.graphics.Color,
    s: Float,
    pivot: Offset
) {
    rotate(degrees = angleDegrees.toFloat(), pivot = pivot) {
        drawRoundRect(
            color = color,
            topLeft = Offset(x * s, y * s),
            size = Size(w * s, h * s),
            cornerRadius = CornerRadius(corner * s, corner * s)
        )
    }
}
