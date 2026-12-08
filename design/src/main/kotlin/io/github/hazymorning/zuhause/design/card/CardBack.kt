package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.ButtonPair
import io.github.hazymorning.zuhause.design.control.PairedButton
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.disc
import io.github.hazymorning.zuhause.design.control.holdToRun
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.control.raiseOf
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.control.rememberHoldProgress
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Lift
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlin.math.max

/**
 * A card's back: its [status] at the top, in bold, on [statusLines] lines at most and as many as leave room for the
 * controls, in [statusColour], such as a light's brightness or why the last command failed; across from it the button
 * that opens the device's sheet ([onOpen]), a glyph without a disc; and at the foot the card's [controls], at least a
 * grid's gap under the status.
 */
@Composable
internal fun CardBackFace(
    status: String,
    statusColour: Color,
    statusLines: Int,
    onOpen: () -> Unit,
    controls: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val head = @Composable {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            // TalkBack reads a state out as it changes.
            Crossfade(
                targetState = status,
                animationSpec = Motion.fade(),
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                label = "status",
            ) { shown ->
                Text(text = shown, style = Zuhause.type.heading, colour = statusColour, maxLines = statusLines)
            }
            Spacer(modifier = Modifier.width(Spacing.related))
            DetailsButton(onOpen = onOpen)
        }
    }
    Layout(contents = listOf(head, controls), modifier = modifier) { (heads, feet), constraints ->
        val width = constraints.maxWidth
        val gap = Spacing.item.roundToPx()
        val foot = feet.first().measure(Constraints(maxWidth = width))
        val room =
            if (constraints.hasBoundedHeight) {
                (constraints.maxHeight - foot.height - gap).coerceAtLeast(0)
            } else {
                Int.MAX_VALUE
            }
        val top = heads.first().measure(Constraints(maxWidth = width, maxHeight = room))
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else top.height + gap + foot.height
        layout(width, height) {
            top.place(0, 0)
            foot.place(0, height - foot.height)
        }
    }
}

// The button at the top of a card's back that opens the device's sheet: its glyph alone, in the middle of the first
// line of the status beside it, as quiet as the chevron of the front. Compose widens its touch to a control's.
@Composable
private fun DetailsButton(onOpen: () -> Unit) {
    val line = with(LocalDensity.current) { Zuhause.type.heading.lineHeight.toDp() }
    val description = stringResource(R.string.control_details)
    Box(
        modifier =
        Modifier
            .size(width = Sizes.icon, height = line)
            .tappable(onTap = onOpen)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = Glyph.Details, tint = Zuhause.colours.textSecondary, size = Sizes.iconSmall)
    }
}

/**
 * The controls at the foot of a card's back: its [buttons] in one row at the start, and its [slider] beside them as far
 * as the row goes, where it keeps at least [Sizes.sliderLeast] there. Where it would not, a card that [stacks], a tile,
 * lays the slider across the whole row under the buttons; one that does not, a card in one line, leaves it to the
 * device's sheet. Without buttons the slider takes the whole row.
 */
@Composable
internal fun CardControls(
    buttons: (@Composable () -> Unit)?,
    slider: (@Composable () -> Unit)?,
    stacks: Boolean,
    modifier: Modifier = Modifier,
) {
    Layout(
        contents = listOf(buttons ?: {}, slider ?: {}),
        modifier = modifier.fillMaxWidth(),
    ) { (rows, sliders), constraints ->
        val width = constraints.maxWidth
        val gap = Spacing.item.roundToPx()
        val row = rows.firstOrNull()?.measure(Constraints(maxWidth = width))
        val level = sliders.firstOrNull()
        val beside = if (row == null) width else width - row.width - gap
        val isBeside = level != null && row != null && beside >= Sizes.sliderLeast.roundToPx()
        val isUnder = level != null && row != null && !isBeside && stacks
        val shown =
            when {
                level == null -> null
                isBeside -> level.measure(Constraints.fixedWidth(beside))
                row == null || isUnder -> level.measure(Constraints.fixedWidth(width))
                else -> null
            }
        val rowHeight = row?.height ?: 0
        val height =
            if (isUnder && shown != null) rowHeight + gap + shown.height else max(rowHeight, shown?.height ?: 0)
        layout(width, height) {
            if (isUnder && shown != null) {
                row?.place(0, 0)
                shown.place(0, rowHeight + gap)
            } else {
                row?.place(0, (height - rowHeight) / 2)
                shown?.place(if (isBeside && row != null) row.width + gap else 0, (height - shown.height) / 2)
            }
        }
    }
}

/**
 * The buttons of a card's back, a tile's action high ([Sizes.tileAction]), in one row: [previous] where given, the
 * round [action], such as a switch or play, in the accent while the device is on ([isOn]) and raised off the card while
 * it is off, and [next]; or a thermostat's minus and plus, or a blind's Open and Close, on the one capsule they share
 * ([control]). [isPending] turns the ring around the action until the home confirms.
 */
@Composable
internal fun CardButtons(
    action: CardAction,
    control: CardControl?,
    previous: CardAction.Tap?,
    next: CardAction.Tap?,
    isOn: Boolean,
    isPending: Boolean,
) {
    val size = Sizes.tileAction
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.related),
    ) {
        if (previous != null) Skip(previous, size)
        when (action) {
            is CardAction.Tap -> {
                RoundButton(
                    glyph = action.glyph,
                    description = action.description,
                    onTap = action.onTap,
                    tone = if (isOn) RoundTone.On else RoundTone.Raised,
                    size = size,
                    isPending = isPending,
                )
            }

            is CardAction.Hold -> {
                HoldAction(action = action, tone = cardTone(isOn), isPending = isPending, size = size)
            }

            CardAction.Details -> {}
        }
        if (next != null) Skip(next, size)
        if (control != null && control.isButtons) PairButtons(control = control, isOn = isOn, size = size)
    }
}

/** Whether a card's back has buttons: a round action, a step back or on, or a pair of buttons. */
internal fun hasButtons(
    action: CardAction,
    control: CardControl?,
    previous: CardAction.Tap?,
    next: CardAction.Tap?,
): Boolean = action !is CardAction.Details || previous != null || next != null || control?.isButtons == true

// A step back or on beside play, as a player's: without a disc, its glyph in the middle of a touch as large as one.
@Composable
private fun Skip(skip: CardAction.Tap, size: Dp) {
    RoundButton(
        glyph = skip.glyph,
        description = skip.description,
        onTap = skip.onTap,
        tone = RoundTone.Clear,
        size = size,
    )
}

/**
 * A card's two buttons on the one capsule they share, as tall as its action ([size]), each tap ticking: a thermostat's
 * minus and plus, whose target the card's status says, or a blind's Open and Close, the one of the way it moves turned
 * into Stop while it moves. The capsule stands raised off a card that is off, as its round action would, and lies as a
 * control's disc on the face of one that is on ([isOn]).
 */
@Composable
private fun PairButtons(control: CardControl, isOn: Boolean, size: Dp) {
    val haptics = rememberHaptics()
    val tone = cardTone(isOn)
    val tap = { onTap: () -> Unit ->
        {
            haptics.tick()
            onTap()
        }
    }
    val stop = stringResource(R.string.control_stop)
    when (control) {
        is CardControl.Target -> {
            ButtonPair(
                start =
                PairedButton(
                    glyph = Glyph.Minus,
                    description = stringResource(R.string.control_decrease),
                    isEnabled = control.canLower,
                    onTap = tap(control.onLower),
                ),
                end =
                PairedButton(
                    glyph = Glyph.Plus,
                    description = stringResource(R.string.control_increase),
                    isEnabled = control.canRaise,
                    onTap = tap(control.onRaise),
                ),
                tone = tone,
                size = size,
            )
        }

        is CardControl.Travel -> {
            ButtonPair(
                start =
                PairedButton(
                    glyph = if (control.isOpening) Glyph.Stop else Glyph.ArrowUp,
                    description = if (control.isOpening) stop else stringResource(R.string.control_open),
                    onTap = tap(if (control.isOpening) control.onStop else control.onOpen),
                ),
                end =
                PairedButton(
                    glyph = if (control.isClosing) Glyph.Stop else Glyph.ArrowDown,
                    description = if (control.isClosing) stop else stringResource(R.string.control_close),
                    onTap = tap(if (control.isClosing) control.onStop else control.onClose),
                ),
                tone = tone,
                size = size,
            )
        }

        else -> {}
    }
}

// The tone of what stands on a card's back where it has no accent: on a card that is off, raised off it; on one that
// is on, a control's disc on its face.
internal fun cardTone(isOn: Boolean): RoundTone = if (isOn) RoundTone.OnFace else RoundTone.Raised

// A lock's or a garage door's round button, [size] across, in [tone], raised off a card that is off in the primary
// ink, else a control's disc with its symbol receding: the accent fills it from its centre while it is held.
@Composable
private fun HoldAction(action: CardAction.Hold, tone: RoundTone, isPending: Boolean, size: Dp) {
    val colours = Zuhause.colours
    val progress = rememberHoldProgress()
    val disc by animateColorAsState(disc(tone, colours, Zuhause.controlFace), Motion.state(), label = "disc")
    val ink by animateColorAsState(
        if (tone == RoundTone.Raised) colours.textPrimary else colours.textSecondary,
        Motion.state(),
        label = "ink",
    )
    val fill = colours.accent
    Box(
        modifier =
        Modifier
            .size(size)
            .pendingRing(isPending = isPending, colour = colours.textSecondary)
            .holdToRun(progress = progress, description = action.description, onHeld = action.onHeld)
            .raisedBy(raise = raiseOf(tone), face = disc, shape = CircleShape, lift = Lift.Control)
            .drawBehind { drawCircle(color = fill, radius = this.size.minDimension / 2 * progress.value) },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (progress.value > HOLD_SWAP) colours.onAccent else ink
        Crossfade(targetState = action.glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
            GlyphIcon(glyph = shown, tint = tint, size = Sizes.iconSmall)
        }
    }
}

/** The level a card's control sets with its slider, if it has one: a light's brightness, a volume, a position. */
internal val CardControl.level: CardLevel?
    get() =
        when (this) {
            is CardControl.Brightness -> level
            is CardControl.Volume -> level
            is CardControl.Position -> level
            is CardControl.Target, is CardControl.Travel -> null
        }

/** A card's control of two buttons on one capsule: a thermostat's − and +, a blind's Open and Close. */
internal val CardControl.isButtons: Boolean
    get() = this is CardControl.Target || this is CardControl.Travel

private const val HOLD_SWAP = 0.5f
