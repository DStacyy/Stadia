package com.belajar.spoint.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.belajar.spoint.model.RoutePoint
import com.belajar.spoint.tracking.RouteSmoother
import com.belajar.spoint.ui.theme.SoftCoral

@Composable
fun RouteGridCanvas(
    points: List<RoutePoint>,
    isMini: Boolean,
    modifier: Modifier = Modifier
) {
    val normalized = remember(points) {
        RouteSmoother.normalizeToUnitBox(points, padding = if (isMini) 0.16f else 0.12f)
    }

    val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    val gridColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isMini) 0.14f else 0.18f)
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    val routeColor = MaterialTheme.colorScheme.primary
    val finishColor = SoftCoral
    val corner = if (isMini) 12.dp else 16.dp

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(corner))
    ) {
        val divisions = if (isMini) 5 else 10
        val stepX = size.width / divisions
        val stepY = size.height / divisions
        val gridStroke = if (isMini) 0.8.dp.toPx() else 1.dp.toPx()

        for (i in 1 until divisions) {
            val x = stepX * i
            drawLine(
                color = gridColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = gridStroke
            )
            val y = stepY * i
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = gridStroke
            )
        }

        if (normalized.size >= 2) {
            val path = Path().apply {
                normalized.forEachIndexed { idx, (nx, ny) ->
                    val px = nx * size.width
                    val py = ny * size.height
                    if (idx == 0) moveTo(px, py) else lineTo(px, py)
                }
            }

            drawPath(
                path = path,
                color = routeColor,
                style = Stroke(
                    width = if (isMini) 2.4.dp.toPx() else 4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            val startPt = Offset(normalized.first().first * size.width, normalized.first().second * size.height)
            val endPt = Offset(normalized.last().first * size.width, normalized.last().second * size.height)
            val dotRadius = if (isMini) 2.8.dp.toPx() else 5.dp.toPx()

            drawCircle(color = routeColor, radius = dotRadius, center = startPt)
            drawCircle(color = Color.White, radius = dotRadius * 0.45f, center = startPt)

            drawCircle(color = finishColor, radius = dotRadius, center = endPt)
            drawCircle(color = Color.White, radius = dotRadius * 0.45f, center = endPt)
        }
    }
}
