package io.github.hazymorning.zuhause.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp

/**
 * A scrim anchored to the top edge of the text block it protects (foundations 1.1): transparent
 * from the top of the image down to [ramp] above the text block, linear to [alpha] at its top edge,
 * then flat at [alpha] to the bottom of the image. It moves with the text, so it holds at every font
 * scale and name length.
 */
@Immutable
public data class TextScrim(public val colour: Color, public val alpha: Float, public val ramp: Dp)

/** Draws [scrim] over the whole draw area, its flat part from [textTop] (px, in this draw area) down. */
public fun DrawScope.drawTextScrim(scrim: TextScrim, textTop: Float) {
    val rampTop = textTop - scrim.ramp.toPx()
    drawRect(
        Brush.verticalGradient(
            colors = listOf(scrim.colour.copy(alpha = 0f), scrim.colour.copy(alpha = scrim.alpha)),
            startY = rampTop,
            endY = textTop,
        ),
    )
}
