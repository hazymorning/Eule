package io.github.hazymorning.zuhause.design.component

import androidx.compose.ui.graphics.Color
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.R
import kotlin.math.abs

/** The whites of the light sheet, warm to cool. Kelvin numbers are never shown. */
internal enum class LightWhite(val kelvin: Int, val colour: Color, val text: Int) {
    Candle(kelvin = 2200, colour = FixedColours.whiteCandle, text = R.string.sheet_white_candle),
    Warm(kelvin = 2700, colour = FixedColours.whiteWarm, text = R.string.sheet_white_warm),
    Soft(kelvin = 3500, colour = FixedColours.whiteSoft, text = R.string.sheet_white_soft),
    Neutral(kelvin = 4500, colour = FixedColours.whiteNeutral, text = R.string.sheet_white_neutral),
    Daylight(kelvin = 6500, colour = FixedColours.whiteDaylight, text = R.string.sheet_white_daylight),
    ;

    /** Selected when the lamp's colour temperature is within `WHITE_MATCH` kelvin of this white. */
    fun matches(kelvin: Int?): Boolean = kelvin != null && abs(kelvin - this.kelvin) <= WHITE_MATCH
}

// A white is selected within this many kelvin of the lamp's (components 7.4).
private const val WHITE_MATCH = 150
