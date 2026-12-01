package io.github.hazymorning.zuhause.design.palette

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import java.nio.ByteBuffer
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Per cell of a sharp image, the minimum and maximum of each sRGB channel, so that the travelling
 * name stays legible on every frame of the room transition (foundations 12.4).
 */
@Immutable
public class LuminanceBounds internal constructor(
    private val cell: Int,
    private val grid: IntSize,
    private val minima: IntArray,
    private val maxima: IntArray,
) {
    /** The channel bounds of every cell that [zone], in pixels of the sharp image, touches. */
    public fun worstFor(zone: Rect): ChannelBounds {
        val columns = cellRange(start = zone.left, end = zone.right, count = grid.width)
        val rows = cellRange(start = zone.top, end = zone.bottom, count = grid.height)
        val cells = rows.flatMap { row -> columns.map { row * grid.width + it } }
        return ChannelBounds(
            darkest = cells.map { minima[it] }.reduce(::lowest),
            brightest = cells.map { maxima[it] }.reduce(::highest),
        )
    }

    private fun cellRange(start: Float, end: Float, count: Int): IntRange {
        val first = floor(start / cell).toInt().coerceIn(minimumValue = 0, maximumValue = count - 1)
        return first..(ceil(end / cell).toInt() - 1).coerceIn(minimumValue = first, maximumValue = count - 1)
    }

    /** These bounds as bytes, for [decode]: the cell, the grid, then every cell's minima and its maxima. */
    public fun encode(): ByteArray {
        val buffer = ByteBuffer.allocate(Int.SIZE_BYTES * (HEADER + minima.size + maxima.size))
        buffer
            .asIntBuffer()
            .put(intArrayOf(cell, grid.width, grid.height))
            .put(minima)
            .put(maxima)
        return buffer.array()
    }

    public companion object {
        /** The bounds [encode] wrote; null when [bytes] are not such bounds. */
        public fun decode(bytes: ByteArray): LuminanceBounds? {
            val ints = ByteBuffer.wrap(bytes).asIntBuffer()
            val header = IntArray(HEADER)
            if (ints.remaining() >= HEADER) ints.get(header)
            val (cell, width, height) = header
            val cells = width * height
            val isWhole = cell > 0 && width > 0 && height > 0
            return if (isWhole && ints.remaining() == 2 * cells) {
                val minima = IntArray(cells).also { ints.get(it) }
                val maxima = IntArray(cells).also { ints.get(it) }
                LuminanceBounds(
                    cell = cell,
                    grid = IntSize(width = width, height = height),
                    minima = minima,
                    maxima = maxima,
                )
            } else {
                null
            }
        }

        /** The bounds of [pixels] of [size] in square cells of [cell] pixels. */
        internal fun from(pixels: IntArray, size: IntSize, cell: Int): LuminanceBounds {
            val grid = IntSize(width = (size.width + cell - 1) / cell, height = (size.height + cell - 1) / cell)
            val minima = IntArray(size = grid.width * grid.height)
            val maxima = IntArray(size = grid.width * grid.height)
            for (y in 0 until size.height) {
                for (x in 0 until size.width) {
                    val index = y / cell * grid.width + x / cell
                    val pixel = pixels[y * size.width + x]
                    val first = x % cell == 0 && y % cell == 0
                    minima[index] = if (first) pixel else lowest(first = minima[index], second = pixel)
                    maxima[index] = if (first) pixel else highest(first = maxima[index], second = pixel)
                }
            }
            return LuminanceBounds(cell = cell, grid = grid, minima = minima, maxima = maxima)
        }
    }
}

// The cell and the grid's width and height.
private const val HEADER = 3

// The colour whose every channel is pick of that channel of first and second.
private inline fun channelwise(first: Int, second: Int, pick: (Int, Int) -> Int): Int =
    argb(
        red = pick(red(first), red(second)),
        green = pick(green(first), green(second)),
        blue = pick(blue(first), blue(second)),
    )

private fun lowest(first: Int, second: Int): Int =
    channelwise(first = first, second = second) { a, b -> minOf(a = a, b = b) }

private fun highest(first: Int, second: Int): Int =
    channelwise(first = first, second = second) { a, b -> maxOf(a = a, b = b) }
