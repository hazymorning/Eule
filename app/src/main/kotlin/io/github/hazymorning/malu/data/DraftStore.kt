package io.github.hazymorning.malu.data

import io.github.hazymorning.malu.FormerName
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
        // Drafts from before the rename get the app's new names, as the library does.
        json.read()?.let { read -> drafts.putAll(read.mapValues { (_, text) -> FormerName.rename(text) }) }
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
