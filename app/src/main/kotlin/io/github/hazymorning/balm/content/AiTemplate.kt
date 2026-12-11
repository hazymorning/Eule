package io.github.hazymorning.balm.content

import android.content.Context
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.data.Catalog
import io.github.hazymorning.balm.data.FontFile
import io.github.hazymorning.balm.ha.EntityState

/** The format rules and the user's entities, as a prompt for an AI assistant that writes modules. */
object AiTemplate {
    private const val MAX_ATTRIBUTES = 12

    // The clipboard takes text in one binder transaction of about a megabyte, at two bytes a character.
    private const val MAX_LENGTH = 200_000
    private const val NOTE_ROOM = 200

    fun build(context: Context, catalog: Catalog?, fonts: List<FontFile> = emptyList()): String {
        val rules = context.resources.openRawResource(R.raw.ai_template).use { it.readBytes().decodeToString() }
        val none = context.getString(R.string.template_unknown)
        val domains = catalog?.domains.orEmpty() + setOf("homeassistant", "notify", "scene", "script")
        val actions = catalog?.actions?.filter { it.id.substringBefore('.') in domains }?.takeIf { it.isNotEmpty() }
            ?.joinToString("\n") { action ->
                if (action.fields.isEmpty()) "- ${action.id}" else "- ${action.id} (${action.fields.joinToString(", ")})"
            } ?: none
        val all = catalog?.entities.orEmpty()
        val entities = if (all.isEmpty()) {
            none
        } else {
            // A large home first loses the attribute names, then the entities that no longer fit.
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
        // Each family once, with the weights and slants it has, such as "Inter (400, 700 italic)".
        val families = fonts.groupBy { it.family }.entries.joinToString(", ") { (family, faces) ->
            family + faces.joinToString(", ", " (", ")") { if (it.italic) "${it.weight} italic" else "${it.weight}" }
        }.ifEmpty { context.getString(R.string.template_no_fonts) }
        return rules.replace("[[entities]]", entities).replace("[[actions]]", actions).replace("[[fonts]]", families)
    }

    private fun line(entity: EntityState, attributes: Boolean): String = buildString {
        append("- ").append(entity.entityId).append(" | ").append(entity.friendlyName).append(" | ").append(entity.state)
        val names = if (attributes) entity.attributes.keys.filter { it != "friendly_name" }.take(MAX_ATTRIBUTES) else emptyList()
        if (names.isNotEmpty()) append(" | ").append(names.joinToString(", "))
    }
}
