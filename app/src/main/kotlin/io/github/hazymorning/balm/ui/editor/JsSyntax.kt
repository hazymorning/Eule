package io.github.hazymorning.balm.ui.editor

/** Tells a JavaScript regular expression literal apart from a division, so that its brackets and quotes are skipped. */
internal object JsSyntax {
    private val operators = "(,=:[!&|?{};+-*%<>~^".toSet()
    private val keywords = setOf("return", "typeof", "case", "do", "else", "in", "of", "new", "delete", "void", "throw", "instanceof", "yield", "await")

    /** Whether the slash at [at] opens a regular expression: where a value is expected, a slash cannot divide. */
    fun regexAt(text: String, at: Int, from: Int = 0): Boolean {
        var j = at - 1
        while (j >= from && text[j].isWhitespace()) j--
        if (j < from) return true
        val before = text[j]
        if (before in operators) return true
        if (!before.isLetter() && before != '_' && before != '$') return false
        var k = j
        while (k >= from && (text[k].isLetterOrDigit() || text[k] == '_' || text[k] == '$')) k--
        return text.substring(k + 1, j + 1) in keywords
    }

    /** Where the regular expression starting at [start] ends, after its flags. A slash inside a class does not end it. */
    fun regexEnd(text: String, start: Int, to: Int = text.length): Int {
        var j = start + 1
        var inClass = false
        while (j < to) {
            when (text[j]) {
                '\\' -> j++
                '\n' -> return j
                '[' -> inClass = true
                ']' -> inClass = false
                '/' -> if (!inClass) {
                    j++
                    while (j < to && text[j].isLetter()) j++
                    return j
                }
            }
            j++
        }
        return to
    }
}
