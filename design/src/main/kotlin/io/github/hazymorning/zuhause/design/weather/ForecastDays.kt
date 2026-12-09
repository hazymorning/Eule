package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.Carousel
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.fadingSides
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

/**
 * A day of the forecast: its [day], "Today" or its weekday, the [glyph] of its weather, its [high] and [low] as they
 * read, its high as a number ([warmth]), by which the day stands on the line of the days' highs, its [rain], such as
 * its chance of rain, where it is worth telling, and the day as a screen reader says it whole ([description]).
 */
@Immutable
public data class ForecastDay(
    val day: String,
    val glyph: Glyph,
    val high: String,
    val low: String,
    val description: String,
    val warmth: Double? = null,
    val rain: String? = null,
)

/**
 * The [days] of the forecast side by side on the page itself, with no tile under them: as many in sight between the
 * page's margins ([columns]) as [Counts.forecastDays] says, the rest a swipe away ([Carousel]). A day is its name,
 * today's in ink, over the glyph of its weather, alive, and its rain where any day tells rain. Under them one line
 * joins the days by their highs, rising and falling with them: each day a point on it, its high over the point. At the
 * foot stand the lows, in one row. Every part keeps one line across the days, whole, a little smaller at a large font
 * where a day is too narrow for it; only the line of the highs moves. A day that tells no high has no point, and the
 * line runs on past it unbroken, its words standing where the line does. Past the first point and the last the line
 * runs on level to the screen's edges, so that it crosses the whole page. The row fades out towards the screen's edges
 * ([fadingSides]), where the line runs on to the days out of sight. A tap on a day opens the weather ([onTap]).
 */
@Composable
public fun ForecastDays(days: List<ForecastDay>, columns: Columns, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val width = columns.width / Counts.forecastDays
    // The room between the days and the screen's edges, the page's margin, where the line runs on.
    val margin = Spacing.page
    val hasRain = days.any { it.rain != null }
    val levels = levels(days.map { it.warmth })
    val along = along(levels)
    // The room of the line: a high's words over its point, the line's rise, and the lows under it.
    val graph =
        with(LocalDensity.current) {
            Graph(high = type.heading.lineHeight.toDp(), low = type.label.lineHeight.toDp())
        }
    Carousel(
        itemWidth = width,
        modifier = modifier.fadingSides(ground = colours.bg),
        contentPadding = PaddingValues(horizontal = margin),
        spacing = 0.dp,
    ) {
        Box {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawHighs(
                    levels = levels,
                    day = width.toPx(),
                    margin = margin.toPx(),
                    graph = graph,
                    line = colours.textTertiary.copy(alpha = Alphas.forecastLine),
                    point = colours.textSecondary,
                    page = colours.bg,
                )
            }
            Row {
                days.forEachIndexed { index, day ->
                    Day(
                        day = day,
                        isToday = index == 0,
                        level = along[index],
                        hasRain = hasRain,
                        graph = graph,
                        onTap = onTap,
                        modifier = Modifier.width(width),
                    )
                }
            }
        }
    }
}

// The line's room under a day's sky, from its top: the highest high's words, a step, the line's rise, a step, the
// lows.
private class Graph(val high: Dp, val low: Dp) {
    val rise: Dp get() = Sizes.forecastRise
    val height: Dp get() = high + Spacing.related + rise + Spacing.item + low

    // How far under the room's top a high of [level] has its words, and its point.
    fun words(level: Float): Dp = rise * (1f - level)

    fun point(level: Float): Dp = high + Spacing.related + words(level)
}

// A day: its name over its weather and its rain, or the line kept for it, and in the line's room its high, as high as
// the line stands there, and its low at the foot.
@Composable
private fun Day(
    day: ForecastDay,
    isToday: Boolean,
    level: Float?,
    hasRain: Boolean,
    graph: Graph,
    onTap: () -> Unit,
    modifier: Modifier,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Column(
        modifier =
        modifier
            .tappable(onTap = onTap, label = stringResource(R.string.control_details))
            .clearAndSetSemantics { contentDescription = day.description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = day.day,
            style = type.label,
            colour = if (isToday) colours.textPrimary else colours.textSecondary,
            maxLines = 1,
            fits = true,
        )
        WeatherIcon(glyph = day.glyph, tint = colours.textPrimary, modifier = Modifier.padding(top = Spacing.related))
        if (hasRain) {
            Text(
                text = day.rain.orEmpty(),
                style = type.label,
                colour = colours.textSecondary,
                maxLines = 1,
                fits = true,
                modifier = Modifier.padding(top = Spacing.line),
            )
        }
        Box(modifier = Modifier.padding(top = Spacing.item).fillMaxWidth().height(graph.height)) {
            Text(
                text = day.high,
                style = type.heading,
                colour = colours.textPrimary,
                maxLines = 1,
                fits = true,
                modifier = Modifier.align(Alignment.TopCenter).offset(y = graph.words(level ?: MIDDLE)),
            )
            Text(
                text = day.low,
                style = type.label,
                colour = colours.textSecondary,
                maxLines = 1,
                fits = true,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

// How high each day stands on the line, from 0, the coldest, to 1, the warmest; null where a day tells no high. Days
// that differ by little stay near the middle: the line's rise stands for [LEAST_SPAN] degrees at the least, so that a
// degree between two days does not read as the weather turning.
private fun levels(highs: List<Double?>): List<Float?> {
    val known = highs.filterNotNull()
    if (known.isEmpty()) return highs.map { null }
    val span = (known.max() - known.min()).coerceAtLeast(LEAST_SPAN)
    val middle = (known.max() + known.min()) / 2
    return highs.map { high -> high?.let { (MIDDLE + (it - middle) / span).toFloat() } }
}

// Where each day stands on the line: its own level, or where it tells no high, where the line runs past it, between
// the days on either side that tell theirs, or level with the nearest one that does.
private fun along(levels: List<Float?>): List<Float?> =
    levels.mapIndexed { index, level ->
        level ?: run {
            val before = (index - 1 downTo 0).firstNotNullOfOrNull { at -> levels[at]?.let { at to it } }
            val after = (index + 1 until levels.size).firstNotNullOfOrNull { at -> levels[at]?.let { at to it } }
            when {
                before == null -> after?.second
                after == null -> before.second
                else -> {
                    val (from, fromLevel) = before
                    val (to, toLevel) = after
                    fromLevel + (toLevel - fromLevel) * (index - from) / (to - from)
                }
            }
        }
    }

// The line through the days' points, each day [day] pixels wide, smooth and never past a point it joins, on past a day
// that tells no high, and from the first point and the last on level across the [margin] to the screen's edges; then
// the points, each set off the line by a ring of the page's colour, as a thumb is off its rail.
@Suppress("LongParameterList") // What is drawn and its three colours, one parameter each.
private fun DrawScope.drawHighs(
    levels: List<Float?>,
    day: Float,
    margin: Float,
    graph: Graph,
    line: Color,
    point: Color,
    page: Color,
) {
    val top = size.height - graph.height.toPx()
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val across = { at: Float -> if (isRtl) size.width - at else at }
    val points =
        levels.mapIndexedNotNull { index, level ->
            level?.let { Offset(x = across((index + MIDDLE) * day), y = top + graph.point(it).toPx()) }
        }
    if (points.isEmpty()) return
    // Where the line leaves the page at either edge: level with the point nearest to it.
    val start = Offset(x = across(-margin), y = points.first().y)
    val end = Offset(x = across(size.width + margin), y = points.last().y)
    val stroke = Stroke(width = Sizes.forecastLine.toPx(), cap = StrokeCap.Round)
    drawPath(smooth(listOf(start) + points + end), color = line, style = stroke)
    val radius = Sizes.forecastPoint.toPx() / 2
    for (at in points) {
        drawCircle(color = page, radius = radius + Sizes.thumbCollar.toPx(), center = at)
        drawCircle(color = point, radius = radius, center = at)
    }
}

// A curve through [points], which lie evenly across: level through each point that is a peak or a dip, and nowhere
// higher or lower than the two points it runs between (a monotone cubic).
private fun smooth(points: List<Offset>): Path {
    val slopes = points.zipWithNext { from, to -> (to.y - from.y) / (to.x - from.x) }
    val tangents =
        points.indices.map { index ->
            val before = slopes.getOrNull(index - 1)
            val after = slopes.getOrNull(index)
            when {
                before == null -> after ?: 0f
                after == null -> before
                before * after <= 0f -> 0f
                else -> sign(before) * min((abs(before) + abs(after)) / 2, STEEPEST * min(abs(before), abs(after)))
            }
        }
    return Path().apply {
        moveTo(points.first().x, points.first().y)
        for (index in 1 until points.size) {
            val from = points[index - 1]
            val to = points[index]
            val third = (to.x - from.x) / 3
            cubicTo(
                from.x + third,
                from.y + tangents[index - 1] * third,
                to.x - third,
                to.y - tangents[index] * third,
                to.x,
                to.y,
            )
        }
    }
}

// The middle of the line's rise, and of a day's width.
private const val MIDDLE = 0.5f

// The degrees the line's rise stands for at the least.
private const val LEAST_SPAN = 8.0

// How much steeper than the flatter of its two sides the curve may run through a point and still not pass it.
private const val STEEPEST = 3f
