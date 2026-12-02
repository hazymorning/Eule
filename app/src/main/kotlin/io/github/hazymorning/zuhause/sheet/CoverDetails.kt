package io.github.hazymorning.zuhause.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.coverAt
import io.github.hazymorning.zuhause.card.status
import io.github.hazymorning.zuhause.design.card.fractionOf
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.ButtonTray
import io.github.hazymorning.zuhause.design.control.CoverOpening
import io.github.hazymorning.zuhause.design.control.HoldButton
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.design.R as DesignR

/**
 * A blind's or a garage door's sheet: the window shows how far it is open and, where the cover takes a position, a
 * drag across it sets one, sent once when the finger lifts. A blind has Open, Stop and Close; a garage door moves only
 * after a hold.
 */
@Composable
internal fun CoverDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val cover = card.state as? ControlState.Cover
    val isClosed = cover?.phase == CoverPhase.Closed
    val position = cover?.position ?: if (isClosed) 0 else percentOf(1f)
    val opening =
        key(card.key) {
            rememberSliderValue(
                reported = fractionOf(position),
                commit = { send(Command.SetPosition(card.controls, percentOf(it)), true) },
            )
        }
    val canSet = card.capabilities.canSetPosition && !state.isDisabled
    CoverOpening(
        label = stringResource(R.string.sheet_opening),
        valueText = status(if (opening.isHeld) card.copy(state = coverAt(percentOf(opening.value))) else card),
        fraction = opening.value,
        onChange = { fraction: Float -> opening.change(fraction) }.takeIf { canSet },
        onChangeFinished = opening::finish,
    )
    if (card.kind == ControlKind.GarageDoor) {
        HoldButton(
            label = stringResource(if (isClosed) R.string.sheet_hold_open else R.string.sheet_hold_close),
            glyph = Glyph.Garage,
            onHeld = { send(if (isClosed) Command.Open(card.controls) else Command.Close(card.controls), true) },
            isWarning = !isClosed,
        )
    } else {
        val commands = listOf(Command::Open, Command::Stop, Command::Close)
        ButtonTray(
            labels =
            listOf(
                stringResource(DesignR.string.control_open),
                stringResource(DesignR.string.control_stop),
                stringResource(DesignR.string.control_close),
            ),
            onTap = { send(commands[it](card.controls), true) },
            isEnabled = !state.isDisabled,
        )
    }
}
