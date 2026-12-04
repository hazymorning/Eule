package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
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
 * the screen's edges and scrolls sideways through as many days as the forecast has, its first tile [contentPadding]
 * in. Each tile is its day, the glyph of its weather, alive, its rain where any day tells rain,
 * its high and its low, each part on one line across the days. A tap on a day opens the weather ([onTap]).
 */
@Composable
public fun ForecastDays(
    days: List<ForecastDay>,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val hasRain = days.any { it.rain != null }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        items(days) { day -> Day(day = day, hasRain = hasRain, onTap = onTap) }
    }
}

// A day's tile: its day, its glyph, its rain or a line kept for it, its high and its low, centred.
@Composable
private fun Day(day: ForecastDay, hasRain: Boolean, onTap: () -> Unit) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Column(
        modifier =
        Modifier
            .widthIn(min = Sizes.forecastDay)
            .tappable(onTap = onTap, label = stringResource(R.string.control_details))
            .clearAndSetSemantics { contentDescription = day.description }
            .face(colours.surfaceOff, RoundedCornerShape(Radii.key))
            .padding(horizontal = Spacing.s, vertical = Spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = day.day, style = type.label, colour = colours.textSecondary, maxLines = 1)
        Spacer(Modifier.height(Spacing.m))
        WeatherIcon(glyph = day.glyph, tint = colours.textPrimary)
        if (hasRain) {
            Spacer(Modifier.height(Spacing.xs))
            Text(text = day.rain.orEmpty(), style = type.label, colour = colours.textSecondary, maxLines = 1)
        }
        Spacer(Modifier.height(Spacing.m))
        Text(text = day.high, style = type.heading, colour = colours.textPrimary, maxLines = 1)
        Text(text = day.low, style = type.label, colour = colours.textSecondary, maxLines = 1)
    }
}
