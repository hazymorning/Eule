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
 * [content]'s items in rows of equal shares of the width, a row as high as its tallest item. The
 * count per row is the first of [columns] at which every item gets at least its own least width (its
 * widest word in its style at the current scale, components 0.7), else the last of them. A last row
 * with fewer items keeps the share and starts at the start edge.
 */
@Composable
internal fun TileGrid(columns: List<Int>, gap: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val width = constraints.maxWidth
        val least = measurables.maxOfOrNull { it.minIntrinsicWidth(Constraints.Infinity) } ?: 0
        val count =
            columns.firstOrNull { share(width = width, columns = it, gap = gapPx) >= least } ?: columns.last()
        val share = share(width = width, columns = count, gap = gapPx)
        val rows = measurables.chunked(count)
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
 * or [second] with [fillsSecond]) and both are centred vertically. Stacked, [second] stands at the
 * end edge when [isStackEndAligned].
 */
@Composable
internal fun RowOrStack(
    gap: Dp,
    stackGap: Dp,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    fillsSecond: Boolean = false,
    isStackEndAligned: Boolean = false,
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
            stacked(
                start = start,
                end = end,
                gap = stackGap.roundToPx(),
                constraints = constraints,
                isEndAligned = isStackEndAligned,
            )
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

// [end] under [start], [gap] apart, [start] at the start edge and [end] at the start or end edge.
private fun MeasureScope.stacked(
    start: Measurable,
    end: Measurable,
    gap: Int,
    constraints: Constraints,
    isEndAligned: Boolean,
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
        endPlaceable.placeRelative(x = if (isEndAligned) constraints.maxWidth - endPlaceable.width else 0, y = top)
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

/**
 * [content]'s items in one row while they fit with at least [leastGap] between them: with [isSpread]
 * spread with equal space between, the first and last at the edges, else [leastGap] apart from the
 * start edge. Where they do not fit, they wrap, start-aligned, [wrapGap] apart both ways
 * (components 0.7). Each item keeps its own width (a column widens to its longest word).
 */
@Composable
internal fun SpreadOrWrap(
    leastGap: Dp,
    wrapGap: Dp,
    isSpread: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val width = constraints.maxWidth
        val total = placeables.sumOf { it.width }
        val least = leastGap.roundToPx()
        if (total + least * (placeables.size - 1) <= width) {
            val spaces = placeables.size - 1
            val gap = if (isSpread && spaces > 0) (width - total) / spaces.toFloat() else least.toFloat()
            val height = placeables.maxOfOrNull { it.height } ?: 0
            layout(width = width, height = height) {
                var x = 0f
                placeables.forEach { placeable ->
                    placeable.placeRelative(x = x.toInt(), y = 0)
                    x += placeable.width + gap
                }
            }
        } else {
            wrapped(placeables = placeables, gap = wrapGap.roundToPx(), width = width)
        }
    }
}

// [placeables] in rows from the start edge, [gap] apart both ways.
private fun MeasureScope.wrapped(placeables: List<Placeable>, gap: Int, width: Int): MeasureResult {
    val rows = mutableListOf(mutableListOf<Placeable>())
    var rowWidth = 0
    placeables.forEach { placeable ->
        val row = rows.last()
        if (row.isNotEmpty() && rowWidth + gap + placeable.width > width) {
            rows += mutableListOf(placeable)
            rowWidth = placeable.width
        } else {
            rowWidth += (if (row.isEmpty()) 0 else gap) + placeable.width
            row += placeable
        }
    }
    val height = rows.sumOf { row -> row.maxOf { it.height } } + gap * (rows.size - 1)
    return layout(width = width, height = height) {
        var y = 0
        rows.forEach { row ->
            var x = 0
            row.forEach { placeable ->
                placeable.placeRelative(x = x, y = y)
                x += placeable.width + gap
            }
            y += row.maxOf { it.height } + gap
        }
    }
}
