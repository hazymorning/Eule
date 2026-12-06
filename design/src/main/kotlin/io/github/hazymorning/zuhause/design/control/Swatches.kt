package io.github.hazymorning.zuhause.design.control

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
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
 * The light sheet's six light moods (`FixedColours.swatches`) as tiles, each its colour as a disc over its name; the
 * [selected] one is a raised tile whose disc wears a ring of its colour just outside it. They lie three to a row where
 * each name fits its tile on one line, else two, as with a large font, where a long name runs onto a second line and
 * the tiles of its row grow with it.
 */
@Composable
public fun ColourSwatches(selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val names =
        listOf(
            stringResource(R.string.swatch_candle),
            stringResource(R.string.swatch_warm_white),
            stringResource(R.string.swatch_neutral),
            stringResource(R.string.swatch_coral),
            stringResource(R.string.swatch_sage),
            stringResource(R.string.swatch_blue),
        )
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val style = Zuhause.type.label
        val measurer = rememberTextMeasurer()
        val widest = remember(names, style, measurer) { names.maxOf { measurer.measure(it, style).size.width } }
        // Whether the widest name fits a tile of a full row on one line: the tile's share of the width, less its sides.
        val fits =
            with(LocalDensity.current) {
                val gap = Spacing.item.roundToPx()
                widest <= (constraints.maxWidth - gap * (MOST - 1)) / MOST - Spacing.related.roundToPx() * 2
            }
        val perRow = if (fits) MOST else LEAST
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.item)) {
            FixedColours.swatches.indices.chunked(perRow).forEach { row ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.item),
                ) {
                    row.forEach { index ->
                        Swatch(
                            index = index,
                            name = names[index],
                            isSelected = index == selected,
                            onSelect = onSelect,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Swatch(index: Int, name: String, isSelected: Boolean, onSelect: (Int) -> Unit, modifier: Modifier) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    val raise by animateFloatAsState(if (isSelected) 1f else 0f, Motion.state(), label = "raise")
    Column(
        modifier =
        modifier
            .tappable(
                onTap = {
                    haptics.tick()
                    onSelect(index)
                },
                role = Role.RadioButton,
            )
            .raisedBy(
                raise = raise,
                face = if (isSelected) colours.surfaceOn else Zuhause.controlFace,
                shape = RoundedCornerShape(concentric(Radii.key)),
            )
            .semantics { this.selected = isSelected }
            .padding(vertical = Spacing.row, horizontal = Spacing.related),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.related),
    ) {
        val colour = FixedColours.swatches[index]
        Box(
            Modifier
                .size(Sizes.moodDisc)
                .background(colour, CircleShape)
                .then(if (isSelected) Modifier.selectionRing(colour) else Modifier),
        )
        Text(
            text = name,
            style = Zuhause.type.label,
            colour = colours.textPrimary,
            maxLines = NAME_LINES,
            align = TextAlign.Center,
        )
    }
}

// Tiles to a row: three where every name fits a tile on one line, else two.
private const val MOST = 3
private const val LEAST = 2

// The lines of a swatch's name, the second for a long one in a large font.
private const val NAME_LINES = 2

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
