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

    init {
        @OptIn(FlowPreview::class)
        scope.launch(Dispatchers.IO) {
            entities.snapshot.map { it.entities }.distinctUntilChanged().sample(SAVE_INTERVAL).collect { json.write(it) }
        }
    }

    fun load() {
        json.read()?.let(entities::seed)
    }

    fun flush() {
        json.write(entities.snapshot.value.entities)
    }

    fun clear() = json.delete()

    private companion object {
        const val SAVE_INTERVAL = 3_000L
    }
}
