package io.github.hazymorning.zuhause.design.state

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The discreet note over a screen whose home is out of reach: "Reconnecting…". The screen stays;
 * [onTap] opens what explains it.
 */
@Composable
public fun StatusNote(
    text: String,
    modifier: Modifier = Modifier,
    glyph: Glyph = Glyph.Offline,
    onTap: (() -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(concentric(Radii.key))
    Row(
        modifier =
        modifier
            .then(if (onTap != null) Modifier.tappable(onTap = onTap) else Modifier)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .background(Zuhause.controlFace, shape)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        GlyphIcon(glyph = glyph, tint = colours.textSecondary, size = Sizes.iconSmall)
        Text(text = text, style = Zuhause.type.label, colour = colours.textPrimary)
    }
}
