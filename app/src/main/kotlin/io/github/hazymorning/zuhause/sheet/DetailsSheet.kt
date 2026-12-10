package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import io.github.hazymorning.zuhause.design.sheet.ControlGap
import io.github.hazymorning.zuhause.design.sheet.SheetMessage
import io.github.hazymorning.zuhause.design.state.StatusNote
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * A device's controls on its sheet, by its type, or why it cannot be reached, in the order every sheet keeps
 * ([io.github.hazymorning.zuhause.design.sheet.SheetFrame]): first the control the sheet is for, across it, such as a
 * lamp's brightness, a blind's position over its Open, Stop and Shut ([CoverKeys]) or a thermostat's target; then what
 * sets it finer; then what to choose, such as a robot vacuum's suction. What the sheet is there to do, such as a
 * scene's Activate or a lock's hold, stands at its foot ([deviceFoot]), a lock's code right over it. What it reads and
 * its history lie folded under the sheet's Details ([deviceDetails]), but a sensor's history, which is what its sheet
 * is for. Its state stands in the sheet's head, not here, and a control tells its own value, so that nothing is said
 * twice. A thermostat shows the target its keys [steps]; a lock takes its [code] here. Every control sends through
 * [send] with whether the command is a use of its own; [still] fetches a camera's still. A command that failed says why
 * at the top, the sheet's gap over the device's controls, which stand a control's gap apart, as one group.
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
    card.error?.let { StatusNote(text = errorText(it), glyph = Glyph.Warning) }
    when {
        card.state == ControlState.Unavailable -> {
            SheetMessage(stringResource(R.string.sheet_offline_message, card.name))
        }
        onlySwitches(card) -> Unit
        card.type == CardType.Light -> LightDetails(state, send)
        card.type == CardType.Climate -> ClimateDetails(state, send, steps)
        card.type == CardType.Cover -> {
            Column(verticalArrangement = Arrangement.spacedBy(ControlGap)) {
                CoverDetails(state, send)
                CoverKeys(state, send)
            }
        }
        card.type == CardType.Lock -> LockCode(state, code)
        card.type == CardType.Camera -> CameraDetails(card, still)
        card.type == CardType.Vacuum -> Suction(state, send)
        else -> SensorHistory(card)
    }
}

/**
 * What a device's sheet holds further, folded under its Details until it is wanted, where it holds anything: a light
 * group's lights, a thermostat's day, a robot vacuum's battery and readings, and the rows of what any other device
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
            CardType.Vacuum -> VacuumDetails(state)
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
