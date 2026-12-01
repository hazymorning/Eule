package io.github.hazymorning.zuhause.design.component

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.DashedStroke

/** A solid outline of [width] inside a rounded rectangle of [radius] that fills the draw area. */
internal fun DrawScope.drawOutline(colour: Color, width: Dp, radius: Dp) {
    val stroke = width.toPx()
    val inset = stroke / 2
    val corner = (radius.toPx() - inset).coerceAtLeast(0f)
    drawRoundRect(
        color = colour,
        topLeft = Offset(x = inset, y = inset),
        size = Size(width = size.width - stroke, height = size.height - stroke),
        cornerRadius = CornerRadius(corner),
        style = Stroke(stroke),
    )
}

/** A dashed outline inside the shape, starting at the top-left corner after the radius, clockwise. */
internal fun DrawScope.drawOutline(colour: Color, stroke: DashedStroke, radius: Dp) {
    val width = stroke.width.toPx()
    val path = outlinePath(inset = width / 2, radius = radius.toPx(), start = OutlineStart.TopLeft)
    drawPath(
        path = path,
        color = colour,
        style =
        Stroke(
            width = width,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(stroke.dash.toPx(), stroke.gap.toPx())),
        ),
    )
}

internal enum class OutlineStart { TopLeft, TopCentre }

/**
 * The outline of a rounded rectangle filling the draw area, [inset] from its edges, running
 * clockwise from [start] back to it.
 */
internal fun DrawScope.outlinePath(inset: Float, radius: Float, start: OutlineStart): Path {
    val left = inset
    val top = inset
    val right = size.width - inset
    val bottom = size.height - inset
    val limit = maxOf(a = 0f, b = minOf(a = right - left, b = bottom - top) / 2)
    val corner = (radius - inset).coerceIn(minimumValue = 0f, maximumValue = limit)
    val diameter = corner * 2
    return Path().apply {
        val startX = if (start == OutlineStart.TopCentre) size.width / 2 else left + corner
        moveTo(x = startX, y = top)
        lineTo(x = right - corner, y = top)
        arcTo(
            rect = Rect(left = right - diameter, top = top, right = right, bottom = top + diameter),
            startAngleDegrees = START_TOP,
            sweepAngleDegrees = QUARTER,
            forceMoveTo = false,
        )
        lineTo(x = right, y = bottom - corner)
        arcTo(
            rect = Rect(left = right - diameter, top = bottom - diameter, right = right, bottom = bottom),
            startAngleDegrees = START_RIGHT,
            sweepAngleDegrees = QUARTER,
            forceMoveTo = false,
        )
        lineTo(x = left + corner, y = bottom)
        arcTo(
            rect = Rect(left = left, top = bottom - diameter, right = left + diameter, bottom = bottom),
            startAngleDegrees = START_BOTTOM,
            sweepAngleDegrees = QUARTER,
            forceMoveTo = false,
        )
        lineTo(x = left, y = top + corner)
        arcTo(
            rect = Rect(left = left, top = top, right = left + diameter, bottom = top + diameter),
            startAngleDegrees = START_LEFT,
            sweepAngleDegrees = QUARTER,
            forceMoveTo = false,
        )
        lineTo(x = startX, y = top)
    }
}

private const val QUARTER = 90f
private const val START_TOP = -90f
private const val START_RIGHT = 0f
private const val START_BOTTOM = 90f
private const val START_LEFT = 180f
