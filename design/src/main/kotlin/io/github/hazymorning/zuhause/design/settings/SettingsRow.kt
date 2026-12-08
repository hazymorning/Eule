package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.control.SideOrStacked
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A row of a settings group: the muted [label], with [detail] under it, and its [value] at the right in ink, or
 * [content] at the right, such as a "Check" link. When the two do not fit side by side on one line, as at a large font
 * scale, the value or content stands under the label.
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
        if (value != null) Text(text = value, style = type.body, colour = colours.textPrimary)
        content?.invoke()
    }
    SideOrStacked(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = Spacing.row),
        start = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
                Text(text = label, style = type.body, colour = colours.textSecondary)
                if (detail != null) Text(text = detail, style = type.label, colour = colours.textPrimary)
            }
        },
        end = end,
    )
}
