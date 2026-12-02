package io.github.hazymorning.zuhause.design.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.ControlButton
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.heldTouch
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A card's [control] under its text, as Home Assistant's tile card shows a feature; a device that cannot be reached
 * shows it, but it takes no touch. [name] names a bar for TalkBack.
 */
@Composable
internal fun CardFeature(control: CardControl, name: String, isEnabled: Boolean) {
    val modifier = Modifier.padding(top = Spacing.cardSlider)
    when (control) {
        is CardControl.Brightness -> {
            LevelBar(level = control.level, name = name, isEnabled = isEnabled, modifier = modifier)
        }

        is CardControl.Position -> {
            LevelBar(level = control.level, name = name, isEnabled = isEnabled, modifier = modifier)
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
private fun LevelBar(level: CardLevel, name: String, isEnabled: Boolean, modifier: Modifier) {
    Slider(
        value = level.value,
        onValueChange = level.onChange,
        description = name,
        valueText = level.valueText,
        onValueChangeFinished = level.onChangeFinished,
        isEnabled = isEnabled,
        isEmpty = level.isEmpty,
        modifier = modifier.heldTouch(),
    )
}

// The target between − and +, as Home Assistant's target temperature feature has it; the buttons are as narrow as
// the card's action, so that the target has room on a small card at a large font scale.
@Composable
private fun TargetSteps(target: CardControl.Target, isEnabled: Boolean, modifier: Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.buttons),
    ) {
        ControlButton(
            glyph = Glyph.Minus,
            description = stringResource(R.string.control_decrease),
            onTap = target.onLower,
            isEnabled = isEnabled && target.canLower,
            modifier = Modifier.width(Sizes.action),
        )
        Text(
            text = target.value,
            style = Zuhause.type.name,
            colour = Zuhause.colours.ink,
            align = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        ControlButton(
            glyph = Glyph.Plus,
            description = stringResource(R.string.control_increase),
            onTap = target.onRaise,
            isEnabled = isEnabled && target.canRaise,
            modifier = Modifier.width(Sizes.action),
        )
    }
}

// Open, Stop and Close side by side, as Home Assistant's cover feature has them.
@Composable
private fun TravelButtons(travel: CardControl.Travel, isEnabled: Boolean, modifier: Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.buttons)) {
        ControlButton(
            glyph = Glyph.ArrowUp,
            description = stringResource(R.string.control_open),
            onTap = travel.onOpen,
            isEnabled = isEnabled,
            modifier = Modifier.weight(1f),
        )
        ControlButton(
            glyph = Glyph.Stop,
            description = stringResource(R.string.control_stop),
            onTap = travel.onStop,
            isEnabled = isEnabled,
            modifier = Modifier.weight(1f),
        )
        ControlButton(
            glyph = Glyph.ArrowDown,
            description = stringResource(R.string.control_close),
            onTap = travel.onClose,
            isEnabled = isEnabled,
            modifier = Modifier.weight(1f),
        )
    }
}
