package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A key that does something, its [glyph] and [label] side by side on a quiet face as wide as it is given: the
 * remote's Back, Home and Menu, a blind's Open, Stop and Close. Every key of a row looks alike, since each acts; a
 * choice between options is [Tabs] instead. The label wraps rather than shrinks.
 */
@Composable
public fun ActionKey(
    glyph: Glyph,
    label: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .heightIn(min = Sizes.key)
            .tappable(onTap = onTap, isEnabled = isEnabled)
            .background(colours.fill, RoundedCornerShape(Radii.key))
            .padding(horizontal = Spacing.s, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs + Spacing.xxs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(glyph = glyph, tint = colours.ink, size = Sizes.iconSmall)
        Text(text = label, style = Zuhause.type.label, colour = colours.ink, align = TextAlign.Center)
    }
}
