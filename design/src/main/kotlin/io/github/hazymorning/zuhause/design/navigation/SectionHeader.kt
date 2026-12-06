package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.control.TextLink
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A section's title, flush with the page's line and a step larger than the names of what it heads, with an optional
 * text [action] at the end: "All", "All off". On a sheet, whose own title is larger still, it is a step smaller, as a
 * part of the sheet. The row is as tall as the action's touch area, so the title and the action share one centre
 * line. [end] is what stands last in the row, after the action, such as the choice of the section's form in edit mode.
 */
@Composable
public fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    isActionMuted: Boolean = false,
    end: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = Sizes.titleRow),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        Text(
            text = title,
            style = if (Zuhause.isOnSurface) Zuhause.type.heading else Zuhause.type.title,
            colour = Zuhause.colours.textPrimary,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (action != null) TextLink(text = action, onTap = onAction, isMuted = isActionMuted)
        end?.invoke()
    }
}
