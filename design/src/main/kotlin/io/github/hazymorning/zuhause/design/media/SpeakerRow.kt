package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.SliderLevel
import io.github.hazymorning.zuhause.design.control.SwitchBar
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.icon.inkWide
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A speaker in the list of where a piece of music plays, as every row of a choice ([SwitchBar]) in its words and its
 * height: its [name] over where it is and what it does ([detail]: "Kitchen · nothing playing"), so a tap never
 * interrupts something unseen, and at its end the check of a chosen option, in the accent, while it plays the music
 * too, as every row of a choice marks the chosen ones, and nothing while it only could. The whole row, as tall as every
 * row, adds it or takes it out ([onToggle]) at once; the speaker whose music it is has no mark and stays. While it
 * plays along with others, its own protected [volume] lies under it across the row, its slider telling its value.
 * [isPending] turns a ring around the mark until the home confirms; an [error] says under the name why the last change
 * did not take. Rows go in a `SettingsGroup`; the last of a group right on a sheet ends on its words, or its volume,
 * with no room of its own under them.
 */
@Composable
public fun SpeakerRow(
    name: String,
    isGrouped: Boolean,
    onToggle: (() -> Unit)?,
    volume: SliderLevel?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    isPending: Boolean = false,
    error: String? = null,
) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    val toggle =
        onToggle?.let { tap ->
            Modifier.toggleable(value = isGrouped, interactionSource = null, indication = null, role = Role.Checkbox) {
                haptics.toggle(!isGrouped)
                tap()
            }
        }
    val ownVolume = volume?.takeIf { isGrouped }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = if ((error ?: detail) != null) Sizes.detailRow else Sizes.control)
                .then(toggle ?: Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.item),
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(vertical = Spacing.related),
                verticalArrangement = Arrangement.spacedBy(Spacing.line),
            ) {
                Text(
                    text = name,
                    style = Zuhause.type.body,
                    colour = colours.textPrimary,
                    maxLines = 2,
                )
                val line = error ?: detail
                if (line != null) {
                    Text(
                        text = line,
                        style = Zuhause.type.label,
                        colour = if (error != null) colours.warning else colours.textSecondary,
                        maxLines = 2,
                    )
                }
            }
            if (onToggle != null) Mark(isGrouped = isGrouped, isPending = isPending)
        }
        if (ownVolume != null) Volume(level = ownVolume, name = name)
    }
}

// The speaker's mark: the accent's check while it plays along, nothing while it could join; a ring turns around its
// place until the home confirms.
@Composable
private fun Mark(isGrouped: Boolean, isPending: Boolean) {
    val colours = Zuhause.colours
    Box(
        modifier =
        Modifier
            .inkWide(Glyph.Check)
            .size(Sizes.iconSmall)
            .pendingRing(isPending = isPending, colour = colours.textSecondary, corner = Radii.mark),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = isGrouped, animationSpec = Motion.fade(), label = "mark") { grouped ->
            if (grouped) GlyphIcon(glyph = Glyph.Check, tint = colours.accent, size = Sizes.iconSmall)
        }
    }
}

// A speaker's own volume across its row, under its words, which tells its value and, after a short touch, how to move
// it.
@Composable
private fun Volume(level: SliderLevel, name: String) {
    Slider(level = level, description = name, modifier = Modifier.padding(bottom = Spacing.row))
}
