package io.github.hazymorning.zuhause.design.palette

import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** [pixels] of [size] averaged over the area each of [cells] covers. */
internal fun areaAverage(pixels: IntArray, size: IntSize, cells: IntSize): EncodedPixels {
    val rows = EncodedPixels(width = cells.width, height = size.height)
    for (y in 0 until size.height) {
        resample(size = size.width, outSize = cells.width) { out, x, weight ->
            val pixel = pixels[y * size.width + x]
            for (channel in 0..2) {
                val share = channelOf(argb = pixel, channel = channel) * weight
                rows.values[(y * cells.width + out) * CHANNELS + channel] += share
            }
        }
    }
    val averaged = EncodedPixels(width = cells.width, height = cells.height)
    for (x in 0 until cells.width) {
        resample(size = size.height, outSize = cells.height) { out, y, weight ->
            for (channel in 0..2) {
                averaged.values[(out * cells.width + x) * CHANNELS + channel] +=
                    rows.values[(y * cells.width + x) * CHANNELS + channel] * weight
            }
        }
    }
    return averaged
}

// Calls add with each source index and its share of every output cell; the shares of a cell sum to 1.
private inline fun resample(size: Int, outSize: Int, add: (out: Int, source: Int, weight: Float) -> Unit) {
    val scale = size.toDouble() / outSize
    for (out in 0 until outSize) {
        val start = out * scale
        val end = (out + 1) * scale
        for (source in floor(start).toInt() until minOf(a = size, b = ceil(end).toInt())) {
            val covered = minOf(a = end, b = source + 1.0) - maxOf(a = start, b = source.toDouble())
            add(out, source, (covered / scale).toFloat())
        }
    }
}

/** How the soft layer is made for one place (foundations 8.3). */
internal data class SoftLayerSpec(val cells: IntSize, val sigma: Float, val passes: Int, val saturation: Float)

/**
 * The soft layer: [pixels] of [size] area-averaged to the spec's cells, blurred by box passes that
 * approximate a Gaussian of its sigma in cells with clamped edges, saturated in linear light around
 * Rec. 709 luminance, and rounded to 8 bit.
 */
internal fun softLayer(pixels: IntArray, size: IntSize, spec: SoftLayerSpec): IntArray {
    val cells = areaAverage(pixels = pixels, size = size, cells = spec.cells)
    val radius = ((sqrt(BOX_FACTOR * spec.sigma * spec.sigma / spec.passes + 1) - 1) / 2).roundToInt()
    repeat(spec.passes) {
        boxBlur(cells = cells, radius = radius, horizontal = true)
        boxBlur(cells = cells, radius = radius, horizontal = false)
    }
    return IntArray(size = spec.cells.width * spec.cells.height) {
        saturate(cells = cells, index = it, saturation = spec.saturation)
    }
}

private fun boxBlur(cells: EncodedPixels, radius: Int, horizontal: Boolean) {
    val lines = if (horizontal) cells.height else cells.width
    val length = if (horizontal) cells.width else cells.height
    val line = FloatArray(size = length)
    for (lineIndex in 0 until lines) {
        for (channel in 0 until CHANNELS) {
            val start = (if (horizontal) lineIndex * cells.width else lineIndex) * CHANNELS + channel
            val stride = (if (horizontal) 1 else cells.width) * CHANNELS
            val indices = start until start + length * stride step stride
            blurLine(values = cells.values, at = indices, radius = radius, line = line)
        }
    }
}

// One box pass along the values at the given indices, with clamped edges; line is scratch space.
private fun blurLine(values: FloatArray, at: IntProgression, radius: Int, line: FloatArray) {
    at.forEachIndexed { position, index -> line[position] = values[index] }
    val last = line.size - 1
    var sum = (-radius..radius).sumOf { line[it.coerceIn(minimumValue = 0, maximumValue = last)].toDouble() }.toFloat()
    at.forEachIndexed { position, index ->
        values[index] = sum / (2 * radius + 1)
        sum += line[(position + radius + 1).coerceAtMost(last)] - line[(position - radius).coerceAtLeast(0)]
    }
}

private fun saturate(cells: EncodedPixels, index: Int, saturation: Float): Int {
    val linear = DoubleArray(size = CHANNELS) { toLinear(encoded = cells.values[index * CHANNELS + it] / CHANNEL_MAX) }
    val luminance = RED_WEIGHT * linear[0] + GREEN_WEIGHT * linear[1] + BLUE_WEIGHT * linear[2]

    fun channel(offset: Int): Int {
        val saturated =
            (luminance + (linear[offset] - luminance) * saturation).coerceIn(minimumValue = 0.0, maximumValue = 1.0)
        return (toEncoded(linear = saturated) * CHANNEL_MAX).roundToInt()
    }
    return argb(red = channel(offset = 0), green = channel(offset = 1), blue = channel(offset = 2))
}

// The width of n box passes that approximate a Gaussian of deviation sigma is sqrt(12 sigma² / n + 1).
private const val BOX_FACTOR = 12.0
