package io.github.hazymorning.zuhause.render

import android.graphics.Bitmap
import io.github.hazymorning.zuhause.design.sheet.SheetMargin
import io.github.hazymorning.zuhause.design.theme.Corners
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * What a rendered sheet shows between the edge of its card and what stands nearest to it, on each side, and between
 * the edges of the way out's foot under the card and its word, over and under it, in dp. A sheet stands on the dimmed
 * canvas; its card's face is the colour at the middle of its top edge, the foot's veil the colour beside the word, and
 * whatever differs from those, a word, a glyph, a block's fill, is drawn. Read in the dark theme, where nothing casts a
 * shadow past its own edge.
 */
internal data class SheetMargins(
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float,
    val overWayOut: Float,
    val underWayOut: Float,
) {
    /**
     * Whether the margins are the sheet's one margin ([SheetMargin]) at [fontScale]: at the start of every line, as far
     * as a letter stands off it; at the other side no less, though a line of words may end short of it; at the top,
     * where the title's capitals start, or as far over them as an accent rises; at the foot, where the last line's
     * letters stand, a block ends a little inside its box, or letters that reach below their line hang; and over and
     * under the way out's word, where its capitals start and its letters stand.
     */
    fun isEven(fontScale: Float): Boolean {
        val margin = SheetMargin.value
        val bearing = BEARING * fontScale
        return left - margin in -SOFT..bearing &&
            right - margin >= -SOFT &&
            top - margin in -ACCENT * fontScale..bearing &&
            bottom - margin in -DESCENT * fontScale..SAME * fontScale &&
            abs(overWayOut - margin) <= bearing &&
            abs(underWayOut - margin) <= bearing
    }

    override fun toString(): String =
        "left $left, right $right, top $top, bottom $bottom, over the way out $overWayOut, under it $underWayOut dp"
}

/**
 * The margins of the sheet in this render, whose card ends [cardEnd] pixels from the render's top, where the foot of
 * the card behind it, with the way out on it, starts.
 */
internal fun Bitmap.sheetMargins(density: Float, cardEnd: Float): SheetMargins {
    val pixels = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    val at = { x: Int, y: Int -> pixels[y * width + x] }
    val canvas = at(2, 2)
    val middle = width / 2
    val rows = (0 until height).filter { differs(at(middle, it), canvas, EDGE) }
    val top = rows.first()
    val bottom = rows.last()
    val end = cardEnd.roundToInt()
    val probe = top + (end - top) / 3
    val columns = (0 until width).filter { differs(at(it, probe), canvas, EDGE) }
    val left = columns.first()
    val right = columns.last()
    val face = at(middle, top + FACE_PROBE)
    val corner = (Corners.Default.sheet.value * density).toInt()
    var inkLeft = right
    var inkRight = left
    var inkTop = end
    var inkBottom = top
    for (y in top + RIM until end - RIM) {
        for (x in left + RIM until right - RIM) {
            if (!differs(at(x, y), face, INK) || !isInside(x, y, left, top, right, end - 1, corner)) continue
            if (x < inkLeft) inkLeft = x
            if (x > inkRight) inkRight = x
            if (y < inkTop) inkTop = y
            if (y > inkBottom) inkBottom = y
        }
    }
    val veil = at(left + corner, (end + bottom) / 2)
    var wordTop = bottom
    var wordBottom = end
    for (y in end + RIM until bottom - RIM) {
        for (x in left + corner until right - corner) {
            if (!differs(at(x, y), veil, INK)) continue
            if (y < wordTop) wordTop = y
            if (y > wordBottom) wordBottom = y
        }
    }
    return SheetMargins(
        left = (inkLeft - left) / density,
        right = (right - inkRight) / density,
        top = (inkTop - top) / density,
        bottom = (end - 1 - inkBottom) / density,
        overWayOut = (wordTop - end) / density,
        underWayOut = (bottom - wordBottom) / density,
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

// How far past the margin a line's first letter, and a title's capitals, may stand at font scale 1, in dp: as far as
// a letter stands off the start of its line, as the stem of an H does.
private const val BEARING = 2f

// How far a soft edge may make what is drawn seem nearer to the sheet's edge than it is, in dp: a pixel or two.
private const val SOFT = 1f

// How far an accent rises over a title's capitals at font scale 1, in dp: Geologica's highest, the ring of an Å, a
// third of an em over them (1.02 em against 0.7), in a title's 24 sp.
private const val ACCENT = 8f

// How much wider the foot may measure than the sides and still be one with them at font scale 1, in dp: what a
// block draws may stand that far inside its box.
private const val SAME = 1.5f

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
