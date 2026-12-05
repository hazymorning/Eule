package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * The colour a cover is about, which its player takes for its accent and tints its page by: the hue the most of the
 * picture's colour gathers around, as colourful and as light as the picture is there, or null for a picture with next
 * to no colour, such as a black and white one, whose player keeps the app's own accent. [pixels] are the picture's, as
 * ARGB, scaled down to a few hundred, since what a cover is about does not lie in its detail.
 *
 * The colour is weighed in OKLCH, where the concept measures its colours: every pixel counts by how colourful it is,
 * so a small bright sign on a grey ground speaks louder than the ground, and greys, near blacks and near whites say
 * nothing of a hue. It is a seed, not a shade to draw with: [Accent.Own] makes of it an accent that stands out in
 * either theme.
 */
public fun coverColour(pixels: IntArray): Color? {
    val weights = DoubleArray(HUES)
    val across = DoubleArray(HUES)
    val up = DoubleArray(HUES)
    val lightness = DoubleArray(HUES)
    var seen = 0
    var colourful = 0
    for (pixel in pixels) {
        if (pixel ushr ALPHA_SHIFT < OPAQUE) continue
        seen++
        val colour = Color(pixel).toOklch()
        if (colour.chroma < LEAST_CHROMA || colour.lightness !in TOLD_LIGHTNESS) continue
        colourful++
        val hue = Math.toRadians(colour.hue)
        val bin = (colour.hue / (FULL_TURN / HUES)).toInt().coerceIn(0, HUES - 1)
        weights[bin] += colour.chroma
        across[bin] += colour.chroma * colour.chroma * cos(hue)
        up[bin] += colour.chroma * colour.chroma * sin(hue)
        lightness[bin] += colour.chroma * colour.lightness
    }
    if (seen == 0 || colourful < seen * LEAST_SHARE) return null
    // The hue with its two neighbours, so a colour that falls on a border between two is not halved.
    val around = { bin: Int -> listOf((bin + HUES - 1) % HUES, bin, (bin + 1) % HUES) }
    val best = around((0 until HUES).maxBy { bin -> around(bin).sumOf(weights::get) })
    val weight = best.sumOf(weights::get)
    val a = best.sumOf(across::get) / weight
    val b = best.sumOf(up::get) / weight
    val hue = (Math.toDegrees(atan2(b, a)) + FULL_TURN) % FULL_TURN
    return oklch(lightness = best.sumOf(lightness::get) / weight, chroma = hypot(a, b), hue = hue)
}

/**
 * The soft tone a player's page takes at its head from the colour its cover is about ([seed]), fading into the canvas
 * below: the seed's hue with little of its colour, dark in the dark theme and light in the light one, so that the page
 * stays the app's page and its words keep their contrast.
 */
public fun coverWash(seed: Color, isDark: Boolean): Color {
    val colour = seed.toOklch()
    return oklch(
        lightness = if (isDark) WASH_DARK else WASH_LIGHT,
        chroma = minOf(colour.chroma, if (isDark) WASH_CHROMA_DARK else WASH_CHROMA_LIGHT),
        hue = colour.hue,
    )
}

// The hues are weighed in steps of 15 degrees.
private const val HUES = 24
private const val FULL_TURN = 360.0
private const val ALPHA_SHIFT = 24

// A pixel counts once it is nearly opaque, colourful enough to have a hue, and neither nearly black nor nearly white.
private const val OPAQUE = 0xC0
private const val LEAST_CHROMA = 0.04
private val TOLD_LIGHTNESS = 0.18..0.96

// The share of a picture's pixels that have to be colourful for the picture to be about a colour at all.
private const val LEAST_SHARE = 0.04

// The wash's lightness in either theme, a step off the canvas, and the most colour it keeps.
private const val WASH_DARK = 0.30
private const val WASH_LIGHT = 0.90
private const val WASH_CHROMA_DARK = 0.07
private const val WASH_CHROMA_LIGHT = 0.05
