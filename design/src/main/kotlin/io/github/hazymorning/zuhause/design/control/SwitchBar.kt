package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.raised

/**
 * A setting that is on or off as a row on an active card: its [label], with [value] ("On") on a switch pill at the end
 * that is the accent while on. The whole row toggles it.
 */
@Composable
public fun SwitchBar(
    label: String,
    isOn: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    val fill by animateColorAsState(if (isOn) colours.accent else colours.controlRaised, Motion.state(), label = "fill")
    val ink by animateColorAsState(if (isOn) colours.onAccent else colours.ink, Motion.state(), label = "ink")
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .toggleable(value = isOn, interactionSource = null, indication = null, role = Role.Switch) { on ->
                haptics.toggle(on)
                onToggle(on)
            }
            .raised(RoundedCornerShape(concentric(Radii.card)))
            .padding(horizontal = Spacing.inset, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(text = label, style = Zuhause.type.body, colour = colours.ink, modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier.background(fill, CircleShape).padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            GlyphIcon(glyph = Glyph.Power, tint = ink, size = Sizes.iconMark)
            if (value != null) Text(text = value, style = Zuhause.type.label, colour = ink, maxLines = 1)
        }
    }
}
