package io.github.hazymorning.malu.ui.editor

import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Catalog
import io.github.hazymorning.malu.ha.EntityIdPattern

data class Suggestion(val insert: String, val label: String, val detail: String?, val start: Int, val end: Int)

/** Code that is awkward to type on a phone; the caret lands between [before] and [after]. */
data class Symbol(val before: String, val after: String = "") {
    val text: String get() = before + after
}

object Completion {
    private const val LIMIT = 40
    private val actionContext = listOf(
        Regex("""data-action\s*=\s*["']\s*$"""),
        Regex("""\bha\.call\(\s*["']$"""),
    )
    private val entityContext = listOf(
        Regex("""\{\{\s*$"""),
        Regex("""data-entity\s*=\s*["']\s*$"""),
        Regex("""\bha\.(state|attr|entity|on)\(\s*(\[\s*)?(["'][^"']*["']\s*,\s*)*["']$"""),
    )
    private val attributeContext = Regex("""\bha\.attr\(\s*["']([a-z_][a-z0-9_]*\.[a-z0-9_]+)["']\s*,\s*["']$""")
    private val paramsContext = Regex("""data-params\s*=\s*'[^']*"$""")
    private val tagAction = Regex("""data-action\s*=\s*["']([a-z_][a-z0-9_]*\.[a-z0-9_]+)["']""")

    private const val LONGEST_NAME = 64
    private val plainName = Regex("""[\p{L}\p{N}_-]+(?: [\p{L}\p{N}_-]+)*""")

    private fun plain(name: String) = name.length <= LONGEST_NAME && plainName.matches(name)

    fun suggest(kind: BlockKind, text: String, cursor: Int, catalog: Catalog?): List<Suggestion> {
        if (catalog == null || cursor > text.length) return emptyList()
        var start = cursor
        while (start > 0 && isWordChar(text[start - 1])) start--
        var end = cursor
        while (end < text.length && isWordChar(text[end])) end++
        val token = text.substring(start, cursor)
        val before = text.substring((start - 120).coerceAtLeast(0), start)

        if (actionContext.any { it.containsMatchIn(before) }) return actions(catalog, token, start, end)
        attributeContext.find(before)?.let { match ->
            val entity = catalog.entity(match.groupValues[1]) ?: return emptyList()
            return entity.attributes.keys.filter { it.startsWith(token) && plain(it) }.sorted().take(LIMIT)
                .map { Suggestion(it, it, null, start, end) }
        }
        if (kind == BlockKind.MODULE && paramsContext.containsMatchIn(before)) {
            val tagStart = text.lastIndexOf('<', start)
            val action = if (tagStart >= 0) tagAction.find(text.substring(tagStart, text.indexOf('>', start).let { if (it < 0) text.length else it }))
            else null
            val fields = action?.groupValues?.get(1)?.let { id -> catalog.actions.firstOrNull { it.id == id }?.fields }.orEmpty()
            return fields.filter { it.startsWith(token) && plain(it) }.take(LIMIT).map { Suggestion(it, it, null, start, end) }
        }
        val inEntityContext = entityContext.any { it.containsMatchIn(before) }
        val parts = token.split('.')
        if (parts.size >= 3 && (inEntityContext || kind == BlockKind.MODULE)) {
            val entity = catalog.entity("${parts[0]}.${parts[1]}") ?: return emptyList()
            val prefix = parts.drop(2).joinToString(".")
            return entity.attributes.keys.filter { it.startsWith(prefix) && plain(it) }.sorted().take(LIMIT).map { name ->
                Suggestion("${entity.entityId}.$name", name, entity.attribute(name), start, end)
            }
        }
        val looksLikeEntity = parts.size == 2 && parts[0] in catalog.domains
        if (!inEntityContext && !(looksLikeEntity && kind != BlockKind.STYLE)) return emptyList()
        return entities(catalog, token, start, end)
    }

    private fun entities(catalog: Catalog, token: String, start: Int, end: Int): List<Suggestion> {
        val query = token.lowercase()
        val scored = catalog.entities.mapNotNull { entity ->
            val id = entity.entityId
            if (!EntityIdPattern.matches(id)) return@mapNotNull null
            val name = entity.friendlyName.lowercase()
            val score = when {
                query.isEmpty() -> 2
                id.startsWith(query) -> 0
                id.substringAfter('.').startsWith(query) || name.startsWith(query) -> 1
                id.contains(query) || name.contains(query) -> 2
                else -> return@mapNotNull null
            }
            score to entity
        }
        return scored.sortedWith(compareBy({ it.first }, { it.second.entityId })).take(LIMIT).map { (_, entity) ->
            val detail = if (entity.state.isEmpty()) entity.friendlyName else "${entity.friendlyName} · ${entity.state}"
            Suggestion(entity.entityId, entity.entityId, detail, start, end)
        }
    }

    private fun actions(catalog: Catalog, token: String, start: Int, end: Int): List<Suggestion> {
        val query = token.lowercase()
        return catalog.actions.asSequence()
            .filter { EntityIdPattern.matches(it.id) }
            .filter { query.isEmpty() || it.id.startsWith(query) || it.id.substringAfter('.').startsWith(query) || it.id.contains(query) }
            .sortedBy { if (it.id.startsWith(query)) 0 else 1 }
            .take(LIMIT)
            .map { Suggestion(it.id, it.id, it.name, start, end) }
            .toList()
    }

    private fun isWordChar(c: Char) = c.isLetterOrDigit() || c == '_' || c == '.'

    /** Offered while there is nothing to complete. */
    fun symbols(kind: BlockKind): List<Symbol> = when (kind) {
        BlockKind.MODULE -> listOf(
            Symbol("{{ ", " }}"), Symbol("<"), Symbol(">"), Symbol("/"), Symbol("="), Symbol("\""), Symbol("'"),
            Symbol("data-entity=\"", "\""), Symbol("data-action=\"", "\""), Symbol("data-params='{", "}'"),
        )
        BlockKind.STYLE -> listOf(
            Symbol("{"), Symbol("}"), Symbol(":"), Symbol(";"), Symbol("."), Symbol("#"), Symbol("-"), Symbol("[data-state=\"on\"]"),
            Symbol("var(--", ")"),
        )
        BlockKind.SCRIPT -> listOf(
            Symbol("("), Symbol(")"), Symbol("{"), Symbol("}"), Symbol("["), Symbol("]"), Symbol("=>"), Symbol("\""), Symbol(";"),
            Symbol("ha.state(\"", "\")"), Symbol("ha.call(\"", "\")"),
        )
    }
}
