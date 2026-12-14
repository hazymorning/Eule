package io.github.hazymorning.malu.data

import io.github.hazymorning.malu.ha.EntityState
import io.github.hazymorning.malu.ha.HaConnection
import io.github.hazymorning.malu.ha.HaJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.io.File

@Serializable
data class CatalogAction(
    val id: String,
    val name: String? = null,
    val fields: List<String> = emptyList(),
    /** Whether the action can return data; some must be asked for it. */
    val responds: Boolean = false,
)

/** Every entity and action of the server, for completion, examples and the AI template. */
@Serializable
data class Catalog(val entities: List<EntityState> = emptyList(), val actions: List<CatalogAction> = emptyList()) {
    val domains: Set<String> by lazy { entities.mapTo(HashSet()) { it.domain } }
    private val byId: Map<String, EntityState> by lazy { entities.associateBy { it.entityId } }
    private val actionsById: Map<String, CatalogAction> by lazy { actions.associateBy { it.id } }

    fun entity(id: String): EntityState? = byId[id]
    fun action(id: String): CatalogAction? = actionsById[id]
    fun hasAction(id: String): Boolean = id in actionsById

    /** This catalog as the phone keeps it on disk: each entity as [EntityState.forCatalog] has it. */
    fun forStorage(): Catalog = copy(entities = entities.map(EntityState::forCatalog))
}

class CatalogStore(file: File, private val connection: HaConnection, private val scope: CoroutineScope) {
    private val json = JsonFile(file, Catalog.serializer())
    private val state = MutableStateFlow<Catalog?>(null)
    private var refreshing: Job? = null

    val catalog: StateFlow<Catalog?> = state.asStateFlow()

    private val isLoaded = MutableStateFlow(false)
    /** The stored catalog has been read, or there was none. */
    val loaded: StateFlow<Boolean> = isLoaded.asStateFlow()

    /** Reads the stored catalog, unless a fresh one arrived in the meantime. */
    fun load() {
        try {
            json.read()?.let { read ->
                // A catalog an older version stored keeps every value; the file keeps only what is kept now, at once.
                val stored = read.forStorage()
                if (state.compareAndSet(null, stored) && stored != read) save()
            }
        } finally {
            // The entities are followed only after this; whatever happened, that must not wait forever.
            isLoaded.value = true
        }
    }

    /** Asks the server for the current catalog; throws when it cannot be reached. */
    suspend fun refresh(): Catalog {
        val states = connection.request(buildJsonObject { put("type", "get_states") }) as? JsonArray ?: JsonArray(emptyList())
        val services = connection.request(buildJsonObject { put("type", "get_services") }) as? JsonObject ?: JsonObject(emptyMap())
        val catalog = Catalog(
            entities = HaJson.decodeFromJsonElement(ListSerializer(EntityState.serializer()), states).sortedBy { it.entityId },
            actions = services.flatMap { (domain, list) ->
                (list as? JsonObject).orEmpty().map { (service, description) ->
                    val details = description as? JsonObject
                    CatalogAction(
                        id = "$domain.$service",
                        name = (details?.get("name") as? JsonPrimitive)?.contentOrNull,
                        fields = (details?.get("fields") as? JsonObject)?.keys?.sorted().orEmpty(),
                        responds = details?.get("response") is JsonObject,
                    )
                }
            }.sortedBy { it.id },
        )
        state.value = catalog
        save()
        return catalog
    }

    /** Writes the newest catalog when its turn comes, so that an older one written alongside never ends up on disk. */
    private fun save() {
        json.writeInBackground { state.value?.forStorage() }
    }

    fun refreshInBackground() {
        if (refreshing?.isActive == true) return
        refreshing = scope.launch {
            try {
                refresh()
            } catch (e: Exception) {
                // The stored catalog stays; the next connection tries again.
            }
        }
    }

    fun clear() {
        state.value = null
        json.delete()
    }
}
