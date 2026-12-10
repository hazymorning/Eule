package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/** Colours that do not change with the theme: pictures stay pictures, light stays light. */
public object FixedColours {
    /** Text and icons on a room picture. */
    public val onPhoto: Color = Color(0xFFFFFFFF)

    /** The darkening on a picture: under the words on a camera's still, and under the status bar atop a room. */
    public val photoScrim: Color = Color(0xFF0F1011)

    /**
     * What a room's picture recedes into on its card, all over and the more towards its foot: the dark theme's face of
     * a room without a picture, so that in the dark theme a card with a picture lies as one without, the picture a
     * quiet ground in it, and in the light theme as a dark card on which its white glyph and words read.
     */
    public val pictureShade: Color = Palette.surfaceCardDark

    /**
     * A button where a picture shows bright behind it, at the top of a room's picture and of a room card's, and a
     * grip on a picture: a solid dark face of the grey scale, the picture faint through it, its symbol white.
     */
    public val photoControlDark: Color = Palette.surfaceOffDark.copy(alpha = 0.9f)

    /** The colour-temperature track, warm to daylight, and the stop between them. */
    public val kelvinWarm: Color = Color(0xFFDC9E5E)
    public val kelvinMiddle: Color = Color(0xFFEFE2CC)
    public val kelvinDaylight: Color = Color(0xFFC3D7E8)
    public val kelvinMiddleStop: Float = 0.52f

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
