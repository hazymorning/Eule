package io.github.hazymorning.zuhause.haclient

/** What the card shows while the command is pending, from the [reported] state; null when nothing can be said. */
internal fun Command.expect(reported: ControlState?): ControlState? =
    when (this) {
        is Command.TurnOn -> reported.turned(isOn = true)
        is Command.TurnOff -> reported.turned(isOn = false)
        is Command.SetBrightness -> reported.light()?.dimmed(brightness)
        is Command.SetColour -> reported.light()?.copy(isOn = true, colour = colour, colourTemperature = null)
        is Command.SetColourTemperature -> reported.light()?.tuned(colourTemperature)
        is Command.SetPosition -> reported.cover()?.moved(position)
        is Command.Open -> reported.opened()
        is Command.Close -> reported.cover()?.moved(0, isPositionKnown = false)
        is Command.Lock -> reported.locked(LockPhase.Locking)
        is Command.Unlock -> reported.locked(LockPhase.Unlocking)
        is Command.SetTemperature -> (reported as? ControlState.Climate)?.copy(targetTemperature = temperature)
        is Command.Play -> (reported as? ControlState.Media)?.copy(phase = MediaPhase.Playing)
        is Command.Pause -> (reported as? ControlState.Media)?.copy(phase = MediaPhase.Paused)
        is Command.Stop, is Command.Run -> null
    }

private fun ControlState?.turned(isOn: Boolean): ControlState? =
    light()?.copy(isOn = isOn)
        ?: (this as? ControlState.Switch)?.copy(isOn = isOn)
        ?: (this as? ControlState.Climate)?.copy(isOn = isOn)
        ?: (this as? ControlState.Media)?.copy(phase = if (isOn) MediaPhase.Idle else MediaPhase.Off)

private fun ControlState?.opened(): ControlState? =
    cover()?.moved(FULLY_OPEN, isPositionKnown = false) ?: locked(LockPhase.Opening)

private fun ControlState?.light(): ControlState.Light? = this as? ControlState.Light

private fun ControlState?.cover(): ControlState.Cover? = this as? ControlState.Cover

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
