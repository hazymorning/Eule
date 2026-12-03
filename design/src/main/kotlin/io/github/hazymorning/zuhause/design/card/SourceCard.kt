package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * An input of a TV or receiver, two to a row: quiet while it is not chosen, inverted in ink with a check while it is,
 * so the current input is the one with the most contrast, never the least.
 */
@Composable
public fun SourceCard(name: String, isSelected: Boolean, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val face by animateColorAsState(if (isSelected) colours.ink else colours.fill, Motion.state(), label = "face")
    val ink by animateColorAsState(if (isSelected) colours.canvas else colours.inkSecondary, Motion.state(), label = "ink")
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.key)
            .semantics { selected = isSelected }
            .tappable(onTap = onTap, role = Role.RadioButton)
            .background(face, RoundedCornerShape(Radii.key))
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(
            text = name,
            style = if (isSelected) Zuhause.type.key else Zuhause.type.chip,
            colour = ink,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        if (isSelected) GlyphIcon(glyph = Glyph.Check, tint = ink, size = Sizes.iconMark)
    }
}
