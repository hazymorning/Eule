package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * An input of a TV or receiver, two to a row: flat and grey while it is not chosen; raised, in ink and with a check in
 * the accent while it is, as everything that is on.
 */
@Composable
public fun SourceCard(name: String, isSelected: Boolean, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val raise by animateFloatAsState(if (isSelected) 1f else 0f, Motion.state(), label = "raise")
    val face by animateColorAsState(
        if (isSelected) colours.surfaceOn else Zuhause.controlFace,
        Motion.state(),
        label = "face",
    )
    val ink by animateColorAsState(
        if (isSelected) colours.textPrimary else colours.textSecondary,
        Motion.state(),
        label = "ink",
    )
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.control)
            .semantics { selected = isSelected }
            .tappable(onTap = onTap, role = Role.RadioButton)
            .raisedBy(raise = raise, face = face, shape = rounded(Radii.control))
            .padding(horizontal = Spacing.inset, vertical = Spacing.row),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.related),
    ) {
        Text(
            text = name,
            style = Zuhause.type.body,
            colour = ink,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        if (isSelected) GlyphIcon(glyph = Glyph.Check, tint = colours.accent, size = Sizes.iconSmall)
    }
}

/**
 * An input or an app of a TV on a tile of the remote's grid, in the row of them that scrolls sideways: its [name] in
 * the middle, on two lines at most, which the tile is always tall enough for at the phone's font scale; flat and grey
 * while it is not chosen, raised and in ink while it is, as everything that is on.
 */
@Composable
public fun SourceTile(name: String, isSelected: Boolean, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val raise by animateFloatAsState(if (isSelected) 1f else 0f, Motion.state(), label = "raise")
    val face by animateColorAsState(
        if (isSelected) colours.surfaceOn else Zuhause.controlFace,
        Motion.state(),
        label = "face",
    )
    val ink by animateColorAsState(
        if (isSelected) colours.textPrimary else colours.textSecondary,
        Motion.state(),
        label = "ink",
    )
    Box(
        modifier =
        modifier
            .heightIn(min = twoLines(Zuhause.type.body) + Spacing.line * 2)
            .semantics { selected = isSelected }
            .tappable(onTap = onTap, role = Role.RadioButton)
            .raisedBy(raise = raise, face = face, shape = rounded(Radii.control))
            .padding(horizontal = Spacing.related, vertical = Spacing.line),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = name, style = Zuhause.type.body, colour = ink, maxLines = 2, align = TextAlign.Center)
    }
}

// The height of two lines in [style] at the phone's font scale.
@Composable
private fun twoLines(style: TextStyle): Dp {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    return remember(style, density, measurer) {
        with(density) { measurer.measure(text = TWO_LINES, style = style, maxLines = 2).size.height.toDp() }
    }
}

// Two lines to measure: their height is their style's, whatever they say.
private const val TWO_LINES = "A\nA"
