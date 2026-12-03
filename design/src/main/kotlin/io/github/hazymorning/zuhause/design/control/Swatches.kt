package io.github.hazymorning.zuhause.design.control

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.selectionRing
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlin.math.abs

/**
 * The light sheet's six light moods (`FixedColours.swatches`) as tiles three to a row, each its colour as a disc over
 * its name; the [selected] one is a raised tile whose disc wears a ring of its colour just outside it.
 */
@Composable
public fun ColourSwatches(selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    val names =
        listOf(
            stringResource(R.string.swatch_candle),
            stringResource(R.string.swatch_warm_white),
            stringResource(R.string.swatch_neutral),
            stringResource(R.string.swatch_coral),
            stringResource(R.string.swatch_sage),
            stringResource(R.string.swatch_blue),
        )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        FixedColours.swatches.indices.chunked(ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                row.forEach { index ->
                    val isSelected = index == selected
                    val raise by animateFloatAsState(if (isSelected) 1f else 0f, Motion.state(), label = "raise")
                    Column(
                        modifier =
                        Modifier
                            .weight(1f)
                            .tappable(
                                onTap = {
                                    haptics.tick()
                                    onSelect(index)
                                },
                                role = Role.RadioButton,
                            )
                            .raisedBy(
                                raise = raise,
                                face = if (isSelected) colours.surfaceActive else colours.fill,
                                shape = RoundedCornerShape(concentric(Radii.key)),
                            )
                            .semantics { this.selected = isSelected }
                            .padding(vertical = Spacing.m, horizontal = Spacing.s),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        Box(
                            Modifier
                                .size(Sizes.moodDisc)
                                .background(FixedColours.swatches[index], CircleShape)
                                .then(
                                    if (isSelected) Modifier.selectionRing(FixedColours.swatches[index]) else Modifier,
                                ),
                        )
                        Text(text = names[index], style = Zuhause.type.small, colour = colours.ink, maxLines = 1)
                    }
                }
            }
        }
    }
}

private const val ROW = 3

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
