package io.github.hazymorning.zuhause.design.control

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** What a slider's track shows. */
@Immutable
public sealed interface SliderTrack {
    /** An accent fill up to the value: brightness, volume, position. */
    public data object Level : SliderTrack

    /** The colour-temperature gradient from warm to daylight, without a fill. */
    public data object Kelvin : SliderTrack

    /**
     * How light a colour is, from black at the start to [full] at the end, without a fill; the thumb is the colour at
     * the value, as light as the value says.
     */
    public data class Shade(public val full: Color) : SliderTrack
}
