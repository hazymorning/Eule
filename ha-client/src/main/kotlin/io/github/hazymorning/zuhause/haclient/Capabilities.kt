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
    /** The colour temperatures a light can take, in kelvin; null when it takes none. */
    public val minColourTemperature: Int? = null,
    public val maxColourTemperature: Int? = null,
    public val climateModes: List<ClimateMode> = emptyList(),
    /** The targets a thermostat takes and its step between them, in its unit; each null where it names none. */
    public val minTemperature: Double? = null,
    public val maxTemperature: Double? = null,
    public val temperatureStep: Double? = null,
    public val canPlay: Boolean = false,
    public val canPause: Boolean = false,
    public val canSkipNext: Boolean = false,
    public val canSkipPrevious: Boolean = false,
    public val canSetVolume: Boolean = false,
    /** A media player that turns its volume up and down by a step of its own ([Command.StepVolume]). */
    public val canStepVolume: Boolean = false,
    public val canMute: Boolean = false,
    /** A media player that can jump to a position in what it plays ([Command.Seek]). */
    public val canSeek: Boolean = false,
    public val canSelectSource: Boolean = false,
    /** A media player that can be turned on and off. */
    public val canSwitch: Boolean = false,
    /** A media player that can play together with others of its integration ([Command.Join]). */
    public val canGroup: Boolean = false,
    /** A media player that is a group of others, such as a Music Assistant group player: it plays through them. */
    public val isGroup: Boolean = false,
    /** What a robot vacuum can be asked to do ([Command.Vacuum]). */
    public val vacuumActions: Set<VacuumAction> = emptySet(),
    /** The levels of suction a robot vacuum takes, as its integration names them ([Command.SetFanSpeed]). */
    public val fanSpeeds: List<String> = emptyList(),
)
