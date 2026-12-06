package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * One day of the forecast as a row of a group, measured as a settings row is: its name at the start, in ink for today,
 * and its low and high at the end.
 */
@Composable
public fun ForecastRow(day: String, low: String, high: String, modifier: Modifier = Modifier, isToday: Boolean = false) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = Spacing.row),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = day,
            style = Zuhause.type.body,
            colour = if (isToday) colours.textPrimary else colours.textSecondary,
            modifier = Modifier.weight(1f),
        )
        LowHigh(low = low, high = high)
    }
}

/** "↓ 9°  ↑ 17°": the low in the second ink, the high in ink. */
@Composable
public fun LowHigh(low: String, high: String, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(glyph = Glyph.ArrowDown, tint = colours.textSecondary, size = Sizes.iconMark)
            Text(text = low, style = type.body, colour = colours.textSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(glyph = Glyph.ArrowUp, tint = colours.textPrimary, size = Sizes.iconMark)
            Text(text = high, style = type.body, colour = colours.textPrimary)
        }
    }
}
