package io.github.hazymorning.malu.ui.dashboard

import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.LibraryStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RecentRemovalsTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun undoBringsBackEveryCardRemovedWhileEditing() = runTest {
        val library = LibraryStore(folder.newFile("library.json"), backgroundScope)
        listOf("Lights", "Heating", "Doors", "Weather").forEach { library.add(BlockKind.MODULE, it, "<p></p>") }
        fun id(name: String) = library.library.value.blocks.first { it.name == name }.id
        val removals = RecentRemovals()
        // A page removes one card after another, one for each touch, also once the Undo before has gone.
        removals.add(library.delete(id("Heating"))!!)
        removals.add(library.delete(id("Lights"))!!)
        val last = removals.add(library.delete(id("Weather"))!!)
        assertEquals(listOf("Heating", "Lights", "Weather"), last.map { it.block.name })
        library.restore(last)
        removals.restored(last)
        assertEquals(listOf("Lights", "Heating", "Doors", "Weather"), library.library.value.blocks.map { it.name })
        // Once back, they are not part of the next Undo.
        assertEquals(listOf("Doors"), removals.add(library.delete(id("Doors"))!!).map { it.block.name })
    }

    @Test
    fun aNewSessionOfEditingStartsAfresh() = runTest {
        val library = LibraryStore(folder.newFile("library.json"), backgroundScope)
        listOf("Lights", "Heating").forEach { library.add(BlockKind.MODULE, it, "<p></p>") }
        val removals = RecentRemovals()
        removals.add(library.delete(library.library.value.blocks[0].id)!!)
        removals.clear()
        val next = removals.add(library.delete(library.library.value.blocks[0].id)!!)
        assertEquals(listOf("Heating"), next.map { it.block.name })
    }

    @Test
    fun aCardThatIsBackAlreadyIsNotPutBackTwice() = runTest {
        val library = LibraryStore(folder.newFile("library.json"), backgroundScope)
        listOf("Lights", "Heating").forEach { library.add(BlockKind.MODULE, it, "<p></p>") }
        val removals = RecentRemovals()
        val lights = removals.add(library.delete(library.library.value.blocks[0].id)!!)
        // Its Undo is answered just as the page removes the next card, whose Undo names it as well.
        val both = removals.add(library.delete(library.library.value.blocks[0].id)!!)
        library.restore(lights)
        removals.restored(lights)
        library.restore(both)
        assertEquals(listOf("Heating", "Lights"), library.library.value.blocks.map { it.name }.sorted())
    }
}
