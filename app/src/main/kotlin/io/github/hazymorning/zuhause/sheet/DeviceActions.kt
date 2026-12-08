package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.ClimateSteps
import io.github.hazymorning.zuhause.card.vacuumGlyph
import io.github.hazymorning.zuhause.card.vacuumKeys
import io.github.hazymorning.zuhause.card.vacuumMain
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.R as DesignR
import io.github.hazymorning.zuhause.design.control.Haptics
import io.github.hazymorning.zuhause.design.control.WideTone
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.haclient.LockPhase
import io.github.hazymorning.zuhause.haclient.VacuumAction
import io.github.hazymorning.zuhause.haclient.VacuumPhase

/**
 * What a device's sheet does at its foot, by the device's type: what switches has its switch, a thermostat its minus
 * and plus, which step the target its controls show ([steps]), a blind Open, Stop and Shut, a garage door and a lock
 * what a hold does, the lock with the [code] typed above, a robot vacuum what it does now, and a scene its start. A
 * device that is out of reach has none. Every action sends through [send] as a use of its own.
 */
@Composable
internal fun deviceActions(
    state: DetailsSheetUiState,
    send: (Command, Boolean) -> Unit,
    steps: ClimateSteps,
    code: TextFieldState,
): List<SheetAction> {
    val card = state.card
    if (card.state == ControlState.Unavailable) return emptyList()
    val haptics = rememberHaptics()
    val isEnabled = !state.isDisabled
    val run = { command: Command -> send(command, true) }
    return when (card.type) {
        CardType.Climate -> climateActions(steps = steps, isEnabled = isEnabled)

        CardType.Cover -> {
            if (card.kind == ControlKind.GarageDoor) {
                listOf(garageAction(state, run))
            } else {
                coverActions(state, haptics, run)
            }
        }

        CardType.Lock -> {
            listOf(lockAction(state, code, run))
        }

        CardType.Vacuum -> {
            vacuumActions(state, haptics, run)
        }

        CardType.Scene -> {
            listOf(
                SheetAction(
                    text = stringResource(R.string.sheet_start),
                    onTap = {
                        haptics.confirm()
                        run(Command.Run(card.controls))
                    },
                    isPending = card.isPending,
                ),
            )
        }

        else -> {
            listOfNotNull(power(state, haptics, run))
        }
    }
}

// The switch of a light, or of what only switches: what a tap does, Turn on or Turn off, as the head tells how it is.
// Turn on is the sheet's main action; once on, the controls above lead, and Turn off stands quietly beside Back.
@Composable
private fun power(state: DetailsSheetUiState, haptics: Haptics, run: (Command) -> Unit): SheetAction? {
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
        tone = if (isOn) WideTone.Quiet else WideTone.Main,
        isPending = card.isPending,
        isEnabled = !state.isDisabled,
    )
}

// Cooler and warmer, each a step of the target as far as the thermostat's range has room; the steps tick.
@Composable
private fun climateActions(steps: ClimateSteps, isEnabled: Boolean): List<SheetAction> {
    val haptics = rememberHaptics()
    return listOf(
        SheetAction(
            text = stringResource(DesignR.string.control_decrease),
            glyph = Glyph.Minus,
            onTap = {
                haptics.tick()
                steps.onCooler()
            },
            tone = WideTone.Quiet,
            isEnabled = isEnabled && steps.canCool,
        ),
        SheetAction(
            text = stringResource(DesignR.string.control_increase),
            glyph = Glyph.Plus,
            onTap = {
                haptics.tick()
                steps.onWarmer()
            },
            tone = WideTone.Quiet,
            isEnabled = isEnabled && steps.canWarm,
        ),
    )
}

// A blind's Open, Stop and Shut: actions alike, each with its sign, as Home Assistant shows them, not a choice between
// them; their words name them for TalkBack.
@Composable
private fun coverActions(state: DetailsSheetUiState, haptics: Haptics, run: (Command) -> Unit): List<SheetAction> {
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
            tone = WideTone.Quiet,
            isEnabled = !state.isDisabled,
        )
    }
}

// A garage door moves only after a hold: open while it is shut, else close.
@Composable
private fun garageAction(state: DetailsSheetUiState, run: (Command) -> Unit): SheetAction {
    val card = state.card
    val isClosed = (card.state as? ControlState.Cover)?.phase == CoverPhase.Closed
    return SheetAction(
        text = stringResource(if (isClosed) R.string.sheet_garage_open else R.string.sheet_garage_close),
        onTap = { run(if (isClosed) Command.Open(card.controls) else Command.Close(card.controls)) },
        isEnabled = !state.isDisabled,
        needsHold = true,
    )
}

// A lock locks or unlocks only after a hold, with the code typed above where it asks for one.
@Composable
private fun lockAction(state: DetailsSheetUiState, code: TextFieldState, run: (Command) -> Unit): SheetAction {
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

// What a robot vacuum does now, as far as the foot holds it ([footVacuum]): the keys that come first, which tick, and
// last its main action in the main tone, which confirms.
@Composable
private fun vacuumActions(state: DetailsSheetUiState, haptics: Haptics, run: (Command) -> Unit): List<SheetAction> {
    val card = state.card
    val phase = (card.state as? ControlState.Vacuum)?.phase ?: return emptyList()
    val main = vacuumMain(phase, card.capabilities.vacuumActions)
    return footVacuum(phase, card.capabilities.vacuumActions).map { action ->
        val isMain = action == main
        SheetAction(
            text = stringResource(vacuumText(action, phase)),
            glyph = vacuumGlyph(action),
            onTap = {
                if (isMain) haptics.confirm() else haptics.tick()
                run(Command.Vacuum(card.controls, action))
            },
            tone = if (isMain) WideTone.Main else WideTone.Quiet,
            isPending = isMain && card.isPending,
            isEnabled = !state.isDisabled,
        )
    }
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

/**
 * What a robot vacuum in [phase] does at its sheet's foot, as much as that holds: the keys that come first, then its
 * main action, last, furthest from Back, where a dialog's confirming action stands.
 */
internal fun footVacuum(phase: VacuumPhase, can: Set<VacuumAction>): List<VacuumAction> {
    val main = vacuumMain(phase, can)
    return vacuumNow(phase, can).take(Counts.sheetActions).sortedBy { it == main }
}

/** The keys of a robot vacuum in [phase] that its sheet's foot has no room for, among its controls instead. */
internal fun restVacuum(phase: VacuumPhase, can: Set<VacuumAction>): List<VacuumAction> =
    vacuumNow(phase, can).drop(Counts.sheetActions)

// All a robot vacuum in [phase] does now, its main action first.
private fun vacuumNow(phase: VacuumPhase, can: Set<VacuumAction>): List<VacuumAction> =
    listOfNotNull(vacuumMain(phase, can)) + vacuumKeys(phase, can)
