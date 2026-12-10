package io.github.hazymorning.zuhause.render

import android.graphics.Bitmap
import io.github.hazymorning.zuhause.design.sheet.ControlGap
import io.github.hazymorning.zuhause.design.sheet.SheetGap
import io.github.hazymorning.zuhause.design.sheet.SheetMargin
import io.github.hazymorning.zuhause.design.theme.Sizes
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The faces a rendered sheet holds, from its top down ([faces]): each a run of lines across most of which a face other
 * than the sheet's lies, such as a slider, tabs, a group of rows or a key of its foot; and the room between one face
 * and the next where nothing at all is drawn, in dp ([gaps]). Room with words in it, such as a group's name, is no gap,
 * a line or two across the sheet, such as a chart's, is no face, and neither is the head. Read in the dark theme, as
 * the margins are, on a sheet whose content does not scroll and shows no picture.
 */
internal data class SheetRhythm(val faces: List<SheetFace>, val gaps: List<Float>) {
    /**
     * Whether the sheet keeps its one height and its two gaps: every face a stack of rows, each as tall as a control
     * ([Sizes.control]) or as a row with a line of detail ([Sizes.detailRow]), or past two lines taller by as much
     * again or more, with its words in its middle, and every room between two faces either the gap between the
     * controls of one group ([ControlGap]) or the sheet's gap between its groups ([SheetGap]), within a pixel's
     * rounding.
     */
    fun isEven(density: Float): Boolean {
        val pixel = 1.5f / density
        val allowed = listOf(ControlGap.value, SheetGap.value)
        return faces.all { it.isRows(pixel) } && gaps.all { gap -> allowed.any { abs(gap - it) <= pixel } }
    }

    override fun toString(): String = "faces $faces, gaps $gaps dp"
}

/**
 * A face of a sheet, [height] dp tall, and the middle of each run of words, glyphs and marks on it, in dp from its top
 * ([middles]): the middle of each row it holds, as a row's words stand in its middle.
 */
internal data class SheetFace(val height: Float, val middles: List<Float>) {
    /**
     * Whether the face is a stack of rows as tall as a control or a row with a line of detail, or past two lines as
     * tall as its words make it, from a row of two lines and as much again up, one for each run of words, each run in
     * the middle of its row, within [MIDDLE_SLACK] for the letters that reach over or under a line.
     */
    fun isRows(pixel: Float): Boolean {
        val heights = listOf(Sizes.control.value, Sizes.detailRow.value)
        if (middles.isEmpty()) return heights.any { abs(it - height) <= pixel }
        val taller = Sizes.detailRow.value * 2 - Sizes.control.value
        val off = (2 * MIDDLE_SLACK / STEP).roundToInt()
        // Where the next row may start, for every way of stacking the rows so far, in steps of [STEP]: a row past two
        // lines may be any height that puts its words in its middle.
        val ends =
            middles.fold(setOf(0f)) { tops, middle ->
                tops.flatMapTo(mutableSetOf()) { top ->
                    val even = heights.filter { abs(top + it / 2 - middle) <= MIDDLE_SLACK }
                    val tall = (-off..off).map { 2 * (middle - top) + it * STEP }.filter { it >= taller }
                    (even + tall).map { ((top + it) / STEP).roundToInt() * STEP }
                }
            }
        return ends.any { abs(it - height) <= pixel }
    }

    override fun toString(): String = "$height dp with words at $middles"
}

/** The faces of the sheet in this render and the room between them ([SheetRhythm]). */
internal fun Bitmap.sheetRhythm(density: Float): SheetRhythm {
    val pixels = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    val at = { x: Int, y: Int -> pixels[y * width + x] }
    val canvas = at(2, 2)
    val middle = width / 2
    val rows = (0 until height).filter { differs(at(middle, it), canvas, EDGE) }
    val top = rows.first()
    val bottom = rows.last()
    val probe = top + (bottom - top) / 3
    val columns = (0 until width).filter { differs(at(it, probe), canvas, EDGE) }
    val face = at(middle, top + FACE_PROBE)
    val margin = (SheetMargin.value * density).toInt()
    val start = columns.first() + margin
    val end = columns.last() - margin
    // Each line inside the margins: a face where most of it differs from the sheet's face, else empty where nothing
    // does, else words or glyphs. A face thinner than a control's corner is a line drawn across, such as a chart's.
    val kinds =
        (top + margin until bottom - margin).map { y ->
            val drawn = (start..end).count { x -> differs(at(x, y), face, INK) }
            when {
                drawn >= (end - start) * FACE_SHARE -> Line.Face
                drawn == 0 -> Line.Empty
                else -> Line.Words
            }
        }
    // The head holds no face, however much of a line a long title on one line covers: it ends at the first room as
    // tall as the gap under it ([SheetGap]), within a pixel's rounding, and its glyph, words and switch read as words.
    val under = (SheetGap.value * density).roundToInt() - 1
    val head =
        kinds.indices.firstOrNull { index -> (index until index + under).all { kinds.getOrNull(it) == Line.Empty } }
    val runs = mutableListOf<Run>()
    kinds.forEachIndexed { index, read ->
        val kind = if (head == null || index < head) Line.Words else read
        val last = runs.lastOrNull()
        if (last != null && last.kind == kind) last.end = index + 1 else runs += Run(kind, index, index + 1)
    }
    val thin = THIN * density
    runs.filter { it.kind == Line.Face && it.end - it.start < thin }.forEach { it.kind = Line.Words }
    val faces =
        runs.filter { it.kind == Line.Face }.map { run ->
            val y = top + margin + run.start
            val middles = inkMiddles(at, y until top + margin + run.end, start, end, density)
            SheetFace(height = (run.end - run.start) / density, middles = middles.map { (it - y) / density })
        }
    val joined = runs.fold(mutableListOf<Run>()) { all, run ->
        all.also { if (it.lastOrNull()?.kind == run.kind) it.last().end = run.end else it += run }
    }
    val gaps =
        joined.indices
            .filter { index ->
                joined[index].kind == Line.Empty &&
                    joined.getOrNull(index - 1)?.kind == Line.Face &&
                    joined.getOrNull(index + 1)?.kind == Line.Face
            }.map { (joined[it].end - joined[it].start) / density }
    return SheetRhythm(faces = faces, gaps = gaps)
}

// The middle of each run of lines of a face, [lines], on which something is drawn on it, words, a glyph or a mark,
// clear of its rounded corners; runs closer than a row's words keep to each other are one row's, such as a name over
// its detail.
private fun inkMiddles(at: (Int, Int) -> Int, lines: IntRange, start: Int, end: Int, density: Float): List<Float> {
    val corner = (CORNER * density).toInt()
    // The face's own colour, the one most of its middle line has, as a chosen part of tabs covers less of it.
    val middle = (lines.first + lines.last) / 2
    val face = (start..end).map { x -> at(x, middle) }.groupingBy { it }.eachCount().maxBy { it.value }.key
    val inked = lines.filter { y -> (start + corner..end - corner).any { x -> differs(at(x, y), face, STROKE) } }
    val apart = WORDS_APART * density
    val runs = mutableListOf<IntRange>()
    inked.forEach { y ->
        val last = runs.lastOrNull()
        if (last != null && y - last.last <= apart) runs[runs.lastIndex] = last.first..y else runs += y..y
    }
    return runs.map { (it.first + it.last + 1) / 2f }
}

private enum class Line { Face, Empty, Words }

private class Run(var kind: Line, val start: Int, var end: Int)

private fun differs(a: Int, b: Int, by: Int): Boolean =
    abs((a shr RED and BYTE) - (b shr RED and BYTE)) +
        abs((a shr GREEN and BYTE) - (b shr GREEN and BYTE)) +
        abs((a and BYTE) - (b and BYTE)) > by

// How much of a line inside the margins a face covers at least: more than words ever do, less than four tiles that
// share a row with a control's gap between them cover on the first line of their rounded corners.
private const val FACE_SHARE = 0.5f

// How much a pixel differs from the canvas to belong to the sheet, from the sheet's face to be drawn on it, and from a
// face to be a stroke on it, a letter's, a glyph's or a mark's, as the sum of its channels' differences.
private const val EDGE = 18
private const val INK = 9
private const val STROKE = 100

// Where the face is read below the sheet's top edge, in pixels.
private const val FACE_PROBE = 4

// The thickest line drawn across a sheet that is no face, in dp: less than any control's corner.
private const val THIN = 8f

// How far in from a face's ends its strokes are read, clear of its rounded corners, in dp.
private const val CORNER = 20f

// The most room between two runs of strokes of one row, such as a name and the detail under it, in dp: less than
// the least between the words of two rows.
private const val WORDS_APART = 14f

// How far the middle of a row's strokes may lie from the row's middle, in dp: as far as a letter's tail or an accent
// draws them down or up.
private const val MIDDLE_SLACK = 3f

// The steps in which the height of a row past two lines is read, in dp.
private const val STEP = 0.5f

private const val RED = 16
private const val GREEN = 8
private const val BYTE = 0xFF
