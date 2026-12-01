package io.github.hazymorning.zuhause.design.palette

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Washes
import kotlin.math.roundToInt

/**
 * The room-top text zone at device pixels (foundations 8.5): 0.62 to 1.0 of the sharp region, the
 * full width minus the screen margins, where the sharp image under the wash ramp fades by the mask
 * into the soft layer under the wash.
 */
internal class RoomTopZone(
    private val sharp: IntArray,
    private val size: IntSize,
    soft: IntArray,
    softSize: IntSize,
    pixelsPerDp: Float,
) {
    private val region = Scrims.roomTopHeight.value * pixelsPerDp
    private val rows = (Washes.roomTopRampEnd * region).toInt() until minOf(a = size.height, b = region.toInt())
    private val margin = (Spacing.screenMargin.value * pixelsPerDp).roundToInt()
    private val columns = margin until size.width - margin

    // The soft layer as it is drawn: stretched over the window and filtered bilinearly.
    private val softSamples: FloatArray =
        FloatArray(size = rows.count() * columns.count() * CHANNELS).also { samples ->
            var index = 0
            for (y in rows) {
                for (x in columns) {
                    val at =
                        Offset(
                            x = (x + HALF) * softSize.width / size.width - HALF,
                            y = (y + HALF) * softSize.height / size.height - HALF,
                        )
                    for (channel in 0..2) {
                        samples[index + channel] = bilinear(soft = soft, size = softSize, at = at, channel = channel)
                    }
                    index += CHANNELS
                }
            }
        }

    /** The zone's luminance range under [wash], with the ramp to [backdropTop] ending at [rampEnd]. */
    fun range(wash: Wash, backdropTop: Int, rampEnd: Float): ClosedFloatingPointRange<Float> {
        val drawnEnd = to8Bit(rampEnd) / CHANNEL.toFloat()
        var darkest = 1.0
        var brightest = 0.0
        var index = 0
        for (y in rows) {
            val inRegion = (y + HALF) / region
            val mask = if (inRegion <= Scrims.roomTopMaskStart) 1f else (1 - inRegion) / (1 - Scrims.roomTopMaskStart)
            val rampShare = (inRegion - Washes.roomTopRampStart) / (Washes.roomTopRampEnd - Washes.roomTopRampStart)
            val ramp = drawnEnd * rampShare.coerceIn(minimumValue = 0f, maximumValue = 1f)
            val fraction = (y + HALF) / size.height
            val alpha = wash.alphaAt(fraction)
            for (x in columns) {
                val pixel = sharp[y * size.width + x]
                val sample = index
                val composite =
                    compositeLuminance { channel ->
                        val image = channelOf(argb = pixel, channel = channel)
                        val top = image * (1 - ramp) + channelOf(argb = backdropTop, channel = channel) * ramp
                        val washed = wash.channelAt(channel = channel, fraction = fraction)
                        val under = softSamples[sample + channel] * (1 - alpha) + washed * alpha
                        mask * top + (1 - mask) * under
                    }
                darkest = minOf(a = darkest, b = composite)
                brightest = maxOf(a = brightest, b = composite)
                index += CHANNELS
            }
        }
        return darkest.toFloat()..brightest.toFloat()
    }
}

private fun bilinear(soft: IntArray, size: IntSize, at: Offset, channel: Int): Float {
    val x = at.x.coerceIn(minimumValue = 0f, maximumValue = size.width - 1f)
    val y = at.y.coerceIn(minimumValue = 0f, maximumValue = size.height - 1f)
    val left = x.toInt()
    val top = y.toInt()
    val right = minOf(a = left + 1, b = size.width - 1)
    val bottom = minOf(a = top + 1, b = size.height - 1)

    fun value(column: Int, row: Int) = channelOf(argb = soft[row * size.width + column], channel = channel).toFloat()

    fun across(row: Int): Float {
        val start = value(column = left, row = row)
        return start + (value(column = right, row = row) - start) * (x - left)
    }

    val upper = across(row = top)
    val lower = across(row = bottom)
    return upper + (lower - upper) * (y - top)
}

private const val HALF = 0.5f
