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
import io.github.hazymorning.zuhause.design.control.LabelledSlider
import io.github.hazymorning.zuhause.design.control.PowerBlock
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.SliderSize
import io.github.hazymorning.zuhause.design.control.SliderTrack
import io.github.hazymorning.zuhause.design.control.SliderValue
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.design.control.swatchHueSaturation
import io.github.hazymorning.zuhause.design.control.swatchOf
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.Colour
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import kotlin.math.roundToInt

/**
 * A light's sheet: its state and brightness right on the sheet with an explicit switch, then, while it is on, its
 * colour temperature over the lamp's own range and its light moods, as two tabs where the lamp takes both; then the
 * lights of a group. The light follows the brightness while the finger moves; the value where it lifts is sent once,
 * as are the others.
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
    val canDim = capabilities.canSetBrightness
    PowerBlock(
        value =
        when {
            percent != null -> Formats.percentage(percent, locale)
            isOn -> stringResource(R.string.card_on)
            else -> stringResource(R.string.card_off)
        },
        isOn = isOn,
        switchLabel = stringResource(if (isOn) R.string.card_on else R.string.card_off),
        onToggle = { send(if (it) Command.TurnOn(card.controls) else Command.TurnOff(card.controls), true) },
        isEnabled = !state.isDisabled,
        content =
        if (canDim) {
            {
                Slider(
                    value = brightness.value,
                    onValueChange = brightness::change,
                    description = stringResource(R.string.sheet_brightness),
                    valueText = Formats.percentage(percentOf(brightness.value), locale),
                    onValueChangeFinished = brightness::finish,
                    proportions = SliderSize.Sheet,
                    face = Zuhause.colours.surfaceElevated,
                    isEnabled = !state.isDisabled,
                    isActive = isOn,
                )
            }
        } else {
            null
        },
    )
    // A light that is off has no colour, so its colour temperature and moods unfold once it is on, never with a made-up
    // value.
    AnimatedVisibility(
        visible = isOn,
        enter = expandVertically(Motion.fold) + fadeIn(Motion.fade()),
        exit = shrinkVertically(Motion.fold) + fadeOut(Motion.fade()),
    ) {
        LightModes(state, send)
    }
    if (state.included.isNotEmpty()) IncludedLights(state.included, send)
}

// The colour temperature and the light moods, as two tabs where the lamp takes both, the moods first while the lamp
// shows a colour.
@Composable
private fun LightModes(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val capabilities = card.capabilities
    val hasKelvin =
        capabilities.canSetColourTemperature && (capabilities.maxColourTemperature ?: 0) > (capabilities.minColourTemperature ?: 0)
    val hasColour = capabilities.canSetColour
    if (!hasKelvin && !hasColour) return
    val light = card.state as? ControlState.Light
    val showsColour = light?.colour != null && light.colourTemperature == null
    var mode by rememberSaveable(card.key) { mutableIntStateOf(if (showsColour && hasColour) MOODS else KELVIN) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        if (hasKelvin && hasColour) {
            Tabs(
                options = listOf(stringResource(R.string.sheet_colour_temperature), stringResource(R.string.sheet_light_mood)),
                selected = mode,
                onSelect = { mode = it },
            )
        }
        if (hasKelvin && (mode == KELVIN || !hasColour)) ColourTemperature(state, send) else Colours(card, send)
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
    val shown = kelvinAt(chosen.value)
    // A lamp showing a colour has no temperature: the label then names the control, not a tone it is not in.
    val isKnown = kelvin != null || chosen.isHeld
    LabelledSlider(
        label = stringResource(if (isKnown) toneOf(shown) else R.string.sheet_colour_temperature),
        valueText = if (isKnown) stringResource(R.string.sheet_kelvin, shown) else Formats.UNKNOWN_NUMBER,
        value = chosen.value,
        onValueChange = chosen::change,
        onValueChangeFinished = chosen::finish,
        track = SliderTrack.Kelvin,
        isEnabled = !state.isDisabled,
        startLabel = stringResource(R.string.sheet_kelvin_candle, stringResource(R.string.sheet_kelvin, min)),
        endLabel = stringResource(R.string.sheet_kelvin_north, stringResource(R.string.sheet_kelvin, max)),
    )
}

// The word for a colour temperature: warm below 3000 K, daylight from 4500 K, neutral between.
private fun toneOf(kelvin: Int): Int =
    when {
        kelvin < WARM_BELOW -> R.string.sheet_kelvin_warm
        kelvin < DAYLIGHT_FROM -> R.string.sheet_kelvin_neutral
        else -> R.string.sheet_kelvin_cool
    }

private const val WARM_BELOW = 3000
private const val DAYLIGHT_FROM = 4500

// The six light moods; the one nearest the lamp's colour is chosen while it is in colour mode.
@Composable
private fun Colours(card: CardUiState, send: (Command, Boolean) -> Unit) {
    val light = card.state as? ControlState.Light
    val colour = light?.colour?.takeIf { light.colourTemperature == null }
    Column {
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
    val haptics = rememberHaptics()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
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
