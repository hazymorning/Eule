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
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A section's title, flush with the page's line and a step larger than the names of what it heads, with an optional
 * text [action] at the end: "All", "All off". On a sheet, whose own title is larger still, it is a step smaller, as a
 * part of the sheet. The row is as tall as the action's touch area, so the title and the action share one centre
 * line. A title that can be renamed ([isRenamable]), as a section's in edit mode, wears a pencil right after its
 * words. [end] is what stands last in the row, after the action, such as the grip of a section in edit mode.
 */
@Composable
public fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    isRenamable: Boolean = false,
    end: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = Sizes.titleRow),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.related),
        ) {
            Text(
                text = title,
                style = if (Zuhause.isOnSurface) Zuhause.type.heading else Zuhause.type.title,
                colour = colours.textPrimary,
                modifier = Modifier.weight(1f, fill = false).semantics { heading() },
            )
            if (isRenamable) GlyphIcon(glyph = Glyph.Edit, tint = colours.textSecondary, size = Sizes.iconSmall)
        }
        if (action != null) TextLink(text = action, onTap = onAction, isMuted = true)
        end?.invoke()
    }
}
