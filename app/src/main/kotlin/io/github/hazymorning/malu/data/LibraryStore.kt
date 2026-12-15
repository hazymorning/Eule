package io.github.hazymorning.malu.data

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
    @Volatile private var written: Library? = null
    private var pendingSave: Job? = null
    private val early = mutableListOf<(Library) -> Library>()

    val library: StateFlow<Library> = state.asStateFlow()

    private val unreadable = MutableStateFlow(false)
    /** True when the saved library could not be read; it was set aside and the app started empty. */
    val loadFailed: StateFlow<Boolean> = unreadable.asStateFlow()

    private val isLoaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = isLoaded.asStateFlow()

    private val unsaved = MutableStateFlow(false)
    val saveFailed: StateFlow<Boolean> = unsaved.asStateFlow()

    fun load() {
        val read = json.read()
        if (read == null && json.exists()) {
            json.setAside("library-unreadable-${System.currentTimeMillis()}.json")
            unreadable.value = true
        }
        written = read
        val stored = read?.let { it.copy(blocks = it.blocks.withSafeIds()) }
        synchronized(early) {
            state.value = early.fold(stored ?: Library()) { library, transform -> transform(library) }
            isLoaded.value = true
            if (early.isNotEmpty() || stored != read) scheduleSave()
            early.clear()
        }
    }

    fun dismissLoadFailure() {
        unreadable.value = false
    }

    fun add(kind: BlockKind, name: String, content: String, after: String? = null): Block {
        val block = Block(kind = kind, name = name, content = content)
        change { library ->
            val at = after?.let { id -> library.blocks.indexOfFirst { it.id == id } } ?: -1
            val blocks = library.blocks.toMutableList()
            if (at < 0) blocks += block else blocks.add(at + 1, block)
            library.copy(blocks = blocks)
        }
        return block
    }

    fun addAll(blocks: List<Block>) = change { it.copy(blocks = it.blocks + blocks) }

    fun replaceAll(blocks: List<Block>) = change { Library(blocks) }

    fun update(transform: (Library) -> Library) = change(transform)

    fun rename(id: String, name: String) = edit(id) { it.copy(name = name) }

    fun setContent(id: String, content: String) = edit(id) { it.copy(content = content) }

    fun renew(renewal: (Library) -> Library) {
        if (renewal(state.value) == state.value) return
        change(renewal)
    }

    fun setEnabled(id: String, enabled: Boolean) = edit(id) { it.copy(enabled = enabled) }

    fun duplicate(id: String, name: String): Block? {
        val original = state.value[id] ?: return null
        // A copy is the user's own, also of a part of the Malu style: updates go to the original only.
        val copy = original.copy(id = UUID.randomUUID().toString(), name = name, part = null, base = null)
        change { library ->
            val at = library.blocks.indexOfFirst { it.id == id }
            library.copy(blocks = library.blocks.toMutableList().apply { add(at + 1, copy) })
        }
        return copy
    }

    fun delete(id: String): Removed? {
        val library = state.value
        val index = library.blocks.indexOfFirst { it.id == id }
        if (index < 0) return null
        change { it.copy(blocks = it.blocks.filterNot { block -> block.id == id }) }
        return Removed(library.blocks[index], index)
    }

    fun restore(removed: Removed) = restore(listOf(removed))

    fun restore(removed: List<Removed>) = change { library ->
        val blocks = library.blocks.toMutableList()
        for (each in removed.asReversed()) {
            if (blocks.none { it.id == each.block.id }) blocks.add(each.index.coerceAtMost(blocks.size), each.block)
        }
        library.copy(blocks = blocks)
    }

    fun reorder(kind: BlockKind, ids: List<String>) = change { library ->
        val named = ids.distinct().mapNotNull { id -> library[id]?.takeIf { it.kind == kind } }
        val places = named.mapTo(HashSet()) { it.id }
        val next = named.iterator()
        library.copy(blocks = library.blocks.map { if (it.id in places) next.next() else it })
    }

    fun move(kind: BlockKind, from: Int, to: Int) = change { library ->
        val ofKind = library.of(kind).toMutableList()
        if (from !in ofKind.indices || to !in ofKind.indices || from == to) return@change library
        ofKind.add(to, ofKind.removeAt(from))
        val reordered = ofKind.iterator()
        library.copy(blocks = library.blocks.map { if (it.kind == kind) reordered.next() else it })
    }

    fun flush() {
        if (!isLoaded.value) return
        pendingSave?.cancel()
        write()
    }

    @Synchronized
    private fun write() {
        val library = state.value
        val saved = library == written || json.tryWrite(library)
        if (saved) written = library
        unsaved.value = !saved
    }

    private fun edit(id: String, transform: (Block) -> Block) = change { library ->
        library.copy(blocks = library.blocks.map { if (it.id == id) transform(it) else it })
    }

    private fun change(transform: (Library) -> Library) {
        synchronized(early) {
            state.update(transform)
            if (!isLoaded.value) {
                early += transform
                return
            }
        }
        scheduleSave()
    }

    private fun scheduleSave() {
        pendingSave?.cancel()
        pendingSave = scope.launch(Dispatchers.IO) {
            delay(SAVE_DELAY)
            write()
        }
    }

    data class Removed(val block: Block, val index: Int)

    private companion object {
        const val SAVE_DELAY = 300L
    }
}
