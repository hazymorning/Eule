package io.github.hazymorning.malu.web

import io.github.hazymorning.malu.data.Catalog
import io.github.hazymorning.malu.data.LibraryStore
import io.github.hazymorning.malu.ha.EntityIdPattern
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Decides which entities the connection follows: those of the enabled blocks, of open drafts and of running pages. */
class Following(
    used: Flow<Set<String>>,
    follow: (Set<String>) -> Unit,
    private val scope: CoroutineScope,
) {
    private val drafts = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    private val pages = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    private val cachedIds = MutableStateFlow<Set<String>?>(null)

    init {
        @OptIn(FlowPreview::class)
        scope.launch {
            cachedIds.first { it != null }
            var first = true
            combine(used.distinctUntilChanged(), drafts, pages, cachedIds) { blocks, open, running, cached ->
                blocks + open.values.flatten() + running.values.flatten() + cached.orEmpty()
            }.distinctUntilChanged().debounce { if (first) 0L else DEBOUNCE }.collect {
                first = false
                follow(it)
            }
        }
    }

    /** Starts with the entities of the state cache, [ids], until the pages have asked for their own. */
    fun resume(ids: Set<String>) {
        if (!cachedIds.compareAndSet(null, ids.filterTo(HashSet()) { EntityIdPattern.matches(it) })) return
        releaseCachedIds(CACHED_LIMIT)
    }

    fun pageReady() = releaseCachedIds(CACHED_GRACE)

    private fun releaseCachedIds(after: Long) {
        scope.launch {
            delay(after)
            cachedIds.value = emptySet()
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
        private const val CACHED_GRACE = 5_000L
        private const val CACHED_LIMIT = 30_000L
        private const val MOST_PER_PAGE = 10_000

        fun inLibrary(library: LibraryStore, catalog: StateFlow<Catalog?>): Flow<Set<String>> = flow {
            library.loaded.first { it }
            emitAll(combine(library.library, catalog) { blocks, known -> EntityRefs.inLibrary(blocks, known) })
        }
    }
}
