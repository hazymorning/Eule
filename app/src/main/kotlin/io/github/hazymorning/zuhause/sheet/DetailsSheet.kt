package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.ClimateSteps
import io.github.hazymorning.zuhause.card.controlStatus
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.sheet.MainKeys
import io.github.hazymorning.zuhause.design.sheet.SheetMessage
import io.github.hazymorning.zuhause.design.state.StatusNote
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * A device's keys and controls on its sheet, by its type, or why it cannot be reached, in the order every sheet keeps
 * ([io.github.hazymorning.zuhause.design.sheet.SheetFrame]): first what the sheet is for, across it ([mainKeys]), a
 * lock's code just before the hold that sends it; then a slider, then what to choose. What it reads and its history
 * lie folded under the sheet's Details ([deviceDetails]), but a sensor's history, which is what its sheet is for. Its
 * state stands in the sheet's head, not here, and a control tells its own value, so that nothing is said twice. A
 * thermostat shows the target its keys [steps]; a lock takes its [code] here. Every control sends through [send] with
 * whether the command is a use of its own; [still] fetches a camera's still. A command that failed says why at the
 * top. Each part is a block of the sheet, a group's gap from the next.
 */
@Composable
internal fun DetailsSheet(
    state: DetailsSheetUiState,
    send: (Command, Boolean) -> Unit,
    still: suspend (ControlId) -> ByteArray?,
    steps: ClimateSteps,
    code: TextFieldState,
) {
    val card = state.card
    val keys = mainKeys(state = state, send = send, code = code)
    val main = @Composable { if (keys.isNotEmpty()) MainKeys(keys) }
    card.error?.let { StatusNote(text = errorText(it), glyph = Glyph.Warning) }
    when {
        card.state == ControlState.Unavailable -> {
            SheetMessage(stringResource(R.string.sheet_offline_message, card.name))
        }
        card.type == CardType.Light -> LightDetails(state, send)
        card.type == CardType.Climate -> ClimateDetails(state, send, steps)
        card.type == CardType.Cover -> {
            main()
            CoverDetails(state, send)
        }
        card.type == CardType.Lock -> {
            LockCode(state, code)
            main()
        }
        card.type == CardType.Camera -> CameraDetails(card, still)
        // A switch is all in its head, its switch at the head's end.
        card.type == CardType.Switch -> Unit
        else -> {
            main()
            SensorHistory(card)
        }
    }
}

/**
 * What a device's sheet holds further, folded under its Details until it is wanted, where it holds anything: a light
 * group's lights, a thermostat's day, a robot vacuum's suction and battery, and the rows of what any other device
 * reads beside its main control. Null where there is nothing more, so that the sheet has no Details at all.
 */
internal fun deviceDetails(
    state: DetailsSheetUiState,
    send: (Command, Boolean) -> Unit,
): (@Composable ColumnScope.() -> Unit)? {
    val card = state.card
    if (card.state == ControlState.Unavailable) return null
    val readings = state.deviceControls.filter { it.id !in card.controls }
    val hasDetails =
        when (card.type) {
            CardType.Light -> state.included.isNotEmpty()
            CardType.Climate -> (card.state as? ControlState.Climate)?.temperature != null
            CardType.Vacuum -> {
                card.capabilities.fanSpeeds.isNotEmpty() ||
                    state.deviceControls.any { listed ->
                        if (listed.control.isBattery) {
                            (listed.state as? ControlState.Value)?.number != null
                        } else {
                            listed.id !in card.controls && !listed.control.isAuxiliary
                        }
                    }
            }
            CardType.Camera, CardType.Scene, CardType.Lock, CardType.Cover -> false
            else -> readings.isNotEmpty()
        }
    if (!hasDetails) return null
    return {
        when (card.type) {
            CardType.Light -> IncludedLights(state.included, send)
            CardType.Climate -> ClimateHistory(card)
            CardType.Vacuum -> VacuumDetails(state, send)
            else -> ReadingRows(readings)
        }
    }
}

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
