package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.settings.LocalIsInGroup
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.block

/**
 * A setting that is on or off as a row: on the page a card of its own, on a sheet ([Zuhause.isOnSurface]) and in a
 * group ([SettingsGroup]) right on its face, as the rows there are; its [label], over one quiet [detail] where it has
 * one, and at the end a mark, which holds a check on the accent while the setting is on and lies empty while it is off.
 * No word stands beside it that could be read as what a tap would do rather than what is. The whole row toggles it;
 * [lead] is what stands first in it, such as the glyph of a place, and takes its own taps. A row that is not
 * [isEnabled] recedes and takes no tap, such as a place to add while the menu is full.
 */
@Composable
public fun SwitchBar(
    label: String,
    isOn: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    isEnabled: Boolean = true,
    lead: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    val off = Zuhause.controlFace
    val fill by animateColorAsState(if (isOn) colours.accent else off, Motion.state(), label = "fill")
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .toggleable(
                value = isOn,
                interactionSource = null,
                indication = null,
                enabled = isEnabled,
                role = Role.Checkbox,
            ) { on ->
                haptics.toggle(on)
                onToggle(on)
            }
            .then(
                if (Zuhause.isOnSurface || LocalIsInGroup.current) {
                    Modifier
                } else {
                    Modifier.block(RoundedCornerShape(Zuhause.blockCorner)).padding(horizontal = Spacing.inset)
                },
            )
            .padding(vertical = Spacing.row),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        lead?.invoke()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
            Text(text = label, style = Zuhause.type.body, colour = colours.textPrimary)
            if (detail != null) Text(text = detail, style = Zuhause.type.label, colour = colours.textSecondary)
        }
        Box(
            modifier = Modifier.size(Sizes.switchMark).background(fill, RoundedCornerShape(Radii.control)),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = isOn, animationSpec = Motion.fade(), label = "mark") { shown ->
                if (shown) GlyphIcon(glyph = Glyph.Check, tint = colours.onAccent, size = Sizes.iconSmall)
            }
        }
    }
}
