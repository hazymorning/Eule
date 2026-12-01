package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/** [hue] is 0 to 360 degrees, [saturation] 0 to 100. */
@Serializable
public data class Colour(public val hue: Double, public val saturation: Double)
