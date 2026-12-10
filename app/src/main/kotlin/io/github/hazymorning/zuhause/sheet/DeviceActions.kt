package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.vacuumKeyWorks
import io.github.hazymorning.zuhause.card.vacuumKeys
import io.github.hazymorning.zuhause.card.vacuumMain
import io.github.hazymorning.zuhause.design.R as DesignR
import io.github.hazymorning.zuhause.design.control.Haptics
import io.github.hazymorning.zuhause.design.control.PowerBar
import io.github.hazymorning.zuhause.design.control.Toggle
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.sheet.KeysAlike
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.design.sheet.SheetFoot
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.haclient.LockPhase
import io.github.hazymorning.zuhause.haclient.VacuumAction
import io.github.hazymorning.zuhause.haclient.VacuumPhase

/**
 * What a device's sheet does at its foot ([SheetFoot.Actions]), where it is there for an action: across it in the
 * accent, a scene's Activate, a robot vacuum's run, and the hold of a lock, with the [code] typed over it where it asks
 * for one, and of a garage door; over a robot vacuum's run its Dock and Locate, always both where it has them, so that
 * neither moves as it goes about, the one that does nothing now faded. Nothing for any other device, whose sheet is
 * there for its controls, or for one out of reach. Every action sends through [send] as a use of its own.
 */
@Composable
internal fun deviceFoot(
    state: DetailsSheetUiState,
    send: (Command, Boolean) -> Unit,
    code: TextFieldState,
): SheetFoot? {
    val card = state.card
    if (card.state == ControlState.Unavailable) return null
    val haptics = rememberHaptics()
    val run = { command: Command -> send(command, true) }
    return when (card.type) {
        CardType.Scene -> SheetFoot.Actions(main = sceneKey(state, haptics, run))
        CardType.Lock -> SheetFoot.Actions(main = lockKey(state, code, run))
        CardType.Cover -> garageKey(state, run)?.let { SheetFoot.Actions(main = it) }
        CardType.Vacuum -> vacuumFoot(state, haptics, run)
        else -> null
    }
}

/**
 * Whether all [card] does is switch, so that its sheet is there for its switch: what reports a switch's state, such as
 * a socket or a fan, or a lamp that neither dims nor changes its colour. Its sheet shows the switch as its control
 * ([PowerSwitch]), not at its head's end.
 */
internal fun onlySwitches(card: CardUiState): Boolean =
    when (card.state) {
        is ControlState.Switch -> true
        is ControlState.Light -> {
            val can = card.capabilities
            !can.canSetBrightness && !can.canSetColourTemperature && !can.canSetColour
        }

        else -> false
    }

/**
 * The switch at the end of a light's sheet's head ([Toggle]), where the light has more to set, such as its brightness:
 * in the accent while it is on, a ring around it while the home has not confirmed. None for what only switches, whose
 * switch is its sheet's control ([PowerSwitch]), for any other device, or for one that cannot be reached.
 */
internal fun powerSwitch(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit): (@Composable () -> Unit)? {
    val card = state.card
    val isOn = (card.state as? ControlState.Light)?.isOn ?: return null
    if (onlySwitches(card)) return null
    return {
        Toggle(
            isOn = isOn,
            onToggle = { send(if (isOn) Command.TurnOff(card.controls) else Command.TurnOn(card.controls), true) },
            description = card.name,
            isPending = card.isPending,
            isEnabled = !state.isDisabled,
        )
    }
}

/**
 * The switch of what only switches ([onlySwitches]) as its sheet's control, across it ([PowerBar]): the word of its
 * state, filled while it is on, a ring at its end while the home has not confirmed. A tap switches it as a use of its
 * own, through [send].
 */
@Composable
internal fun PowerSwitch(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    val isOn =
        when (val now = card.state) {
            is ControlState.Light -> now.isOn
            is ControlState.Switch -> now.isOn
            else -> return
        }
    PowerBar(
        isOn = isOn,
        onToggle = { send(if (isOn) Command.TurnOff(card.controls) else Command.TurnOn(card.controls), true) },
        text = stringResource(if (isOn) R.string.card_on else R.string.card_off),
        description = card.name,
        isPending = card.isPending,
        isEnabled = !state.isDisabled,
    )
}

/**
 * A blind's Open, Stop and Shut, under how far it is open where it takes a position ([CoverDetails]): keys alike, each
 * with its sign, as Home Assistant shows them, not a choice between them; their words name them for TalkBack. None for
 * a garage door, which moves after a hold at its sheet's foot ([deviceFoot]), or a blind out of reach.
 */
@Composable
internal fun CoverKeys(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit) {
    val card = state.card
    if (card.kind == ControlKind.GarageDoor || card.state == ControlState.Unavailable) return
    val haptics = rememberHaptics()
    val controls = card.controls
    val keys =
        listOf(
            Triple(Glyph.ArrowUp, stringResource(R.string.sheet_cover_open), Command.Open(controls)),
            Triple(Glyph.Stop, stringResource(DesignR.string.control_stop), Command.Stop(controls)),
            Triple(Glyph.ArrowDown, stringResource(R.string.sheet_cover_shut), Command.Close(controls)),
        )
    KeysAlike(
        keys.map { (glyph, text, command) ->
            SheetAction(
                text = text,
                glyph = glyph,
                onTap = {
                    haptics.tick()
                    send(command, true)
                },
                isEnabled = !state.isDisabled,
            )
        },
    )
}

// A scene's Activate, which confirms: the one action its sheet is there for.
@Composable
private fun sceneKey(state: DetailsSheetUiState, haptics: Haptics, run: (Command) -> Unit): SheetAction {
    val card = state.card
    return SheetAction(
        text = stringResource(R.string.sheet_activate),
        onTap = {
            haptics.confirm()
            run(Command.Run(card.controls))
        },
        isPending = card.isPending,
        isEnabled = !state.isDisabled,
    )
}

// A garage door moves only after a hold, which its words ask for: open while it is shut, else close. None for a blind,
// whose keys move it at once ([CoverKeys]).
@Composable
private fun garageKey(state: DetailsSheetUiState, run: (Command) -> Unit): SheetAction? {
    val card = state.card
    if (card.kind != ControlKind.GarageDoor) return null
    val isClosed = (card.state as? ControlState.Cover)?.phase == CoverPhase.Closed
    return SheetAction(
        text = stringResource(if (isClosed) R.string.sheet_garage_open else R.string.sheet_garage_close),
        onTap = { run(if (isClosed) Command.Open(card.controls) else Command.Close(card.controls)) },
        isEnabled = !state.isDisabled,
        needsHold = true,
    )
}

// A lock locks or unlocks only after a hold, which its words ask for, with the code typed over it where it asks for
// one.
@Composable
private fun lockKey(state: DetailsSheetUiState, code: TextFieldState, run: (Command) -> Unit): SheetAction {
    val card = state.card
    val isLocked = (card.state as? ControlState.Lock)?.phase == LockPhase.Locked
    return SheetAction(
        text = stringResource(if (isLocked) R.string.sheet_unlock else R.string.sheet_lock),
        onTap = {
            val entered = code.text.toString().ifEmpty { null }
            run(if (isLocked) Command.Unlock(card.controls, entered) else Command.Lock(card.controls, entered))
        },
        isEnabled = !state.isDisabled,
        needsHold = true,
    )
}

// A robot vacuum's foot: its run ([vacuumKey]) across it, with its Dock and Locate over it, in their words.
@Composable
private fun vacuumFoot(state: DetailsSheetUiState, haptics: Haptics, run: (Command) -> Unit): SheetFoot? {
    val card = state.card
    val phase = (card.state as? ControlState.Vacuum)?.phase ?: return null
    val others =
        vacuumKeys(card.capabilities.vacuumActions).map { action ->
            SheetAction(
                text = stringResource(vacuumText(action, phase)),
                onTap = {
                    haptics.tick()
                    run(Command.Vacuum(card.controls, action))
                },
                isEnabled = !state.isDisabled && vacuumKeyWorks(action, phase),
            )
        }
    val main = vacuumKey(state, haptics, run)
    return if (main == null && others.isEmpty()) null else SheetFoot.Actions(main = main, others = others)
}

// A robot vacuum's run, what its sheet is there for ([vacuumMain]): Start or Resume, or Pause while it cleans; it
// confirms.
@Composable
private fun vacuumKey(state: DetailsSheetUiState, haptics: Haptics, run: (Command) -> Unit): SheetAction? {
    val card = state.card
    val phase = (card.state as? ControlState.Vacuum)?.phase ?: return null
    val action = vacuumMain(phase, card.capabilities.vacuumActions) ?: return null
    return SheetAction(
        text = stringResource(vacuumText(action, phase)),
        onTap = {
            haptics.confirm()
            run(Command.Vacuum(card.controls, action))
        },
        isPending = card.isPending,
        isEnabled = !state.isDisabled,
    )
}

/** The words of what a robot vacuum does on a tap, in [phase]: Start is Resume while it is paused. */
internal fun vacuumText(action: VacuumAction, phase: VacuumPhase): Int =
    when (action) {
        VacuumAction.Start -> {
            if (phase == VacuumPhase.Paused) R.string.sheet_vacuum_resume else R.string.sheet_vacuum_start
        }

        VacuumAction.Pause -> R.string.sheet_vacuum_pause
        VacuumAction.Stop -> R.string.sheet_vacuum_stop
        VacuumAction.ReturnHome -> R.string.sheet_vacuum_dock
        VacuumAction.Locate -> R.string.sheet_vacuum_locate
        VacuumAction.CleanSpot -> R.string.sheet_vacuum_spot
    }
