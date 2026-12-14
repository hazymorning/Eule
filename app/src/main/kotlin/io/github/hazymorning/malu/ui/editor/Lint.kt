package io.github.hazymorning.malu.ui.editor

import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Catalog
import io.github.hazymorning.malu.ha.EntityIdPattern
import io.github.hazymorning.malu.ha.HaJson
import kotlinx.serialization.json.JsonObject

enum class Severity { ERROR, WARNING }

/** What is wrong, as a key and its arguments; the screen turns it into text in the user's language. */
enum class Issue {
    PLACEHOLDER_OPEN, PLACEHOLDER_SHAPE, UNKNOWN_ENTITY, UNKNOWN_ATTRIBUTE, ENTITY_SHAPE, ACTION_SHAPE, UNKNOWN_ACTION,
    PARAMS_JSON, PARAMS_OBJECT, TAG_UNCLOSED, TAG_UNEXPECTED, BRACE_UNCLOSED, BRACE_UNEXPECTED, COMMENT_OPEN,
    PLACEHOLDER_IN_STYLE, SCRIPT_ERROR, PAGE_PROBLEM,
}

data class Diagnostic(
    val start: Int,
    val end: Int,
    val severity: Severity,
    val issue: Issue,
    val argument: String = "",
)

object Lint {
    private val placeholder = Regex("""\{\{(.*?)\}\}""")
    private val expression = Regex("""^[a-z0-9_]+\.[a-z0-9_]+(\.[^\s.{}]+)*$""")
    private val attribute = Regex("""([a-zA-Z_:][-a-zA-Z0-9_:.]*)\s*=\s*("([^"]*)"|'([^']*)')""")
    private val voidTags = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "param", "source", "track", "wbr",
    )
    private val haEntityCall = Regex("""\bha\.(state|attr|entity|on)\(\s*(["'])([^"']*)\2""")
    private val haActionCall = Regex("""\bha\.call\(\s*(["'])([^"']*)\1""")
    private val tag = Regex("""<(/?)([a-zA-Z][a-zA-Z0-9-]*)\b[^>]*?(/?)>""")
    private val skipped = Regex("""<!--.*?-->|<(script|style)\b[^>]*>.*?</\1\s*>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    fun check(kind: BlockKind, text: String, catalog: Catalog?): List<Diagnostic> = when (kind) {
        BlockKind.MODULE -> module(text, catalog)
        BlockKind.STYLE -> style(text)
        BlockKind.SCRIPT -> script(text, catalog)
    }.sortedBy { it.start }

    private fun module(text: String, catalog: Catalog?): List<Diagnostic> {
        val found = mutableListOf<Diagnostic>()
        placeholders(text, catalog, found)
        for (match in attribute.findAll(text)) {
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
                        !EntityIdPattern.matches(trimmed) -> found += Diagnostic(start, end, Severity.ERROR, Issue.ACTION_SHAPE, trimmed)
                        catalog != null && catalog.actions.isNotEmpty() && !catalog.hasAction(trimmed) ->
                            found += Diagnostic(start, end, Severity.ERROR, Issue.UNKNOWN_ACTION, trimmed)
                    }
                }
                "data-params" -> params(value, start, end, found)
            }
        }
        tags(text, found)
        openComment(text)?.let { found += Diagnostic(it, it + 4, Severity.ERROR, Issue.COMMENT_OPEN) }
        return found
    }

    private fun openComment(text: String): Int? {
        var start = text.indexOf("<!--")
        while (start >= 0) {
            val end = text.indexOf("-->", start + 4)
            if (end < 0) return start
            start = text.indexOf("<!--", end + 3)
        }
        return null
    }

    private fun placeholders(text: String, catalog: Catalog?, found: MutableList<Diagnostic>) {
        var from = 0
        while (true) {
            val open = text.indexOf("{{", from)
            if (open < 0) break
            val close = text.indexOf("}}", open + 2)
            val nextOpen = text.indexOf("{{", open + 2)
            if (close < 0 || (nextOpen in 0 until close)) {
                found += Diagnostic(open, open + 2, Severity.ERROR, Issue.PLACEHOLDER_OPEN)
                from = open + 2
                continue
            }
            val inner = text.substring(open + 2, close).trim()
            val end = close + 2
            if (!expression.matches(inner)) {
                found += Diagnostic(open, end, Severity.ERROR, Issue.PLACEHOLDER_SHAPE, inner)
            } else {
                val parts = inner.split('.')
                val id = "${parts[0]}.${parts[1]}"
                val known = catalog?.takeIf { it.entities.isNotEmpty() }
                when {
                    !EntityIdPattern.matches(id) -> found += Diagnostic(open, end, Severity.ERROR, Issue.ENTITY_SHAPE, id)
                    known == null -> Unit
                    known.entity(id) == null -> found += Diagnostic(open, end, Severity.ERROR, Issue.UNKNOWN_ENTITY, id)
                    parts.size > 2 && !known.entity(id)!!.attributes.containsKey(parts[2]) ->
                        found += Diagnostic(open, end, Severity.WARNING, Issue.UNKNOWN_ATTRIBUTE, "$id|${parts[2]}")
                }
            }
            from = end
        }
    }

    private fun entity(id: String, start: Int, end: Int, catalog: Catalog?, found: MutableList<Diagnostic>) {
        when {
            !EntityIdPattern.matches(id) -> found += Diagnostic(start, end, Severity.ERROR, Issue.ENTITY_SHAPE, id)
            catalog != null && catalog.entities.isNotEmpty() && catalog.entity(id) == null ->
                found += Diagnostic(start, end, Severity.ERROR, Issue.UNKNOWN_ENTITY, id)
        }
    }

    /** `$value` and placeholders stand for values only known at runtime; a number stands in for both. */
    private fun params(value: String, start: Int, end: Int, found: MutableList<Diagnostic>) {
        if (value.isBlank()) return
        val probe = placeholder.replace(value.replace("\$value", "0"), "0")
        val parsed = try {
            HaJson.parseToJsonElement(probe)
        } catch (e: Exception) {
            found += Diagnostic(start, end, Severity.ERROR, Issue.PARAMS_JSON, e.message?.substringBefore('\n').orEmpty())
            return
        }
        if (parsed !is JsonObject) found += Diagnostic(start, end, Severity.ERROR, Issue.PARAMS_OBJECT)
    }

    private fun tags(text: String, found: MutableList<Diagnostic>) {
        val open = ArrayDeque<Pair<String, Int>>()
        val hidden = skipped.findAll(text).map { it.range }.toList()
        for (match in tag.findAll(text)) {
            if (hidden.any { match.range.first > it.first && match.range.last < it.last }) continue
            val name = match.groupValues[2].lowercase()
            val closing = match.groupValues[1] == "/"
            val selfClosing = match.groupValues[3] == "/"
            if (name in voidTags || selfClosing) continue
            if (!closing) {
                open.addLast(name to match.range.first)
                continue
            }
            val index = open.indexOfLast { it.first == name }
            if (index < 0) {
                found += Diagnostic(match.range.first, match.range.last + 1, Severity.WARNING, Issue.TAG_UNEXPECTED, name)
                continue
            }
            while (open.size > index + 1) {
                val (unclosed, at) = open.removeLast()
                found += Diagnostic(at, at + unclosed.length + 1, Severity.WARNING, Issue.TAG_UNCLOSED, unclosed)
            }
            open.removeLast()
        }
        for ((unclosed, at) in open) {
            found += Diagnostic(at, at + unclosed.length + 1, Severity.WARNING, Issue.TAG_UNCLOSED, unclosed)
        }
    }

    private fun style(text: String): List<Diagnostic> {
        val found = mutableListOf<Diagnostic>()
        braces(text, found, lineComments = false)
        val firstPlaceholder = text.indexOf("{{")
        if (firstPlaceholder >= 0 && text.indexOf("}}", firstPlaceholder) > 0) {
            found += Diagnostic(firstPlaceholder, firstPlaceholder + 2, Severity.WARNING, Issue.PLACEHOLDER_IN_STYLE)
        }
        return found
    }

    private fun script(text: String, catalog: Catalog?): List<Diagnostic> {
        val found = mutableListOf<Diagnostic>()
        braces(text, found, lineComments = true)
        val known = catalog?.takeIf { it.entities.isNotEmpty() }
        if (known != null) {
            for (match in haEntityCall.findAll(text)) {
                val id = match.groupValues[3]
                if (id == "*" && match.groupValues[1] == "on") continue
                val group = match.groups[3] ?: continue
                if (!EntityIdPattern.matches(id) || known.entity(id) == null) {
                    found += Diagnostic(group.range.first, group.range.last + 1, Severity.WARNING, Issue.UNKNOWN_ENTITY, id)
                }
            }
        }
        if (catalog != null && catalog.actions.isNotEmpty()) {
            for (match in haActionCall.findAll(text)) {
                val id = match.groupValues[2]
                val group = match.groups[2] ?: continue
                if (!catalog.hasAction(id)) {
                    found += Diagnostic(group.range.first, group.range.last + 1, Severity.ERROR, Issue.UNKNOWN_ACTION, id)
                }
            }
        }
        return found
    }

    /** Brackets must pair up outside strings, comments, template literals and regular expressions. */
    private fun braces(text: String, found: MutableList<Diagnostic>, lineComments: Boolean) {
        val stack = ArrayDeque<Pair<Char, Int>>()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                text.startsWith("/*", i) -> {
                    val end = text.indexOf("*/", i + 2)
                    if (end < 0) {
                        found += Diagnostic(i, i + 2, Severity.ERROR, Issue.COMMENT_OPEN)
                        return
                    }
                    i = end + 2
                    continue
                }
                lineComments && text.startsWith("//", i) -> {
                    i = text.indexOf('\n', i).let { if (it < 0) text.length else it }
                    continue
                }
                lineComments && c == '/' && JsSyntax.regexAt(text, i) -> {
                    i = JsSyntax.regexEnd(text, i)
                    continue
                }
                c == '"' || c == '\'' || (lineComments && c == '`') -> {
                    var j = i + 1
                    while (j < text.length && text[j] != c) {
                        if (text[j] == '\\') j++
                        if (c != '`' && j < text.length && text[j] == '\n') break
                        j++
                    }
                    i = j + 1
                    continue
                }
                c == '{' || c == '(' || c == '[' -> stack.addLast(c to i)
                c == '}' || c == ')' || c == ']' -> {
                    val expected = when (c) {
                        '}' -> '{'
                        ')' -> '('
                        else -> '['
                    }
                    if (stack.lastOrNull()?.first == expected) {
                        stack.removeLast()
                    } else {
                        found += Diagnostic(i, i + 1, Severity.ERROR, Issue.BRACE_UNEXPECTED, c.toString())
                    }
                }
            }
            i++
        }
        for ((brace, at) in stack) found += Diagnostic(at, at + 1, Severity.ERROR, Issue.BRACE_UNCLOSED, brace.toString())
    }
}
