package io.github.hazymorning.zuhause.design.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
 * A quiet key across a music card's width at its foot: its [glyph], its [text] and a chevron, as where the music plays
 * ("Living Room and Office"), which opens the speakers to add and take out, or its source, which opens the sources
 * ([onTap]). TalkBack reads [description]. Where there is nothing to choose ([onTap] null), the text stands there as a
 * plain line, so nothing looks like a key that does nothing.
 */
@Composable
public fun MediaKey(
    glyph: Glyph,
    text: String,
    onTap: (() -> Unit)?,
    modifier: Modifier = Modifier,
    description: String = text,
) {
    val colours = Zuhause.colours
    val face =
        if (onTap == null) {
            Modifier
        } else {
            Modifier
                .tappable(onTap = onTap)
                .background(Zuhause.controlFace, RoundedCornerShape(Radii.control))
                .padding(horizontal = Spacing.inset)
        }
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch)
            .then(face)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(vertical = Spacing.row),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.related),
    ) {
        GlyphIcon(glyph = glyph, tint = colours.textSecondary, size = Sizes.iconSmall)
        Text(
            text = text,
            style = Zuhause.type.label,
            colour = if (onTap == null) colours.textSecondary else colours.textPrimary,
            modifier = Modifier.weight(1f).clearAndSetSemantics {},
        )
        if (onTap != null) {
            GlyphIcon(
                glyph = Glyph.ChevronRight,
                tint = colours.textSecondary,
                size = Sizes.iconSmall,
                modifier = Modifier.inkAtEnd(Glyph.ChevronRight, Sizes.iconSmall),
            )
        }
    }
}
