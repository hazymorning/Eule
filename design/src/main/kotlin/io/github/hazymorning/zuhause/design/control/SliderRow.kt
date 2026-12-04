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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A slider with its value at the right and, before it, an optional [leadingGlyph] or [content] such as a play button,
 * as on a media card. [face] is the surface it lies on; while what it sets is idle (not [isActive]) the slider is grey.
 * A protected level explains the hold under the row after a short touch.
 */
@Composable
public fun SliderRow(
    level: CardLevel,
    description: String,
    modifier: Modifier = Modifier,
    leadingGlyph: Glyph? = null,
    size: SliderSize = SliderSize.Tile,
    face: Color = Zuhause.colours.surfaceOn,
    isActive: Boolean = true,
    content: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    var isHintShown by rememberHint()
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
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
                face = face,
                isProtected = level.isProtected,
                isActive = isActive,
                onShortTouch = { isHintShown = true },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = level.valueText,
                style = Zuhause.type.label,
                colour = colours.textSecondary,
                align = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.widthIn(min = Spacing.xxxl + Spacing.xs),
            )
        }
        if (isHintShown) {
            Text(
                text = stringResource(R.string.control_hold_volume),
                style = Zuhause.type.small,
                colour = colours.textPrimary,
                modifier = Modifier.padding(top = Spacing.s),
            )
        }
    }
}
