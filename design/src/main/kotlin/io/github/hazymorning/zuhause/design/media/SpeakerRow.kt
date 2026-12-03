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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.heldTouch
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.control.rememberHint
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A speaker in a group list. Its round mark says whether it plays along (the soft accent with a check) or could join
 * (a quiet plus); beside it its [name] and what it is doing now ([detail]: "Kitchen · plays Radio"), so a tap never
 * interrupts something unseen. The whole row adds it to the group or takes it out ([onToggle]); a speaker that cannot
 * be taken out, as the one whose music the group plays, has none and stays. While it plays along its own protected
 * volume shows under it. [isPending] turns a ring around the mark until the home confirms; an [error] says under the
 * name why the last change did not take. Rows go in a `SettingsGroup`.
 */
@Composable
public fun SpeakerRow(
    name: String,
    isGrouped: Boolean,
    onToggle: (() -> Unit)?,
    volume: CardLevel?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    isPending: Boolean = false,
    error: String? = null,
) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    var isHintShown by rememberHint()
    val toggle =
        onToggle?.let { tap ->
            Modifier.toggleable(value = isGrouped, interactionSource = null, indication = null, role = Role.Checkbox) {
                haptics.toggle(!isGrouped)
                tap()
            }
        }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.touch).then(toggle ?: Modifier).padding(vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Mark(isGrouped = isGrouped, isPending = isPending)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = if (isGrouped) Zuhause.type.rowStrong else Zuhause.type.row,
                    colour = colours.ink,
                    maxLines = 1,
                )
                val line = error ?: detail
                if (line != null) {
                    Text(
                        text = line,
                        style = Zuhause.type.small,
                        colour = if (error != null) colours.warning else colours.inkTertiary,
                        maxLines = 1,
                    )
                }
            }
            if (isGrouped && volume != null) HoldValue(valueText = volume.valueText, isHintShown = isHintShown)
        }
        if (isGrouped && volume != null) {
            Slider(
                value = volume.value,
                onValueChange = volume.onChange,
                description = name,
                valueText = volume.valueText,
                onValueChangeFinished = volume.onChangeFinished,
                isProtected = volume.isProtected,
                onShortTouch = { isHintShown = true },
                modifier = Modifier.padding(start = Sizes.groupMark + Spacing.m, bottom = Spacing.l).heldTouch(),
            )
        }
    }
}

// The speaker's mark: the soft accent with a check while it plays along, a quiet plus while it could join.
@Composable
private fun Mark(isGrouped: Boolean, isPending: Boolean) {
    val colours = Zuhause.colours
    val disc by animateColorAsState(if (isGrouped) colours.accentSoft else colours.controlRaised, Motion.state(), label = "disc")
    val ink by animateColorAsState(if (isGrouped) colours.accent else colours.ink, Motion.state(), label = "ink")
    Box(
        modifier =
        Modifier
            .size(Sizes.groupMark)
            .pendingRing(isPending = isPending, colour = colours.inkSecondary)
            .background(disc, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = isGrouped, animationSpec = Motion.fade(), label = "mark") { grouped ->
            GlyphIcon(glyph = if (grouped) Glyph.Check else Glyph.Plus, tint = ink, size = Sizes.iconMark)
        }
    }
}

/** A protected slider's value, which says "Hold briefly" for a moment after a short touch. */
@Composable
internal fun HoldValue(valueText: String, isHintShown: Boolean) {
    val colours = Zuhause.colours
    Text(
        text = if (isHintShown) stringResource(R.string.control_hold_value, valueText) else valueText,
        style = Zuhause.type.value,
        colour = if (isHintShown) colours.accent else colours.inkSecondary,
    )
}
