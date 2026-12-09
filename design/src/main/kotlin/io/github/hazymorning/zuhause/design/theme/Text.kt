package io.github.hazymorning.zuhause.design.theme

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isSpecified
import io.github.hazymorning.zuhause.design.Formats

/**
 * A text in one of the kit's [TextStyles]; a large title's spaces stand a little wider, as its style says, and the dot
 * of each [Formats.SEPARATOR] stands [SEPARATOR_GAP] sp off the words on either side and keeps to the words before it,
 * so that a line that wraps there ends on the dot rather than starting with it. What runs past its last line ends
 * in an ellipsis. A text of more than one line keeps its words whole and hyphenates a word that is wider than its
 * line, and only such a word ([WholeWords]). A text that [fits], a value such as a temperature, which must not be cut,
 * stays whole on one line: where the line is too narrow for it, it shrinks, by as little as it needs and as far as
 * three quarters of its size, and ends in an ellipsis only past that. Its foot is marked as where its words end
 * ([WordsEnd]), so that a block it ends can end on its last baseline ([endingOnWords]), and its capitals' top as where
 * they start ([CapitalsTop]), so that a block it starts can start on them ([startingOnCapitals]).
 */
@Composable
public fun Text(
    text: String,
    style: TextStyle,
    colour: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign = TextAlign.Unspecified,
    fits: Boolean = false,
) {
    val extra = wordSpacing(style)
    val tracking = style.letterSpacing
    val size = style.fontSize
    val spaced = remember(text, extra, tracking, size) { spaced(text, extra, tracking, size) }
    val merged = style.merge(color = colour, textAlign = align)
    val overflow = TextOverflow.Ellipsis
    val ended = modifier.ofWords(size = size, isSized = !fits)
    when {
        fits -> {
            val fit = remember(size) { TextAutoSize.StepBased(minFontSize = size * FIT_FLOOR, maxFontSize = size) }
            BasicText(
                text = spaced ?: AnnotatedString(text),
                modifier = ended,
                style = merged,
                overflow = overflow,
                maxLines = 1,
                autoSize = fit,
            )
        }

        maxLines > 1 -> {
            WholeWords(text = spaced ?: AnnotatedString(text), style = merged, maxLines = maxLines, modifier = ended)
        }

        spaced == null -> {
            BasicText(text = text, modifier = ended, style = merged, overflow = overflow, maxLines = maxLines)
        }

        else -> {
            BasicText(text = spaced, modifier = ended, style = merged, overflow = overflow, maxLines = maxLines)
        }
    }
}

/**
 * [text] in lines broken between whole words, unless one word is wider than a line: then hyphenated, as a cut at any
 * letter ("Wohnzimmerdeckenleuc / hte") reads worse than a hyphen. Hyphenated, its lines break as its style breaks
 * them, a heading's balanced ("Abend- / stimmung"), where the whole text fits them; where it does not, each line takes
 * as many words as fit it and only the end is cut, as balancing lines that are cut off would break a short word too
 * ("Steckdo- / se Weihnac…" becomes "Steckdose / Weihnachts…"). All three are composed, and the measure picks one
 * by the widest word and, hyphenated, by whether its lines hold the text, before anything is drawn; a screen reader
 * reads the text once.
 */
@Composable
private fun WholeWords(text: AnnotatedString, style: TextStyle, maxLines: Int, modifier: Modifier) {
    val hyphenated = remember(style) { style.copy(hyphens = Hyphens.Auto) }
    val filled = remember(style) { style.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Simple) }
    val measurer = rememberTextMeasurer(cacheSize = 1)
    val policy =
        remember(text, hyphenated, maxLines, measurer) {
            WholeWordsPolicy { width ->
                val layout =
                    measurer.measure(
                        text = text,
                        style = hyphenated,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = maxLines,
                        constraints = Constraints(maxWidth = width),
                    )
                !layout.didOverflowHeight
            }
        }
    Layout(
        content = {
            BasicText(text = text, style = style, overflow = TextOverflow.Ellipsis, maxLines = maxLines)
            BasicText(text = text, style = hyphenated, overflow = TextOverflow.Ellipsis, maxLines = maxLines)
            BasicText(text = text, style = filled, overflow = TextOverflow.Ellipsis, maxLines = maxLines)
        },
        modifier = modifier.clearAndSetSemantics { this.text = text },
        measurePolicy = policy,
    )
}

// Measures and places the whole words' text, or where a word is wider than the width the hyphenated one, where
// [isHeld] says its lines hold all of it at that width, else the filled one. Its intrinsic sizes are those of the one
// it would place.
private class WholeWordsPolicy(private val isHeld: (width: Int) -> Boolean) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val placeable = measurables[shown(measurables, constraints.maxWidth)].measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables[shown(measurables, width)].minIntrinsicHeight(width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables[shown(measurables, width)].maxIntrinsicHeight(width)

    // Hyphenated, the text fits a narrower width than its widest word.
    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables[HYPHENATED].minIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables[WHOLE].maxIntrinsicWidth(height)

    // The whole words where the widest word, their least width, fits [width]; else hyphenated, balanced or filled.
    private fun shown(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val widest = measurables[WHOLE].minIntrinsicWidth(Constraints.Infinity)
        return when {
            width == Constraints.Infinity || widest <= width -> WHOLE
            isHeld(width) -> HYPHENATED
            else -> FILLED
        }
    }
}

// How far a text that fits its line shrinks at most: to three quarters of its size.
private const val FIT_FLOOR = 0.75f

private const val WHOLE = 0
private const val HYPHENATED = 1
private const val FILLED = 2

// [text] with its spaces set apart, or null where none is: each space of a large title tracked by [extra] over the
// letters' [tracking], and the two spaces around each separator's dot widened to part it evenly from its words, the
// first of them one that does not break, so that the dot stays with the words before it.
private fun spaced(text: String, extra: TextUnit, tracking: TextUnit, size: TextUnit): AnnotatedString? {
    val widens = extra.isSpecified && ' ' in text
    val separates = size.isSp && Formats.SEPARATOR in text
    if (!widens && !separates) return null
    return buildAnnotatedString {
        append(if (separates) text.replace(Formats.SEPARATOR, GLUED_SEPARATOR) else text)
        if (widens) {
            val spacing = (tracking.value + extra.value).em
            text.forEachIndexed { index, character ->
                if (character == ' ') addStyle(SpanStyle(letterSpacing = spacing), start = index, end = index + 1)
            }
        }
        if (separates) {
            val gap = SpanStyle(letterSpacing = (SEPARATOR_GAP / size.value - SPACE_AND_BEARING).em)
            var at = text.indexOf(Formats.SEPARATOR)
            while (at >= 0) {
                addStyle(gap, start = at, end = at + 1)
                addStyle(gap, start = at + Formats.SEPARATOR.length - 1, end = at + Formats.SEPARATOR.length)
                at = text.indexOf(Formats.SEPARATOR, startIndex = at + Formats.SEPARATOR.length)
            }
        }
    }
}

/**
 * [text] as [Text] sets it on one line in [style], its spaces and separators set apart as there, so that what lays out
 * words of its own, such as Home's head, measures them as they will show.
 */
internal fun setWords(text: String, style: TextStyle): AnnotatedString =
    spaced(text, wordSpacing(style), style.letterSpacing, style.fontSize) ?: AnnotatedString(text)

// How far a separator's dot stands off the words on either side, in sp.
private const val SEPARATOR_GAP = 6f

// The separator as a text sets it: the space before its dot one that does not break.
private val GLUED_SEPARATOR = Formats.SEPARATOR.replaceFirst(' ', '\u00A0')

// What parts a dot from a word without help, in em: Geologica's space and the side bearing of its middle dot.
private const val SPACE_AND_BEARING = 0.3f
