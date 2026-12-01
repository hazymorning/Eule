package io.github.hazymorning.zuhause.layout

/** A folded word of a name, or two adjacent words joined, at the position of its first word. */
internal data class NameWord(val text: String, val position: Int)
