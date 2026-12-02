package io.github.hazymorning.zuhause.design.remote

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raised
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlinx.coroutines.delay

/**
 * The remote's D-pad: a matte ring with OK in its middle and arrows at its edges, then Back, Home and Menu. The ring's
 * area is a touchpad too: a swipe sends an arrow and a tap beside the keys OK, each felt as a tick, and the key sent
 * lights for a moment.
 */
@Composable
public fun DpadCard(onKey: (DpadKey) -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val haptics = LocalHapticFeedback.current
    var lit by remember { mutableStateOf<DpadKey?>(null) }
    var lights by remember { mutableIntStateOf(0) }
    LaunchedEffect(lights) {
        delay(Motion.keyLit)
        lit = null
    }
    val light = { key: DpadKey ->
        lit = key
        lights++
    }
    val press = { key: DpadKey ->
        haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
        onKey(key)
    }
    val swipe = { key: DpadKey ->
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        light(key)
        onKey(key)
    }
    val tap = {
        light(DpadKey.Ok)
        press(DpadKey.Ok)
    }
    val shape = RoundedCornerShape(Radii.hero)
    Column(modifier = modifier.fillMaxWidth().raised(shape).clip(shape)) {
        Box(
            modifier = Modifier.fillMaxWidth().touchpad(onSwipe = swipe, onTap = tap).padding(Spacing.dpad),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                Modifier
                    .size(Sizes.dpadRing)
                    .background(colours.surfaceMuted, CircleShape)
                    .innerShadow(
                        CircleShape,
                        Shadow(
                            radius = Sizes.textShadowRadius,
                            color = colours.shadow,
                            offset = DpOffset(x = 0.dp, y = Sizes.hairline),
                        ),
                    ),
            ) {
                for ((key, glyph, alignment) in arrows) {
                    Arrow(key = key, glyph = glyph, alignment = alignment, isLit = lit == key, press = press)
                }
                val ok = stringResource(DpadKey.Ok.label)
                val okInk by animateColorAsState(
                    targetValue = if (lit == DpadKey.Ok) colours.accent else colours.ink,
                    animationSpec = Motion.state(),
                    label = "ok",
                )
                Box(
                    modifier =
                    Modifier
                        .align(Alignment.Center)
                        .size(Sizes.dpadOk)
                        .tappable(onTap = { press(DpadKey.Ok) })
                        .dropShadow(CircleShape, okShadow)
                        .background(colours.surface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = ok, style = Zuhause.type.key, colour = okInk)
                }
            }
        }
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .background(colours.divider)
                .padding(top = Sizes.hairline),
        ) {
            listOf(DpadKey.Back, DpadKey.Home, DpadKey.Menu).forEachIndexed { index, key ->
                if (index > 0) Box(Modifier.width(Sizes.hairline).fillMaxHeight().background(colours.divider))
                Box(
                    modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.dpadFooter)
                        .background(colours.surface)
                        .tappable(onTap = { press(key) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(key.label),
                        style = Zuhause.type.value,
                        colour = colours.ink,
                        align = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.Arrow(key: DpadKey, glyph: Glyph, alignment: Alignment, isLit: Boolean, press: (DpadKey) -> Unit) {
    val label = stringResource(key.label)
    val colours = Zuhause.colours
    val tint by animateColorAsState(
        targetValue = if (isLit) colours.accent else colours.inkMuted,
        animationSpec = Motion.state(),
        label = "arrow",
    )
    Box(
        modifier =
        Modifier
            .align(alignment)
            .padding(Spacing.dpadArrow)
            .size(Sizes.touch)
            .semantics { contentDescription = label }
            .tappable(onTap = { press(key) }),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = glyph, tint = tint)
    }
}

private val arrows =
    listOf(
        Triple(DpadKey.Up, Glyph.ChevronUp, Alignment.TopCenter),
        Triple(DpadKey.Down, Glyph.ChevronDown, Alignment.BottomCenter),
        Triple(DpadKey.Left, Glyph.ChevronLeft, Alignment.CenterStart),
        Triple(DpadKey.Right, Glyph.ChevronRight, Alignment.CenterEnd),
    )

private val okShadow =
    Shadow(
        radius = Sizes.okShadowRadius,
        color = FixedColours.thumbShadow,
        offset = DpOffset(x = 0.dp, y = Sizes.okShadowOffset),
    )
