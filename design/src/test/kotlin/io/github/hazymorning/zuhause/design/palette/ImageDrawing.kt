package io.github.hazymorning.zuhause.design.palette

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Washes
import kotlin.math.roundToInt

/**
 * A prepared backdrop image drawn again here, pixel by pixel, as the screen draws it: the soft
 * layer filtered bilinearly under the wash the drawing is given, and the room's sharp top.
 */
class ImageDrawing(
    private val prepared: PreparedImage,
    private val sharp: IntArray,
    private val size: IntSize,
    val palette: Palette,
    val place: BackdropPlace,
    val theme: Theme,
) {
    private val fit = prepared.fit.getValue(theme)
    private val soft = prepared.softSize
    private val wash =
        Wash(
            top = palette.backdropTop.toArgb(),
            bottom = palette.backdropBottom.toArgb(),
            floor = washFloor(place = place, theme = theme),
            washAlpha = fit.washAlpha,
        )

    /** The soft layer under the wash, upscaled four times: one pixel per dp. */
    fun softUnderWash(): List<Int> {
        val width = soft.width * UPSCALE
        val height = soft.height * UPSCALE
        return (0 until height).flatMap { y ->
            (0 until width).map { x ->
                underWash(
                    colour = softAt(u = (x + HALF) / UPSCALE - HALF, v = (y + HALF) / UPSCALE - HALF),
                    fraction = (y + HALF) / height,
                )
            }
        }
    }

    /** The room-top text zone at device pixels with the solved ramp end, as one shader draws it. */
    fun roomTopZone(pixelsPerDp: Float): List<Int> {
        val region = Scrims.roomTopHeight.value * pixelsPerDp
        val margin = (Spacing.screenMargin.value * pixelsPerDp).roundToInt()
        val top = channels(palette.backdropTop.toArgb())
        val rampEnd = to8Bit(fit.roomTopRampEnd) / CHANNEL.toFloat()
        return ((Washes.roomTopRampEnd * region).toInt() until region.toInt()).flatMap { y ->
            val inRegion = (y + HALF) / region
            val mask = if (inRegion <= Scrims.roomTopMaskStart) 1f else (1 - inRegion) / (1 - Scrims.roomTopMaskStart)
            val rampShare = (inRegion - Washes.roomTopRampStart) / (Washes.roomTopRampEnd - Washes.roomTopRampStart)
            val ramp = rampEnd * rampShare.coerceIn(minimumValue = 0f, maximumValue = 1f)
            (margin until size.width - margin).map { x ->
                val pixel = channels(sharp[y * size.width + x])
                val u = (x + HALF) * soft.width / size.width - HALF
                val v = (y + HALF) * soft.height / size.height - HALF
                val under = channels(underWash(colour = softAt(u = u, v = v), fraction = (y + HALF) / size.height))

                fun channel(index: Int): Int {
                    val ramped = pixel[index] * (1 - ramp) + top[index] * ramp
                    return (mask * ramped + (1 - mask) * under[index]).roundToInt()
                }
                argb(red = channel(index = 0), green = channel(index = 1), blue = channel(index = 2))
            }
        }
    }

    private fun underWash(colour: Color, fraction: Float): Int {
        val alpha = wash.alphaAt(fraction)
        val pixel = channels(colour.toArgb())

        fun channel(index: Int) =
            (pixel[index] * (1 - alpha) + wash.channelAt(channel = index, fraction = fraction) * alpha).roundToInt()
        return argb(red = channel(index = 0), green = channel(index = 1), blue = channel(index = 2))
    }

    private fun softAt(u: Float, v: Float): Color {
        val x = u.coerceIn(minimumValue = 0f, maximumValue = soft.width - 1f)
        val y = v.coerceIn(minimumValue = 0f, maximumValue = soft.height - 1f)
        val left = x.toInt()
        val top = y.toInt()
        val right = minOf(a = left + 1, b = soft.width - 1)
        val bottom = minOf(a = top + 1, b = soft.height - 1)

        fun at(column: Int, row: Int) = Color(prepared.soft[row * soft.width + column])

        fun across(row: Int) =
            encodedMix(start = at(column = left, row = row), stop = at(column = right, row = row), fraction = x - left)

        val upper = across(row = top)
        val lower = across(row = bottom)
        return encodedMix(start = upper, stop = lower, fraction = y - top)
    }

    private companion object {
        const val UPSCALE = 4
        const val HALF = 0.5f

        fun channels(colour: Int): IntArray = intArrayOf(red(colour), green(colour), blue(colour))
    }
}

/** [start] mixed towards [stop] in encoded sRGB, as a gradient or a bilinear filter mixes. */
fun encodedMix(start: Color, stop: Color, fraction: Float): Color {
    fun mix(from: Float, to: Float) = from + (to - from) * fraction
    return Color(
        red = mix(from = start.red, to = stop.red),
        green = mix(from = start.green, to = stop.green),
        blue = mix(from = start.blue, to = stop.blue),
    )
}
