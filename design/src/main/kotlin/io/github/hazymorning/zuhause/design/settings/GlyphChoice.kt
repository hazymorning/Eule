package io.github.hazymorning.zuhause.design.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The [glyphs] to choose one from, four to a row, as for a tab of the bottom navigation or for a card. Each lies flat
 * on the quiet fill in the second ink; the [selected] one stands raised, its glyph in the accent, as everything that
 * is on. TalkBack reads each by its name and whether it is chosen.
 */
@Composable
public fun GlyphChoice(
    glyphs: List<Glyph>,
    selected: Glyph,
    onSelect: (Glyph) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    Column(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        glyphs.chunked(COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.item)) {
                row.forEach { glyph ->
                    Choice(glyph = glyph, isSelected = glyph == selected, modifier = Modifier.weight(1f)) {
                        if (glyph != selected) haptics.tick()
                        onSelect(glyph)
                    }
                }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Choice(glyph: Glyph, isSelected: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val colours = Zuhause.colours
    val raise by animateFloatAsState(if (isSelected) 1f else 0f, Motion.state(), label = "raise")
    val face by animateColorAsState(
        if (isSelected) colours.surfaceOn else Zuhause.controlFace,
        Motion.state(),
        label = "face",
    )
    val tint by animateColorAsState(
        if (isSelected) colours.accent else colours.textSecondary,
        Motion.state(),
        label = "tint",
    )
    val name = glyphName(glyph)
    Box(
        modifier =
        modifier
            .height(Sizes.choice)
            .raisedBy(raise = raise, face = face, shape = RoundedCornerShape(concentric(Radii.key)))
            .tappable(onTap = onTap, role = Role.RadioButton)
            .semantics {
                contentDescription = name
                this.selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = glyph, tint = tint, size = Sizes.iconNavigation)
    }
}

/** The name TalkBack reads for a glyph a tab or a card can wear: what it shows, not what it stands for. */
@Composable
public fun glyphName(glyph: Glyph): String =
    stringResource(
        when (glyph) {
            Glyph.Home -> R.string.glyph_house
            Glyph.Star -> R.string.glyph_star
            Glyph.Presence -> R.string.glyph_person
            Glyph.Music -> R.string.glyph_note
            Glyph.Speaker -> R.string.glyph_speaker
            Glyph.Receiver -> R.string.glyph_waves
            Glyph.Remote -> R.string.glyph_remote
            Glyph.Tv -> R.string.glyph_tv
            Glyph.Lights -> R.string.glyph_bulb
            Glyph.LightFloor -> R.string.glyph_floor_lamp
            Glyph.Illuminance -> R.string.glyph_sun
            Glyph.Outlet -> R.string.glyph_plug
            Glyph.Heating -> R.string.glyph_flame
            Glyph.Thermostat -> R.string.glyph_thermometer
            Glyph.Blind -> R.string.glyph_blinds
            Glyph.Garage -> R.string.glyph_garage
            Glyph.Scene -> R.string.glyph_horizon
            Glyph.Sensor -> R.string.glyph_gauge
            Glyph.Humidity -> R.string.glyph_drop
            Glyph.Air -> R.string.glyph_wind
            Glyph.Energy -> R.string.glyph_bolt
            Glyph.DoorClosed, Glyph.DoorOpen -> R.string.glyph_door
            Glyph.Window -> R.string.glyph_window
            Glyph.Motion -> R.string.glyph_footprints
            Glyph.LockClosed, Glyph.LockOpen -> R.string.glyph_lock
            Glyph.Camera -> R.string.glyph_camera
            Glyph.Vacuum -> R.string.glyph_vacuum
            Glyph.Leak -> R.string.glyph_drop
            Glyph.Smoke -> R.string.glyph_smoke
            Glyph.Generic -> R.string.glyph_dot
            // No other glyph is offered; one would be read as what the tabs' glyphs fall back to.
            else -> R.string.glyph_house
        },
    )

private const val COLUMNS = 4
