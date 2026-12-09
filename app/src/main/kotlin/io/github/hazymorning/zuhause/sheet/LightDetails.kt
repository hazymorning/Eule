package io.github.hazymorning.zuhause.sheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.fractionOf
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.ColourSwatches
import io.github.hazymorning.zuhause.design.control.Labelled
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.SliderTrack
import io.github.hazymorning.zuhause.design.control.SliderValue
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.design.control.swatchHueSaturation
import io.github.hazymorning.zuhause.design.control.swatchOf
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.Colour
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import kotlin.math.roundToInt

/**
 * A light's controls under its switch ([mainKeys]), while its sheet's head tells whether it is on: its brightness, which
 * its slider tells while the lamp is on, then, while it is on, its colour; then the lights of a group under their
 * name. The light follows the brightness while the finger moves; the value where the finger lifts is sent once, as are
 * the others.
 */
@Composable
internal fun LightDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val isOn = (card.state as? ControlState.Light)?.isOn == true
    val locale = LocalConfiguration.current.locales[0]
    val brightness = rememberBrightness(card, send)
    if (card.capabilities.canSetBrightness) {
        Slider(
            value = brightness.value,
            onValueChange = brightness::change,
            description = stringResource(R.string.sheet_brightness),
            valueText = Formats.percentage(percentOf(brightness.value), locale),
            onValueChangeFinished = brightness::finish,
            isEnabled = !state.isDisabled,
            isActive = isOn,
            // A lamp that is off has no brightness to tell, but the one a finger sets on it.
            isValueShown = isOn || brightness.isHeld,
        )
    }
    // A light that is off has no colour, so its colour temperature and moods unfold once it is on, never with a made-up
    // value.
    AnimatedVisibility(
        visible = isOn,
        enter = expandVertically(Motion.fold) + fadeIn(Motion.fade()),
        exit = shrinkVertically(Motion.fold) + fadeOut(Motion.fade()),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.group)) { LightColour(state, send) }
    }
    if (state.included.isNotEmpty()) IncludedLights(state.included, send)
}

// The light's colour: its colour temperature over the lamp's own range, its light moods, or, where the lamp takes both,
// the two as tabs over them, the moods first while the lamp shows a colour. Neither is named: the tabs say what they
// switch between, the temperature's track shows its colours and its value, and the moods are colours.
@Composable
private fun LightColour(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val kelvin = rememberKelvin(state, send)
    val hasColour = card.capabilities.canSetColour
    when {
        kelvin != null && hasColour -> {
            val light = card.state as? ControlState.Light
            val showsColour = light?.colour != null && light.colourTemperature == null
            var mode by rememberSaveable(card.key) { mutableIntStateOf(if (showsColour) MOODS else KELVIN) }
            Tabs(
                options =
                listOf(stringResource(R.string.sheet_colour_temperature), stringResource(R.string.sheet_light_mood)),
                selected = mode,
                onSelect = { mode = it },
            )
            if (mode == KELVIN) KelvinSlider(kelvin) else Colours(card, send)
        }

        kelvin != null -> KelvinSlider(kelvin)

        hasColour -> Colours(card, send)
    }
}

private const val KELVIN = 0
private const val MOODS = 1

// The brightness of a light that is on, 0 while it is off; the light shows it at most every
// `Timing.followInterval` while the finger moves.
@Composable
private fun rememberBrightness(card: CardUiState, send: (Command, Boolean) -> Unit): SliderValue<Float> {
    val light = card.state as? ControlState.Light
    val set = { fraction: Float, isUse: Boolean ->
        send(Command.SetBrightness(card.controls, percentOf(fraction)), isUse)
    }
    return key(card.key) {
        rememberSliderValue(
            reported = fractionOf(light?.brightness?.takeIf { light.isOn } ?: 0),
            commit = { set(it, true) },
            preview = { set(it, false) },
        )
    }
}

// A colour temperature on its way to the lamp: where the slider stands, its words, whether there is one to tell, which
// there is not while the lamp shows a colour, and whether a finger can move it.
private class Kelvin(val chosen: SliderValue<Float>, val text: String, val isKnown: Boolean, val isEnabled: Boolean)

// The colour temperature over the lamp's own kelvin range, where it reports one; null where it has none.
@Composable
private fun rememberKelvin(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit): Kelvin? {
    val card = state.card
    val capabilities = card.capabilities
    val min = capabilities.minColourTemperature ?: 0
    val max = capabilities.maxColourTemperature ?: 0
    if (!capabilities.canSetColourTemperature || max <= min) return null
    val reported = (card.state as? ControlState.Light)?.colourTemperature
    val kelvin = reported?.coerceIn(minimumValue = min, maximumValue = max)
    val kelvinAt = { fraction: Float -> min + ((max - min) * fraction).roundToInt() }
    val chosen =
        key(card.key) {
            rememberSliderValue(
                reported = ((kelvin ?: min) - min).toFloat() / (max - min),
                commit = { send(Command.SetColourTemperature(card.controls, kelvinAt(it)), true) },
            )
        }
    // A lamp showing a colour has no temperature: its slider then tells none, never a tone it is not in.
    val isKnown = kelvin != null || chosen.isHeld
    val text = stringResource(R.string.sheet_kelvin, kelvinAt(chosen.value))
    return Kelvin(chosen = chosen, text = text, isKnown = isKnown, isEnabled = !state.isDisabled)
}

// The colour temperature's slider, its track the colours it spans.
@Composable
private fun KelvinSlider(kelvin: Kelvin) {
    Slider(
        value = kelvin.chosen.value,
        onValueChange = kelvin.chosen::change,
        description = stringResource(R.string.sheet_colour_temperature),
        valueText = kelvin.text,
        onValueChangeFinished = kelvin.chosen::finish,
        track = SliderTrack.Kelvin,
        isEnabled = kelvin.isEnabled,
        isValueShown = kelvin.isKnown,
    )
}

// The six light moods; the one nearest the lamp's colour is chosen while it is in colour mode.
@Composable
private fun Colours(card: CardUiState, send: (Command, Boolean) -> Unit) {
    val light = card.state as? ControlState.Light
    val colour = light?.colour?.takeIf { light.colourTemperature == null }
    ColourSwatches(
        selected =
        colour?.let { swatchOf(hue = it.hue.toFloat(), saturation = fractionOf(it.saturation.roundToInt())) },
        onSelect = { index ->
            val (hue, saturation) = swatchHueSaturation(index)
            val chosen = Colour(hue = hue.toDouble(), saturation = percentOf(saturation).toDouble())
            send(Command.SetColour(card.controls, chosen), true)
        },
    )
}

// A group's lights under their name, each with its own switch, in the accent while on.
@Composable
private fun IncludedLights(included: List<ListedControl>, send: (Command, Boolean) -> Unit) {
    val haptics = rememberHaptics()
    Labelled(label = stringResource(R.string.sheet_included)) {
        SettingsGroup(
            rows =
            included.map { listed ->
                @Composable {
                    val isOn = (listed.state as? ControlState.Light)?.isOn == true
                    SettingsRow(label = listed.name) {
                        RoundButton(
                            glyph = Glyph.Power,
                            description =
                            stringResource(if (isOn) R.string.card_turn_off else R.string.card_turn_on, listed.name),
                            onTap = {
                                haptics.toggle(!isOn)
                                send(toggle(isOn, listed.id), true)
                            },
                            tone = if (isOn) RoundTone.On else RoundTone.Off,
                            isEnabled = listed.state != ControlState.Unavailable,
                        )
                    }
                }
            },
        )
    }
}

private fun toggle(isOn: Boolean, control: ControlId): Command =
    if (isOn) Command.TurnOff(listOf(control)) else Command.TurnOn(listOf(control))
