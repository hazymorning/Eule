package io.github.hazymorning.zuhause.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardControl
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.fractionOf
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase

/**
 * The control a card shows, the card as it shows while the user sets that control, and the state line that says what
 * the control sets where the card's own state does not ([status]), as a thermostat's target.
 */
internal data class CardControlUiState(val control: CardControl?, val shown: CardUiState, val status: String? = null)

/**
 * The control of [card], as Home Assistant's tile card shows its features: a dimmable light's brightness, a
 * thermostat's target between − and +, a blind's position where it takes one, else its Open, Stop and Close. It
 * shows the user's value while they set it and until Home Assistant reports one; [onSend] takes a command and whether
 * it is a use of its own. A garage door has none: it moves only after a hold of its round button.
 */
@Composable
internal fun rememberControl(card: CardUiState, onSend: (Command, Boolean) -> Unit): CardControlUiState =
    key(card.key) {
        when {
            card.type == CardType.Light && card.capabilities.canSetBrightness -> rememberBrightness(card, onSend)
            card.type == CardType.Climate -> rememberTarget(card, onSend)
            card.type == CardType.Cover && card.kind != ControlKind.GarageDoor -> rememberCover(card, onSend)
            else -> CardControlUiState(control = null, shown = card)
        }
    }

// A dimmable light's brightness, shown while the light is on and its brightness known, and while the user sets it.
// The light follows the finger at most every `Timing.followInterval`, and the value where the finger lifts is
// sent once, as the use. It keeps the last brightness while it folds away.
@Composable
private fun rememberBrightness(card: CardUiState, onSend: (Command, Boolean) -> Unit): CardControlUiState {
    val light = card.state as? ControlState.Light
    val send = { fraction: Float, isUse: Boolean ->
        onSend(Command.SetBrightness(card.controls, percentOf(fraction)), isUse)
    }
    val brightness =
        rememberSliderValue(
            reported = fractionOf(light?.brightness ?: 0),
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
        )
    val isReported = light?.isOn == true && light.brightness != null
    val isShown = brightness.isHeld || isReported
    return CardControlUiState(control = CardControl.Brightness(level, isShown = isShown), shown = shown)
}

// A thermostat's − and +, by its own step and debounced as its sheet's, and the state line that says the target they
// set, then what the room measures ("Target 21.5° · 20.6°"); off, it says so.
@Composable
private fun rememberTarget(card: CardUiState, onSend: (Command, Boolean) -> Unit): CardControlUiState {
    val steps = rememberClimateSteps(card, onSend)
    val locale = LocalConfiguration.current.locales[0]
    val climate = card.state as? ControlState.Climate
    val target = steps.target?.let { stringResource(R.string.card_target, Formats.setTemperature(it, locale)) }
    val measured = climate?.temperature?.let { Formats.measuredTemperature(it, locale) }
    val status =
        if (climate?.isOn == false) {
            null
        } else {
            listOfNotNull(target, measured).joinToString(Formats.SEPARATOR).ifEmpty { null }
        }
    val control =
        CardControl.Target(
            onLower = steps.onCooler,
            onRaise = steps.onWarmer,
            canLower = steps.canCool,
            canRaise = steps.canWarm,
        )
    return CardControlUiState(control = control, shown = card, status = status)
}

// A blind that reports a position shows it as a slider that sets it when the finger lifts, as Home Assistant's cover
// position feature does, and says how far open it is in per cent; another one has Open, Stop and Close.
@Composable
private fun rememberCover(card: CardUiState, onSend: (Command, Boolean) -> Unit): CardControlUiState {
    val cover = card.state as? ControlState.Cover
    val position = cover?.position
    if (!card.capabilities.canSetPosition || position == null) {
        val travel =
            CardControl.Travel(
                onOpen = { onSend(Command.Open(card.controls), true) },
                onStop = { onSend(Command.Stop(card.controls), true) },
                onClose = { onSend(Command.Close(card.controls), true) },
                isOpening = cover?.phase == CoverPhase.Opening,
                isClosing = cover?.phase == CoverPhase.Closing,
            )
        return CardControlUiState(control = travel, shown = card)
    }
    val opening =
        rememberSliderValue(
            reported = fractionOf(position),
            commit = { onSend(Command.SetPosition(card.controls, percentOf(it)), true) },
        )
    val shown = if (opening.isHeld) card.copy(state = coverAt(percentOf(opening.value))) else card
    val level =
        CardLevel(
            value = opening.value,
            valueText = Formats.percentage(percentOf(opening.value), LocalConfiguration.current.locales[0]),
            onChange = opening::change,
            onChangeFinished = opening::finish,
        )
    return CardControlUiState(control = CardControl.Position(level), shown = shown)
}
