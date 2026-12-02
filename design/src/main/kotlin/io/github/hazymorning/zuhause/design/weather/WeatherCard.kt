package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.cardShadow
import io.github.hazymorning.zuhause.design.theme.tappable
import io.github.hazymorning.zuhause.design.theme.weatherGradient

/**
 * Today's weather on two lines that align: [temperature] and the condition's [glyph], then the
 * [condition] and the day's [low] and [high]. A tap opens the forecast; [onTap] null makes it the
 * head of the weather sheet.
 */
@Composable
public fun WeatherCard(
    temperature: String,
    glyph: Glyph,
    condition: String,
    low: String,
    high: String,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val shape = RoundedCornerShape(Radii.card)
    val action = if (onTap != null) Modifier.tappable(onTap = onTap) else Modifier.semantics(mergeDescendants = true) {}
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .then(action)
            .dropShadow(shape, cardShadow(colours))
            .background(weatherGradient(colours), shape)
            .border(Sizes.hairline, colours.rim, shape)
            .padding(horizontal = Spacing.page, vertical = Spacing.weatherCard),
        verticalArrangement = Arrangement.spacedBy(Spacing.weatherRow),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = temperature, style = type.temperature, colour = colours.ink, modifier = Modifier.weight(1f))
            GlyphIcon(glyph = glyph, tint = colours.ink, size = Sizes.iconWeather)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
        ) {
            Text(text = condition, style = type.label, colour = colours.inkMuted, modifier = Modifier.weight(1f))
            LowHigh(low = low, high = high)
        }
    }
}

/** "↓ 9°  ↑ 17°": the low muted, the high in ink. */
@Composable
internal fun LowHigh(low: String, high: String, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(glyph = Glyph.ArrowDown, tint = colours.inkMuted, size = Sizes.iconArrow)
            Text(text = low, style = type.label, colour = colours.inkMuted)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(glyph = Glyph.ArrowUp, tint = colours.ink, size = Sizes.iconArrow)
            Text(text = high, style = type.value, colour = colours.ink)
        }
    }
}
