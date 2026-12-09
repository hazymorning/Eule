package io.github.hazymorning.zuhause.design.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * The widths a page's rows are built from, so that what lies under one another shares its lines: the [column] of a
 * tile, [perRow] of them side by side in the [width] between the page's margins; a [half] column, two of which with
 * the gap between them make a column; the [wide] step of three halves, a tile and a half; and a [room]'s card in
 * Home's row of rooms, a little less than three quarters of that. A row that scrolls sideways sets its items by them.
 */
@Immutable
public data class Columns(val width: Dp, val perRow: Int) {
    public val column: Dp get() = (width - Spacing.item * (perRow - 1)) / perRow
    public val half: Dp get() = (width - Spacing.item * (HALVES - 1)) / HALVES
    public val wide: Dp get() = half * WIDE_HALVES + Spacing.item * (WIDE_HALVES - 1)
    public val room: Dp get() = wide * ROOM_SHARE
}

/**
 * The columns of a row [width] wide: [most] to a row, or as many fewer as it takes for a column to be no narrower
 * than [least] at the [fontScale].
 */
public fun columnsIn(
    width: Dp,
    fontScale: Float,
    most: Int = Counts.gridColumns,
    least: Dp = Sizes.tileColumn,
): Columns {
    val fitting = (most downTo 1).first { n -> n == 1 || (width - Spacing.item * (n - 1)) / n / fontScale >= least }
    return Columns(width = width, perRow = fitting)
}

/**
 * The width of an item of a row that scrolls sideways ([Carousel]) on a page of these columns, [usual] wide at font
 * scale 1: as much wider as its words grow at a larger one, so that they keep their room, but never so wide that the
 * next item leaves the row's sight ([Sizes.rowPeek]).
 */
@Composable
@ReadOnlyComposable
public fun Columns.grownWidth(usual: Dp): Dp {
    val grown = usual * LocalDensity.current.fontScale.coerceAtLeast(1f)
    return grown.coerceAtMost(width - Spacing.item - Sizes.rowPeek).coerceAtLeast(usual)
}

/** The columns of a page [pageWidth] wide, inside its margins. */
@Composable
@ReadOnlyComposable
public fun pageColumns(pageWidth: Dp): Columns =
    columnsIn(width = pageWidth - Spacing.page * 2, fontScale = LocalDensity.current.fontScale)

// A page's row is four halves wide, whatever its tiles' columns; the wide step takes three of them.
private const val HALVES = 4
private const val WIDE_HALVES = 3

// A room's card in Home's row of rooms is narrower than the wide step, so that more of the next room shows beside it.
private const val ROOM_SHARE = 0.72f
