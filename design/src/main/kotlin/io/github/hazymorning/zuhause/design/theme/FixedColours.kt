package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/** Colours that do not change with the theme: pictures stay pictures, light stays light. */
public object FixedColours {
    /** Text and icons on a room picture. */
    public val onPhoto: Color = Palette.warmWhite

    /** The darkening at the foot of a room picture, under its text. */
    public val photoScrim: Color = Color(0xFF100F0D)

    /** Round buttons and labels that sit on a room picture. */
    public val photoControl: Color = Color(0xFF12110F).copy(alpha = Alphas.photoControl)

    /** Behind an open sheet. */
    public val sheetScrim: Color = Color(0xFF100F0D).copy(alpha = 0.4f)

    public val textShadow: Color = Color.Black.copy(alpha = Alphas.textShadow)

    /** The colour-temperature track, warm to daylight, and the stop between them. */
    public val kelvinWarm: Color = Color(0xFFEBB06D)
    public val kelvinMiddle: Color = Color(0xFFF5DFB9)
    public val kelvinDaylight: Color = Color(0xFFD7E5F2)

    /** The handle line on the colour-temperature track: light, as the track is in either theme. */
    public val kelvinHandle: Color = Palette.warmWhite

    /** Where the middle stop of the colour-temperature track sits. */
    public val kelvinMiddleStop: Float = 0.48f

    /** The stand-in cover of media without artwork. */
    public val artworkStart: Color = Color(0xFF2D3E35)
    public val artworkMiddle: Color = Color(0xFF5C7666)
    public val artworkEnd: Color = Color(0xFFB8A384)
    public val artworkMiddleStop: Float = 0.55f
    public val onArtwork: Color = Color.White.copy(alpha = 0.9f)
    public val artworkRim: Color = Color.White.copy(alpha = 0.16f)

    /** The lift of the colour-temperature handle and of the D-pad's OK key. */
    public val thumbShadow: Color = Color.Black.copy(alpha = 0.16f)

    /** The six muted colours of the light sheet. */
    public val swatches: List<Color> =
        listOf(
            Color(0xFFE8B06F),
            Color(0xFFEED2A8),
            Color(0xFFD9947A),
            Color(0xFF9CB8A3),
            Color(0xFF92ADC4),
            Color(0xFFB4A1BD),
        )
}
