package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.controlStatus
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.card.status
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.PowerBlock
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.state.StatusNote
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * A device's sheet by its type, or why it cannot be reached. Every control sends through [send] with whether the
 * command is a use of its own; [still] fetches a camera's still. A command that failed says why at the top.
 */
@Composable
fun DetailsSheet(
    state: DetailsSheetUiState,
    send: (Command, Boolean) -> Unit,
    still: suspend (ControlId) -> ByteArray?,
) {
    val card = state.card
    val haptics = rememberHaptics()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        card.error?.let { StatusNote(text = errorText(it), glyph = Glyph.Warning) }
        when {
            card.state == ControlState.Unavailable -> {
                MessageState(
                    glyph = Glyph.Offline,
                    title = stringResource(R.string.connection_unreachable),
                    message = stringResource(R.string.sheet_offline_message, card.name),
                    modifier = Modifier.endingOnWords(),
                )
            }

            card.type == CardType.Light -> {
                LightDetails(state, send)
            }

            card.type == CardType.Climate -> {
                ClimateDetails(state, send)
                ClimateHistory(card)
            }

            card.type == CardType.Cover -> {
                CoverDetails(state, send)
            }

            card.type == CardType.Lock -> {
                LockDetails(state, send)
            }

            card.type == CardType.Camera -> {
                CameraDetails(card, still)
            }

            card.type == CardType.Vacuum -> {
                VacuumDetails(state, send)
            }

            card.type == CardType.Switch -> {
                val isOn = (card.state as? ControlState.Switch)?.isOn == true
                PowerBlock(
                    value = status(card),
                    isOn = isOn,
                    description = card.name,
                    onToggle = { on ->
                        send(if (on) Command.TurnOn(card.controls) else Command.TurnOff(card.controls), true)
                    },
                    isEnabled = !state.isDisabled,
                )
                Readings(state, isMainShown = false)
            }

            card.type == CardType.Scene -> {
                WideButton(
                    text = stringResource(R.string.sheet_start),
                    onTap = {
                        haptics.confirm()
                        send(Command.Run(card.controls), true)
                    },
                    isPending = card.isPending,
                )
            }

            else -> {
                SensorHistory(card)
                Readings(state, isMainShown = true)
            }
        }
    }
}

/**
 * The sheet's line under the name: the room, and the state of a lock or a robot vacuum, which their sheets show no
 * value of their own for: a lock's hold button and a vacuum's keys say what they do, not what is.
 */
@Composable
internal fun subtitle(state: DetailsSheetUiState): String? {
    val card = state.card
    return listOfNotNull(card.roomName, status(card).takeIf { card.type in statedUnderName })
        .joinToString(Formats.SEPARATOR)
        .ifEmpty { null }
}

private val statedUnderName = setOf(CardType.Lock, CardType.Vacuum)

// The device's controls as rows, its main one first unless the sheet shows that above.
@Composable
private fun Readings(state: DetailsSheetUiState, isMainShown: Boolean) {
    ReadingRows(state.deviceControls.filter { isMainShown || it.id !in state.card.controls })
}

/** [rows] of a device's controls, each its name and its state in a few words; nothing where there are none. */
@Composable
internal fun ReadingRows(rows: List<ListedControl>) {
    if (rows.isEmpty()) return
    SettingsGroup(
        rows =
        rows.map { listed ->
            @Composable {
                SettingsRow(
                    label = listed.name,
                    value = controlStatus(listed.state, listed.control.kind, listed.control.unit),
                )
            }
        },
    )
}

// A numeric sensor's last day, in the values its card shows.
@Composable
private fun SensorHistory(card: CardUiState) {
    val locale = LocalConfiguration.current.locales[0]
    if (card.type != CardType.Sensor || (card.state as? ControlState.Value)?.number == null) return
    History(control = card.main, label = stringResource(R.string.sheet_history)) { value ->
        Formats.valueWithUnit(value = value, unit = card.unit, precision = null, locale = locale)
    }
}

// A thermostat's room temperature over the last day.
@Composable
private fun ClimateHistory(card: CardUiState) {
    val locale = LocalConfiguration.current.locales[0]
    if ((card.state as? ControlState.Climate)?.temperature == null) return
    History(control = card.main, label = stringResource(R.string.sheet_history_temperature)) { value ->
        Formats.measuredTemperature(value, locale)
    }
}
