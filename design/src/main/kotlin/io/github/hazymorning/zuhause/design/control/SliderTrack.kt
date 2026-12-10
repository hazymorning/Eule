package io.github.hazymorning.zuhause.design.control

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.hazymorning.zuhause.design.theme.Sizes

/** What a slider's track shows. */
@Immutable
public sealed interface SliderTrack {
    /** An amount: a quiet fill of the accent up to the value, such as brightness, volume or how far a blind is open. */
    public data object Level : SliderTrack

    /**
     * A place between two ends that is no amount, such as a colour temperature, where a fill would read as more or
     * less: no fill, a mark where the value stands ([Sizes.sliderMark]), and none while the value is unknown.
     */
    public data object Position : SliderTrack

    /**
     * How light a colour is, from black at the start to [full] at the end, without a fill, where an own accent is
     * picked: a white thumb shows the value.
     */
    public data class Shade(public val full: Color) : SliderTrack
}
