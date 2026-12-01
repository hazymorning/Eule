package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

@Serializable
public data class Capabilities(
    public val canSetBrightness: Boolean = false,
    public val canSetColour: Boolean = false,
    public val canSetColourTemperature: Boolean = false,
    public val canSetPosition: Boolean = false,
    public val canTilt: Boolean = false,
    /** A lock that asks for a code to lock or unlock. */
    public val needsCode: Boolean = false,
)
