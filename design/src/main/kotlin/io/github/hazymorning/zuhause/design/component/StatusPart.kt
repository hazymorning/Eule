package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Immutable

/**
 * One part of the status line (screens 1.3), with the names of what it counts; a part with one name
 * names it, a part with several counts them. Parts 1 to 4 warn.
 */
@Immutable
public sealed interface StatusPart {
    /** Moisture detectors that detect water. */
    public data class Water(val detectors: List<String>) : StatusPart

    /** Smoke detectors that detect smoke. */
    public data class Smoke(val detectors: List<String>) : StatusPart

    /** Gas or carbon monoxide detectors that detect it. */
    public data class Gas(val detectors: List<String>) : StatusPart

    public data class Jammed(val locks: List<String>) : StatusPart

    public data class Unlocked(val locks: List<String>) : StatusPart

    /** Doors (door and garage detectors, open garage doors and gates) and windows that are open. */
    public data class Open(val doors: List<String>, val windows: List<String>) : StatusPart

    /** Light cards that are on, a light group counted once. */
    public data class LightsOn(val count: Int) : StatusPart
}

/** The part's place in the order of priority. */
internal val StatusPart.rank: Int get() = priority.indexOf(this::class)

private val priority =
    listOf(
        StatusPart.Water::class,
        StatusPart.Smoke::class,
        StatusPart.Gas::class,
        StatusPart.Jammed::class,
        StatusPart.Unlocked::class,
        StatusPart.Open::class,
        StatusPart.LightsOn::class,
    )

internal val StatusPart.isWarning: Boolean
    get() = this is StatusPart.Water || this is StatusPart.Smoke || this is StatusPart.Gas || this is StatusPart.Jammed
