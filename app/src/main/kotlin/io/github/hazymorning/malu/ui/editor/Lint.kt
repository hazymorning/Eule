package io.github.hazymorning.malu.ui.editor

import androidx.compose.ui.text.TextRange
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Catalog
import io.github.hazymorning.malu.ha.EntityIdPattern
import io.github.hazymorning.malu.ha.HaJson
import kotlinx.serialization.json.JsonObject

enum class Severity { ERROR, WARNING }

enum class Issue {
    PLACEHOLDER_OPEN, PLACEHOLDER_SHAPE, UNKNOWN_ENTITY, UNKNOWN_ATTRIBUTE, ENTITY_SHAPE, ACTION_SHAPE, UNKNOWN_ACTION,
    PARAMS_JSON, PARAMS_OBJECT, TAG_UNCLOSED, TAG_UNEXPECTED, BRACE_UNCLOSED, BRACE_UNEXPECTED, COMMENT_OPEN,
    PLACEHOLDER_IN_STYLE, SCRIPT_ERROR, PAGE_PROBLEM,
}

/** A problem of a draft: lint marks its [range], a script error in the preview names its [line], anything else neither. */
data class Diagnostic(
    val severity: Severity,
    val issue: Issue,
    val argument: String = "",
    val range: TextRange? = null,
    val line: Int? = null,
)

class Checked(val text: String, val problems: List<Diagnostic>)

object Lint {
    private val placeholder = Regex("""\{\{(.*?)\}\}""")
    private val expression = Regex("""^[a-z0-9_]+\.[a-z0-9_]+(\.[^\s.{}]+)*$""")
    private val attribute = Regex("""([a-zA-Z_:][-a-zA-Z0-9_:.]*)\s*=\s*("([^"]*)"|'([^']*)')""")
    private val haEntityCall = Regex("""\bha\.(state|attr|entity|on)\(\s*(["'])([^"']*)\2""")
    private val haActionCall = Regex("""\bha\.call\(\s*(["'])([^"']*)\1""")
    private val tag = Regex("""<(/?)([a-zA-Z][a-zA-Z0-9-]*)\b[^>]*?(/?)>""")

    /** Comments, an unclosed one running to the end, and style and script elements, whose text is no markup. */
    private val notMarkup = Regex("""<!--.*?(?:-->|\z)|<(script|style)(?=[\s/>])[^>]*>(?<text>.*?)</\1\s*>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    fun check(kind: BlockKind, text: String, catalog: Catalog?): List<Diagnostic> = when (kind) {
        BlockKind.MODULE -> module(text, catalog)
        BlockKind.STYLE -> style(text)
        BlockKind.SCRIPT -> script(text, catalog)
    }.sortedBy { it.range?.start }

    private fun module(text: String, catalog: Catalog?): List<Diagnostic> {
        val found = mutableListOf<Diagnostic>()
        val hidden = notMarkup.findAll(text).toList()
        val comments = hidden.filter { it.value.startsWith("<!--") }
        val commented = { at: Int -> comments.any { at in it.range } }
        placeholders(text, catalog, commented, found)
        for (match in attribute.findAll(text)) {
            if (commented(match.range.first)) continue
            val name = match.groupValues[1].lowercase()
            val valueGroup = match.groups[3] ?: match.groups[4] ?: continue
            val value = valueGroup.value
            val start = valueGroup.range.first
            val end = valueGroup.range.last + 1
            when (name) {
                "data-entity" -> if (!value.contains("{{")) entity(value.trim(), start, end, catalog, found)
                "data-action" -> if (!value.contains("{{")) {
                    val trimmed = value.trim()
                    when {
                        !EntityIdPattern.matches(trimmed) -> found += errorAt(start, end, Issue.ACTION_SHAPE, trimmed)
                        catalog != null && catalog.actions.isNotEmpty() && catalog.action(trimmed) == null ->
                            found += errorAt(start, end, Issue.UNKNOWN_ACTION, trimmed)
                    }
                }
                "data-params" -> params(value, start, end, found)
            }
        }
        tags(text, hidden.map { it.groups["text"]?.range ?: it.range }, found)
        val unclosed = comments.lastOrNull()?.takeUnless { it.value.endsWith("-->") }
        if (unclosed != null) found += errorAt(unclosed.range.first, unclosed.range.first + 4, Issue.COMMENT_OPEN)
        return found
    }

    private fun placeholders(text: String, catalog: Catalog?, commented: (Int) -> Boolean, found: MutableList<Diagnostic>) {
        var from = 0
        while (true) {
            val open = text.indexOf("{{", from)
            if (open < 0) break
            if (commented(open)) {
                from = open + 2
                continue
            }
            val close = text.indexOf("}}", open + 2)
            val nextOpen = text.indexOf("{{", open + 2)
            if (close < 0 || (nextOpen in 0 until close)) {
                found += errorAt(open, open + 2, Issue.PLACEHOLDER_OPEN)
                from = open + 2
                continue
            }
            val inner = text.substring(open + 2, close).trim()
            val end = close + 2
            if (!expression.matches(inner)) {
                found += errorAt(open, end, Issue.PLACEHOLDER_SHAPE, inner)
            } else {
                val parts = inner.split('.')
                val id = "${parts[0]}.${parts[1]}"
                val known = catalog?.takeIf { it.entities.isNotEmpty() }
                when {
                    !EntityIdPattern.matches(id) -> found += errorAt(open, end, Issue.ENTITY_SHAPE, id)
                    known == null -> Unit
                    known.entity(id) == null -> found += errorAt(open, end, Issue.UNKNOWN_ENTITY, id)
                    parts.size > 2 && !known.entity(id)!!.attributes.containsKey(parts[2]) ->
                        found += warningAt(open, end, Issue.UNKNOWN_ATTRIBUTE, "$id|${parts[2]}")
                }
            }
            from = end
        }
    }

    private fun entity(id: String, start: Int, end: Int, catalog: Catalog?, found: MutableList<Diagnostic>) {
        when {
            !EntityIdPattern.matches(id) -> found += errorAt(start, end, Issue.ENTITY_SHAPE, id)
            catalog != null && catalog.entities.isNotEmpty() && catalog.entity(id) == null ->
                found += errorAt(start, end, Issue.UNKNOWN_ENTITY, id)
        }
    }

    private fun params(value: String, start: Int, end: Int, found: MutableList<Diagnostic>) {
        if (value.isBlank()) return
        val probe = placeholder.replace(value.replace("\$value", "0"), "0")
        val parsed = try {
            HaJson.parseToJsonElement(probe)
        } catch (e: Exception) {
            found += errorAt(start, end, Issue.PARAMS_JSON, e.message?.substringBefore('\n').orEmpty())
            return
        }
        if (parsed !is JsonObject) found += errorAt(start, end, Issue.PARAMS_OBJECT)
    }

    private fun tags(text: String, hidden: List<IntRange>, found: MutableList<Diagnostic>) {
        val open = ArrayDeque<Pair<String, Int>>()
        for (match in tag.findAll(text)) {
            if (hidden.any { match.range.first in it }) continue
            val name = match.groupValues[2].lowercase()
            val closing = match.groupValues[1] == "/"
            val selfClosing = match.groupValues[3] == "/"
            if (name in Syntax.voidElements || selfClosing) continue
            if (!closing) {
                open.addLast(name to match.range.first)
                continue
            }
            val index = open.indexOfLast { it.first == name }
            if (index < 0) {
                found += warningAt(match.range.first, match.range.last + 1, Issue.TAG_UNEXPECTED, name)
                continue
            }
            while (open.size > index + 1) {
                val (unclosed, at) = open.removeLast()
                found += warningAt(at, at + unclosed.length + 1, Issue.TAG_UNCLOSED, unclosed)
            }
            open.removeLast()
        }
        for ((unclosed, at) in open) {
            found += warningAt(at, at + unclosed.length + 1, Issue.TAG_UNCLOSED, unclosed)
        }
    }

    private fun style(text: String): List<Diagnostic> {
        val found = mutableListOf<Diagnostic>()
        braces(text, found, script = false)
        val firstPlaceholder = text.indexOf("{{")
        if (firstPlaceholder >= 0 && text.indexOf("}}", firstPlaceholder) > 0) {
            found += warningAt(firstPlaceholder, firstPlaceholder + 2, Issue.PLACEHOLDER_IN_STYLE)
        }
        return found
    }

    private fun script(text: String, catalog: Catalog?): List<Diagnostic> {
        val found = mutableListOf<Diagnostic>()
        braces(text, found, script = true)
        val known = catalog?.takeIf { it.entities.isNotEmpty() }
        if (known != null) {
            for (match in haEntityCall.findAll(text)) {
                val id = match.groupValues[3]
                if (id == "*" && match.groupValues[1] == "on") continue
                val group = match.groups[3] ?: continue
                if (!EntityIdPattern.matches(id) || known.entity(id) == null) {
                    found += warningAt(group.range.first, group.range.last + 1, Issue.UNKNOWN_ENTITY, id)
                }
            }
        }
        if (catalog != null && catalog.actions.isNotEmpty()) {
            for (match in haActionCall.findAll(text)) {
                val id = match.groupValues[2]
                val group = match.groups[2] ?: continue
                if (catalog.action(id) == null) {
                    found += errorAt(group.range.first, group.range.last + 1, Issue.UNKNOWN_ACTION, id)
                }
            }
        }
        return found
    }

    private fun braces(text: String, found: MutableList<Diagnostic>, script: Boolean) {
        val open = ArrayDeque<Int>()
        var i = 0
        while (i < text.length) {
            val quote = Syntax.quoteAt(text, i, script)
            if (quote != null) {
                if (quote.kind == Quote.Kind.OPEN_COMMENT) {
                    found += errorAt(i, i + 2, Issue.COMMENT_OPEN)
                    return
                }
                i = quote.end
                continue
            }
            when (val c = text[i]) {
                '{', '(', '[' -> open.addLast(i)
                '}', ')', ']' -> {
                    val opener = when (c) {
                        '}' -> '{'
                        ')' -> '('
                        else -> '['
                    }
                    if (open.isNotEmpty() && text[open.last()] == opener) open.removeLast() else found += errorAt(i, i + 1, Issue.BRACE_UNEXPECTED, c.toString())
                }
            }
            i++
        }
        for (at in open) found += errorAt(at, at + 1, Issue.BRACE_UNCLOSED, text[at].toString())
    }

    private fun errorAt(start: Int, end: Int, issue: Issue, argument: String = "") = Diagnostic(Severity.ERROR, issue, argument, TextRange(start, end))

    private fun warningAt(start: Int, end: Int, issue: Issue, argument: String = "") = Diagnostic(Severity.WARNING, issue, argument, TextRange(start, end))
}
