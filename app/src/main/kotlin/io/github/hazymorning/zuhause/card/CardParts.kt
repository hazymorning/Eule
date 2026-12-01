package io.github.hazymorning.zuhause.card

import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/** What every card's composable takes from [card]. */
internal class CardParts(
    val card: CardUiState,
    val isDisabled: Boolean,
    val onSend: (Command, Boolean) -> Unit,
    val modifier: Modifier,
    private val sheets: Sheets,
) {
    val isUnavailable: Boolean get() = card.state == ControlState.Unavailable

    fun send(command: Command) = onSend(command, true)

    fun openDetails() = sheets.open(SheetKey.Details(card.key))

    fun openUnavailable() = sheets.open(SheetKey.Unavailable(card.key))

    fun openHoldConfirm() = sheets.open(SheetKey.HoldConfirm(card.key))

    fun toggle(isOn: Boolean?) =
        send(if (isOn == true) Command.TurnOff(card.controls) else Command.TurnOn(card.controls))
}
