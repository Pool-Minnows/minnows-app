package com.poolminnows.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Rating over time, one step per rated game, so a busy night doesn't squash
 * into a single point. A line with a soft fill below it, and a dot for now.
 */
@Composable
fun RatingChart(ratings: List<Double>, color: Color, modifier: Modifier = Modifier) {
    if (ratings.size < 2) return
    Canvas(modifier) {
        val inset = 6.dp.toPx()
        val low = ratings.min()
        val high = ratings.max()
        // At least 20 points of range, so a few small swings don't look dramatic.
        val span = maxOf(high - low, 20.0)
        val mid = (high + low) / 2
        val bottom = mid - span / 2
        val w = size.width - inset * 2
        val h = size.height - inset * 2
        val points = ratings.mapIndexed { i, r ->
            Offset(inset + w * i / (ratings.size - 1), inset + h * (1 - ((r - bottom) / span).toFloat()))
        }

        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }
        drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0f))))
        drawPath(line, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, radius = 4.5.dp.toPx(), center = points.last())
        drawCircle(Color.White, radius = 2.dp.toPx(), center = points.last())
    }
}
