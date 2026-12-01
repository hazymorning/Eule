package io.github.hazymorning.zuhause.design

import androidx.compose.ui.graphics.Color

/** Colours that are never derived from a backdrop. */
public object FixedColours {
    public val onImage: Color = Color(0xFFFFFFFF)
    public val onImageMuted: Color = Color(0xFFFFFFFF).copy(alpha = Alphas.onImageMuted)
    public val imageControl: Color = Color(0xFF2B2724)
    public val whiteCandle: Color = Color(0xFFFFB46B)
    public val whiteWarm: Color = Color(0xFFFFC58F)
    public val whiteSoft: Color = Color(0xFFFFD9B5)
    public val whiteNeutral: Color = Color(0xFFFFE9D6)
    public val whiteDaylight: Color = Color(0xFFF4F6FF)
    public val colourRed: Color = Color(0xFFFF8F80)
    public val colourYellow: Color = Color(0xFFFFD36B)
    public val colourGreen: Color = Color(0xFF93DC93)
    public val colourBlue: Color = Color(0xFF86CDF2)
    public val colourViolet: Color = Color(0xFFC4A3F3)
    public val swatchEdge: Color = Color(0xFF000000).copy(alpha = 0.08f)
}
