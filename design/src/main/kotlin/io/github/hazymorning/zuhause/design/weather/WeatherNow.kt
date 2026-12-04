package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The weather now, open on the page as Home's band has it: the [temperature] large, the [condition] under it, and the
 * condition's [glyph] with the day's [low] and [high] at the end. No box of its own colour.
 */
@Composable
public fun WeatherNow(
    temperature: String,
    glyph: Glyph,
    condition: String,
    low: String,
    high: String,
    modifier: Modifier = Modifier,
) {
    val colours = Zuhause.colours
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = temperature, style = Zuhause.type.display, colour = colours.textPrimary, maxLines = 1)
            Text(
                text = condition,
                style = Zuhause.type.body,
                colour = colours.textSecondary,
                maxLines = 1,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            GlyphIcon(glyph = glyph, tint = colours.textPrimary, size = Sizes.stateIcon)
            LowHigh(low = low, high = high)
        }
    }
}
