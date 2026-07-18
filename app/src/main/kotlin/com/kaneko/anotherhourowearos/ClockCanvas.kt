package com.kaneko.anotherhourowearos

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Another Hour Analog Clock Canvas
 *
 * SVG from index.html を Canvas で再実装
 * - 12時間アナログ時計
 * - 60分等分目盛り
 * - 12時間数字マーカー（30度間隔、r=78）
 * - 時針・分針・秒針（Rewind 制御対応）
 * - 中央キャップ
 *
 * 角度計算は spec v2.5 に完全準拠：
 * - Designed/Night: 正回転（通常のアナログ時計）
 * - Another Hour: 逆回転（Rewind）
 */

@Composable
fun AnotherHourClockCanvas(
    timeResult: TimeResult,
    clockAngles: ClockAngles,
    modifier: Modifier = Modifier
) {
    val theme = LocalAnotherHourTheme.current
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val radius = minOf(size.width, size.height) / 2f

            // ============================================================
            // 1. 背景
            // ============================================================
            drawRect(
                color = theme.bgColor,
                size = size
            )

            // ============================================================
            // 2. 60分等分目盛り（外側の細い線）
            // ============================================================
            drawMinuteTicks(centerX, centerY, radius, theme.inkColor)

            // ============================================================
            // 3. 12時間数字（時間マーカー）
            // ============================================================
            drawNumerals(centerX, centerY, radius, theme.inkColor, textMeasurer)

            // ============================================================
            // 4. 針の描画（角度から回転）
            // ============================================================
            drawClockHands(
                centerX, centerY, radius,
                clockAngles,
                theme,
                timeResult.isAH
            )

            // ============================================================
            // 5. Another Hour ブランディングテキスト
            // ============================================================
            drawTextAtCenter(
                textMeasurer,
                "Another Hour",
                centerX.toFloat(),
                (centerY + radius * 0.28f).toFloat(),
                theme.inkColor.copy(alpha = 0.5f),
                radius * 0.08f
            )

            // ============================================================
            // 6. 中央キャップ
            // ============================================================
            drawCircle(
                color = theme.inkColor,
                radius = 3f * (radius / 100f),  // SVG r=3 を scale
                center = Offset(centerX, centerY)
            )
        }
    }
}

// Extension helper to draw text in DrawScope
private fun DrawScope.drawTextAtCenter(
    textMeasurer: TextMeasurer,
    text: String,
    x: Float,
    y: Float,
    color: Color,
    fontSize: Float
) {
    val style = TextStyle(
        fontSize = fontSize.sp,
        color = color
    )
    val textLayoutResult = textMeasurer.measure(text, style)
    drawText(
        textLayoutResult,
        topLeft = Offset(
            x - textLayoutResult.size.width / 2f,
            y - textLayoutResult.size.height / 2f
        )
    )
}

/**
 * 60分等分目盛りを描画
 * SVG: 60本の thin lines, 8px〜13px (radius = 100, outer = 8, inner = 13)
 */
private fun DrawScope.drawMinuteTicks(
    centerX: Float,
    centerY: Float,
    radius: Float,
    tickColor: Color
) {
    val outerRadius = radius * 0.92f  // SVG r=100 で y1=8 → outer radius = 92
    val innerRadius = radius * 0.87f  // SVG r=100 で y2=13 → inner radius = 87
    val tickStrokeWidth = radius * 0.005f  // SVG stroke-width=0.5

    for (i in 0 until 60) {
        val angle = (i * 6f) * PI / 180f  // 0° start at 12 o'clock
        val cos = cos(angle)
        val sin = sin(angle)

        val x1 = centerX + innerRadius * sin
        val y1 = centerY - innerRadius * cos
        val x2 = centerX + outerRadius * sin
        val y2 = centerY - outerRadius * cos

        drawLine(
            color = tickColor,
            start = Offset(x1.toFloat(), y1.toFloat()),
            end = Offset(x2.toFloat(), y2.toFloat()),
            strokeWidth = tickStrokeWidth
        )
    }
}

/**
 * 12時間数字を描画
 * SVG: 12 numerals on circle r=78, positioned at h * 30 - 90 degrees
 */
private fun DrawScope.drawNumerals(
    centerX: Float,
    centerY: Float,
    radius: Float,
    numeralColor: Color,
    textMeasurer: TextMeasurer
) {
    val numeralRadius = radius * 0.78f  // SVG r=78 from r=100
    val fontSize = radius * 0.06f       // SVG font-size=12 from r=100

    for (h in 1..12) {
        val angle = (h * 30 - 90) * PI / 180f
        val x = centerX + numeralRadius * cos(angle)
        val y = centerY + numeralRadius * sin(angle)

        drawTextAtCenter(
            textMeasurer,
            h.toString(),
            x.toFloat(), y.toFloat(),
            numeralColor,
            fontSize
        )
    }
}

/**
 * 3本の針（時・分・秒）を描画
 * 角度計算は spec v2.5 に完全準拠
 *
 * Rewind 制御:
 * - isAH == true: 反時計回り（逆回転）
 * - isAH == false: 時計回り（正回転）
 */
private fun DrawScope.drawClockHands(
    centerX: Float,
    centerY: Float,
    radius: Float,
    clockAngles: ClockAngles,
    theme: AnotherHourThemeData,
    isAH: Boolean
) {
    val hourHandLength = radius * 0.55f   // SVG y2=55 from y1=100
    val minuteHandLength = radius * 0.78f // SVG y2=22 from y1=100
    val secondHandLength = radius * 0.82f // SVG y1=115 → counterweight; y2=18 = hand length 82
    val secondCounterRadius = radius * 0.022f  // SVG r=2.2

    val hourHandStroke = radius * 0.035f   // SVG stroke-width=3.5
    val minuteHandStroke = radius * 0.02f  // SVG stroke-width=2
    val secondHandStroke = radius * 0.008f // SVG stroke-width=0.8

    // ============================================================
    // 時針（Hour Hand）
    // ============================================================
    rotate(
        degrees = clockAngles.hourAngle.toFloat(),
        pivot = Offset(centerX, centerY)
    ) {
        drawLine(
            color = theme.inkColor,
            start = Offset(centerX, centerY),
            end = Offset(centerX, centerY - hourHandLength),
            strokeWidth = hourHandStroke
        )
    }

    // ============================================================
    // 分針（Minute Hand）
    // ============================================================
    rotate(
        degrees = clockAngles.minuteAngle.toFloat(),
        pivot = Offset(centerX, centerY)
    ) {
        drawLine(
            color = theme.inkColor,
            start = Offset(centerX, centerY),
            end = Offset(centerX, centerY - minuteHandLength),
            strokeWidth = minuteHandStroke
        )
    }

    // ============================================================
    // 秒針（Second Hand + Counterweight）
    // ============================================================
    rotate(
        degrees = clockAngles.secondAngle.toFloat(),
        pivot = Offset(centerX, centerY)
    ) {
        // Counterweight (bottom circle)
        drawCircle(
            color = theme.accentColor,
            radius = secondCounterRadius,
            center = Offset(centerX, centerY + secondCounterRadius * 5.23f)  // ≈ radius * 0.115f from center
        )

        // Second hand (top line)
        drawLine(
            color = theme.accentColor,
            start = Offset(centerX, centerY),
            end = Offset(centerX, centerY - secondHandLength),
            strokeWidth = secondHandStroke
        )
    }
}
