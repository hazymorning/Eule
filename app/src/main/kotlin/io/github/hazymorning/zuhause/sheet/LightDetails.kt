package io.github.hazymorning.zuhause.sheet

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
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.SliderTrack
import io.github.hazymorning.zuhause.design.control.SliderValue
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.control.Toggle
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.design.control.swatchHueSaturation
import io.github.hazymorning.zuhause.design.control.swatchOf
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.sheet.ControlGap
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.haclient.Colour
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import kotlin.math.roundToInt

/**
 * A light's controls under its sheet's head, which tells whether it is on and holds its switch ([powerSwitch]): its
 * brightness, then its colour, a control's gap apart, as one group. While the lamp is off they stay where they are and
 * recede ([Alphas.off]), and tell no value, never a made-up one; a touch on one switches the lamp on with what it sets.
 * The lights of a group lie under the sheet's Details ([deviceDetails]). The light follows the brightness while the
 * finger moves; the value where the finger lifts is sent once, as are the others.
 */
@Composable
internal fun LightDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val isOn = (card.state as? ControlState.Light)?.isOn == true
    val locale = LocalConfiguration.current.locales[0]
    val brightness = rememberBrightness(card, send)
    Column(verticalArrangement = Arrangement.spacedBy(ControlGap)) {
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
        LightColour(state = state, isOn = isOn, send = send)
    }
}

// The light's colour: its colour temperature over the lamp's own range, its light moods, or, where the lamp takes both,
// the two as tabs over them, the moods first while the lamp shows a colour. The temperature's slider names itself and
// tells its value, as every slider does, and the moods are colours with their names; both recede while the lamp is
// off ([isOn]). The tabs only choose what shows, and so stay, but their mark is no accent then, as a thermostat's Off.
@Composable
private fun LightColour(state: DetailsSheetUiState, isOn: Boolean, send: (Command, Boolean) -> Unit) {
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
                // Nothing on a sheet stands in the accent while its device is off.
                isActive = isOn,
            )
            if (mode == KELVIN) KelvinSlider(kelvin, isOn) else Colours(card, isOn, send)
        }

        kelvin != null -> KelvinSlider(kelvin, isOn)

        hasColour -> Colours(card, isOn, send)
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

// The colour temperature's slider, from the warmest the lamp takes to the coolest: a place, not an amount, so a mark
// where it stands and no fill, and neither while the lamp is off or shows a colour.
@Composable
private fun KelvinSlider(kelvin: Kelvin, isOn: Boolean) {
    Slider(
        value = kelvin.chosen.value,
        onValueChange = kelvin.chosen::change,
        description = stringResource(R.string.sheet_colour_temperature),
        valueText = kelvin.text,
        onValueChangeFinished = kelvin.chosen::finish,
        track = SliderTrack.Position,
        isEnabled = kelvin.isEnabled,
        isActive = isOn,
        isValueShown = kelvin.isKnown,
    )
}

// The six light moods; the one nearest the lamp's colour is chosen while it is in colour mode.
@Composable
private fun Colours(card: CardUiState, isOn: Boolean, send: (Command, Boolean) -> Unit) {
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
        isActive = isOn,
    )
}

// A group's lights under their name, each with its own switch, as a light's sheet has it in its head.
@Composable
internal fun IncludedLights(included: List<ListedControl>, send: (Command, Boolean) -> Unit) {
    Labelled(label = stringResource(R.string.sheet_included)) {
        SettingsGroup(
            rows =
            included.map { listed ->
                @Composable {
                    val isOn = (listed.state as? ControlState.Light)?.isOn == true
                    SettingsRow(label = listed.name) {
                        Toggle(
                            isOn = isOn,
                            onToggle = { send(toggle(isOn, listed.id), true) },
                            description = listed.name,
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
