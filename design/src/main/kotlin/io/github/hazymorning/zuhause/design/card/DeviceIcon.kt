package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A device as a section of icons shows it, without a card: its [glyph] over its [name], both in the middle of its
 * column. The glyph stands on the page alone, a step larger than on a card ([Sizes.iconGlyph]), or on a face of its own
 * where it [hasFace] ([Sizes.iconFace]): a card's face made small, the face that is off while the device is off, and
 * the accent dimmed to a face while it is on, raised in the light theme. The glyph is in the accent while the device
 * is on, in the warning red where it is in trouble or out of reach, else in the second ink. The name keeps to two
 * lines; how the device is ([status]) TalkBack reads with it, and an [error] stands in the name's place for its
 * moment, in the warning red. A tap anywhere on it opens what sets the device ([onOpen]); TalkBack offers the device's
 * one [action] as well, where the device can be reached. What only switches ([isSwitch]) switches at a tap instead, as
 * its card does, and opens its sheet at a long press. [isPending] turns a ring around the glyph's box until the
 * home confirms. It keeps air under its name, so that a row of icons stands apart from the next.
 */
@Composable
public fun DeviceIcon(
    glyph: Glyph,
    name: String,
    status: String,
    look: CardLook,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    hasFace: Boolean = false,
    action: CardAction.Tap? = null,
    isPending: Boolean = false,
    error: String? = null,
    isSwitch: Boolean = false,
) {
    val colours = Zuhause.colours
    ErrorHaptic(error)
    val ink by animateColorAsState(iconInk(look, colours), Motion.state(), label = "ink")
    val quick = action?.takeIf { look != CardLook.Offline }
    val switch = quick?.takeIf { isSwitch }
    val details = stringResource(R.string.control_details)
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .then(
                if (switch != null) {
                    Modifier.tappable(
                        onTap = switch.onTap,
                        role = Role.Switch,
                        label = switch.description,
                        onLongTap = onOpen,
                        longLabel = details,
                    )
                } else {
                    Modifier.tappable(onTap = onOpen, label = details)
                },
            ).semantics {
                stateDescription = status
                if (switch != null) {
                    toggleableState = ToggleableState(look == CardLook.Active)
                } else if (quick != null) {
                    customActions =
                        listOf(CustomAccessibilityAction(label = quick.description) { true.also { quick.onTap() } })
                }
            }.padding(bottom = Spacing.item),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.related),
    ) {
        if (hasFace) {
            IconFace(glyph = glyph, ink = ink, isOn = look == CardLook.Active, isPending = isPending)
        } else {
            IconAlone(glyph = glyph, ink = ink, isPending = isPending)
        }
        Text(
            text = error ?: name,
            style = Zuhause.type.label,
            colour = if (error != null) colours.warning else colours.textPrimary,
            maxLines = Counts.nameLines,
            align = TextAlign.Center,
        )
    }
}

// The glyph on its own face, as a card lies: the face that is off, or the accent dimmed to a face while the device is
// on, raised in the light theme, as on a card, but flat on a sheet, which is lifted itself.
@Composable
private fun IconFace(glyph: Glyph, ink: Color, isOn: Boolean, isPending: Boolean) {
    val colours = Zuhause.colours
    val face by animateColorAsState(if (isOn) activeFace() else colours.surfaceOff, Motion.state(), label = "face")
    val raise by animateFloatAsState(if (isOn && !Zuhause.isOnSurface) 1f else 0f, Motion.state(), label = "raise")
    val corner = Radii.control
    Box(
        modifier =
        Modifier
            .size(Sizes.iconFace)
            .pendingRing(isPending = isPending, colour = colours.textSecondary, corner = corner)
            .raisedBy(raise = raise, face = face, shape = rounded(corner)),
        contentAlignment = Alignment.Center,
    ) {
        Shown(glyph = glyph, ink = ink)
    }
}

// The glyph alone, in the middle of a card's icon box, around which the ring turns while the home has not confirmed.
@Composable
private fun IconAlone(glyph: Glyph, ink: Color, isPending: Boolean) {
    Box(
        modifier =
        Modifier
            .size(Sizes.iconBox)
            .pendingRing(isPending = isPending, colour = Zuhause.colours.textSecondary, corner = Radii.control),
        contentAlignment = Alignment.Center,
    ) {
        Shown(glyph = glyph, ink = ink)
    }
}

// A new glyph, as a device's own icon chosen for it, fades into the one before.
@Composable
private fun Shown(glyph: Glyph, ink: Color) {
    Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
        GlyphIcon(glyph = shown, tint = ink, size = Sizes.iconGlyph)
    }
}

// The accent while the device is on, the warning red where it is in trouble or cannot be reached, else the second ink.
private fun iconInk(look: CardLook, colours: Colours): Color =
    when (look) {
        CardLook.Active -> colours.accent
        CardLook.Warning, CardLook.Offline -> colours.warning
        CardLook.Inactive -> colours.textSecondary
    }
