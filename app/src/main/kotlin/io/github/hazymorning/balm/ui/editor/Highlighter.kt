package io.github.hazymorning.balm.ui.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.ui.theme.Palette

/** What a piece of code is, for coloring. */
enum class Token { TAG, ATTRIBUTE, STRING, NUMBER, COMMENT, PLACEHOLDER, PUNCTUATION, KEYWORD }

data class Span(val start: Int, val end: Int, val token: Token)

/** Colors HTML, CSS and JavaScript with a single pass each; good enough for the small files of a dashboard. */
object Highlighter {
    /**
     * Marks what lies on a soft tone of its own, the placeholders once they are whole. The editor lays that tone under
     * the text, since a span's own background would cover the selection.
     */
    const val GROUND = "ground"

    private val jsKeywords = setOf(
        "async", "await", "break", "case", "catch", "class", "const", "continue", "default", "delete", "do", "else",
        "export", "extends", "false", "finally", "for", "from", "function", "if", "import", "in", "instanceof", "let",
        "new", "null", "of", "return", "static", "switch", "this", "throw", "true", "try", "typeof", "undefined", "var",
        "void", "while", "yield",
    )

    fun spans(kind: BlockKind, text: String): List<Span> = when (kind) {
        BlockKind.MODULE -> html(text)
        BlockKind.STYLE -> css(text, 0, text.length)
        BlockKind.SCRIPT -> js(text, 0, text.length)
    }

    fun annotate(text: String, spans: List<Span>, problems: List<Diagnostic>, palette: Palette): AnnotatedString {
        val builder = AnnotatedString.Builder(text)
        for (span in spans) {
            val start = span.start.coerceIn(0, text.length)
            val end = span.end.coerceIn(0, text.length)
            val style = when (span.token) {
                // Heavier than the text, so that they stand out in its ink as well.
                Token.TAG, Token.KEYWORD -> SpanStyle(color = palette.codeTag, fontWeight = FontWeight.SemiBold)
                Token.ATTRIBUTE -> SpanStyle(color = palette.codeAttribute)
                Token.STRING -> SpanStyle(color = palette.codeString)
                Token.NUMBER -> SpanStyle(color = palette.codeNumber)
                Token.COMMENT -> SpanStyle(color = palette.codeComment, fontStyle = FontStyle.Italic)
                Token.PLACEHOLDER -> SpanStyle(color = palette.codePlaceholder)
                Token.PUNCTUATION -> SpanStyle(color = palette.codePunctuation)
            }
            builder.addStyle(style, start, end)
            // Only a whole placeholder lies on its tone: one still being typed runs on to the end or to the close of the
            // next one, and the tone would lie over all between.
            if (span.token == Token.PLACEHOLDER && whole(text, start, end)) builder.addStringAnnotation(GROUND, "", start, end)
        }
        for (problem in problems) {
            val start = problem.start.coerceIn(0, text.length)
            val end = problem.end.coerceIn(start, text.length).let { if (it == start && start < text.length) start + 1 else it }
            if (end <= start) continue
            val color = if (problem.severity == Severity.ERROR) palette.danger else palette.warning
            builder.addStyle(SpanStyle(textDecoration = TextDecoration.Underline, color = color), start, end)
        }
        return builder.toAnnotatedString()
    }

    private fun html(text: String): List<Span> {
        val spans = mutableListOf<Span>()
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("<!--", i) -> {
                    val end = text.indexOf("-->", i + 4).let { if (it < 0) text.length else it + 3 }
                    spans += Span(i, end, Token.COMMENT)
                    i = end
                }
                text.startsWith("{{", i) -> i = placeholder(text, i, spans)
                text[i] == '<' && i + 1 < text.length && (text[i + 1].isLetter() || text[i + 1] == '/') -> {
                    i = tag(text, i, spans)
                }
                else -> i++
            }
        }
        // Embedded stylesheets and scripts get their own colors.
        Regex("""<(style|script)\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(text).forEach { open ->
            val name = open.groupValues[1].lowercase()
            val start = open.range.last + 1
            val close = text.indexOf("</$name", start, ignoreCase = true).let { if (it < 0) text.length else it }
            spans.removeAll { it.start >= start && it.end <= close && it.token != Token.PLACEHOLDER }
            spans += if (name == "style") css(text, start, close) else js(text, start, close)
        }
        return spans
    }

    private fun tag(text: String, from: Int, spans: MutableList<Span>): Int {
        var i = from + 1
        if (i < text.length && text[i] == '/') i++
        val nameStart = i
        while (i < text.length && (text[i].isLetterOrDigit() || text[i] == '-')) i++
        spans += Span(from, i, Token.TAG)
        if (nameStart == i) return i
        while (i < text.length && text[i] != '>') {
            val c = text[i]
            when {
                c.isWhitespace() -> i++
                c == '/' -> {
                    spans += Span(i, i + 1, Token.TAG)
                    i++
                }
                c == '=' -> {
                    spans += Span(i, i + 1, Token.PUNCTUATION)
                    i++
                }
                c == '"' || c == '\'' -> {
                    val end = text.indexOf(c, i + 1).let { if (it < 0) text.length else it + 1 }
                    spans += Span(i, end, Token.STRING)
                    var j = i
                    while (j < end) {
                        val open = text.indexOf("{{", j)
                        if (open < 0 || open >= end) break
                        j = placeholder(text, open, spans, end)
                    }
                    i = end
                }
                c == '{' && text.startsWith("{{", i) -> i = placeholder(text, i, spans)
                c == '<' -> return i
                else -> {
                    val start = i
                    while (i < text.length && !text[i].isWhitespace() && text[i] != '=' && text[i] != '>' && text[i] != '/') i++
                    spans += Span(start, i, Token.ATTRIBUTE)
                }
            }
        }
        if (i < text.length) {
            spans += Span(i, i + 1, Token.TAG)
            i++
        }
        return i
    }

    /**
     * Whether the placeholder from [start] until [end] is whole: a word such as `ha`, or as the page reads one, `{{` and
     * `}}` with no brace between them.
     */
    private fun whole(text: String, start: Int, end: Int): Boolean {
        if (!text.startsWith("{{", start)) return true
        return end - start >= 4 && text.startsWith("}}", end - 2) && (start + 2 until end - 2).none { text[it] in "{}" }
    }

    private fun placeholder(text: String, from: Int, spans: MutableList<Span>, limit: Int = text.length): Int {
        val close = text.indexOf("}}", from + 2)
        val end = if (close < 0 || close >= limit) limit else close + 2
        spans += Span(from, end, Token.PLACEHOLDER)
        return end
    }

    private fun css(text: String, from: Int, to: Int): List<Span> {
        val spans = mutableListOf<Span>()
        var i = from
        var depth = 0
        while (i < to) {
            val c = text[i]
            when {
                text.startsWith("/*", i) -> {
                    val end = text.indexOf("*/", i + 2).let { if (it < 0 || it >= to) to else it + 2 }
                    spans += Span(i, end, Token.COMMENT)
                    i = end
                }
                c == '"' || c == '\'' -> {
                    val end = text.indexOf(c, i + 1).let { if (it < 0 || it >= to) to else it + 1 }
                    spans += Span(i, end, Token.STRING)
                    i = end
                }
                c == '{' || c == '}' -> {
                    depth += if (c == '{') 1 else -1
                    spans += Span(i, i + 1, Token.PUNCTUATION)
                    i++
                }
                c == '@' -> {
                    val start = i
                    i++
                    while (i < to && (text[i].isLetter() || text[i] == '-')) i++
                    spans += Span(start, i, Token.KEYWORD)
                }
                c == '#' && depth > 0 -> {
                    val start = i
                    i++
                    while (i < to && text[i].isLetterOrDigit()) i++
                    spans += Span(start, i, Token.NUMBER)
                }
                c.isDigit() || (c == '.' && i + 1 < to && text[i + 1].isDigit() && depth > 0) -> {
                    val start = i
                    while (i < to && (text[i].isLetterOrDigit() || text[i] == '.' || text[i] == '%')) i++
                    spans += Span(start, i, Token.NUMBER)
                }
                c.isLetter() || c == '-' || c == '_' -> {
                    val start = i
                    while (i < to && (text[i].isLetterOrDigit() || text[i] == '-' || text[i] == '_')) i++
                    var j = i
                    while (j < to && text[j] == ' ') j++
                    val property = depth > 0 && j < to && text[j] == ':'
                    if (property) spans += Span(start, i, Token.ATTRIBUTE) else if (depth == 0) spans += Span(start, i, Token.TAG)
                }
                c == ':' || c == ';' || c == ',' || c == '(' || c == ')' -> {
                    spans += Span(i, i + 1, Token.PUNCTUATION)
                    i++
                }
                else -> i++
            }
        }
        return spans
    }

    private fun js(text: String, from: Int, to: Int): List<Span> {
        val spans = mutableListOf<Span>()
        var i = from
        while (i < to) {
            val c = text[i]
            when {
                text.startsWith("//", i) -> {
                    val end = text.indexOf('\n', i).let { if (it < 0 || it > to) to else it }
                    spans += Span(i, end, Token.COMMENT)
                    i = end
                }
                text.startsWith("/*", i) -> {
                    val end = text.indexOf("*/", i + 2).let { if (it < 0 || it >= to) to else it + 2 }
                    spans += Span(i, end, Token.COMMENT)
                    i = end
                }
                c == '"' || c == '\'' || c == '`' -> {
                    var j = i + 1
                    while (j < to && text[j] != c) {
                        if (text[j] == '\\') j++
                        if (c != '`' && j < to && text[j] == '\n') break
                        j++
                    }
                    val end = (j + 1).coerceAtMost(to)
                    spans += Span(i, end, Token.STRING)
                    i = end
                }
                c.isDigit() -> {
                    val start = i
                    while (i < to && (text[i].isLetterOrDigit() || text[i] == '.' || text[i] == '_')) i++
                    spans += Span(start, i, Token.NUMBER)
                }
                c.isLetter() || c == '_' || c == '$' -> {
                    val start = i
                    while (i < to && (text[i].isLetterOrDigit() || text[i] == '_' || text[i] == '$')) i++
                    val word = text.substring(start, i)
                    if (word in jsKeywords) spans += Span(start, i, Token.KEYWORD)
                    else if (word == "ha") spans += Span(start, i, Token.PLACEHOLDER)
                }
                c in "{}()[];,.=+-*/<>!?:&|" -> {
                    spans += Span(i, i + 1, Token.PUNCTUATION)
                    i++
                }
                else -> i++
            }
        }
        return spans
    }
}
