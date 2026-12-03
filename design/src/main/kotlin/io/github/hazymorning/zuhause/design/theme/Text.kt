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
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isSpecified

/** A text in one of the kit's [TextStyles]; a large title's spaces stand a little wider, as its style says. */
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
    val spaced =
        remember(text, extra, tracking) {
            if (extra.isSpecified && ' ' in text) widened(text, spacing = tracking.value + extra.value) else null
        }
    val merged = style.merge(color = colour, textAlign = align)
    val overflow = TextOverflow.Ellipsis
    if (spaced == null) {
        BasicText(text = text, modifier = modifier, style = merged, overflow = overflow, maxLines = maxLines)
    } else {
        BasicText(text = spaced, modifier = modifier, style = merged, overflow = overflow, maxLines = maxLines)
    }
}

// [text] with each space tracked by [spacing] em instead of the letters' tracking.
private fun widened(text: String, spacing: Float): AnnotatedString =
    buildAnnotatedString {
        append(text)
        text.forEachIndexed { index, character ->
            if (character == ' ') addStyle(SpanStyle(letterSpacing = spacing.em), start = index, end = index + 1)
        }
    }
