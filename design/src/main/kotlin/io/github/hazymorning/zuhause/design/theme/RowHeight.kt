package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density

/**
 * The height of a row of a list or a group, from its words and the room over and under them ([Spacing.related]): a
 * control's ([Sizes.control]) while they take one line; a row of two lines' ([Sizes.detailRow]) while they take two,
 * as a name over its line of detail does ([hasDetail]) at any font scale; and past that taller than its words by as
 * much again as a row of two lines is taller than a row of one, so that every further line keeps about the room two
 * lines keep. Rows thus step from one height to the next and never stand a few dp apart, and a long name that breaks
 * is never squeezed; the words stand in the middle. It goes after the row's touch and face, so they reach over all of
 * it.
 */
internal fun Modifier.rowHeight(hasDetail: Boolean = false): Modifier =
    layout { measurable, constraints ->
        val words = measurable.measure(constraints.copy(minHeight = 0))
        val height = rowStep(words = words.height, hasDetail = hasDetail).coerceIn(
            constraints.minHeight,
            constraints.maxHeight,
        )
        layout(words.width, height) { words.place(x = 0, y = (height - words.height) / 2) }
    }

/** The height of a row ([rowHeight]) whose words, with their room over and under them, are [words] pixels tall. */
internal fun Density.rowStep(words: Int, hasDetail: Boolean = false): Int {
    val oneLine = Sizes.control.roundToPx()
    val twoLines = Sizes.detailRow.roundToPx()
    return when {
        !hasDetail && words <= oneLine -> oneLine
        words <= twoLines -> twoLines
        else -> words + twoLines - oneLine
    }
}
