package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.TextUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Where words end: the foot of a text, under the air its last line keeps below its letters. A layout has it where the
 * lowest of its texts ends, as it has its texts' baselines; [Text] gives it to every text of the kit.
 */
internal val WordsEnd: HorizontalAlignmentLine = HorizontalAlignmentLine(::max)

/**
 * Where words start: the top of their first line's capitals, under the air that line keeps over them, as their foot
 * lies over the air under their last ([WordsEnd]). A layout has it where the highest of its texts' capitals start.
 */
internal val CapitalsTop: HorizontalAlignmentLine = HorizontalAlignmentLine(::min)

// The top of a text, from which the air over its capitals is measured: a layout has it where its highest text starts.
private val WordsTop: HorizontalAlignmentLine = HorizontalAlignmentLine(::min)

/**
 * Where a control that stands beside words ends: the foot of a slider. A layout has it where the lowest of them ends;
 * [endingOnWords] ends no higher, so such a control beside a last line of words keeps its whole height.
 */
internal val ControlEnd: HorizontalAlignmentLine = HorizontalAlignmentLine(::max)

/**
 * Marks the element, a text set in [size], as words: [WordsEnd] at its foot and, where [isSized], its capitals' top
 * ([CapitalsTop]), Geologica's capitals ([CAPITALS]) over its first baseline. A text that shrinks to fit its line is
 * not, as its capitals are smaller than its size says.
 */
internal fun Modifier.ofWords(size: TextUnit, isSized: Boolean): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val baseline = placeable[FirstBaseline]
        val lines =
            buildMap<AlignmentLine, Int> {
                put(WordsEnd, placeable.height)
                if (isSized && baseline != AlignmentLine.Unspecified) {
                    put(WordsTop, 0)
                    put(CapitalsTop, (baseline - size.toPx() * CAPITALS).roundToInt().coerceAtLeast(0))
                }
            }
        layout(placeable.width, placeable.height, lines) { placeable.place(0, 0) }
    }

/** Gives the element, a control that may stand beside words, [ControlEnd] at its foot. */
internal fun Modifier.endOfControl(): Modifier = endingLine(ControlEnd)

private fun Modifier.endingLine(line: HorizontalAlignmentLine): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height, mapOf(line to placeable.height)) { placeable.place(0, 0) }
    }

/**
 * Ends the element, where words end it, on the baseline of their last line, without the air that line keeps under its
 * letters, so that what comes under it, such as a sheet's margin, is measured from the letters, as it is beside them.
 * Letters that reach below the line, such as a g, hang into that room, as they do in print. A control beside that line
 * that marks its end ([ControlEnd]), such as a slider beside its value, keeps its whole height where it reaches lower.
 * An element that ends in anything else, a block's fill or a button, ends where it would. For the end of a sheet's
 * content where nothing but words and such controls can stand beside its last line: a button centred beside a taller
 * line, such as a switch beside a large value, would reach below it. Words that unfold under it, still clipped, keep
 * it no taller than it is.
 */
public fun Modifier.endingOnWords(): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val baseline = placeable[LastBaseline]
        val isWords = placeable[WordsEnd] >= placeable.height && baseline != AlignmentLine.Unspecified
        val height = if (isWords) min(max(baseline, placeable[ControlEnd]), placeable.height) else placeable.height
        layout(placeable.width, height) { placeable.place(0, 0) }
    }

/**
 * Starts the element, where words start it, at the top of their first line's capitals, without the air that line
 * keeps over them, so that what lies over it, such as a sheet's margin, is measured from the letters, as it is beside
 * them and under them ([endingOnWords]). Accents over a capital rise into that room, as letters under the line hang
 * into the room under them. An element that starts with anything else, a block's fill or a button, starts where it
 * would. For the start of a sheet's head, where nothing but words stands beside its first line.
 */
public fun Modifier.startingOnCapitals(): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val air = if (placeable[WordsTop] == 0) placeable[CapitalsTop] else 0
        layout(placeable.width, placeable.height - air) { placeable.place(0, -air) }
    }

// How high Geologica's capitals stand over their baseline, in em: 1400 of the 2000 units of its em (OS/2 sCapHeight).
private const val CAPITALS = 0.7f
