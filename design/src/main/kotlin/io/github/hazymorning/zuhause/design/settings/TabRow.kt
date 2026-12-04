package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.raised

/**
 * A tab of the bottom navigation as edit mode lists it, on a raised card of its own: the [glyph] it wears, its [name]
 * and the grip at its end, which says it can be moved. The list around it takes the touches: a tap on the row chooses
 * its glyph, a touch on the grip or a long press picks it up. A tab that keeps its place, Settings, says so ([fixed])
 * in the muted ink where the grip would be, as tall as the grip.
 */
@Composable
public fun TabRow(glyph: Glyph, name: String, modifier: Modifier = Modifier, fixed: String? = null) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch)
            .raised(RoundedCornerShape(concentric(Radii.card)))
            // The grip's own disc keeps it off the end; words there keep the start's margin.
            .padding(
                start = Spacing.inset,
                end = if (fixed != null) Spacing.inset else Spacing.m,
                top = Spacing.m,
                bottom = Spacing.m,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        GlyphIcon(glyph = glyph, tint = colours.textPrimary, size = Sizes.iconNavigation)
        Text(text = name, style = Zuhause.type.heading, colour = colours.textPrimary, modifier = Modifier.weight(1f))
        if (fixed != null) {
            Box(modifier = Modifier.heightIn(min = Sizes.button), contentAlignment = Alignment.Center) {
                Text(text = fixed, style = Zuhause.type.body, colour = colours.textSecondary)
            }
        } else {
            EditGrip(size = Sizes.button)
        }
    }
}
