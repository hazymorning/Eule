package io.github.hazymorning.balm.data

import io.github.hazymorning.balm.ha.EntityState
import io.github.hazymorning.balm.ha.EntityStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import java.io.File

/** The last known states, so the dashboard can show them at once on the next start. */
class StateCache(file: File, private val entities: EntityStore, scope: CoroutineScope) {
    private val json = JsonFile(file, MapSerializer(String.serializer(), EntityState.serializer()))
    /** Until the stored states were read, the empty start must not replace them. */
    @Volatile private var loaded = false

    init {
        @OptIn(FlowPreview::class)
        scope.launch(Dispatchers.IO) {
            entities.snapshot.map { it.entities }.distinctUntilChanged().sample(SAVE_INTERVAL).collect { write(it) }
        }
    }

    fun load() {
        json.read()?.let(entities::seed)
        loaded = true
    }

    fun flush() = write(entities.snapshot.value.entities)

    // A cache that cannot be written only costs the instant start; the app goes on.
    private fun write(states: Map<String, EntityState>) {
        if (loaded) json.tryWrite(states)
    }

    fun clear() = json.delete()

    private companion object {
        const val SAVE_INTERVAL = 3_000L
    }
}
