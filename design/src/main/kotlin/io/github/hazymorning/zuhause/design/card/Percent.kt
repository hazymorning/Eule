package io.github.hazymorning.zuhause.design.card

import kotlin.math.roundToInt

/** A whole percent, such as a light's brightness, as a slider's fraction. */
public fun fractionOf(percent: Int): Float = percent / WHOLE

/** A slider's fraction as the whole percent a command sends. */
public fun percentOf(fraction: Float): Int = (fraction * WHOLE).roundToInt()

private const val WHOLE = 100f
