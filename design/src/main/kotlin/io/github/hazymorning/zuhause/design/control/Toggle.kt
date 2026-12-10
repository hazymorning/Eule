package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.util.lerp
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A switch, as the phone's own: a pill ([Sizes.toggleWidth] by [Sizes.toggleHeight]) with its knob at the end it
 * stands at. On, the pill takes the accent and the larger knob the accent's ink, at its end; off, the pill is only a
 * ring ([Sizes.toggleRing]) around what it stands on, with no face of its own, and the smaller knob at its start, both
 * in the second ink, so that it tells its state by its shape and colour as much as by where its knob stands. A tap
 * turns it over ([onToggle]), and its touch is the whole of a key around it. A ring turns around it while the home has
 * not confirmed ([isPending]). TalkBack reads it as a switch, by [description].
 */
@Composable
public fun Toggle(
    isOn: Boolean,
    onToggle: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
    isEnabled: Boolean = true,
) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    val track by animateColorAsState(
        if (isOn) colours.accent else colours.accent.copy(alpha = 0f),
        Motion.state(),
        label = "track",
    )
    val ring by animateColorAsState(
        if (isOn) colours.accent else colours.textSecondary,
        Motion.state(),
        label = "ring",
    )
    val knob by animateColorAsState(
        if (isOn) colours.onAccent else colours.textSecondary,
        Motion.state(),
        label = "knob",
    )
    val at by animateFloatAsState(if (isOn) 1f else 0f, Motion.state(), label = "at")
    Box(
        modifier =
        modifier
            .sizeIn(minWidth = Sizes.touch, minHeight = Sizes.touch)
            .tappable(
                onTap = {
                    haptics.toggle(!isOn)
                    onToggle()
                },
                role = Role.Switch,
                isEnabled = isEnabled,
            )
            .semantics {
                contentDescription = description
                toggleableState = ToggleableState(isOn)
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .size(width = Sizes.toggleWidth, height = Sizes.toggleHeight)
                .pendingRing(isPending = isPending, colour = colours.textSecondary, corner = Sizes.toggleHeight / 2)
                .alpha(if (isEnabled) 1f else Alphas.disabled),
        ) {
            val middle = size.height / 2
            val width = Sizes.toggleRing.toPx()
            drawRoundRect(color = track, cornerRadius = CornerRadius(middle))
            drawRoundRect(
                color = ring,
                topLeft = Offset(x = width / 2, y = width / 2),
                size = Size(width = size.width - width, height = size.height - width),
                cornerRadius = CornerRadius(middle - width / 2),
                style = Stroke(width = width),
            )
            val radius = lerp(Sizes.toggleKnobOff.toPx(), Sizes.toggleKnobOn.toPx(), at) / 2
            val centre = lerp(middle, size.width - middle, at)
            drawCircle(color = knob, radius = radius, center = Offset(x = centre, y = middle))
        }
    }
}
