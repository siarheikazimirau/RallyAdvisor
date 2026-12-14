package com.kazimirau.rallyadvisor.recce

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Outlined icons in the Lucide style, drawn by hand on a 24 x 24 grid (2 wide strokes), so the screen needs no icon library.

@Composable
private fun LucideIcon(iconSize: Dp, color: Color, draw: DrawScope.(color: Color, stroke: Stroke) -> Unit) {
    Canvas(Modifier.size(iconSize)) {
        scale(scale = iconSize.toPx() / 24f, pivot = Offset.Zero) {
            draw(color, Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun path(build: Path.() -> Unit) = Path().apply(build)

private fun DrawScope.line(color: Color, stroke: Stroke, x1: Float, y1: Float, x2: Float, y2: Float) =
    drawPath(path { moveTo(x1, y1); lineTo(x2, y2) }, color, style = stroke)

private fun DrawScope.dot(color: Color, x: Float, y: Float) =
    drawLine(color, Offset(x, y), Offset(x + 0.01f, y), strokeWidth = 2f, cap = StrokeCap.Round)

private fun DrawScope.polyline(color: Color, stroke: Stroke, vararg points: Pair<Float, Float>) =
    drawPath(path { points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) } }, color, style = stroke)

@Composable
internal fun ArrowLeftIcon(color: Color) = LucideIcon(24.dp, color) { c, s ->
    line(c, s, 19f, 12f, 5f, 12f)
    polyline(c, s, 12f to 19f, 5f to 12f, 12f to 5f)
}

@Composable
internal fun HelpIcon(color: Color) = LucideIcon(22.dp, color) { c, s ->
    drawCircle(c, radius = 10f, center = Offset(12f, 12f), style = s)
    drawPath(
        path {
            moveTo(9.09f, 9f)
            arcTo(Rect(9f, 6f, 15f, 12f), 175f, 190f, false)
            cubicTo(14.9f, 11.2f, 12f, 11.8f, 12f, 13f)
        },
        c, style = s,
    )
    dot(c, 12f, 17f)
}

@Composable
internal fun InfoIcon(color: Color) = LucideIcon(18.dp, color) { c, s ->
    drawCircle(c, radius = 10f, center = Offset(12f, 12f), style = s)
    line(c, s, 12f, 16f, 12f, 12f)
    dot(c, 12f, 8f)
}

/** Three dots in a column (Lucide "ellipsis-vertical"): the row's menu button. There is no drag handle, rows are not reordered. */
@Composable
internal fun MoreVerticalIcon(color: Color) = LucideIcon(22.dp, color) { c, _ ->
    for (y in listOf(5f, 12f, 19f)) drawCircle(c, radius = 1.8f, center = Offset(12f, y))
}

@Composable
internal fun TrashIcon(color: Color) = LucideIcon(22.dp, color) { c, s ->
    line(c, s, 3f, 6f, 21f, 6f)
    drawPath(
        path { moveTo(19f, 6f); lineTo(19f, 20f); quadraticTo(19f, 22f, 17f, 22f); lineTo(7f, 22f); quadraticTo(5f, 22f, 5f, 20f); lineTo(5f, 6f) },
        c, style = s,
    )
    drawPath(
        path { moveTo(8f, 6f); lineTo(8f, 4f); quadraticTo(8f, 2f, 10f, 2f); lineTo(14f, 2f); quadraticTo(16f, 2f, 16f, 4f); lineTo(16f, 6f) },
        c, style = s,
    )
    line(c, s, 10f, 11f, 10f, 17f)
    line(c, s, 14f, 11f, 14f, 17f)
}

@Composable
internal fun ActivityIcon(color: Color) = LucideIcon(22.dp, color) { c, s ->
    polyline(c, s, 22f to 12f, 18f to 12f, 15f to 21f, 9f to 3f, 6f to 12f, 2f to 12f)
}

@Composable
internal fun ChartSplineIcon(color: Color) = LucideIcon(22.dp, color) { c, s ->
    drawPath(path { moveTo(3f, 3f); lineTo(3f, 19f); quadraticTo(3f, 21f, 5f, 21f); lineTo(21f, 21f) }, c, style = s)
    drawPath(
        path { moveTo(7f, 16f); cubicTo(7.5f, 14f, 8.5f, 9f, 11f, 9f); cubicTo(13f, 9f, 13f, 12f, 15f, 12f); cubicTo(17.5f, 12f, 19.5f, 7f, 20f, 5f) },
        c, style = s,
    )
}

@Composable
internal fun PlusIcon(color: Color) = LucideIcon(22.dp, color) { c, s ->
    line(c, s, 5f, 12f, 19f, 12f)
    line(c, s, 12f, 5f, 12f, 19f)
}

@Composable
internal fun ChevronDownIcon(color: Color) = LucideIcon(20.dp, color) { c, s ->
    polyline(c, s, 6f to 9f, 12f to 15f, 18f to 9f)
}

@Composable
internal fun RotateCcwIcon(color: Color) = LucideIcon(20.dp, color) { c, s ->
    drawPath(
        path {
            moveTo(3f, 12f)
            arcTo(Rect(3f, 3f, 21f, 21f), 180f, -270f, false)
            cubicTo(9f, 3f, 6.8f, 4f, 5.26f, 5.74f)
            lineTo(3f, 8f)
        },
        c, style = s,
    )
    polyline(c, s, 3f to 3f, 3f to 8f, 8f to 8f)
}
