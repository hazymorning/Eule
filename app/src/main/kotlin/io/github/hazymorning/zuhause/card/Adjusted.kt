package io.github.hazymorning.zuhause.card

import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase

/** What a cover shows while the user sets it [percent] open, before Home Assistant reports it. */
internal fun coverAt(percent: Int): ControlState.Cover =
    ControlState.Cover(phase = if (percent == 0) CoverPhase.Closed else CoverPhase.Open, position = percent)

/** What a light shows while the user sets it to [percent], before Home Assistant reports it: off at 0. */
internal fun lightAt(light: ControlState.Light?, percent: Int): ControlState.Light =
    (light ?: ControlState.Light(isOn = false)).copy(isOn = percent > 0, brightness = percent)
