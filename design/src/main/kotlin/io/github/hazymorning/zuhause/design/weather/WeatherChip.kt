package io.github.hazymorning.zuhause.design.weather

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.state.Placeholder
import io.github.hazymorning.zuhause.design.theme.Lift
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.block
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The weather now, small, at the end of Home's head, set into the page as a block is ([block]): the [glyph] of the
 * weather, alive, on a disc of the weather's [tone], the one face with a colour of its own, which turns softly with the
 * weather and stands raised off the block as the round action of a tile that is off does ([Lift.Control]); beside it
 * the [temperature] outside over its [condition] in words, two lines, as the home's name and the day are at the start
 * of the head. Like every surface it keeps a surface's inset ([Spacing.inset]) on all sides, which
 * keeps the disc around the capsule's own centre. The words tell the weather only where they fit whole in the room
 * the chip is given, never cut short; the temperature alone is the least it asks. A tap opens the weather ([onTap]);
 * a screen reader reads it as [description] says it.
 */
@Composable
public fun WeatherChip(
    temperature: String,
    condition: String?,
    glyph: Glyph,
    tone: WeatherTone,
    description: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = Zuhause.colours
    val disc by animateColorAsState(colours.weather(tone), Motion.weather(), label = "weather")
    Row(
        modifier =
        modifier
            .tappable(onTap = onTap, label = stringResource(R.string.control_details))
            .clearAndSetSemantics { contentDescription = description }
            .block(CircleShape)
            .padding(Spacing.inset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        Box(
            modifier =
            Modifier
                .size(Sizes.nowDisc)
                .raisedBy(raise = 1f, face = disc, shape = CircleShape, lift = Lift.Control),
            contentAlignment = Alignment.Center,
        ) {
            WeatherIcon(glyph = glyph, tint = colours.textPrimary, size = Sizes.nowGlyph)
        }
        Layout(
            content = {
                Text(text = temperature, style = Zuhause.type.title, colour = colours.textPrimary, maxLines = 1)
                if (condition != null) {
                    Text(text = condition, style = Zuhause.type.label, colour = colours.textSecondary, maxLines = 1)
                }
            },
            measurePolicy = WholeLinesPolicy,
        )
    }
}

/**
 * The place of the weather now while the home loads: a capsule as tall as [WeatherChip], its disc and its inset, and
 * about as wide as the chip is with the weather in a short word, breathing as every placeholder does, so that the head
 * keeps its height as the weather comes.
 */
@Composable
public fun WeatherChipPlaceholder(modifier: Modifier = Modifier) {
    val height = Sizes.nowDisc + Spacing.inset * 2
    Placeholder(modifier = modifier.size(width = height * PLACE_WIDTH, height = height), shape = CircleShape)
}

// How many of its heights wide the weather's place is: as wide as the chip with a short word.
private const val PLACE_WIDTH = 1.75f

// Stacks the lines it holds: the first always, each further one only where it fits the width whole. The first alone
// is the least width it asks, all of them on their lines the most.
private object WholeLinesPolicy : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val lines = shown(measurables, constraints.maxWidth).map { it.measure(loose) }
        val width = constraints.constrainWidth(lines.maxOf { it.width })
        return layout(width, constraints.constrainHeight(lines.sumOf { it.height })) {
            var y = 0
            lines.forEach { line ->
                line.place(x = 0, y = y)
                y += line.height
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.first().maxIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.maxOf { it.maxIntrinsicWidth(height) }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        shown(measurables, width).sumOf { it.minIntrinsicHeight(width) }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        shown(measurables, width).sumOf { it.maxIntrinsicHeight(width) }

    private fun <M : IntrinsicMeasurable> shown(lines: List<M>, width: Int): List<M> =
        lines.filterIndexed { index, line ->
            index == 0 || width == Constraints.Infinity || line.maxIntrinsicWidth(Constraints.Infinity) <= width
        }
}
