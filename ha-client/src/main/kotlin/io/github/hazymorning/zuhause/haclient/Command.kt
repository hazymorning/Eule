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

    public data class SetClimateMode(override val controls: List<ControlId>, public val mode: ClimateMode) : Command

    /** [volume] is 0 to 1. */
    public data class SetVolume(override val controls: List<ControlId>, public val volume: Double) : Command

    /** Turns the volume up, or down unless [isUp], by the player's own step. */
    public data class StepVolume(override val controls: List<ControlId>, public val isUp: Boolean) : Command

    public data class SetMuted(override val controls: List<ControlId>, public val isMuted: Boolean) : Command

    public data class SkipNext(override val controls: List<ControlId>) : Command

    public data class SkipPrevious(override val controls: List<ControlId>) : Command

    /** [position] is in seconds from the start of what the player plays. */
    public data class Seek(override val controls: List<ControlId>, public val position: Double) : Command

    /** [source] is one of the player's [ControlState.Media.sources]. */
    public data class SelectSource(override val controls: List<ControlId>, public val source: String) : Command

    /** [members] play together with [leader] from now on, leaving the groups they were in. */
    public data class Join(public val leader: ControlId, public val members: List<ControlId>) : Command {
        override val controls: List<ControlId> get() = listOf(leader)
    }

    /** Each of [controls] leaves its group. */
    public data class Unjoin(override val controls: List<ControlId>) : Command

    /** Asks a robot vacuum to do [action], one of its [Capabilities.vacuumActions]. */
    public data class Vacuum(override val controls: List<ControlId>, public val action: VacuumAction) : Command

    /** Sets a robot vacuum's suction to [speed], one of its [Capabilities.fanSpeeds]. */
    public data class SetFanSpeed(override val controls: List<ControlId>, public val speed: String) : Command

    public data class PressKey(public val remote: Remote, public val key: RemoteKey) : Command {
        override val controls: List<ControlId> get() = listOf(remote.control)
    }
}
