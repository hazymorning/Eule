package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A slider with, before it, an optional [leadingGlyph] or [content] such as a play button, and its value at the right
 * where [isValueShown]: a card shows its value in its own words instead, and its slider across its whole width. While
 * what it sets is idle (not [isActive]) the slider is quiet. A protected level explains the hold under the row after a
 * short touch.
 */
@Composable
public fun SliderRow(
    level: CardLevel,
    description: String,
    modifier: Modifier = Modifier,
    leadingGlyph: Glyph? = null,
    size: SliderSize = SliderSize.Tile,
    isActive: Boolean = true,
    isValueShown: Boolean = true,
    content: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    var isHintShown by rememberHint()
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.item),
        ) {
            if (leadingGlyph != null) GlyphIcon(glyph = leadingGlyph, tint = colours.textSecondary, size = Sizes.iconMark)
            content?.invoke()
            Slider(
                value = level.value,
                onValueChange = level.onChange,
                description = description,
                valueText = level.valueText,
                onValueChangeFinished = level.onChangeFinished,
                proportions = size,
                isProtected = level.isProtected,
                isActive = isActive,
                onShortTouch = { isHintShown = true },
                modifier = Modifier.weight(1f),
            )
            if (isValueShown) {
                Text(
                    text = level.valueText,
                    style = Zuhause.type.label,
                    colour = colours.textSecondary,
                    align = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.widthIn(min = sliderValueWidth()),
                )
            }
        }
        if (isHintShown) {
            Text(
                text = stringResource(R.string.control_hold_volume),
                style = Zuhause.type.label,
                colour = colours.textPrimary,
                modifier = Modifier.padding(top = Spacing.related),
            )
        }
    }
}

/**
 * The room a slider's value has at its end, in every row of a slider and its value: that of the widest value, a full
 * hundred per cent, in the label's style at the phone's font scale. So the sliders of a screen are as long as each
 * other, and none changes its length under the finger as its value gains or loses a digit.
 */
@Composable
internal fun sliderValueWidth(): Dp {
    val style = Zuhause.type.label
    val density = LocalDensity.current
    val locale = LocalConfiguration.current.locales[0]
    val measurer = rememberTextMeasurer(cacheSize = 0)
    return remember(style, density, locale, measurer) {
        val widest = measurer.measure(text = Formats.percentage(FULL, locale), style = style, maxLines = 1)
        with(density) { widest.size.width.toDp() }
    }
}

private const val FULL = 100
