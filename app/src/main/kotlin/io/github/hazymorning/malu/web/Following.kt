package io.github.hazymorning.malu.web

import io.github.hazymorning.malu.data.CatalogStore
import io.github.hazymorning.malu.data.LibraryStore
import io.github.hazymorning.malu.ha.EntityIdPattern
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Decides which entities the connection follows: those that enabled modules and scripts use, those of a draft
 * open in the editor, and those that the pages on screen use while they run.
 */
class Following(
    used: Flow<Set<String>>,
    follow: (Set<String>) -> Unit,
    private val scope: CoroutineScope,
) {
    private val drafts = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    private val pages = MutableStateFlow<Map<String, Set<String>>>(emptyMap())

    private val earlier = MutableStateFlow<Set<String>?>(null)

    init {
        @OptIn(FlowPreview::class)
        scope.launch {
            earlier.first { it != null }
            var first = true
            combine(used.distinctUntilChanged(), drafts, pages, earlier) { blocks, open, running, before ->
                blocks + open.values.flatten() + running.values.flatten() + before.orEmpty()
            }.distinctUntilChanged().debounce { if (first) 0L else DEBOUNCE }.collect {
                first = false
                follow(it)
            }
        }
    }

    fun resume(ids: Set<String>) {
        if (!earlier.compareAndSet(null, ids.filterTo(HashSet()) { EntityIdPattern.matches(it) })) return
        letGoOfEarlier(EARLIER_LIMIT)
    }

    fun pageReady() = letGoOfEarlier(EARLIER_GRACE)

    private fun letGoOfEarlier(after: Long) {
        scope.launch {
            delay(after)
            earlier.value = emptySet()
        }
    }

    fun draft(key: String, ids: Set<String>) = drafts.update { it + (key to ids) }

    fun closeDraft(key: String) = drafts.update { it - key }

    fun pageUses(key: String, ids: Set<String>, replace: Boolean) {
        val valid = ids.asSequence().filter { EntityIdPattern.matches(it) }.take(MOST_PER_PAGE).toHashSet()
        pages.update { all ->
            val next = if (replace) valid else (all[key].orEmpty() + valid).take(MOST_PER_PAGE).toSet()
            if (next.isEmpty()) all - key else all + (key to next)
        }
    }

    companion object {
        private const val DEBOUNCE = 120L
        private const val EARLIER_GRACE = 5_000L
        private const val EARLIER_LIMIT = 30_000L
        private const val MOST_PER_PAGE = 10_000

        fun inLibrary(library: LibraryStore, catalog: CatalogStore): Flow<Set<String>> = flow {
            library.loaded.first { it }
            catalog.loaded.first { it }
            emitAll(combine(library.library, catalog.catalog) { blocks, known -> EntityRefs.inLibrary(blocks, known) })
        }
    }
}
