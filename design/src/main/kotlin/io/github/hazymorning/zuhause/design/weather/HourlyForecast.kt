package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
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
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.raised

/**
 * The hours ahead side by side on a muted block that scrolls sideways, drawn as the stat boxes above it are, its rows
 * spaced as the weather card's: each hour over its condition and its temperature, the first, the hour now, in ink.
 */
@Composable
public fun HourlyForecast(hours: List<ForecastHour>, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(concentric(Radii.key))
    LazyRow(
        modifier =
        modifier
            .fillMaxWidth()
            .raised(shape)
            .clip(shape),
        contentPadding = PaddingValues(all = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
    ) {
        itemsIndexed(hours) { index, hour -> Hour(hour = hour, isNow = index == 0) }
    }
}

@Composable
private fun Hour(hour: ForecastHour, isNow: Boolean) {
    val colours = Zuhause.colours
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Text(
            text = hour.hour,
            style = Zuhause.type.small,
            colour = if (isNow) colours.textPrimary else colours.textSecondary,
        )
        GlyphIcon(glyph = hour.glyph, tint = colours.textPrimary, description = hour.condition)
        Text(text = hour.temperature, style = Zuhause.type.label, colour = colours.textPrimary)
    }
}
