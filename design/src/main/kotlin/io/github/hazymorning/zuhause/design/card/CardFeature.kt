package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.ButtonPair
import io.github.hazymorning.zuhause.design.control.PairedButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A tile's slider under its words, a gap ([Spacing.m]) below them; a device that cannot be reached shows it, but it
 * takes no touch. A light's brightness and a speaker's volume fold out, gap and all, while it is on and fold back in
 * when it goes off, and the words rise and settle with it. [name] names a slider for TalkBack; [face] is the tile's
 * colour, which rings the slider's thumb. A slider is grey while the device is off or idle (not [isActive]), such as a
 * closed blind's. A protected level's slider calls [onShortTouch] after a touch too short to move it.
 */
@Composable
internal fun CardFeature(
    control: CardControl,
    name: String,
    isEnabled: Boolean,
    face: Color = Zuhause.colours.surfaceOn,
    isActive: Boolean = true,
    onShortTouch: () -> Unit = {},
) {
    val below = Modifier.padding(top = Spacing.m)
    val slider = @Composable { level: CardLevel ->
        LevelSlider(level, name, isEnabled, isActive, face, onShortTouch, below)
    }
    when (control) {
        is CardControl.Brightness -> {
            Folding(isShown = control.isShown) { slider(control.level) }
        }

        is CardControl.Volume -> {
            Folding(isShown = control.isShown) { slider(control.level) }
        }

        is CardControl.Position -> {
            slider(control.level)
        }

        // A thermostat's minus and plus and a blind's Open and Close stand where the tile's action does instead.
        is CardControl.Target, is CardControl.Travel -> {}
    }
}

@Composable
private fun Folding(isShown: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = isShown,
        enter = expandVertically(Motion.fold, clip = false) + fadeIn(Motion.fade()),
        exit = shrinkVertically(Motion.fold, clip = false) + fadeOut(Motion.fade()),
    ) { content() }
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
 * A tile's two buttons where another tile has its round action, on the one capsule they share, each tap ticking: a
 * thermostat's minus and plus, whose target the tile's state line says, or a blind's Open and Close, the one of the way
 * it moves turned into Stop while it moves. [isRaised] lifts the capsule off an active tile's face.
 */
@Composable
internal fun HeadButtons(control: CardControl, isRaised: Boolean) {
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
            )
        }

        else -> {}
    }
}
