package io.github.hazymorning.malu.content

import android.content.Context
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.data.Catalog
import io.github.hazymorning.malu.data.FontFile
import io.github.hazymorning.malu.ha.EntityState

/** The format rules and the user's entities, as a prompt for an AI assistant that writes modules. */
object AiTemplate {
    private const val MAX_ATTRIBUTES = 12
    private const val MAX_NAME = 80
    private const val MAX_STATE = 60

    // Clipboard text travels in one binder transaction of about 1 MB, at two bytes per character.
    private const val MAX_LENGTH = 200_000
    private const val NOTE_ROOM = 200

    fun build(context: Context, catalog: Catalog?, fonts: List<FontFile>): String {
        val rules = context.resources.openRawResource(R.raw.ai_template).use { it.readBytes().decodeToString() }
        val none = context.getString(R.string.template_unknown)
        val domains = catalog?.domains.orEmpty() + setOf("homeassistant", "notify", "scene", "script")
        val actions = catalog?.actions?.filter { it.id.substringBefore('.') in domains }?.takeIf { it.isNotEmpty() }
            ?.joinToString("\n") { action ->
                val fields = action.fields.filter { IDENTIFIER.matches(it) }
                if (fields.isEmpty()) "- ${action.id}" else "- ${action.id} (${fields.joinToString(", ")})"
            } ?: none
        val all = catalog?.entities.orEmpty()
        val entities = if (all.isEmpty()) {
            none
        } else {
            // When the list is too long, attribute names are dropped first, then the entities that do not fit.
            val room = MAX_LENGTH - rules.length - actions.length - NOTE_ROOM
            val detailed = all.map { line(it, attributes = true) }
            val lines = if (detailed.sumOf { it.length + 1 } <= room) detailed else all.map { line(it, attributes = false) }
            val kept = mutableListOf<String>()
            var used = 0
            for (line in lines) {
                if (used + line.length + 1 > room) break
                kept += line
                used += line.length + 1
            }
            val left = lines.size - kept.size
            if (left > 0) kept += context.resources.getQuantityString(R.plurals.template_more_entities, left, left)
            kept.joinToString("\n")
        }
        // One entry per family, such as "Inter (400, 700 italic)".
        val families = fonts.groupBy { it.family }.entries.joinToString(", ") { (family, faces) ->
            plain(family, MAX_NAME) + faces.joinToString(", ", " (", ")") { if (it.italic) "${it.weight} italic" else "${it.weight}" }
        }.ifEmpty { context.getString(R.string.template_no_fonts) }
        return rules.replace("[[entities]]", entities).replace("[[actions]]", actions).replace("[[fonts]]", families)
    }

    private fun line(entity: EntityState, attributes: Boolean): String = buildString {
        append("- ").append(entity.entityId).append(" | ").append(plain(entity.friendlyName, MAX_NAME))
        append(" | ").append(plain(entity.state, MAX_STATE))
        val names = if (attributes) {
            entity.attributes.keys.filter { it != "friendly_name" && IDENTIFIER.matches(it) }.take(MAX_ATTRIBUTES)
        } else {
            emptyList()
        }
        if (names.isNotEmpty()) append(" | ").append(names.joinToString(", "))
    }

    /**
     * Names and states come from devices and services and may hold any text, even words meant for the assistant. Each
     * stays on its line of the list, short, without the marks that end a column, a code block or start a placeholder.
     */
    internal fun plain(text: String, most: Int): String {
        val line = text.replace(INVISIBLE, "").replace(BREAKS, " ").replace('|', '/').replace('`', '\'')
            .replace(BRACES, "{ ").replace(SPACES, " ").trim()
        return if (line.length <= most) line else line.take(most - 1).trimEnd() + "…"
    }

    private val IDENTIFIER = Regex("[a-z0-9_]+")
    private val INVISIBLE = Regex("\\p{Cf}")
    private val BREAKS = Regex("[\\p{Cc}\\p{Zl}\\p{Zp}]")
    private val BRACES = Regex("\\{(?=\\{)")
    private val SPACES = Regex("\\s+")
}
