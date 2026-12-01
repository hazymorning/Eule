package io.github.hazymorning.zuhause.design.component

import androidx.compose.ui.graphics.Color
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.R
import kotlin.math.abs

/** The colours of the light sheet, as hue in degrees and saturation in percent. */
internal enum class LightColour(val hue: Float, val saturation: Float, val colour: Color, val text: Int) {
    Red(hue = 0f, saturation = 85f, colour = FixedColours.colourRed, text = R.string.sheet_colour_red),
    Yellow(hue = 45f, saturation = 85f, colour = FixedColours.colourYellow, text = R.string.sheet_colour_yellow),
    Green(hue = 120f, saturation = 70f, colour = FixedColours.colourGreen, text = R.string.sheet_colour_green),
    Blue(hue = 210f, saturation = 80f, colour = FixedColours.colourBlue, text = R.string.sheet_colour_blue),
    Violet(hue = 270f, saturation = 65f, colour = FixedColours.colourViolet, text = R.string.sheet_colour_violet),
    ;

    fun matches(hue: Float?, saturation: Float?): Boolean {
        if (hue == null || saturation == null || saturation < MIN_SATURATION) return false
        val distance = abs(hue - this.hue) % FULL_TURN
        return minOf(a = distance, b = FULL_TURN - distance) <= HUE_MATCH
    }
}

// A colour is selected within this many degrees of hue, from this saturation (components 7.4).
private const val HUE_MATCH = 20f
private const val MIN_SATURATION = 40f
private const val FULL_TURN = 360f
