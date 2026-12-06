package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.card.Carousel
import io.github.hazymorning.zuhause.design.sheet.SheetMargin
import io.github.hazymorning.zuhause.design.sheet.acrossSheet
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The hours ahead side by side in a row that scrolls sideways as every row does ([Carousel]), with no face under it,
 * as the days on Home have none: across the whole sheet ([acrossSheet]), the first hour on the sheet's margin, fading
 * out at its edges. Each hour stands over its condition, alive, and its temperature, the first, the hour now, in ink.
 * An hour is as wide as its hour reads, at the phone's font scale.
 */
@Composable
public fun HourlyForecast(hours: List<ForecastHour>, modifier: Modifier = Modifier) {
    val width = Sizes.forecastHour * LocalDensity.current.fontScale
    Carousel(
        itemWidth = width,
        modifier = modifier.acrossSheet(),
        contentPadding = PaddingValues(horizontal = SheetMargin),
    ) {
        hours.forEachIndexed { index, hour -> Hour(hour = hour, isNow = index == 0, modifier = Modifier.width(width)) }
    }
}

@Composable
private fun Hour(hour: ForecastHour, isNow: Boolean, modifier: Modifier) {
    val colours = Zuhause.colours
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.related),
    ) {
        Text(
            text = hour.hour,
            style = Zuhause.type.label,
            colour = if (isNow) colours.textPrimary else colours.textSecondary,
        )
        WeatherIcon(
            glyph = hour.glyph,
            tint = colours.textPrimary,
            size = Sizes.icon,
            modifier = Modifier.semantics { hour.condition?.let { contentDescription = it } },
        )
        Text(text = hour.temperature, style = Zuhause.type.label, colour = colours.textPrimary)
    }
}
