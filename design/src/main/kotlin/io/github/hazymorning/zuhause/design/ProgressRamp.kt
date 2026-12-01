package io.github.hazymorning.zuhause.design

import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Immutable

/**
 * A part of the room transition as a function of its progress (foundations 12.4.3): 0 up to [start],
 * 1 from [end], and [easing] in between.
 */
@Immutable
public class ProgressRamp(public val start: Float, public val end: Float, private val easing: Easing) {
    public fun valueAt(progress: Float): Float =
        easing.transform(((progress - start) / (end - start)).coerceIn(minimumValue = 0f, maximumValue = 1f))
}

/** Hermite smoothstep, 3x² − 2x³: flat at both ends. */
internal val smoothstep: Easing = Easing { x -> x * x * (1 + 2 * (1 - x)) }
