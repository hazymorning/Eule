package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

/**
 * The ring of the chosen one of a row of swatches, such as an accent or a light's mood: a line of the swatch's own
 * [colour] just outside it, the face showing between, its corners as much rounder than the swatch's [corner], as the
 * swatch takes it ([roundOf]), as it stands off it, so that the two run parallel. It marks a choice and is no outline:
 * no face in this kit has one.
 */
internal fun Modifier.selectionRing(colour: Color, corner: Dp): Modifier =
    drawBehind {
        val line = Sizes.selection.toPx()
        // The middle of the line lies a line and a half outside the swatch: a line's gap, then the line.
        val off = line * 1.5f
        val round = roundOf(corner.toPx(), size.minDimension) + off
        drawRoundRect(
            color = colour,
            topLeft = Offset(-off, -off),
            size = Size(size.width + off * 2, size.height + off * 2),
            cornerRadius = CornerRadius(round),
            style = Stroke(width = line),
        )
    }
