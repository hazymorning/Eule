package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.RoundShape
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endOfControl

/**
 * A value that keys step, such as a thermostat's target: the [value] in the middle, in a title's words, as no word on a
 * sheet is larger than its title, the minus on a round key at its start and the plus on one at its end, each as wide as
 * every control is tall ([Sizes.control]) and on a control's face, the row across the width and as tall as a control. A
 * finger that holds a key repeats it, as [onDown] and [onUp] are. A key that can go no further ([canDown], [canUp])
 * fades and takes no touch; while not [isEnabled] neither takes one. A screen reader says [name] and the value, and
 * again as it changes.
 */
@Composable
public fun Stepper(
    name: String,
    value: String,
    onDown: () -> Unit,
    onUp: () -> Unit,
    modifier: Modifier = Modifier,
    canDown: Boolean = true,
    canUp: Boolean = true,
    isEnabled: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth().endOfControl(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        StepKey(
            glyph = Glyph.Minus,
            description = stringResource(R.string.control_decrease),
            onPress = onDown,
            isEnabled = isEnabled && canDown,
        )
        Text(
            text = value,
            style = Zuhause.type.title,
            colour = Zuhause.colours.textPrimary,
            align = TextAlign.Center,
            maxLines = 1,
            fits = true,
            modifier =
            Modifier
                .weight(1f)
                .clearAndSetSemantics {
                    contentDescription = "$name $value"
                    liveRegion = LiveRegionMode.Polite
                },
        )
        StepKey(
            glyph = Glyph.Plus,
            description = stringResource(R.string.control_increase),
            onPress = onUp,
            isEnabled = isEnabled && canUp,
        )
    }
}

// One of a stepper's keys: its glyph on a round face of a control, which dims while a finger holds it.
@Composable
private fun StepKey(glyph: Glyph, description: String, onPress: () -> Unit, isEnabled: Boolean) {
    var isPressed by remember { mutableStateOf(false) }
    val shown by animateFloatAsState(
        targetValue = if (!isEnabled) Alphas.disabled else if (isPressed) Motion.pressDim else 1f,
        animationSpec = Motion.dim(),
        label = "press",
    )
    val press =
        if (isEnabled) {
            Modifier.repeatingKey(description = description, onPress = { onPress() }, onPressed = { isPressed = it })
        } else {
            Modifier.semantics {
                contentDescription = description
                role = Role.Button
                disabled()
            }
        }
    Box(
        modifier =
        Modifier
            .size(Sizes.control)
            .then(press)
            .graphicsLayer { alpha = shown }
            .background(Zuhause.controlFace, RoundShape),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = glyph, tint = Zuhause.colours.textPrimary)
    }
}
