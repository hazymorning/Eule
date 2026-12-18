package io.github.hazymorning.malu.data

import io.github.hazymorning.malu.ha.EntityIdPattern
import io.github.hazymorning.malu.ha.EntityState
import io.github.hazymorning.malu.ha.HaConnection
import io.github.hazymorning.malu.ha.HaJson
import io.github.hazymorning.malu.ha.NotConnectedException
import kotlinx.coroutines.CancellationException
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
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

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

    fun forStorage(): Catalog = copy(entities = entities.map(EntityState::forCatalog))

    /** Without entities whose ID breaks Home Assistant's rule, as the examples write IDs into markup. */
    fun wellFormed(): Catalog = copy(entities = entities.filter { EntityIdPattern.matches(it.entityId) })
}

class CatalogStore(file: File, private val connection: HaConnection, private val scope: CoroutineScope) {
    private val json = JsonFile(file, Catalog.serializer())
    private val saves = Coalesced(scope)
    private val state = MutableStateFlow<Catalog?>(null)
    private var refreshing: Job? = null
    private var fetched: TimeMark? = null

    /** Counts the clears, so that a refresh knows whether the login it fetched for is still there. */
    private var clears = 0

    val catalog: StateFlow<Catalog?> = state.asStateFlow()

    private val isLoaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = isLoaded.asStateFlow()

    fun load() {
        state.compareAndSet(null, json.read()?.wellFormed())
        isLoaded.value = true
    }

    suspend fun refresh(): Catalog {
        val login = synchronized(this) { clears }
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
        ).wellFormed().forStorage()
        synchronized(this) {
            // A catalog that arrives after the store was cleared belongs to a login that is gone.
            if (clears != login) throw NotConnectedException()
            state.value = catalog
            fetched = TimeSource.Monotonic.markNow()
        }
        saves.launch { json.writeLatest { state.value } }
        return catalog
    }

    /** Refreshes in the background unless the catalog came from the server less than [age] ago. */
    @Synchronized
    fun refreshIfOlderThan(age: Duration) {
        if (refreshing?.isActive == true || fetched.let { it != null && it.elapsedNow() <= age }) return
        refreshing = scope.launch {
            try {
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The catalog stays as it was until the next connection.
            }
        }
    }

    @Synchronized
    fun clear() {
        clears++
        refreshing?.cancel()
        state.value = null
        fetched = null
        json.delete()
    }
}
