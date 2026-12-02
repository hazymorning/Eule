package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A row of a settings group: the muted [label] and its [value] at the right, bold when it is the
 * row's point ([isStrong]), or [content] at the right, such as a "Check" chip.
 */
@Composable
public fun SettingsRow(
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    isStrong: Boolean = false,
    content: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = if (content == null) Spacing.row else Spacing.inline),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
    ) {
        Text(text = label, style = type.row, colour = colours.inkMuted)
        if (value != null) {
            Text(
                text = value,
                style = if (isStrong) type.rowStrong else type.row,
                colour = colours.ink,
                align = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
        if (content != null) {
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) { content() }
        }
    }
}
