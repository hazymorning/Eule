package io.github.hazymorning.zuhause.card

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.CardControl
import io.github.hazymorning.zuhause.design.card.CardForm
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.stepActions
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.haclient.LockPhase
import io.github.hazymorning.zuhause.haclient.MediaPhase
import io.github.hazymorning.zuhause.haclient.VacuumAction
import io.github.hazymorning.zuhause.haclient.VacuumPhase
import io.github.hazymorning.zuhause.media.LocalPlayerOpener
import io.github.hazymorning.zuhause.media.PlayerCard
import io.github.hazymorning.zuhause.media.nextOf
import io.github.hazymorning.zuhause.media.playPause
import io.github.hazymorning.zuhause.media.previousOf
import io.github.hazymorning.zuhause.media.rememberCover
import io.github.hazymorning.zuhause.media.rememberVolume
import io.github.hazymorning.zuhause.media.stepsOf
import io.github.hazymorning.zuhause.media.titleOf
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * A card of Home's favourites, a room or Lights, every type through the one device card: its front tells the state, a
 * tap turns it over, and its back holds what sets it, such as a light's switch and brightness, and the button that
 * opens its sheet. [onSend] takes a command and whether it is a use of its own; what a brightness drag shows on the
 * light meanwhile is none, and its end is one. The card follows the home's state, which already holds the expectation
 * of a tap, so it turns at once. A card lies across the row on one line ([isWide]), or in half of one where it is
 * [isCompact], as among the favourites, as tall as its icon with the inset around it and its name on one line; else
 * it is a tile. A scene is a card like any device's, with a start button on
 * its back; where the cards of a grid are not all one size ([isWholeTile]), as in a room, it lies on one line. A
 * speaker or TV across the row is the player card, with its volume unless not [hasVolume]; in a grid it is a tile with
 * play and pause between the steps back and on on its back and its volume. The button on the back of either opens a
 * speaker in Music, with its group in front, and a TV in its sheet. In edit mode ([isEditing]) the card shows its
 * front, with the grip where its chevron stands.
 */
@Composable
fun Card(
    card: CardUiState,
    onSend: (Command, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isWide: Boolean = card.type == CardType.Media,
    hasVolume: Boolean = true,
    isEditing: Boolean = false,
    isWholeTile: Boolean = false,
    isCompact: Boolean = false,
) {
    val opener = LocalPlayerOpener.current
    val form =
        when {
            isCompact -> CardForm.Compact
            isWide -> CardForm.Line
            else -> CardForm.Tile
        }
    when {
        card.type == CardType.Media && isWide -> {
            PlayerCard(
                player = card.player(),
                onSend = { command, _, isUse -> onSend(command, isUse) },
                onOpen = { opener.open(card.main) },
                modifier = modifier.testTag(TestTags.card(card.main.value)),
                hasVolume = hasVolume,
                isEditing = isEditing,
            )
        }

        card.type == CardType.Camera -> {
            CameraCard(card = card, modifier = modifier, isEditing = isEditing, form = form)
        }

        card.type == CardType.Scene -> {
            val shape = if (isWholeTile) form else CardForm.Line
            Scene(card = card, onSend = onSend, modifier = modifier, isEditing = isEditing, form = shape)
        }

        card.type == CardType.Media -> {
            MediaTile(card = card, onSend = onSend, modifier = modifier, isEditing = isEditing, form = form)
        }

        else -> {
            Device(
                card = card,
                onSend = onSend,
                modifier = modifier,
                isEditing = isEditing,
                form = form,
                isWhole = isWide && !isCompact,
            )
        }
    }
}

// A device of any other type; across the whole row ([isWhole]) its status also tells since when a lasting state holds.
@Composable
private fun Device(
    card: CardUiState,
    onSend: (Command, Boolean) -> Unit,
    modifier: Modifier,
    isEditing: Boolean,
    form: CardForm,
    isWhole: Boolean,
) {
    val sheets = LocalSheets.current
    val open = { sheets.open(SheetKey.Details(card.key)) }
    val controlled = rememberControl(card, onSend)
    DeviceCard(
        glyph = cardGlyph(card),
        name = card.name,
        status = controlled.status ?: if (isWhole) wideStatus(controlled.shown) else status(controlled.shown),
        look = look(card),
        action = action(card, onSend, onHold = open),
        onOpen = open,
        modifier = modifier.testTag(TestTags.card(card.main.value)),
        isPending = card.isPending,
        error = card.error?.let { errorText(it) },
        control = controlled.control,
        isEditing = isEditing,
        form = form,
    )
}

// A scene or script, which its back's start button runs, with a confirming tick; the ring of a start the home has not
// confirmed yet turns around the button.
@Composable
private fun Scene(
    card: CardUiState,
    onSend: (Command, Boolean) -> Unit,
    modifier: Modifier,
    isEditing: Boolean,
    form: CardForm,
) {
    val haptics = rememberHaptics()
    val sheets = LocalSheets.current
    val run = {
        haptics.confirm()
        onSend(Command.Run(card.controls), true)
    }
    DeviceCard(
        glyph = cardGlyph(card),
        name = card.name,
        status = status(card),
        look = look(card),
        action =
        CardAction.Tap(glyph = Glyph.Play, description = stringResource(R.string.card_start, card.name), onTap = run),
        onOpen = { sheets.open(SheetKey.Details(card.key)) },
        modifier = modifier.testTag(TestTags.card(card.main.value)),
        isPending = card.isPending,
        error = card.error?.let { errorText(it) },
        isEditing = isEditing,
        form = form,
    )
}

// A speaker or TV in a grid: its cover, or its glyph in the accent while it plays, what it plays, and on its back play
// and pause between the steps back and on, a TV's arrows, and its volume. While it plays, what plays leads in bold, its
// name thin under it; while it is idle, its name leads and its state follows thin.
@Composable
private fun MediaTile(
    card: CardUiState,
    onSend: (Command, Boolean) -> Unit,
    modifier: Modifier,
    isEditing: Boolean,
    form: CardForm,
) {
    val opener = LocalPlayerOpener.current
    val player = card.player()
    val canSetVolume = player.capabilities.canSetVolume && player.media?.volume != null
    val send: SendCommand = { command, _, isUse -> onSend(command, isUse) }
    val volume = rememberVolume(player, send)
    val (previous, next) =
        stepActions(steps = stepsOf(player), onPrevious = previousOf(player, send), onNext = nextOf(player, send))
    DeviceCard(
        glyph = cardGlyph(card),
        name = card.name,
        status = titleOf(player),
        look = look(card),
        action = mediaAction(card, onSend),
        onOpen = { opener.open(card.main) },
        modifier = modifier.testTag(TestTags.card(card.main.value)),
        isPending = card.isPending,
        error = card.error?.let { errorText(it) },
        control = CardControl.Volume(volume, isShown = player.isPlaying).takeIf { canSetVolume },
        cover = rememberCover(player.media?.picture),
        leadsWithStatus = player.isPlaying,
        previous = previous,
        next = next,
        isEditing = isEditing,
        form = form,
    )
}

private fun look(card: CardUiState): CardLook =
    when (val state = card.state) {
        ControlState.Unavailable -> CardLook.Offline
        is ControlState.Light -> onLook(state.isOn)
        is ControlState.Switch -> onLook(state.isOn)
        is ControlState.Climate -> onLook(state.isOn)
        is ControlState.Cover -> coverLook(state.phase)
        is ControlState.Media -> onLook(state.phase == MediaPhase.Playing)
        is ControlState.Lock -> CardLook.Inactive
        is ControlState.Detector -> detectorLook(card.kind, state.isDetected)
        is ControlState.Vacuum -> vacuumLook(state.phase)
        ControlState.Unknown, is ControlState.Calendar, is ControlState.Value -> CardLook.Inactive
    }

private fun onLook(isOn: Boolean): CardLook = if (isOn) CardLook.Active else CardLook.Inactive

// An open blind or garage door is a state, not a problem: red marks real problems only.
private fun coverLook(phase: CoverPhase): CardLook =
    if (phase == CoverPhase.Closed) CardLook.Inactive else CardLook.Active

// What a detector finds is a problem where it is a hazard, such as smoke or water; someone there or a door that is open
// is a state.
private fun detectorLook(kind: ControlKind?, isDetected: Boolean): CardLook =
    when {
        !isDetected -> CardLook.Inactive
        kind in hazardKinds -> CardLook.Warning
        else -> CardLook.Active
    }

private val hazardKinds =
    setOf(ControlKind.Moisture, ControlKind.Smoke, ControlKind.Gas, ControlKind.CarbonMonoxide, ControlKind.Safety)

// A robot vacuum out on the floor is active; one that is stuck wants attention.
private fun vacuumLook(phase: VacuumPhase): CardLook =
    when (phase) {
        VacuumPhase.Cleaning, VacuumPhase.Returning -> CardLook.Active
        VacuumPhase.Error -> CardLook.Warning
        VacuumPhase.Docked, VacuumPhase.Idle, VacuumPhase.Paused -> CardLook.Inactive
    }

// The round button's action; it clicks as a toggle, or confirms that a scene or script started.
@Composable
private fun action(card: CardUiState, onSend: (Command, Boolean) -> Unit, onHold: () -> Unit): CardAction {
    val state = card.state
    val isOn = (state as? ControlState.Light)?.isOn ?: (state as? ControlState.Switch)?.isOn
    val haptics = rememberHaptics()
    return when {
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

        state is ControlState.Vacuum -> {
            vacuumAction(card, state.phase, onSend)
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

// A robot vacuum starts and pauses from its round button; on its way home or stuck, a tap on it opens its sheet.
@Composable
private fun vacuumAction(card: CardUiState, phase: VacuumPhase, onSend: (Command, Boolean) -> Unit): CardAction {
    val haptics = rememberHaptics()
    val action = vacuumTap(phase, card.capabilities.vacuumActions) ?: return CardAction.Details
    return CardAction.Tap(glyph = vacuumGlyph(action), description = stringResource(tapText(action), card.name)) {
        haptics.toggle(action == VacuumAction.Start)
        onSend(Command.Vacuum(card.controls, action), true)
    }
}

private fun tapText(action: VacuumAction): Int =
    when (action) {
        VacuumAction.Pause -> R.string.card_pause
        VacuumAction.Stop -> R.string.card_stop
        VacuumAction.ReturnHome -> R.string.card_dock
        VacuumAction.Start, VacuumAction.Locate, VacuumAction.CleanSpot -> R.string.card_start
    }

// A speaker or TV in a grid plays and pauses from its round button, as the player card does.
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
