package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
 * What a sheet's control is set to, between round minus and plus buttons, right on the sheet: the [value], as large as
 * the sheet's title, over the word for what it is ([label], "Target"), so that it does not read as the state the
 * sheet's head tells, such as a thermostat's target under the temperature its room has. Each step ticks.
 */
@Composable
public fun Stepper(
    label: String,
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    canDecrease: Boolean = true,
    canIncrease: Boolean = true,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val haptics = rememberHaptics()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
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
                contentDescription = listOf(label, value).joinToString(separator = ", ")
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = type.headline,
                colour = colours.textPrimary,
                align = TextAlign.Center,
                maxLines = 1,
            )
            Text(text = label, style = type.label, colour = colours.textSecondary, align = TextAlign.Center)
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
