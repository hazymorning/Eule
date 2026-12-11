package io.github.hazymorning.balm.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

/** The user's stylesheets, modules and scripts. Every change is saved within moments. */
class LibraryStore(file: File, private val scope: CoroutineScope) {
    private val json = JsonFile(file, Library.serializer())
    private val state = MutableStateFlow(Library())
    private var pendingSave: Job? = null

    val library: StateFlow<Library> = state.asStateFlow()

    private val unreadable = MutableStateFlow(false)
    /** True when the saved library could not be read; it was set aside and the app started empty. */
    val loadFailed: StateFlow<Boolean> = unreadable.asStateFlow()

    private val isLoaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = isLoaded.asStateFlow()

    fun load() {
        val stored = json.read()
        if (stored == null && json.exists()) {
            json.setAside("library-unreadable-${System.currentTimeMillis()}.json")
            unreadable.value = true
        }
        state.value = stored ?: Library()
        isLoaded.value = true
    }

    fun dismissLoadFailure() {
        unreadable.value = false
    }

    fun add(kind: BlockKind, name: String, content: String): Block {
        val block = Block(kind = kind, name = name, content = content)
        change { it.copy(blocks = it.blocks + block) }
        return block
    }

    fun addAll(blocks: List<Block>) = change { it.copy(blocks = it.blocks + blocks) }

    fun replaceAll(blocks: List<Block>) = change { Library(blocks) }

    fun rename(id: String, name: String) = edit(id) { it.copy(name = name) }

    fun setContent(id: String, content: String) = edit(id) { it.copy(content = content) }

    fun setEnabled(id: String, enabled: Boolean) = edit(id) { it.copy(enabled = enabled) }

    fun duplicate(id: String, name: String): Block? {
        val original = state.value[id] ?: return null
        val copy = original.copy(id = UUID.randomUUID().toString(), name = name)
        change { library ->
            val at = library.blocks.indexOfFirst { it.id == id }
            library.copy(blocks = library.blocks.toMutableList().apply { add(at + 1, copy) })
        }
        return copy
    }

    /** Removes a block and returns what [restore] needs to put it back. */
    fun delete(id: String): Removed? {
        val library = state.value
        val index = library.blocks.indexOfFirst { it.id == id }
        if (index < 0) return null
        change { it.copy(blocks = it.blocks.filterNot { block -> block.id == id }) }
        return Removed(library.blocks[index], index)
    }

    fun restore(removed: Removed) = change { library ->
        val blocks = library.blocks.toMutableList()
        blocks.add(removed.index.coerceAtMost(blocks.size), removed.block)
        library.copy(blocks = blocks)
    }

    /** Moves the block at [from] to [to], both counted among the blocks of [kind]. */
    fun move(kind: BlockKind, from: Int, to: Int) = change { library ->
        val ofKind = library.of(kind).toMutableList()
        if (from !in ofKind.indices || to !in ofKind.indices || from == to) return@change library
        ofKind.add(to, ofKind.removeAt(from))
        val reordered = ofKind.iterator()
        library.copy(blocks = library.blocks.map { if (it.kind == kind) reordered.next() else it })
    }

    /** Writes now, when the app goes to the background. */
    fun flush() {
        pendingSave?.cancel()
        json.write(state.value)
    }

    private fun edit(id: String, transform: (Block) -> Block) = change { library ->
        library.copy(blocks = library.blocks.map { if (it.id == id) transform(it) else it })
    }

    private fun change(transform: (Library) -> Library) {
        state.update(transform)
        pendingSave?.cancel()
        pendingSave = scope.launch(Dispatchers.IO) {
            delay(SAVE_DELAY)
            json.write(state.value)
        }
    }

    data class Removed(val block: Block, val index: Int)

    private companion object {
        const val SAVE_DELAY = 300L
    }
}
