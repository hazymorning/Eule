package io.github.hazymorning.zuhause.design.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The quiet key under a player's volume, centred under it: its [glyph] and its [text], where the music plays ("Living
 * Room and Office"), which opens the speakers to add and take out ([onTap]). It has no face and no chevron, its words
 * as quiet as the line under a list cut short, and it takes a touch across the player's whole width, as tall as a touch
 * target over and under its words, where nothing else takes a touch, without taking room for that. A name too long for
 * the width ends in an ellipsis. TalkBack reads [description].
 */
@Composable
public fun MediaKey(
    glyph: Glyph,
    text: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = text,
) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .tappable(onTap = onTap)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.related, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(glyph = glyph, tint = colours.textSecondary, size = Sizes.iconSmall)
        Text(
            text = text,
            style = Zuhause.type.label,
            colour = colours.textSecondary,
            maxLines = 1,
            modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics {},
        )
    }
}
