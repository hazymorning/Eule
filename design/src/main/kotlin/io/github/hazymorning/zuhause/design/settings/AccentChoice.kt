package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/** The four accents as discs in the current theme's shade; the [selected] one carries a check. */
@Composable
public fun AccentChoice(selected: Accent, onSelect: (Accent) -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val haptics = LocalHapticFeedback.current
    val ring = Modifier.border(Sizes.selection, colours.surface, CircleShape)
    Row(
        modifier = modifier.fillMaxWidth().padding(bottom = Spacing.row),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Accent.entries.forEach { accent ->
            val shade = Colours.forTheme(isDark = colours.isDark, accent = accent)
            val isSelected = accent == selected
            val name = accentName(accent)
            val choose = {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onSelect(accent)
            }
            val meaning =
                Modifier.semantics {
                    contentDescription = name
                    this.selected = isSelected
                }
            Box(
                modifier = Modifier.size(Sizes.touch).tappable(onTap = choose, role = Role.RadioButton).then(meaning),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                    Modifier
                        .size(Sizes.header)
                        .background(shade.accent, CircleShape)
                        .then(if (isSelected) ring else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) GlyphIcon(glyph = Glyph.Check, tint = shade.onAccent, size = Sizes.iconSmall)
                }
            }
        }
    }
}

/** The accent's name, as Settings shows it. */
@Composable
public fun accentName(accent: Accent): String =
    stringResource(
        when (accent) {
            Accent.NordicMoss -> R.string.accent_nordic_moss
            Accent.OakBronze -> R.string.accent_oak_bronze
            Accent.FjordSlate -> R.string.accent_fjord_slate
            Accent.ClayOchre -> R.string.accent_clay_ochre
        },
    )
