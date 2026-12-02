package io.github.hazymorning.zuhause.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import io.github.hazymorning.zuhause.design.card.CardControl
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.fractionOf
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState

/** The control a card shows under its name, and the card as it shows while the user sets that control. */
internal data class CardControlUiState(val control: CardControl?, val shown: CardUiState)

/**
 * The control of [card], as Home Assistant's tile card shows its features: a dimmable light's brightness. It shows the
 * user's value while they set it and until Home Assistant reports one; [onSend] takes a command and whether it is a
 * use of its own.
 */
@Composable
internal fun rememberControl(card: CardUiState, onSend: (Command, Boolean) -> Unit): CardControlUiState =
    if (card.type == CardType.Light && card.capabilities.canSetBrightness) {
        key(card.key) { rememberBrightness(card, onSend) }
    } else {
        CardControlUiState(control = null, shown = card)
    }

// A dimmable light's brightness bar, empty while the light is off; a drag or a tap turns the light on at that
// brightness, as Home Assistant's tile card does. The light follows the finger at most every
// `Timing.brightnessInterval`, and the value where the finger lifts is sent once, as the use.
@Composable
private fun rememberBrightness(card: CardUiState, onSend: (Command, Boolean) -> Unit): CardControlUiState {
    val light = card.state as? ControlState.Light
    val isOn = light?.isOn == true
    val send = { fraction: Float, isUse: Boolean ->
        onSend(Command.SetBrightness(card.controls, percentOf(fraction)), isUse)
    }
    val brightness =
        rememberSliderValue(
            reported = if (isOn) fractionOf((light.brightness ?: percentOf(1f)).coerceAtLeast(1)) else 0f,
            commit = { send(it, true) },
            preview = { send(it, false) },
        )
    val shown = if (brightness.isHeld) card.copy(state = lightAt(light, percentOf(brightness.value))) else card
    val level =
        CardLevel(
            value = brightness.value,
            valueText = status(shown),
            onChange = brightness::change,
            onChangeFinished = brightness::finish,
            isEmpty = !isOn && !brightness.isHeld,
        )
    return CardControlUiState(control = CardControl.Brightness(level), shown = shown)
}
