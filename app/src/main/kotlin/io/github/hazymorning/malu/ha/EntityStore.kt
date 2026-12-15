package io.github.hazymorning.malu.ha

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

data class EntitySnapshot(
    val entities: Map<String, EntityState> = emptyMap(),
    val missing: Set<String> = emptySet(),
    val live: Boolean = false,
)

class EntityStore {
    private val state = MutableStateFlow(EntitySnapshot())
    val snapshot: StateFlow<EntitySnapshot> = state.asStateFlow()
    /** Whether Home Assistant runs; while it starts, its integrations may still add entities it lacks. */
    private var settled = true
    /** Followed IDs that a starting Home Assistant did not know yet; they keep their last values until it runs. */
    private var pending: Set<String> = emptySet()

    @Synchronized
    fun seed(entities: Map<String, EntityState>, missing: Set<String>) {
        state.update { if (it.live || it.entities.isNotEmpty()) it else it.copy(entities = entities, missing = missing) }
    }

    @Synchronized
    fun replace(requested: Set<String>, message: JsonObject) {
        val added = (message["a"] as? JsonObject).orEmpty()
            .mapValues { (id, compact) -> CompactStates.added(id, compact as JsonObject) }
        val absent = requested - added.keys
        val old = state.value
        val missing = if (settled) absent else absent.intersect(old.missing)
        pending = absent - missing
        state.value = EntitySnapshot(
            entities = old.entities.filterKeys { it in pending } + added,
            missing = missing,
            live = true,
        ).let { apply(it, JsonObject(message - "a")) }
    }

    /** Whether Home Assistant runs; once it does, what it still lacks is missing. */
    @Synchronized
    fun settle(running: Boolean) {
        settled = running
        if (!running || pending.isEmpty()) return
        val gone = pending
        pending = emptySet()
        state.update { it.copy(entities = it.entities - gone, missing = it.missing + gone) }
    }

    @Synchronized
    fun apply(message: JsonObject) {
        state.update { apply(it, message) }
    }

    fun offline() {
        state.update { if (it.live) it.copy(live = false) else it }
    }

    @Synchronized
    fun clear() {
        pending = emptySet()
        state.value = EntitySnapshot()
    }

    private fun apply(snapshot: EntitySnapshot, message: JsonObject): EntitySnapshot {
        val entities = snapshot.entities.toMutableMap()
        val missing = snapshot.missing.toMutableSet()
        (message["a"] as? JsonObject)?.forEach { (id, compact) ->
            entities[id] = CompactStates.added(id, compact as JsonObject)
            missing -= id
            pending -= id
        }
        (message["c"] as? JsonObject)?.forEach { (id, diff) ->
            val old = entities[id] ?: return@forEach
            entities[id] = CompactStates.changed(old, diff as JsonObject)
        }
        (message["r"] as? JsonArray)?.forEach { element ->
            val id = (element as? JsonPrimitive)?.contentOrNull ?: return@forEach
            pending -= id
            if (entities.remove(id) != null) missing += id
        }
        return snapshot.copy(entities = entities, missing = missing)
    }
}
