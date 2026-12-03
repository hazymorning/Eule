package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/** Colours that do not change with the theme: pictures stay pictures, light stays light. */
public object FixedColours {
    /** Text and icons on a room picture. */
    public val onPhoto: Color = Color(0xFFFFFFFF)

    /** The darkening on a room picture: under its text, and under the status bar at the top of a room. */
    public val photoScrim: Color = Color(0xFF0F1011)

    /** Round buttons that sit on a room picture. */
    public val photoControl: Color = Color(0xFF0F1011).copy(alpha = 0.48f)

    /** Behind an open sheet. */
    public val sheetScrim: Color = Color(0xFF0F1011).copy(alpha = 0.42f)

    /** The colour-temperature track, warm to daylight, and the stop between them. */
    public val kelvinWarm: Color = Color(0xFFDC9E5E)
    public val kelvinMiddle: Color = Color(0xFFEFE2CC)
    public val kelvinDaylight: Color = Color(0xFFC3D7E8)
    public val kelvinMiddleStop: Float = 0.52f

    /** The stand-in cover of media without artwork, and its note. */
    public val artworkStart: Color = Color(0xFF2B2E32)
    public val artworkEnd: Color = Color(0xFF18191B)
    public val onArtwork: Color = Color(0xFFFFFFFF).copy(alpha = 0.72f)

    /** The lift of a slider thumb and of the D-pad's OK disc. */
    public val thumbShadow: Color = Color.Black.copy(alpha = 0.16f)

    /** The light moods of the light sheet: candle, warm white, neutral, and three quiet tints. */
    public val swatches: List<Color> =
        listOf(
            Color(0xFFE4AE74),
            Color(0xFFEFCE9F),
            Color(0xFFECE6DA),
            Color(0xFFD6947A),
            Color(0xFF9CB8A3),
            Color(0xFF92ADC4),
        )
}
