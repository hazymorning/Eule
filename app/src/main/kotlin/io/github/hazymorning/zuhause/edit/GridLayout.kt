package io.github.hazymorning.zuhause.edit

import androidx.compose.ui.unit.IntRect

/** What a grid's last measure found: each card's place, its height alone, and which cards take a row of their own. */
internal class GridLayout<K>(
    val metrics: Metrics,
    val slots: Map<K, IntRect>,
    val heights: Map<K, Int>,
    val wide: Map<K, Boolean>,
) {
    val height: Int get() = slots.values.maxOfOrNull { it.bottom } ?: 0

    /** The places the cards would take in [order]. */
    fun slotsFor(order: List<K>): Map<K, IntRect> =
        slotsOf(order = order, isWide = wide::getValue, heightOf = heights::getValue, metrics = metrics)

    /** A grid's width, the gap between its cards and how many cards go to a row. */
    class Metrics(val width: Int, val gap: Int, val columns: Int) {
        /** The width of a card that is not wide. */
        val column: Int get() = (width - gap * (columns - 1)) / columns
    }
}

/**
 * The place of each card in [order]: cards that are not wide side by side up to the columns, a wide one in a row of
 * its own; each row as tall as its tallest card ([heightOf]), with the gap between rows.
 */
internal fun <K> slotsOf(
    order: List<K>,
    isWide: (K) -> Boolean,
    heightOf: (K) -> Int,
    metrics: GridLayout.Metrics,
): Map<K, IntRect> {
    val slots = mutableMapOf<K, IntRect>()
    var top = 0
    for (row in rowsOf(order, isWide, metrics.columns)) {
        val height = row.maxOf(heightOf)
        row.forEachIndexed { index, key ->
            val isRowWide = isWide(key)
            val left = if (isRowWide) 0 else index * (metrics.column + metrics.gap)
            val width = if (isRowWide) metrics.width else metrics.column
            slots[key] = IntRect(left = left, top = top, right = left + width, bottom = top + height)
        }
        top += height + metrics.gap
    }
    return slots
}

/**
 * How many of [order]'s cards a grid cut short shows, [columns] to a row: the first [least], and any that share the
 * last one's row, so that it never shows a row it cuts short.
 */
internal fun <K> shownWhenCut(order: List<K>, isWide: (K) -> Boolean, columns: Int, least: Int): Int {
    var shown = 0
    for (row in rowsOf(order, isWide, columns)) {
        if (shown >= least) break
        shown += row.size
    }
    return shown
}

// [order] in rows: a wide card alone, the others up to [columns] together, never across a wide one.
private fun <K> rowsOf(order: List<K>, isWide: (K) -> Boolean, columns: Int): List<List<K>> =
    order.fold(emptyList()) { rows, key ->
        val last = rows.lastOrNull()
        val isJoining = last != null && !isWide(key) && last.none(isWide) && last.size < columns
        if (isJoining) rows.dropLast(1) + listOf(last + key) else rows + listOf(listOf(key))
    }
