package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/**
 * Players the user made one, as a universal media player does in Home Assistant: a TV with the amplifier its sound
 * plays through, or the same speaker as two integrations know it. The bundle shows under [main]'s id wherever its
 * [members] would show; [members] holds every player of it, [main] first. A player can be in more than one bundle, as
 * an amplifier is in its own and in the TV's it plays for, and shows on its own only as the main player of one.
 *
 * Which members take each part for all of them, the user names, as the universal media player's commands and
 * attributes do. [roles] names the member for a part one member takes, such as the volume; a part no member is named
 * for goes to the one [memberFor] picks. While that member is off, the first of the others that can take the volume or
 * the inputs and is on takes them, as another integration's player of the same speaker does while Music Assistant holds
 * its own off. [playback] names the members whose playback the bundle shows and controls, all of them while it names
 * none; the first of them that plays leads. [power] names the members that turn on and off with the bundle, the one
 * [memberFor] picks for [BundleRole.Power] while it names none.
 */
@Serializable
public data class PlayerBundle(
    public val main: ControlId,
    public val members: List<ControlId>,
    public val roles: Map<BundleRole, ControlId> = emptyMap(),
    public val playback: Set<ControlId>? = null,
    public val power: Set<ControlId>? = null,
)

/** A part one member of a [PlayerBundle] takes for all of them. */
public enum class BundleRole {
    /** The volume, its slider and its keys, the remote's too: an amplifier's rather than the TV's it plays for. */
    Volume,

    /** On and off where the bundle names no [PlayerBundle.power]: a TV's, not the amplifier's that follows it. */
    Power,

    /** The inputs to choose from: a TV's apps and connections. */
    Sources,

    /**
     * The title, artist and cover shown while the bundle plays, from the member named for them while it plays of its
     * own or, on, has a picture: a streaming box's rather than the TV's it plays on, or Google Cast's rather than the
     * picture of the screen a TV's own integration takes. Without one, they come from the member that leads.
     */
    Cover,

    /** The keys of the remote: a TV's rather than those of the box that plays on it. */
    Remote,
}

/** The members of this bundle among [controls] that can take [role], in the bundle's order. */
public fun PlayerBundle.membersFor(role: BundleRole, controls: Map<ControlId, Control>): List<ControlId> =
    members.filter { controls[it]?.can(role) == true }

/**
 * The member of this bundle among [controls] that takes [role]: the first of [ranked]; null when none can. The cover
 * has none but the one named, as it comes from the member that leads.
 */
public fun PlayerBundle.memberFor(role: BundleRole, controls: Map<ControlId, Control>): ControlId? =
    if (role == BundleRole.Cover) {
        roles[role]?.takeIf { it in membersFor(role, controls) }
    } else {
        ranked(role, controls).firstOrNull()
    }

/**
 * The members of this bundle among [controls] that can take [role], in the order they take it in: the one named for
 * it first, then a speaker or amplifier before a TV for the volume and a TV first for the rest.
 */
internal fun PlayerBundle.ranked(role: BundleRole, controls: Map<ControlId, Control>): List<ControlId> {
    val able = membersFor(role, controls)
    val named = roles[role]?.takeIf { it in able }
    val isTvFirst = role != BundleRole.Volume
    return listOfNotNull(named) + able.filter { it != named }.sortedBy { controls.getValue(it).isTv != isTvFirst }
}

/** The members whose playback this bundle shows and controls, in its order: those it names, else all of them. */
public fun PlayerBundle.playbackMembers(): List<ControlId> =
    playback?.let { named -> members.filter { it in named } }?.ifEmpty { null } ?: members

/**
 * The members of this bundle among [controls] that turn on and off with it, in its order: those it names that can,
 * else the one [memberFor] picks for [BundleRole.Power]; none when none can.
 */
public fun PlayerBundle.powerMembers(controls: Map<ControlId, Control>): List<ControlId> {
    val able = membersFor(BundleRole.Power, controls)
    val named = power?.let { named -> able.filter { it in named } }?.ifEmpty { null }
    return named ?: listOfNotNull(memberFor(BundleRole.Power, controls))
}

private fun Control.can(role: BundleRole): Boolean =
    when (role) {
        BundleRole.Volume -> capabilities.canSetVolume || capabilities.canStepVolume || capabilities.canMute
        BundleRole.Power -> capabilities.canSwitch
        BundleRole.Sources -> capabilities.canSelectSource
        BundleRole.Cover -> true
        BundleRole.Remote -> remote != null
    }

/** A TV: a player its integration calls one, or one whose keys can be pressed. */
internal val Control.isTv: Boolean get() = kind == ControlKind.Tv || remote != null
