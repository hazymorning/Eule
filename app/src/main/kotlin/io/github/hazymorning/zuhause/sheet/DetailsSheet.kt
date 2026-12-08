package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * A device's keys and controls on its sheet, by its type, or why it cannot be reached, in the order every sheet keeps
 * ([io.github.hazymorning.zuhause.design.sheet.SheetFrame]): first what the sheet is for, across it ([mainKeys]), a
 * lock's code just before the hold that sends it; then a slider, then what to choose, then the rows of what it reads.
 * Its state stands in the sheet's head, not here; a control that a finger holds tells the head its value through
 * [held]. A thermostat shows the target its keys [steps]; a lock takes its [code] here. Every control sends through
 * [send] with whether the command is a use of its own; [still] fetches a camera's still. A command that failed says
 * why at the top.
 */
@Composable
internal fun DetailsSheet(
    state: DetailsSheetUiState,
    send: (Command, Boolean) -> Unit,
    still: suspend (ControlId) -> ByteArray?,
    held: HeldStatus,
    steps: ClimateSteps,
    code: TextFieldState,
) {
    val card = state.card
    val keys = mainKeys(state = state, send = send, code = code)
    val main = @Composable { if (keys.isNotEmpty()) MainKeys(keys) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
        card.error?.let { StatusNote(text = errorText(it), glyph = Glyph.Warning) }
        when {
            card.state == ControlState.Unavailable -> {
                SheetMessage(stringResource(R.string.sheet_offline_message, card.name))
            }

            card.type == CardType.Light -> {
                main()
                LightDetails(state, send, held)
            }

            card.type == CardType.Climate -> {
                ClimateDetails(state, send, steps)
                ClimateHistory(card)
            }

            card.type == CardType.Cover -> {
                main()
                CoverDetails(state, send, held)
            }

            card.type == CardType.Lock -> {
                LockCode(state, code)
                main()
            }

            card.type == CardType.Camera -> {
                CameraDetails(card, still)
            }

            card.type == CardType.Vacuum -> {
                main()
                VacuumDetails(state, send)
            }

            card.type == CardType.Switch -> {
                main()
                Readings(state, isMainShown = false)
            }

            // A scene is all in its head, and its Activate under it.
            card.type == CardType.Scene -> main()

            else -> {
                main()
                SensorHistory(card)
                // What only switches has its switch and its state in the head; a reading is named by its row.
                Readings(state, isMainShown = card.state !is ControlState.Switch)
            }
        }
    }
}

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
