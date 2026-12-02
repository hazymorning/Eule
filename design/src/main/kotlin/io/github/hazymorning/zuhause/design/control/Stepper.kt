package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A large [value] between round minus and plus buttons, its [label] above and [caption] below,
 * such as a thermostat's target and the current temperature. Each step ticks.
 */
@Composable
public fun Stepper(
    label: String,
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    caption: String? = null,
    canDecrease: Boolean = true,
    canIncrease: Boolean = true,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val haptics = LocalHapticFeedback.current
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(color = colours.surfaceMuted, shape = RoundedCornerShape(Radii.card))
            .padding(Spacing.card),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
    ) {
        StepButton(
            glyph = Glyph.Minus,
            description = stringResource(R.string.control_decrease),
            isEnabled = canDecrease,
        ) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onDecrease()
        }
        Column(
            modifier = Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = label, style = type.small, colour = colours.inkMuted, align = TextAlign.Center)
            Text(text = value, style = type.target, colour = colours.ink, align = TextAlign.Center, maxLines = 1)
            if (caption != null) {
                Text(
                    text = caption,
                    style = type.small,
                    colour = colours.inkMuted,
                    align = TextAlign.Center,
                )
            }
        }
        StepButton(
            glyph = Glyph.Plus,
            description = stringResource(R.string.control_increase),
            isEnabled = canIncrease,
        ) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onIncrease()
        }
    }
}

@Composable
private fun StepButton(glyph: Glyph, description: String, isEnabled: Boolean, onTap: () -> Unit) {
    RoundButton(
        glyph = glyph,
        description = description,
        onTap = onTap,
        tone = RoundTone.Surface,
        size = Sizes.stepper,
        isEnabled = isEnabled,
    )
}
