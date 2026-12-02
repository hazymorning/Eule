package io.github.hazymorning.zuhause.design.theme

/** Where the photo scrim's stops sit, as fractions of the picture's height from its top. */
public object ScrimStops {
    public val start: Float = 0.2f

    /** From here down the scrim is dark enough for white text on a white picture; text sits below it. */
    public val text: Float = 0.5f
}
