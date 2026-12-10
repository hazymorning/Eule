package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * The words of a row: [start] and [end] centred on one line, [end] at the end, when both fit at their natural width
 * with a page's margin between them ([Spacing.page]), so that a value never crowds its name, or [end] is narrow, such
 * as a switch, so that [start] wraps beside it; else [end] under [start], at the start. A
 * settings row lays out its label and value so, and a dropdown's row its label and the option chosen, so that at a
 * large font scale a value moves under its label rather than end in an ellipsis. The words keep [room] over and under
 * them; an end that is no words, such as a switch, stands in the middle and keeps none, so that it never makes the
 * row taller.
 */
@Composable
internal fun SideOrStacked(
    modifier: Modifier,
    room: Dp,
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    Layout(contents = listOf(start, { Row { end() } }), modifier = modifier) { (starts, ends), constraints ->
        val width = constraints.maxWidth
        val gap = Spacing.page.roundToPx()
        val around = room.roundToPx()
        val endWidth = ends.single().maxIntrinsicWidth(constraints.maxHeight)
        val isNarrow = endWidth * NARROW_SHARE <= width
        val isSide = isNarrow || starts.single().maxIntrinsicWidth(constraints.maxHeight) + gap + endWidth <= width
        val startWidth = if (isSide) width - endWidth - gap else width
        val first = starts.single().measure(Constraints(maxWidth = startWidth))
        val second = ends.single().measure(Constraints(maxWidth = width))
        val stacked = around + first.height + Spacing.line.roundToPx() + second.height + around
        val side = maxOf(a = first.height + 2 * around, b = second.height)
        val height = maxOf(a = if (isSide) side else stacked, b = constraints.minHeight)
        layout(width, height) {
            if (isSide) {
                first.placeRelative(x = 0, y = (height - first.height) / 2)
                second.placeRelative(x = width - second.width, y = (height - second.height) / 2)
            } else {
                first.placeRelative(x = 0, y = around)
                second.placeRelative(x = 0, y = height - around - second.height)
            }
        }
    }
}

// An end at most a third of the row's width stays beside the start, which wraps.
private const val NARROW_SHARE = 3
