package io.github.hazymorning.zuhause.design.palette

import androidx.compose.runtime.Immutable

/**
 * How a backdrop image stays legible in one theme (foundations 9.6.6): the wash alpha it is never
 * drawn below, the end alpha of the wash ramp at the room top (1 for Home, which has no room top),
 * and the luminance range `onSurfaceMuted` was solved against.
 */
@Immutable
public data class ImageFit(
    public val washAlpha: Float,
    public val roomTopRampEnd: Float,
    public val imageRange: ClosedFloatingPointRange<Float>,
)
