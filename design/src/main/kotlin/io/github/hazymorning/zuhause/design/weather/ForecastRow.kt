package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.design.theme.hairline

/**
 * One day of the forecast: its name, strong for today, its low and high, a hairline under all but the last. The last
 * keeps no air under it and ends on its words' baseline, so a list of days ends where its last day's letters do.
 */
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
            .then(if (isLast) Modifier.endingOnWords() else Modifier.hairline(colours.hairline, isTop = false))
            .padding(top = Spacing.s, bottom = if (isLast) 0.dp else Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = day,
            style = if (isToday) type.heading else type.body,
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
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(glyph = Glyph.ArrowDown, tint = colours.textSecondary, size = Sizes.iconMark)
            Text(text = low, style = type.label, colour = colours.textSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(glyph = Glyph.ArrowUp, tint = colours.textPrimary, size = Sizes.iconMark)
            Text(text = high, style = type.label, colour = colours.textPrimary)
        }
    }
}
