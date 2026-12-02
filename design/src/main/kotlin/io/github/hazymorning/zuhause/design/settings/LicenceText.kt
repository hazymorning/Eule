package io.github.hazymorning.zuhause.design.settings

/**
 * A licence's text as paragraphs that wrap on the phone. A licence file is wrapped for a terminal, so the lines of a
 * paragraph join, a short line in capitals heads a paragraph of its own, and rules of dashes go.
 */
public fun licenceParagraphs(text: String): List<String> {
    val lines = text.lines().map { it.trim() }.filter { line -> line.isEmpty() || line.any { it != '-' && it != '=' } }
    val paragraphs = mutableListOf(mutableListOf<String>())
    for (line in lines) {
        when {
            line.isEmpty() -> paragraphs.add(mutableListOf())
            paragraphs.last().lastOrNull()?.isHeading == true -> paragraphs.add(mutableListOf(line))
            else -> paragraphs.last().add(line)
        }
    }
    return paragraphs.filter { it.isNotEmpty() }.map { it.joinToString(" ") }
}

// "PREAMBLE", "PERMISSION & CONDITIONS": capitals only, short, and no sentence that goes on.
private val String.isHeading: Boolean
    get() = length <= HEADING_LENGTH && none { it.isLowerCase() } && last() !in SENTENCE_GOES_ON

private const val HEADING_LENGTH = 40
private const val SENTENCE_GOES_ON = ".,;:"
