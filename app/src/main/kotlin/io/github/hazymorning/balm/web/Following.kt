package io.github.hazymorning.balm.web

import io.github.hazymorning.balm.data.CatalogStore
import io.github.hazymorning.balm.data.LibraryStore
import io.github.hazymorning.balm.ha.EntityIdPattern
import io.github.hazymorning.balm.ha.HaConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Decides which entities the connection follows: those that enabled modules and scripts use, those of a draft
 * open in the editor, and those that the pages on screen use while they run.
 */
class Following(
    library: LibraryStore,
    catalog: CatalogStore,
    connection: HaConnection,
    scope: CoroutineScope,
) {
    private val drafts = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    private val pages = MutableStateFlow<Map<String, Set<String>>>(emptyMap())

    init {
        @OptIn(FlowPreview::class)
        scope.launch {
            // Following nothing before the library is known would throw away the last known states; the stored
            // catalog tells the entities among its words from actions.
            library.loaded.first { it }
            catalog.loaded.first { it }
            val inLibrary = combine(library.library, catalog.catalog) { blocks, known -> EntityRefs.inLibrary(blocks, known) }
                .distinctUntilChanged()
            // The connection may already be waiting for the first set; later changes come in bursts and go out together.
            var first = true
            combine(inLibrary, drafts, pages) { used, open, running ->
                used + open.values.flatten() + running.values.flatten()
            }.distinctUntilChanged().debounce { if (first) 0L else DEBOUNCE }.collect {
                first = false
                connection.follow(it)
            }
        }
    }

    fun draft(key: String, ids: Set<String>) = drafts.update { it + (key to ids) }

    fun closeDraft(key: String) = drafts.update { it - key }

    /** What page [key] uses: added to what it named before, or with [replace] instead of it, as after a reload. */
    fun pageUses(key: String, ids: Set<String>, replace: Boolean) {
        val valid = ids.filterTo(HashSet()) { EntityIdPattern.matches(it) }
        pages.update { all ->
            val next = if (replace) valid else all[key].orEmpty() + valid
            if (next.isEmpty()) all - key else all + (key to next)
        }
    }

    private companion object {
        const val DEBOUNCE = 120L
    }
}
