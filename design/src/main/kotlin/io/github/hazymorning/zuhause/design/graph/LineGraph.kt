package io.github.hazymorning.zuhause.design.graph

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A value over the hours from [start] to [end], in epoch milliseconds, right on the sheet, as wide as its content and
 * half as high: a line in the primary ink, straight from one of the [points] to the next, held from the last before a
 * gap and from the last until [end], and broken where a point has no value. Hairlines mark the highest and the lowest
 * value, each labelled at its end by [valueText], the labels ending where every value on a sheet ends, on its content
 * line ([Zuhause.indent]). The time of day ([timeText]) stands at the foot centred under every sixth hour, or every
 * twelfth or under midnight alone where their words need more room, so that the times stand evenly and a sheet's gap
 * apart at least; a time whose words would reach past the graph's start or that line is left out rather than moved
 * off its hour. The graph ends on their baseline as words at a sheet's end do. While [points] is null a
 * hairline at the foot holds the place with the hours, and the line fades in; [empty] says why there is no line when no
 * point has a value. [description] is what TalkBack says.
 */
@Composable
public fun LineGraph(
    points: List<GraphPoint>?,
    start: Long,
    end: Long,
    valueText: (Double) -> String,
    timeText: (Long) -> String,
    description: String,
    modifier: Modifier = Modifier,
    empty: String? = null,
) {
    val colours = Zuhause.colours
    val style = Zuhause.type.label.merge(color = colours.textSecondary)
    val indent = Zuhause.indent
    val measurer = rememberTextMeasurer()
    val presence by animateFloatAsState(if (points == null) 0f else 1f, Motion.fade(), label = "line")
    val values = points.orEmpty().mapNotNull { it.value }
    val range = values.minOrNull()?.let { low -> low..values.max() }
    val labels = range?.let { listOf(valueText(it.endInclusive), valueText(it.start)).distinct() }.orEmpty()
    val rhythms = RHYTHMS.map { apart -> hoursBetween(start, end, apart).map { it to timeText(it) } }
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .aspectRatio(ASPECT)
            .semantics { contentDescription = description },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val measured = labels.map { measurer.measure(it, style) }
            val hourText = measurer.measure(rhythms.first().firstOrNull()?.second.orEmpty(), style)
            val lineHeight = hourText.size.height.toFloat()
            val wordsEnd = size.width - indent.toPx()
            val gutter = size.width - wordsEnd + (measured.maxOfOrNull { it.size.width } ?: 0) + Spacing.related.toPx()
            // The hours stand on the graph's foot by their baseline, so the room under them is measured from their
            // letters; the plot keeps a line and a step clear above them for the lowest value's label.
            val hoursTop = size.height - hourText.firstBaseline
            val plot =
                Rect(
                    left = 0f,
                    top = lineHeight / 2,
                    right = size.width - gutter,
                    bottom = hoursTop - lineHeight - Spacing.related.toPx(),
                )
            val reach = Sizes.pendingRing.toPx() / 2
            val frame = Frame(plot = plot, start = start, end = end, range = range, reach = reach)
            drawHours(frame = frame, rhythms = rhythms, measurer = measurer, style = style, end = wordsEnd)
            drawLevels(frame = frame, labels = measured, colours = colours, presence = presence, end = wordsEnd)
            val segments = points?.let { frame.segments(it) }.orEmpty()
            if (segments.isNotEmpty()) {
                drawReadings(segments = segments, colours = colours, presence = presence)
            } else if (points != null && empty != null) {
                val text = measurer.measure(empty, style)
                drawText(text, topLeft = plot.center - Offset(x = text.size.width / 2f, y = text.size.height / 2f))
            }
        }
    }
}

// The times of the first of [rhythms] whose times all stand a sheet's gap apart at least, each centred under its hour;
// one whose words would reach past the graph's start or past [end], where its words end, is left out.
private fun DrawScope.drawHours(
    frame: Frame,
    rhythms: List<List<Pair<Long, String>>>,
    measurer: TextMeasurer,
    style: TextStyle,
    end: Float,
) {
    val gap = Spacing.page.toPx()
    val laid =
        rhythms.asSequence().map { hours ->
            hours.mapNotNull { (time, text) ->
                val label = measurer.measure(text, style)
                val left = frame.across(time) - label.size.width / 2f
                (left to label).takeIf { left >= 0f && left + label.size.width <= end }
            }
        }
    val chosen =
        laid.firstOrNull { times ->
            times.zipWithNext().all { (before, after) -> before.first + before.second.size.width + gap <= after.first }
        }
    chosen.orEmpty().forEach { (left, label) ->
        drawText(label, topLeft = Offset(x = left, y = size.height - label.firstBaseline))
    }
}

// Hours apart that the times stand under, the closest that leaves them room: a quarter of a day, half a day, a day.
private val RHYTHMS = listOf(6, 12, 24)

// The hairlines of the highest and the lowest value, each labelled at its end, the label ending at [end]; one in the
// middle when they are one, and one at the foot without a value, which the hours stand under.
private fun DrawScope.drawLevels(
    frame: Frame,
    labels: List<TextLayoutResult>,
    colours: Colours,
    presence: Float,
    end: Float,
) {
    val levels =
        when (labels.size) {
            0 -> listOf(frame.plot.bottom)
            1 -> listOf(frame.plot.center.y)
            else -> listOf(frame.plot.top, frame.plot.bottom)
        }
    levels.forEachIndexed { index, y ->
        drawLine(
            color = colours.hairline,
            start = Offset(x = frame.plot.left, y = y),
            end = Offset(x = frame.plot.right, y = y),
            strokeWidth = Sizes.hairline.toPx(),
        )
        labels.getOrNull(index)?.let { label ->
            drawText(
                label,
                topLeft = Offset(x = end - label.size.width, y = y - label.size.height / 2f),
                alpha = presence,
            )
        }
    }
}

// The line, segment by segment, in the primary ink as wide as a pending ring; its round ends reach half that past its
// first and last point, which the frame keeps inside the plot.
private fun DrawScope.drawReadings(segments: List<List<Offset>>, colours: Colours, presence: Float) {
    val stroke = Stroke(width = Sizes.pendingRing.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    for (segment in segments) {
        val line = Path()
        line.moveTo(x = segment.first().x, y = segment.first().y)
        for (point in segment.drop(1)) line.lineTo(x = point.x, y = point.y)
        drawPath(line, color = colours.textPrimary.copy(alpha = presence), style = stroke)
    }
}

// Twice as wide as high: on a sheet, with no block around it, the line keeps its rises and falls readable.
private const val ASPECT = 2f
