package io.github.hazymorning.malu.data

import io.github.hazymorning.malu.ha.EntityState
import io.github.hazymorning.malu.ha.EntityStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.io.File

/**
 * The last known states, so the dashboard can show them at once on the next start, and the IDs the server did not
 * know, so that they stay marked as unknown without a connection.
 */
class StateCache(file: File, private val entities: EntityStore, scope: CoroutineScope) {
    private val json = JsonFile(file, Cached.serializer())
    /** Until the stored states were read, the empty start must not replace them. */
    @Volatile private var loaded = false

    init {
        @OptIn(FlowPreview::class)
        scope.launch(Dispatchers.IO) {
            entities.snapshot.map { Cached(it.entities, it.missing) }.distinctUntilChanged().sample(SAVE_INTERVAL)
                .collect { write(it) }
        }
    }

    fun load() {
        json.read()?.let { entities.seed(it.states, it.missing) }
        loaded = true
    }

    fun flush() = entities.snapshot.value.let { write(Cached(it.entities, it.missing)) }

    // A cache that cannot be written only costs the instant start; the app goes on.
    private fun write(cached: Cached) {
        if (loaded) json.tryWrite(cached.copy(states = cached.states.mapValues { it.value.forStorage() }))
    }

    @Serializable
    private data class Cached(val states: Map<String, EntityState>, val missing: Set<String> = emptySet())

    fun clear() = json.delete()

    private companion object {
        // Leaving the app writes the cache as well; this only bounds its age after a crash.
        const val SAVE_INTERVAL = 5 * 60_000L
    }
}
