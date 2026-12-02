package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.heldTouch
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A card's [control] under its text; a device that cannot be reached shows it, but it takes no touch. A light's
 * brightness folds out while the light is on and folds back in when it goes off, so what lies below moves with it.
 * [name] names a slider for TalkBack.
 */
@Composable
internal fun CardFeature(control: CardControl, name: String, isEnabled: Boolean) {
    val modifier = Modifier.padding(top = Spacing.cardSlider)
    when (control) {
        is CardControl.Brightness -> {
            AnimatedVisibility(
                visible = control.isShown,
                enter = expandVertically(Motion.fold, clip = false) + fadeIn(Motion.fade()),
                exit = shrinkVertically(Motion.fold, clip = false) + fadeOut(Motion.fade()),
            ) {
                LevelSlider(level = control.level, name = name, isEnabled = isEnabled, modifier = modifier)
            }
        }

        is CardControl.Position -> {
            LevelSlider(level = control.level, name = name, isEnabled = isEnabled, modifier = modifier)
        }

        is CardControl.Target -> {
            TargetSteps(target = control, isEnabled = isEnabled, modifier = modifier)
        }

        is CardControl.Travel -> {
            TravelButtons(travel = control, isEnabled = isEnabled, modifier = modifier)
        }
    }
}

@Composable
private fun LevelSlider(level: CardLevel, name: String, isEnabled: Boolean, modifier: Modifier) {
    Slider(
        value = level.value,
        onValueChange = level.onChange,
        description = name,
        valueText = level.valueText,
        onValueChangeFinished = level.onChangeFinished,
        isEnabled = isEnabled,
        modifier = modifier.heldTouch(),
    )
}

// The target between round minus and plus buttons, each step ticking, as a sheet's stepper has them.
@Composable
private fun TargetSteps(target: CardControl.Target, isEnabled: Boolean, modifier: Modifier) {
    val haptics = LocalHapticFeedback.current
    val step = { onStep: () -> Unit ->
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onStep()
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
    ) {
        RoundButton(
            glyph = Glyph.Minus,
            description = stringResource(R.string.control_decrease),
            onTap = { step(target.onLower) },
            isEnabled = isEnabled && target.canLower,
        )
        Text(
            text = target.value,
            style = Zuhause.type.name,
            colour = Zuhause.colours.ink,
            align = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        RoundButton(
            glyph = Glyph.Plus,
            description = stringResource(R.string.control_increase),
            onTap = { step(target.onRaise) },
            isEnabled = isEnabled && target.canRaise,
        )
    }
}

// Open, Stop and Close as round buttons in a row, each tap ticking, as a sheet's tray has them.
@Composable
private fun TravelButtons(travel: CardControl.Travel, isEnabled: Boolean, modifier: Modifier) {
    val haptics = LocalHapticFeedback.current
    val tap = { onTap: () -> Unit ->
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onTap()
    }
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.inline)) {
        RoundButton(
            glyph = Glyph.ArrowUp,
            description = stringResource(R.string.control_open),
            onTap = { tap(travel.onOpen) },
            isEnabled = isEnabled,
        )
        RoundButton(
            glyph = Glyph.Stop,
            description = stringResource(R.string.control_stop),
            onTap = { tap(travel.onStop) },
            isEnabled = isEnabled,
        )
        RoundButton(
            glyph = Glyph.ArrowDown,
            description = stringResource(R.string.control_close),
            onTap = { tap(travel.onClose) },
            isEnabled = isEnabled,
        )
    }
}
