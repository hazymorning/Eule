package io.github.hazymorning.zuhause.layout

/** Folded words that point to one room, with the [stems] that also match as the start of a longer word. */
internal class WordSet(val exact: Set<String>, val stems: Set<String>) {
    /** [EXACT] when [token] is a word or a stem, [STEM] when it starts with a stem and is longer, else 0. */
    fun score(token: String): Int =
        when {
            token in exact || token in stems -> EXACT
            stems.any { token.length > it.length && token.startsWith(it) } -> STEM
            else -> 0
        }

    fun matches(name: String): Boolean = tokens(name).any { score(it.text) > 0 }

    fun contains(word: String): Boolean = word in exact || word in stems

    companion object {
        const val EXACT = 2
        const val STEM = 1
        val None = WordSet(emptySet(), emptySet())
    }
}
