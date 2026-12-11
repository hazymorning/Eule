package io.github.hazymorning.balm.ha

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** What the app knows about the entities it follows. */
data class EntitySnapshot(
    val entities: Map<String, EntityState> = emptyMap(),
    /** Followed IDs that the server does not know. */
    val missing: Set<String> = emptySet(),
    /** True while the values come live from the server, false while they are the last known ones. */
    val live: Boolean = false,
)

class EntityStore {
    private val state = MutableStateFlow(EntitySnapshot())
    val snapshot: StateFlow<EntitySnapshot> = state.asStateFlow()

    /** Last known values from an earlier run; ignored once live values arrived. */
    fun seed(entities: Map<String, EntityState>) {
        state.update { if (it.live || it.entities.isNotEmpty()) it else it.copy(entities = entities) }
    }

    /** The first message of a subscription: the complete truth for [requested]. */
    fun replace(requested: Set<String>, message: JsonObject) {
        val added = (message["a"] as? JsonObject).orEmpty()
            .mapValues { (id, compact) -> CompactStates.added(id, compact as JsonObject) }
        state.value = EntitySnapshot(
            entities = added,
            missing = requested - added.keys,
            live = true,
        ).let { apply(it, JsonObject(message - "a")) }
    }

    fun apply(message: JsonObject) {
        state.update { apply(it, message) }
    }

    fun offline() {
        state.update { if (it.live) it.copy(live = false) else it }
    }

    fun clear() {
        state.value = EntitySnapshot()
    }

    private fun apply(snapshot: EntitySnapshot, message: JsonObject): EntitySnapshot {
        val entities = snapshot.entities.toMutableMap()
        val missing = snapshot.missing.toMutableSet()
        (message["a"] as? JsonObject)?.forEach { (id, compact) ->
            entities[id] = CompactStates.added(id, compact as JsonObject)
            missing -= id
        }
        (message["c"] as? JsonObject)?.forEach { (id, diff) ->
            val old = entities[id] ?: return@forEach
            entities[id] = CompactStates.changed(old, diff as JsonObject)
        }
        (message["r"] as? JsonArray)?.forEach { element ->
            val id = (element as? JsonPrimitive)?.contentOrNull ?: return@forEach
            if (entities.remove(id) != null) missing += id
        }
        return snapshot.copy(entities = entities, missing = missing)
    }
}
