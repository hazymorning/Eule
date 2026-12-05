package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * An entity's state in the full form of `get_states`, which the compressed forms are expanded to. [changedAt] is when
 * the state last changed, in epoch seconds, as the compressed forms tell it; null where none did.
 */
@Serializable
internal data class StateJson(
    @SerialName("entity_id") val entityId: String,
    val state: String,
    val attributes: JsonObject = JsonObject(emptyMap()),
    val context: ContextJson = ContextJson(""),
    @Transient val changedAt: Double? = null,
)

internal fun CompressedStateJson.expand(entityId: String): StateJson =
    StateJson(
        entityId = entityId,
        state = s,
        attributes = a,
        context = ContextJson("").changedBy(c),
        changedAt = lc,
    )

internal fun StateJson.changedBy(diff: StateDiffJson): StateJson {
    val attributes =
        attributes -
            diff.removed
                ?.a
                .orEmpty()
                .toSet() +
            diff.added?.a.orEmpty()
    return copy(
        state = diff.added?.s ?: state,
        attributes = JsonObject(attributes),
        context = diff.added?.c?.let(context::changedBy) ?: context,
        changedAt = diff.added?.lc ?: changedAt,
    )
}

// A context in compressed form is its id alone when that is all that changed (or, in a full state, when it
// has no parent), else an object holding only the keys that changed.
private fun ContextJson.changedBy(element: JsonElement): ContextJson =
    when (element) {
        is JsonPrimitive -> if (element is JsonNull) this else copy(id = element.content)
        is JsonObject -> ContextJson(id = element.text("id") ?: id, parentId = element.parentIdOr(parentId))
        is JsonArray -> this
    }

private fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

private fun JsonObject.parentIdOr(unchanged: String?): String? =
    if ("parent_id" in this) text("parent_id") else unchanged
