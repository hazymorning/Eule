package io.github.hazymorning.zuhause.design.palette

import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.design.Washes
import kotlin.math.roundToInt

/**
 * The wash over a soft layer as it is drawn (foundations 8.4): a vertical gradient from [top] to
 * [bottom] whose alpha is the [floor] (top to bottom) raised to [washAlpha], with one more stop where
 * the floor crosses it. The stops hold 8-bit colours and alphas, as the gradient gets them, and the
 * gradient interpolates them linearly in encoded sRGB.
 */
internal class Wash(top: Int, bottom: Int, floor: Pair<Float, Float>, washAlpha: Float) {
    /** Fraction of the height to an 8-bit ARGB colour, its alpha included. */
    val stops: List<Pair<Float, Int>> =
        listOfNotNull(0f, ((washAlpha - floor.first) / (floor.second - floor.first)).takeIf { it > 0f && it < 1f }, 1f)
            .map { fraction ->
                val alpha = maxOf(a = floor.first + (floor.second - floor.first) * fraction, b = washAlpha)
                val colour = encodedMix(start = top, stop = bottom, fraction = fraction)
                fraction to (to8Bit(alpha) shl ALPHA_SHIFT or (colour and RGB))
            }

    fun alphaAt(fraction: Float): Float = interpolate(fraction) { (it ushr ALPHA_SHIFT) / CHANNEL.toFloat() }

    fun channelAt(channel: Int, fraction: Float): Float =
        interpolate(fraction) { channelOf(argb = it, channel = channel).toFloat() }

    private inline fun interpolate(fraction: Float, value: (Int) -> Float): Float {
        val end = stops.indexOfFirst { it.first >= fraction }.coerceAtLeast(1)
        val (startFraction, start) = stops[end - 1]
        val (endFraction, stop) = stops[end]
        val along =
            ((fraction - startFraction) / (endFraction - startFraction)).coerceIn(minimumValue = 0f, maximumValue = 1f)
        return value(start) + (value(stop) - value(start)) * along
    }
}

/** An alpha as an 8-bit colour carries it. */
internal fun to8Bit(alpha: Float): Int = (alpha * CHANNEL + HALF).toInt()

/** The wash floor of [place] in [theme], top to bottom. */
internal fun washFloor(place: BackdropPlace, theme: Theme): Pair<Float, Float> {
    val light = theme == Theme.Light
    return when (place) {
        BackdropPlace.Room -> {
            if (light) Washes.roomTopLight to Washes.roomBottomLight else Washes.roomTopDark to Washes.roomBottomDark
        }

        BackdropPlace.Home -> {
            if (light) Washes.homeTopLight to Washes.homeBottomLight else Washes.homeTopDark to Washes.homeBottomDark
        }
    }
}

/**
 * The luminance range of the soft layer under [wash]. Each soft pixel is taken at the top and the
 * bottom edge of its row, so the range covers every row the wash is drawn over.
 */
internal fun softRange(soft: IntArray, size: IntSize, wash: Wash): ClosedFloatingPointRange<Float> {
    var darkest = 1.0
    var brightest = 0.0
    for (row in 0 until size.height) {
        for (fraction in listOf(row.toFloat() / size.height, (row + 1f) / size.height)) {
            val alpha = wash.alphaAt(fraction)
            for (column in 0 until size.width) {
                val pixel = soft[row * size.width + column]
                val y =
                    compositeLuminance { channel ->
                        val washed = wash.channelAt(channel = channel, fraction = fraction)
                        channelOf(argb = pixel, channel = channel) * (1 - alpha) + washed * alpha
                    }
                darkest = minOf(a = darkest, b = y)
                brightest = maxOf(a = brightest, b = y)
            }
        }
    }
    return darkest.toFloat()..brightest.toFloat()
}

/** The luminance of a composite whose encoded channels [channel] gives, rounded to 8 bit as drawn. */
internal inline fun compositeLuminance(channel: (Int) -> Float): Double {
    val red = RED_WEIGHT * drawnLinear(channel(0))
    val green = GREEN_WEIGHT * drawnLinear(channel(1))
    return red + green + BLUE_WEIGHT * drawnLinear(channel(2))
}

/** The linear light of an encoded channel once it is rounded to 8 bit. */
internal fun drawnLinear(encoded: Float): Double =
    linear(encoded.roundToInt().coerceIn(minimumValue = 0, maximumValue = CHANNEL))

internal fun encodedMix(start: Int, stop: Int, fraction: Float): Int {
    fun channel(index: Int): Int {
        val from = channelOf(argb = start, channel = index)
        return (from + (channelOf(argb = stop, channel = index) - from) * fraction).roundToInt()
    }
    return argb(red = channel(index = 0), green = channel(index = 1), blue = channel(index = 2))
}

private const val ALPHA_SHIFT = 24

private const val RGB = 0xFFFFFF

private const val HALF = 0.5f
