package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import io.github.hazymorning.zuhause.design.Formats

/**
 * A lead and a value joined with `Formats.SEPARATOR` on one line when both fit (components 0.4),
 * else the lead on the first line, cut with "…", and the value whole on a second line of its own.
 * Either may be null; one part alone takes one line, the lead cut and the value whole.
 */
@Composable
public fun LeadAndValue(
    lead: String?,
    value: String?,
    style: TextStyle,
    colour: ColorProducer,
    modifier: Modifier = Modifier,
) {
    val joined = listOfNotNull(lead, value).joinToString(Formats.SEPARATOR)
    Layout(
        modifier = modifier.clearAndSetSemantics { contentDescription = joined },
        content = {
            AppText(text = joined, style = style, colour = colour, maxLines = 1)
            AppText(text = lead.orEmpty(), style = style, colour = colour, maxLines = 1)
            AppText(text = value.orEmpty(), style = style, colour = colour)
        },
    ) { measurables, constraints ->
        val (both, first, second) = measurables
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val fits = lead == null || value == null || both.maxIntrinsicWidth(Constraints.Infinity) <= constraints.maxWidth
        val lines =
            when {
                fits && value == null -> listOf(first.measure(loose))
                fits && lead == null -> listOf(second.measure(loose))
                fits -> listOf(both.measure(loose))
                else -> listOf(first.measure(loose), second.measure(loose))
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
