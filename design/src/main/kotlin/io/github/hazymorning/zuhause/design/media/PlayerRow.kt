package io.github.hazymorning.zuhause.design.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.card.ErrorHaptic
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A speaker that plays nothing, as one quiet row of a `SettingsGroup`, as tall as every row ([Sizes.control]): its
 * [name] over where it is and what it does ([detail]: "Kitchen · Nothing playing"), and at its end play ([onPlay])
 * where it can start or go on, on Music's page; on a sheet, which keeps no small keys, a chevron, as the row opens what
 * plays there. A tap elsewhere on the row opens it ([onTap]). An [error] takes the detail's place, in red; while
 * [isPending] a ring turns around play until the home confirms.
 */
@Composable
public fun PlayerRow(
    name: String,
    detail: String?,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    onPlay: (() -> Unit)? = null,
    isPending: Boolean = false,
    error: String? = null,
) {
    ErrorHaptic(error)
    val colours = Zuhause.colours
    val type = Zuhause.type
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = if ((error ?: detail) != null) Sizes.detailRow else Sizes.control)
            .tappable(onTap = onTap),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(vertical = Spacing.related),
            verticalArrangement = Arrangement.spacedBy(Spacing.line),
        ) {
            Text(text = name, style = type.heading, colour = colours.textPrimary, maxLines = 2)
            val line = error ?: detail
            if (line != null) {
                Text(
                    text = line,
                    style = type.label,
                    colour = if (error != null) colours.warning else colours.textSecondary,
                    maxLines = 2,
                )
            }
        }
        if (onPlay != null) {
            PlayPause(isPlaying = false, onPlayPause = onPlay, isPending = isPending)
        } else {
            GlyphIcon(glyph = Glyph.ChevronRight, tint = colours.textSecondary, size = Sizes.iconSmall)
        }
    }
}
