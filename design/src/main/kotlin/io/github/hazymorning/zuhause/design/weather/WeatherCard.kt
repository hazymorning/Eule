package io.github.hazymorning.zuhause.design.weather

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.CAP_HEIGHT
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.face
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * A day on the weather card: its [day], "Today" or its weekday, the [glyph] of its weather, its [high] and [low] as
 * they read, the [highValue] the curve through the highs follows, and the share of its bar its rain fills ([rain],
 * 0 to 1), null where the day tells none.
 */
@Immutable
public data class ForecastDay(
    val day: String,
    val glyph: Glyph,
    val high: String,
    val low: String,
    val highValue: Double?,
    val rain: Float?,
    val isToday: Boolean = false,
)

/**
 * The days ahead side by side on a card of the weather's [tone], as many as the card's width holds at the phone's
 * font size, at most six: each its day, the glyph of its weather, its high over its low and, where any day tells its
 * rain, a short bar its rain fills. A faint curve runs through the highs, seen only in the room between the days. The
 * card has no outline: its tone alone sets it off the page, and turns with the weather. A tap opens the weather
 * ([onTap]); a screen reader reads the card as one, as [description] says it.
 */
@Composable
public fun WeatherCard(
    days: List<ForecastDay>,
    tone: WeatherTone,
    description: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint by animateColorAsState(Zuhause.colours.tone(tone), Motion.state(), label = "weather")
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .tappable(onTap = onTap, label = stringResource(R.string.control_details))
            .clearAndSetSemantics { contentDescription = description }
            .face(tint, RoundedCornerShape(concentric(Radii.card)))
            .padding(Spacing.inset),
    ) {
        Days(days = days)
    }
}

// The days as a grid, each day's parts centred down one line and each row of parts on one line across the days. The
// first day starts at the card's margin and the last ends at it, the days between evenly apart, as many days as keep
// 16 dp between neighbours. Where the margin meets words, it meets their letters, not their line's air: the capitals
// of the days' names at the top and, where no bars close the days, the baselines of their lows at the foot, so that it
// reads alike on all four sides. The curve through the highs lies under the days, cut away where a day's glyph and
// temperatures stand, so that it shows only between them.
@Composable
private fun Days(days: List<ForecastDay>) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val parts = if (days.any { it.rain != null }) PARTS else PARTS - 1
    var curve by remember { mutableStateOf<Curve?>(null) }
    val stroke = colours.ink.copy(alpha = if (colours.isDark) DARK_CURVE else LIGHT_CURVE)
    val nameSize = type.label.fontSize
    Layout(
        content = {
            days.forEach { day ->
                Text(
                    text = day.day,
                    style = type.label,
                    colour = if (day.isToday) colours.ink else colours.inkSecondary,
                    maxLines = 1,
                )
                GlyphIcon(glyph = day.glyph, tint = colours.ink, size = Sizes.forecastGlyph)
                Text(text = day.high, style = type.heading, colour = colours.ink, maxLines = 1)
                Text(text = day.low, style = type.label, colour = colours.inkSecondary, maxLines = 1)
                if (parts == PARTS) RainBar(share = day.rain)
            }
        },
        modifier = Modifier.fillMaxWidth().drawBehind { curve?.let { drawCurve(it, stroke) } },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val byDay = measurables.chunked(parts)
        val widths =
            byDay.map { day -> day.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }.coerceAtMost(width) }
        val apart = Spacing.l.roundToPx()
        val shown =
            (minOf(byDay.size, MOST_DAYS) downTo 1).first { count ->
                val middles = middles(widths.take(count), width)
                (1 until count).all { middles[it] - middles[it - 1] - (widths[it - 1] + widths[it]) / 2f >= apart }
            }
        val middles = middles(widths.take(shown), width)
        val placed =
            byDay.take(shown).mapIndexed { index, day ->
                day.map { it.measure(Constraints(maxWidth = widths[index])) }
            }
        val heights = (0 until parts).map { row -> placed.maxOf { it[row].height } }
        val gaps = listOf(Spacing.s, Spacing.s, Spacing.xxs, Spacing.s).map { it.roundToPx() }
        val name = placed.first()[DAY]
        val low = placed.first()[LOW]
        val above = name[FirstBaseline].orNone { (it - nameSize.toPx() * CAP_HEIGHT).roundToInt() }
        val below = if (parts == PARTS) 0 else low[LastBaseline].orNone { low.height - it }
        val tops = heights.indices.map { row -> (0 until row).sumOf { heights[it] + gaps[it] } - above }
        curve =
            curveOf(
                highs = days.take(shown).map { it.highValue },
                middles = middles,
                halves = placed.map { day -> (GLYPH..LOW).maxOf { day[it].width } / 2f + Spacing.xs.toPx() },
                top = tops[GLYPH] + heights[GLYPH] / 2f,
                bottom = tops[LOW] + heights[LOW] / 2f,
                shortest = Spacing.m.toPx(),
            )
        layout(width, tops.last() + heights.last() - below) {
            placed.forEachIndexed { index, day ->
                day.forEachIndexed { row, part: Placeable ->
                    part.place(
                        x = (middles[index] - part.width / 2f).roundToInt(),
                        y = tops[row] + (heights[row] - part.height) / 2,
                    )
                }
            }
        }
    }
}

// Where the middles of days as wide as [widths] lie across [width]: the first day starting at its start, the last
// ending at its end and the middles evenly apart between them; a lone day in the middle.
private fun middles(widths: List<Int>, width: Int): List<Float> {
    if (widths.size == 1) return listOf(width / 2f)
    val first = widths.first() / 2f
    val step = (width - widths.last() / 2f - first) / (widths.size - 1)
    return widths.indices.map { first + it * step }
}

// The room an alignment line leaves, as [room] reads it from the line, none where the text gives no such line; never
// less than none.
private inline fun Int.orNone(room: (Int) -> Int): Int =
    if (this == AlignmentLine.Unspecified) 0 else room(this).coerceAtLeast(0)

// A day's rain as a short bar on a quiet rail: the share it fills, none below 5 %, as so little reads as a fleck.
@Composable
private fun RainBar(share: Float?) {
    val colours = Zuhause.colours
    val rail = colours.track
    val fill = colours.rain
    Canvas(Modifier.size(width = Sizes.rainBar, height = Sizes.rainBarHeight)) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(color = rail, cornerRadius = radius)
        val filled = share?.coerceIn(0f, 1f)?.takeIf { it >= LEAST_RAIN } ?: return@Canvas
        drawRoundRect(
            color = fill,
            size = Size(width = maxOf(size.height, size.width * filled), height = size.height),
            cornerRadius = radius,
        )
    }
}

// The curve through the highs: a point over the middle of each day that has one, between the [top] for the warmest
// and the [bottom] for the coldest, and the stretches between neighbours' parts where it shows.
private data class Curve(val points: List<Offset>, val shows: List<ClosedFloatingPointRange<Float>>)

// The curve of [highs] over the days' [middles], or none where fewer than two days have a high. A span of less than
// six degrees is drawn as six, so that a step of one degree does not look like a cliff. Between two days it shows
// from one day's parts to the next's, each [halves] off its middle, where that leaves at least [shortest].
private fun curveOf(
    highs: List<Double?>,
    middles: List<Float>,
    halves: List<Float>,
    top: Float,
    bottom: Float,
    shortest: Float,
): Curve? {
    val known = highs.filterNotNull()
    if (known.size < 2) return null
    val span = maxOf(known.max() - known.min(), LEAST_SPAN)
    val coldest = (known.max() + known.min()) / 2 - span / 2
    val points =
        highs.mapIndexedNotNull { index, high ->
            high?.let { Offset(middles[index], bottom - ((it - coldest) / span).toFloat() * (bottom - top)) }
        }
    val shows =
        (0 until middles.lastIndex)
            .map { index -> middles[index] + halves[index]..middles[index + 1] - halves[index + 1] }
            .filter { it.endInclusive - it.start >= shortest }
    return Curve(points = points, shows = shows)
}

private fun DrawScope.drawCurve(curve: Curve, colour: Color) {
    val between =
        Path().apply { curve.shows.forEach { addRect(Rect(it.start, 0f, it.endInclusive, size.height)) } }
    clipPath(between) {
        drawPath(smoothPath(curve.points), colour, style = Stroke(width = CURVE.toPx(), cap = StrokeCap.Round))
    }
}

// A smooth path through [points] that never rises above or sinks below a point between two: a monotone cubic, by
// Fritsch and Carlson's tangents.
private fun smoothPath(points: List<Offset>): Path {
    val slopes = points.zipWithNext { a, b -> (b.y - a.y) / (b.x - a.x) }
    val tangents =
        FloatArray(points.size) { index ->
            when {
                index == 0 -> slopes.first()
                index == points.lastIndex -> slopes.last()
                slopes[index - 1] * slopes[index] <= 0f -> 0f
                else -> (slopes[index - 1] + slopes[index]) / 2
            }
        }
    slopes.forEachIndexed { index, slope ->
        if (slope == 0f) {
            tangents[index] = 0f
            tangents[index + 1] = 0f
        } else {
            val before = tangents[index] / slope
            val after = tangents[index + 1] / slope
            val length = before * before + after * after
            if (length > MONOTONE) {
                val scale = MONOTONE_ROOT / sqrt(length)
                tangents[index] = scale * before * slope
                tangents[index + 1] = scale * after * slope
            }
        }
    }
    return Path().apply {
        moveTo(points.first().x, points.first().y)
        points.zipWithNext().forEachIndexed { index, (from, to) ->
            val third = (to.x - from.x) / THIRDS
            cubicTo(
                x1 = from.x + third,
                y1 = from.y + tangents[index] * third,
                x2 = to.x - third,
                y2 = to.y - tangents[index + 1] * third,
                x3 = to.x,
                y3 = to.y,
            )
        }
    }
}

// The days a card shows at most, as a week's forecast fits side by side on a phone.
private const val MOST_DAYS = 6

// A day's parts, top to bottom: its name, its glyph, its high, its low and its rain.
private const val PARTS = 5
private const val DAY = 0
private const val GLYPH = 1
private const val LOW = 3

// The curve: faint, a line to follow, not to read.
private val CURVE = 1.5.dp
private const val LIGHT_CURVE = 0.16f
private const val DARK_CURVE = 0.22f
private const val LEAST_SPAN = 6.0

// Fritsch and Carlson's bound on a tangent, and its root; a cubic's handles lie a third along.
private const val MONOTONE = 9f
private const val MONOTONE_ROOT = 3f
private const val THIRDS = 3f

private const val LEAST_RAIN = 0.05f
