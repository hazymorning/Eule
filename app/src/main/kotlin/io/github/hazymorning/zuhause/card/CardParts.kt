package io.github.hazymorning.zuhause.card

import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState

/** What every card's composable takes from [card]. */
internal class CardParts(
    val card: CardUiState,
    val isDisabled: Boolean,
    val onSend: (Command, Boolean) -> Unit,
    val modifier: Modifier,
) {
    val isUnavailable: Boolean get() = card.state == ControlState.Unavailable

    fun send(command: Command) = onSend(command, true)

    fun toggle(isOn: Boolean?) =
        send(if (isOn == true) Command.TurnOff(card.controls) else Command.TurnOn(card.controls))
}
