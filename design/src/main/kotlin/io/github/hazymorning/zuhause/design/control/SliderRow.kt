package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A slider with its value at the right and, before it, an optional [leadingGlyph] or [content] such
 * as a play button, as on the media and room light cards. A [isProtected] row explains the hold
 * under itself after a short touch.
 */
@Composable
public fun SliderRow(
    level: CardLevel,
    description: String,
    modifier: Modifier = Modifier,
    leadingGlyph: Glyph? = null,
    isProtected: Boolean = false,
    trackHeight: Dp = Sizes.track,
    content: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    var isHintShown by rememberHint()
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
        ) {
            if (leadingGlyph != null) GlyphIcon(glyph = leadingGlyph, tint = colours.inkMuted, size = Sizes.iconSmall)
            content?.invoke()
            Slider(
                value = level.value,
                onValueChange = level.onChange,
                description = description,
                valueText = level.valueText,
                onValueChangeFinished = level.onChangeFinished,
                trackHeight = trackHeight,
                isProtected = isProtected,
                onShortTouch = { isHintShown = true },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = level.valueText,
                style = Zuhause.type.sliderValue,
                colour = colours.inkMuted,
                align = TextAlign.End,
                modifier = Modifier.widthIn(min = Sizes.sliderValue),
            )
        }
        if (isHintShown) {
            Text(
                text = stringResource(R.string.control_hold_volume),
                style = Zuhause.type.hint,
                colour = colours.accent,
                modifier = Modifier.padding(top = Spacing.buttons),
            )
        }
    }
}
