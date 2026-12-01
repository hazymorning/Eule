package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Formats

/**
 * A lead and a value joined with `Formats.SEPARATOR` (components 0.4), in this order of preference:
 * both on one line when they fit; else the lead on the first line, cut with "…", and the value whole
 * on a second line of its own; else, when the value alone is longer than a line, the value alone on
 * the lines it needs. A state value is never cut; a value that [valueIsName] is cut with "…" at the
 * end of its second line. Either part may be null. TalkBack reads both whole.
 */
@Composable
public fun LeadAndValue(
    lead: String?,
    value: String?,
    style: TextStyle,
    colour: ColorProducer,
    modifier: Modifier = Modifier,
    valueIsName: Boolean = false,
) {
    val joined = listOfNotNull(lead, value).joinToString(Formats.SEPARATOR)
    val valueLines = if (valueIsName) NAME_LINES else Int.MAX_VALUE
    val valueLocale = if (valueIsName) AppTheme.nameLocale else null
    Layout(
        modifier = modifier.clearAndSetSemantics { contentDescription = joined },
        content = {
            AppText(text = joined, style = style, colour = colour, maxLines = 1)
            AppText(text = lead.orEmpty(), style = style, colour = colour, maxLines = 1)
            AppText(
                text = value.orEmpty(),
                style = style,
                colour = colour,
                maxLines = valueLines,
                nameLocale = valueLocale,
            )
        },
    ) { measurables, constraints ->
        val (both, first, second) = measurables
        val loose = constraints.copy(minWidth = 0, minHeight = 0)

        fun fits(part: Measurable) = part.maxIntrinsicWidth(Constraints.Infinity) <= constraints.maxWidth
        val lines =
            when {
                value == null -> listOf(first.measure(loose))
                lead == null -> listOf(second.measure(loose))
                fits(both) -> listOf(both.measure(loose))
                fits(second) -> listOf(first.measure(loose), second.measure(loose))
                else -> listOf(second.measure(loose))
            }
        val width = constraints.constrainWidth(lines.maxOf { it.width })
        val height = constraints.constrainHeight(lines.sumOf { it.height })
        layout(width, height) {
            var y = 0
            lines.forEach { line ->
                line.placeRelative(0, y)
                y += line.height
            }
        }
    }
}

private const val NAME_LINES = 2
