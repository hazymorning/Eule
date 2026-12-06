package io.github.hazymorning.zuhause.design.settings

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * What Settings ends on, as a book ends on its colophon: the app's mark engraved in fine lines, faint, as the ground of
 * the app's [name], which is set in the lettering of the logo where the mark's dot would rest.
 *
 * The engraving keeps the mark's shape but none of its weight. Its ring is a band of hairlines, and each of its two
 * arcs a ribbon of them that peels away from the ring one line after another and ends round, as the mark's stroke
 * does; rings echo it outward, each fainter, into the page. It comes once [isShown]: its lines draw themselves along
 * their way, a little one after another, as the mark turns the last of its way into its place, and the name, once most
 * of it is drawn, rises a little into its place as it fades in. Where it is shown from the start, it is simply there.
 */
@Composable
public fun SignOff(name: String, isShown: Boolean, modifier: Modifier = Modifier) {
    val coming = updateTransition(targetState = isShown, label = "signOff")
    val drawn = coming.animateFloat(transitionSpec = { Motion.signOffMark() }, label = "mark") { if (it) 1f else 0f }
    val word = coming.animateFloat(transitionSpec = { Motion.signOffName() }, label = "name") { if (it) 1f else 0f }
    val colours = Zuhause.colours
    val wordmark = painterResource(R.drawable.brand_wordmark)
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .height(Sizes.signOffArt * OUTERMOST)
            .engraving(drawn = drawn, ink = colours.textPrimary),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = wordmark,
            contentDescription = name,
            colorFilter = ColorFilter.tint(colours.textSecondary),
            modifier =
            Modifier
                .width(Sizes.signOffName)
                .aspectRatio(wordmark.intrinsicSize.width / wordmark.intrinsicSize.height)
                .graphicsLayer {
                    alpha = word.value
                    translationY = (1f - word.value) * Spacing.related.toPx()
                },
        )
    }
}

// The engraved mark behind the name, in [ink]: as much of each of its lines as [drawn] has come, from none to all.
private fun Modifier.engraving(drawn: State<Float>, ink: Color): Modifier =
    drawWithCache {
        val lines = engraved(centre = size.center, radius = Sizes.signOffArt.toPx() / 2)
        val stroke = Stroke(width = Sizes.signOffLine.toPx(), cap = StrokeCap.Butt)
        val part = Path()
        onDrawBehind {
            val progress = drawn.value
            if (progress == 0f) return@onDrawBehind
            rotate(degrees = (progress - 1f) * Motion.signOffTurn) {
                lines.forEach { line ->
                    val share = ((progress - line.delay) / (1f - LATEST)).coerceIn(0f, 1f)
                    val colour = ink.copy(alpha = Alphas.signOffArt * line.weight)
                    when (share) {
                        0f -> Unit
                        1f -> drawPath(line.path, colour, style = stroke)
                        else -> {
                            part.reset()
                            line.measure.getSegment(0f, line.length * share, part, startWithMoveTo = true)
                            drawPath(part, colour, style = stroke)
                        }
                    }
                }
            }
        }
    }

// A line of the engraving: its [path], how strong it is against the others ([weight]), and how far the drawing has to
// have come before it starts ([delay]).
private class EngravedLine(val path: Path, val weight: Float, val delay: Float) {
    val measure = PathMeasure().apply { setPath(path, forceClosed = false) }
    val length = measure.length
}

// The lines of the mark engraved around [centre], its ring's outer edge at [radius]. The arcs follow the mark's: each
// leaves the ring a third of the way round from its end and winds in to settle on a circle, where it ends. Angles go
// clockwise from the right, as on the screen.
private fun engraved(centre: Offset, radius: Float): List<EngravedLine> {
    fun at(reach: Float, degrees: Float): Offset {
        val angle = degrees * PI.toFloat() / HALF_TURN
        return Offset(centre.x + reach * radius * cos(angle), centre.y + reach * radius * sin(angle))
    }
    fun line(from: Float, to: Float, reach: (Float) -> Float): Path =
        Path().apply {
            var degrees = from
            val first = at(reach(degrees), degrees)
            moveTo(first.x, first.y)
            while (degrees < to) {
                degrees = minOf(degrees + STEP, to)
                val point = at(reach(degrees), degrees)
                lineTo(point.x, point.y)
            }
        }
    val lines = mutableListOf<EngravedLine>()
    for (turn in listOf(0f, HALF_TURN)) {
        // The ring, in halves that start where the arcs do, so that it is drawn as they are.
        repeat(RING_LINES) { index ->
            val reach = RING_INNER + index * (RING_OUTER - RING_INNER) / (RING_LINES - 1)
            val start = ARC_START + turn
            lines += EngravedLine(line(start, start + HALF_TURN) { reach }, weight = 1f, delay = index * LINE_DELAY)
        }
        // An arc: its lines start in the ring one after another, the innermost first, so that the arc grows out of it,
        // and those at its edges end before those in its middle, so that it ends round.
        repeat(ARC_LINES) { index ->
            val across = index / (ARC_LINES - 1f) - 0.5f
            val start = ARC_START + (across + 0.5f) * PEEL
            val end = ARC_END - (2 * abs(across)).let { it * it } * ROUNDING
            lines +=
                EngravedLine(
                    path = line(start + turn, end + turn) { arc(it - turn) + across * BAND },
                    weight = 1f,
                    delay = index * LINE_DELAY,
                )
        }
        // The echoes, each further out and fainter, drawn last.
        ECHOES.forEachIndexed { index, (reach, weight) ->
            val start = ARC_START + turn
            val path = line(start, start + HALF_TURN) { reach }
            lines += EngravedLine(path, weight = weight, delay = ECHO_DELAY * (index + 1))
        }
    }
    return lines
}

// How far from the middle an arc of the mark lies at [degrees]: in the ring until it leaves it, then winding in, fast
// at first and ever slower, to the circle it settles on.
private fun arc(degrees: Float): Float {
    if (degrees <= ARC_LEAVES) return RING_MIDDLE
    val way = (degrees - ARC_LEAVES) / (FULL_TURN - ARC_LEAVES)
    return ARC_SETTLES + (RING_MIDDLE - ARC_SETTLES) * exp(-WIND_EVEN * way - WIND_FASTER * way * way)
}

// The mark's measures, as shares of its radius and in degrees, taken from the logo.
private const val RING_INNER = 0.904f
private const val RING_OUTER = 0.996f
private const val RING_MIDDLE = 0.95f
private const val BAND = 0.092f
private const val ARC_SETTLES = 0.556f
private const val ARC_LEAVES = 128f
private const val ARC_END = 357f
private const val WIND_EVEN = 0.463f
private const val WIND_FASTER = 7.26f

// The engraving's lines: how many draw the ring and each arc, where an arc's first line starts, how much later its last
// line leaves the ring, and how much sooner its outermost lines end, so that it ends round.
private const val RING_LINES = 9
private const val ARC_LINES = 9
private const val ARC_START = 94f
private const val PEEL = 26f
private const val ROUNDING = 12f

// The echoes: how far out each lies and how strong it is against the mark's lines.
private val ECHOES = listOf(1.07f to 0.55f, 1.14f to 0.32f, 1.22f to 0.16f)

// How tall the engraving is against the mark's size: to its outermost echo, with room for the line's width.
private const val OUTERMOST = 1.24f

// How far the drawing has come before a line starts: each of a ring's or an arc's lines a little after the one before,
// the echoes last; and the latest of them all, which still ends with the drawing.
private const val LINE_DELAY = 0.015f
private const val ECHO_DELAY = 0.09f
private const val LATEST = ECHO_DELAY * 3

// The step along a line, in degrees: fine enough that its corners never show.
private const val STEP = 1f
private const val HALF_TURN = 180f
private const val FULL_TURN = 360f
