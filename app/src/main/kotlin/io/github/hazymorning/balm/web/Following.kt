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
 * open in the editor, and those that scripts ask for while they run.
 */
class Following(
    library: LibraryStore,
    catalog: CatalogStore,
    connection: HaConnection,
    scope: CoroutineScope,
) {
    private val drafts = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    private val asked = MutableStateFlow<Set<String>>(emptySet())

    init {
        @OptIn(FlowPreview::class)
        scope.launch {
            // Following nothing before the library is known would throw away the last known states.
            library.loaded.first { it }
            combine(library.library, catalog.catalog, drafts, asked) { blocks, known, open, extra ->
                EntityRefs.inLibrary(blocks, known) + open.values.flatten() + extra
            }.distinctUntilChanged().debounce(DEBOUNCE).collect(connection::follow)
        }
    }

    fun draft(key: String, ids: Set<String>) = drafts.update { it + (key to ids) }

    fun closeDraft(key: String) = drafts.update { it - key }

    fun ask(ids: Collection<String>) {
        val valid = ids.filter { EntityIdPattern.matches(it) }
        if (valid.isNotEmpty()) asked.update { it + valid }
    }

    private companion object {
        const val DEBOUNCE = 120L
    }
}
