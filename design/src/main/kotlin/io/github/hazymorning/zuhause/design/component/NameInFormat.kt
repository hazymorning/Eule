package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.Constraints
import java.text.BreakIterator
import kotlin.math.ceil

/** Where a format string takes the name: pass it as the name's argument, then fit with [rememberNameInFormat]. */
internal const val NAME_SLOT: String = "￼"

private const val ELLIPSIS = "…"

/**
 * [format] with [name] in its [NAME_SLOT], the name shortened at a grapheme boundary and ended with
 * "…" until the whole text fits [maxLines] lines of [maxWidth] px with [reserve] px free after its
 * last line (components 5.2, 7.3): the format's own words are never cut.
 */
@Composable
internal fun rememberNameInFormat(
    name: String,
    format: String,
    style: TextStyle,
    maxWidth: Int,
    maxLines: Int,
    reserve: Int = 0,
): String {
    val measurer = rememberTextMeasurer()
    return remember(name, format, style, maxWidth, maxLines, reserve, measurer) {
        // Measured without hyphenation, so the fitted text never breaks inside a word.
        val plain = style.copy(hyphens = Hyphens.None)
        val fit = Fit(measurer = measurer, style = plain, maxWidth = maxWidth, maxLines = maxLines, reserve = reserve)
        fitName(fit = fit, name = name, format = format)
    }
}

private class Fit(
    val measurer: TextMeasurer,
    val style: TextStyle,
    val maxWidth: Int,
    val maxLines: Int,
    val reserve: Int,
) {
    fun holds(text: String): Boolean {
        if (maxWidth == Constraints.Infinity) return true
        val layout =
            measurer.measure(
                text = text,
                style = style,
                maxLines = maxLines,
                constraints = Constraints(maxWidth = maxWidth),
            )
        return !layout.hasVisualOverflow &&
            ceil(layout.getLineRight(layout.lineCount - 1)).toInt() + reserve <= maxWidth
    }
}

private fun fitName(fit: Fit, name: String, format: String): String {
    val whole = format.replace(oldValue = NAME_SLOT, newValue = name)
    if (fit.holds(whole)) return whole
    val ends = graphemeEnds(name)
    // The longest start of the name that still fits, found by bisection over grapheme ends.
    var low = 0
    var high = ends.size - 1
    var best = format.replace(oldValue = NAME_SLOT, newValue = ELLIPSIS)
    while (low <= high) {
        val middle = (low + high) / 2
        val shortened = name.substring(startIndex = 0, endIndex = ends[middle]).trimEnd() + ELLIPSIS
        val text = format.replace(oldValue = NAME_SLOT, newValue = shortened)
        if (fit.holds(text)) {
            best = text
            low = middle + 1
        } else {
            high = middle - 1
        }
    }
    return best
}

// The end index of every grapheme of [text] but the last, in order.
private fun graphemeEnds(text: String): List<Int> {
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(text)
    return generateSequence(iterator.next()) { iterator.next() }
        .takeWhile { it != BreakIterator.DONE && it < text.length }
        .toList()
}
