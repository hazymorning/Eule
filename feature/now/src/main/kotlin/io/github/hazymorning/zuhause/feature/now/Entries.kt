package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.haclient.Control
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.Notification
import io.github.hazymorning.zuhause.haclient.PendingUpdate
import io.github.hazymorning.zuhause.haclient.Repair
import io.github.hazymorning.zuhause.haclient.RepairSeverity
import io.github.hazymorning.zuhause.haclient.changedAt
import io.github.hazymorning.zuhause.haclient.isCharging
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.allCards
import io.github.hazymorning.zuhause.layout.cardShowing
import java.time.Instant
import kotlin.math.roundToInt

/** How urgent an entry is: a warning is worth a look, a critical one comes first and alone; most are neither. */
internal enum class Severity { Warning, Critical }

/** What makes entries alike, so that several show as one ([groupAlike]), as Home Assistant's device classes do. */
internal enum class Alike { Window, Door, GarageDoor, Opening, Battery, Moisture, Smoke, Gas, CarbonMonoxide }

/** The kind of precipitation a weather warning tells of. */
internal enum class WetKind { Rain, Snow, Thunder, Hail }

/** What an entry tells of, which the card and the list put in words of their own. */
internal sealed interface Subject {
    /** A notification of Home Assistant's, in plain text; its [title] is empty where it has none. */
    data class Note(val title: String, val message: String) : Subject

    /** An issue Home Assistant asks to repair. */
    data class Issue(val repair: Repair) : Subject

    /** An update a device or Home Assistant offers. */
    data class Update(val update: PendingUpdate) : Subject

    /** The battery of the device [name], at [level] percent, or low without a level. */
    data class Battery(val name: String, val level: Int?) : Subject

    /** A detector of [kind], such as smoke, that detects. */
    data class Alarm(val name: String, val kind: ControlKind) : Subject

    /** A window, a door or another opening of [kind] that is open. */
    data class Open(val name: String, val kind: ControlKind) : Subject

    /**
     * Precipitation of [kind], falling now ([isNow]) or from the entry's time on, with its [chance] in percent where
     * the forecast tells one; [openWindows] are open meanwhile.
     */
    data class Wet(val kind: WetKind, val isNow: Boolean, val chance: Int?, val openWindows: Int) : Subject

    /** Frost from the entry's time on, down to [low] degrees. */
    data class Frost(val low: Double) : Subject

    /** [count] entries alike, in [places] or by their names where they are in none, the newest first. */
    data class Group(val alike: Alike, val count: Int, val places: List<String>) : Subject
}

/**
 * How an entry goes away for everyone, on Home Assistant: a notification dismissed, an issue ignored, an update
 * skipped.
 */
internal sealed interface ServerDismissal {
    data class Note(val notification: Notification) : ServerDismissal

    data class Issue(val repair: Repair) : ServerDismissal

    data class Skip(val update: PendingUpdate) : ServerDismissal
}

/**
 * One thing going on in the home now, under a [key] of its own. It happened [at] a time, or is due then where it is not
 * [isPast]; [order] tells apart those at the same time, the later received the higher. A tap opens the card of
 * [control]; [place] is where it is, for the names of a group. It goes away for everyone through Home Assistant
 * ([server]), or on this phone until it changes: [ack] is what it is now, and whether it counts alone ([isOnce]) or
 * with its time. [signature] is what dismissing it keeps ([shownEntries]); a group holds its [members].
 */
internal data class NowEntry(
    val key: String,
    val topic: NowTopic,
    val subject: Subject,
    val severity: Severity? = null,
    val at: Instant? = null,
    val isPast: Boolean = true,
    val order: Int = 0,
    val control: ControlId? = null,
    val place: String? = null,
    val alike: Alike? = null,
    val ack: String? = null,
    val isOnce: Boolean = false,
    val server: ServerDismissal? = null,
    val signature: String? = null,
    val members: List<NowEntry> = emptyList(),
)

/** Whether the user can dismiss the entry: through Home Assistant, on this phone, or every member of a group. */
internal val NowEntry.canDismiss: Boolean
    get() = server != null || signature != null || (members.isNotEmpty() && members.all { it.signature != null })

/** The entries this one stands for: itself, or each member of a group. */
internal val NowEntry.standsFor: List<NowEntry>
    get() = members.ifEmpty { listOf(this) }

/** What the entries are made from: the home and its layout, what Home Assistant says, who asks, and when. */
internal class NowInput(
    val home: Home,
    val layout: HomeLayout?,
    val notifications: List<Notification>,
    val repairs: List<Repair>,
    val isAdmin: Boolean,
    val now: Instant,
)

/**
 * The entries of [topics], unsorted and alone; and the keys of those that are [known] to be away: a battery that is not
 * low, a weather without warnings. A dismissal of one of those keys is forgotten, so that it shows again when it comes
 * back ([shownEntries]).
 */
internal class Found(val entries: List<NowEntry>, val known: Set<String>)

/** What is going on now that the user sees: the entries of [topics] out of [input]. */
internal fun nowEntries(input: NowInput, topics: Set<NowTopic>): Found {
    val entries = mutableListOf<NowEntry>()
    val known = mutableSetOf<String>()
    val add = { found: Found ->
        entries += found.entries
        known += found.known
    }
    if (NowTopic.System in topics) entries += input.notes() + input.issues()
    if (NowTopic.Updates in topics) entries += input.updates()
    if (NowTopic.Alarms in topics) entries += input.alarms()
    if (NowTopic.Openings in topics) entries += input.openings()
    if (NowTopic.Batteries in topics) add(input.batteries())
    if (NowTopic.Weather in topics) add(input.weatherWarnings())
    return Found(entries, known)
}

private fun NowInput.notes(): List<NowEntry> =
    notifications.mapIndexed { index, note ->
        NowEntry(
            key = "s:${note.id}",
            topic = NowTopic.System,
            subject = Subject.Note(title = plainText(note.title.orEmpty()), message = plainText(note.message)),
            at = note.createdAt,
            order = index,
            server = ServerDismissal.Note(note),
        )
    }

// Repairs are an administrator's to make.
private fun NowInput.issues(): List<NowEntry> =
    if (!isAdmin) {
        emptyList()
    } else {
        repairs.map { repair ->
            NowEntry(
                key = "i:${repair.domain}/${repair.id}",
                topic = NowTopic.System,
                subject = Subject.Issue(repair),
                severity = if (repair.severity == RepairSeverity.Warning) Severity.Warning else Severity.Critical,
                at = repair.createdAt,
                server = ServerDismissal.Issue(repair),
            )
        }
    }

// An administrator skips an update for everyone, unless it installs itself; anyone else dismisses it until a newer one.
private fun NowInput.updates(): List<NowEntry> =
    home.updates.map { update ->
        val isSkipped = isAdmin && !update.installsItself
        NowEntry(
            key = "update:${update.id.value}",
            topic = NowTopic.Updates,
            subject = Subject.Update(update),
            at = update.changedAt,
            control = update.id,
            ack = if (isSkipped) null else update.latest.orEmpty(),
            server = if (isSkipped) ServerDismissal.Skip(update) else null,
        )
    }

private fun NowInput.alarms(): List<NowEntry> =
    detected(ALARM_KINDS).map { control ->
        NowEntry(
            key = "generic:${control.id.value}",
            topic = NowTopic.Alarms,
            subject = Subject.Alarm(nameOf(control), checkNotNull(control.kind)),
            severity = Severity.Critical,
            at = home.changedAt(control.id),
            control = control.id,
            place = placeOf(control),
            alike = alikeOf(control.kind),
            ack = DETECTED,
        )
    }

private fun NowInput.openings(): List<NowEntry> =
    home.controls.values
        .filter { it.kind in OPENING_KINDS && it.isOwn && home.isOpen(it.id) }
        .map { control ->
            NowEntry(
                key = "generic:${control.id.value}",
                topic = NowTopic.Openings,
                subject = Subject.Open(nameOf(control), checkNotNull(control.kind)),
                at = home.changedAt(control.id),
                control = control.id,
                place = placeOf(control),
                alike = alikeOf(control.kind),
                ack = DETECTED,
            )
        }

// The low batteries. Each that tells how it is is known, so that a dismissed one stays away until it is seen not low,
// as charged: its level drops in small steps.
private fun NowInput.batteries(): Found {
    val known = mutableSetOf<String>()
    val entries = mutableListOf<NowEntry>()
    for (control in home.controls.values.filter { it.isBattery }) {
        val state = home.states[control.id]
        if (state == null || state == ControlState.Unavailable || state == ControlState.Unknown) continue
        val key = "battery:${control.id.value}"
        known += key
        val level = (state as? ControlState.Value)?.number
        val isLow =
            when (state) {
                is ControlState.Detector -> state.isDetected
                else -> level != null && level <= LOW_BATTERY && !home.isCharging(control.id)
            }
        if (!isLow) continue
        entries +=
            NowEntry(
                key = key,
                topic = NowTopic.Batteries,
                subject = Subject.Battery(deviceNameOf(control), level?.roundToInt()),
                severity = Severity.Warning,
                at = home.changedAt(control.id),
                control = control.id,
                place = placeOf(control),
                alike = Alike.Battery,
                ack = LOW,
                isOnce = true,
            )
    }
    return Found(entries, known)
}

private fun NowInput.detected(kinds: Set<ControlKind>): List<Control> =
    home.controls.values.filter { control ->
        control.kind in kinds && control.isOwn &&
            (home.states[control.id] as? ControlState.Detector)?.isDetected == true
    }

// Whether the control tells of a thing of its own, as Home Assistant's own summaries count them: not a group of others,
// and not one hidden or kept for diagnosis or settings.
private val Control.isOwn: Boolean get() = includes.isEmpty() && !isAuxiliary

/** Whether the window, door or other opening [control] is open: detected open, or a cover that is not closed. */
internal fun Home.isOpen(control: ControlId): Boolean =
    when (val state = states[control]) {
        is ControlState.Detector -> state.isDetected
        is ControlState.Cover -> state.phase != CoverPhase.Closed
        else -> false
    }

// The name Home Assistant shows: the user's, else the device's followed by the control's own, where that does not
// already begin with it.
private fun NowInput.nameOf(control: Control): String {
    val device = home.devices.find { it.id == control.device }?.name.orEmpty()
    val name = control.name
    return when {
        control.isUserNamed || device.isEmpty() || name.startsWith(device) -> name.ifEmpty { device }
        name.isEmpty() -> device
        else -> "$device $name"
    }
}

// A battery tells of its device, not of itself.
private fun NowInput.deviceNameOf(control: Control): String =
    home.devices.find { it.id == control.device }?.name?.takeIf { it.isNotEmpty() } ?: control.name

// The room the layout shows the control's card in, else the one Home Assistant puts it or its device in.
private fun NowInput.placeOf(control: Control): String? {
    val card = layout?.cardShowing(control.id, home)?.let { key -> layout.allCards().firstOrNull { it.key == key } }
    val room = card?.room ?: control.room ?: home.devices.find { it.id == control.device }?.room ?: return null
    return layout?.rooms?.find { it.id == room }?.name ?: home.rooms.find { it.id == room }?.name
}

private fun alikeOf(kind: ControlKind?): Alike? =
    when (kind) {
        ControlKind.Window -> Alike.Window
        ControlKind.Door -> Alike.Door
        ControlKind.GarageDoor -> Alike.GarageDoor
        ControlKind.Opening -> Alike.Opening
        ControlKind.Moisture -> Alike.Moisture
        ControlKind.Smoke -> Alike.Smoke
        ControlKind.Gas -> Alike.Gas
        ControlKind.CarbonMonoxide -> Alike.CarbonMonoxide
        else -> null
    }

private val ALARM_KINDS = setOf(ControlKind.Smoke, ControlKind.Moisture, ControlKind.Gas, ControlKind.CarbonMonoxide)
private val OPENING_KINDS = setOf(ControlKind.Window, ControlKind.Door, ControlKind.GarageDoor, ControlKind.Opening)

// What a detector, an opening and a battery are while they show, as Home Assistant's states name it.
private const val DETECTED = "on"
private const val LOW = "low"

// Home Assistant's own pages call a battery at this percentage or less low.
private const val LOW_BATTERY = 20.0
