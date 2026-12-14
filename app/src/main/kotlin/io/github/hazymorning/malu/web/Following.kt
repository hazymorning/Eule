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
    /** What enabled modules and scripts use, as [inLibrary] gives it. */
    used: Flow<Set<String>>,
    follow: (Set<String>) -> Unit,
    private val scope: CoroutineScope,
) {
    private val drafts = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    private val pages = MutableStateFlow<Map<String, Set<String>>>(emptyMap())

    /**
     * What the last run followed. A page names some entities only as it runs, such as a group's members; until it
     * has, these are followed too, so that the first live states do not drop their last known ones.
     */
    private val earlier = MutableStateFlow<Set<String>?>(null)

    init {
        @OptIn(FlowPreview::class)
        scope.launch {
            earlier.first { it != null }
            // The connection may already be waiting for the first set; later changes come in bursts and go out together.
            var first = true
            combine(used.distinctUntilChanged(), drafts, pages, earlier) { blocks, open, running, before ->
                blocks + open.values.flatten() + running.values.flatten() + before.orEmpty()
            }.distinctUntilChanged().debounce { if (first) 0L else DEBOUNCE }.collect {
                first = false
                follow(it)
            }
        }
    }

    /** Takes over what the last run followed, as the state cache holds it; nothing is followed before this. */
    fun resume(ids: Set<String>) {
        if (!earlier.compareAndSet(null, ids.filterTo(HashSet()) { EntityIdPattern.matches(it) })) return
        // Should no page ever ask for its own, they are let go all the same.
        letGoOfEarlier(EARLIER_LIMIT)
    }

    /** A page is drawn and has asked for what it uses; what only the last run followed is let go after a while. */
    fun pageReady() = letGoOfEarlier(EARLIER_GRACE)

    private fun letGoOfEarlier(after: Long) {
        scope.launch {
            delay(after)
            earlier.value = emptySet()
        }
    }

    fun draft(key: String, ids: Set<String>) = drafts.update { it + (key to ids) }

    fun closeDraft(key: String) = drafts.update { it - key }

    /**
     * What page [key] uses: added to what it named before, or with [replace] instead of it, as after a reload. A page
     * names at most [MOST_PER_PAGE], more than any home has, so that a page gone wrong cannot flood the connection.
     */
    fun pageUses(key: String, ids: Set<String>, replace: Boolean) {
        val valid = ids.asSequence().filter { EntityIdPattern.matches(it) }.take(MOST_PER_PAGE).toHashSet()
        pages.update { all ->
            val next = if (replace) valid else (all[key].orEmpty() + valid).take(MOST_PER_PAGE).toSet()
            if (next.isEmpty()) all - key else all + (key to next)
        }
    }

    companion object {
        private const val DEBOUNCE = 120L
        // Long enough for the page to ask for what it opens right after it appears.
        private const val EARLIER_GRACE = 5_000L
        private const val EARLIER_LIMIT = 30_000L
        private const val MOST_PER_PAGE = 10_000

        /** What the enabled blocks of [library] use, from when it and the stored [catalog] are read. */
        fun inLibrary(library: LibraryStore, catalog: CatalogStore): Flow<Set<String>> = flow {
            // Following nothing before the library is known would throw away the last known states; the stored
            // catalog tells the entities among its words from actions.
            library.loaded.first { it }
            catalog.loaded.first { it }
            emitAll(combine(library.library, catalog.catalog) { blocks, known -> EntityRefs.inLibrary(blocks, known) })
        }
    }
}
