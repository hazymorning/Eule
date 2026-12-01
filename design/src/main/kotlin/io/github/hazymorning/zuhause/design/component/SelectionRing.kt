package io.github.hazymorning.zuhause.design.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Strokes

/**
 * The selection of a swatch, icon, backdrop tile or found server (components 8.3): outside the
 * shape, a ring of `Strokes.selectionGap` in [gap], then one of `Strokes.selection` in [colour].
 * [radius] is the shape's corner radius; null draws around a disc.
 */
internal fun Modifier.selectionRing(isSelected: Boolean, colour: Color, gap: Color, radius: Dp?): Modifier =
    if (!isSelected) {
        this
    } else {
        drawBehind {
            val gapWidth = Strokes.selectionGap.toPx()
            val ringWidth = Strokes.selection.toPx()
            val corner = radius?.toPx() ?: size.minDimension / 2
            ring(inset = -gapWidth / 2, width = gapWidth, corner = corner, colour = gap)
            ring(inset = -gapWidth - ringWidth / 2, width = ringWidth, corner = corner, colour = colour)
        }
    }

// A rounded outline [inset] inside the bounds (negative: outside), its line centred there.
private fun DrawScope.ring(inset: Float, width: Float, corner: Float, colour: Color) {
    drawRoundRect(
        color = colour,
        topLeft = Offset(x = inset, y = inset),
        size = Size(width = size.width - 2 * inset, height = size.height - 2 * inset),
        cornerRadius = CornerRadius(corner - inset),
        style = Stroke(width),
    )
}
