package io.github.hazymorning.zuhause.haclient

/**
 * The home as the server shows it, with the expectations of pending commands laid over the reported states.
 * Immutable; equality is identity, so comparing two homes never compares hundreds of states.
 */
public class Home internal constructor(
    internal val structure: Structure = Structure(),
    internal val reported: Map<ControlId, ControlState> = emptyMap(),
    public val weather: Weather? = null,
    internal val source: Source = Source(),
    internal val commands: Commands = Commands(),
) {
    public val name: String get() = structure.name

    /** The server's language, such as `en` or `de`. */
    public val language: String get() = structure.language
    public val levels: List<Level> get() = structure.levels

    /** One room per room the server knows, shown or not. */
    public val rooms: List<Room> get() = structure.rooms
    public val devices: List<Device> get() = structure.devices
    public val controls: Map<ControlId, Control> get() = structure.controls

    /** The weather controls a weather can come from, in the server's order; the first one feeds [weather]. */
    public val weatherCandidates: List<ControlId> get() = structure.weatherCandidates

    /** The server's prediction of the controls used most at this time of day, most likely first. */
    public val prior: List<ControlId> by lazy { source.prior.map(::ControlId) }

    public val states: Map<ControlId, ControlState> =
        commands.expectations().let { if (it.isEmpty()) reported else reported + it }
    public val pending: Set<ControlId> = commands.pending()
    public val errors: Map<ControlId, CommandError> = commands.errors.mapValues { it.value.error }

    internal val isRunning: Boolean get() = source.isRunning
}

/** Whether the levels, rooms, devices, controls and weather control are the same as in [other]. */
public fun Home.hasSameStructure(other: Home?): Boolean =
    other != null && structure === other.structure && weather?.control == other.weather?.control
