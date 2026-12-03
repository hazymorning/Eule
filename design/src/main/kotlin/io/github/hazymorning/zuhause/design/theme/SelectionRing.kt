package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * The ring of the chosen one of a row of discs, such as an accent or a light's mood: a line of the disc's own [colour]
 * just outside it, the face showing between. It marks a choice and is no outline: no face in this kit has one.
 */
internal fun Modifier.selectionRing(colour: Color): Modifier =
    drawBehind {
        val line = Sizes.selection.toPx()
        drawCircle(color = colour, radius = size.minDimension / 2 + line * 1.5f, style = Stroke(width = line))
    }
