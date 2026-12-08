package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.icon.inkAtEnd
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A row of a settings group with [title] over [detail] and a [mark] at its end: a server to choose, a proposed room, a
 * step of the first load, a page to open. Of a choice, the chosen title is bolder than the others. [onTap] makes the
 * whole row the target; [action], such as a text link, stands at its end instead of a mark. A row that [isPlain] has
 * its title in the weight of a setting's label, as the rows of a setting beside it have theirs, such as a switch.
 */
@Composable
public fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    mark: RowMark = RowMark.None,
    onTap: (() -> Unit)? = null,
    isPlain: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val isChoice = mark == RowMark.Selected || mark == RowMark.Unselected
    val role = if (isChoice) Role.RadioButton else Role.Button
    val turning =
        Modifier
            .size(Sizes.iconSmall)
            .pendingRing(isPending = mark == RowMark.Pending, colour = colours.textSecondary, corner = Radii.mark)
    val target =
        if (onTap != null) {
            Modifier.tappable(onTap = onTap, role = role)
        } else {
            Modifier.semantics(mergeDescendants = true) {}
        }
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch)
            .then(target)
            .semantics { if (isChoice) selected = mark == RowMark.Selected }
            .padding(vertical = Spacing.row),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
            val isLight = isPlain || mark == RowMark.Unselected
            Text(text = title, style = if (isLight) type.body else type.heading, colour = colours.textPrimary)
            if (detail != null) Text(text = detail, style = type.label, colour = colours.textSecondary)
        }
        action?.invoke()
        when (mark) {
            RowMark.Next -> EndMark(glyph = Glyph.ChevronRight, tint = colours.textSecondary)
            RowMark.Unfolds -> EndMark(glyph = Glyph.ChevronDown, tint = colours.textSecondary)
            RowMark.Folds -> EndMark(glyph = Glyph.ChevronUp, tint = colours.textSecondary)
            RowMark.Selected -> EndMark(glyph = Glyph.Check, tint = colours.accent)
            RowMark.Done -> EndMark(glyph = Glyph.Check, tint = colours.textSecondary)
            RowMark.Pending -> Box(turning)
            RowMark.Unselected, RowMark.None -> Unit
        }
    }
}

// A row's mark at its end, its ink as far in from the row's end as the words from its start.
@Composable
private fun EndMark(glyph: Glyph, tint: Color) {
    GlyphIcon(
        glyph = glyph,
        tint = tint,
        size = Sizes.iconSmall,
        modifier = Modifier.inkAtEnd(glyph, Sizes.iconSmall),
    )
}

/** What stands at the end of a [ListRow]. */
public enum class RowMark {
    None,

    /** The chosen one of a choice: an accent check. */
    Selected,

    /** One of a choice that is not chosen: nothing shows, TalkBack says it is not selected. */
    Unselected,

    /** A step that is done: a muted check. */
    Done,

    /** A step under way: a turning ring. */
    Pending,

    /** A page the row opens: a muted chevron. */
    Next,

    /** What the row unfolds under itself, such as the field for a name: a muted chevron down. */
    Unfolds,

    /** What the row has unfolded and folds away again: a muted chevron up. */
    Folds,
}
