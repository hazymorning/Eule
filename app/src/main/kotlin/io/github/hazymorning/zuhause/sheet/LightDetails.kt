package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.fractionOf
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.ColourSwatches
import io.github.hazymorning.zuhause.design.control.LabelledSlider
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.SliderTrack
import io.github.hazymorning.zuhause.design.control.SliderValue
import io.github.hazymorning.zuhause.design.control.SwitchBar
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.design.control.swatchHueSaturation
import io.github.hazymorning.zuhause.design.control.swatchOf
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.Colour
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import kotlin.math.roundToInt

/**
 * A light's sheet (light-sheet2): the on bar with its brightness, the brightness, the colour temperature over the
 * lamp's own range and the six muted colours, each where the lamp takes it; then the lights of a group. The light
 * follows the brightness while the finger moves; the value where it lifts is sent once, as are the others.
 */
@Composable
internal fun LightDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val light = card.state as? ControlState.Light
    val capabilities = card.capabilities
    val isOn = light?.isOn == true
    val locale = LocalConfiguration.current.locales[0]
    val brightness = rememberBrightness(card, send)
    val isReported = isOn && light.brightness != null
    val percent = percentOf(brightness.value).takeIf { brightness.isHeld || isReported }
    SwitchBar(
        label = stringResource(if (isOn) R.string.card_on else R.string.card_off),
        value = percent?.let { Formats.percentage(it, locale) },
        isOn = isOn,
        onToggle = { send(if (it) Command.TurnOn(card.controls) else Command.TurnOff(card.controls), true) },
    )
    if (capabilities.canSetBrightness) {
        val isEmpty = !isOn && !brightness.isHeld
        LabelledSlider(
            label = stringResource(R.string.sheet_brightness),
            valueText =
            if (isEmpty) {
                stringResource(R.string.card_off)
            } else {
                Formats.percentage(percentOf(brightness.value), locale)
            },
            value = brightness.value,
            onValueChange = brightness::change,
            onValueChangeFinished = brightness::finish,
            isEnabled = !state.isDisabled,
            isEmpty = isEmpty,
        )
    }
    ColourTemperature(state, send)
    if (capabilities.canSetColour) Colours(card, send)
    if (state.included.isNotEmpty()) IncludedLights(state.included, send)
}

// The brightness of a light that is on, 0 while it is off; the light shows it at most every
// `Timing.brightnessInterval` while the finger moves.
@Composable
private fun rememberBrightness(card: CardUiState, send: (Command, Boolean) -> Unit): SliderValue<Float> {
    val light = card.state as? ControlState.Light
    val set = { fraction: Float, isUse: Boolean ->
        send(Command.SetBrightness(card.controls, percentOf(fraction)), isUse)
    }
    return key(card.key) {
        rememberSliderValue(
            reported = fractionOf(light?.brightness?.takeIf { light.isOn }?.coerceAtLeast(1) ?: 0),
            commit = { set(it, true) },
            preview = { set(it, false) },
        )
    }
}

// Over the lamp's own kelvin range, where it reports one.
@Composable
private fun ColourTemperature(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val capabilities = card.capabilities
    val min = capabilities.minColourTemperature ?: 0
    val max = capabilities.maxColourTemperature ?: 0
    if (!capabilities.canSetColourTemperature || max <= min) return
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
    LabelledSlider(
        label = stringResource(R.string.sheet_colour_temperature),
        valueText =
        if (kelvin != null || chosen.isHeld) {
            stringResource(R.string.sheet_kelvin, kelvinAt(chosen.value))
        } else {
            Formats.UNKNOWN_NUMBER
        },
        value = chosen.value,
        onValueChange = chosen::change,
        onValueChangeFinished = chosen::finish,
        track = SliderTrack.Kelvin,
        isEnabled = !state.isDisabled,
    )
}

// The six muted colours; the one nearest the lamp's colour is chosen while it is in colour mode.
@Composable
private fun Colours(card: CardUiState, send: (Command, Boolean) -> Unit) {
    val light = card.state as? ControlState.Light
    val colour = light?.colour?.takeIf { light.colourTemperature == null }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.label)) {
        Text(
            text = stringResource(R.string.sheet_colour),
            style = Zuhause.type.label,
            colour = Zuhause.colours.inkMuted,
        )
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
}

// A group's lights, each with its own switch, in the accent while on.
@Composable
private fun IncludedLights(included: List<ListedControl>, send: (Command, Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader)) {
        SectionHeader(title = stringResource(R.string.sheet_included))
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
                            onTap = { send(toggle(isOn, listed.id), true) },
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
