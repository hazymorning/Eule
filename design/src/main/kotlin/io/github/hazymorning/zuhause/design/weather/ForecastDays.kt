package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.Carousel
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.tileAspect
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.face
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A day of the forecast on its tile: its [day], "Today" or its weekday, the [glyph] of its weather, its [high] and
 * [low] as they read, its [rain], such as its chance of rain, where it is worth telling, and the day as a screen reader
 * says it whole ([description]).
 */
@Immutable
public data class ForecastDay(
    val day: String,
    val glyph: Glyph,
    val high: String,
    val low: String,
    val description: String,
    val rain: String? = null,
)

/**
 * The [days] of the forecast side by side, each on a tile of its own, on the face of a tile that is off, its corners
 * a small block's, as a card's radius would round so narrow a tile into a pill: no card holds them, so the row runs to
 * the screen's edges and scrolls sideways through as many days as the forecast has ([Carousel]). A day's tile is half
 * a [columns]' column wide, four to the page, and a tile's shape turned on its side, taller only where its lines need
 * it: its day, the glyph of its weather, alive, with its rain under it where any day tells rain, and its high beside
 * its low, or over it where a tile is too narrow for the two at the phone's font scale; each part on one line across
 * the days. A tap on a day opens the weather ([onTap]).
 */
@Composable
public fun ForecastDays(days: List<ForecastDay>, columns: Columns, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val type = Zuhause.type
    val measurer = rememberTextMeasurer()
    val room = with(LocalDensity.current) { (columns.half - Spacing.s * 2 - Spacing.s).roundToPx() }
    val isBeside =
        days.all { day ->
            val high = measurer.measure(day.high, type.heading).size.width
            high + measurer.measure(day.low, type.label).size.width <= room
        }
    val lines = DayLines(hasRain = days.any { it.rain != null }, isBeside = isBeside)
    val size = Modifier.width(columns.half).heightIn(min = columns.half * tileAspect(columns))
    Carousel(itemWidth = columns.half, modifier = modifier) {
        days.forEach { day -> Day(day = day, lines = lines, onTap = onTap, modifier = size) }
    }
}

// What every day of a row shows alike, so that their parts share their lines: whether a line is kept for the rain, and
// whether the high and the low stand beside each other.
private class DayLines(val hasRain: Boolean, val isBeside: Boolean)

// A day's tile: its day at the top, its high and its low at the foot, and between them its glyph over its rain, or over
// the line kept for it.
@Composable
private fun Day(day: ForecastDay, lines: DayLines, onTap: () -> Unit, modifier: Modifier) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Column(
        modifier =
        modifier
            .tappable(onTap = onTap, label = stringResource(R.string.control_details))
            .clearAndSetSemantics { contentDescription = day.description }
            .face(colours.surfaceOff, RoundedCornerShape(Radii.key))
            .padding(horizontal = Spacing.s, vertical = Spacing.m),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = day.day, style = type.label, colour = colours.textSecondary, maxLines = 1)
        Column(
            modifier = Modifier.padding(vertical = Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            WeatherIcon(glyph = day.glyph, tint = colours.textPrimary)
            if (lines.hasRain) {
                Text(text = day.rain.orEmpty(), style = type.label, colour = colours.textSecondary, maxLines = 1)
            }
        }
        if (lines.isBeside) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                val line = Modifier.alignByBaseline()
                Text(text = day.high, style = type.heading, colour = colours.textPrimary, maxLines = 1, modifier = line)
                Text(text = day.low, style = type.label, colour = colours.textSecondary, maxLines = 1, modifier = line)
            }
        } else {
            Text(text = day.high, style = type.heading, colour = colours.textPrimary, maxLines = 1)
            Text(text = day.low, style = type.label, colour = colours.textSecondary, maxLines = 1)
        }
    }
}
