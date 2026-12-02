package io.github.hazymorning.zuhause.card

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.control.rememberHaptics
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
import io.github.hazymorning.zuhause.media.playPause
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * A card of Home's favourites, a room, Lights or Favourites, every type through the one device card: a tap opens its
 * sheet, the round button runs its main action and its control, such as a light's brightness bar, sets it. [onSend]
 * takes a command and whether it is a use of its own; what a brightness drag shows on the light meanwhile is none,
 * and its end is one. The face follows the home's state, which already holds the expectation of a tap, so it turns at
 * once. A speaker or TV across the row ([isWide]) is the player card, with its volume unless not [hasVolume], else a
 * device card with play and pause. In edit mode ([isEditing]) the grip stands for the card's action, and a [note]
 * such as "Hidden" takes the status line.
 */
@Composable
fun Card(
    card: CardUiState,
    onSend: (Command, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    isWide: Boolean = card.type == CardType.Media,
    hasVolume: Boolean = true,
    isEditing: Boolean = false,
    note: String? = null,
) {
    val sheets = LocalSheets.current
    if (card.type == CardType.Media && isWide) {
        PlayerCard(
            player = card.player(),
            onSend = { command, _, isUse -> onSend(command, isUse) },
            onOpen = { sheets.open(SheetKey.Player(card.main)) },
            modifier = modifier,
            hasVolume = hasVolume,
            isEditing = isEditing,
        )
        return
    }
    if (card.type == CardType.Camera) {
        CameraCard(
            card = card,
            modifier = modifier,
            isWide = isWide,
            isCompact = isCompact,
            isEditing = isEditing,
            note = note,
        )
        return
    }
    val sheet = if (card.type == CardType.Media) SheetKey.Player(card.main) else SheetKey.Details(card.key)
    val open = { sheets.open(sheet) }
    val controlled = rememberControl(card, onSend)
    DeviceCard(
        glyph = cardGlyph(card),
        name = card.name,
        status = note ?: status(controlled.shown),
        look = look(card),
        action = action(card, onSend, onHold = open),
        onTap = open,
        modifier = modifier.testTag(TestTags.card(card.main.value)),
        isPending = card.isPending,
        error = card.error?.let { errorText(it) },
        control = controlled.control,
        isCompact = isCompact,
        isEditing = isEditing,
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

// The round button's action; it clicks as a toggle, or confirms that a scene or script started.
@Composable
private fun action(card: CardUiState, onSend: (Command, Boolean) -> Unit, onHold: () -> Unit): CardAction {
    val state = card.state
    val isOn = (state as? ControlState.Light)?.isOn ?: (state as? ControlState.Switch)?.isOn
    val haptics = rememberHaptics()
    return when {
        card.type == CardType.Scene -> {
            CardAction.Tap(Glyph.Play, stringResource(R.string.card_start, card.name)) {
                haptics.confirm()
                onSend(Command.Run(card.controls), true)
            }
        }

        card.type == CardType.Media -> {
            mediaAction(card, onSend)
        }

        isOn != null -> {
            CardAction.Tap(
                glyph = Glyph.Power,
                description = stringResource(if (isOn) R.string.card_turn_off else R.string.card_turn_on, card.name),
            ) {
                haptics.toggle(!isOn)
                onSend(if (isOn) Command.TurnOff(card.controls) else Command.TurnOn(card.controls), true)
            }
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

// A speaker or TV that is not across the row plays and pauses from its round button, as the player card does.
@Composable
private fun mediaAction(card: CardUiState, onSend: (Command, Boolean) -> Unit): CardAction {
    val player = card.player()
    val haptics = rememberHaptics()
    return CardAction.Tap(
        glyph = if (player.isPlaying) Glyph.Pause else Glyph.Play,
        description = stringResource(if (player.isPlaying) R.string.card_pause else R.string.card_play, card.name),
    ) {
        haptics.toggle(!player.isPlaying)
        onSend(playPause(player), true)
    }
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
