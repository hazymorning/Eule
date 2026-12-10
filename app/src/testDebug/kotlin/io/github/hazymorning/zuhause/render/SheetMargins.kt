package io.github.hazymorning.zuhause.render

import android.graphics.Bitmap
import io.github.hazymorning.zuhause.design.sheet.SheetEnd
import io.github.hazymorning.zuhause.design.sheet.SheetMargin
import io.github.hazymorning.zuhause.design.theme.Corners
import io.github.hazymorning.zuhause.design.theme.Spacing
import kotlin.math.abs

/**
 * What a rendered sheet shows between the edge of its card and what is drawn nearest to it, in dp, on all four sides:
 * at the top its head, at the bottom its foot's keys, or the last block of what it holds where it has no foot. A sheet
 * lies on the foot of the dimmed canvas; its card's face is the colour at the middle of its top edge, and whatever
 * differs from it, a word, a glyph, a key's face, is drawn. Read in the dark theme, where nothing casts a shadow past
 * its own edge.
 */
internal data class SheetMargins(val left: Float, val right: Float, val top: Float, val bottom: Float) {
    /**
     * Whether the margins are the sheet's margin ([SheetMargin]) at its sides, its end ([SheetEnd]) at its foot and its
     * own at its top ([Spacing.sheetTop]) at [fontScale]: at the start of every line, as far as a letter stands off it,
     * and where the head's glyph starts, as its ink stands on the margin, not its box; at the other side no less,
     * though a line of words may end short of it; at the top, where the title's capitals or the head's glyph start, or
     * as far over them as an accent rises; and at the bottom, where the last keys end or the last line of words stands,
     * or as far under it as a letter hangs.
     */
    fun isEven(fontScale: Float): Boolean {
        val margin = SheetMargin.value
        val bearing = BEARING * fontScale
        return left - margin in -SOFT..bearing &&
            right - margin >= -SOFT &&
            top - Spacing.sheetTop.value in -ACCENT * fontScale..bearing &&
            bottom - SheetEnd.value in -HANG * fontScale..SOFT
    }

    override fun toString(): String = "left $left, right $right, top $top, bottom $bottom dp"
}

/**
 * The margins of the sheet in this render, the one under it as [end] shows it: the same sheet with what it holds
 * scrolled to its end, which runs on under its edge, faded out, until then.
 */
internal fun Bitmap.sheetMargins(density: Float, end: Bitmap): SheetMargins =
    sheetMargins(density).copy(bottom = end.sheetMargins(density).bottom)

// The margins of the sheet in this render.
private fun Bitmap.sheetMargins(density: Float): SheetMargins {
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

// How far past the margin a line's first letter, and a title's capitals, may stand at font scale 1, in dp: as far as
// a letter stands off the start of its line, as the stem of an H does.
private const val BEARING = 2f

// How far a soft edge may make what is drawn seem nearer to the sheet's edge than it is, in dp: a pixel or two.
private const val SOFT = 1f

// How far an accent rises over a title's capitals at font scale 1, in dp: Geologica's highest, the ring of an Å, a
// third of an em over them (1.02 em against 0.7), in a title's 24 sp.
private const val ACCENT = 8f

// How far a letter hangs under the line it stands on at font scale 1, in dp: Geologica's lowest, the tail of a g, near
// a quarter of an em under it (0.225 em), in the largest words that end a block, a value's 24 sp.
private const val HANG = 6f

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
