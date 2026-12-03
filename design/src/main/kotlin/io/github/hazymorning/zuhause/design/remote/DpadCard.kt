package io.github.hazymorning.zuhause.design.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.control.ActionKey
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.floating
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The remote's D-pad, as hardware has it: a ring sunk into the canvas with arrows at its edges and a raised OK disc in
 * its middle, then Back, Home and Menu as keys. The ring's area is a touchpad too: a swipe sends an arrow and a tap
 * beside the keys OK, each felt as a tick.
 */
@Composable
public fun DpadCard(onKey: (DpadKey) -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val haptics = LocalHapticFeedback.current
    val press = { key: DpadKey ->
        haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
        onKey(key)
    }
    val swipe = { key: DpadKey ->
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onKey(key)
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xxl)) {
        Box(
            modifier = Modifier.fillMaxWidth().touchpad(onSwipe = swipe, onTap = { press(DpadKey.Ok) }),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                Modifier
                    .size(Sizes.dpadRing)
                    .background(colours.surfacePassive, CircleShape)
                    .innerShadow(CircleShape, sunk(colours.shadow.copy(alpha = if (colours.isDark) 0.5f else 0.06f))),
            ) {
                Arrow(key = DpadKey.Up, glyph = Glyph.ChevronUp, alignment = Alignment.TopCenter, press = press)
                Arrow(key = DpadKey.Down, glyph = Glyph.ChevronDown, alignment = Alignment.BottomCenter, press = press)
                Arrow(key = DpadKey.Left, glyph = Glyph.ChevronLeft, alignment = Alignment.CenterStart, press = press)
                Arrow(key = DpadKey.Right, glyph = Glyph.ChevronRight, alignment = Alignment.CenterEnd, press = press)
                Box(
                    modifier =
                    Modifier
                        .align(Alignment.Center)
                        .size(Sizes.dpadOk)
                        .tappable(onTap = { press(DpadKey.Ok) })
                        .floating(CircleShape, colours.surfaceActive),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = stringResource(DpadKey.Ok.label), style = Zuhause.type.section, colour = colours.ink)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            listOf(DpadKey.Back to Glyph.ChevronLeft, DpadKey.Home to Glyph.Home, DpadKey.Menu to Glyph.Menu)
                .forEach { (key, glyph) ->
                    ActionKey(
                        glyph = glyph,
                        label = stringResource(key.label),
                        onTap = { press(key) },
                        modifier = Modifier.weight(1f),
                    )
                }
        }
    }
}


// The ring's sunken edge: a soft shadow cast inward from its top.
private fun sunk(colour: Color): Shadow =
    Shadow(radius = Spacing.s, color = colour, offset = DpOffset(x = 0.dp, y = Spacing.xxs))

@Composable
private fun BoxScope.Arrow(key: DpadKey, glyph: Glyph, alignment: Alignment, press: (DpadKey) -> Unit) {
    val label = stringResource(key.label)
    Box(
        modifier =
        Modifier
            .align(alignment)
            .padding(Spacing.xs)
            .size(Sizes.touch)
            .semantics { contentDescription = label }
            .tappable(onTap = { press(key) }),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = glyph, tint = Zuhause.colours.inkSecondary)
    }
}
