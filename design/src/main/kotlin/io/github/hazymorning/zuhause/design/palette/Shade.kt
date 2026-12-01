package io.github.hazymorning.zuhause.design.palette

/**
 * A role in one theme: its lightness, its chroma (scaled by the seed's chroma or the accent's
 * factor, then limited), its hue shift and, for a solved role, the lightness its solve stops at.
 */
internal class Shade(
    private val lightness: Float,
    private val chroma: Float,
    private val hueShift: Float = 0f,
    private val chromaLimit: Float = 1f,
    private val bound: Float = 0f,
) {
    fun colour(context: ToneContext): Int = oklch(lightness = lightness, chroma = chroma(context), hue = hue(context))

    fun solve(context: ToneContext): Solve =
        Solve(start = lightness, chroma = chroma(context), hue = hue(context), bound = bound)

    private fun chroma(context: ToneContext) = minOf(a = chroma * context.scale, b = chromaLimit)

    private fun hue(context: ToneContext) = context.hue + hueShift
}
