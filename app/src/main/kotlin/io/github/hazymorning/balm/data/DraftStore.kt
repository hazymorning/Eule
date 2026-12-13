package io.github.hazymorning.balm.data

import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import java.io.File

/**
 * What the editor holds that is not saved yet, by block: only saving applies a change, but the end of the process must
 * not lose it either. Call it off the main thread.
 */
class DraftStore(file: File) {
    private val json = JsonFile(file, MapSerializer(String.serializer(), String.serializer()))
    private val drafts = mutableMapOf<String, String>()

    @Synchronized
    fun load() {
        drafts.clear()
        json.read()?.let(drafts::putAll)
    }

    @Synchronized
    fun get(id: String): String? = drafts[id]

    @Synchronized
    fun put(id: String, text: String) {
        if (drafts[id] == text) return
        drafts[id] = text
        json.tryWrite(drafts.toMap())
    }

    @Synchronized
    fun remove(id: String) {
        if (drafts.remove(id) != null) json.tryWrite(drafts.toMap())
    }
}
