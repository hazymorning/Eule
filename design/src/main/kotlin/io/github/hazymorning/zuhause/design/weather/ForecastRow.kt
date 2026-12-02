package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.hairline

/** One day of the forecast: its name, strong for today, its low and high, a hairline under all but the last. */
@Composable
public fun ForecastRow(
    day: String,
    low: String,
    high: String,
    modifier: Modifier = Modifier,
    isToday: Boolean = false,
    isLast: Boolean = false,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .then(if (isLast) Modifier else Modifier.hairline(colours.divider, isTop = false))
            .padding(vertical = Spacing.forecastRow),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = day,
            style = if (isToday) type.rowStrong else type.row,
            colour = if (isToday) colours.ink else colours.inkMuted,
            modifier = Modifier.weight(1f),
        )
        LowHigh(low = low, high = high)
    }
}
