package io.github.hazymorning.zuhause.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.card.fractionOf
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.haclient.LockPhase
import io.github.hazymorning.zuhause.haclient.MediaPhase
import io.github.hazymorning.zuhause.media.PlayerCard
import io.github.hazymorning.zuhause.media.PlayerUiState
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * A card of Home's favourites, a room, Lights or Favourites, every type through the one device card: a tap opens its
 * sheet, the round button runs its main action. [onSend] takes a command and whether it is a use of its own; a
 * brightness drag sends its steps as none and its end as one. The face follows the home's state, which already holds
 * the expectation of a tap, so it turns at once.
 */
@Composable
fun Card(
    card: CardUiState,
    onSend: (Command, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
) {
    val sheets = LocalSheets.current
    if (card.type == CardType.Media) {
        PlayerCard(
            player = card.player(),
            onSend = { command, _, isUse -> onSend(command, isUse) },
            onOpen = { sheets.open(SheetKey.Player(card.main)) },
            modifier = modifier,
        )
        return
    }
    val isUnavailable = card.state == ControlState.Unavailable
    DeviceCard(
        glyph = cardGlyph(card),
        name = card.name,
        status = status(card),
        look = look(card),
        action = action(card, onSend, onHold = { sheets.open(SheetKey.HoldConfirm(card.key)) }),
        onTap = { sheets.open(if (isUnavailable) SheetKey.Unavailable(card.key) else SheetKey.Details(card.key)) },
        modifier = modifier,
        isPending = card.isPending,
        error = card.error?.let { errorText(it) },
        level = brightness(card, onSend),
        isCompact = isCompact,
    )
}

private fun look(card: CardUiState): CardLook =
    when (val state = card.state) {
        ControlState.Unavailable -> CardLook.Offline
        is ControlState.Light -> onLook(state.isOn)
        is ControlState.Switch -> onLook(state.isOn)
        is ControlState.Climate -> onLook(state.isOn)
        is ControlState.Cover -> coverLook(card.kind, state.phase)
        is ControlState.Media -> onLook(state.phase == MediaPhase.Playing)
        is ControlState.Lock -> if (state.phase == LockPhase.Locked) CardLook.Inactive else CardLook.Warning
        is ControlState.Detector -> detectorLook(card.kind, state.isDetected)
        ControlState.Unknown, is ControlState.Calendar, is ControlState.Value -> CardLook.Inactive
    }

private fun onLook(isOn: Boolean): CardLook = if (isOn) CardLook.Active else CardLook.Inactive

// An open blind is a calm state; an open garage door wants attention.
private fun coverLook(kind: ControlKind?, phase: CoverPhase): CardLook =
    when {
        phase == CoverPhase.Closed -> CardLook.Inactive
        kind == ControlKind.GarageDoor -> CardLook.Warning
        else -> CardLook.Active
    }

private fun detectorLook(kind: ControlKind?, isDetected: Boolean): CardLook =
    when {
        !isDetected -> CardLook.Inactive
        kind in presenceKinds -> CardLook.Active
        else -> CardLook.Warning
    }

private val presenceKinds = setOf(ControlKind.Motion, ControlKind.Occupancy, ControlKind.Presence)

@Composable
private fun action(card: CardUiState, onSend: (Command, Boolean) -> Unit, onHold: () -> Unit): CardAction {
    val state = card.state
    val isOn = (state as? ControlState.Light)?.isOn ?: (state as? ControlState.Switch)?.isOn
    return when {
        card.type == CardType.Scene -> {
            CardAction.Tap(Glyph.Play, stringResource(R.string.card_start, card.name)) {
                onSend(Command.Run(card.controls), true)
            }
        }

        isOn != null -> {
            CardAction.Tap(
                glyph = Glyph.Power,
                description = stringResource(if (isOn) R.string.card_turn_off else R.string.card_turn_on, card.name),
            ) { onSend(if (isOn) Command.TurnOff(card.controls) else Command.TurnOn(card.controls), true) }
        }

        state is ControlState.Lock -> {
            lockAction(card = card, phase = state.phase, onSend = onSend, onHold = onHold)
        }

        state is ControlState.Cover && card.kind == ControlKind.GarageDoor -> {
            garageAction(card, state.phase, onSend)
        }

        else -> {
            CardAction.Details
        }
    }
}

@Composable
private fun lockAction(
    card: CardUiState,
    phase: LockPhase,
    onSend: (Command, Boolean) -> Unit,
    onHold: () -> Unit,
): CardAction {
    val isLocked = phase == LockPhase.Locked
    return CardAction.Hold(
        glyph = if (isLocked) Glyph.LockClosed else Glyph.LockOpen,
        description = stringResource(if (isLocked) R.string.card_hold_unlock else R.string.card_hold_lock, card.name),
    ) {
        when {
            card.capabilities.needsCode -> onHold()
            isLocked -> onSend(Command.Unlock(card.controls), true)
            else -> onSend(Command.Lock(card.controls), true)
        }
    }
}

@Composable
private fun garageAction(card: CardUiState, phase: CoverPhase, onSend: (Command, Boolean) -> Unit): CardAction {
    val isClosed = phase == CoverPhase.Closed
    return CardAction.Hold(
        glyph = Glyph.Garage,
        description = stringResource(if (isClosed) R.string.card_hold_open else R.string.card_hold_close, card.name),
    ) { onSend(if (isClosed) Command.Open(card.controls) else Command.Close(card.controls), true) }
}

// The slider of a dimmable light that is on; the last step a drag sent is sent again as the use when it ends.
@Composable
private fun brightness(card: CardUiState, onSend: (Command, Boolean) -> Unit): CardLevel? {
    val light = card.state as? ControlState.Light
    val percent = light?.brightness
    val last = remember(card.key) { mutableIntStateOf(percent ?: 0) }
    if (light?.isOn != true || percent == null || !card.capabilities.canSetBrightness) return null
    return CardLevel(
        value = fractionOf(percent),
        valueText = Formats.percentage(percent, LocalConfiguration.current.locales[0]),
        onChange = { fraction ->
            last.intValue = percentOf(fraction)
            onSend(Command.SetBrightness(card.controls, last.intValue), false)
        },
        onChangeFinished = { onSend(Command.SetBrightness(card.controls, last.intValue), true) },
    )
}

// A speaker or TV is the full-width media card of Music, named and placed as its card is.
private fun CardUiState.player(): PlayerUiState =
    PlayerUiState(
        id = main,
        name = name,
        room = roomName,
        kind = kind,
        media = state as? ControlState.Media,
        capabilities = capabilities,
        remote = null,
        isPending = isPending,
        error = error,
        subjects = subjects,
    )
