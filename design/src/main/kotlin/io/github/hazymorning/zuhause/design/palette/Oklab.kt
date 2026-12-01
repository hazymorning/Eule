package io.github.hazymorning.zuhause.design.palette

import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// OKLab after Björn Ottosson, with the matrices of CSS Color 4. Colours are 8-bit sRGB ARGB ints.

private val linearTable = DoubleArray(size = 256) { toLinear(encoded = it / CHANNEL_MAX) }

/** The sRGB transfer function, from an encoded value in 0..1 to linear light. */
internal fun toLinear(encoded: Double): Double =
    if (encoded <= LINEAR_KNEE) encoded / LINEAR_SLOPE else ((encoded + GAMMA_OFFSET) / GAMMA_SCALE).pow(GAMMA)

/** Its inverse. */
internal fun toEncoded(linear: Double): Double =
    if (linear <= ENCODED_KNEE) LINEAR_SLOPE * linear else GAMMA_SCALE * linear.pow(1 / GAMMA) - GAMMA_OFFSET

/** The linear-light value of an 8-bit sRGB channel. */
internal fun linear(channel: Int): Double = linearTable[channel]

/** OKLab L, a and b of an opaque sRGB colour. */
internal fun oklabOf(argb: Int): DoubleArray {
    val rgb = doubleArrayOf(linear(red(argb)), linear(green(argb)), linear(blue(argb)))
    val lms = DoubleArray(size = 3) { cbrt(rgb.dot(lmsOfLinear[it])) }
    return DoubleArray(size = 3) { lms.dot(labOfLms[it]) }
}

/**
 * The 8-bit sRGB colour of OKLCH [lightness], [chroma] and [hue] (degrees). Out of gamut, the
 * chroma is bisected at constant lightness and hue in `Contrast.gamutSteps` steps.
 */
internal fun oklch(lightness: Float, chroma: Float, hue: Float): Int {
    val l = lightness.toDouble()
    val radians = Math.toRadians(hue.toDouble())
    var rgb = linearRgb(lightness = l, chroma = chroma.toDouble(), radians = radians)
    if (!rgb.inGamut()) {
        var inside = 0.0
        var outside = chroma.toDouble()
        repeat(Contrast.gamutSteps) {
            val middle = (inside + outside) / 2
            val fits = linearRgb(lightness = l, chroma = middle, radians = radians).inGamut()
            if (fits) inside = middle else outside = middle
        }
        rgb = linearRgb(lightness = l, chroma = inside, radians = radians)
    }
    return argb(red = rgb[0].to8Bit(), green = rgb[1].to8Bit(), blue = rgb[2].to8Bit())
}

private fun linearRgb(lightness: Double, chroma: Double, radians: Double): DoubleArray {
    val lab = doubleArrayOf(lightness, chroma * cos(radians), chroma * sin(radians))
    val lms = DoubleArray(size = 3) { lab.dot(lmsOfLab[it]).pow(3) }
    return DoubleArray(size = 3) { lms.dot(linearOfLms[it]) }
}

private fun DoubleArray.dot(row: DoubleArray): Double = indices.sumOf { this[it] * row[it] }

private fun DoubleArray.inGamut(): Boolean = all { it >= -GAMUT_TOLERANCE && it <= 1 + GAMUT_TOLERANCE }

private fun Double.to8Bit(): Int =
    (toEncoded(linear = coerceIn(minimumValue = 0.0, maximumValue = 1.0)) * CHANNEL_MAX).roundToInt()

private val lmsOfLinear =
    arrayOf(
        doubleArrayOf(0.4122214708, 0.5363325363, 0.0514459929),
        doubleArrayOf(0.2119034982, 0.6806995451, 0.1073969566),
        doubleArrayOf(0.0883024619, 0.2817188376, 0.6299787005),
    )

private val labOfLms =
    arrayOf(
        doubleArrayOf(0.2104542553, 0.7936177850, -0.0040720468),
        doubleArrayOf(1.9779984951, -2.4285922050, 0.4505937099),
        doubleArrayOf(0.0259040371, 0.7827717662, -0.8086757660),
    )

private val lmsOfLab =
    arrayOf(
        doubleArrayOf(1.0, 0.3963377774, 0.2158037573),
        doubleArrayOf(1.0, -0.1055613458, -0.0638541728),
        doubleArrayOf(1.0, -0.0894841775, -1.2914855480),
    )

private val linearOfLms =
    arrayOf(
        doubleArrayOf(4.0767416621, -3.3077115913, 0.2309699292),
        doubleArrayOf(-1.2684380046, 2.6097574011, -0.3413193965),
        doubleArrayOf(-0.0041960863, -0.7034186147, 1.7076147010),
    )

private const val LINEAR_KNEE = 0.04045
private const val ENCODED_KNEE = 0.0031308
private const val LINEAR_SLOPE = 12.92
private const val GAMMA = 2.4
private const val GAMMA_OFFSET = 0.055
private const val GAMMA_SCALE = 1.055

// The tolerance keeps colours that are in gamut up to floating-point error.
private const val GAMUT_TOLERANCE = 1e-4

internal const val CHANNEL_MAX = 255.0
