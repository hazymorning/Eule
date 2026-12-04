package io.github.hazymorning.zuhause.design.weather

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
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

/**
 * The weather now on the weather card: its [temperature] as it reads, the [glyph] of its weather, and a [summary] of
 * the day in words, such as its weather and its high and low.
 */
@Immutable
public data class WeatherNow(val temperature: String, val glyph: Glyph, val summary: String)

/**
 * A day ahead on the weather card: its [day], its weekday, the [glyph] of its weather, its [high] and [low] as they
 * read, and its [rain], such as its chance of rain, where it is worth telling.
 */
@Immutable
public data class ForecastDay(
    val day: String,
    val glyph: Glyph,
    val high: String,
    val low: String,
    val rain: String? = null,
)

/**
 * The weather on a card of its [tone]: the weather [now] at the top, its temperature large beside its glyph, the day
 * in words under it and a chevron at the end, as the card opens the weather ([onTap]); under that the [days] ahead
 * side by side, as many as the card's width holds at the phone's font size, at most six: each its weekday, the glyph
 * of its weather, its rain where it is worth telling, its high and its low. The card has no outline: its tone alone
 * sets it off the page, and turns with the weather. A screen reader reads the card as one, as [description] says it.
 */
@Composable
public fun WeatherCard(
    now: WeatherNow,
    days: List<ForecastDay>,
    tone: WeatherTone,
    description: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint by animateColorAsState(Zuhause.colours.weather(tone), Motion.weather(), label = "weather")
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .tappable(onTap = onTap, label = stringResource(R.string.control_details))
            .clearAndSetSemantics { contentDescription = description }
            .face(tint, RoundedCornerShape(concentric(Radii.card)))
            .padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.xxl),
    ) {
        Now(now = now)
        if (days.isNotEmpty()) Days(days = days)
    }
}

// The weather now: the glyph and the temperature on one line, the chevron level with them at the end, and the day in
// words under them.
@Composable
private fun Now(now: WeatherNow) {
    val colours = Zuhause.colours
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            GlyphIcon(glyph = now.glyph, tint = colours.textPrimary, size = Sizes.nowGlyph)
            Text(
                text = now.temperature,
                style = Zuhause.type.display,
                colour = colours.textPrimary,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            GlyphIcon(glyph = Glyph.ChevronRight, tint = colours.textSecondary, size = Sizes.iconSmall)
        }
        if (now.summary.isNotEmpty()) {
            Text(text = now.summary, style = Zuhause.type.body, colour = colours.textSecondary)
        }
    }
}

// The days ahead, each a column of its parts centred on one line, each part on one line across the days: the first
// day starts at the card's margin and the last ends at it, the days between evenly apart, as many days as keep 16 dp
// between neighbours. Where any day tells its rain, every day keeps a line for it, so that the lines stay level.
@Composable
private fun Days(days: List<ForecastDay>) {
    val hasRain = days.any { it.rain != null }
    Layout(
        content = { days.forEach { day -> Day(day = day, hasRain = hasRain) } },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val widths = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity).coerceAtMost(width) }
        val apart = Spacing.l.roundToPx()
        val shown =
            (minOf(measurables.size, MOST_DAYS) downTo 1).first { count ->
                val middles = middles(widths.take(count), width)
                (1 until count).all { middles[it] - middles[it - 1] - (widths[it - 1] + widths[it]) / 2f >= apart }
            }
        val middles = middles(widths.take(shown), width)
        val placed = measurables.take(shown).mapIndexed { index, day -> day.measure(Constraints(maxWidth = widths[index])) }
        layout(width, placed.maxOf { it.height }) {
            placed.forEachIndexed { index, day -> day.place(x = (middles[index] - day.width / 2f).roundToInt(), y = 0) }
        }
    }
}

// A day's column: its weekday, its glyph, its rain or a line kept for it, its high and its low.
@Composable
private fun Day(day: ForecastDay, hasRain: Boolean) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = day.day, style = type.label, colour = colours.textSecondary, maxLines = 1)
        Spacer(Modifier.height(Spacing.s))
        GlyphIcon(glyph = day.glyph, tint = colours.textPrimary, size = Sizes.forecastGlyph)
        if (hasRain) Text(text = day.rain.orEmpty(), style = type.label, colour = colours.textSecondary, maxLines = 1)
        Spacer(Modifier.height(if (hasRain) Spacing.xs else Spacing.s))
        Text(text = day.high, style = type.heading, colour = colours.textPrimary, maxLines = 1)
        Text(text = day.low, style = type.label, colour = colours.textSecondary, maxLines = 1)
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

// The days a card shows at most, as a week's forecast fits side by side on a phone.
private const val MOST_DAYS = 6
