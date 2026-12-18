package io.github.hazymorning.malu.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import java.io.File

/** What the editor holds that is not saved yet, by block, so that the end of the process does not lose it. */
class DraftStore(file: File, scope: CoroutineScope) {
    private val json = JsonFile(file, MapSerializer(String.serializer(), String.serializer()))
    private val saves = Coalesced(scope)
    private var drafts: MutableMap<String, String>? = null

    /** Reads the drafts ahead of their first use. */
    fun load() {
        read()
    }

    @Synchronized
    fun get(id: String): String? = read()[id]

    /** Holds [text] as the draft of block [id] at once, for the next reader; the disk follows a moment later. */
    @Synchronized
    fun put(id: String, text: String) {
        if (read().put(id, text) != text) scheduleSave()
    }

    @Synchronized
    fun remove(id: String) {
        if (read().remove(id) != null) scheduleSave()
    }

    fun flush() = json.writeLatest(::copy)

    private fun scheduleSave() = saves.launch(SAVE_DELAY, ::flush)

    @Synchronized
    private fun copy(): Map<String, String> = read().toMap()

    @Synchronized
    private fun read(): MutableMap<String, String> = drafts ?: json.read().orEmpty().toMutableMap().also { drafts = it }

    private companion object {
        const val SAVE_DELAY = 300L
    }
}
