package io.github.hazymorning.zuhause.design.remote

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.control.ActionKeys
import io.github.hazymorning.zuhause.design.control.KeyAction
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.floating

/**
 * The remote's D-pad, as hardware has it: a ring sunk into the canvas, each quarter of it an arrow, and a raised OK
 * disc in its middle, then Back, Home and Menu as keys. The ring grows with the width it is given. A finger that holds
 * an arrow repeats it, and the ring's whole area is a touchpad too, where a swipe sends an arrow ([touchpad]); a tap
 * beside the ring sends nothing. [onKey] is told whether a key repeats one the same touch sent already.
 */
@Composable
public fun DpadCard(onKey: (key: DpadKey, isRepeat: Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val haptics = LocalHapticFeedback.current
    val press = { key: DpadKey ->
        haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
        onKey(key, false)
    }
    var pressed by remember { mutableStateOf<DpadKey?>(null) }
    val edge = sunk(colours.shadow.copy(alpha = if (colours.isDark) 0.5f else 0.06f))
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xxl)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val ring = (maxWidth * Sizes.DPAD_SHARE).coerceIn(Sizes.dpadRing, Sizes.dpadRingMost)
            val disc = ring * Sizes.DPAD_OK_SHARE
            Box(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .height(ring)
                    .touchpad(ring = ring, disc = disc, onKey = onKey, onPressed = { pressed = it }),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                    Modifier
                        .size(ring)
                        .background(colours.surfacePassive, CircleShape)
                        .innerShadow(CircleShape, edge),
                ) {
                    // Each arrow in the middle of the ring's band, between the disc and the ring's edge.
                    val reach = (ring + disc) / 4
                    for ((key, glyph) in arrows) {
                        Arrow(key = key, glyph = glyph, reach = reach, isPressed = pressed == key, press = press)
                    }
                    Disc(size = disc, isPressed = pressed == DpadKey.Ok, press = press)
                }
            }
        }
        ActionKeys(
            actions =
            listOf(DpadKey.Back to Glyph.ChevronLeft, DpadKey.Home to Glyph.Home, DpadKey.Menu to Glyph.Menu)
                .map { (key, glyph) -> KeyAction(glyph = glyph, label = stringResource(key.label)) { press(key) } },
        )
    }
}

// The ring's sunken edge: a soft shadow cast inward from its top.
private fun sunk(colour: Color): Shadow =
    Shadow(radius = Spacing.s, color = colour, offset = DpOffset(x = 0.dp, y = Spacing.xxs))

// An arrow's sign, [reach] from the ring's middle. The touchpad takes its touches; a screen reader presses it here.
@Composable
private fun BoxScope.Arrow(key: DpadKey, glyph: Glyph, reach: Dp, isPressed: Boolean, press: (DpadKey) -> Unit) {
    val label = stringResource(key.label)
    val shown by animateFloatAsState(if (isPressed) Motion.pressDim else 1f, Motion.dim(), label = "press")
    val (x, y) =
        when (key) {
            DpadKey.Up -> 0.dp to -reach
            DpadKey.Down -> 0.dp to reach
            DpadKey.Left -> -reach to 0.dp
            else -> reach to 0.dp
        }
    Box(
        modifier =
        Modifier
            .align(Alignment.Center)
            .offset(x = x, y = y)
            .size(Sizes.touch)
            .semantics {
                contentDescription = label
                role = Role.Button
                onClick {
                    press(key)
                    true
                }
            }
            .graphicsLayer { alpha = shown },
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = glyph, tint = Zuhause.colours.inkSecondary)
    }
}

// The raised OK disc in the ring's middle, [size] across.
@Composable
private fun BoxScope.Disc(size: Dp, isPressed: Boolean, press: (DpadKey) -> Unit) {
    val colours = Zuhause.colours
    val shown by animateFloatAsState(if (isPressed) Motion.pressDim else 1f, Motion.dim(), label = "press")
    Box(
        modifier =
        Modifier
            .align(Alignment.Center)
            .size(size)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick {
                    press(DpadKey.Ok)
                    true
                }
            }
            .graphicsLayer { alpha = shown }
            .floating(CircleShape, colours.surfaceActive),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = stringResource(DpadKey.Ok.label), style = Zuhause.type.heading, colour = colours.ink)
    }
}

private val arrows =
    listOf(
        DpadKey.Up to Glyph.ChevronUp,
        DpadKey.Down to Glyph.ChevronDown,
        DpadKey.Left to Glyph.ChevronLeft,
        DpadKey.Right to Glyph.ChevronRight,
    )
