package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A row of a settings group: the muted [label], with [detail] under it, and its [value] at the
 * right, bold when it is the row's point ([isStrong]), or [content] at the right, such as a "Check"
 * chip. When the two do not fit side by side on one line, as at a large font scale, the value or
 * content stands under the label. A row with [onTap] opens a page of its own: the whole row is the
 * target, a chevron at its end.
 */
@Composable
public fun SettingsRow(
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    detail: String? = null,
    isStrong: Boolean = false,
    onTap: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val end: @Composable () -> Unit = {
        if (value != null) Text(text = value, style = if (isStrong) type.rowStrong else type.row, colour = colours.ink)
        content?.invoke()
        if (onTap != null) Chevron()
    }
    val action = if (onTap != null) Modifier.tappable(onTap = onTap) else Modifier.semantics(mergeDescendants = true) {}
    SideOrStacked(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch)
            .then(action)
            .padding(vertical = if (content == null) Spacing.row else Spacing.inline),
        start = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.status)) {
                Text(text = label, style = type.row, colour = colours.inkMuted)
                if (detail != null) Text(text = detail, style = type.label, colour = colours.ink)
            }
        },
        end = end,
    )
}

// [start] and [end] centred on one line, [end] at the right, when both fit at their natural width; else [end] under
// [start] at the left.
@Composable
private fun SideOrStacked(modifier: Modifier, start: @Composable () -> Unit, end: @Composable () -> Unit) {
    Layout(contents = listOf(start, { Row { end() } }), modifier = modifier) { (starts, ends), constraints ->
        val width = constraints.maxWidth
        val gap = Spacing.grid.roundToPx()
        val endWidth = ends.single().maxIntrinsicWidth(constraints.maxHeight)
        val isSide = starts.single().maxIntrinsicWidth(constraints.maxHeight) + gap + endWidth <= width
        val startWidth = if (isSide) width - endWidth - gap else width
        val first = starts.single().measure(Constraints(maxWidth = startWidth))
        val second = ends.single().measure(Constraints(maxWidth = width))
        val stacked = first.height + Spacing.status.roundToPx() + second.height
        val side = maxOf(a = first.height, b = second.height)
        val height = maxOf(a = if (isSide) side else stacked, b = constraints.minHeight)
        layout(width, height) {
            if (isSide) {
                first.place(x = 0, y = (height - first.height) / 2)
                second.place(x = width - second.width, y = (height - second.height) / 2)
            } else {
                first.place(x = 0, y = 0)
                second.place(x = 0, y = height - second.height)
            }
        }
    }
}
