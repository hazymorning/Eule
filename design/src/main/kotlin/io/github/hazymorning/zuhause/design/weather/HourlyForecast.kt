package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The hours ahead side by side on a muted block that scrolls sideways, as the stat boxes above it are drawn: each
 * hour over its condition and its temperature, the first, the hour now, in ink.
 */
@Composable
public fun HourlyForecast(hours: List<ForecastHour>, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(Radii.chip)
    LazyRow(
        modifier =
        modifier
            .fillMaxWidth()
            .background(colours.surfaceMuted, shape)
            .border(Sizes.hairline, colours.rim, shape)
            .clip(shape),
        contentPadding = PaddingValues(all = Spacing.statBox),
        horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
    ) {
        itemsIndexed(hours) { index, hour -> Hour(hour = hour, isNow = index == 0) }
    }
}

@Composable
private fun Hour(hour: ForecastHour, isNow: Boolean) {
    val colours = Zuhause.colours
    Column(
        modifier = Modifier.widthIn(min = Sizes.forecastHour).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.forecastHour),
    ) {
        Text(text = hour.hour, style = Zuhause.type.small, colour = if (isNow) colours.ink else colours.inkMuted)
        GlyphIcon(glyph = hour.glyph, tint = colours.ink, description = hour.condition)
        Text(text = hour.temperature, style = Zuhause.type.value, colour = colours.ink)
    }
}
