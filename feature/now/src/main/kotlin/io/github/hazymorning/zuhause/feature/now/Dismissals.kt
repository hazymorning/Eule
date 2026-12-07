package io.github.hazymorning.zuhause.feature.now

import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant

/**
 * What the user dismissed on this phone, by the key of each entry: the entry as it was then ([NowEntry.signature]), so
 * that it shows again once it changes. The oldest dismissal comes first.
 */
@Serializable
internal data class Dismissed(val signatures: Map<String, String> = emptyMap())

/** The entries that show, and what stays dismissed with them ([shownEntries]). */
internal class Shown(val entries: List<NowEntry>, val dismissed: Map<String, String>)

/**
 * Which of [entries] show: none on its way away on Home Assistant ([pending]), and none dismissed on this phone as it
 * is now; each that the user can dismiss here comes with its signature. A dismissal goes as the entry changes, and as
 * one of the [known] entries is seen away, such as a battery that is not low any more. At most [KEPT] stay: those whose
 * entries are not around now go first, the oldest first.
 */
internal fun shownEntries(
    entries: List<NowEntry>,
    known: Set<String>,
    dismissed: Map<String, String>,
    pending: Set<String>,
): Shown {
    val present = entries.mapTo(mutableSetOf()) { it.key }
    val kept = LinkedHashMap(dismissed)
    val shown =
        entries.mapNotNull { entry ->
            val ack = entry.ack
            when {
                entry.key in pending -> null
                entry.server != null || ack == null -> entry
                else -> {
                    val signature = if (entry.isOnce) ack else "$ack\u0000${entry.at?.toEpochMilli()}"
                    if (kept[entry.key] == signature) {
                        null
                    } else {
                        kept.remove(entry.key)
                        entry.copy(signature = signature)
                    }
                }
            }
        }
    known.filterNot { it in present }.forEach(kept::remove)
    val excess = kept.size - KEPT
    if (excess > 0) {
        val order = kept.keys.filter { it !in present } + kept.keys.filter { it in present }
        order.take(excess).forEach(kept::remove)
    }
    return Shown(shown, kept)
}

/** [dismissed] with [entries] dismissed as they are now, each member of a group, the newest last. */
internal fun dismissing(entries: List<NowEntry>, dismissed: Map<String, String>): Map<String, String> {
    val kept = LinkedHashMap(dismissed)
    for (entry in entries.flatMap { it.standsFor }) {
        val signature = entry.signature ?: continue
        kept.remove(entry.key)
        kept[entry.key] = signature
    }
    return kept
}

/**
 * The entries that go away on Home Assistant, for everyone: dismissed there while [on] the way, then for a moment
 * longer ([until]), until the home tells they are gone.
 */
internal class Pending(private val on: Map<String, Instant?> = emptyMap()) {
    /** The keys that are on their way at [now]. */
    fun keys(now: Instant): Set<String> = on.filterValues { it == null || it > now }.keys

    fun started(key: String): Pending = Pending(on + (key to null))

    fun done(key: String, now: Instant): Pending = Pending(on + (key to now.plus(GRACE)))

    fun failed(key: String): Pending = Pending(on - key)

    /** When the next one that is done shows again, if Home Assistant has not taken it away by then. */
    fun until(now: Instant): Instant? = on.values.filterNotNull().filter { it > now }.minOrNull()
}

// The dismissals a phone keeps at most.
private const val KEPT = 64

// How long an entry dismissed on Home Assistant stays away for the home to tell it is gone.
private val GRACE = Duration.ofSeconds(10)
