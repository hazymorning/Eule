package io.github.hazymorning.zuhause.design.graph

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Where a [LineGraph] draws: its [plot], the hours from [start] to [end] across it and the [range] of values up it. The
 * hours keep [reach] inside the plot's sides, as far as the line's round ends reach past its first and last point, so
 * that the line starts and ends where the hairlines do.
 */
internal class Frame(
    val plot: Rect,
    private val start: Long,
    private val end: Long,
    private val range: ClosedFloatingPointRange<Double>?,
    private val reach: Float = 0f,
) {
    fun across(time: Long): Float {
        val share = (time - start).toFloat() / (end - start).coerceAtLeast(minimumValue = 1)
        return plot.left + reach + (plot.width - reach * 2) * share.coerceIn(minimumValue = 0f, maximumValue = 1f)
    }

    // The middle while all values are one.
    fun height(value: Double): Float {
        val low = range?.start ?: value
        val span = range?.run { endInclusive - start } ?: 0.0
        return if (span <= 0.0) plot.center.y else plot.bottom - (plot.height * ((value - low) / span)).toFloat()
    }

    /** The [points] as lines between the gaps: straight from each to the next, held before a gap and until the end. */
    fun segments(points: List<GraphPoint>): List<List<Offset>> {
        val segments = mutableListOf<List<Offset>>()
        val current = mutableListOf<Offset>()
        for (point in points.sortedBy { it.time }) {
            val value = point.value
            if (value != null) {
                current += Offset(x = across(point.time), y = height(value))
            } else if (current.isNotEmpty()) {
                segments += current + current.last().copy(x = across(point.time))
                current.clear()
            }
        }
        if (current.isNotEmpty()) segments += current + current.last().copy(x = across(end))
        return segments
    }
}

/**
 * The whole hours [apart] hours apart from [start] to [end], in epoch milliseconds, on the phone's clock: a quarter of
 * a day apart unless given, from midnight on.
 */
internal fun hoursBetween(
    start: Long,
    end: Long,
    apart: Int = HOURS_APART,
    zone: ZoneId = ZoneId.systemDefault(),
): List<Long> {
    val first =
        Instant
            .ofEpochMilli(start)
            .atZone(zone)
            .toLocalDateTime()
            .truncatedTo(ChronoUnit.HOURS)
            .plusHours(1)
    return generateSequence(first) { it.plusHours(1) }
        .map { it.atZone(zone) }
        .takeWhile { it.toInstant().toEpochMilli() < end }
        .filter { it.hour % apart == 0 }
        .map { it.toInstant().toEpochMilli() }
        .toList()
}

private const val HOURS_APART = 6
