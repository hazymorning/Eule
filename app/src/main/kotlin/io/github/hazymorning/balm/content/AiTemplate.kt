package io.github.hazymorning.balm.content

import android.content.Context
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.data.Catalog

/** The format rules and the user's entities, as a prompt for an AI assistant that writes modules. */
object AiTemplate {
    private const val MAX_ATTRIBUTES = 12

    fun build(context: Context, catalog: Catalog?): String {
        val rules = context.resources.openRawResource(R.raw.ai_template).use { it.readBytes().decodeToString() }
        val none = context.getString(R.string.template_unknown)
        val entities = catalog?.entities?.takeIf { it.isNotEmpty() }?.joinToString("\n") { entity ->
            val attributes = entity.attributes.keys.filter { it != "friendly_name" }.take(MAX_ATTRIBUTES)
            buildString {
                append("- ").append(entity.entityId).append(" | ").append(entity.friendlyName).append(" | ").append(entity.state)
                if (attributes.isNotEmpty()) append(" | ").append(attributes.joinToString(", "))
            }
        } ?: none
        val domains = catalog?.domains.orEmpty() + setOf("homeassistant", "notify", "scene", "script")
        val actions = catalog?.actions?.filter { it.id.substringBefore('.') in domains }?.takeIf { it.isNotEmpty() }
            ?.joinToString("\n") { action ->
                if (action.fields.isEmpty()) "- ${action.id}" else "- ${action.id} (${action.fields.joinToString(", ")})"
            } ?: none
        return rules.replace("[[entities]]", entities).replace("[[actions]]", actions)
    }
}
