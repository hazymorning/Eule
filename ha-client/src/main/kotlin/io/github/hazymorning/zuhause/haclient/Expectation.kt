@file:Suppress("TooManyFunctions") // One expectation per command, with small helpers per kind of state.

package io.github.hazymorning.zuhause.haclient

/**
 * What the card of [control] shows while the command is pending, from the [states] reported; null when nothing can be
 * said. [at] is when the command was sent, in epoch milliseconds: a player's position stands as of then. A step of
 * the volume is the player's own, unknown here.
 */
internal fun Command.expect(control: ControlId, states: Map<ControlId, ControlState>, at: Long): ControlState? {
    val reported = states[control]
    return when (this) {
        is Command.TurnOn -> reported.turned(isOn = true)
        is Command.TurnOff -> reported.turned(isOn = false)
        is Command.SetBrightness -> reported.light()?.dimmed(brightness)
        is Command.SetColour -> reported.light()?.copy(isOn = true, colour = colour, colourTemperature = null)
        is Command.SetColourTemperature -> reported.light()?.tuned(colourTemperature)
        is Command.SetPosition -> (reported as? ControlState.Cover)?.moved(position)
        is Command.Open -> reported.opened()
        is Command.Close -> (reported as? ControlState.Cover)?.moved(0, isPositionKnown = false)
        is Command.Lock -> reported.locked(LockPhase.Locking)
        is Command.Unlock -> reported.locked(LockPhase.Unlocking)
        is Command.SetTemperature -> reported.climate()?.copy(targetTemperature = temperature)
        is Command.SetClimateMode -> reported.climate()?.copy(isOn = mode != ClimateMode.Off, mode = mode)
        is Command.Play -> reported.media()?.run { asOf(at).copy(phase = MediaPhase.Playing) }
        is Command.Pause -> reported.media()?.run { asOf(at).copy(phase = MediaPhase.Paused) }
        is Command.Seek -> reported.media()?.copy(position = position, positionAt = at)
        is Command.SetVolume -> reported.media()?.copy(volume = volume)
        is Command.SetMuted -> reported.media()?.copy(isMuted = isMuted)
        is Command.SelectSource -> reported.media()?.copy(source = source)
        is Command.Join -> reported.media()?.copy(group = joined(states))
        is Command.Unjoin -> reported.media()?.copy(group = emptyList())
        is Command.Vacuum -> (reported as? ControlState.Vacuum)?.after(action)
        is Command.SetFanSpeed -> (reported as? ControlState.Vacuum)?.copy(fanSpeed = speed)
        is Command.Stop, is Command.Run, is Command.SkipNext, is Command.SkipPrevious -> null
        is Command.PressKey, is Command.StepVolume -> null
    }
}

/** The controls whose state the command changes: its targets, and the players that join a group. */
internal val Command.affected: List<ControlId>
    get() = if (this is Command.Join) (controls + members).distinct() else controls

// The leader's group, grown; a leader that follows another leaves that group to lead (as Sonos does).
private fun Command.Join.joined(states: Map<ControlId, ControlState>): List<ControlId> {
    val group = states[leader].media()?.group.orEmpty()
    val led = if (group.firstOrNull() == leader) group else emptyList()
    return (listOf(leader) + led + members).distinct()
}

private fun ControlState?.turned(isOn: Boolean): ControlState? =
    light()?.copy(isOn = isOn)
        ?: (this as? ControlState.Switch)?.copy(isOn = isOn)
        ?: climate()?.switched(isOn)
        ?: media()?.copy(phase = if (isOn) MediaPhase.Idle else MediaPhase.Off)

// Turned on, a climate control chooses its mode itself.
private fun ControlState.Climate.switched(isOn: Boolean): ControlState.Climate {
    val expectedMode =
        when {
            mode == null -> null
            !isOn -> ClimateMode.Off
            mode == ClimateMode.Off -> null
            else -> mode
        }
    return copy(isOn = isOn, mode = expectedMode)
}

private fun ControlState?.opened(): ControlState? =
    (this as? ControlState.Cover)?.moved(FULLY_OPEN, isPositionKnown = false) ?: locked(LockPhase.Opening)

// A robot vacuum sets off, on a run or on the spot it stands on, pauses, stops or heads home; being found changes
// nothing it reports.
private fun ControlState.Vacuum.after(action: VacuumAction): ControlState.Vacuum? =
    when (action) {
        VacuumAction.Start, VacuumAction.CleanSpot -> copy(phase = VacuumPhase.Cleaning)
        VacuumAction.Pause -> copy(phase = VacuumPhase.Paused)
        VacuumAction.Stop -> copy(phase = VacuumPhase.Idle)
        VacuumAction.ReturnHome -> copy(phase = VacuumPhase.Returning)
        VacuumAction.Locate -> null
    }

private fun ControlState?.light(): ControlState.Light? = this as? ControlState.Light

private fun ControlState?.climate(): ControlState.Climate? = this as? ControlState.Climate

private fun ControlState?.media(): ControlState.Media? = this as? ControlState.Media

private fun ControlState?.locked(phase: LockPhase): ControlState.Lock? =
    (this as? ControlState.Lock)?.copy(phase = phase)

private fun ControlState.Light.dimmed(brightness: Int): ControlState.Light =
    if (brightness == 0) copy(isOn = false) else copy(isOn = true, brightness = brightness)

private fun ControlState.Light.tuned(colourTemperature: Int): ControlState.Light =
    copy(isOn = true, colour = null, colourTemperature = colourTemperature)

// Opening or closing fully says nothing about a position the cover does not report.
private fun ControlState.Cover.moved(to: Int, isPositionKnown: Boolean = true): ControlState.Cover =
    copy(
        phase = if (to == 0) CoverPhase.Closed else CoverPhase.Open,
        position = if (isPositionKnown || position != null) to else null,
    )

private const val FULLY_OPEN = 100
