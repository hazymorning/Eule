package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import kotlin.math.max
import kotlin.math.min

/**
 * Where words end: the foot of a text, under the air its last line keeps below its letters. A layout has it where the
 * lowest of its texts ends, as it has its texts' baselines; [Text] gives it to every text of the kit.
 */
internal val WordsEnd: HorizontalAlignmentLine = HorizontalAlignmentLine(::max)

/**
 * Where a control that stands beside words ends: the foot of a slider. A layout has it where the lowest of them ends;
 * [endingOnWords] ends no higher, so such a control beside a last line of words keeps its whole height.
 */
internal val ControlEnd: HorizontalAlignmentLine = HorizontalAlignmentLine(::max)

/** Gives the element, a text, [WordsEnd] at its foot. */
internal fun Modifier.endOfWords(): Modifier = endingLine(WordsEnd)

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
