package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endOfControl
import io.github.hazymorning.zuhause.design.theme.rounded

/**
 * A value that keys step, such as a thermostat's target: one face of a control across the width, as tall as a key
 * and taller where the font is larger, the [value] in its middle in the words of a key, the minus at its start and the
 * plus at its end, each in a square as tall as the face. Each half of the face is a key; a finger that holds it repeats
 * it, as [onDown] and [onUp] are. A half that can go no further ([canDown], [canUp]) fades its glyph and takes no
 * touch; while not [isEnabled] neither takes one. A screen reader says [name] and the value, and again as it changes.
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
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch)
            .endOfControl()
            .background(Zuhause.controlFace, rounded(Radii.control)),
    ) {
        Row(modifier = Modifier.matchParentSize()) {
            StepKey(
                glyph = Glyph.Minus,
                description = stringResource(R.string.control_decrease),
                onPress = onDown,
                isEnabled = isEnabled && canDown,
                alignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f),
            )
            StepKey(
                glyph = Glyph.Plus,
                description = stringResource(R.string.control_increase),
                onPress = onUp,
                isEnabled = isEnabled && canUp,
                alignment = Alignment.CenterEnd,
                modifier = Modifier.weight(1f),
            )
        }
        // The value sets the face's height: room above and below it as on a key, whatever the font's size.
        Text(
            text = value,
            style = Zuhause.type.body,
            colour = Zuhause.colours.textPrimary,
            align = TextAlign.Center,
            maxLines = 1,
            fits = true,
            modifier =
            Modifier
                .align(Alignment.Center)
                .padding(vertical = Spacing.row)
                .clearAndSetSemantics {
                    contentDescription = "$name $value"
                    liveRegion = LiveRegionMode.Polite
                },
        )
    }
}

// One half of a stepper, all of it the key: its glyph at its outer end, in a square as tall as the face.
@Composable
private fun StepKey(
    glyph: Glyph,
    description: String,
    onPress: () -> Unit,
    isEnabled: Boolean,
    alignment: Alignment,
    modifier: Modifier,
) {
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
    Box(modifier = modifier.fillMaxHeight().then(press), contentAlignment = alignment) {
        Box(
            modifier = Modifier.fillMaxHeight().aspectRatio(1f).graphicsLayer { alpha = shown },
            contentAlignment = Alignment.Center,
        ) {
            GlyphIcon(glyph = glyph, tint = Zuhause.colours.textPrimary)
        }
    }
}
