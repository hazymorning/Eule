package io.github.hazymorning.zuhause.design.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import io.github.hazymorning.zuhause.design.Strokes

/** Fills [shape] behind the content with [colour], read in the draw phase so a press recomposes nothing. */
internal fun Modifier.surfaceFill(shape: Shape, colour: () -> Color): Modifier =
    drawBehind {
        drawOutline(
            outline = shape.createOutline(size = size, layoutDirection = layoutDirection, density = this),
            color = colour(),
        )
    }

/** The `Strokes.hairline` divider in [colour] along the top edge, between rows of a list. */
internal fun Modifier.topDivider(isShown: Boolean, colour: Color): Modifier =
    if (!isShown) {
        this
    } else {
        drawBehind {
            drawLine(
                color = colour,
                start = Offset.Zero,
                end = Offset(x = size.width, y = 0f),
                strokeWidth = Strokes.hairline.toPx(),
            )
        }
    }
