package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.ButtonPair
import io.github.hazymorning.zuhause.design.control.PairedButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.control.sliderValueWidth
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The line at a tile's foot, as tall on every tile ([Sizes.tileFoot]), so that the names over it stand on one line
 * across a row of tiles whatever each shows: its [slider] with its value at its end, a light's brightness, a player's
 * volume or a blind's position in per cent, in a room as wide on every tile ([sliderValueWidth]), so the sliders are
 * as long as each other; or, where the tile shows no slider now, such as a light that is off, its state in words
 * ([text], in [colour]) at its start. The one fades into the other as a light goes on or off; nothing above it moves.
 * A device that cannot be reached shows its slider, but it takes no touch ([isEnabled]). [name] names the slider for
 * TalkBack; [face] is the tile's colour, which rings the slider's thumb. A slider is grey while the device is off or
 * idle (not [isActive]), such as a closed blind's. A protected level's slider calls [onShortTouch] after a touch too
 * short to move it.
 */
@Suppress("LongParameterList")
@Composable
internal fun TileFoot(
    slider: CardLevel?,
    text: String,
    colour: Color,
    name: String,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
    face: Color = Zuhause.colours.surfaceOn,
    isActive: Boolean = true,
    onShortTouch: () -> Unit = {},
) {
    val type = Zuhause.type
    val quiet = Zuhause.colours.textSecondary
    // The slider last shown stays while it fades out.
    var last by remember { mutableStateOf(slider) }
    if (slider != null) last = slider
    val valueWidth = sliderValueWidth()
    Crossfade(
        targetState = slider != null,
        animationSpec = Motion.fade(),
        modifier = modifier.fillMaxWidth().heightIn(min = Sizes.tileFoot),
        label = "foot",
    ) { hasSlider ->
        val level = last.takeIf { hasSlider }
        if (level != null) {
            // The slider stands at the top of the foot, its thumb's collar flush with it, so that it keeps close to the
            // words over it; its value stands on its centre line.
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = Sizes.thumbCollar).height(Sizes.thumb),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.item),
            ) {
                LevelSlider(level, name, isEnabled, isActive, face, onShortTouch, Modifier.weight(1f))
                Text(
                    text = level.valueText,
                    style = type.label,
                    colour = quiet,
                    align = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.widthIn(min = valueWidth).wrapContentHeight(unbounded = true),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.tileFoot),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // TalkBack reads a state out as it changes.
                Crossfade(
                    targetState = text,
                    animationSpec = Motion.fade(),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    label = "state",
                ) { shown -> Text(text = shown, style = type.label, colour = colour, maxLines = 1) }
            }
        }
    }
}

/** The level a tile's control shows as a slider right now, if it shows one: not while it is folded in. */
internal val CardControl.shownLevel: CardLevel?
    get() =
        when (this) {
            is CardControl.Brightness -> level.takeIf { isShown }
            is CardControl.Volume -> level.takeIf { isShown }
            is CardControl.Position -> level
            is CardControl.Target, is CardControl.Travel -> null
        }

/** A tile's control of two buttons, which stand where its action does: a thermostat's − and +, a blind's Open and Close. */
internal val CardControl.isButtons: Boolean
    get() = this is CardControl.Target || this is CardControl.Travel

/** The level a tile's control shows as a slider, if it shows one. */
internal val CardControl.level: CardLevel?
    get() =
        when (this) {
            is CardControl.Brightness -> level
            is CardControl.Volume -> level
            is CardControl.Position -> level
            is CardControl.Target, is CardControl.Travel -> null
        }

@Suppress("LongParameterList")
@Composable
private fun LevelSlider(
    level: CardLevel,
    name: String,
    isEnabled: Boolean,
    isActive: Boolean,
    face: Color,
    onShortTouch: () -> Unit,
    modifier: Modifier,
) {
    Slider(
        value = level.value,
        onValueChange = level.onChange,
        description = name,
        valueText = level.valueText,
        modifier = modifier,
        onValueChangeFinished = level.onChangeFinished,
        face = face,
        isProtected = level.isProtected,
        onShortTouch = onShortTouch,
        isEnabled = isEnabled,
        isActive = isActive,
    )
}

/**
 * A tile's two buttons where another tile has its round action, on the one capsule they share, as tall as that action
 * ([size]), each tap ticking: a thermostat's minus and plus, whose target the tile's state line says, or a blind's Open
 * and Close, the one of the way it moves turned into Stop while it moves. [isRaised] lifts the capsule off an active
 * tile's face.
 */
@Composable
internal fun HeadButtons(control: CardControl, isRaised: Boolean, size: Dp) {
    val haptics = rememberHaptics()
    val tone = if (isRaised) RoundTone.Raised else RoundTone.Quiet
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
