package io.github.hazymorning.zuhause.card

import java.util.Locale

/**
 * [name] as a sheet's head shows it over [room], which stands under it: where it starts with the room's name as a word
 * of its own and more words follow, without it, its first letter then upper case, so that "Wohnzimmer Deckenlampe" in
 * the Wohnzimmer reads "Deckenlampe". A name that is the room's alone, that runs on in one word ("Wohnzimmerlampe") or
 * after which only a number follows stays whole, as a name always is where it is typed or read out.
 */
fun nameInRoom(name: String, room: String?, locale: Locale): String {
    val prefix = room?.trim().orEmpty()
    if (prefix.isEmpty() || !name.startsWith(prefix, ignoreCase = true)) return name
    val rest = name.substring(prefix.length)
    if (rest.firstOrNull()?.let(::isSeparator) != true) return name
    val words = rest.trimStart(::isSeparator)
    if (words.none(Char::isLetter)) return name
    return words.replaceFirstChar { it.titlecase(locale) }
}

// What parts a room's name from the rest of a device's name: a space, a dash, a colon and the like.
private fun isSeparator(char: Char): Boolean = char.isWhitespace() || char in SEPARATORS

private const val SEPARATORS = "-–—:_/|·,"
