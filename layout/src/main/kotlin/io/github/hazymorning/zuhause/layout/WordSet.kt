package io.github.hazymorning.zuhause.layout

/** Folded words that point to one room, with the [stems] that also match as the start of a longer word. */
internal class WordSet(val exact: Set<String>, val stems: Set<String>) {
    /** [EXACT] when [word] is a word or a stem, [STEM] when it starts with a stem and is longer, else 0. */
    fun score(word: String): Int =
        when {
            word in exact || word in stems -> EXACT
            stems.any { word.length > it.length && word.startsWith(it) } -> STEM
            else -> 0
        }

    fun matches(name: String): Boolean = nameWords(name).any { score(it.text) > 0 }

    fun contains(word: String): Boolean = word in exact || word in stems

    companion object {
        const val EXACT = 2
        const val STEM = 1
        val None = WordSet(emptySet(), emptySet())
    }
}
