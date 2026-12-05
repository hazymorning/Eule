package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
 * A setting that is on or off as a row: on the page a card of its own, on a sheet ([Zuhause.isOnSurface]) right on it,
 * as a sheet's rows are; its [label], and at the end a round mark, which holds a check on the accent while the setting
 * is on and lies empty while it is off. No word stands beside it that could be read as what a tap would do rather than
 * what is. The whole row toggles it.
 */
@Composable
public fun SwitchBar(label: String, isOn: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    val off = colours.controlOnSurface
    val fill by animateColorAsState(if (isOn) colours.accent else off, Motion.state(), label = "fill")
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .toggleable(value = isOn, interactionSource = null, indication = null, role = Role.Checkbox) { on ->
                haptics.toggle(on)
                onToggle(on)
            }
            .then(
                if (Zuhause.isOnSurface) {
                    Modifier
                } else {
                    Modifier.raised(RoundedCornerShape(concentric(Radii.card))).padding(horizontal = Spacing.inset)
                },
            )
            .padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(text = label, style = Zuhause.type.body, colour = colours.textPrimary, modifier = Modifier.weight(1f))
        Box(modifier = Modifier.size(Sizes.switchMark).background(fill, CircleShape), contentAlignment = Alignment.Center) {
            Crossfade(targetState = isOn, animationSpec = Motion.fade(), label = "mark") { shown ->
                if (shown) GlyphIcon(glyph = Glyph.Check, tint = colours.onAccent, size = Sizes.iconSmall)
            }
        }
    }
}
