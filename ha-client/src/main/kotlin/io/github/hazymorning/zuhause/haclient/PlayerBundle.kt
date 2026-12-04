package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/**
 * Players the user made one, as a universal media player does in Home Assistant: a TV with the amplifier its sound
 * plays through, or the same speaker as two integrations know it. The bundle shows under [main]'s id wherever its
 * [members] would show, and none of them shows on its own; [members] holds every player of it, [main] first. [roles]
 * names the member that takes a part for all of them, such as the volume; a part no member is named for goes to the
 * one [memberFor] picks. What the bundle plays comes from the member that plays.
 */
@Serializable
public data class PlayerBundle(
    public val main: ControlId,
    public val members: List<ControlId>,
    public val roles: Map<BundleRole, ControlId> = emptyMap(),
)

/** A part one member of a [PlayerBundle] takes for all of them. */
public enum class BundleRole {
    /** The volume, its slider and its keys, the remote's too: an amplifier's rather than the TV's it plays for. */
    Volume,

    /** On and off: a TV's rather than the amplifier's that follows it. */
    Power,

    /** The inputs to choose from: a TV's apps and connections. */
    Sources,
}

/** The members of this bundle among [controls] that can take [role], in the bundle's order. */
public fun PlayerBundle.membersFor(role: BundleRole, controls: Map<ControlId, Control>): List<ControlId> =
    members.filter { controls[it]?.can(role) == true }

/**
 * The member of this bundle among [controls] that takes [role]: the one named for it while it can, else the first that
 * can, a speaker or amplifier before a TV for the volume and a TV first for the rest; null when none can.
 */
public fun PlayerBundle.memberFor(role: BundleRole, controls: Map<ControlId, Control>): ControlId? {
    val able = membersFor(role, controls)
    val named = roles[role]?.takeIf { it in able }
    val isTvFirst = role != BundleRole.Volume
    return named ?: able.sortedBy { controls.getValue(it).isTv != isTvFirst }.firstOrNull()
}

private fun Control.can(role: BundleRole): Boolean =
    when (role) {
        BundleRole.Volume -> capabilities.canSetVolume || capabilities.canStepVolume || capabilities.canMute
        BundleRole.Power -> capabilities.canSwitch
        BundleRole.Sources -> capabilities.canSelectSource
    }

/** A TV: a player its integration calls one, or one whose keys can be pressed. */
internal val Control.isTv: Boolean get() = kind == ControlKind.Tv || remote != null
