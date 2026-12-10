package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.icon.EndGlyph
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A section's title on a page, flush with the page's line and a step larger than the names of what it heads. Where the
 * section leads on to a page of its own ([onNext]), such as all the favourites, a muted chevron stands at the end of
 * its line, which TalkBack names by [next]; else nothing does, so that the title is the one thing on its line. A sheet
 * has no sections: what it holds is named as a control is ([io.github.hazymorning.zuhause.design.control.Labelled]).
 * The row is as tall as the chevron's touch area, so the title and the chevron share one centre line. A title that can
 * be renamed ([isRenamable]), as a section's in edit mode, wears a pencil right after its words. [end] is what stands
 * last in the row, after the chevron, such as the grip of a section in edit mode.
 */
@Composable
public fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    next: String? = null,
    onNext: () -> Unit = {},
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
                style = Zuhause.type.title,
                colour = colours.textPrimary,
                modifier = Modifier.weight(1f, fill = false).semantics { heading() },
            )
            if (isRenamable) GlyphIcon(glyph = Glyph.Edit, tint = colours.textSecondary, size = Sizes.iconSmall)
        }
        if (next != null) NextChevron(description = next, onTap = onNext)
        end?.invoke()
    }
}

// The chevron of a heading that leads on, as large as a row's icon to suit the title's larger words. Its ink, not its
// box, meets the line's end, as a row's chevron does; its touch reaches a part's gap past it, fills the height of the
// title's row and is as wide as a touch target, all of it towards the title.
@Composable
private fun NextChevron(description: String, onTap: () -> Unit) {
    Box(
        modifier =
        Modifier
            .offset(x = Spacing.related)
            .heightIn(min = Sizes.titleRow)
            .width(Sizes.touch)
            .tappable(onTap = onTap)
            .padding(end = Spacing.related),
        contentAlignment = Alignment.CenterEnd,
    ) {
        EndGlyph(
            glyph = Glyph.ChevronRight,
            tint = Zuhause.colours.textSecondary,
            size = Sizes.icon,
            description = description,
        )
    }
}
