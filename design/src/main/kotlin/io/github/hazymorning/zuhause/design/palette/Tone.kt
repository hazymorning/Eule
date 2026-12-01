package io.github.hazymorning.zuhause.design.palette

/** One row of the role tables (foundations 9.6.4, 9.6.5): the role's shade in light and in dark theme. */
internal class Tone(private val light: Shade, private val dark: Shade) {
    /** The role's colour in [context]. */
    fun colour(context: ToneContext): Int = shade(context.theme).colour(context)

    /** The role solved against [backgrounds] (and [range]) to [target], from its lightness towards its bound. */
    fun solved(
        context: ToneContext,
        backgrounds: List<Int>,
        target: Float,
        range: ClosedFloatingPointRange<Float>? = null,
    ): Int = solveLightness(solve = requested(context), backgrounds = backgrounds, target = target, range = range)

    /** The role's lightness, chroma and hue in [context] as the table requests them, before gamut mapping. */
    fun requested(context: ToneContext): Solve = shade(context.theme).solve(context)

    private fun shade(theme: Theme) = if (theme == Theme.Light) light else dark
}
