package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlin.math.abs
import android.graphics.Color as AndroidColor

/** The light sheet's six muted colours (`FixedColours.swatches`); the [selected] one wears an accent ring. */
@Composable
public fun ColourSwatches(selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val accent = Zuhause.colours.accent
    val haptics = LocalHapticFeedback.current
    val choose = { index: Int ->
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onSelect(index)
    }
    val names =
        listOf(
            stringResource(R.string.swatch_amber),
            stringResource(R.string.swatch_sand),
            stringResource(R.string.swatch_coral),
            stringResource(R.string.swatch_sage),
            stringResource(R.string.swatch_blue),
            stringResource(R.string.swatch_lilac),
        )
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.swatches)) {
        FixedColours.swatches.forEachIndexed { index, colour ->
            val isSelected = index == selected
            Box(
                modifier =
                Modifier
                    .weight(1f)
                    .height(Sizes.swatch)
                    .tappable(onTap = { choose(index) }, role = Role.RadioButton)
                    .background(color = colour, shape = RoundedCornerShape(Radii.swatch))
                    .selectionRing(isSelected = isSelected, colour = accent)
                    .semantics {
                        contentDescription = names[index]
                        this.selected = isSelected
                    },
            )
        }
    }
}

// The accent ring two dp outside a chosen swatch.
private fun Modifier.selectionRing(isSelected: Boolean, colour: Color): Modifier =
    drawWithContent {
        drawContent()
        if (isSelected) {
            val width = Sizes.selection.toPx()
            val outset = Spacing.selectionOffset.toPx() + width / 2
            drawRoundRect(
                color = colour,
                topLeft = Offset(x = -outset, y = -outset),
                size = Size(width = size.width + 2 * outset, height = size.height + 2 * outset),
                cornerRadius = CornerRadius(Radii.swatch.toPx() + outset),
                style = Stroke(width = width),
            )
        }
    }

/** The hue (0 to 360) and saturation (0 to 1) of swatch [index], to send to a light. */
public fun swatchHueSaturation(index: Int): Pair<Float, Float> =
    hsv(FixedColours.swatches[index]).let { it[0] to it[1] }

/** The swatch close to a light's [hue] (0 to 360) and [saturation] (0 to 1), if one is. */
public fun swatchOf(hue: Float, saturation: Float): Int? {
    val distances =
        FixedColours.swatches.map { colour ->
            val (swatchHue, swatchSaturation) = hsv(colour).let { it[0] to it[1] }
            val around = abs(swatchHue - hue).let { minOf(a = it, b = FULL_CIRCLE - it) } / FULL_CIRCLE
            around + abs(swatchSaturation - saturation)
        }
    val nearest = distances.indices.minBy { distances[it] }
    return nearest.takeIf { distances[it] <= SWATCH_MATCH }
}

private fun hsv(colour: Color): FloatArray = FloatArray(HSV).also { AndroidColor.colorToHSV(colour.toArgb(), it) }

private const val HSV = 3
private const val FULL_CIRCLE = 360f

// How far from a swatch a light's colour may be and still count as that swatch.
private const val SWATCH_MATCH = 0.12f
