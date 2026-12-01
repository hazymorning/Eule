package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.TextStyles

// Layouts that keep words whole at large font scales: where a row would break a word, its parts
// stand on lines of their own instead.

/**
 * [content]'s items in rows of [columns], each the same share of the width, a row as high as its
 * tallest item. A last row with fewer items keeps the share and starts at the start edge.
 */
@Composable
internal fun TileGrid(columns: Int, gap: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val width = constraints.maxWidth
        val share = share(width = width, columns = columns, gap = gapPx)
        val rows = measurables.chunked(columns)
        val placeables =
            rows.map { row ->
                val tallest = row.maxOf { it.minIntrinsicHeight(share) }
                row.map { it.measure(Constraints.fixed(width = share, height = tallest)) }
            }
        val height = placeables.sumOf { row -> row.maxOf { it.height } } + gapPx * (rows.size - 1)
        layout(width = width, height = height) {
            var y = 0
            placeables.forEach { row ->
                row.forEachIndexed { index, placeable -> placeable.placeRelative(x = index * (share + gapPx), y = y) }
                y += row.maxOf { it.height } + gapPx
            }
        }
    }
}

/** How many to a row: [normal], or [large] from `TextStyles.scaleOneColumn` (components 0.7). */
@Composable
@ReadOnlyComposable
internal fun columnsAtScale(normal: Int, large: Int): Int =
    if (TextStyles.fontScale >= TextStyles.scaleOneColumn) large else normal

/**
 * [first] and [second] side by side while they fit: [second] on one line beside [first]'s widest
 * word, or, with [fillsSecond], [first] at its own width beside [second] on one line. Else [second]
 * stands under [first], [stackGap] apart. Side by side, one takes what the other leaves ([first],
 * or [second] with [fillsSecond]) and both are centred vertically.
 */
@Composable
internal fun RowOrStack(
    gap: Dp,
    stackGap: Dp,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    fillsSecond: Boolean = false,
) {
    Layout(contents = listOf(first, second), modifier = modifier) { (firsts, seconds), constraints ->
        val start = firsts.single()
        val end = seconds.single()
        val (fixed, filling) = if (fillsSecond) start to end else end to start
        val height = constraints.maxHeight
        val fixedWidth = fixed.maxIntrinsicWidth(height)
        val need = if (fillsSecond) filling.maxIntrinsicWidth(height) else filling.minIntrinsicWidth(height)
        val rest = constraints.maxWidth - fixedWidth - gap.roundToPx()
        if (need <= rest) {
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val fixedPlaceable = fixed.measure(loose.copy(maxWidth = fixedWidth))
            val fillingPlaceable = filling.measure(loose.copy(minWidth = rest, maxWidth = rest))
            val pair = listOf(fixedPlaceable, fillingPlaceable)
            val ordered = if (fillsSecond) pair else pair.reversed()
            sideBySide(start = ordered.first(), end = ordered.last(), constraints = constraints)
        } else {
            stacked(start = start, end = end, gap = stackGap.roundToPx(), constraints = constraints)
        }
    }
}

// [start] and [end] in a row, at the two edges, centred vertically.
private fun MeasureScope.sideBySide(start: Placeable, end: Placeable, constraints: Constraints): MeasureResult {
    val width = constraints.maxWidth
    val height = maxOf(a = maxOf(a = start.height, b = end.height), b = constraints.minHeight)
    return layout(width = width, height = height) {
        start.place(x = 0, y = (height - start.height) / 2)
        end.place(x = width - end.width, y = (height - end.height) / 2)
    }
}

// [end] under [start], [gap] apart, both at the start edge.
private fun MeasureScope.stacked(
    start: Measurable,
    end: Measurable,
    gap: Int,
    constraints: Constraints,
): MeasureResult {
    val loose = constraints.copy(minWidth = 0, minHeight = 0)
    val startPlaceable = start.measure(loose)
    val endPlaceable = end.measure(loose)
    val top = startPlaceable.height + gap
    return layout(
        width = constraints.maxWidth,
        height = maxOf(a = top + endPlaceable.height, b = constraints.minHeight),
    ) {
        startPlaceable.place(x = 0, y = 0)
        endPlaceable.place(x = 0, y = top)
    }
}

private fun share(width: Int, columns: Int, gap: Int): Int = (width - gap * (columns - 1)) / columns

/** [content] where it fits the width on one line, else nothing: a label that can be left out. */
@Composable
internal fun OneLineOrNothing(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val label = measurables.single()
        val fits = label.maxIntrinsicWidth(constraints.maxHeight) <= constraints.maxWidth
        val placeable = if (fits) label.measure(constraints.copy(minWidth = 0)) else null
        layout(width = constraints.maxWidth, height = placeable?.height ?: 0) { placeable?.place(x = 0, y = 0) }
    }
}
