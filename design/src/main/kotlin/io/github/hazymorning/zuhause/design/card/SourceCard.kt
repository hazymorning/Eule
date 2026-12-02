package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.tappable

/** An input of a TV or receiver, two to a row; the current one is raised, in the accent, with a check. */
@Composable
public fun SourceCard(name: String, isSelected: Boolean, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(Radii.source)
    val raise by animateFloatAsState(if (isSelected) 1f else 0f, Motion.state(), label = "raise")
    val face by animateColorAsState(
        if (isSelected) colours.surface else colours.surfaceMuted,
        Motion.state(),
        label = "face",
    )
    val ink by animateColorAsState(if (isSelected) colours.accent else colours.ink, Motion.state(), label = "ink")
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .semantics { selected = isSelected }
            .tappable(onTap = onTap, role = Role.RadioButton)
            .raisedBy(raise, face, shape)
            .padding(horizontal = Spacing.card, vertical = Spacing.cardCompact),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
    ) {
        Text(
            text = name,
            style = Zuhause.type.name,
            colour = ink,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        if (isSelected) GlyphIcon(glyph = Glyph.Check, tint = colours.accent, size = Sizes.iconSmall)
    }
}
