package io.github.hazymorning.zuhause.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.coverAt
import io.github.hazymorning.zuhause.card.status
import io.github.hazymorning.zuhause.design.card.fractionOf
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.CoverOpening
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.design.sheet.SheetMessage
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase

/**
 * A blind's or a garage door's controls under its sheet's head, which tells how far it is open: the window shows it
 * and, where the cover takes a position, a drag across it sets one, which the head tells while the finger moves
 * ([held]) and which is sent once when the finger lifts. Open, Stop and Shut stand at the sheet's foot; a garage
 * door's one action there runs only after a hold, which a line here says.
 */
@Composable
internal fun CoverDetails(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit, held: HeldStatus) {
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
    held.Tell(if (opening.isHeld) status(card.copy(state = coverAt(percentOf(opening.value)))) else null)
    CoverOpening(
        label = stringResource(R.string.sheet_opening),
        fraction = opening.value,
        onChange = { fraction: Float -> opening.change(fraction) }.takeIf { canSet },
        onChangeFinished = opening::finish,
    )
    if (card.kind == ControlKind.GarageDoor) {
        SheetMessage(stringResource(if (isClosed) R.string.sheet_hold_open else R.string.sheet_hold_close))
    }
}
