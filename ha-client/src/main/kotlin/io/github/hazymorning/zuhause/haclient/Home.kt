package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.StateJson
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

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
    internal val bundling: Bundling? = null,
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
    public val weatherControls: List<ControlId> get() = structure.weatherControls

    /**
     * The server's prediction of the controls used most, most likely first. It is asked for once, during the first
     * connection after [HomeAssistantClient.completeSignIn], and is set when that call returns; it is empty when the
     * server has no prediction or the request failed, and after a cold start, because it is never asked for again.
     */
    public val prior: List<ControlId> by lazy { source.prior.map(::ControlId) }

    /** The updates the server offers now, in its order; one skipped or installed is no longer among them. */
    public val updates: List<PendingUpdate> by lazy { source.updates() }

    /** The people of the home, each with the user they sign in as, in the server's order. */
    public val people: List<Person> by lazy { source.people() }

    /** The states as the players report them or pending commands expect them, before bundles stand in for them. */
    internal val ownStates: Map<ControlId, ControlState> =
        commands.expectations().let { if (it.isEmpty()) reported else reported + it }
    public val states: Map<ControlId, ControlState> = bundling?.states(ownStates) ?: ownStates
    public val pending: Set<ControlId> = commands.pending().let { bundling?.pending(it) ?: it }
    public val errors: Map<ControlId, CommandError> =
        commands.errors.mapValues { it.value.error }.let { bundling?.errors(it) ?: it }

    internal val isRunning: Boolean get() = source.isRunning
}

/**
 * This home with [bundles] standing in for their members, each as one player under its main one's id, which can do
 * what its members can between them; a member shows on its own only as the main player of a bundle of its own. Bundling
 * a bundled home again starts from the players as the server shows them. The structure stays the same instance while
 * the server's and the bundles do.
 */
public fun Home.bundled(bundles: List<PlayerBundle>): Home {
    val raw = bundling?.raw ?: structure
    val next = Bundling.of(raw, bundles)
    if (next === bundling) return this
    return Home(
        structure = next?.structure ?: raw,
        reported = reported,
        weather = weather,
        source = source,
        commands = commands,
        bundling = next,
    )
}

/**
 * [command] as the server takes it: what it asks of a bundle goes to the member that takes that, such as the volume to
 * the amplifier a TV plays through, playback to the member that plays, on and off to the TV.
 */
public fun Home.routed(command: Command): Command = bundling?.routed(command, ownStates) ?: command

/** The bundle [main] stands for, of the members that hold, with the parts named; null while it stands for none. */
public fun Home.bundleOf(main: ControlId): PlayerBundle? = bundling?.bundles?.find { it.main == main }

/** The members of [bundle] that could take [role], as it sees them. */
public fun Home.membersFor(bundle: PlayerBundle, role: BundleRole): List<ControlId> =
    bundle.membersFor(role, controlsOf(bundle))

/** The member of [bundle] that takes [role], as it sees them; null when none can. */
public fun Home.memberFor(bundle: PlayerBundle, role: BundleRole): ControlId? =
    bundle.memberFor(role, controlsOf(bundle))

/** The members of [bundle] that turn on and off with it, as it sees them. */
public fun Home.powerMembers(bundle: PlayerBundle): List<ControlId> = bundle.powerMembers(controlsOf(bundle))

// The players of [bundle] as it sees them: each as the server shows it, but one that stands for a bundle of its own as
// that bundle's main player.
private fun Home.controlsOf(bundle: PlayerBundle): Map<ControlId, Control> =
    bundling?.controlsOf(bundle.main) ?: (bundling?.raw ?: structure).controls

/** Whether the levels, rooms, devices, controls and weather control are the same as in [other]. */
public fun Home.hasSameStructure(other: Home?): Boolean =
    other != null && structure === other.structure && weather?.control == other.weather?.control

/**
 * The calendars' next event on the day [now] falls on in [zone]: the first of those yet to start, else one under way;
 * null when the rest of the day holds none.
 */
public fun Home.nextEvent(now: Instant, zone: ZoneId): CalendarEvent? {
    val today = now.atZone(zone).toLocalDate()
    val left =
        states.values
            .mapNotNull { (it as? ControlState.Calendar)?.event }
            .filter { it.end > now.toEpochMilli() && it.startDay(zone) == today }
    return left.filter { it.start > now.toEpochMilli() }.minByOrNull { it.start } ?: left.minByOrNull { it.start }
}

private fun CalendarEvent.startDay(zone: ZoneId): LocalDate = Instant.ofEpochMilli(start).atZone(zone).toLocalDate()

/**
 * When the state [control] reports last changed, as Home Assistant tells it, such as when a light went on: not when
 * only what it reports with the state changed, such as its brightness. Null where the server has not told it, as
 * before the first connection.
 */
public fun Home.changedAt(control: ControlId): Instant? = source.states[control.value]?.changedInstant

/**
 * Whether the device of [battery] reports it charging, as Home Assistant's own pages read it: by a sensor of the device
 * whose kind is `battery_charging`. False where the device reports none.
 */
public fun Home.isCharging(battery: ControlId): Boolean {
    val device = controls[battery]?.device?.value ?: return false
    return source.entities.any { entry ->
        val state = source.states[entry.entityId]
        entry.deviceId == device && state?.attributes?.string("device_class") == CHARGING && state.state == "on"
    }
}

/**
 * When [control], a scene or a script, last ran, as Home Assistant keeps it across its restarts, unlike when its state
 * last changed: a scene's state, a script's last start. Null before its first run, and for anything that does not run.
 */
public fun Home.lastRun(control: ControlId): Instant? {
    val state = source.states[control.value] ?: return null
    val at =
        when (control.domain) {
            "scene" -> state.state
            "script" -> state.attributes.string("last_triggered")
            else -> null
        }
    return at?.isoInstant()
}

/** When this state last changed, as the server tells it; null where it has not. */
internal val StateJson.changedInstant: Instant?
    get() = changedAt?.let { Instant.ofEpochMilli((it * MILLIS_PER_SECOND).toLong()) }

private const val MILLIS_PER_SECOND = 1000
private const val CHARGING = "battery_charging"
