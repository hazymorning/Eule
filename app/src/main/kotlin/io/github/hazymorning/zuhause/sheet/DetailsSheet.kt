package io.github.hazymorning.zuhause.sheet

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.card.cardIcon
import io.github.hazymorning.zuhause.card.climateActivity
import io.github.hazymorning.zuhause.card.rememberClimateSteps
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Steps
import io.github.hazymorning.zuhause.design.component.ClimateSheet
import io.github.hazymorning.zuhause.design.component.CoverSheet
import io.github.hazymorning.zuhause.design.component.DetectorKind
import io.github.hazymorning.zuhause.design.component.DetectorSheet
import io.github.hazymorning.zuhause.design.component.GenericSheet
import io.github.hazymorning.zuhause.design.component.IncludedLight
import io.github.hazymorning.zuhause.design.component.LightSheet
import io.github.hazymorning.zuhause.design.component.MediaSheet
import io.github.hazymorning.zuhause.design.component.Playback
import io.github.hazymorning.zuhause.design.component.SensorSheet
import io.github.hazymorning.zuhause.design.component.detectorText
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Colour
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.MediaPhase

/**
 * The details sheet of [state]'s card by its type (screens 4). Every control sends through [send] with whether the
 * command is a use of its own; [still] fetches a camera's still. Switches, scenes and locks have none.
 */
@Composable
fun DetailsSheet(
    state: DetailsSheetUiState,
    send: (Command, Boolean) -> Unit,
    still: suspend (ControlId) -> ByteArray?,
) {
    val card = state.card
    when (card.type) {
        CardType.Light -> {
            LightDetails(state, send)
        }

        CardType.Climate -> {
            ClimateDetails(state, send)
        }

        CardType.Cover -> {
            CoverDetails(state, send)
        }

        CardType.Media -> {
            MediaDetails(state, send)
        }

        CardType.Camera -> {
            CameraDetails(card, still)
        }

        CardType.Sensor -> {
            SensorSheet(
                name = card.name,
                room = card.roomName,
                icon = cardIcon(card),
                readings = deviceRows(state),
                lastChanged = null,
            )
        }

        CardType.Detector -> {
            DetectorSheet(
                name = card.name,
                room = card.roomName,
                icon = cardIcon(card),
                readings = deviceRows(state),
                lastChanged = null,
            )
        }

        CardType.Generic -> {
            GenericSheet(
                name = card.name,
                room = card.roomName,
                icon = cardIcon(card),
                state = stateText(card.state),
                lastChanged = null,
            )
        }

        CardType.Switch, CardType.Scene, CardType.Lock -> {}
    }
}

@Composable
private fun LightDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val light = card.state as? ControlState.Light
    val capabilities = card.capabilities
    val lights =
        state.included.map { listed ->
            val included = listed.state as? ControlState.Light
            IncludedLight(
                name = listed.name,
                icon = cardIcon(card),
                isOn = included?.isOn,
                brightness = included?.brightness,
                isUnavailable = listed.state == ControlState.Unavailable,
            )
        }
    LightSheet(
        name = card.name,
        room = card.roomName,
        icon = cardIcon(card),
        isOn = light?.isOn,
        brightness = (if (light?.isOn == true) light.brightness ?: 0 else 0).takeIf { capabilities.canSetBrightness },
        onBrightnessChange = { send(Command.SetBrightness(card.controls, it), false) },
        onBrightnessChangeFinished = { send(Command.SetBrightness(card.controls, it), true) },
        colourTemperature = light?.colourTemperature,
        // The client does not report a lamp's kelvin range yet, so every white is offered.
        colourTemperatureRange = (0..Int.MAX_VALUE).takeIf { capabilities.canSetColourTemperature },
        onColourTemperatureChange = { send(Command.SetColourTemperature(card.controls, it), true) },
        hasColour = capabilities.canSetColour,
        hue = light?.colour?.run { hue.toFloat() },
        saturation = light?.colour?.run { saturation.toFloat() },
        onColourChange = { hue, saturation ->
            send(
                Command.SetColour(card.controls, Colour(hue = hue.toDouble(), saturation = saturation.toDouble())),
                true,
            )
        },
        includedLights = lights,
        onToggleIncluded = { shown ->
            val listed = state.included[lights.indexOf(shown)]
            send(toggle(shown.isOn, listOf(listed.id)), true)
        },
        isPending = card.isPending,
        isError = card.isError,
        isUnavailable = card.state == ControlState.Unavailable,
        isDisabled = state.isDisabled,
        onToggle = { send(toggle(light?.isOn, card.controls), true) },
    )
}

private fun toggle(isOn: Boolean?, controls: List<ControlId>): Command =
    if (isOn == true) Command.TurnOff(controls) else Command.TurnOn(controls)

@Composable
private fun ClimateDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val climate = card.state as? ControlState.Climate
    val steps = rememberClimateSteps(climate?.targetTemperature, card.controls, send)
    val target = steps.target
    ClimateSheet(
        name = card.name,
        room = card.roomName,
        icon = cardIcon(card),
        target = target,
        current = climate?.temperature,
        activity = climateActivity(climate),
        modes = emptyList(),
        mode = null,
        warmerTarget = target?.plus(Steps.temperature),
        coolerTarget = target?.minus(Steps.temperature),
        onWarmer = steps.onWarmer,
        onCooler = steps.onCooler,
        onModeChange = {},
        isPending = card.isPending || steps.isStepping,
        isError = card.isError,
        isUnavailable = card.state == ControlState.Unavailable,
        isDisabled = state.isDisabled,
    )
}

@Composable
private fun CoverDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    CoverSheet(
        name = card.name,
        room = card.roomName,
        icon = cardIcon(card),
        position = (card.state as? ControlState.Cover)?.position ?: 0,
        onPositionChange = { send(Command.SetPosition(card.controls, it), true) },
        onOpen = { send(Command.Open(card.controls), true) },
        onStop = { send(Command.Stop(card.controls), true) },
        onClose = { send(Command.Close(card.controls), true) },
        isPending = card.isPending,
        isError = card.isError,
        isUnavailable = card.state == ControlState.Unavailable,
        isDisabled = state.isDisabled,
    )
}

@Composable
private fun MediaDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val media = card.state as? ControlState.Media
    MediaSheet(
        name = card.name,
        room = card.roomName,
        icon = cardIcon(card),
        playback =
        when (media?.phase) {
            MediaPhase.Playing -> Playback.Playing
            MediaPhase.Paused -> Playback.Paused
            MediaPhase.Idle -> Playback.Idle
            MediaPhase.Off, null -> Playback.Off
        },
        title = media?.title,
        artist = null,
        onPlay = { send(Command.Play(card.controls), true) },
        onPause = { send(Command.Pause(card.controls), true) },
        onTurnOff =
        {
            send(
                Command.TurnOff(card.controls),
                true,
            )
        }.takeIf { media != null && media.phase != MediaPhase.Off },
        isError = card.isError,
        isUnavailable = card.state == ControlState.Unavailable,
        isDisabled = state.isDisabled,
    )
}

@Composable
private fun deviceRows(state: DetailsSheetUiState): List<Pair<String, String>> =
    state.deviceControls.map { listed -> listed.name to controlText(listed) }

@Composable
private fun controlText(listed: ListedControl): String {
    val locale = LocalConfiguration.current.locales[0]
    return when (val value = listed.state) {
        is ControlState.Value -> {
            val number = value.number
            if (number == null) {
                value.text
            } else {
                Formats.valueWithUnit(value = number, unit = listed.control.unit, precision = null, locale = locale)
            }
        }

        is ControlState.Detector -> {
            stringResource(detectorText(detectorKind(listed.control.kind), value.isDetected))
        }

        ControlState.Unavailable, ControlState.Unknown, is ControlState.Switch, is ControlState.Light,
        is ControlState.Climate, is ControlState.Cover, is ControlState.Lock, is ControlState.Media,
        is ControlState.Calendar,
        -> {
            stateText(value)
        }
    }
}

@Composable
private fun stateText(state: ControlState): String =
    when (state) {
        is ControlState.Value -> state.text

        is ControlState.Switch -> stringResource(if (state.isOn) R.string.card_on else R.string.card_off)

        is ControlState.Light -> stringResource(if (state.isOn) R.string.card_on else R.string.card_off)

        ControlState.Unavailable -> stringResource(R.string.card_unavailable)

        ControlState.Unknown, is ControlState.Climate, is ControlState.Cover, is ControlState.Lock,
        is ControlState.Media, is ControlState.Detector, is ControlState.Calendar,
        -> stringResource(R.string.card_unknown)
    }

private fun detectorKind(kind: ControlKind?): DetectorKind =
    when (kind) {
        ControlKind.Door, ControlKind.Opening -> DetectorKind.Door
        ControlKind.GarageDoor -> DetectorKind.GarageDoor
        ControlKind.Window -> DetectorKind.Window
        ControlKind.Motion, ControlKind.Occupancy, ControlKind.Presence -> DetectorKind.Motion
        ControlKind.Moisture -> DetectorKind.Moisture
        ControlKind.Smoke -> DetectorKind.Smoke
        ControlKind.Gas -> DetectorKind.Gas
        ControlKind.CarbonMonoxide -> DetectorKind.CarbonMonoxide
        ControlKind.Safety, ControlKind.Temperature, ControlKind.Humidity -> DetectorKind.Other
        ControlKind.CarbonDioxide -> DetectorKind.Other
        ControlKind.Pm25, ControlKind.Illuminance, ControlKind.Enum, ControlKind.Pressure -> DetectorKind.Other
        ControlKind.Outlet, ControlKind.Tv, ControlKind.Speaker, ControlKind.Receiver, null -> DetectorKind.Other
    }
