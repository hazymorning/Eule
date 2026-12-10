package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * A colour in OKLCH, Björn Ottosson's OKLab in polar form, where the concept measures its colours: [lightness] as the
 * eye sees it, from 0 to 1, [chroma], how colourful it looks, and [hue] in degrees.
 */
internal data class Oklch(val lightness: Double, val chroma: Double, val hue: Double)

/** This sRGB colour in OKLCH. */
internal fun Color.toOklch(): Oklch {
    val r = linear(red.toDouble())
    val g = linear(green.toDouble())
    val b = linear(blue.toDouble())
    val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
    val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
    val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
    val a = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
    val bb = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
    val hue = (Math.toDegrees(atan2(bb, a)) + FULL_TURN) % FULL_TURN
    return Oklch(lightness = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s, chroma = hypot(a, bb), hue = hue)
}

/**
 * The sRGB colour of [lightness], [hue] and as much of [chroma] as sRGB holds at that lightness and hue: a colour
 * beyond it keeps its lightness and hue and grows greyer until it fits, as the eye minds a hue that turns more.
 */
internal fun oklch(lightness: Double, chroma: Double, hue: Double): Color {
    val l = lightness.coerceIn(0.0, 1.0)
    if (inGamut(l, chroma, hue)) return srgb(l, chroma, hue)
    var low = 0.0
    var high = chroma
    repeat(GAMUT_STEPS) {
        val middle = (low + high) / 2
        if (inGamut(l, middle, hue)) low = middle else high = middle
    }
    return srgb(l, low, hue)
}

/** How far apart two colours lie in OKLab, as the eye tells them apart: 0 for one colour, 1 from black to white. */
internal fun distance(one: Color, other: Color): Double {
    val a = one.toOklch()
    val b = other.toOklch()
    val across = a.chroma * cos(Math.toRadians(a.hue)) - b.chroma * cos(Math.toRadians(b.hue))
    val along = a.chroma * sin(Math.toRadians(a.hue)) - b.chroma * sin(Math.toRadians(b.hue))
    return hypot(a.lightness - b.lightness, hypot(across, along))
}

/** WCAG's least contrast for text: what the words on a slider's fill keep, and white on the light theme's accent. */
internal const val TEXT_CONTRAST: Double = 4.5

/** The contrast of two opaque colours by WCAG 2, from 1 to 21. */
internal fun contrast(one: Color, other: Color): Double {
    val a = one.luminance().toDouble() + FLARE
    val b = other.luminance().toDouble() + FLARE
    return if (a > b) a / b else b / a
}

private fun inGamut(lightness: Double, chroma: Double, hue: Double): Boolean =
    linearRgb(lightness, chroma, hue).all { it in -GAMUT_SLACK..1 + GAMUT_SLACK }

private fun srgb(lightness: Double, chroma: Double, hue: Double): Color {
    val (r, g, b) = linearRgb(lightness, chroma, hue).map { encoded(it.coerceIn(0.0, 1.0)).toFloat() }
    return Color(red = r, green = g, blue = b)
}

private fun linearRgb(lightness: Double, chroma: Double, hue: Double): List<Double> {
    val radians = Math.toRadians(hue)
    val a = chroma * cos(radians)
    val b = chroma * sin(radians)
    val l = (lightness + 0.3963377774 * a + 0.2158037573 * b).pow(3)
    val m = (lightness - 0.1055613458 * a - 0.0638541728 * b).pow(3)
    val s = (lightness - 0.0894841775 * a - 1.2914855480 * b).pow(3)
    return listOf(
        4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
        -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
        -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s,
    )
}

private fun linear(channel: Double): Double =
    if (channel <= SRGB_KNEE) channel / SRGB_SLOPE else ((channel + SRGB_OFFSET) / (1 + SRGB_OFFSET)).pow(SRGB_GAMMA)

private fun encoded(channel: Double): Double =
    if (channel <= LINEAR_KNEE) {
        channel * SRGB_SLOPE
    } else {
        (1 + SRGB_OFFSET) * channel.pow(1 / SRGB_GAMMA) - SRGB_OFFSET
    }

private const val FULL_TURN = 360.0
private const val SRGB_KNEE = 0.04045
private const val LINEAR_KNEE = 0.0031308
private const val SRGB_SLOPE = 12.92
private const val SRGB_OFFSET = 0.055
private const val SRGB_GAMMA = 2.4

// WCAG's allowance for the light a screen reflects.
private const val FLARE = 0.05

// How finely the chroma that fits is sought, and how far past sRGB's edge a channel may round.
private const val GAMUT_STEPS = 24
private const val GAMUT_SLACK = 1e-4
