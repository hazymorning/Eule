package io.github.hazymorning.zuhause.design.theme

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isSpecified
import io.github.hazymorning.zuhause.design.Formats

/**
 * A text in one of the kit's [TextStyles]; a large title's spaces stand a little wider, as its style says, and the dot
 * of each [Formats.SEPARATOR] stands [SEPARATOR_GAP] sp off the words on either side.
 */
@Composable
public fun Text(
    text: String,
    style: TextStyle,
    colour: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign = TextAlign.Unspecified,
) {
    val extra = wordSpacing(style)
    val tracking = style.letterSpacing
    val size = style.fontSize
    val spaced = remember(text, extra, tracking, size) { spaced(text, extra, tracking, size) }
    val merged = style.merge(color = colour, textAlign = align)
    val overflow = TextOverflow.Ellipsis
    if (spaced == null) {
        BasicText(text = text, modifier = modifier, style = merged, overflow = overflow, maxLines = maxLines)
    } else {
        BasicText(text = spaced, modifier = modifier, style = merged, overflow = overflow, maxLines = maxLines)
    }
}

// [text] with its spaces set apart, or null where none is: each space of a large title tracked by [extra] over the
// letters' [tracking], and the two spaces around each separator's dot widened to part it evenly from its words.
private fun spaced(text: String, extra: TextUnit, tracking: TextUnit, size: TextUnit): AnnotatedString? {
    val widens = extra.isSpecified && ' ' in text
    val separates = size.isSp && Formats.SEPARATOR in text
    if (!widens && !separates) return null
    return buildAnnotatedString {
        append(text)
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

// How far a separator's dot stands off the words on either side, in sp.
private const val SEPARATOR_GAP = 6f

// What parts a dot from a word without help, in em: Geologica's space and the side bearing of its middle dot.
private const val SPACE_AND_BEARING = 0.3f
