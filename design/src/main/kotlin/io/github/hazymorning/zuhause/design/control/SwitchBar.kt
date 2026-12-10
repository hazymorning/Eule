package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.Crossfade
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.icon.inkWide
import io.github.hazymorning.zuhause.design.settings.LocalIsInGroup
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.block
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * One of a list to take in or leave out, as a row: on the page a card of its own, on a sheet ([Zuhause.isOnSurface])
 * and in a group ([SettingsGroup]) right on its face, as the rows there are, as tall as every row; its [label], over
 * one quiet [detail] where it has one, and at its end the check in the accent while it is taken in ([isOn]), as a
 * chosen option has it, and nothing while it is left out. No word stands beside it that could be read as what a tap
 * would do rather than what is. The whole row takes it in or out; [lead] is what stands first in it, such as the glyph
 * of a place, and takes no tap of its own. Where a long press does something of its own ([onLongTap]), such as
 * choosing the glyph of a tab, TalkBack offers it by [longLabel], as a card that switches opens its sheet so. A row
 * that is not [isEnabled] takes no tap and recedes whole, its check with its words, as a button that takes no tap
 * does: such as a place to add while the menu is full, or a page the menu always has. A setting that is only on or off
 * is a switch beside its name instead ([Toggle]).
 */
@Composable
public fun SwitchBar(
    label: String,
    isOn: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    isEnabled: Boolean = true,
    lead: (@Composable () -> Unit)? = null,
    onLongTap: (() -> Unit)? = null,
    longLabel: String? = null,
) {
    val colours = Zuhause.colours
    val haptics = rememberHaptics()
    val dimmed = Modifier.alpha(if (isEnabled) 1f else Alphas.disabled)
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .semantics { toggleableState = ToggleableState(isOn) }
            .tappable(
                onTap = {
                    if (isEnabled) {
                        haptics.toggle(!isOn)
                        onToggle(!isOn)
                    }
                },
                role = Role.Checkbox,
                isEnabled = isEnabled || onLongTap != null,
                isDimmed = isEnabled,
                onLongTap = onLongTap,
                longLabel = longLabel,
            )
            .then(
                if (Zuhause.isOnSurface || LocalIsInGroup.current) {
                    Modifier
                } else {
                    Modifier.block(rounded(Radii.card)).padding(horizontal = Zuhause.inset)
                },
            )
            .heightIn(min = if (detail != null) Sizes.detailRow else Sizes.control),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        if (lead != null) Box(modifier = dimmed) { lead() }
        Column(
            modifier = Modifier.weight(1f).then(dimmed).padding(vertical = Spacing.related),
            verticalArrangement = Arrangement.spacedBy(Spacing.line),
        ) {
            Text(text = label, style = Zuhause.type.body, colour = colours.textPrimary)
            if (detail != null) Text(text = detail, style = Zuhause.type.label, colour = colours.textSecondary)
        }
        Box(
            modifier = Modifier.inkWide(Glyph.Check).size(Sizes.iconSmall).then(dimmed),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = isOn, animationSpec = Motion.fade(), label = "mark") { shown ->
                if (shown) GlyphIcon(glyph = Glyph.Check, tint = colours.accent, size = Sizes.iconSmall)
            }
        }
    }
}
