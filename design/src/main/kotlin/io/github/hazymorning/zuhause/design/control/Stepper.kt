package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A large [value] between round minus and plus buttons, right on the sheet, with [caption] under it, such as a
 * thermostat's target over what the room measures ("Now 20.6°"): the buttons around it say that it is what is set, so
 * [label] ("Target") is for TalkBack, which reads it before the value. Each step ticks.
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
    val haptics = rememberHaptics()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        StepButton(
            glyph = Glyph.Minus,
            description = stringResource(R.string.control_decrease),
            isEnabled = canDecrease,
        ) {
            haptics.tick()
            onDecrease()
        }
        Column(
            modifier =
            Modifier.weight(1f).semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                contentDescription = listOfNotNull(label, value, caption).joinToString(separator = ", ")
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = type.display,
                colour = colours.textPrimary,
                align = TextAlign.Center,
                maxLines = 1,
            )
            if (caption != null) {
                Text(
                    text = caption,
                    style = type.body,
                    colour = colours.textSecondary,
                    align = TextAlign.Center,
                    modifier = Modifier.padding(top = Spacing.xxs),
                )
            }
        }
        StepButton(
            glyph = Glyph.Plus,
            description = stringResource(R.string.control_increase),
            isEnabled = canIncrease,
        ) {
            haptics.tick()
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
        tone = RoundTone.Raised,
        size = Sizes.stepper,
        isEnabled = isEnabled,
    )
}
