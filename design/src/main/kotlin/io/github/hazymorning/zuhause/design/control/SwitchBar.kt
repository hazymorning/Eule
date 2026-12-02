package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/** The wide on/off bar at the top of a sheet: "On · 72 %" filled with the accent, "Off" muted. */
@Composable
public fun SwitchBar(
    label: String,
    isOn: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
) {
    val colours = Zuhause.colours
    val haptics = LocalHapticFeedback.current
    val fill by animateColorAsState(if (isOn) colours.accent else colours.surfaceMuted, Motion.state(), label = "fill")
    val ink by animateColorAsState(if (isOn) colours.onAccent else colours.ink, Motion.state(), label = "ink")
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(color = fill, shape = RoundedCornerShape(Radii.block))
            .padding(horizontal = Spacing.sheetHead, vertical = Spacing.card)
            .toggleable(value = isOn, interactionSource = null, indication = null, role = Role.Switch) { on ->
                haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onToggle(on)
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
    ) {
        Text(text = label, style = Zuhause.type.block, colour = ink, modifier = Modifier.weight(1f))
        if (value != null) Text(text = value, style = Zuhause.type.block, colour = ink)
    }
}
