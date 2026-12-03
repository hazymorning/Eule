package io.github.hazymorning.zuhause.design.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.face
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A scene or script as a pill: its glyph and [name] on the passive grey, and a tap anywhere runs it. Home lines its
 * favourite scenes up as pills over its grid, so a low scene never stands beside a tall tile with a gap under it. An
 * [error] takes the name's place and tints the pill amber.
 */
@Composable
public fun ScenePill(
    glyph: Glyph,
    name: String,
    onRun: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = name,
    isPending: Boolean = false,
    error: String? = null,
) {
    val colours = Zuhause.colours
    ErrorHaptic(error)
    Row(
        modifier =
        modifier
            .heightIn(min = Sizes.touch)
            .tappable(onTap = onRun, label = description)
            .face(if (error != null) colours.warningSurface else colours.surfacePassive, CircleShape)
            .padding(start = Spacing.l, end = Spacing.xl, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Box(Modifier.pendingRing(isPending = isPending, colour = colours.inkSecondary)) {
            GlyphIcon(glyph = glyph, tint = colours.ink, size = Sizes.icon)
        }
        Text(
            text = error ?: name,
            style = Zuhause.type.heading,
            colour = if (error != null) colours.warning else colours.ink,
            maxLines = 1,
        )
    }
}
