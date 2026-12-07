package io.github.hazymorning.zuhause.feature.now

import java.time.Instant
import kotlin.math.abs

/**
 * [entries] with those alike as one where two or more are, such as open windows or low batteries: each kind as one
 * group in the place of its first, which tells how many and where, the newest first.
 */
internal fun groupAlike(entries: List<NowEntry>): List<NowEntry> {
    val alike = entries.filter { it.alike != null }.groupBy { it.alike }
    return entries.mapNotNull { entry ->
        val members = entry.alike?.let { alike[it] }
        when {
            members == null || members.size < 2 -> entry
            members.first() === entry -> group(checkNotNull(entry.alike), members)
            else -> null
        }
    }
}

/**
 * [entries] in the order they matter at [now]: the critical first, then the nearest in time, gone or due, then the
 * latest received; one without a time last.
 */
internal fun sortEntries(entries: List<NowEntry>, now: Instant): List<NowEntry> =
    entries.sortedWith(
        compareByDescending<NowEntry> { it.severity == Severity.Critical }
            .thenBy { it.distanceFrom(now) }
            .thenByDescending { it.order }
            .thenBy { it.key },
    )

/** Up to four [names], and how many more there are: "Bad, Küche, Flur, Büro +2". */
internal fun nameList(names: List<String>): String =
    if (names.size > LISTED) {
        names.take(LISTED).joinToString(", ") + " +${names.size - LISTED}"
    } else {
        names.joinToString(", ")
    }

/**
 * [markdown] as plain text, as a notification reads in a line: its pictures left out, its links by their words, its
 * tags, emphasis, headings, quotes and bullets taken away. Each pattern stops at the next opening bracket, so a long
 * text without closing ones takes linear time.
 */
internal fun plainText(markdown: String): String =
    markdown
        .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("""!\[[^\[\]]*\]\([^()]*\)"""), "")
        .replace(Regex("""\[([^\[\]]*)\]\([^()]*\)"""), "\$1")
        .replace(Regex("""</?[a-z][^<>]*>""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""(\*\*|__|~~|`)(.+?)\1"""), "\$2")
        .replace(Regex("""^ {0,3}(#{1,6} +|> ?|[-*+] +)""", RegexOption.MULTILINE), "")
        .replace(Regex("""\n{3,}"""), "\n\n")
        .trim()

private fun group(alike: Alike, members: List<NowEntry>): NowEntry {
    val newest = members.sortedByDescending { it.at ?: Instant.MIN }
    val first = newest.first()
    return NowEntry(
        key = "group:${alike.name.lowercase()}",
        topic = first.topic,
        subject = Subject.Group(alike, members.size, newest.map { it.place ?: it.subject.name.orEmpty() }.distinct()),
        severity = first.severity,
        at = first.at,
        members = newest,
    )
}

// How far from [now] the entry is: since it happened, or until it is due; one without a time is farthest.
private fun NowEntry.distanceFrom(now: Instant): Long {
    val at = at ?: return Long.MAX_VALUE
    val millis = at.toEpochMilli() - now.toEpochMilli()
    return if (isPast) -millis else abs(millis)
}

// The name an entry goes by where it is in no room.
private val Subject.name: String?
    get() =
        when (this) {
            is Subject.Battery -> name
            is Subject.Alarm -> name
            is Subject.Open -> name
            else -> null
        }

// The names a list tells before it counts the rest.
private const val LISTED = 4
