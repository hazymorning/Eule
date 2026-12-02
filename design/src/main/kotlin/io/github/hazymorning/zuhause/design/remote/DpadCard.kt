package io.github.hazymorning.zuhause.design.remote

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
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raised
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The remote's D-pad: a matte ring with OK in its middle and arrows at its edges, then Back, Home and Menu. The ring's
 * area is a touchpad too: a swipe sends an arrow and a tap beside the keys OK, each felt as a tick.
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
    val tap = { press(DpadKey.Ok) }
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
                Arrow(key = DpadKey.Up, glyph = Glyph.ChevronUp, alignment = Alignment.TopCenter, press = press)
                Arrow(key = DpadKey.Down, glyph = Glyph.ChevronDown, alignment = Alignment.BottomCenter, press = press)
                Arrow(key = DpadKey.Left, glyph = Glyph.ChevronLeft, alignment = Alignment.CenterStart, press = press)
                Arrow(key = DpadKey.Right, glyph = Glyph.ChevronRight, alignment = Alignment.CenterEnd, press = press)
                val ok = stringResource(DpadKey.Ok.label)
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
                    Text(text = ok, style = Zuhause.type.key, colour = colours.ink)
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
private fun BoxScope.Arrow(key: DpadKey, glyph: Glyph, alignment: Alignment, press: (DpadKey) -> Unit) {
    val label = stringResource(key.label)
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
        GlyphIcon(glyph = glyph, tint = Zuhause.colours.inkMuted)
    }
}

private val okShadow =
    Shadow(
        radius = Sizes.okShadowRadius,
        color = FixedColours.thumbShadow,
        offset = DpOffset(x = 0.dp, y = Sizes.okShadowOffset),
    )
