package io.github.hazymorning.zuhause.card

import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase

/** What a cover shows while the user sets it [percent] open, before Home Assistant reports it. */
internal fun coverAt(percent: Int): ControlState.Cover =
    ControlState.Cover(phase = if (percent == 0) CoverPhase.Closed else CoverPhase.Open, position = percent)
