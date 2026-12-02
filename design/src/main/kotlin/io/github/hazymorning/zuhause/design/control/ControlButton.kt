package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A button of a card's controls, as Home Assistant's tile card has them: its [glyph] on the well, as tall as a
 * slider's bar and as round at the corners; [description] names it for TalkBack. Each tap ticks.
 */
@Composable
public fun ControlButton(
    glyph: Glyph,
    description: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    val colours = Zuhause.colours
    val haptics = LocalHapticFeedback.current
    val tap = {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onTap()
    }
    Box(
        modifier =
        modifier
            .height(Sizes.slider)
            .tappable(onTap = tap, isEnabled = isEnabled)
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .background(color = colours.iconWell, shape = RoundedCornerShape(Radii.segment))
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = glyph, tint = colours.ink, size = Sizes.icon)
    }
}
