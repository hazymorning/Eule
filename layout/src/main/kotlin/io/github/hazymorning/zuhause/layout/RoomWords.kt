package io.github.hazymorning.zuhause.layout

import java.text.Normalizer
import java.util.Locale

private val camelCase = Regex("(?<=\\p{Ll})(?=\\p{Lu})")
private val nonLetters = Regex("[^\\p{L}]+")
private val combiningMarks = Regex("\\p{M}+")
private val umlauts = Regex("[ßäöü]")
private val spelledOut = mapOf("ß" to "ss", "ä" to "ae", "ö" to "oe", "ü" to "ue")

/** A name's words: casefolded, umlauts spelled out, marks stripped, split at non-letters and camelCase. */
internal fun foldedWords(name: String): List<String> {
    val lower = name.replace(camelCase, " ").lowercase(Locale.ROOT)
    val folded = umlauts.replace(lower) { spelledOut.getValue(it.value) }
    return Normalizer
        .normalize(folded, Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .split(nonLetters)
        .filter { it.isNotEmpty() }
}

/** A word list entry ("Gäste-WC") as the one word it stands for ("gaestewc"). */
internal fun folded(entry: String): String = foldedWords(entry).joinToString("")

internal fun nameWords(name: String): List<NameWord> {
    val words = foldedWords(name)
    return words.mapIndexed { position, word -> NameWord(word, position) } +
        words.zipWithNext { a, b -> a + b }.mapIndexed { position, pair -> NameWord(pair, position) }
}

internal val RoomWord.wordSet: WordSet
    get() = WordSet(exact = words.mapTo(mutableSetOf(), ::folded), stems = stems.mapTo(mutableSetOf(), ::folded))

/**
 * A server room's room words: its folded name as one word, its aliases, and the words and stems of every class with a
 * word or stem equal to one of those.
 */
internal fun roomWordsOf(name: String, aliases: List<String>, classes: List<RoomWord>): WordSet {
    val own = (listOf(name) + aliases).map(::folded).filterTo(mutableSetOf()) { it.isNotEmpty() }
    val matching = classes.map { it.wordSet }.filter { set -> own.any(set::contains) }
    return WordSet(exact = own + matching.flatMap { it.exact }, stems = matching.flatMapTo(mutableSetOf()) { it.stems })
}

/** A created room's words; those that are a class's stem match as stems. */
internal fun createdWords(words: List<String>, classes: List<RoomWord>): WordSet {
    val own = words.map(::folded).filterTo(mutableSetOf()) { it.isNotEmpty() }
    return WordSet(exact = own, stems = own.intersect(classes.flatMap { it.wordSet.stems }.toSet()))
}

/** The first class, in lexicon order, whose words or stems match one of [names], tried in order. */
internal fun List<RoomWord>.firstClass(names: List<String>): RoomWord? =
    names.firstNotNullOfOrNull { name -> firstOrNull { it.wordSet.matches(name) } }

/** Whether a room of these [names] lies outdoors, as a garden does: by the first class they match. */
public fun List<RoomWord>.isOutdoors(names: List<String>): Boolean = firstClass(names)?.isOutdoors == true

/**
 * The room whose words match one of [names], tried in order: the best score, then the leftmost word, then the room
 * that comes first in [rooms].
 */
internal fun <R> bestRoom(names: List<String>, rooms: List<Pair<R, WordSet>>): R? =
    names.firstNotNullOfOrNull { name ->
        val parts = nameWords(name)
        val scored =
            rooms.flatMap { (room, words) ->
                parts.map { part -> Triple(first = room, second = words.score(part.text), third = part.position) }
            }
        scored.filter { it.second > 0 }.minWithOrNull(bestMatch)?.first
    }

private val bestMatch = compareBy<Triple<*, Int, Int>> { -it.second }.thenBy { it.third }

private val nameParts = Regex("""[^\s_\-–—,.:;/|()\[\]]+""")

/** [name] without the room's words where they lead or end it, together with the separators next to them. */
internal fun trimmed(name: String, words: WordSet): String {
    val parts = nameParts.findAll(name).toList()

    // Folding drops digits, so a run with a number in it ("Bad 1") is never a room word.
    fun isRoomWord(run: List<MatchResult>) =
        run.none { part -> part.value.any(Char::isDigit) } && words.contains(folded(run.joinToString(" ") { it.value }))

    fun lengthOf(run: (Int) -> List<MatchResult>, size: Int) =
        (size.coerceAtMost(MAX_TRIMMED_WORDS) downTo 1).firstOrNull { isRoomWord(run(it)) } ?: 0
    val lead = lengthOf(parts::take, parts.size)
    val rest = parts.drop(lead)
    val kept = rest.dropLast(lengthOf(rest::takeLast, rest.size))
    if (kept.isEmpty()) return ""
    val trimmed = name.substring(startIndex = kept.first().range.first, endIndex = kept.last().range.last + 1)
    return if (lead > 0) trimmed.replaceFirstChar { it.titlecase(Locale.ROOT) } else trimmed
}

// Room words run to three words at most ("Gäste WC", "Master Bed Room").
private const val MAX_TRIMMED_WORDS = 3
