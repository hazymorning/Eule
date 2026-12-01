package io.github.hazymorning.zuhause.haclient

/** What a tap asks the server to do to one or more controls. */
public sealed interface Command {
    public val controls: List<ControlId>

    public data class TurnOn(override val controls: List<ControlId>) : Command

    public data class TurnOff(override val controls: List<ControlId>) : Command

    /** [brightness] is 0 to 100; 0 turns the light off. */
    public data class SetBrightness(override val controls: List<ControlId>, public val brightness: Int) : Command

    public data class SetColour(override val controls: List<ControlId>, public val colour: Colour) : Command

    /** [colourTemperature] is in kelvin. */
    public data class SetColourTemperature(override val controls: List<ControlId>, public val colourTemperature: Int) :
        Command

    /** [position] is 0 (closed) to 100 (open). */
    public data class SetPosition(override val controls: List<ControlId>, public val position: Int) : Command

    public data class Open(override val controls: List<ControlId>) : Command

    public data class Close(override val controls: List<ControlId>) : Command

    public data class Stop(override val controls: List<ControlId>) : Command

    /** [code] is what the user entered for a lock that [Capabilities.needsCode]. */
    public data class Lock(override val controls: List<ControlId>, public val code: String? = null) : Command

    /** [code] is what the user entered for a lock that [Capabilities.needsCode]. */
    public data class Unlock(override val controls: List<ControlId>, public val code: String? = null) : Command

    public data class SetTemperature(override val controls: List<ControlId>, public val temperature: Double) : Command

    public data class Play(override val controls: List<ControlId>) : Command

    public data class Pause(override val controls: List<ControlId>) : Command

    /** Runs a scene or script, or presses a button. */
    public data class Run(override val controls: List<ControlId>) : Command
}
