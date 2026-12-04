package io.github.hazymorning.zuhause.design.remote

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.floating
import kotlin.math.sqrt

/**
 * The remote's D-pad, as hardware has it: a flat ring, each quarter of it an arrow, and a raised OK disc in its middle;
 * Back stands at the far left and Home at the far right, level with the ring's top, as round keys like mute and play,
 * the ring a gap clear of them. The
 * ring grows with the width it is given. A finger that holds an arrow repeats it, and the ring's whole area is a
 * touchpad too, where a swipe sends an arrow ([touchpad]); a tap beside the ring sends nothing, and a touch on Back or
 * Home is theirs alone. [onKey] is told whether a key repeats one the same touch sent already.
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
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val ring = (maxWidth * Sizes.DPAD_SHARE).coerceIn(Sizes.dpadRing, Sizes.dpadRingMost)
        val disc = ring * Sizes.DPAD_OK_SHARE
        // Back and Home stand in the upper corners; the ring sits as far down as it takes to keep a gap from them.
        val button = Sizes.stepper
        val across = maxWidth / 2 - button / 2
        val clear = ring / 2 + Spacing.m + button / 2
        val down = if (clear > across) sqrt(clear.value * clear.value - across.value * across.value).dp else 0.dp
        val above = (down + button / 2 - ring / 2).coerceAtLeast(0.dp)
        Box(
            modifier =
            Modifier
                .padding(top = above)
                .fillMaxWidth()
                .height(ring)
                .touchpad(ring = ring, disc = disc, onKey = onKey, onPressed = { pressed = it }),
            contentAlignment = Alignment.Center,
        ) {
            Box(modifier = Modifier.size(ring).background(colours.surfaceOff, CircleShape)) {
                // Each arrow in the middle of the ring's band, between the disc and the ring's edge.
                val reach = (ring + disc) / 4
                for ((key, glyph) in arrows) {
                    Arrow(key = key, glyph = glyph, reach = reach, isPressed = pressed == key, press = press)
                }
                Disc(size = disc, isPressed = pressed == DpadKey.Ok, press = press)
            }
        }
        // Over the pad rather than in it, so that the pad never takes a touch on them for a swipe.
        for ((shoulder, glyph, corner) in shoulders) {
            RemoteKeyButton(
                glyph = glyph,
                description = stringResource(shoulder.label),
                onPress = { onKey(shoulder, false) },
                modifier = Modifier.align(corner),
            )
        }
    }
}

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
        GlyphIcon(glyph = glyph, tint = Zuhause.colours.textSecondary)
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
            .floating(CircleShape, colours.surfaceOn),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = stringResource(DpadKey.Ok.label), style = Zuhause.type.heading, colour = colours.textPrimary)
    }
}

// Back at the far left and Home at the far right, at the top.
private val shoulders =
    listOf(Triple(DpadKey.Back, Glyph.Back, Alignment.TopStart), Triple(DpadKey.Home, Glyph.Home, Alignment.TopEnd))

private val arrows =
    listOf(
        DpadKey.Up to Glyph.ChevronUp,
        DpadKey.Down to Glyph.ChevronDown,
        DpadKey.Left to Glyph.ChevronLeft,
        DpadKey.Right to Glyph.ChevronRight,
    )
