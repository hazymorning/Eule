package io.github.hazymorning.malu.ha

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import java.time.Instant

val HaJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
}

private val NoAttributes = JsonObject(emptyMap())

@Serializable
data class EntityState(
    @SerialName("entity_id") val entityId: String,
    val state: String,
    val attributes: JsonObject = NoAttributes,
    @SerialName("last_changed") val lastChanged: String? = null,
    @SerialName("last_updated") val lastUpdated: String? = null,
) {
    val domain: String get() = entityId.substringBefore('.')
    val friendlyName: String get() = attribute("friendly_name") ?: entityId

    fun attribute(name: String): String? = (attributes[name] as? JsonPrimitive)?.contentOrNull

    /**
     * This entity as the phone may keep it: where a person, a tracker or a zone such as home is stays in memory. The
     * names stay, with no value, for completion and the AI template.
     */
    fun forStorage(): EntityState = if (attributes.keys.none { it in WHEREABOUTS }) {
        this
    } else {
        copy(attributes = JsonObject(attributes.mapValues { (name, value) -> if (name in WHEREABOUTS) JsonNull else value }))
    }
}

private val WHEREABOUTS = setOf("latitude", "longitude", "gps_accuracy", "altitude", "vertical_accuracy", "course", "speed")

/** Home Assistant's own rule for entity IDs; it refuses a whole subscription for one ID that breaks it. */
val EntityIdPattern = Regex("^(?!.+__)(?!_)[0-9a-z_]+(?<!_)\\.(?!_)[0-9a-z_]+(?<!_)$")

/**
 * Applies the compact messages of Home Assistant's `subscribe_entities`: `a` adds whole entities, `c` changes
 * parts of them (`+` sets, `-` removes attributes) and `r` removes them.
 */
internal object CompactStates {
    fun added(id: String, compact: JsonObject): EntityState {
        val changed = timestamp(compact["lc"])
        return EntityState(
            entityId = id,
            state = (compact["s"] as? JsonPrimitive)?.contentOrNull ?: "unknown",
            attributes = compact["a"] as? JsonObject ?: NoAttributes,
            lastChanged = changed,
            lastUpdated = timestamp(compact["lu"]) ?: changed,
        )
    }

    fun changed(old: EntityState, diff: JsonObject): EntityState {
        var next = old
        val plus = diff["+"] as? JsonObject
        val minus = diff["-"] as? JsonObject
        if (plus != null) {
            (plus["s"] as? JsonPrimitive)?.contentOrNull?.let { next = next.copy(state = it) }
            val changedAt = timestamp(plus["lc"])
            if (changedAt != null) next = next.copy(lastChanged = changedAt, lastUpdated = changedAt)
            else timestamp(plus["lu"])?.let { next = next.copy(lastUpdated = it) }
            (plus["a"] as? JsonObject)?.let { next = next.copy(attributes = JsonObject(next.attributes + it)) }
        }
        val removed = (minus?.get("a") as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        if (!removed.isNullOrEmpty()) next = next.copy(attributes = JsonObject(next.attributes - removed.toSet()))
        return next
    }

    private fun timestamp(value: JsonElement?): String? {
        val seconds = (value as? JsonPrimitive)?.doubleOrNull ?: return null
        return Instant.ofEpochMilli((seconds * 1000).toLong()).toString()
    }
}
