package io.github.hazymorning.zuhause.haclient

/**
 * What the card of [control] shows while the command is pending, from its [reported] state; null when nothing can be
 * said.
 */
internal fun Command.expect(control: ControlId, reported: ControlState?): ControlState? =
    when (this) {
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
        is Command.Play -> reported.media()?.copy(phase = MediaPhase.Playing)
        is Command.Pause -> reported.media()?.copy(phase = MediaPhase.Paused)
        is Command.SetVolume -> reported.media()?.copy(volume = volume)
        is Command.SetMuted -> reported.media()?.copy(isMuted = isMuted)
        is Command.SelectSource -> reported.media()?.copy(source = source)
        is Command.Join -> reported.media()?.run { copy(group = (listOf(control) + group + members).distinct()) }
        is Command.Unjoin -> reported.media()?.copy(group = emptyList())
        is Command.Stop, is Command.Run, is Command.SkipNext, is Command.SkipPrevious, is Command.PressKey -> null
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
