package io.github.hazymorning.zuhause.design.control

import android.graphics.Color as AndroidColor
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.sheet.ControlGap
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlin.math.abs

/**
 * The light sheet's six light moods (`FixedColours.swatches`) as tiles to choose one from, each as tall as every
 * control and on a control's face: its colour as a small disc at its start, as far in from the tile's side as a row's
 * words are ([Zuhause.inset]), so that the discs at the start of the tiles stand on the content line, and its name
 * after it. The [selected] one is filled with the accent, its name in the accent's ink, as the chosen part of tabs is.
 * They lie three to a row where each tile holds its disc and its name on one line, else two, else one to a row, as on
 * a narrow phone or with a large font: so every tile keeps the height of every control and no name breaks, as keys
 * stand one under the other where their words do not fit beside. They stand a control's gap apart ([ControlGap]), as
 * the controls of one group; only a name too long even for a row of its own runs onto a second line. While the lamp
 * is off (not [isActive]) they recede as every control that sets what is off does ([Alphas.off]), and a tap on one
 * switches the lamp on in its colour.
 */
@Composable
public fun ColourSwatches(
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
) {
    val presence = rememberPresence(isActive = isActive)
    val names =
        listOf(
            stringResource(R.string.swatch_candle),
            stringResource(R.string.swatch_warm_white),
            stringResource(R.string.swatch_neutral),
            stringResource(R.string.swatch_coral),
            stringResource(R.string.swatch_sage),
            stringResource(R.string.swatch_blue),
        )
    BoxWithConstraints(modifier = modifier.fillMaxWidth().selectableGroup().graphicsLayer { alpha = presence.value }) {
        val style = Zuhause.type.body
        val measurer = rememberTextMeasurer()
        val widest = remember(names, style, measurer) { names.maxOf { measurer.measure(it, style).size.width } }
        // The most tiles to a row whose widest name fits its tile beside its disc on one line: the tile's share of the
        // width, less its sides, its disc and the gap after it; else one to a row.
        val inset = Zuhause.inset
        val perRow =
            with(LocalDensity.current) {
                val gap = ControlGap.roundToPx()
                val beside = inset.roundToPx() * 2 + Sizes.moodDisc.roundToPx() + Spacing.related.roundToPx()
                listOf(MOST, LEAST).firstOrNull { count ->
                    widest <= (constraints.maxWidth - gap * (count - 1)) / count - beside
                } ?: 1
            }
        Column(verticalArrangement = Arrangement.spacedBy(ControlGap)) {
            FixedColours.swatches.indices.chunked(perRow).forEach { row ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(ControlGap),
                ) {
                    row.forEach { index ->
                        Swatch(
                            index = index,
                            name = names[index],
                            isSelected = index == selected,
                            onSelect = onSelect,
                            inset = inset,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Swatch(
    index: Int,
    name: String,
    isSelected: Boolean,
    onSelect: (Int) -> Unit,
    inset: Dp,
    modifier: Modifier,
) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    val face by animateColorAsState(
        if (isSelected) colours.accent else Zuhause.controlFace,
        Motion.state(),
        label = "face",
    )
    val ink by animateColorAsState(
        if (isSelected) colours.onAccent else colours.textPrimary,
        Motion.state(),
        label = "ink",
    )
    Row(
        modifier =
        modifier
            .heightIn(min = Sizes.control)
            .tappable(
                onTap = {
                    if (!isSelected) haptics.tick()
                    onSelect(index)
                },
                role = Role.RadioButton,
            )
            .background(face, rounded(Radii.control))
            .semantics { this.selected = isSelected }
            .padding(horizontal = inset, vertical = Spacing.row),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.related),
    ) {
        Box(
            Modifier
                .size(Sizes.moodDisc)
                .background(FixedColours.swatches[index], rounded(Radii.control)),
        )
        Text(text = name, style = Zuhause.type.body, colour = ink, maxLines = NAME_LINES)
    }
}

// Tiles to a row: three where every name fits a tile beside its disc on one line, else two where they fit so.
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
