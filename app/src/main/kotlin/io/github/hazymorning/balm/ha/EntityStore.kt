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
    /** Home Assistant runs: an entity it lacks does not exist. While it starts, its integrations still add some. */
    private var settled = true
    /** Followed IDs that a starting Home Assistant did not know yet; they keep their last values until it runs. */
    private var pending: Set<String> = emptySet()

    /** Last known values from an earlier run; ignored once live values arrived. */
    @Synchronized
    fun seed(entities: Map<String, EntityState>, missing: Set<String>) {
        state.update { if (it.live || it.entities.isNotEmpty()) it else it.copy(entities = entities, missing = missing) }
    }

    /** The first message of a subscription: the complete truth for [requested], once Home Assistant runs. */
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
