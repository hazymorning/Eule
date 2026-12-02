package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

/** A one-dp line in [colour] along the element's top edge, or its bottom edge when not [isTop]. */
internal fun Modifier.hairline(colour: Color, isTop: Boolean): Modifier =
    drawBehind {
        val line = Sizes.hairline.toPx()
        drawRect(
            colour,
            topLeft = Offset(x = 0f, y = if (isTop) 0f else size.height - line),
            size = size.copy(height = line),
        )
    }
