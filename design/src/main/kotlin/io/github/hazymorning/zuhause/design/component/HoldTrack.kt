package io.github.hazymorning.zuhause.design.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Steps
import io.github.hazymorning.zuhause.design.Strokes

/**
 * The hold track (components 3.13): a `Strokes.hold` outline inside the card's shape, its ticks
 * across it at `Steps.holdTicks` of the perimeter, and the progress over it, clockwise from the top
 * centre. It is an outline, never a fill.
 */
internal fun DrawScope.drawHoldTrack(state: HoldState, colours: HoldTrackColours) {
    val alpha = state.trackAlpha
    if (alpha == 0f) return
    val width = Strokes.hold.toPx()
    val path = outlinePath(inset = width / 2, radius = Radii.card.toPx(), start = OutlineStart.TopCentre)
    val measure = PathMeasure().apply { setPath(path = path, forceClosed = false) }
    drawPath(path = path, color = colours.track.copy(alpha = alpha), style = Stroke(width = width))
    Steps.holdTicks.forEach { tick ->
        drawTick(
            measure = measure,
            at = tick,
            colour = colours.tick.copy(alpha = alpha),
        )
    }
    if (state.progress > 0f) {
        val done = Path()
        measure.getSegment(startDistance = 0f, stopDistance = measure.length * state.progress, destination = done)
        drawPath(
            path = done,
            color = colours.progress.copy(alpha = alpha),
            style = Stroke(width = width, cap = StrokeCap.Butt),
        )
    }
}

// A tick runs from the card's edge inwards, across the track.
private fun DrawScope.drawTick(measure: PathMeasure, at: Float, colour: Color) {
    val distance = measure.length * at
    val centre = measure.getPosition(distance)
    val tangent = measure.getTangent(distance)
    val outward = Offset(x = tangent.y, y = -tangent.x)
    val edge = centre + outward * (Strokes.hold.toPx() / 2)
    drawLine(
        color = colour,
        start = edge,
        end = edge - outward * Sizes.holdTick.toPx(),
        strokeWidth = Strokes.holdTick.toPx(),
    )
}

/** The colours of a hold track: the pair for the fill the card is held from, and its ticks. */
internal data class HoldTrackColours(val track: Color, val progress: Color, val tick: Color)
