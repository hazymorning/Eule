package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.SliderLevel
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.control.rememberHint
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A speaker in the list of where a piece of music plays: its [name] over where it is and what it does ([detail]:
 * "Kitchen · nothing playing"), so a tap never interrupts something unseen, and at its end a mark that says whether it
 * plays the music too (the accent with a check) or could (a quiet plus). The whole row adds it or takes it out
 * ([onToggle]) at once; the speaker whose music it is has no mark and stays. While it plays along with others, its own
 * protected [volume] lies under it across the row, with its value at the end of the row's second line. [isPending]
 * turns a ring around the mark until the home confirms; an [error] says under the name why the last change did not
 * take. Rows go in a `SettingsGroup`; the last of a group right on a sheet ends on its words, or its volume, with no
 * room of its own under them.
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
                .heightIn(min = Sizes.touch)
                .then(toggle ?: Modifier)
                .padding(vertical = Spacing.row),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.item),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
                Text(
                    text = name,
                    style = if (isGrouped) Zuhause.type.heading else Zuhause.type.body,
                    colour = colours.textPrimary,
                    maxLines = 2,
                )
                // The volume's value stands with the rest of the row's words, never beside its slider.
                val value = ownVolume?.valueText
                val line = error ?: listOfNotNull(detail, value).joinToString(Formats.SEPARATOR).ifEmpty { null }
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

// The speaker's mark: the accent with a check while it plays along, a quiet plus while it could join.
@Composable
private fun Mark(isGrouped: Boolean, isPending: Boolean) {
    val colours = Zuhause.colours
    val quiet = Zuhause.controlFace
    val disc by animateColorAsState(if (isGrouped) colours.accent else quiet, Motion.state(), label = "disc")
    val ink by animateColorAsState(if (isGrouped) colours.onAccent else colours.textPrimary, Motion.state(), label = "ink")
    Box(
        modifier =
        Modifier
            .size(Sizes.groupMark)
            .pendingRing(isPending = isPending, colour = colours.textSecondary, corner = Radii.control)
            .background(disc, RoundedCornerShape(Radii.control)),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = isGrouped, animationSpec = Motion.fade(), label = "mark") { grouped ->
            GlyphIcon(glyph = if (grouped) Glyph.Check else Glyph.Plus, tint = ink, size = Sizes.iconMark)
        }
    }
}

// A speaker's own volume across its row, under its words, and under it, after a short touch, how to move it.
@Composable
private fun Volume(level: SliderLevel, name: String) {
    var isHintShown by rememberHint()
    Column(modifier = Modifier.padding(bottom = Spacing.row)) {
        Slider(
            value = level.value,
            onValueChange = level.onChange,
            description = name,
            valueText = level.valueText,
            onValueChangeFinished = level.onChangeFinished,
            isProtected = level.isProtected,
            onShortTouch = { isHintShown = true },
        )
        if (isHintShown) {
            Text(
                text = stringResource(R.string.control_hold_volume),
                style = Zuhause.type.label,
                colour = Zuhause.colours.textPrimary,
                modifier = Modifier.padding(top = Spacing.related),
            )
        }
    }
}
