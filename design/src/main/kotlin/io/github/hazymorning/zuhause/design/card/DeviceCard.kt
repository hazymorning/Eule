package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.heldTouch
import io.github.hazymorning.zuhause.design.control.holdToRun
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.control.rememberHoldProgress
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.edit.GripOr
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A device card: the free-standing [glyph] and the [action] share one 32 dp centre line, the [name] (two lines at
 * most) and its [status] line sit below, and under them its [control], as Home Assistant's tile card shows its
 * features: a light's brightness bar is there whether the light is on or off, so a card keeps its height whatever
 * its state. A tap anywhere else opens the device's sheet. The screen flips [look] at once on a tap and the card's
 * colours, glyphs and bar move into it; [isPending] turns a ring around the action until the home confirms, and an
 * [error] takes the status line and tints the card terracotta when it did not. [isCompact] is the favourites' size.
 * In edit mode ([isEditing]) the grip stands where the action was.
 */
@Composable
public fun DeviceCard(
    glyph: Glyph,
    name: String,
    status: String,
    look: CardLook,
    action: CardAction,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
    error: String? = null,
    control: CardControl? = null,
    isCompact: Boolean = false,
    isEditing: Boolean = false,
) {
    val colours = Zuhause.colours
    ErrorHaptic(error)
    val face by animateColorAsState(face(look, error, colours), Motion.state(), label = "face")
    val accent by animateColorAsState(accent(look, colours), Motion.state(), label = "accent")
    val shape = RoundedCornerShape(Radii.card)
    val isRaised = look == CardLook.Active && error == null
    val raise by animateFloatAsState(if (isRaised) 1f else 0f, Motion.state(), label = "raise")
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = if (isCompact) Sizes.cardCompact else Sizes.card)
            .tappable(onTap = onTap)
            .raisedBy(raise, face, shape)
            .padding(if (isCompact) Spacing.cardCompact else Spacing.card),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(Sizes.cardTop),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
                GlyphIcon(glyph = shown, tint = accent, modifier = Modifier.alpha(iconAlpha(look)))
            }
            GripOr(isEditing = isEditing, grip = { EditGrip() }) {
                Trailing(action = action, look = look, isPending = isPending)
            }
        }
        Column {
            CardText(
                name = name,
                status = error ?: status,
                statusColour = if (error != null) colours.warning else accent,
                isOffline = look == CardLook.Offline,
                isError = error != null,
            )
            if (control != null) Control(control = control, name = name, isEnabled = look != CardLook.Offline)
        }
    }
}

// A failed tap is felt as well as read.
@Composable
internal fun ErrorHaptic(error: String?) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(error) {
        if (error != null) haptics.performHapticFeedback(HapticFeedbackType.Reject)
    }
}

private fun iconAlpha(look: CardLook): Float = if (look == CardLook.Offline) Alphas.offline else 1f

// The name and the status line; the status takes a second line only to say why a command failed.
@Composable
private fun CardText(name: String, status: String, statusColour: Color, isOffline: Boolean, isError: Boolean) {
    val colours = Zuhause.colours
    Column(modifier = Modifier.padding(top = Spacing.cardBody)) {
        Text(
            text = name,
            style = Zuhause.type.name,
            colour = if (isOffline) colours.inkMuted else colours.ink,
            maxLines = 2,
        )
        Crossfade(
            targetState = status,
            animationSpec = Motion.fade(),
            modifier = Modifier.padding(top = Spacing.status).semantics { liveRegion = LiveRegionMode.Polite },
            label = "status",
        ) { shown ->
            Text(text = shown, style = Zuhause.type.status, colour = statusColour, maxLines = if (isError) 2 else 1)
        }
    }
}

// The card's control under its text; a device that cannot be reached shows it, but it takes no touch.
@Composable
private fun Control(control: CardControl, name: String, isEnabled: Boolean) {
    when (control) {
        is CardControl.Brightness -> {
            val level = control.level
            Slider(
                value = level.value,
                onValueChange = level.onChange,
                description = name,
                valueText = level.valueText,
                onValueChangeFinished = level.onChangeFinished,
                isEnabled = isEnabled,
                isEmpty = level.isEmpty,
                modifier = Modifier.padding(top = Spacing.cardSlider).heldTouch(),
            )
        }
    }
}

// The action at the top right; a change between a button and the chevron crossfades.
@Composable
private fun Trailing(action: CardAction, look: CardLook, isPending: Boolean) {
    val tone =
        when (look) {
            CardLook.Active -> RoundTone.On
            CardLook.Warning -> RoundTone.Warning
            CardLook.Inactive, CardLook.Offline -> RoundTone.Off
        }
    val isChevron = look == CardLook.Offline || action is CardAction.Details
    Crossfade(targetState = isChevron, animationSpec = Motion.fade(), label = "action") { chevron ->
        when {
            chevron || action is CardAction.Details -> {
                Chevron()
            }

            action is CardAction.Tap -> {
                RoundButton(
                    glyph = action.glyph,
                    description = action.description,
                    onTap = action.onTap,
                    tone = tone,
                    isPending = isPending,
                )
            }

            action is CardAction.Hold -> {
                HoldAction(
                    action = action,
                    isWarning = tone == RoundTone.Warning,
                    isPending = isPending,
                )
            }
        }
    }
}

// The lock's round button: a disc fills from its centre while it is held.
@Composable
private fun HoldAction(action: CardAction.Hold, isWarning: Boolean, isPending: Boolean) {
    val colours = Zuhause.colours
    val progress = rememberHoldProgress()
    val disc by animateColorAsState(
        targetValue = if (isWarning) colours.warning else colours.iconWell,
        animationSpec = Motion.state(),
        label = "disc",
    )
    val fill = if (isWarning) colours.onWarning.copy(alpha = HOLD_FILL) else colours.accent
    val ink = if (isWarning) colours.onWarning else colours.inkMuted
    Box(
        modifier =
        Modifier
            .size(Sizes.action)
            .pendingRing(isPending = isPending, colour = colours.inkMuted)
            .holdToRun(progress = progress, description = action.description, onHeld = action.onHeld)
            .background(disc, CircleShape)
            .drawBehind { drawCircle(color = fill, radius = size.minDimension / 2 * progress.value) },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (progress.value > HOLD_SWAP) colours.onAccent else ink
        Crossfade(targetState = action.glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
            GlyphIcon(glyph = shown, tint = tint, size = Sizes.iconSmall)
        }
    }
}

@Composable
private fun Chevron() {
    Box(
        modifier = Modifier.size(width = Sizes.chevronWidth, height = Sizes.cardTop),
        contentAlignment = Alignment.CenterEnd,
    ) {
        GlyphIcon(
            glyph = Glyph.ChevronRight,
            tint = Zuhause.colours.inkMuted,
            size = Sizes.iconSmall,
            modifier = Modifier.alpha(Alphas.chevron),
        )
    }
}

private fun face(look: CardLook, error: String?, colours: Colours): Color =
    when {
        error != null || look == CardLook.Warning -> colours.warningSurface
        look == CardLook.Active -> colours.surface
        look == CardLook.Offline -> colours.surfaceMuted.copy(alpha = Alphas.offline)
        else -> colours.surfaceMuted
    }

private fun accent(look: CardLook, colours: Colours): Color =
    when (look) {
        CardLook.Active -> colours.accent
        CardLook.Warning -> colours.warning
        CardLook.Inactive, CardLook.Offline -> colours.inkMuted
    }

private const val HOLD_FILL = 0.35f
private const val HOLD_SWAP = 0.5f
