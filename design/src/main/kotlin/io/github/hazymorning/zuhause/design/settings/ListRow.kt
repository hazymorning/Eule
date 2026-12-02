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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A row of a settings group with [title] over [detail] and a [mark] at its end: a server to choose,
 * a proposed room, a step of the first load, a licence to read. [onTap] makes the whole row the target.
 */
@Composable
public fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    mark: RowMark = RowMark.None,
    onTap: (() -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val isChoice = mark == RowMark.Selected || mark == RowMark.Unselected
    val role = if (isChoice) Role.RadioButton else Role.Button
    val turning =
        Modifier
            .size(Sizes.iconSmall)
            .pendingRing(isPending = mark == RowMark.Pending, colour = colours.accent)
    val action =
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
            .then(action)
            .semantics { if (isChoice) selected = mark == RowMark.Selected }
            .padding(vertical = Spacing.row),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.status)) {
            Text(text = title, style = type.rowStrong, colour = colours.ink)
            if (detail != null) Text(text = detail, style = type.label, colour = colours.inkMuted)
        }
        when (mark) {
            RowMark.Selected -> GlyphIcon(glyph = Glyph.Check, tint = colours.accent)
            RowMark.Done -> GlyphIcon(glyph = Glyph.Check, tint = colours.inkMuted)
            RowMark.Pending -> Box(turning)
            RowMark.Opens -> Chevron()
            RowMark.Unselected, RowMark.None -> Unit
        }
    }
}

/** The mark of a row that opens a page of its own, as a card that opens its sheet has it. */
@Composable
internal fun Chevron() {
    GlyphIcon(
        glyph = Glyph.ChevronRight,
        tint = Zuhause.colours.inkMuted,
        size = Sizes.iconSmall,
        modifier = Modifier.alpha(Alphas.chevron),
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

    /** A row that opens a page of its own: a chevron. */
    Opens,
}
