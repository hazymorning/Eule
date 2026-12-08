package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.ClimateSteps
import io.github.hazymorning.zuhause.card.lookOf
import io.github.hazymorning.zuhause.card.vacuumGlyph
import io.github.hazymorning.zuhause.card.vacuumKeyWorks
import io.github.hazymorning.zuhause.card.vacuumKeys
import io.github.hazymorning.zuhause.card.vacuumMain
import io.github.hazymorning.zuhause.design.R as DesignR
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.control.Haptics
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.icon.Glyph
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
 * What a device's sheet is for, its keys right under its head, by the device's type: what switches has its switch, a
 * blind Open, Stop and Shut, a garage door and a lock what a hold does, the lock with the [code] typed above it, a
 * robot vacuum what its run does now, and a scene its Activate; a thermostat's minus and plus stand at the target they
 * step instead ([climateKeys]). A key that switches something wears its state as the device's card does ([lookOf]):
 * Turn off stands in the accent while the lamp is on, Turn on on a control's face while it is off. A device that is out
 * of reach has none. Every action sends through [send] as a use of its own.
 */
@Composable
internal fun mainKeys(
    state: DetailsSheetUiState,
    send: (Command, Boolean) -> Unit,
    code: TextFieldState,
): List<SheetAction> {
    val card = state.card
    if (card.state == ControlState.Unavailable) return emptyList()
    val haptics = rememberHaptics()
    val run = { command: Command -> send(command, true) }
    return when (card.type) {
        CardType.Cover -> {
            if (card.kind == ControlKind.GarageDoor) listOf(garageKey(state, run)) else coverKeys(state, haptics, run)
        }

        CardType.Lock -> listOf(lockKey(state, code, run))
        CardType.Vacuum -> listOfNotNull(vacuumKey(state, haptics, run))
        CardType.Scene -> listOf(sceneKey(state, haptics, run))
        else -> listOfNotNull(powerKey(state, haptics, run))
    }
}

/**
 * What a device's sheet does at its foot, which goes with no one control: a robot vacuum's Dock and Locate, always both
 * where it has them, so that neither moves as it goes about, the one that does nothing now faded; nothing for any other
 * device, or one out of reach.
 */
@Composable
internal fun deviceFoot(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit): SheetFoot? {
    val card = state.card
    val phase = (card.state as? ControlState.Vacuum)?.phase ?: return null
    val haptics = rememberHaptics()
    val keys =
        vacuumKeys(card.capabilities.vacuumActions).map { action ->
            SheetAction(
                text = stringResource(vacuumText(action, phase)),
                glyph = vacuumGlyph(action),
                onTap = {
                    haptics.tick()
                    send(Command.Vacuum(card.controls, action), true)
                },
                isEnabled = !state.isDisabled && vacuumKeyWorks(action, phase),
            )
        }
    return keys.takeIf { it.isNotEmpty() }?.let(SheetFoot::Keys)
}

/**
 * A thermostat's minus and plus, at the target they step ([steps]), each a step as far as the thermostat's range has
 * room; they tick. They only step, so they lie on a control's face whatever the thermostat does.
 */
@Composable
internal fun climateKeys(steps: ClimateSteps, isEnabled: Boolean): List<SheetAction> {
    val haptics = rememberHaptics()
    return listOf(
        SheetAction(
            text = stringResource(DesignR.string.control_decrease),
            glyph = Glyph.Minus,
            onTap = {
                haptics.tick()
                steps.onCooler()
            },
            isEnabled = isEnabled && steps.canCool,
        ),
        SheetAction(
            text = stringResource(DesignR.string.control_increase),
            glyph = Glyph.Plus,
            onTap = {
                haptics.tick()
                steps.onWarmer()
            },
            isEnabled = isEnabled && steps.canWarm,
        ),
    )
}

// The switch of a light, or of what only switches: what a tap does, Turn on or Turn off, in the accent while it is on.
@Composable
private fun powerKey(state: DetailsSheetUiState, haptics: Haptics, run: (Command) -> Unit): SheetAction? {
    val card = state.card
    val isOn =
        when (val now = card.state) {
            is ControlState.Light -> now.isOn
            is ControlState.Switch -> now.isOn
            else -> return null
        }
    return SheetAction(
        text = stringResource(if (isOn) R.string.turn_off else R.string.turn_on),
        onTap = {
            haptics.toggle(!isOn)
            run(if (isOn) Command.TurnOff(card.controls) else Command.TurnOn(card.controls))
        },
        isOn = lookOf(card) == CardLook.Active,
        isPending = card.isPending,
        isEnabled = !state.isDisabled,
    )
}

// A scene's Activate, which confirms; a scene has no state to wear, so it lies on a control's face.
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

// A blind's Open, Stop and Shut: actions alike, each with its sign, as Home Assistant shows them, not a choice between
// them; their words name them for TalkBack.
@Composable
private fun coverKeys(state: DetailsSheetUiState, haptics: Haptics, run: (Command) -> Unit): List<SheetAction> {
    val controls = state.card.controls
    val keys =
        listOf(
            Triple(Glyph.ArrowUp, stringResource(R.string.sheet_cover_open), Command.Open(controls)),
            Triple(Glyph.Stop, stringResource(DesignR.string.control_stop), Command.Stop(controls)),
            Triple(Glyph.ArrowDown, stringResource(R.string.sheet_cover_shut), Command.Close(controls)),
        )
    return keys.map { (glyph, text, command) ->
        SheetAction(
            text = text,
            glyph = glyph,
            onTap = {
                haptics.tick()
                run(command)
            },
            isEnabled = !state.isDisabled,
        )
    }
}

// A garage door moves only after a hold, which its words ask for: open while it is shut, else close; in the accent
// while it stands open.
@Composable
private fun garageKey(state: DetailsSheetUiState, run: (Command) -> Unit): SheetAction {
    val card = state.card
    val isClosed = (card.state as? ControlState.Cover)?.phase == CoverPhase.Closed
    return SheetAction(
        text = stringResource(if (isClosed) R.string.sheet_garage_open else R.string.sheet_garage_close),
        onTap = { run(if (isClosed) Command.Open(card.controls) else Command.Close(card.controls)) },
        isOn = lookOf(card) == CardLook.Active,
        isEnabled = !state.isDisabled,
        needsHold = true,
    )
}

// A lock locks or unlocks only after a hold, which its words ask for, with the code typed above where it asks for one;
// in the accent while it stands unlocked.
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
        isOn = lookOf(card) == CardLook.Active,
        isEnabled = !state.isDisabled,
        needsHold = true,
    )
}

// A robot vacuum's run as its main key ([vacuumMain]): Start or Resume, or Pause in the accent while it cleans; it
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
        isOn = phase == VacuumPhase.Cleaning,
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
