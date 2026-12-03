package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A tile's [control] under its text; a device that cannot be reached shows it, but it takes no touch. A light's
 * brightness and a speaker's volume fold out while it is on and fold back in when it goes off, so what lies below moves
 * with it. [name] names a slider for TalkBack; [face] is the tile's colour, which rings the slider's thumb and decides
 * the tone of the minus and plus. A slider is grey while the device is off or idle (not [isActive]), such as a closed
 * blind's. A protected level's slider calls [onShortTouch] after a touch too short to move it.
 */
@Composable
internal fun CardFeature(
    control: CardControl,
    name: String,
    isEnabled: Boolean,
    face: Color = Zuhause.colours.surfaceActive,
    isActive: Boolean = true,
    onShortTouch: () -> Unit = {},
) {
    val slider = @Composable { level: CardLevel -> LevelSlider(level, name, isEnabled, isActive, face, onShortTouch) }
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

        is CardControl.Target -> {
            TargetSteps(target = control, isEnabled = isEnabled, isRaised = face == Zuhause.colours.surfaceActive)
        }

        is CardControl.Travel -> {
            TravelButtons(travel = control, isEnabled = isEnabled, isRaised = face == Zuhause.colours.surfaceActive)
        }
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

/** The level a tile's control shows as a slider, if it shows one. */
internal val CardControl.level: CardLevel?
    get() =
        when (this) {
            is CardControl.Brightness -> level
            is CardControl.Volume -> level
            is CardControl.Position -> level
            is CardControl.Target, is CardControl.Travel -> null
        }

@Composable
private fun LevelSlider(
    level: CardLevel,
    name: String,
    isEnabled: Boolean,
    isActive: Boolean,
    face: Color,
    onShortTouch: () -> Unit,
) {
    Slider(
        value = level.value,
        onValueChange = level.onChange,
        description = name,
        valueText = level.valueText,
        onValueChangeFinished = level.onChangeFinished,
        face = face,
        isProtected = level.isProtected,
        onShortTouch = onShortTouch,
        isEnabled = isEnabled,
        isActive = isActive,
    )
}

// The target over its caption between round minus and plus buttons, each step ticking, as a sheet's stepper has them.
@Composable
private fun TargetSteps(target: CardControl.Target, isEnabled: Boolean, isRaised: Boolean) {
    val haptics = rememberHaptics()
    val colours = Zuhause.colours
    val tone = if (isRaised) RoundTone.Raised else RoundTone.Off
    val step = { onStep: () -> Unit ->
        haptics.tick()
        onStep()
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        RoundButton(
            glyph = Glyph.Minus,
            description = stringResource(R.string.control_decrease),
            onTap = { step(target.onLower) },
            tone = tone,
            isEnabled = isEnabled && target.canLower,
        )
        Column(
            modifier = Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = target.value, style = Zuhause.type.title, colour = colours.ink, maxLines = 1)
            Text(text = target.caption, style = Zuhause.type.small, colour = colours.inkTertiary, maxLines = 1)
        }
        RoundButton(
            glyph = Glyph.Plus,
            description = stringResource(R.string.control_increase),
            onTap = { step(target.onRaise) },
            tone = tone,
            isEnabled = isEnabled && target.canRaise,
        )
    }
}

// Open, Stop and Close as round buttons in a row, each tap ticking, as a sheet's tray has them.
@Composable
private fun TravelButtons(travel: CardControl.Travel, isEnabled: Boolean, isRaised: Boolean) {
    val haptics = rememberHaptics()
    val tone = if (isRaised) RoundTone.Raised else RoundTone.Off
    val tap = { onTap: () -> Unit ->
        haptics.tick()
        onTap()
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        RoundButton(
            glyph = Glyph.ArrowUp,
            description = stringResource(R.string.control_open),
            onTap = { tap(travel.onOpen) },
            tone = tone,
            isEnabled = isEnabled,
        )
        RoundButton(
            glyph = Glyph.Stop,
            description = stringResource(R.string.control_stop),
            onTap = { tap(travel.onStop) },
            tone = tone,
            isEnabled = isEnabled,
        )
        RoundButton(
            glyph = Glyph.ArrowDown,
            description = stringResource(R.string.control_close),
            onTap = { tap(travel.onClose) },
            tone = tone,
            isEnabled = isEnabled,
        )
    }
}
