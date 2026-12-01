package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow

/** The only text in the app: a `TextStyles` token in a `Palette` role, cut with "…" after [maxLines]. */
@Composable
public fun AppText(
    text: String,
    style: TextStyle,
    colour: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
) {
    AppText(text = text, style = style, colour = { colour }, modifier = modifier, maxLines = maxLines)
}

/**
 * As above, with a colour read in the draw phase, so that an animated colour recomposes nothing.
 * [onTextLayout] gets the laid-out text, for a component that places something after its last glyph.
 */
@Composable
public fun AppText(
    text: String,
    style: TextStyle,
    colour: ColorProducer,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    onTextLayout: (TextLayoutResult) -> Unit = {},
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style,
        color = colour,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        // One line is cut where it overflows, not wrapped first and cut after its last whole word.
        softWrap = maxLines > 1,
        onTextLayout = onTextLayout,
    )
}
