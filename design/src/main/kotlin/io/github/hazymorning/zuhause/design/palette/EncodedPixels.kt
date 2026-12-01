package io.github.hazymorning.zuhause.design.palette

import kotlin.math.roundToInt

/** Pixels as encoded sRGB channels in 0..255, three per pixel, row by row, before rounding. */
internal class EncodedPixels(val width: Int, val height: Int) {
    val values: FloatArray = FloatArray(size = width * height * CHANNELS)

    /** Pixel [index] rounded to an 8-bit colour. */
    fun argbAt(index: Int): Int {
        fun channel(offset: Int) =
            values[index * CHANNELS + offset].roundToInt().coerceIn(minimumValue = 0, maximumValue = CHANNEL)
        return argb(red = channel(offset = 0), green = channel(offset = 1), blue = channel(offset = 2))
    }
}
