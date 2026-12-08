package io.github.hazymorning.zuhause.render

import android.graphics.Bitmap
import io.github.hazymorning.zuhause.design.theme.Corners
import kotlin.math.abs

/**
 * What a rendered sheet shows between its edge and the nearest thing drawn on it, on each side, in dp: a sheet stands
 * on the dimmed canvas, its face is the colour at the middle of its top edge, and whatever differs from that face, a
 * word, a glyph, a block's fill, is drawn. Read in the dark theme, where nothing casts a shadow past its own edge.
 */
internal data class SheetMargins(val left: Float, val right: Float, val top: Float, val bottom: Float) {
    /**
     * Whether the four margins are one at [fontScale]: the sides and the top alike, as far as a letter stands off the
     * start of its line, and the foot no wider than the nearer side, as a last line of words ends on its baseline. Only
     * letters that reach below their line, such as a g, may hang into the margin under it, as far as they reach.
     */
    fun isEven(fontScale: Float): Boolean {
        val margin = minOf(left, right)
        val bearing = BEARING * fontScale
        return abs(left - right) <= bearing &&
            abs(top - margin) <= bearing &&
            bottom - margin in -DESCENT * fontScale..SAME * fontScale
    }

    override fun toString(): String = "left $left, right $right, top $top, bottom $bottom dp"
}

internal fun Bitmap.sheetMargins(density: Float): SheetMargins {
    val pixels = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    val at = { x: Int, y: Int -> pixels[y * width + x] }
    val canvas = at(2, 2)
    val middle = width / 2
    val rows = (0 until height).filter { differs(at(middle, it), canvas, EDGE) }
    val top = rows.first()
    val bottom = rows.last()
    val probe = top + (bottom - top) / 3
    val columns = (0 until width).filter { differs(at(it, probe), canvas, EDGE) }
    val left = columns.first()
    val right = columns.last()
    val face = at(middle, top + FACE_PROBE)
    val corner = (Corners.Default.sheet.value * density).toInt()
    var inkLeft = right
    var inkRight = left
    var inkTop = bottom
    var inkBottom = top
    for (y in top + RIM until bottom - RIM) {
        for (x in left + RIM until right - RIM) {
            if (!differs(at(x, y), face, INK) || !isInside(x, y, left, top, right, bottom, corner)) continue
            if (x < inkLeft) inkLeft = x
            if (x > inkRight) inkRight = x
            if (y < inkTop) inkTop = y
            if (y > inkBottom) inkBottom = y
        }
    }
    return SheetMargins(
        left = (inkLeft - left) / density,
        right = (right - inkRight) / density,
        top = (inkTop - top) / density,
        bottom = (bottom - inkBottom) / density,
    )
}

// Whether a point lies well inside the sheet's rounded outline, clear of its edge's soft pixels.
@Suppress("LongParameterList")
private fun isInside(x: Int, y: Int, left: Int, top: Int, right: Int, bottom: Int, corner: Int): Boolean {
    val inCornerX = x < left + corner || x > right - corner
    val inCornerY = y < top + corner || y > bottom - corner
    if (!inCornerX || !inCornerY) return true
    val cx = if (x < left + corner) left + corner else right - corner
    val cy = if (y < top + corner) top + corner else bottom - corner
    val reach = corner - RIM
    return (x - cx) * (x - cx) + (y - cy) * (y - cy) <= reach * reach
}

private fun differs(a: Int, b: Int, by: Int): Boolean =
    abs((a shr RED and BYTE) - (b shr RED and BYTE)) +
        abs((a shr GREEN and BYTE) - (b shr GREEN and BYTE)) +
        abs((a and BYTE) - (b and BYTE)) > by

// How much wider the foot may measure than the sides and still be one with them at font scale 1, in dp: what a
// block draws may stand that far inside its box.
private const val SAME = 1.5f

// How far apart the sides and the top may lie at font scale 1, in dp: as far as a title's first letter stands off the
// start of its line, as the stem of an H does.
private const val BEARING = 2f

// How far letters that reach below their line hang into the margin under a last line at font scale 1, in dp.
private const val DESCENT = 4f

// How much a pixel differs from the canvas to belong to the sheet, and from the sheet's face to be drawn on it, as
// the sum of its channels' differences.
private const val EDGE = 18
private const val INK = 9

// Where the face is read below the sheet's top edge, and how many pixels of soft edge are left out, in pixels.
private const val FACE_PROBE = 4
private const val RIM = 3

private const val RED = 16
private const val GREEN = 8
private const val BYTE = 0xFF
