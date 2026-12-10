package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The switch of what only switches, such as a socket or a lamp that cannot be dimmed, as the control of its sheet: a
 * bar as tall and as round as a slider ([Slider]), on the track while what it switches is off, and filled in the
 * slider's quiet tone of the accent while it is on, as a slider turned all the way up is; the fill sweeps across as it
 * switches. At its start the power glyph, in the accent while on, and the word of its state ([text]) in the first ink,
 * else both in the second. A tap anywhere on it switches ([onToggle]), with the switch's tick; TalkBack reads it as a
 * switch named [description]. While [isPending] a ring turns at its end; while not [isEnabled] it stands faded and
 * takes no touch.
 */
@Composable
public fun PowerBar(
    isOn: Boolean,
    onToggle: () -> Unit,
    text: String,
    description: String,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
    isEnabled: Boolean = true,
) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    val filled by animateFloatAsState(if (isOn) 1f else 0f, Motion.state(), label = "filled")
    val fill = sliderFill(colours.accent)
    val track = colours.track
    val ink by animateColorAsState(
        if (isOn) colours.textPrimary else colours.textSecondary,
        Motion.state(),
        label = "ink",
    )
    val glyphInk by animateColorAsState(
        if (isOn) colours.accent else colours.textSecondary,
        Motion.state(),
        label = "glyph",
    )
    val shape = rounded(Radii.control)
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.slider)
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .tappable(
                onTap = {
                    haptics.toggle(!isOn)
                    onToggle()
                },
                role = Role.Switch,
                isEnabled = isEnabled && !isPending,
            )
            .semantics {
                contentDescription = description
                toggleableState = ToggleableState(isOn)
            }
            .clip(shape)
            .drawBehind {
                drawRect(track)
                drawRect(fill, size = size.copy(width = size.width * filled))
            }
            .padding(horizontal = Spacing.inset, vertical = Spacing.item),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        GlyphIcon(glyph = Glyph.Power, tint = glyphInk, size = Sizes.icon)
        Text(text = text, style = Zuhause.type.body, colour = ink, modifier = Modifier.weight(1f))
        if (isPending) {
            Box(Modifier.size(Sizes.iconSmall).pendingRing(isPending = true, colour = ink, corner = Radii.mark))
        }
    }
}
