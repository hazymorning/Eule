package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raised

/**
 * The top of a sheet for something that switches: on an active block, what it shows ([label], "Status and
 * brightness") over its [value] in large type ("11 %", "Off"), and an explicit switch at the end that says what it is
 * now ([switchLabel], "On"), in the accent while on and a neutral grey while off. [content], such as the brightness,
 * lies under them.
 */
@Composable
public fun PowerBlock(
    label: String,
    value: String,
    isOn: Boolean,
    switchLabel: String,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    content: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    val fill by animateColorAsState(if (isOn) colours.accent else colours.control, Motion.state(), label = "fill")
    val ink by animateColorAsState(if (isOn) colours.onAccent else colours.inkSecondary, Motion.state(), label = "ink")
    Column(modifier = modifier.fillMaxWidth().raised(RoundedCornerShape(Radii.card)).padding(Spacing.inset)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = Zuhause.type.label, colour = colours.inkTertiary, maxLines = 1)
                Crossfade(
                    targetState = value,
                    animationSpec = Motion.fade(),
                    modifier = Modifier.padding(top = Spacing.xs).semantics { liveRegion = LiveRegionMode.Polite },
                    label = "value",
                ) { shown ->
                    Text(text = shown, style = Zuhause.type.display, colour = colours.ink, maxLines = 1)
                }
            }
            Row(
                modifier =
                Modifier
                    .heightIn(min = Sizes.button)
                    .toggleable(
                        value = isOn,
                        enabled = isEnabled,
                        interactionSource = null,
                        indication = null,
                        role = Role.Switch,
                    ) { on ->
                        haptics.toggle(on)
                        onToggle(on)
                    }
                    .background(fill, CircleShape)
                    .padding(horizontal = Spacing.l, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                GlyphIcon(glyph = Glyph.Power, tint = ink, size = Sizes.iconMark)
                Text(text = switchLabel, style = Zuhause.type.label, colour = ink, maxLines = 1)
            }
        }
        if (content != null) Column(modifier = Modifier.padding(top = Spacing.l)) { content() }
    }
}
