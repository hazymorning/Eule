package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.control.SideOrStacked
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A row of a settings group: the muted [label], with [detail] under it, and its [value] at the right in ink, a step
 * heavier, as a slider's value is, or [content] at the right, such as a "Check" link. When the two do not fit side by
 * side on one line, as at a large font scale, the value or content stands under the label.
 */
@Composable
public fun SettingsRow(
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    detail: String? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val end: @Composable () -> Unit = {
        if (value != null) Text(text = value, style = type.value, colour = colours.textPrimary)
        content?.invoke()
    }
    SideOrStacked(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = if (detail != null) Sizes.detailRow else Sizes.control)
            .semantics(mergeDescendants = true) {},
        room = Spacing.related,
        start = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
                Text(text = label, style = type.body, colour = colours.textSecondary)
                if (detail != null) Text(text = detail, style = type.label, colour = colours.textPrimary)
            }
        },
        end = end,
    )
}

/**
 * A settings row that opens a page of its own, such as the list of what a section holds: the muted [label] at the
 * start, what it holds now in ink, a step heavier ([value]), such as how many, and a chevron at the end, as a menu's
 * row shows its option; where the label and the value do not fit on one line a page's margin apart, the value stands
 * under the label, as every row's value does ([SideOrStacked]). A tap anywhere on it opens the page ([onTap]).
 */
@Composable
public fun OpensRow(label: String, onTap: () -> Unit, modifier: Modifier = Modifier, value: String? = null) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = Sizes.control).tappable(onTap = onTap),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        SideOrStacked(
            modifier = Modifier.weight(1f),
            room = Spacing.related,
            start = { Text(text = label, style = type.body, colour = colours.textSecondary) },
            end = { if (value != null) Text(text = value, style = type.value, colour = colours.textPrimary) },
        )
        GlyphIcon(glyph = Glyph.ChevronRight, tint = colours.textSecondary, size = Sizes.iconSmall)
    }
}
